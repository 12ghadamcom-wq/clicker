package com.example.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CardSlate
import com.example.ui.theme.InkBlack
import com.example.ui.theme.VazirmatnFontFamily

@Composable
fun BismillahHeader(modifier: Modifier = Modifier) {
  Text(
    text = stringResource(R.string.header_bismillah),
    modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
    style =
      TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 19.sp,
        lineHeight = 28.sp,
        color = InkBlack,
        textAlign = TextAlign.Center,
        textDirection = TextDirection.Rtl,
      ),
  )
}

@Composable
fun ScreenTitleText(
  text: String,
  modifier: Modifier = Modifier,
  fontSize: TextUnit = 28.sp,
) {
  Text(
    text = text,
    modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp),
    style =
      TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = fontSize,
        lineHeight = (fontSize.value * 1.42f).sp,
        color = InkBlack,
        textAlign = TextAlign.Center,
        textDirection = TextDirection.Rtl,
      ),
  )
}

@Composable
fun SlateRoundedContainer(
  modifier: Modifier = Modifier,
  height: Dp = 100.dp,
  cornerRadius: Dp = 26.dp,
  onClick: (() -> Unit)? = null,
  tag: String? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  val baseModifier =
    modifier
      .fillMaxWidth()
      .widthIn(max = 460.dp)
      .padding(horizontal = 28.dp)
      .height(height)
      .clip(shape)
      .background(CardSlate)
      .let { m -> if (tag != null) m.testTag(tag) else m }
      .let { m ->
        if (onClick != null) {
          m.minimumInteractiveComponentSize().clickable(role = Role.Button, onClick = onClick)
        } else {
          m
        }
      }

  Box(modifier = baseModifier, contentAlignment = Alignment.Center, content = content)
}

@Composable
fun BottomNavigationButtons(
  onPreviousClick: () -> Unit,
  onNextClick: () -> Unit,
  modifier: Modifier = Modifier,
  previousTag: String = "previous_button",
  nextTag: String = "next_button",
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .widthIn(max = 460.dp)
        .navigationBarsPadding()
        .padding(start = 28.dp, end = 28.dp, bottom = 22.dp),
    horizontalArrangement = Arrangement.spacedBy(20.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    ActionPillButton(
      label = stringResource(R.string.action_previous),
      onClick = onPreviousClick,
      tag = previousTag,
      modifier = Modifier.weight(1f),
    )
    ActionPillButton(
      label = stringResource(R.string.action_next),
      onClick = onNextClick,
      tag = nextTag,
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun ActionPillButton(
  label: String,
  onClick: () -> Unit,
  tag: String,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .height(70.dp)
        .clip(RoundedCornerShape(22.dp))
        .background(CardSlate)
        .minimumInteractiveComponentSize()
        .testTag(tag)
        .clickable(role = Role.Button, onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style =
        LocalTextStyle.current.copy(
          fontFamily = VazirmatnFontFamily,
          fontWeight = FontWeight.Normal,
          fontSize = 25.sp,
          color = InkBlack,
          textAlign = TextAlign.Center,
          textDirection = TextDirection.Rtl,
        ),
    )
  }
}

@Composable
fun BoldPlusSymbol(
  color: Color,
  size: Dp,
  strokeWidth: Dp,
  roundedEnds: Boolean,
  contentDescriptionText: String?,
  modifier: Modifier = Modifier,
) {
  val cap = if (roundedEnds) StrokeCap.Round else StrokeCap.Butt
  Canvas(
    modifier =
      modifier
        .size(size)
        .let { m ->
          if (contentDescriptionText != null) {
            m.semantics { contentDescription = contentDescriptionText }
          } else {
            m
          }
        }
  ) {
    val strokePx = strokeWidth.toPx()
    val halfW = this.size.width / 2f
    val halfH = this.size.height / 2f
    val inset = if (roundedEnds) strokePx / 2f else 0f

    drawLine(
      color = color,
      start = Offset(inset, halfH),
      end = Offset(this.size.width - inset, halfH),
      strokeWidth = strokePx,
      cap = cap,
    )
    drawLine(
      color = color,
      start = Offset(halfW, inset),
      end = Offset(halfW, this.size.height - inset),
      strokeWidth = strokePx,
      cap = cap,
    )
  }
}
