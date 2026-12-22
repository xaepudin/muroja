package com.quran.labs.androidquran.ui.hafiz

import com.google.common.truth.Truth.assertThat
import com.quran.labs.androidquran.data.HafizCoverStyle
import com.quran.labs.androidquran.data.HafizModeType
import com.quran.labs.androidquran.data.HafizPracticeMode
import com.quran.labs.androidquran.data.HafizRevealStyle
import org.junit.Test

class HafizPracticeModeTest {

  @Test
  fun murajaahModeIsDefaultAndBindsSubtleTintAndHoldToPeek() {
    val mode = HafizPracticeMode.MURAJAAH
    assertThat(mode.isCustom).isFalse()
    assertThat(mode.boundCoverStyle).isEqualTo(HafizCoverStyle.SUBTLE_TINT)
    assertThat(mode.boundShowAyahNumbers).isTrue()
    assertThat(mode.boundShortPressStyle).isEqualTo(HafizRevealStyle.REVEAL)
    assertThat(mode.boundLongPressStyle).isEqualTo(HafizRevealStyle.PEEK)
    assertThat(mode.allowFirstWords).isTrue()
    assertThat(mode.defaultFirstWords).isEqualTo(0)
    assertThat(HafizPracticeMode.fromKey(null)).isEqualTo(HafizPracticeMode.MURAJAAH)
    assertThat(HafizPracticeMode.fromKey("unknown")).isEqualTo(HafizPracticeMode.MURAJAAH)
  }

  @Test
  fun learningModeBindsSubtleTintAndWordByWord() {
    val mode = HafizPracticeMode.LEARNING
    assertThat(mode.isCustom).isFalse()
    assertThat(mode.boundModeType).isEqualTo(HafizModeType.PAGE)
    assertThat(mode.boundCoverStyle).isEqualTo(HafizCoverStyle.SUBTLE_TINT)
    assertThat(mode.boundShowAyahNumbers).isTrue()
    assertThat(mode.boundShortPressStyle).isEqualTo(HafizRevealStyle.WORD_BY_WORD)
    assertThat(mode.boundLongPressStyle).isEqualTo(HafizRevealStyle.REVEAL)
    assertThat(mode.allowFirstWords).isTrue()
    assertThat(mode.defaultFirstWords).isEqualTo(1)
  }

  @Test
  fun examModeLocksStrictBlankPaperAndDisablesHintsAndLongPress() {
    val mode = HafizPracticeMode.EXAM
    assertThat(mode.isCustom).isFalse()
    assertThat(mode.boundCoverStyle).isEqualTo(HafizCoverStyle.BLANK)
    assertThat(mode.boundShowAyahNumbers).isFalse()
    assertThat(mode.boundShortPressStyle).isEqualTo(HafizRevealStyle.REVEAL)
    assertThat(mode.boundLongPressStyle).isEqualTo(HafizRevealStyle.NONE)
    assertThat(mode.boundSwipeEnabled).isTrue()
    assertThat(mode.allowFirstWords).isFalse()
    assertThat(mode.defaultFirstWords).isEqualTo(0)
  }

  @Test
  fun customModeIsUnlocked() {
    assertThat(HafizPracticeMode.CUSTOM.isCustom).isTrue()
    assertThat(HafizPracticeMode.fromKey("exam")).isEqualTo(HafizPracticeMode.EXAM)
    assertThat(HafizPracticeMode.fromKey("learning")).isEqualTo(HafizPracticeMode.LEARNING)
    assertThat(HafizPracticeMode.fromKey("custom")).isEqualTo(HafizPracticeMode.CUSTOM)
  }
}
