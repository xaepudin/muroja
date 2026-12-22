package com.quran.labs.androidquran.ui.collection

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.snackbar.Snackbar
import com.quran.data.core.QuranInfo
import com.quran.data.model.SuraAyah
import com.quran.data.source.PageProvider
import com.quran.labs.androidquran.QuranApplication
import com.quran.labs.androidquran.QuranDataActivity
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.ayahsearch.AyahGroupHeader
import com.quran.labs.androidquran.ayahsearch.AyahSearchAdapter
import com.quran.labs.androidquran.ayahsearch.AyahSearchResult
import com.quran.labs.androidquran.ayahsearch.AyahSearchTranslationRepository
import com.quran.labs.androidquran.ayahsearch.LafziSearchRepository
import com.quran.labs.androidquran.ayahsearch.TranslationFootnoteParser
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.labs.androidquran.data.HafizCoverStyle
import com.quran.labs.androidquran.data.QuranDisplayData
import com.quran.labs.androidquran.presenter.data.ReaderReadinessTracker
import com.quran.labs.androidquran.ui.helpers.QuranNavigator
import com.quran.labs.androidquran.util.QuranFileUtils
import com.quran.labs.androidquran.util.QuranScreenInfo
import com.quran.labs.androidquran.util.QuranSettings
import com.quran.mobile.collection.AyahCollectionDao
import com.quran.mobile.collection.HifzEntryDao
import com.quran.mobile.collection.model.AyahCollection
import com.quran.mobile.collection.model.AyahCollectionEntry
import com.quran.mobile.feature.share.R as ShareR
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

/**
 * Option 1 · Unified Collection Workspace (`Read | Entries` switcher):
 * - Single calm destination for both reading a collection and managing its entries.
 * - Visible horizontal action strip with zero hidden overflow menus.
 * - Inline Daily Wird progress counters (`0 / 3 read` -> `✓ 3 / 3`) and Hifz self-test mode.
 * - Embedded Entries list with 2-line Arabic ayah previews, drag reorder, and swipe-to-delete.
 */
class CollectionReadingActivity : AppCompatActivity() {

  @Inject lateinit var collectionDao: AyahCollectionDao
  @Inject lateinit var hifzEntryDao: HifzEntryDao
  @Inject lateinit var lafziSearchRepository: LafziSearchRepository
  @Inject lateinit var translationRepository: AyahSearchTranslationRepository
  @Inject lateinit var pageProvider: PageProvider
  @Inject lateinit var quranFileUtils: QuranFileUtils
  @Inject lateinit var quranScreenInfo: QuranScreenInfo
  @Inject lateinit var quranInfo: QuranInfo
  @Inject lateinit var quranDisplayData: QuranDisplayData
  @Inject lateinit var quranNavigatorFactory: QuranNavigator.Factory
  @Inject lateinit var quranSettings: QuranSettings
  @Inject lateinit var readerReadinessTracker: ReaderReadinessTracker

  private val quranNavigator by lazy { quranNavigatorFactory.create(this) }
  private lateinit var mushafSnippetLoader: MushafAyahSnippetLoader

  private lateinit var rootView: View
  private lateinit var toolbar: Toolbar
  private lateinit var sheetHost: ViewGroup
  private lateinit var unifiedControlsView: ComposeView
  private lateinit var readingList: RecyclerView
  private lateinit var entriesListEmbedded: RecyclerView
  private lateinit var layoutManager: LinearLayoutManager
  private lateinit var adapter: AyahSearchAdapter
  private lateinit var entriesAdapter: CollectionEntriesAdapter
  private lateinit var itemTouchHelper: ItemTouchHelper
  private lateinit var progress: ProgressBar
  private lateinit var emptyView: View
  private lateinit var collectionNoteView: TextView
  private lateinit var audioBar: View

  private lateinit var wirdBar: View
  private lateinit var wirdProgressText: TextView
  private lateinit var wirdProgressBar: LinearProgressIndicator
  private lateinit var wirdResetButton: View

  private lateinit var hifzBar: View
  private lateinit var hifzProgressText: TextView
  private lateinit var chipHifzFirstWord: TextView
  private lateinit var chipHifzRevealAll: TextView
  private lateinit var chipHifzHideAll: TextView

  private var bottomInsetPx = 0
  private var collectionId: Long = -1
  private var currentCollection: AyahCollection? = null
  private var currentSort: CollectionEntrySort = CollectionEntrySort.MANUAL
  private var showTranslation = true
  private var readingMode: CollectionReadingMode = CollectionReadingMode.CONTINUOUS
  private var arabicStyle: CollectionArabicStyle = CollectionArabicStyle.MUSHAF
  private var hifzMode = false
  private var hifzFirstWord = false
  private var textSizeSp = 24
  private var translationsLoaded = false
  private var loadedIds: List<Int> = emptyList()
  private var loadedResults: List<AyahSearchResult> = emptyList()
  private var orderedGroups: List<AyahGroupHeader> = emptyList()
  private var orderedEntries: List<AyahCollectionEntry> = emptyList()
  private var rawEntries: List<AyahCollectionEntry> = emptyList()
  private var entryByFirstAyahId: Map<Int, AyahCollectionEntry> = emptyMap()
  private var resultsByGroupIndex: Map<Int, List<AyahSearchResult>> = emptyMap()
  private var wirdCountsByEntryId: Map<Long, Int> = emptyMap()

  private var isReorderMode = false
  private var isDragging = false
  private var didMoveDuringDrag = false
  private var loadJob: Job? = null
  private lateinit var reorderBackCallback: OnBackPressedCallback

  // Compose reactive UI state for the unified switcher + visible action strip
  private val activeTabState = mutableStateOf(TAB_READ)
  private val entryCountState = mutableIntStateOf(0)
  private val groupCountState = mutableIntStateOf(0)
  private val hifzModeState = mutableStateOf(false)
  private val reorderModeState = mutableStateOf(false)

