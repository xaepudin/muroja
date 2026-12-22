package com.quran.labs.androidquran.ui.collection

import android.view.LayoutInflater
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.quran.data.core.QuranInfo
import com.quran.data.model.SuraAyah
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.ayahsearch.LafziSearchRepository
import com.quran.labs.androidquran.data.QuranDisplayData
import com.quran.mobile.collection.AyahCollectionDao
import com.quran.mobile.collection.model.AyahCollection
import com.quran.mobile.collection.model.AyahCollectionEntry
import kotlinx.coroutines.launch

/**
 * Shared entry points for creating, editing, deleting, and adding ranges to collections.
 * Backed by modern Compose Material 3 bottom sheets in [CollectionComposeSheets].
 */
object CollectionDialogs {

  fun showCreateCollection(
    activity: FragmentActivity,
    dao: AyahCollectionDao,
    onCreated: (AyahCollection) -> Unit = {}
  ) {
    CollectionComposeSheets.showEditCollectionSheet(
      activity = activity,
      title = activity.getString(R.string.collection_new),
      positiveLabel = activity.getString(R.string.collection_create),
      initialName = "",
      initialNote = "",
      initialColor = null,
      initialShowOnPage = false,
      initialPinned = false,
      initialIsWird = false
    ) { name, note, color, showOnPage, pinned, isWird ->
      activity.lifecycleScope.launch {
        val id = dao.createCollection(
          name = name,
          note = note,
          color = color,
          showOnPage = showOnPage,
          pinned = pinned,
          isWird = isWird
        )
        onCreated(
          AyahCollection(
            id = id,
            name = name,
            entryCount = 0,
            note = note,
            color = color,
            showOnPage = color != null && showOnPage,
            pinned = pinned,
            isWird = isWird
          )
        )
      }
    }
  }

  fun showRenameCollection(
    activity: FragmentActivity,
    dao: AyahCollectionDao,
    collection: AyahCollection,
    onRenamed: () -> Unit = {}
  ) {
    CollectionComposeSheets.showEditCollectionSheet(
      activity = activity,
      title = activity.getString(R.string.collection_edit),
      positiveLabel = activity.getString(R.string.collection_save),
      initialName = collection.name,
      initialNote = collection.note,
      initialColor = collection.color,
      initialShowOnPage = collection.showOnPage,
      initialPinned = collection.pinned,
      initialIsWird = collection.isWird
    ) { name, note, color, showOnPage, pinned, isWird ->
      activity.lifecycleScope.launch {
        dao.updateCollection(
          collectionId = collection.id,
          name = name,
          note = note,
          color = color,
          showOnPage = showOnPage,
          pinned = pinned,
          isWird = isWird
        )
        onRenamed()
      }
    }
  }

  fun showDeleteCollection(
    activity: FragmentActivity,
    dao: AyahCollectionDao,
    collection: AyahCollection,
    onDeleted: () -> Unit = {}
  ) {
    AlertDialog.Builder(activity)
      .setTitle(R.string.collection_delete)
      .setMessage(activity.getString(R.string.collection_delete_message, collection.name))
      .setPositiveButton(R.string.delete) { _, _ ->
        activity.lifecycleScope.launch {
          dao.deleteCollection(collection.id)
          onDeleted()
        }
      }
      .setNegativeButton(android.R.string.cancel, null)
      .show()
  }

  fun showRenameEntry(
    activity: FragmentActivity,
    dao: AyahCollectionDao,
    entry: AyahCollectionEntry,
    onRenamed: () -> Unit = {}
  ) {
    showNameAndNoteDialog(
      activity = activity,
      titleRes = R.string.collection_entry_edit,
      nameHintRes = R.string.collection_entry_name,
      noteHintRes = R.string.collection_entry_note_hint,
      initialName = entry.name,
      initialNote = entry.note,
      positiveRes = R.string.collection_save,
      requiredRes = R.string.collection_entry_name_required
    ) { name, note ->
      activity.lifecycleScope.launch {
        dao.updateEntryDetails(entry.id, name, note, entry.targetCount)
        onRenamed()
      }
    }
  }

  fun showDeleteEntry(
    activity: FragmentActivity,
    dao: AyahCollectionDao,
    entry: AyahCollectionEntry,
    onDeleted: () -> Unit = {}
  ) {
    AlertDialog.Builder(activity)
      .setTitle(R.string.collection_entry_delete)
      .setMessage(activity.getString(R.string.collection_entry_delete_message, entry.name))
      .setPositiveButton(R.string.delete) { _, _ ->
        activity.lifecycleScope.launch {
          dao.deleteEntry(entry.id)
          onDeleted()
        }
      }
      .setNegativeButton(android.R.string.cancel, null)
      .show()
  }

