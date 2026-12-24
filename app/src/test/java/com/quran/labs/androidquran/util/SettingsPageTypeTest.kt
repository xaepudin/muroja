package com.quran.labs.androidquran.util

import android.app.Application
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.quran.data.source.DisplaySize
import com.quran.data.source.MushafType
import com.quran.data.source.PageProvider
import com.quran.data.source.PageSizeCalculator
import com.quran.data.source.QuranDataSource
import com.quran.data.model.audio.Qari
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@LooperMode(LooperMode.Mode.INSTRUMENTATION_TEST)
@Config(application = Application::class, sdk = [33])
class SettingsPageTypeTest {
  private lateinit var preferences: SharedPreferences
  private lateinit var quranSettings: QuranSettings

  @Before
  fun setUp() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    preferences = PreferenceManager.getDefaultSharedPreferences(app)
    preferences.edit().clear().apply()
    QuranSettings.setInstance(null)
    quranSettings = QuranSettings.getInstance(app)
  }

  @After
  fun tearDown() {
    preferences.edit().clear().apply()
    QuranSettings.setInstance(null)
  }

  @Test
  fun `page type flow emits the fallback on first use and after clearing the selection`() = runTest {
    val fallback = "madani_1441_lines"
    val settings = SettingsImpl(quranSettings, fallback)

    settings.pageTypeFlow().test {
      assertThat(awaitItem()).isEqualTo(fallback)
      assertThat(quranSettings.pageType).isEqualTo(fallback)

      quranSettings.pageType = "shemerly"
      assertThat(awaitItem()).isEqualTo("shemerly")

      preferences.edit().clear().apply()
      assertThat(awaitItem()).isEqualTo(fallback)
      assertThat(settings.pageType()).isEqualTo(fallback)
    }
  }

  @Test
  fun `unsupported persisted page type falls back to default when providers are supplied`() = runTest {
    val fallback = "madani_1441_lines"
    quranSettings.pageType = "new_madani_1441"
    val stubProvider = object : PageProvider {
      override fun getDataSource(): QuranDataSource = error("unused")
      override fun getPageSizeCalculator(displaySize: DisplaySize): PageSizeCalculator = error("unused")
      override fun getImageVersion(): Int = 1
      override fun mushafType(): MushafType = MushafType.MADANI_1440
      override fun getImagesBaseUrl(): String = ""
      override fun getImagesZipBaseUrl(): String = ""
      override fun getPatchBaseUrl(): String = ""
      override fun getAyahInfoBaseUrl(): String = ""
      override fun getDatabasesBaseUrl(): String = ""
      override fun getAudioDatabasesBaseUrl(): String = ""
      override fun getAudioDirectoryName(): String = ""
      override fun getDatabaseDirectoryName(): String = ""
      override fun getAyahInfoDirectoryName(): String = ""
      override fun getImagesDirectoryName(): String = ""
      override fun getPreviewTitle(): Int = 0
      override fun getPreviewDescription(): Int = 0
      override fun getDefaultQariId(): Int = 0
      override fun getQaris(): List<Qari> = emptyList()
    }
    val providers = mapOf(
      "madani" to stubProvider,
      "new_madani" to stubProvider,
      "madani_1441_lines" to stubProvider
    )

    val settings = SettingsImpl(quranSettings, fallback, providers)

    assertThat(settings.pageType()).isEqualTo(fallback)
    assertThat(quranSettings.pageType).isEqualTo(fallback)
  }
}