  override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)

    (application as QuranApplication).applicationComponent.inject(this)
    setContentView(R.layout.activity_collection_reading)
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

    collectionId = intent.getLongExtra(EXTRA_COLLECTION_ID, -1L)
    if (collectionId <= 0L) {
      finish()
      return
    }
    val initialTab = intent.getStringExtra(EXTRA_INITIAL_TAB)
    activeTabState.value = if (initialTab == TAB_ENTRIES) TAB_ENTRIES else TAB_READ

    currentSort = CollectionEntrySort.fromKey(quranSettings.getCollectionSortOrder(collectionId))
    showTranslation = quranSettings.isCollectionReadingShowTranslation()
    readingMode = CollectionReadingMode.fromKey(quranSettings.collectionReadingMode)
    arabicStyle = CollectionArabicStyle.fromKey(quranSettings.collectionReadingStyle)
    textSizeSp = quranSettings.collectionReadingTextSize.coerceIn(MIN_TEXT_SIZE_SP, MAX_TEXT_SIZE_SP)

    mushafSnippetLoader = MushafAyahSnippetLoader(
      pageProvider = pageProvider,
      quranFileUtils = quranFileUtils,
      quranScreenInfo = quranScreenInfo
    )

    rootView = findViewById(R.id.root)
    toolbar = findViewById(R.id.toolbar)
    setSupportActionBar(toolbar)
    supportActionBar?.setDisplayHomeAsUpEnabled(true)

    sheetHost = findViewById(R.id.reading_sheet_host)
    unifiedControlsView = findViewById(R.id.reading_unified_controls)
    readingList = findViewById(R.id.reading_list)
    entriesListEmbedded = findViewById(R.id.entries_list_embedded)
    progress = findViewById(R.id.reading_progress)
    emptyView = findViewById(R.id.reading_empty)
    collectionNoteView = findViewById(R.id.reading_collection_note)
    audioBar = findViewById(R.id.collection_audio_bar)
    audioBar.visibility = View.GONE

    wirdBar = findViewById(R.id.reading_wird_bar)
    wirdBar.visibility = View.GONE
    wirdProgressText = findViewById(R.id.reading_wird_progress_text)
    wirdProgressBar = findViewById(R.id.reading_wird_progress_bar)
    wirdResetButton = findViewById(R.id.reading_wird_reset)

    hifzBar = findViewById(R.id.reading_hifz_bar)
    hifzProgressText = findViewById(R.id.hifz_progress_text)
    chipHifzFirstWord = findViewById(R.id.chip_hifz_first_word)
    chipHifzRevealAll = findViewById(R.id.chip_hifz_reveal_all)
    chipHifzHideAll = findViewById(R.id.chip_hifz_hide_all)

    findViewById<View>(R.id.reading_empty_add_button).setOnClickListener {
      showAddRangeDialog()
    }

    reorderBackCallback = object : OnBackPressedCallback(false) {
      override fun handleOnBackPressed() {
        setReorderMode(false)
      }
    }
    onBackPressedDispatcher.addCallback(this, reorderBackCallback)

    adapter = AyahSearchAdapter(
      context = this,
      quranInfo = quranInfo,
      quranDisplayData = quranDisplayData,
      showPageNumber = false,
      mushafSnippetLoader = mushafSnippetLoader,
      coroutineScope = lifecycleScope,
      onResultClick = ::openResultOrEntry,
      onCopyClick = null,
      onGroupOpenClick = null,
      onGroupPlayClick = null,
      onGroupShareClick = null,
      onGroupWirdTap = null,
      onFootnoteTap = ::showFootnotesSheet,
      onHifzProgressChanged = ::updateHifzProgress
    )
    adapter.showTranslation = showTranslation
    adapter.readingMode = readingMode
    adapter.arabicStyle = arabicStyle
    adapter.arabicTextSizeSp = textSizeSp.toFloat()
    adapter.hifzCoverStyle = HafizCoverStyle.fromKey(quranSettings.hafizCoverStyle)
    adapter.hifzShowAyahNumbers = quranSettings.isHafizShowAyahNumbers

    layoutManager = LinearLayoutManager(this)
    readingList.layoutManager = layoutManager
    readingList.adapter = adapter

    entriesAdapter = CollectionEntriesAdapter(
      quranInfo = quranInfo,
      quranDisplayData = quranDisplayData,
      onClick = ::onEmbeddedEntryClicked,
      onOpenInReader = ::openEntryInMushaf,
      onAddToHifz = { entry ->
        CollectionToHifz.addEntry(this, quranInfo, hifzEntryDao, entry)
      },
      onRename = { entry ->
        CollectionDialogs.showRenameEntry(this, collectionDao, entry)
      },
      onEditRange = { entry ->
        CollectionDialogs.showRangeEntryDialog(
          activity = this,
          dao = collectionDao,
          quranInfo = quranInfo,
          quranDisplayData = quranDisplayData,
          collectionId = collectionId,
          existingEntry = entry,
          lafziSearchRepository = lafziSearchRepository,
          showWirdCount = false
        )
      },
      onDelete = { entry ->
        CollectionDialogs.showDeleteEntry(this, collectionDao, entry)
      },
      onStartDrag = { holder ->
        itemTouchHelper.startDrag(holder)
      }
    )
    entriesListEmbedded.layoutManager = LinearLayoutManager(this)
    entriesListEmbedded.adapter = entriesAdapter
    setupEntriesReorderAndSwipe()

    setupUnifiedControls()
    setupHifzBar()

    ViewCompat.setOnApplyWindowInsetsListener(rootView) { _, windowInsets ->
      val insets = windowInsets.getInsets(
        WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
      )
      bottomInsetPx = insets.bottom
      rootView.updateLayoutParams<ViewGroup.MarginLayoutParams> {
        topMargin = insets.top
        leftMargin = insets.left
        rightMargin = insets.right
      }
      applyBottomInsets()
      windowInsets
    }

    observeCollectionAndEntries()
    applyActiveTabVisibility()
  }

  override fun onStart() {
    super.onStart()
    adapter.hifzCoverStyle = HafizCoverStyle.fromKey(quranSettings.hafizCoverStyle)
    adapter.hifzShowAyahNumbers = quranSettings.isHafizShowAyahNumbers
  }

  override fun onDestroy() {
    loadJob?.cancel()
    if (::mushafSnippetLoader.isInitialized) {
      mushafSnippetLoader.clear()
    }
    super.onDestroy()
  }

  override fun onCreateOptionsMenu(menu: Menu): Boolean {
    menuInflater.inflate(R.menu.collection_reading_menu, menu)
    return true
  }

  override fun onOptionsItemSelected(item: MenuItem): Boolean {
    if (item.itemId == android.R.id.home) {
      if (isReorderMode) {
        setReorderMode(false)
      } else {
        finish()
      }
      return true
    }
    return super.onOptionsItemSelected(item)
  }

  private fun setupUnifiedControls() {
    unifiedControlsView.setViewCompositionStrategy(
      ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
    )
    unifiedControlsView.setContent {
      QuranTheme(useDarkTheme = isSystemInDarkTheme()) {
        UnifiedControlsBar()
      }
    }
  }

  @Composable
  private fun UnifiedControlsBar() {
    val activeTab by activeTabState
    val entryCount by entryCountState
    val groupCount by groupCountState
    val isHifz by hifzModeState
    val isReordering by reorderModeState
    val useDark = isSystemInDarkTheme()
    val emerald = if (useDark) Color(0xFF38C28F) else Color(0xFF187A59)

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(colorResource(R.color.toolbar))
        .padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 10.dp),
      verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
      // Segmented Switcher: Read | Entries (N)
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (useDark) 0.45f else 0.7f),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(3.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          SegmentTabButton(
            label = stringResource(R.string.collection_tab_read),
            selected = activeTab == TAB_READ,
            accent = emerald,
            onClick = { switchTab(TAB_READ) },
            modifier = Modifier.weight(1f)
          )
          val entriesLabel = if (entryCount > 0) {
            "${stringResource(R.string.collection_tab_entries)} ($entryCount)"
          } else {
            stringResource(R.string.collection_tab_entries)
          }
          SegmentTabButton(
            label = entriesLabel,
            selected = activeTab == TAB_ENTRIES,
            accent = emerald,
            onClick = { switchTab(TAB_ENTRIES) },
            modifier = Modifier.weight(1f)
          )
        }
      }

      // Visible Horizontal Action Strip (zero hidden overflow!)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (activeTab == TAB_READ) {
          ActionChipPill(
            label = stringResource(R.string.collection_reading_display_settings),
            active = false,
            filled = false,
            accent = emerald,
            onClick = ::showAppearanceSheet
          )
          if (entryCount > 0) {
            ActionChipPill(
              label = stringResource(R.string.collection_action_hifz),
              active = isHifz,
              filled = false,
              accent = emerald,
              onClick = ::toggleHifzMode
            )
          }
          if (groupCount >= 2) {
            ActionChipPill(
              label = stringResource(R.string.collection_action_jump),
              active = false,
              filled = false,
              accent = emerald,
              onClick = ::showJumpToEntrySheet
            )
          }
          ActionChipPill(
            label = stringResource(R.string.collection_action_settings),
            active = false,
            filled = false,
            accent = emerald,
            onClick = {
              currentCollection?.let {
                CollectionDialogs.showRenameCollection(
                  this@CollectionReadingActivity,
                  collectionDao,
                  it
                )
              }
            }
          )
        } else {
          ActionChipPill(
            label = "+ ${stringResource(R.string.collection_action_add_ayah)}",
            active = false,
            filled = true,
            accent = emerald,
            onClick = ::showAddRangeDialog
          )
          if (entryCount >= 2) {
            ActionChipPill(
              label = stringResource(
                if (isReordering) R.string.collection_action_done_reorder
                else R.string.collection_action_reorder
              ),
              active = isReordering,
              filled = false,
              accent = emerald,
              onClick = ::toggleReorderMode
            )
          }
          if (entryCount > 0) {
            ActionChipPill(
              label = stringResource(R.string.collection_action_to_hifz),
              active = false,
              filled = false,
              accent = emerald,
              onClick = {
                currentCollection?.let {
                  CollectionToHifz.addCollection(
                    this@CollectionReadingActivity,
                    quranInfo,
                    collectionDao,
                    hifzEntryDao,
                    it
                  )
                }
              }
            )
          }
          ActionChipPill(
            label = stringResource(R.string.collection_action_settings),
            active = false,
            filled = false,
            accent = emerald,
            onClick = {
              currentCollection?.let {
                CollectionDialogs.showRenameCollection(
                  this@CollectionReadingActivity,
                  collectionDao,
                  it
                )
              }
            }
          )
        }
      }
    }
  }

  @Composable
  private fun SegmentTabButton(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
  ) {
    Surface(
      shape = RoundedCornerShape(9.dp),
      color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
      shadowElevation = if (selected) 1.dp else 0.dp,
      modifier = modifier
        .clip(RoundedCornerShape(9.dp))
        .clickable(role = Role.Tab, onClick = onClick)
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.padding(vertical = 7.dp, horizontal = 8.dp)
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelLarge,
          fontSize = 13.sp,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1
        )
      }
    }
  }

  @Composable
  private fun ActionChipPill(
    label: String,
    active: Boolean,
    filled: Boolean,
    accent: Color,
    onClick: () -> Unit
  ) {
    val bgColor = when {
      filled -> accent
      active -> accent.copy(alpha = 0.16f)
      else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = when {
      filled -> accent
      active -> accent.copy(alpha = 0.6f)
      else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    }
    val textColor = when {
      filled -> Color.White
      active -> accent
      else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
      shape = RoundedCornerShape(999.dp),
      color = bgColor,
      border = BorderStroke(1.dp, borderColor),
      modifier = Modifier
        .clip(RoundedCornerShape(999.dp))
        .clickable(role = Role.Button, onClick = onClick)
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontSize = 12.sp,
        fontWeight = if (filled || active) FontWeight.Bold else FontWeight.SemiBold,
        color = textColor,
        maxLines = 1,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
      )
    }
  }

  private fun switchTab(tab: String) {
    if (activeTabState.value == tab) return
    if (tab == TAB_READ && isReorderMode) {
      setReorderMode(false)
    }
    activeTabState.value = tab
    applyActiveTabVisibility()
  }

  private fun applyActiveTabVisibility() {
    val isReadTab = activeTabState.value == TAB_READ
    val isEmpty = rawEntries.isEmpty() && loadedResults.isEmpty()

    if (progress.visibility == View.VISIBLE) {
      readingList.visibility = View.GONE
      entriesListEmbedded.visibility = View.GONE
      emptyView.visibility = View.GONE
    } else if (isEmpty) {
      readingList.visibility = View.GONE
      entriesListEmbedded.visibility = View.GONE
      emptyView.visibility = View.VISIBLE
    } else {
      emptyView.visibility = View.GONE
      readingList.visibility = if (isReadTab) View.VISIBLE else View.GONE
      entriesListEmbedded.visibility = if (isReadTab) View.GONE else View.VISIBLE
    }

    wirdBar.visibility = View.GONE
    hifzBar.visibility = if (isReadTab && hifzMode && loadedIds.isNotEmpty()) View.VISIBLE else View.GONE
  }

  private fun observeCollectionAndEntries() {
    lifecycleScope.launch {
      repeatOnLifecycle(Lifecycle.State.STARTED) {
        launch {
          collectionDao.collectionFlow(collectionId).collect { current ->
            if (current == null) {
              finish()
              return@collect
            }
            currentCollection = current
            showCollectionTitle(current, rawEntries.size, loadedResults.size)
            if (current.note.isNotBlank()) {
              collectionNoteView.visibility = View.VISIBLE
              collectionNoteView.text = current.note
            } else {
              collectionNoteView.visibility = View.GONE
              collectionNoteView.text = null
            }
          }
        }
        launch {
          collectionDao.entriesFlow(collectionId).collect { entries ->
            rawEntries = entries
            entryCountState.intValue = entries.size
            if (isReorderMode && entries.size < 2) {
              setReorderMode(false)
            }
            if (!isDragging) {
              val sorted = sortCollectionEntries(entries, currentSort)
              entriesAdapter.submitList(sorted)
              loadCollection(sorted)
            }
          }
        }
      }
    }
  }

  private fun showAddRangeDialog() {
    CollectionDialogs.showRangeEntryDialog(
      activity = this,
      dao = collectionDao,
      quranInfo = quranInfo,
      quranDisplayData = quranDisplayData,
      collectionId = collectionId,
      lafziSearchRepository = lafziSearchRepository,
      showWirdCount = false
    )
  }

  private fun toggleReorderMode() {
    if (isReorderMode) {
      setReorderMode(false)
    } else {
      enterReorderMode()
    }
  }

  private fun enterReorderMode() {
    if (rawEntries.size < 2) return
    if (currentSort != CollectionEntrySort.MANUAL) {
      val currentVisibleIds = entriesAdapter.currentIds()
      currentSort = CollectionEntrySort.MANUAL
      quranSettings.setCollectionSortOrder(collectionId, CollectionEntrySort.MANUAL.name)
      lifecycleScope.launch {
        collectionDao.reorderEntries(currentVisibleIds)
      }
    }
    setReorderMode(true)
  }

  private fun setReorderMode(enabled: Boolean) {
    if (isReorderMode == enabled) return
    isReorderMode = enabled
    reorderModeState.value = enabled
    reorderBackCallback.isEnabled = enabled
    entriesAdapter.reorderMode = enabled
  }

  private fun onEmbeddedEntryClicked(entry: AyahCollectionEntry) {
    val groupIdx = orderedEntries.indexOfFirst { it.id == entry.id }
    if (groupIdx >= 0) {
      switchTab(TAB_READ)
      readingList.post {
        val pos = adapter.positionForGroup(groupIdx)
        layoutManager.scrollToPositionWithOffset(pos, 0)
      }
    } else {
      openEntryInMushaf(entry)
    }
  }

  private fun openEntryInMushaf(entry: AyahCollectionEntry) {
    if (canOpenReaderDirectly()) {
      quranNavigator.jumpTo(entry.start, entry.end, showTranslation = false, startImmersive = true)
    } else {
      startActivity(Intent(this, QuranDataActivity::class.java))
      finish()
    }
  }

  private fun setupEntriesReorderAndSwipe() {
    val deleteBackground = ColorDrawable(
      ContextCompat.getColor(this, R.color.swipe_delete_background)
    )
    val deleteIcon = ContextCompat.getDrawable(this, R.drawable.ic_delete_24)?.mutate()?.apply {
      setTint(ContextCompat.getColor(this@CollectionReadingActivity, android.R.color.white))
    }

    val callback = object : ItemTouchHelper.SimpleCallback(
      ItemTouchHelper.UP or ItemTouchHelper.DOWN,
      ItemTouchHelper.START or ItemTouchHelper.END
    ) {
      override fun isLongPressDragEnabled(): Boolean = isReorderMode

      override fun getDragDirs(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder
      ): Int = if (isReorderMode) ItemTouchHelper.UP or ItemTouchHelper.DOWN else 0

      override fun getSwipeDirs(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder
      ): Int = if (isReorderMode) 0 else ItemTouchHelper.START or ItemTouchHelper.END

      override fun onSelectedChanged(viewHolder: RecyclerView.ViewHolder?, actionState: Int) {
        super.onSelectedChanged(viewHolder, actionState)
        if (actionState == ItemTouchHelper.ACTION_STATE_DRAG && viewHolder != null) {
          isDragging = true
          didMoveDuringDrag = false
          viewHolder.itemView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
          viewHolder.itemView.animate()
            .scaleX(1.02f)
            .scaleY(1.02f)
            .translationZ(dp(8).toFloat())
            .setDuration(140)
            .start()
        }
      }

      override fun onMove(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        target: RecyclerView.ViewHolder
      ): Boolean {
        val from = viewHolder.bindingAdapterPosition
        val to = target.bindingAdapterPosition
        if (from == RecyclerView.NO_POSITION || to == RecyclerView.NO_POSITION) {
          return false
        }
        entriesAdapter.moveItem(from, to)
        didMoveDuringDrag = true
        return true
      }

      override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
        val position = viewHolder.bindingAdapterPosition
        val entry = entriesAdapter.getEntryAt(position) ?: return
        deleteEntryWithUndo(entry)
      }

      override fun onChildDraw(
        c: Canvas,
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        dX: Float,
        dY: Float,
        actionState: Int,
        isCurrentlyActive: Boolean
      ) {
        if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE && dX != 0f) {
          val itemView = viewHolder.itemView
          val margin = dp(12)
          if (dX > 0) {
            deleteBackground.setBounds(
              itemView.left + margin,
              itemView.top + dp(4),
              (itemView.left + dX.toInt()).coerceAtMost(itemView.right - margin),
              itemView.bottom - dp(4)
            )
          } else {
            deleteBackground.setBounds(
              (itemView.right + dX.toInt()).coerceAtLeast(itemView.left + margin),
              itemView.top + dp(4),
              itemView.right - margin,
              itemView.bottom - dp(4)
            )
          }
          deleteBackground.draw(c)

          deleteIcon?.let { icon ->
            val iconSize = icon.intrinsicHeight
            val iconTop = itemView.top + (itemView.height - iconSize) / 2
            val iconMargin = dp(24)
            val iconLeft: Int
            val iconRight: Int
            if (dX > 0) {
              iconLeft = itemView.left + iconMargin
              iconRight = iconLeft + iconSize
            } else {
              iconRight = itemView.right - iconMargin
              iconLeft = iconRight - iconSize
            }
            icon.setBounds(iconLeft, iconTop, iconRight, iconTop + iconSize)
            icon.draw(c)
          }
        }
        super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
      }

      override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
        super.clearView(recyclerView, viewHolder)
        viewHolder.itemView.animate()
          .scaleX(1f)
          .scaleY(1f)
          .translationZ(0f)
          .setDuration(140)
          .start()
        val shouldPersist = didMoveDuringDrag
        isDragging = false
        didMoveDuringDrag = false
        if (shouldPersist) {
          entriesAdapter.refreshPositionNumbers()
          val newOrder = entriesAdapter.currentIds()
          lifecycleScope.launch {
            collectionDao.reorderEntries(newOrder)
          }
        }
      }
    }
    itemTouchHelper = ItemTouchHelper(callback)
    itemTouchHelper.attachToRecyclerView(entriesListEmbedded)
  }

  private fun deleteEntryWithUndo(entry: AyahCollectionEntry) {
    lifecycleScope.launch {
      collectionDao.deleteEntry(entry.id)
      Snackbar.make(
        rootView,
        getString(R.string.collection_entry_removed, entry.name),
        Snackbar.LENGTH_LONG
      )
        .setAction(R.string.undo) {
          lifecycleScope.launch {
            collectionDao.restoreEntry(
              collectionId = entry.collectionId,
              name = entry.name,
              start = entry.start,
              end = entry.end,
              position = entry.position,
              note = entry.note
            )
          }
        }
        .show()
    }
  }

  private fun showAppearanceSheet() {
    CollectionAppearanceSheetWrapper.show(
      context = this,
      hostContainer = sheetHost,
      initialMode = readingMode,
      initialStyle = arabicStyle,
      initialShowTranslation = showTranslation,
      initialTextSizeSp = textSizeSp,
      initialSort = currentSort,
      showSortSection = orderedEntries.size >= 2,
      initialIsWird = currentCollection?.isWird == true,
      onSelectMode = { setReadingMode(it) },
      onSelectStyle = { setArabicStyle(it) },
      onToggleTranslation = { desired ->
        if (desired != showTranslation) toggleTranslation()
      },
      onTextSizeChange = { setTextSize(it) },
      onSelectSort = { selectSort(it) },
      onToggleWird = { enabled ->
        lifecycleScope.launch {
          collectionDao.setWirdMode(collectionId, enabled)
          currentCollection = currentCollection?.copy(isWird = enabled)
          renderWirdState()
        }
      },
      onResetWirdToday = {
        lifecycleScope.launch {
          collectionDao.resetWirdForCollection(collectionId)
        }
      }
    )
  }

  private fun setupWirdBar() {
    wirdResetButton.setOnClickListener {
      lifecycleScope.launch {
        collectionDao.resetWirdForCollection(collectionId)
      }
    }
  }

  private fun observeWirdProgress() {
    lifecycleScope.launch {
      repeatOnLifecycle(Lifecycle.State.STARTED) {
        collectionDao.wirdProgressFlow(collectionId).collect { map ->
          wirdCountsByEntryId = map
          renderWirdState()
        }
      }
    }
  }

  private fun renderWirdState() {
    val isWird = currentCollection?.isWird == true && orderedEntries.isNotEmpty()
    if (!isWird) {
      wirdBar.visibility = View.GONE
      adapter.wirdStateByGroup = emptyMap()
      return
    }
    wirdBar.visibility = if (activeTabState.value == TAB_READ) View.VISIBLE else View.GONE
    val groupState = HashMap<Int, Pair<Int, Int>>(orderedEntries.size)
    var completedEntries = 0
    orderedEntries.forEachIndexed { idx, entry ->
      val done = (wirdCountsByEntryId[entry.id] ?: 0).coerceAtLeast(0)
      val target = entry.targetCount.coerceAtLeast(1)
      groupState[idx] = done to target
      if (done >= target) completedEntries++
    }
    adapter.wirdStateByGroup = groupState
    wirdProgressText.text = getString(
      R.string.collection_wird_progress,
      completedEntries,
      orderedEntries.size
    )
    val percent = ((completedEntries * 100f) / orderedEntries.size.coerceAtLeast(1)).toInt()
    wirdProgressBar.setProgressCompat(percent, true)
  }

  private fun onWirdGroupTapped(groupIndex: Int) {
    val entry = orderedEntries.getOrNull(groupIndex) ?: return
    val current = wirdCountsByEntryId[entry.id] ?: 0
    val target = entry.targetCount.coerceAtLeast(1)
    val next = if (current >= target) 0 else current + 1
    lifecycleScope.launch {
      collectionDao.setWirdCount(entry.id, next)
    }
  }

  private fun showFootnotesSheet(footnotes: List<String>) {
    CollectionFootnoteSheetWrapper.show(
      context = this,
      hostContainer = sheetHost,
      footnotes = footnotes
    )
  }

  private fun shareGroupAsCard(groupIndex: Int) {
    val group = orderedGroups.getOrNull(groupIndex) ?: return
    val results = resultsByGroupIndex[groupIndex].orEmpty()
    if (results.isEmpty()) return
    val arabic = results.joinToString(" ۝ ") { it.arabicText.trim().replace('\n', ' ') }
    val translation = if (showTranslation) {
      results.mapNotNull { it.translation?.takeIf { t -> t.isNotBlank() } }
        .joinToString(" ") {
          TranslationFootnoteParser.stripFootnotes(AyahSearchAdapter.parseTranslationHtml(it))
        }
        .takeIf { it.isNotBlank() }
    } else {
      null
    }
    val reference = if (group.name == group.range) group.name else "${group.name} · ${group.range}"
    CollectionComposeSheets.showVerseShareCardSheet(
      activity = this,
      arabicText = arabic,
      translationText = translation,
      reference = reference,
      collectionTitle = currentCollection?.name
    )
  }

  private fun setArabicStyle(style: CollectionArabicStyle) {
    if (arabicStyle == style) return
    arabicStyle = style
    quranSettings.setCollectionReadingStyle(style.key)
    adapter.arabicStyle = style
  }

  private fun setupHifzBar() {
    chipHifzFirstWord.setOnClickListener {
      hifzFirstWord = !hifzFirstWord
      adapter.hifzShowFirstWord = hifzFirstWord
      updateHifzFirstWordStyle()
    }
    chipHifzRevealAll.setOnClickListener { adapter.revealAllHifz() }
    chipHifzHideAll.setOnClickListener { adapter.hideAllHifz() }
    updateHifzFirstWordStyle()
  }

  private fun updateHifzFirstWordStyle() {
    chipHifzFirstWord.setTextColor(
      ContextCompat.getColor(
        this,
        if (hifzFirstWord) R.color.accent_navy_gold else R.color.sura_details_color
      )
    )
  }

  private fun applyBottomInsets() {
    val bottomPad = bottomInsetPx + dp(28)
    readingList.setPadding(
      readingList.paddingLeft,
      readingList.paddingTop,
      readingList.paddingRight,
      bottomPad
    )
    entriesListEmbedded.setPadding(
      entriesListEmbedded.paddingLeft,
      entriesListEmbedded.paddingTop,
      entriesListEmbedded.paddingRight,
      bottomPad
    )
  }

  private fun toggleHifzMode() {
    hifzMode = !hifzMode
    hifzModeState.value = hifzMode
    adapter.hifzModeEnabled = hifzMode
    adapter.hifzShowFirstWord = hifzFirstWord
    applyActiveTabVisibility()
  }

  private fun updateHifzProgress(revealed: Int, total: Int) {
    hifzProgressText.text = getString(R.string.collection_reading_hifz_progress, revealed, total)
  }

  private fun setReadingMode(mode: CollectionReadingMode) {
    if (readingMode == mode) return
    readingMode = mode
    quranSettings.setCollectionReadingMode(mode.key)
    adapter.readingMode = mode
  }

  private fun toggleTranslation() {
    lifecycleScope.launch {
      val hasTranslation = translationRepository.hasDownloadedTranslation()
      if (!hasTranslation) {
        if (showTranslation) {
          showTranslation = false
          quranSettings.setCollectionReadingShowTranslation(false)
          adapter.showTranslation = false
        }
        Toast.makeText(
          this@CollectionReadingActivity,
          R.string.no_translation_installed,
          Toast.LENGTH_SHORT
        ).show()
        return@launch
      }

      showTranslation = !showTranslation
      quranSettings.setCollectionReadingShowTranslation(showTranslation)
      adapter.showTranslation = showTranslation
      if (showTranslation && !translationsLoaded && loadedIds.isNotEmpty()) {
        lazyLoadTranslations()
      }
    }
  }

  private fun setTextSize(nextSp: Int) {
    val clamped = nextSp.coerceIn(MIN_TEXT_SIZE_SP, MAX_TEXT_SIZE_SP)
    if (clamped == textSizeSp) return
    textSizeSp = clamped
    quranSettings.setCollectionReadingTextSize(textSizeSp)
    adapter.arabicTextSizeSp = textSizeSp.toFloat()
  }

  private fun selectSort(sort: CollectionEntrySort) {
    if (sort == currentSort) return
    currentSort = sort
    quranSettings.setCollectionSortOrder(collectionId, sort.name)
    val sorted = sortCollectionEntries(rawEntries, currentSort)
    entriesAdapter.submitList(sorted)
    loadCollection(sorted)
  }

  private fun resolveCurrentEntryIndex(): Int {
    val firstVisible = layoutManager.findFirstVisibleItemPosition()
    if (firstVisible == RecyclerView.NO_POSITION) return -1
    var active = 0
    for (i in orderedGroups.indices) {
      val groupPos = adapter.positionForGroup(i)
      if (groupPos <= firstVisible) {
        active = i
      } else {
        break
      }
    }
    return active
  }

  private fun showJumpToEntrySheet() {
    if (orderedGroups.size < 2) return
    val items = orderedGroups.mapIndexed { index, group ->
      val entry = orderedEntries.getOrNull(index)
      val ayahCount = if (entry != null) {
        CollectionDialogs.countAyahsInRange(
          quranInfo,
          entry.startSura,
          entry.startAyah,
          entry.endSura,
          entry.endAyah
        )
      } else {
        1
      }
      JumpEntryItem(
        index = index,
        name = group.name,
        range = group.range,
        ayahCount = ayahCount,
        note = group.note
      )
    }
    CollectionJumpToEntrySheetWrapper.show(
      context = this,
      hostContainer = sheetHost,
      entries = items,
      currentEntryIndex = resolveCurrentEntryIndex(),
      onSelectEntry = { which ->
        val position = adapter.positionForGroup(which)
        layoutManager.scrollToPositionWithOffset(position, 0)
      }
    )
  }

  private fun loadCollection(sortedEntries: List<AyahCollectionEntry>) {
    loadJob?.cancel()
    loadJob = lifecycleScope.launch {
      val initialShowTranslation = showTranslation
      val loaded = try {
        withContext(Dispatchers.IO) {
          val collection = currentCollection ?: collectionDao.collection(collectionId)
            ?: return@withContext null
          val ayahEntries = collectAyahIds(sortedEntries)
          val ids = ayahEntries.keys.toList()
          if (ids.isEmpty()) {
            return@withContext CollectionReadingData(
              collection = collection,
              ids = emptyList(),
              results = emptyList(),
              groupHeaders = emptyMap(),
              orderedGroups = emptyList(),
              orderedEntries = emptyList(),
              entryByFirstAyahId = emptyMap(),
              resultsByGroupIndex = emptyMap(),
              arabicPreviewsByEntryId = emptyMap(),
              translationsLoaded = initialShowTranslation
            )
          }

          val (texts, translations) = coroutineScope {
            val textsDeferred = async { lafziSearchRepository.ayahs(ids) }
            val translationsDeferred = async {
              if (initialShowTranslation) translationRepository.translationsFor(ids) else emptyMap()
            }
            textsDeferred.await() to translationsDeferred.await()
          }

          val preParsedTranslations = withContext(Dispatchers.Default) {
            if (translations.isEmpty()) {
              emptyMap()
            } else {
              val map = HashMap<Int, CharSequence>(translations.size)
              for ((id, raw) in translations) {
                map[id] = AyahSearchAdapter.parseTranslationHtml(raw)
              }
              map
            }
          }

          val results = ArrayList<AyahSearchResult>(texts.size)
          val groupHeaders = HashMap<Int, AyahGroupHeader>()
          val orderedGroups = ArrayList<AyahGroupHeader>()
          val orderedEntries = ArrayList<AyahCollectionEntry>()
          val entryByFirstAyahId = HashMap<Int, AyahCollectionEntry>()
          val groupedResults = HashMap<Int, MutableList<AyahSearchResult>>()
          val textByAyahId = HashMap<Int, String>(texts.size)
          var previousEntry = -1
          var currentGroupIdx = -1
          for (text in texts) {
            textByAyahId[text.ayahId] = text.text.trim().replace('\n', ' ')
            val entryIndex = ayahEntries[text.ayahId] ?: -1
            if (entryIndex != previousEntry) {
              sortedEntries.getOrNull(entryIndex)?.let { entry ->
                val header = AyahGroupHeader(
                  name = entry.name,
                  range = collectionRangeLabel(
                    this@CollectionReadingActivity,
                    quranDisplayData,
                    entry.start,
                    entry.end
                  ),
                  note = entry.note
                )
                groupHeaders[results.size] = header
                orderedGroups += header
                orderedEntries += entry
                currentGroupIdx = orderedGroups.lastIndex
                entryByFirstAyahId[text.ayahId] = entry
              }
            }
            previousEntry = entryIndex
            val item = AyahSearchResult(
              ayahId = text.ayahId,
              sura = text.sura,
              ayah = text.ayah,
              arabicText = text.text,
              highlightRanges = emptyList(),
              relevance = 0,
              translation = translations[text.ayahId],
              translationSpanned = preParsedTranslations[text.ayahId]
            )
            results += item
            if (currentGroupIdx >= 0) {
              groupedResults.getOrPut(currentGroupIdx) { mutableListOf() }.add(item)
            }
          }

          // Build rich 1-2 line Arabic ayah previews for every entry in the Entries tab
          val previewsByEntryId = HashMap<Long, String>(sortedEntries.size)
          for (entry in sortedEntries) {
            val firstId = quranInfo.getAyahId(entry.startSura, entry.startAyah)
            val firstText = textByAyahId[firstId]
            if (!firstText.isNullOrBlank()) {
              val hasSecondAyah =
                entry.startSura < entry.endSura || entry.startAyah < entry.endAyah
              val preview = if (hasSecondAyah && firstText.length < 75) {
                val secondSura = if (entry.startAyah < quranInfo.getNumberOfAyahs(entry.startSura)) {
                  entry.startSura
                } else {
                  entry.startSura + 1
                }
                val secondAyah = if (secondSura == entry.startSura) entry.startAyah + 1 else 1
                val secondText = textByAyahId[quranInfo.getAyahId(secondSura, secondAyah)]
                if (!secondText.isNullOrBlank()) "$firstText ۝ $secondText" else firstText
              } else {
                firstText
              }
              previewsByEntryId[entry.id] = preview
            }
          }

          CollectionReadingData(
            collection = collection,
            ids = ids,
            results = results,
            groupHeaders = groupHeaders,
            orderedGroups = orderedGroups,
            orderedEntries = orderedEntries,
            entryByFirstAyahId = entryByFirstAyahId,
            resultsByGroupIndex = groupedResults,
            arabicPreviewsByEntryId = previewsByEntryId,
            translationsLoaded = initialShowTranslation
          )
        }
      } catch (exception: Exception) {
        Timber.e(exception, "Unable to load collection reading data")
        null
      }

      if (loaded == null) {
        finish()
        return@launch
      }

      currentCollection = loaded.collection
      loadedIds = loaded.ids
      loadedResults = loaded.results
      orderedGroups = loaded.orderedGroups
      orderedEntries = loaded.orderedEntries
      groupCountState.intValue = loaded.orderedGroups.size
      entryByFirstAyahId = loaded.entryByFirstAyahId
      resultsByGroupIndex = loaded.resultsByGroupIndex
      translationsLoaded = loaded.translationsLoaded
      showCollectionTitle(loaded.collection, loaded.orderedGroups.size, loaded.results.size)
      if (loaded.collection.note.isNotBlank()) {
        collectionNoteView.visibility = View.VISIBLE
        collectionNoteView.text = loaded.collection.note
      } else {
        collectionNoteView.visibility = View.GONE
        collectionNoteView.text = null
      }
      if (loaded.arabicPreviewsByEntryId.isNotEmpty()) {
        entriesAdapter.updateArabicPreviews(loaded.arabicPreviewsByEntryId)
      }
      progress.visibility = View.GONE
      if (loaded.results.isNotEmpty()) {
        adapter.submitItems(loaded.results, loaded.groupHeaders)
      } else {
        adapter.submitItems(emptyList(), emptyMap())
      }
      applyActiveTabVisibility()
    }
  }

  private fun lazyLoadTranslations() {
    val ids = loadedIds
    if (ids.isEmpty()) return
    lifecycleScope.launch {
      try {
        val translations = translationRepository.translationsFor(ids)
        val preParsed = withContext(Dispatchers.Default) {
          val map = HashMap<Int, CharSequence>(translations.size)
          for ((id, raw) in translations) {
            map[id] = AyahSearchAdapter.parseTranslationHtml(raw)
          }
          map
        }
        translationsLoaded = true
        if (translations.isNotEmpty()) {
          adapter.updateTranslations(translations, preParsed)
        }
      } catch (exception: Exception) {
        Timber.w(exception, "Unable to lazily load collection translations")
      }
    }
  }

  private fun showCollectionTitle(
    collection: AyahCollection,
    groupCount: Int,
    ayahCount: Int
  ) {
    supportActionBar?.title = collection.name
    supportActionBar?.subtitle = if (ayahCount > 0) {
      val entriesPart = resources.getQuantityString(
        R.plurals.collection_entry_count,
        groupCount,
        groupCount
      )
      val ayahsPart = resources.getQuantityString(
        R.plurals.collection_ayah_count,
        ayahCount,
        ayahCount
      )
      "$entriesPart · $ayahsPart"
    } else {
      getString(R.string.collection_reading)
    }
  }

  private fun copyAyah(result: AyahSearchResult) {
    val suraName = quranDisplayData.getSuraName(this, result.sura, false)
    val reference = "$suraName ${result.sura}:${result.ayah}"
    val body = buildString {
      append(result.arabicText)
      if (showTranslation && !result.translation.isNullOrBlank()) {
        append("\n\n")
        append(
          TranslationFootnoteParser.stripFootnotes(
            AyahSearchAdapter.parseTranslationHtml(result.translation)
          )
        )
      }
      append("\n— ")
      append(reference)
    }
    val clipboard = getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText(reference, body))
    Toast.makeText(this, ShareR.string.ayah_copied_popup, Toast.LENGTH_SHORT).show()
  }

  private fun collectAyahIds(entries: List<AyahCollectionEntry>): LinkedHashMap<Int, Int> {
    val ids = LinkedHashMap<Int, Int>()
    entries.forEachIndexed { entryIndex, entry ->
      if (entry.startSura == entry.endSura) {
        if (entry.startAyah > entry.endAyah) return@forEachIndexed
        for (ayah in entry.startAyah..entry.endAyah) {
          ids.putIfAbsent(quranInfo.getAyahId(entry.startSura, ayah), entryIndex)
        }
      } else {
        for (ayah in entry.startAyah..quranInfo.getNumberOfAyahs(entry.startSura)) {
          ids.putIfAbsent(quranInfo.getAyahId(entry.startSura, ayah), entryIndex)
        }
        for (sura in entry.startSura + 1 until entry.endSura) {
          for (ayah in 1..quranInfo.getNumberOfAyahs(sura)) {
            ids.putIfAbsent(quranInfo.getAyahId(sura, ayah), entryIndex)
          }
        }
        for (ayah in 1..entry.endAyah) {
          ids.putIfAbsent(quranInfo.getAyahId(entry.endSura, ayah), entryIndex)
        }
      }
    }
    return ids
  }

  private data class CollectionReadingData(
    val collection: AyahCollection,
    val ids: List<Int>,
    val results: List<AyahSearchResult>,
    val groupHeaders: Map<Int, AyahGroupHeader>,
    val orderedGroups: List<AyahGroupHeader>,
    val orderedEntries: List<AyahCollectionEntry>,
    val entryByFirstAyahId: Map<Int, AyahCollectionEntry>,
    val resultsByGroupIndex: Map<Int, List<AyahSearchResult>>,
    val arabicPreviewsByEntryId: Map<Long, String>,
    val translationsLoaded: Boolean
  )

  private fun openResultOrEntry(result: AyahSearchResult) {
    if (readingMode != CollectionReadingMode.CARDS) {
      openEntryRange(result)
    } else {
      openAyah(result)
    }
  }

  private fun openEntryRange(result: AyahSearchResult) {
    if (!canOpenReaderDirectly()) {
      startActivity(Intent(this, QuranDataActivity::class.java))
      finish()
      return
    }
    val entry = entryByFirstAyahId[result.ayahId]
    if (entry != null) {
      quranNavigator.jumpTo(entry.start, entry.end, showTranslation = false, startImmersive = true)
    } else {
      openAyah(result)
    }
  }

  private fun openAyah(result: AyahSearchResult) {
    if (!canOpenReaderDirectly()) {
      startActivity(Intent(this, QuranDataActivity::class.java))
      finish()
      return
    }
    quranNavigator.jumpTo(
      SuraAyah(result.sura, result.ayah),
      showTranslation = false,
      startImmersive = true
    )
  }

  private fun canOpenReaderDirectly(): Boolean {
    return quranSettings.haveMigratedLegacyBookmarksToMobileSync() &&
      readerReadinessTracker.isReady(quranSettings.pageType)
  }

  private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

  companion object {
    const val TAB_READ = "read"
    const val TAB_ENTRIES = "entries"
    private const val EXTRA_COLLECTION_ID = "collection_id"
    private const val EXTRA_INITIAL_TAB = "initial_tab"
    private const val MIN_TEXT_SIZE_SP = 18
    private const val MAX_TEXT_SIZE_SP = 36

    fun intent(
      context: Context,
      collectionId: Long,
      initialTab: String = TAB_READ
    ): Intent {
      return Intent(context, CollectionReadingActivity::class.java)
        .putExtra(EXTRA_COLLECTION_ID, collectionId)
        .putExtra(EXTRA_INITIAL_TAB, initialTab)
    }
  }
}
