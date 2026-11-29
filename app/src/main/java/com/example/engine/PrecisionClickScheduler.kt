package com.example.engine

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import com.example.model.ClickerStatus
import com.example.model.TargetTime
import java.lang.ref.WeakReference
import java.util.Calendar
import java.util.TimeZone

class PrecisionClickScheduler(
  private val onStateChanged: (status: ClickerStatus, clickCount: Long, remainingMs: Long, pulseToken: Long) -> Unit,
) {
  private val mainHandler = Handler(Looper.getMainLooper())
  private var decorViewRef: WeakReference<View>? = null
  private var active = false
  private var currentStatus = ClickerStatus.IDLE
  private var intervalMs = 10L
  private var clickLimit = 0
  private var targetX = 0f
  private var targetY = 0f
  private var triggerEpochMs = 0L
  private var nextClickUptimeMs = 0L
  private var clickCount = 0L
  private var lastUiUpdateUptimeMs = 0L

  private val countdownRunnable =
    object : Runnable {
      override fun run() {
        if (!active || currentStatus != ClickerStatus.ARMED) return
        val remaining = (triggerEpochMs - System.currentTimeMillis()).coerceAtLeast(0L)
        onStateChanged(ClickerStatus.ARMED, clickCount, remaining, clickCount)
        if (remaining > 50L) {
          mainHandler.postDelayed(this, 100L)
        }
      }
    }

  private val startClickingRunnable = Runnable {
    if (!active) return@Runnable
    currentStatus = ClickerStatus.CLICKING
    nextClickUptimeMs = SystemClock.uptimeMillis()
    onStateChanged(ClickerStatus.CLICKING, clickCount, 0L, clickCount)
    mainHandler.post(clickLoopRunnable)
  }

  private val clickLoopRunnable: Runnable =
    object : Runnable {
      override fun run() {
        if (!active || currentStatus != ClickerStatus.CLICKING) return
        if (clickLimit > 0 && clickCount >= clickLimit) {
          stop()
          return
        }
        dispatchInAppTap(targetX, targetY)
        clickCount += 1L

        val nowUptime = SystemClock.uptimeMillis()
        if (
          nowUptime - lastUiUpdateUptimeMs >= UI_THROTTLE_MS ||
            intervalMs >= UI_THROTTLE_MS ||
            (clickLimit > 0 && clickCount >= clickLimit)
        ) {
          lastUiUpdateUptimeMs = nowUptime
          onStateChanged(ClickerStatus.CLICKING, clickCount, 0L, clickCount)
        }

        if (clickLimit > 0 && clickCount >= clickLimit) {
          stop()
          return
        }

        nextClickUptimeMs += intervalMs
        if (nextClickUptimeMs < nowUptime - intervalMs) {
          nextClickUptimeMs = nowUptime + intervalMs
        }
        mainHandler.postAtTime(this, nextClickUptimeMs)
      }
    }

  fun arm(
    targetTime: TargetTime,
    intervalMs: Long,
    clickLimit: Int,
    x: Float,
    y: Float,
    decorView: View?,
  ) {
    stop()
    this.decorViewRef = decorView?.let { WeakReference(it) }
    this.intervalMs = intervalMs.coerceAtLeast(1L)
    this.clickLimit = clickLimit.coerceAtLeast(0)
    this.targetX = x
    this.targetY = y
    this.clickCount = 0L
    this.lastUiUpdateUptimeMs = 0L
    this.active = true

    val nowMs = System.currentTimeMillis()
    this.triggerEpochMs = computeNextTriggerEpochMs(targetTime, nowMs)
    val delayMs = (triggerEpochMs - nowMs).coerceAtLeast(0L)

    if (delayMs == 0L) {
      currentStatus = ClickerStatus.CLICKING
      nextClickUptimeMs = SystemClock.uptimeMillis()
      onStateChanged(ClickerStatus.CLICKING, 0L, 0L, 0L)
      mainHandler.post(clickLoopRunnable)
    } else {
      currentStatus = ClickerStatus.ARMED
      onStateChanged(ClickerStatus.ARMED, 0L, delayMs, 0L)
      mainHandler.postAtTime(startClickingRunnable, SystemClock.uptimeMillis() + delayMs)
      mainHandler.postDelayed(countdownRunnable, 100L)
    }
  }

  fun stop() {
    active = false
    currentStatus = ClickerStatus.IDLE
    mainHandler.removeCallbacks(countdownRunnable)
    mainHandler.removeCallbacks(startClickingRunnable)
    mainHandler.removeCallbacks(clickLoopRunnable)
    onStateChanged(ClickerStatus.IDLE, clickCount, 0L, clickCount)
  }

  private fun dispatchInAppTap(x: Float, y: Float) {
    val rootView = decorViewRef?.get() ?: return
    if (!rootView.isAttachedToWindow) return

    val downTime = SystemClock.uptimeMillis()
    val downEvent =
      MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0).apply {
        source = InputDevice.SOURCE_TOUCHSCREEN
      }
    val upEvent =
      MotionEvent.obtain(downTime, downTime + 1L, MotionEvent.ACTION_UP, x, y, 0).apply {
        source = InputDevice.SOURCE_TOUCHSCREEN
      }

    try {
      rootView.dispatchTouchEvent(downEvent)
      rootView.dispatchTouchEvent(upEvent)
    } finally {
      downEvent.recycle()
      upEvent.recycle()
    }
  }

  companion object {
    private const val UI_THROTTLE_MS = 32L

    fun computeNextTriggerEpochMs(
      targetTime: TargetTime,
      nowEpochMs: Long,
      timeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
      val cal =
        Calendar.getInstance(timeZone).apply {
          timeInMillis = nowEpochMs
          set(Calendar.HOUR_OF_DAY, targetTime.hour.coerceIn(0, 23))
          set(Calendar.MINUTE, targetTime.minute.coerceIn(0, 59))
          set(Calendar.SECOND, targetTime.second.coerceIn(0, 59))
          set(Calendar.MILLISECOND, targetTime.centisecond.coerceIn(0, 99) * 10)
        }
      if (cal.timeInMillis <= nowEpochMs) {
        cal.add(Calendar.DAY_OF_YEAR, 1)
      }
      return cal.timeInMillis
    }

    fun computeTriggerEpochWithGraceMs(
      targetTime: TargetTime,
      nowEpochMs: Long,
      graceWindowMs: Long = 60_000L,
      timeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
      val cal =
        Calendar.getInstance(timeZone).apply {
          timeInMillis = nowEpochMs
          set(Calendar.HOUR_OF_DAY, targetTime.hour.coerceIn(0, 23))
          set(Calendar.MINUTE, targetTime.minute.coerceIn(0, 59))
          set(Calendar.SECOND, targetTime.second.coerceIn(0, 59))
          set(Calendar.MILLISECOND, targetTime.centisecond.coerceIn(0, 99) * 10)
        }
      val todayTrigger = cal.timeInMillis
      if (todayTrigger > nowEpochMs) {
        return todayTrigger
      }
      if (nowEpochMs - todayTrigger <= graceWindowMs) {
        return nowEpochMs
      }
      cal.add(Calendar.DAY_OF_YEAR, 1)
      return cal.timeInMillis
    }

    fun formatCountdown(remainingMs: Long): String {
      val totalSeconds = ((remainingMs.coerceAtLeast(0L) + 500L) / 1000L)
      val hours = totalSeconds / 3600L
      val minutes = (totalSeconds % 3600L) / 60L
      val seconds = totalSeconds % 60L
      return buildString {
        if (hours > 0L) append("$hours ساعت ")
        if (minutes > 0L) append("$minutes دقیقه ")
        append("$seconds ثانیه")
      }.trim()
    }
  }
}
