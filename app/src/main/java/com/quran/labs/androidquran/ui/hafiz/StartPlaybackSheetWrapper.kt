@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.quran.labs.androidquran.ui.hafiz

import android.content.Context
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import kotlinx.coroutines.launch

data class PlaybackStartOption(
  val title: String,
  val subtitle: String,
  val sura: Int,
  val ayah: Int,
  val isPageStart: Boolean = false
)

/**
 * Modern Material 3 bottom sheet for picking where audio playback should begin when a page
 * contains multiple surahs (replaces the legacy AlertDialog list).
 */
class StartPlaybackSheetWrapper(
  context: Context,
  private val useDarkTheme: Boolean,
  private val keepNavBar: Boolean,
  private val pageNumber: Int,
  private val options: List<PlaybackStartOption>,
  private val onOptionSelected: (PlaybackStartOption) -> Unit,
  private val onDismissed: () -> Unit
) : FrameLayout(context) {

  private var hasDismissed = false

  init {
    val composeView = ComposeView(context).apply {
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
      setContent {
        StartPlaybackSheet()
      }
    }
    addView(composeView, LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
  }

  private fun dispatchDismissOnce() {
    if (!hasDismissed) {
      hasDismissed = true
      onDismissed()
    }
  }

  @Composable
  private fun StartPlaybackSheet() {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val dark = useDarkTheme || isSystemInDarkTheme()

    QuranTheme(useDarkTheme = dark) {
      ModalBottomSheet(
        onDismissRequest = ::dispatchDismissOnce,
        sheetState = sheetState
      ) {
        val localView = LocalView.current
        SideEffect {
          val dialogWindow = (localView.parent as? DialogWindowProvider)?.window ?: return@SideEffect
          val controller = WindowCompat.getInsetsController(dialogWindow, localView)
          controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
          if (keepNavBar) {
            controller.hide(WindowInsetsCompat.Type.statusBars())
            controller.show(WindowInsetsCompat.Type.navigationBars())
          } else {
            controller.hide(
              WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars()
            )
          }
        }

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp)
            .padding(bottom = 18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = stringResource(R.string.playback_prompt_title),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            ) {
              Text(
                text = stringResource(R.string.hifz_page_single, pageNumber),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
              )
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
              onClick = {
                scope.launch {
                  sheetState.hide()
                  dispatchDismissOnce()
                }
              },
              modifier = Modifier.size(32.dp)
            ) {
              Icon(
                imageVector = QuranIcons.Close,
                contentDescription = stringResource(android.R.string.cancel),
                modifier = Modifier.size(18.dp)
              )
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (option.isPageStart) {
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
                } else {
                  MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                  width = 1.dp,
                  color = if (option.isPageStart) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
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
                      dispatchDismissOnce()
                      onOptionSelected(option)
                    }
                  }
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                  Box(
                    modifier = Modifier
                      .size(36.dp)
                      .clip(CircleShape)
                      .background(
                        if (option.isPageStart) {
                          MaterialTheme.colorScheme.primary
                        } else {
                          MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        }
                      ),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(
                      imageVector = QuranIcons.PlayArrow,
                      contentDescription = null,
                      tint = if (option.isPageStart) {
                        MaterialTheme.colorScheme.onPrimary
                      } else {
                        MaterialTheme.colorScheme.primary
                      },
                      modifier = Modifier.size(20.dp)
                    )
                  }
                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                  ) {
                    Text(
                      text = option.title,
                      style = MaterialTheme.typography.bodyLarge,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      text = option.subtitle,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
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
