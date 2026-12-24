package com.quran.labs.androidquran.ui.collection

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.widget.PopupMenu
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.quran.data.core.QuranInfo
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.data.QuranDisplayData
import com.quran.labs.androidquran.util.QuranUtils
import com.quran.mobile.collection.model.AyahCollectionEntry

class CollectionEntriesAdapter(
  private val quranInfo: QuranInfo,
  private val quranDisplayData: QuranDisplayData,
  private val onClick: (AyahCollectionEntry) -> Unit,
  private val onOpenInReader: ((AyahCollectionEntry) -> Unit)? = null,
  private val onAddToHifz: (AyahCollectionEntry) -> Unit,
  private val onRename: (AyahCollectionEntry) -> Unit,
  private val onEditRange: (AyahCollectionEntry) -> Unit,
  private val onDelete: (AyahCollectionEntry) -> Unit,
  private val onStartDrag: (RecyclerView.ViewHolder) -> Unit
) : RecyclerView.Adapter<CollectionEntriesAdapter.ViewHolder>() {

  private val items = ArrayList<AyahCollectionEntry>()
  private var arabicPreviews: Map<Long, String> = emptyMap()
  private var cachedMeQuranTypeface: android.graphics.Typeface? = null

  fun updateArabicPreviews(previews: Map<Long, String>) {
    arabicPreviews = previews
    if (items.isNotEmpty()) {
      notifyItemRangeChanged(0, items.size)
    }
  }

  var reorderMode: Boolean = false
    set(value) {
      if (field != value) {
        field = value
        if (items.isNotEmpty()) {
          notifyItemRangeChanged(0, items.size, PAYLOAD_REORDER_MODE)
        }
      }
    }

  init {
    setHasStableIds(true)
  }

  fun submitList(entries: List<AyahCollectionEntry>) {
    val oldItems = ArrayList(items)
    val diff = DiffUtil.calculateDiff(EntryDiffCallback(oldItems, entries))
    items.clear()
    items.addAll(entries)
    diff.dispatchUpdatesTo(this)
  }

  fun getEntryAt(position: Int): AyahCollectionEntry? = items.getOrNull(position)

  fun moveItem(from: Int, to: Int) {
    if (from < 0 || to < 0 || from >= items.size || to >= items.size || from == to) {
      return
    }
    val item = items.removeAt(from)
    items.add(to, item)
    notifyItemMoved(from, to)
  }

  /** Refreshes displayed index numbers on all visible rows without recreating holders. */
  fun refreshPositionNumbers() {
    if (items.isNotEmpty()) {
      notifyItemRangeChanged(0, items.size, PAYLOAD_POSITION)
    }
  }

  fun currentIds(): List<Long> = items.map { it.id }

  override fun getItemId(position: Int): Long = items[position].id

  @SuppressLint("ClickableViewAccessibility")
  override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
    val view = LayoutInflater.from(parent.context)
      .inflate(R.layout.item_collection_entry, parent, false)
    val holder = ViewHolder(view)
    holder.dragHandle.setOnTouchListener { _, event ->
      if (reorderMode && event.actionMasked == MotionEvent.ACTION_DOWN) {
        onStartDrag(holder)
      }
      false
    }
    holder.itemView.setOnClickListener {
      if (!reorderMode) {
        val pos = holder.bindingAdapterPosition
        if (pos != RecyclerView.NO_POSITION) {
          onClick(items[pos])
        }
      }
    }
    holder.options.setOnClickListener { anchor ->
      val pos = holder.bindingAdapterPosition
      if (pos == RecyclerView.NO_POSITION) return@setOnClickListener
      val entry = items[pos]
      PopupMenu(anchor.context, anchor).apply {
        inflate(R.menu.collection_entry_menu)
        setOnMenuItemClickListener { item ->
          when (item.itemId) {
            R.id.action_open_entry -> {
              (onOpenInReader ?: onClick)(entry)
              true
            }

            R.id.action_add_entry_to_hifz -> {
              onAddToHifz(entry)
              true
            }

            R.id.action_rename_entry -> {
              onRename(entry)
              true
            }

            R.id.action_edit_entry_range -> {
              onEditRange(entry)
              true
            }

            R.id.action_delete_entry -> {
              onDelete(entry)
              true
            }

            else -> false
          }
        }
        show()
      }
    }
    return holder
  }

  override fun onBindViewHolder(holder: ViewHolder, position: Int, payloads: MutableList<Any>) {
    if (payloads.isNotEmpty()) {
      if (payloads.contains(PAYLOAD_POSITION)) {
        holder.number.text = QuranUtils.getLocalizedNumber(position + 1)
      }
      if (payloads.contains(PAYLOAD_REORDER_MODE)) {
        bindReorderControls(holder)
      }
      return
    }
    onBindViewHolder(holder, position)
  }

  private fun bindReorderControls(holder: ViewHolder) {
    holder.dragHandle.visibility = if (reorderMode) View.VISIBLE else View.GONE
    holder.options.visibility = if (reorderMode) View.GONE else View.VISIBLE
  }

  override fun onBindViewHolder(holder: ViewHolder, position: Int) {
    val entry = items[position]
    val context = holder.itemView.context
    holder.number.text = QuranUtils.getLocalizedNumber(position + 1)
    holder.name.text = entry.name
    holder.range.text = collectionRangeLabel(
      context,
      quranDisplayData,
      entry.start,
      entry.end
    )
    val previewText = arabicPreviews[entry.id]
    if (!previewText.isNullOrBlank()) {
      holder.arabicPreview.visibility = View.VISIBLE
      val tf = cachedMeQuranTypeface ?: com.quran.labs.androidquran.ui.util.TypefaceManager
        .getMeQuranTypeface(context)
        .also { cachedMeQuranTypeface = it }
      if (holder.arabicPreview.typeface !== tf) {
        holder.arabicPreview.typeface = tf
      }
      holder.arabicPreview.text = previewText
    } else {
      holder.arabicPreview.visibility = View.GONE
      holder.arabicPreview.text = null
    }
    if (entry.note.isNotBlank()) {
      holder.note.visibility = View.VISIBLE
      holder.note.text = entry.note
    } else {
      holder.note.visibility = View.GONE
      holder.note.text = null
    }
    val ayahCount = CollectionDialogs.countAyahsInRange(
      quranInfo,
      entry.startSura,
      entry.startAyah,
      entry.endSura,
      entry.endAyah
    )
    val baseCount = context.resources.getQuantityString(
      R.plurals.collection_ayah_count,
      ayahCount,
      ayahCount
    )
    holder.ayahCount.text = baseCount

    bindReorderControls(holder)
  }

  override fun getItemCount(): Int = items.size

  private class EntryDiffCallback(
    private val oldList: List<AyahCollectionEntry>,
    private val newList: List<AyahCollectionEntry>
  ) : DiffUtil.Callback() {
    override fun getOldListSize(): Int = oldList.size
    override fun getNewListSize(): Int = newList.size

    override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
      return oldList[oldItemPosition].id == newList[newItemPosition].id
    }

    override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
      return oldList[oldItemPosition] == newList[newItemPosition] &&
        oldItemPosition == newItemPosition
    }
  }

  class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    val number: TextView = itemView.findViewById(R.id.entry_number)
    val name: TextView = itemView.findViewById(R.id.entry_name)
    val range: TextView = itemView.findViewById(R.id.entry_range)
    val arabicPreview: TextView = itemView.findViewById(R.id.entry_arabic_preview)
    val note: TextView = itemView.findViewById(R.id.entry_note)
    val ayahCount: TextView = itemView.findViewById(R.id.entry_ayah_count)
    val dragHandle: ImageView = itemView.findViewById(R.id.drag_handle)
    val options: ImageButton = itemView.findViewById(R.id.entry_options)
  }

  private companion object {
    const val PAYLOAD_POSITION = "position"
    const val PAYLOAD_REORDER_MODE = "reorder_mode"
  }
}
