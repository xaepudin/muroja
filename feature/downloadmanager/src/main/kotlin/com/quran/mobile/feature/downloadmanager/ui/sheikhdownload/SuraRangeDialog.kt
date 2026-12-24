package com.quran.mobile.feature.downloadmanager.ui.sheikhdownload

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.quran.mobile.feature.downloadmanager.R
import com.quran.mobile.feature.downloadmanager.model.sheikhdownload.SuraOption
import com.quran.mobile.common.ui.core.R as commonR

@Composable
fun SuraRangeDialog(
  items: List<SuraOption>,
  onDownloadSelected: ((Int, Int) -> Unit),
  onDismiss: (() -> Unit)
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties()
  ) {
    val backgroundColor = MaterialTheme.colorScheme.surface
    val startSura = remember { mutableStateOf(1) }
    val endingSura = remember { mutableStateOf(114) }

    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(24.dp),
      color = backgroundColor,
      contentColor = contentColorFor(backgroundColor),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
      Column(modifier = Modifier.padding(20.dp)) {
        Text(
          text = stringResource(id = R.string.audio_manager_download_all),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(14.dp))
        AutoCompleteDropdown(
          stringResource(commonR.string.from),
          initialText = items.first().name,
          items
        ) { startSura.value = it }
        Spacer(modifier = Modifier.height(8.dp))
        AutoCompleteDropdown(
          stringResource(commonR.string.to),
          initialText = items.last().name,
          items
        ) { endingSura.value = it }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
          verticalAlignment = Alignment.CenterVertically
        ) {
          TextButton(onClick = onDismiss) {
            Text(text = stringResource(id = commonR.string.cancel))
          }
          Button(
            shape = RoundedCornerShape(12.dp),
            onClick = { onDownloadSelected(startSura.value, endingSura.value) }
          ) {
            Text(
              text = stringResource(id = R.string.audio_manager_download_selection),
              fontWeight = FontWeight.SemiBold
            )
          }
        }
      }
    }
  }
}
