package com.example.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.AutoClickPreferences
import com.example.engine.PrecisionClickScheduler
import com.example.model.ClickerStatus
import kotlin.math.abs
import kotlin.math.hypot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FloatingOverlayController(
  private val context: Context,
  private val windowManager: WindowManager,
  private val windowType: Int,
  private val onArmTarget: (screenX: Float, screenY: Float) -> Unit,
  private val onStopRequested: () -> Unit,
) {
  private val prefs = AutoClickPreferences(context)
  private var scope: CoroutineScope? = null
  private var observeJob: Job? = null

  private var handleView: View? = null
  private var handleDotView: View? = null
  private var expandedBarView: View? = null
  private var crosshairView: CrosshairView? = null
  private var crosshairParams: WindowManager.LayoutParams? = null
  private var isTargetLocked = false

  fun show() {
    if (handleView != null || expandedBarView != null) return
    _isOverlayVisible.value = true

    val activeScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    scope = activeScope
    observeJob =
      activeScope.launch {
        launch {
          AutoClickAccessibilityService.status.collect { status ->
            updateHandleStatusDot(status)
            if (status == ClickerStatus.IDLE && isTargetLocked) {
              unlockCrosshair()
            }
          }
        }
        launch {
          AutoClickAccessibilityService.pulseToken.collect { token ->
            if (token > 0L) {
              crosshairView?.triggerPulse()
            }
          }
        }
      }

    showHandleView()
  }

  fun hide() {
    _isOverlayVisible.value = false
    observeJob?.cancel()
    observeJob = null
    scope?.cancel()
    scope = null
    isTargetLocked = false
    removeAllOverlayViews()
  }

  private fun showHandleView() {
    removeViewSafely(expandedBarView)
    expandedBarView = null
    if (handleView != null) return

    val widthPx = dp(26)
    val heightPx = dp(128)
    val radiusPx = dp(20).toFloat()

    val container =
      FrameLayout(context).apply {
        background =
          GradientDrawable().apply {
            setColor(Color.parseColor("#040717"))
            cornerRadii =
              floatArrayOf(radiusPx, radiusPx, 0f, 0f, 0f, 0f, radiusPx, radiusPx)
          }
        contentDescription = context.getString(R.string.cd_side_widget_handle)
        setOnClickListener {
          val currentStatus = AutoClickAccessibilityService.status.value
          if (currentStatus != ClickerStatus.IDLE) {
            onStopRequested()
            unlockCrosshair()
            Toast.makeText(
                context,
                context.getString(R.string.status_stopped),
                Toast.LENGTH_SHORT,
              )
              .show()
          } else {
            showExpandedBarView()
          }
        }
        setOnLongClickListener {
          onStopRequested()
          hide()
          true
        }
      }

    val dotSize = dp(10)
    val dot =
      View(context).apply {
        background =
          GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#2B4EFF"))
          }
        visibility =
          if (AutoClickAccessibilityService.status.value != ClickerStatus.IDLE) {
            View.VISIBLE
          } else {
            View.GONE
          }
      }
    container.addView(dot, FrameLayout.LayoutParams(dotSize, dotSize, Gravity.CENTER))

    val params =
      WindowManager.LayoutParams(
        widthPx,
        heightPx,
        windowType,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
      ).apply {
        gravity = Gravity.BOTTOM or Gravity.RIGHT
        x = 0
        y = dp(112)
      }

    handleView = container
    handleDotView = dot
    windowManager.addView(container, params)
  }

  private fun showExpandedBarView() {
    removeViewSafely(handleView)
    handleView = null
    handleDotView = null
    if (expandedBarView != null) return

    val displayMetrics = context.resources.displayMetrics
    val barWidth = (displayMetrics.widthPixels - dp(24)).coerceAtMost(dp(520))
    val barHeight = dp(118)
    val radiusPx = dp(24).toFloat()

    val bar =
      LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        setPadding(dp(24), 0, dp(24), 0)
        background =
          GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#02040D"), Color.parseColor("#192096")),
          ).apply {
            cornerRadii =
              floatArrayOf(radiusPx, radiusPx, 0f, 0f, 0f, 0f, radiusPx, radiusPx)
          }
        setOnClickListener { showHandleView() }
      }

    val plusButton =
      PlusIconView(context).apply {
        contentDescription = context.getString(R.string.cd_side_widget_add_target)
        setOnClickListener {
          showHandleView()
          showOrUnlockCrosshair()
          Toast.makeText(
              context,
              context.getString(R.string.toast_double_tap_hint),
              Toast.LENGTH_SHORT,
            )
            .show()
        }
      }
    bar.addView(plusButton, LinearLayout.LayoutParams(dp(64), dp(64)))

    val vazirTypeface = ResourcesCompat.getFont(context, R.font.vazirmatn)
    val label =
      TextView(context).apply {
        text = context.getString(R.string.widget_expanded_instruction)
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
        gravity = Gravity.CENTER
        textDirection = View.TEXT_DIRECTION_RTL
        typeface = vazirTypeface
        setLineSpacing(dp(4).toFloat(), 1.0f)
      }
    val labelParams =
      LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
        marginStart = dp(16)
      }
    bar.addView(label, labelParams)

    val params =
      WindowManager.LayoutParams(
        barWidth,
        barHeight,
        windowType,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
      ).apply {
        gravity = Gravity.BOTTOM or Gravity.RIGHT
        x = 0
        y = dp(72)
      }

    expandedBarView = bar
    windowManager.addView(bar, params)
  }

  private fun showOrUnlockCrosshair() {
    if (crosshairView != null) {
      unlockCrosshair()
      return
    }

    val sizePx = dp(60)
    val displayMetrics = context.resources.displayMetrics
    val (_, savedX, savedY) = prefs.loadTargetPoint()
    val startX =
      if (savedX > 0f) (savedX.toInt() - sizePx / 2).coerceIn(0, displayMetrics.widthPixels - sizePx)
      else (displayMetrics.widthPixels - sizePx) / 2
    val startY =
      if (savedY > 0f) (savedY.toInt() - sizePx / 2).coerceIn(0, displayMetrics.heightPixels - sizePx)
      else (displayMetrics.heightPixels - sizePx) / 2

    val marker = CrosshairView(context)
    val params =
      WindowManager.LayoutParams(
        sizePx,
        sizePx,
        windowType,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
      ).apply {
        gravity = Gravity.TOP or Gravity.LEFT
        x = startX
        y = startY
      }

    val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    var downRawX = 0f
    var downRawY = 0f
    var initialParamX = 0
    var initialParamY = 0
    var isDragging = false
    var lastTapUpUptimeMs = 0L
    var lastTapRawX = 0f
    var lastTapRawY = 0f

    marker.setOnTouchListener { v, event ->
      if (isTargetLocked) return@setOnTouchListener false
      when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          downRawX = event.rawX
          downRawY = event.rawY
          initialParamX = params.x
          initialParamY = params.y
          isDragging = false
          true
        }
        MotionEvent.ACTION_MOVE -> {
          val dx = event.rawX - downRawX
          val dy = event.rawY - downRawY
          if (!isDragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
            isDragging = true
          }
          if (isDragging) {
            params.x = (initialParamX + dx.toInt()).coerceIn(0, displayMetrics.widthPixels - sizePx)
            params.y =
              (initialParamY + dy.toInt()).coerceIn(0, displayMetrics.heightPixels - sizePx)
            if (v.isAttachedToWindow) {
              windowManager.updateViewLayout(v, params)
            }
          }
          true
        }
        MotionEvent.ACTION_UP -> {
          if (!isDragging) {
            val nowUptime = SystemClock.uptimeMillis()
            val dt = nowUptime - lastTapUpUptimeMs
            val dist = hypot(event.rawX - lastTapRawX, event.rawY - lastTapRawY)
            if (dt in 1L..450L && dist <= touchSlop * 4f) {
              lastTapUpUptimeMs = 0L
              lockAndRegisterTarget(marker)
            } else {
              lastTapUpUptimeMs = nowUptime
              lastTapRawX = event.rawX
              lastTapRawY = event.rawY
            }
          }
          true
        }
        else -> true
      }
    }

    crosshairView = marker
    crosshairParams = params
    isTargetLocked = false
    windowManager.addView(marker, params)
  }

  private fun lockAndRegisterTarget(marker: CrosshairView) {
    val loc = IntArray(2)
    marker.getLocationOnScreen(loc)
    val screenX = loc[0] + marker.width / 2f
    val screenY = loc[1] + marker.height / 2f
    prefs.saveTargetPoint(true, screenX, screenY)

    isTargetLocked = true
    marker.setLocked(true)
    crosshairParams?.let { params ->
      params.flags =
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
      if (marker.isAttachedToWindow) {
        windowManager.updateViewLayout(marker, params)
      }
    }

    onArmTarget(screenX, screenY)

    val targetTime = prefs.loadTargetTime()
    val nowMs = System.currentTimeMillis()
    val triggerMs = PrecisionClickScheduler.computeTriggerEpochWithGraceMs(targetTime, nowMs)
    val remainingMs = (triggerMs - nowMs).coerceAtLeast(0L)
    val message =
      if (remainingMs <= 500L) {
        context.getString(R.string.toast_armed_immediate)
      } else {
        context.getString(
          R.string.toast_armed_countdown,
          PrecisionClickScheduler.formatCountdown(remainingMs),
        )
      }
    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
  }

  private fun unlockCrosshair() {
    isTargetLocked = false
    val marker = crosshairView ?: return
    marker.setLocked(false)
    crosshairParams?.let { params ->
      params.flags =
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
      if (marker.isAttachedToWindow) {
        windowManager.updateViewLayout(marker, params)
      }
    }
  }

  private fun updateHandleStatusDot(status: ClickerStatus) {
    handleDotView?.visibility =
      if (status != ClickerStatus.IDLE) View.VISIBLE else View.GONE
  }

  private fun removeAllOverlayViews() {
    removeViewSafely(handleView)
    removeViewSafely(expandedBarView)
    removeViewSafely(crosshairView)
    handleView = null
    handleDotView = null
    expandedBarView = null
    crosshairView = null
    crosshairParams = null
  }

  private fun removeViewSafely(view: View?) {
    if (view != null && view.isAttachedToWindow) {
      try {
        windowManager.removeViewImmediate(view)
      } catch (_: IllegalArgumentException) {
        // Ignore if already detached
      }
    }
  }

  private fun dp(value: Int): Int =
    TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        context.resources.displayMetrics,
      )
      .toInt()

  private class PlusIconView(context: Context) : View(context) {
    private val paint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CBD2DA")
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.BUTT
        strokeWidth =
          TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            13f,
            context.resources.displayMetrics,
          )
      }

    override fun onDraw(canvas: Canvas) {
      super.onDraw(canvas)
      val cx = width / 2f
      val cy = height / 2f
      val half = minOf(width, height) * 0.38f
      canvas.drawLine(cx - half, cy, cx + half, cy, paint)
      canvas.drawLine(cx, cy - half, cx, cy + half, paint)
    }
  }

  private class CrosshairView(context: Context) : View(context) {
    private val density = context.resources.displayMetrics.density
    private var pulseAlpha = 0

    private val strokePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
        color = Color.parseColor("#192096")
      }
    private val fillPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#24192096")
      }
    private val dotPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#192096")
      }
    private val pulsePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#2B4EFF")
      }

    fun setLocked(isLocked: Boolean) {
      val activeColor =
        if (isLocked) Color.parseColor("#2B4EFF") else Color.parseColor("#192096")
      strokePaint.color = activeColor
      dotPaint.color = activeColor
      fillPaint.color =
        if (isLocked) Color.parseColor("#282B4EFF") else Color.parseColor("#24192096")
      invalidate()
    }

    fun triggerPulse() {
      pulseAlpha = 140
      invalidate()
      postDelayed(
        {
          pulseAlpha = 0
          invalidate()
        },
        60L,
      )
    }

    override fun onDraw(canvas: Canvas) {
      super.onDraw(canvas)
      val cx = width / 2f
      val cy = height / 2f
      val radius = minOf(width, height) * 0.34f
      val tick = 6.5f * density

      if (pulseAlpha > 0) {
        pulsePaint.alpha = pulseAlpha
        canvas.drawCircle(cx, cy, radius * 1.28f, pulsePaint)
      }

      canvas.drawCircle(cx, cy, radius, fillPaint)
      canvas.drawCircle(cx, cy, radius, strokePaint)

      canvas.drawLine(cx - radius - tick, cy, cx - radius + tick * 0.45f, cy, strokePaint)
      canvas.drawLine(cx + radius - tick * 0.45f, cy, cx + radius + tick, cy, strokePaint)
      canvas.drawLine(cx, cy - radius - tick, cx, cy - radius + tick * 0.45f, strokePaint)
      canvas.drawLine(cx, cy + radius - tick * 0.45f, cx, cy + radius + tick, strokePaint)

      canvas.drawCircle(cx, cy, 3.5f * density, dotPaint)
    }
  }

  companion object {
    private val _isOverlayVisible = MutableStateFlow(false)
    val isOverlayVisible: StateFlow<Boolean> = _isOverlayVisible.asStateFlow()
  }
}
