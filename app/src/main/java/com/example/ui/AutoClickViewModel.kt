package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.View
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AutoClickPreferences
import com.example.engine.PrecisionClickScheduler
import com.example.model.AppScreen
import com.example.model.AutoClickUiState
import com.example.model.ClickerStatus
import com.example.model.TargetTime
import com.example.service.AutoClickAccessibilityService
import com.example.service.OverlayWidgetService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AutoClickViewModel(application: Application) : AndroidViewModel(application) {
  private val prefs = AutoClickPreferences(application)
  private val backStack = mutableListOf(AppScreen.HOME)

  private val _uiState =
    MutableStateFlow(
      run {
        val (hasPoint, x, y) = prefs.loadTargetPoint()
        AutoClickUiState(
          intervalMs = prefs.loadIntervalMs(),
          clickLimit = prefs.loadClickLimit(),
          targetTime = prefs.loadTargetTime(),
          hasTargetPoint = hasPoint,
          targetX = x,
          targetY = y,
        )
      }
    )
  val uiState: StateFlow<AutoClickUiState> = _uiState.asStateFlow()

  private val scheduler = PrecisionClickScheduler { status, clickCount, remainingMs, pulseToken ->
    _uiState.update {
      it.copy(
        status = status,
        clickCount = clickCount,
        remainingMillis = remainingMs,
        lastClickPulseToken = pulseToken,
      )
    }
  }

  init {
    viewModelScope.launch {
      AutoClickAccessibilityService.status.collect { serviceStatus ->
        _uiState.update { it.copy(status = serviceStatus) }
      }
    }
    viewModelScope.launch {
      AutoClickAccessibilityService.pulseToken.collect { token ->
        if (token > 0L) {
          _uiState.update { it.copy(lastClickPulseToken = token) }
        }
      }
    }
  }

  fun navigateTo(screen: AppScreen) {
    if (backStack.lastOrNull() != screen) {
      backStack.add(screen)
    }
    _uiState.update { it.copy(currentScreen = screen, isWidgetExpanded = false) }
  }

  fun navigateBack(): Boolean {
    if (backStack.size <= 1) return false
    backStack.removeAt(backStack.lastIndex)
    val previous = backStack.last()
    _uiState.update { it.copy(currentScreen = previous, isWidgetExpanded = false) }
    return true
  }

  fun toggleWidgetExpanded() {
    val state = _uiState.value
    if (state.status != ClickerStatus.IDLE) {
      stopAutoClick()
      return
    }
    _uiState.update { it.copy(isWidgetExpanded = !it.isWidgetExpanded) }
  }

  fun placeTargetFromWidget(defaultX: Float, defaultY: Float) {
    val current = _uiState.value
    val finalX = if (current.hasTargetPoint && current.targetX > 0f) current.targetX else defaultX
    val finalY = if (current.hasTargetPoint && current.targetY > 0f) current.targetY else defaultY
    prefs.saveTargetPoint(true, finalX, finalY)
    _uiState.update {
      it.copy(
        isWidgetExpanded = false,
        hasTargetPoint = true,
        targetX = finalX,
        targetY = finalY,
      )
    }
  }

  fun moveTargetPoint(dx: Float, dy: Float, maxWidth: Float, maxHeight: Float) {
    if (_uiState.value.status != ClickerStatus.IDLE) return
    _uiState.update { state ->
      val newX = (state.targetX + dx).coerceIn(24f, (maxWidth - 24f).coerceAtLeast(24f))
      val newY = (state.targetY + dy).coerceIn(24f, (maxHeight - 24f).coerceAtLeast(24f))
      prefs.saveTargetPoint(true, newX, newY)
      state.copy(hasTargetPoint = true, targetX = newX, targetY = newY)
    }
  }

  fun openIntervalDialog() {
    _uiState.update { it.copy(showIntervalDialog = true) }
  }

  fun dismissIntervalDialog() {
    _uiState.update { it.copy(showIntervalDialog = false) }
  }

  fun updateIntervalMs(ms: Long) {
    val clamped = ms.coerceAtLeast(1L)
    prefs.saveIntervalMs(clamped)
    _uiState.update { it.copy(intervalMs = clamped, showIntervalDialog = false) }
  }

  fun openClickCountDialog() {
    _uiState.update { it.copy(showClickCountDialog = true) }
  }

  fun dismissClickCountDialog() {
    _uiState.update { it.copy(showClickCountDialog = false) }
  }

  fun updateClickLimit(limit: Int) {
    val clamped = limit.coerceAtLeast(0)
    prefs.saveClickLimit(clamped)
    _uiState.update { it.copy(clickLimit = clamped, showClickCountDialog = false) }
  }

  fun openTimeDialog() {
    _uiState.update { it.copy(showTimeDialog = true) }
  }

  fun dismissTimeDialog() {
    _uiState.update { it.copy(showTimeDialog = false) }
  }

  fun updateTargetTime(time: TargetTime) {
    prefs.saveTargetTime(time)
    _uiState.update { it.copy(targetTime = time, showTimeDialog = false) }
  }

  fun onLocationNextPressed(context: Context) {
    if (AutoClickAccessibilityService.instance == null) {
      _uiState.update { it.copy(showPermissionDialog = true) }
      return
    }
    launchFloatingWidgetAndExitApp(context)
  }

  fun dismissPermissionDialog() {
    _uiState.update { it.copy(showPermissionDialog = false) }
  }

  fun launchFloatingWidgetAndExitApp(context: Context) {
    _uiState.update { it.copy(showPermissionDialog = false, isWidgetExpanded = false) }
    val accessibility = AutoClickAccessibilityService.instance
    if (accessibility != null) {
      accessibility.showFloatingOverlay()
    } else {
      OverlayWidgetService.start(context)
    }
    val homeIntent =
      Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_HOME)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
    context.startActivity(homeIntent)
  }

  fun startInAppScheduleFallback(decorView: View?) {
    val state = _uiState.value
    if (state.status != ClickerStatus.IDLE) {
      stopAutoClick()
      return
    }
    if (!state.hasTargetPoint) {
      _uiState.update {
        it.copy(
          isWidgetExpanded = true,
          snackbarMessage = getApplication<Application>().getString(R.string.status_select_location_first),
        )
      }
      return
    }
    scheduler.arm(
      targetTime = state.targetTime,
      intervalMs = state.intervalMs,
      clickLimit = state.clickLimit,
      x = state.targetX,
      y = state.targetY,
      decorView = decorView,
    )
  }

  fun stopAutoClick() {
    scheduler.stop()
    AutoClickAccessibilityService.instance?.stop()
    _uiState.update {
      it.copy(snackbarMessage = getApplication<Application>().getString(R.string.status_stopped))
    }
  }

  fun consumeSnackbarMessage() {
    _uiState.update { it.copy(snackbarMessage = null) }
  }

  override fun onCleared() {
    super.onCleared()
    scheduler.stop()
  }
}
