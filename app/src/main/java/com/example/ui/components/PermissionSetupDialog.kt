package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.TargetActiveBlue
import com.example.ui.theme.VazirmatnFontFamily

@Composable
fun PermissionSetupDialog(
  accessibilityGranted: Boolean,
  onRequestAccessibility: () -> Unit,
  onContinueAndExit: () -> Unit,
  onDismiss: () -> Unit,
) {
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    AlertDialog(
      onDismissRequest = onDismiss,
      title = {
        Text(
          text = stringResource(R.string.perm_dialog_title),
          style =
            TextStyle(
              fontFamily = VazirmatnFontFamily,
              fontWeight = FontWeight.Medium,
              fontSize = 18.sp,
            ),
        )
      },
      text = {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.perm_accessibility_label),
              modifier = Modifier.weight(1f),
              style = TextStyle(fontFamily = VazirmatnFontFamily, fontSize = 15.sp),
            )
            if (accessibilityGranted) {
              Text(
                text = stringResource(R.string.perm_granted),
                color = TargetActiveBlue,
                style =
                  TextStyle(
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                  ),
              )
            } else {
              OutlinedButton(
                onClick = onRequestAccessibility,
                modifier = Modifier.testTag("enable_accessibility_button"),
              ) {
                Text(stringResource(R.string.perm_enable))
              }
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = onContinueAndExit,
          enabled = accessibilityGranted,
          modifier = Modifier.testTag("continue_exit_button"),
        ) {
          Text(stringResource(R.string.perm_continue_exit))
        }
      },
      dismissButton = {
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
      },
    )
  }
}
