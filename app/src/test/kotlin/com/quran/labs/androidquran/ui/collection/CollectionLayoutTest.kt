package com.quran.labs.androidquran.ui.collection

import android.content.Context
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.ayahsearch.TranslationFootnoteParser
import com.quran.labs.androidquran.base.TestApplication
import com.quran.mobile.collection.model.AyahCollection
import com.quran.mobile.collection.model.AyahCollectionEntry
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Inflates the modernized collection & hifz layouts and verifies footnote extraction and
 * collection JSON serialization so missing resources, IDs, or markup bugs fail in unit tests.
 */
@Config(application = TestApplication::class, sdk = [33])
@RunWith(RobolectricTestRunner::class)
class CollectionLayoutTest {

  private val context: Context = ContextThemeWrapper(
    ApplicationProvider.getApplicationContext(),
    R.style.QuranToolBarDayNight
  )
  private val inflater: LayoutInflater = LayoutInflater.from(context)

  @Test
  fun `inflates a collection row and the detail screen`() {
    val row = inflater.inflate(R.layout.item_collection, null)
    assertThat(row.findViewById<View>(R.id.collection_name)).isNotNull()

    val detail = inflater.inflate(R.layout.activity_collection_detail, null)
    assertThat(detail.findViewById<View>(R.id.entries_list)).isNotNull()
  }

  @Test
  fun `inflates an entry row and the modernized editorial reading screen`() {
    val row = inflater.inflate(R.layout.item_collection_entry, null)
    assertThat(row.findViewById<View>(R.id.entry_number)).isNotNull()
    assertThat(row.findViewById<View>(R.id.entry_arabic_preview)).isNotNull()

    val reading = inflater.inflate(R.layout.activity_collection_reading, null)
    assertThat(reading.findViewById<View>(R.id.reading_list)).isNotNull()
    assertThat(reading.findViewById<View>(R.id.reading_progress)).isNotNull()
    assertThat(reading.findViewById<View>(R.id.reading_wird_bar)).isNotNull()
    assertThat(reading.findViewById<View>(R.id.audio_btn_speed)).isNotNull()

    val continuousRow = inflater.inflate(R.layout.item_collection_reading_continuous, null)
    assertThat(continuousRow.findViewById<View>(R.id.continuous_wird_pill)).isNotNull()
    assertThat(continuousRow.findViewById<View>(R.id.continuous_share)).isNotNull()

    val mushafRow = inflater.inflate(R.layout.item_collection_reading_mushaf, null)
    assertThat(mushafRow.findViewById<View>(R.id.mushaf_snippet_image)).isNotNull()
    assertThat(mushafRow.findViewById<View>(R.id.mushaf_fallback_arabic)).isNotNull()
    assertThat(mushafRow.findViewById<View>(R.id.mushaf_wird_pill)).isNotNull()
    assertThat(mushafRow.findViewById<View>(R.id.mushaf_share)).isNotNull()
  }

  @Test
  fun `inflates the streamlined hifz dock and ayah search layouts`() {
    val miniBar = inflater.inflate(R.layout.hafiz_mini_bar, null)
    assertThat(miniBar.findViewById<View>(R.id.hafiz_capsule_compose)).isNotNull()

    val search = inflater.inflate(R.layout.activity_ayah_search, null)
    assertThat(search.findViewById<View>(R.id.search_tune_button)).isNotNull()
    assertThat(search.findViewById<View>(R.id.unified_filters_compose)).isNotNull()
    assertThat(search.findViewById<View>(R.id.unified_top_compose)).isNotNull()
    assertThat(search.findViewById<View>(R.id.library_results_compose)).isNotNull()
    assertThat(search.findViewById<View>(R.id.initial_state)).isNotNull()
  }

  @Test
  fun `extracts inline translation footnotes cleanly without leaking bracket markup`() {
    val raw = "Maka mereka berkata, jauhkanlah jarak perjalanan kami,[[* Agar kota-kota yang berdekatan dihapuskan.]] dan mereka menzalimi diri sendiri."
    val parsed = TranslationFootnoteParser.extract(raw)
    assertThat(parsed.cleanText).doesNotContain("[[")
    assertThat(parsed.cleanText).doesNotContain("]]")
    assertThat(parsed.cleanText).contains("¹")
    assertThat(parsed.footnotes).containsExactly("Agar kota-kota yang berdekatan dihapuskan.")

    val stripped = TranslationFootnoteParser.stripFootnotes(raw)
    assertThat(stripped).doesNotContain("[[")
    assertThat(stripped).doesNotContain("¹")
  }

  @Test
  fun `exports collection json with wird metadata and entries`() {
    val collection = AyahCollection(
      id = 1L,
      name = "Morning Adhkar",
      entryCount = 1,
      note = "After Fajr",
      isWird = true
    )
    val entry = AyahCollectionEntry(
      id = 10L,
      collectionId = 1L,
      name = "Al-Ikhlas",
      startSura = 112,
      startAyah = 1,
      endSura = 112,
      endAyah = 4,
      position = 0,
      targetCount = 3
    )
    val json = CollectionSharing.exportCollectionToJson(collection, listOf(entry))
    assertThat(json).contains("quran_collection_v1")
    assertThat(json).contains("Morning Adhkar")
    assertThat(json).contains("\"isWird\": true")
    assertThat(json).contains("\"targetCount\": 3")
  }
}
