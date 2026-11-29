package com.example.model

import java.util.Locale

enum class AppScreen {
  HOME,
  MENU,
  INTERVAL,
  TIME,
  LOCATION,
}

enum class ClickerStatus {
  IDLE,
  ARMED,
  CLICKING,
}

data class TargetTime(
  val hour: Int = 0,
  val minute: Int = 0,
  val second: Int = 0,
  val centisecond: Int = 0,
) {
  fun formatHmsCs(): String =
    String.format(Locale.US, "%02d:%02d:%02d:%02d", hour, minute, second, centisecond)
}

data class AutoClickUiState(
  val currentScreen: AppScreen = AppScreen.HOME,
  val intervalMs: Long = 10L,
  val clickLimit: Int = 5,
  val targetTime: TargetTime = TargetTime(),
  val isWidgetExpanded: Boolean = false,
  val hasTargetPoint: Boolean = false,
  val targetX: Float = 0f,
  val targetY: Float = 0f,
  val status: ClickerStatus = ClickerStatus.IDLE,
  val clickCount: Long = 0L,
  val remainingMillis: Long = 0L,
  val lastClickPulseToken: Long = 0L,
  val showIntervalDialog: Boolean = false,
  val showClickCountDialog: Boolean = false,
  val showTimeDialog: Boolean = false,
  val showPermissionDialog: Boolean = false,
  val snackbarMessage: String? = null,
)
