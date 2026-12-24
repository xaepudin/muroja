package com.quran.labs.androidquran.ayahsearch

import android.app.SearchManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.text.format.DateUtils
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.quran.data.core.QuranInfo
import com.quran.data.dao.RecentPagesDao
import com.quran.data.model.Page
import com.quran.data.model.SuraAyah
import com.quran.data.source.PageProvider
import com.quran.labs.androidquran.QuranApplication
import com.quran.labs.androidquran.QuranDataActivity
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.ui.core.HighlightColors
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.labs.androidquran.data.QuranDataProvider
import com.quran.labs.androidquran.data.QuranDisplayData
import com.quran.labs.androidquran.khatam.KhatamPlanRepository
import com.quran.labs.androidquran.presenter.data.ReaderReadinessTracker
import com.quran.labs.androidquran.ui.TranslationManagerActivity
import com.quran.labs.androidquran.ui.collection.CollectionArabicStyle
import com.quran.labs.androidquran.ui.collection.CollectionDialogs
import com.quran.labs.androidquran.ui.collection.CollectionReadingActivity
import com.quran.labs.androidquran.ui.collection.MushafAyahSnippetLoader
import com.quran.labs.androidquran.ui.collection.collectionRangeLabel
import com.quran.labs.androidquran.ui.helpers.QuranNavigator
import com.quran.labs.androidquran.util.QuranFileUtils
import com.quran.labs.androidquran.util.QuranScreenInfo
import com.quran.labs.androidquran.util.QuranSettings
import com.quran.labs.androidquran.util.QuranUtils
import com.quran.mobile.collection.AyahCollectionDao
import com.quran.mobile.collection.AyahNoteDao
import com.quran.mobile.collection.HifzEntryDao
import com.quran.mobile.collection.model.AyahCollection
import com.quran.mobile.collection.model.AyahNote
import com.quran.mobile.collection.model.HifzEntry
import com.quran.mobile.feature.share.R as ShareR
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.text.Normalizer

/**
 * Polished Option D — Personal Quran Hub Search:
 * Elevated pill omnibar + smooth Compose scope switcher (`Quran` · `Meaning` · `My Library`),
 * real Recent Pages cards (with Khatam badge), instant Quick Jump, and compact Tune menu.
 */
class AyahSearchActivity : AppCompatActivity() {

  @Inject lateinit var lafziSearchRepository: LafziSearchRepository
  @Inject lateinit var ayahSearchTranslationRepository: AyahSearchTranslationRepository
  @Inject lateinit var collectionDao: AyahCollectionDao
  @Inject lateinit var ayahNoteDao: AyahNoteDao
  @Inject lateinit var hifzEntryDao: HifzEntryDao
  @Inject lateinit var recentPagesDao: RecentPagesDao
  @Inject lateinit var khatamPlanRepository: KhatamPlanRepository
  @Inject lateinit var quranNavigatorFactory: QuranNavigator.Factory
  @Inject lateinit var pageProvider: PageProvider
  @Inject lateinit var quranFileUtils: QuranFileUtils
  @Inject lateinit var quranScreenInfo: QuranScreenInfo
  @Inject lateinit var quranInfo: QuranInfo
  @Inject lateinit var quranDisplayData: QuranDisplayData
  @Inject lateinit var quranSettings: QuranSettings
  @Inject lateinit var readerReadinessTracker: ReaderReadinessTracker

  private val quranNavigator by lazy { quranNavigatorFactory.create(this) }
  private lateinit var mushafSnippetLoader: MushafAyahSnippetLoader

  private enum class SearchMode {
    PHONETIC,
    TRANSLATION,
    LIBRARY
  }

  private sealed class QuickJumpTarget {
    data class PageJump(val page: Int, val suraName: String, val juz: Int) : QuickJumpTarget()
    data class AyahJump(val sura: Int, val ayah: Int, val suraName: String, val page: Int) : QuickJumpTarget()
    data class SurahJump(val sura: Int, val suraName: String, val page: Int, val ayahCount: Int) : QuickJumpTarget()
  }

  private data class RecentPageCard(
    val page: Int,
    val localizedPage: String,
    val suraName: String,
    val juzLabel: String,
    val timeLabel: String,
    val isKhatam: Boolean
  )

  private data class LibrarySearchResults(
    val query: String = "",
    val notes: List<AyahNote> = emptyList(),
    val collections: List<Pair<AyahCollection, String?>> = emptyList(),
    val hifzEntries: List<HifzEntry> = emptyList()
  ) {
    val totalCount: Int get() = notes.size + collections.size + hifzEntries.size
  }

  private data class SearchHeaderUiState(
    val mode: SearchMode = SearchMode.PHONETIC,
    val resultCount: Int = 0,
    val showResultMeta: Boolean = false,
    val distinctSurahCount: Int = 0,
    val selectedSurahLabel: String? = null,
    val useMushaf: Boolean = false
  )

  private lateinit var backButton: ImageButton
  private lateinit var tuneButton: ImageButton
  private lateinit var searchInputLayout: TextInputLayout
  private lateinit var searchInput: TextInputEditText
  private lateinit var scopeTabsCompose: ComposeView
  private lateinit var quickJumpCompose: ComposeView
  private lateinit var libraryResultsCompose: ComposeView
  private lateinit var initialStateCompose: ComposeView
  private lateinit var statusView: TextView
  private lateinit var emptyState: View
  private lateinit var emptyText: TextView
  private lateinit var emptyTryNonVocal: TextView
  private lateinit var progress: ProgressBar
  private lateinit var resultsList: RecyclerView
  private lateinit var adapter: AyahSearchAdapter

  private val headerUiState = mutableStateOf(SearchHeaderUiState())
  private val quickJumpState = mutableStateOf<QuickJumpTarget?>(null)
  private val libraryResultsState = mutableStateOf(LibrarySearchResults())
  private val recentQueriesState = mutableStateOf<List<String>>(emptyList())
  private val recentPagesState = mutableStateOf<List<RecentPageCard>>(emptyList())
  private val hasTranslationInstalledState = mutableStateOf(true)

  private var searchMode = SearchMode.PHONETIC
  private var searchJob: Job? = null
  private var debounceJob: Job? = null
  private var translationJob: Job? = null
  private var lastQuery: String? = null
  private var isVocal = true
  private var showTranslation = true
  private var useMushaf = false
  private var showSimilarity = false
  private var selectedSurahFilter: Int? = null
  private var allResults: List<AyahSearchResult> = emptyList()
  private var translationsLoadedForQuery: String? = null
  private var suppressTextWatcher = false
  private var quickJumpContentSet = false
  private var libraryResultsContentSet = false

