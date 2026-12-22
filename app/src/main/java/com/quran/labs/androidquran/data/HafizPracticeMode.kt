package com.quran.labs.androidquran.data

/**
 * First-class Hifz practice modes.
 *
 * Beside [CUSTOM], visual masking style and touch/swipe gestures are bound to the active mode.
 * Defaults to [MURAJAAH].
 */
enum class HafizPracticeMode(
  val key: String,
  val isCustom: Boolean,
  val boundModeType: HafizModeType,
  val boundCoverStyle: HafizCoverStyle,
  val boundShowAyahNumbers: Boolean,
  val boundShortPressStyle: HafizRevealStyle,
  val boundLongPressStyle: HafizRevealStyle,
  val boundSwipeEnabled: Boolean,
  val allowFirstWords: Boolean,
  val defaultFirstWords: Int
) {
  MURAJAAH(
    key = "murajaah",
    isCustom = false,
    boundModeType = HafizModeType.PAGE,
    boundCoverStyle = HafizCoverStyle.SUBTLE_TINT,
    boundShowAyahNumbers = true,
    boundShortPressStyle = HafizRevealStyle.REVEAL,
    boundLongPressStyle = HafizRevealStyle.PEEK,
    boundSwipeEnabled = true,
    allowFirstWords = true,
    defaultFirstWords = 0
  ),

  LEARNING(
    key = "learning",
    isCustom = false,
    boundModeType = HafizModeType.PAGE,
    boundCoverStyle = HafizCoverStyle.SUBTLE_TINT,
    boundShowAyahNumbers = true,
    boundShortPressStyle = HafizRevealStyle.WORD_BY_WORD,
    boundLongPressStyle = HafizRevealStyle.REVEAL,
    boundSwipeEnabled = true,
    allowFirstWords = true,
    defaultFirstWords = 1
  ),

  EXAM(
    key = "exam",
    isCustom = false,
    boundModeType = HafizModeType.PAGE,
    boundCoverStyle = HafizCoverStyle.BLANK,
    boundShowAyahNumbers = false,
    boundShortPressStyle = HafizRevealStyle.REVEAL,
    boundLongPressStyle = HafizRevealStyle.NONE,
    boundSwipeEnabled = true,
    allowFirstWords = false,
    defaultFirstWords = 0
  ),

  CUSTOM(
    key = "custom",
    isCustom = true,
    boundModeType = HafizModeType.PAGE,
    boundCoverStyle = HafizCoverStyle.SUBTLE_TINT,
    boundShowAyahNumbers = true,
    boundShortPressStyle = HafizRevealStyle.REVEAL,
    boundLongPressStyle = HafizRevealStyle.PEEK,
    boundSwipeEnabled = true,
    allowFirstWords = true,
    defaultFirstWords = 0
  );

  companion object {
    @JvmStatic
    fun fromKey(key: String?): HafizPracticeMode =
      entries.firstOrNull { it.key == key } ?: MURAJAAH
  }
}
