package com.quran.mobile.collection

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.quran.data.di.AppScope
import com.quran.data.model.SuraAyah
import com.quran.mobile.collection.model.HifzEntry
import com.quran.mobile.collection.model.HifzPageStatus
import com.quran.mobile.collection.model.HifzReviewLog
import com.quran.mobile.collection.model.HifzTargetType
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Local persistence for user-curated Hifz targets (Surah, Juz, Page/Range, or Custom Ayah range)
 * powered by FSRS-lite spaced repetition and review consistency logging.
 */
@SingleIn(AppScope::class)
class HifzEntryDao @Inject constructor(
  private val database: CollectionsDatabase
) {
  private val queries
    get() = database.hifzEntryQueries
  private val reviewLogQueries
    get() = database.hifzReviewLogQueries

  fun entriesFlow(): Flow<List<HifzEntry>> {
    return queries.allHifzEntries()
      .asFlow()
      .mapToList(Dispatchers.IO)
      .map { rows -> rows.map { it.toModel() } }
      .distinctUntilChanged()
  }

  fun entryFlow(entryId: Long): Flow<HifzEntry?> {
    return queries.hifzEntryById(entryId)
      .asFlow()
      .mapToOneOrNull(Dispatchers.IO)
      .map { row -> row?.toModel() }
      .distinctUntilChanged()
  }

  fun entriesCoveringPageFlow(page: Int): Flow<List<HifzEntry>> {
    return queries.hifzEntriesCoveringPage(page.toLong(), page.toLong())
      .asFlow()
      .mapToList(Dispatchers.IO)
      .map { rows -> rows.map { it.toModel() } }
      .distinctUntilChanged()
  }

  /** Streams review logs over the last [lookbackDays] days for consistency streak calculation. */
  fun recentReviewLogsFlow(lookbackDays: Int = 90): Flow<List<HifzReviewLog>> {
    val since = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(lookbackDays.toLong())
    return reviewLogQueries.recentReviewLogs(since)
      .asFlow()
      .mapToList(Dispatchers.IO)
      .map { rows ->
        rows.map {
          HifzReviewLog(
            id = it._id,
            entryId = it.entry_id,
            strength = it.strength.toInt(),
            reviewedAt = it.reviewed_at,
            pagesCount = it.pages_count.toInt()
          )
        }
      }
      .distinctUntilChanged()
  }

  suspend fun entries(): List<HifzEntry> = withContext(Dispatchers.IO) {
    queries.allHifzEntries().executeAsList().map { it.toModel() }
  }

  suspend fun entry(entryId: Long): HifzEntry? = withContext(Dispatchers.IO) {
    queries.hifzEntryById(entryId).executeAsOneOrNull()?.toModel()
  }

  suspend fun addEntry(
    title: String,
    targetType: HifzTargetType,
    start: SuraAyah,
    end: SuraAyah,
    startPage: Int,
    endPage: Int,
    status: HifzPageStatus = HifzPageStatus.LEARNING,
    note: String = "",
    dailyGoalPages: Double = 0.0,
    nowMillis: Long = System.currentTimeMillis()
  ): Long = withContext(Dispatchers.IO) {
    val cleanTitle = title.trim()
    val cleanNote = note.trim()
    val orderedStart = minOf(start, end)
    val orderedEnd = maxOf(start, end)
    val orderedStartPage = minOf(startPage, endPage)
    val orderedEndPage = maxOf(startPage, endPage)
    val initialSchedule = if (status == HifzPageStatus.MEMORIZED) {
      HifzSrsScheduler.computeNext(strength = 2, currentStabilityDays = 0.0)
    } else {
      null
    }
    val initialNextReview = initialSchedule?.let {
      nowMillis + TimeUnit.DAYS.toMillis(it.intervalDays.toLong())
    } ?: 0L
    val initialLastReviewed = if (status == HifzPageStatus.MEMORIZED) nowMillis else 0L
    queries.transactionWithResult {
      val existing = queries.hifzEntryByRange(
        start_sura = orderedStart.sura.toLong(),
        start_ayah = orderedStart.ayah.toLong(),
        end_sura = orderedEnd.sura.toLong(),
        end_ayah = orderedEnd.ayah.toLong()
      ).executeAsOneOrNull()
      if (existing != null) {
        return@transactionWithResult existing._id
      }
      queries.insertHifzEntry(
        title = cleanTitle,
        target_type = targetType.name,
        start_sura = orderedStart.sura.toLong(),
        start_ayah = orderedStart.ayah.toLong(),
        end_sura = orderedEnd.sura.toLong(),
        end_ayah = orderedEnd.ayah.toLong(),
        start_page = orderedStartPage.toLong(),
        end_page = orderedEndPage.toLong(),
        status = status.name,
        strength = 2L,
        review_count = 0L,
        last_reviewed_at = initialLastReviewed,
        next_review_at = initialNextReview,
        created_at = nowMillis,
        note = cleanNote,
        stability_days = initialSchedule?.stabilityDays ?: 0.0,
        ease_factor = initialSchedule?.easeFactor ?: HifzSrsScheduler.DEFAULT_EASE,
        lapse_count = 0L,
        streak = initialSchedule?.streak?.toLong() ?: 0L,
        daily_goal_pages = dailyGoalPages.coerceAtLeast(0.0)
      )
      queries.lastInsertedHifzEntryId().executeAsOne()
    }
  }

  /**
   * Inserts a new Hifz target only if no entry with the same `(start, end)` range already exists.
   * Returns the new entry ID, or `null` if a duplicate range is already present.
   */
  suspend fun addEntryIfNotExists(
    title: String,
    targetType: HifzTargetType,
    start: SuraAyah,
    end: SuraAyah,
    startPage: Int,
    endPage: Int,
    status: HifzPageStatus = HifzPageStatus.LEARNING,
    note: String = "",
    dailyGoalPages: Double = 0.0,
    nowMillis: Long = System.currentTimeMillis()
  ): Long? = withContext(Dispatchers.IO) {
    val cleanTitle = title.trim()
    val cleanNote = note.trim()
    val orderedStart = minOf(start, end)
    val orderedEnd = maxOf(start, end)
    val orderedStartPage = minOf(startPage, endPage)
    val orderedEndPage = maxOf(startPage, endPage)
    val initialSchedule = if (status == HifzPageStatus.MEMORIZED) {
      HifzSrsScheduler.computeNext(strength = 2, currentStabilityDays = 0.0)
    } else {
      null
    }
    val initialNextReview = initialSchedule?.let {
      nowMillis + TimeUnit.DAYS.toMillis(it.intervalDays.toLong())
    } ?: 0L
    val initialLastReviewed = if (status == HifzPageStatus.MEMORIZED) nowMillis else 0L
    queries.transactionWithResult {
      val existing = queries.hifzEntryByRange(
        start_sura = orderedStart.sura.toLong(),
        start_ayah = orderedStart.ayah.toLong(),
        end_sura = orderedEnd.sura.toLong(),
        end_ayah = orderedEnd.ayah.toLong()
      ).executeAsOneOrNull()
      if (existing != null) {
        return@transactionWithResult null
      }
      queries.insertHifzEntry(
        title = cleanTitle,
        target_type = targetType.name,
        start_sura = orderedStart.sura.toLong(),
        start_ayah = orderedStart.ayah.toLong(),
        end_sura = orderedEnd.sura.toLong(),
        end_ayah = orderedEnd.ayah.toLong(),
        start_page = orderedStartPage.toLong(),
        end_page = orderedEndPage.toLong(),
        status = status.name,
        strength = 2L,
        review_count = 0L,
        last_reviewed_at = initialLastReviewed,
        next_review_at = initialNextReview,
        created_at = nowMillis,
        note = cleanNote,
        stability_days = initialSchedule?.stabilityDays ?: 0.0,
        ease_factor = initialSchedule?.easeFactor ?: HifzSrsScheduler.DEFAULT_EASE,
        lapse_count = 0L,
        streak = initialSchedule?.streak?.toLong() ?: 0L,
        daily_goal_pages = dailyGoalPages.coerceAtLeast(0.0)
      )
      queries.lastInsertedHifzEntryId().executeAsOne()
    }
  }

  suspend fun logReview(
    entryId: Long,
    strength: Int,
    nowMillis: Long = System.currentTimeMillis()
  ) = withContext(Dispatchers.IO) {
    val clampedStrength = strength.coerceIn(1, 3)
    queries.transaction {
      val existing = queries.hifzEntryById(entryId).executeAsOneOrNull() ?: return@transaction
      val nextCount = existing.review_count.toInt() + 1
      val schedule = HifzSrsScheduler.computeNext(
        strength = clampedStrength,
        currentStabilityDays = existing.stability_days,
        currentEase = existing.ease_factor,
        currentStreak = existing.streak.toInt(),
        currentLapses = existing.lapse_count.toInt()
      )
      val nextReview = nowMillis + TimeUnit.DAYS.toMillis(schedule.intervalDays.toLong())
      queries.updateHifzEntryReview(
        status = HifzPageStatus.MEMORIZED.name,
        strength = clampedStrength.toLong(),
        review_count = nextCount.toLong(),
        last_reviewed_at = nowMillis,
        next_review_at = nextReview,
        stability_days = schedule.stabilityDays,
        ease_factor = schedule.easeFactor,
        lapse_count = schedule.lapseCount.toLong(),
        streak = schedule.streak.toLong(),
        _id = entryId
      )
      val pages = (existing.end_page - existing.start_page + 1L).coerceAtLeast(1L)
      reviewLogQueries.insertReviewLog(
        entry_id = entryId,
        strength = clampedStrength.toLong(),
        reviewed_at = nowMillis,
        pages_count = pages
      )
    }
  }

  suspend fun markLearning(entryId: Long) = withContext(Dispatchers.IO) {
    queries.transaction {
      val existing = queries.hifzEntryById(entryId).executeAsOneOrNull() ?: return@transaction
      queries.updateHifzEntryReview(
        status = HifzPageStatus.LEARNING.name,
        strength = existing.strength,
        review_count = existing.review_count,
        last_reviewed_at = existing.last_reviewed_at,
        next_review_at = 0L,
        stability_days = existing.stability_days,
        ease_factor = existing.ease_factor,
        lapse_count = existing.lapse_count,
        streak = 0L,
        _id = entryId
      )
    }
  }

  suspend fun updateDetails(
    entryId: Long,
    title: String,
    note: String,
    dailyGoalPages: Double? = null
  ) = withContext(Dispatchers.IO) {
    queries.transaction {
      val existing = queries.hifzEntryById(entryId).executeAsOneOrNull() ?: return@transaction
      queries.updateHifzEntryDetails(
        title = title.trim(),
        note = note.trim(),
        daily_goal_pages = (dailyGoalPages ?: existing.daily_goal_pages).coerceAtLeast(0.0),
        _id = entryId
      )
    }
  }

  suspend fun deleteEntry(entryId: Long) = withContext(Dispatchers.IO) {
    queries.deleteHifzEntry(entryId)
  }

  /**
   * Imports Hifz targets while preserving their review history and skipping any target whose
   * `(targetType, start, end)` already exists locally. Returns the number of newly inserted entries.
   */
  suspend fun importEntries(entries: List<HifzEntry>): Int = withContext(Dispatchers.IO) {
    if (entries.isEmpty()) return@withContext 0
    val now = System.currentTimeMillis()
    queries.transactionWithResult {
      val existingKeys = queries.allHifzEntries().executeAsList().mapTo(mutableSetOf()) { row ->
        EntryKey(
          start = SuraAyah(row.start_sura.toInt(), row.start_ayah.toInt()),
          end = SuraAyah(row.end_sura.toInt(), row.end_ayah.toInt())
        )
      }
      var inserted = 0
      for (entry in entries) {
        val cleanTitle = entry.title.trim()
        if (cleanTitle.isEmpty()) continue
        if (entry.start.sura !in 1..114 || entry.end.sura !in 1..114 ||
          entry.start.ayah < 1 || entry.end.ayah < 1
        ) {
          continue
        }
        val orderedStart = minOf(entry.start, entry.end)
        val orderedEnd = maxOf(entry.start, entry.end)
        val key = EntryKey(orderedStart, orderedEnd)
        if (!existingKeys.add(key)) continue

        val orderedStartPage = minOf(entry.startPage, entry.endPage).coerceAtLeast(1)
        val orderedEndPage = maxOf(entry.startPage, entry.endPage).coerceAtLeast(orderedStartPage)
        queries.insertHifzEntry(
          title = cleanTitle,
          target_type = entry.targetType.name,
          start_sura = orderedStart.sura.toLong(),
          start_ayah = orderedStart.ayah.toLong(),
          end_sura = orderedEnd.sura.toLong(),
          end_ayah = orderedEnd.ayah.toLong(),
          start_page = orderedStartPage.toLong(),
          end_page = orderedEndPage.toLong(),
          status = entry.status.name,
          strength = entry.strength.coerceIn(1, 3).toLong(),
          review_count = entry.reviewCount.coerceAtLeast(0).toLong(),
          last_reviewed_at = entry.lastReviewedAt.coerceAtLeast(0L),
          next_review_at = entry.nextReviewAt.coerceAtLeast(0L),
          created_at = if (entry.createdAt > 0L) entry.createdAt else now + inserted,
          note = entry.note.trim(),
          stability_days = entry.stabilityDays.coerceAtLeast(0.0),
          ease_factor = if (entry.easeFactor <= 0.0) HifzSrsScheduler.DEFAULT_EASE else entry.easeFactor,
          lapse_count = entry.lapseCount.coerceAtLeast(0).toLong(),
          streak = entry.streak.coerceAtLeast(0).toLong(),
          daily_goal_pages = entry.dailyGoalPages.coerceAtLeast(0.0)
        )
        inserted++
      }
      inserted
    }
  }

  private data class EntryKey(
    val start: SuraAyah,
    val end: SuraAyah
  )

  private fun Hifz_entries.toModel() = HifzEntry(
    id = _id,
    title = title,
    targetType = HifzTargetType.fromKey(target_type),
    start = SuraAyah(start_sura.toInt(), start_ayah.toInt()),
    end = SuraAyah(end_sura.toInt(), end_ayah.toInt()),
    startPage = start_page.toInt(),
    endPage = end_page.toInt(),
    status = HifzPageStatus.fromKey(status),
    strength = strength.toInt(),
    reviewCount = review_count.toInt(),
    lastReviewedAt = last_reviewed_at,
    nextReviewAt = next_review_at,
    createdAt = created_at,
    note = note,
    stabilityDays = stability_days,
    easeFactor = ease_factor,
    lapseCount = lapse_count.toInt(),
    streak = streak.toInt(),
    dailyGoalPages = daily_goal_pages
  )

  companion object {
    /**
     * Computes consecutive calendar days with at least one logged review (counting today if
     * reviewed today, or continuing from yesterday so an unreviewed morning doesn't prematurely
     * show 0).
     */
    fun computeConsistencyStreakDays(
      logs: List<HifzReviewLog>,
      nowMillis: Long = System.currentTimeMillis()
    ): Int {
      if (logs.isEmpty()) return 0
      val dayIndices = logs.mapTo(HashSet()) { localDayIndex(it.reviewedAt) }
      val today = localDayIndex(nowMillis)
      var cursor = when {
        today in dayIndices -> today
        (today - 1) in dayIndices -> today - 1
        else -> return 0
      }
      var streak = 0
      while (cursor in dayIndices) {
        streak++
        cursor--
      }
      return streak
    }

    private fun localDayIndex(millis: Long): Int {
      val cal = Calendar.getInstance().apply { timeInMillis = millis }
      val year = cal.get(Calendar.YEAR)
      val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
      return year * 400 + dayOfYear
    }
  }
}
