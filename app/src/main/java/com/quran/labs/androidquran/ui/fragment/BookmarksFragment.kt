@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.quran.labs.androidquran.ui.fragment

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.quran.data.core.QuranInfo
import com.quran.data.dao.BookmarkSortOrder
import com.quran.data.dao.BookmarksDao
import com.quran.data.dao.ReadingBookmarksDao
import com.quran.data.model.bookmark.EmptyReadingBookmark
import com.quran.data.model.bookmark.ReadingBookmark
import com.quran.data.model.bookmark.Tag
import com.quran.data.model.collection.OldPageBookmarksCollection
import com.quran.labs.androidquran.QuranApplication
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.ui.core.CollectionNames
import com.quran.labs.androidquran.common.ui.core.HighlightColors
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.labs.androidquran.dao.bookmark.BookmarkRawResult
import com.quran.labs.androidquran.data.ListRowDensity
import com.quran.labs.androidquran.model.bookmark.LegacyBookmarksMigrator
import com.quran.labs.androidquran.model.collection.StarterPacks
import com.quran.labs.androidquran.model.collection.UnifiedCollectionMigrator
import com.quran.labs.androidquran.presenter.bookmark.BookmarkPresenter
import com.quran.labs.androidquran.presenter.bookmark.BookmarkView
import com.quran.labs.androidquran.presenter.bookmark.BookmarksContextualModePresenter
import com.quran.labs.androidquran.ui.BookmarkListActivity
import com.quran.labs.androidquran.ui.QuranActivity
import com.quran.labs.androidquran.ui.collection.CollectionComposeSheets
import com.quran.labs.androidquran.ui.collection.CollectionDialogs
import com.quran.labs.androidquran.ui.collection.CollectionReadingActivity
import com.quran.labs.androidquran.ui.collection.CollectionSharing
import com.quran.labs.androidquran.ui.collection.CollectionToHifz
import com.quran.labs.androidquran.ui.helpers.BookmarkUIConverter
import com.quran.labs.androidquran.ui.helpers.QuranListAdapter.QuranTouchListener
import com.quran.labs.androidquran.ui.helpers.QuranRow
import com.quran.labs.androidquran.ui.helpers.QuranRowFactory
import com.quran.labs.androidquran.ui.notes.AyahNotesActivity
import com.quran.labs.androidquran.util.QuranSettings
import com.quran.mobile.collection.AyahCollectionDao
import com.quran.mobile.collection.AyahNoteDao
import com.quran.mobile.collection.HifzEntryDao
import com.quran.mobile.collection.model.AyahCollection
import com.quran.mobile.feature.sync.QuranSyncManager
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Option 1 · Unified Library Shelf for the Collections Tab.
 *
 * Surfaces previously hidden collection features directly on the tab:
 * - Visible `Packs` (curated starter library) & `Import` pills in header
 * - `Pinned & Daily Wird` horizontal shelf for 1-tap access
 * - Calm `My library` collection rows with direct `Read` action & clean action sheet on long-press
 * - Preserves `Tadabbur Notes` and `Reading Bookmarks` cleanly below
 */
class BookmarksFragment : Fragment(), QuranTouchListener, BookmarkView {

  private val readingBookmarkRowsState = mutableStateOf<List<QuranRow>>(emptyList())
  private val oldPageBookmarksState = mutableStateOf<Tag?>(null)
  private val rowDensityState = mutableStateOf(ListRowDensity.STANDARD)

  @Immutable
  private data class CollectionsDataSnapshot(
    val collections: List<AyahCollection>,
    val pinnedCollections: List<AyahCollection>,
    val tadabburNoteCount: Int,
    val placedReadingBookmarks: List<ReadingBookmark>
  )

