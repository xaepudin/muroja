package com.quran.labs.androidquran.ui.preference

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceManager
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.data.Constants
import com.quran.labs.androidquran.data.ListRowDensity
import com.quran.labs.androidquran.ui.util.TypefaceManager
import com.quran.labs.androidquran.util.QuranSettings
import com.quran.labs.androidquran.util.QuranUtils
import com.quran.mobile.feature.pagetheme.PageTheme
import com.quran.mobile.feature.pagetheme.PageThemeConstants
import kotlin.math.roundToInt
import com.quran.mobile.feature.pagetheme.R as PageThemeR

enum class SettingsSection(@StringRes val titleRes: Int) {
  ROOT(R.string.menu_settings),
  READING(R.string.settings_hub_reading),
  HOME(R.string.settings_hub_home),
  TRANSLATIONS(R.string.settings_hub_translations),
  AUDIO(R.string.settings_hub_audio),
  GUIDE(R.string.settings_hub_guide)
}

@Immutable
data class MurojaSettingsUiState(
  val appTheme: String,
  val pageTheme: String,
  val pageAppearance: String,
  val isNightPage: Boolean,
  val nightTextBrightness: Int,
  val nightBackgroundBrightness: Int,
  val hasOldBackgroundOption: Boolean,
  val useOldBackground: Boolean,
  val showPageType: Boolean,
  val pageTypeLabel: String,
  val overlayPageInfo: Boolean,
  val displayMarkerPopup: Boolean,
  val highlightBookmarks: Boolean,
  val volumeKeyNavigation: Boolean,
  val keepNavigationBar: Boolean,
  val dualPageEnabled: Boolean,
  val splitPageAndTranslation: Boolean,
  val showOrientationOptions: Boolean,
  val lockOrientation: Boolean,
  val landscapeOrientation: Boolean,
  val activeTranslationsCount: Int,
  val ayahBeforeTranslation: Boolean,
  val useDyslexicFont: Boolean,
  val ayahTextSize: Int,
  val translationTextSize: Int,
  val preferStreaming: Boolean,
  val downloadAmountValue: String,
  val listRowDensity: String,
  val showKhatamPlan: Boolean,
  val showJuzTab: Boolean,
  val hifzDeadlinesEnabled: Boolean,
  val suraTranslatedName: Boolean,
  val isArabicUi: Boolean,
  val showSyncAccount: Boolean
) {
  val matchAppTheme: Boolean
    get() = pageAppearance == PageThemeConstants.PAGE_APPEARANCE_AUTOMATIC

  val density: ListRowDensity
    get() = ListRowDensity.fromKey(listRowDensity)

  companion object {
    fun read(
      context: Context,
      settings: QuranSettings,
      showPageType: Boolean,
      showOrientationOptions: Boolean,
      showSyncAccount: Boolean
    ): MurojaSettingsUiState {
      val prefs = PreferenceManager.getDefaultSharedPreferences(context)
      val defaultDual = context.resources.getBoolean(R.bool.use_tablet_interface_by_default)
      return MurojaSettingsUiState(
        appTheme = prefs.getString(Constants.PREF_APP_THEME, Constants.THEME_DEFAULT)
          ?: Constants.THEME_DEFAULT,
        pageTheme = settings.pageTheme,
        pageAppearance = settings.pageAppearance,
        isNightPage = settings.isNightMode,
        nightTextBrightness = settings.nightModeTextBrightness.coerceIn(
          PageThemeConstants.MIN_NIGHT_MODE_TEXT_BRIGHTNESS,
          255
        ),
        nightBackgroundBrightness = settings.nightModeBackgroundBrightness.coerceIn(
          0,
          PageThemeConstants.MAX_NIGHT_MODE_BACKGROUND_BRIGHTNESS
        ),
        hasOldBackgroundOption = settings.hasOldBackgroundOption(),
        useOldBackground = settings.useOldBackground(),
        showPageType = showPageType,
        pageTypeLabel = settings.pageType.replaceFirstChar { it.uppercaseChar() },
        overlayPageInfo = prefs.getBoolean(Constants.PREF_OVERLAY_PAGE_INFO, true),
        displayMarkerPopup = prefs.getBoolean(Constants.PREF_DISPLAY_MARKER_POPUP, true),
        highlightBookmarks = prefs.getBoolean(Constants.PREF_HIGHLIGHT_BOOKMARKS, true),
        volumeKeyNavigation = prefs.getBoolean(Constants.PREF_USE_VOLUME_KEY_NAV, false),
        keepNavigationBar = settings.isKeepNavigationBarVisible,
        dualPageEnabled = prefs.getBoolean(Constants.PREF_DUAL_PAGE_ENABLED, defaultDual),
        splitPageAndTranslation = prefs.getBoolean(Constants.PREF_SPLIT_PAGE_AND_TRANSLATION, false),
        showOrientationOptions = showOrientationOptions,
        lockOrientation = prefs.getBoolean(Constants.PREF_LOCK_ORIENTATION, false),
        landscapeOrientation = prefs.getBoolean(Constants.PREF_LANDSCAPE_ORIENTATION, false),
        activeTranslationsCount = settings.activeTranslations.size,
        ayahBeforeTranslation = prefs.getBoolean(Constants.PREF_AYAH_BEFORE_TRANSLATION, true),
        useDyslexicFont = prefs.getBoolean(Constants.PREF_USE_DYSLEXIC_FONT, false),
        ayahTextSize = prefs.getInt(Constants.PREF_AYAH_TEXT_SIZE, Constants.DEFAULT_TEXT_SIZE)
          .coerceIn(14, 40),
        translationTextSize = prefs.getInt(
          Constants.PREF_TRANSLATION_TEXT_SIZE,
          Constants.DEFAULT_TEXT_SIZE
        ).coerceIn(12, 40),
        preferStreaming = prefs.getBoolean(Constants.PREF_PREFER_STREAMING, false),
        downloadAmountValue = prefs.getString(Constants.PREF_DOWNLOAD_AMOUNT, "1") ?: "1",
        listRowDensity = prefs.getString(Constants.PREF_LIST_ROW_DENSITY, "standard") ?: "standard",
        showKhatamPlan = settings.isShowKhatamPlan,
        showJuzTab = settings.isShowJuzTab,
        hifzDeadlinesEnabled = settings.isHifzDeadlinesEnabled,
        suraTranslatedName = prefs.getBoolean(Constants.PREF_SURA_TRANSLATED_NAME, false),
        isArabicUi = QuranUtils.getCurrentLocale().language == "ar",
        showSyncAccount = showSyncAccount
      )
    }
  }
}

