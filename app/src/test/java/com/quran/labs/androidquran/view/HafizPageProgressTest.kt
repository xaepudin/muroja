package com.quran.labs.androidquran.view

import com.google.common.truth.Truth.assertThat
import com.quran.data.core.QuranInfo
import com.quran.labs.androidquran.pages.data.madani.MadaniDataSource
import com.quran.reading.common.LineHifzProgress
import com.quran.reading.common.ReadingEventPresenter
import org.junit.Test

class HafizPageProgressTest {

  @Test
  fun `combine returns null for empty collection`() {
    assertThat(HafizPageProgress.combine(emptyList())).isNull()
  }

  @Test
  fun `combine returns single page progress unchanged`() {
    val single = HafizPageProgress(
      revealedAyahs = 3,
      totalAyahs = 7,
      revealedWords = 12,
      totalWords = 29
    )

    assertThat(HafizPageProgress.combine(listOf(single))).isEqualTo(single)
  }

  @Test
  fun `combine sums ayahs and words across both dual pages`() {
    val rightPage = HafizPageProgress(
      revealedAyahs = 3,
      totalAyahs = 7,
      revealedWords = 12,
      totalWords = 29
    )
    val leftPage = HafizPageProgress(
      revealedAyahs = 2,
      totalAyahs = 8,
      revealedWords = 15,
      totalWords = 60
    )

    assertThat(HafizPageProgress.combine(listOf(rightPage, leftPage))).isEqualTo(
      HafizPageProgress(
        revealedAyahs = 5,
        totalAyahs = 15,
        revealedWords = 27,
        totalWords = 89
      )
    )
  }

  @Test
  fun `ReadingEventPresenter preserves line-by-line hifz progress for both dual pages`() {
    val presenter = ReadingEventPresenter(QuranInfo(MadaniDataSource()))
    val right = LineHifzProgress(page = 1, revealedAyahs = 0, totalAyahs = 7, revealedWords = 0)
    val left = LineHifzProgress(page = 2, revealedAyahs = 0, totalAyahs = 5, revealedWords = 0)

    presenter.reportHifzProgress(right)
    presenter.reportHifzProgress(left)

    assertThat(presenter.hifzProgressByPageFlow.value).containsExactly(
      1, right,
      2, left
    )
  }
}
