package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.TargetTime
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.VazirmatnFontFamily
import java.util.Calendar

@Composable
fun IntervalInputDialog(
  initialIntervalMs: Long,
  onConfirm: (Long) -> Unit,
  onDismiss: () -> Unit,
) {
  var text by remember(initialIntervalMs) { mutableStateOf(initialIntervalMs.toString()) }
  var isError by remember { mutableStateOf(false) }

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    AlertDialog(
      onDismissRequest = onDismiss,
      title = {
        Text(
          text = stringResource(R.string.dialog_interval_title),
          style = TextStyle(fontFamily = VazirmatnFontFamily, fontSize = 18.sp),
        )
      },
      text = {
        Column(modifier = Modifier.fillMaxWidth()) {
          OutlinedTextField(
            value = text,
            onValueChange = { input ->
              if (input.all { it.isDigit() } && input.length <= 7) {
                text = input
                isError = false
              }
            },
            singleLine = true,
            isError = isError,
            placeholder = { Text(stringResource(R.string.dialog_interval_hint)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle =
              TextStyle(
                fontFamily = VazirmatnFontFamily,
                fontSize = 18.sp,
                textAlign = TextAlign.Center,
                textDirection = TextDirection.Ltr,
              ),
            modifier = Modifier.fillMaxWidth().testTag("interval_input_field"),
          )
          if (isError) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = stringResource(R.string.dialog_interval_error),
              color = ErrorRed,
              fontSize = 13.sp,
            )
          }
          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(6L, 10L, 50L, 100L).forEach { preset ->
              AssistChip(
                onClick = {
                  text = preset.toString()
                  isError = false
                },
                label = { Text("${preset}ms") },
              )
            }
          }
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            val parsed = text.toLongOrNull()
            if (parsed != null && parsed >= 1L) {
              onConfirm(parsed)
            } else {
              isError = true
            }
          },
          modifier = Modifier.testTag("interval_confirm_button"),
        ) {
          Text(stringResource(R.string.action_confirm))
        }
      },
      dismissButton = {
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
      },
    )
  }
}

@Composable
fun ClickCountInputDialog(
  initialCount: Int,
  onConfirm: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  var text by remember(initialCount) { mutableStateOf(initialCount.toString()) }
  var isError by remember { mutableStateOf(false) }

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    AlertDialog(
      onDismissRequest = onDismiss,
      title = {
        Text(
          text = stringResource(R.string.dialog_click_count_title),
          style = TextStyle(fontFamily = VazirmatnFontFamily, fontSize = 18.sp),
        )
      },
      text = {
        Column(modifier = Modifier.fillMaxWidth()) {
          OutlinedTextField(
            value = text,
            onValueChange = { input ->
              if (input.all { it.isDigit() } && input.length <= 6) {
                text = input
                isError = false
              }
            },
            singleLine = true,
            isError = isError,
            placeholder = { Text(stringResource(R.string.dialog_click_count_hint)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle =
              TextStyle(
                fontFamily = VazirmatnFontFamily,
                fontSize = 18.sp,
                textAlign = TextAlign.Center,
                textDirection = TextDirection.Ltr,
              ),
            modifier = Modifier.fillMaxWidth().testTag("click_count_input_field"),
          )
          if (isError) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = stringResource(R.string.dialog_click_count_error),
              color = ErrorRed,
              fontSize = 13.sp,
            )
          }
          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(5, 10, 50).forEach { preset ->
              AssistChip(
                onClick = {
                  text = preset.toString()
                  isError = false
                },
                label = { Text("$preset") },
              )
            }
            AssistChip(
              onClick = {
                text = "0"
                isError = false
              },
              label = { Text(stringResource(R.string.click_count_unlimited)) },
            )
          }
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            val parsed = text.toIntOrNull()
            if (parsed != null && parsed >= 0) {
              onConfirm(parsed)
            } else {
              isError = true
            }
          },
          modifier = Modifier.testTag("click_count_confirm_button"),
        ) {
          Text(stringResource(R.string.action_confirm))
        }
      },
      dismissButton = {
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
      },
    )
  }
}