@Stable
interface MurojaSettingsCallbacks {
  fun onSelectSection(section: SettingsSection)
  fun onAppThemeChanged(themeValue: String)
  fun onPagePaperSelected(paper: String)
  fun onMatchAppThemeChanged(matchAppTheme: Boolean)
  fun onNightTextBrightnessChanged(brightness: Int)
  fun onNightBackgroundBrightnessChanged(brightness: Int)
  fun onUseOldBackgroundChanged(useOldBackground: Boolean)
  fun onToggleBooleanPref(key: String, checked: Boolean)
  fun onIntPrefChanged(key: String, value: Int)
  fun onStringPrefChanged(key: String, value: String)
  fun onToggleArabicUi(enabled: Boolean)
  fun onOpenPageType()
  fun onOpenTranslations()
  fun onOpenAudioManager()
  fun onPickDownloadAmount()
  fun onOpenBackupAndStorage()
  fun onOpenSyncAccount()
  fun onReplayWelcomeTour()
  fun onResetTips()
}

@Immutable
private data class SettingsColors(
  val canvas: Color,
  val card: Color,
  val stroke: Color,
  val divider: Color,
  val textPrimary: Color,
  val textMuted: Color,
  val accent: Color,
  val accentSoft: Color,
  val pillBg: Color
)

@Immutable
private data class SettingsRowMetrics(
  val minHeight: Dp,
  val verticalPadding: Dp,
  val badgeSize: Dp,
  val iconSize: Dp,
  val titleSize: TextUnit,
  val valueSize: TextUnit
)

private val CardShape = RoundedCornerShape(16.dp)
private val SwatchShape = RoundedCornerShape(12.dp)
private val BadgeShape = RoundedCornerShape(10.dp)
private val SegTrackShape = RoundedCornerShape(11.dp)
private val SegItemShape = RoundedCornerShape(8.dp)
private val PillShape = RoundedCornerShape(999.dp)

private fun ListRowDensity.toSettingsMetrics(): SettingsRowMetrics = when (this) {
  ListRowDensity.COMPACT -> SettingsRowMetrics(
    minHeight = 46.dp,
    verticalPadding = 6.dp,
    badgeSize = 28.dp,
    iconSize = 16.dp,
    titleSize = 14.sp,
    valueSize = 12.5.sp
  )
  ListRowDensity.STANDARD -> SettingsRowMetrics(
    minHeight = 56.dp,
    verticalPadding = 10.dp,
    badgeSize = 32.dp,
    iconSize = 18.dp,
    titleSize = 15.sp,
    valueSize = 13.sp
  )
  ListRowDensity.COMFORTABLE -> SettingsRowMetrics(
    minHeight = 66.dp,
    verticalPadding = 14.dp,
    badgeSize = 36.dp,
    iconSize = 20.dp,
    titleSize = 16.sp,
    valueSize = 13.5.sp
  )
}

@Composable
private fun rememberSettingsColors(): SettingsColors {
  val context = LocalContext.current
  val isDark = isSystemInDarkTheme()
  return remember(context, isDark) {
    val accent = Color(ContextCompat.getColor(context, R.color.accent_navy_gold))
    SettingsColors(
      canvas = Color(ContextCompat.getColor(context, R.color.surface)),
      card = Color(ContextCompat.getColor(context, R.color.secondary_dark_background)),
      stroke = Color(ContextCompat.getColor(context, R.color.card_stroke_color)),
      divider = Color(ContextCompat.getColor(context, R.color.card_stroke_color)),
      textPrimary = Color(ContextCompat.getColor(context, R.color.text_primary)),
      textMuted = Color(ContextCompat.getColor(context, R.color.sura_details_color)),
      accent = accent,
      accentSoft = accent.copy(alpha = if (isDark) 0.18f else 0.12f),
      pillBg = Color(ContextCompat.getColor(context, R.color.chip_background_unselected))
    )
  }
}

@Composable
fun MurojaSettingsScreen(
  section: SettingsSection,
  state: MurojaSettingsUiState,
  callbacks: MurojaSettingsCallbacks
) {
  val colors = rememberSettingsColors()
  val metrics = remember(state.density) { state.density.toSettingsMetrics() }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.canvas)
  ) {
    AnimatedContent(
      targetState = section,
      transitionSpec = {
        fadeIn(tween(110, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(70))
      },
      label = "settings_section_transition"
    ) { activeSection ->
      when (activeSection) {
        SettingsSection.ROOT -> SettingsRootHub(state, colors, metrics, callbacks)
        SettingsSection.READING -> ReadingSubScreen(state, colors, metrics, callbacks)
        SettingsSection.HOME -> HomeLayoutSubScreen(state, colors, metrics, callbacks)
        SettingsSection.TRANSLATIONS -> TranslationsSubScreen(
          state,
          colors,
          metrics,
          callbacks
        )
        SettingsSection.AUDIO -> AudioSubScreen(state, colors, metrics, callbacks)
        SettingsSection.GUIDE -> GuideSubScreen(colors, metrics, callbacks)
      }
    }
  }
}

