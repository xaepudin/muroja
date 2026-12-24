package com.quran.labs.androidquran.ui.onboarding

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.WindowCompat
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.labs.androidquran.util.QuranSettings

/**
 * Standalone entry point to revisit Muroja's interactive onboarding & playable Hifz preview
 * from Settings without affecting existing Mushaf data.
 */
class MurojaOnboardingActivity : AppCompatActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    WindowCompat.setDecorFitsSystemWindows(window, false)
    val settings = QuranSettings.getInstance(this)
    val composeView = ComposeView(this).apply {
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
      setContent {
        QuranTheme(useDarkTheme = isSystemInDarkTheme()) {
          MurojaOnboardingScreen(
            needsDownload = false,
            isReplayMode = true,
            onStartDownload = {
              settings.setOnboardingCompleted(true)
              finish()
            },
            onSkipDownload = {
              settings.setOnboardingCompleted(true)
              finish()
            },
            onFinishReplay = {
              settings.setOnboardingCompleted(true)
              finish()
            }
          )
        }
      }
    }
    setContentView(composeView)
  }

  companion object {
    fun intent(context: Context): Intent = Intent(context, MurojaOnboardingActivity::class.java)
  }
}
