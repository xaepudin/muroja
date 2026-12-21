package com.quran.mobile.feature.ayahbookmark.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quran.mobile.feature.ayahbookmark.R
import com.quran.mobile.feature.ayahbookmark.state.AyahBookmarkCollectionCreationState
import com.quran.mobile.feature.ayahbookmark.state.AyahBookmarkEvent
import com.quran.mobile.feature.ayahbookmark.state.AyahBookmarkState
import com.quran.mobile.feature.ayahbookmark.state.AyahCollectionChoice

@Composable
internal fun AyahBookmarkSheet(
  state: AyahBookmarkState,
  modifier: Modifier = Modifier
) {
  val eventSink = state.eventSink
  val context = LocalContext.current
  val suraAyahName = remember(context, state.ayah) {
    state.suraAyahNameResolver(context, state.ayah)
  }
  val listState = rememberLazyListState()
  val createdId = state.createdCollectionId?.takeIf { id -> state.collections.any { it.id == id } }
  LaunchedEffect(createdId) {
    if (createdId != null) {
      listState.scrollToItem(state.collections.indexOfFirst { it.id == createdId })
    }
  }

  val namingInShortWindow = state.collectionCreation is AyahBookmarkCollectionCreationState.Active &&
    LocalWindowInfo.current.containerDpSize.height < 480.dp
  Column(modifier = modifier.fillMaxWidth()) {
    if (!namingInShortWindow) {
      SheetHeader(
        suraAyahName = suraAyahName,
        onDone = { eventSink(AyahBookmarkEvent.Done) }
      )
    }

    LazyColumn(
      state = listState,
      modifier = Modifier
        .weight(1f, fill = false)
        .padding(horizontal = 18.dp)
    ) {
      items(state.collections, key = { it.id }) { collection ->
        CollectionRow(
          collection = collection,
          onToggle = { id -> eventSink(AyahBookmarkEvent.ToggleCollection(id)) }
        )
      }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    when (val creation = state.collectionCreation) {
      AyahBookmarkCollectionCreationState.Inactive -> NewCollectionTriggerRow(
        onClick = { eventSink(AyahBookmarkEvent.StartCreatingCollection) }
      )

      is AyahBookmarkCollectionCreationState.Active -> NewCollectionInputRow(
        name = creation.name,
        isSubmitting = creation.isSubmitting,
        nameError = creation.nameError,
        onNameChange = { eventSink(AyahBookmarkEvent.CollectionNameChanged(it)) },
        onCancel = { eventSink(AyahBookmarkEvent.CancelCreatingCollection) },
        onCreate = { eventSink(AyahBookmarkEvent.CreateCollection(it)) }
      )
    }
  }
}

@Composable
internal fun AyahBookmarkSheet(
  state: AyahBookmarkState,
  collections: List<AyahCollectionChoice>,
  onCollectionSelected: (AyahCollectionChoice) -> Unit,
  onCreateCollection: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val eventSink = state.eventSink
  val context = LocalContext.current
  val suraAyahName = remember(context, state.ayah) {
    state.suraAyahNameResolver(context, state.ayah)
  }
  var creatingCollection by remember { mutableStateOf(false) }
  var newCollectionName by remember { mutableStateOf("") }

  val namingInShortWindow = creatingCollection &&
    LocalWindowInfo.current.containerDpSize.height < 480.dp
  Column(modifier = modifier.fillMaxWidth()) {
    if (!namingInShortWindow) {
      SheetHeader(
        suraAyahName = suraAyahName,
        onDone = { eventSink(AyahBookmarkEvent.Done) }
      )
    }

    LazyColumn(
      modifier = Modifier
        .weight(1f, fill = false)
        .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
      items(collections, key = { it.id }) { collection ->
        CollectionChoiceRow(
          collection = collection,
          onClick = { onCollectionSelected(collection) }
        )
      }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    if (creatingCollection) {
      NewCollectionInputRow(
        name = newCollectionName,
        isSubmitting = false,
        nameError = null,
        onNameChange = { newCollectionName = it },
        onCancel = {
          creatingCollection = false
          newCollectionName = ""
        },
        onCreate = { submitted ->
          val name = submitted.trim()
          if (name.isNotEmpty()) {
            onCreateCollection(name)
          }
        }
      )
    } else {
      NewCollectionTriggerRow(onClick = { creatingCollection = true })
    }
  }
}

@Composable
private fun SheetHeader(
  suraAyahName: String,
  onDone: () -> Unit
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    BottomSheetDefaults.DragHandle(
      modifier = Modifier.align(Alignment.CenterHorizontally),
      color = MaterialTheme.colorScheme.outlineVariant
    )
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(start = 22.dp, end = 10.dp, bottom = 6.dp)
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.ayahbookmark_collections_header),
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.semantics { heading() }
        )
        Text(
          text = suraAyahName,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
      TextButton(onClick = onDone) {
        Text(stringResource(R.string.ayahbookmark_done))
      }
    }
  }
}
