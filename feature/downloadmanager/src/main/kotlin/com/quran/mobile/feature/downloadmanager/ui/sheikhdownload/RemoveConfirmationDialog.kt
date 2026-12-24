package com.quran.mobile.feature.downloadmanager.ui.sheikhdownload

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quran.mobile.feature.downloadmanager.R
import com.quran.mobile.common.ui.core.R as commonR

@Composable
fun RemoveConfirmationDialog(
  onConfirmation: (() -> Unit),
  onDismiss: (() -> Unit),
  title: String? = null,
  isSuraRemoval: Boolean
) {

  val dialogTitle = if (isSuraRemoval) {
    stringResource(id = R.string.audio_manager_remove_audio_title)
  } else {
    stringResource(id = R.string.audio_manager_database_delete)
  }

  AlertDialog(
    shape = RoundedCornerShape(24.dp),
    title = {
      Text(
        text = dialogTitle,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold
      )
    },
    text = {
      if (title != null) {
        Text(
          text = stringResource(id = R.string.audio_manager_remove_audio_msg, title),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      } else {
        Text(
          text = stringResource(id = R.string.audio_manager_remove_multiple_audio_msg),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    },
    confirmButton = {
      TextButton(onClick = onConfirmation) {
        Text(
          text = stringResource(id = commonR.string.remove_button),
          color = MaterialTheme.colorScheme.error,
          fontWeight = FontWeight.SemiBold
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(text = stringResource(id = commonR.string.cancel))
      }
    },
    onDismissRequest = onDismiss
  )
}
