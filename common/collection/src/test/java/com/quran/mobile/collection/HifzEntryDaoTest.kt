package com.quran.mobile.collection

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.google.common.truth.Truth.assertThat
import com.quran.data.model.SuraAyah
import com.quran.mobile.collection.model.HifzPageStatus
import com.quran.mobile.collection.model.HifzTargetType
import com.quran.mobile.collection.model.WeakAyahTag
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

class HifzEntryDaoTest {
  private lateinit var db: CollectionsDatabase
  private lateinit var dao: HifzEntryDao
  private lateinit var weakAyahDao: HifzWeakAyahDao
  private lateinit var collectionDao: AyahCollectionDao

  @Before
  fun setUp() {
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    CollectionsDatabase.Schema.create(driver)
    db = CollectionsDatabase(driver)
    dao = HifzEntryDao(db)
    weakAyahDao = HifzWeakAyahDao(db)
    collectionDao = AyahCollectionDao(db)
  }

  @Test
  fun `add, query by page, review, mark learning, and delete entries`() = runTest {
    val t0 = 1_700_000_000_000L
    val surahId = dao.addEntry(
      title = "Al-Mulk",
      targetType = HifzTargetType.SURAH,
      start = SuraAyah(67, 1),
      end = SuraAyah(67, 30),
      startPage = 562,
      endPage = 564,
      status = HifzPageStatus.LEARNING,
      note = "First 10 ayahs solid",
      dailyGoalPages = 0.5,
      nowMillis = t0
    )
    val ayahId = dao.addEntry(
      title = "Ayat al-Kursi",
      targetType = HifzTargetType.AYAH_RANGE,
      start = SuraAyah(2, 255),
      end = SuraAyah(2, 257),
      startPage = 42,
      endPage = 42,
      status = HifzPageStatus.MEMORIZED,
      nowMillis = t0 + 1000L
    )

    val all = dao.entries()
    assertThat(all).hasSize(2)
    assertThat(all.map { it.id }).containsExactly(ayahId, surahId).inOrder()
    assertThat(all[1].estimatedDaysToFinish()).isEqualTo(6)

    val covering563 = dao.entriesCoveringPageFlow(563).first()
    assertThat(covering563.map { it.id }).containsExactly(surahId)

    dao.logReview(surahId, strength = 3, nowMillis = t0 + 2000L)
    val reviewed = dao.entry(surahId)!!
    assertThat(reviewed.status).isEqualTo(HifzPageStatus.MEMORIZED)
    assertThat(reviewed.strength).isEqualTo(3)
    assertThat(reviewed.reviewCount).isEqualTo(1)
    assertThat(reviewed.streak).isEqualTo(1)
    assertThat(reviewed.nextReviewAt).isEqualTo(t0 + 2000L + TimeUnit.DAYS.toMillis(7))
    assertThat(reviewed.memoryFreshness(t0 + 2000L)).isWithin(0.01f).of(1f)

    // Lapse (Needs work) resets streak and halves stability instead of jumping to 30d next time
    dao.logReview(surahId, strength = 1, nowMillis = t0 + TimeUnit.DAYS.toMillis(7))
    val lapsed = dao.entry(surahId)!!
    assertThat(lapsed.streak).isEqualTo(0)
    assertThat(lapsed.lapseCount).isEqualTo(1)
    assertThat(lapsed.nextReviewAt)
      .isEqualTo(t0 + TimeUnit.DAYS.toMillis(7) + TimeUnit.DAYS.toMillis(1))

    // Next solid rebuilds safely (<= 7 days), not 30 days
    val rebuiltInterval = lapsed.previewNextIntervalDays(3)
    assertThat(rebuiltInterval).isAtMost(7)
    assertThat(rebuiltInterval).isAtLeast(3)

    dao.markLearning(surahId)
    val learningAgain = dao.entry(surahId)!!
    assertThat(learningAgain.status).isEqualTo(HifzPageStatus.LEARNING)
    assertThat(learningAgain.nextReviewAt).isEqualTo(0L)

    dao.updateDetails(surahId, "Surah Al-Mulk", "Daily night review", dailyGoalPages = 1.0)
    val edited = dao.entry(surahId)!!
    assertThat(edited.title).isEqualTo("Surah Al-Mulk")
    assertThat(edited.note).isEqualTo("Daily night review")
    assertThat(edited.dailyGoalPages).isWithin(0.01).of(1.0)

    dao.deleteEntry(ayahId)
    assertThat(dao.entries().map { it.id }).containsExactly(surahId)
  }

