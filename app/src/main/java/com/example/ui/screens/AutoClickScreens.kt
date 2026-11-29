package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.TargetTime
import com.example.ui.components.BismillahHeader
import com.example.ui.components.BoldPlusSymbol
import com.example.ui.components.BottomNavigationButtons
import com.example.ui.components.ScreenTitleText
import com.example.ui.components.SlateRoundedContainer
import com.example.ui.theme.InkBlack
import com.example.ui.theme.PlusIconDark
import com.example.ui.theme.VazirmatnFontFamily

@Composable
fun HomeScreen(
  onStartClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .fillMaxSize()
        .statusBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(top = 24.dp, bottom = 32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    BismillahHeader()
    Spacer(modifier = Modifier.height(78.dp))
    ScreenTitleText(
      text = stringResource(R.string.title_auto_click),
      fontSize = 30.sp,
    )
    Spacer(modifier = Modifier.height(74.dp))
    SlateRoundedContainer(
      height = 148.dp,
      cornerRadius = 26.dp,
      onClick = onStartClick,
      tag = "home_plus_button",
    ) {
      BoldPlusSymbol(
        color = PlusIconDark,
        size = 64.dp,
        strokeWidth = 11.dp,
        roundedEnds = true,
        contentDescriptionText = stringResource(R.string.cd_start_config),
      )
    }
  }
}

@Composable
fun MenuScreen(
  onBack: () -> Unit,
  onIntervalClick: () -> Unit,
  onTimeClick: () -> Unit,
  onLocationClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .statusBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(top = 24.dp, bottom = 48.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    BismillahHeader()
    Spacer(modifier = Modifier.height(72.dp))
    ScreenTitleText(
      text = stringResource(R.string.title_auto_click),
      fontSize = 30.sp,
    )
    Spacer(modifier = Modifier.height(58.dp))
    SlateRoundedContainer(
      height = 86.dp,
      cornerRadius = 26.dp,
      onClick = onIntervalClick,
      tag = "menu_interval_button",
    ) {
      MenuButtonText(text = stringResource(R.string.menu_click_interval))
    }
    Spacer(modifier = Modifier.height(34.dp))
    SlateRoundedContainer(
      height = 132.dp,
      cornerRadius = 26.dp,
      onClick = onTimeClick,
      tag = "menu_time_button",
    ) {
      MenuButtonText(text = stringResource(R.string.menu_exact_time))
    }
    Spacer(modifier = Modifier.height(34.dp))
    SlateRoundedContainer(
      height = 132.dp,
      cornerRadius = 26.dp,
      onClick = onLocationClick,
      tag = "menu_location_button",
    ) {
      MenuButtonText(text = stringResource(R.string.menu_click_location))
    }
  }
}

@Composable
fun IntervalScreen(
  intervalMs: Long,
  clickLimit: Int,
  onBack: () -> Unit,
  onEditInterval: () -> Unit,
  onEditClickCount: () -> Unit,
  onNextClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  Box(modifier = modifier.fillMaxSize()) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .statusBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(top = 24.dp, bottom = 128.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      BismillahHeader()
      Spacer(modifier = Modifier.height(62.dp))
      ScreenTitleText(
        text = stringResource(R.string.interval_question),
        fontSize = 28.sp,
      )
      Spacer(modifier = Modifier.height(52.dp))
      SlateRoundedContainer(
        height = 132.dp,
        cornerRadius = 26.dp,
        onClick = onEditInterval,
        tag = "interval_value_card",
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Text(
            text = "${intervalMs}ms",
            style =
              TextStyle(
                fontFamily = VazirmatnFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 24.sp,
                color = InkBlack,
                textAlign = TextAlign.Center,
                textDirection = TextDirection.Ltr,
              ),
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "$intervalMs ${stringResource(R.string.interval_ms_unit)}",
            style =
              TextStyle(
                fontFamily = VazirmatnFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 24.sp,
                color = InkBlack,
                textAlign = TextAlign.Center,
                textDirection = TextDirection.Rtl,
              ),
          )
        }
      }
      Spacer(modifier = Modifier.height(26.dp))
      SlateRoundedContainer(
        height = 118.dp,
        cornerRadius = 26.dp,
        onClick = onEditClickCount,
        tag = "click_count_card",
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Text(
            text = stringResource(R.string.click_count_label),
            style =
              TextStyle(
                fontFamily = VazirmatnFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 22.sp,
                color = InkBlack,
                textAlign = TextAlign.Center,
                textDirection = TextDirection.Rtl,
              ),
          )
          Spacer(modifier = Modifier.height(4.dp))
          val countText =
            if (clickLimit > 0) "$clickLimit ${stringResource(R.string.click_count_unit)}"
            else stringResource(R.string.click_count_unlimited)
          Text(
            text = countText,
            style =
              TextStyle(
                fontFamily = VazirmatnFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 24.sp,
                color = InkBlack,
                textAlign = TextAlign.Center,
                textDirection = TextDirection.Rtl,
              ),
          )
        }
      }
    }

    BottomNavigationButtons(
      onPreviousClick = onBack,
      onNextClick = onNextClick,
      modifier = Modifier.align(Alignment.BottomCenter),
      previousTag = "interval_previous_button",
      nextTag = "interval_next_button",
    )
  }
}

