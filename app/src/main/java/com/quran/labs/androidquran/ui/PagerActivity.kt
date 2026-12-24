package com.quran.labs.androidquran.ui

import android.Manifest
import android.app.ActivityManager

import android.content.DialogInterface
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.MessageQueue
import android.os.SystemClock
import android.util.TypedValue
import android.preference.PreferenceManager
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.appcompat.widget.Toolbar
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewpager.widget.NonRestoringViewPager
import androidx.viewpager.widget.ViewPager
import androidx.viewpager.widget.ViewPager.OnPageChangeListener
import androidx.viewpager.widget.ViewPager.SimpleOnPageChangeListener
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.quran.data.core.QuranInfo
import com.quran.data.dao.BookmarksDao
import com.quran.data.model.Page
import com.quran.data.model.SuraAyah
import com.quran.data.model.bookmark.ReadingBookmarkTarget
import com.quran.data.model.selection.AyahSelection
import com.quran.data.model.selection.SelectionIndicator
import com.quran.data.model.selection.endSuraAyah
import com.quran.data.model.selection.selectionIndicator
import com.quran.data.model.selection.startSuraAyah
import com.quran.data.model.selection.withXScroll
import com.quran.labs.androidquran.BuildConfig
import com.quran.labs.androidquran.HelpActivity
import com.quran.labs.androidquran.QuranApplication
import com.quran.labs.androidquran.QuranPreferenceActivity
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.ayahsearch.AyahSearchActivity
import com.quran.labs.androidquran.common.audio.model.QariItem
import com.quran.labs.androidquran.common.audio.model.QariItem.Companion.fromQari
import com.quran.labs.androidquran.common.audio.model.playback.AudioStatus
import com.quran.labs.androidquran.common.audio.model.playback.AudioRequest
import com.quran.labs.androidquran.common.audio.repository.AudioStatusRepository
import com.quran.labs.androidquran.common.audio.repository.CurrentQariManager
import com.quran.labs.androidquran.common.ui.core.BottomToastHost
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.labs.androidquran.data.Constants
import com.quran.labs.androidquran.view.DraggableMiniBarLayout
import com.quran.labs.androidquran.data.HafizModeType
import com.quran.labs.androidquran.data.HafizPageAction
import com.quran.labs.androidquran.data.HafizPracticeMode
import com.quran.labs.androidquran.data.HafizRevealStyle
import com.quran.labs.androidquran.data.QuranDataProvider
import com.quran.labs.androidquran.data.QuranDisplayData
import com.quran.labs.androidquran.di.component.activity.PagerActivityComponent
import com.quran.labs.androidquran.feature.reading.bridge.AudioStatusRepositoryBridge
import com.quran.labs.androidquran.feature.reading.bridge.DownloadBridge
import com.quran.labs.androidquran.feature.reading.bridge.ReadingEventPresenterBridge
import com.quran.labs.androidquran.feature.reading.presenter.AudioPresenter
import com.quran.labs.androidquran.feature.reading.presenter.AudioPresenterScreen
import com.quran.labs.androidquran.feature.reading.presenter.ReadingBookmarkChange
import com.quran.labs.androidquran.feature.reading.presenter.ReadingBookmarkPresenter
import com.quran.labs.androidquran.feature.reading.presenter.RecentPagePresenter
import com.quran.labs.androidquran.feature.reading.presenter.recitation.PagerActivityRecitationPresenter
import com.quran.labs.androidquran.model.bookmark.LegacyBookmarksMigrator
import com.quran.labs.androidquran.presenter.data.QuranEventLogger
import com.quran.labs.androidquran.presenter.translationlist.TranslationListPresenter
import com.quran.labs.androidquran.service.AudioService
import com.quran.labs.androidquran.service.QuranDownloadService
import com.quran.labs.androidquran.service.util.PermissionUtil.buildPostPermissionDialog
import com.quran.labs.androidquran.service.util.PermissionUtil.canRequestPostNotificationPermission
import com.quran.labs.androidquran.service.util.PermissionUtil.havePostNotificationPermission
import com.quran.labs.androidquran.service.util.ServiceIntentHelper.getDownloadIntent
import com.quran.labs.androidquran.ui.fragment.AddTagDialog
import com.quran.labs.androidquran.ui.fragment.JumpFragment
import com.quran.labs.androidquran.ui.fragment.TabletFragment
import com.quran.labs.androidquran.ui.fragment.TagBookmarkDialog.OnBookmarkTagsUpdateListener
import com.quran.labs.androidquran.ui.fragment.TranslationFragment
import com.quran.labs.androidquran.ui.translation.TranslationDisplaySheetWrapper
import com.quran.labs.androidquran.ui.helpers.AyahSelectedListener
import com.quran.labs.androidquran.ui.helpers.AyahTracker
import com.quran.labs.androidquran.ui.helpers.JumpDestination
import com.quran.labs.androidquran.ui.helpers.QuranDisplayHelper
import com.quran.labs.androidquran.model.collection.UnifiedCollectionMigrator
import com.quran.labs.androidquran.ayahsearch.LafziSearchRepository
import com.quran.labs.androidquran.khatam.KhatamPlanRepository
import com.quran.labs.androidquran.mutashabihat.MutashabihatRepository
import com.quran.labs.androidquran.ui.collection.collectionRangeLabel
import com.quran.labs.androidquran.ui.hafiz.HafizCapsuleUiState
import com.quran.labs.androidquran.ui.hafiz.HafizGlassCapsuleBar
import com.quran.labs.androidquran.ui.hafiz.HafizOptionsSheetWrapper
import com.quran.labs.androidquran.ui.hafiz.PlaybackStartOption
import com.quran.labs.androidquran.ui.hafiz.StartPlaybackSheetWrapper
import com.quran.labs.androidquran.ui.hafiz.AddHifzEntrySheetWrapper
import com.quran.labs.androidquran.ui.hafiz.HifzPageReviewSheetWrapper
import com.quran.labs.androidquran.ui.hafiz.HifzTakrarSheetWrapper
import com.quran.labs.androidquran.ui.hafiz.TakrarConfig
import com.quran.labs.androidquran.ui.mutashabihat.MutashabihatSheetWrapper
import com.quran.labs.androidquran.ui.notes.AyahNoteSheetWrapper
import com.quran.labs.androidquran.ui.onboarding.QuietWhisperCoachmark
import com.quran.labs.androidquran.ui.onboarding.WhisperCaretPosition
import com.quran.labs.androidquran.ui.notes.AyahNotesActivity
import com.quran.mobile.collection.AyahNoteDao
import com.quran.mobile.collection.model.HifzTargetType
import com.quran.labs.androidquran.view.HafizPageProgress
import com.quran.labs.androidquran.ui.helpers.QuranNavigator
import com.quran.labs.androidquran.ui.helpers.QuranPage
import com.quran.labs.androidquran.ui.helpers.QuranPageAdapter
import com.quran.labs.androidquran.ui.helpers.SlidingPagerAdapter
import com.quran.labs.androidquran.ui.listener.AudioBarListener
import com.quran.labs.androidquran.ui.readingbookmark.createReadingBookmarkToastView
import com.quran.labs.androidquran.ui.util.ToastCompat.makeText
import com.quran.labs.androidquran.ui.util.TranslationsSpinnerAdapter
import com.quran.labs.androidquran.util.AudioUtils
import com.quran.labs.androidquran.util.OrientationLockUtils
import com.quran.labs.androidquran.util.QuranFileUtils
import com.quran.labs.androidquran.util.QuranScreenInfo
import com.quran.labs.androidquran.util.QuranSettings
import com.quran.labs.androidquran.util.QuranUtils
import com.quran.labs.androidquran.view.IconPageIndicator
import com.quran.labs.androidquran.view.QuranSpinner
import com.quran.labs.androidquran.view.SlidingUpPanelLayout
import com.quran.mobile.common.download.DownloadInfoStreams
import com.quran.mobile.di.AyahActionFragmentProvider
import com.quran.mobile.di.QuranReadingActivityComponent
import com.quran.mobile.di.QuranReadingActivityComponentProvider
import com.quran.mobile.di.QuranReadingPageComponent
import com.quran.mobile.di.QuranReadingPageComponentProvider
import com.quran.mobile.feature.audiobar.AudioBarInjector
import com.quran.mobile.feature.audiobar.AudioBarWrapper
import com.quran.mobile.feature.audiobar.presenter.AudioBarEventRepository
import com.quran.mobile.collection.AyahCollectionDao
import com.quran.mobile.collection.HifzEntryDao
import com.quran.mobile.collection.HifzWeakAyahDao
import com.quran.mobile.collection.model.HifzPageStatus
import com.quran.mobile.collection.model.HifzWeakAyah
import com.quran.mobile.feature.ayahbookmark.AyahBookmarkWrapper
import com.quran.mobile.feature.ayahbookmark.state.AyahCollectionChoice
import com.quran.mobile.feature.ayahbookmark.di.AyahBookmarkWrapperInjector
import com.quran.mobile.feature.ayahbookmark.readingbookmark.ReadingBookmarkSheetWrapper
import com.quran.mobile.feature.ayahbookmark.readingbookmark.di.ReadingBookmarkSheetWrapperInjector
import com.quran.mobile.feature.ayahmenu.AyahMenuAction
import com.quran.mobile.feature.ayahmenu.AyahMenuWrapper
import com.quran.mobile.feature.ayahmenu.PageBookmarkWrapper
import com.quran.mobile.feature.notes.NoteEditorActivity
import com.quran.mobile.feature.notes.sheet.AyahNotesWrapper
import com.quran.mobile.feature.pagetheme.PageThemeSheetWrapper
import com.quran.mobile.feature.qarilist.QariListWrapper
import com.quran.mobile.feature.qarilist.di.QariListWrapperInjector
import com.quran.mobile.feature.share.AyahShareText
import com.quran.mobile.feature.share.AyahSharer
import com.quran.mobile.feature.share.R as ShareR
import com.quran.mobile.feature.sync.SignInReminder
import com.quran.mobile.translation.model.LocalTranslation
import com.quran.mobile.translation.verse.QuranAyahInfo
import com.quran.page.common.data.QuranNaming
import com.quran.page.common.factory.PageViewFactoryProvider
import com.quran.reading.common.LineHifzCommand
import com.quran.reading.common.LineHifzConfig
import com.quran.reading.common.LineHifzProgress
import com.quran.reading.common.ReadingEventPresenter
import dev.zacsweers.metro.Inject
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.disposables.CompositeDisposable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.lang.ref.WeakReference
import java.util.concurrent.CancellationException
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Activity that displays the Quran (in Arabic or translation mode).
 *
 *
 * Essentially, this activity consists of a [ViewPager] of Quran pages (using [ ]).
 * [AudioService] is used to handle playing audio, and this is synced with
 * the display of the Quran.
 */
