package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val AutoClickColorScheme =
  lightColorScheme(
    primary = WidgetGradientEnd,
    onPrimary = ScreenWhite,
    primaryContainer = CardSlate,
    onPrimaryContainer = InkBlack,
    secondary = WidgetDarkNavy,
    onSecondary = ScreenWhite,
    secondaryContainer = CardSlate,
    onSecondaryContainer = InkBlack,
    background = ScreenWhite,
    onBackground = InkBlack,
    surface = ScreenWhite,
    onSurface = InkBlack,
    surfaceVariant = CardSlate,
    onSurfaceVariant = InkBlack,
    error = ErrorRed,
    onError = ScreenWhite,
  )

@Composable
fun AutoClickTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = AutoClickColorScheme,
    typography = AppTypography,
    content = content,
  )
}