@Composable
fun TimeScreen(
  targetTime: TargetTime,
  onBack: () -> Unit,
  onEditTime: () -> Unit,
  onNextClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  Box(modifier = modifier.fillMaxSize()) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .statusBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(top = 24.dp, bottom = 128.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      BismillahHeader()
      Spacer(modifier = Modifier.height(74.dp))
      ScreenTitleText(
        text = stringResource(R.string.time_screen_title),
        fontSize = 27.sp,
      )
      Spacer(modifier = Modifier.height(76.dp))
      SlateRoundedContainer(
        height = 200.dp,
        cornerRadius = 26.dp,
        onClick = onEditTime,
        tag = "time_value_card",
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Text(
            text = stringResource(R.string.time_box_label),
            style =
              TextStyle(
                fontFamily = VazirmatnFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 26.sp,
                color = InkBlack,
                textAlign = TextAlign.Center,
                textDirection = TextDirection.Rtl,
              ),
          )
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = targetTime.formatHmsCs(),
            style =
              TextStyle(
                fontFamily = VazirmatnFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 28.sp,
                fontFeatureSettings = "tnum",
                color = InkBlack,
                textAlign = TextAlign.Center,
                textDirection = TextDirection.Ltr,
              ),
          )
        }
      }
    }

    BottomNavigationButtons(
      onPreviousClick = onBack,
      onNextClick = onNextClick,
      modifier = Modifier.align(Alignment.BottomCenter),
      previousTag = "time_previous_button",
      nextTag = "time_next_button",
    )
  }
}

@Composable
fun LocationScreen(
  onBack: () -> Unit,
  onNextClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  Box(modifier = modifier.fillMaxSize()) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .statusBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(top = 24.dp, bottom = 128.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      BismillahHeader()
      Spacer(modifier = Modifier.height(68.dp))
      ScreenTitleText(
        text = stringResource(R.string.location_screen_title),
        fontSize = 28.sp,
      )
      Spacer(modifier = Modifier.height(58.dp))
      SlateRoundedContainer(
        height = 204.dp,
        cornerRadius = 26.dp,
        tag = "location_instruction_card",
      ) {
        Text(
          text = stringResource(R.string.location_box_instruction),
          modifier = Modifier.padding(horizontal = 20.dp),
          style =
            TextStyle(
              fontFamily = VazirmatnFontFamily,
              fontWeight = FontWeight.Normal,
              fontSize = 23.sp,
              lineHeight = 36.sp,
              color = InkBlack,
              textAlign = TextAlign.Center,
              textDirection = TextDirection.Rtl,
            ),
        )
      }
    }

    BottomNavigationButtons(
      onPreviousClick = onBack,
      onNextClick = onNextClick,
      modifier = Modifier.align(Alignment.BottomCenter),
      previousTag = "location_previous_button",
      nextTag = "location_next_button",
    )
  }
}

@Composable
private fun MenuButtonText(text: String) {
  Text(
    text = text,
    modifier = Modifier.padding(horizontal = 20.dp),
    style =
      TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 36.sp,
        color = InkBlack,
        textAlign = TextAlign.Center,
        textDirection = TextDirection.Rtl,
      ),
  )
}
