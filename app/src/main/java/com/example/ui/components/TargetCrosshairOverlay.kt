package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ClickerStatus
import com.example.ui.theme.TargetActiveBlue
import com.example.ui.theme.WidgetGradientEnd
import kotlin.math.roundToInt

@Composable
fun TargetCrosshairOverlay(
  targetX: Float,
  targetY: Float,
  containerWidthPx: Float,
  containerHeightPx: Float,
  status: ClickerStatus,
  pulseToken: Long,
  onDragTarget: (dx: Float, dy: Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val markerSizeDp = 52.dp
  val markerSizePx = with(density) { markerSizeDp.toPx() }
  val halfSizePx = markerSizePx / 2f

  val pulseAnim = remember { Animatable(0f) }
  LaunchedEffect(pulseToken) {
    if (pulseToken > 0L) {
      pulseAnim.snapTo(1f)
      pulseAnim.animateTo(0f, animationSpec = tween(durationMillis = 120))
    }
  }

  val markerColor = if (status == ClickerStatus.IDLE) WidgetGradientEnd else TargetActiveBlue
  val cdText = stringResource(R.string.cd_target_crosshair)

  val dragModifier =
    if (status == ClickerStatus.IDLE) {
      Modifier.pointerInput(containerWidthPx, containerHeightPx) {
        detectDragGestures { change, dragAmount ->
          change.consume()
          onDragTarget(dragAmount.x, dragAmount.y)
        }
      }
    } else {
      Modifier
    }

  Box(
    modifier =
      modifier
        .offset {
          IntOffset(
            x = (targetX - halfSizePx).roundToInt(),
            y = (targetY - halfSizePx).roundToInt(),
          )
        }
        .size(markerSizeDp)
        .testTag("target_crosshair")
        .semantics { contentDescription = cdText }
        .then(dragModifier)
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val baseRadius = size.minDimension * 0.34f
      val pulseProgress = pulseAnim.value

      if (pulseProgress > 0f) {
        drawCircle(
          color = markerColor.copy(alpha = 0.35f * pulseProgress),
          radius = baseRadius + (size.minDimension * 0.22f * (1f - pulseProgress)),
          center = center,
        )
      }

      drawCircle(
        color = markerColor.copy(alpha = 0.14f),
        radius = baseRadius,
        center = center,
      )
      drawCircle(
        color = markerColor,
        radius = baseRadius,
        center = center,
        style = Stroke(width = 2.5.dp.toPx()),
      )

      val tick = 7.dp.toPx()
      drawLine(
        color = markerColor,
        start = Offset(center.x - baseRadius - tick, center.y),
        end = Offset(center.x - baseRadius + tick * 0.45f, center.y),
        strokeWidth = 2.dp.toPx(),
      )
      drawLine(
        color = markerColor,
        start = Offset(center.x + baseRadius - tick * 0.45f, center.y),
        end = Offset(center.x + baseRadius + tick, center.y),
        strokeWidth = 2.dp.toPx(),
      )
      drawLine(
        color = markerColor,
        start = Offset(center.x, center.y - baseRadius - tick),
        end = Offset(center.x, center.y - baseRadius + tick * 0.45f),
        strokeWidth = 2.dp.toPx(),
      )
      drawLine(
        color = markerColor,
        start = Offset(center.x, center.y + baseRadius - tick * 0.45f),
        end = Offset(center.x, center.y + baseRadius + tick),
        strokeWidth = 2.dp.toPx(),
      )

      drawCircle(
        color = markerColor,
        radius = 3.5.dp.toPx(),
        center = center,
      )
    }
  }
}
