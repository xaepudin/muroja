package com.quran.labs.androidquran.ui.fragment

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.labs.androidquran.ui.about.MurojaAboutScreen

class AboutFragment : Fragment() {

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
  ): View {
    return ComposeView(requireContext()).apply {
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
      setContent {
        QuranTheme(useDarkTheme = isSystemInDarkTheme()) {
          MurojaAboutScreen(onOpenUrl = ::openUrl)
        }
      }
    }
  }

  private fun openUrl(url: String) {
    val ctx = context ?: return
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    try {
      ctx.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
      // Ignore if no browser is installed
    }
  }
}