class PagerActivity : AppCompatActivity(), AudioBarListener, OnBookmarkTagsUpdateListener,
  AyahSelectedListener, JumpDestination, QuranReadingActivityComponentProvider,
  QuranReadingPageComponentProvider, QariListWrapperInjector,
  AudioBarInjector, AyahBookmarkWrapperInjector, ReadingBookmarkSheetWrapperInjector,
  ActivityCompat.OnRequestPermissionsResultCallback, AudioPresenterScreen,
  ReadingBookmarkPresenter.Screen {
  private var lastPopupTime: Long = 0
  private var isActionBarHidden = true
  private var shouldReconnect = false
  private var showingTranslation = false
  private var needsPermissionToDownloadOver3g = true
  private var promptDialog: AlertDialog? = null
  private var isDualPages = false
  private var hafizActionView: ImageButton? = null
  private var hafizMiniBar: View? = null
  private var hafizCapsuleContentSet: Boolean = false
  private var isFirstResume: Boolean = true
  private var isEyeCoachmarkHighlighted: Boolean = false
  private var pagePreloadIdleHandler: MessageQueue.IdleHandler? = null
  private val hafizCapsuleState = mutableStateOf(HafizCapsuleUiState())
  private var activeWeakAyahs: List<HifzWeakAyah> = emptyList()
  private var cachedAyahNotes: List<com.quran.mobile.collection.model.AyahNote> = emptyList()
  private var notedPages: Set<Int> = emptySet()
  private var isHafizSheetActive: Boolean = false
  private var suppressAutoShowActionBarUntilMs: Long = 0L
  private var hafizQuickRateBar: View? = null
  private var hafizQuickRateTitle: TextView? = null
  private var hafizQuickRateDismissedPage: Int = -1
  private var activeHifzEntryId: Long = -1L
  private var activeHifzEntryTitle: String? = null
  private var readerTopCoachmarkOverlay: ComposeView? = null
  private var readerCoachmarkOverlay: ComposeView? = null
  private var readerTopCoachmarkContentSet: Boolean = false
  private var readerBottomCoachmarkContentSet: Boolean = false
  private val readerCoachmarkState = mutableStateOf<ReaderCoachmark?>(null)
  private val readerTopCoachmarkCaretEndDp = mutableStateOf(88.dp)
  private val readerTopCoachmarkTopMarginDp = mutableStateOf(64.dp)
  private val readerBottomCoachmarkCaretEndDp = mutableStateOf(32.dp)
  private val readerBottomCoachmarkInsetDp = mutableStateOf(0.dp)

  private enum class ReaderCoachmark {
    HIFZ_START_EYE,
    HIFZ_GESTURES,
    TADABBUR_DOT,
    MUSHAF_HOLD
  }
  private var hifzQueueEntryIds: LongArray = LongArray(0)
  private var hifzQueueIndex: Int = 0
  private var takrarConfig: TakrarConfig = TakrarConfig()
  private var takrarActive: Boolean = false
  private var takrarSteps: List<Pair<SuraAyah, SuraAyah>> = emptyList()
  private var takrarStepIndex: Int = 0
  private var takrarSawPlayback: Boolean = false
  private var takrarPauseJob: kotlinx.coroutines.Job? = null
  private var hafizMiniCollapsed: Boolean = true
  private var showAudioBarInHifz: Boolean = false
  private var lastHafizProgress: HafizPageProgress? = null
  private var boundHafizTracker: AyahTracker? = null
  private var boundHafizPages: List<Int> = emptyList()
  private val hafizProgressByPage = mutableMapOf<Int, HafizPageProgress>()
  private var hafizBottomInsetPx: Int = 0
  private var hafizTopInsetPx: Int = 0
  private var isUpdatingHafizSettings = false
  private var promptedForExtraDownload = false
  private var isFoldableDeviceOpenAndVertical = false

  private var readingBookmarkToastView: View? = null
  private val bottomToastHost by lazy { BottomToastHost(this, audioStatusBar) }

  private var translationNames: Array<String> = emptyArray()
  private var translations: List<LocalTranslation>? = null
  private var activeTranslationsFilesNames: Set<String?>? = null
  private var translationsSpinnerAdapter: TranslationsSpinnerAdapter? = null

  private lateinit var audioStatusBar: AudioBarWrapper
  private lateinit var viewPager: ViewPager
  private val themePreferencesListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
    if (key in PAGE_COLOR_PREFERENCES) {
      refreshQuranPages()
    } else if (key in HAFIZ_PREFERENCES && !isUpdatingHafizSettings) {
      refreshQuranPages()
      updateHafizActionIcon()
      updateHafizMiniBar()
      bindCurrentPageHafizProgress()
    }
  }
  private lateinit var pagerAdapter: QuranPageAdapter
  private lateinit var slidingPanel: SlidingUpPanelLayout
  private lateinit var slidingPager: ViewPager
  private lateinit var slidingPageIndicator: IconPageIndicator
  private var slidingPagerAdapter: SlidingPagerAdapter? = null
  private lateinit var translationsSpinner: QuranSpinner
  private lateinit var overlay: FrameLayout
  private lateinit var toolBarArea: View

  private var requestPermissionLauncher: ActivityResultLauncher<String>? = null
  private val addNoteLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
    if (it.resultCode == RESULT_OK) signInReminder.showAfterSavingNote(this, bottomToastHost)
  }

  private var isSplitScreen = false

  private lateinit var onClearAyahModeBackCallback: OnBackPressedCallback
  private lateinit var onShowingTranslationBackCallback: OnBackPressedCallback
  private lateinit var onEndSessionBackCallback: OnBackPressedCallback

  private var lastSelectedTranslationAyah: QuranAyahInfo? = null

  @Inject lateinit var quranNavigator: QuranNavigator

  @Inject lateinit var bookmarksDao: BookmarksDao
  @Inject lateinit var collectionDao: AyahCollectionDao
  @Inject lateinit var hifzEntryDao: HifzEntryDao
  @Inject lateinit var hifzWeakAyahDao: HifzWeakAyahDao
  @Inject lateinit var ayahNoteDao: AyahNoteDao
  @Inject lateinit var lafziSearchRepository: LafziSearchRepository
  @Inject lateinit var mutashabihatRepository: MutashabihatRepository
  @Inject lateinit var khatamPlanRepository: KhatamPlanRepository
  private var khatamDwellJob: kotlinx.coroutines.Job? = null
  private var lastKhatamVisitedPage: Int? = null
  private var isKhatamSession = false
  @Inject lateinit var unifiedCollectionMigrator: UnifiedCollectionMigrator
  @Inject lateinit var recentPagePresenter: RecentPagePresenter
  @Inject lateinit var readingBookmarkPresenter: ReadingBookmarkPresenter
  @Inject lateinit var legacyBookmarksMigrator: LegacyBookmarksMigrator
  @Inject lateinit var signInReminder: SignInReminder
  @Inject lateinit var quranSettings: QuranSettings
  @Inject lateinit var quranNaming: QuranNaming
  @Inject lateinit var quranScreenInfo: QuranScreenInfo
  @Inject lateinit var ayahSharer: AyahSharer
  @Inject lateinit var audioUtils: AudioUtils
  @Inject lateinit var quranDisplayData: QuranDisplayData
  @Inject lateinit var quranInfo: QuranInfo
  @Inject lateinit var quranFileUtils: QuranFileUtils
  @Inject lateinit var audioPresenter: AudioPresenter
  @Inject lateinit var quranEventLogger: QuranEventLogger
  @Inject lateinit var audioStatusRepository: AudioStatusRepository
  @Inject lateinit var readingEventPresenter: ReadingEventPresenter
  @Inject lateinit var pageProviderFactoryProvider: PageViewFactoryProvider
  @Inject lateinit var additionalAyahPanels: Set<@JvmSuppressWildcards AyahActionFragmentProvider>
  @Inject lateinit var pagerActivityRecitationPresenter: PagerActivityRecitationPresenter
  @Inject lateinit var translationListPresenter: TranslationListPresenter
  @Inject lateinit var audioBarEventRepository: AudioBarEventRepository
  @Inject lateinit var downloadInfoStreams: DownloadInfoStreams
  @Inject lateinit var qariManager: CurrentQariManager
  @Inject lateinit var downloadBridge: DownloadBridge

  private lateinit var audioStatusRepositoryBridge: AudioStatusRepositoryBridge
  private lateinit var readingEventPresenterBridge: ReadingEventPresenterBridge
  private lateinit var windowInsetsController: WindowInsetsControllerCompat

  private var translationJob: Job? = null
  private lateinit var compositeDisposable: CompositeDisposable
  private val foregroundDisposable = CompositeDisposable()
  private val scope = MainScope()

  val pagerActivityComponent: PagerActivityComponent by lazy {
    (application as QuranApplication)
      .applicationComponent
      .activityComponentFactory()
      .generate(this)
      .pagerActivityComponentFactory()
      .generate(this)
  }

  private val handler = PagerHandler(this)

  private class PagerHandler(activity: PagerActivity) : Handler(Looper.getMainLooper()) {
    private val activity = WeakReference(activity)

    override fun handleMessage(msg: Message) {
      val activity = activity.get()
      if (activity != null) {
        if (msg.what == MSG_HIDE_ACTIONBAR) {
          val activeTip = activity.readerCoachmarkState.value
          if (activeTip != ReaderCoachmark.HIFZ_START_EYE && activeTip != ReaderCoachmark.MUSHAF_HOLD) {
            activity.toggleActionBarVisibility(false)
          }
        } else {
          super.handleMessage(msg)
        }
      }
    }
  }

  public override fun onCreate(savedInstanceState: Bundle?) {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    super.onCreate(savedInstanceState)

    // field injection
    pagerActivityComponent.inject(this)

    if (savedInstanceState == null) {
      applyHifzIntentState(intent)
    }

    isFoldableDeviceOpenAndVertical =
      savedInstanceState?.getBoolean(LAST_FOLDING_STATE, isFoldableDeviceOpenAndVertical)
        ?: isFoldableDeviceOpenAndVertical

    lifecycleScope.launch {
      lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
        WindowInfoTracker.getOrCreate(this@PagerActivity)
          .windowLayoutInfo(this@PagerActivity)
          .map { it.displayFeatures }
          .collectLatest {
            val foldingFeatures = it.filterIsInstance<FoldingFeature>().firstOrNull()
            if (foldingFeatures != null) {
              val localState =
                foldingFeatures.orientation == FoldingFeature.Orientation.VERTICAL &&
                    (foldingFeatures.state == FoldingFeature.State.FLAT || foldingFeatures.state == FoldingFeature.State.HALF_OPENED)
              if (isFoldableDeviceOpenAndVertical != localState) {
                isFoldableDeviceOpenAndVertical = localState
                updateDualPageMode()
              }
            } else if (isFoldableDeviceOpenAndVertical) {
              // this else case suggests that the device is not open and vertical, otherwise
              // we'd have some information given via the folding features.
              isFoldableDeviceOpenAndVertical = false
              updateDualPageMode()
            }
          }
      }
    }

    setContentView(R.layout.quran_page_activity_slider)
    setupReaderCoachmarkOverlay()

    val lightStatusBar = resources.getBoolean(R.bool.light_navigation_bar)
    windowInsetsController = WindowInsetsControllerCompat(
      window, findViewById<ViewGroup>(R.id.sliding_panel)
    ).apply {
      isAppearanceLightStatusBars = lightStatusBar
      isAppearanceLightNavigationBars = lightStatusBar
    }
    registerBackPressedCallbacks()
    initialize(savedInstanceState)
    requestPermissionLauncher =
      registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean? ->
        audioPresenter.onPostNotificationsPermissionResponse(
          isGranted!!
        )
      }

    // read the list of translations
    requestTranslationsList()

    downloadBridge.subscribeToDownloads {
      onDownloadSuccess()
    }

  }

  private fun updateDualPageMode() {
    val lastIsDualPages = isDualPages
    val nextIsDualPages = QuranUtils.isDualPages(this, quranScreenInfo, isFoldableDeviceOpenAndVertical)
    if (lastIsDualPages != nextIsDualPages) {
      // due to the conversion after setting the adapter, we need this page to be
      // the page _before_ we switched from dual to single or vice versa. otherwise,
      // we end up double-converting the page.
      //
      // might be worth trying later to undo this and just remove the conversion below.
      val page = currentPage
      readingEventPresenterBridge.clearMenuForSelection()
      isDualPages = nextIsDualPages

      pagerAdapter = QuranPageAdapter(
        supportFragmentManager,
        isDualPages,
        showingTranslation,
        quranInfo,
        isSplitScreen,
        pageProviderFactoryProvider.providePageViewFactory(quranSettings.pageType)
      )
      viewPager.adapter = pagerAdapter
      // when going from two page per screen to one or vice versa, we adjust the page number,
      // such that the first page is always selected.
      val curPage = if (isDualPageVisible) {
        quranInfo.mapSinglePageToDualPage(page)
      } else {
        quranInfo.mapDualPageToSinglePage(page)
      }

      val pageIndex = quranInfo.getPositionFromPage(curPage, isDualPageVisible)
      viewPager.setCurrentItem(pageIndex)
      syncLineByLineHifzConfig()
      viewPager.post { bindCurrentPageHafizProgress() }
      supportInvalidateOptionsMenu()
    }
  }

  private fun initialize(savedInstanceState: Bundle?) {
    var shouldAdjustPageNumber = false
    isDualPages = QuranUtils.isDualPages(this, quranScreenInfo, isFoldableDeviceOpenAndVertical)
    isSplitScreen = quranSettings.isQuranSplitWithTranslation
    audioStatusRepositoryBridge = AudioStatusRepositoryBridge(
      audioStatusRepository,
      audioBarEventRepository,
      { suraAyah: SuraAyah? ->
        onAudioPlaybackAyahChanged(suraAyah)
      },
      this,
      pagerActivityRecitationPresenter
    )
    readingEventPresenterBridge = ReadingEventPresenterBridge(
      readingEventPresenter,
      {
        onPageClicked()
      },
      handleSelection = { ayahSelection: AyahSelection ->
        onAyahSelectionChanged(ayahSelection)
      }
    )

    // remove the window background to avoid overdraw. note that, per Romain's blog, this is
    // acceptable (as long as we don't set the background color to null in the theme, since
    // that is used to generate preview windows).
    window.setBackgroundDrawable(null)

    var page = -1
    isActionBarHidden = true
    if (savedInstanceState != null) {
      // a restored reader skips QuranDataActivity
      lifecycleScope.launch { legacyBookmarksMigrator.migrateIfNeeded() }
      Timber.d("non-null saved instance state!")
      page = savedInstanceState.getInt(LAST_READ_PAGE, -1)
      recentPagePresenter.restoreSessionId(savedInstanceState.getString(LAST_READING_SESSION_ID))
      showingTranslation = savedInstanceState
        .getBoolean(LAST_READING_MODE_IS_TRANSLATION, false)
      if (savedInstanceState.containsKey(LAST_ACTIONBAR_STATE)) {
        isActionBarHidden = !savedInstanceState.getBoolean(LAST_ACTIONBAR_STATE)
      }
      val lastWasDualPages = savedInstanceState.getBoolean(LAST_WAS_DUAL_PAGES, isDualPages)
      shouldAdjustPageNumber = (lastWasDualPages != isDualPages)
    } else {
      val intent = intent
      val extras = intent.extras
      if (extras != null) {
        page = extras.getInt("page", Constants.PAGES_FIRST)
        showingTranslation =
          extras.getBoolean(EXTRA_JUMP_TO_TRANSLATION, showingTranslation)
        val highlightedSura = extras.getInt(EXTRA_HIGHLIGHT_SURA, -1)
        val highlightedAyah = extras.getInt(EXTRA_HIGHLIGHT_AYAH, -1)
        val highlightedEndSura = extras.getInt(EXTRA_HIGHLIGHT_END_SURA, highlightedSura)
        val highlightedEndAyah = extras.getInt(EXTRA_HIGHLIGHT_END_AYAH, -1)

        if (highlightedSura > -1 && highlightedAyah > -1) {
          if (highlightedEndAyah > -1) {
            readingEventPresenterBridge.setMultiAyahSelection(
              highlightedSura,
              highlightedAyah,
              if (highlightedEndSura > 0) highlightedEndSura else highlightedSura,
              highlightedEndAyah,
              true
            )
          } else {
            readingEventPresenterBridge.setSelection(
              highlightedSura,
              highlightedAyah,
              true
            )
          }
        }
      }
    }
    onShowingTranslationBackCallback.isEnabled = showingTranslation
    isKhatamSession = savedInstanceState?.getBoolean(LAST_KHATAM_SESSION, false)
      ?: (intent?.getBooleanExtra(EXTRA_KHATAM_SESSION, false) == true)

    compositeDisposable = CompositeDisposable()

    audioStatusBar = findViewById(R.id.audio_area)
    setupHafizMiniBar()

    toolBarArea = findViewById(R.id.toolbar_area)
    translationsSpinner = findViewById(R.id.spinner)
    overlay = findViewById(R.id.overlay)

    ViewCompat.setOnApplyWindowInsetsListener(toolBarArea) { view, windowInsets ->
      val insets = windowInsets.getInsets(
        WindowInsetsCompat.Type.statusBars() or
            WindowInsetsCompat.Type.displayCutout() or
            WindowInsetsCompat.Type.navigationBars()
      )
      view.updatePadding(insets.left, insets.top, insets.right, 0)
      windowInsets
    }
    toolBarArea.addOnLayoutChangeListener { view, _, top, _, bottom, _, oldTop, _, oldBottom ->
      val newHeight = bottom - top
      if (isActionBarHidden && newHeight > 0 && newHeight != oldBottom - oldTop) {
        view.translationY = -newHeight.toFloat()
      }
    }

    val toolbar = findViewById<Toolbar>(R.id.toolbar)
    setSupportActionBar(toolbar)

    supportActionBar?.setDisplayShowHomeEnabled(true)
    supportActionBar?.setDisplayHomeAsUpEnabled(true)

    initAyahActionPanel()

    if (showingTranslation && translationNames.isNotEmpty()) {
      updateActionBarSpinner()
    } else {
      updateActionBarTitle(page)
    }

    lastPopupTime = System.currentTimeMillis()
    pagerAdapter = QuranPageAdapter(
      supportFragmentManager,
      isDualPages,
      showingTranslation,
      quranInfo,
      isSplitScreen,
      pageProviderFactoryProvider.providePageViewFactory(quranSettings.pageType)
    )
    findViewById<AyahMenuWrapper>(R.id.ayah_menu).bind(this, BuildConfig.FLAVOR != "qaloon", ::onAyahMenuAction)

    val nonRestoringViewPager = findViewById<NonRestoringViewPager>(R.id.quran_pager)
    nonRestoringViewPager.setIsDualPagesInLandscape(
      QuranUtils.isDualPagesInLandscape(this, quranScreenInfo)
    )

    viewPager = nonRestoringViewPager
    viewPager.setAdapter(pagerAdapter)

    val onPageChangeListener: OnPageChangeListener = object : OnPageChangeListener {
      override fun onPageScrollStateChanged(state: Int) {
      }

      override fun onPageScrolled(
        position: Int,
        positionOffset: Float,
        positionOffsetPixels: Int
      ) {
        val currentSelection = readingEventPresenter.currentAyahSelection()
        val selectionIndicator =
          currentSelection.selectionIndicator()
        val suraAyah = currentSelection.startSuraAyah()
        if (selectionIndicator !== SelectionIndicator.None && selectionIndicator !== SelectionIndicator.ScrollOnly && suraAyah != null) {
          val startPage = quranInfo.getPageFromSuraAyah(suraAyah.sura, suraAyah.ayah)
          val barPos = quranInfo.getPositionFromPage(startPage, isDualPageVisible)
          if (abs(barPos - position) <= 1) {
            val offset = (barPos - position) * viewPager.width - positionOffsetPixels
            readingEventPresenterBridge.withSelectionIndicator(selectionIndicator.withXScroll(offset.toFloat()))
          } else {
            readingEventPresenterBridge.clearSelectedAyah()
          }
        }
      }

      override fun onPageSelected(position: Int) {
        Timber.d("onPageSelected(): %d", position)
        val page = quranInfo.getPageFromPosition(position, isDualPageVisible)

        if (quranSettings.shouldDisplayMarkerPopup()) {
          lastPopupTime = QuranDisplayHelper.displayMarkerPopup(
            this@PagerActivity, quranInfo, page, isDualPageVisible, lastPopupTime
          )
        }

        if (!showingTranslation) {
          updateActionBarTitle(page)
        } else {
          refreshActionBarSpinner()
        }
        bindCurrentPageHafizProgress()
        scheduleKhatamPageRead(page)
        updateReaderCoachmark()

        // If we're more than 1 page away from ayah selection end ayah mode
        val suraAyah: SuraAyah? = selectionStart
        if (suraAyah != null) {
          val startPage = quranInfo.getPageFromSuraAyah(suraAyah.sura, suraAyah.ayah)
          val ayahPos = quranInfo.getPositionFromPage(startPage, isDualPageVisible)
          if (abs((ayahPos - position).toDouble()) > 1) {
            endAyahMode()
          }
        }
      }
    }
    viewPager.addOnPageChangeListener(onPageChangeListener)

    setUiVisibilityListener()
    updateAudioBarVisibility()
    if (shouldStartImmersive(intent)) {
      startImmersiveHifzChrome()
    } else {
      toggleActionBarVisibility(true)
    }

    if (shouldAdjustPageNumber) {
      // when going from two page per screen to one or vice versa, we adjust the page number,
      // such that the first page is always selected.
      val curPage = if (isDualPageVisible) {
        quranInfo.mapSinglePageToDualPage(page)
      } else {
        quranInfo.mapDualPageToSinglePage(page)
      }
      page = curPage
    }

    val pageIndex = quranInfo.getPositionFromPage(page, isDualPageVisible)
    viewPager.setCurrentItem(pageIndex)
    if (page == 0) {
      onPageChangeListener.onPageSelected(0)
    }

    scheduleReaderPagePreload()

    // just got created, need to reconnect to service
    shouldReconnect = true

    // enforce orientation lock
    if (quranSettings.isLockOrientation &&
      OrientationLockUtils.isOrientationLockSupported(resources.configuration)
    ) {
      val current = resources.configuration.orientation
      if (quranSettings.isLandscapeOrientation) {
        if (current == Configuration.ORIENTATION_PORTRAIT) {
          requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
          return
        }
      } else if (current == Configuration.ORIENTATION_LANDSCAPE) {
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        return
      }
    }

    quranEventLogger.logAnalytics(isDualPages, showingTranslation, isSplitScreen)

    // Setup recitation (if enabled)
    pagerActivityRecitationPresenter.bind(
      this, PagerActivityRecitationPresenter.Bridge(
        { isDualPageVisible },
        { currentPage },
        { ayah: SuraAyah -> ensurePage(ayah.sura, ayah.ayah) },
        { sliderPage: Int -> showSlider(ensureSlidingPanelAdapter().getPagePosition(sliderPage)) }
      ))
  }

  private fun registerBackPressedCallbacks() {
    val isSessionEnabled = false
    onEndSessionBackCallback = object : OnBackPressedCallback(isSessionEnabled) {
      override fun handleOnBackPressed() {
        onSessionEnd()
      }
    }
    onBackPressedDispatcher.addCallback(this, onEndSessionBackCallback)

    onShowingTranslationBackCallback = object : OnBackPressedCallback(showingTranslation) {
      override fun handleOnBackPressed() {
        switchToQuran()
      }
    }
    onBackPressedDispatcher.addCallback(this, onShowingTranslationBackCallback)

    onClearAyahModeBackCallback = object : OnBackPressedCallback(selectionStart != null) {
      override fun handleOnBackPressed() {
        endAyahMode()
      }
    }
    onBackPressedDispatcher.addCallback(this, onClearAyahModeBackCallback)
  }

  override fun onRequestPermissionsResult(
    requestCode: Int, permissions: Array<String>, grantResults: IntArray
  ) {
    pagerActivityRecitationPresenter.onPermissionsResult(requestCode, grantResults)
    super.onRequestPermissionsResult(requestCode, permissions, grantResults)
  }

  private val isDualPageVisible: Boolean
    get() = isDualPages && !(isSplitScreen && showingTranslation)

  private fun shouldUpdatePageNumber(): Boolean {
    return isDualPages && isSplitScreen
  }

  private val currentPageFlow: Flow<Int> =
    callbackFlow {
      val pageChangedListener: OnPageChangeListener =
        object : SimpleOnPageChangeListener() {
          override fun onPageSelected(position: Int) {
            val page = quranInfo.getPageFromPosition(position, isDualPageVisible)
            trySend(page)
          }
        }
      viewPager.addOnPageChangeListener(pageChangedListener)
      awaitClose { viewPager.removeOnPageChangeListener(pageChangedListener) }
    }
      .onStart { emit(currentPage) }
      .buffer(onBufferOverflow = BufferOverflow.DROP_OLDEST)
      .shareIn(scope, SharingStarted.Eagerly, 1)

  private fun initAyahActionPanel() {
    slidingPanel = findViewById(R.id.sliding_panel)
    val slidingLayout =
      slidingPanel.findViewById<ViewGroup>(R.id.sliding_layout)
    slidingPager = slidingPanel
      .findViewById(R.id.sliding_layout_pager)
    slidingPageIndicator =
      slidingPanel
        .findViewById(R.id.sliding_pager_indicator)

    // Find close button and set listener
    val closeButton = slidingPanel
      .findViewById<View>(R.id.sliding_menu_close)
    closeButton.setOnClickListener { v: View? -> endAyahMode() }

    // Set sliding layout parameters
    val displayHeight = resources.displayMetrics.heightPixels
    slidingLayout.layoutParams.height = (displayHeight * PANEL_MAX_HEIGHT).toInt()
    slidingPanel.setEnableDragViewTouchEvents(true)
    slidingPanel.setPanelSlideListener(SlidingPanelListener())
    slidingLayout.visibility = View.GONE

    // When clicking any menu items, expand the panel
    slidingPageIndicator.setOnClickListener { v: View? ->
      if (!slidingPanel.isExpanded) {
        slidingPanel.expandPane()
      }
    }
  }

  private fun ensureSlidingPanelAdapter(): SlidingPagerAdapter {
    slidingPagerAdapter?.let { return it }
    val adapter = SlidingPagerAdapter(
      supportFragmentManager,
      QuranUtils.isRtl(),
      additionalAyahPanels
    )
    slidingPagerAdapter = adapter
    slidingPager.setAdapter(adapter)
    slidingPageIndicator.setViewPager(slidingPager)
    return adapter
  }

  override fun onWindowFocusChanged(hasFocus: Boolean) {
    super.onWindowFocusChanged(hasFocus)
    if (hasFocus) {
      if (isActionBarHidden) {
        setUiVisibility(false)
      } else {
        handler.sendEmptyMessageDelayed(MSG_HIDE_ACTIONBAR, DEFAULT_HIDE_AFTER_TIME)
      }
    } else {
      handler.removeMessages(MSG_HIDE_ACTIONBAR)
    }
  }

  private fun onPageClicked() {
    toggleActionBar()
  }

  private fun onAudioPlaybackAyahChanged(suraAyah: SuraAyah?) {
    if (suraAyah != null) {
      // continue to snap back to the page when the playback ayah changes
      ensurePage(suraAyah.sura, suraAyah.ayah)
    }
  }

  private fun onAyahSelectionChanged(ayahSelection: AyahSelection) {
    val haveSelection = ayahSelection !== AyahSelection.None
    val currentSelection = ayahSelection.selectionIndicator()
    if (currentSelection is SelectionIndicator.None && haveSelection) {
      viewPager.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    if (haveSelection) {
      updateSelectedTranslationAyah(ayahSelection.startSuraAyah())
      onClearAyahModeBackCallback.isEnabled = selectionStart != null
    } else {
      endAyahMode()
      onClearAyahModeBackCallback.isEnabled = false
    }
  }

  private fun setUiVisibility(isVisible: Boolean) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      setUiVisibilityR(isVisible)
    } else {
      setUiVisibilityKitKat(isVisible)
    }
  }

  private fun shouldKeepNavigationBarVisible(): Boolean {
    return if (quranSettings.isHafizModeEnabled && !showingTranslation) {
      quranSettings.isHafizKeepNavigationBarVisible
    } else {
      quranSettings.isKeepNavigationBarVisible()
    }
  }

  private fun setUiVisibilityR(isVisible: Boolean) {
    if (isVisible) {
      windowInsetsController.show(
        WindowInsetsCompat.Type.statusBars() or
            WindowInsetsCompat.Type.navigationBars()
      )
    } else {
      windowInsetsController.systemBarsBehavior =
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      if (shouldKeepNavigationBarVisible()) {
        // Hide only the status bar and keep the system navigation bar firmly visible.
        windowInsetsController.hide(WindowInsetsCompat.Type.statusBars())
        windowInsetsController.show(WindowInsetsCompat.Type.navigationBars())
      } else {
        windowInsetsController.hide(
          WindowInsetsCompat.Type.statusBars() or
              WindowInsetsCompat.Type.navigationBars()
        )
      }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInMultiWindowMode) {
      animateToolBar(isVisible)
    }
  }

  private fun setUiVisibilityKitKat(isVisible: Boolean) {
    var flags = (View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
    if (!isVisible) {
      flags = flags or (View.SYSTEM_UI_FLAG_LOW_PROFILE
          or View.SYSTEM_UI_FLAG_FULLSCREEN)
      if (!shouldKeepNavigationBarVisible()) {
        flags = flags or (View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_IMMERSIVE)
      }
    }
    viewPager.systemUiVisibility = flags

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInMultiWindowMode) {
      animateToolBar(isVisible)
    }
  }

  private fun setUiVisibilityListener() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { _, insets ->
        val isStatusBarVisible = insets.isVisible(WindowInsetsCompat.Type.statusBars())
        // on devices with "hide full screen indicator" or "hide the bottom bar,"
        // this always returns false, which causes the touches to not work.
        val isNavigationBarVisible = insets.isVisible(WindowInsetsCompat.Type.navigationBars())

        // as a fix for the aforementioned point, make either one's visibility suggest
        // visibility (instead of requiring both to agree).
        val isVisible = if (shouldKeepNavigationBarVisible()) {
          // The navigation bar is intentionally always present in this mode, so only the
          // status bar should drive the auto-hiding reader toolbar.
          isStatusBarVisible
        } else {
          isStatusBarVisible || isNavigationBarVisible
        }

        val suppressShow = isHafizSheetActive ||
          SystemClock.uptimeMillis() < suppressAutoShowActionBarUntilMs
        if (isVisible && suppressShow) {
          isActionBarHidden = true
          setUiVisibility(false)
          return@setOnApplyWindowInsetsListener insets
        }

        animateToolBar(isVisible)
        insets
      }
    } else {
      viewPager.setOnSystemUiVisibilityChangeListener { flags: Int ->
        val visible = (flags and View.SYSTEM_UI_FLAG_FULLSCREEN) == 0
        animateToolBar(visible)
      }
    }
  }

  private fun clearUiVisibilityListener() {
    viewPager.setOnSystemUiVisibilityChangeListener(null)
  }

  private fun animateToolBar(visible: Boolean) {
    isActionBarHidden = !visible

    // animate toolbar
    toolBarArea.animate().cancel()
    if (visible) {
      toolBarArea.visibility = View.VISIBLE
      toolBarArea.animate()
        .translationY(0f)
        .alpha(1f)
        .setDuration(250)
        .start()
    } else {
      val hideOffset = if (toolBarArea.height > 0) -toolBarArea.height.toFloat() else -300f
      toolBarArea.animate()
        .translationY(hideOffset)
        .alpha(0f)
        .setDuration(220)
        .withEndAction {
          if (isActionBarHidden) {
            toolBarArea.visibility = View.INVISIBLE
          }
        }
        .start()
    }

    // and audio bar (keep audio bar pinned visible if user explicitly turned it on in Hifz mode)
    val keepAudioVisible = visible || isAudioBarPinnedInHifz()
    audioStatusBar.animate()
      .translationY((if (keepAudioVisible) 0 else audioStatusBar.height).toFloat())
      .setDuration(250)
      .start()

    updateHafizMiniBarPosition(animated = true)
  }

  override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
    val navigate = (audioStatusRepositoryBridge.audioRequest() == null
        && quranSettings.navigateWithVolumeKeys())
    if (navigate && keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
      viewPager.currentItem -= 1
      return true
    } else if (navigate && keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
      viewPager.currentItem += 1
      return true
    }
    return super.onKeyDown(keyCode, event)
  }

  override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
    return (((keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
        keyCode == KeyEvent.KEYCODE_VOLUME_UP) && (
        audioStatusRepositoryBridge.audioRequest() == null) &&
        PreferenceManager.getDefaultSharedPreferences(this)
          .getBoolean(Constants.PREF_USE_VOLUME_KEY_NAV, false))
        || super.onKeyUp(keyCode, event))
  }

  public override fun onResume() {
    super.onResume()
    quranSettings.registerPreferencesListener(themePreferencesListener)
    if (isFirstResume) {
      isFirstResume = false
      syncLineByLineHifzConfig()
    } else {
      refreshQuranPages()
    }
    updateHafizActionIcon()
    updateHafizMiniBar()
    viewPager.post {
      bindCurrentPageHafizProgress()
      scheduleKhatamPageRead(currentPage)
    }

    audioPresenter.bind(this)
    recentPagePresenter.bind(currentPageFlow)
    readingBookmarkPresenter.bind(this)

    if (shouldReconnect) {
      foregroundDisposable.add(
        Completable.timer(500, TimeUnit.MILLISECONDS)
          .observeOn(AndroidSchedulers.mainThread())
          .subscribe {
            try {
              startService(
                audioUtils.getAudioIntent(
                  this@PagerActivity,
                  AudioService.ACTION_CONNECT
                )
              )
            } catch (ise: IllegalStateException) {
              // we're likely in the background, so ignore.
            }
            shouldReconnect = false
          })
    }
  }

  override fun inject(audioBarWrapper: AudioBarWrapper) {
    pagerActivityComponent.inject(audioBarWrapper)
  }

  override fun injectQariListWrapper(qariListWrapper: QariListWrapper) {
    pagerActivityComponent.inject(qariListWrapper)
  }

  override fun injectAyahBookmarkWrapper(ayahBookmarkWrapper: AyahBookmarkWrapper) {
    pagerActivityComponent.inject(ayahBookmarkWrapper)
  }

  override fun injectReadingBookmarkSheetWrapper(
    readingBookmarkSheetWrapper: ReadingBookmarkSheetWrapper
  ) {
    pagerActivityComponent.inject(readingBookmarkSheetWrapper)
  }

  override fun provideQuranReadingActivityComponent(): QuranReadingActivityComponent {
    return pagerActivityComponent
  }

  override fun provideQuranReadingPageComponent(vararg pages: Int): QuranReadingPageComponent {
    return pagerActivityComponent
      .quranPageComponentFactory()
      .generate(pages)
  }

  private fun canShowUi(): Boolean {
    return !isFinishing && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
  }

  fun showGetRequiredFilesDialog() {
    if (canShowUi() && promptDialog == null) {
      val builder = AlertDialog.Builder(this)
      builder.setMessage(R.string.download_extra_data)
        .setPositiveButton(
          R.string.downloadPrompt_ok
        ) { dialog: DialogInterface, _: Int ->
          scope.launch { downloadRequiredFiles() }
          dialog.dismiss()
          promptDialog = null
        }
        .setNegativeButton(
          R.string.downloadPrompt_no
        ) { dialog: DialogInterface, _: Int ->
          dialog.dismiss()
          promptDialog = null
        }
      val dialog = builder.create()
      promptDialog = dialog
      dialog.show()
    }
  }

  private suspend fun downloadRequiredFiles() {
    val hasArabicDatabase = withContext(Dispatchers.IO) {
      quranFileUtils.hasArabicSearchDatabase()
    }

    if (canShowUi()) {
      var downloadType = QuranDownloadService.DOWNLOAD_TYPE_AUDIO
      if (audioStatusRepositoryBridge.audioRequest() == null) {
        // if we're not playing any audio, use audio download bar as our progress bar
        if (isActionBarHidden) {
          toggleActionBar()
        }
      } else {
        // if audio is playing, let's not disrupt it - do this using a
        // different type so the broadcast receiver ignores it.
        downloadType = QuranDownloadService.DOWNLOAD_TYPE_ARABIC_SEARCH_DB
      }

      var haveDownload = false
      if (!quranFileUtils.haveAyaPositionFile()) {
        var url = quranFileUtils.ayaPositionFileUrl
        if (isDualPages) {
          url = quranFileUtils.getAyaPositionFileUrl(
            quranScreenInfo.tabletWidthParam
          )
        }
        val destination = quranFileUtils.quranAyahDatabaseDirectory
        // start the download
        val notificationTitle = getString(R.string.highlighting_database)
        val intent = getDownloadIntent(
          this, url,
          destination.absolutePath, notificationTitle, AUDIO_DOWNLOAD_KEY,
          downloadType
        )
        Timber.d("starting service to download ayah position file")
        startService(intent)

        haveDownload = true
      }

      if (!hasArabicDatabase) {
        val url = quranFileUtils.arabicSearchDatabaseUrl

        // show "downloading required files" unless we already showed that for
        // highlighting database, in which case show "downloading search data"
        var notificationTitle = getString(R.string.highlighting_database)
        if (haveDownload) {
          notificationTitle = getString(R.string.search_data)
        }

        val extension = if (url.endsWith(".zip")) ".zip" else ""
        val intent = getDownloadIntent(
          this, url,
          quranFileUtils.getQuranDatabaseDirectory().absolutePath, notificationTitle,
          AUDIO_DOWNLOAD_KEY, downloadType
        )
        intent.putExtra(
          QuranDownloadService.EXTRA_OUTPUT_FILE_NAME,
          QuranDataProvider.QURAN_ARABIC_DATABASE + extension
        )
        Timber.d("starting service to download arabic database")
        startService(intent)
      }

      if (downloadType != QuranDownloadService.DOWNLOAD_TYPE_AUDIO) {
        // if audio is playing, just show a status notification
        makeText(
          this, com.quran.mobile.common.download.R.string.downloading,
          Toast.LENGTH_SHORT
        ).show()
      }
    }
  }

  public override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    isKhatamSession = intent.getBooleanExtra(EXTRA_KHATAM_SESSION, false)
    lastKhatamVisitedPage = null
    applyHifzIntentState(intent)
    if (shouldStartImmersive(intent)) {
      startImmersiveHifzChrome()
    }
    updateHafizActionIcon()
    refreshQuranPages()
    updateHafizMiniBar()
    bindCurrentPageHafizProgress()

    val extras = intent.extras
    if (extras != null) {
      val page = extras.getInt("page", Constants.PAGES_FIRST)

      val currentValue = showingTranslation
      showingTranslation = extras.getBoolean(EXTRA_JUMP_TO_TRANSLATION, showingTranslation)
      val highlightedSura = extras.getInt(EXTRA_HIGHLIGHT_SURA, -1)
      val highlightedAyah = extras.getInt(EXTRA_HIGHLIGHT_AYAH, -1)
      val highlightedEndSura = extras.getInt(EXTRA_HIGHLIGHT_END_SURA, highlightedSura)
      val highlightedEndAyah = extras.getInt(EXTRA_HIGHLIGHT_END_AYAH, -1)

      if (highlightedSura > 0 && highlightedAyah > 0) {
        if (highlightedEndAyah > 0) {
          readingEventPresenterBridge.setMultiAyahSelection(
            highlightedSura,
            highlightedAyah,
            if (highlightedEndSura > 0) highlightedEndSura else highlightedSura,
            highlightedEndAyah,
            true
          )
        } else {
          readingEventPresenterBridge.setSelection(highlightedSura, highlightedAyah, true)
        }
      }

      if (showingTranslation != currentValue) {
        if (showingTranslation) {
          pagerAdapter.setTranslationMode()
          updateActionBarSpinner()
          onShowingTranslationBackCallback.isEnabled = true
        } else {
          pagerAdapter.setQuranMode()
          updateActionBarTitle(page)
          onShowingTranslationBackCallback.isEnabled = false
        }

        supportInvalidateOptionsMenu()
      }

      if (highlightedAyah > 0 && highlightedSura > 0) {
        val highlightedPage = quranInfo.getPageFromSuraAyah(highlightedSura, highlightedAyah)
        if (quranInfo.isValidPage(highlightedPage)) {
          val pagePosition = quranInfo.getPositionFromPage(highlightedPage, isDualPageVisible)
          recentPagePresenter.onJump(quranInfo.getPageFromPosition(pagePosition, isDualPageVisible))
        }
        // this will jump to the right page automagically
        ensurePage(highlightedSura, highlightedAyah)
      } else {
        val pagePosition = quranInfo.getPositionFromPage(page, isDualPageVisible)
        recentPagePresenter.onJump(quranInfo.getPageFromPosition(pagePosition, isDualPageVisible))
        viewPager.currentItem = pagePosition
      }

      setIntent(intent)
    }
  }

  override fun jumpTo(page: Int) {
    quranNavigator.jumpTo(Page(page))
  }

  override fun jumpToAndHighlight(page: Int, sura: Int, ayah: Int) {
    quranNavigator.jumpTo(SuraAyah(sura, ayah))
  }

  private fun scheduleKhatamPageRead(page: Int) {
    khatamDwellJob?.cancel()
    if (!isKhatamSession ||
      quranSettings.isHafizModeEnabled ||
      !khatamPlanRepository.stateFlow.value.isActive
    ) {
      lastKhatamVisitedPage = null
      return
    }
    val previous = lastKhatamVisitedPage
    lastKhatamVisitedPage = page
    khatamPlanRepository.onPageEntered(
      page = page,
      previousPage = previous,
      totalPages = quranInfo.numberOfPages
    )
    khatamDwellJob = scope.launch {
      kotlinx.coroutines.delay(KHATAM_DWELL_MS)
      khatamPlanRepository.recordPageRead(page, quranInfo.numberOfPages)
    }
  }

  public override fun onPause() {
    khatamDwellJob?.cancel()
    khatamDwellJob = null
    lastKhatamVisitedPage = null
    quranSettings.unregisterPreferencesListener(themePreferencesListener)
    foregroundDisposable.clear()
    promptDialog?.dismiss()
    promptDialog = null
    recentPagePresenter.unbind()
    readingBookmarkPresenter.unbind(this)
    quranSettings.wasShowingTranslation = pagerAdapter.isShowingTranslation

    super.onPause()
  }

  override fun onStop() {
    // the activity will be paused when requesting notification
    // permissions, which will otherwise break audio presenter.
    audioPresenter.unbind(this)
    super.onStop()
  }

  private fun scheduleReaderPagePreload() {
    val am = getSystemService(ACTIVITY_SERVICE) as? ActivityManager ?: return
    if (am.isLowRamDevice || am.memoryClass < 192) return
    if (pagePreloadIdleHandler != null) return
    val handler = MessageQueue.IdleHandler {
      pagePreloadIdleHandler = null
      if (!isFinishing && !isDestroyed && ::viewPager.isInitialized && viewPager.offscreenPageLimit < 2) {
        viewPager.offscreenPageLimit = 2
      }
      false
    }
    pagePreloadIdleHandler = handler
    Looper.myQueue().addIdleHandler(handler)
  }

  override fun onDestroy() {
    Timber.d("onDestroy()")
    pagePreloadIdleHandler?.let {
      Looper.myQueue().removeIdleHandler(it)
      pagePreloadIdleHandler = null
    }
    clearUiVisibilityListener()

    translationJob?.cancel(CancellationException())
    compositeDisposable.dispose()
    audioStatusRepositoryBridge.dispose()
    readingEventPresenterBridge.dispose()
    downloadBridge.unsubscribe()
    handler.removeCallbacksAndMessages(null)
    scope.cancel()
    super.onDestroy()
  }

  private fun onSessionEnd() {
    onEndSessionBackCallback.isEnabled = false
    pagerActivityRecitationPresenter.onSessionEnd()
  }

  public override fun onSaveInstanceState(state: Bundle) {
    val lastPage = quranInfo.getPageFromPosition(viewPager.currentItem, isDualPageVisible)
    state.putInt(LAST_READ_PAGE, lastPage)
    state.putString(LAST_READING_SESSION_ID, recentPagePresenter.sessionId)
    state.putBoolean(LAST_READING_MODE_IS_TRANSLATION, showingTranslation)
    state.putBoolean(LAST_ACTIONBAR_STATE, isActionBarHidden)
    state.putBoolean(LAST_WAS_DUAL_PAGES, isDualPages)
    state.putBoolean(LAST_FOLDING_STATE, isFoldableDeviceOpenAndVertical)
    state.putBoolean(LAST_KHATAM_SESSION, isKhatamSession)
    super.onSaveInstanceState(state)
  }

  override fun onCreateOptionsMenu(menu: Menu): Boolean {
    super.onCreateOptionsMenu(menu)
    val inflater = menuInflater
    inflater.inflate(R.menu.quran_menu, menu)

    val bookmarkItem = menu.findItem(R.id.favorite_item)
    (bookmarkItem.actionView as PageBookmarkWrapper).bind(
      provider = this,
      label = bookmarkItem.title.toString(),
      targets = currentPageFlow.map { currentPageTarget() },
      onShowOthers = ::showReadingBookmarkSheet
    )
    setupHafizActionView(menu)
    return true
  }

  override fun onPrepareOptionsMenu(menu: Menu): Boolean {
    super.onPrepareOptionsMenu(menu)

    val quran = menu.findItem(R.id.goto_quran)
    val translation = menu.findItem(R.id.goto_translation)
    if (quran != null && translation != null) {
      if (!showingTranslation) {
        quran.isVisible = false
        translation.isVisible = true
      } else {
        quran.isVisible = true
        translation.isVisible = false
      }
    }

    val hafizMode = menu.findItem(R.id.hafiz_mode)
    if (hafizMode != null) {
      hafizMode.isVisible = !showingTranslation
      hafizMode.isChecked = quranSettings.isHafizModeEnabled
      updateHafizActionIcon()
    }

    val translationDisplay = menu.findItem(R.id.translation_display_options)
    if (translationDisplay != null) {
      translationDisplay.isVisible = showingTranslation
    }
    return true
  }

  override fun onOptionsItemSelected(item: MenuItem): Boolean {
    val itemId = item.itemId
    if (itemId == R.id.goto_quran) {
      switchToQuran()
      return true
    } else if (itemId == R.id.goto_translation) {
      if (translations != null) {
        quranEventLogger.switchToTranslationMode(translations!!.size)
        switchToTranslation()
      }
      return true
    } else if (itemId == R.id.hafiz_mode) {
      toggleHafizMode()
      return true
    } else if (itemId == R.id.translation_display_options) {
      showTranslationDisplaySheet()
      return true
    } else if (itemId == R.id.page_theme) {
      showPageThemeSheet()
      return true
    } else if (itemId == R.id.search) {
      startActivity(Intent(this, AyahSearchActivity::class.java))
      return true
    } else if (itemId == R.id.settings) {
      val i = Intent(this, QuranPreferenceActivity::class.java)
      startActivity(i)
      return true
    } else if (itemId == R.id.help) {
      val i = Intent(this, HelpActivity::class.java)
      startActivity(i)
      return true
    } else if (itemId == android.R.id.home) {
      onSessionEnd()
      finish()
      return true
    } else if (itemId == R.id.jump) {
      val fm = supportFragmentManager
      val jumpDialog = JumpFragment()
      jumpDialog.show(fm, JumpFragment.TAG)
      return true
    }
    return super.onOptionsItemSelected(item)
  }

  private fun refreshQuranPages() {
    syncLineByLineHifzConfig()
    val pos = viewPager.currentItem
    val start = if (pos == 0) 0 else pos - 1
    val end = if (pos == pagerAdapter.count - 1) pos else pos + 1
    for (i in start..end) {
      val f = pagerAdapter.getFragmentIfExists(i)
      if (f is QuranPage) {
        (f as QuranPage).updateView()
      }
    }
  }

  private fun setupHafizActionView(menu: Menu) {
    val item = menu.findItem(R.id.hafiz_mode) ?: return
    val actionView = hafizActionView ?: ImageButton(this).apply {
      val size = (48 * resources.displayMetrics.density).toInt()
      layoutParams = Toolbar.LayoutParams(size, size)
      scaleType = ImageView.ScaleType.CENTER_INSIDE
      setBackgroundResource(selectableItemBackground())
      contentDescription = getString(R.string.menu_hafiz_mode)
      imageTintList = ColorStateList.valueOf(
        ContextCompat.getColor(this@PagerActivity, R.color.toolbar_icon_tint)
      )
      setOnClickListener {
        if (readerCoachmarkState.value == ReaderCoachmark.HIFZ_START_EYE) {
          dismissReaderCoachmark(markSeen = true)
        }
        toggleHafizMode()
      }
      setOnLongClickListener {
        showHafizOptionsSheet()
        true
      }
    }.also { hafizActionView = it }
    item.actionView = actionView
    updateHafizActionIcon()
    updateReaderCoachmark()
    updateHafizEyeCoachmarkHighlight()
  }

  private fun ensureHafizCapsuleContent() {
    if (hafizCapsuleContentSet) return
    val composeView = hafizMiniBar?.findViewById<ComposeView>(R.id.hafiz_capsule_compose) ?: return
    hafizCapsuleContentSet = true
    composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
    composeView.setContent {
      HafizGlassCapsuleBar(
        state = hafizCapsuleState.value,
        onToggleCollapse = {
          hafizMiniCollapsed = !hafizMiniCollapsed
          updateHafizMiniBarCollapsedState(animated = true)
          updateHafizMiniBarPosition(animated = false)
        },
        onSelectMode = { mode -> switchHafizPracticeMode(mode) },
        onStepForward = { stepForwardHafiz() },
        onStepLongPress = { toggleRevealOrHideAllHafiz() },
        onUndo = { undoHafizStep() },
        onUndoLongPress = { hideAllHafizAyahs() },
        onCycleFirstWords = { cycleHafizFirstWords() },
        onFlagActiveAyah = { toggleFlagCurrentHafizAyah() },
        onOpenReviewSheet = { showHifzReviewSheet() },
        onOpenOptions = { showHafizOptionsSheet() },
        onExitHifz = { disableHafizMode() }
      )
    }
  }

  private fun setupHafizMiniBar() {
    val miniBar = findViewById<View>(R.id.hafiz_mini_bar) ?: return
    hafizMiniBar = miniBar
    hafizQuickRateBar = findViewById(R.id.hafiz_quick_rate_bar)
    hafizQuickRateTitle = findViewById(R.id.hafiz_quick_rate_title)

    if (quranSettings.isHafizModeEnabled && !showingTranslation) {
      ensureHafizCapsuleContent()
    }

    findViewById<View>(R.id.hafiz_quick_rate_dismiss)?.setOnClickListener {
      hafizQuickRateDismissedPage = currentPage
      hafizQuickRateBar?.visibility = View.GONE
    }
    findViewById<View>(R.id.hafiz_quick_rate_needs_work)?.setOnClickListener {
      logQuickPageOrTargetReview(strength = 1)
    }
    findViewById<View>(R.id.hafiz_quick_rate_hesitated)?.setOnClickListener {
      logQuickPageOrTargetReview(strength = 2)
    }
    findViewById<View>(R.id.hafiz_quick_rate_solid)?.setOnClickListener {
      logQuickPageOrTargetReview(strength = 3)
    }

    lifecycleScope.launch {
      repeatOnLifecycle(Lifecycle.State.STARTED) {
        launch {
          hifzWeakAyahDao.activeWeakAyahsFlow().collect { weakList ->
            activeWeakAyahs = weakList
            if (quranSettings.isHafizModeEnabled && !showingTranslation) {
              updateHafizMiniBarActiveIndicators()
            }
          }
        }
        launch {
          ayahNoteDao.notesFlow().collect { notes ->
            cachedAyahNotes = notes
            notedPages = notes.mapTo(HashSet()) {
              quranInfo.getPageFromSuraAyah(it.startSura, it.startAyah)
            }
            readingEventPresenter.updateNotedAyahs(notes.mapTo(LinkedHashSet()) { it.start })
            updateReaderCoachmark()
          }
        }
      }
    }
    lifecycleScope.launch {
      readingEventPresenter.noteIndicatorClicksFlow.collect { tappedAyah ->
        val matching = cachedAyahNotes.firstOrNull {
          it.start == tappedAyah || tappedAyah in it.start..it.end
        }
        showAyahNoteSheet(matching?.start ?: tappedAyah, matching?.end ?: tappedAyah)
      }
    }
    lifecycleScope.launch {
      audioStatusRepository.audioPlaybackFlow.collect { status ->
        if (!takrarActive) return@collect
        when (status) {
          is AudioStatus.Playback -> {
            takrarSawPlayback = true
          }
          AudioStatus.Stopped -> {
            if (takrarSawPlayback) {
              takrarSawPlayback = false
              advanceTakrarChainIfNeeded()
            }
          }
        }
      }
    }
    lifecycleScope.launch {
      readingEventPresenter.hifzProgressByPageFlow.collect { progressMap ->
        if (progressMap.isEmpty() || !::viewPager.isInitialized || !quranSettings.isHafizModeEnabled || showingTranslation) {
          return@collect
        }
        val visiblePages = currentVisibleHafizPages()
        var updated = false
        visiblePages.forEach { page ->
          progressMap[page]?.let { lineProgress ->
            hafizProgressByPage[page] = lineProgress.toHafizPageProgress()
            updated = true
          }
        }
        if (updated) {
          renderCombinedHafizProgress()
        }
      }
    }

    val draggableBar = miniBar as? DraggableMiniBarLayout
    draggableBar?.onDragMove = { rawX, rawY ->
      val bounds = computeHafizMiniBarBounds(miniBar)
      if (bounds != null) {
        miniBar.translationX = rawX.coerceIn(bounds.minX, bounds.maxX)
        miniBar.translationY = rawY.coerceIn(bounds.minY, bounds.maxY)
      }
    }
    draggableBar?.onDragEnd = {
      val bounds = computeHafizMiniBarBounds(miniBar)
      val parentW = (miniBar.parent as? View)?.width ?: 0
      if (bounds != null && parentW > 0) {
        val margin = 12f * resources.displayMetrics.density
        val usableW = (parentW - 2f * margin).coerceAtLeast(1f)
        val currentRightEdge = parentW + miniBar.translationX
        val xFrac = ((currentRightEdge - margin) / usableW).coerceIn(0f, 1f)
        val spanY = (bounds.maxY - bounds.minY).coerceAtLeast(1f)
        val yFrac = ((miniBar.translationY - bounds.minY) / spanY).coerceIn(0f, 1f)
        quranSettings.setHafizBarPosition(xFrac, yFrac)
      }
    }
    miniBar.addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
      if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) {
        updateHafizMiniBarPosition(animated = false)
      }
    }
    (miniBar.parent as? View)?.addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
      if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) {
        updateHafizMiniBarPosition(animated = false)
      }
    }

    ViewCompat.setOnApplyWindowInsetsListener(miniBar) { _, windowInsets ->
      val stableNav = windowInsets.getInsetsIgnoringVisibility(
        WindowInsetsCompat.Type.navigationBars()
      ).bottom
      val cutout = windowInsets.getInsets(WindowInsetsCompat.Type.displayCutout()).bottom
      val stableBottom = maxOf(stableNav, cutout)
      if (stableBottom > 0 || hafizBottomInsetPx == 0) {
        hafizBottomInsetPx = stableBottom
        readerBottomCoachmarkInsetDp.value = (stableBottom / resources.displayMetrics.density).dp
      }
      val stableStatus = windowInsets.getInsetsIgnoringVisibility(
        WindowInsetsCompat.Type.statusBars()
      ).top
      val topCutout = windowInsets.getInsets(WindowInsetsCompat.Type.displayCutout()).top
      val stableTop = maxOf(stableStatus, topCutout)
      if (stableTop > 0 || hafizTopInsetPx == 0) {
        hafizTopInsetPx = stableTop
      }
      updateHafizMiniBarPosition(animated = false)
      windowInsets
    }
    audioStatusBar.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
      updateHafizMiniBarPosition(animated = false)
    }
    updateHafizMiniBar()
  }

  private fun nextHifzTargetPage(): Int? {
    if (!::viewPager.isInitialized) return null
    val scopeEnd = quranSettings.activeHifzScopeEnd ?: return null
    val scopeEndPage = quranInfo.getPageFromSuraAyah(scopeEnd.sura, scopeEnd.ayah)
    val maxVisible = currentVisibleHafizPages().maxOrNull() ?: return null
    val nextPage = maxVisible + 1
    return if (nextPage <= scopeEndPage && quranInfo.isValidPage(nextPage)) nextPage else null
  }

  private fun resolveDisplayHifzCounts(
    pageRevealed: Int,
    pageTotal: Int
  ): Pair<Int, Int> {
    if (!::viewPager.isInitialized) return pageRevealed to pageTotal
    val scopeStart = quranSettings.activeHifzScopeStart ?: return pageRevealed to pageTotal
    val scopeEnd = quranSettings.activeHifzScopeEnd ?: return pageRevealed to pageTotal
    val visiblePages = currentVisibleHafizPages()
    val firstVisible = visiblePages.minOrNull() ?: return pageRevealed to pageTotal
    val lastVisible = visiblePages.maxOrNull() ?: return pageRevealed to pageTotal
    val scopeStartPage = quranInfo.getPageFromSuraAyah(scopeStart.sura, scopeStart.ayah)
    val scopeEndPage = quranInfo.getPageFromSuraAyah(scopeEnd.sura, scopeEnd.ayah)
    if (scopeEndPage <= scopeStartPage) return pageRevealed to pageTotal

    val startId = quranInfo.getAyahId(scopeStart.sura, scopeStart.ayah)
    val endId = quranInfo.getAyahId(scopeEnd.sura, scopeEnd.ayah)
    val scopeTotal = (endId - startId + 1).coerceAtLeast(1)
    val earlierEstimate = if (firstVisible > scopeStartPage) {
      val firstRange = quranInfo.getVerseRangeForPage(firstVisible)
      (quranInfo.getAyahId(firstRange.startSura, firstRange.startAyah) - startId).coerceAtLeast(0)
    } else {
      0
    }
    return HafizPageProgress.resolveScopedDisplayCounts(
      pageRevealedAyahs = pageRevealed,
      pageTotalAyahs = pageTotal,
      scopeTotalAyahs = scopeTotal,
      scopeStartPage = scopeStartPage,
      scopeEndPage = scopeEndPage,
      firstVisiblePage = firstVisible,
      lastVisiblePage = lastVisible,
      earlierTargetAyahsEstimate = earlierEstimate
    )
  }

  private fun stepForwardHafiz() {
    val progress = lastHafizProgress
    val allRevealed = progress != null && progress.totalAyahs > 0 && progress.revealedAyahs >= progress.totalAyahs
    if (allRevealed) {
      val nextPage = nextHifzTargetPage()
      if (nextPage != null) {
        val pagePosition = quranInfo.getPositionFromPage(nextPage, isDualPageVisible)
        viewPager.setCurrentItem(pagePosition, true)
        return
      }
      hafizQuickRateDismissedPage = -1
      val savedFirstWords = quranSettings.hafizFirstWordsCount
      val position = viewPager.currentItem
      val visiblePages = currentVisibleHafizPages()
      visiblePages.forEach { page ->
        applyHafizActionToPage(position, page, HafizPageAction.HIDE_ALL)
      }
      val scopeStartPage = quranSettings.activeHifzScopeStart
        ?.let { quranInfo.getPageFromSuraAyah(it.sura, it.ayah) }
        ?.takeIf { quranInfo.isValidPage(it) }
      val scopeEndPage = quranSettings.activeHifzScopeEnd
        ?.let { quranInfo.getPageFromSuraAyah(it.sura, it.ayah) }
        ?.takeIf { quranInfo.isValidPage(it) }
      if (scopeStartPage != null && scopeEndPage != null && scopeStartPage < scopeEndPage) {
        for (p in scopeStartPage..scopeEndPage) {
          readingEventPresenter.sendHifzCommand(p, LineHifzCommand.HIDE_ALL)
          val pPos = quranInfo.getPositionFromPage(p, isDualPageVisible)
          (pagerAdapter.getFragmentIfExists(pPos) as? QuranPage)
            ?.getAyahTracker()
            ?.applyHafizPageAction(p, HafizPageAction.HIDE_ALL)
        }
      }
      if (scopeStartPage != null && scopeStartPage !in visiblePages) {
        val startPosition = quranInfo.getPositionFromPage(scopeStartPage, isDualPageVisible)
        viewPager.setCurrentItem(startPosition, false)
        refreshQuranPages()
        viewPager.post {
          updateHafizMiniBar()
          bindCurrentPageHafizProgress()
        }
        return
      }
      if (savedFirstWords > 0) {
        refreshQuranPages()
      }
      updateHafizMiniBar()
      bindCurrentPageHafizProgress()
      return
    }
    val shortStyle = HafizRevealStyle.fromKey(quranSettings.hafizShortPressStyle, HafizRevealStyle.REVEAL)
    val action = if (shortStyle == HafizRevealStyle.WORD_BY_WORD) {
      HafizPageAction.STEP_NEXT_WORD
    } else {
      HafizPageAction.STEP_NEXT_AYAH
    }
    val visiblePages = currentVisibleHafizPages()
    val targetPage = HafizPageProgress.resolveStepForwardTargetPage(
      visiblePages = visiblePages,
      progressByPage = currentProgressByVisiblePage(visiblePages)
    ) ?: visiblePages.firstOrNull() ?: return
    applyHafizActionToPage(viewPager.currentItem, targetPage, action)
  }

  private fun undoHafizStep() {
    val visiblePages = currentVisibleHafizPages()
    val targetPage = HafizPageProgress.resolveUndoTargetPage(
      visiblePages = visiblePages,
      progressByPage = currentProgressByVisiblePage(visiblePages)
    ) ?: return
    applyHafizActionToPage(viewPager.currentItem, targetPage, HafizPageAction.STEP_UNDO)
  }

  private fun currentProgressByVisiblePage(visiblePages: List<Int>): Map<Int, HafizPageProgress> {
    val fragment = pagerAdapter.getFragmentIfExists(viewPager.currentItem) as? QuranPage
    val tracker = fragment?.getAyahTracker()
    val lineProgressMap = readingEventPresenter.hifzProgressByPageFlow.value
    val result = LinkedHashMap<Int, HafizPageProgress>(visiblePages.size)
    for (page in visiblePages) {
      val live = tracker?.getHafizProgress(page)
        ?: lineProgressMap[page]?.toHafizPageProgress()
        ?: hafizProgressByPage[page]
      if (live != null) {
        result[page] = live
      }
    }
    return result
  }

  private fun hideAllHafizAyahs() {
    hafizQuickRateDismissedPage = -1
    applyHafizPageAction(HafizPageAction.HIDE_ALL)
  }

  private fun toggleRevealOrHideAllHafiz() {
    val progress = lastHafizProgress
    val allRevealed = progress != null && progress.totalAyahs > 0 && progress.revealedAyahs >= progress.totalAyahs
    if (allRevealed) {
      hafizQuickRateDismissedPage = -1
      applyHafizPageAction(HafizPageAction.HIDE_ALL)
    } else {
      applyHafizPageAction(HafizPageAction.REVEAL_ALL)
    }
  }

  private fun cycleHafizFirstWords() {
    val mode = quranSettings.hafizPracticeMode
    if (!mode.allowFirstWords) {
      makeText(this, R.string.hafiz_opening_words_exam_toast, Toast.LENGTH_SHORT).show()
      return
    }
    val next = if (quranSettings.hafizFirstWordsCount > 0) 0 else 1
    applyHafizFirstWordsCount(next)
  }

  private fun switchHafizPracticeMode(mode: HafizPracticeMode) {
    if (quranSettings.hafizPracticeMode == mode) return
    updateHafizSettingsSilently {
      it.setHafizModeEnabled(true)
      it.setHafizPracticeMode(mode)
    }
    updateHafizActionIcon()
    refreshQuranPages()
    updateHafizMiniBar()
    bindCurrentPageHafizProgress()
    val modeLabel = when (mode) {
      HafizPracticeMode.MURAJAAH -> getString(R.string.hafiz_preset_murajaah)
      HafizPracticeMode.LEARNING -> getString(R.string.hafiz_preset_learning)
      HafizPracticeMode.EXAM -> getString(R.string.hafiz_preset_exam)
      HafizPracticeMode.CUSTOM -> getString(R.string.hafiz_preset_custom)
    }
    makeText(this, getString(R.string.hafiz_mode_switched_toast, modeLabel), Toast.LENGTH_SHORT).show()
  }

  private fun toggleFlagCurrentHafizAyah() {
    val visiblePages = currentVisibleHafizPages()
    val page = HafizPageProgress.resolveStepForwardTargetPage(
      visiblePages = visiblePages,
      progressByPage = currentProgressByVisiblePage(visiblePages)
    ) ?: visiblePages.lastOrNull() ?: currentPage
    val fragment = pagerAdapter.getFragmentIfExists(viewPager.currentItem) as? QuranPage
    val targetAyah = fragment?.getAyahTracker()?.getActiveHafizAyah(page)
      ?: readingEventPresenter.hifzProgressByPageFlow.value[page]?.activeAyah
      ?: run {
        val bounds = quranInfo.getVerseRangeForPage(page)
        SuraAyah(bounds.startSura, bounds.startAyah)
      }
    val suraName = quranDisplayData.getSuraName(this, targetAyah.sura, false)
    val label = "$suraName ${targetAyah.sura}:${targetAyah.ayah}"
    val alreadyFlagged = activeWeakAyahs.any { it.sura == targetAyah.sura && it.ayah == targetAyah.ayah }
    lifecycleScope.launch {
      if (alreadyFlagged) {
        hifzWeakAyahDao.unflagAyah(targetAyah)
        makeText(this@PagerActivity, getString(R.string.hafiz_unflagged_ayah_toast, label), Toast.LENGTH_SHORT).show()
      } else {
        hifzWeakAyahDao.flagAyah(targetAyah)
        makeText(this@PagerActivity, getString(R.string.hafiz_flagged_ayah_toast, label), Toast.LENGTH_SHORT).show()
      }
    }
  }

  private fun countFlaggedAyahsOnVisiblePages(): Int {
    if (activeWeakAyahs.isEmpty() || !::viewPager.isInitialized) return 0
    val visiblePages = currentVisibleHafizPages().toSet()
    return activeWeakAyahs.count { weak ->
      quranInfo.getPageFromSuraAyah(weak.sura, weak.ayah) in visiblePages
    }
  }

  private fun shouldStartImmersive(intent: Intent?): Boolean {
    return intent?.getBooleanExtra(EXTRA_START_HIFZ_MODE, false) == true ||
      intent?.getBooleanExtra(EXTRA_START_IMMERSIVE, false) == true
  }

  private fun startImmersiveHifzChrome() {
    suppressAutoShowActionBarUntilMs = SystemClock.uptimeMillis() + 1200L
    isActionBarHidden = true
    handler.removeMessages(MSG_HIDE_ACTIONBAR)
    setUiVisibility(false)
    toolBarArea.animate().cancel()
    toolBarArea.alpha = 0f
    toolBarArea.visibility = View.INVISIBLE
    if (toolBarArea.height > 0) {
      toolBarArea.translationY = -toolBarArea.height.toFloat()
    } else {
      toolBarArea.post {
        if (isActionBarHidden) {
          toolBarArea.translationY = -toolBarArea.height.toFloat()
        }
      }
    }
    if (!isAudioBarPinnedInHifz()) {
      audioStatusBar.animate().cancel()
      audioStatusBar.post {
        if (isActionBarHidden && !isAudioBarPinnedInHifz()) {
          audioStatusBar.translationY = audioStatusBar.height.toFloat()
        }
      }
    }
    window.decorView.post {
      if (isActionBarHidden) {
        setUiVisibility(false)
      }
    }
  }

  private fun keepChromeHiddenAfterSheetDismiss() {
    isHafizSheetActive = false
    suppressAutoShowActionBarUntilMs = SystemClock.uptimeMillis() + 500L
    isActionBarHidden = true
    handler.removeMessages(MSG_HIDE_ACTIONBAR)
    setUiVisibility(false)
    animateToolBar(false)
    window.decorView.post {
      if (isActionBarHidden) {
        setUiVisibility(false)
      }
    }
  }

  private fun applyHifzIntentState(intent: Intent?) {
    val startHifz = intent?.getBooleanExtra(EXTRA_START_HIFZ_MODE, false) == true
    if (startHifz) {
      val sSura = intent?.getIntExtra(EXTRA_HIFZ_SCOPE_START_SURA, -1) ?: -1
      val sAyah = intent?.getIntExtra(EXTRA_HIFZ_SCOPE_START_AYAH, -1) ?: -1
      val eSura = intent?.getIntExtra(EXTRA_HIFZ_SCOPE_END_SURA, -1) ?: -1
      val eAyah = intent?.getIntExtra(EXTRA_HIFZ_SCOPE_END_AYAH, -1) ?: -1
      activeHifzEntryId = intent?.getLongExtra(EXTRA_HIFZ_ENTRY_ID, -1L) ?: -1L
      activeHifzEntryTitle = intent?.getStringExtra(EXTRA_HIFZ_ENTRY_TITLE)
      hifzQueueEntryIds = intent?.getLongArrayExtra(EXTRA_HIFZ_QUEUE_IDS) ?: LongArray(0)
      hifzQueueIndex = if (activeHifzEntryId > 0L) {
        hifzQueueEntryIds.indexOf(activeHifzEntryId).coerceAtLeast(0)
      } else {
        0
      }
      hafizQuickRateDismissedPage = -1
      if (sSura > 0 && sAyah > 0 && eSura > 0 && eAyah > 0) {
        quranSettings.setActiveHifzScope(SuraAyah(sSura, sAyah), SuraAyah(eSura, eAyah))
      } else {
        quranSettings.setActiveHifzScope(null, null)
      }
      hafizMiniCollapsed = true
      updateHafizSettingsSilently {
        it.setHafizModeEnabled(true)
      }
    } else {
      activeHifzEntryId = -1L
      activeHifzEntryTitle = null
      hifzQueueEntryIds = LongArray(0)
      hifzQueueIndex = 0
      stopTakrarSession()
      quranSettings.setActiveHifzScope(null, null)
      if (quranSettings.isHafizModeEnabled) {
        hafizMiniCollapsed = true
        showAudioBarInHifz = false
        clearHafizProgressBindings()
        updateHafizSettingsSilently {
          it.setHafizModeEnabled(false)
        }
      }
    }
  }

  private fun syncLineByLineHifzConfig() {
    val enabled = quranSettings.isHafizModeEnabled && !showingTranslation
    readingEventPresenter.updateHifzConfig(
      LineHifzConfig(
        enabled = enabled,
        perPage = HafizModeType.fromKey(quranSettings.hafizModeType) == HafizModeType.PAGE,
        showAyahNumbers = quranSettings.isHafizShowAyahNumbers,
        firstWordsCount = quranSettings.hafizFirstWordsCount,
        scopeStart = quranSettings.activeHifzScopeStart,
        scopeEnd = quranSettings.activeHifzScopeEnd,
        coverStyleKey = quranSettings.hafizCoverStyle,
        shortPressStyleKey = quranSettings.hafizShortPressStyle,
        longPressStyleKey = quranSettings.hafizLongPressStyle,
        swipeEnabled = quranSettings.isHafizSwipeEnabled,
        isDualPage = isDualPageVisible,
        dualPageUnified = quranSettings.isHafizDualPageUnified
      )
    )
  }

  private fun showAyahNoteSheet(start: SuraAyah, end: SuraAyah, initialTitle: String = "") {
    overlay.removeAllViews()
    overlay.visibility = View.VISIBLE
    toggleActionBarVisibility(false)
    val useDark = quranSettings.isNightMode ||
      (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    AyahNoteSheetWrapper.show(
      context = this,
      hostContainer = overlay,
      useDarkTheme = useDark,
      start = start,
      end = end,
      initialTitle = initialTitle,
      ayahNoteDao = ayahNoteDao,
      quranInfo = quranInfo,
      quranDisplayData = quranDisplayData,
      lafziSearchRepository = lafziSearchRepository,
      onOpenAllNotes = { startActivity(AyahNotesActivity.intent(this)) },
      onSavedToast = {
        makeText(this, R.string.ayah_note_saved, Toast.LENGTH_SHORT).show()
      },
      onDismissed = {
        overlay.removeAllViews()
        overlay.visibility = View.GONE
        setUiVisibility(!isActionBarHidden)
      }
    )
  }

  private fun showMutashabihatSheet(ayah: SuraAyah) {
    overlay.removeAllViews()
    overlay.visibility = View.VISIBLE
    toggleActionBarVisibility(false)
    val useDark = quranSettings.isNightMode ||
      (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    MutashabihatSheetWrapper.show(
      context = this,
      hostContainer = overlay,
      useDarkTheme = useDark,
      ayah = ayah,
      mutashabihatRepository = mutashabihatRepository,
      quranInfo = quranInfo,
      quranDisplayData = quranDisplayData,
      onJumpToAyah = { target ->
        val page = quranInfo.getPageFromSuraAyah(target.sura, target.ayah)
        jumpToAndHighlight(page, target.sura, target.ayah)
      },
      onAddNoteForPair = { source, prefillTitle ->
        showAyahNoteSheet(source, source, initialTitle = prefillTitle)
      },
      onDismissed = {
        overlay.removeAllViews()
        overlay.visibility = View.GONE
        setUiVisibility(!isActionBarHidden)
      }
    )
  }

  private fun showAddHifzSheet(start: SuraAyah, end: SuraAyah) {
    overlay.removeAllViews()
    overlay.visibility = View.VISIBLE
    toggleActionBarVisibility(false)
    val useDark = quranSettings.isNightMode ||
      (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    AddHifzEntrySheetWrapper.show(
      context = this,
      hostContainer = overlay,
      useDarkTheme = useDark,
      quranInfo = quranInfo,
      quranDisplayData = quranDisplayData,
      initialTargetType = HifzTargetType.AYAH_RANGE,
      initialStart = start,
      initialEnd = end,
      lafziSearchRepository = lafziSearchRepository,
      onConfirm = { draft ->
        scope.launch {
          val insertedId = hifzEntryDao.addEntryIfNotExists(
            title = draft.title,
            targetType = draft.targetType,
            start = draft.start,
            end = draft.end,
            startPage = draft.startPage,
            endPage = draft.endPage,
            status = draft.status,
            note = draft.note,
            dailyGoalPages = draft.dailyGoalPages
          )
          val message = if (insertedId != null) {
            getString(R.string.hifz_entry_added, draft.title)
          } else {
            getString(R.string.collection_already_in_hifz)
          }
          makeText(this@PagerActivity, message, Toast.LENGTH_SHORT).show()
        }
      },
      onDismissed = {
        overlay.removeAllViews()
        overlay.visibility = View.GONE
        setUiVisibility(!isActionBarHidden)
      }
    )
  }

  private fun showHifzReviewSheet() {
    val page = currentPage
    isHafizSheetActive = true
    isActionBarHidden = true
    handler.removeMessages(MSG_HIDE_ACTIONBAR)
    setUiVisibility(false)
    animateToolBar(false)
    overlay.removeAllViews()
    overlay.visibility = View.VISIBLE
    HifzPageReviewSheetWrapper.show(
      activity = this,
      quranSettings = quranSettings,
      hifzEntryDao = hifzEntryDao,
      hifzWeakAyahDao = hifzWeakAyahDao,
      quranInfo = quranInfo,
      quranDisplayData = quranDisplayData,
      page = page,
      hostContainer = overlay,
      onReviewLogged = { entryId, _ ->
        hafizQuickRateDismissedPage = currentPage
        hafizQuickRateBar?.visibility = View.GONE
        maybeAdvanceHifzQueue(entryId)
      },
      onOpenHifzTab = { startActivity(QuranActivity.openHifzTabIntent(this)) },
      onDismissed = {
        overlay.removeAllViews()
        overlay.visibility = View.GONE
        keepChromeHiddenAfterSheetDismiss()
      }
    )
  }

  private fun showHifzTakrarSheet() {
    val scopeStart = quranSettings.activeHifzScopeStart
    val scopeEnd = quranSettings.activeHifzScopeEnd
    val label = activeHifzEntryTitle ?: if (scopeStart != null && scopeEnd != null) {
      val sName = quranDisplayData.getSuraName(this, scopeStart.sura, false)
      "$sName ${scopeStart.sura}:${scopeStart.ayah}–${scopeEnd.ayah}"
    } else {
      getString(R.string.hifz_page_single, currentPage)
    }
    val useDark = quranSettings.isNightMode ||
      (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    overlay.removeAllViews()
    overlay.visibility = View.VISIBLE
    toggleActionBarVisibility(false)
    HifzTakrarSheetWrapper.show(
      context = this,
      hostContainer = overlay,
      useDarkTheme = useDark,
      scopeLabel = label,
      initialConfig = takrarConfig,
      isTakrarActive = takrarActive,
      onStartTakrar = { cfg -> startTakrarSession(cfg) },
      onStopTakrar = { stopTakrarSession() },
      onDismissed = {
        overlay.removeAllViews()
        overlay.visibility = View.GONE
        setUiVisibility(!isActionBarHidden)
      }
    )
  }

  private fun startTakrarSession(config: TakrarConfig) {
    stopTakrarSession()
    takrarConfig = config
    val scopeStart = quranSettings.activeHifzScopeStart
    val scopeEnd = quranSettings.activeHifzScopeEnd
    val (rangeStart, rangeEnd) = if (scopeStart != null && scopeEnd != null) {
      scopeStart to scopeEnd
    } else {
      val bounds = quranInfo.getVerseRangeForPage(currentPage)
      SuraAyah(bounds.startSura, bounds.startAyah) to SuraAyah(bounds.endingSura, bounds.endingAyah)
    }

    val qari = currentQariItem()
    showAudioBarInHifz = true
    updateAudioBarVisibility()
    updateHafizMiniBarPosition(animated = true)

    if (!config.cumulativeChain && config.pauseSeconds <= 0) {
      takrarActive = true
      takrarSteps = emptyList()
      audioPresenter.play(
        start = rangeStart,
        end = rangeEnd,
        qari = qari,
        verseRepeat = (config.repeatPerAyah - 1).coerceAtLeast(0),
        rangeRepeat = if (config.repeatRange < 0) -1 else (config.repeatRange - 1).coerceAtLeast(0),
        enforceRange = true,
        playbackSpeed = config.playbackSpeed,
        shouldStream = quranSettings.shouldStream()
      )
      updateHafizMiniBarActiveIndicators()
      return
    }

    // Build ayah list (capped to 20 ayahs per Takrar run)
    val ayahs = ArrayList<SuraAyah>()
    var cur: SuraAyah? = rangeStart
    while (cur != null && cur <= rangeEnd && ayahs.size < 20) {
      ayahs.add(cur)
      cur = cur.next(quranInfo)
    }
    if (ayahs.isEmpty()) return

    val steps = ArrayList<Pair<SuraAyah, SuraAyah>>()
    if (config.cumulativeChain) {
      for (i in ayahs.indices) {
        val single = ayahs[i]
        repeat(config.repeatPerAyah.coerceAtLeast(1)) {
          steps.add(single to single)
        }
        if (i > 0) {
          repeat(config.repeatPerAyah.coerceAtLeast(1)) {
            steps.add(ayahs.first() to single)
          }
        }
      }
    } else {
      val passes = if (config.repeatRange < 0) 5 else config.repeatRange.coerceAtLeast(1)
      repeat(passes) {
        for (a in ayahs) {
          repeat(config.repeatPerAyah.coerceAtLeast(1)) {
            steps.add(a to a)
          }
        }
      }
    }
    takrarSteps = steps
    takrarStepIndex = 0
    takrarActive = true
    takrarSawPlayback = false
    updateHafizMiniBarActiveIndicators()
    playCurrentTakrarStep()
  }

  private fun playCurrentTakrarStep() {
    if (!takrarActive || takrarStepIndex !in takrarSteps.indices) {
      stopTakrarSession()
      return
    }
    val (start, end) = takrarSteps[takrarStepIndex]
    audioPresenter.play(
      start = start,
      end = end,
      qari = currentQariItem(),
      verseRepeat = 0,
      rangeRepeat = 0,
      enforceRange = true,
      playbackSpeed = takrarConfig.playbackSpeed,
      shouldStream = quranSettings.shouldStream()
    )
  }

  private fun advanceTakrarChainIfNeeded() {
    if (!takrarActive || takrarSteps.isEmpty()) {
      takrarActive = false
      updateHafizMiniBarActiveIndicators()
      return
    }
    val nextIndex = takrarStepIndex + 1
    if (nextIndex >= takrarSteps.size) {
      stopTakrarSession()
      return
    }
    takrarStepIndex = nextIndex
    val pauseMs = takrarConfig.pauseSeconds * 1000L
    if (pauseMs > 0L) {
      takrarPauseJob?.cancel()
      takrarPauseJob = lifecycleScope.launch {
        kotlinx.coroutines.delay(pauseMs)
        if (takrarActive) {
          playCurrentTakrarStep()
        }
      }
    } else {
      playCurrentTakrarStep()
    }
  }

  private fun stopTakrarSession() {
    takrarPauseJob?.cancel()
    takrarPauseJob = null
    val wasActive = takrarActive
    takrarActive = false
    takrarSteps = emptyList()
    takrarStepIndex = 0
    takrarSawPlayback = false
    if (wasActive) {
      try {
        startService(audioUtils.getAudioIntent(this, AudioService.ACTION_STOP))
      } catch (_: IllegalStateException) {
      }
      updateHafizMiniBarActiveIndicators()
    }
  }

  private fun logQuickPageOrTargetReview(strength: Int) {
    val page = currentPage
    hafizQuickRateDismissedPage = page
    hafizQuickRateBar?.visibility = View.GONE
    lifecycleScope.launch {
      val targetId = when {
        activeHifzEntryId > 0L -> activeHifzEntryId
        else -> {
          val matching = hifzEntryDao.entries().firstOrNull { it.coversPage(page) }
          matching?.id ?: run {
            val range = quranInfo.getVerseRangeForPage(page)
            val title = getString(R.string.hifz_page_single, page)
            hifzEntryDao.addEntry(
              title = title,
              targetType = HifzTargetType.PAGE,
              start = SuraAyah(range.startSura, range.startAyah),
              end = SuraAyah(range.endingSura, range.endingAyah),
              startPage = page,
              endPage = page,
              status = HifzPageStatus.MEMORIZED
            )
          }
        }
      }
      val entry = hifzEntryDao.entry(targetId)
      hifzEntryDao.logReview(targetId, strength)
      val title = entry?.title ?: activeHifzEntryTitle ?: getString(R.string.hifz_page_single, page)
      makeText(
        this@PagerActivity,
        getString(R.string.hifz_entry_review_saved, title),
        Toast.LENGTH_SHORT
      ).show()
      maybeAdvanceHifzQueue(targetId)
    }
  }

  private fun maybeAdvanceHifzQueue(completedEntryId: Long) {
    if (hifzQueueEntryIds.isEmpty()) return
    val currentIdx = hifzQueueEntryIds.indexOf(completedEntryId)
    val nextIdx = if (currentIdx >= 0) currentIdx + 1 else hifzQueueIndex + 1
    if (nextIdx >= hifzQueueEntryIds.size) {
      val total = hifzQueueEntryIds.size
      hifzQueueEntryIds = LongArray(0)
      hifzQueueIndex = 0
      makeText(
        this,
        getString(R.string.hifz_queue_complete, total),
        Toast.LENGTH_LONG
      ).show()
      return
    }
    hifzQueueIndex = nextIdx
    val nextId = hifzQueueEntryIds[nextIdx]
    lifecycleScope.launch {
      val nextEntry = hifzEntryDao.entry(nextId) ?: return@launch
      activeHifzEntryId = nextEntry.id
      activeHifzEntryTitle = nextEntry.title
      hafizQuickRateDismissedPage = -1
      quranSettings.setActiveHifzScope(nextEntry.start, nextEntry.end)
      jumpTo(nextEntry.startPage)
      refreshQuranPages()
      updateHafizMiniBar()
      bindCurrentPageHafizProgress()
    }
  }

  private fun isAudioBarPinnedInHifz(): Boolean {
    return quranSettings.isHafizModeEnabled && !showingTranslation && showAudioBarInHifz
  }

  private fun updateAudioBarVisibility() {
    val hideForHifz = quranSettings.isHafizModeEnabled &&
      !showingTranslation &&
      !showAudioBarInHifz &&
      audioStatusRepositoryBridge.audioRequest() == null
    audioStatusBar.visibility = if (hideForHifz) View.GONE else View.VISIBLE
    if (isAudioBarPinnedInHifz()) {
      audioStatusBar.translationY = 0f
    }
  }

  private fun updateHafizMiniBarCollapsedState(animated: Boolean = false) {
    hafizMiniBar?.alpha = 1f
    updateHafizMiniBarActiveIndicators()
  }

  private fun updateHafizMiniBar() {
    syncLineByLineHifzConfig()
    updateAudioBarVisibility()
    val miniBar = hafizMiniBar ?: return
    val visible = quranSettings.isHafizModeEnabled && !showingTranslation
    if (visible) {
      ensureHafizCapsuleContent()
    }
    if (visible && miniBar.visibility != View.VISIBLE) {
      miniBar.alpha = 0f
      miniBar.visibility = View.VISIBLE
      updateHafizMiniBarCollapsedState()
      updateHafizMiniBarPosition(animated = false)
      miniBar.animate().alpha(1f).setDuration(180).start()
    } else if (!visible && miniBar.visibility == View.VISIBLE) {
      miniBar.visibility = View.GONE
    }
    if (!visible) {
      updateReaderCoachmark()
      return
    }

    updateHafizMiniBarCollapsedState()
    updateHafizMiniBarActiveIndicators()
    updateHafizMiniBarPosition(animated = false)
    updateReaderCoachmark()
  }

  private fun setupReaderCoachmarkOverlay() {
    val topOverlayView = findViewById<ComposeView>(R.id.reader_top_coachmark_overlay)
    readerTopCoachmarkOverlay = topOverlayView
    topOverlayView?.apply {
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
      visibility = View.GONE
    }

    val overlayView = findViewById<ComposeView>(R.id.reader_coachmark_overlay)
    readerCoachmarkOverlay = overlayView
    overlayView?.apply {
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
      visibility = View.GONE
    }
  }

  private fun ensureTopReaderCoachmarkContent() {
    val topOverlayView = readerTopCoachmarkOverlay ?: return
    if (readerTopCoachmarkContentSet) return
    readerTopCoachmarkContentSet = true
    topOverlayView.setContent {
      val currentTip = readerCoachmarkState.value
      val isNight = quranSettings.isNightMode || isSystemInDarkTheme()
      QuranTheme(useDarkTheme = isNight) {
        QuietWhisperCoachmark(
          visible = currentTip == ReaderCoachmark.HIFZ_START_EYE,
          message = androidx.compose.ui.res.stringResource(R.string.coachmark_hifz_start_body),
          caret = WhisperCaretPosition.TOP_END,
          caretEndInset = readerTopCoachmarkCaretEndDp.value,
          useDarkTheme = isNight,
          onDismiss = { dismissReaderCoachmark(markSeen = true) },
          modifier = androidx.compose.ui.Modifier
            .padding(top = readerTopCoachmarkTopMarginDp.value)
        )
      }
    }
  }

  private fun ensureBottomReaderCoachmarkContent() {
    val overlayView = readerCoachmarkOverlay ?: return
    if (readerBottomCoachmarkContentSet) return
    readerBottomCoachmarkContentSet = true
    overlayView.setContent {
      val currentTip = readerCoachmarkState.value
      val showBottom = currentTip != null && currentTip != ReaderCoachmark.HIFZ_START_EYE
      val isNight = quranSettings.isNightMode || isSystemInDarkTheme()
      QuranTheme(useDarkTheme = isNight) {
        val message = when (currentTip) {
          ReaderCoachmark.HIFZ_GESTURES -> androidx.compose.ui.res.stringResource(R.string.coachmark_hifz_gestures)
          ReaderCoachmark.TADABBUR_DOT -> androidx.compose.ui.res.stringResource(R.string.coachmark_tadabbur_dot)
          ReaderCoachmark.MUSHAF_HOLD -> androidx.compose.ui.res.stringResource(R.string.coachmark_mushaf_hold)
          else -> ""
        }
        val bottomPad = when (currentTip) {
          ReaderCoachmark.HIFZ_GESTURES -> 78.dp
          else -> 74.dp
        }
        QuietWhisperCoachmark(
          visible = showBottom,
          message = message,
          caret = if (currentTip == ReaderCoachmark.HIFZ_GESTURES) {
            WhisperCaretPosition.BOTTOM_END
          } else {
            WhisperCaretPosition.NONE
          },
          caretEndInset = readerBottomCoachmarkCaretEndDp.value,
          isAmberAccent = currentTip == ReaderCoachmark.TADABBUR_DOT,
          useDarkTheme = isNight,
          onDismiss = { dismissReaderCoachmark(markSeen = true, advanceIfEligible = true) },
          modifier = androidx.compose.ui.Modifier
            .padding(bottom = readerBottomCoachmarkInsetDp.value + bottomPad)
        )
      }
    }
  }

  private fun syncReaderCoachmarkOverlayVisibility(tip: ReaderCoachmark?) {
    val showTop = tip == ReaderCoachmark.HIFZ_START_EYE
    val showBottom = tip != null && tip != ReaderCoachmark.HIFZ_START_EYE
    if (showTop) {
      ensureTopReaderCoachmarkContent()
    }
    if (showBottom) {
      ensureBottomReaderCoachmarkContent()
    }
    val topVis = if (showTop) View.VISIBLE else View.GONE
    if (readerTopCoachmarkOverlay != null && readerTopCoachmarkOverlay?.visibility != topVis) {
      readerTopCoachmarkOverlay?.visibility = topVis
    }
    val bottomVis = if (showBottom) View.VISIBLE else View.GONE
    if (readerCoachmarkOverlay != null && readerCoachmarkOverlay?.visibility != bottomVis) {
      readerCoachmarkOverlay?.visibility = bottomVis
    }
  }

  private fun alignHifzCapsuleCoachmarkCaret() {
    val miniBar = hafizMiniBar ?: return
    val compute = {
      if (miniBar.visibility == View.VISIBLE && miniBar.width > 0) {
        val loc = IntArray(2)
        miniBar.getLocationInWindow(loc)
        val density = resources.displayMetrics.density
        val screenWidth = resources.displayMetrics.widthPixels
        val centerX = loc[0] + miniBar.width / 2
        val endInsetPx = (screenWidth - centerX - (22f * density))
          .coerceIn(8f * density, (screenWidth - 44f * density).coerceAtLeast(8f * density))
        readerBottomCoachmarkCaretEndDp.value = (endInsetPx / density).dp
      }
    }
    miniBar.post {
      if (miniBar.visibility == View.VISIBLE && miniBar.width > 0) {
        compute()
      } else {
        miniBar.addOnLayoutChangeListener(object : View.OnLayoutChangeListener {
          override fun onLayoutChange(
            v: View, l: Int, t: Int, r: Int, b: Int,
            ol: Int, ot: Int, or: Int, ob: Int
          ) {
            if (v.visibility == View.VISIBLE && v.width > 0) {
              v.removeOnLayoutChangeListener(this)
              compute()
            }
          }
        })
      }
    }
  }

  private fun updateHafizEyeCoachmarkHighlight() {
    val eyeBtn = hafizActionView ?: return
    val shouldHighlight = readerCoachmarkState.value == ReaderCoachmark.HIFZ_START_EYE
    if (!shouldHighlight && !isEyeCoachmarkHighlighted) {
      return
    }
    isEyeCoachmarkHighlighted = shouldHighlight
    if (shouldHighlight) {
      val density = resources.displayMetrics.density
      val isNight = quranSettings.isNightMode
      val ringColor = if (isNight) 0xFF44B788.toInt() else 0xFF186B4B.toInt()
      val fillColor = if (isNight) 0x3344B788 else 0x24186B4B
      val ring = android.graphics.drawable.GradientDrawable().apply {
        shape = android.graphics.drawable.GradientDrawable.OVAL
        setColor(fillColor)
        setStroke((2f * density).toInt().coerceAtLeast(2), ringColor)
      }
      eyeBtn.background = ring
      val alignEye = {
        if (eyeBtn.width > 0) {
          val loc = IntArray(2)
          eyeBtn.getLocationInWindow(loc)
          val screenWidth = resources.displayMetrics.widthPixels
          val centerX = loc[0] + eyeBtn.width / 2
          val endInsetPx = (screenWidth - centerX - (22f * density))
            .coerceIn(8f * density, (screenWidth - 44f * density).coerceAtLeast(8f * density))
          readerTopCoachmarkCaretEndDp.value = (endInsetPx / density).dp
          val toolbarArea = findViewById<View>(R.id.toolbar_area)
          val tbLoc = IntArray(2)
          val tbBottom = if (toolbarArea != null && toolbarArea.height > 0) {
            toolbarArea.getLocationInWindow(tbLoc)
            tbLoc[1] + toolbarArea.height
          } else {
            loc[1] + eyeBtn.height
          }
          readerTopCoachmarkTopMarginDp.value = ((tbBottom / density) + 4f).dp
        }
      }
      if (eyeBtn.isLaidOut && eyeBtn.width > 0) {
        alignEye()
      } else {
        eyeBtn.addOnLayoutChangeListener(object : View.OnLayoutChangeListener {
          override fun onLayoutChange(
            v: View, l: Int, t: Int, r: Int, b: Int,
            ol: Int, ot: Int, or: Int, ob: Int
          ) {
            if (v.width > 0) {
              v.removeOnLayoutChangeListener(this)
              alignEye()
            }
          }
        })
      }
    } else {
      eyeBtn.setBackgroundResource(selectableItemBackground())
    }
  }

  private fun allReaderCoachmarksSeen(): Boolean {
    return quranSettings.hasSeenMushafHoldTip() &&
      quranSettings.hasSeenHifzStartEyeTip() &&
      quranSettings.hasSeenTadabburDotTip() &&
      quranSettings.hasSeenHifzGesturesTip()
  }

  private fun updateReaderCoachmark() {
    if (isFinishing || isDestroyed || !::quranSettings.isInitialized || !::viewPager.isInitialized) {
      return
    }
    if (readerCoachmarkState.value == null && allReaderCoachmarksSeen()) {
      return
    }
    val overlayVisible = ::overlay.isInitialized && overlay.visibility == View.VISIBLE
    val quickRateVisible = hafizQuickRateBar?.visibility == View.VISIBLE
    if (showingTranslation || overlayVisible || quickRateVisible) {
      readerCoachmarkState.value = null
      syncReaderCoachmarkOverlayVisibility(null)
      updateHafizEyeCoachmarkHighlight()
      return
    }
    if (quranSettings.isHafizModeEnabled) {
      val nextHifzTip = if (!quranSettings.hasSeenHifzGesturesTip()) {
        alignHifzCapsuleCoachmarkCaret()
        ReaderCoachmark.HIFZ_GESTURES
      } else {
        null
      }
      readerCoachmarkState.value = nextHifzTip
      syncReaderCoachmarkOverlayVisibility(nextHifzTip)
      updateHafizEyeCoachmarkHighlight()
      return
    }
    val page = currentPage
    val hasNotedAyahOnPage = page in notedPages || (isDualPageVisible && (page + 1) in notedPages)
    val nextTip = when {
      !quranSettings.hasSeenMushafHoldTip() -> ReaderCoachmark.MUSHAF_HOLD
      !quranSettings.hasSeenHifzStartEyeTip() && !isActionBarHidden -> ReaderCoachmark.HIFZ_START_EYE
      hasNotedAyahOnPage && !quranSettings.hasSeenTadabburDotTip() -> ReaderCoachmark.TADABBUR_DOT
      else -> null
    }
    readerCoachmarkState.value = nextTip
    syncReaderCoachmarkOverlayVisibility(nextTip)
    updateHafizEyeCoachmarkHighlight()
  }

  private fun dismissReaderCoachmark(markSeen: Boolean, advanceIfEligible: Boolean = false) {
    val active = readerCoachmarkState.value ?: return
    readerCoachmarkState.value = null
    syncReaderCoachmarkOverlayVisibility(null)
    updateHafizEyeCoachmarkHighlight()
    if (markSeen) {
      when (active) {
        ReaderCoachmark.HIFZ_START_EYE -> quranSettings.setHifzStartEyeTipSeen(true)
        ReaderCoachmark.HIFZ_GESTURES -> quranSettings.setHifzGesturesTipSeen(true)
        ReaderCoachmark.TADABBUR_DOT -> quranSettings.setTadabburDotTipSeen(true)
        ReaderCoachmark.MUSHAF_HOLD -> quranSettings.setMushafHoldTipSeen(true)
      }
    }
    if (advanceIfEligible && active == ReaderCoachmark.MUSHAF_HOLD) {
      if (!quranSettings.hasSeenHifzStartEyeTip() && isActionBarHidden) {
        toggleActionBarVisibility(true)
      }
      updateReaderCoachmark()
    }
  }

  override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
    val active = readerCoachmarkState.value
    if (ev.actionMasked == android.view.MotionEvent.ACTION_DOWN && active != null) {
      val tipView = if (active == ReaderCoachmark.HIFZ_START_EYE) {
        readerTopCoachmarkOverlay
      } else {
        readerCoachmarkOverlay
      }
      if (tipView != null) {
        val rect = android.graphics.Rect()
        tipView.getGlobalVisibleRect(rect)
        if (!rect.contains(ev.rawX.toInt(), ev.rawY.toInt())) {
          dismissReaderCoachmark(markSeen = true)
        }
      } else {
        dismissReaderCoachmark(markSeen = true)
      }
    }
    return super.dispatchTouchEvent(ev)
  }

  private fun updateHafizMiniBarActiveIndicators() {
    val firstWords = quranSettings.hafizFirstWordsCount
    val progress = lastHafizProgress
    val allRevealed = progress != null && progress.totalAyahs > 0 && progress.revealedAyahs >= progress.totalAyahs

    val practiceMode = quranSettings.hafizPracticeMode
    val shortPressStyle = HafizRevealStyle.fromKey(
      quranSettings.hafizShortPressStyle,
      HafizRevealStyle.REVEAL
    )
    val isNight = quranSettings.isNightMode
    val isSepia = !isNight && quranSettings.pageTheme.contains("sepia", ignoreCase = true)

    val queueLabel = if (hifzQueueEntryIds.size > 1) {
      "${hifzQueueIndex + 1}/${hifzQueueEntryIds.size}"
    } else {
      null
    }

    val nextTargetPage = nextHifzTargetPage()
    val pageRevealed = progress?.revealedAyahs ?: 0
    val pageTotal = progress?.totalAyahs ?: 0
    val (displayRevealed, displayTotal) = resolveDisplayHifzCounts(pageRevealed, pageTotal)

    hafizCapsuleState.value = HafizCapsuleUiState(
      practiceMode = practiceMode,
      shortPressStyle = shortPressStyle,
      revealedAyahs = displayRevealed,
      totalAyahs = displayTotal,
      revealedWords = progress?.revealedWords ?: 0,
      pageAllRevealed = allRevealed,
      pageCanUndo = progress?.hasExplicitReveal == true,
      firstWordsCount = firstWords,
      flaggedCountOnPage = countFlaggedAyahsOnVisiblePages(),
      showFlagButton = quranSettings.isHafizShowFlagButton,
      hasNextTargetPage = nextTargetPage != null,
      collapsed = hafizMiniCollapsed,
      isNightPaper = isNight,
      isSepiaPaper = isSepia,
      activeEntryTitle = activeHifzEntryTitle,
      queuePositionLabel = queueLabel
    )

    // Show non-blocking Quick-Rate Bar only when practicing a tracked Hifz target (never casual Mushaf Hifz)
    val quickBar = hafizQuickRateBar
    if (quickBar != null) {
      val shouldShowQuick = quranSettings.isHafizModeEnabled &&
        activeHifzEntryId > 0L &&
        !showingTranslation &&
        allRevealed &&
        nextTargetPage == null &&
        hafizQuickRateDismissedPage != currentPage
      if (shouldShowQuick) {
        val label = when {
          hifzQueueEntryIds.size > 1 -> {
            val title = activeHifzEntryTitle ?: getString(R.string.hifz_page_single, currentPage)
            getString(R.string.hifz_queue_progress, hifzQueueIndex + 1, hifzQueueEntryIds.size, title)
          }
          !activeHifzEntryTitle.isNullOrBlank() -> {
            getString(R.string.hifz_quick_rate_prompt, activeHifzEntryTitle)
          }
          else -> {
            getString(R.string.hifz_quick_rate_prompt, getString(R.string.hifz_page_single, currentPage))
          }
        }
        hafizQuickRateTitle?.text = label
        val lp = quickBar.layoutParams as? FrameLayout.LayoutParams
        if (lp != null) {
          val extraBottom = (78 * resources.displayMetrics.density).toInt() + hafizBottomInsetPx
          if (lp.bottomMargin != extraBottom) {
            lp.bottomMargin = extraBottom
            quickBar.layoutParams = lp
          }
        }
        if (quickBar.visibility != View.VISIBLE) {
          quickBar.alpha = 0f
          quickBar.visibility = View.VISIBLE
          quickBar.animate().alpha(1f).setDuration(180).start()
        }
      } else if (quickBar.visibility == View.VISIBLE) {
        quickBar.visibility = View.GONE
      }
    }
  }

  private data class MiniBarBounds(
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float
  )

  private fun computeHafizMiniBarBounds(miniBar: View): MiniBarBounds? {
    val parent = miniBar.parent as? View ?: return null
    val parentW = parent.width
    val parentH = parent.height
    val barW = miniBar.width
    val barH = miniBar.height
    if (parentW <= 0 || parentH <= 0 || barW <= 0 || barH <= 0) return null

    val margin = 12f * resources.displayMetrics.density
    val topBarShowing = !isActionBarHidden && toolBarArea.height > 0
    val topObstruction = if (topBarShowing) toolBarArea.height.toFloat() else hafizTopInsetPx.toFloat()
    val audioBarShowing = (!isActionBarHidden || isAudioBarPinnedInHifz()) &&
      audioStatusBar.visibility == View.VISIBLE &&
      audioStatusBar.height > 0
    val bottomObstruction = if (audioBarShowing) {
      audioStatusBar.height.toFloat()
    } else {
      // Reserve extra clearance above system navigation bar so the dock never collides with page numbers
      hafizBottomInsetPx.toFloat() + 20f * resources.displayMetrics.density
    }

    // Mini bar uses layout_gravity="top|right", so translationX=0 puts its right edge at parentW
    val maxX = -margin
    val minX = (margin + barW - parentW).coerceAtMost(maxX)
    val minY = topObstruction + margin
    val maxY = (parentH - barH - bottomObstruction - margin).coerceAtLeast(minY)
    return MiniBarBounds(minX, maxX, minY, maxY)
  }

  private fun updateHafizMiniBarPosition(animated: Boolean) {
    val miniBar = hafizMiniBar ?: return
    if (miniBar.visibility != View.VISIBLE) return
    val parentW = (miniBar.parent as? View)?.width ?: 0
    val bounds = computeHafizMiniBarBounds(miniBar)
    if (bounds == null || parentW <= 0) {
      miniBar.post { updateHafizMiniBarPosition(animated = false) }
      return
    }
    val margin = 12f * resources.displayMetrics.density
    val usableW = (parentW - 2f * margin).coerceAtLeast(1f)
    val xFrac = quranSettings.hafizBarXFraction
    val yFrac = quranSettings.hafizBarYFraction
    // Keep the right edge (collapse/expand anchor) fixed in place across collapse/expand
    val desiredRightEdge = margin + xFrac * usableW
    val targetX = (desiredRightEdge - parentW).coerceIn(bounds.minX, bounds.maxX)
    val targetY = (bounds.minY + yFrac * (bounds.maxY - bounds.minY)).coerceIn(bounds.minY, bounds.maxY)
    if (animated) {
      miniBar.animate().translationX(targetX).translationY(targetY).setDuration(220).start()
    } else {
      miniBar.animate().cancel()
      miniBar.translationX = targetX
      miniBar.translationY = targetY
    }
  }

  private fun currentVisibleHafizPages(): List<Int> {
    if (!::viewPager.isInitialized) return emptyList()
    val rightPage = currentPage
    return if (isDualPageVisible && quranInfo.isValidPage(rightPage + 1)) {
      listOf(rightPage, rightPage + 1)
    } else {
      listOf(rightPage)
    }
  }

  private fun clearHafizProgressBindings() {
    boundHafizTracker?.let { oldTracker ->
      boundHafizPages.forEach { oldPage ->
        oldTracker.setOnHafizProgressChangedListener(oldPage, null)
      }
    }
    boundHafizTracker = null
    boundHafizPages = emptyList()
    hafizProgressByPage.clear()
    lastHafizProgress = null
  }

  private fun LineHifzProgress.toHafizPageProgress(): HafizPageProgress = HafizPageProgress(
    revealedAyahs = revealedAyahs,
    totalAyahs = totalAyahs,
    revealedWords = revealedWords,
    totalWords = totalAyahs,
    hasExplicitReveal = hasExplicitReveal
  )

  private fun bindCurrentPageHafizProgress() {
    clearHafizProgressBindings()
    if (!quranSettings.isHafizModeEnabled || showingTranslation) {
      return
    }
    val visiblePages = currentVisibleHafizPages()
    val fragment = pagerAdapter.getFragmentIfExists(viewPager.currentItem) as? QuranPage
    val tracker = fragment?.getAyahTracker()
    if (tracker != null) {
      boundHafizTracker = tracker
      boundHafizPages = visiblePages
      visiblePages.forEach { page ->
        tracker.setOnHafizProgressChangedListener(page) { progress ->
          onHafizPageProgressUpdated(page, progress)
        }
        tracker.getHafizProgress(page)?.let { progress ->
          hafizProgressByPage[page] = progress
        }
      }
    }
    val lineProgressMap = readingEventPresenter.hifzProgressByPageFlow.value
    visiblePages.forEach { page ->
      if (page !in hafizProgressByPage) {
        lineProgressMap[page]?.let { lineProgress ->
          hafizProgressByPage[page] = lineProgress.toHafizPageProgress()
        }
      }
    }
    renderCombinedHafizProgress()
  }

  private fun onHafizPageProgressUpdated(page: Int, progress: HafizPageProgress) {
    if (page !in currentVisibleHafizPages()) return
    hafizProgressByPage[page] = progress
    renderCombinedHafizProgress()
  }

  private fun renderCombinedHafizProgress() {
    val combined = HafizPageProgress.combine(hafizProgressByPage.values)
    lastHafizProgress = combined
    updateHafizMiniBarActiveIndicators()
  }

  private fun updateHafizActionIcon() {
    val icon = when {
      !quranSettings.isHafizModeEnabled -> R.drawable.ic_hafiz_mode
      quranSettings.hafizFirstWordsCount > 0 -> R.drawable.ic_hafiz_mode_first_word
      else -> R.drawable.ic_hafiz_mode_on
    }
    hafizActionView?.setImageResource(icon)
  }

  private fun selectableItemBackground(): Int {
    val outValue = TypedValue()
    theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, outValue, true)
    return outValue.resourceId
  }

  private fun updateHafizSettingsSilently(block: (QuranSettings) -> Unit) {
    isUpdatingHafizSettings = true
    try {
      block(quranSettings)
    } finally {
      isUpdatingHafizSettings = false
    }
  }

  private fun toggleHafizMode() {
    if (quranSettings.isHafizModeEnabled) {
      disableHafizMode()
    } else {
      endAyahMode()
      hafizMiniCollapsed = true
      quranSettings.setActiveHifzScope(null, null)
      updateHafizSettingsSilently {
        it.setHafizModeEnabled(true)
      }
      updateHafizActionIcon()
      refreshQuranPages()
      updateHafizMiniBar()
      bindCurrentPageHafizProgress()
      // Enter distraction-free immersive reading immediately
      toggleActionBarVisibility(false)
    }
  }

  private fun disableHafizMode() {
    hafizMiniCollapsed = true
    showAudioBarInHifz = false
    hafizQuickRateDismissedPage = -1
    hafizQuickRateBar?.visibility = View.GONE
    activeHifzEntryId = -1L
    activeHifzEntryTitle = null
    hifzQueueEntryIds = LongArray(0)
    hifzQueueIndex = 0
    stopTakrarSession()
    clearHafizProgressBindings()
    quranSettings.setActiveHifzScope(null, null)
    updateHafizSettingsSilently {
      it.setHafizModeEnabled(false)
    }
    updateHafizActionIcon()
    refreshQuranPages()
    updateHafizMiniBar()
    setUiVisibility(!isActionBarHidden)
  }

  private fun showHafizOptionsSheet() {
    if (!quranSettings.isHafizModeEnabled) {
      hafizMiniCollapsed = true
      updateHafizSettingsSilently { it.setHafizModeEnabled(true) }
      updateHafizActionIcon()
      refreshQuranPages()
      updateHafizMiniBar()
      bindCurrentPageHafizProgress()
    }
    isHafizSheetActive = true
    isActionBarHidden = true
    handler.removeMessages(MSG_HIDE_ACTIONBAR)
    setUiVisibility(false)
    animateToolBar(false)

    val sheetWrapper = HafizOptionsSheetWrapper(
      context = this,
      quranSettings = quranSettings,
      initialShowAudioBar = showAudioBarInHifz || audioStatusRepositoryBridge.audioRequest() != null,
      isDualPage = isDualPageVisible,
      onToggleAudioBar = { show ->
        showAudioBarInHifz = show
        updateAudioBarVisibility()
        if (show) {
          audioStatusBar.translationY = 0f
        }
        updateHafizMiniBarPosition(animated = true)
      },
      onToggleKeepNavBar = { keep ->
        updateHafizSettingsSilently { it.setHafizKeepNavigationBarVisible(keep) }
        setUiVisibility(false)
      },
      onResetBarPosition = {
        updateHafizMiniBarPosition(animated = true)
      },
      onExitHifzMode = {
        disableHafizMode()
      },
      onUpdateSettings = { mutate ->
        updateHafizSettingsSilently(mutate)
        updateHafizActionIcon()
        refreshQuranPages()
        updateHafizMiniBar()
        bindCurrentPageHafizProgress()
      },
      onDismissed = {
        overlay.removeAllViews()
        overlay.visibility = View.GONE
        updateHafizActionIcon()
        updateHafizMiniBar()
        bindCurrentPageHafizProgress()
        keepChromeHiddenAfterSheetDismiss()
      }
    )
    overlay.removeAllViews()
    overlay.addView(
      sheetWrapper,
      ViewGroup.LayoutParams.MATCH_PARENT,
      ViewGroup.LayoutParams.MATCH_PARENT
    )
    overlay.visibility = View.VISIBLE
  }

  private fun applyHafizFirstWordsCount(count: Int) {
    val clamped = count.coerceIn(0, MAX_HAFIZ_FIRST_WORDS)
    updateHafizSettingsSilently {
      it.setHafizModeEnabled(true)
      it.setHafizFirstWordsCount(clamped)
    }
    refreshQuranPages()
    updateHafizActionIcon()
    updateHafizMiniBar()
    bindCurrentPageHafizProgress()
  }

  private fun applyHafizPageAction(action: HafizPageAction) {
    val firstWords = if (action == HafizPageAction.REVEAL_FIRST_WORD) 1 else 0
    if (!quranSettings.isHafizModeEnabled ||
      quranSettings.hafizFirstWordsCount != firstWords
    ) {
      updateHafizSettingsSilently {
        it.setHafizModeEnabled(true)
        it.setHafizFirstWordsCount(firstWords)
      }
      refreshQuranPages()
    }
    updateHafizActionIcon()
    updateHafizMiniBar()
    val position = viewPager.currentItem
    currentVisibleHafizPages().forEach { page ->
      applyHafizActionToPage(position, page, action)
    }
    bindCurrentPageHafizProgress()
  }

  private fun applyHafizActionToPage(position: Int, page: Int, action: HafizPageAction) {
    val lineCommand = when (action) {
      HafizPageAction.HIDE_ALL -> LineHifzCommand.HIDE_ALL
      HafizPageAction.REVEAL_ALL -> LineHifzCommand.REVEAL_ALL
      HafizPageAction.REVEAL_FIRST_WORD -> LineHifzCommand.REVEAL_FIRST_WORD
      HafizPageAction.STEP_NEXT_WORD -> LineHifzCommand.REVEAL_NEXT_TAP
      HafizPageAction.STEP_NEXT_AYAH -> LineHifzCommand.REVEAL_NEXT_SWIPE
      HafizPageAction.STEP_UNDO -> LineHifzCommand.HIDE_PREVIOUS_SWIPE
    }
    readingEventPresenter.sendHifzCommand(page, lineCommand)
    val fragment = pagerAdapter.getFragmentIfExists(position) as? QuranPage ?: return
    fragment.getAyahTracker().applyHafizPageAction(page, action)
  }

  private fun switchToQuran() {
    if (selectionStart != null) {
      endAyahMode()
    }
    val page = currentPage
    // set first, since shrinking the adapter can select another position
    showingTranslation = false
    pagerAdapter.setQuranMode()
    onShowingTranslationBackCallback.isEnabled = false
    if (shouldUpdatePageNumber()) {
      val position = quranInfo.getPositionFromPage(page, true)
      viewPager.currentItem = position
    }

    supportInvalidateOptionsMenu()
    updateActionBarTitle(page)
    updateHafizMiniBar()
    bindCurrentPageHafizProgress()
  }

  private fun switchToTranslation() {
    if (selectionStart != null) {
      endAyahMode()
    }

    if (translations!!.isEmpty()) {
      startTranslationManager()
    } else {
      val page = currentPage
      pagerAdapter.setTranslationMode()
      showingTranslation = true
      onShowingTranslationBackCallback.isEnabled = true
      if (shouldUpdatePageNumber()) {
        val position = quranInfo.getPositionFromPage(page, false)
        viewPager.currentItem = position
      }
      supportInvalidateOptionsMenu()
      updateActionBarSpinner()
      updateHafizMiniBar()
    }

    scope.launch {
      val hasArabicDatabase = withContext(Dispatchers.IO) {
        quranFileUtils.hasArabicSearchDatabase()
      }
      if (!canShowUi()) {
        return@launch
      }
      if (!hasArabicDatabase && !promptedForExtraDownload) {
        promptedForExtraDownload = true
        showGetRequiredFilesDialog()
      }
    }
  }

  fun startTranslationManager() {
    startActivity(Intent(this, TranslationManagerActivity::class.java))
  }

  private val translationItemChangedListener =
    TranslationsSpinnerAdapter.OnSelectionChangedListener { selectedItems: Set<String?>? ->
      quranSettings.activeTranslations = selectedItems
      val pos = viewPager.currentItem - 1
      for (count in 0..2) {
        if (pos + count < 0) {
          continue
        }
        val f = pagerAdapter.getFragmentIfExists(pos + count)
        if (f is TranslationFragment) {
          f.refresh()
        } else if (f is TabletFragment) {
          f.refresh()
        }
      }
    }

  override fun onAddTagSelected() {
    val fm = supportFragmentManager
    val dialog = AddTagDialog()
    dialog.show(fm, AddTagDialog.TAG)
  }

  private fun updateActionBarTitle(page: Int) {
    val sura = quranDisplayData.getSuraNameFromPage(this, page, true)
    val actionBar = supportActionBar
    if (actionBar != null) {
      translationsSpinner.visibility = View.GONE
      actionBar.setDisplayShowTitleEnabled(true)
      actionBar.title = sura
      val desc = quranDisplayData.getPageSubtitle(this, page)
      actionBar.subtitle = desc
    }
  }

  private fun refreshActionBarSpinner() {
    if (translationsSpinnerAdapter != null) {
      translationsSpinnerAdapter!!.notifyDataSetChanged()
    } else {
      updateActionBarSpinner()
    }
  }

  private val currentPage: Int
    get() = quranInfo.getPageFromPosition(viewPager.currentItem, isDualPageVisible)

  private fun updateActionBarSpinner() {
    if (translationNames.isEmpty()) {
      val page = currentPage
      updateActionBarTitle(page)
      return
    }

    if (translationsSpinnerAdapter == null) {
      translationsSpinnerAdapter = object : TranslationsSpinnerAdapter(
        this,
        R.layout.translation_ab_spinner_item, translationNames, translations,
        if (activeTranslationsFilesNames == null) quranSettings.activeTranslations else activeTranslationsFilesNames,
        translationItemChangedListener
      ) {
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
          val type = super.getItemViewType(position)
          val view = super.getView(position, convertView, parent)
          if (type == 0) {
            val holder = view.tag as SpinnerHolder
            val page: Int = currentPage

            val sura =
              quranDisplayData.getSuraNameFromPage(this@PagerActivity, page, true)
            holder.title.text = sura
            holder.title.setTextColor(ResourcesCompat.getColor(resources, R.color.toolbar_text, null))
            val desc = quranDisplayData.getPageSubtitle(this@PagerActivity, page)
            holder.subtitle.text = desc
            holder.subtitle.visibility = View.VISIBLE
            holder.subtitle.setTextColor(ResourcesCompat.getColor(resources, R.color.toolbar_secondary_text, null))
          }
          return view
        }
      }
      translationsSpinner.adapter = translationsSpinnerAdapter
    }

    val actionBar = supportActionBar
    if (actionBar != null) {
      actionBar.setDisplayShowTitleEnabled(false)
      translationsSpinner.visibility = View.VISIBLE
    }
  }

  private fun onDownloadSuccess() {
    refreshQuranPages()
    audioPresenter.onDownloadSuccess()
  }

  fun toggleActionBarVisibility(visible: Boolean) {
    if (visible == isActionBarHidden) {
      toggleActionBar()
    }
  }

  fun toggleActionBar() {
    if (isActionBarHidden) {
      setUiVisibility(true)

      isActionBarHidden = false
    } else {
      handler.removeMessages(MSG_HIDE_ACTIONBAR)
      setUiVisibility(false)

      isActionBarHidden = true
    }
  }

  private fun ensurePage(sura: Int, ayah: Int) {
    val page = quranInfo.getPageFromSuraAyah(sura, ayah)
    if (quranInfo.isValidPage(page)) {
      val position = quranInfo.getPositionFromPage(page, isDualPageVisible)
      if (position != viewPager.currentItem) {
        viewPager.currentItem = position
      }
    }
  }

  private fun requestTranslationsList() {
    translationJob =
      translationListPresenter.registerForTranslations { titles: Array<String>, updatedTranslations: List<LocalTranslation> ->
        var currentActiveTranslationsFilesNames = quranSettings.activeTranslations
        if (currentActiveTranslationsFilesNames.isEmpty() && updatedTranslations.isNotEmpty()) {
          currentActiveTranslationsFilesNames = HashSet()
          val items = updatedTranslations.size
          for (i in 0 until items) {
            currentActiveTranslationsFilesNames.add(updatedTranslations[i].filename)
          }
        }
        activeTranslationsFilesNames = currentActiveTranslationsFilesNames

        if (translationsSpinnerAdapter != null) {
          translationsSpinnerAdapter!!
            .updateItems(titles, updatedTranslations, activeTranslationsFilesNames)
        }
        translationNames = titles
        translations = updatedTranslations
        if (showingTranslation) {
          // Since translation items have changed, need to
          updateActionBarSpinner()
        }
      }
  }

  override fun showReadingBookmarkChangedToast(
    change: ReadingBookmarkChange,
    isEducation: Boolean,
    onUndo: () -> Unit,
    onDismiss: () -> Unit
  ) {
    val toastView = createReadingBookmarkToastView(
      this,
      change,
      isEducation,
      quranNaming,
      onUndo = onUndo,
      onDismiss = onDismiss
    )
    readingBookmarkToastView = toastView
    bottomToastHost.show(toastView)
  }

  override fun dismissReadingBookmarkChangedToast() {
    readingBookmarkToastView?.let(bottomToastHost::dismiss)
    readingBookmarkToastView = null
  }

  // region Audio playback
  private fun currentQariItem(): QariItem {
    return fromQari(this, qariManager.currentQari())
  }

  override fun onContinuePlaybackPressed() {
    handlePlayback(null)
  }

  override fun onPlayPressed() {
    val position = viewPager.currentItem
    val page = quranInfo.getPageFromPosition(position, isDualPageVisible)

    // log the event
    quranEventLogger.logAudioPlayback(
      QuranEventLogger.AudioPlaybackSource.PAGE,
      currentQariItem(), isDualPages, showingTranslation, isSplitScreen
    )

    val startSura = quranDisplayData.safelyGetSuraOnPage(page)
    val startAyah = quranInfo.getFirstAyahOnPage(page)
    val startingSuraList = quranInfo.getListOfSurahWithStartingOnPage(page)
    if (startingSuraList.isEmpty() ||
      (startingSuraList.size == 1 && startingSuraList[0] == startSura)
    ) {
      playFromAyah(startSura, startAyah)
    } else {
      promptForMultipleChoicePlay(page, startSura, startAyah, startingSuraList)
    }
  }

  private fun playFromAyah(startSura: Int, startAyah: Int) {
    val page = quranInfo.getPageFromSuraAyah(startSura, startAyah)
    val start = SuraAyah(startSura, startAyah)
    val end = selectionEnd
    // handle the case of multiple ayat being selected and play them as a range if so
    val ending = if ((end == null || start == end || start.after(end))) null else end
    playFromAyah(start, ending, page, 0, 0, ending != null, 1.0f)
  }

  fun playFromAyah(
    start: SuraAyah,
    end: SuraAyah?,
    page: Int,
    verseRepeat: Int,
    rangeRepeat: Int,
    enforceRange: Boolean,
    playbackSpeed: Float
  ) {
    val ending = end
      ?: audioUtils.getLastAyahToPlay(
        start, page,
        quranSettings.preferredDownloadAmount, isDualPageVisible
      )

    if (ending != null) {
      Timber.d(
        "playFromAyah - " + start + ", ending: " +
            ending + " - original: " + end + " -- " +
            quranSettings.preferredDownloadAmount
      )
      val item = currentQariItem()
      val shouldStream = quranSettings.shouldStream()
      audioPresenter.play(
        start,
        ending,
        item,
        verseRepeat,
        rangeRepeat,
        enforceRange,
        playbackSpeed,
        shouldStream
      )
    }
  }

  override fun handleRequiredDownload(downloadIntent: Intent?) {
    var needsPermission = needsPermissionToDownloadOver3g
    if (needsPermission) {
      if (QuranUtils.isOnWifiNetwork(this)) {
        Timber.d("on wifi, don't need permission for download...")
        needsPermission = false
      }
    }

    if (needsPermission) {
      downloadInfoStreams.requestDownloadNetworkPermission()
    } else if (!havePostNotificationPermission(this)) {
      if (canRequestPostNotificationPermission(this)) {
        promptDialog = buildPostPermissionDialog(
          this,
          {
            promptDialog = null
            requestPermissionLauncher!!.launch(Manifest.permission.POST_NOTIFICATIONS)
          }, {
            proceedWithDownload(downloadIntent)
            promptDialog = null
          })
        promptDialog!!.show()
      } else {
        requestPermissionLauncher!!.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    } else {
      proceedWithDownload(downloadIntent)
    }
  }

  override fun proceedWithDownload(downloadIntent: Intent?) {
    if (isActionBarHidden) {
      toggleActionBar()
    }
    downloadInfoStreams.downloadRequested()
    Timber.d("starting service in handleRequiredDownload")
    startService(downloadIntent)
  }

  override fun handlePlayback(request: AudioRequest?) {
    needsPermissionToDownloadOver3g = true
    val intent = Intent(this, AudioService::class.java)
    intent.setAction(AudioService.ACTION_PLAYBACK)
    if (request != null) {
      intent.putExtra(AudioService.EXTRA_PLAY_INFO, request)
    }

    Timber.d("starting service for audio playback")
    startService(intent)
  }

  override fun onPausePressed() {
    startService(
      audioUtils.getAudioIntent(
        this, AudioService.ACTION_PAUSE
      )
    )
  }

  override fun setPlaybackSpeed(speed: Float) {
    val lastAudioRequest = audioStatusRepositoryBridge.audioRequest()
    if (lastAudioRequest != null) {
      val updatedAudioRequest = lastAudioRequest.copy(playbackSpeed = speed)

      val i = Intent(this, AudioService::class.java)
      i.setAction(AudioService.ACTION_UPDATE_SETTINGS)
      i.putExtra(AudioService.EXTRA_PLAY_INFO, updatedAudioRequest)
      startService(i)
    }
  }

  override fun onNextPressed() {
    startService(
      audioUtils.getAudioIntent(
        this,
        AudioService.ACTION_SKIP
      )
    )
  }

  override fun onPreviousPressed() {
    startService(
      audioUtils.getAudioIntent(
        this,
        AudioService.ACTION_REWIND
      )
    )
  }

  override fun onAudioSettingsPressed() {
    showSlider(ensureSlidingPanelAdapter().getPagePosition(SlidingPagerAdapter.AUDIO_PAGE))
  }

  override fun onShowQariList() {
    val page = currentPage
    val start = selectionStart
    val end = selectionEnd

    val startSura = quranDisplayData.safelyGetSuraOnPage(page)
    val startAyah = quranInfo.getFirstAyahOnPage(page)

    val starting = start ?: SuraAyah(startSura, startAyah)
    val ending = end
      ?: audioUtils.getLastAyahToPlay(
        starting, page,
        quranSettings.preferredDownloadAmount, isDualPageVisible
      )!!
    showSheet(QariListWrapper(this, starting, ending, onDismissed = ::dismissSheet))
  }

  private fun showSheet(sheet: View) {
    readerCoachmarkState.value = null
    overlay.removeAllViews()
    overlay.addView(sheet, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    overlay.visibility = View.VISIBLE
    toggleActionBarVisibility(false)
  }

  private fun dismissSheet() {
    overlay.removeAllViews()
    overlay.visibility = View.GONE
    toggleActionBarVisibility(true)
    updateReaderCoachmark()
  }

  private fun currentPageTarget(): ReadingBookmarkTarget.Page {
    val page = currentPage
    val otherPage = (page + 1).takeIf { isDualPageVisible && quranInfo.isValidPage(it) }
    return ReadingBookmarkTarget.Page(page, otherPage)
  }

  private fun showReadingBookmarkSheet(target: ReadingBookmarkTarget) {
    showSheet(ReadingBookmarkSheetWrapper(this, target, onDismissed = ::dismissSheet))
  }

  private fun showPageThemeSheet() {
    showSheet(PageThemeSheetWrapper(this, quranSettings, onDismissed = ::dismissSheet))
  }

  private fun showTranslationDisplaySheet() {
    showSheet(
      TranslationDisplaySheetWrapper(
        context = this,
        quranSettings = quranSettings,
        onSettingsChanged = ::refreshTranslationPages,
        onDismissed = ::dismissSheet
      )
    )
  }

  private fun refreshTranslationPages(reloadVerses: Boolean) {
    val pos = viewPager.currentItem
    val start = if (pos == 0) 0 else pos - 1
    val end = if (pos == pagerAdapter.count - 1) pos else pos + 1
    for (i in start..end) {
      val f = pagerAdapter.getFragmentIfExists(i)
      if (reloadVerses) {
        if (f is QuranPage) {
          f.updateView()
        }
        if (f is TabletFragment) {
          f.refresh()
        }
      } else {
        when (f) {
          is TranslationFragment -> f.refreshDisplayStyle()
          is QuranPage -> f.updateView()
        }
      }
    }
  }

  private fun showAyahBookmarkSheet(suraAyah: SuraAyah, endSuraAyah: SuraAyah = suraAyah) {
    showSheet(
      AyahBookmarkWrapper(
        context = this,
        currentAyah = suraAyah,
        collectionChoicesFlow = combine(
          collectionDao.collectionsFlow(),
          collectionDao.collectionIdsContainingFlow(suraAyah)
        ) { collections, includedIds ->
          collections.map { collection ->
            AyahCollectionChoice(
              id = collection.id,
              name = collection.name,
              entryCount = collection.entryCount,
              isIncluded = collection.id in includedIds,
              color = collection.color
            )
          }
        },
        onDismissed = ::dismissSheet,
        onAddToCollection = { id, name ->
          addAyahToCollection(id, name, suraAyah, endSuraAyah)
        },
        onCreateCollection = { name ->
          createCollectionAndAdd(name, suraAyah, endSuraAyah)
        },
        isNightMode = quranSettings.isNightMode
      )
    )
  }

  private fun showAyahNotesSheet(start: SuraAyah, end: SuraAyah) {
    showSheet(
      AyahNotesWrapper(
        context = this,
        provider = this,
        start = start,
        end = end,
        onOpenNote = { startActivity(NoteEditorActivity.editNoteIntent(this, it)) },
        onAddNote = { first, last -> startActivity(NoteEditorActivity.newNoteIntent(this, first, last)) },
        onDismissed = ::dismissSheet
      )
    )
  }

  private fun addAyahToCollection(
    collectionId: Long,
    collectionName: String,
    start: SuraAyah,
    end: SuraAyah
  ) {
    lifecycleScope.launch {
      val existing = collectionDao.entries(collectionId).firstOrNull { entry ->
        entry.start == start && entry.end == end
      }
      if (existing != null) {
        collectionDao.deleteEntry(existing.id)
        Toast.makeText(
          this@PagerActivity,
          getString(R.string.collection_removed, collectionName),
          Toast.LENGTH_SHORT
        ).show()
      } else {
        val entryName = collectionRangeLabel(this@PagerActivity, quranDisplayData, start, end)
        collectionDao.addEntry(collectionId, entryName, start, end)
        Toast.makeText(
          this@PagerActivity,
          getString(R.string.collection_added, collectionName),
          Toast.LENGTH_SHORT
        ).show()
      }
    }
  }

  private fun createCollectionAndAdd(name: String, start: SuraAyah, end: SuraAyah) {
    lifecycleScope.launch {
      val collectionId = collectionDao.createCollection(name)
      val entryName = collectionRangeLabel(this@PagerActivity, quranDisplayData, start, end)
      collectionDao.addEntry(collectionId, entryName, start, end)
      Toast.makeText(
        this@PagerActivity,
        getString(R.string.collection_added, name),
        Toast.LENGTH_SHORT
      ).show()
    }
  }

  fun updatePlayOptions(
    rangeRepeat: Int,
    verseRepeat: Int,
    enforceRange: Boolean,
    playbackSpeed: Float
  ): Boolean {
    val lastAudioRequest = audioStatusRepositoryBridge.audioRequest()
    if (lastAudioRequest != null) {
      val updatedAudioRequest = lastAudioRequest.copy(
        repeatInfo = verseRepeat,
        rangeRepeatInfo = rangeRepeat,
        enforceBounds = enforceRange,
        playbackSpeed = playbackSpeed
      )
      val i = Intent(this, AudioService::class.java)
      i.setAction(AudioService.ACTION_UPDATE_SETTINGS)
      i.putExtra(AudioService.EXTRA_PLAY_INFO, updatedAudioRequest)
      startService(i)
      return true
    } else {
      return false
    }
  }

  override fun setRepeatCount(repeatCount: Int) {
    val lastAudioRequest = audioStatusRepositoryBridge.audioRequest()
    if (lastAudioRequest != null) {
      val updatedAudioRequest = lastAudioRequest.copy(repeatInfo = repeatCount)

      val i = Intent(this, AudioService::class.java)
      i.setAction(AudioService.ACTION_UPDATE_SETTINGS)
      i.putExtra(AudioService.EXTRA_PLAY_INFO, updatedAudioRequest)
      startService(i)
    }
  }

  override fun onStopPressed() {
    startService(audioUtils.getAudioIntent(this, AudioService.ACTION_STOP))
  }

  override fun onCancelPressed(cancelDownload: Boolean) {
    if (cancelDownload) {
      needsPermissionToDownloadOver3g = true

      val i = Intent(this, QuranDownloadService::class.java)
      i.setAction(QuranDownloadService.ACTION_CANCEL_DOWNLOADS)
      startService(i)
    } else {
      startService(audioUtils.getAudioIntent(this, AudioService.ACTION_STOP))
    }
  }

  override fun onAcceptPressed() {
    needsPermissionToDownloadOver3g = false
    audioPresenter.onDownloadPermissionGranted()
  }

  //endregion

  private val selectionStart: SuraAyah?
    // region Ayah selection
    get() {
      val currentSelection = readingEventPresenter.currentAyahSelection()
      return currentSelection.startSuraAyah()
    }

  private val selectionEnd: SuraAyah?
    get() {
      val currentSelection = readingEventPresenter.currentAyahSelection()
      return currentSelection.endSuraAyah()
    }

  val lastAudioRequest: AudioRequest?
    get() = audioStatusRepositoryBridge.audioRequest()

  fun endAyahMode() {
    readingEventPresenterBridge.clearSelectedAyah()
    slidingPanel.collapsePane()
  }

  //endregion
  private fun updateSelectedTranslationAyah(start: SuraAyah?) {
    val ayahTracker = resolveCurrentTracker()
    if (ayahTracker != null) {
      lastSelectedTranslationAyah = ayahTracker.getQuranAyahInfo(start!!.sura, start.ayah)
    }
  }

  private fun resolveCurrentTracker(): AyahTracker? {
    val position = viewPager.currentItem
    val f = pagerAdapter.getFragmentIfExists(position)
    return if (f is QuranPage && f.isVisible) {
      (f as QuranPage).getAyahTracker()
    } else {
      null
    }
  }

  internal fun onAyahMenuAction(action: AyahMenuAction) {
    when (action) {
      is AyahMenuAction.Play -> {
        quranEventLogger.logAudioPlayback(
          QuranEventLogger.AudioPlaybackSource.AYAH,
          currentQariItem(), isDualPages, showingTranslation, isSplitScreen
        )
        playFromAyah(action.start.sura, action.start.ayah)
        toggleActionBarVisibility(true)
      }
      AyahMenuAction.ShowTranslation -> {
        showSlider(ensureSlidingPanelAdapter().getPagePosition(SlidingPagerAdapter.TRANSLATION_PAGE))
        return
      }
      AyahMenuAction.Recite -> {
        onEndSessionBackCallback.isEnabled = true
        pagerActivityRecitationPresenter.onRecitationPressed()
      }
      is AyahMenuAction.Copy -> shareAyah(action.start, action.end, isCopy = true)
      is AyahMenuAction.ShareLink -> shareAyahLink(action.start, action.end)
      is AyahMenuAction.ShareText -> shareAyah(action.start, action.end, isCopy = false)
      is AyahMenuAction.ShowReadingBookmarks -> showReadingBookmarkSheet(ReadingBookmarkTarget.Ayah(action.ayah))
      is AyahMenuAction.ShowCollections -> {
        val currentSelection = readingEventPresenter.currentAyahSelection()
        val start = currentSelection.startSuraAyah() ?: action.ayah
        val end = currentSelection.endSuraAyah() ?: action.ayah
        showAyahBookmarkSheet(start, end)
      }
      is AyahMenuAction.AddToHifz -> {
        showAddHifzSheet(action.start, action.end)
      }
      is AyahMenuAction.ShowNote -> {
        showAyahNoteSheet(action.start, action.end)
      }
      is AyahMenuAction.ShowMutashabihat -> {
        showMutashabihatSheet(action.ayah)
      }
      is AyahMenuAction.AddNote ->
        addNoteLauncher.launch(NoteEditorActivity.newNoteIntent(this, action.start, action.end))
      is AyahMenuAction.ShowNotes -> showAyahNotesSheet(action.start, action.end)
    }
    endAyahMode()
  }

  private fun shareAyah(start: SuraAyah, end: SuraAyah, isCopy: Boolean) {
    val translation = if (showingTranslation && !translations.isNullOrEmpty()) {
      updateSelectedTranslationAyah(start)
      lastSelectedTranslationAyah
    } else null

    scope.launch {
      val result = ayahSharer.prepareText(this@PagerActivity, start, end, translation)
      if (!canShowUi()) return@launch
      when (result) {
        AyahShareText.MissingDatabase -> showGetRequiredFilesDialog()
        AyahShareText.Empty -> Unit
        is AyahShareText.Ready -> if (isCopy) {
          result.copyToClipboard(this@PagerActivity, getString(R.string.app_name))
          makeText(this@PagerActivity, ShareR.string.ayah_copied_popup, Toast.LENGTH_SHORT).show()
        } else {
          result.share(this@PagerActivity)
        }
      }
    }
  }

  fun shareAyahLink(start: SuraAyah, end: SuraAyah) {
    if (canShowUi()) ayahSharer.shareLink(this, start, end)
  }

  private fun showSlider(sliderPage: Int) {
    ensureSlidingPanelAdapter()
    readingEventPresenterBridge.clearMenuForSelection()
    if (selectionStart == null && lastAudioRequest == null) {
      // start from the same ayah as the play button
      val page = currentPage
      readingEventPresenter.setDetailsPanelAyah(
        SuraAyah(quranDisplayData.safelyGetSuraOnPage(page), quranInfo.getFirstAyahOnPage(page))
      )
    }
    slidingPager.currentItem = sliderPage
    slidingPanel.showPane()
    // TODO there's got to be a better way than this hack
    // The issue is that smoothScrollTo returns if mCanSlide is false
    // and it's false when the panel is GONE and showPane only calls
    // requestLayout, and only in onLayout does mCanSlide become true.
    // So by posting this later it gives time for onLayout to run.
    handler.post { slidingPanel.expandPane() }
  }

  private fun promptForMultipleChoicePlay(
    page: Int, startSura: Int, startAyah: Int, startingSuraList: List<Int>
  ) {
    val options = mutableListOf<PlaybackStartOption>()
    if (startSura != startingSuraList[0]) {
      val startSuraName = quranDisplayData.getSuraName(this, startSura, false)
      options.add(
        PlaybackStartOption(
          title = getString(R.string.starting_page_label),
          subtitle = "$startSuraName · $startSura:$startAyah",
          sura = startSura,
          ayah = startAyah,
          isPageStart = true
        )
      )
    }
    startingSuraList.forEachIndexed { idx, sura ->
      val suraName = quranDisplayData.getSuraName(this, sura, false)
      val isFirstOption = options.isEmpty() && idx == 0
      options.add(
        PlaybackStartOption(
          title = suraName,
          subtitle = getString(R.string.playback_start_from_ayah, 1),
          sura = sura,
          ayah = 1,
          isPageStart = isFirstOption
        )
      )
    }

    val wasHidden = isActionBarHidden
    if (wasHidden) {
      isHafizSheetActive = true
    }
    val useDark = quranSettings.isNightMode ||
      (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val sheet = StartPlaybackSheetWrapper(
      context = this,
      useDarkTheme = useDark,
      keepNavBar = shouldKeepNavigationBarVisible(),
      pageNumber = page,
      options = options,
      onOptionSelected = { option ->
        playFromAyah(option.sura, option.ayah)
      },
      onDismissed = {
        overlay.removeAllViews()
        overlay.visibility = View.GONE
        if (wasHidden) {
          keepChromeHiddenAfterSheetDismiss()
        }
      }
    )
    overlay.removeAllViews()
    overlay.addView(
      sheet,
      ViewGroup.LayoutParams.MATCH_PARENT,
      ViewGroup.LayoutParams.MATCH_PARENT
    )
    overlay.visibility = View.VISIBLE
  }

  private inner class SlidingPanelListener : SlidingUpPanelLayout.PanelSlideListener {
    override fun onPanelSlide(panel: View, slideOffset: Float) {
    }

    override fun onPanelCollapsed(panel: View) {
      if (selectionStart != null) {
        endAyahMode()
      }
      slidingPanel.hidePane()
      readingEventPresenter.onPanelClosed()
      onClearAyahModeBackCallback.isEnabled = false
    }

    override fun onPanelExpanded(panel: View) {
      readingEventPresenter.onPanelOpened()
      onClearAyahModeBackCallback.isEnabled = true
    }

    override fun onPanelAnchored(panel: View) {
    }
  }

  companion object {
    private val PAGE_COLOR_PREFERENCES = setOf(
      Constants.PREF_PAGE_THEME,
      Constants.PREF_PAGE_APPEARANCE,
      Constants.PREF_APP_THEME,
      Constants.PREF_NIGHT_MODE_TEXT_BRIGHTNESS,
      Constants.PREF_NIGHT_MODE_BACKGROUND_BRIGHTNESS,
      Constants.PREF_USE_OLD_BACKGROUND
    )
    private val HAFIZ_PREFERENCES = setOf(
      Constants.PREF_HAFIZ_MODE,
      Constants.PREF_HAFIZ_PRACTICE_MODE,
      Constants.PREF_HAFIZ_MODE_TYPE,
      Constants.PREF_HAFIZ_SHOW_AYAH_NUMBERS,
      Constants.PREF_HAFIZ_FIRST_WORDS_COUNT,
      Constants.PREF_HAFIZ_COVER_STYLE,
      Constants.PREF_HAFIZ_DUAL_PAGE_UNIFIED
    )
    private const val AUDIO_DOWNLOAD_KEY = "AUDIO_DOWNLOAD_KEY"
    private const val LAST_READ_PAGE = "LAST_READ_PAGE"
    private const val LAST_READING_SESSION_ID = "LAST_READING_SESSION_ID"
    private const val LAST_READING_MODE_IS_TRANSLATION = "LAST_READING_MODE_IS_TRANSLATION"
    private const val LAST_ACTIONBAR_STATE = "LAST_ACTIONBAR_STATE"
    private const val LAST_FOLDING_STATE = "LAST_FOLDING_STATE"
    private const val LAST_KHATAM_SESSION = "LAST_KHATAM_SESSION"
    private const val MAX_HAFIZ_FIRST_WORDS = 1
    private const val KHATAM_DWELL_MS = 1_800L

    const val EXTRA_JUMP_TO_TRANSLATION: String = "jumpToTranslation"
    const val EXTRA_HIGHLIGHT_SURA: String = "highlightSura"
    const val EXTRA_HIGHLIGHT_AYAH: String = "highlightAyah"
    const val EXTRA_HIGHLIGHT_END_SURA: String = "highlightEndSura"
    const val EXTRA_HIGHLIGHT_END_AYAH: String = "highlightEndAyah"
    const val EXTRA_START_HIFZ_MODE: String = "startHifzMode"
    const val EXTRA_START_IMMERSIVE: String = "startImmersive"
    const val EXTRA_HIFZ_SCOPE_START_SURA: String = "hifzScopeStartSura"
    const val EXTRA_HIFZ_SCOPE_START_AYAH: String = "hifzScopeStartAyah"
    const val EXTRA_HIFZ_SCOPE_END_SURA: String = "hifzScopeEndSura"
    const val EXTRA_HIFZ_SCOPE_END_AYAH: String = "hifzScopeEndAyah"
    const val EXTRA_HIFZ_ENTRY_ID: String = "hifzEntryId"
    const val EXTRA_HIFZ_ENTRY_TITLE: String = "hifzEntryTitle"
    const val EXTRA_HIFZ_QUEUE_IDS: String = "hifzQueueIds"
    const val EXTRA_KHATAM_SESSION: String = "khatamSession"
    const val LAST_WAS_DUAL_PAGES: String = "wasDualPages"

    private const val DEFAULT_HIDE_AFTER_TIME: Long = 2000

    const val MSG_HIDE_ACTIONBAR: Int = 1

    // AYAH ACTION PANEL STUFF
    // Max height of sliding panel (% of screen)
    private const val PANEL_MAX_HEIGHT = 0.6f
  }
}