@Composable
private fun rememberArabicPreviewFont(): FontFamily {
  val context = LocalContext.current
  return remember(context) {
    runCatching { FontFamily(TypefaceManager.getMeQuranTypeface(context)) }
      .getOrDefault(FontFamily.Serif)
  }
}

@Composable
private fun SettingsRootHub(
  state: MurojaSettingsUiState,
  colors: SettingsColors,
  metrics: SettingsRowMetrics,
  callbacks: MurojaSettingsCallbacks
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .navigationBarsPadding()
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    AppThemeCard(
      appTheme = state.appTheme,
      colors = colors,
      metrics = metrics,
      onAppThemeChanged = callbacks::onAppThemeChanged
    )

    if (state.showSyncAccount) {
      SettingsCard(colors) {
        HubRow(
          icon = QuranIcons.Sync,
          title = stringResource(com.quran.mobile.feature.sync.R.string.quran_sync_settings_category),
          accentIcon = true,
          colors = colors,
          metrics = metrics,
          onClick = callbacks::onOpenSyncAccount
        )
      }
    }

    SectionKicker(stringResource(R.string.settings_hub_section_preferences), colors)
    SettingsCard(colors) {
      HubRow(
        icon = QuranIcons.MenuBook,
        title = stringResource(R.string.settings_hub_reading),
        accentIcon = true,
        colors = colors,
        metrics = metrics,
        onClick = { callbacks.onSelectSection(SettingsSection.READING) }
      )
      CardDivider(colors)
      HubRow(
        icon = QuranIcons.CollectionsBookmark,
        title = stringResource(R.string.settings_hub_home),
        accentIcon = true,
        colors = colors,
        metrics = metrics,
        onClick = { callbacks.onSelectSection(SettingsSection.HOME) }
      )
      CardDivider(colors)
      HubRow(
        icon = QuranIcons.Translate,
        title = stringResource(R.string.settings_hub_translations),
        accentIcon = true,
        colors = colors,
        metrics = metrics,
        onClick = { callbacks.onSelectSection(SettingsSection.TRANSLATIONS) }
      )
      CardDivider(colors)
      HubRow(
        icon = QuranIcons.PlayArrow,
        title = stringResource(R.string.settings_hub_audio),
        accentIcon = true,
        colors = colors,
        metrics = metrics,
        onClick = { callbacks.onSelectSection(SettingsSection.AUDIO) }
      )
    }

    SectionKicker(stringResource(R.string.settings_hub_section_space_data), colors)
    SettingsCard(colors) {
      HubRow(
        icon = QuranIcons.ArrowCircleDown,
        title = stringResource(R.string.settings_hub_backup),
        accentIcon = false,
        colors = colors,
        metrics = metrics,
        onClick = callbacks::onOpenBackupAndStorage
      )
      CardDivider(colors)
      HubRow(
        icon = QuranIcons.Star,
        title = stringResource(R.string.settings_hub_guide),
        accentIcon = false,
        colors = colors,
        metrics = metrics,
        onClick = { callbacks.onSelectSection(SettingsSection.GUIDE) }
      )
    }

    Spacer(Modifier.height(8.dp))
  }
}

@Composable
private fun AppThemeCard(
  appTheme: String,
  colors: SettingsColors,
  metrics: SettingsRowMetrics,
  onAppThemeChanged: (String) -> Unit
) {
  SettingsCard(colors) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconBadge(QuranIcons.Settings, accent = true, colors = colors, metrics = metrics)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.settings_hub_app_theme),
            fontSize = metrics.titleSize,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary
          )
          Text(
            text = stringResource(R.string.settings_hub_app_theme_scope),
            fontSize = 12.sp,
            color = colors.textMuted
          )
        }
      }
      Spacer(Modifier.height(10.dp))
      val autoLabel = stringResource(R.string.settings_hub_theme_auto)
      val lightLabel = stringResource(PageThemeR.string.theme_light)
      val darkLabel = stringResource(PageThemeR.string.theme_dark)
      val themeOptions = remember(autoLabel, lightLabel, darkLabel) {
        listOf(
          Triple(Constants.THEME_DEFAULT, autoLabel, IconAutoTheme),
          Triple(Constants.THEME_LIGHT, lightLabel, IconLightTheme),
          Triple(Constants.THEME_DARK, darkLabel, IconDarkTheme)
        )
      }
      SegmentedIconControl(
        options = themeOptions,
        selectedValue = appTheme,
        colors = colors,
        onSelect = onAppThemeChanged
      )
    }
  }
}

