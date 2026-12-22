@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.quran.labs.androidquran.ui.collection

import android.content.Context
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import kotlinx.coroutines.launch

data class JumpEntryItem(
  val index: Int,
  val name: String,
  val range: String,
  val ayahCount: Int,
  val note: String
)

/**
 * Modern, searchable Material 3 bottom sheet for jumping directly to any entry in a collection.
 */
class CollectionJumpToEntrySheetWrapper(
  context: Context,
  private val entries: List<JumpEntryItem>,
  private val currentEntryIndex: Int,
  private val onSelectEntry: (Int) -> Unit,
  private val onDismissed: () -> Unit
) : FrameLayout(context) {

  private var hasDismissed = false

  init {
    val composeView = ComposeView(context).apply {
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
      setContent {
        QuranTheme(useDarkTheme = isSystemInDarkTheme()) {
          JumpSheet()
        }
      }
    }
    addView(composeView, LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
  }

  private fun dismissOnce() {
    if (!hasDismissed) {
      hasDismissed = true
      onDismissed()
    }
  }

  @Composable
  private fun JumpSheet() {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val filtered = remember(query, entries) {
      val q = query.trim().lowercase()
      if (q.isEmpty()) entries
      else entries.filter { item ->
        (item.index + 1).toString().contains(q) ||
          item.name.lowercase().contains(q) ||
          item.range.lowercase().contains(q) ||
          item.note.lowercase().contains(q)
      }
    }

    LaunchedEffect(Unit) {
      if (currentEntryIndex in entries.indices && query.isEmpty()) {
        listState.scrollToItem((currentEntryIndex - 1).coerceAtLeast(0))
      }
    }

    fun closeSheet(afterClose: (() -> Unit)? = null) {
      scope.launch {
        try {
          sheetState.hide()
        } finally {
          dismissOnce()
          afterClose?.invoke()
        }
      }
    }

    ModalBottomSheet(
      onDismissRequest = ::dismissOnce,
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface,
      contentColor = MaterialTheme.colorScheme.onSurface
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .imePadding()
          .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.collection_reading_jump_entry),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold
            )
            Text(
              text = pluralStringResource(R.plurals.collection_entry_count, entries.size, entries.size),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          IconButton(onClick = { closeSheet() }) {
            Icon(
              imageVector = QuranIcons.Close,
              contentDescription = stringResource(R.string.hafiz_close),
              tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        if (entries.size >= 6) {
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.collection_reading_jump_search_hint)) },
            leadingIcon = {
              Icon(
                imageVector = QuranIcons.Search,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
              )
            },
            trailingIcon = if (query.isNotEmpty()) {
              {
                IconButton(onClick = { query = "" }) {
                  Icon(
                    imageVector = QuranIcons.Close,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }
            } else {
              null
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filtered.isEmpty()) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .fillMaxWidth()
              .height(140.dp)
          ) {
            Text(
              text = stringResource(R.string.hifz_filter_empty),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        } else {
          LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 420.dp)
          ) {
            itemsIndexed(filtered, key = { _, item -> item.index }) { _, item ->
              val isCurrent = item.index == currentEntryIndex
              val ayahCountText = pluralStringResource(
                R.plurals.collection_ayah_count,
                item.ayahCount,
                item.ayahCount
              )
              val showRange = item.range.isNotBlank() && item.range != item.name
              val subtitle = if (showRange) "${item.range} · $ayahCountText" else ayahCountText

              Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isCurrent) {
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                  MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                  width = 1.dp,
                  color = if (isCurrent) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                  } else {
                    MaterialTheme.colorScheme.outlineVariant
                  }
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable {
                    closeSheet { onSelectEntry(item.index) }
                  }
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                      .size(34.dp)
                      .clip(CircleShape)
                      .background(
                        if (isCurrent) {
                          MaterialTheme.colorScheme.primary
                        } else {
                          MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        }
                      )
                  ) {
                    Text(
                      text = "${item.index + 1}",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = if (isCurrent) {
                        MaterialTheme.colorScheme.onPrimary
                      } else {
                        MaterialTheme.colorScheme.primary
                      }
                    )
                  }

                  Spacer(modifier = Modifier.width(12.dp))

                  Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Text(
                        text = item.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                      )
                      if (isCurrent) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                          shape = RoundedCornerShape(8.dp),
                          color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                          Text(
                            text = stringResource(R.string.collection_reading_jump_current),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                          )
                        }
                      }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = subtitle,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    if (item.note.isNotBlank()) {
                      Spacer(modifier = Modifier.height(2.dp))
                      Text(
                        text = item.note,
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                  }

                  Spacer(modifier = Modifier.width(4.dp))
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
        }
      }
    }
  }

  companion object {
    fun show(
      context: Context,
      hostContainer: ViewGroup,
      entries: List<JumpEntryItem>,
      currentEntryIndex: Int,
      onSelectEntry: (Int) -> Unit
    ) {
      lateinit var wrapper: CollectionJumpToEntrySheetWrapper
      wrapper = CollectionJumpToEntrySheetWrapper(
        context = context,
        entries = entries,
        currentEntryIndex = currentEntryIndex,
        onSelectEntry = onSelectEntry,
        onDismissed = { hostContainer.removeView(wrapper) }
      )
      hostContainer.addView(
        wrapper,
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
      )
    }
  }
}

