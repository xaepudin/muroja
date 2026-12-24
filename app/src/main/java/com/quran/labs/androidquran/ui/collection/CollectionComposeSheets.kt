@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.quran.labs.androidquran.ui.collection

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.quran.data.core.QuranInfo
import com.quran.data.model.SuraAyah
import com.quran.data.model.highlight.HighlightColor
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.ayahsearch.LafziSearchRepository
import com.quran.labs.androidquran.common.ui.core.HighlightColors
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.labs.androidquran.data.QuranDisplayData
import com.quran.labs.androidquran.model.collection.StarterPacks
import com.quran.mobile.collection.model.AyahCollection
import com.quran.mobile.collection.model.AyahCollectionEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Unified Compose Material 3 bottom sheets for all Collection interactions (Create/Edit,
 * Range Picker with live Arabic preview, Add-to-Collection picker, Collection Actions,
 * Import JSON, Starter Library, and Verse Share Card studio).
 */
object CollectionComposeSheets {

  private fun hostSheet(
    activity: FragmentActivity,
    content: @Composable (dismiss: () -> Unit) -> Unit
  ) {
    val root = activity.window.decorView as? ViewGroup ?: return
    lateinit var wrapper: FrameLayout
    var dismissed = false
    val dismiss: () -> Unit = {
      if (!dismissed) {
        dismissed = true
        root.removeView(wrapper)
      }
    }
    wrapper = FrameLayout(activity).apply {
      addView(
        ComposeView(activity).apply {
          setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
          setContent {
            QuranTheme(useDarkTheme = isSystemInDarkTheme()) {
              content(dismiss)
            }
          }
        },
        FrameLayout.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT,
          ViewGroup.LayoutParams.MATCH_PARENT
        )
      )
    }
    root.addView(
      wrapper,
      ViewGroup.LayoutParams.MATCH_PARENT,
      ViewGroup.LayoutParams.MATCH_PARENT
    )
  }

  fun showEditCollectionSheet(
    activity: FragmentActivity,
    title: String,
    positiveLabel: String,
    initialName: String,
    initialNote: String,
    initialColor: HighlightColor?,
    initialShowOnPage: Boolean,
    initialPinned: Boolean,
    initialIsWird: Boolean,
    onConfirm: (
      name: String,
      note: String,
      color: HighlightColor?,
      showOnPage: Boolean,
      pinned: Boolean,
      isWird: Boolean
    ) -> Unit
  ) {
    hostSheet(activity) { dismiss ->
      val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
      val scope = rememberCoroutineScope()
      var name by remember { mutableStateOf(initialName) }
      var note by remember { mutableStateOf(initialNote) }
      var selectedColor by remember { mutableStateOf(initialColor) }
      var showOnPage by remember { mutableStateOf(if (initialColor != null) initialShowOnPage else true) }
      var pinned by remember { mutableStateOf(initialPinned) }
      var isWird by remember { mutableStateOf(initialIsWird) }

      fun close(after: (() -> Unit)? = null) {
        scope.launch {
          try { sheetState.hide() } finally {
            dismiss()
            after?.invoke()
          }
        }
      }

      ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { close() }) {
              Icon(imageVector = QuranIcons.Close, contentDescription = null)
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.collection_name_hint)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )

          Spacer(modifier = Modifier.height(10.dp))

          OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(stringResource(R.string.collection_note_hint)) },
            maxLines = 3,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )

          Spacer(modifier = Modifier.height(14.dp))

          Text(
            text = stringResource(R.string.collection_highlight_on_mushaf),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            val options: List<HighlightColor?> = listOf(null) + HighlightColors.sorted.map { it.highlightColor }
            options.forEach { option ->
              val isSelected = option == selectedColor
              val fill = option?.let { HighlightColors[it].color } ?: Color.Transparent
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .size(34.dp)
                  .clip(CircleShape)
                  .background(fill)
                  .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = CircleShape
                  )
                  .clickable {
                    val wasNull = selectedColor == null
                    selectedColor = option
                    if (wasNull && option != null) showOnPage = true
                  }
              ) {
                if (option == null) {
                  Text("×", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                } else if (isSelected) {
                  Icon(
                    imageVector = QuranIcons.Check,
                    contentDescription = null,
                    tint = Color(0xCC000000),
                    modifier = Modifier.size(16.dp)
                  )
                }
              }
            }
          }

          if (selectedColor != null) {
            Spacer(modifier = Modifier.height(10.dp))
            SheetSwitchRow(
              title = stringResource(R.string.collection_highlight_on_mushaf),
              subtitle = null,
              checked = showOnPage,
              onCheckedChange = { showOnPage = it }
            )
          }

          Spacer(modifier = Modifier.height(8.dp))
          SheetSwitchRow(
            title = stringResource(R.string.collection_pin_top),
            subtitle = null,
            checked = pinned,
            onCheckedChange = { pinned = it }
          )

          Spacer(modifier = Modifier.height(16.dp))
          Button(
            onClick = {
              val clean = name.trim()
              if (clean.isNotEmpty()) {
                close {
                  onConfirm(clean, note.trim(), selectedColor, selectedColor != null && showOnPage, pinned, false)
                }
              }
            },
            enabled = name.trim().isNotEmpty(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(positiveLabel)
          }
        }
      }
    }
  }

  @OptIn(ExperimentalLayoutApi::class)
  fun showRangeEntrySheet(
    activity: FragmentActivity,
    quranInfo: QuranInfo,
    quranDisplayData: QuranDisplayData,
    existingEntry: AyahCollectionEntry? = null,
    lafziSearchRepository: LafziSearchRepository? = null,
    showWirdCount: Boolean = false,
    onConfirm: (name: String, note: String, start: SuraAyah, end: SuraAyah, targetCount: Int) -> Unit
  ) {
    hostSheet(activity) { dismiss ->
      val context = LocalContext.current
      val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
      val scope = rememberCoroutineScope()

      var startSura by remember { mutableIntStateOf(existingEntry?.startSura ?: 1) }
      var startAyahText by remember { mutableStateOf((existingEntry?.startAyah ?: 1).toString()) }
      var endSura by remember { mutableIntStateOf(existingEntry?.endSura ?: 1) }
      var endAyahText by remember {
        mutableStateOf((existingEntry?.endAyah ?: quranInfo.getNumberOfAyahs(1)).toString())
      }
      var endManuallyChanged by remember {
        mutableStateOf(existingEntry != null && existingEntry.startSura != existingEntry.endSura)
      }
      var customName by remember { mutableStateOf(existingEntry?.name.orEmpty()) }
      var customNameTouched by remember { mutableStateOf(existingEntry != null) }
      var note by remember { mutableStateOf(existingEntry?.note.orEmpty()) }
      var targetCount by remember { mutableIntStateOf(existingEntry?.targetCount ?: 1) }

      val allSuras = remember(context) {
        (1..114).map { s -> s to quranDisplayData.getSuraName(context, s, false) }
      }

      val resolvedRange = remember(startSura, startAyahText, endSura, endAyahText) {
        val sMax = quranInfo.getNumberOfAyahs(startSura)
        val eMax = quranInfo.getNumberOfAyahs(endSura)
        val sA = startAyahText.toIntOrNull()
        val eA = endAyahText.toIntOrNull() ?: sA
        if (sA == null || eA == null || sA !in 1..sMax || eA !in 1..eMax) {
          null
        } else {
          val a = SuraAyah(startSura, sA)
          val b = SuraAyah(endSura, eA)
          minOf(a, b) to maxOf(a, b)
        }
      }

      val defaultLabel = remember(resolvedRange) {
        resolvedRange?.let { (s, e) -> collectionRangeLabel(context, quranDisplayData, s, e) }.orEmpty()
      }

      var arabicPreview by remember { mutableStateOf<String?>(null) }
      LaunchedEffect(resolvedRange?.first, lafziSearchRepository) {
        val start = resolvedRange?.first
        if (start == null || lafziSearchRepository == null) {
          arabicPreview = null
        } else {
          arabicPreview = withContext(Dispatchers.IO) {
            runCatching {
              val id = quranInfo.getAyahId(start.sura, start.ayah)
              lafziSearchRepository.ayahs(listOf(id)).firstOrNull()?.text?.trim()
            }.getOrNull()
          }
        }
      }

      fun close(after: (() -> Unit)? = null) {
        scope.launch {
          try { sheetState.hide() } finally {
            dismiss()
            after?.invoke()
          }
        }
      }

      ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
              text = stringResource(
                if (existingEntry == null) R.string.collection_add_ayah_range
                else R.string.collection_entry_edit_range
              ),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { close() }) {
              Icon(imageVector = QuranIcons.Close, contentDescription = null)
            }
          }

          Spacer(modifier = Modifier.height(6.dp))

          // Quick range shortcuts
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = resolvedRange != null && resolvedRange.first == resolvedRange.second,
              onClick = {
                endSura = startSura
                endAyahText = startAyahText.ifBlank { "1" }
                endManuallyChanged = false
              },
              label = { Text(stringResource(R.string.collection_quick_single_ayah)) }
            )
            FilterChip(
              selected = resolvedRange != null &&
                resolvedRange.first.sura == resolvedRange.second.sura &&
                resolvedRange.first.ayah == 1 &&
                resolvedRange.second.ayah == quranInfo.getNumberOfAyahs(startSura),
              onClick = {
                startAyahText = "1"
                endSura = startSura
                endAyahText = quranInfo.getNumberOfAyahs(startSura).toString()
                endManuallyChanged = false
              },
              label = { Text(stringResource(R.string.collection_quick_full_surah)) }
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
          ) {
            SearchableSurahDropdown(
              label = stringResource(R.string.hifz_start_surah),
              selectedSura = startSura,
              allSuras = allSuras,
              onSelected = { newSura ->
                startSura = newSura
                val maxA = quranInfo.getNumberOfAyahs(newSura)
                if ((startAyahText.toIntOrNull() ?: 1) > maxA) startAyahText = "1"
                if (!endManuallyChanged) {
                  endSura = newSura
                  endAyahText = maxA.toString()
                }
              },
              modifier = Modifier.weight(1.5f)
            )
            OutlinedTextField(
              value = startAyahText,
              onValueChange = { startAyahText = it.filter { c -> c.isDigit() }.take(3) },
              label = { Text(stringResource(R.string.hifz_start_ayah)) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
          }

          Spacer(modifier = Modifier.height(8.dp))

          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
          ) {
            SearchableSurahDropdown(
              label = stringResource(R.string.hifz_end_surah),
              selectedSura = endSura,
              allSuras = allSuras,
              onSelected = { newSura ->
                endSura = newSura
                endManuallyChanged = true
                val maxA = quranInfo.getNumberOfAyahs(newSura)
                if ((endAyahText.toIntOrNull() ?: 1) > maxA) endAyahText = maxA.toString()
              },
              modifier = Modifier.weight(1.5f)
            )
            OutlinedTextField(
              value = endAyahText,
              onValueChange = { endAyahText = it.filter { c -> c.isDigit() }.take(3) },
              label = { Text(stringResource(R.string.hifz_end_ayah)) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
          }

          if (resolvedRange != null) {
            val ayahCount = CollectionDialogs.countAyahsInRange(
              quranInfo,
              resolvedRange.first.sura,
              resolvedRange.first.ayah,
              resolvedRange.second.sura,
              resolvedRange.second.ayah
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                Text(
                  text = "${pluralStringResource(R.plurals.collection_ayah_count, ayahCount, ayahCount)} · $defaultLabel",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Medium,
                  color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                val verse = arabicPreview
                if (!verse.isNullOrBlank()) {
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = verse,
                    style = MaterialTheme.typography.bodyMedium.copy(
                      fontSize = 18.sp,
                      lineHeight = 28.sp,
                      textDirection = TextDirection.Rtl
                    ),
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          OutlinedTextField(
            value = if (customNameTouched) customName else defaultLabel,
            onValueChange = {
              customNameTouched = true
              customName = it
            },
            label = { Text(stringResource(R.string.collection_entry_name)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )

          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(stringResource(R.string.collection_entry_note_hint)) },
            maxLines = 2,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )

          if (showWirdCount || targetCount > 1) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = stringResource(R.string.collection_wird_target_count),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(1, 3, 7, 10, 33).forEach { cnt ->
                FilterChip(
                  selected = targetCount == cnt,
                  onClick = { targetCount = cnt },
                  label = { Text("${cnt}×") }
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))
          Button(
            onClick = {
              val (s, e) = resolvedRange ?: return@Button
              val finalName = (if (customNameTouched) customName else defaultLabel).trim()
                .ifEmpty { defaultLabel }
              close { onConfirm(finalName, note.trim(), s, e, targetCount) }
            },
            enabled = resolvedRange != null,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              stringResource(
                if (existingEntry == null) R.string.collection_entry_add
                else R.string.collection_save
              )
            )
          }
        }
      }
    }
  }

  fun showAddToCollectionSheet(
    activity: FragmentActivity,
    collections: List<AyahCollection>,
    rangeLabel: String,
    onSelectCollection: (AyahCollection, entryName: String, note: String) -> Unit,
    onCreateNew: () -> Unit
  ) {
    hostSheet(activity) { dismiss ->
      val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
      val scope = rememberCoroutineScope()
      var entryName by remember { mutableStateOf(rangeLabel) }
      var note by remember { mutableStateOf("") }

      fun close(after: (() -> Unit)? = null) {
        scope.launch {
          try { sheetState.hide() } finally {
            dismiss()
            after?.invoke()
          }
        }
      }

      ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.add_to_collection),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
              )
              Text(
                text = rangeLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            IconButton(onClick = { close() }) {
              Icon(imageVector = QuranIcons.Close, contentDescription = null)
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          OutlinedTextField(
            value = entryName,
            onValueChange = { entryName = it },
            label = { Text(stringResource(R.string.collection_entry_name)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(stringResource(R.string.collection_entry_note_hint)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )

          Spacer(modifier = Modifier.height(12.dp))
          LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 260.dp)
          ) {
            items(collections, key = { it.id }) { collection ->
              val swatchColor = collection.color?.let { HighlightColors[it].color }
                ?: MaterialTheme.colorScheme.primary
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    val finalName = entryName.trim().ifEmpty { rangeLabel }
                    close { onSelectCollection(collection, finalName, note.trim()) }
                  }
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                  Box(
                    modifier = Modifier
                      .size(12.dp)
                      .clip(CircleShape)
                      .background(swatchColor)
                  )
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = collection.name,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      text = pluralStringResource(
                        R.plurals.collection_entry_count,
                        collection.entryCount,
                        collection.entryCount
                      ),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                  Icon(
                    imageVector = QuranIcons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          OutlinedButton(
            onClick = { close(onCreateNew) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(stringResource(R.string.collection_new))
          }
        }
      }
    }
  }

  data class CollectionSheetAction(
    val label: String,
    val isDestructive: Boolean = false,
    val onClick: () -> Unit
  )

  fun showCollectionActionsSheet(
    activity: FragmentActivity,
    title: String,
    subtitle: String?,
    actions: List<CollectionSheetAction>
  ) {
    hostSheet(activity) { dismiss ->
      val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
      val scope = rememberCoroutineScope()

      fun close(after: (() -> Unit)? = null) {
        scope.launch {
          try { sheetState.hide() } finally {
            dismiss()
            after?.invoke()
          }
        }
      }

      ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
          )
          if (!subtitle.isNullOrBlank()) {
            Text(
              text = subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Spacer(modifier = Modifier.height(12.dp))
          actions.forEachIndexed { idx, action ->
            if (idx > 0 && action.isDestructive) {
              HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { close(action.onClick) }
                .padding(horizontal = 10.dp, vertical = 12.dp)
            ) {
              Text(
                text = action.label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (action.isDestructive) FontWeight.Medium else FontWeight.Normal,
                color = if (action.isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
              )
            }
          }
        }
      }
    }
  }

  fun showImportJsonSheet(
    activity: FragmentActivity,
    onImport: (String) -> Unit
  ) {
    hostSheet(activity) { dismiss ->
      val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
      val scope = rememberCoroutineScope()
      var rawJson by remember { mutableStateOf("") }

      fun close(after: (() -> Unit)? = null) {
        scope.launch {
          try { sheetState.hide() } finally {
            dismiss()
            after?.invoke()
          }
        }
      }

      ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
        ) {
          Text(
            text = stringResource(R.string.collection_import_json),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
          )
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedTextField(
            value = rawJson,
            onValueChange = { rawJson = it },
            placeholder = { Text(stringResource(R.string.collection_import_json_hint)) },
            minLines = 5,
            maxLines = 8,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )
          Spacer(modifier = Modifier.height(14.dp))
          Button(
            onClick = { close { onImport(rawJson) } },
            enabled = rawJson.trim().isNotEmpty(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(stringResource(R.string.collection_import_json))
          }
        }
      }
    }
  }

  fun showStarterPackLibrarySheet(
    activity: FragmentActivity,
    onSelectPack: (StarterPacks.StarterCollectionPack) -> Unit
  ) {
    hostSheet(activity) { dismiss ->
      val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
      val scope = rememberCoroutineScope()

      fun close(after: (() -> Unit)? = null) {
        scope.launch {
          try { sheetState.hide() } finally {
            dismiss()
            after?.invoke()
          }
        }
      }

      ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
        ) {
          Text(
            text = stringResource(R.string.starter_pack_library_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
          )
          Spacer(modifier = Modifier.height(12.dp))
          StarterPacks.COLLECTION_PACKS.forEach { pack ->
            val swatch = HighlightColors[pack.color].color
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { close { onSelectPack(pack) } }
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(14.dp)
              ) {
                Box(
                  modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(swatch)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = stringResource(pack.nameRes),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                  )
                  Text(
                    text = stringResource(pack.noteRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "${pack.items.size}",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary
                )
              }
            }
          }
        }
      }
    }
  }

  fun showVerseShareCardSheet(
    activity: FragmentActivity,
    arabicText: String,
    translationText: String?,
    reference: String,
    collectionTitle: String?
  ) {
    hostSheet(activity) { dismiss ->
      val context = LocalContext.current
      val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
      val scope = rememberCoroutineScope()
      var theme by remember { mutableStateOf(ShareCardTheme.PARCHMENT) }
      val previewBitmap = remember(theme, arabicText, translationText, reference, collectionTitle) {
        CollectionSharing.renderVerseShareCardBitmap(
          context = context,
          arabicText = arabicText,
          translationText = translationText,
          reference = reference,
          collectionTitle = collectionTitle,
          theme = theme
        )
      }

      fun close(after: (() -> Unit)? = null) {
        scope.launch {
          try { sheetState.hide() } finally {
            dismiss()
            after?.invoke()
          }
        }
      }

      ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
              text = stringResource(R.string.collection_share_card_title),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { close() }) {
              Icon(imageVector = QuranIcons.Close, contentDescription = null)
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          Surface(
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 320.dp)
          ) {
            Image(
              bitmap = previewBitmap.asImageBitmap(),
              contentDescription = reference,
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxWidth()
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            listOf(
              ShareCardTheme.PARCHMENT to R.string.collection_share_theme_parchment,
              ShareCardTheme.SAPPHIRE to R.string.collection_share_theme_sapphire,
              ShareCardTheme.NIGHT_GOLD to R.string.collection_share_theme_night
            ).forEach { (itemTheme, labelRes) ->
              FilterChip(
                selected = theme == itemTheme,
                onClick = { theme = itemTheme },
                label = { Text(stringResource(labelRes)) },
                modifier = Modifier.weight(1f)
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          Button(
            onClick = {
              val bmp = previewBitmap
              close {
                CollectionSharing.shareVerseCardBitmap(context, bmp, reference)
              }
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Icon(imageVector = QuranIcons.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.collection_share_send))
          }
        }
      }
    }
  }

  @Composable
  private fun SheetSwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .clickable { onCheckedChange(!checked) }
        .padding(vertical = 6.dp)
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.onSurface
        )
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
  }

  @Composable
  private fun SearchableSurahDropdown(
    label: String,
    selectedSura: Int,
    allSuras: List<Pair<Int, String>>,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
  ) {
    var expanded by remember { mutableStateOf(false) }
    val selectedText = remember(selectedSura, allSuras) {
      val match = allSuras.firstOrNull { it.first == selectedSura }
      if (match != null) "${match.first}. ${match.second}" else "$selectedSura"
    }
    Box(modifier = modifier) {
      OutlinedTextField(
        value = selectedText,
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        trailingIcon = { Icon(imageVector = QuranIcons.ExpandMore, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
      )
      Box(
        modifier = Modifier
          .matchParentSize()
          .clickable { expanded = true }
      )
      DropdownMenu(
        expanded = expanded,
        onDismissRequest = { expanded = false },
        modifier = Modifier.heightIn(max = 300.dp)
      ) {
        allSuras.forEach { (num, name) ->
          DropdownMenuItem(
            text = { Text("$num. $name") },
            onClick = {
              onSelected(num)
              expanded = false
            }
          )
        }
      }
    }
  }

  fun showRenameEntrySheet(
    activity: FragmentActivity,
    title: String,
    nameHint: String,
    noteHint: String,
    initialName: String,
    initialNote: String,
    positiveLabel: String,
    requiredError: String,
    onConfirm: (name: String, note: String) -> Unit
  ) {
    hostSheet(activity) { dismiss ->
      val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
      val scope = rememberCoroutineScope()
      var name by remember { mutableStateOf(initialName) }
      var note by remember { mutableStateOf(initialNote) }
      var showNameError by remember { mutableStateOf(false) }

      fun close(after: (() -> Unit)? = null) {
        scope.launch {
          try { sheetState.hide() } finally {
            dismiss()
            after?.invoke()
          }
        }
      }

      ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { close() }) {
              Icon(imageVector = QuranIcons.Close, contentDescription = null)
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          OutlinedTextField(
            value = name,
            onValueChange = {
              name = it
              if (showNameError && it.trim().isNotEmpty()) showNameError = false
            },
            label = { Text(nameHint) },
            isError = showNameError,
            supportingText = if (showNameError) {
              { Text(requiredError) }
            } else {
              null
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )

          Spacer(modifier = Modifier.height(10.dp))

          OutlinedTextField(
            value = note,
            onValueChange = { note = it.take(240) },
            label = { Text(noteHint) },
            maxLines = 3,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )

          Spacer(modifier = Modifier.height(16.dp))

          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            OutlinedButton(
              onClick = { close() },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f)
            ) {
              Text(stringResource(android.R.string.cancel))
            }
            Button(
              onClick = {
                val trimmedName = name.trim()
                if (trimmedName.isEmpty()) {
                  showNameError = true
                } else {
                  val trimmedNote = note.trim()
                  close { onConfirm(trimmedName, trimmedNote) }
                }
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f)
            ) {
              Text(positiveLabel)
            }
          }
        }
      }
    }
  }
}
