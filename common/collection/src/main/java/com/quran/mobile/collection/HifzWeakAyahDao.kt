package com.quran.mobile.collection

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.quran.data.di.AppScope
import com.quran.data.model.SuraAyah
import com.quran.mobile.collection.model.HifzWeakAyah
import com.quran.mobile.collection.model.WeakAyahTag
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Local persistence for specific ayahs flagged as stumble/hesitation spots during Hifz practice.
 */
@SingleIn(AppScope::class)
class HifzWeakAyahDao @Inject constructor(
  private val database: CollectionsDatabase
) {
  private val queries
    get() = database.hifzWeakAyahQueries

  fun activeWeakAyahsFlow(): Flow<List<HifzWeakAyah>> {
    return queries.activeWeakAyahs()
      .asFlow()
      .mapToList(Dispatchers.IO)
      .map { rows -> rows.map { it.toModel() } }
      .distinctUntilChanged()
  }

  suspend fun activeWeakAyahs(): List<HifzWeakAyah> = withContext(Dispatchers.IO) {
    queries.activeWeakAyahs().executeAsList().map { it.toModel() }
  }

  suspend fun flagAyah(
    ayah: SuraAyah,
    tag: WeakAyahTag = WeakAyahTag.GENERAL,
    note: String = "",
    nowMillis: Long = System.currentTimeMillis()
  ) = withContext(Dispatchers.IO) {
    queries.upsertWeakAyah(
      sura = ayah.sura.toLong(),
      ayah = ayah.ayah.toLong(),
      tag = tag.key,
      note = note.trim(),
      created_at = nowMillis
    )
  }

  suspend fun resolveWeakAyah(
    id: Long,
    nowMillis: Long = System.currentTimeMillis()
  ) = withContext(Dispatchers.IO) {
    queries.resolveWeakAyah(resolved_at = nowMillis, _id = id)
  }

  suspend fun unflagAyah(ayah: SuraAyah) = withContext(Dispatchers.IO) {
    queries.deleteWeakAyahBySuraAyah(sura = ayah.sura.toLong(), ayah = ayah.ayah.toLong())
  }

  suspend fun deleteWeakAyah(id: Long) = withContext(Dispatchers.IO) {
    queries.deleteWeakAyahById(id)
  }

  private fun Hifz_weak_ayahs.toModel() = HifzWeakAyah(
    id = _id,
    sura = sura.toInt(),
    ayah = ayah.toInt(),
    tag = WeakAyahTag.fromKey(tag),
    note = note,
    createdAt = created_at,
    resolvedAt = resolved_at
  )
}