/**
 * Unified Compose Material 3 Reader Appearance (`Aa`) bottom sheet for Collection Reading:
 * consolidates Layout, Arabic Script, Translation, Arabic Text Size slider, Entry Sort, and
 * Daily Wird checklist controls into one calm sheet.
 */
class CollectionAppearanceSheetWrapper(
  context: Context,
  private val initialMode: CollectionReadingMode,
  private val initialStyle: CollectionArabicStyle,
  private val initialShowTranslation: Boolean,
  private val initialTextSizeSp: Int,
  private val initialSort: CollectionEntrySort,
  private val showSortSection: Boolean,
  private val initialIsWird: Boolean,
  private val onSelectMode: (CollectionReadingMode) -> Unit,
  private val onSelectStyle: (CollectionArabicStyle) -> Unit,
  private val onToggleTranslation: (Boolean) -> Unit,
  private val onTextSizeChange: (Int) -> Unit,
  private val onSelectSort: (CollectionEntrySort) -> Unit,
  private val onToggleWird: (Boolean) -> Unit,
  private val onResetWirdToday: () -> Unit,
  private val onDismissed: () -> Unit
) : FrameLayout(context) {

  private var hasDismissed = false

  init {
    val composeView = ComposeView(context).apply {
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
      setContent {
        QuranTheme(useDarkTheme = isSystemInDarkTheme()) {
          AppearanceSheet()
        }
      }
    }
    addView(composeView, LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
  }

  private fun dismissOnce() {
    if (!hasDismissed) {
      hasDismissed = true
      onDismissed()
    }
  }

  @Composable
  private fun AppearanceSheet() {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(initialMode) }
    var style by remember { mutableStateOf(initialStyle) }
    var showTranslation by remember { mutableStateOf(initialShowTranslation) }
    var textSize by remember { mutableStateOf(initialTextSizeSp.toFloat()) }
    var sort by remember { mutableStateOf(initialSort) }
    var isWird by remember { mutableStateOf(initialIsWird) }

    fun close() {
      scope.launch {
        try { sheetState.hide() } finally { dismissOnce() }
      }
    }

    ModalBottomSheet(
      onDismissRequest = ::dismissOnce,
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface,
      contentColor = MaterialTheme.colorScheme.onSurface
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(start = 20.dp, end = 20.dp, bottom = 22.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
          Text(
            text = stringResource(R.string.collection_appearance_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
          )
          IconButton(onClick = ::close) {
            Icon(imageVector = QuranIcons.Close, contentDescription = null)
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Layout
        Text(
          text = stringResource(R.string.collection_appearance_layout),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          AppearanceOptionPill(
            label = stringResource(R.string.collection_reading_mode_continuous),
            selected = mode == CollectionReadingMode.CONTINUOUS,
            onClick = {
              mode = CollectionReadingMode.CONTINUOUS
              onSelectMode(mode)
            },
            modifier = Modifier.weight(1f)
          )
          AppearanceOptionPill(
            label = stringResource(R.string.collection_reading_mode_cards),
            selected = mode == CollectionReadingMode.CARDS,
            onClick = {
              mode = CollectionReadingMode.CARDS
              onSelectMode(mode)
            },
            modifier = Modifier.weight(1f)
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Arabic Script
        Text(
          text = stringResource(R.string.collection_appearance_script),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          AppearanceOptionPill(
            label = stringResource(R.string.collection_reading_mode_mushaf),
            selected = style == CollectionArabicStyle.MUSHAF,
            onClick = {
              style = CollectionArabicStyle.MUSHAF
              onSelectStyle(style)
            },
            modifier = Modifier.weight(1f)
          )
          AppearanceOptionPill(
            label = stringResource(R.string.collection_reading_font_me_quran),
            selected = style == CollectionArabicStyle.ME_QURAN,
            onClick = {
              style = CollectionArabicStyle.ME_QURAN
              onSelectStyle(style)
            },
            modifier = Modifier.weight(1f)
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Arabic Text Size Slider
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
          Text(
            text = stringResource(R.string.collection_appearance_text_size),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
          )
          Text(
            text = "${textSize.toInt()}sp",
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
          )
        }
        androidx.compose.material3.Slider(
          value = textSize,
          onValueChange = {
            textSize = it
            onTextSizeChange(it.toInt())
          },
          valueRange = 18f..36f,
          steps = 8,
          modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Translation Switch
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable {
              showTranslation = !showTranslation
              onToggleTranslation(showTranslation)
            }
            .padding(vertical = 6.dp)
        ) {
          Text(
            text = stringResource(R.string.ayah_search_chip_translation),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
          )
          androidx.compose.material3.Switch(
            checked = showTranslation,
            onCheckedChange = {
              showTranslation = it
              onToggleTranslation(it)
            }
          )
        }

        if (showSortSection) {
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = stringResource(R.string.collection_appearance_order),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Spacer(modifier = Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
              CollectionEntrySort.MANUAL to R.string.collection_sort_manual_short,
              CollectionEntrySort.LOCATION_ASC to R.string.collection_sort_location_asc_short,
              CollectionEntrySort.LOCATION_DESC to R.string.collection_sort_location_desc_short
            ).forEach { (option, labelRes) ->
              AppearanceOptionPill(
                label = stringResource(labelRes),
                selected = sort == option,
                onClick = {
                  sort = option
                  onSelectSort(option)
                },
                modifier = Modifier.weight(1f)
              )
            }
          }
        }
      }
    }
  }

  @Composable
  private fun AppearanceOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
  ) {
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
      border = BorderStroke(
        width = if (selected) 1.5.dp else 1.dp,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
      ),
      modifier = modifier
        .clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onClick)
    ) {
      Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
          color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }

  companion object {
    fun show(
      context: Context,
      hostContainer: ViewGroup,
      initialMode: CollectionReadingMode,
      initialStyle: CollectionArabicStyle,
      initialShowTranslation: Boolean,
      initialTextSizeSp: Int,
      initialSort: CollectionEntrySort,
      showSortSection: Boolean,
      initialIsWird: Boolean,
      onSelectMode: (CollectionReadingMode) -> Unit,
      onSelectStyle: (CollectionArabicStyle) -> Unit,
      onToggleTranslation: (Boolean) -> Unit,
      onTextSizeChange: (Int) -> Unit,
      onSelectSort: (CollectionEntrySort) -> Unit,
      onToggleWird: (Boolean) -> Unit,
      onResetWirdToday: () -> Unit
    ) {
      lateinit var wrapper: CollectionAppearanceSheetWrapper
      wrapper = CollectionAppearanceSheetWrapper(
        context = context,
        initialMode = initialMode,
        initialStyle = initialStyle,
        initialShowTranslation = initialShowTranslation,
        initialTextSizeSp = initialTextSizeSp,
        initialSort = initialSort,
        showSortSection = showSortSection,
        initialIsWird = initialIsWird,
        onSelectMode = onSelectMode,
        onSelectStyle = onSelectStyle,
        onToggleTranslation = onToggleTranslation,
        onTextSizeChange = onTextSizeChange,
        onSelectSort = onSelectSort,
        onToggleWird = onToggleWird,
        onResetWirdToday = onResetWirdToday,
        onDismissed = { hostContainer.removeView(wrapper) }
      )
      hostContainer.addView(
        wrapper,
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
      )
    }
  }
}

/**
 * Clean Compose Material 3 sheet displaying extracted translation footnotes when tapped.
 */
class CollectionFootnoteSheetWrapper(
  context: Context,
  private val footnotes: List<String>,
  private val onDismissed: () -> Unit
) : FrameLayout(context) {

  private var hasDismissed = false

  init {
    val composeView = ComposeView(context).apply {
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
      setContent {
        QuranTheme(useDarkTheme = isSystemInDarkTheme()) {
          val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
          ModalBottomSheet(
            onDismissRequest = ::dismissOnce,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 22.dp)
            ) {
              Text(
                text = stringResource(R.string.collection_footnote_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
              )
              Spacer(modifier = Modifier.height(12.dp))
              footnotes.forEachIndexed { idx, note ->
                Row(modifier = Modifier.padding(bottom = 10.dp)) {
                  Text(
                    text = "[${idx + 1}]",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(28.dp)
                  )
                  Text(
                    text = note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                  )
                }
              }
            }
          }
        }
      }
    }
    addView(composeView, LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
  }

  private fun dismissOnce() {
    if (!hasDismissed) {
      hasDismissed = true
      onDismissed()
    }
  }

  companion object {
    fun show(
      context: Context,
      hostContainer: ViewGroup,
      footnotes: List<String>
    ) {
      if (footnotes.isEmpty()) return
      lateinit var wrapper: CollectionFootnoteSheetWrapper
      wrapper = CollectionFootnoteSheetWrapper(
        context = context,
        footnotes = footnotes,
        onDismissed = { hostContainer.removeView(wrapper) }
      )
      hostContainer.addView(
        wrapper,
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
      )
    }
  }
}
