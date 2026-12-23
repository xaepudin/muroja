@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.quran.labs.androidquran.ui.fragment

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import com.quran.data.core.QuranInfo
import com.quran.labs.androidquran.QuranApplication
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.ayahsearch.LafziSearchRepository
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.labs.androidquran.data.ListRowDensity
import com.quran.labs.androidquran.data.QuranDisplayData
import com.quran.labs.androidquran.model.collection.StarterPacks
import com.quran.labs.androidquran.ui.QuranActivity
import com.quran.labs.androidquran.ui.hafiz.AddHifzEntrySheet
import com.quran.labs.androidquran.ui.hafiz.EditHifzEntryDialog
import com.quran.labs.androidquran.ui.hafiz.HifzEntryReviewModal
import com.quran.labs.androidquran.ui.hafiz.HifzSortBy
import com.quran.labs.androidquran.ui.hafiz.WeakAyahsModalSheet
import com.quran.labs.androidquran.ui.hafiz.formatHifzEntryScope
import com.quran.labs.androidquran.ui.hafiz.formatHifzEntryStatus
import com.quran.labs.androidquran.ui.hafiz.sortHifzEntries
import com.quran.labs.androidquran.util.QuranSettings
import com.quran.mobile.collection.HifzEntryDao
import com.quran.mobile.collection.HifzProgressDao
import com.quran.mobile.collection.HifzWeakAyahDao
import com.quran.mobile.collection.model.HifzEntry
import com.quran.mobile.collection.model.HifzTargetType
import com.quran.mobile.collection.model.MemorizedPage
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.launch

/**
 * Calm, library-first Mushaf Shelf Hifz tab.
 *
 * - Whisper-thin header & progress line (`My Hifz · X targets · Y pages`)
 * - Compact quick filter bar (`All · Due · Ayahs · Surahs · Juz · Pages`)
 * - Gentle horizontal "Needs review" strip when due targets exist
 * - Separate grouped shelves for Selected Ayahs, Surahs, Juz, and Pages
 * - Minimal row chrome (no repetitive "Learning" tags; quiet status only for due/scheduled items)
 */
class HifzFragment : Fragment() {

  @Inject lateinit var hifzEntryDao: HifzEntryDao
  @Inject lateinit var hifzProgressDao: HifzProgressDao
  @Inject lateinit var hifzWeakAyahDao: HifzWeakAyahDao
  @Inject lateinit var lafziSearchRepository: LafziSearchRepository
  @Inject lateinit var quranInfo: QuranInfo
  @Inject lateinit var quranDisplayData: QuranDisplayData
  @Inject lateinit var quranSettings: QuranSettings

  private val rowDensityState = mutableStateOf(ListRowDensity.STANDARD)

  private enum class ShelfFilter { ALL, DUE, AYAHS, SURAHS, JUZ, PAGES }

  override fun onAttach(context: Context) {
    super.onAttach(context)
    (context.applicationContext as QuranApplication).applicationComponent.inject(this)
    rowDensityState.value = ListRowDensity.fromKey(quranSettings.listRowDensity)
  }