@Composable
private fun MushafPageThemeCard(
  state: MurojaSettingsUiState,
  colors: SettingsColors,
  metrics: SettingsRowMetrics,
  arabicFont: FontFamily,
  callbacks: MurojaSettingsCallbacks
) {
  val previewArabic = stringResource(PageThemeR.string.page_theme_preview_text)
  val selectedPaper = when {
    state.isNightPage -> PAPER_DARK
    PageTheme.fromKey(state.pageTheme) == PageTheme.Sepia -> PAPER_SEPIA
    else -> PAPER_LIGHT
  }

  var liveTextBrightness by remember(state.nightTextBrightness) {
    mutableIntStateOf(state.nightTextBrightness)
  }
  var liveBgBrightness by remember(state.nightBackgroundBrightness) {
    mutableIntStateOf(state.nightBackgroundBrightness)
  }

  SettingsCard(colors) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconBadge(QuranIcons.MenuBook, accent = true, colors = colors, metrics = metrics)
          Spacer(Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.settings_hub_mushaf_page),
              fontSize = metrics.titleSize,
              fontWeight = FontWeight.SemiBold,
              color = colors.textPrimary
            )
            Text(
              text = stringResource(R.string.settings_hub_mushaf_page_scope),
              fontSize = 12.sp,
              color = colors.textMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        Spacer(Modifier.height(12.dp))

        val lightBrush = remember(state.useOldBackground) {
          if (state.useOldBackground) {
            SolidColor(Color(0xFFFFF4CB))
          } else {
            Brush.horizontalGradient(
              listOf(Color(0xFFE6E4DE), Color(0xFFFFFFFF), Color(0xFFFDFBEF))
            )
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          MushafPaperSwatch(
            label = stringResource(PageThemeR.string.theme_light),
            previewText = previewArabic,
            selected = selectedPaper == PAPER_LIGHT,
            paperBrush = lightBrush,
            inkColor = Color(0xFF1D1D1D),
            arabicFont = arabicFont,
            colors = colors,
            onClick = { callbacks.onPagePaperSelected(PAPER_LIGHT) },
            modifier = Modifier.weight(1f)
          )
          MushafPaperSwatch(
            label = stringResource(PageThemeR.string.page_theme_sepia),
            previewText = previewArabic,
            selected = selectedPaper == PAPER_SEPIA,
            paperBrush = SolidColor(Color(0xFFF8EBD5)),
            inkColor = Color(0xFF2B2113),
            arabicFont = arabicFont,
            colors = colors,
            onClick = { callbacks.onPagePaperSelected(PAPER_SEPIA) },
            modifier = Modifier.weight(1f)
          )
          MushafPaperSwatch(
            label = stringResource(PageThemeR.string.theme_dark),
            previewText = previewArabic,
            selected = selectedPaper == PAPER_DARK,
            paperBrush = SolidColor(Color(liveBgBrightness, liveBgBrightness, liveBgBrightness)),
            inkColor = Color(liveTextBrightness, liveTextBrightness, liveTextBrightness),
            arabicFont = arabicFont,
            colors = colors,
            onClick = { callbacks.onPagePaperSelected(PAPER_DARK) },
            modifier = Modifier.weight(1f)
          )
        }
      }

      CardDivider(colors)
      ToggleRow(
        title = stringResource(PageThemeR.string.page_theme_match_app),
        checked = state.matchAppTheme,
        colors = colors,
        metrics = metrics,
        onCheckedChange = callbacks::onMatchAppThemeChanged
      )

      AnimatedVisibility(
        visible = state.isNightPage,
        enter = expandVertically(tween(160)) + fadeIn(tween(130)),
        exit = shrinkVertically(tween(140)) + fadeOut(tween(100))
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          CardDivider(colors)
          Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            CompactSliderRow(
              title = stringResource(PageThemeR.string.prefs_night_mode_text_brightness_title),
              value = liveTextBrightness,
              valueLabel = "${((liveTextBrightness - PageThemeConstants.MIN_NIGHT_MODE_TEXT_BRIGHTNESS) * 100f / (255 - PageThemeConstants.MIN_NIGHT_MODE_TEXT_BRIGHTNESS)).roundToInt()}%",
              range = PageThemeConstants.MIN_NIGHT_MODE_TEXT_BRIGHTNESS.toFloat()..255f,
              colors = colors,
              onValueChange = { liveTextBrightness = it },
              onValueChangeFinished = { callbacks.onNightTextBrightnessChanged(liveTextBrightness) }
            )
            CompactSliderRow(
              title = stringResource(PageThemeR.string.prefs_night_mode_background_brightness_title),
              value = liveBgBrightness,
              valueLabel = "${(liveBgBrightness * 100f / PageThemeConstants.MAX_NIGHT_MODE_BACKGROUND_BRIGHTNESS).roundToInt()}%",
              range = 0f..PageThemeConstants.MAX_NIGHT_MODE_BACKGROUND_BRIGHTNESS.toFloat(),
              colors = colors,
              onValueChange = { liveBgBrightness = it },
              onValueChangeFinished = { callbacks.onNightBackgroundBrightnessChanged(liveBgBrightness) }
            )
          }
        }
      }

      if (!state.isNightPage && selectedPaper == PAPER_LIGHT && state.hasOldBackgroundOption) {
        CardDivider(colors)
        ToggleRow(
          title = stringResource(PageThemeR.string.prefs_old_background_title),
          checked = state.useOldBackground,
          colors = colors,
          metrics = metrics,
          onCheckedChange = callbacks::onUseOldBackgroundChanged
        )
      }
    }
  }
}

@Composable
private fun MushafPaperSwatch(
  label: String,
  previewText: String,
  selected: Boolean,
  paperBrush: Brush,
  inkColor: Color,
  arabicFont: FontFamily,
  colors: SettingsColors,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .clip(SwatchShape)
      .background(if (selected) colors.accentSoft else Color.Transparent)
      .border(
        width = if (selected) 1.5.dp else 1.dp,
        color = if (selected) colors.accent else colors.stroke,
        shape = SwatchShape
      )
      .clickable(role = Role.RadioButton, onClick = onClick)
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 9.dp)
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .fillMaxWidth()
          .height(38.dp)
          .clip(SegItemShape)
          .background(paperBrush)
          .border(1.dp, colors.stroke, SegItemShape)
      ) {
        Text(
          text = previewText,
          fontFamily = arabicFont,
          fontSize = 18.sp,
          color = inkColor,
          maxLines = 1
        )
      }
      Spacer(Modifier.height(6.dp))
      Text(
        text = label,
        fontSize = 12.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) colors.accent else colors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
    if (selected) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(5.dp)
          .size(16.dp)
          .clip(CircleShape)
          .background(colors.accent)
      ) {
        Icon(
          imageVector = QuranIcons.Check,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(11.dp)
        )
      }
    }
  }
}

