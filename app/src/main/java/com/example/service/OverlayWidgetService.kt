package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.util.TypedValue
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.res.ResourcesCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AutoClickPreferences
import com.example.model.ClickerStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class OverlayWidgetService : Service() {

  private lateinit var windowManager: WindowManager
  private lateinit var prefs: AutoClickPreferences
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private var handleView: View? = null
  private var handleDotView: View? = null
  private var expandedBarView: View? = null
  private var crosshairView: CrosshairView? = null
  private var crosshairParams: WindowManager.LayoutParams? = null
  private var isTargetLocked = false

  override fun onCreate() {
    super.onCreate()
    windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    prefs = AutoClickPreferences(this)
    _isRunning.value = true

    createNotificationChannel()
    startForegroundWithType(buildNotification(ClickerStatus.IDLE))
    showHandleView()

    serviceScope.launch {
      AutoClickAccessibilityService.status.collect { status ->
        updateHandleStatusDot(status)
        if (status == ClickerStatus.IDLE && isTargetLocked) {
          unlockCrosshair()
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(status))
      }
    }

    serviceScope.launch {
      AutoClickAccessibilityService.pulseToken.collect { token ->
        if (token > 0L) {
          crosshairView?.triggerPulse()
        }
      }
    }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP_CLICKING -> {
        AutoClickAccessibilityService.instance?.stop()
        unlockCrosshair()
        Toast.makeText(this, getString(R.string.status_stopped), Toast.LENGTH_SHORT).show()
      }
      ACTION_CLOSE_WIDGET -> {
        AutoClickAccessibilityService.instance?.stop()
        stopSelf()
      }
    }
    return START_STICKY
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onDestroy() {
    _isRunning.value = false
    serviceScope.cancel()
    removeAllOverlayViews()
    super.onDestroy()
  }

  private fun overlayWindowType(): Int =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    } else {
      @Suppress("DEPRECATION")
      WindowManager.LayoutParams.TYPE_PHONE
    }

  private fun showHandleView() {
    removeViewSafely(expandedBarView)
    expandedBarView = null
    if (handleView != null) return

    val widthPx = dp(26)
    val heightPx = dp(128)
    val radiusPx = dp(20).toFloat()

    val container =
      FrameLayout(this).apply {
        background =
          GradientDrawable().apply {
            setColor(Color.parseColor("#040717"))
            cornerRadii =
              floatArrayOf(radiusPx, radiusPx, 0f, 0f, 0f, 0f, radiusPx, radiusPx)
          }
        contentDescription = getString(R.string.cd_side_widget_handle)
        setOnClickListener {
          val currentStatus = AutoClickAccessibilityService.status.value
          if (currentStatus != ClickerStatus.IDLE) {
            AutoClickAccessibilityService.instance?.stop()
            unlockCrosshair()
            Toast.makeText(
                this@OverlayWidgetService,
                getString(R.string.status_stopped),
                Toast.LENGTH_SHORT,
              )
              .show()
          } else {
            showExpandedBarView()
          }
        }
      }

    val dotSize = dp(10)
    val dot =
      View(this).apply {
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
    val dotParams = FrameLayout.LayoutParams(dotSize, dotSize, Gravity.CENTER)
    container.addView(dot, dotParams)

    val params =
      WindowManager.LayoutParams(
        widthPx,
        heightPx,
        overlayWindowType(),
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

    val displayMetrics = resources.displayMetrics
    val barWidth = (displayMetrics.widthPixels - dp(24)).coerceAtMost(dp(520))
    val barHeight = dp(118)
    val radiusPx = dp(24).toFloat()

    val bar =
      LinearLayout(this).apply {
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
      PlusIconView(this).apply {
        contentDescription = getString(R.string.cd_side_widget_add_target)
        setOnClickListener {
          showHandleView()
          showOrUnlockCrosshair()
          Toast.makeText(
              this@OverlayWidgetService,
              getString(R.string.toast_double_tap_hint),
              Toast.LENGTH_SHORT,
            )
            .show()
        }
      }
    val plusParams = LinearLayout.LayoutParams(dp(64), dp(64))
    bar.addView(plusButton, plusParams)

    val vazirTypeface = ResourcesCompat.getFont(this, R.font.vazirmatn)
    val label =
      TextView(this).apply {
        text = getString(R.string.widget_expanded_instruction)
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
        overlayWindowType(),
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

    val sizePx = dp(56)
    val displayMetrics = resources.displayMetrics
    val (_, savedX, savedY) = prefs.loadTargetPoint()
    val startX =
      if (savedX > 0f) (savedX.toInt() - sizePx / 2).coerceIn(0, displayMetrics.widthPixels - sizePx)
      else (displayMetrics.widthPixels - sizePx) / 2
    val startY =
      if (savedY > 0f) (savedY.toInt() - sizePx / 2).coerceIn(0, displayMetrics.heightPixels - sizePx)
      else (displayMetrics.heightPixels - sizePx) / 2

    val marker = CrosshairView(this)
    val params =
      WindowManager.LayoutParams(
        sizePx,
        sizePx,
        overlayWindowType(),
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
      ).apply {
        gravity = Gravity.TOP or Gravity.LEFT
        x = startX
        y = startY
      }

    val doubleTapDetector =
      GestureDetector(
        this,
        object : GestureDetector.SimpleOnGestureListener() {
          override fun onDoubleTap(e: MotionEvent): Boolean {
            registerTargetAndArm(marker)
            return true
          }
        },
      )

    val touchSlop = android.view.ViewConfiguration.get(this).scaledTouchSlop
    var lastRawX = 0f
    var lastRawY = 0f
    var initialParamX = 0
    var initialParamY = 0
    var isDragging = false
    marker.setOnTouchListener { v, event ->
      if (isTargetLocked) return@setOnTouchListener false
      doubleTapDetector.onTouchEvent(event)
      if (isTargetLocked) return@setOnTouchListener true
      when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          lastRawX = event.rawX
          lastRawY = event.rawY
          initialParamX = params.x
          initialParamY = params.y
          isDragging = false
          true
        }
        MotionEvent.ACTION_MOVE -> {
          val dx = event.rawX - lastRawX
          val dy = event.rawY - lastRawY
          if (!isDragging && (kotlin.math.abs(dx) > touchSlop || kotlin.math.abs(dy) > touchSlop)) {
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
        else -> true
      }
    }

    crosshairView = marker
    crosshairParams = params
    isTargetLocked = false
    windowManager.addView(marker, params)
  }

  private fun registerTargetAndArm(marker: CrosshairView) {
    val accessibility = AutoClickAccessibilityService.instance
    if (accessibility == null) {
      Toast.makeText(this, getString(R.string.toast_accessibility_missing), Toast.LENGTH_LONG)
        .show()
      return
    }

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

    val targetTime = prefs.loadTargetTime()
    val intervalMs = prefs.loadIntervalMs()
    val clickLimit = prefs.loadClickLimit()
    accessibility.arm(targetTime, intervalMs, clickLimit, screenX, screenY)
    Toast.makeText(
        this,
        getString(R.string.status_armed, targetTime.formatHmsCs()),
        Toast.LENGTH_SHORT,
      )
      .show()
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

  private fun startForegroundWithType(notification: Notification) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      startForeground(
        NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
      )
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
          CHANNEL_ID,
          getString(R.string.fgs_channel_name),
          NotificationManager.IMPORTANCE_LOW,
        )
      val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      nm.createNotificationChannel(channel)
    }
  }

  private fun buildNotification(status: ClickerStatus): Notification {
    val openIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val stopIntent =
      PendingIntent.getService(
        this,
        1,
        Intent(this, OverlayWidgetService::class.java).setAction(ACTION_STOP_CLICKING),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val closeIntent =
      PendingIntent.getService(
        this,
        2,
        Intent(this, OverlayWidgetService::class.java).setAction(ACTION_CLOSE_WIDGET),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val contentText =
      when (status) {
        ClickerStatus.IDLE -> getString(R.string.fgs_notification_idle)
        ClickerStatus.ARMED ->
          getString(R.string.fgs_notification_armed, prefs.loadTargetTime().formatHmsCs())
        ClickerStatus.CLICKING -> getString(R.string.fgs_notification_clicking)
      }

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher_round)
      .setContentTitle(getString(R.string.fgs_notification_title))
      .setContentText(contentText)
      .setOngoing(true)
      .setContentIntent(openIntent)
      .addAction(0, getString(R.string.fgs_action_stop), stopIntent)
      .addAction(0, getString(R.string.fgs_action_close), closeIntent)
      .build()
  }

  private fun dp(value: Int): Int =
    TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics,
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
    private var locked = false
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
      locked = isLocked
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
    private const val CHANNEL_ID = "auto_click_overlay_channel"
    private const val NOTIFICATION_ID = 4101
    const val ACTION_STOP_CLICKING = "com.example.action.STOP_CLICKING"
    const val ACTION_CLOSE_WIDGET = "com.example.action.CLOSE_WIDGET"

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    fun start(context: Context) {
      val intent = Intent(context, OverlayWidgetService::class.java)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }
  }
}
