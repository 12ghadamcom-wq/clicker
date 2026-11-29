package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import com.example.R
import com.example.data.AutoClickPreferences
import com.example.engine.PrecisionClickScheduler
import com.example.model.ClickerStatus
import com.example.model.TargetTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AutoClickAccessibilityService : AccessibilityService() {

  private val mainHandler = Handler(Looper.getMainLooper())
  private var overlayController: FloatingOverlayController? = null
  private var active = false
  private var intervalMs = 10L
  private var clickLimit = 0
  private var dispatchedCount = 0
  private var targetX = 0f
  private var targetY = 0f
  private var triggerEpochMs = 0L
  private var nextClickUptimeMs = 0L
  private var isGestureInFlight = false
  private var pendingNextClick = false
  private var lastUiUpdateUptimeMs = 0L

  private val wallClockWaitRunnable: Runnable =
    object : Runnable {
      override fun run() {
        if (!active || _status.value != ClickerStatus.ARMED) return
        val remainingMs = triggerEpochMs - System.currentTimeMillis()
        when {
          remainingMs <= 0L -> startClickingNow()
          remainingMs <= 250L ->
            mainHandler.postAtTime(startClickingRunnable, SystemClock.uptimeMillis() + remainingMs)
          else -> mainHandler.postDelayed(this, 100L)
        }
      }
    }

  private val startClickingRunnable = Runnable {
    if (!active) return@Runnable
    startClickingNow()
  }

  private val clickLoopRunnable: Runnable =
    object : Runnable {
      override fun run() {
        if (!active || _status.value != ClickerStatus.CLICKING) return
        if (clickLimit > 0 && dispatchedCount >= clickLimit) {
          finishClicks()
          return
        }
        if (isGestureInFlight) {
          pendingNextClick = true
          return
        }
        dispatchedCount += 1
        dispatchTapGesture(targetX, targetY)
        if (clickLimit > 0 && dispatchedCount >= clickLimit) {
          return
        }
        nextClickUptimeMs += intervalMs
        val now = SystemClock.uptimeMillis()
        if (nextClickUptimeMs < now - intervalMs) {
          nextClickUptimeMs = now + intervalMs
        }
        mainHandler.postAtTime(this, nextClickUptimeMs)
      }
    }

  override fun onServiceConnected() {
    super.onServiceConnected()
    instance = this
    _isServiceConnected.value = true

    val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    val prefs = AutoClickPreferences(this)
    overlayController =
      FloatingOverlayController(
        context = this,
        windowManager = wm,
        windowType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        onArmTarget = { screenX, screenY ->
          arm(
            targetTime = prefs.loadTargetTime(),
            intervalMs = prefs.loadIntervalMs(),
            clickLimit = prefs.loadClickLimit(),
            screenX = screenX,
            screenY = screenY,
          )
        },
        onStopRequested = { stop() },
      )
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    // No window content reading required; service is used solely for user-triggered gestures.
  }

  override fun onInterrupt() {
    stop()
  }

  override fun onUnbind(intent: android.content.Intent?): Boolean {
    stop()
    overlayController?.hide()
    overlayController = null
    if (instance === this) {
      instance = null
    }
    _isServiceConnected.value = false
    return super.onUnbind(intent)
  }

  override fun onDestroy() {
    stop()
    overlayController?.hide()
    overlayController = null
    if (instance === this) {
      instance = null
    }
    _isServiceConnected.value = false
    super.onDestroy()
  }

  fun showFloatingOverlay() {
    overlayController?.show()
  }

  fun arm(
    targetTime: TargetTime,
    intervalMs: Long,
    clickLimit: Int,
    screenX: Float,
    screenY: Float,
  ) {
    stop()
    this.intervalMs = intervalMs.coerceAtLeast(1L)
    this.clickLimit = clickLimit.coerceAtLeast(0)
    this.dispatchedCount = 0
    this.targetX = screenX
    this.targetY = screenY
    this.active = true
    this.isGestureInFlight = false
    this.pendingNextClick = false
    this.lastUiUpdateUptimeMs = 0L
    _clickCount.value = 0L

    val nowMs = System.currentTimeMillis()
    this.triggerEpochMs = PrecisionClickScheduler.computeTriggerEpochWithGraceMs(targetTime, nowMs)
    val delayMs = (triggerEpochMs - nowMs).coerceAtLeast(0L)

    if (delayMs <= 5L) {
      startClickingNow()
    } else {
      _status.value = ClickerStatus.ARMED
      if (delayMs <= 250L) {
        mainHandler.postAtTime(startClickingRunnable, SystemClock.uptimeMillis() + delayMs)
      } else {
        mainHandler.post(wallClockWaitRunnable)
      }
    }
  }

  fun stop() {
    active = false
    isGestureInFlight = false
    pendingNextClick = false
    mainHandler.removeCallbacks(wallClockWaitRunnable)
    mainHandler.removeCallbacks(startClickingRunnable)
    mainHandler.removeCallbacks(clickLoopRunnable)
    _status.value = ClickerStatus.IDLE
  }

  private fun startClickingNow() {
    if (!active) return
    _status.value = ClickerStatus.CLICKING
    nextClickUptimeMs = SystemClock.uptimeMillis()
    mainHandler.post(clickLoopRunnable)
  }

  private fun finishClicks() {
    val total = dispatchedCount
    stop()
    Toast.makeText(
        this,
        getString(R.string.toast_clicks_finished, total),
        Toast.LENGTH_SHORT,
      )
      .show()
  }

  private fun dispatchTapGesture(x: Float, y: Float) {
    val safeX = x.coerceAtLeast(0f)
    val safeY = y.coerceAtLeast(0f)
    val path = Path().apply { moveTo(safeX, safeY) }
    val tapDurationMs = (intervalMs - 1L).coerceIn(5L, 20L)
    val stroke = GestureDescription.StrokeDescription(path, 0L, tapDurationMs)
    val gesture = GestureDescription.Builder().addStroke(stroke).build()

    isGestureInFlight = true
    val accepted =
      dispatchGesture(
        gesture,
        object : GestureResultCallback() {
          override fun onCompleted(gestureDescription: GestureDescription?) {
            isGestureInFlight = false
            val newCount = _clickCount.value + 1L
            val nowUptime = SystemClock.uptimeMillis()
            if (
              nowUptime - lastUiUpdateUptimeMs >= 32L ||
                intervalMs >= 32L ||
                (clickLimit > 0 && dispatchedCount >= clickLimit)
            ) {
              lastUiUpdateUptimeMs = nowUptime
              _clickCount.value = newCount
              _pulseToken.value = newCount
            }
            if (clickLimit > 0 && dispatchedCount >= clickLimit) {
              finishClicks()
              return
            }
            if (active && pendingNextClick && _status.value == ClickerStatus.CLICKING) {
              pendingNextClick = false
              mainHandler.post(clickLoopRunnable)
            }
          }

          override fun onCancelled(gestureDescription: GestureDescription?) {
            isGestureInFlight = false
            if (clickLimit > 0 && dispatchedCount >= clickLimit) {
              finishClicks()
              return
            }
            if (active && pendingNextClick && _status.value == ClickerStatus.CLICKING) {
              pendingNextClick = false
              mainHandler.postAtTime(clickLoopRunnable, SystemClock.uptimeMillis() + intervalMs)
            }
          }
        },
        mainHandler,
      )

    if (!accepted) {
      isGestureInFlight = false
      if (clickLimit > 0 && dispatchedCount >= clickLimit) {
        finishClicks()
      }
    }
  }

  companion object {
    @Volatile var instance: AutoClickAccessibilityService? = null
      private set

    private val _isServiceConnected = MutableStateFlow(false)
    val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

    private val _status = MutableStateFlow(ClickerStatus.IDLE)
    val status: StateFlow<ClickerStatus> = _status.asStateFlow()

    private val _clickCount = MutableStateFlow(0L)
    val clickCount: StateFlow<Long> = _clickCount.asStateFlow()

    private val _pulseToken = MutableStateFlow(0L)
    val pulseToken: StateFlow<Long> = _pulseToken.asStateFlow()

    fun isServiceRunning(): Boolean = instance != null
  }
}