  override fun onResume() {
    super.onResume()
    rowDensityState.value = ListRowDensity.fromKey(quranSettings.listRowDensity)
  }

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
  ): View {
    return ComposeView(requireContext()).apply {
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
      setContent {
        QuranTheme {
          MushafShelfContent()
        }
      }
    }
  }

  @Composable
  private fun MushafShelfContent() {
    val context = LocalContext.current
    val localResources = LocalResources.current
    val scope = rememberCoroutineScope()
    val useDark = isSystemInDarkTheme()

    val entries by hifzEntryDao.entriesFlow().collectAsState(initial = emptyList())
    val legacyPages by hifzProgressDao.pagesFlow().collectAsState(initial = emptyList())
    val weakAyahs by hifzWeakAyahDao.activeWeakAyahsFlow().collectAsState(initial = emptyList())
    val now = System.currentTimeMillis()

    var activeFilter by remember { mutableStateOf(ShelfFilter.ALL) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showWeakAyahsSheet by remember { mutableStateOf(false) }
    var actionMenuEntry by remember { mutableStateOf<HifzEntry?>(null) }
    var reviewingEntry by remember { mutableStateOf<HifzEntry?>(null) }
    var editingEntry by remember { mutableStateOf<HifzEntry?>(null) }

    val dueEntries = remember(entries, now) {
      sortHifzEntries(entries.filter { it.isDue(now) }, HifzSortBy.DEADLINE, ascending = true, nowMillis = now)
    }

    val totalPages = quranInfo.numberOfPages.coerceAtLeast(1)
    val coveredPageCount = remember(entries, legacyPages, totalPages) {
      countCoveredPages(entries, legacyPages, totalPages)
    }

    val weakCountByEntryId = remember(entries, weakAyahs) {
      if (weakAyahs.isEmpty()) emptyMap()
      else entries.associate { entry ->
        entry.id to weakAyahs.count { weak ->
          weak.suraAyah >= entry.start && weak.suraAyah <= entry.end
        }
      }
    }

    val ayahShelf = remember(entries, now) {
      sortHifzEntries(entries.filter { it.targetType == HifzTargetType.AYAH_RANGE }, HifzSortBy.LOCATION, true, now)
    }
    val surahShelf = remember(entries, now) {
      sortHifzEntries(entries.filter { it.targetType == HifzTargetType.SURAH }, HifzSortBy.LOCATION, true, now)
    }
    val juzShelf = remember(entries, now) {
      sortHifzEntries(entries.filter { it.targetType == HifzTargetType.JUZ }, HifzSortBy.LOCATION, true, now)
    }
    val pageShelf = remember(entries, now) {
      sortHifzEntries(entries.filter { it.targetType == HifzTargetType.PAGE }, HifzSortBy.LOCATION, true, now)
    }

    // Build quick filter options (only show non-empty category filters so the bar stays uncluttered)
    val filterItems = remember(dueEntries.size, ayahShelf.size, surahShelf.size, juzShelf.size, pageShelf.size) {
      buildList {
        add(ShelfFilter.ALL to entries.size)
        if (dueEntries.isNotEmpty()) add(ShelfFilter.DUE to dueEntries.size)
        if (ayahShelf.isNotEmpty()) add(ShelfFilter.AYAHS to ayahShelf.size)
        if (surahShelf.isNotEmpty()) add(ShelfFilter.SURAHS to surahShelf.size)
        if (juzShelf.isNotEmpty()) add(ShelfFilter.JUZ to juzShelf.size)
        if (pageShelf.isNotEmpty()) add(ShelfFilter.PAGES to pageShelf.size)
      }
    }
    if (filterItems.none { it.first == activeFilter }) {
      activeFilter = ShelfFilter.ALL
    }

    val amber = if (useDark) Color(0xFFE2A03F) else Color(0xFFC47D1A)
    val emerald = if (useDark) Color(0xFF38C28F) else Color(0xFF187A59)

    fun openInHifzMode(entry: HifzEntry, queueIds: LongArray = LongArray(0)) {
      (activity as? QuranActivity)?.quranNavigator?.jumpToHifzPractice(
        start = entry.start,
        end = entry.end,
        startPage = entry.startPage,
        entryId = entry.id,
        entryTitle = entry.title,
        queueEntryIds = queueIds
      )
    }

    val initialAddType = when (activeFilter) {
      ShelfFilter.AYAHS -> HifzTargetType.AYAH_RANGE
      ShelfFilter.SURAHS -> HifzTargetType.SURAH
      ShelfFilter.JUZ -> HifzTargetType.JUZ
      ShelfFilter.PAGES -> HifzTargetType.PAGE
      else -> HifzTargetType.SURAH
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(colorResource(R.color.surface))
    ) {
      if (entries.isEmpty()) {
        HifzEmptyState(
          onAddClick = { showAddSheet = true },
          onImportStarterClick = {
            scope.launch {
              val count = StarterPacks.importStarterHifzTargets(context, quranInfo, hifzEntryDao)
              Toast.makeText(
                context,
                localResources.getString(R.string.starter_hifz_imported, count),
                Toast.LENGTH_SHORT
              ).show()
            }
          },
          modifier = Modifier
            .align(Alignment.Center)
            .padding(horizontal = 32.dp)
        )
      } else {
        LazyColumn(
          contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 14.dp,
            bottom = 96.dp
          ),
          verticalArrangement = Arrangement.spacedBy(14.dp),
          modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
        ) {
          // 1. Quiet Library Header + Whisper-Thin Progress Line
          item(key = "shelf_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = stringResource(R.string.hifz_shelf_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                  )
                  Text(
                    text = stringResource(R.string.hifz_shelf_summary, entries.size, coveredPageCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                if (weakAyahs.isNotEmpty()) {
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = amber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, amber.copy(alpha = 0.34f)),
                    modifier = Modifier
                      .clip(RoundedCornerShape(999.dp))
                      .clickable(role = Role.Button) { showWeakAyahsSheet = true }
                  ) {
                    Text(
                      text = "⚑ ${weakAyahs.size}",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = amber,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                  }
                }
              }

              val fraction = (coveredPageCount.toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(4.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .background(MaterialTheme.colorScheme.surfaceContainerHighest)
              ) {
                if (fraction > 0f) {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth(fraction.coerceAtLeast(0.02f))
                      .height(4.dp)
                      .clip(RoundedCornerShape(999.dp))
                      .background(emerald)
                  )
                }
              }
            }
          }

          // 2. Quick Filter Pill Strip (only shown when > 1 filter makes sense)
          if (filterItems.size > 1) {
            item(key = "quick_filters") {
              LazyRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp)
              ) {
                items(items = filterItems, key = { it.first.name }) { (filter, count) ->
                  val selected = activeFilter == filter
                  val pillAccent = if (filter == ShelfFilter.DUE) amber else emerald
                  val label = when (filter) {
                    ShelfFilter.ALL -> stringResource(R.string.hifz_filter_all)
                    ShelfFilter.DUE -> "${stringResource(R.string.hifz_filter_due)} ($count)"
                    ShelfFilter.AYAHS -> stringResource(R.string.hifz_filter_ayahs)
                    ShelfFilter.SURAHS -> stringResource(R.string.hifz_shelf_surahs)
                    ShelfFilter.JUZ -> stringResource(R.string.hifz_shelf_juz)
                    ShelfFilter.PAGES -> stringResource(R.string.hifz_shelf_pages)
                  }
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) {
                      pillAccent.copy(alpha = if (useDark) 0.20f else 0.13f)
                    } else {
                      MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                      width = 1.dp,
                      color = if (selected) {
                        pillAccent.copy(alpha = 0.48f)
                      } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                      }
                    ),
                    modifier = Modifier
                      .clip(RoundedCornerShape(999.dp))
                      .clickable(role = Role.RadioButton) { activeFilter = filter }
                  ) {
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      color = if (selected) pillAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                  }
                }
              }
            }
          }

          // 3. Gentle "Needs review" Horizontal Shelf (shown in All view when due items exist)
          if (activeFilter == ShelfFilter.ALL && dueEntries.isNotEmpty()) {
            item(key = "needs_review_shelf") {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  ShelfSectionLabel(stringResource(R.string.hifz_shelf_needs_review))
                  Text(
                    text = "${stringResource(R.string.hifz_shelf_review_all)} ›",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = emerald,
                    modifier = Modifier
                      .clip(RoundedCornerShape(8.dp))
                      .clickable(role = Role.Button) {
                        val first = dueEntries.firstOrNull() ?: return@clickable
                        openInHifzMode(first, dueEntries.map { it.id }.toLongArray())
                      }
                      .padding(horizontal = 4.dp, vertical = 2.dp)
                  )
                }

                LazyRow(
                  horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  items(items = dueEntries, key = { "due_${it.id}" }) { entry ->
                    DueShelfCard(
                      entry = entry,
                      scopeLabel = formatHifzEntryScope(context, entry, quranInfo, quranDisplayData),
                      dueLabel = formatHifzEntryStatus(context, entry, now),
                      amber = amber,
                      onClick = { openInHifzMode(entry) },
                      onLongClick = { actionMenuEntry = entry }
                    )
                  }
                }
              }
            }
          }

          // 4. Separate Grouped Library Shelves (respecting active quick filter)
          if (activeFilter == ShelfFilter.DUE && dueEntries.isNotEmpty()) {
            item(key = "shelf_due_only") {
              LibraryShelfSection(
                title = stringResource(R.string.hifz_shelf_needs_review),
                entries = dueEntries,
                weakCountByEntryId = weakCountByEntryId,
                now = now,
                amber = amber,
                onOpen = { openInHifzMode(it) },
                onMore = { actionMenuEntry = it }
              )
            }
          }

          if ((activeFilter == ShelfFilter.ALL || activeFilter == ShelfFilter.AYAHS) && ayahShelf.isNotEmpty()) {
            item(key = "shelf_ayahs") {
              LibraryShelfSection(
                title = stringResource(R.string.hifz_shelf_ayahs),
                entries = ayahShelf,
                weakCountByEntryId = weakCountByEntryId,
                now = now,
                amber = amber,
                onOpen = { openInHifzMode(it) },
                onMore = { actionMenuEntry = it }
              )
            }
          }

          if ((activeFilter == ShelfFilter.ALL || activeFilter == ShelfFilter.SURAHS) && surahShelf.isNotEmpty()) {
            item(key = "shelf_surahs") {
              LibraryShelfSection(
                title = stringResource(R.string.hifz_shelf_surahs),
                entries = surahShelf,
                weakCountByEntryId = weakCountByEntryId,
                now = now,
                amber = amber,
                onOpen = { openInHifzMode(it) },
                onMore = { actionMenuEntry = it }
              )
            }
          }

          if ((activeFilter == ShelfFilter.ALL || activeFilter == ShelfFilter.JUZ) && juzShelf.isNotEmpty()) {
            item(key = "shelf_juz") {
              LibraryShelfSection(
                title = stringResource(R.string.hifz_shelf_juz),
                entries = juzShelf,
                weakCountByEntryId = weakCountByEntryId,
                now = now,
                amber = amber,
                onOpen = { openInHifzMode(it) },
                onMore = { actionMenuEntry = it }
              )
            }
          }

          if ((activeFilter == ShelfFilter.ALL || activeFilter == ShelfFilter.PAGES) && pageShelf.isNotEmpty()) {
            item(key = "shelf_pages") {
              LibraryShelfSection(
                title = stringResource(R.string.hifz_shelf_pages),
                entries = pageShelf,
                weakCountByEntryId = weakCountByEntryId,
                now = now,
                amber = amber,
                onOpen = { openInHifzMode(it) },
                onMore = { actionMenuEntry = it }
              )
            }
          }
        }

        // Clean round '+' FAB
        FloatingActionButton(
          onClick = { showAddSheet = true },
          shape = CircleShape,
          containerColor = emerald,
          contentColor = Color.White,
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .navigationBarsPadding()
            .padding(18.dp)
            .size(52.dp)
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_add_24),
            contentDescription = stringResource(R.string.hifz_add_target),
            modifier = Modifier.size(24.dp)
          )
        }
      }
    }

    actionMenuEntry?.let { entry ->
      EntryActionsSheet(
        entry = entry,
        scopeSummary = formatHifzEntryScope(context, entry, quranInfo, quranDisplayData),
        onPractice = {
          actionMenuEntry = null
          openInHifzMode(entry)
        },
        onLogReview = {
          actionMenuEntry = null
          reviewingEntry = entry
        },
        onEdit = {
          actionMenuEntry = null
          editingEntry = entry
        },
        onRemove = {
          actionMenuEntry = null
          scope.launch {
            hifzEntryDao.deleteEntry(entry.id)
            Toast.makeText(
              context,
              localResources.getString(R.string.hifz_entry_removed, entry.title),
              Toast.LENGTH_SHORT
            ).show()
          }
        },
        onDismiss = { actionMenuEntry = null }
      )
    }

    if (showAddSheet) {
      AddHifzEntrySheet(
        quranInfo = quranInfo,
        quranDisplayData = quranDisplayData,
        initialTargetType = initialAddType,
        lafziSearchRepository = lafziSearchRepository,
        onDismiss = { showAddSheet = false },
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
            val toastText = if (insertedId != null) {
              localResources.getString(R.string.hifz_entry_added, draft.title)
            } else {
              localResources.getString(R.string.collection_already_in_hifz)
            }
            Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
          }
        }
      )
    }

    if (showWeakAyahsSheet) {
      WeakAyahsModalSheet(
        weakAyahs = weakAyahs,
        quranInfo = quranInfo,
        quranDisplayData = quranDisplayData,
        onPracticeAyah = { suraAyah, page ->
          (activity as? QuranActivity)?.quranNavigator?.jumpToHifzPractice(
            start = suraAyah,
            end = suraAyah,
            startPage = page,
            entryTitle = "${quranDisplayData.getSuraName(context, suraAyah.sura, false)} ${suraAyah.sura}:${suraAyah.ayah}"
          )
        },
        onResolveAyah = { weak ->
          scope.launch {
            hifzWeakAyahDao.resolveWeakAyah(weak.id)
            Toast.makeText(context, R.string.hifz_weak_ayah_resolved, Toast.LENGTH_SHORT).show()
          }
        },
        onDismiss = { showWeakAyahsSheet = false }
      )
    }

    reviewingEntry?.let { entry ->
      HifzEntryReviewModal(
        entry = entry,
        scopeSummary = formatHifzEntryScope(context, entry, quranInfo, quranDisplayData),
        onLogReview = { strength ->
          scope.launch {
            hifzEntryDao.logReview(entry.id, strength)
            Toast.makeText(
              context,
              localResources.getString(R.string.hifz_entry_review_saved, entry.title),
              Toast.LENGTH_SHORT
            ).show()
          }
        },
        onMarkLearning = {
          scope.launch { hifzEntryDao.markLearning(entry.id) }
        },
        onRemove = {
          scope.launch {
            hifzEntryDao.deleteEntry(entry.id)
            Toast.makeText(
              context,
              localResources.getString(R.string.hifz_entry_removed, entry.title),
              Toast.LENGTH_SHORT
            ).show()
          }
        },
        onDismiss = { reviewingEntry = null }
      )
    }

    editingEntry?.let { entry ->
      EditHifzEntryDialog(
        entry = entry,
        onDismiss = { editingEntry = null },
        onSave = { newTitle, newNote, newDailyGoal ->
          scope.launch { hifzEntryDao.updateDetails(entry.id, newTitle, newNote, newDailyGoal) }
        }
      )
    }
  }

  private fun countCoveredPages(
    entries: List<HifzEntry>,
    legacyPages: List<MemorizedPage>,
    totalPages: Int
  ): Int {
    val pages = HashSet<Int>()
    legacyPages.forEach { p ->
      if (p.page in 1..totalPages) pages.add(p.page)
    }
    entries.forEach { e ->
      val lo = e.startPage.coerceIn(1, totalPages)
      val hi = e.endPage.coerceIn(lo, totalPages)
      for (page in lo..hi) {
        pages.add(page)
      }
    }
    return pages.size
  }

  @Composable
  private fun ShelfSectionLabel(text: String) {
    Text(
      text = text.uppercase(),
      style = MaterialTheme.typography.labelSmall,
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 0.6.sp,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
  }

  @Composable
  private fun DueShelfCard(
    entry: HifzEntry,
    scopeLabel: String,
    dueLabel: String,
    amber: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit
  ) {
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
      modifier = Modifier
        .width(172.dp)
        .clip(RoundedCornerShape(14.dp))
        .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
      ) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = amber.copy(alpha = 0.14f)
        ) {
          Text(
            text = dueLabel,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = amber,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
          )
        }
        Text(
          text = entry.title,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = scopeLabel,
          style = MaterialTheme.typography.bodySmall,
          fontSize = 11.5.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }

  @Composable
  private fun LibraryShelfSection(
    title: String,
    entries: List<HifzEntry>,
    weakCountByEntryId: Map<Long, Int>,
    now: Long,
    amber: Color,
    onOpen: (HifzEntry) -> Unit,
    onMore: (HifzEntry) -> Unit
  ) {
    val context = LocalContext.current
    val rowDensity = rowDensityState.value
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
      ShelfSectionLabel(title)
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          entries.forEachIndexed { idx, entry ->
            val scopeText = formatHifzEntryScope(context, entry, quranInfo, quranDisplayData)
            val weakCount = weakCountByEntryId[entry.id] ?: 0
            val subtitle = if (weakCount > 0) "$scopeText · ⚑ $weakCount" else scopeText
            val isDue = entry.isDue(now)
            // Keep rows calm: omit repetitive "Learning" labels; only display meaningful due/review dates
            val statusText = if (entry.isLearning) null else formatHifzEntryStatus(context, entry, now)

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = rowDensity.rowMinHeightDp.dp)
                .combinedClickable(
                  onClick = { onOpen(entry) },
                  onLongClick = { onMore(entry) }
                )
                .padding(
                  start = 14.dp,
                  end = 6.dp,
                  top = rowDensity.composeVerticalPaddingDp.dp,
                  bottom = rowDensity.composeVerticalPaddingDp.dp
                ),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
              ) {
                Text(
                  text = entry.title,
                  style = MaterialTheme.typography.bodyMedium,
                  fontSize = rowDensity.titleSp.sp,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  fontSize = rowDensity.subtitleSp.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              if (statusText != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = statusText,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = if (isDue) FontWeight.Bold else FontWeight.Medium,
                  color = if (isDue) amber else MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1
                )
              }
              IconButton(
                onClick = { onMore(entry) },
                modifier = Modifier.size(32.dp)
              ) {
                Icon(
                  imageVector = QuranIcons.ChevronRight,
                  contentDescription = stringResource(R.string.hifz_shelf_more_actions),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                  modifier = Modifier.size(18.dp)
                )
              }
            }

            if (idx < entries.lastIndex) {
              HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                modifier = Modifier.padding(horizontal = 14.dp)
              )
            }
          }
        }
      }
    }
  }

  @Composable
  private fun EntryActionsSheet(
    entry: HifzEntry,
    scopeSummary: String,
    onPractice: () -> Unit,
    onLogReview: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
  ) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = onDismiss,
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface,
      contentColor = MaterialTheme.colorScheme.onSurface
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 18.dp)
          .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Text(
          text = entry.title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = scopeSummary,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Button(
          onClick = onPractice,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(stringResource(R.string.hifz_tracker_open_in_hifz))
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedButton(
            onClick = onLogReview,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f)
          ) {
            Text(stringResource(R.string.hifz_tracker_log_review))
          }
          OutlinedButton(
            onClick = onEdit,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f)
          ) {
            Text(stringResource(R.string.ayah_note_edit))
          }
        }
        OutlinedButton(
          onClick = onRemove,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = stringResource(R.string.hifz_shelf_remove),
            color = MaterialTheme.colorScheme.error
          )
        }
      }
    }
  }

  @Composable
  private fun HifzEmptyState(
    onAddClick: () -> Unit,
    onImportStarterClick: () -> Unit,
    modifier: Modifier = Modifier
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = modifier
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(64.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
      ) {
        Icon(
          painter = painterResource(R.drawable.ic_hafiz_mode_on),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(30.dp)
        )
      }
      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = stringResource(R.string.hifz_empty_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = stringResource(R.string.hifz_empty_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
      )
      Spacer(modifier = Modifier.height(20.dp))
      Button(onClick = onAddClick, shape = RoundedCornerShape(12.dp)) {
        Icon(
          painter = painterResource(R.drawable.ic_add_24),
          contentDescription = null,
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(R.string.hifz_add_target))
      }
      Spacer(modifier = Modifier.height(10.dp))
      OutlinedButton(onClick = onImportStarterClick, shape = RoundedCornerShape(12.dp)) {
        Icon(
          painter = painterResource(R.drawable.ic_hafiz_mode_on),
          contentDescription = null,
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(R.string.starter_pack_hifz_button))
      }
    }
  }

  companion object {
    fun newInstance(): HifzFragment = HifzFragment()
  }
}
