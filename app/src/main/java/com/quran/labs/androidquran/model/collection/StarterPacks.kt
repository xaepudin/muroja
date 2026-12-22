package com.quran.labs.androidquran.model.collection

import android.content.Context
import androidx.annotation.StringRes
import com.quran.data.core.QuranInfo
import com.quran.data.model.SuraAyah
import com.quran.data.model.highlight.HighlightColor
import com.quran.labs.androidquran.R
import com.quran.mobile.collection.AyahCollectionDao
import com.quran.mobile.collection.HifzEntryDao
import com.quran.mobile.collection.model.HifzEntry
import com.quran.mobile.collection.model.HifzPageStatus
import com.quran.mobile.collection.model.HifzTargetType

/**
 * Curated starter packs offered for Collections (Du'as, Patience, Protection/Ruqyah Wird,
 * Friday Al-Kahf) and common Hifz targets.
 */
object StarterPacks {

  data class StarterDuaItem(
    @StringRes val nameRes: Int,
    val startSura: Int,
    val startAyah: Int,
    val endSura: Int = startSura,
    val endAyah: Int = startAyah,
    val targetCount: Int = 1
  )

  data class StarterCollectionPack(
    val id: String,
    @StringRes val nameRes: Int,
    @StringRes val noteRes: Int,
    val color: HighlightColor,
    val isWird: Boolean,
    val items: List<StarterDuaItem>
  )

  data class StarterHifzItem(
    @StringRes val titleRes: Int,
    val targetType: HifzTargetType,
    val startSura: Int,
    val startAyah: Int,
    val endSura: Int = startSura,
    val endAyah: Int
  )

  val QURANIC_DUAS: List<StarterDuaItem> = listOf(
    StarterDuaItem(R.string.starter_dua_acceptance, 2, 127),
    StarterDuaItem(R.string.starter_dua_goodness, 2, 201),
    StarterDuaItem(R.string.starter_dua_patience, 2, 250),
    StarterDuaItem(R.string.starter_dua_mercy_ease, 2, 286),
    StarterDuaItem(R.string.starter_dua_steadfast_heart, 3, 8),
    StarterDuaItem(R.string.starter_dua_righteous_offspring, 3, 38),
    StarterDuaItem(R.string.starter_dua_adam_repentance, 7, 23),
    StarterDuaItem(R.string.starter_dua_ibrahim_prayer, 14, 40, 14, 41),
    StarterDuaItem(R.string.starter_dua_parents, 17, 24),
    StarterDuaItem(R.string.starter_dua_kahf_guidance, 18, 10),
    StarterDuaItem(R.string.starter_dua_musa_clarity, 20, 25, 20, 28),
    StarterDuaItem(R.string.starter_dua_knowledge, 20, 114),
    StarterDuaItem(R.string.starter_dua_yunus_relief, 21, 87),
    StarterDuaItem(R.string.starter_dua_family_joy, 25, 74),
    StarterDuaItem(R.string.starter_dua_pure_hearts, 59, 10)
  )

  val PATIENCE_COMFORT: List<StarterDuaItem> = listOf(
    StarterDuaItem(R.string.starter_dua_patience, 2, 153, 2, 157),
    StarterDuaItem(R.string.starter_dua_mercy_ease, 2, 286, 2, 286),
    StarterDuaItem(R.string.starter_dua_yunus_relief, 21, 87, 21, 88),
    StarterDuaItem(R.string.starter_hifz_duha, 93, 1, 93, 11),
    StarterDuaItem(R.string.starter_dua_goodness, 94, 1, 94, 8)
  )

  val PROTECTION_RUQYAH: List<StarterDuaItem> = listOf(
    StarterDuaItem(R.string.starter_hifz_fatihah, 1, 1, 1, 7, targetCount = 1),
    StarterDuaItem(R.string.starter_hifz_kursi, 2, 255, 2, 255, targetCount = 1),
    StarterDuaItem(R.string.starter_hifz_baqarah_end, 2, 285, 2, 286, targetCount = 1),
    StarterDuaItem(R.string.starter_hifz_ikhlas, 112, 1, 112, 4, targetCount = 3),
    StarterDuaItem(R.string.starter_hifz_falaq, 113, 1, 113, 5, targetCount = 3),
    StarterDuaItem(R.string.starter_hifz_nas, 114, 1, 114, 6, targetCount = 3)
  )

  val FRIDAY_KAHF: List<StarterDuaItem> = listOf(
    StarterDuaItem(R.string.starter_hifz_kahf_first_10, 18, 1, 18, 10),
    StarterDuaItem(R.string.starter_dua_kahf_guidance, 18, 101, 18, 110)
  )