  @Inject lateinit var bookmarkPresenter: BookmarkPresenter
  @Inject lateinit var bookmarksContextualModePresenter: BookmarksContextualModePresenter
  @Inject lateinit var bookmarkUIConverter: BookmarkUIConverter
  @Inject lateinit var readingBookmarksDao: ReadingBookmarksDao
  @Inject lateinit var bookmarksDao: BookmarksDao
  @Inject lateinit var quranRowFactory: QuranRowFactory
  @Inject lateinit var legacyBookmarksMigrator: LegacyBookmarksMigrator
  @Inject lateinit var syncManager: QuranSyncManager
  @Inject lateinit var collectionDao: AyahCollectionDao
  @Inject lateinit var hifzEntryDao: HifzEntryDao
  @Inject lateinit var ayahNoteDao: AyahNoteDao
  @Inject lateinit var quranInfo: QuranInfo
  @Inject lateinit var unifiedCollectionMigrator: UnifiedCollectionMigrator
  @Inject lateinit var quranSettings: QuranSettings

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
          CollectionsLibraryContent()
        }
      }
    }
  }

  override fun onNewRawData(rawItems: BookmarkRawResult) {
    val ctx = context ?: return
    val items = bookmarkUIConverter.convertToUIResult(ctx, rawItems)
    oldPageBookmarksState.value = bookmarkPresenter.oldPageBookmarksToExplain(rawItems)
    readingBookmarkRowsState.value = items.rows.filter { it.isReadingBookmark }
  }

  @Composable
  private fun CollectionsLibraryContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val useDark = isSystemInDarkTheme()

    val snapshotFlow = remember {
      combine(
        collectionDao.collectionsFlow(),
        ayahNoteDao.noteCountFlow(),
        readingBookmarksDao.readingBookmarksFlow()
      ) { collections, noteCount, rawBookmarks ->
        CollectionsDataSnapshot(
          collections = collections,
          pinnedCollections = collections.filter { it.pinned },
          tadabburNoteCount = noteCount,
          placedReadingBookmarks = rawBookmarks
            .filterNot { it is EmptyReadingBookmark }
            .sortedBy { it.slot }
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
    val collections = loaded.collections
    val pinnedCollections = loaded.pinnedCollections
    val tadabburNoteCount = loaded.tadabburNoteCount
    val readingBookmarks = remember(loaded.placedReadingBookmarks, readingBookmarkRowsState.value) {
      if (loaded.placedReadingBookmarks.isNotEmpty()) {
        loaded.placedReadingBookmarks.map { quranRowFactory.fromReadingBookmark(context, it) }
      } else {
        readingBookmarkRowsState.value
      }
    }
    val oldPageTag = oldPageBookmarksState.value
    val rowDensity = rowDensityState.value
    val migrationFailure by legacyBookmarksMigrator.failure
      .collectAsStateWithLifecycle(minActiveState = Lifecycle.State.STARTED)
    val migrationRetrying by legacyBookmarksMigrator.isRetrying
      .collectAsStateWithLifecycle(minActiveState = Lifecycle.State.STARTED)

    LaunchedEffect(Unit) {
      if (!quranSettings.shouldShowOldPageBookmarksCard()) return@LaunchedEffect
      val legacyTag = withContext(Dispatchers.IO) {
        val candidate = bookmarksDao.tags()
          .firstOrNull { !it.isSystem && OldPageBookmarksCollection.matches(it.name) }
          ?: return@withContext null
        val hasAyahs = bookmarksDao.bookmarks(BookmarkSortOrder.SORT_LOCATION)
          .any { candidate.id in it.tags }
        candidate.takeIf { hasAyahs }
      }
      if (legacyTag != null) {
        oldPageBookmarksState.value = legacyTag
      }
    }

    var actionSheetCollection by remember { mutableStateOf<AyahCollection?>(null) }

    val emerald = if (useDark) Color(0xFF38C28F) else Color(0xFF187A59)
    val amber = if (useDark) Color(0xFFE2A03F) else Color(0xFFC47D1A)

    fun openCollection(collection: AyahCollection, startOnEntries: Boolean = false) {
      val openEntries = startOnEntries || collection.entryCount <= 0
      startActivity(
        CollectionReadingActivity.intent(
          context = context,
          collectionId = collection.id,
          initialTab = if (openEntries) CollectionReadingActivity.TAB_ENTRIES else CollectionReadingActivity.TAB_READ
        )
      )
    }

    fun openStarterPacks() {
      val act = activity ?: return
      CollectionComposeSheets.showStarterPackLibrarySheet(act) { pack ->
        scope.launch {
          val count = StarterPacks.importCollectionPack(act, collectionDao, pack)
          Toast.makeText(
            act,
            act.getString(R.string.collection_import_success, act.getString(pack.nameRes), count),
            Toast.LENGTH_SHORT
          ).show()
        }
      }
    }

    Box(
      modifier = Modifier.fillMaxSize()
    ) {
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
        // Optional migration notices
        migrationFailure?.let { failure ->
          item(key = "migration_notice") {
            Box(modifier = Modifier.padding(bottom = 16.dp)) {
              BookmarkMigrationNotice(
                failure = failure,
                retrying = migrationRetrying,
                onRetry = { (activity as? QuranActivity)?.retryBookmarkMigration(failure) },
                onDismiss = { legacyBookmarksMigrator.dismiss(failure) }
              )
            }
          }
        }

        if (oldPageTag != null) {
          item(key = "old_page_bookmarks") {
            Box(modifier = Modifier.padding(bottom = 16.dp)) {
              OldPageBookmarksCard(
                onOpen = {
                  val tag = oldPageBookmarksState.value ?: return@OldPageBookmarksCard
                  bookmarkPresenter.dismissOldPageBookmarksCard()
                  oldPageBookmarksState.value = null
                  val name = CollectionNames.displayName(context, tag)
                  startActivity(BookmarkListActivity.collectionIntent(context, tag.id, name))
                },
                onDismiss = {
                  bookmarkPresenter.dismissOldPageBookmarksCard()
                  oldPageBookmarksState.value = null
                }
              )
            }
          }
        }

        // 1. Calm Library Header with visible Starter Packs & Import pills
        item(key = "collections_header") {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.collections_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = pluralStringResource(
                  R.plurals.collections_count_summary,
                  collections.size,
                  collections.size
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }

            Surface(
              shape = RoundedCornerShape(999.dp),
              color = emerald.copy(alpha = if (useDark) 0.18f else 0.12f),
              border = BorderStroke(1.dp, emerald.copy(alpha = 0.36f)),
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable(role = Role.Button, onClick = ::openStarterPacks)
            ) {
              Text(
                text = "✦ ${stringResource(R.string.collection_packs_short)}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = emerald,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
              )
            }
          }
        }

        // 2. Pinned Horizontal Shelf
        if (pinnedCollections.isNotEmpty()) {
          item(key = "pinned_shelf") {
            Column(
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.padding(bottom = 16.dp)
            ) {
              ShelfKicker(stringResource(R.string.collection_shelf_pinned))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(items = pinnedCollections, key = { "pin_${it.id}" }) { col ->
                  val swatch = col.color?.let { HighlightColors[it].color } ?: emerald
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier
                      .width(168.dp)
                      .clip(RoundedCornerShape(14.dp))
                      .combinedClickable(
                        onClick = { openCollection(col) },
                        onLongClick = { actionSheetCollection = col }
                      )
                  ) {
                    Column(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                      verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                      ) {
                        Box(
                          modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(swatch)
                        )
                        Text(
                          text = pluralStringResource(
                            R.plurals.collection_entry_count,
                            col.entryCount,
                            col.entryCount
                          ),
                          style = MaterialTheme.typography.labelSmall,
                          fontSize = 10.5.sp,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1
                        )
                      }
                      Text(
                        text = col.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // 3. Tadabbur Notes Card
        item(key = "tadabbur_notes_card") {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 16.dp)
              .clip(RoundedCornerShape(16.dp))
              .clickable(role = Role.Button) {
                startActivity(AyahNotesActivity.intent(context))
              }
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = rowDensity.rowMinHeightDp.dp)
                .padding(
                  horizontal = 14.dp,
                  vertical = rowDensity.composeVerticalPaddingDp.dp
                ),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(rowDensity.badgeSizeDp.dp)
                  .clip(CircleShape)
                  .background(amber.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = QuranIcons.Notes,
                  contentDescription = null,
                  tint = amber,
                  modifier = Modifier.size(18.dp)
                )
              }
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
              ) {
                Text(
                  text = stringResource(R.string.ayah_notes_title),
                  style = MaterialTheme.typography.bodyMedium,
                  fontSize = rowDensity.titleSp.sp,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = pluralStringResource(R.plurals.ayah_notes_count, tadabburNoteCount, tadabburNoteCount),
                  style = MaterialTheme.typography.bodySmall,
                  fontSize = rowDensity.subtitleSp.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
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

        // 4. My Library (All Collections) or Clean Empty State
        if (collections.isEmpty()) {
          item(key = "collections_library_empty") {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 20.dp, vertical = 22.dp)
              ) {
                Icon(
                  imageVector = QuranIcons.CollectionsBookmark,
                  contentDescription = null,
                  tint = emerald,
                  modifier = Modifier.size(32.dp)
                )
                Text(
                  text = stringResource(R.string.collections_empty_title),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  textAlign = TextAlign.Center
                )
                Text(
                  text = stringResource(R.string.collections_empty_subtitle),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Button(
                    onClick = { onCreateCollection() },
                    shape = RoundedCornerShape(10.dp)
                  ) {
                    Text(stringResource(R.string.collection_create))
                  }
                  OutlinedButton(
                    onClick = ::openStarterPacks,
                    shape = RoundedCornerShape(10.dp)
                  ) {
                    Text("✦ ${stringResource(R.string.collection_packs_short)}")
                  }
                }
              }
            }
          }
        } else {
          item(key = "collections_library_header", contentType = "shelf_kicker") {
            Box(modifier = Modifier.padding(bottom = 8.dp)) {
              ShelfKicker(stringResource(R.string.collection_shelf_library))
            }
          }
          itemsIndexed(
            items = collections,
            key = { _, col -> "col_${col.id}" },
            contentType = { _, _ -> "collection_row" }
          ) { idx, col ->
            val isFirst = idx == 0
            val isLast = idx == collections.lastIndex
            val swatch = col.color?.let { HighlightColors[it].color } ?: emerald
            val countText = pluralStringResource(
              R.plurals.collection_entry_count,
              col.entryCount,
              col.entryCount
            )
            val subtitle = if (col.note.isNotBlank()) "$countText · ${col.note}" else countText

            GroupedCardRowItem(
              isFirst = isFirst,
              isLast = isLast,
              bottomSpacing = 16.dp
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .defaultMinSize(minHeight = rowDensity.rowMinHeightDp.dp)
                  .combinedClickable(
                    onClick = { openCollection(col) },
                    onLongClick = { actionSheetCollection = col }
                  )
                  .padding(
                    start = 13.dp,
                    end = 10.dp,
                    top = rowDensity.composeVerticalPaddingDp.dp,
                    bottom = rowDensity.composeVerticalPaddingDp.dp
                  ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
              ) {
                Box(
                  modifier = Modifier
                    .width(4.dp)
                    .height(rowDensity.spineHeightDp.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(swatch)
                )
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                  Text(
                    text = col.name,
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
                if (col.entryCount > 0) {
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = emerald.copy(alpha = if (useDark) 0.18f else 0.11f),
                    modifier = Modifier
                      .clip(RoundedCornerShape(999.dp))
                      .clickable(role = Role.Button) { openCollection(col, startOnEntries = false) }
                  ) {
                    Text(
                      text = stringResource(R.string.collection_tab_read),
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = emerald,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                  }
                } else {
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

        // 5. Reading Bookmarks Section (Preserved!)
        if (readingBookmarks.isNotEmpty()) {
          item(key = "reading_bookmarks_header", contentType = "shelf_kicker") {
            Box(modifier = Modifier.padding(bottom = 8.dp)) {
              ShelfKicker(stringResource(R.string.reading_bookmarks))
            }
          }
          itemsIndexed(
            items = readingBookmarks,
            key = { idx, row -> "rb_${row.readingBookmarkType}_${row.page}_$idx" },
            contentType = { _, _ -> "reading_bookmark_row" }
          ) { idx, row ->
            val isFirst = idx == 0
            val isLast = idx == readingBookmarks.lastIndex
            val bookmarkTint = row.imageFilterColorResource?.let { colorResource(it) } ?: emerald
            val bookmarkIconRes = row.imageResource ?: R.drawable.ic_bookmark_filled_24
            GroupedCardRowItem(
              isFirst = isFirst,
              isLast = isLast,
              bottomSpacing = 16.dp
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .defaultMinSize(minHeight = rowDensity.rowMinHeightDp.dp)
                  .clickable {
                    (activity as? QuranActivity)?.jumpTo(row)
                  }
                  .padding(
                    horizontal = 14.dp,
                    vertical = rowDensity.composeVerticalPaddingDp.dp
                  ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
              ) {
                Icon(
                  painter = painterResource(bookmarkIconRes),
                  contentDescription = row.imageContentDescription,
                  tint = bookmarkTint,
                  modifier = Modifier.size(20.dp)
                )
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                  Text(
                    text = row.text,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = rowDensity.titleSp.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  val meta = row.metadata
                  if (!meta.isNullOrBlank()) {
                    Text(
                      text = meta,
                      style = MaterialTheme.typography.bodySmall,
                      fontSize = rowDensity.subtitleSp.sp,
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
        }
      }

      // Clean round '+' FAB
      FloatingActionButton(
        onClick = { onCreateCollection() },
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
          contentDescription = stringResource(R.string.collection_create),
          modifier = Modifier.size(24.dp)
        )
      }
    }

    // Shared Collection Actions Sheet (on long-press, zero PopupLayout leaks)
    actionSheetCollection?.let { col ->
      val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
      ModalBottomSheet(
        onDismissRequest = { actionSheetCollection = null },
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
            text = col.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = pluralStringResource(R.plurals.collection_entry_count, col.entryCount, col.entryCount),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Spacer(modifier = Modifier.height(4.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
              onClick = {
                actionSheetCollection = null
                openCollection(col, startOnEntries = false)
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f)
            ) {
              Text(stringResource(R.string.collection_tab_read))
            }
            OutlinedButton(
              onClick = {
                actionSheetCollection = null
                openCollection(col, startOnEntries = true)
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f)
            ) {
              Text(stringResource(R.string.collection_tab_entries))
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
              onClick = {
                actionSheetCollection = null
                scope.launch { collectionDao.setPinned(col.id, !col.pinned) }
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f)
            ) {
              Text(stringResource(if (col.pinned) R.string.collection_unpin_top else R.string.collection_pin_top))
            }
            OutlinedButton(
              onClick = {
                actionSheetCollection = null
                activity?.let { act ->
                  CollectionToHifz.addCollection(act, quranInfo, collectionDao, hifzEntryDao, col)
                }
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f)
            ) {
              Text(stringResource(R.string.collection_action_to_hifz))
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
              onClick = {
                actionSheetCollection = null
                activity?.let { act -> CollectionDialogs.showRenameCollection(act, collectionDao, col) }
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f)
            ) {
              Text(stringResource(R.string.collection_action_settings))
            }
            OutlinedButton(
              onClick = {
                actionSheetCollection = null
                activity?.let { act -> CollectionDialogs.showDeleteCollection(act, collectionDao, col) }
              },
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
              modifier = Modifier.weight(1f)
            ) {
              Text(
                text = stringResource(R.string.collection_delete),
                color = MaterialTheme.colorScheme.error
              )
            }
          }
        }
      }
    }
  }

  @Composable
  private fun GroupedCardRowItem(
    isFirst: Boolean,
    isLast: Boolean,
    bottomSpacing: androidx.compose.ui.unit.Dp,
    content: @Composable () -> Unit
  ) {
    val cardColor = MaterialTheme.colorScheme.surfaceContainerLow
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    val containerModifier = when {
      isFirst && isLast -> Modifier
        .fillMaxWidth()
        .padding(bottom = bottomSpacing)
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
          .padding(bottom = if (isLast) bottomSpacing else 0.dp)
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
      content()
      if (!isLast) {
        HorizontalDivider(
          color = dividerColor,
          modifier = Modifier.padding(horizontal = 14.dp)
        )
      }
    }
  }

  @Composable
  private fun ShelfKicker(text: String) {
    Text(
      text = text.uppercase(),
      style = MaterialTheme.typography.labelSmall,
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 0.6.sp,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
  }

  // QuranTouchListener & BookmarksContextualModePresenter compatibility hooks
  override fun onCreateCollection() {
    activity?.let { CollectionDialogs.showCreateCollection(it, collectionDao) }
  }

  override fun onReadCollection(collectionId: Long) {
    startActivity(CollectionReadingActivity.intent(requireContext(), collectionId))
  }

  override fun onImportStarterDuas() {
    val ctx = context ?: return
    lifecycleScope.launch {
      val added = StarterPacks.importStarterDuasCollection(ctx, collectionDao)
      val count = if (added > 0) added else StarterPacks.QURANIC_DUAS.size
      Toast.makeText(ctx, ctx.getString(R.string.starter_duas_imported, count), Toast.LENGTH_SHORT).show()
    }
  }

  override fun onImportStarterHifz() {
    val ctx = context ?: return
    lifecycleScope.launch {
      val count = StarterPacks.importStarterHifzTargets(ctx, quranInfo, hifzEntryDao)
      Toast.makeText(ctx, ctx.getString(R.string.starter_hifz_imported, count), Toast.LENGTH_SHORT).show()
    }
  }

  override fun onClick(row: QuranRow, position: Int) {
    (activity as? QuranActivity)?.jumpTo(row)
  }

  override fun onLongClick(row: QuranRow, position: Int): Boolean = false

  fun prepareContextualMenu(menu: Menu) = Unit

  fun onContextualActionClicked(itemId: Int): Boolean = false

  fun onCloseContextualActionMenu() = Unit

  companion object {
    private val SINGLE_CARD_SHAPE = RoundedCornerShape(16.dp)
    private val TOP_CARD_SHAPE = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    private val BOTTOM_CARD_SHAPE = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)

    fun newInstance(): BookmarksFragment = BookmarksFragment()
  }
}
