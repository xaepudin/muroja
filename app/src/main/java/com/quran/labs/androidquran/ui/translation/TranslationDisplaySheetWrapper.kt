@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.quran.labs.androidquran.ui.translation

import android.content.Context
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.labs.androidquran.util.QuranSettings
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class TranslationDisplaySheetWrapper(
  context: Context,
  private val quranSettings: QuranSettings,
  private val onSettingsChanged: (reloadVerses: Boolean) -> Unit,
  private val onDismissed: () -> Unit
) : FrameLayout(context) {

  private var hasDismissed = false

  init {
    val composeView = ComposeView(context).apply {
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
      setContent {
        TranslationDisplayModalSheet()
      }
    }
    addView(composeView, LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
  }

  private fun dismissOnce() {
    if (!hasDismissed) {
      hasDismissed = true
      onDismissed()
    }
  }

  @Composable
  private fun TranslationDisplayModalSheet() {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val useDark = isSystemInDarkTheme() || quranSettings.isNightMode

    QuranTheme(useDarkTheme = useDark) {
      ModalBottomSheet(
        onDismissRequest = ::dismissOnce,
        sheetState = sheetState,
        scrimColor = Color.Transparent
      ) {
        TranslationDisplaySheetContent(
          onClose = {
            scope.launch {
              try {
                sheetState.hide()
              } finally {
                dismissOnce()
              }
            }
          }
        )
      }
    }
  }

  @Composable
  private fun TranslationDisplaySheetContent(onClose: () -> Unit) {
    var textSize by remember {
      mutableIntStateOf(quranSettings.translationTextSize.coerceIn(MIN_TEXT_SIZE, MAX_TEXT_SIZE))
    }
    var showArabicAyah by remember {
      mutableStateOf(quranSettings.wantArabicInTranslationView())
    }
    var isModernMode by remember {
      mutableStateOf(quranSettings.isTranslationModernMode)
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 18.dp)
        .padding(bottom = 20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = stringResource(R.string.translation_display_options_title),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f)
        )
        IconButton(
          onClick = onClose,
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

      // Translation text size slider
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
          .fillMaxWidth()
          .border(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            RoundedCornerShape(14.dp)
          )
      ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = stringResource(R.string.prefs_translation_text_title),
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f)
            )
            Text(
              text = stringResource(R.string.settings_hub_size_pt, textSize),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                .padding(horizontal = 9.dp, vertical = 3.dp)
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
          Slider(
            value = textSize.toFloat(),
            onValueChange = { raw ->
              val next = raw.roundToInt().coerceIn(MIN_TEXT_SIZE, MAX_TEXT_SIZE)
              if (next != textSize) {
                textSize = next
                quranSettings.translationTextSize = next
                onSettingsChanged(false)
              }
            },
            valueRange = MIN_TEXT_SIZE.toFloat()..MAX_TEXT_SIZE.toFloat(),
            modifier = Modifier.fillMaxWidth()
          )
        }
      }

      // Show Arabic ayah + View style
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
          .fillMaxWidth()
          .border(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            RoundedCornerShape(14.dp)
          )
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .fillMaxWidth()
              .clickable(role = Role.Switch) {
                val next = !showArabicAyah
                showArabicAyah = next
                quranSettings.setWantArabicInTranslationView(next)
                onSettingsChanged(true)
              }
              .padding(horizontal = 14.dp, vertical = 10.dp)
          ) {
            Text(
              text = stringResource(R.string.prefs_ayah_before_translation_title),
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
              checked = showArabicAyah,
              onCheckedChange = { checked ->
                showArabicAyah = checked
                quranSettings.setWantArabicInTranslationView(checked)
                onSettingsChanged(true)
              }
            )
          }

          HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            modifier = Modifier.padding(horizontal = 14.dp)
          )

          Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
              text = stringResource(R.string.translation_display_view_style),
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(11.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(3.dp)
            ) {
              StylePillOption(
                label = stringResource(R.string.translation_display_style_modern),
                selected = isModernMode,
                onClick = {
                  if (!isModernMode) {
                    isModernMode = true
                    quranSettings.isTranslationModernMode = true
                    onSettingsChanged(false)
                  }
                },
                modifier = Modifier.weight(1f)
              )
              StylePillOption(
                label = stringResource(R.string.translation_display_style_classic),
                selected = !isModernMode,
                onClick = {
                  if (isModernMode) {
                    isModernMode = false
                    quranSettings.isTranslationModernMode = false
                    onSettingsChanged(false)
                  }
                },
                modifier = Modifier.weight(1f)
              )
            }
          }
        }
      }
    }
  }

  @Composable
  private fun StylePillOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
  ) {
    Row(
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
      modifier = modifier
        .clip(RoundedCornerShape(8.dp))
        .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
        .clickable(role = Role.RadioButton, onClick = onClick)
        .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
      Text(
        text = label,
        fontSize = 13.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) {
          MaterialTheme.colorScheme.primary
        } else {
          MaterialTheme.colorScheme.onSurfaceVariant
        },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }

  companion object {
    private const val MIN_TEXT_SIZE = 12
    private const val MAX_TEXT_SIZE = 40
  }
}