  /**
   * Opens the modern Compose Surah & Ayah range picker sheet with optional live Arabic preview.
   */
  fun showRangeEntryDialog(
    activity: FragmentActivity,
    dao: AyahCollectionDao,
    quranInfo: QuranInfo,
    quranDisplayData: QuranDisplayData,
    collectionId: Long,
    existingEntry: AyahCollectionEntry? = null,
    lafziSearchRepository: LafziSearchRepository? = null,
    showWirdCount: Boolean = false,
    onSaved: () -> Unit = {}
  ) {
    CollectionComposeSheets.showRangeEntrySheet(
      activity = activity,
      quranInfo = quranInfo,
      quranDisplayData = quranDisplayData,
      existingEntry = existingEntry,
      lafziSearchRepository = lafziSearchRepository,
      showWirdCount = showWirdCount
    ) { finalName, finalNote, start, end, targetCount ->
      activity.lifecycleScope.launch {
        if (existingEntry == null) {
          dao.addEntry(collectionId, finalName, start, end, finalNote, targetCount)
        } else {
          dao.updateEntryRange(existingEntry.id, finalName, start, end, finalNote, targetCount)
        }
        onSaved()
      }
    }
  }

  fun showAddToCollection(
    activity: FragmentActivity,
    dao: AyahCollectionDao,
    quranDisplayData: QuranDisplayData,
    start: SuraAyah,
    end: SuraAyah,
    onAdded: (AyahCollection) -> Unit
  ) {
    activity.lifecycleScope.launch {
      val collections = dao.collections()
      val rangeLabel = collectionRangeLabel(activity, quranDisplayData, start, end)
      CollectionComposeSheets.showAddToCollectionSheet(
        activity = activity,
        collections = collections,
        rangeLabel = rangeLabel,
        onSelectCollection = { collection, name, note ->
          activity.lifecycleScope.launch {
            dao.addEntry(collection.id, name, start, end, note)
            onAdded(collection)
          }
        },
        onCreateNew = {
          showCreateCollection(activity, dao) { created ->
            activity.lifecycleScope.launch {
              dao.addEntry(created.id, rangeLabel, start, end)
              onAdded(created)
            }
          }
        }
      )
    }
  }

  fun countAyahsInRange(
    quranInfo: QuranInfo,
    startSura: Int,
    startAyah: Int,
    endSura: Int,
    endAyah: Int
  ): Int {
    if (startSura == endSura) {
      return (endAyah - startAyah + 1).coerceAtLeast(0)
    }
    if (startSura > endSura) return 0
    var total = (quranInfo.getNumberOfAyahs(startSura) - startAyah + 1).coerceAtLeast(0)
    for (sura in startSura + 1 until endSura) {
      total += quranInfo.getNumberOfAyahs(sura)
    }
    total += endAyah.coerceAtLeast(0)
    return total
  }

  private fun showNameAndNoteDialog(
    activity: FragmentActivity,
    @StringRes titleRes: Int,
    @StringRes nameHintRes: Int,
    @StringRes noteHintRes: Int,
    initialName: String,
    initialNote: String,
    @StringRes positiveRes: Int,
    @StringRes requiredRes: Int,
    onPositive: (name: String, note: String) -> Unit
  ) {
    val view = LayoutInflater.from(activity).inflate(R.layout.dialog_collection_edit, null)
    val inputLayout = view.findViewById<TextInputLayout>(R.id.text_input_layout)
    val input = view.findViewById<TextInputEditText>(R.id.text_input)
    val noteLayout = view.findViewById<TextInputLayout>(R.id.note_input_layout)
    val noteInput = view.findViewById<TextInputEditText>(R.id.note_input)

    inputLayout.hint = activity.getString(nameHintRes)
    input.setText(initialName)
    input.setSelection(initialName.length)
    noteLayout.hint = activity.getString(noteHintRes)
    noteInput.setText(initialNote)
    noteInput.setSelection(initialNote.length)

    val dialog = AlertDialog.Builder(activity)
      .setTitle(titleRes)
      .setView(view)
      .setPositiveButton(positiveRes, null)
      .setNegativeButton(android.R.string.cancel, null)
      .create()
    dialog.setOnShowListener {
      dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
        val text = input.text?.toString()?.trim().orEmpty()
        if (text.isEmpty()) {
          inputLayout.error = activity.getString(requiredRes)
          return@setOnClickListener
        }
        val note = noteInput.text?.toString()?.trim().orEmpty()
        dialog.dismiss()
        onPositive(text, note)
      }
    }
    dialog.show()
  }
}
