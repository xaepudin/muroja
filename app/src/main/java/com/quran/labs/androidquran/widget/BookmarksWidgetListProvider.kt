package com.quran.labs.androidquran.widget

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService.RemoteViewsFactory
import androidx.core.content.ContextCompat
import com.quran.data.dao.BookmarkSortOrder
import com.quran.data.dao.BookmarksDao
import com.quran.labs.androidquran.QuranApplication
import com.quran.labs.androidquran.QuranDataActivity
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.model.bookmark.LegacyBookmarksMigrator
import com.quran.labs.androidquran.ui.PagerActivity
import com.quran.labs.androidquran.ui.helpers.QuranRow
import com.quran.labs.androidquran.ui.helpers.QuranRowFactory
import com.quran.labs.androidquran.ui.message
import com.quran.labs.androidquran.ui.titleRes
import com.quran.mobile.collection.AyahCollectionDao
import com.quran.mobile.collection.model.AyahCollection
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/**
 * [RemoteViewsFactory] implementation responsible for providing Muroja's Collections and Bookmarks
 * to be displayed in [BookmarksWidget].
 */
class BookmarksWidgetListProvider(private val context: Context) : RemoteViewsFactory {

  private class Data(val items: List<WidgetItem>, val failure: LegacyBookmarksMigrator.Failure?)
  private var data: Data? = null

  @Inject
  lateinit var quranRowFactoryProvider: () -> QuranRowFactory

  @Inject
  lateinit var bookmarksDao: BookmarksDao

  @Inject
  lateinit var collectionDao: AyahCollectionDao

  @Inject
  lateinit var legacyBookmarksMigrator: LegacyBookmarksMigrator

  init {
    (context.applicationContext as QuranApplication).applicationComponent.inject(this)
  }

  // loaded lazily, since the factory is created on the main thread
  @Synchronized
  private fun load(refresh: Boolean = false): Data {
    if (!refresh) data?.let { return it }
    return runBlocking(Dispatchers.IO) {
      val appContext = context.applicationContext
      legacyBookmarksMigrator.migrateIfNeeded()
      val collections = collectionDao.collections().filter { it.entryCount > 0 }
      val bookmarksList = bookmarksDao.bookmarks(BookmarkSortOrder.SORT_LOCATION)
      val factory = quranRowFactoryProvider()
      val items = ArrayList<WidgetItem>(collections.size + bookmarksList.size)
      collections.forEach { items.add(WidgetItem.CollectionItem(it)) }
      bookmarksList.forEach { items.add(WidgetItem.BookmarkItem(factory.fromBookmark(appContext, it))) }
      Data(items, legacyBookmarksMigrator.failure.value)
    }.also { data = it }
  }

  override fun onCreate() = Unit
  override fun onDestroy() = Unit

  override fun onDataSetChanged() {
    load(refresh = true)
  }

  override fun getCount() = load().run { items.size + if (failure != null) 1 else 0 }

  override fun getItemId(position: Int) = position.toLong()

  override fun hasStableIds() = false

  override fun getViewAt(position: Int): RemoteViews {
    val snapshot = load()
    val failure = snapshot.failure
    val item = snapshot.items.getOrNull(if (failure != null) position - 1 else position)
    if (item == null) {
      // the host can ask for a stale position once the note goes away
      return RemoteViews(context.packageName, R.layout.bookmark_migration_pending).apply {
        if (failure == null || position != 0) {
          setViewVisibility(R.id.migration_pending, View.GONE)
        } else {
          setTextViewText(R.id.migration_pending_title, context.getString(failure.titleRes))
          setTextViewText(R.id.migration_pending_message, failure.message(context.resources))
        }
      }
    }
    val remoteView = RemoteViews(context.packageName, R.layout.bookmarks_widget_list_row)
    when (item) {
      is WidgetItem.CollectionItem -> {
        val collection = item.collection
        remoteView.setTextViewText(R.id.sura_title, collection.name)
        val countLabel = context.resources.getQuantityString(
          R.plurals.collection_entry_count,
          collection.entryCount,
          collection.entryCount
        )
        val meta = if (collection.note.isNotBlank()) {
          "$countLabel · ${collection.note}"
        } else {
          countLabel
        }
        remoteView.setTextViewText(R.id.sura_meta_data, meta)
        remoteView.setImageViewResource(R.id.widget_favorite_icon, R.drawable.ic_collection_24)
        val tint = ContextCompat.getColor(context, R.color.accent_navy_gold)
        remoteView.setInt(R.id.widget_favorite_icon, "setColorFilter", tint)
        val fillInIntent = Intent().apply {
          putExtra(QuranDataActivity.EXTRA_COLLECTION_ID, collection.id)
        }
        remoteView.setOnClickFillInIntent(R.id.widget_item, fillInIntent)
      }

      is WidgetItem.BookmarkItem -> {
        val row = item.row
        remoteView.setTextViewText(R.id.sura_title, row.text)
        remoteView.setTextViewText(R.id.sura_meta_data, row.metadata)
        remoteView.setImageViewResource(R.id.widget_favorite_icon, row.imageResource)
        if (row.imageFilterColorResource == null) {
          // If a color filter isn't set, then sometimes the color filter of bookmarks can crossover into each other
          remoteView.setInt(R.id.widget_favorite_icon, "setColorFilter", Color.WHITE)
        } else {
          val imageFilterColor = ContextCompat.getColor(context, row.imageFilterColorResource)
          remoteView.setInt(R.id.widget_favorite_icon, "setColorFilter", imageFilterColor)
        }
        val fillInIntent = Intent().apply {
          putExtras(Bundle().apply {
            putInt("page", row.bookmark.page)
            putExtra(PagerActivity.EXTRA_HIGHLIGHT_SURA, row.bookmark.sura)
            putExtra(PagerActivity.EXTRA_HIGHLIGHT_AYAH, row.bookmark.ayah)
          })
        }
        remoteView.setOnClickFillInIntent(R.id.widget_item, fillInIntent)
      }
    }
    return remoteView
  }

  override fun getLoadingView() = null

  override fun getViewTypeCount() = 2

  private sealed interface WidgetItem {
    data class CollectionItem(val collection: AyahCollection) : WidgetItem
    data class BookmarkItem(val row: QuranRow) : WidgetItem
  }
}