@Composable
private fun ReadingSubScreen(
  state: MurojaSettingsUiState,
  colors: SettingsColors,
  metrics: SettingsRowMetrics,
  callbacks: MurojaSettingsCallbacks
) {
  val arabicFont = rememberArabicPreviewFont()
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .navigationBarsPadding(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    item(key = "mushaf_page_theme") {
      MushafPageThemeCard(
        state = state,
        colors = colors,
        metrics = metrics,
        arabicFont = arabicFont,
        callbacks = callbacks
      )
    }

    item(key = "section_page") {
      SectionKicker(stringResource(R.string.settings_hub_section_page), colors)
    }
    item(key = "card_page") {
      SettingsCard(colors) {
        if (state.showPageType) {
          ActionRow(
            title = stringResource(R.string.prefs_page_type_title),
            value = state.pageTypeLabel,
            colors = colors,
            metrics = metrics,
            onClick = callbacks::onOpenPageType
          )
          CardDivider(colors)
        }
        ToggleRow(
          title = stringResource(R.string.prefs_overlay_page_info_title),
          checked = state.overlayPageInfo,
          colors = colors,
          metrics = metrics,
          onCheckedChange = { callbacks.onToggleBooleanPref(Constants.PREF_OVERLAY_PAGE_INFO, it) }
        )
        CardDivider(colors)
        ToggleRow(
          title = stringResource(R.string.prefs_highlight_bookmarks_title),
          checked = state.highlightBookmarks,
          colors = colors,
          metrics = metrics,
          onCheckedChange = { callbacks.onToggleBooleanPref(Constants.PREF_HIGHLIGHT_BOOKMARKS, it) }
        )
        CardDivider(colors)
        ToggleRow(
          title = stringResource(R.string.prefs_keep_navigation_bar_title),
          checked = state.keepNavigationBar,
          colors = colors,
          metrics = metrics,
          onCheckedChange = { callbacks.onToggleBooleanPref(KEY_KEEP_NAVIGATION_BAR, it) }
        )
        CardDivider(colors)
        ToggleRow(
          title = stringResource(R.string.prefs_display_marker_title),
          checked = state.displayMarkerPopup,
          colors = colors,
          metrics = metrics,
          onCheckedChange = { callbacks.onToggleBooleanPref(Constants.PREF_DISPLAY_MARKER_POPUP, it) }
        )
        CardDivider(colors)
        ToggleRow(
          title = stringResource(R.string.prefs_volume_key_navigation_title),
          checked = state.volumeKeyNavigation,
          colors = colors,
          metrics = metrics,
          onCheckedChange = { callbacks.onToggleBooleanPref(Constants.PREF_USE_VOLUME_KEY_NAV, it) }
        )
      }
    }

    item(key = "section_screen") {
      SectionKicker(stringResource(R.string.settings_hub_section_screen), colors)
    }
    item(key = "card_screen") {
      SettingsCard(colors) {
        ToggleRow(
          title = stringResource(R.string.prefs_dual_page_mode_title),
          checked = state.dualPageEnabled,
          colors = colors,
          metrics = metrics,
          onCheckedChange = { callbacks.onToggleBooleanPref(Constants.PREF_DUAL_PAGE_ENABLED, it) }
        )
        CardDivider(colors)
        ToggleRow(
          title = stringResource(R.string.prefs_split_page_and_translation_title),
          checked = state.splitPageAndTranslation,
          enabled = state.dualPageEnabled,
          colors = colors,
          metrics = metrics,
          onCheckedChange = {
            callbacks.onToggleBooleanPref(Constants.PREF_SPLIT_PAGE_AND_TRANSLATION, it)
          }
        )
        if (state.showOrientationOptions) {
          CardDivider(colors)
          ToggleRow(
            title = stringResource(R.string.prefs_lock_orientation_title),
            checked = state.lockOrientation,
            colors = colors,
            metrics = metrics,
            onCheckedChange = { callbacks.onToggleBooleanPref(Constants.PREF_LOCK_ORIENTATION, it) }
          )
          CardDivider(colors)
          ToggleRow(
            title = stringResource(R.string.prefs_landscape_orientation_title),
            checked = state.landscapeOrientation,
            enabled = state.lockOrientation,
            colors = colors,
            metrics = metrics,
            onCheckedChange = {
              callbacks.onToggleBooleanPref(Constants.PREF_LANDSCAPE_ORIENTATION, it)
            }
          )
        }
      }
    }
  }
}

