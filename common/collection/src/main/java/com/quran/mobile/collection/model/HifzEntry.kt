package com.quran.mobile.collection.model

import com.quran.data.model.SuraAyah
import com.quran.mobile.collection.HifzSrsScheduler
import java.util.concurrent.TimeUnit
import kotlin.math.pow

enum class HifzTargetType {
  SURAH,
  JUZ,
  PAGE,
  AYAH_RANGE;

  companion object {
    fun fromKey(raw: String?): HifzTargetType =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AYAH_RANGE
  }
}

/**
 * An explicit Hifz memorization target added by the user (a surah, juz, page/page range, or custom
 * ayah range) along with its learning/memorized state, FSRS-lite memory stability, and Muraja'ah
 * review schedule.
 */
data class HifzEntry(
  val id: Long,
  val title: String,
  val targetType: HifzTargetType,
  val start: SuraAyah,
  val end: SuraAyah,
  val startPage: Int,
  val endPage: Int,
  val status: HifzPageStatus,
  val strength: Int,
  val reviewCount: Int,
  val lastReviewedAt: Long,
  val nextReviewAt: Long,
  val createdAt: Long,
  val note: String = "",
  val stabilityDays: Double = 0.0,
  val easeFactor: Double = HifzSrsScheduler.DEFAULT_EASE,
  val lapseCount: Int = 0,
  val streak: Int = 0,
  val dailyGoalPages: Double = 0.0
) {
  val isMemorized: Boolean get() = status == HifzPageStatus.MEMORIZED
  val isLearning: Boolean get() = status == HifzPageStatus.LEARNING
  val pageCount: Int get() = (endPage - startPage + 1).coerceAtLeast(1)

  fun isDue(nowMillis: Long = System.currentTimeMillis()): Boolean =
    isMemorized && nextReviewAt > 0L && nextReviewAt <= nowMillis

  fun coversPage(page: Int): Boolean = page in startPage..endPage

  /**
   * Smooth predicted recall freshness in `0f..1f` (`1.0` immediately after review, `0.5` at the
   * scheduled due date, decaying smoothly when overdue). Returns `0f` for unreviewed learning items.
   */
  fun memoryFreshness(nowMillis: Long = System.currentTimeMillis()): Float {
    if (!isMemorized || lastReviewedAt <= 0L) return 0f
    val dayMs = TimeUnit.DAYS.toMillis(1).toDouble()
    val elapsedDays = ((nowMillis - lastReviewedAt).coerceAtLeast(0L)) / dayMs
    val scheduledSpan = if (nextReviewAt > lastReviewedAt) {
      (nextReviewAt - lastReviewedAt) / dayMs
    } else {
      0.0
    }
    val effectiveStability = maxOf(stabilityDays, scheduledSpan, 1.0)
    return 2.0.pow(-elapsedDays / effectiveStability).toFloat().coerceIn(0.05f, 1f)
  }

  /** Preview of how many days until the next review if logged at [ratingStrength] right now. */
  fun previewNextIntervalDays(ratingStrength: Int): Int {
    return HifzSrsScheduler.computeNext(
      strength = ratingStrength,
      currentStabilityDays = stabilityDays,
      currentEase = easeFactor,
      currentStreak = streak,
      currentLapses = lapseCount
    ).intervalDays
  }

  /** Estimated days to finish this target at [dailyGoalPages], or `null` if no daily pace is set. */
  fun estimatedDaysToFinish(): Int? {
    if (dailyGoalPages <= 0.0) return null
    return kotlin.math.ceil(pageCount / dailyGoalPages).toInt().coerceAtLeast(1)
  }
}
