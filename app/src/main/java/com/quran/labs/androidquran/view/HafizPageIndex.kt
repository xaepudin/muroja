package com.quran.labs.androidquran.view

import android.graphics.RectF
import com.quran.data.model.AyahGlyph.AyahEndGlyph
import com.quran.data.model.AyahGlyph.WordGlyph
import com.quran.data.model.SuraAyah
import com.quran.page.common.data.AyahBounds
import com.quran.page.common.data.AyahCoordinates
import com.quran.page.common.data.coordinates.GlyphCoords

/** Live reveal progress for the current mushaf page(s) while Hifz mode is active. */
data class HafizPageProgress @JvmOverloads constructor(
  val revealedAyahs: Int,
  val totalAyahs: Int,
  val revealedWords: Int,
  val totalWords: Int,
  val hasExplicitReveal: Boolean = revealedAyahs > 0 || revealedWords > 0
) {
  operator fun plus(other: HafizPageProgress): HafizPageProgress = HafizPageProgress(
    revealedAyahs = revealedAyahs + other.revealedAyahs,
    totalAyahs = totalAyahs + other.totalAyahs,
    revealedWords = revealedWords + other.revealedWords,
    totalWords = totalWords + other.totalWords,
    hasExplicitReveal = hasExplicitReveal || other.hasExplicitReveal
  )

  companion object {
    fun combine(progresses: Collection<HafizPageProgress>): HafizPageProgress? {
      if (progresses.isEmpty()) return null
      return progresses.reduce { acc, item -> acc + item }
    }

    /**
     * Picks the single page to step forward in reading order (right page first in dual-page mode),
     * skipping pages that are already fully revealed or have no scoped ayahs.
     */
    fun resolveStepForwardTargetPage(
      visiblePages: List<Int>,
      progressByPage: Map<Int, HafizPageProgress>
    ): Int? {
      return visiblePages.firstOrNull { page ->
        val progress = progressByPage[page]
        progress == null || (progress.totalAyahs > 0 && progress.revealedAyahs < progress.totalAyahs)
      }
    }

    /**
     * Picks the single page to undo in reverse reading order (left page first in dual-page mode)
     * so Undo walks backward through one page at a time.
     */
    fun resolveUndoTargetPage(
      visiblePages: List<Int>,
      progressByPage: Map<Int, HafizPageProgress>
    ): Int? {
      return visiblePages.lastOrNull { page ->
        val progress = progressByPage[page]
        progress != null && progress.hasExplicitReveal
      }
    }

    /**
     * Computes the cumulative `(revealedAyahs, totalAyahs)` across a multi-page Hifz scope
     * (e.g., Surah Al-Mulk 30 ayahs or Juz 30 564 ayahs) from the current visible page progress.
     */
    fun resolveScopedDisplayCounts(
      pageRevealedAyahs: Int,
      pageTotalAyahs: Int,
      scopeTotalAyahs: Int,
      scopeStartPage: Int,
      scopeEndPage: Int,
      firstVisiblePage: Int,
      lastVisiblePage: Int,
      earlierTargetAyahsEstimate: Int
    ): Pair<Int, Int> {
      if (scopeTotalAyahs <= 0 || scopeEndPage <= scopeStartPage) {
        return pageRevealedAyahs to pageTotalAyahs
      }
      val earlierRevealed = when {
        firstVisiblePage <= scopeStartPage -> 0
        lastVisiblePage >= scopeEndPage -> (scopeTotalAyahs - pageTotalAyahs).coerceAtLeast(0)
        else -> earlierTargetAyahsEstimate.coerceIn(0, (scopeTotalAyahs - pageTotalAyahs).coerceAtLeast(0))
      }
      val cumulativeRevealed = (earlierRevealed + pageRevealedAyahs).coerceIn(0, scopeTotalAyahs)
      return cumulativeRevealed to scopeTotalAyahs
    }
  }
}

/**
 * Immutable per-page precomputed Hifz geometry and word-offset index.
 *
 * Built once when [AyahCoordinates] are bound to [HighlightingImageView], eliminating per-frame
 * string parsing, sorting, and page-wide line-bounds scanning inside `onDraw()`.
 */
