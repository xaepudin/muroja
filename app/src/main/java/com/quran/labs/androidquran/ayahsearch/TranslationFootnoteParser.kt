package com.quran.labs.androidquran.ayahsearch

import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.SuperscriptSpan

/**
 * Extracts inline translation footnotes such as `[[* ...]]` or `[[...]]` into clean superscript
 * markers (`¹`, `²`, …) and structured footnote text so raw bracket markup never leaks into prose.
 */
object TranslationFootnoteParser {

  private val FOOTNOTE_REGEX = Regex("\\[\\[\\*?\\s*(.*?)\\s*]]", setOf(RegexOption.DOT_MATCHES_ALL))

  data class ParsedTranslation(
    val cleanText: String,
    val footnotes: List<String>
  )

  fun extract(raw: CharSequence): ParsedTranslation {
    val input = raw.toString()
    if (!input.contains("[[")) {
      return ParsedTranslation(input, emptyList())
    }
    val footnotes = ArrayList<String>()
    val result = StringBuilder(input.length)
    var lastEnd = 0
    for (match in FOOTNOTE_REGEX.findAll(input)) {
      result.append(input, lastEnd, match.range.first)
      val body = match.groupValues[1].trim()
      if (body.isNotEmpty()) {
        footnotes.add(body)
        result.append(toSuperscriptNumber(footnotes.size))
      }
      lastEnd = match.range.last + 1
    }
    result.append(input, lastEnd, input.length)
    // Clean up any double spaces left around punctuation
    val normalized = result.toString()
      .replace("  ", " ")
      .replace(" ,", ",")
      .replace(" .", ".")
      .trim()
    return ParsedTranslation(normalized, footnotes)
  }

  /** Strips all `[[* ...]]` blocks completely (ideal for editorial image share cards). */
  fun stripFootnotes(raw: CharSequence): String {
    val input = raw.toString()
    if (!input.contains("[[")) return input.trim()
    return FOOTNOTE_REGEX.replace(input, "")
      .replace("  ", " ")
      .replace(" ,", ",")
      .replace(" .", ".")
      .trim()
  }

  /**
   * Builds a clean [SpannableStringBuilder] where inline `[[* ...]]` blocks are replaced by
   * styled superscript footnote numbers.
   */
  fun formatWithSuperscripts(
    raw: CharSequence,
    accentColor: Int? = null
  ): CharSequence {
    val input = raw.toString()
    if (!input.contains("[[")) return raw
    val builder = SpannableStringBuilder()
    var lastEnd = 0
    var count = 0
    for (match in FOOTNOTE_REGEX.findAll(input)) {
      builder.append(input.substring(lastEnd, match.range.first))
      val body = match.groupValues[1].trim()
      if (body.isNotEmpty()) {
        count++
        val start = builder.length
        builder.append(" [$count]")
        val end = builder.length
        builder.setSpan(SuperscriptSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        builder.setSpan(RelativeSizeSpan(0.75f), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        if (accentColor != null) {
          builder.setSpan(ForegroundColorSpan(accentColor), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
      }
      lastEnd = match.range.last + 1
    }
    builder.append(input.substring(lastEnd))
    return builder
  }

  private fun toSuperscriptNumber(number: Int): String {
    val digits = charArrayOf('⁰', '¹', '²', '³', '⁴', '⁵', '⁶', '⁷', '⁸', '⁹')
    return buildString {
      for (ch in number.toString()) {
        val d = ch - '0'
        append(if (d in 0..9) digits[d] else ch)
      }
    }
  }
}