@Composable
fun ExactTimeInputDialog(
  initialTime: TargetTime,
  onConfirm: (TargetTime) -> Unit,
  onDismiss: () -> Unit,
) {
  var hourText by remember(initialTime) { mutableStateOf(initialTime.hour.toString().padStart(2, '0')) }
  var minuteText by
    remember(initialTime) { mutableStateOf(initialTime.minute.toString().padStart(2, '0')) }
  var secondText by
    remember(initialTime) { mutableStateOf(initialTime.second.toString().padStart(2, '0')) }
  var centiText by
    remember(initialTime) { mutableStateOf(initialTime.centisecond.toString().padStart(2, '0')) }

  var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
  androidx.compose.runtime.LaunchedEffect(Unit) {
    while (true) {
      nowMs = System.currentTimeMillis()
      kotlinx.coroutines.delay(500L)
    }
  }

  val nowTimeStr = remember(nowMs) {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
    String.format(
      java.util.Locale.US,
      "%02d:%02d:%02d",
      cal.get(Calendar.HOUR_OF_DAY),
      cal.get(Calendar.MINUTE),
      cal.get(Calendar.SECOND),
    )
  }

  val parsedTarget = TargetTime(
    hour = (hourText.toIntOrNull() ?: 0).coerceIn(0, 23),
    minute = (minuteText.toIntOrNull() ?: 0).coerceIn(0, 59),
    second = (secondText.toIntOrNull() ?: 0).coerceIn(0, 59),
    centisecond = (centiText.toIntOrNull() ?: 0).coerceIn(0, 99),
  )
  val previewTriggerMs =
    com.example.engine.PrecisionClickScheduler.computeTriggerEpochWithGraceMs(parsedTarget, nowMs)
  val previewCountdown =
    com.example.engine.PrecisionClickScheduler.formatCountdown(previewTriggerMs - nowMs)

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    AlertDialog(
      onDismissRequest = onDismiss,
      title = {
        Text(
          text = stringResource(R.string.dialog_time_title),
          style = TextStyle(fontFamily = VazirmatnFontFamily, fontSize = 18.sp),
        )
      },
      text = {
        Column(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = stringResource(R.string.dialog_time_now_label, nowTimeStr),
            style =
              TextStyle(
                fontFamily = VazirmatnFontFamily,
                fontSize = 13.sp,
                textDirection = TextDirection.Rtl,
              ),
            modifier = Modifier.padding(bottom = 10.dp),
          )
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              TimeSegmentField(
                value = hourText,
                label = stringResource(R.string.dialog_time_hour),
                onValueChange = { hourText = acceptTwoDigits(it) },
                modifier = Modifier.weight(1f).testTag("time_hour_field"),
              )
              TimeSegmentField(
                value = minuteText,
                label = stringResource(R.string.dialog_time_minute),
                onValueChange = { minuteText = acceptTwoDigits(it) },
                modifier = Modifier.weight(1f).testTag("time_minute_field"),
              )
              TimeSegmentField(
                value = secondText,
                label = stringResource(R.string.dialog_time_second),
                onValueChange = { secondText = acceptTwoDigits(it) },
                modifier = Modifier.weight(1f).testTag("time_second_field"),
              )
              TimeSegmentField(
                value = centiText,
                label = stringResource(R.string.dialog_time_centisecond),
                onValueChange = { centiText = acceptTwoDigits(it) },
                modifier = Modifier.weight(1f).testTag("time_centi_field"),
              )
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = stringResource(R.string.dialog_time_preview_countdown, previewCountdown),
            style =
              TextStyle(
                fontFamily = VazirmatnFontFamily,
                fontSize = 13.sp,
                textDirection = TextDirection.Rtl,
              ),
          )
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            val applyOffsetSeconds: (Int) -> Unit = { offsetSec ->
              val cal = Calendar.getInstance().apply { add(Calendar.SECOND, offsetSec) }
              hourText = cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
              minuteText = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
              secondText = cal.get(Calendar.SECOND).toString().padStart(2, '0')
              centiText = (cal.get(Calendar.MILLISECOND) / 10).toString().padStart(2, '0')
            }
            AssistChip(
              onClick = { applyOffsetSeconds(10) },
              label = { Text(stringResource(R.string.dialog_time_set_plus_10s_short), fontSize = 12.sp) },
              modifier = Modifier.weight(1f),
            )
            AssistChip(
              onClick = { applyOffsetSeconds(30) },
              label = { Text(stringResource(R.string.dialog_time_set_plus_30s), fontSize = 12.sp) },
              modifier = Modifier.weight(1f),
            )
            AssistChip(
              onClick = { applyOffsetSeconds(60) },
              label = { Text(stringResource(R.string.dialog_time_set_plus_1m), fontSize = 12.sp) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      },
      confirmButton = {
        TextButton(
          onClick = { onConfirm(parsedTarget) },
          modifier = Modifier.testTag("time_confirm_button"),
        ) {
          Text(stringResource(R.string.action_confirm))
        }
      },
      dismissButton = {
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
      },
    )
  }
}

private fun acceptTwoDigits(input: String): String {
  val digits = input.filter { it.isDigit() }
  return if (digits.length <= 2) digits else digits.takeLast(2)
}

@Composable
private fun TimeSegmentField(
  value: String,
  label: String,
  onValueChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    singleLine = true,
    label = { Text(label, fontSize = 11.sp, maxLines = 1) },
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    textStyle =
      TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontSize = 16.sp,
        textAlign = TextAlign.Center,
        textDirection = TextDirection.Ltr,
      ),
    modifier = modifier,
  )
}
