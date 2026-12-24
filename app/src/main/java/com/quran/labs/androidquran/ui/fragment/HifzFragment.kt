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
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import kotlin.math.max

/**
 * Quiet Spine Ledger Hifz tab (sibling to the Collections library).
 *
 * - Compact header (`My Hifz · X targets · Y pages`) + proportional 4-color mastery bar
 * - Quiet tappable color-dot legend directly beneath the bar (filters by Solid / Hesitated / Needs work / Learning)
 * - Optional slim single-row due review bar (`N due for review · Review ›`) when deadlines are enabled
 * - Clean type filter strip (`All · Ayahs · Surahs · Juz · Pages`) when multiple target types exist
 * - Grouped shelves using a 4dp left color spine for memorization state, compact page metadata,
 *   and bare tabular deadlines on the right (`-3d`, `Today`, `14d`) when deadlines are enabled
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
  private val deadlinesEnabledState = mutableStateOf(true)

  private enum class HifzStrengthBucket { NEEDS_WORK, HESITATED, SOLID, LEARNING }

  private enum class TypeFilter { ALL, AYAHS, SURAHS, JUZ, PAGES }

  private enum class DeadlineUrgency { OVERDUE, TODAY, UPCOMING }

  private data class CompactDeadline(
    val label: String,
    val urgency: DeadlineUrgency
  )

  @Immutable
  private data class HifzPalette(
    val solid: Color,
    val hesitated: Color,
    val needsWork: Color,
    val learning: Color
  ) {
    fun colorFor(bucket: HifzStrengthBucket): Color = when (bucket) {
      HifzStrengthBucket.SOLID -> solid
      HifzStrengthBucket.HESITATED -> hesitated
      HifzStrengthBucket.NEEDS_WORK -> needsWork
      HifzStrengthBucket.LEARNING -> learning
    }
  }

  @Immutable
  private data class HifzDataSnapshot(
    val entries: List<HifzEntry>,
    val weakAyahs: List<com.quran.mobile.collection.model.HifzWeakAyah>,
    val coveredPageCount: Int,
    val weakCountByEntryId: Map<Long, Int>,
    val bucketCounts: Map<HifzStrengthBucket, Int>,
    val legendItems: List<Pair<HifzStrengthBucket, Int>>,
    val typeFilterItems: List<TypeFilter>
  )

  private fun HifzEntry.strengthBucket(): HifzStrengthBucket = when {
    isLearning -> HifzStrengthBucket.LEARNING
    strength >= 3 -> HifzStrengthBucket.SOLID
    strength == 1 -> HifzStrengthBucket.NEEDS_WORK
    else -> HifzStrengthBucket.HESITATED
  }

  override fun onAttach(context: Context) {
    super.onAttach(context)
    (context.applicationContext as QuranApplication).applicationComponent.inject(this)
    rowDensityState.value = ListRowDensity.fromKey(quranSettings.listRowDensity)
    deadlinesEnabledState.value = quranSettings.isHifzDeadlinesEnabled
  }

  override fun onResume() {
    super.onResume()
    rowDensityState.value = ListRowDensity.fromKey(quranSettings.listRowDensity)
    deadlinesEnabledState.value = quranSettings.isHifzDeadlinesEnabled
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
    val deadlinesEnabled = deadlinesEnabledState.value

    val totalPages = quranInfo.numberOfPages.coerceAtLeast(1)
    val snapshotFlow = remember(totalPages) {
      combine(
        hifzEntryDao.entriesFlow(),
        hifzProgressDao.pagesFlow(),
        hifzWeakAyahDao.activeWeakAyahsFlow()
      ) { entries, legacyPages, weakAyahs ->
        val coveredPageCount = countCoveredPages(entries, legacyPages, totalPages)
        val weakCountByEntryId = if (weakAyahs.isEmpty() || entries.isEmpty()) {
          emptyMap()
        } else {
          val counts = HashMap<Long, Int>(entries.size)
          for (entry in entries) {
            var count = 0
            for (weak in weakAyahs) {
              if (weak.suraAyah >= entry.start && weak.suraAyah <= entry.end) {
                count++
              }
            }
            if (count > 0) counts[entry.id] = count
          }
          counts
        }

        var solid = 0
        var hesitated = 0
        var needsWork = 0
        var learning = 0
        var ayahs = 0
        var surahs = 0
        var juz = 0
        var pages = 0
        for (entry in entries) {
          when (entry.strengthBucket()) {
            HifzStrengthBucket.SOLID -> solid++
            HifzStrengthBucket.HESITATED -> hesitated++
            HifzStrengthBucket.NEEDS_WORK -> needsWork++
            HifzStrengthBucket.LEARNING -> learning++
          }
          when (entry.targetType) {
            HifzTargetType.AYAH_RANGE -> ayahs++
            HifzTargetType.SURAH -> surahs++
            HifzTargetType.JUZ -> juz++
            HifzTargetType.PAGE -> pages++
          }
        }
        val bucketCounts = mapOf(
          HifzStrengthBucket.SOLID to solid,
          HifzStrengthBucket.HESITATED to hesitated,
          HifzStrengthBucket.NEEDS_WORK to needsWork,
          HifzStrengthBucket.LEARNING to learning
        )
        val legendItems = listOf(
          HifzStrengthBucket.SOLID,
          HifzStrengthBucket.HESITATED,
          HifzStrengthBucket.NEEDS_WORK,
          HifzStrengthBucket.LEARNING
        ).mapNotNull { bucket ->
          val count = bucketCounts[bucket] ?: 0
          if (count > 0) bucket to count else null
        }
        val nonEmptyTypes = buildList(4) {
          if (ayahs > 0) add(TypeFilter.AYAHS)
          if (surahs > 0) add(TypeFilter.SURAHS)
          if (juz > 0) add(TypeFilter.JUZ)
          if (pages > 0) add(TypeFilter.PAGES)
        }
        val typeFilterItems = if (nonEmptyTypes.size <= 1) {
          emptyList()
        } else {
          buildList(nonEmptyTypes.size + 1) {
            add(TypeFilter.ALL)
            addAll(nonEmptyTypes)
          }
        }
        HifzDataSnapshot(
          entries = entries,
          weakAyahs = weakAyahs,
          coveredPageCount = coveredPageCount,
          weakCountByEntryId = weakCountByEntryId,
          bucketCounts = bucketCounts,
          legendItems = legendItems,
          typeFilterItems = typeFilterItems
        )
      }.flowOn(Dispatchers.Default)
    }

    val snapshot by snapshotFlow.collectAsStateWithLifecycle(
      initialValue = null,
      minActiveState = Lifecycle.State.STARTED
    )
    val loaded = snapshot
    if (loaded == null) {
      Box(modifier = Modifier.fillMaxSize())
      return
    }
    val entries = loaded.entries
    val weakAyahs = loaded.weakAyahs
    val coveredPageCount = loaded.coveredPageCount
    val weakCountByEntryId = loaded.weakCountByEntryId
    val bucketCounts = loaded.bucketCounts
    val legendItems = loaded.legendItems
    val typeFilterItems = loaded.typeFilterItems

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
      val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
          val current = System.currentTimeMillis()
          if (current - now >= 60_000L) {
            now = current
          }
        }
      }
      lifecycleOwner.lifecycle.addObserver(observer)
      onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var activeTypeFilter by remember { mutableStateOf(TypeFilter.ALL) }
    var activeStrengthFilter by remember { mutableStateOf<HifzStrengthBucket?>(null) }
    var dueOnlyFilter by remember { mutableStateOf(false) }

    var showAddSheet by remember { mutableStateOf(false) }
    var showOptionsSheet by remember { mutableStateOf(false) }
    var showWeakAyahsSheet by remember { mutableStateOf(false) }
    var actionMenuEntry by remember { mutableStateOf<HifzEntry?>(null) }
    var reviewingEntry by remember { mutableStateOf<HifzEntry?>(null) }
    var editingEntry by remember { mutableStateOf<HifzEntry?>(null) }

    val palette = remember(useDark) {
      if (useDark) {
        HifzPalette(
          solid = Color(0xFF38C28F),
          hesitated = Color(0xFFE2A03F),
          needsWork = Color(0xFFE86F5E),
          learning = Color(0xFF7C9EC2)
        )
      } else {
        HifzPalette(
          solid = Color(0xFF187A59),
          hesitated = Color(0xFFC47D1A),
          needsWork = Color(0xFFC94A38),
          learning = Color(0xFF5E7A99)
        )
      }
    }

    val dueEntries = remember(entries, now, deadlinesEnabled) {
      if (!deadlinesEnabled) emptyList()
      else sortHifzEntries(entries.filter { it.isDue(now) }, HifzSortBy.DEADLINE, ascending = true, nowMillis = now)
    }
    if ((!deadlinesEnabled || dueEntries.isEmpty()) && dueOnlyFilter) {
      dueOnlyFilter = false
    }

    val hasOverdue = remember(dueEntries, now) {
      val dayMs = TimeUnit.DAYS.toMillis(1)
      dueEntries.any { (now - it.nextReviewAt) >= dayMs }
    }

    if (activeStrengthFilter != null && (bucketCounts[activeStrengthFilter] ?: 0) == 0) {
      activeStrengthFilter = null
    }
    if (activeTypeFilter != TypeFilter.ALL && activeTypeFilter !in typeFilterItems) {
      activeTypeFilter = TypeFilter.ALL
    }

    val visibleEntries = remember(entries, dueEntries, dueOnlyFilter, activeStrengthFilter, activeTypeFilter) {
      val base = if (dueOnlyFilter) dueEntries else entries
      base.filter { entry ->
        val matchesStrength = activeStrengthFilter == null || entry.strengthBucket() == activeStrengthFilter
        val matchesType = when (activeTypeFilter) {
          TypeFilter.ALL -> true
          TypeFilter.AYAHS -> entry.targetType == HifzTargetType.AYAH_RANGE
          TypeFilter.SURAHS -> entry.targetType == HifzTargetType.SURAH
          TypeFilter.JUZ -> entry.targetType == HifzTargetType.JUZ
          TypeFilter.PAGES -> entry.targetType == HifzTargetType.PAGE
        }
        matchesStrength && matchesType
      }
    }

    val ayahShelf = remember(visibleEntries, now) {
      sortHifzEntries(visibleEntries.filter { it.targetType == HifzTargetType.AYAH_RANGE }, HifzSortBy.LOCATION, true, now)
    }
    val surahShelf = remember(visibleEntries, now) {
      sortHifzEntries(visibleEntries.filter { it.targetType == HifzTargetType.SURAH }, HifzSortBy.LOCATION, true, now)
    }
    val juzShelf = remember(visibleEntries, now) {
      sortHifzEntries(visibleEntries.filter { it.targetType == HifzTargetType.JUZ }, HifzSortBy.LOCATION, true, now)
    }
    val pageShelf = remember(visibleEntries, now) {
      sortHifzEntries(visibleEntries.filter { it.targetType == HifzTargetType.PAGE }, HifzSortBy.LOCATION, true, now)
    }

    val initialAddType = when (activeTypeFilter) {
      TypeFilter.AYAHS -> HifzTargetType.AYAH_RANGE
      TypeFilter.SURAHS -> HifzTargetType.SURAH
      TypeFilter.JUZ -> HifzTargetType.JUZ
      TypeFilter.PAGES -> HifzTargetType.PAGE
      TypeFilter.ALL -> HifzTargetType.SURAH
    }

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

    Box(
      modifier = Modifier.fillMaxSize()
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
          verticalArrangement = Arrangement.Top,
          modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
        ) {
          // 1. Quiet Library Header + 4-Segment Mastery Bar + Tappable Inline Color Legend
          item(key = "shelf_header") {
            Column(
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.padding(bottom = 12.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                    color = palette.hesitated.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, palette.hesitated.copy(alpha = 0.34f)),
                    modifier = Modifier
                      .clip(RoundedCornerShape(999.dp))
                      .clickable(role = Role.Button) { showWeakAyahsSheet = true }
                  ) {
                    Text(
                      text = "⚑ ${weakAyahs.size}",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = palette.hesitated,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                  }
                }
                IconButton(
                  onClick = { showOptionsSheet = true },
                  modifier = Modifier.size(34.dp)
                ) {
                  Icon(
                    imageVector = QuranIcons.Settings,
                    contentDescription = stringResource(R.string.hifz_options_title),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                  )
                }
              }

              MasteryBreakdownBar(
                bucketCounts = bucketCounts,
                palette = palette
              )

              // Tappable color-dot legend directly labeling the mastery bar
              if (legendItems.isNotEmpty()) {
                LazyRow(
                  horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  items(items = legendItems, key = { it.first.name }) { (bucket, count) ->
                    val selected = activeStrengthFilter == bucket
                    val dotColor = palette.colorFor(bucket)
                    val label = when (bucket) {
                      HifzStrengthBucket.SOLID -> stringResource(R.string.hifz_review_solid_title)
                      HifzStrengthBucket.HESITATED -> stringResource(R.string.hifz_review_hesitated_title)
                      HifzStrengthBucket.NEEDS_WORK -> stringResource(R.string.hifz_review_needs_work_title)
                      HifzStrengthBucket.LEARNING -> stringResource(R.string.hifz_tracker_status_learning)
                    }
                    Surface(
                      shape = RoundedCornerShape(999.dp),
                      color = if (selected) {
                        dotColor.copy(alpha = if (useDark) 0.22f else 0.14f)
                      } else {
                        Color.Transparent
                      },
                      border = if (selected) {
                        BorderStroke(1.dp, dotColor.copy(alpha = 0.50f))
                      } else {
                        null
                      },
                      modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(role = Role.Checkbox) {
                          activeStrengthFilter = if (selected) null else bucket
                        }
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                      ) {
                        Box(
                          modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                        )
                        Text(
                          text = label,
                          style = MaterialTheme.typography.labelSmall,
                          fontSize = 11.5.sp,
                          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                          color = if (selected) dotColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                          text = count.toString(),
                          style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                          fontSize = 11.sp,
                          fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                          color = if (selected) {
                            dotColor.copy(alpha = 0.85f)
                          } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                          }
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          // 2. Slim Single-Row Due Review Banner (only when deadlines are enabled & due items exist)
          if (deadlinesEnabled && dueEntries.isNotEmpty()) {
            item(key = "due_banner") {
              val dueDotColor = if (hasOverdue) palette.needsWork else palette.hesitated
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (dueOnlyFilter) {
                  dueDotColor.copy(alpha = if (useDark) 0.18f else 0.10f)
                } else {
                  MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                  width = 1.dp,
                  color = if (dueOnlyFilter) {
                    dueDotColor.copy(alpha = 0.52f)
                  } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                  }
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(bottom = 12.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable(role = Role.Button) {
                    dueOnlyFilter = !dueOnlyFilter
                  }
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 13.dp, end = 9.dp, top = 8.dp, bottom = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                  Box(
                    modifier = Modifier
                      .size(8.dp)
                      .clip(CircleShape)
                      .background(dueDotColor)
                  )
                  Text(
                    text = stringResource(R.string.hifz_shelf_due_banner, dueEntries.size),
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                  )
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.solid.copy(alpha = if (useDark) 0.18f else 0.11f),
                    modifier = Modifier
                      .clip(RoundedCornerShape(999.dp))
                      .clickable(role = Role.Button) {
                        val first = dueEntries.firstOrNull() ?: return@clickable
                        openInHifzMode(first, dueEntries.map { it.id }.toLongArray())
                      }
                  ) {
                    Text(
                      text = "${stringResource(R.string.hifz_shelf_review_short)} ›",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = palette.solid,
                      modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                  }
                }
              }
            }
          }

          // 3. Clean Target-Type Filter Strip (All · Ayahs · Surahs · Juz · Pages)
          if (typeFilterItems.isNotEmpty()) {
            item(key = "type_filters") {
              LazyRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.padding(bottom = 12.dp)
              ) {
                items(items = typeFilterItems, key = { it.name }) { filter ->
                  val selected = activeTypeFilter == filter
                  val label = when (filter) {
                    TypeFilter.ALL -> stringResource(R.string.hifz_filter_all)
                    TypeFilter.AYAHS -> stringResource(R.string.hifz_filter_ayahs)
                    TypeFilter.SURAHS -> stringResource(R.string.hifz_shelf_surahs)
                    TypeFilter.JUZ -> stringResource(R.string.hifz_shelf_juz)
                    TypeFilter.PAGES -> stringResource(R.string.hifz_shelf_pages)
                  }
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) {
                      palette.solid.copy(alpha = if (useDark) 0.20f else 0.13f)
                    } else {
                      MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                      width = 1.dp,
                      color = if (selected) {
                        palette.solid.copy(alpha = 0.48f)
                      } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                      }
                    ),
                    modifier = Modifier
                      .clip(RoundedCornerShape(999.dp))
                      .clickable(role = Role.RadioButton) { activeTypeFilter = filter }
                  ) {
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      color = if (selected) palette.solid else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                  }
                }
              }
            }
          }

          // 4. Grouped Quiet Spine Shelves (or empty filter notice)
          if (visibleEntries.isEmpty()) {
            item(key = "filtered_empty") {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    text = stringResource(R.string.hifz_filter_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  TextButton(
                    onClick = {
                      activeTypeFilter = TypeFilter.ALL
                      activeStrengthFilter = null
                      dueOnlyFilter = false
                    }
                  ) {
                    Text(stringResource(R.string.hifz_filter_clear))
                  }
                }
              }
            }
          } else if (dueOnlyFilter && activeTypeFilter == TypeFilter.ALL) {
            libraryShelfSection(
              sectionKey = "due_only",
              title = localResources.getString(R.string.hifz_shelf_needs_review),
              entries = visibleEntries,
              weakCountByEntryId = weakCountByEntryId,
              now = now,
              palette = palette,
              useDark = useDark,
              showDeadlines = deadlinesEnabled,
              onOpen = { openInHifzMode(it) },
              onMore = { actionMenuEntry = it }
            )
          } else {
            if (ayahShelf.isNotEmpty()) {
              libraryShelfSection(
                sectionKey = "ayahs",
                title = localResources.getString(R.string.hifz_shelf_ayahs),
                entries = ayahShelf,
                weakCountByEntryId = weakCountByEntryId,
                now = now,
                palette = palette,
                useDark = useDark,
                showDeadlines = deadlinesEnabled,
                onOpen = { openInHifzMode(it) },
                onMore = { actionMenuEntry = it }
              )
            }

            if (surahShelf.isNotEmpty()) {
              libraryShelfSection(
                sectionKey = "surahs",
                title = localResources.getString(R.string.hifz_shelf_surahs),
                entries = surahShelf,
                weakCountByEntryId = weakCountByEntryId,
                now = now,
                palette = palette,
                useDark = useDark,
                showDeadlines = deadlinesEnabled,
                onOpen = { openInHifzMode(it) },
                onMore = { actionMenuEntry = it }
              )
            }

            if (juzShelf.isNotEmpty()) {
              libraryShelfSection(
                sectionKey = "juz",
                title = localResources.getString(R.string.hifz_shelf_juz),
                entries = juzShelf,
                weakCountByEntryId = weakCountByEntryId,
                now = now,
                palette = palette,
                useDark = useDark,
                showDeadlines = deadlinesEnabled,
                onOpen = { openInHifzMode(it) },
                onMore = { actionMenuEntry = it }
              )
            }

            if (pageShelf.isNotEmpty()) {
              libraryShelfSection(
                sectionKey = "pages",
                title = localResources.getString(R.string.hifz_shelf_pages),
                entries = pageShelf,
                weakCountByEntryId = weakCountByEntryId,
                now = now,
                palette = palette,
                useDark = useDark,
                showDeadlines = deadlinesEnabled,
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
          containerColor = palette.solid,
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

    if (showOptionsSheet) {
      HifzOptionsSheet(
        deadlinesEnabled = deadlinesEnabled,
        onToggleDeadlines = { enabled ->
          quranSettings.isHifzDeadlinesEnabled = enabled
          deadlinesEnabledState.value = enabled
          if (!enabled) {
            dueOnlyFilter = false
          }
        },
        onDismiss = { showOptionsSheet = false }
      )
    }

    actionMenuEntry?.let { entry ->
      val fullScope = formatHifzEntryScope(context, entry, quranInfo, quranDisplayData)
      val fullStatus = formatHifzEntryStatus(context, entry, now, showDeadlines = deadlinesEnabled)
      EntryActionsSheet(
        entry = entry,
        scopeSummary = "$fullScope · $fullStatus",
        spineColor = palette.colorFor(entry.strengthBucket()),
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
        showDeadlines = deadlinesEnabled,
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

  private fun formatCompactPages(context: Context, entry: HifzEntry): String {
    return if (entry.startPage == entry.endPage) {
      context.getString(R.string.hifz_page_compact_single, entry.startPage)
    } else {
      context.getString(R.string.hifz_page_compact_range, entry.startPage, entry.endPage)
    }
  }

  private fun formatCompactSubtitle(context: Context, entry: HifzEntry, weakCount: Int): String {
    val pages = formatCompactPages(context, entry)
    val base = when (entry.targetType) {
      HifzTargetType.SURAH -> pages

      HifzTargetType.JUZ -> {
        "$pages · ${context.getString(R.string.hifz_page_count_compact, entry.pageCount)}"
      }

      HifzTargetType.PAGE -> {
        val startSuraName = quranDisplayData.getSuraName(context, entry.start.sura, false)
        val endSuraName = quranDisplayData.getSuraName(context, entry.end.sura, false)
        val suraSpan = if (entry.start.sura == entry.end.sura) {
          startSuraName
        } else {
          "$startSuraName – $endSuraName"
        }
        if (entry.startPage == entry.endPage && entry.title.contains(entry.startPage.toString())) {
          suraSpan
        } else {
          "$pages · $suraSpan"
        }
      }

      HifzTargetType.AYAH_RANGE -> {
        val ref = when {
          entry.start == entry.end -> "${entry.start.sura}:${entry.start.ayah}"
          entry.start.sura == entry.end.sura -> "${entry.start.sura}:${entry.start.ayah}–${entry.end.ayah}"
          else -> "${entry.start.sura}:${entry.start.ayah} – ${entry.end.sura}:${entry.end.ayah}"
        }
        "$ref · $pages"
      }
    }
    return if (weakCount > 0) "$base · ⚑ $weakCount" else base
  }

  private fun formatCompactDeadline(
    context: Context,
    entry: HifzEntry,
    nowMillis: Long
  ): CompactDeadline? {
    if (entry.isLearning || entry.nextReviewAt <= 0L) return null
    val diff = entry.nextReviewAt - nowMillis
    val dayMs = TimeUnit.DAYS.toMillis(1)
    return if (diff <= 0L) {
      val overdueDays = ((-diff) / dayMs).toInt()
      if (overdueDays <= 0) {
        CompactDeadline(
          label = context.getString(R.string.hifz_due_today),
          urgency = DeadlineUrgency.TODAY
        )
      } else {
        CompactDeadline(
          label = context.getString(R.string.hifz_overdue_short, overdueDays),
          urgency = DeadlineUrgency.OVERDUE
        )
      }
    } else {
      val inDays = max(1, ((diff + dayMs - 1) / dayMs).toInt())
      CompactDeadline(
        label = context.getString(R.string.hifz_due_in_short, inDays),
        urgency = DeadlineUrgency.UPCOMING
      )
    }
  }

  @Composable
  private fun MasteryBreakdownBar(
    bucketCounts: Map<HifzStrengthBucket, Int>,
    palette: HifzPalette
  ) {
    val orderedSegments = listOf(
      HifzStrengthBucket.SOLID,
      HifzStrengthBucket.HESITATED,
      HifzStrengthBucket.NEEDS_WORK,
      HifzStrengthBucket.LEARNING
    ).mapNotNull { bucket ->
      val count = bucketCounts[bucket] ?: 0
      if (count > 0) bucket to count else null
    }

    if (orderedSegments.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(5.dp)
          .clip(RoundedCornerShape(999.dp))
          .background(MaterialTheme.colorScheme.surfaceContainerHighest)
      )
      return
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(5.dp)
        .clip(RoundedCornerShape(999.dp)),
      horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      orderedSegments.forEach { (bucket, count) ->
        Box(
          modifier = Modifier
            .weight(count.toFloat())
            .fillMaxHeight()
            .background(palette.colorFor(bucket))
        )
      }
    }
  }

  @Composable
  private fun ShelfSectionLabel(text: String, count: Int) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Text(
        text = count.toString(),
        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
        fontSize = 11.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
      )
    }
  }

  private fun LazyListScope.libraryShelfSection(
    sectionKey: String,
    title: String,
    entries: List<HifzEntry>,
    weakCountByEntryId: Map<Long, Int>,
    now: Long,
    palette: HifzPalette,
    useDark: Boolean,
    showDeadlines: Boolean,
    onOpen: (HifzEntry) -> Unit,
    onMore: (HifzEntry) -> Unit
  ) {
    item(key = "header_$sectionKey", contentType = "shelf_header") {
      Box(modifier = Modifier.padding(bottom = 7.dp)) {
        ShelfSectionLabel(text = title, count = entries.size)
      }
    }
    itemsIndexed(
      items = entries,
      key = { _, entry -> "${sectionKey}_${entry.id}" },
      contentType = { _, _ -> "hifz_entry_row" }
    ) { idx, entry ->
      val isFirst = idx == 0
      val isLast = idx == entries.lastIndex
      HifzShelfEntryRow(
        entry = entry,
        weakCount = weakCountByEntryId[entry.id] ?: 0,
        now = now,
        palette = palette,
        useDark = useDark,
        showDeadlines = showDeadlines,
        isFirst = isFirst,
        isLast = isLast,
        onOpen = onOpen,
        onMore = onMore
      )
    }
  }

  @Composable
  private fun HifzShelfEntryRow(
    entry: HifzEntry,
    weakCount: Int,
    now: Long,
    palette: HifzPalette,
    useDark: Boolean,
    showDeadlines: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    onOpen: (HifzEntry) -> Unit,
    onMore: (HifzEntry) -> Unit
  ) {
    val context = LocalContext.current
    val rowDensity = rowDensityState.value
    val cardColor = MaterialTheme.colorScheme.surfaceContainerLow
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    val spineColor = palette.colorFor(entry.strengthBucket())
    val subtitle = remember(entry.id, entry.targetType, entry.start, entry.end, entry.startPage, entry.endPage, entry.title, weakCount) {
      formatCompactSubtitle(context, entry, weakCount)
    }
    val deadline = remember(entry.id, entry.status, entry.nextReviewAt, showDeadlines, now) {
      if (showDeadlines) formatCompactDeadline(context, entry, now) else null
    }

    val containerModifier = when {
      isFirst && isLast -> Modifier
        .fillMaxWidth()
        .padding(bottom = 12.dp)
        .background(cardColor, SINGLE_CARD_SHAPE)
        .border(1.dp, borderColor, SINGLE_CARD_SHAPE)

      !isFirst && !isLast -> Modifier
        .fillMaxWidth()
        .background(cardColor)
        .drawWithContent {
          drawContent()
          val strokePx = 1.dp.toPx()
          val half = strokePx / 2f
          drawLine(borderColor, Offset(half, 0f), Offset(half, size.height), strokePx)
          drawLine(borderColor, Offset(size.width - half, 0f), Offset(size.width - half, size.height), strokePx)
        }

      else -> {
        val shape = if (isFirst) TOP_CARD_SHAPE else BOTTOM_CARD_SHAPE
        Modifier
          .fillMaxWidth()
          .padding(bottom = if (isLast) 12.dp else 0.dp)
          .clip(shape)
          .background(cardColor)
          .drawWithContent {
            drawContent()
            val strokePx = 1.dp.toPx()
            val half = strokePx / 2f
            val radiusPx = 16.dp.toPx()
            val top = if (isFirst) half else -(radiusPx + strokePx)
            val bottom = if (isLast) size.height - half else size.height + radiusPx + strokePx
            drawRoundRect(
              color = borderColor,
              topLeft = Offset(half, top),
              size = Size(size.width - strokePx, bottom - top),
              cornerRadius = CornerRadius(radiusPx, radiusPx),
              style = Stroke(width = strokePx)
            )
          }
      }
    }

    Column(modifier = containerModifier) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .defaultMinSize(minHeight = rowDensity.rowMinHeightDp.dp)
          .combinedClickable(
            onClick = { onOpen(entry) },
            onLongClick = { onMore(entry) }
          )
          .padding(
            start = 13.dp,
            end = 14.dp,
            top = rowDensity.composeVerticalPaddingDp.dp,
            bottom = rowDensity.composeVerticalPaddingDp.dp
          ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
      ) {
        // 4dp vertical left spine encoding memorization state (matches Collections)
        Box(
          modifier = Modifier
            .width(4.dp)
            .height(rowDensity.spineHeightDp.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(spineColor)
        )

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
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            fontSize = rowDensity.subtitleSp.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        if (showDeadlines) {
          if (deadline != null) {
            when (deadline.urgency) {
              DeadlineUrgency.OVERDUE,
              DeadlineUrgency.TODAY -> {
                val accent = if (deadline.urgency == DeadlineUrgency.OVERDUE) {
                  palette.needsWork
                } else {
                  palette.hesitated
                }
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = accent.copy(alpha = if (useDark) 0.20f else 0.13f)
                ) {
                  Text(
                    text = deadline.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                  )
                }
              }

              DeadlineUrgency.UPCOMING -> {
                Text(
                  text = deadline.label,
                  style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Medium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1
                )
              }
            }
          } else {
            Box(
              modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(palette.learning.copy(alpha = 0.55f))
            )
          }
        }
      }

      if (!isLast) {
        HorizontalDivider(
          color = dividerColor,
          modifier = Modifier.padding(horizontal = 14.dp)
        )
      }
    }
  }

  @Composable
  private fun HifzOptionsSheet(
    deadlinesEnabled: Boolean,
    onToggleDeadlines: (Boolean) -> Unit,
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
          .padding(bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Text(
          text = stringResource(R.string.hifz_options_title),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold
        )
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Switch) { onToggleDeadlines(!deadlinesEnabled) }
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
              Text(
                text = stringResource(R.string.hifz_deadlines_title),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = stringResource(R.string.hifz_deadlines_summary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Switch(
              checked = deadlinesEnabled,
              onCheckedChange = onToggleDeadlines
            )
          }
        }
      }
    }
  }

  @Composable
  private fun EntryActionsSheet(
    entry: HifzEntry,
    scopeSummary: String,
    spineColor: Color,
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
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Box(
            modifier = Modifier
              .width(4.dp)
              .height(34.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(spineColor)
          )
          Column(modifier = Modifier.weight(1f)) {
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
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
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
    private val SINGLE_CARD_SHAPE = RoundedCornerShape(16.dp)
    private val TOP_CARD_SHAPE = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    private val BOTTOM_CARD_SHAPE = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)

    fun newInstance(): HifzFragment = HifzFragment()
  }
}