  @Test
  fun `add and query juz target entry`() = runTest {
    val juzId = dao.addEntry(
      title = "Juz 30",
      targetType = HifzTargetType.JUZ,
      start = SuraAyah(78, 1),
      end = SuraAyah(114, 6),
      startPage = 582,
      endPage = 604,
      status = HifzPageStatus.LEARNING
    )

    val loaded = dao.entry(juzId)!!
    assertThat(loaded.targetType).isEqualTo(HifzTargetType.JUZ)
    assertThat(loaded.start).isEqualTo(SuraAyah(78, 1))
    assertThat(loaded.end).isEqualTo(SuraAyah(114, 6))
    assertThat(loaded.startPage).isEqualTo(582)
    assertThat(loaded.endPage).isEqualTo(604)

    val covering600 = dao.entriesCoveringPageFlow(600).first()
    assertThat(covering600.map { it.id }).containsExactly(juzId)
  }

  @Test
  fun `flag, list, and resolve weak ayahs`() = runTest {
    weakAyahDao.flagAyah(SuraAyah(67, 14), WeakAyahTag.MUTASHABIHAT, "Similar ending")
    weakAyahDao.flagAyah(SuraAyah(2, 255), WeakAyahTag.TRANSITION, "Page break")

    val active = weakAyahDao.activeWeakAyahsFlow().first()
    assertThat(active).hasSize(2)
    assertThat(active.map { it.suraAyah })
      .containsExactly(SuraAyah(2, 255), SuraAyah(67, 14))
      .inOrder()

    weakAyahDao.resolveWeakAyah(active.first().id)
    val remaining = weakAyahDao.activeWeakAyahs()
    assertThat(remaining).hasSize(1)
    assertThat(remaining.single().suraAyah).isEqualTo(SuraAyah(67, 14))
  }

  @Test
  fun `persists pinned collections and daily wird checklist progress`() = runTest {
    val normalId = collectionDao.createCollection("Al-Kahf")
    val pinnedWirdId = collectionDao.createCollection("Morning Adhkar", pinned = true, isWird = true)
    val entryId = collectionDao.addEntry(
      collectionId = pinnedWirdId,
      name = "Al-Ikhlas",
      start = SuraAyah(112, 1),
      end = SuraAyah(112, 4),
      targetCount = 3
    )

    val list = collectionDao.collections()
    assertThat(list.map { it.id }).containsExactly(pinnedWirdId, normalId).inOrder()
    assertThat(list.first().pinned).isTrue()
    assertThat(list.first().isWird).isTrue()
    assertThat(collectionDao.entries(pinnedWirdId).single().targetCount).isEqualTo(3)

    collectionDao.setWirdCount(entryId, completedCount = 2, dayKey = "2026-12-22")
    val progress = collectionDao.wirdProgressFlow(pinnedWirdId, "2026-12-22").first()
    assertThat(progress[entryId]).isEqualTo(2)

    // Different day starts fresh
    val tomorrow = collectionDao.wirdProgressFlow(pinnedWirdId, "2026-12-23").first()
    assertThat(tomorrow).isEmpty()

    collectionDao.resetWirdForCollection(pinnedWirdId, "2026-12-22")
    assertThat(collectionDao.wirdProgressFlow(pinnedWirdId, "2026-12-22").first()).isEmpty()
  }

  @Test
  fun `prevents duplicate hifz entries for the same ayah range`() = runTest {
    val firstId = dao.addEntryIfNotExists(
      title = "Surah Al-Ikhlas",
      targetType = HifzTargetType.SURAH,
      start = SuraAyah(112, 1),
      end = SuraAyah(112, 4),
      startPage = 604,
      endPage = 604
    )
    assertThat(firstId).isNotNull()

    // Exact duplicate or same range under a different target type is rejected
    val duplicate = dao.addEntryIfNotExists(
      title = "Al-Ikhlas Range",
      targetType = HifzTargetType.AYAH_RANGE,
      start = SuraAyah(112, 4),
      end = SuraAyah(112, 1),
      startPage = 604,
      endPage = 604
    )
    assertThat(duplicate).isNull()

    // addEntry also returns existing ID instead of inserting a duplicate row
    val returnedId = dao.addEntry(
      title = "Al-Ikhlas Duplicate",
      targetType = HifzTargetType.SURAH,
      start = SuraAyah(112, 1),
      end = SuraAyah(112, 4),
      startPage = 604,
      endPage = 604
    )
    assertThat(returnedId).isEqualTo(firstId)
    assertThat(dao.entries()).hasSize(1)
  }
}