  val BEFORE_SLEEP_WIRD: List<StarterDuaItem> = listOf(
    StarterDuaItem(R.string.starter_hifz_kursi, 2, 255, 2, 255, targetCount = 1),
    StarterDuaItem(R.string.starter_hifz_baqarah_end, 2, 285, 2, 286, targetCount = 1),
    StarterDuaItem(R.string.starter_hifz_mulk, 67, 1, 67, 30, targetCount = 1),
    StarterDuaItem(R.string.starter_hifz_ikhlas, 112, 1, 112, 4, targetCount = 3),
    StarterDuaItem(R.string.starter_hifz_falaq, 113, 1, 113, 5, targetCount = 3),
    StarterDuaItem(R.string.starter_hifz_nas, 114, 1, 114, 6, targetCount = 3)
  )

  val GRATITUDE_TAWAKKUL: List<StarterDuaItem> = listOf(
    StarterDuaItem(R.string.starter_item_remember_allah, 2, 152),
    StarterDuaItem(R.string.starter_item_tawakkul_imran, 3, 159),
    StarterDuaItem(R.string.starter_item_hasbunallah, 3, 173),
    StarterDuaItem(R.string.starter_item_shukr_ibrahim, 14, 7),
    StarterDuaItem(R.string.starter_item_luqman_gratitude, 31, 12),
    StarterDuaItem(R.string.starter_item_talaq_provision, 65, 2, 65, 3)
  )

  val FAMILY_PARENTS: List<StarterDuaItem> = listOf(
    StarterDuaItem(R.string.starter_dua_righteous_offspring, 3, 38),
    StarterDuaItem(R.string.starter_dua_ibrahim_prayer, 14, 40, 14, 41),
    StarterDuaItem(R.string.starter_item_kindness_parents, 17, 23, 17, 24),
    StarterDuaItem(R.string.starter_dua_family_joy, 25, 74),
    StarterDuaItem(R.string.starter_item_ahqaf_parents, 46, 15)
  )

  val KNOWLEDGE_GUIDANCE: List<StarterDuaItem> = listOf(
    StarterDuaItem(R.string.starter_item_fatihah_guidance, 1, 5, 1, 7),
    StarterDuaItem(R.string.starter_dua_kahf_guidance, 18, 10),
    StarterDuaItem(R.string.starter_dua_musa_clarity, 20, 25, 20, 28),
    StarterDuaItem(R.string.starter_dua_knowledge, 20, 114),
    StarterDuaItem(R.string.starter_item_zumar_knowledge, 39, 9)
  )

  val COLLECTION_PACKS: List<StarterCollectionPack> = listOf(
    StarterCollectionPack(
      id = "duas",
      nameRes = R.string.starter_duas_collection_name,
      noteRes = R.string.starter_duas_collection_note,
      color = HighlightColor.GREEN,
      isWird = false,
      items = QURANIC_DUAS
    ),
    StarterCollectionPack(
      id = "protection_wird",
      nameRes = R.string.starter_pack_protection_name,
      noteRes = R.string.starter_pack_protection_note,
      color = HighlightColor.BLUE,
      isWird = true,
      items = PROTECTION_RUQYAH
    ),
    StarterCollectionPack(
      id = "before_sleep",
      nameRes = R.string.starter_pack_sleep_name,
      noteRes = R.string.starter_pack_sleep_note,
      color = HighlightColor.PURPLE,
      isWird = true,
      items = BEFORE_SLEEP_WIRD
    ),
    StarterCollectionPack(
      id = "patience",
      nameRes = R.string.starter_pack_patience_name,
      noteRes = R.string.starter_pack_patience_note,
      color = HighlightColor.YELLOW,
      isWird = false,
      items = PATIENCE_COMFORT
    ),
    StarterCollectionPack(
      id = "friday_kahf",
      nameRes = R.string.starter_pack_friday_name,
      noteRes = R.string.starter_pack_friday_note,
      color = HighlightColor.PURPLE,
      isWird = true,
      items = FRIDAY_KAHF
    ),
    StarterCollectionPack(
      id = "gratitude_tawakkul",
      nameRes = R.string.starter_pack_gratitude_name,
      noteRes = R.string.starter_pack_gratitude_note,
      color = HighlightColor.GREEN,
      isWird = false,
      items = GRATITUDE_TAWAKKUL
    ),
    StarterCollectionPack(
      id = "family_parents",
      nameRes = R.string.starter_pack_family_name,
      noteRes = R.string.starter_pack_family_note,
      color = HighlightColor.PINK,
      isWird = false,
      items = FAMILY_PARENTS
    ),
    StarterCollectionPack(
      id = "knowledge_guidance",
      nameRes = R.string.starter_pack_knowledge_name,
      noteRes = R.string.starter_pack_knowledge_note,
      color = HighlightColor.BLUE,
      isWird = false,
      items = KNOWLEDGE_GUIDANCE
    )
  )

