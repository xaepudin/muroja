package com.quran.labs.androidquran.data

/**
 * User-customizable vertical density for index lists across the app
 * (Surahs, Juz, Hifz library, Collections library, and Reading Bookmarks).
 */
enum class ListRowDensity(
  val key: String,
  val rowMinHeightDp: Int,
  val composeVerticalPaddingDp: Int,
  val xmlVerticalPaddingDp: Int,
  val badgeSizeDp: Int,
  val spineHeightDp: Int,
  val titleSp: Float,
  val juzArabicSp: Float,
  val subtitleSp: Float,
  val badgeTextSp: Float
) {
  COMPACT(
    key = "compact",
    rowMinHeightDp = 52,
    composeVerticalPaddingDp = 10,
    xmlVerticalPaddingDp = 7,
    badgeSizeDp = 30,
    spineHeightDp = 28,
    titleSp = 14f,
    juzArabicSp = 17f,
    subtitleSp = 11.5f,
    badgeTextSp = 12f
  ),
  STANDARD(
    key = "standard",
    rowMinHeightDp = 64,
    composeVerticalPaddingDp = 14,
    xmlVerticalPaddingDp = 10,
    badgeSizeDp = 36,
    spineHeightDp = 34,
    titleSp = 15.5f,
    juzArabicSp = 19.5f,
    subtitleSp = 12.5f,
    badgeTextSp = 13.5f
  ),
  COMFORTABLE(
    key = "comfortable",
    rowMinHeightDp = 76,
    composeVerticalPaddingDp = 18,
    xmlVerticalPaddingDp = 14,
    badgeSizeDp = 40,
    spineHeightDp = 40,
    titleSp = 16.5f,
    juzArabicSp = 21.5f,
    subtitleSp = 13.5f,
    badgeTextSp = 14f
  );

  companion object {
    const val DEFAULT_KEY = "standard"

    fun fromKey(key: String?): ListRowDensity {
      return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: STANDARD
    }
  }
}