@Composable
private fun TranslationsSubScreen(
  state: MurojaSettingsUiState,
  colors: SettingsColors,
  metrics: SettingsRowMetrics,
  callbacks: MurojaSettingsCallbacks
) {
  val arabicFont = rememberArabicPreviewFont()
  var liveAyahSize by remember(state.ayahTextSize) { mutableIntStateOf(state.ayahTextSize) }
  var liveTranslationSize by remember(state.translationTextSize) {
    mutableIntStateOf(state.translationTextSize)
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .navigationBarsPadding()
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    SettingsCard(colors) {
      ActionRow(
        title = stringResource(R.string.prefs_translations),
        value = if (state.activeTranslationsCount > 0) {
          stringResource(R.string.settings_hub_active_count, state.activeTranslationsCount)
        } else {
          ""
        },
        colors = colors,
        metrics = metrics,
        onClick = callbacks::onOpenTranslations
      )
      CardDivider(colors)
      ToggleRow(
        title = stringResource(R.string.prefs_ayah_before_translation_title),
        checked = state.ayahBeforeTranslation,
        colors = colors,
        metrics = metrics,
        onCheckedChange = {
          callbacks.onToggleBooleanPref(Constants.PREF_AYAH_BEFORE_TRANSLATION, it)
        }
      )
      CardDivider(colors)
      ToggleRow(
        title = stringResource(R.string.prefs_use_dyslexic_font_title),
        checked = state.useDyslexicFont,
        colors = colors,
        metrics = metrics,
        onCheckedChange = { callbacks.onToggleBooleanPref(Constants.PREF_USE_DYSLEXIC_FONT, it) }
      )
    }

    SectionKicker(stringResource(R.string.settings_hub_section_text_size), colors)
    SettingsCard(colors) {
      Column(modifier = Modifier.padding(14.dp)) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(SwatchShape)
            .background(colors.canvas)
            .border(1.dp, colors.stroke, SwatchShape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ",
            fontFamily = arabicFont,
            fontSize = liveAyahSize.coerceIn(14, 34).sp,
            lineHeight = (liveAyahSize.coerceIn(14, 34) * 1.55f).sp,
            color = colors.textPrimary,
            textAlign = TextAlign.End,
            style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl),
            modifier = Modifier.fillMaxWidth()
          )
          Text(
            text = stringResource(R.string.settings_hub_preview_translation),
            fontSize = liveTranslationSize.coerceIn(12, 28).sp,
            lineHeight = (liveTranslationSize.coerceIn(12, 28) * 1.35f).sp,
            color = colors.textMuted,
            modifier = Modifier.fillMaxWidth()
          )
        }

        Spacer(Modifier.height(12.dp))
        CompactSliderRow(
          title = stringResource(R.string.prefs_ayah_text_title),
          value = liveAyahSize,
          valueLabel = stringResource(R.string.settings_hub_size_pt, liveAyahSize),
          range = 14f..40f,
          colors = colors,
          onValueChange = { liveAyahSize = it },
          onValueChangeFinished = {
            callbacks.onIntPrefChanged(Constants.PREF_AYAH_TEXT_SIZE, liveAyahSize)
          }
        )
        Spacer(Modifier.height(8.dp))
        CompactSliderRow(
          title = stringResource(R.string.prefs_translation_text_title),
          value = liveTranslationSize,
          valueLabel = stringResource(R.string.settings_hub_size_pt, liveTranslationSize),
          range = 12f..40f,
          colors = colors,
          onValueChange = { liveTranslationSize = it },
          onValueChangeFinished = {
            callbacks.onIntPrefChanged(Constants.PREF_TRANSLATION_TEXT_SIZE, liveTranslationSize)
          }
        )
      }
    }
  }
}

@Composable
private fun AudioSubScreen(
  state: MurojaSettingsUiState,
  colors: SettingsColors,
  metrics: SettingsRowMetrics,
  callbacks: MurojaSettingsCallbacks
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .navigationBarsPadding()
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    SectionKicker(stringResource(R.string.settings_hub_section_playback), colors)
    SettingsCard(colors) {
      ChoiceRow(
        title = stringResource(R.string.settings_hub_audio_download),
        selected = !state.preferStreaming,
        colors = colors,
        metrics = metrics,
        onClick = { callbacks.onToggleBooleanPref(Constants.PREF_PREFER_STREAMING, false) }
      )
      CardDivider(colors)
      ChoiceRow(
        title = stringResource(R.string.settings_hub_audio_stream),
        selected = state.preferStreaming,
        colors = colors,
        metrics = metrics,
        onClick = { callbacks.onToggleBooleanPref(Constants.PREF_PREFER_STREAMING, true) }
      )
    }

    SectionKicker(stringResource(R.string.settings_hub_section_downloads), colors)
    SettingsCard(colors) {
      ActionRow(
        title = stringResource(R.string.prefs_audio_manager),
        value = "",
        colors = colors,
        metrics = metrics,
        onClick = callbacks::onOpenAudioManager
      )
      CardDivider(colors)
      ActionRow(
        title = stringResource(R.string.prefs_download_amount_title),
        value = downloadAmountLabel(state.downloadAmountValue),
        colors = colors,
        metrics = metrics,
        onClick = callbacks::onPickDownloadAmount
      )
    }
  }
}

@Composable
private fun HomeLayoutSubScreen(
  state: MurojaSettingsUiState,
  colors: SettingsColors,
  metrics: SettingsRowMetrics,
  callbacks: MurojaSettingsCallbacks
) {
  val densityEntries = stringArrayResource(R.array.list_row_density_entries)
  val densityValues = stringArrayResource(R.array.list_row_density_values)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .navigationBarsPadding()
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    SectionKicker(stringResource(R.string.prefs_list_row_density_title), colors)
    SettingsCard(colors) {
      densityValues.forEachIndexed { index, value ->
        if (index > 0) CardDivider(colors)
        ChoiceRow(
          title = densityEntries.getOrElse(index) { value },
          selected = state.listRowDensity == value,
          colors = colors,
          metrics = metrics,
          onClick = { callbacks.onStringPrefChanged(Constants.PREF_LIST_ROW_DENSITY, value) }
        )
      }
    }

    SectionKicker(stringResource(R.string.settings_hub_section_home_screen), colors)
    SettingsCard(colors) {
      ToggleRow(
        title = stringResource(R.string.prefs_show_khatam_plan_title),
        checked = state.showKhatamPlan,
        colors = colors,
        metrics = metrics,
        onCheckedChange = { callbacks.onToggleBooleanPref(KEY_SHOW_KHATAM_PLAN, it) }
      )
      CardDivider(colors)
      ToggleRow(
        title = stringResource(R.string.prefs_show_juz_tab_title),
        checked = state.showJuzTab,
        colors = colors,
        metrics = metrics,
        onCheckedChange = { callbacks.onToggleBooleanPref(KEY_SHOW_JUZ_TAB, it) }
      )
      CardDivider(colors)
      ToggleRow(
        title = stringResource(R.string.hifz_deadlines_title),
        checked = state.hifzDeadlinesEnabled,
        colors = colors,
        metrics = metrics,
        onCheckedChange = { callbacks.onToggleBooleanPref(Constants.PREF_HIFZ_DEADLINES_ENABLED, it) }
      )
      CardDivider(colors)
      ToggleRow(
        title = stringResource(R.string.prefs_sura_translated_name_title),
        checked = state.suraTranslatedName,
        colors = colors,
        metrics = metrics,
        onCheckedChange = { callbacks.onToggleBooleanPref(Constants.PREF_SURA_TRANSLATED_NAME, it) }
      )
      CardDivider(colors)
      ToggleRow(
        title = stringResource(R.string.prefs_use_arabic_title),
        checked = state.isArabicUi,
        colors = colors,
        metrics = metrics,
        onCheckedChange = callbacks::onToggleArabicUi
      )
    }
  }
}

