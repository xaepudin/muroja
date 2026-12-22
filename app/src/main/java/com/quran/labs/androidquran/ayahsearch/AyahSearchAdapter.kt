package com.quran.labs.androidquran.ayahsearch

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.RectF
import android.text.Spannable
import android.text.SpannableString
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.text.HtmlCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.quran.data.core.QuranInfo
import com.quran.data.model.SuraAyah
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.data.HafizCoverStyle
import com.quran.labs.androidquran.data.QuranDisplayData
import com.quran.labs.androidquran.ui.collection.CollectionArabicStyle
import com.quran.labs.androidquran.ui.collection.CollectionReadingMode
import com.quran.labs.androidquran.ui.collection.MushafAyahSnippetLoader
import com.quran.labs.androidquran.ui.util.TypefaceManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class AyahSearchAdapter(
  private val context: Context,
  private val quranInfo: QuranInfo,
  private val quranDisplayData: QuranDisplayData,
  private val showPageNumber: Boolean = true,
  useUthmaniTypeface: Boolean = false,
  private val mushafSnippetLoader: MushafAyahSnippetLoader? = null,
  private val coroutineScope: CoroutineScope? = null,
  private val onResultClick: (AyahSearchResult) -> Unit,
  private val onCopyClick: ((AyahSearchResult) -> Unit)? = null,
  private val onAddToCollectionClick: ((AyahSearchResult) -> Unit)? = null,
  private val onGroupOpenClick: ((AyahSearchResult) -> Unit)? = null,
  private val onGroupPlayClick: ((Int) -> Unit)? = null,
  private val onGroupShareClick: ((Int) -> Unit)? = null,
  private val onGroupWirdTap: ((Int) -> Unit)? = null,
  private val onFootnoteTap: ((List<String>) -> Unit)? = null,
  private val onHifzProgressChanged: ((revealed: Int, total: Int) -> Unit)? = null
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

  private val items = ArrayList<AyahSearchResult>()
  private var groupHeaders: Map<Int, AyahGroupHeader> = emptyMap()
  private var rows: List<Row> = emptyList()
  private val groupRowPositions = ArrayList<Int>()
  private val expandedAyahIds = HashSet<Int>()
  private val revealedHifzAyahIds = HashSet<Int>()
  private val arabicSpanCache = HashMap<Long, CharSequence>()
  private val translationSpanCache = HashMap<Int, CharSequence>()
  private val continuousArabicCache = HashMap<Int, CharSequence>()
  private val continuousTranslationCache = HashMap<Int, CharSequence>()

  private val highlightColor =
    ContextCompat.getColor(context, R.color.ayah_search_highlight)
  private val mutedHintColor =
    ContextCompat.getColor(context, R.color.text_hint_color)
  private val metadataDefaultColor =
    ContextCompat.getColor(context, R.color.sura_details_color)
  private val metadataActiveColor =
    ContextCompat.getColor(context, R.color.accent_navy_gold)
  private val primaryTextColor =
    ContextCompat.getColor(context, R.color.text_primary)
  private val isNightMode: Boolean
    get() = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
      Configuration.UI_MODE_NIGHT_YES
  private val uthmaniTypeface by lazy { TypefaceManager.getUthmaniTypeface(context) }
  private val meQuranTypeface by lazy { TypefaceManager.getMeQuranTypeface(context) }
  private val quranTypeface
    get() = if (useUthmaniTypeface) uthmaniTypeface else meQuranTypeface

  var useUthmaniTypeface: Boolean = useUthmaniTypeface
    set(value) {
      if (field != value) {
        field = value
        arabicSpanCache.clear()
        continuousArabicCache.clear()
        if (rows.isNotEmpty()) {
          notifyItemRangeChanged(0, rows.size)
        }
      }
    }

  var showTranslation: Boolean = true
    set(value) {
      if (field != value) {
        field = value
        if (rows.isNotEmpty()) {
          notifyItemRangeChanged(0, rows.size)
        }
      }
    }

  var readingMode: CollectionReadingMode = CollectionReadingMode.CARDS
    set(value) {
      if (field != value) {
        field = value
        continuousArabicCache.clear()
        continuousTranslationCache.clear()
        applyRows(buildRows())
      }
    }

  var arabicStyle: CollectionArabicStyle = CollectionArabicStyle.ME_QURAN
    set(value) {
      if (field != value) {
        field = value
        continuousArabicCache.clear()
        continuousTranslationCache.clear()
        applyRows(buildRows())
      }
    }

  var showContinuous: Boolean
    get() = readingMode == CollectionReadingMode.CONTINUOUS
    set(value) {
      readingMode = if (value) CollectionReadingMode.CONTINUOUS else CollectionReadingMode.CARDS
    }

  /**
   * When enabled, phonetic results carry the percentage that the Lafzi scoring engine assigned to
   * them. Results without a score (for instance Arabic FTS matches) never show a percentage.
   */
  var showSimilarity: Boolean = false
    set(value) {
      if (field != value) {
        field = value
        if (rows.isNotEmpty()) {
          notifyItemRangeChanged(0, rows.size)
        }
      }
    }

  var arabicTextSizeSp: Float = DEFAULT_ARABIC_TEXT_SIZE_SP
    set(value) {
      val clamped = value.coerceIn(18f, 36f)
      if (field != clamped) {
        field = clamped
        if (rows.isNotEmpty()) {
          notifyItemRangeChanged(0, rows.size)
        }
      }
    }

  var hifzModeEnabled: Boolean = false
    set(value) {
      if (field != value) {
        field = value
        if (!value) {
          revealedHifzAyahIds.clear()
        }
        continuousArabicCache.clear()
        continuousTranslationCache.clear()
        if (rows.isNotEmpty()) {
          notifyItemRangeChanged(0, rows.size)
        }
        notifyHifzProgress()
      }
    }

  var hifzShowFirstWord: Boolean = false
    set(value) {
      if (field != value) {
        field = value
        continuousArabicCache.clear()
        if (hifzModeEnabled && rows.isNotEmpty()) {
          notifyItemRangeChanged(0, rows.size)
        }
      }
    }

  var hifzCoverStyle: HafizCoverStyle = HafizCoverStyle.SUBTLE_TINT
    set(value) {
      if (field != value) {
        field = value
        if (hifzModeEnabled && rows.isNotEmpty()) {
          notifyItemRangeChanged(0, rows.size)
        }
      }
    }

  var hifzShowAyahNumbers: Boolean = true
    set(value) {
      if (field != value) {
        field = value
        if (hifzModeEnabled && rows.isNotEmpty()) {
          notifyItemRangeChanged(0, rows.size)
        }
      }
    }

  /** Optional per-group Wird checklist state: `groupIndex -> Pair(completedCount, targetCount)`. */
  var wirdStateByGroup: Map<Int, Pair<Int, Int>> = emptyMap()
    set(value) {
      if (field != value) {
        field = value
        if (rows.isNotEmpty()) {
          notifyItemRangeChanged(0, rows.size)
        }
      }
    }

  var activePlaybackAyah: SuraAyah? = null
    set(value) {
      if (field != value) {
        val old = field
        field = value
        continuousArabicCache.clear()
        if (rows.isNotEmpty()) {
          rows.forEachIndexed { index, row ->
            val touched = when (row) {
              is Row.Continuous -> row.results.any { r ->
                (old != null && r.sura == old.sura && r.ayah == old.ayah) ||
                  (value != null && r.sura == value.sura && r.ayah == value.ayah)
              }
              is Row.Mushaf -> row.results.any { r ->
                (old != null && r.sura == old.sura && r.ayah == old.ayah) ||
                  (value != null && r.sura == value.sura && r.ayah == value.ayah)
              }
              is Row.Result -> {
                val r = row.result
                (old != null && r.sura == old.sura && r.ayah == old.ayah) ||
                  (value != null && r.sura == value.sura && r.ayah == value.ayah)
              }
              is Row.GroupHeader -> false
            }
            if (touched) {
              notifyItemChanged(index)
            }
          }
        }
      }
    }

  fun revealAllHifz() {
    if (!hifzModeEnabled) return
    items.forEach { revealedHifzAyahIds.add(it.ayahId) }
    continuousArabicCache.clear()
    continuousTranslationCache.clear()
    if (rows.isNotEmpty()) {
      notifyItemRangeChanged(0, rows.size)
    }
    notifyHifzProgress()
  }

  fun hideAllHifz() {
    if (!hifzModeEnabled) return
    revealedHifzAyahIds.clear()
    continuousArabicCache.clear()
    continuousTranslationCache.clear()
    if (rows.isNotEmpty()) {
      notifyItemRangeChanged(0, rows.size)
    }
    notifyHifzProgress()
  }

  fun positionForAyah(sura: Int, ayah: Int): Int? {
    rows.forEachIndexed { index, row ->
      when (row) {
        is Row.Result -> if (row.result.sura == sura && row.result.ayah == ayah) return index
        is Row.Continuous -> if (row.results.any { it.sura == sura && it.ayah == ayah }) return index
        is Row.Mushaf -> if (row.results.any { it.sura == sura && it.ayah == ayah }) return index
        is Row.GroupHeader -> Unit
      }
    }
    return null
  }

  private fun notifyHifzProgress() {
    onHifzProgressChanged?.invoke(revealedHifzAyahIds.size, items.size)
  }

  fun submitItems(
    results: List<AyahSearchResult>,
    groupHeaders: Map<Int, AyahGroupHeader> = emptyMap()
  ) {
    items.clear()
    items.addAll(results)
    this.groupHeaders = groupHeaders
    arabicSpanCache.clear()
    translationSpanCache.clear()
    continuousArabicCache.clear()
    continuousTranslationCache.clear()
    expandedAyahIds.clear()
    revealedHifzAyahIds.clear()
    applyRows(buildRows())
    notifyHifzProgress()
  }

  /**
   * Updates only translation fields on existing results without resetting scroll position or
   * rebuilding Arabic span caches.
   */
  fun updateTranslations(
    translations: Map<Int, String>,
    preParsed: Map<Int, CharSequence> = emptyMap()
  ) {
    if (items.isEmpty()) return
    for (i in items.indices) {
      val current = items[i]
      val raw = translations[current.ayahId] ?: current.translation
      val spanned = preParsed[current.ayahId] ?: current.translationSpanned
      if (raw != current.translation || spanned != current.translationSpanned) {
        items[i] = current.copy(translation = raw, translationSpanned = spanned)
        if (spanned != null) {
          translationSpanCache[current.ayahId] = spanned
        } else {
          translationSpanCache.remove(current.ayahId)
        }
      }
    }
    continuousTranslationCache.clear()
    applyRows(buildRows())
  }

  /**
   * Updates Arabic verse texts in-place (e.g. when switching between MeQuran and KFGQPC Hafs)
   * without resetting scroll position or translation caches.
   */
  fun updateArabicTexts(arabicTexts: Map<Int, String>) {
    if (items.isEmpty() || arabicTexts.isEmpty()) return
    var changed = false
    for (i in items.indices) {
      val current = items[i]
      val nextText = arabicTexts[current.ayahId] ?: continue
      if (nextText != current.arabicText) {
        items[i] = current.copy(arabicText = nextText)
        changed = true
      }
    }
    if (changed) {
      arabicSpanCache.clear()
      continuousArabicCache.clear()
      applyRows(buildRows())
    }
  }

  fun positionForGroup(groupIndex: Int): Int {
    return groupRowPositions.getOrElse(groupIndex) { 0 }
  }

  fun clear() {
    if (items.isEmpty()) {
      return
    }
    items.clear()
    groupHeaders = emptyMap()
    arabicSpanCache.clear()
    translationSpanCache.clear()
    continuousArabicCache.clear()
    continuousTranslationCache.clear()
    expandedAyahIds.clear()
    groupRowPositions.clear()
    val oldSize = rows.size
    rows = emptyList()
    if (oldSize > 0) {
      notifyItemRangeRemoved(0, oldSize)
    }
  }

  override fun getItemCount(): Int = rows.size

  override fun getItemViewType(position: Int): Int {
    return when (rows[position]) {
      is Row.GroupHeader -> TYPE_GROUP_HEADER
      is Row.Continuous -> TYPE_CONTINUOUS
      is Row.Mushaf -> TYPE_MUSHAF
      is Row.Result -> TYPE_RESULT
    }
  }

  override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
    val inflater = LayoutInflater.from(context)
    return when (viewType) {
      TYPE_GROUP_HEADER ->
        GroupHeaderViewHolder(
          inflater.inflate(R.layout.item_collection_reading_group_header, parent, false)
        )

      TYPE_CONTINUOUS ->
        ContinuousViewHolder(
          inflater.inflate(R.layout.item_collection_reading_continuous, parent, false)
        )

      TYPE_MUSHAF ->
        MushafViewHolder(
          inflater.inflate(R.layout.item_collection_reading_mushaf, parent, false)
        )

      else -> ViewHolder(inflater.inflate(R.layout.item_ayah_search_result, parent, false))
    }
  }

  override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
    when (val row = rows[position]) {
      is Row.Result -> if (holder is ViewHolder) bindResult(holder, row.result)
      is Row.GroupHeader -> if (holder is GroupHeaderViewHolder) bindGroupHeader(holder, row)
      is Row.Continuous -> if (holder is ContinuousViewHolder) bindContinuous(holder, row)
      is Row.Mushaf -> if (holder is MushafViewHolder) bindMushaf(holder, row)
    }
  }

  override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
    if (holder is MushafViewHolder) {
      holder.loadJob?.cancel()
      holder.loadJob = null
      holder.boundKey = null
      holder.boundSliceId = null
      holder.ayahRects = emptyMap()
      holder.lastTouchNormalizedX = -1f
      holder.lastTouchNormalizedY = -1f
    }
    super.onViewRecycled(holder)
  }

  private fun bindGroupHeader(holder: GroupHeaderViewHolder, row: Row.GroupHeader) {
    val header = row.header
    holder.name.text = header.name
    if (header.name == header.range) {
      holder.range.visibility = View.GONE
    } else {
      holder.range.visibility = View.VISIBLE
      holder.range.text = header.range
    }
    if (header.note.isNotBlank()) {
      holder.note.visibility = View.VISIBLE
      holder.note.text = header.note
    } else {
      holder.note.visibility = View.GONE
      holder.note.text = null
    }
    val playCallback = onGroupPlayClick
    if (playCallback != null) {
      holder.playEntry.visibility = View.VISIBLE
      holder.playEntry.setOnClickListener { playCallback(row.groupIndex) }
    } else {
      holder.playEntry.visibility = View.GONE
      holder.playEntry.setOnClickListener(null)
    }
    val openCallback = onGroupOpenClick
    val firstResult = row.firstResult
    if (openCallback != null && firstResult != null) {
      holder.openReader.visibility = View.VISIBLE
      holder.openReader.setOnClickListener { openCallback(firstResult) }
    } else {
      holder.openReader.visibility = View.GONE
      holder.openReader.setOnClickListener(null)
    }
  }

  private fun bindContinuous(
    holder: ContinuousViewHolder,
    row: Row.Continuous
  ) {
    val header = row.header
    val results = row.results
    if (header == null) {
      holder.groupHeader.visibility = View.GONE
    } else {
      holder.groupHeader.visibility = View.VISIBLE
      holder.groupName.text = header.name
      if (header.name == header.range) {
        holder.groupRange.visibility = View.GONE
      } else {
        holder.groupRange.visibility = View.VISIBLE
        holder.groupRange.text = header.range
      }
      if (header.note.isNotBlank()) {
        holder.groupNote.visibility = View.VISIBLE
        holder.groupNote.text = header.note
      } else {
        holder.groupNote.visibility = View.GONE
        holder.groupNote.text = null
      }
      val playCallback = onGroupPlayClick
      if (playCallback != null) {
        holder.playEntry.visibility = View.VISIBLE
        holder.playEntry.setOnClickListener { playCallback(row.groupIndex) }
      } else {
        holder.playEntry.visibility = View.GONE
        holder.playEntry.setOnClickListener(null)
      }
      bindGroupWirdPill(holder.wirdPill, row.groupIndex)
      val shareCallback = onGroupShareClick
      if (shareCallback != null) {
        holder.shareEntry?.visibility = View.VISIBLE
        holder.shareEntry?.setOnClickListener { shareCallback(row.groupIndex) }
      } else {
        holder.shareEntry?.visibility = View.GONE
        holder.shareEntry?.setOnClickListener(null)
      }
      val openHandler = onGroupOpenClick
      if (openHandler != null) {
        holder.openReader.visibility = View.VISIBLE
        holder.openReader.setOnClickListener {
          results.firstOrNull()?.let(openHandler)
        }
      } else {
        holder.openReader.visibility = View.GONE
        holder.openReader.setOnClickListener(null)
      }
    }

    val arabicText = continuousArabicCache.getOrPut(row.groupIndex) {
      buildContinuousArabic(results)
    }
    holder.arabic.typeface = quranTypeface
    holder.arabic.setTextSize(TypedValue.COMPLEX_UNIT_SP, arabicTextSizeSp)
    holder.arabic.text = arabicText

    if (!showTranslation) {
      holder.translation.visibility = View.GONE
    } else {
      val translations = continuousTranslationCache.getOrPut(row.groupIndex) {
        buildContinuousTranslations(results)
      }
      if (translations.isEmpty()) {
        holder.translation.visibility = View.GONE
        holder.translation.setOnClickListener(null)
      } else {
        holder.translation.visibility = View.VISIBLE
        holder.translation.setTextSize(TypedValue.COMPLEX_UNIT_SP, translationTextSizeSp())
        holder.translation.text = translations
        val footnotes = collectGroupFootnotes(results)
        if (footnotes.isNotEmpty() && onFootnoteTap != null) {
          holder.translation.setOnClickListener { onFootnoteTap.invoke(footnotes) }
        } else {
          holder.translation.setOnClickListener(null)
        }
      }
    }

    holder.itemView.setOnClickListener {
      if (hifzModeEnabled) {
        val nextHidden = results.firstOrNull { it.ayahId !in revealedHifzAyahIds }
        if (nextHidden != null) {
          revealedHifzAyahIds.add(nextHidden.ayahId)
        } else {
          results.forEach { revealedHifzAyahIds.remove(it.ayahId) }
        }
        continuousArabicCache.remove(row.groupIndex)
        continuousTranslationCache.remove(row.groupIndex)
        val pos = holder.bindingAdapterPosition
        if (pos != RecyclerView.NO_POSITION) {
          notifyItemChanged(pos)
        }
        notifyHifzProgress()
      } else {
        results.firstOrNull()?.let(onResultClick)
      }
    }
  }

  private fun bindMushaf(
    holder: MushafViewHolder,
    row: Row.Mushaf
  ) {
    holder.loadJob?.cancel()
    holder.loadJob = null

    val header = row.header
    val results = row.results
    val isPlayingSlice = activePlaybackAyah?.let { active ->
      results.any { it.sura == active.sura && it.ayah == active.ayah }
    } == true

    if (header == null) {
      holder.groupHeader.visibility = View.GONE
    } else {
      holder.groupHeader.visibility = View.VISIBLE
      holder.groupName.text = header.name
      holder.groupName.setTextColor(if (isPlayingSlice) metadataActiveColor else primaryTextColor)
      if (header.name == header.range) {
        holder.groupRange.visibility = View.GONE
      } else {
        holder.groupRange.visibility = View.VISIBLE
        holder.groupRange.text = header.range
      }
      if (header.note.isNotBlank()) {
        holder.groupNote.visibility = View.VISIBLE
        holder.groupNote.text = header.note
      } else {
        holder.groupNote.visibility = View.GONE
        holder.groupNote.text = null
      }
      val playCallback = onGroupPlayClick
      if (playCallback != null) {
        holder.playEntry.visibility = View.VISIBLE
        holder.playEntry.setOnClickListener { playCallback(row.groupIndex) }
      } else {
        holder.playEntry.visibility = View.GONE
        holder.playEntry.setOnClickListener(null)
      }
      bindGroupWirdPill(holder.wirdPill, row.groupIndex)
      val shareCallback = onGroupShareClick
      if (shareCallback != null) {
        holder.shareEntry?.visibility = View.VISIBLE
        holder.shareEntry?.setOnClickListener { shareCallback(row.groupIndex) }
      } else {
        holder.shareEntry?.visibility = View.GONE
        holder.shareEntry?.setOnClickListener(null)
      }
      val openHandler = onGroupOpenClick
      if (openHandler != null) {
        holder.openReader.visibility = View.VISIBLE
        holder.openReader.setOnClickListener {
          results.firstOrNull()?.let(openHandler)
        }
      } else {
        holder.openReader.visibility = View.GONE
        holder.openReader.setOnClickListener(null)
      }
    }

    if (row.isSingleAyahCard) {
      val single = results.first()
      holder.cardHeader.visibility = View.VISIBLE
      holder.cardMeta.text = if (showPageNumber) {
        context.getString(
          R.string.ayah_search_result_meta,
          single.sura,
          quranDisplayData.getSuraName(context, single.sura, false),
          single.ayah,
          row.page
        )
      } else {
        context.getString(
          R.string.ayah_search_result_meta_no_page,
          single.sura,
          quranDisplayData.getSuraName(context, single.sura, false),
          single.ayah
        )
      }
      holder.cardMeta.setTextColor(if (isPlayingSlice) metadataActiveColor else metadataDefaultColor)
      if (showSimilarity && single.relevance > 0) {
        holder.similarity.visibility = View.VISIBLE
        holder.similarity.text =
          context.getString(R.string.ayah_search_similarity, single.relevance)
        holder.similarity.contentDescription =
          context.getString(R.string.ayah_search_similarity_description, single.relevance)
        holder.similarityBar.visibility = View.VISIBLE
        holder.similarityBar.setProgressCompat(single.relevance, false)
      } else {
        holder.similarity.visibility = View.GONE
        holder.similarityBar.visibility = View.GONE
      }
      val copyHandler = onCopyClick
      if (copyHandler != null) {
        holder.copyAction.visibility = View.VISIBLE
        holder.copyAction.setOnClickListener { copyHandler(single) }
      } else {
        holder.copyAction.visibility = View.GONE
        holder.copyAction.setOnClickListener(null)
      }
      val collectionHandler = onAddToCollectionClick
      if (collectionHandler != null) {
        holder.collectionAction.visibility = View.VISIBLE
        holder.collectionAction.setOnClickListener { collectionHandler(single) }
      } else {
        holder.collectionAction.visibility = View.GONE
        holder.collectionAction.setOnClickListener(null)
      }
    } else {
      holder.cardHeader.visibility = View.GONE
      holder.similarity.visibility = View.GONE
      holder.similarityBar.visibility = View.GONE
      holder.copyAction.setOnClickListener(null)
      holder.collectionAction.setOnClickListener(null)
    }

    if (row.showPageBadge) {
      holder.pageBadge.visibility = View.VISIBLE
      holder.pageBadge.text = context.getString(R.string.collection_reading_mushaf_page_badge, row.page)
      holder.pageBadge.setTextColor(if (isPlayingSlice) metadataActiveColor else mutedHintColor)
    } else {
      holder.pageBadge.visibility = View.GONE
    }

    val hiddenAyahs = if (hifzModeEnabled) {
      results.asSequence()
        .filter { it.ayahId !in revealedHifzAyahIds }
        .map { SuraAyah(it.sura, it.ayah) }
        .toSet()
    } else {
      emptySet()
    }
    val hifzMask = if (hiddenAyahs.isNotEmpty()) {
      MushafAyahSnippetLoader.HifzMaskOptions(
        hiddenAyahs = hiddenAyahs,
        showFirstWord = hifzShowFirstWord,
        coverStyle = hifzCoverStyle,
        showAyahNumbers = hifzShowAyahNumbers
      )
    } else {
      null
    }

    val ayahs = results.map { SuraAyah(it.sura, it.ayah) }
    val night = isNightMode
    val highlightedAyah = activePlaybackAyah?.takeIf { isPlayingSlice && it !in hiddenAyahs }
    val hiddenBits = if (hiddenAyahs.isEmpty()) {
      ""
    } else {
      ayahs.joinToString("") { if (it in hiddenAyahs) "1" else "0" } +
        ":$hifzShowFirstWord:${hifzCoverStyle.key}:$hifzShowAyahNumbers"
    }
    val sliceId = "${row.groupIndex}:${row.page}:${ayahs.first()}-${ayahs.last()}"
    val bindKey = "$sliceId:$night:${highlightedAyah?.sura ?: 0}:${highlightedAyah?.ayah ?: 0}:$hiddenBits"
    val sameSliceAlreadyShown = holder.boundSliceId == sliceId && holder.snippetImage.visibility == View.VISIBLE
    holder.boundKey = bindKey
    holder.boundSliceId = sliceId

    val loader = mushafSnippetLoader
    val cached = loader?.getCachedRendered(row.page, ayahs, night, highlightedAyah, hifzMask)
    if (cached != null) {
      holder.snippetImage.setImageBitmap(cached.bitmap)
      holder.ayahRects = cached.ayahRects
      holder.snippetImage.visibility = View.VISIBLE
      holder.fallbackArabic.visibility = View.GONE
    } else {
      if (!sameSliceAlreadyShown) {
        // Show fallback Arabic while the Mushaf page snippet loads (or if page is not downloaded).
        holder.snippetImage.visibility = View.GONE
        holder.snippetImage.setImageDrawable(null)
        holder.ayahRects = emptyMap()
        bindMushafFallbackArabic(holder, row, hiddenAyahs)
      }

      if (loader != null && coroutineScope != null) {
        holder.loadJob = coroutineScope.launch {
          val rendered = loader.loadRenderedSnippet(
            page = row.page,
            ayahs = ayahs,
            isNightMode = night,
            inkColor = primaryTextColor,
            highlightedAyah = highlightedAyah,
            hifzMask = hifzMask
          )
          if (rendered != null && !rendered.bitmap.isRecycled && holder.boundKey == bindKey) {
            holder.snippetImage.setImageBitmap(rendered.bitmap)
            holder.ayahRects = rendered.ayahRects
            holder.snippetImage.visibility = View.VISIBLE
            holder.fallbackArabic.visibility = View.GONE
          } else if (rendered == null && holder.boundKey == bindKey) {
            holder.snippetImage.visibility = View.GONE
            holder.snippetImage.setImageDrawable(null)
            holder.ayahRects = emptyMap()
            bindMushafFallbackArabic(holder, row, hiddenAyahs)
          }
        }
      }
    }

    if (!showTranslation) {
      holder.translation.visibility = View.GONE
    } else {
      val translations = if (row.isSingleAyahCard) {
        val single = results.first()
        if ((hifzModeEnabled && single.ayahId !in revealedHifzAyahIds) ||
          (single.translation.isNullOrEmpty() && single.translationSpanned.isNullOrEmpty())
        ) {
          ""
        } else {
          resolveTranslationText(single)
        }
      } else {
        buildContinuousTranslations(results)
      }
      if (translations.isEmpty()) {
        holder.translation.visibility = View.GONE
        holder.translation.setOnClickListener(null)
      } else {
        holder.translation.visibility = View.VISIBLE
        holder.translation.setTextSize(TypedValue.COMPLEX_UNIT_SP, translationTextSizeSp())
        holder.translation.text = translations
        val footnotes = collectGroupFootnotes(results)
        if (footnotes.isNotEmpty() && onFootnoteTap != null) {
          holder.translation.setOnClickListener { onFootnoteTap.invoke(footnotes) }
        } else {
          holder.translation.setOnClickListener(null)
        }
      }
    }

    attachMushafTouchTracker(holder)

    holder.itemView.setOnClickListener {
      if (hifzModeEnabled) {
        val tappedAyah = if (holder.lastTouchNormalizedX in 0f..1f && holder.lastTouchNormalizedY in 0f..1f) {
          MushafAyahSnippetLoader.findAyahAtNormalizedPoint(
            ayahRects = holder.ayahRects,
            nx = holder.lastTouchNormalizedX,
            ny = holder.lastTouchNormalizedY
          )
        } else {
          null
        }
        holder.lastTouchNormalizedX = -1f
        holder.lastTouchNormalizedY = -1f

        val matchedResult = tappedAyah?.let { target ->
          results.firstOrNull { it.sura == target.sura && it.ayah == target.ayah }
        }
        if (matchedResult != null) {
          if (matchedResult.ayahId in revealedHifzAyahIds) {
            revealedHifzAyahIds.remove(matchedResult.ayahId)
          } else {
            revealedHifzAyahIds.add(matchedResult.ayahId)
          }
        } else {
          val nextHidden = results.firstOrNull { it.ayahId !in revealedHifzAyahIds }
          if (nextHidden != null) {
            revealedHifzAyahIds.add(nextHidden.ayahId)
          } else {
            results.forEach { revealedHifzAyahIds.remove(it.ayahId) }
          }
        }
        holder.itemView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        val pos = holder.bindingAdapterPosition
        if (pos != RecyclerView.NO_POSITION) {
          notifyItemChanged(pos)
        }
        notifyHifzProgress()
      } else {
        results.firstOrNull()?.let(onResultClick)
      }
    }
  }

  private fun bindMushafFallbackArabic(
    holder: MushafViewHolder,
    row: Row.Mushaf,
    hiddenAyahs: Set<SuraAyah>
  ) {
    holder.fallbackArabic.visibility = View.VISIBLE
    holder.fallbackArabic.typeface = quranTypeface
    holder.fallbackArabic.setTextSize(TypedValue.COMPLEX_UNIT_SP, arabicTextSizeSp)
    val results = row.results
    if (hifzModeEnabled && hiddenAyahs.isNotEmpty()) {
      holder.fallbackArabic.text = if (row.isSingleAyahCard) {
        if (hifzShowFirstWord) {
          buildFirstWordCue(results.first().arabicText)
        } else {
          ""
        }
      } else {
        buildContinuousArabic(results)
      }
    } else {
      holder.fallbackArabic.text = if (row.isSingleAyahCard) {
        buildArabicText(results.first())
      } else {
        buildContinuousArabic(results)
      }
    }
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun attachMushafTouchTracker(holder: MushafViewHolder) {
    if (!hifzModeEnabled) {
      holder.snippetImage.setOnTouchListener(null)
      return
    }
    holder.snippetImage.setOnTouchListener { v, event ->
      when (event.actionMasked) {
        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP -> {
          if (v.width > 0 && v.height > 0) {
            holder.lastTouchNormalizedX = (event.x / v.width).coerceIn(0f, 1f)
            holder.lastTouchNormalizedY = (event.y / v.height).coerceIn(0f, 1f)
          }
        }
        MotionEvent.ACTION_CANCEL -> {
          holder.lastTouchNormalizedX = -1f
          holder.lastTouchNormalizedY = -1f
        }
      }
      false
    }
  }

  private fun bindResult(holder: ViewHolder, result: AyahSearchResult) {
    val page = quranInfo.getPageFromSuraAyah(result.sura, result.ayah)
    holder.metadata.text = if (showPageNumber) {
      context.getString(
        R.string.ayah_search_result_meta,
        result.sura,
        quranDisplayData.getSuraName(context, result.sura, false),
        result.ayah,
        page
      )
    } else {
      context.getString(
        R.string.ayah_search_result_meta_no_page,
        result.sura,
        quranDisplayData.getSuraName(context, result.sura, false),
        result.ayah
      )
    }

    if (showSimilarity && result.relevance > 0) {
      holder.similarity.visibility = View.VISIBLE
      holder.similarity.text =
        context.getString(R.string.ayah_search_similarity, result.relevance)
      holder.similarity.contentDescription =
        context.getString(R.string.ayah_search_similarity_description, result.relevance)
      holder.similarityBar.visibility = View.VISIBLE
      holder.similarityBar.setProgressCompat(result.relevance, false)
    } else {
      holder.similarity.visibility = View.GONE
      holder.similarityBar.visibility = View.GONE
    }

    if (onCopyClick != null) {
      holder.copyAction.visibility = View.VISIBLE
      holder.copyAction.setOnClickListener { onCopyClick.invoke(result) }
    } else {
      holder.copyAction.visibility = View.GONE
      holder.copyAction.setOnClickListener(null)
    }

    if (onAddToCollectionClick != null) {
      holder.collectionAction.visibility = View.VISIBLE
      holder.collectionAction.setOnClickListener { onAddToCollectionClick.invoke(result) }
    } else {
      holder.collectionAction.visibility = View.GONE
      holder.collectionAction.setOnClickListener(null)
    }

    val isPlaying = activePlaybackAyah?.let { it.sura == result.sura && it.ayah == result.ayah } == true
    val isCovered = hifzModeEnabled && result.ayahId !in revealedHifzAyahIds

    holder.metadata.setTextColor(if (isPlaying) metadataActiveColor else metadataDefaultColor)

    holder.arabic.typeface = quranTypeface
    if (isCovered) {
      if (hifzShowFirstWord) {
        holder.arabic.setTextSize(TypedValue.COMPLEX_UNIT_SP, arabicTextSizeSp)
        holder.arabic.text = buildFirstWordCue(result.arabicText)
      } else {
        holder.arabic.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        val prompt = SpannableString(context.getString(R.string.collection_reading_hifz_tap_to_reveal))
        prompt.setSpan(
          ForegroundColorSpan(mutedHintColor),
          0,
          prompt.length,
          Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        holder.arabic.text = prompt
      }
    } else {
      holder.arabic.setTextSize(TypedValue.COMPLEX_UNIT_SP, arabicTextSizeSp)
      val cacheKey = (result.ayahId.toLong() shl 32) xor (result.highlightRanges.hashCode().toLong() and 0xFFFFFFFFL)
      val baseArabic = arabicSpanCache.getOrPut(cacheKey) { buildArabicText(result) }
      holder.arabic.text = if (isPlaying) {
        SpannableString(baseArabic).apply {
          setSpan(
            BackgroundColorSpan(highlightColor),
            0,
            length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
          )
        }
      } else {
        baseArabic
      }
    }

    val translation = result.translation
    if (!showTranslation || isCovered || translation.isNullOrEmpty()) {
      holder.translation.visibility = View.GONE
      holder.translation.setOnClickListener(null)
    } else {
      holder.translation.visibility = View.VISIBLE
      holder.translation.setTextSize(TypedValue.COMPLEX_UNIT_SP, translationTextSizeSp())
      val expanded = result.ayahId in expandedAyahIds
      holder.translation.maxLines = if (expanded) Int.MAX_VALUE else DEFAULT_TRANSLATION_MAX_LINES
      holder.translation.text = resolveTranslationText(result)
      holder.translation.setOnClickListener {
        if (result.ayahId in expandedAyahIds) {
          expandedAyahIds.remove(result.ayahId)
        } else {
          expandedAyahIds.add(result.ayahId)
        }
        val pos = holder.bindingAdapterPosition
        if (pos != RecyclerView.NO_POSITION) {
          notifyItemChanged(pos)
        }
      }
    }

    holder.itemView.setOnClickListener {
      if (hifzModeEnabled) {
        if (result.ayahId in revealedHifzAyahIds) {
          revealedHifzAyahIds.remove(result.ayahId)
        } else {
          revealedHifzAyahIds.add(result.ayahId)
        }
        val pos = holder.bindingAdapterPosition
        if (pos != RecyclerView.NO_POSITION) {
          notifyItemChanged(pos)
        }
        notifyHifzProgress()
      } else {
        onResultClick(result)
      }
    }
  }

  private fun resolveTranslationText(result: AyahSearchResult): CharSequence {
    result.translationSpanned?.let { return it }
    val raw = result.translation.orEmpty()
    return translationSpanCache.getOrPut(result.ayahId) {
      parseTranslationHtml(raw)
    }
  }

  private fun buildContinuousArabic(results: List<AyahSearchResult>): CharSequence {
    val builder = SpannableStringBuilder()
    results.forEachIndexed { index, result ->
      if (index > 0) {
        builder.append(" ")
      }
      val isPlaying = activePlaybackAyah?.let { it.sura == result.sura && it.ayah == result.ayah } == true
      val isCovered = hifzModeEnabled && result.ayahId !in revealedHifzAyahIds
      val ayahStart = builder.length
      if (isCovered) {
        if (hifzShowFirstWord) {
          builder.append(buildFirstWordCue(result.arabicText))
        } else {
          val maskStart = builder.length
          builder.append("  ••••  ")
          builder.setSpan(
            ForegroundColorSpan(mutedHintColor),
            maskStart,
            builder.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
          )
        }
      } else {
        builder.append(result.arabicText.trim().replace('\n', ' '))
      }
      if (isPlaying && builder.length > ayahStart) {
        builder.setSpan(
          BackgroundColorSpan(highlightColor),
          ayahStart,
          builder.length,
          Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
      }
      builder.append("  ")
      val markerStart = builder.length
      builder.append("۝")
      builder.setSpan(
        AyahNumberSpan(arabicNumber(result.ayah)),
        markerStart,
        builder.length,
        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
      )
      builder.append("  ")
    }
    return builder
  }

  private fun buildFirstWordCue(arabicText: String): CharSequence {
    val words = arabicText.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    val preview = words.take(2).joinToString(" ")
    val builder = SpannableStringBuilder(preview)
    val ellipsisStart = builder.length
    builder.append(" …")
    builder.setSpan(
      ForegroundColorSpan(mutedHintColor),
      ellipsisStart,
      builder.length,
      Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
    )
    return builder
  }

  private fun buildContinuousTranslations(results: List<AyahSearchResult>): CharSequence {
    val translations = SpannableStringBuilder()
    for (result in results) {
      if (hifzModeEnabled && result.ayahId !in revealedHifzAyahIds) continue
      if (result.translation.isNullOrEmpty() && result.translationSpanned.isNullOrEmpty()) continue
      if (translations.isNotEmpty()) {
        translations.append(" ")
      }
      translations.append("(${result.sura}:${result.ayah}) ")
      translations.append(resolveTranslationText(result))
    }
    return translations
  }

  private fun buildRows(): List<Row> {
    groupRowPositions.clear()
    val useMushaf = arabicStyle == CollectionArabicStyle.MUSHAF
    return buildList {
      when {
        readingMode == CollectionReadingMode.CONTINUOUS && !useMushaf -> {
          var group = mutableListOf<AyahSearchResult>()
          var groupHeader: AyahGroupHeader? = null
          var groupIndex = 0
          fun flushGroup() {
            if (group.isNotEmpty()) {
              groupRowPositions.add(size)
              add(Row.Continuous(groupIndex, groupHeader, group.toList()))
              groupIndex++
              group = mutableListOf()
              groupHeader = null
            }
          }
          items.forEachIndexed { index, result ->
            val header = groupHeaders[index]
            if (header != null) {
              flushGroup()
              groupHeader = header
            }
            group.add(result)
          }
          flushGroup()
        }

        readingMode == CollectionReadingMode.CONTINUOUS && useMushaf -> {
          var group = mutableListOf<AyahSearchResult>()
          var groupHeader: AyahGroupHeader? = null
          var groupIndex = 0
          fun flushMushafGroup() {
            if (group.isEmpty()) return
            groupRowPositions.add(size)
            // Split an entry into per-page slices so multi-page surahs never allocate giant bitmaps.
            val slices = ArrayList<Pair<Int, MutableList<AyahSearchResult>>>()
            for (r in group) {
              val page = quranInfo.getPageFromSuraAyah(r.sura, r.ayah)
              val last = slices.lastOrNull()
              if (last != null && last.first == page) {
                last.second.add(r)
              } else {
                slices.add(page to mutableListOf(r))
              }
            }
            val multiPage = slices.size > 1
            slices.forEachIndexed { sliceIdx, (page, sliceItems) ->
              add(
                Row.Mushaf(
                  groupIndex = groupIndex,
                  sliceIndex = sliceIdx,
                  page = page,
                  header = if (sliceIdx == 0) groupHeader else null,
                  showPageBadge = multiPage,
                  isSingleAyahCard = false,
                  results = sliceItems.toList()
                )
              )
            }
            groupIndex++
            group = mutableListOf()
            groupHeader = null
          }
          items.forEachIndexed { index, result ->
            val header = groupHeaders[index]
            if (header != null) {
              flushMushafGroup()
              groupHeader = header
            }
            group.add(result)
          }
          flushMushafGroup()
        }

        readingMode == CollectionReadingMode.CARDS && useMushaf -> {
          var currentGroupIndex = 0
          items.forEachIndexed { index, result ->
            groupHeaders[index]?.let { header ->
              groupRowPositions.add(size)
              currentGroupIndex = groupRowPositions.size - 1
              add(Row.GroupHeader(currentGroupIndex, header, result))
            }
            val page = quranInfo.getPageFromSuraAyah(result.sura, result.ayah)
            add(
              Row.Mushaf(
                groupIndex = currentGroupIndex,
                sliceIndex = result.ayahId,
                page = page,
                header = null,
                showPageBadge = false,
                isSingleAyahCard = true,
                results = listOf(result)
              )
            )
          }
        }

        else -> {
          items.forEachIndexed { index, result ->
            groupHeaders[index]?.let { header ->
              groupRowPositions.add(size)
              add(Row.GroupHeader(groupRowPositions.size - 1, header, result))
            }
            add(Row.Result(result))
          }
        }
      }
    }
  }

  private fun applyRows(newRows: List<Row>) {
    val oldRows = rows
    if (oldRows.isEmpty() && newRows.isEmpty()) return
    val diff = DiffUtil.calculateDiff(RowDiffCallback(oldRows, newRows))
    rows = newRows
    diff.dispatchUpdatesTo(this)
  }

  private fun translationTextSizeSp(): Float {
    return ((arabicTextSizeSp - DEFAULT_ARABIC_TEXT_SIZE_SP) * 0.45f + 14f).coerceIn(12f, 22f)
  }

  private fun arabicNumber(number: Int): String = buildString {
    for (character in number.toString()) {
      if (character in '0'..'9') {
        append(('٠'.code + (character - '0')).toChar())
      } else {
        append(character)
      }
    }
  }

  private fun buildArabicText(result: AyahSearchResult): CharSequence {
    val text = result.arabicText
    if (text.isEmpty() || result.highlightRanges.isEmpty()) {
      return text
    }

    val lastIndex = text.length - 1
    val spannable = SpannableString(text)
    for (range in result.highlightRanges) {
      val start = range.first.coerceIn(0, lastIndex)
      val end = range.last.coerceIn(0, lastIndex)
      if (start <= end) {
        spannable.setSpan(
          BackgroundColorSpan(highlightColor),
          start,
          end + 1,
          Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
      }
    }
    return spannable
  }

  private class RowDiffCallback(
    private val oldRows: List<Row>,
    private val newRows: List<Row>
  ) : DiffUtil.Callback() {
    override fun getOldListSize(): Int = oldRows.size
    override fun getNewListSize(): Int = newRows.size

    override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
      val oldItem = oldRows[oldItemPosition]
      val newItem = newRows[newItemPosition]
      return when {
        oldItem is Row.Result && newItem is Row.Result -> oldItem.result.ayahId == newItem.result.ayahId
        oldItem is Row.GroupHeader && newItem is Row.GroupHeader -> oldItem.groupIndex == newItem.groupIndex
        oldItem is Row.Continuous && newItem is Row.Continuous -> oldItem.groupIndex == newItem.groupIndex
        oldItem is Row.Mushaf && newItem is Row.Mushaf ->
          oldItem.groupIndex == newItem.groupIndex && oldItem.sliceIndex == newItem.sliceIndex && oldItem.page == newItem.page
        else -> false
      }
    }

    override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
      return oldRows[oldItemPosition] == newRows[newItemPosition]
    }
  }

  private class GroupHeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    val name: TextView = itemView.findViewById(R.id.reading_group_name)
    val range: TextView = itemView.findViewById(R.id.reading_group_range)
    val note: TextView = itemView.findViewById(R.id.reading_group_note)
    val playEntry: ImageButton = itemView.findViewById(R.id.reading_group_play)
    val openReader: ImageButton = itemView.findViewById(R.id.reading_group_open_reader)
  }

  private class ContinuousViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    val groupHeader: View = itemView.findViewById(R.id.continuous_group_header)
    val groupName: TextView = itemView.findViewById(R.id.continuous_group_name)
    val groupRange: TextView = itemView.findViewById(R.id.continuous_group_range)
    val groupNote: TextView = itemView.findViewById(R.id.continuous_group_note)
    val wirdPill: TextView? = itemView.findViewById(R.id.continuous_wird_pill)
    val playEntry: ImageButton = itemView.findViewById(R.id.continuous_play)
    val shareEntry: ImageButton? = itemView.findViewById(R.id.continuous_share)
    val openReader: ImageButton = itemView.findViewById(R.id.continuous_open_reader)
    val arabic: TextView = itemView.findViewById(R.id.continuous_arabic)
    val translation: TextView = itemView.findViewById(R.id.continuous_translation)
  }

  private class MushafViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    val groupHeader: View = itemView.findViewById(R.id.mushaf_group_header)
    val groupName: TextView = itemView.findViewById(R.id.mushaf_group_name)
    val groupRange: TextView = itemView.findViewById(R.id.mushaf_group_range)
    val groupNote: TextView = itemView.findViewById(R.id.mushaf_group_note)
    val wirdPill: TextView? = itemView.findViewById(R.id.mushaf_wird_pill)
    val playEntry: ImageButton = itemView.findViewById(R.id.mushaf_play)
    val shareEntry: ImageButton? = itemView.findViewById(R.id.mushaf_share)
    val openReader: ImageButton = itemView.findViewById(R.id.mushaf_open_reader)
    val cardHeader: View = itemView.findViewById(R.id.mushaf_card_header)
    val cardMeta: TextView = itemView.findViewById(R.id.mushaf_card_meta)
    val similarity: TextView = itemView.findViewById(R.id.mushaf_similarity)
    val similarityBar: LinearProgressIndicator =
      itemView.findViewById(R.id.mushaf_similarity_bar)
    val copyAction: ImageButton = itemView.findViewById(R.id.mushaf_copy)
    val collectionAction: ImageButton = itemView.findViewById(R.id.mushaf_collection)
    val pageBadge: TextView = itemView.findViewById(R.id.mushaf_page_badge)
    val snippetImage: ImageView = itemView.findViewById(R.id.mushaf_snippet_image)
    val fallbackArabic: TextView = itemView.findViewById(R.id.mushaf_fallback_arabic)
    val translation: TextView = itemView.findViewById(R.id.mushaf_translation)
    var loadJob: Job? = null
    var boundKey: String? = null
    var boundSliceId: String? = null
    var ayahRects: Map<SuraAyah, List<RectF>> = emptyMap()
    var lastTouchNormalizedX: Float = -1f
    var lastTouchNormalizedY: Float = -1f
  }

  class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    val metadata: TextView = itemView.findViewById(R.id.result_metadata)
    val similarity: TextView = itemView.findViewById(R.id.result_similarity)
    val similarityBar: LinearProgressIndicator =
      itemView.findViewById(R.id.result_similarity_bar)
    val copyAction: ImageButton = itemView.findViewById(R.id.result_action_copy)
    val collectionAction: ImageButton = itemView.findViewById(R.id.result_action_collection)
    val arabic: TextView = itemView.findViewById(R.id.result_arabic)
    val translation: TextView = itemView.findViewById(R.id.result_translation)
  }

  private sealed interface Row {
    data class Result(val result: AyahSearchResult) : Row
    data class GroupHeader(
      val groupIndex: Int,
      val header: AyahGroupHeader,
      val firstResult: AyahSearchResult?
    ) : Row
    data class Continuous(
      val groupIndex: Int,
      val header: AyahGroupHeader?,
      val results: List<AyahSearchResult>
    ) : Row
    data class Mushaf(
      val groupIndex: Int,
      val sliceIndex: Int,
      val page: Int,
      val header: AyahGroupHeader?,
      val showPageBadge: Boolean,
      val isSingleAyahCard: Boolean,
      val results: List<AyahSearchResult>
    ) : Row
  }

  private fun bindGroupWirdPill(pill: TextView?, groupIndex: Int) {
    if (pill == null) return
    val state = wirdStateByGroup[groupIndex]
    val callback = onGroupWirdTap
    if (state == null || callback == null) {
      pill.visibility = View.GONE
      pill.setOnClickListener(null)
      return
    }
    val (done, target) = state
    val completed = done >= target
    pill.visibility = View.VISIBLE
    pill.text = if (completed) {
      context.getString(R.string.collection_wird_completed_pill, done, target)
    } else {
      context.getString(R.string.collection_wird_read_progress, done, target)
    }
    pill.setBackgroundResource(
      if (completed) R.drawable.chip_selected_background else R.drawable.chip_unselected_background
    )
    pill.setTextColor(
      if (completed) ContextCompat.getColor(context, R.color.ayah_bookmark_color) else primaryTextColor
    )
    pill.setOnClickListener {
      pill.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
      callback(groupIndex)
    }
  }

  private fun collectGroupFootnotes(results: List<AyahSearchResult>): List<String> {
    val notes = ArrayList<String>()
    for (r in results) {
      val raw = r.translation ?: continue
      if (raw.contains("[[")) {
        notes.addAll(TranslationFootnoteParser.extract(raw).footnotes)
      }
    }
    return notes
  }

  companion object {
    private const val TYPE_RESULT = 0
    private const val TYPE_GROUP_HEADER = 1
    private const val TYPE_CONTINUOUS = 2
    private const val TYPE_MUSHAF = 3
    private const val DEFAULT_TRANSLATION_MAX_LINES = 4
    const val DEFAULT_ARABIC_TEXT_SIZE_SP = 24f

    /**
     * Parses translation HTML and converts inline `[[* ...]]` footnotes into clean superscript
     * numbers safely; may be called off the main thread for precomputation.
     */
    fun parseTranslationHtml(raw: String): CharSequence {
      val htmlParsed: CharSequence = if (raw.indexOf('<') < 0 && raw.indexOf('&') < 0) {
        raw
      } else {
        HtmlCompat.fromHtml(raw, HtmlCompat.FROM_HTML_MODE_COMPACT).trimEnd()
      }
      return if (htmlParsed.contains("[[")) {
        TranslationFootnoteParser.formatWithSuperscripts(htmlParsed)
      } else {
        htmlParsed
      }
    }
  }
}