  override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)

    (application as QuranApplication).applicationComponent.inject(this)
    setContentView(R.layout.activity_ayah_search)

    backButton = findViewById(R.id.search_back_button)
    tuneButton = findViewById(R.id.search_tune_button)
    searchInputLayout = findViewById(R.id.search_input_layout)
    searchInput = findViewById(R.id.search_input)
    scopeTabsCompose = findViewById(R.id.unified_filters_compose)
    quickJumpCompose = findViewById(R.id.unified_top_compose)
    libraryResultsCompose = findViewById(R.id.library_results_compose)
    initialStateCompose = findViewById(R.id.initial_state)
    statusView = findViewById(R.id.status_area)
    emptyState = findViewById(R.id.empty_state)
    emptyText = findViewById(R.id.empty_text)
    emptyTryNonVocal = findViewById(R.id.empty_try_non_vocal)
    progress = findViewById(R.id.search_progress)
    resultsList = findViewById(R.id.results_list)

    searchMode = savedInstanceState?.getString(STATE_MODE)?.let {
      runCatching { SearchMode.valueOf(it) }.getOrNull()
    } ?: SearchMode.PHONETIC
    isVocal = savedInstanceState?.getBoolean(STATE_VOCAL)
      ?: quranSettings.isAyahSearchVocal()
    showTranslation = quranSettings.isAyahSearchShowTranslation()
    useMushaf = quranSettings.isAyahSearchUseMushaf()
    showSimilarity = quranSettings.isAyahSearchShowSimilarity()

    mushafSnippetLoader = MushafAyahSnippetLoader(
      pageProvider = pageProvider,
      quranFileUtils = quranFileUtils,
      quranScreenInfo = quranScreenInfo
    )

    adapter = AyahSearchAdapter(
      context = this,
      quranInfo = quranInfo,
      quranDisplayData = quranDisplayData,
      mushafSnippetLoader = mushafSnippetLoader,
      coroutineScope = lifecycleScope,
      onResultClick = ::openResult,
      onCopyClick = ::copyResult,
      onAddToCollectionClick = ::addResultToCollection
    )
    adapter.showTranslation = showTranslation
    adapter.showSimilarity = showSimilarity
    adapter.arabicStyle = if (useMushaf) CollectionArabicStyle.MUSHAF else CollectionArabicStyle.ME_QURAN
    resultsList.layoutManager = LinearLayoutManager(this)
    resultsList.adapter = adapter

    setupComposeSurfaces()

    val root = findViewById<View>(R.id.root)
    ViewCompat.setOnApplyWindowInsetsListener(root) { _, windowInsets ->
      val insets = windowInsets.getInsets(
        WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
      )
      root.updateLayoutParams<ViewGroup.MarginLayoutParams> {
        topMargin = insets.top
        leftMargin = insets.left
        rightMargin = insets.right
      }
      resultsList.setPadding(
        resultsList.paddingLeft,
        resultsList.paddingTop,
        resultsList.paddingRight,
        insets.bottom + dp(16)
      )
      windowInsets
    }

    backButton.setOnClickListener { finish() }
    tuneButton.setOnClickListener { showTunePopover() }
    emptyTryNonVocal.setOnClickListener {
      if (searchMode == SearchMode.PHONETIC && isVocal) {
        toggleVocalSearch()
      } else if (searchMode == SearchMode.TRANSLATION) {
        startActivity(Intent(this, TranslationManagerActivity::class.java))
      }
    }

    setupSearchInput()
    prepareSearchDatabase()
    loadDiscoveryData()
    applyModeUi(rerunIfQueryPresent = false)

    val restoredQuery = savedInstanceState?.getString(STATE_QUERY)
      ?: extractSearchIntentQuery(intent)
    if (!restoredQuery.isNullOrBlank()) {
      setQueryTextWithoutDebounce(restoredQuery)
      updateQuickJump(restoredQuery)
      submitSearch(restoredQuery, hideIme = false, saveToRecent = false)
    } else {
      resetToInitialState()
      focusSearchInput()
    }
  }

  private fun loadDiscoveryData() {
    recentQueriesState.value = loadRecentQueries()
    lifecycleScope.launch {
      val hasTrans = ayahSearchTranslationRepository.hasDownloadedTranslation()
      hasTranslationInstalledState.value = hasTrans

      val khatamPage = khatamPlanRepository.currentState()
        .takeIf { it.isActive }
        ?.nextPageToRead
      val recents = withContext(Dispatchers.IO) {
        runCatching { recentPagesDao.recentPages() }.getOrDefault(emptyList())
      }
      val now = System.currentTimeMillis()
      val cards = ArrayList<RecentPageCard>(3)
      val seenPages = HashSet<Int>()

      if (khatamPage != null) {
        seenPages.add(khatamPage)
        val sura = quranDisplayData.getSuraNameFromPage(this@AyahSearchActivity, khatamPage, false)
        val juz = quranInfo.getJuzFromPage(khatamPage)
        cards.add(
          RecentPageCard(
            page = khatamPage,
            localizedPage = QuranUtils.getLocalizedNumber(khatamPage),
            suraName = sura,
            juzLabel = "${getString(R.string.quran_juz2)} ${QuranUtils.getLocalizedNumber(juz)}",
            timeLabel = getString(R.string.recent_pages_khatam_badge),
            isKhatam = true
          )
        )
      }

      for (recent in recents) {
        if (cards.size >= 3) break
        if (!seenPages.add(recent.page)) continue
        val sura = quranDisplayData.getSuraNameFromPage(this@AyahSearchActivity, recent.page, false)
        val juz = quranInfo.getJuzFromPage(recent.page)
        val ts = recent.timestamp.toEpochMilliseconds()
        val rel = if (ts > 0L) {
          DateUtils.getRelativeTimeSpanString(
            ts,
            now,
            DateUtils.MINUTE_IN_MILLIS,
            DateUtils.FORMAT_ABBREV_RELATIVE
          ).toString()
        } else {
          ""
        }
        cards.add(
          RecentPageCard(
            page = recent.page,
            localizedPage = QuranUtils.getLocalizedNumber(recent.page),
            suraName = sura,
            juzLabel = "${getString(R.string.quran_juz2)} ${QuranUtils.getLocalizedNumber(juz)}",
            timeLabel = rel,
            isKhatam = false
          )
        )
      }
      recentPagesState.value = cards
    }
  }

  private fun setupComposeSurfaces() {
    scopeTabsCompose.visibility = View.VISIBLE
    scopeTabsCompose.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
    scopeTabsCompose.setContent {
      QuranTheme(useDarkTheme = isSystemInDarkTheme()) {
        PolishedScopeHeader(
          state = headerUiState.value,
          onSelectMode = { mode -> switchSearchMode(mode) },
          onOpenSurahFilter = { showSurahFilterDialog() },
          onToggleMushaf = { toggleMushafView() }
        )
      }
    }

    quickJumpCompose.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
    quickJumpCompose.visibility = View.GONE

    initialStateCompose.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
    initialStateCompose.setContent {
      QuranTheme(useDarkTheme = isSystemInDarkTheme()) {
        SearchDiscoveryCanvas(
          mode = headerUiState.value.mode,
          recentQueries = recentQueriesState.value,
          recentPages = recentPagesState.value,
          showDownloadTranslations = headerUiState.value.mode == SearchMode.TRANSLATION &&
            !hasTranslationInstalledState.value,
          onSelectQuery = { query ->
            setQueryTextWithoutDebounce(query)
            updateQuickJump(query)
            val minLen = if (searchMode == SearchMode.LIBRARY) 1 else MIN_QUERY_LENGTH
            if (query.length >= minLen) {
              submitSearch(query, hideIme = true, saveToRecent = true)
            }
          },
          onClearRecents = {
            quranSettings.setAyahSearchRecentQueries("")
            recentQueriesState.value = emptyList()
          },
          onOpenRecentPage = { card ->
            hideKeyboard()
            if (!canOpenReaderDirectly()) {
              startActivity(Intent(this, QuranDataActivity::class.java))
              finish()
            } else if (card.isKhatam) {
              quranNavigator.jumpToKhatam(card.page)
            } else {
              quranNavigator.jumpTo(Page(card.page))
            }
          },
          onDownloadTranslations = {
            startActivity(Intent(this, TranslationManagerActivity::class.java))
          }
        )
      }
    }

    libraryResultsCompose.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
    libraryResultsCompose.visibility = View.GONE
  }

  private fun ensureQuickJumpContent() {
    if (quickJumpContentSet) return
    quickJumpContentSet = true
    quickJumpCompose.setContent {
      val target = quickJumpState.value
      QuranTheme(useDarkTheme = isSystemInDarkTheme()) {
        if (target != null) {
          Box(modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 2.dp)) {
            QuickJumpBanner(target = target, onClick = { openQuickJump(target) })
          }
        }
      }
    }
  }

  private fun ensureLibraryResultsContent() {
    if (libraryResultsContentSet) return
    libraryResultsContentSet = true
    libraryResultsCompose.setContent {
      QuranTheme(useDarkTheme = isSystemInDarkTheme()) {
        LibraryResultsList(
          results = libraryResultsState.value,
          onOpenNote = { openLibraryNote(it) },
          onOpenCollection = { openLibraryCollection(it) },
          onOpenHifz = { openLibraryHifz(it) }
        )
      }
    }
  }

  @Composable
  private fun PolishedScopeHeader(
    state: SearchHeaderUiState,
    onSelectMode: (SearchMode) -> Unit,
    onOpenSurahFilter: () -> Unit,
    onToggleMushaf: () -> Unit
  ) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 2.dp)
    ) {
      // Sleek Material 3 segmented scope pill track (Quran · Meaning · My Library)
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(3.dp),
          horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
          val tabs = listOf(
            SearchMode.PHONETIC to stringResource(R.string.search_tab_quran),
            SearchMode.TRANSLATION to stringResource(R.string.search_tab_meaning),
            SearchMode.LIBRARY to stringResource(R.string.search_tab_library)
          )
          tabs.forEach { (mode, label) ->
            val selected = state.mode == mode
            Surface(
              shape = RoundedCornerShape(11.dp),
              color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
              border = if (selected) {
                BorderStroke(1.dp, accent.copy(alpha = 0.28f))
              } else {
                null
              },
              shadowElevation = if (selected) 1.dp else 0.dp,
              modifier = Modifier
                .weight(1f)
                .height(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .clickable(role = Role.Tab) { onSelectMode(mode) }
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1
                )
              }
            }
          }
        }
      }

      if (state.showResultMeta) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 2.dp, end = 2.dp, top = 8.dp, bottom = 2.dp)
        ) {
          Text(
            text = pluralStringResource(
              R.plurals.ayah_search_result_count,
              state.resultCount,
              state.resultCount
            ),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
          )
          if (state.mode != SearchMode.LIBRARY && state.distinctSurahCount > 1) {
            val surahLabel = state.selectedSurahLabel
              ?: stringResource(R.string.ayah_search_all_surahs_count, state.distinctSurahCount)
            CompactMetaPill(
              label = "$surahLabel ▾",
              selected = state.selectedSurahLabel != null,
              accent = accent,
              onClick = onOpenSurahFilter
            )
          }
          if (state.mode != SearchMode.LIBRARY && state.resultCount > 0) {
            CompactMetaPill(
              label = stringResource(R.string.collection_reading_mode_mushaf),
              selected = state.useMushaf,
              accent = accent,
              onClick = onToggleMushaf
            )
          }
        }
      }
    }
  }

  @Composable
  private fun CompactMetaPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
  ) {
    Surface(
      shape = RoundedCornerShape(999.dp),
      color = if (selected) accent.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(
        width = 1.dp,
        color = if (selected) accent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
      ),
      modifier = Modifier
        .clip(RoundedCornerShape(999.dp))
        .clickable(role = Role.Button, onClick = onClick)
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
      )
    }
  }

  @OptIn(ExperimentalLayoutApi::class)
  @Composable
  private fun SearchDiscoveryCanvas(
    mode: SearchMode,
    recentQueries: List<String>,
    recentPages: List<RecentPageCard>,
    showDownloadTranslations: Boolean,
    onSelectQuery: (String) -> Unit,
    onClearRecents: () -> Unit,
    onOpenRecentPage: (RecentPageCard) -> Unit,
    onDownloadTranslations: () -> Unit
  ) {
    val isDark = isSystemInDarkTheme()
    val emerald = MaterialTheme.colorScheme.primary
    val gold = if (isDark) Color(0xFFE4A84B) else Color(0xFFC47F1B)
    val examples = remember {
      listOf("bismillah", "alhamdulillah", "2:255", "p. 562", "الرحمن الرحيم")
    }

    Column(
      verticalArrangement = Arrangement.spacedBy(18.dp),
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
      if (showDownloadTranslations) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
              .fillMaxWidth()
              .padding(18.dp)
          ) {
            Text(
              text = stringResource(R.string.ayah_search_no_translations),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
              onClick = onDownloadTranslations,
              shape = RoundedCornerShape(999.dp)
            ) {
              Text(stringResource(R.string.search_translation_empty_cta))
            }
          }
        }
      }

      if (recentQueries.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = stringResource(R.string.ayah_search_recent_title),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.weight(1f)
            )
            Text(
              text = stringResource(R.string.ayah_search_clear_recent),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = emerald,
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = onClearRecents)
                .padding(horizontal = 6.dp, vertical = 2.dp)
            )
          }
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            recentQueries.forEach { query ->
              DiscoveryPill(text = query, onClick = { onSelectQuery(query) })
            }
          }
        }
      }

      // Personal Recent Pages — compact 3-up single row
      if (recentPages.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = stringResource(R.string.recent_pages_title),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          val visibleCards = recentPages.take(3)
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            visibleCards.forEach { card ->
              val accent = if (card.isKhatam) gold else emerald
              Surface(
                shape = RoundedCornerShape(13.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                  width = 1.dp,
                  color = if (card.isKhatam) {
                    gold.copy(alpha = 0.42f)
                  } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                  }
                ),
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(13.dp))
                  .clickable(role = Role.Button) { onOpenRecentPage(card) }
              ) {
                Column(
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                ) {
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accent.copy(alpha = 0.15f)
                  ) {
                    Text(
                      text = "p. ${card.localizedPage}",
                      fontSize = 10.5.sp,
                      lineHeight = 13.sp,
                      fontWeight = FontWeight.ExtraBold,
                      color = accent,
                      maxLines = 1,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                  }
                  Text(
                    text = card.suraName,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = if (card.isKhatam) card.timeLabel else card.juzLabel,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = if (card.isKhatam) FontWeight.Bold else FontWeight.Medium,
                    color = if (card.isKhatam) gold else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
          }
        }
      }

      if (mode == SearchMode.PHONETIC) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = stringResource(R.string.ayah_search_examples_title),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            examples.forEach { sample ->
              DiscoveryPill(text = sample, onClick = { onSelectQuery(sample) })
            }
          }
        }
      } else if (mode == SearchMode.LIBRARY) {
        Text(
          text = stringResource(R.string.search_library_empty_hint),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }

  @Composable
  private fun DiscoveryPill(text: String, onClick: () -> Unit) {
    Surface(
      shape = RoundedCornerShape(999.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
      modifier = Modifier
        .clip(RoundedCornerShape(999.dp))
        .clickable(role = Role.Button, onClick = onClick)
    ) {
      Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
      )
    }
  }

  @Composable
  private fun QuickJumpBanner(
    target: QuickJumpTarget,
    onClick: () -> Unit
  ) {
    val badge: String
    val title: String
    val subtitle: String
    when (target) {
      is QuickJumpTarget.PageJump -> {
        badge = target.page.toString()
        title = stringResource(R.string.search_quick_jump_page, target.page)
        subtitle = "${target.suraName} · ${stringResource(R.string.quran_juz2)} ${QuranUtils.getLocalizedNumber(target.juz)}"
      }
      is QuickJumpTarget.AyahJump -> {
        badge = "${target.sura}:${target.ayah}"
        title = stringResource(R.string.search_quick_jump_ayah, target.suraName, target.sura, target.ayah)
        subtitle = stringResource(R.string.quran_page, target.page)
      }
      is QuickJumpTarget.SurahJump -> {
        badge = target.sura.toString()
        title = stringResource(R.string.search_quick_jump_surah, target.suraName)
        subtitle = "${stringResource(R.string.quran_page, target.page)} · ${target.ayahCount} ayahs"
      }
    }

    Surface(
      shape = RoundedCornerShape(15.dp),
      color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)),
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(15.dp))
        .clickable(role = Role.Button, onClick = onClick)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp)
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
          Text(
            text = badge,
            color = MaterialTheme.colorScheme.onPrimary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Icon(
          imageVector = QuranIcons.ChevronRight,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp)
        )
      }
    }
  }

  @Composable
  private fun LibraryResultsList(
    results: LibrarySearchResults,
    onOpenNote: (AyahNote) -> Unit,
    onOpenCollection: (AyahCollection) -> Unit,
    onOpenHifz: (HifzEntry) -> Unit
  ) {
    val useDark = isSystemInDarkTheme()
    val emerald = MaterialTheme.colorScheme.primary
    val amber = if (useDark) Color(0xFFE8AB4C) else Color(0xFFC47F1B)

    LazyColumn(
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.fillMaxSize()
    ) {
      if (results.notes.isNotEmpty()) {
        item(key = "header_notes") {
          LibrarySectionLabel(stringResource(R.string.search_library_section_notes))
        }
        items(results.notes, key = { "note_${it.id}" }) { note ->
          val ref = collectionRangeLabel(
            context = this@AyahSearchActivity,
            quranDisplayData = quranDisplayData,
            startSura = note.startSura,
            startAyah = note.startAyah,
            endSura = note.endSura,
            endAyah = note.endAyah
          )
          LibraryRowCard(
            spineColor = amber,
            title = note.title.ifBlank { ref },
            subtitle = if (note.title.isNotBlank()) "$ref · ${note.body}" else note.body,
            onClick = { onOpenNote(note) }
          )
        }
      }

      if (results.collections.isNotEmpty()) {
        item(key = "header_collections") {
          LibrarySectionLabel(stringResource(R.string.search_library_section_collections))
        }
        items(results.collections, key = { "col_${it.first.id}" }) { (col, matchedEntry) ->
          val swatch = col.color?.let { HighlightColors[it].color } ?: emerald
          val countText = pluralStringResource(R.plurals.collection_entry_count, col.entryCount, col.entryCount)
          val sub = buildList {
            add(countText)
            if (!matchedEntry.isNullOrBlank()) {
              add(matchedEntry)
            } else if (col.note.isNotBlank()) {
              add(col.note)
            }
          }.joinToString(" · ")
          LibraryRowCard(
            spineColor = swatch,
            title = col.name,
            subtitle = sub,
            onClick = { onOpenCollection(col) }
          )
        }
      }

      if (results.hifzEntries.isNotEmpty()) {
        item(key = "header_hifz") {
          LibrarySectionLabel(stringResource(R.string.search_library_section_hifz))
        }
        items(results.hifzEntries, key = { "hifz_${it.id}" }) { entry ->
          val pageSpan = if (entry.startPage == entry.endPage) {
            stringResource(R.string.hifz_page_single, entry.startPage)
          } else {
            stringResource(R.string.hifz_page_range, entry.startPage, entry.endPage)
          }
          val sub = if (entry.note.isNotBlank()) "$pageSpan · ${entry.note}" else pageSpan
          LibraryRowCard(
            spineColor = emerald,
            title = entry.title,
            subtitle = sub,
            onClick = { onOpenHifz(entry) }
          )
        }
      }

      item(key = "bottom_pad") {
        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }

  @Composable
  private fun LibrarySectionLabel(text: String) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(start = 2.dp, top = 6.dp, bottom = 2.dp)
    )
  }

  @Composable
  private fun LibraryRowCard(
    spineColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
  ) {
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .clickable(role = Role.Button, onClick = onClick)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 13.dp, vertical = 11.dp)
      ) {
        Box(
          modifier = Modifier
            .width(4.dp)
            .height(32.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(spineColor)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          if (subtitle.isNotBlank()) {
            Text(
              text = subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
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

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    val query = extractSearchIntentQuery(intent)
    if (!query.isNullOrBlank()) {
      setQueryTextWithoutDebounce(query)
      updateQuickJump(query)
      submitSearch(query, hideIme = false, saveToRecent = true)
    }
  }

  private fun extractSearchIntentQuery(intent: Intent?): String? {
    if (intent?.action != Intent.ACTION_SEARCH) return null
    return intent.getStringExtra(SearchManager.QUERY)?.trim()?.takeIf { it.isNotEmpty() }
  }

  override fun onResume() {
    super.onResume()
    loadDiscoveryData()
    if (searchMode == SearchMode.TRANSLATION && allResults.isEmpty() && !lastQuery.isNullOrBlank()) {
      lifecycleScope.launch {
        if (ayahSearchTranslationRepository.hasDownloadedTranslation()) {
          rerunCurrentSearch()
        }
      }
    }
  }

  override fun onDestroy() {
    if (::mushafSnippetLoader.isInitialized) {
      mushafSnippetLoader.clear()
    }
    super.onDestroy()
  }

  override fun onSaveInstanceState(outState: Bundle) {
    super.onSaveInstanceState(outState)
    outState.putString(STATE_QUERY, lastQuery ?: searchInput.text?.toString())
    outState.putBoolean(STATE_VOCAL, isVocal)
    outState.putString(STATE_MODE, searchMode.name)
  }

  private fun showTunePopover() {
    val popup = PopupMenu(this, tuneButton)
    val isPhonetic = searchMode == SearchMode.PHONETIC
    popup.menu.add(0, MENU_MUSHAF, 0, R.string.collection_reading_mode_mushaf).apply {
      isCheckable = true
      isChecked = useMushaf
    }
    if (isPhonetic) {
      popup.menu.add(0, MENU_TRANSLATION, 1, R.string.ayah_search_chip_translation).apply {
        isCheckable = true
        isChecked = showTranslation
      }
      popup.menu.add(0, MENU_VOCAL, 2, R.string.ayah_search_chip_vowels).apply {
        isCheckable = true
        isChecked = isVocal
      }
      popup.menu.add(0, MENU_SIMILARITY, 3, R.string.ayah_search_chip_match_percent).apply {
        isCheckable = true
        isChecked = showSimilarity
      }
    }
    popup.setOnMenuItemClickListener { item ->
      when (item.itemId) {
        MENU_MUSHAF -> {
          toggleMushafView()
          true
        }
        MENU_TRANSLATION -> {
          toggleShowTranslation()
          true
        }
        MENU_VOCAL -> {
          toggleVocalSearch()
          true
        }
        MENU_SIMILARITY -> {
          toggleShowSimilarity()
          true
        }
        else -> false
      }
    }
    popup.show()
  }

  private fun switchSearchMode(mode: SearchMode) {
    if (searchMode == mode) return
    searchMode = mode
    applyModeUi(rerunIfQueryPresent = true)
  }

  private fun applyModeUi(rerunIfQueryPresent: Boolean) {
    val isPhonetic = searchMode == SearchMode.PHONETIC
    val isLibrary = searchMode == SearchMode.LIBRARY

    tuneButton.visibility = if (isLibrary) View.GONE else View.VISIBLE
    adapter.showTranslation = if (isPhonetic) showTranslation else true
    adapter.showSimilarity = if (isPhonetic) showSimilarity else false
    syncHeaderUi(showMeta = false, visibleCount = 0)

    if (rerunIfQueryPresent) {
      val currentText = searchInput.text?.toString()?.trim().orEmpty()
      val minLen = if (isLibrary) 1 else MIN_QUERY_LENGTH
      if (currentText.length >= minLen) {
        submitSearch(currentText, hideIme = false, saveToRecent = false)
      } else {
        resetToInitialState()
      }
    }
  }

  private fun syncHeaderUi(showMeta: Boolean, visibleCount: Int) {
    val distinctSurahs = if (searchMode == SearchMode.LIBRARY) 0 else allResults.map { it.sura }.distinct().size
    val selectedLabel = selectedSurahFilter?.let { quranDisplayData.getSuraName(this, it, false) }
    headerUiState.value = SearchHeaderUiState(
      mode = searchMode,
      resultCount = visibleCount,
      showResultMeta = showMeta,
      distinctSurahCount = distinctSurahs,
      selectedSurahLabel = selectedLabel,
      useMushaf = useMushaf
    )
  }

  private fun toggleMushafView() {
    useMushaf = !useMushaf
    quranSettings.setAyahSearchUseMushaf(useMushaf)
    adapter.arabicStyle = if (useMushaf) CollectionArabicStyle.MUSHAF else CollectionArabicStyle.ME_QURAN
    headerUiState.value = headerUiState.value.copy(useMushaf = useMushaf)
  }

  private fun toggleVocalSearch() {
    isVocal = !isVocal
    quranSettings.setAyahSearchVocal(isVocal)
    rerunCurrentSearch()
  }

  private fun toggleShowTranslation() {
    lifecycleScope.launch {
      val hasTranslation = ayahSearchTranslationRepository.hasDownloadedTranslation()
      if (!hasTranslation) {
        if (showTranslation) {
          showTranslation = false
          quranSettings.setAyahSearchShowTranslation(false)
          adapter.showTranslation = false
        }
        Toast.makeText(
          this@AyahSearchActivity,
          R.string.no_translation_installed,
          Toast.LENGTH_SHORT
        ).show()
        return@launch
      }

      showTranslation = !showTranslation
      quranSettings.setAyahSearchShowTranslation(showTranslation)
      adapter.showTranslation = showTranslation
      if (showTranslation) {
        val query = lastQuery
        if (query != null && allResults.isNotEmpty() && translationsLoadedForQuery != query) {
          loadTranslationsForCurrentResults(query, allResults)
        }
      }
    }
  }

  private fun toggleShowSimilarity() {
    showSimilarity = !showSimilarity
    quranSettings.setAyahSearchShowSimilarity(showSimilarity)
    adapter.showSimilarity = showSimilarity
  }

  private fun prepareSearchDatabase() {
    lifecycleScope.launch {
      try {
        lafziSearchRepository.warmUp()
      } catch (exception: CancellationException) {
        throw exception
      } catch (exception: Exception) {
        Timber.w(exception, "Unable to prepare the ayah search database")
      }
    }
  }

  private fun setupSearchInput() {
    searchInput.setOnEditorActionListener { _, actionId, event ->
      if (actionId == EditorInfo.IME_ACTION_SEARCH ||
        (event != null && event.keyCode == KeyEvent.KEYCODE_ENTER &&
          event.action == KeyEvent.ACTION_DOWN)
      ) {
        debounceJob?.cancel()
        val quick = quickJumpState.value
        val trimmed = searchInput.text?.toString()?.trim().orEmpty()
        if (quick != null && (quick is QuickJumpTarget.AyahJump || quick is QuickJumpTarget.PageJump)) {
          openQuickJump(quick)
        } else if (trimmed.isNotEmpty()) {
          submitSearch(trimmed, hideIme = true, saveToRecent = true)
        }
        true
      } else {
        false
      }
    }

    searchInput.doAfterTextChanged { editable ->
      if (suppressTextWatcher) return@doAfterTextChanged
      searchInputLayout.error = null
      val trimmed = editable?.toString()?.trim().orEmpty()
      updateQuickJump(trimmed)
      debounceJob?.cancel()
      val minLen = if (searchMode == SearchMode.LIBRARY) 1 else MIN_QUERY_LENGTH
      if (trimmed.isEmpty()) {
        searchJob?.cancel()
        translationJob?.cancel()
        resetToInitialState()
      } else if (trimmed.length >= minLen) {
        debounceJob = lifecycleScope.launch {
          delay(LIVE_SEARCH_DEBOUNCE_MS)
          submitSearch(trimmed, hideIme = false, saveToRecent = false)
        }
      }
    }
  }

  private fun updateQuickJump(rawQuery: String) {
    val target = resolveQuickJump(rawQuery)
    quickJumpState.value = target
    if (target != null) {
      ensureQuickJumpContent()
    }
    quickJumpCompose.visibility = if (target != null) View.VISIBLE else View.GONE
  }

  private fun resolveQuickJump(rawQuery: String): QuickJumpTarget? {
    val q = rawQuery.trim()
    if (q.isEmpty()) return null
    val totalPages = quranInfo.numberOfPages.coerceAtLeast(1)

    val colonMatch = AYAH_REF_REGEX.matchEntire(q)
    if (colonMatch != null) {
      val sura = colonMatch.groupValues[1].toIntOrNull() ?: return null
      val ayah = colonMatch.groupValues[2].toIntOrNull() ?: return null
      if (sura in 1..114) {
        val maxAyah = quranInfo.getNumberOfAyahs(sura)
        if (ayah in 1..maxAyah) {
          val page = quranInfo.getPageFromSuraAyah(sura, ayah)
          val name = quranDisplayData.getSuraName(this, sura, false)
          return QuickJumpTarget.AyahJump(sura, ayah, name, page)
        }
      }
      return null
    }

    val pageMatch = PAGE_REF_REGEX.matchEntire(q)
    if (pageMatch != null) {
      val page = pageMatch.groupValues[1].toIntOrNull() ?: return null
      if (page in 1..totalPages) {
        val name = quranDisplayData.getSuraNameFromPage(this, page, false)
        val juz = quranInfo.getJuzFromPage(page)
        return QuickJumpTarget.PageJump(page, name, juz)
      }
      return null
    }

    val normQ = normalizeLatin(q)
    if (normQ.length >= 3) {
      var bestStartsWith: Int? = null
      for (sura in 1..114) {
        val name = quranDisplayData.getSuraName(this, sura, false)
        val normName = normalizeLatin(name)
        val stripped = normName.removePrefix("al").removePrefix("as").removePrefix("ar")
          .removePrefix("an").removePrefix("at").removePrefix("ad").removePrefix("az")
        if (normName == normQ || stripped == normQ) {
          val page = quranInfo.getPageFromSuraAyah(sura, 1)
          return QuickJumpTarget.SurahJump(sura, name, page, quranInfo.getNumberOfAyahs(sura))
        }
        if (bestStartsWith == null && (normName.startsWith(normQ) || stripped.startsWith(normQ))) {
          bestStartsWith = sura
        }
      }
      if (bestStartsWith != null) {
        val name = quranDisplayData.getSuraName(this, bestStartsWith, false)
        val page = quranInfo.getPageFromSuraAyah(bestStartsWith, 1)
        return QuickJumpTarget.SurahJump(
          bestStartsWith,
          name,
          page,
          quranInfo.getNumberOfAyahs(bestStartsWith)
        )
      }
    }
    return null
  }

  private fun normalizeLatin(text: String): String {
    val decomposed = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
    return decomposed.replace(Regex("[^a-z0-9]"), "")
  }

  private fun openQuickJump(target: QuickJumpTarget) {
    hideKeyboard()
    if (!canOpenReaderDirectly()) {
      startActivity(Intent(this, QuranDataActivity::class.java))
      finish()
      return
    }
    when (target) {
      is QuickJumpTarget.PageJump -> quranNavigator.jumpTo(Page(target.page))
      is QuickJumpTarget.AyahJump -> quranNavigator.jumpTo(SuraAyah(target.sura, target.ayah))
      is QuickJumpTarget.SurahJump -> quranNavigator.jumpTo(SuraAyah(target.sura, 1))
    }
  }

  private fun openLibraryNote(note: AyahNote) {
    lastQuery?.let { saveRecentQuery(it) }
    hideKeyboard()
    if (canOpenReaderDirectly()) {
      quranNavigator.jumpTo(note.start, showTranslation = false)
    } else {
      startActivity(Intent(this, QuranDataActivity::class.java))
      finish()
    }
  }

  private fun openLibraryCollection(collection: AyahCollection) {
    lastQuery?.let { saveRecentQuery(it) }
    hideKeyboard()
    startActivity(
      CollectionReadingActivity.intent(
        context = this,
        collectionId = collection.id,
        initialTab = CollectionReadingActivity.TAB_READ
      )
    )
  }

  private fun openLibraryHifz(entry: HifzEntry) {
    lastQuery?.let { saveRecentQuery(it) }
    hideKeyboard()
    if (canOpenReaderDirectly()) {
      quranNavigator.jumpToHifzPractice(
        start = entry.start,
        end = entry.end,
        startPage = entry.startPage,
        entryId = entry.id,
        entryTitle = entry.title
      )
    } else {
      startActivity(Intent(this, QuranDataActivity::class.java))
      finish()
    }
  }

  private fun setQueryTextWithoutDebounce(text: String) {
    suppressTextWatcher = true
    try {
      searchInput.setText(text)
      searchInput.setSelection(text.length)
    } finally {
      suppressTextWatcher = false
    }
  }

  private fun rerunCurrentSearch() {
    val query = lastQuery ?: searchInput.text?.toString()?.trim()
    val minLen = if (searchMode == SearchMode.LIBRARY) 1 else MIN_QUERY_LENGTH
    if (!query.isNullOrEmpty() && query.length >= minLen) {
      submitSearch(query, hideIme = false, saveToRecent = false)
    }
  }

  private fun submitSearch(
    rawQuery: String? = searchInput.text?.toString(),
    hideIme: Boolean = true,
    saveToRecent: Boolean = true
  ) {
    val query = rawQuery?.trim().orEmpty()
    val minLen = if (searchMode == SearchMode.LIBRARY) 1 else MIN_QUERY_LENGTH
    if (query.length < minLen) {
      searchInputLayout.error = getString(R.string.ayah_search_query_too_short)
      return
    }

    searchInputLayout.error = null
    lastQuery = query
    selectedSurahFilter = null
    translationsLoadedForQuery = null
    if (hideIme) {
      hideKeyboard()
    }
    if (saveToRecent) {
      saveRecentQuery(query)
      recentQueriesState.value = loadRecentQueries()
    }

    progress.visibility = View.VISIBLE
    initialStateCompose.visibility = View.GONE
    emptyState.visibility = View.GONE
    statusView.visibility = View.GONE

    searchJob?.cancel()
    translationJob?.cancel()
    val activeMode = searchMode
    searchJob = lifecycleScope.launch {
      try {
        when (activeMode) {
          SearchMode.PHONETIC -> {
            libraryResultsCompose.visibility = View.GONE
            resultsList.visibility = View.VISIBLE
            val results = lafziSearchRepository.search(query, isVocal)
            allResults = results
            renderResults(query, results, activeMode)
            if (results.isNotEmpty() && showTranslation) {
              loadTranslationsForCurrentResults(query, results)
            }
          }
          SearchMode.TRANSLATION -> {
            libraryResultsCompose.visibility = View.GONE
            resultsList.visibility = View.VISIBLE
            val results = searchTranslations(query)
            allResults = results
            translationsLoadedForQuery = query
            renderResults(query, results, activeMode)
          }
          SearchMode.LIBRARY -> {
            resultsList.visibility = View.GONE
            adapter.clear()
            val libResults = searchPersonalLibrary(query)
            renderLibraryResults(query, libResults)
          }
        }
      } catch (exception: CancellationException) {
        throw exception
      } catch (exception: Exception) {
        Timber.e(exception, "Ayah search failed")
        renderError()
      }
    }
  }

  private suspend fun searchPersonalLibrary(query: String): LibrarySearchResults =
    withContext(Dispatchers.IO) {
      val needle = query.lowercase()
      val notes = ayahNoteDao.notes().filter { note ->
        val suraName = quranDisplayData.getSuraName(this@AyahSearchActivity, note.startSura, false)
        note.title.lowercase().contains(needle) ||
          note.body.lowercase().contains(needle) ||
          suraName.lowercase().contains(needle) ||
          "${note.startSura}:${note.startAyah}".contains(needle)
      }

      val collections = collectionDao.collections().mapNotNull { col ->
        val nameOrNoteMatch = col.name.lowercase().contains(needle) ||
          col.note.lowercase().contains(needle)
        val matchedEntry = collectionDao.entries(col.id).firstOrNull { entry ->
          entry.name.lowercase().contains(needle) ||
            entry.note.lowercase().contains(needle)
        }
        when {
          nameOrNoteMatch -> col to matchedEntry?.name?.takeIf { it.isNotBlank() }
          matchedEntry != null -> col to matchedEntry.name.ifBlank { matchedEntry.note }
          else -> null
        }
      }

      val hifz = hifzEntryDao.entries().filter { entry ->
        val suraName = quranDisplayData.getSuraName(this@AyahSearchActivity, entry.start.sura, false)
        entry.title.lowercase().contains(needle) ||
          entry.note.lowercase().contains(needle) ||
          suraName.lowercase().contains(needle)
      }

      LibrarySearchResults(
        query = query,
        notes = notes,
        collections = collections,
        hifzEntries = hifz
      )
    }

  private fun renderLibraryResults(query: String, results: LibrarySearchResults) {
    progress.visibility = View.GONE
    initialStateCompose.visibility = View.GONE
    libraryResultsState.value = results
    if (results.totalCount == 0) {
      libraryResultsCompose.visibility = View.GONE
      syncHeaderUi(showMeta = false, visibleCount = 0)
      emptyState.visibility = View.VISIBLE
      emptyText.text = getString(R.string.search_library_no_results, query)
      emptyTryNonVocal.visibility = View.GONE
      return
    }
    emptyState.visibility = View.GONE
    ensureLibraryResultsContent()
    libraryResultsCompose.visibility = View.VISIBLE
    syncHeaderUi(showMeta = true, visibleCount = results.totalCount)
  }

  private suspend fun searchTranslations(query: String): List<AyahSearchResult> {
    val rawMatches = withContext(Dispatchers.IO) {
      val seen = HashSet<Long>()
      val list = ArrayList<Triple<Int, Int, String>>()
      runCatching {
        contentResolver.query(
          QuranDataProvider.SEARCH_URI,
          null,
          null,
          arrayOf(query),
          null
        )?.use { cursor ->
          while (cursor.moveToNext() && list.size < MAX_TRANSLATION_RESULTS) {
            val sura = cursor.getInt(1)
            val ayah = cursor.getInt(2)
            val snippet = cursor.getString(3).orEmpty()
            val key = (sura.toLong() shl 16) or ayah.toLong()
            if (seen.add(key)) {
              list.add(Triple(sura, ayah, snippet))
            }
          }
        }
      }
      list
    }
    if (rawMatches.isEmpty()) return emptyList()

    val ayahIds = rawMatches.map { (sura, ayah, _) -> quranInfo.getAyahId(sura, ayah) }
    val arabicById = lafziSearchRepository.ayahs(ayahIds).associateBy { it.ayahId }

    return withContext(Dispatchers.Default) {
      rawMatches.mapIndexed { index, (sura, ayah, snippet) ->
        val ayahId = ayahIds[index]
        val arabic = arabicById[ayahId]?.text.orEmpty()
        AyahSearchResult(
          ayahId = ayahId,
          sura = sura,
          ayah = ayah,
          arabicText = arabic,
          highlightRanges = emptyList(),
          relevance = 0,
          translation = snippet,
          translationSpanned = AyahSearchAdapter.parseTranslationHtml(snippet)
        )
      }
    }
  }

  private fun loadTranslationsForCurrentResults(
    query: String,
    results: List<AyahSearchResult>
  ) {
    translationJob?.cancel()
    translationJob = lifecycleScope.launch {
      try {
        val ids = results.map { it.ayahId }
        val translations = ayahSearchTranslationRepository.translationsFor(ids)
        if (translations.isEmpty() || lastQuery != query) return@launch
        val preParsed = withContext(Dispatchers.Default) {
          val map = HashMap<Int, CharSequence>(translations.size)
          for ((id, raw) in translations) {
            map[id] = AyahSearchAdapter.parseTranslationHtml(raw)
          }
          map
        }
        if (lastQuery != query) return@launch
        translationsLoadedForQuery = query
        allResults = allResults.map { item ->
          val raw = translations[item.ayahId]
          if (raw != null) {
            item.copy(translation = raw, translationSpanned = preParsed[item.ayahId])
          } else {
            item
          }
        }
        adapter.updateTranslations(translations, preParsed)
      } catch (exception: CancellationException) {
        throw exception
      } catch (exception: Exception) {
        Timber.w(exception, "Unable to attach search translations")
      }
    }
  }

  private fun renderResults(
    query: String,
    results: List<AyahSearchResult>,
    mode: SearchMode
  ) {
    progress.visibility = View.GONE
    initialStateCompose.visibility = View.GONE
    if (results.isEmpty()) {
      adapter.clear()
      resultsList.visibility = View.GONE
      syncHeaderUi(showMeta = false, visibleCount = 0)
      emptyState.visibility = View.VISIBLE
      if (mode == SearchMode.PHONETIC) {
        emptyText.text = getString(R.string.ayah_search_no_results, query)
        val showFlexibleFallback = isVocal && query.all { it.code < 0x80 }
        emptyTryNonVocal.setText(R.string.ayah_search_try_flexible_vowels)
        emptyTryNonVocal.visibility = if (showFlexibleFallback) View.VISIBLE else View.GONE
      } else {
        emptyText.text = getString(R.string.ayah_search_no_results, query)
        emptyTryNonVocal.visibility = View.GONE
        lifecycleScope.launch {
          val hasTranslations = ayahSearchTranslationRepository.hasDownloadedTranslation()
          if (searchMode == SearchMode.TRANSLATION && allResults.isEmpty()) {
            if (!hasTranslations && !QuranUtils.doesStringContainArabic(query)) {
              emptyText.setText(R.string.ayah_search_no_translations)
              emptyTryNonVocal.setText(R.string.search_translation_empty_cta)
              emptyTryNonVocal.visibility = View.VISIBLE
            }
          }
        }
      }
      return
    }

    applySurahFilterAndDisplay(scrollToTop = true)
  }

  private fun showSurahFilterDialog() {
    if (allResults.isEmpty()) return
    val countsBySurah = LinkedHashMap<Int, Int>()
    for (r in allResults) {
      countsBySurah[r.sura] = (countsBySurah[r.sura] ?: 0) + 1
    }
    val surahIds = countsBySurah.keys.toList()
    val options = buildList {
      add(
        com.quran.labs.androidquran.ui.common.MurojaSheetOption(
          title = getString(R.string.ayah_search_all_surahs),
          badge = QuranUtils.getLocalizedNumber(allResults.size),
          selected = selectedSurahFilter == null
        )
      )
      for (sura in surahIds) {
        val name = quranDisplayData.getSuraName(this@AyahSearchActivity, sura, false)
        add(
          com.quran.labs.androidquran.ui.common.MurojaSheetOption(
            title = "${QuranUtils.getLocalizedNumber(sura)}. $name",
            badge = QuranUtils.getLocalizedNumber(countsBySurah[sura] ?: 0),
            selected = selectedSurahFilter == sura
          )
        )
      }
    }
    com.quran.labs.androidquran.ui.common.MurojaOptionSheet.show(
      activity = this,
      title = getString(R.string.ayah_search_filter_surah),
      options = options
    ) { which ->
      selectedSurahFilter = if (which == 0) null else surahIds[which - 1]
      applySurahFilterAndDisplay(scrollToTop = true)
    }
  }

  private fun applySurahFilterAndDisplay(scrollToTop: Boolean) {
    val activeSurah = selectedSurahFilter
    val visibleResults = if (activeSurah == null) {
      allResults
    } else {
      allResults.filter { it.sura == activeSurah }
    }
    adapter.submitItems(visibleResults)
    resultsList.visibility = View.VISIBLE
    emptyState.visibility = View.GONE
    syncHeaderUi(showMeta = true, visibleCount = visibleResults.size)
    if (scrollToTop) {
      resultsList.scrollToPosition(0)
    }
  }

  private fun renderError() {
    progress.visibility = View.GONE
    initialStateCompose.visibility = View.GONE
    statusView.visibility = View.VISIBLE
    statusView.text = getString(R.string.ayah_search_error)
    emptyState.visibility = View.GONE
  }

  private fun resetToInitialState() {
    lastQuery = null
    selectedSurahFilter = null
    translationsLoadedForQuery = null
    allResults = emptyList()
    libraryResultsState.value = LibrarySearchResults()
    quickJumpState.value = null
    quickJumpCompose.visibility = View.GONE
    libraryResultsCompose.visibility = View.GONE
    resultsList.visibility = View.GONE
    statusView.visibility = View.GONE
    progress.visibility = View.GONE
    adapter.clear()
    emptyState.visibility = View.GONE
    initialStateCompose.visibility = View.VISIBLE
    syncHeaderUi(showMeta = false, visibleCount = 0)
    recentQueriesState.value = loadRecentQueries()
  }

  private fun copyResult(result: AyahSearchResult) {
    val suraName = quranDisplayData.getSuraName(this, result.sura, false)
    val reference = "$suraName ${result.sura}:${result.ayah}"
    val body = buildString {
      append(result.arabicText)
      val includeTranslation = searchMode == SearchMode.TRANSLATION || showTranslation
      if (includeTranslation && !result.translation.isNullOrBlank()) {
        append("\n\n")
        append(result.translationSpanned ?: AyahSearchAdapter.parseTranslationHtml(result.translation))
      }
      append("\n— ")
      append(reference)
    }
    val clipboard = getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText(reference, body))
    Toast.makeText(this, ShareR.string.ayah_copied_popup, Toast.LENGTH_SHORT).show()
  }

  private fun addResultToCollection(result: AyahSearchResult) {
    val ayah = SuraAyah(result.sura, result.ayah)
    CollectionDialogs.showAddToCollection(
      activity = this,
      dao = collectionDao,
      quranDisplayData = quranDisplayData,
      start = ayah,
      end = ayah
    ) { collection ->
      Toast.makeText(
        this,
        getString(R.string.collection_added, collection.name),
        Toast.LENGTH_SHORT
      ).show()
    }
  }

  private fun loadRecentQueries(): List<String> {
    val raw = quranSettings.ayahSearchRecentQueries
    if (raw.isNullOrBlank()) return emptyList()
    return raw.split(RECENT_SEPARATOR).map { it.trim() }.filter { it.isNotEmpty() }
  }

  private fun saveRecentQuery(query: String) {
    val updated = ArrayList<String>(MAX_RECENT_QUERIES)
    updated.add(query)
    for (existing in loadRecentQueries()) {
      if (!existing.equals(query, ignoreCase = true) && updated.size < MAX_RECENT_QUERIES) {
        updated.add(existing)
      }
    }
    quranSettings.setAyahSearchRecentQueries(updated.joinToString(RECENT_SEPARATOR))
  }

  private fun focusSearchInput() {
    searchInput.requestFocus()
    searchInput.post {
      val inputMethodManager = getSystemService(InputMethodManager::class.java)
      inputMethodManager?.showSoftInput(searchInput, InputMethodManager.SHOW_IMPLICIT)
    }
  }

  private fun hideKeyboard() {
    val inputMethodManager = getSystemService(InputMethodManager::class.java)
    inputMethodManager?.hideSoftInputFromWindow(searchInput.windowToken, 0)
    searchInput.clearFocus()
  }

  private fun openResult(result: AyahSearchResult) {
    val query = lastQuery
    if (!query.isNullOrBlank()) {
      saveRecentQuery(query)
    }
    hideKeyboard()
    val openInTranslation = searchMode == SearchMode.TRANSLATION &&
      !QuranUtils.doesStringContainArabic(query)
    if (canOpenReaderDirectly()) {
      quranNavigator.jumpTo(
        SuraAyah(result.sura, result.ayah),
        showTranslation = openInTranslation
      )
    } else {
      startActivity(Intent(this, QuranDataActivity::class.java))
      finish()
    }
  }

  private fun canOpenReaderDirectly(): Boolean {
    return quranSettings.haveMigratedLegacyBookmarksToMobileSync() &&
      readerReadinessTracker.isReady(quranSettings.pageType)
  }

  private fun dp(value: Int): Int {
    return (value * resources.displayMetrics.density).toInt()
  }

  private companion object {
    const val MIN_QUERY_LENGTH = 3
    const val LIVE_SEARCH_DEBOUNCE_MS = 280L
    const val MAX_RECENT_QUERIES = 8
    const val MAX_TRANSLATION_RESULTS = 250
    const val RECENT_SEPARATOR = "\n"
    const val STATE_QUERY = "STATE_QUERY"
    const val STATE_VOCAL = "STATE_VOCAL"
    const val STATE_MODE = "STATE_MODE"

    const val MENU_MUSHAF = 1
    const val MENU_TRANSLATION = 2
    const val MENU_VOCAL = 3
    const val MENU_SIMILARITY = 4

    val AYAH_REF_REGEX = Regex("^(\\d{1,3})\\s*[:.]\\s*(\\d{1,3})$")
    val PAGE_REF_REGEX = Regex("^(?:(?:p|page)\\.?\\s*)?(\\d{1,3})$", RegexOption.IGNORE_CASE)
  }
}
