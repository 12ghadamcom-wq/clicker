package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ClickerStatus
import com.example.ui.theme.CardSlate
import com.example.ui.theme.ScreenWhite
import com.example.ui.theme.TargetActiveBlue
import com.example.ui.theme.VazirmatnFontFamily
import com.example.ui.theme.WidgetDarkNavy
import com.example.ui.theme.WidgetGradientEnd
import com.example.ui.theme.WidgetGradientStart

@Composable
fun BoxScope.DockedSideWidget(
  isExpanded: Boolean,
  status: ClickerStatus,
  onHandleClick: () -> Unit,
  onAddTargetClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val handleDesc = stringResource(R.string.cd_side_widget_handle)
  val addTargetDesc = stringResource(R.string.cd_side_widget_add_target)

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    AnimatedContent(
      targetState = isExpanded,
      transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(150)) },
      modifier = modifier.align(Alignment.BottomEnd).navigationBarsPadding(),
      label = "side_widget_transition",
    ) { expanded ->
      if (!expanded) {
        Box(
          modifier =
            Modifier.padding(bottom = 112.dp)
              .size(width = 48.dp, height = 128.dp)
              .testTag("side_widget_handle")
              .semantics { contentDescription = handleDesc }
              .clickable(role = Role.Button, onClick = onHandleClick),
          contentAlignment = Alignment.CenterEnd,
        ) {
          Box(
            modifier =
              Modifier.width(26.dp)
                .height(128.dp)
                .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                .background(WidgetDarkNavy),
            contentAlignment = Alignment.Center,
          ) {
            if (status != ClickerStatus.IDLE) {
              val pulseTransition = rememberInfiniteTransition(label = "active_dot")
              val alpha by
                pulseTransition.animateFloat(
                  initialValue = 0.35f,
                  targetValue = 1f,
                  animationSpec =
                    infiniteRepeatable(
                      animation = tween(durationMillis = 500),
                      repeatMode = RepeatMode.Reverse,
                    ),
                  label = "active_dot_alpha",
                )
              Box(
                modifier =
                  Modifier.size(10.dp)
                    .alpha(alpha)
                    .clip(CircleShape)
                    .background(TargetActiveBlue)
              )
            }
          }
        }
      } else {
        val barShape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
        Row(
          modifier =
            Modifier.padding(start = 24.dp, bottom = 72.dp)
              .fillMaxWidth()
              .widthIn(max = 520.dp)
              .height(118.dp)
              .clip(barShape)
              .background(
                brush = Brush.horizontalGradient(listOf(WidgetGradientStart, WidgetGradientEnd))
              )
              .padding(horizontal = 24.dp)
              .testTag("side_widget_expanded"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Box(
            modifier =
              Modifier.size(72.dp)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(16.dp))
                .testTag("widget_add_target_button")
                .clickable(role = Role.Button, onClick = onAddTargetClick),
            contentAlignment = Alignment.Center,
          ) {
            BoldPlusSymbol(
              color = CardSlate,
              size = 54.dp,
              strokeWidth = 14.dp,
              roundedEnds = false,
              contentDescriptionText = addTargetDesc,
            )
          }

          Text(
            text = stringResource(R.string.widget_expanded_instruction),
            modifier = Modifier.weight(1f).padding(start = 16.dp),
            style =
              TextStyle(
                fontFamily = VazirmatnFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 19.sp,
                lineHeight = 29.sp,
                color = ScreenWhite,
                textAlign = TextAlign.Center,
                textDirection = TextDirection.Rtl,
              ),
          )
        }
      }
    }
  }
}
