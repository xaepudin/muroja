package com.quran.labs.androidquran.ui.preference

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.quran.labs.androidquran.R

enum class AppLanguageOption(
  @StringRes val labelRes: Int,
  val languageTag: String?
) {
  SYSTEM(R.string.settings_app_language_system, null),
  ENGLISH(R.string.settings_app_language_english, "en"),
  INDONESIAN(R.string.settings_app_language_indonesian, "id");

  fun toLocaleList(): LocaleListCompat {
    return if (languageTag == null) {
      LocaleListCompat.getEmptyLocaleList()
    } else {
      LocaleListCompat.forLanguageTags(languageTag)
    }
  }

  companion object {
    fun current(): AppLanguageOption = fromLocaleList(AppCompatDelegate.getApplicationLocales())

    fun fromLocaleList(locales: LocaleListCompat): AppLanguageOption {
      if (locales.isEmpty) return SYSTEM
      val lang = locales[0]?.language?.lowercase() ?: return SYSTEM
      return when (lang) {
        "id", "in" -> INDONESIAN
        else -> ENGLISH
      }
    }

    fun apply(option: AppLanguageOption) {
      AppCompatDelegate.setApplicationLocales(option.toLocaleList())
    }
  }
}
