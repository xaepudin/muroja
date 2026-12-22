package com.quran.mobile.collection.model

import com.quran.data.model.SuraAyah

enum class WeakAyahTag(val key: String) {
  GENERAL("GENERAL"),
  WORD_SLIP("WORD_SLIP"),
  TRANSITION("TRANSITION"),
  MUTASHABIHAT("MUTASHABIHAT"),
  TAJWID("TAJWID");

  companion object {
    fun fromKey(raw: String?): WeakAyahTag =
      entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: GENERAL
  }
}

/**
 * A specific ayah flagged by the user during Hifz practice as a hesitation, page-transition
 * (Rabt), Mutashabihat, or Tajwid stumble point for focused drilling.
 */
data class HifzWeakAyah(
  val id: Long,
  val sura: Int,
  val ayah: Int,
  val tag: WeakAyahTag = WeakAyahTag.GENERAL,
  val note: String = "",
  val createdAt: Long = 0L,
  val resolvedAt: Long = 0L
) {
  val suraAyah: SuraAyah get() = SuraAyah(sura, ayah)
  val isResolved: Boolean get() = resolvedAt > 0L
}

data class HifzReviewLog(
  val id: Long,
  val entryId: Long,
  val strength: Int,
  val reviewedAt: Long,
  val pagesCount: Int
)
