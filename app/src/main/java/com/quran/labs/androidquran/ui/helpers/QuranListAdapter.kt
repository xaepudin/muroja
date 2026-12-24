package com.quran.labs.androidquran.ui.helpers

import android.content.Context
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.util.SparseBooleanArray
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewStub
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.util.set
import androidx.core.util.size
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.quran.data.model.bookmark.Tag
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.ui.core.CollectionNames
import com.quran.labs.androidquran.data.ListRowDensity
import com.quran.labs.androidquran.ui.QuranActivity
import com.quran.labs.androidquran.ui.util.TypefaceManager
import com.quran.labs.androidquran.util.QuranSettings
import com.quran.labs.androidquran.util.QuranUtils
import com.quran.labs.androidquran.view.JuzView
import com.quran.labs.androidquran.view.TagsViewGroup
import java.text.SimpleDateFormat
import java.util.Date

class QuranListAdapter(
  private val context: Context,
  private val recyclerView: RecyclerView,
  private var elements: Array<QuranRow>,
  private val isEditable: Boolean
) : RecyclerView.Adapter<RecyclerView.ViewHolder>(),
  View.OnClickListener, View.OnLongClickListener {

  private val inflater = LayoutInflater.from(context)
  private val checkedState = SparseBooleanArray()
  private val locale = QuranUtils.getCurrentLocale()
  private val displayDensity = context.resources.displayMetrics.density
  private val meQuranTypeface by lazy { TypefaceManager.getMeQuranTypeface(context) }
  private val uthmaniTypeface by lazy { TypefaceManager.getUthmaniTypeface(context) }
  private val defaultTitleTypeface: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
  private val accentNavyGoldColor = ContextCompat.getColor(context, R.color.accent_navy_gold)
  private val suraDetailsColor = ContextCompat.getColor(context, R.color.sura_details_color)
  private val juzDrawableCache = HashMap<String, JuzView>()
  private var cachedMinHeightPx = 0
  private var cachedVerticalPaddingPx = 0
  private var cachedBadgeSizePx = 0
  var rowDensity: ListRowDensity = ListRowDensity.fromKey(QuranSettings.getInstance(context).listRowDensity)
    set(value) {
      if (field != value) {
        field = value
        updateDensityMetrics(value)
        notifyDataSetChanged()
      }
    }
  private val emptyColorAlpha =
    ResourcesCompat.getFloat(context.resources, R.dimen.empty_highlight_alpha)
  private var tagMap: Map<String, Tag> = emptyMap()
  private var showTags = false
  private var showDate = false

  private var touchListener: QuranTouchListener? = null

  init {
    updateDensityMetrics(rowDensity)
  }

  private fun updateDensityMetrics(density: ListRowDensity) {
    cachedMinHeightPx = (density.rowMinHeightDp * displayDensity).toInt()
    cachedVerticalPaddingPx = (density.xmlVerticalPaddingDp * displayDensity).toInt()
    cachedBadgeSizePx = (density.badgeSizeDp * displayDensity).toInt()
  }

  override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
    return when (viewType) {
      VIEW_TYPE_HEADER ->
        HeaderHolder(inflater.inflate(R.layout.index_header_row, parent, false))

      VIEW_TYPE_COLLECTION_HEADER ->
        CollectionHeaderHolder(
          inflater.inflate(R.layout.index_collection_header_row, parent, false)
        )

      VIEW_TYPE_HIGHLIGHT_COLOR ->
        HighlightColorHolder(
          inflater.inflate(R.layout.index_highlight_color_row, parent, false)
        )

      VIEW_TYPE_COLLECTIONS_HEADER ->
        CollectionsHeaderHolder(inflater.inflate(R.layout.item_collections_header, parent, false))

      VIEW_TYPE_COLLECTION ->
        CollectionHolder(inflater.inflate(R.layout.item_collection, parent, false))

      VIEW_TYPE_COMPACT_TAG ->
        CompactTagHolder(inflater.inflate(R.layout.item_tag_row, parent, false))

      VIEW_TYPE_TADABBUR_NOTES ->
        TadabburNotesHolder(inflater.inflate(R.layout.item_tadabbur_notes_row, parent, false))

      VIEW_TYPE_STARTER_PACK_CARD ->
        StarterPackHolder(inflater.inflate(R.layout.item_starter_pack_card, parent, false))

      else -> ViewHolder(inflater.inflate(R.layout.index_sura_row, parent, false))
    }
  }

  override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
    holder.itemView.tag = position
    when (getItemViewType(position)) {
      VIEW_TYPE_HEADER -> bindHeader(holder as HeaderHolder, position)
      VIEW_TYPE_COLLECTION_HEADER -> bindCollectionHeader(holder as CollectionHeaderHolder, position)
      VIEW_TYPE_HIGHLIGHT_COLOR -> bindHighlightColor(holder as HighlightColorHolder, position)
      VIEW_TYPE_COLLECTIONS_HEADER -> bindCollectionsHeader(holder as CollectionsHeaderHolder, position)
      VIEW_TYPE_COLLECTION -> bindCollection(holder as CollectionHolder, position)
      VIEW_TYPE_COMPACT_TAG -> bindCompactTag(holder as CompactTagHolder, position)
      VIEW_TYPE_TADABBUR_NOTES -> bindTadabburNotes(holder as TadabburNotesHolder, position)
      VIEW_TYPE_STARTER_PACK_CARD -> bindStarterPack(holder as StarterPackHolder)
      else -> bindRow(holder as HeaderHolder, position)
    }
  }

  override fun getItemCount(): Int = elements.size

  override fun getItemId(position: Int): Long = position.toLong()

  override fun getItemViewType(position: Int): Int {
    val element = elements[position]
    return when {
      element.isStarterPackCard -> VIEW_TYPE_STARTER_PACK_CARD
      element.isTadabburNotes -> VIEW_TYPE_TADABBUR_NOTES
      element.isCollectionsHeader -> VIEW_TYPE_COLLECTIONS_HEADER
      element.isCollection -> VIEW_TYPE_COLLECTION
      element.isBookmarkHeader && !element.isCollapsible -> VIEW_TYPE_COMPACT_TAG
      element.isReadingBookmarksHeader || element.isRecentHeader || element.isTagsHeader ||
        element.isBookmarkHeader || element.isHighlightsHeader || element.isNotesHeader -> VIEW_TYPE_COLLECTION_HEADER
      element.isHeader -> VIEW_TYPE_HEADER
      element.isHighlightColor -> VIEW_TYPE_HIGHLIGHT_COLOR
      else -> VIEW_TYPE_ROW
    }
  }

  override fun onClick(v: View) {
    val position = adapterPosition(v)
    if (position != RecyclerView.NO_POSITION) {
      val element = elements[position]
      if (touchListener == null) {
        (context as QuranActivity).jumpTo(element)
      } else {
        touchListener?.onClick(element, position)
      }
    }
  }

  override fun onLongClick(v: View): Boolean {
    touchListener?.let { listener ->
      val position = adapterPosition(v)
      if (position != RecyclerView.NO_POSITION) {
        return listener.onLongClick(elements[position], position)
      }
    }
    return false
  }

  // the position in this adapter, which can sit behind a header in a ConcatAdapter
  private fun adapterPosition(v: View): Int =
    recyclerView.findContainingViewHolder(v)?.bindingAdapterPosition ?: RecyclerView.NO_POSITION

  fun setElements(elements: Array<QuranRow>) {
    this.elements = elements
    notifyDataSetChanged()
  }

  fun isItemChecked(position: Int): Boolean = checkedState[position]

  fun setItemChecked(position: Int, checked: Boolean) {
    checkedState[position] = checked
    notifyItemChanged(position)
  }

  fun uncheckAll() {
    checkedState.clear()
    notifyDataSetChanged()
  }

  fun getCheckedItems(): List<QuranRow> {
    val result = ArrayList<QuranRow>()
    val count = checkedState.size
    val elements = itemCount
    for (i in 0 until count) {
      val key = checkedState.keyAt(i)
      // TODO: figure out why sometimes elements > key
      if (checkedState[key] && elements > key) {
        result.add(getQuranRow(key))
      }
    }
    return result
  }

  fun setQuranTouchListener(listener: QuranTouchListener) {
    touchListener = listener
  }

  fun setElements(elements: Array<QuranRow>, tagMap: Map<String, Tag>) {
    this.elements = elements
    this.tagMap = tagMap
  }

  fun getTag(tagId: String): Tag? = tagMap[tagId]

  fun setShowTags(showTags: Boolean) {
    this.showTags = showTags
  }

  fun setShowDate(showDate: Boolean) {
    this.showDate = showDate
  }

  private fun getQuranRow(position: Int): QuranRow = elements[position]

  private fun dp(value: Int): Int =
    (value * context.resources.displayMetrics.density).toInt()

  private fun bindRow(vh: HeaderHolder, position: Int) {
    val holder = vh as ViewHolder
    val item = elements[position]
    val density = rowDensity
    bindHeader(holder, position)

    with(holder) {
      if (boundDensity != density) {
        boundDensity = density
        if (itemView.minimumHeight != cachedMinHeightPx) {
          itemView.minimumHeight = cachedMinHeightPx
        }
        (title.parent as? ViewGroup)?.let { textCol ->
          val lp = textCol.layoutParams as? ViewGroup.MarginLayoutParams
          if (lp != null && (lp.topMargin != cachedVerticalPaddingPx || lp.bottomMargin != cachedVerticalPaddingPx)) {
            lp.topMargin = cachedVerticalPaddingPx
            lp.bottomMargin = cachedVerticalPaddingPx
            textCol.layoutParams = lp
          }
        }
        if (number.layoutParams.width != cachedBadgeSizePx || number.layoutParams.height != cachedBadgeSizePx) {
          number.layoutParams = number.layoutParams.apply {
            width = cachedBadgeSizePx
            height = cachedBadgeSizePx
          }
        }
        if (image.layoutParams.width != cachedBadgeSizePx || image.layoutParams.height != cachedBadgeSizePx) {
          image.layoutParams = image.layoutParams.apply {
            width = cachedBadgeSizePx
            height = cachedBadgeSizePx
          }
        }
        number.setTextSize(TypedValue.COMPLEX_UNIT_SP, density.badgeTextSp)
        metadata.setTextSize(TypedValue.COMPLEX_UNIT_SP, density.subtitleSp)
        pageNumber.setTextSize(TypedValue.COMPLEX_UNIT_SP, density.subtitleSp)
      }

      number.text = QuranUtils.getLocalizedNumber(item.sura)
      metadata.visibility = View.VISIBLE
      metadata.text = item.metadata
      hideTags()
      image.contentDescription = item.imageContentDescription


      when {
        item.juzType != null -> {
          val desiredTypeface = if (item.isUthmaniText) meQuranTypeface else defaultTitleTypeface
          if (title.typeface !== desiredTypeface) {
            title.typeface = desiredTypeface
          }
          if (boundTitleTextSizeSp != density.juzArabicSp) {
            boundTitleTextSizeSp = density.juzArabicSp
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, density.juzArabicSp)
          }
          if (!title.includeFontPadding) {
            title.includeFontPadding = true
          }
          val cacheKey = "${item.juzType}:${item.juzOverlayText.orEmpty()}"
          val juzDrawable = juzDrawableCache.getOrPut(cacheKey) {
            JuzView(context, item.juzType, item.juzOverlayText)
          }
          image.setImageDrawable(juzDrawable)
          image.visibility = View.VISIBLE
          number.visibility = View.GONE
        }
        item.imageResource == null -> {
          val desiredTypeface = if (item.isUthmaniText) uthmaniTypeface else defaultTitleTypeface
          if (title.typeface !== desiredTypeface) {
            title.typeface = desiredTypeface
          }
          if (boundTitleTextSizeSp != density.titleSp) {
            boundTitleTextSizeSp = density.titleSp
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, density.titleSp)
          }
          number.visibility = View.VISIBLE
          image.visibility = View.GONE
        }
        else -> {
          val desiredTypeface = if (item.isUthmaniText) uthmaniTypeface else defaultTitleTypeface
          if (title.typeface !== desiredTypeface) {
            title.typeface = desiredTypeface
          }
          if (boundTitleTextSizeSp != density.titleSp) {
            boundTitleTextSizeSp = density.titleSp
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, density.titleSp)
          }
          image.setImageResource(item.imageResource)
          if (item.imageFilterColorResource == null) {
            image.colorFilter = null
          } else {
            image.setColorFilter(
              ContextCompat.getColor(context, item.imageFilterColorResource), PorterDuff.Mode.SRC_ATOP
            )
          }

          if (showDate && !item.isReadingBookmark) {
            val date = SimpleDateFormat("MMM dd, HH:mm", locale)
              .format(Date(item.dateAddedInMillis))
            holder.metadata.text = buildString {
              append(item.metadata)
              append(" - ")
              append(date)
            }
          }

          image.visibility = View.VISIBLE
          number.visibility = View.GONE

          val tagList = ArrayList<Tag>()
          val bookmark = item.bookmark
          if (bookmark != null && bookmark.tags.isNotEmpty() && showTags) {
            for (i in bookmark.tags.indices) {
              val tagId = bookmark.tags[i]
              val tag = tagMap[tagId]
              tag?.let { tagList.add(it.copy(name = CollectionNames.displayName(context, it))) }
            }
          }

          if (tagList.isEmpty()) {
            hideTags()
          } else {
            val tagsView = requireTagsView()
            tagsView.setTags(tagList)
            tagsView.visibility = View.VISIBLE
          }
        }
      }
    }
  }

  private fun bindTadabburNotes(holder: TadabburNotesHolder, position: Int) {
    val item = elements[position]
    holder.title.text = item.text ?: context.getString(R.string.ayah_notes_title)
    val count = item.itemCount ?: 0
    holder.subtitle.text = if (count > 0) {
      context.resources.getQuantityString(R.plurals.ayah_notes_count, count, count)
    } else {
      context.getString(R.string.ayah_notes_banner_empty)
    }
    holder.itemView.setOnClickListener(this)
    holder.itemView.setOnLongClickListener(null)
    holder.itemView.isLongClickable = false
  }

  private fun bindStarterPack(holder: StarterPackHolder) {
    holder.importDuasButton.setOnClickListener { touchListener?.onImportStarterDuas() }
    holder.importHifzButton.setOnClickListener { touchListener?.onImportStarterHifz() }
    holder.itemView.setOnClickListener(null)
    holder.itemView.setOnLongClickListener(null)
    holder.itemView.isLongClickable = false
  }

  private fun bindHeader(holder: HeaderHolder, pos: Int) {
    val item = elements[pos]
    holder.title.text = item.text
    val trailingNumber = item.itemCount ?: item.page
    val isClickableJuzHeader = item.isHeader && item.page > 0 && item.itemCount == null
    if (holder.headerChevron != null) {
      if (holder.boundClickableJuzHeader != isClickableJuzHeader) {
        holder.boundClickableJuzHeader = isClickableJuzHeader
        if (isClickableJuzHeader) {
          holder.view.setBackgroundResource(R.drawable.juz_header_background)
          holder.title.setTextColor(accentNavyGoldColor)
          holder.title.isAllCaps = false
          holder.headerChevron.visibility = View.VISIBLE
        } else {
          holder.view.background = null
          holder.title.setTextColor(suraDetailsColor)
          holder.title.isAllCaps = true
          holder.headerChevron.visibility = View.GONE
        }
      }
      if (isClickableJuzHeader) {
        holder.pageNumber.visibility = View.VISIBLE
        holder.pageNumber.text = QuranUtils.getLocalizedNumber(item.page)
      } else {
        if (trailingNumber == 0) {
          holder.pageNumber.visibility = View.GONE
        } else {
          holder.pageNumber.visibility = View.VISIBLE
          holder.pageNumber.text = QuranUtils.getLocalizedNumber(trailingNumber)
        }
      }
      holder.setChecked(isItemChecked(pos))
      holder.setEnabled(isClickableJuzHeader && isEnabled(pos))
      return
    }
    if (trailingNumber == 0) {
      holder.pageNumber.visibility = View.GONE
    } else {
      holder.pageNumber.visibility = View.VISIBLE
      holder.pageNumber.text = QuranUtils.getLocalizedNumber(trailingNumber)
    }
    holder.setChecked(isItemChecked(pos))
    holder.setEnabled(isEnabled(pos))
  }

  private fun bindCollectionsHeader(holder: CollectionsHeaderHolder, pos: Int) {
    val element = elements[pos]
    if (element.isCollapsible) {
      holder.expand.visibility = View.VISIBLE
      holder.expand.setImageResource(
        if (element.isCollapsed) R.drawable.ic_expand_more_24 else R.drawable.ic_expand_less_24
      )
      holder.expand.contentDescription = context.getString(
        if (element.isCollapsed) R.string.expand_collection else R.string.collapse_collection
      )
      holder.itemView.setOnClickListener { touchListener?.onClick(element, pos) }
    } else {
      holder.expand.visibility = View.GONE
      holder.itemView.setOnClickListener(null)
      holder.itemView.isClickable = false
    }
    holder.add.setOnClickListener { touchListener?.onCreateCollection() }
  }

  private fun bindCompactTag(holder: CompactTagHolder, pos: Int) {
    val element = elements[pos]
    holder.name.text = element.text
    holder.count.text = QuranUtils.getLocalizedNumber(element.itemCount ?: 0)
    holder.itemView.setOnClickListener { touchListener?.onClick(element, pos) }
  }

  private fun bindCollection(holder: CollectionHolder, pos: Int) {
    val element = elements[pos]
    holder.name.text = element.text
    val colorRes = element.imageFilterColorResource
    if (colorRes != null) {
      val resolved = ContextCompat.getColor(context, colorRes)
      val opaque = android.graphics.Color.rgb(
        android.graphics.Color.red(resolved),
        android.graphics.Color.green(resolved),
        android.graphics.Color.blue(resolved)
      )
      holder.badge.background = android.graphics.drawable.GradientDrawable().apply {
        shape = android.graphics.drawable.GradientDrawable.OVAL
        setColor(opaque)
      }
      holder.badge.setColorFilter(android.graphics.Color.argb(190, 0, 0, 0))
    } else {
      holder.badge.setBackgroundResource(R.drawable.collection_badge_background)
      holder.badge.setColorFilter(ContextCompat.getColor(context, R.color.accent_navy_gold))
    }
    val count = element.itemCount ?: 0
    holder.count.text = context.resources.getQuantityString(
      R.plurals.collection_entry_count,
      count,
      count
    )
    val note = element.metadata
    if (!note.isNullOrBlank()) {
      holder.note.visibility = View.VISIBLE
      holder.note.text = note
    } else {
      holder.note.visibility = View.GONE
      holder.note.text = null
    }
    if (count > 0) {
      holder.readButton.visibility = View.VISIBLE
      holder.readButton.setOnClickListener { touchListener?.onReadCollection(element.collectionId) }
    } else {
      holder.readButton.visibility = View.GONE
      holder.readButton.setOnClickListener(null)
    }
    holder.itemView.setOnClickListener { touchListener?.onClick(element, pos) }
    holder.itemView.setOnLongClickListener { touchListener?.onLongClick(element, pos) ?: false }
  }

  private fun bindCollectionHeader(holder: CollectionHeaderHolder, pos: Int) {
    val item = elements[pos]
    holder.title.text = item.text

    val itemCount = item.itemCount
    if (itemCount == null) {
      holder.pageNumber.visibility = View.GONE
    } else {
      holder.pageNumber.visibility = View.VISIBLE
      holder.pageNumber.text = QuranUtils.getLocalizedNumber(itemCount)
    }

    if (item.isCollapsible) {
      holder.expandIcon.visibility = View.VISIBLE
      holder.expandIcon.setImageResource(
        if (item.isCollapsed) R.drawable.ic_expand_more_24 else R.drawable.ic_expand_less_24
      )
      holder.expandIcon.contentDescription = context.getString(
        if (item.isCollapsed) R.string.expand_collection else R.string.collapse_collection
      )
    } else {
      holder.expandIcon.visibility = View.GONE
    }

    val isNotes = item.isNotesHeader
    holder.openIcon.visibility = if (item.tagId != null || isNotes) View.VISIBLE else View.GONE
    holder.openIcon.isClickable = !isNotes
    holder.openIcon.isFocusable = !isNotes
    holder.openIcon.importantForAccessibility =
      if (isNotes) View.IMPORTANT_FOR_ACCESSIBILITY_NO else View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
    ViewCompat.setScreenReaderFocusable(holder.itemView, isNotes)
    holder.setChecked(isItemChecked(pos))
    val clickableHeader = item.isCollapsible || item.tagId != null || isNotes
    val rowEnabled = clickableHeader && isEnabled(pos)
    holder.setEnabled(rowEnabled, allowLongClick = isEditable && rowEnabled && !isNotes)
  }

  private fun bindHighlightColor(holder: HighlightColorHolder, pos: Int) {
    val item = elements[pos]
    holder.title.text = item.text

    val count = item.itemCount ?: 0
    holder.pageNumber.visibility = View.VISIBLE
    holder.pageNumber.text = QuranUtils.getLocalizedNumber(count)

    item.imageFilterColorResource?.let { colorResource ->
      holder.swatch.setColorFilter(
        ContextCompat.getColor(context, colorResource), PorterDuff.Mode.SRC_ATOP
      )
    }

    // a color with nothing in it stays in the list, but dims rather than shouting
    val alpha = if (count == 0) emptyColorAlpha else 1f
    holder.swatch.alpha = alpha
    holder.title.alpha = alpha
    holder.pageNumber.alpha = alpha

    holder.setChecked(isItemChecked(pos))
    holder.setEnabled(isEnabled(pos))
  }

  private fun isEnabled(position: Int): Boolean {
    val selected = elements[position]
    return !isEditable ||                     // anything in surahs or juzs
        selected.isBookmark ||                // actual bookmarks
        selected.isReadingBookmark ||         // reading bookmarks
        selected.rowType == QuranRow.NONE ||  // the actual "current page"
        selected.isNotesHeader ||
        selected.isHighlightsHeader ||        // the collapsible highlights header
        selected.isHighlightColor ||          // the five highlight colors
        selected.isHighlightedAyah ||         // a highlighted ayah inside a color's screen
        selected.isReadingBookmarksHeader ||   // the collapsible reading bookmarks header
        selected.isTagsHeader ||               // the collapsible tags header
        selected.isRecentHeader ||             // the collapsible recent pages header
        selected.isCollectionsHeader ||        // the collapsible collections header
        selected.isBookmarkHeader             // tags
  }

  open inner class HeaderHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    val view: View = itemView
    val title: TextView = itemView.findViewById(R.id.title)
    val pageNumber: TextView = itemView.findViewById(R.id.pageNumber)
    val headerChevron: ImageView? = itemView.findViewById(R.id.header_chevron)
    var boundClickableJuzHeader: Boolean? = null
    private var boundEnabled: Boolean? = null
    private var boundLongClickable: Boolean? = null

    fun setEnabled(enabled: Boolean, allowLongClick: Boolean = isEditable && enabled) {
      if (boundEnabled != enabled) {
        boundEnabled = enabled
        view.isEnabled = true
        itemView.setOnClickListener(
          if (enabled) this@QuranListAdapter else null
        )
      }
      if (boundLongClickable != allowLongClick) {
        boundLongClickable = allowLongClick
        itemView.setOnLongClickListener(
          if (allowLongClick) this@QuranListAdapter else null
        )
        itemView.isLongClickable = allowLongClick
      }
    }

    fun setChecked(checked: Boolean) {
      if (view.isActivated != checked) {
        view.isActivated = checked
      }
    }
  }

  private inner class ViewHolder(itemView: View) : HeaderHolder(itemView) {
    val defaultTitleTypeface = title.typeface
    val metadata: TextView = itemView.findViewById(R.id.metadata)
    val number: TextView = itemView.findViewById(R.id.suraNumber)
    val image: ImageView = itemView.findViewById(R.id.rowIcon)
    private val tagsStub: ViewStub? = itemView.findViewById(R.id.tags_stub)
    private var tagsView: TagsViewGroup? = itemView.findViewById(R.id.tags)
    val date: TextView? = itemView.findViewById(R.id.show_date)
    var boundDensity: ListRowDensity? = null
    var boundTitleTextSizeSp: Float = -1f

    fun hideTags() {
      tagsView?.visibility = View.GONE
    }

    fun requireTagsView(): TagsViewGroup {
      tagsView?.let { return it }
      val inflated = (tagsStub?.inflate() as? TagsViewGroup)
        ?: itemView.findViewById(R.id.tags)
      tagsView = inflated
      return inflated
    }
  }

  private inner class CollectionHeaderHolder(itemView: View) : HeaderHolder(itemView) {
    val expandIcon: ImageView = itemView.findViewById(R.id.expandIcon)
    val openIcon: ImageView = itemView.findViewById<ImageView>(R.id.openIcon).also { icon ->
      icon.setOnClickListener {
        val position = itemView.tag as? Int ?: RecyclerView.NO_POSITION
        if (position != RecyclerView.NO_POSITION) {
          touchListener?.onOpenClicked(elements[position], position)
        }
      }
    }
  }

  private inner class CollectionsHeaderHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    val add: View = itemView.findViewById(R.id.collections_header_add)
    val expand: ImageView = itemView.findViewById(R.id.collections_header_expand)
  }

  private inner class CollectionHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    val badge: ImageView = itemView.findViewById(R.id.collection_badge)
    val name: TextView = itemView.findViewById(R.id.collection_name)
    val count: TextView = itemView.findViewById(R.id.collection_count)
    val note: TextView = itemView.findViewById(R.id.collection_note)
    val readButton: View = itemView.findViewById(R.id.collection_read_button)
  }

  private inner class CompactTagHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    val name: TextView = itemView.findViewById(R.id.tag_name)
    val count: TextView = itemView.findViewById(R.id.tag_count)
  }

  private inner class TadabburNotesHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    val title: TextView = itemView.findViewById(R.id.tadabbur_notes_title)
    val subtitle: TextView = itemView.findViewById(R.id.tadabbur_notes_subtitle)
  }

  private inner class StarterPackHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    val importDuasButton: View = itemView.findViewById(R.id.starter_pack_import_duas)
    val importHifzButton: View = itemView.findViewById(R.id.starter_pack_import_hifz)
  }

  private inner class HighlightColorHolder(itemView: View) : HeaderHolder(itemView) {
    val swatch: ImageView = itemView.findViewById(R.id.rowIcon)
  }

  interface QuranTouchListener {
    fun onClick(row: QuranRow, position: Int)
    fun onLongClick(row: QuranRow, position: Int): Boolean
    fun onOpenClicked(row: QuranRow, position: Int) = Unit
    fun onCreateCollection() = Unit
    fun onReadCollection(collectionId: Long) = Unit
    fun onImportStarterDuas() = Unit
    fun onImportStarterHifz() = Unit
  }

  private companion object {
    private const val VIEW_TYPE_HEADER = 0
    private const val VIEW_TYPE_ROW = 1
    private const val VIEW_TYPE_COLLECTION_HEADER = 2
    private const val VIEW_TYPE_HIGHLIGHT_COLOR = 3
    private const val VIEW_TYPE_COLLECTIONS_HEADER = 4
    private const val VIEW_TYPE_COLLECTION = 5
    private const val VIEW_TYPE_COMPACT_TAG = 6
    private const val VIEW_TYPE_TADABBUR_NOTES = 7
    private const val VIEW_TYPE_STARTER_PACK_CARD = 8
  }
}