  val COMMON_HIFZ_TARGETS: List<StarterHifzItem> = listOf(
    StarterHifzItem(R.string.starter_hifz_fatihah, HifzTargetType.SURAH, 1, 1, 1, 7),
    StarterHifzItem(R.string.starter_hifz_kursi, HifzTargetType.AYAH_RANGE, 2, 255, 2, 255),
    StarterHifzItem(R.string.starter_hifz_baqarah_end, HifzTargetType.AYAH_RANGE, 2, 285, 2, 286),
    StarterHifzItem(R.string.starter_hifz_kahf_first_10, HifzTargetType.AYAH_RANGE, 18, 1, 18, 10),
    StarterHifzItem(R.string.starter_hifz_mulk, HifzTargetType.SURAH, 67, 1, 67, 30),
    StarterHifzItem(R.string.starter_hifz_ala, HifzTargetType.SURAH, 87, 1, 87, 19),
    StarterHifzItem(R.string.starter_hifz_duha, HifzTargetType.SURAH, 93, 1, 93, 11),
    StarterHifzItem(R.string.starter_hifz_ikhlas, HifzTargetType.SURAH, 112, 1, 112, 4),
    StarterHifzItem(R.string.starter_hifz_falaq, HifzTargetType.SURAH, 113, 1, 113, 5),
    StarterHifzItem(R.string.starter_hifz_nas, HifzTargetType.SURAH, 114, 1, 114, 6)
  )

  suspend fun importCollectionPack(
    context: Context,
    collectionDao: AyahCollectionDao,
    pack: StarterCollectionPack
  ): Int {
    val collectionName = context.getString(pack.nameRes)
    val collectionNote = context.getString(pack.noteRes)
    val existing = collectionDao.collections().firstOrNull {
      it.name.equals(collectionName, ignoreCase = true)
    }
    val collectionId = existing?.id ?: collectionDao.createCollection(
      name = collectionName,
      note = collectionNote,
      color = pack.color,
      showOnPage = false,
      isWird = false
    )
    val existingKeys = collectionDao.entries(collectionId)
      .mapTo(mutableSetOf()) { "${it.startSura}:${it.startAyah}-${it.endSura}:${it.endAyah}" }

    var added = 0
    for (item in pack.items) {
      val key = "${item.startSura}:${item.startAyah}-${item.endSura}:${item.endAyah}"
      if (existingKeys.add(key)) {
        collectionDao.addEntry(
          collectionId = collectionId,
          name = context.getString(item.nameRes),
          start = SuraAyah(item.startSura, item.startAyah),
          end = SuraAyah(item.endSura, item.endAyah),
          targetCount = item.targetCount
        )
        added++
      }
    }
    return added
  }

  /**
   * Imports the predefined Quranic Du'as collection idempotently. Returns the number of entries
   * added.
   */
  suspend fun importStarterDuasCollection(
    context: Context,
    collectionDao: AyahCollectionDao
  ): Int = importCollectionPack(context, collectionDao, COLLECTION_PACKS.first())

  /**
   * Imports the predefined common Hifz targets idempotently. Returns the number of targets in the
   * pack.
   */
  suspend fun importStarterHifzTargets(
    context: Context,
    quranInfo: QuranInfo,
    hifzEntryDao: HifzEntryDao,
    nowMillis: Long = System.currentTimeMillis()
  ): Int {
    val entries = COMMON_HIFZ_TARGETS.mapIndexed { idx, item ->
      val startPage = quranInfo.getPageFromSuraAyah(item.startSura, item.startAyah)
      val endPage = quranInfo.getPageFromSuraAyah(item.endSura, item.endAyah)
      HifzEntry(
        id = 0L,
        title = context.getString(item.titleRes),
        targetType = item.targetType,
        start = SuraAyah(item.startSura, item.startAyah),
        end = SuraAyah(item.endSura, item.endAyah),
        startPage = minOf(startPage, endPage),
        endPage = maxOf(startPage, endPage),
        status = HifzPageStatus.LEARNING,
        strength = 2,
        reviewCount = 0,
        lastReviewedAt = 0L,
        nextReviewAt = 0L,
        createdAt = nowMillis - (COMMON_HIFZ_TARGETS.size - idx) * 1000L,
        note = ""
      )
    }
    hifzEntryDao.importEntries(entries)
    return entries.size
  }
}
