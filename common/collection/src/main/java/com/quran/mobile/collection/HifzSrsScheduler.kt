package com.quran.mobile.collection

import kotlin.math.roundToInt

/**
 * FSRS-lite spaced repetition scheduler for Quran Muraja'ah.
 *
 * Unlike fixed review-count tables, this scheduler tracks per-target memory stability, ease,
 * streak, and lapses:
 * - Solid (3): expands interval smoothly using ease factor, capped at [MAX_INTERVAL_DAYS] so
 *   long-term Quran retention (Manzil) never drifts too far.
 * - Hesitated (2): reinforces at a slightly shortened stability without harshly resetting mastery.
 * - Needs work (1): schedules for tomorrow (1 day), resets streak, records a lapse, and cuts
 *   stability so the next Solid review rebuilds safely (e.g. 3–4 days) instead of jumping to 30d.
 */
object HifzSrsScheduler {
  const val DEFAULT_EASE = 2.2
  const val MIN_EASE = 1.4
  const val MAX_EASE = 3.0
  const val MAX_INTERVAL_DAYS = 60

  data class ScheduleResult(
    val intervalDays: Int,
    val stabilityDays: Double,
    val easeFactor: Double,
    val streak: Int,
    val lapseCount: Int
  )

  fun computeNext(
    strength: Int,
    currentStabilityDays: Double,
    currentEase: Double = DEFAULT_EASE,
    currentStreak: Int = 0,
    currentLapses: Int = 0
  ): ScheduleResult {
    val clampedStrength = strength.coerceIn(1, 3)
    val safeEase = if (currentEase <= 0.0) DEFAULT_EASE else currentEase.coerceIn(MIN_EASE, MAX_EASE)
    val isFirstScheduledReview = currentStabilityDays <= 0.0

    return when (clampedStrength) {
      1 -> {
        val nextStability = if (isFirstScheduledReview) {
          1.5
        } else {
          (currentStabilityDays * 0.4).coerceIn(1.5, 4.0)
        }
        ScheduleResult(
          intervalDays = 1,
          stabilityDays = nextStability,
          easeFactor = (safeEase - 0.25).coerceIn(MIN_EASE, MAX_EASE),
          streak = 0,
          lapseCount = currentLapses + 1
        )
      }

      2 -> {
        val nextStability = if (isFirstScheduledReview) {
          3.0
        } else {
          (currentStabilityDays * 0.75).coerceIn(2.0, 21.0)
        }
        val interval = nextStability.roundToInt().coerceIn(2, 21)
        ScheduleResult(
          intervalDays = interval,
          stabilityDays = nextStability,
          easeFactor = (safeEase - 0.08).coerceIn(MIN_EASE, MAX_EASE),
          streak = maxOf(1, currentStreak),
          lapseCount = currentLapses
        )
      }

      else -> {
        val nextStability = if (isFirstScheduledReview) {
          7.0
        } else if (currentStreak == 0) {
          // Rebuilding after a lapse: grow gently instead of jumping to a month.
          (currentStabilityDays * safeEase).coerceIn(3.0, 7.0)
        } else {
          val floor = maxOf(currentStabilityDays + 2.0, 4.0)
          (currentStabilityDays * safeEase).coerceIn(floor, MAX_INTERVAL_DAYS.toDouble())
        }
        val interval = nextStability.roundToInt().coerceIn(2, MAX_INTERVAL_DAYS)
        ScheduleResult(
          intervalDays = interval,
          stabilityDays = nextStability,
          easeFactor = (safeEase + 0.12).coerceIn(MIN_EASE, MAX_EASE),
          streak = currentStreak + 1,
          lapseCount = currentLapses
        )
      }
    }
  }
}
