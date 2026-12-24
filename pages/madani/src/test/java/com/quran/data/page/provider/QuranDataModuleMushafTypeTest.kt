package com.quran.data.page.provider

import com.google.common.truth.Truth.assertThat
import com.quran.data.source.MushafType
import org.junit.Test

class QuranDataModuleMushafTypeTest {

  @Test
  fun `each page type names the mushaf whose page numbers it uses`() {
    val mushafTypes = mapOf(
      "madani" to QuranDataModule.provideMadaniPageSet(),
      "new_madani" to QuranDataModule.provideNewMadaniPageSet(),
      "madani_1441_lines" to QuranDataModule.provideMadani1441LinesPageSet(),
      "shemerly" to QuranDataModule.provideShemerlyPageSet()
    ).mapValues { (_, pageProvider) -> pageProvider.mushafType() }

    assertThat(mushafTypes).containsExactly(
      "madani", MushafType.MADANI_1405,
      "new_madani", MushafType.MADANI_1440,
      "madani_1441_lines", MushafType.MADANI_1440,
      "shemerly", MushafType.SHEMERLY
    )
  }
}
