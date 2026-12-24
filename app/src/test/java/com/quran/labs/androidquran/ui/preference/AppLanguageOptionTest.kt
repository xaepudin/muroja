package com.quran.labs.androidquran.ui.preference

import androidx.core.os.LocaleListCompat
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AppLanguageOptionTest {

  @Test
  fun `empty locale list resolves to system default`() {
    assertThat(AppLanguageOption.fromLocaleList(LocaleListCompat.getEmptyLocaleList()))
      .isEqualTo(AppLanguageOption.SYSTEM)
  }

  @Test
  fun `indonesian locale tags id and legacy in both resolve to Indonesian`() {
    assertThat(AppLanguageOption.fromLocaleList(LocaleListCompat.forLanguageTags("id")))
      .isEqualTo(AppLanguageOption.INDONESIAN)
    assertThat(AppLanguageOption.fromLocaleList(LocaleListCompat.forLanguageTags("id-ID")))
      .isEqualTo(AppLanguageOption.INDONESIAN)
    assertThat(AppLanguageOption.fromLocaleList(LocaleListCompat.forLanguageTags("in")))
      .isEqualTo(AppLanguageOption.INDONESIAN)
  }

  @Test
  fun `english and other locale tags resolve to English`() {
    assertThat(AppLanguageOption.fromLocaleList(LocaleListCompat.forLanguageTags("en")))
      .isEqualTo(AppLanguageOption.ENGLISH)
    assertThat(AppLanguageOption.fromLocaleList(LocaleListCompat.forLanguageTags("en-US")))
      .isEqualTo(AppLanguageOption.ENGLISH)
  }

  @Test
  fun `toLocaleList produces expected locale lists`() {
    assertThat(AppLanguageOption.SYSTEM.toLocaleList().isEmpty).isTrue()
    assertThat(AppLanguageOption.ENGLISH.toLocaleList().toLanguageTags()).isEqualTo("en")
    assertThat(AppLanguageOption.INDONESIAN.toLocaleList().toLanguageTags()).isEqualTo("id")
  }
}