internal class HafizPageIndex private constructor(
  val coordinates: AyahCoordinates,
  val entries: List<AyahEntry>,
  val entryByKey: Map<String, AyahEntry>,
  val pageLineBounds: Map<Int, RectF>,
  val totalWordsWithNumbers: Int,
  val totalWordsWithoutNumbers: Int
) {

  data class AyahEntry(
    val key: String,
    val suraAyah: SuraAyah,
    val wordCountWithNumbers: Int,
    val wordCountWithoutNumbers: Int,
    val wordsBeforeWithNumbers: Int,
    val wordsBeforeWithoutNumbers: Int,
    val allGlyphs: List<GlyphCoords>,
    val sortedWordGlyphs: List<GlyphCoords>,
    val wordRows: List<AyahBounds>,
    val fallbackBounds: List<RectF>,
    val hasWordData: Boolean = sortedWordGlyphs.isNotEmpty() || wordRows.isNotEmpty()
  ) {
    fun wordCount(showAyahNumbers: Boolean): Int =
      if (showAyahNumbers) wordCountWithNumbers else wordCountWithoutNumbers

    fun wordsBefore(showAyahNumbers: Boolean): Int =
      if (showAyahNumbers) wordsBeforeWithNumbers else wordsBeforeWithoutNumbers
  }

  fun totalWords(showAyahNumbers: Boolean): Int =
    if (showAyahNumbers) totalWordsWithNumbers else totalWordsWithoutNumbers

  fun entry(sura: Int, ayah: Int): AyahEntry? = entryByKey["$sura:$ayah"]

  fun entry(key: String): AyahEntry? = entryByKey[key]

  /**
   * Appends the covered page-space rects for [entry] after [revealedWords] words have been
   * revealed into [out].
   */
  fun appendCoveredBounds(
    entry: AyahEntry,
    revealedWords: Int,
    showAyahNumbers: Boolean,
    out: MutableList<RectF>
  ) {
    val glyphs = coordinates.glyphCoordinates
    if (glyphs != null && entry.sortedWordGlyphs.isNotEmpty()) {
      HafizRevealBounds.appendGlyphCoveredBounds(
        ayahGlyphs = entry.allGlyphs,
        words = entry.sortedWordGlyphs,
        lineBounds = glyphs.lineBounds,
        revealedWords = revealedWords,
        showAyahNumber = showAyahNumbers,
        out = out
      )
      return
    }

    if (entry.wordRows.isNotEmpty()) {
      HafizRevealBounds.appendWordCoveredBounds(
        rows = entry.wordRows,
        pageLineBounds = pageLineBounds,
        revealedWords = revealedWords,
        showAyahNumber = showAyahNumbers,
        out = out
      )
      return
    }

    if (revealedWords <= 0) {
      out.addAll(entry.fallbackBounds)
    }
  }

  companion object {
    @JvmStatic
    @JvmOverloads
    fun build(
      coordinates: AyahCoordinates,
      scopeStart: SuraAyah? = null,
      scopeEnd: SuraAyah? = null
    ): HafizPageIndex {
      val pageLineBounds = HafizRevealBounds.computePageLineBounds(coordinates.ayahCoordinates)
      val glyphs = coordinates.glyphCoordinates
      val rawKeys = coordinates.ayahCoordinates.keys

      val parsed = ArrayList<Pair<String, SuraAyah>>(rawKeys.size)
      for (key in rawKeys) {
        val suraAyah = parseKey(key) ?: continue
        parsed += key to suraAyah
      }
      parsed.sortBy { it.second }

      val activeParsed = if (scopeStart != null && scopeEnd != null) {
        val scoped = parsed.filter { it.second in scopeStart..scopeEnd }
        if (scoped.isNotEmpty()) scoped else parsed
      } else {
        parsed
      }

      val entries = ArrayList<AyahEntry>(activeParsed.size)
      val entryByKey = HashMap<String, AyahEntry>(activeParsed.size * 2)
      var runningWithNumbers = 0
      var runningWithoutNumbers = 0

      val hasWordRows = HafizRevealBounds.hasWordLevelRows(coordinates.wordCoordinates)

      for ((key, suraAyah) in activeParsed) {
        val allGlyphs = glyphs?.glyphsByAyah?.get(suraAyah).orEmpty()
        val sortedWordGlyphs = if (allGlyphs.isNotEmpty()) {
          allGlyphs.filter { it.glyph is WordGlyph }.sortedBy { it.glyph.position }
        } else {
          emptyList()
        }
        val wordRows = if (hasWordRows) coordinates.wordCoordinates[key].orEmpty() else emptyList()
        val fallbackBounds = coordinates.ayahCoordinates[key]?.map { it.bounds }.orEmpty()

        val countWithNumbers: Int
        val countWithoutNumbers: Int
        if (sortedWordGlyphs.isNotEmpty()) {
          countWithNumbers = sortedWordGlyphs.size
          countWithoutNumbers = sortedWordGlyphs.size
        } else if (wordRows.isNotEmpty()) {
          countWithNumbers = (wordRows.size - 1).coerceAtLeast(1)
          countWithoutNumbers = wordRows.size
        } else if (fallbackBounds.isNotEmpty()) {
          countWithNumbers = 1
          countWithoutNumbers = 1
        } else {
          countWithNumbers = 0
          countWithoutNumbers = 0
        }

        val entry = AyahEntry(
          key = key,
          suraAyah = suraAyah,
          wordCountWithNumbers = countWithNumbers,
          wordCountWithoutNumbers = countWithoutNumbers,
          wordsBeforeWithNumbers = runningWithNumbers,
          wordsBeforeWithoutNumbers = runningWithoutNumbers,
          allGlyphs = allGlyphs,
          sortedWordGlyphs = sortedWordGlyphs,
          wordRows = wordRows,
          fallbackBounds = fallbackBounds
        )
        entries += entry
        entryByKey[key] = entry
        runningWithNumbers += countWithNumbers
        runningWithoutNumbers += countWithoutNumbers
      }

      return HafizPageIndex(
        coordinates = coordinates,
        entries = entries,
        entryByKey = entryByKey,
        pageLineBounds = pageLineBounds,
        totalWordsWithNumbers = runningWithNumbers,
        totalWordsWithoutNumbers = runningWithoutNumbers
      )
    }

    private fun parseKey(key: String): SuraAyah? {
      val sep = key.indexOf(':')
      if (sep <= 0) return null
      val sura = key.substring(0, sep).toIntOrNull() ?: return null
      val ayah = key.substring(sep + 1).toIntOrNull() ?: return null
      // Never treat ayah <= 0 (e.g. standalone Bismillah rows in some ayahinfo DBs) as hideable.
      if (sura <= 0 || ayah <= 0) return null
      return SuraAyah(sura, ayah)
    }
  }
}
