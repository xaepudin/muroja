package com.quran.labs.androidquran.ui.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.os.LocaleListCompat
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceManager
import com.quran.data.source.PageProvider
import com.quran.labs.androidquran.QuranAdvancedPreferenceActivity
import com.quran.labs.androidquran.QuranApplication
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.labs.androidquran.data.Constants
import com.quran.labs.androidquran.pageselect.PageSelectActivity
import com.quran.labs.androidquran.ui.TranslationManagerActivity
import com.quran.labs.androidquran.ui.common.MurojaOptionSheet
import com.quran.labs.androidquran.ui.common.MurojaSheetOption
import com.quran.labs.androidquran.ui.onboarding.MurojaOnboardingActivity
import com.quran.labs.androidquran.ui.preference.KEY_KEEP_NAVIGATION_BAR
import com.quran.labs.androidquran.ui.preference.KEY_SHOW_JUZ_TAB
import com.quran.labs.androidquran.ui.preference.KEY_SHOW_KHATAM_PLAN
import com.quran.labs.androidquran.ui.preference.MurojaSettingsCallbacks
import com.quran.labs.androidquran.ui.preference.MurojaSettingsScreen
import com.quran.labs.androidquran.ui.preference.MurojaSettingsUiState
import com.quran.labs.androidquran.ui.preference.PAPER_DARK
import com.quran.labs.androidquran.ui.preference.PAPER_LIGHT
import com.quran.labs.androidquran.ui.preference.PAPER_SEPIA
import com.quran.labs.androidquran.ui.preference.SettingsSection
import com.quran.labs.androidquran.util.OrientationLockUtils
import com.quran.labs.androidquran.util.QuranSettings
import com.quran.labs.androidquran.util.ThemeUtil
import com.quran.mobile.feature.downloadmanager.AudioManagerActivity
import com.quran.mobile.feature.pagetheme.PageTheme
import com.quran.mobile.feature.pagetheme.PageThemeConstants
import com.quran.mobile.feature.sync.QuranSyncActivity
import dev.zacsweers.metro.Inject

class QuranSettingsFragment : Fragment() {

  @Inject
  lateinit var pageTypes: Map<@JvmSuppressWildcards String, @JvmSuppressWildcards PageProvider>

  private val currentSection = mutableStateOf(SettingsSection.ROOT)
  private val uiState = mutableStateOf<MurojaSettingsUiState?>(null)
  private var dismissActiveSheet: (() -> Unit)? = null
  private var isFirstResume = true

  private val backCallback = object : OnBackPressedCallback(false) {
    override fun handleOnBackPressed() {
      selectSection(SettingsSection.ROOT)
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val appContext = requireContext().applicationContext
    (appContext as QuranApplication).applicationComponent.inject(this)

    savedInstanceState?.getString(STATE_SECTION)?.let { saved ->
      runCatching { SettingsSection.valueOf(saved) }.getOrNull()?.let {
        currentSection.value = it
      }
    }
    requireActivity().onBackPressedDispatcher.addCallback(this, backCallback)
  }

  override fun onSaveInstanceState(outState: Bundle) {
    super.onSaveInstanceState(outState)
    outState.putString(STATE_SECTION, currentSection.value.name)
  }

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
  ): View {
    isFirstResume = true
    refreshState()
    syncChrome()
    val callbacks = createCallbacks()
    return ComposeView(requireContext()).apply {
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
      setContent {
        QuranTheme(useDarkTheme = isSystemInDarkTheme()) {
          val state = uiState.value ?: return@QuranTheme
          MurojaSettingsScreen(
            section = currentSection.value,
            state = state,
            callbacks = callbacks
          )
        }
      }
    }
  }

  override fun onResume() {
    super.onResume()
    if (isFirstResume) {
      isFirstResume = false
    } else {
      refreshState()
    }
    syncChrome()
  }

  override fun onDestroyView() {
    dismissActiveSheet?.invoke()
    dismissActiveSheet = null
    super.onDestroyView()
  }

  fun navigateBackIfInSubPage(): Boolean {
    if (currentSection.value != SettingsSection.ROOT) {
      selectSection(SettingsSection.ROOT)
      return true
    }
    return false
  }

  private fun selectSection(section: SettingsSection) {
    currentSection.value = section
    syncChrome()
  }

  private fun syncChrome() {
    val section = currentSection.value
    backCallback.isEnabled = section != SettingsSection.ROOT
    (activity as? AppCompatActivity)?.supportActionBar?.setTitle(section.titleRes)
  }

  private fun refreshState() {
    val ctx = context ?: return
    val app = ctx.applicationContext as QuranApplication
    val settings = QuranSettings.getInstance(ctx)
    uiState.value = MurojaSettingsUiState.read(
      context = ctx,
      settings = settings,
      showPageType = pageTypes.size >= 2,
      showOrientationOptions = OrientationLockUtils.isOrientationLockSupported(resources.configuration),
      showSyncAccount = app.quranSyncManager.isConfigured
    )
  }