@Composable
private fun GuideSubScreen(
  colors: SettingsColors,
  metrics: SettingsRowMetrics,
  callbacks: MurojaSettingsCallbacks
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .navigationBarsPadding()
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    SettingsCard(colors) {
      ActionRow(
        title = stringResource(R.string.prefs_app_guide_title),
        value = "",
        colors = colors,
        metrics = metrics,
        onClick = callbacks::onReplayWelcomeTour
      )
      CardDivider(colors)
      ActionRow(
        title = stringResource(R.string.prefs_reset_tips_title),
        value = "",
        colors = colors,
        metrics = metrics,
        onClick = callbacks::onResetTips
      )
    }
  }
}

@Composable
private fun SectionKicker(title: String, colors: SettingsColors) {
  Text(
    text = title.uppercase(),
    fontSize = 11.5.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = 0.8.sp,
    color = colors.textMuted,
    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
  )
}

@Composable
private fun SettingsCard(
  colors: SettingsColors,
  content: @Composable ColumnScope.() -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(CardShape)
      .background(colors.card)
      .border(1.dp, colors.stroke, CardShape),
    content = content
  )
}

@Composable
private fun CardDivider(colors: SettingsColors) {
  HorizontalDivider(
    thickness = 1.dp,
    color = colors.divider,
    modifier = Modifier.padding(horizontal = 14.dp)
  )
}

@Composable
private fun IconBadge(
  icon: ImageVector,
  accent: Boolean,
  colors: SettingsColors,
  metrics: SettingsRowMetrics
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier
      .size(metrics.badgeSize)
      .clip(BadgeShape)
      .background(if (accent) colors.accentSoft else colors.pillBg)
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = if (accent) colors.accent else colors.textMuted,
      modifier = Modifier.size(metrics.iconSize)
    )
  }
}

@Composable
private fun HubRow(
  icon: ImageVector,
  title: String,
  accentIcon: Boolean,
  colors: SettingsColors,
  metrics: SettingsRowMetrics,
  onClick: () -> Unit
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = metrics.minHeight)
      .clickable(role = Role.Button, onClick = onClick)
      .padding(horizontal = 14.dp, vertical = metrics.verticalPadding)
  ) {
    IconBadge(icon, accent = accentIcon, colors = colors, metrics = metrics)
    Spacer(Modifier.width(12.dp))
    Text(
      text = title,
      fontSize = metrics.titleSize,
      fontWeight = FontWeight.Medium,
      color = colors.textPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f)
    )
    Spacer(Modifier.width(4.dp))
    Icon(
      imageVector = QuranIcons.ChevronRight,
      contentDescription = null,
      tint = colors.textMuted,
      modifier = Modifier.size(18.dp)
    )
  }
}

@Composable
private fun ActionRow(
  title: String,
  value: String,
  colors: SettingsColors,
  metrics: SettingsRowMetrics,
  onClick: () -> Unit
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = metrics.minHeight)
      .clickable(role = Role.Button, onClick = onClick)
      .padding(horizontal = 14.dp, vertical = metrics.verticalPadding)
  ) {
    Text(
      text = title,
      fontSize = metrics.titleSize,
      fontWeight = FontWeight.Medium,
      color = colors.textPrimary,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f)
    )
    if (value.isNotEmpty()) {
      Spacer(Modifier.width(8.dp))
      Text(
        text = value,
        fontSize = metrics.valueSize,
        color = colors.textMuted,
        maxLines = 1
      )
    }
    Spacer(Modifier.width(4.dp))
    Icon(
      imageVector = QuranIcons.ChevronRight,
      contentDescription = null,
      tint = colors.textMuted,
      modifier = Modifier.size(18.dp)
    )
  }
}

@Composable
private fun ChoiceRow(
  title: String,
  selected: Boolean,
  colors: SettingsColors,
  metrics: SettingsRowMetrics,
  onClick: () -> Unit
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = metrics.minHeight)
      .clickable(role = Role.RadioButton, onClick = onClick)
      .padding(horizontal = 14.dp, vertical = metrics.verticalPadding)
  ) {
    Text(
      text = title,
      fontSize = metrics.titleSize,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      color = if (selected) colors.accent else colors.textPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f)
    )
    Spacer(Modifier.width(12.dp))
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .size(20.dp)
        .clip(CircleShape)
        .background(if (selected) colors.accent else Color.Transparent)
        .border(
          width = if (selected) 0.dp else 1.5.dp,
          color = if (selected) Color.Transparent else colors.textMuted.copy(alpha = 0.45f),
          shape = CircleShape
        )
    ) {
      if (selected) {
        Icon(
          imageVector = QuranIcons.Check,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(13.dp)
        )
      }
    }
  }
}

