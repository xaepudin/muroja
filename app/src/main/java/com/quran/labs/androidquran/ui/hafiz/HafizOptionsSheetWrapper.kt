@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.quran.labs.androidquran.ui.hafiz

import android.content.Context
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.labs.androidquran.data.HafizCoverStyle
import com.quran.labs.androidquran.data.HafizModeType
import com.quran.labs.androidquran.data.HafizPracticeMode
import com.quran.labs.androidquran.data.HafizRevealStyle
import com.quran.labs.androidquran.util.QuranSettings
import kotlinx.coroutines.launch

/**
 * Adaptive Compact 4-Mode Hifz Options Sheet.
 *
 * - 4 modes (`Muraja'ah`, `Learning`, `Exam`, `Custom`).
 * - Outside `Custom`, visuals & gestures are locked to the active mode and summarized on 1 line
 *   with a quick `Customize ↗` shortcut.
 * - Inside `Custom`, clear visual preview cards and visual gesture tiles make every customizable
 *   rule immediately understandable without wall-of-text clutter.
 * - `Keep navigation bar` and `Show audio bar` remain independent of practice modes.
 * - Syncs dialog window system bars so opening/closing never flashes the status/navigation bar.
 */
class HafizOptionsSheetWrapper(
  context: Context,
  private val quranSettings: QuranSettings,
  private val initialShowAudioBar: Boolean,
  private val isDualPage: Boolean = false,
  private val onToggleAudioBar: (Boolean) -> Unit,
  private val onToggleKeepNavBar: (Boolean) -> Unit,
  private val onResetBarPosition: () -> Unit = {},
  private val onExitHifzMode: () -> Unit = {},
  private val onUpdateSettings: ((QuranSettings) -> Unit) -> Unit,
  private val onDismissed: () -> Unit
) : FrameLayout(context) {

  private var hasDismissed = false

  init {
    val composeView = ComposeView(context).apply {
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
      setContent {
        HafizOptionsModalSheet()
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
  private fun HafizOptionsModalSheet() {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val useDark = isSystemInDarkTheme() || quranSettings.isNightMode
    var keepNavBarForWindow by remember { mutableStateOf(quranSettings.isHafizKeepNavigationBarVisible) }

    QuranTheme(useDarkTheme = useDark) {
      ModalBottomSheet(
        onDismissRequest = ::dispatchDismissOnce,
        sheetState = sheetState,
        scrimColor = Color.Transparent
      ) {
        SyncImmersiveSheetWindow(keepNavBar = keepNavBarForWindow)

        HafizOptionsContent(
          useDark = useDark,
          onKeepNavBarStateChanged = { keepNavBarForWindow = it },
          onClose = {
            scope.launch {
              sheetState.hide()
              dispatchDismissOnce()
            }
          }
        )
      }
    }
  }

  @Composable
  private fun SyncImmersiveSheetWindow(keepNavBar: Boolean) {
    val view = LocalView.current
    SideEffect {
      val dialogWindow = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
      val controller = WindowCompat.getInsetsController(dialogWindow, view)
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
  }

  @Composable
  private fun HafizOptionsContent(
    useDark: Boolean,
    onKeepNavBarStateChanged: (Boolean) -> Unit,
    onClose: () -> Unit
  ) {
    var practiceMode by remember { mutableStateOf(quranSettings.hafizPracticeMode) }
    var modeType by remember { mutableStateOf(HafizModeType.fromKey(quranSettings.hafizModeType)) }
    var coverStyle by remember { mutableStateOf(HafizCoverStyle.fromKey(quranSettings.hafizCoverStyle)) }
    var showAyahNumbers by remember { mutableStateOf(quranSettings.isHafizShowAyahNumbers) }
    var swipeEnabled by remember { mutableStateOf(quranSettings.isHafizSwipeEnabled) }
    var dualPageUnified by remember { mutableStateOf(quranSettings.isHafizDualPageUnified) }
    var firstWordsCount by remember {
      mutableIntStateOf(quranSettings.hafizFirstWordsCount.coerceIn(0, MAX_FIRST_WORDS))
    }
    var shortPressStyle by remember {
      mutableStateOf(
        HafizRevealStyle.fromKey(
          quranSettings.getHafizShortPressStyleForMode(modeType),
          HafizRevealStyle.REVEAL
        )
      )
    }
    var longPressStyle by remember {
      mutableStateOf(
        HafizRevealStyle.fromKey(
          quranSettings.getHafizLongPressStyleForMode(modeType),
          HafizRevealStyle.REVEAL
        )
      )
    }
    var customSubTab by remember { mutableIntStateOf(0) } // 0 = Style, 1 = Gestures

    // Global (unbound to practice mode) toggles
    var keepNavBar by remember { mutableStateOf(quranSettings.isHafizKeepNavigationBarVisible) }
    var showAudioBar by remember { mutableStateOf(initialShowAudioBar) }
    var hasCustomBarPos by remember { mutableStateOf(quranSettings.hasCustomHafizBarPosition()) }

    fun syncStateFromSettings() {
      practiceMode = quranSettings.hafizPracticeMode
      modeType = HafizModeType.fromKey(quranSettings.hafizModeType)
      coverStyle = HafizCoverStyle.fromKey(quranSettings.hafizCoverStyle)
      showAyahNumbers = quranSettings.isHafizShowAyahNumbers
      swipeEnabled = quranSettings.isHafizSwipeEnabled
      firstWordsCount = quranSettings.hafizFirstWordsCount.coerceIn(0, MAX_FIRST_WORDS)
      shortPressStyle = HafizRevealStyle.fromKey(
        quranSettings.getHafizShortPressStyleForMode(modeType),
        HafizRevealStyle.REVEAL
      )
      longPressStyle = HafizRevealStyle.fromKey(
        quranSettings.getHafizLongPressStyleForMode(modeType),
        HafizRevealStyle.REVEAL
      )
    }

    val activeAccent = modeAccentColor(practiceMode, useDark)
    val isCustom = practiceMode.isCustom
    val isExam = practiceMode == HafizPracticeMode.EXAM
    val roseAccent = if (useDark) Color(0xFFE66770) else Color(0xFFC7414B)

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 16.dp)
        .padding(bottom = 14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      // Minimal Header: Title + Exit pill + Close
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = stringResource(R.string.hafiz_options_title),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.weight(1f))
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = roseAccent.copy(alpha = 0.12f),
          border = BorderStroke(1.dp, roseAccent.copy(alpha = 0.32f)),
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(role = Role.Button) {
              onExitHifzMode()
              onClose()
            }
        ) {
          Text(
            text = stringResource(R.string.hafiz_exit_short),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = roseAccent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
          )
        }
        Spacer(modifier = Modifier.width(2.dp))
        IconButton(
          onClick = onClose,
          modifier = Modifier.size(32.dp)
        ) {
          Icon(
            imageVector = QuranIcons.Close,
            contentDescription = stringResource(R.string.hafiz_close),
            modifier = Modifier.size(18.dp)
          )
        }
      }

      // 4 Clean Mode Chips (single-line)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        HafizPracticeMode.entries.forEach { mode ->
          ModeChipTile(
            mode = mode,
            selected = practiceMode == mode,
            useDark = useDark,
            onClick = {
              onUpdateSettings { s ->
                s.setHafizModeEnabled(true)
                s.setHafizPracticeMode(mode)
              }
              syncStateFromSettings()
            },
            modifier = Modifier.weight(1f)
          )
        }
      }

      // Adaptive Rules Area:
      // - Locked modes: quiet 1-line summary + Customize shortcut
      // - Custom mode: clearly editable visual preview cards + visual gesture tiles
      if (!isCustom) {
        val summaryRes = when (practiceMode) {
          HafizPracticeMode.MURAJAAH -> R.string.hafiz_rule_summary_murajaah
          HafizPracticeMode.LEARNING -> R.string.hafiz_rule_summary_learning
          HafizPracticeMode.EXAM -> R.string.hafiz_rule_summary_exam
          HafizPracticeMode.CUSTOM -> R.string.hafiz_rule_summary_murajaah
        }
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text(
              text = stringResource(summaryRes),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = activeAccent.copy(alpha = 0.14f),
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable(role = Role.Button) {
                  val sourceMode = practiceMode
                  onUpdateSettings { s ->
                    s.setHafizModeEnabled(true)
                    s.seedCustomFromPracticeMode(sourceMode)
                  }
                  syncStateFromSettings()
                }
            ) {
              Text(
                text = "${stringResource(R.string.hafiz_mode_customize_cta)} ↗",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = activeAccent,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
              )
            }
          }
        }
      } else {
        CustomVisualRulesCard(
          useDark = useDark,
          selectedSubTab = customSubTab,
          onSelectSubTab = { customSubTab = it },
          accent = activeAccent,
          modeType = modeType,
          coverStyle = coverStyle,
          showAyahNumbers = showAyahNumbers,
          shortPressStyle = shortPressStyle,
          longPressStyle = longPressStyle,
          swipeEnabled = swipeEnabled,
          isDualPage = isDualPage,
          dualPageUnified = dualPageUnified,
          onSelectCoverStyle = { style ->
            coverStyle = style
            onUpdateSettings { it.setHafizCoverStyle(style.key) }
          },
          onToggleShowAyahNumbers = { show ->
            showAyahNumbers = show
            onUpdateSettings { it.setHafizShowAyahNumbers(show) }
          },
          onSelectModeType = { type ->
            modeType = type
            onUpdateSettings { it.setHafizModeType(type.key) }
            syncStateFromSettings()
          },
          onSelectShortPress = { style ->
            shortPressStyle = style
            onUpdateSettings { it.setHafizShortPressStyleForMode(modeType, style.key) }
          },
          onSelectLongPress = { style ->
            longPressStyle = style
            onUpdateSettings { it.setHafizLongPressStyleForMode(modeType, style.key) }
          },
          onToggleSwipe = { enabled ->
            swipeEnabled = enabled
            onUpdateSettings { it.setHafizSwipeEnabled(enabled) }
          },
          onToggleDualPageUnified = { unified ->
            dualPageUnified = unified
            onUpdateSettings { it.setHafizDualPageUnified(unified) }
          }
        )
      }

      // Single-line Hint selector (Off | 1 | 2 | 3)
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            text = stringResource(R.string.hafiz_hint_label),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
          )
          Spacer(modifier = Modifier.width(4.dp))
          Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
          ) {
            listOf(0, 1, 2, 3).forEach { count ->
              val label = if (count == 0) {
                stringResource(R.string.hafiz_first_words_none_short)
              } else {
                count.toString()
              }
              SegmentedPill(
                label = label,
                selected = !isExam && firstWordsCount == count,
                enabled = !isExam,
                accent = activeAccent,
                onClick = {
                  firstWordsCount = count
                  onUpdateSettings { s ->
                    s.setHafizModeEnabled(true)
                    s.setHafizFirstWordsCount(count)
                  }
                },
                modifier = Modifier.weight(1f)
              )
            }
          }
        }
      }

      // Clean single-line Global Toggles (unbound to practice modes)
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
        ) {
          CompactToggleRow(
            title = stringResource(R.string.hafiz_options_keep_nav_bar),
            checked = keepNavBar,
            onCheckedChange = { checked ->
              keepNavBar = checked
              onKeepNavBarStateChanged(checked)
              onToggleKeepNavBar(checked)
            }
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
          CompactToggleRow(
            title = stringResource(R.string.hafiz_options_audio_bar),
            checked = showAudioBar,
            onCheckedChange = { checked ->
              showAudioBar = checked
              onToggleAudioBar(checked)
            }
          )
          if (hasCustomBarPos) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = stringResource(R.string.hafiz_bar_position_title),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
              )
              FilterChip(
                selected = false,
                onClick = {
                  quranSettings.resetHafizBarPosition()
                  hasCustomBarPos = false
                  onResetBarPosition()
                },
                label = { Text(stringResource(R.string.hafiz_bar_position_reset)) }
              )
            }
          }
        }
      }
    }
  }

  @Composable
  private fun ModeChipTile(
    mode: HafizPracticeMode,
    selected: Boolean,
    useDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
  ) {
    val accent = modeAccentColor(mode, useDark)
    val bg = if (selected) {
      accent.copy(alpha = if (useDark) 0.20f else 0.13f)
    } else {
      MaterialTheme.colorScheme.surfaceContainerLow
    }
    val border = if (selected) {
      accent
    } else {
      MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = bg,
      border = BorderStroke(if (selected) 1.5.dp else 1.dp, border),
      modifier = modifier
        .height(42.dp)
        .clip(RoundedCornerShape(12.dp))
        .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
      ) {
        if (mode.isCustom) {
          TuneSlidersGlyph(
            tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(12.dp)
          )
        } else {
          Box(
            modifier = Modifier
              .size(6.dp)
              .clip(CircleShape)
              .background(if (selected) accent else MaterialTheme.colorScheme.outline)
          )
        }
        Spacer(modifier = Modifier.width(5.dp))
        Text(
          text = stringResource(modeLabelRes(mode)),
          fontSize = 12.sp,
          fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
          color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }

  @Composable
  private fun CustomVisualRulesCard(
    useDark: Boolean,
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    accent: Color,
    modeType: HafizModeType,
    coverStyle: HafizCoverStyle,
    showAyahNumbers: Boolean,
    shortPressStyle: HafizRevealStyle,
    longPressStyle: HafizRevealStyle,
    swipeEnabled: Boolean,
    isDualPage: Boolean,
    dualPageUnified: Boolean,
    onSelectCoverStyle: (HafizCoverStyle) -> Unit,
    onToggleShowAyahNumbers: (Boolean) -> Unit,
    onSelectModeType: (HafizModeType) -> Unit,
    onSelectShortPress: (HafizRevealStyle) -> Unit,
    onSelectLongPress: (HafizRevealStyle) -> Unit,
    onToggleSwipe: (Boolean) -> Unit,
    onToggleDualPageUnified: (Boolean) -> Unit
  ) {
    val perPage = modeType == HafizModeType.PAGE
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.2.dp, accent.copy(alpha = 0.45f))
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        // Explicit "Full control" banner so user immediately knows everything here is customizable
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            TuneSlidersGlyph(tint = accent, modifier = Modifier.size(14.dp))
            Text(
              text = stringResource(R.string.hafiz_custom_banner_title),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
          }
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = accent.copy(alpha = 0.14f)
          ) {
            Text(
              text = stringResource(R.string.hafiz_custom_banner_badge),
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              color = accent,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
          }
        }

        // Subtab switcher: Style | Gestures
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(3.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          listOf(
            0 to stringResource(R.string.hafiz_custom_tab_visual),
            1 to stringResource(R.string.hafiz_custom_tab_gestures)
          ).forEach { (index, label) ->
            val active = selectedSubTab == index
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                .clickable(role = Role.Tab) { onSelectSubTab(index) }
                .padding(vertical = 6.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }

        if (selectedSubTab == 0) {
          // Visual Mini-Page Masking Cards (Blank paper vs Subtle tint)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            VisualPreviewOptionCard(
              label = stringResource(R.string.prefs_hafiz_cover_style_blank),
              selected = coverStyle == HafizCoverStyle.BLANK,
              accent = accent,
              onClick = { onSelectCoverStyle(HafizCoverStyle.BLANK) },
              modifier = Modifier.weight(1f)
            ) {
              MiniMaskPagePreview(
                useTint = false,
                showAyahNumbers = showAyahNumbers,
                isDark = useDark,
                accent = accent
              )
            }
            VisualPreviewOptionCard(
              label = stringResource(R.string.prefs_hafiz_cover_style_tint),
              selected = coverStyle != HafizCoverStyle.BLANK,
              accent = accent,
              onClick = { onSelectCoverStyle(HafizCoverStyle.SUBTLE_TINT) },
              modifier = Modifier.weight(1f)
            ) {
              MiniMaskPagePreview(
                useTint = true,
                showAyahNumbers = showAyahNumbers,
                isDark = useDark,
                accent = accent
              )
            }
          }

          CompactToggleRow(
            title = stringResource(R.string.prefs_hafiz_show_ayah_numbers_title),
            checked = showAyahNumbers,
            onCheckedChange = onToggleShowAyahNumbers
          )
        } else {
          // Visual Reveal Order Cards (Top to bottom vs Any ayah)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            VisualPreviewOptionCard(
              label = stringResource(R.string.prefs_hafiz_mode_page),
              selected = perPage,
              accent = accent,
              onClick = { onSelectModeType(HafizModeType.PAGE) },
              modifier = Modifier.weight(1f)
            ) {
              MiniOrderPagePreview(perPage = true, isDark = useDark, accent = accent)
            }
            VisualPreviewOptionCard(
              label = stringResource(R.string.prefs_hafiz_mode_ayah),
              selected = !perPage,
              accent = accent,
              onClick = { onSelectModeType(HafizModeType.AYAH) },
              modifier = Modifier.weight(1f)
            ) {
              MiniOrderPagePreview(perPage = false, isDark = useDark, accent = accent)
            }
          }

          // Short Tap with visual gesture icons + 1-line dynamic explanation
          Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
              text = stringResource(R.string.prefs_hafiz_short_press_title),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              GestureIconTile(
                label = stringResource(R.string.hafiz_rule_action_reveal),
                selected = shortPressStyle == HafizRevealStyle.REVEAL,
                accent = accent,
                onClick = { onSelectShortPress(HafizRevealStyle.REVEAL) },
                icon = { tint -> RevealLineGlyph(tint = tint, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.weight(1f)
              )
              GestureIconTile(
                label = stringResource(R.string.hafiz_rule_action_word),
                selected = shortPressStyle == HafizRevealStyle.WORD_BY_WORD,
                accent = accent,
                onClick = { onSelectShortPress(HafizRevealStyle.WORD_BY_WORD) },
                icon = { tint -> StepWordGlyph(tint = tint, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.weight(1f)
              )
            }
            val tapDescRes = when {
              shortPressStyle == HafizRevealStyle.WORD_BY_WORD -> R.string.hafiz_tap_desc_word
              perPage -> R.string.hafiz_tap_desc_reveal_page
              else -> R.string.hafiz_tap_desc_reveal_ayah
            }
            Text(
              text = stringResource(tapDescRes),
              style = MaterialTheme.typography.bodySmall,
              fontSize = 11.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }

          // Long Press with visual gesture icons + 1-line dynamic explanation
          Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
              text = stringResource(R.string.prefs_hafiz_long_press_title),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              GestureIconTile(
                label = stringResource(R.string.hafiz_rule_action_peek),
                selected = longPressStyle == HafizRevealStyle.PEEK,
                accent = accent,
                onClick = { onSelectLongPress(HafizRevealStyle.PEEK) },
                icon = { tint -> PeekEyeGlyph(tint = tint, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.weight(1f)
              )
              GestureIconTile(
                label = stringResource(R.string.hafiz_rule_action_continuous),
                selected = longPressStyle == HafizRevealStyle.WORD_BY_WORD_CONTINUOUS,
                accent = accent,
                onClick = { onSelectLongPress(HafizRevealStyle.WORD_BY_WORD_CONTINUOUS) },
                icon = { tint -> StreamWordsGlyph(tint = tint, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.weight(1f)
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              GestureIconTile(
                label = stringResource(
                  if (perPage) R.string.hafiz_rule_action_until_ayah else R.string.hafiz_rule_action_reveal
                ),
                selected = longPressStyle == HafizRevealStyle.REVEAL,
                accent = accent,
                onClick = { onSelectLongPress(HafizRevealStyle.REVEAL) },
                icon = { tint ->
                  if (perPage) {
                    RevealUntilGlyph(tint = tint, modifier = Modifier.size(16.dp))
                  } else {
                    RevealLineGlyph(tint = tint, modifier = Modifier.size(16.dp))
                  }
                },
                modifier = Modifier.weight(1f)
              )
              GestureIconTile(
                label = stringResource(R.string.hafiz_rule_action_off),
                selected = longPressStyle == HafizRevealStyle.NONE,
                accent = accent,
                onClick = { onSelectLongPress(HafizRevealStyle.NONE) },
                icon = { tint -> OffSlashGlyph(tint = tint, modifier = Modifier.size(15.dp)) },
                modifier = Modifier.weight(1f)
              )
            }
            val holdDescRes = when (longPressStyle) {
              HafizRevealStyle.PEEK -> R.string.hafiz_hold_desc_peek
              HafizRevealStyle.WORD_BY_WORD_CONTINUOUS -> R.string.hafiz_hold_desc_continuous
              HafizRevealStyle.NONE -> R.string.hafiz_hold_desc_off
              HafizRevealStyle.REVEAL, HafizRevealStyle.WORD_BY_WORD ->
                if (perPage) R.string.hafiz_hold_desc_until_ayah else R.string.hafiz_hold_desc_reveal_ayah
            }
            Text(
              text = stringResource(holdDescRes),
              style = MaterialTheme.typography.bodySmall,
              fontSize = 11.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }

          if (perPage) {
            CompactToggleRow(
              title = stringResource(R.string.prefs_hafiz_swipe_enabled_title),
              checked = swipeEnabled,
              onCheckedChange = onToggleSwipe
            )
            if (isDualPage) {
              CompactToggleRow(
                title = stringResource(R.string.prefs_hafiz_dual_page_unified_title),
                checked = dualPageUnified,
                onCheckedChange = onToggleDualPageUnified
              )
            }
          }
        }
      }
    }
  }

  @Composable
  private fun VisualPreviewOptionCard(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit
  ) {
    val bg = if (selected) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
    val border = if (selected) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = bg,
      border = BorderStroke(if (selected) 1.5.dp else 1.dp, border),
      modifier = modifier
        .clip(RoundedCornerShape(12.dp))
        .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        preview()
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
          color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }

  @Composable
  private fun MiniMaskPagePreview(
    useTint: Boolean,
    showAyahNumbers: Boolean,
    isDark: Boolean,
    accent: Color
  ) {
    val paperBg = if (isDark) Color(0xFF141917) else Color(0xFFFAF6EE)
    val ink = if (isDark) Color(0xFFE5DFD0) else Color(0xFF282D2A)
    val tintBar = if (isDark) Color(0x36FFFFFF) else Color(0x28262B28)
    val goldDot = if (isDark) Color(0xFFD2AE66) else Color(0xFF9E7B34)
    val border = if (isDark) Color(0x28D2AE66) else Color(0x289E7B34)

    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(44.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(paperBg)
        .border(1.dp, border, RoundedCornerShape(8.dp))
    ) {
      val padX = 10.dp.toPx()
      val lineH = 4.dp.toPx()
      val usableW = size.width - padX * 2f
      val ys = listOf(size.height * 0.22f, size.height * 0.50f, size.height * 0.78f)
      val r = CornerRadius(lineH / 2f, lineH / 2f)

      // Top line: revealed ayah text
      drawRoundRect(
        color = ink.copy(alpha = 0.78f),
        topLeft = Offset(padX + usableW * 0.14f, ys[0] - lineH / 2f),
        size = Size(usableW * 0.86f, lineH),
        cornerRadius = r
      )
      drawCircle(color = goldDot, radius = 2.4.dp.toPx(), center = Offset(padX + 3.dp.toPx(), ys[0]))

      // Lower 2 lines: hidden ayahs (blank paper vs subtle tint bar)
      for (idx in 1..2) {
        val y = ys[idx]
        if (useTint) {
          val barLeft = if (showAyahNumbers) padX + 10.dp.toPx() else padX
          drawRoundRect(
            color = tintBar,
            topLeft = Offset(barLeft, y - lineH * 0.75f),
            size = Size((size.width - padX - barLeft).coerceAtLeast(8f), lineH * 1.5f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
          )
        } else {
          // Blank paper: subtle dashed cue line only
          val barLeft = if (showAyahNumbers) padX + 10.dp.toPx() else padX
          drawLine(
            color = accent.copy(alpha = 0.18f),
            start = Offset(barLeft, y + 2.dp.toPx()),
            end = Offset(size.width - padX, y + 2.dp.toPx()),
            strokeWidth = 1.dp.toPx(),
            cap = StrokeCap.Round
          )
        }
        if (showAyahNumbers) {
          drawCircle(color = goldDot, radius = 2.4.dp.toPx(), center = Offset(padX + 3.dp.toPx(), y))
        }
      }
    }
  }

  @Composable
  private fun MiniOrderPagePreview(
    perPage: Boolean,
    isDark: Boolean,
    accent: Color
  ) {
    val paperBg = if (isDark) Color(0xFF141917) else Color(0xFFFAF6EE)
    val ink = if (isDark) Color(0xFFE5DFD0) else Color(0xFF282D2A)
    val mutedBar = if (isDark) Color(0x28FFFFFF) else Color(0x1E262B28)
    val border = if (isDark) Color(0x28FFFFFF) else Color(0x22000000)

    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(44.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(paperBg)
        .border(1.dp, border, RoundedCornerShape(8.dp))
    ) {
      val padX = 10.dp.toPx()
      val lineH = 4.5.dp.toPx()
      val usableW = size.width - padX * 2f
      val ys = listOf(size.height * 0.22f, size.height * 0.50f, size.height * 0.78f)
      val r = CornerRadius(lineH / 2f, lineH / 2f)

      if (perPage) {
        // Sequential top -> bottom: lines 1 & 2 revealed, line 3 hidden
        drawRoundRect(ink.copy(alpha = 0.8f), Offset(padX, ys[0] - lineH / 2f), Size(usableW, lineH), r)
        drawRoundRect(accent, Offset(padX, ys[1] - lineH / 2f), Size(usableW, lineH), r)
        drawRoundRect(mutedBar, Offset(padX, ys[2] - lineH / 2f), Size(usableW, lineH), r)
      } else {
        // Any ayah: line 1 hidden, middle line tapped & revealed, line 3 hidden
        drawRoundRect(mutedBar, Offset(padX, ys[0] - lineH / 2f), Size(usableW, lineH), r)
        drawRoundRect(accent, Offset(padX, ys[1] - lineH / 2f), Size(usableW, lineH), r)
        drawRoundRect(mutedBar, Offset(padX, ys[2] - lineH / 2f), Size(usableW, lineH), r)
        drawCircle(
          color = accent.copy(alpha = 0.25f),
          radius = 7.dp.toPx(),
          center = Offset(size.width * 0.5f, ys[1])
        )
      }
    }
  }

  @Composable
  private fun GestureIconTile(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
    modifier: Modifier = Modifier
  ) {
    val bg = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface
    val border = if (selected) accent.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val contentColor = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
      modifier = modifier
        .height(38.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(bg)
        .border(1.dp, border, RoundedCornerShape(10.dp))
        .clickable(role = Role.RadioButton, onClick = onClick)
        .padding(horizontal = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
      icon(contentColor)
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontSize = 11.5.sp,
        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
        color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }

  @Composable
  private fun TuneSlidersGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
      val stroke = 1.5.dp.toPx()
      val y1 = size.height * 0.30f
      val y2 = size.height * 0.70f
      drawLine(tint, Offset(0f, y1), Offset(size.width, y1), stroke, StrokeCap.Round)
      drawLine(tint, Offset(0f, y2), Offset(size.width, y2), stroke, StrokeCap.Round)
      drawCircle(tint, radius = 2.1.dp.toPx(), center = Offset(size.width * 0.32f, y1))
      drawCircle(tint, radius = 2.1.dp.toPx(), center = Offset(size.width * 0.70f, y2))
    }
  }

  @Composable
  private fun RevealLineGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
      val h = 2.4.dp.toPx()
      val r = CornerRadius(h / 2f, h / 2f)
      drawRoundRect(tint, Offset(size.width * 0.1f, size.height * 0.25f), Size(size.width * 0.8f, h), r)
      drawRoundRect(tint.copy(alpha = 0.35f), Offset(size.width * 0.1f, size.height * 0.62f), Size(size.width * 0.8f, h), r)
    }
  }

  @Composable
  private fun StepWordGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
      val h = 3.2.dp.toPx()
      val y = size.height / 2f - h / 2f
      val gap = 2.dp.toPx()
      val w = (size.width - gap * 2f) / 3f
      val r = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
      drawRoundRect(tint, Offset(0f, y), Size(w, h), r)
      drawRoundRect(tint, Offset(w + gap, y), Size(w, h), r)
      drawRoundRect(tint.copy(alpha = 0.3f), Offset((w + gap) * 2f, y), Size(w, h), r)
    }
  }

  @Composable
  private fun StreamWordsGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
      val cy = size.height / 2f
      drawCircle(tint, radius = 2.dp.toPx(), center = Offset(size.width * 0.16f, cy))
      drawCircle(tint.copy(alpha = 0.7f), radius = 2.dp.toPx(), center = Offset(size.width * 0.44f, cy))
      val arrow = Path().apply {
        moveTo(size.width * 0.68f, cy - 3.dp.toPx())
        lineTo(size.width * 0.90f, cy)
        lineTo(size.width * 0.68f, cy + 3.dp.toPx())
      }
      drawPath(arrow, tint, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
    }
  }

  @Composable
  private fun PeekEyeGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
      val path = Path().apply {
        moveTo(size.width * 0.08f, size.height * 0.5f)
        quadraticTo(size.width * 0.5f, size.height * 0.10f, size.width * 0.92f, size.height * 0.5f)
        quadraticTo(size.width * 0.5f, size.height * 0.90f, size.width * 0.08f, size.height * 0.5f)
        close()
      }
      drawPath(path, tint, style = Stroke(width = 1.5.dp.toPx()))
      drawCircle(tint, radius = 2.2.dp.toPx(), center = Offset(size.width * 0.5f, size.height * 0.5f))
    }
  }

  @Composable
  private fun RevealUntilGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
      val h = 2.2.dp.toPx()
      val r = CornerRadius(h / 2f, h / 2f)
      drawRoundRect(tint, Offset(size.width * 0.1f, size.height * 0.16f), Size(size.width * 0.8f, h), r)
      drawRoundRect(tint, Offset(size.width * 0.1f, size.height * 0.44f), Size(size.width * 0.8f, h), r)
      // Down pointer indicating "down to here"
      val arrow = Path().apply {
        moveTo(size.width * 0.32f, size.height * 0.72f)
        lineTo(size.width * 0.50f, size.height * 0.92f)
        lineTo(size.width * 0.68f, size.height * 0.72f)
      }
      drawPath(arrow, tint, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
    }
  }

  @Composable
  private fun OffSlashGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
      val stroke = 1.5.dp.toPx()
      val radius = size.minDimension * 0.38f
      drawCircle(tint, radius = radius, style = Stroke(width = stroke))
      drawLine(
        color = tint,
        start = Offset(size.width * 0.24f, size.height * 0.24f),
        end = Offset(size.width * 0.76f, size.height * 0.76f),
        strokeWidth = stroke,
        cap = StrokeCap.Round
      )
    }
  }

  @Composable
  private fun SegmentedPill(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
  ) {
    val bg = if (selected) {
      accent.copy(alpha = 0.16f)
    } else {
      MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
    }
    val borderColor = if (selected) accent.copy(alpha = 0.55f) else Color.Transparent
    val textColor = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
      modifier = modifier
        .height(32.dp)
        .clip(RoundedCornerShape(9.dp))
        .background(bg)
        .border(1.dp, borderColor, RoundedCornerShape(9.dp))
        .alpha(if (enabled) 1f else 0.38f)
        .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)
        .padding(horizontal = 6.dp),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = textColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }

  @Composable
  private fun CompactToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clickable(role = Role.Switch) { onCheckedChange(!checked) }
        .padding(vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f)
      )
      Spacer(modifier = Modifier.width(10.dp))
      Switch(
        checked = checked,
        onCheckedChange = onCheckedChange
      )
    }
  }

  companion object {
    private const val MAX_FIRST_WORDS = 3
  }
}
