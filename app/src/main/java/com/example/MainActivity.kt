package com.example

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppScreen
import com.example.service.AutoClickAccessibilityService
import com.example.service.FloatingOverlayController
import com.example.service.OverlayWidgetService
import com.example.ui.AutoClickViewModel
import com.example.ui.components.ClickCountInputDialog
import com.example.ui.components.DockedSideWidget
import com.example.ui.components.ExactTimeInputDialog
import com.example.ui.components.IntervalInputDialog
import com.example.ui.components.PermissionSetupDialog
import com.example.ui.components.TargetCrosshairOverlay
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IntervalScreen
import com.example.ui.screens.LocationScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.TimeScreen
import com.example.ui.theme.AutoClickTheme
import com.example.ui.theme.ScreenWhite

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(ScreenWhite.toArgb(), ScreenWhite.toArgb()),
      navigationBarStyle = SystemBarStyle.light(ScreenWhite.toArgb(), ScreenWhite.toArgb()),
    )
    setContent {
      AutoClickTheme {
        AutoClickApp()
      }
    }
  }
}

@Composable
fun AutoClickApp(viewModel: AutoClickViewModel = viewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val isOverlayServiceRunning by OverlayWidgetService.isRunning.collectAsStateWithLifecycle()
  val isAccessibilityOverlayVisible by
    FloatingOverlayController.isOverlayVisible.collectAsStateWithLifecycle()
  val isAccessibilityConnected by
    AutoClickAccessibilityService.isServiceConnected.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val snackbarHostState = remember { SnackbarHostState() }

  var accessibilityGranted by remember {
    mutableStateOf(AutoClickAccessibilityService.isServiceRunning())
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        accessibilityGranted = AutoClickAccessibilityService.isServiceRunning()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(isAccessibilityConnected) {
    accessibilityGranted = isAccessibilityConnected || AutoClickAccessibilityService.isServiceRunning()
  }

  LaunchedEffect(uiState.snackbarMessage) {
    val msg = uiState.snackbarMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.consumeSnackbarMessage()
  }

  val isSystemOverlayActive = isOverlayServiceRunning || isAccessibilityOverlayVisible

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().background(ScreenWhite),
    ) {
      val density = LocalDensity.current
      val widthPx = with(density) { maxWidth.toPx() }
      val heightPx = with(density) { maxHeight.toPx() }

      AnimatedContent(
        targetState = uiState.currentScreen,
        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(150)) },
        modifier = Modifier.fillMaxSize(),
        label = "screen_transition",
      ) { screen ->
        when (screen) {
          AppScreen.HOME ->
            HomeScreen(
              onStartClick = { viewModel.navigateTo(AppScreen.MENU) },
            )
          AppScreen.MENU ->
            MenuScreen(
              onBack = { viewModel.navigateBack() },
              onIntervalClick = { viewModel.navigateTo(AppScreen.INTERVAL) },
              onTimeClick = { viewModel.navigateTo(AppScreen.TIME) },
              onLocationClick = { viewModel.navigateTo(AppScreen.LOCATION) },
            )
          AppScreen.INTERVAL ->
            IntervalScreen(
              intervalMs = uiState.intervalMs,
              clickLimit = uiState.clickLimit,
              onBack = { viewModel.navigateBack() },
              onEditInterval = { viewModel.openIntervalDialog() },
              onEditClickCount = { viewModel.openClickCountDialog() },
              onNextClick = { viewModel.navigateTo(AppScreen.TIME) },
            )
          AppScreen.TIME ->
            TimeScreen(
              targetTime = uiState.targetTime,
              onBack = { viewModel.navigateBack() },
              onEditTime = { viewModel.openTimeDialog() },
              onNextClick = { viewModel.navigateTo(AppScreen.LOCATION) },
            )
          AppScreen.LOCATION ->
            LocationScreen(
              onBack = { viewModel.navigateBack() },
              onNextClick = {
                accessibilityGranted = AutoClickAccessibilityService.isServiceRunning()
                viewModel.onLocationNextPressed(context)
              },
            )
        }
      }

      if (uiState.currentScreen != AppScreen.HOME && !isSystemOverlayActive) {
        if (uiState.hasTargetPoint) {
          TargetCrosshairOverlay(
            targetX = uiState.targetX,
            targetY = uiState.targetY,
            containerWidthPx = widthPx,
            containerHeightPx = heightPx,
            status = uiState.status,
            pulseToken = uiState.lastClickPulseToken,
            onDragTarget = { dx, dy -> viewModel.moveTargetPoint(dx, dy, widthPx, heightPx) },
          )
        }

        DockedSideWidget(
          isExpanded = uiState.isWidgetExpanded,
          status = uiState.status,
          onHandleClick = { viewModel.toggleWidgetExpanded() },
          onAddTargetClick = {
            viewModel.placeTargetFromWidget(
              defaultX = widthPx * 0.5f,
              defaultY = heightPx * 0.52f,
            )
          },
        )
      }

      Box(
        modifier =
          Modifier.align(Alignment.BottomStart)
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
      ) {
        SnackbarHost(hostState = snackbarHostState)
      }

      if (uiState.showIntervalDialog) {
        IntervalInputDialog(
          initialIntervalMs = uiState.intervalMs,
          onConfirm = { viewModel.updateIntervalMs(it) },
          onDismiss = { viewModel.dismissIntervalDialog() },
        )
      }

      if (uiState.showClickCountDialog) {
        ClickCountInputDialog(
          initialCount = uiState.clickLimit,
          onConfirm = { viewModel.updateClickLimit(it) },
          onDismiss = { viewModel.dismissClickCountDialog() },
        )
      }

      if (uiState.showTimeDialog) {
        ExactTimeInputDialog(
          initialTime = uiState.targetTime,
          onConfirm = { viewModel.updateTargetTime(it) },
          onDismiss = { viewModel.dismissTimeDialog() },
        )
      }

      if (uiState.showPermissionDialog) {
        PermissionSetupDialog(
          accessibilityGranted = accessibilityGranted,
          onRequestAccessibility = {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            context.startActivity(intent)
          },
          onContinueAndExit = { viewModel.launchFloatingWidgetAndExitApp(context) },
          onDismiss = { viewModel.dismissPermissionDialog() },
        )
      }
    }
  }
}