@Composable
private fun ToggleRow(
  title: String,
  checked: Boolean,
  colors: SettingsColors,
  metrics: SettingsRowMetrics,
  enabled: Boolean = true,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = metrics.minHeight)
      .alpha(if (enabled) 1f else 0.45f)
      .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
      .padding(horizontal = 14.dp, vertical = (metrics.verticalPadding - 2.dp).coerceAtLeast(4.dp))
  ) {
    Text(
      text = title,
      fontSize = metrics.titleSize,
      fontWeight = FontWeight.Medium,
      color = colors.textPrimary,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f)
    )
    Spacer(Modifier.width(12.dp))
    Switch(
      checked = checked,
      enabled = enabled,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = colors.accent,
        uncheckedThumbColor = Color.White,
        uncheckedTrackColor = colors.textMuted.copy(alpha = 0.28f),
        uncheckedBorderColor = Color.Transparent
      )
    )
  }
}

@Composable
private fun SegmentedIconControl(
  options: List<Triple<String, String, ImageVector>>,
  selectedValue: String,
  colors: SettingsColors,
  onSelect: (String) -> Unit
) {
  Row(
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    modifier = Modifier
      .fillMaxWidth()
      .clip(SegTrackShape)
      .background(colors.pillBg)
      .padding(3.dp)
  ) {
    options.forEach { (value, label, icon) ->
      val active = value == selectedValue
      val tint = if (active) colors.accent else colors.textMuted
      Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .weight(1f)
          .clip(SegItemShape)
          .background(if (active) colors.card else Color.Transparent)
          .clickable(role = Role.RadioButton) { onSelect(value) }
          .padding(horizontal = 6.dp, vertical = 8.dp)
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = tint,
          modifier = Modifier.size(15.dp)
        )
        Text(
          text = label,
          fontSize = 13.sp,
          fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
          color = tint,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

@Composable
private fun CompactSliderRow(
  title: String,
  value: Int,
  valueLabel: String,
  range: ClosedFloatingPointRange<Float>,
  colors: SettingsColors,
  onValueChange: (Int) -> Unit,
  onValueChangeFinished: () -> Unit
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = title,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Medium,
        color = colors.textPrimary,
        modifier = Modifier.weight(1f)
      )
      Text(
        text = valueLabel,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = colors.accent,
        modifier = Modifier
          .clip(PillShape)
          .background(colors.accentSoft)
          .padding(horizontal = 8.dp, vertical = 2.dp)
      )
    }
    Slider(
      value = value.toFloat().coerceIn(range.start, range.endInclusive),
      onValueChange = { onValueChange(it.roundToInt()) },
      onValueChangeFinished = onValueChangeFinished,
      valueRange = range,
      colors = SliderDefaults.colors(
        thumbColor = colors.accent,
        activeTrackColor = colors.accent,
        inactiveTrackColor = colors.pillBg
      )
    )
  }
}

@Composable
private fun downloadAmountLabel(value: String): String {
  val entries = stringArrayResource(R.array.download_amount_preference)
  val values = stringArrayResource(R.array.download_amount_preference_values)
  val index = values.indexOf(value).coerceAtLeast(0)
  return entries.getOrElse(index) { value }
}

private val IconAutoTheme: ImageVector by lazy {
  ImageVector.Builder(
    name = "AutoTheme",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
  ).apply {
    path(
      fill = null,
      stroke = SolidColor(Color.Black),
      strokeLineWidth = 2f,
      strokeLineCap = StrokeCap.Round,
      strokeLineJoin = StrokeJoin.Round
    ) {
      moveTo(12f, 3f)
      arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
      close()
    }
    path(
      fill = SolidColor(Color.Black),
      pathFillType = PathFillType.NonZero
    ) {
      moveTo(12f, 3f)
      arcTo(9f, 9f, 0f, false, true, 12f, 21f)
      close()
    }
  }.build()
}

private val IconLightTheme: ImageVector by lazy {
  ImageVector.Builder(
    name = "LightTheme",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
  ).apply {
    path(
      fill = null,
      stroke = SolidColor(Color.Black),
      strokeLineWidth = 2f,
      strokeLineCap = StrokeCap.Round,
      strokeLineJoin = StrokeJoin.Round
    ) {
      moveTo(12f, 8f)
      arcTo(4f, 4f, 0f, true, true, 11.99f, 8f)
      close()
      moveTo(12f, 2f); lineTo(12f, 4f)
      moveTo(12f, 20f); lineTo(12f, 22f)
      moveTo(4.93f, 4.93f); lineTo(6.34f, 6.34f)
      moveTo(17.66f, 17.66f); lineTo(19.07f, 19.07f)
      moveTo(2f, 12f); lineTo(4f, 12f)
      moveTo(20f, 12f); lineTo(22f, 12f)
      moveTo(6.34f, 17.66f); lineTo(4.93f, 19.07f)
      moveTo(19.07f, 4.93f); lineTo(17.66f, 6.34f)
    }
  }.build()
}

private val IconDarkTheme: ImageVector by lazy {
  ImageVector.Builder(
    name = "DarkTheme",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
  ).apply {
    path(
      fill = null,
      stroke = SolidColor(Color.Black),
      strokeLineWidth = 2f,
      strokeLineCap = StrokeCap.Round,
      strokeLineJoin = StrokeJoin.Round
    ) {
      moveTo(21f, 12.79f)
      arcTo(9f, 9f, 0f, true, true, 11.21f, 3f)
      arcTo(7f, 7f, 0f, false, false, 21f, 12.79f)
      close()
    }
  }.build()
}

const val PAPER_LIGHT = "light"
const val PAPER_SEPIA = "sepia"
const val PAPER_DARK = "dark"

const val KEY_KEEP_NAVIGATION_BAR = "keepNavigationBarVisible"
const val KEY_SHOW_KHATAM_PLAN = "showKhatamPlan"
const val KEY_SHOW_JUZ_TAB = "showJuzTab"