  private inline fun updateState(transform: (MurojaSettingsUiState) -> MurojaSettingsUiState) {
    val current = uiState.value ?: return
    uiState.value = transform(current)
  }

  private fun createCallbacks(): MurojaSettingsCallbacks = object : MurojaSettingsCallbacks {
    override fun onSelectSection(section: SettingsSection) {
      selectSection(section)
    }

    override fun onAppThemeChanged(themeValue: String) {
      val ctx = context ?: return
      updateState { it.copy(appTheme = themeValue) }
      PreferenceManager.getDefaultSharedPreferences(ctx)
        .edit()
        .putString(Constants.PREF_APP_THEME, themeValue)
        .apply()
      ThemeUtil.setTheme(themeValue)
    }

    override fun onPagePaperSelected(paper: String) {
      val ctx = context ?: return
      val settings = QuranSettings.getInstance(ctx)
      val matchApp = settings.pageAppearance == PageThemeConstants.PAGE_APPEARANCE_AUTOMATIC
      val currentlyNight = settings.isNightMode
      val newTheme: String
      val newAppearance: String
      when (paper) {
        PAPER_DARK -> {
          newTheme = settings.pageTheme
          newAppearance = if (matchApp && currentlyNight) {
            PageThemeConstants.PAGE_APPEARANCE_AUTOMATIC
          } else {
            PageThemeConstants.PAGE_APPEARANCE_DARK
          }
          settings.pageAppearance = newAppearance
        }
        PAPER_SEPIA -> {
          newTheme = PageTheme.Sepia.storageKey
          newAppearance = if (matchApp && !currentlyNight) {
            PageThemeConstants.PAGE_APPEARANCE_AUTOMATIC
          } else {
            PageThemeConstants.PAGE_APPEARANCE_LIGHT
          }
          settings.pageTheme = newTheme
          settings.pageAppearance = newAppearance
        }
        else -> {
          newTheme = PageTheme.Light.storageKey
          newAppearance = if (matchApp && !currentlyNight) {
            PageThemeConstants.PAGE_APPEARANCE_AUTOMATIC
          } else {
            PageThemeConstants.PAGE_APPEARANCE_LIGHT
          }
          settings.pageTheme = newTheme
          settings.pageAppearance = newAppearance
        }
      }
      updateState {
        it.copy(
          pageTheme = newTheme,
          pageAppearance = newAppearance,
          isNightPage = settings.isNightMode
        )
      }
    }

    override fun onMatchAppThemeChanged(matchAppTheme: Boolean) {
      val ctx = context ?: return
      val settings = QuranSettings.getInstance(ctx)
      val newAppearance = when {
        matchAppTheme -> PageThemeConstants.PAGE_APPEARANCE_AUTOMATIC
        settings.isNightMode -> PageThemeConstants.PAGE_APPEARANCE_DARK
        else -> PageThemeConstants.PAGE_APPEARANCE_LIGHT
      }
      settings.pageAppearance = newAppearance
      updateState {
        it.copy(
          pageAppearance = newAppearance,
          isNightPage = settings.isNightMode
        )
      }
    }

    override fun onNightTextBrightnessChanged(brightness: Int) {
      val ctx = context ?: return
      QuranSettings.getInstance(ctx).nightModeTextBrightness = brightness
      updateState { it.copy(nightTextBrightness = brightness) }
    }

    override fun onNightBackgroundBrightnessChanged(brightness: Int) {
      val ctx = context ?: return
      QuranSettings.getInstance(ctx).nightModeBackgroundBrightness = brightness
      updateState { it.copy(nightBackgroundBrightness = brightness) }
    }

    override fun onUseOldBackgroundChanged(useOldBackground: Boolean) {
      val ctx = context ?: return
      QuranSettings.getInstance(ctx).setUseOldBackground(useOldBackground)
      updateState { it.copy(useOldBackground = useOldBackground) }
    }

    override fun onToggleBooleanPref(key: String, checked: Boolean) {
      val ctx = context ?: return
      PreferenceManager.getDefaultSharedPreferences(ctx)
        .edit()
        .putBoolean(key, checked)
        .apply()
      updateState { s ->
        when (key) {
          Constants.PREF_OVERLAY_PAGE_INFO -> s.copy(overlayPageInfo = checked)
          Constants.PREF_HIGHLIGHT_BOOKMARKS -> s.copy(highlightBookmarks = checked)
          KEY_KEEP_NAVIGATION_BAR -> s.copy(keepNavigationBar = checked)
          Constants.PREF_DISPLAY_MARKER_POPUP -> s.copy(displayMarkerPopup = checked)
          Constants.PREF_USE_VOLUME_KEY_NAV -> s.copy(volumeKeyNavigation = checked)
          Constants.PREF_DUAL_PAGE_ENABLED -> s.copy(dualPageEnabled = checked)
          Constants.PREF_SPLIT_PAGE_AND_TRANSLATION -> s.copy(splitPageAndTranslation = checked)
          Constants.PREF_LOCK_ORIENTATION -> s.copy(lockOrientation = checked)
          Constants.PREF_LANDSCAPE_ORIENTATION -> s.copy(landscapeOrientation = checked)
          Constants.PREF_AYAH_BEFORE_TRANSLATION -> s.copy(ayahBeforeTranslation = checked)
          Constants.PREF_USE_DYSLEXIC_FONT -> s.copy(useDyslexicFont = checked)
          Constants.PREF_PREFER_STREAMING -> s.copy(preferStreaming = checked)
          KEY_SHOW_KHATAM_PLAN -> s.copy(showKhatamPlan = checked)
          KEY_SHOW_JUZ_TAB -> s.copy(showJuzTab = checked)
          Constants.PREF_HIFZ_DEADLINES_ENABLED -> s.copy(hifzDeadlinesEnabled = checked)
          Constants.PREF_SURA_TRANSLATED_NAME -> s.copy(suraTranslatedName = checked)
          else -> s
        }
      }
    }

    override fun onIntPrefChanged(key: String, value: Int) {
      val ctx = context ?: return
      PreferenceManager.getDefaultSharedPreferences(ctx)
        .edit()
        .putInt(key, value)
        .apply()
      updateState { s ->
        when (key) {
          Constants.PREF_AYAH_TEXT_SIZE -> s.copy(ayahTextSize = value)
          Constants.PREF_TRANSLATION_TEXT_SIZE -> s.copy(translationTextSize = value)
          else -> s
        }
      }
    }

    override fun onStringPrefChanged(key: String, value: String) {
      val ctx = context ?: return
      PreferenceManager.getDefaultSharedPreferences(ctx)
        .edit()
        .putString(key, value)
        .apply()
      updateState { s ->
        when (key) {
          Constants.PREF_LIST_ROW_DENSITY -> s.copy(listRowDensity = value)
          Constants.PREF_DOWNLOAD_AMOUNT -> s.copy(downloadAmountValue = value)
          else -> s
        }
      }
    }

    override fun onToggleArabicUi(enabled: Boolean) {
      updateState { it.copy(isArabicUi = enabled) }
      val localeList = if (!enabled) {
        val locales = LocaleListCompat.getDefault()
        val tags = locales.toLanguageTags().split(",")
          .filter { it != "ar" && !it.startsWith("ar-") }
        val tagString = tags.joinToString(",").ifEmpty { "en" }
        LocaleListCompat.forLanguageTags(tagString)
      } else {
        LocaleListCompat.forLanguageTags("ar-EG")
      }
      AppCompatDelegate.setApplicationLocales(localeList)
    }

    override fun onOpenPageType() {
      val host = activity ?: return
      startActivity(Intent(host, PageSelectActivity::class.java))
    }

    override fun onOpenTranslations() {
      val host = activity ?: return
      startActivity(Intent(host, TranslationManagerActivity::class.java))
    }

    override fun onOpenAudioManager() {
      val host = activity ?: return
      startActivity(Intent(host, AudioManagerActivity::class.java))
    }

    override fun onPickDownloadAmount() {
      val host = activity ?: return
      val entries = resources.getStringArray(R.array.download_amount_preference)
      val values = resources.getStringArray(R.array.download_amount_preference_values)
      val current = uiState.value?.downloadAmountValue ?: "1"
      val options = values.indices.map { i ->
        MurojaSheetOption(
          title = entries.getOrElse(i) { values[i] },
          selected = values[i] == current
        )
      }
      dismissActiveSheet?.invoke()
      dismissActiveSheet = MurojaOptionSheet.show(
        activity = host,
        title = getString(R.string.prefs_download_amount_title),
        options = options
      ) { index ->
        dismissActiveSheet = null
        val picked = values.getOrNull(index) ?: return@show
        onStringPrefChanged(Constants.PREF_DOWNLOAD_AMOUNT, picked)
      }
    }

    override fun onOpenBackupAndStorage() {
      val host = activity ?: return
      startActivity(Intent(host, QuranAdvancedPreferenceActivity::class.java))
    }

    override fun onOpenSyncAccount() {
      val host = activity ?: return
      startActivity(Intent(host, QuranSyncActivity::class.java))
    }

    override fun onReplayWelcomeTour() {
      val ctx = context ?: return
      startActivity(MurojaOnboardingActivity.intent(ctx))
    }

    override fun onResetTips() {
      val ctx = context ?: return
      QuranSettings.getInstance(ctx).resetCoachmarkTips()
      Toast.makeText(ctx, R.string.prefs_reset_tips_done, Toast.LENGTH_SHORT).show()
    }
  }

  companion object {
    private const val STATE_SECTION = "muroja_settings_section"
  }
}
