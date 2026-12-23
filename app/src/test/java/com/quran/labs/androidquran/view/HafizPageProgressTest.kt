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

  @Test
  fun `dual page step forward targets right page first and advances to left page only after right completes`() {
    val visible = listOf(1, 2)
    val rightPartial = HafizPageProgress(revealedAyahs = 3, totalAyahs = 7, revealedWords = 12, totalWords = 29)
    val rightComplete = HafizPageProgress(revealedAyahs = 7, totalAyahs = 7, revealedWords = 29, totalWords = 29)
    val leftHidden = HafizPageProgress(revealedAyahs = 0, totalAyahs = 5, revealedWords = 0, totalWords = 40)
    val leftComplete = HafizPageProgress(revealedAyahs = 5, totalAyahs = 5, revealedWords = 40, totalWords = 40)

    assertThat(
      HafizPageProgress.resolveStepForwardTargetPage(visible, mapOf(1 to rightPartial, 2 to leftHidden))
    ).isEqualTo(1)

    assertThat(
      HafizPageProgress.resolveStepForwardTargetPage(visible, mapOf(1 to rightComplete, 2 to leftHidden))
    ).isEqualTo(2)

    assertThat(
      HafizPageProgress.resolveStepForwardTargetPage(visible, mapOf(1 to rightComplete, 2 to leftComplete))
    ).isNull()
  }

  @Test
  fun `dual page undo targets left page first and steps back to right page once left is hidden`() {
    val visible = listOf(1, 2)
    val rightComplete = HafizPageProgress(revealedAyahs = 7, totalAyahs = 7, revealedWords = 29, totalWords = 29)
    val leftPartial = HafizPageProgress(revealedAyahs = 2, totalAyahs = 5, revealedWords = 10, totalWords = 40)
    val leftHidden = HafizPageProgress(revealedAyahs = 0, totalAyahs = 5, revealedWords = 0, totalWords = 40)
    val rightHidden = HafizPageProgress(revealedAyahs = 0, totalAyahs = 7, revealedWords = 0, totalWords = 29)

    assertThat(
      HafizPageProgress.resolveUndoTargetPage(visible, mapOf(1 to rightComplete, 2 to leftPartial))
    ).isEqualTo(2)

    assertThat(
      HafizPageProgress.resolveUndoTargetPage(visible, mapOf(1 to rightComplete, 2 to leftHidden))
    ).isEqualTo(1)

    assertThat(
      HafizPageProgress.resolveUndoTargetPage(visible, mapOf(1 to rightHidden, 2 to leftHidden))
    ).isNull()
  }

  @Test
  fun `dual page undo ignores unrevealed left page that only has active hint words`() {
    val visible = listOf(1, 2)
    val rightRevealed = HafizPageProgress(
      revealedAyahs = 3,
      totalAyahs = 7,
      revealedWords = 18,
      totalWords = 29,
      hasExplicitReveal = true
    )
    val leftHintOnly = HafizPageProgress(
      revealedAyahs = 0,
      totalAyahs = 5,
      revealedWords = 5,
      totalWords = 40,
      hasExplicitReveal = false
    )

    assertThat(
      HafizPageProgress.resolveUndoTargetPage(visible, mapOf(1 to rightRevealed, 2 to leftHintOnly))
    ).isEqualTo(1)

    val rightHintOnly = HafizPageProgress(
      revealedAyahs = 0,
      totalAyahs = 7,
      revealedWords = 7,
      totalWords = 29,
      hasExplicitReveal = false
    )
    assertThat(
      HafizPageProgress.resolveUndoTargetPage(visible, mapOf(1 to rightHintOnly, 2 to leftHintOnly))
    ).isNull()
  }

  @Test
  fun `multi-page scoped display counts reflect total target ayahs across pages`() {
    // Example: Surah Al-Mulk (30 ayahs across pages 562, 563, 564: 12 + 14 + 4 ayahs)
    assertThat(
      HafizPageProgress.resolveScopedDisplayCounts(
        pageRevealedAyahs = 5,
        pageTotalAyahs = 12,
        scopeTotalAyahs = 30,
        scopeStartPage = 562,
        scopeEndPage = 564,
        firstVisiblePage = 562,
        lastVisiblePage = 562,
        earlierTargetAyahsEstimate = 0
      )
    ).isEqualTo(5 to 30)

    assertThat(
      HafizPageProgress.resolveScopedDisplayCounts(
        pageRevealedAyahs = 3,
        pageTotalAyahs = 14,
        scopeTotalAyahs = 30,
        scopeStartPage = 562,
        scopeEndPage = 564,
        firstVisiblePage = 563,
        lastVisiblePage = 563,
        earlierTargetAyahsEstimate = 12
      )
    ).isEqualTo(15 to 30)

    assertThat(
      HafizPageProgress.resolveScopedDisplayCounts(
        pageRevealedAyahs = 4,
        pageTotalAyahs = 4,
        scopeTotalAyahs = 30,
        scopeStartPage = 562,
        scopeEndPage = 564,
        firstVisiblePage = 564,
        lastVisiblePage = 564,
        earlierTargetAyahsEstimate = 26
      )
    ).isEqualTo(30 to 30)
  }
}
