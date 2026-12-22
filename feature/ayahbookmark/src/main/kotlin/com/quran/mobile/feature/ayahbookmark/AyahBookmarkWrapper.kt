package com.quran.mobile.feature.ayahbookmark

import android.content.Context
import android.widget.FrameLayout
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.ComposeView
import app.cash.molecule.RecompositionMode
import app.cash.molecule.launchMolecule
import com.quran.data.model.SuraAyah
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.mobile.feature.ayahbookmark.di.AyahBookmarkWrapperInjector
import com.quran.mobile.feature.ayahbookmark.presenter.AyahBookmarkPresenter
import com.quran.mobile.feature.ayahbookmark.state.AyahBookmarkEvent
import com.quran.mobile.feature.ayahbookmark.state.AyahCollectionChoice
import com.quran.mobile.feature.ayahbookmark.ui.AyahBookmark
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow

class AyahBookmarkWrapper(
  context: Context,
  currentAyah: SuraAyah,
  collectionChoicesFlow: Flow<List<AyahCollectionChoice>>,
  onDismissed: () -> Unit,
  onAddToCollection: (id: Long, name: String) -> Unit,
  onCreateCollection: (name: String) -> Unit,
  isNightMode: Boolean = false
) : FrameLayout(context) {

  @Inject
  lateinit var ayahBookmarkPresenterFactory: AyahBookmarkPresenter.Factory

  private var pendingCollectionAction: PendingCollectionAction? = null

  private sealed interface PendingCollectionAction {
    data class Add(val id: Long, val name: String) : PendingCollectionAction
    data class Create(val name: String) : PendingCollectionAction
  }

  init {
    (context as AyahBookmarkWrapperInjector).injectAyahBookmarkWrapper(this)
    val presenter = ayahBookmarkPresenterFactory.create(currentAyah, onCollectionCreated = {})
    val composeView = ComposeView(context).apply {
      setContent {
        val scope = rememberCoroutineScope()
        val states = remember {
          scope.launchMolecule(mode = RecompositionMode.ContextClock) { presenter.present() }
        }
        val state by states.collectAsState()
        val collectionChoices by collectionChoicesFlow.collectAsState(initial = emptyList())
        QuranTheme(useDarkTheme = isSystemInDarkTheme() || isNightMode) {
          AyahBookmark(
            state = state,
            collections = collectionChoices,
            onCollectionSelected = { collection ->
              pendingCollectionAction = PendingCollectionAction.Add(collection.id, collection.name)
              state.eventSink(AyahBookmarkEvent.Done)
            },
            onCreateCollection = { name ->
              pendingCollectionAction = PendingCollectionAction.Create(name)
              state.eventSink(AyahBookmarkEvent.Done)
            },
            onDismissed = {
              val action = pendingCollectionAction
              pendingCollectionAction = null
              onDismissed()
              when (action) {
                is PendingCollectionAction.Add -> onAddToCollection(action.id, action.name)
                is PendingCollectionAction.Create -> onCreateCollection(action.name)
                null -> Unit
              }
            }
          )
        }
      }
    }
    addView(composeView, LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
  }
}
