@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.quran.labs.androidquran.ui.common

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.appcompat.app.AlertDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.preference.ListPreference
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import kotlinx.coroutines.launch

data class MurojaSheetOption(
  val title: String,
  val subtitle: String? = null,
  val badge: String? = null,
  val selected: Boolean = false,
  val icon: ImageVector? = null
)

/**
 * Reusable Material 3 bottom sheet for single-choice pickers and action lists
 * (Settings ListPreferences, Backup Export destinations, Search Surah filter).
 */
object MurojaOptionSheet {

  fun show(
    activity: FragmentActivity,
    title: String,
    subtitle: String? = null,
    options: List<MurojaSheetOption>,
    onSelect: (index: Int) -> Unit
  ): () -> Unit {
    val root = activity.window.decorView as? ViewGroup ?: return {}
    lateinit var wrapper: FrameLayout
    var dismissed = false
    val dismiss: () -> Unit = {
      if (!dismissed) {
        dismissed = true
        root.removeView(wrapper)
      }
    }
    wrapper = FrameLayout(activity).apply {
      addView(
        ComposeView(activity).apply {
          setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
          setContent {
            QuranTheme(useDarkTheme = isSystemInDarkTheme()) {
              OptionSheetContent(
                title = title,
                subtitle = subtitle,
                options = options,
                onSelect = { index ->
                  dismiss()
                  onSelect(index)
                },
                onDismiss = dismiss
              )
            }
          }
        },
        FrameLayout.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT,
          ViewGroup.LayoutParams.MATCH_PARENT
        )
      )
    }
    root.addView(
      wrapper,
      ViewGroup.LayoutParams.MATCH_PARENT,
      ViewGroup.LayoutParams.MATCH_PARENT
    )
    return dismiss
  }

  fun showListPreference(
    activity: FragmentActivity,
    preference: ListPreference
  ): () -> Unit {
    val entries = preference.entries ?: return {}
    val entryValues = preference.entryValues ?: return {}
    if (entries.isEmpty() || entryValues.isEmpty()) return {}

    val currentValue = preference.value
    val count = minOf(entries.size, entryValues.size)
    val options = (0 until count).map { idx ->
      val raw = entries[idx].toString()
      val lines = raw.split('\n', limit = 2)
      val title = lines[0].trim()
      val subtitle = lines.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
      MurojaSheetOption(
        title = title,
        subtitle = subtitle,
        selected = entryValues[idx].toString() == currentValue
      )
    }

    val sheetTitle = preference.dialogTitle?.toString()
      ?.takeIf { it.isNotBlank() }
      ?: preference.title?.toString().orEmpty()

    return show(
      activity = activity,
      title = sheetTitle,
      options = options
    ) { index ->
      val selectedValue = entryValues.getOrNull(index)?.toString() ?: return@show
      if (preference.callChangeListener(selectedValue)) {
        preference.value = selectedValue
      }
    }
  }

  @Composable
  private fun OptionSheetContent(
    title: String,
    subtitle: String?,
    options: List<MurojaSheetOption>,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
  ) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
      onDismissRequest = onDismiss,
      sheetState = sheetState,
      shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
      containerColor = MaterialTheme.colorScheme.surface,
      contentColor = MaterialTheme.colorScheme.onSurface
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 18.dp)
          .padding(bottom = 20.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
          IconButton(
            onClick = {
              scope.launch {
                sheetState.hide()
                onDismiss()
              }
            },
            modifier = Modifier.size(34.dp)
          ) {
            Icon(
              imageVector = QuranIcons.Close,
              contentDescription = stringResource(android.R.string.cancel),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp)
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          contentPadding = PaddingValues(bottom = 4.dp),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 420.dp)
        ) {
          itemsIndexed(options) { index, option ->
            val selected = option.selected
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
              } else {
                MaterialTheme.colorScheme.surfaceContainerLow
              },
              border = BorderStroke(
                width = 1.dp,
                color = if (selected) {
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                } else {
                  MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                }
              ),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button) {
                  scope.launch {
                    sheetState.hide()
                    onSelect(index)
                  }
                }
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp)
              ) {
                if (option.icon != null) {
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                      .size(36.dp)
                      .clip(CircleShape)
                      .background(
                        if (selected) {
                          MaterialTheme.colorScheme.primary
                        } else {
                          MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        }
                      )
                  ) {
                    Icon(
                      imageVector = option.icon,
                      contentDescription = null,
                      tint = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                      } else {
                        MaterialTheme.colorScheme.primary
                      },
                      modifier = Modifier.size(18.dp)
                    )
                  }
                }

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = option.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) {
                      MaterialTheme.colorScheme.primary
                    } else {
                      MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                  )
                  if (!option.subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = option.subtitle,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                }

                if (!option.badge.isNullOrBlank()) {
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) {
                      MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    } else {
                      MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    }
                  ) {
                    Text(
                      text = option.badge,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = if (selected) {
                        MaterialTheme.colorScheme.primary
                      } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                      },
                      modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                  }
                }

                if (selected) {
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                      .size(22.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.primary)
                  ) {
                    Icon(
                      imageVector = QuranIcons.Check,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onPrimary,
                      modifier = Modifier.size(14.dp)
                    )
                  }
                } else if (option.icon != null) {
                  Icon(
                    imageVector = QuranIcons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

object MurojaDialogStyler {
  fun styleDestructivePositiveButton(dialog: AlertDialog) {
    dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(
      ContextCompat.getColor(dialog.context, R.color.swipe_delete_background)
    )
  }
}
