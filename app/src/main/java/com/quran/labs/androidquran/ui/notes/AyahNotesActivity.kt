package com.quran.labs.androidquran.ui.notes

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.data.core.QuranInfo
import com.quran.data.model.SuraAyah
import com.quran.data.source.PageProvider
import com.quran.labs.androidquran.QuranApplication
import com.quran.labs.androidquran.QuranDataActivity
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.ayahsearch.AyahSearchAdapter
import com.quran.labs.androidquran.ayahsearch.AyahSearchTranslationRepository
import com.quran.labs.androidquran.ayahsearch.LafziSearchRepository
import com.quran.labs.androidquran.ayahsearch.TranslationFootnoteParser
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.labs.androidquran.data.QuranDisplayData
import com.quran.labs.androidquran.presenter.data.ReaderReadinessTracker
import com.quran.labs.androidquran.ui.PagerActivity
import com.quran.labs.androidquran.ui.collection.CollectionArabicStyle
import com.quran.labs.androidquran.ui.collection.MushafAyahSnippetLoader
import com.quran.labs.androidquran.ui.collection.collectionRangeLabel
import com.quran.labs.androidquran.ui.util.TypefaceManager
import com.quran.labs.androidquran.util.QuranFileUtils
import com.quran.labs.androidquran.util.QuranScreenInfo
import com.quran.labs.androidquran.util.QuranSettings
import com.quran.mobile.collection.AyahNoteDao
import com.quran.mobile.collection.model.AyahNote
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Searchable Tadabbur Journal showing all personal Ayah Notes across the Quran,
 * with toggleable Text (MeQuran) / Mushaf verse display and optional Translation.
 */
@OptIn(ExperimentalMaterial3Api::class)
class AyahNotesActivity : AppCompatActivity() {

  @Inject lateinit var ayahNoteDao: AyahNoteDao
  @Inject lateinit var quranInfo: QuranInfo
  @Inject lateinit var quranDisplayData: QuranDisplayData
  @Inject lateinit var quranSettings: QuranSettings
  @Inject lateinit var readerReadinessTracker: ReaderReadinessTracker
  @Inject lateinit var lafziSearchRepository: LafziSearchRepository
  @Inject lateinit var translationRepository: AyahSearchTranslationRepository
  @Inject lateinit var pageProvider: PageProvider
  @Inject lateinit var quranFileUtils: QuranFileUtils
  @Inject lateinit var quranScreenInfo: QuranScreenInfo

  private lateinit var mushafSnippetLoader: MushafAyahSnippetLoader

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    (application as QuranApplication).applicationComponent.inject(this)

    mushafSnippetLoader = MushafAyahSnippetLoader(
      pageProvider = pageProvider,
      quranFileUtils = quranFileUtils,
      quranScreenInfo = quranScreenInfo
    )

    setContentView(
      ComposeView(this).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
          val useDark = isSystemInDarkTheme() || quranSettings.isNightMode
          QuranTheme(useDarkTheme = useDark) {
            AyahNotesScreen(useDark = useDark)
          }
        }
      }
    )
  }

  override fun onDestroy() {
    if (::mushafSnippetLoader.isInitialized) {
      mushafSnippetLoader.clear()
    }
    super.onDestroy()
  }

  private fun collectNoteAyahs(note: AyahNote, maxCount: Int = MAX_SNIPPET_AYAHS): List<SuraAyah> {
    val start = minOf(note.start, note.end)
    val end = maxOf(note.start, note.end)
    val list = ArrayList<SuraAyah>()
    var curSura = start.sura
    var curAyah = start.ayah
    while (list.size < maxCount) {
      val current = SuraAyah(curSura, curAyah)
      list.add(current)
      if (current >= end) break
      val maxAyah = quranInfo.getNumberOfAyahs(curSura)
      if (curAyah < maxAyah) {
        curAyah++
      } else if (curSura < 114) {
        curSura++
        curAyah = 1
      } else {
        break
      }
    }
    return list
  }

  @Composable
  private fun AyahNotesScreen(useDark: Boolean) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val allNotes by remember { ayahNoteDao.notesFlow() }.collectAsState(initial = emptyList())

    val prefs = remember(ctx) { ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var searchQuery by remember { mutableStateOf("") }
    var sortOption by remember {
      mutableStateOf(AyahNoteSort.fromKey(prefs.getString(KEY_NOTES_SORT, null)))
    }
    var arabicStyle by remember {
      mutableStateOf(
        CollectionArabicStyle.fromKey(
          prefs.getString(KEY_NOTES_ARABIC_STYLE, CollectionArabicStyle.ME_QURAN.key)
        )
      )
    }
    var showTranslation by remember {
      mutableStateOf(prefs.getBoolean(KEY_NOTES_SHOW_TRANSLATION, false))
    }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<AyahNote?>(null) }

    val emerald = if (useDark) Color(0xFF38C28F) else Color(0xFF187A59)

    // Preload Arabic verse texts for all visible notes from the bundled offline DB
    var arabicByNoteId by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }
    var translationByNoteId by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }

    LaunchedEffect(allNotes) {
      if (allNotes.isEmpty()) {
        arabicByNoteId = emptyMap()
        return@LaunchedEffect
      }
      val loadedMap = withContext(Dispatchers.IO) {
        val ayahsByNote = allNotes.associate { it.id to collectNoteAyahs(it) }
        val allIds = LinkedHashSet<Int>()
        ayahsByNote.values.forEach { ayahs ->
          ayahs.forEach { a -> allIds.add(quranInfo.getAyahId(a.sura, a.ayah)) }
        }
        val loaded = runCatching {
          lafziSearchRepository.ayahs(allIds.toList())
        }.getOrNull().orEmpty()
        val textById = loaded.associate { it.ayahId to it.text.trim().replace('\n', ' ') }
        val result = HashMap<Long, String>(allNotes.size * 2)
        for (note in allNotes) {
          val joined = ayahsByNote[note.id].orEmpty()
            .mapNotNull { textById[quranInfo.getAyahId(it.sura, it.ayah)] }
            .joinToString(" ۝ ")
          if (joined.isNotBlank()) {
            result[note.id] = joined
          }
        }
        result
      }
      arabicByNoteId = loadedMap
    }

    LaunchedEffect(allNotes, showTranslation) {
      if (!showTranslation || allNotes.isEmpty()) {
        if (allNotes.isEmpty()) translationByNoteId = emptyMap()
        return@LaunchedEffect
      }
      val loadedTranslations = withContext(Dispatchers.IO) {
        val ayahsByNote = allNotes.associate { it.id to collectNoteAyahs(it) }
        val allIds = LinkedHashSet<Int>()
        ayahsByNote.values.forEach { ayahs ->
          ayahs.forEach { a -> allIds.add(quranInfo.getAyahId(a.sura, a.ayah)) }
        }
        val rawMap = runCatching {
          translationRepository.translationsFor(allIds.toList())
        }.getOrNull().orEmpty()
        if (rawMap.isEmpty()) return@withContext emptyMap<Long, String>()

        val result = HashMap<Long, String>(allNotes.size * 2)
        for (note in allNotes) {
          val joined = ayahsByNote[note.id].orEmpty()
            .mapNotNull { a -> rawMap[quranInfo.getAyahId(a.sura, a.ayah)] }
            .filter { it.isNotBlank() }
            .joinToString(" ") { raw ->
              TranslationFootnoteParser.stripFootnotes(AyahSearchAdapter.parseTranslationHtml(raw)).trim()
            }
          if (joined.isNotBlank()) {
            result[note.id] = joined
          }
        }
        result
      }
      translationByNoteId = loadedTranslations
    }

    val filteredNotes = remember(allNotes, searchQuery, sortOption) {
      val q = searchQuery.trim().lowercase()
      val matching = if (q.isEmpty()) {
        allNotes
      } else {
        allNotes.filter { note ->
          val suraName = quranDisplayData.getSuraName(ctx, note.startSura, false).lowercase()
          val ref = "${note.startSura}:${note.startAyah}"
          note.title.lowercase().contains(q) ||
            note.body.lowercase().contains(q) ||
            suraName.contains(q) ||
            ref.contains(q)
        }
      }
      when (sortOption) {
        AyahNoteSort.RECENT ->
          matching.sortedWith(compareByDescending<AyahNote> { it.updatedAt }.thenByDescending { it.id })
        AyahNoteSort.OLDEST ->
          matching.sortedWith(compareBy<AyahNote> { it.createdAt }.thenBy { it.id })
        AyahNoteSort.QURAN_ASC ->
          matching.sortedWith(compareBy<AyahNote> { it.startSura }.thenBy { it.startAyah }.thenByDescending { it.updatedAt })
        AyahNoteSort.QURAN_DESC ->
          matching.sortedWith(compareByDescending<AyahNote> { it.startSura }.thenByDescending { it.startAyah }.thenByDescending { it.updatedAt })
        AyahNoteSort.TITLE_ASC ->
          matching.sortedWith(
            compareBy<AyahNote> { it.title.isBlank() }
              .thenBy { it.title.lowercase() }
              .thenBy { it.startSura }
              .thenBy { it.startAyah }
          )
      }
    }

    val quranFont = remember(ctx) { FontFamily(TypefaceManager.getMeQuranTypeface(ctx)) }
    val deletedMsg = stringResource(R.string.ayah_note_deleted)
    val undoLabel = stringResource(R.string.undo)

    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Column {
              Text(
                text = stringResource(R.string.ayah_notes_title),
                fontWeight = FontWeight.SemiBold
              )
              if (allNotes.isNotEmpty()) {
                Text(
                  text = pluralStringResource(R.plurals.ayah_notes_count, allNotes.size, allNotes.size),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          },
          navigationIcon = {
            IconButton(onClick = { finish() }) {
              Icon(
                imageVector = QuranIcons.ArrowBack,
                contentDescription = stringResource(R.string.ayah_note_back)
              )
            }
          },
          actions = {
            if (allNotes.size > 1) {
              Box {
                TextButton(onClick = { sortMenuExpanded = true }) {
                  Text(text = stringResource(sortOption.shortLabelRes))
                  Spacer(modifier = Modifier.width(2.dp))
                  Icon(
                    imageVector = QuranIcons.ExpandMore,
                    contentDescription = stringResource(R.string.menu_sort),
                    modifier = Modifier.size(18.dp)
                  )
                }
                if (sortMenuExpanded) {
                  DropdownMenu(
                    expanded = true,
                    onDismissRequest = { sortMenuExpanded = false }
                  ) {
                    AyahNoteSort.entries.forEach { option ->
                      DropdownMenuItem(
                        text = {
                          Text(
                            text = stringResource(option.labelRes),
                            fontWeight = if (option == sortOption) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (option == sortOption) {
                              MaterialTheme.colorScheme.primary
                            } else {
                              MaterialTheme.colorScheme.onSurface
                            }
                          )
                        },
                        trailingIcon = if (option == sortOption) {
                          {
                            Icon(
                              imageVector = QuranIcons.Check,
                              contentDescription = null,
                              tint = MaterialTheme.colorScheme.primary,
                              modifier = Modifier.size(18.dp)
                            )
                          }
                        } else {
                          null
                        },
                        onClick = {
                          sortOption = option
                          sortMenuExpanded = false
                          prefs.edit().putString(KEY_NOTES_SORT, option.key).apply()
                        }
                      )
                    }
                  }
                }
              }
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
          )
        )
      },
      snackbarHost = { SnackbarHost(snackbarHostState) },
      containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
      ) {
        if (allNotes.isNotEmpty()) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(stringResource(R.string.ayah_notes_search_hint)) },
            leadingIcon = {
              Icon(
                imageVector = QuranIcons.Search,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
              )
            },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(
                    imageVector = QuranIcons.Close,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 6.dp)
          )

          // Display toggles: Mushaf (on = Mushaf snippet, off = MeQuran text) + Translation
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            NoteOptionPill(
              label = stringResource(R.string.collection_reading_mode_mushaf),
              selected = arabicStyle == CollectionArabicStyle.MUSHAF,
              accent = emerald,
              onClick = {
                val next = if (arabicStyle == CollectionArabicStyle.MUSHAF) {
                  CollectionArabicStyle.ME_QURAN
                } else {
                  CollectionArabicStyle.MUSHAF
                }
                arabicStyle = next
                prefs.edit().putString(KEY_NOTES_ARABIC_STYLE, next.key).apply()
              }
            )
            NoteOptionPill(
              label = stringResource(R.string.ayah_search_chip_translation),
              selected = showTranslation,
              accent = emerald,
              onClick = {
                scope.launch {
                  if (!showTranslation) {
                    val hasTranslation = translationRepository.hasDownloadedTranslation()
                    if (!hasTranslation) {
                      Toast.makeText(ctx, R.string.no_translation_installed, Toast.LENGTH_SHORT).show()
                      return@launch
                    }
                  }
                  showTranslation = !showTranslation
                  prefs.edit().putBoolean(KEY_NOTES_SHOW_TRANSLATION, showTranslation).apply()
                }
              }
            )
          }
        }

        if (filteredNotes.isEmpty()) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(32.dp),
            contentAlignment = Alignment.Center
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.size(64.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = QuranIcons.Notes,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                  )
                }
              }
              Spacer(modifier = Modifier.height(16.dp))
              Text(
                text = stringResource(
                  if (allNotes.isEmpty()) R.string.ayah_notes_empty_title else R.string.ayah_notes_no_matches
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = stringResource(
                  if (allNotes.isEmpty()) R.string.ayah_notes_empty_subtitle else R.string.ayah_notes_no_matches_subtitle
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
              )
            }
          }
        } else {
          LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
          ) {
            items(filteredNotes, key = { it.id }) { note ->
              AyahNoteCard(
                note = note,
                arabicSnippet = arabicByNoteId[note.id],
                translationText = if (showTranslation) translationByNoteId[note.id] else null,
                arabicStyle = arabicStyle,
                useDark = useDark,
                quranFont = quranFont,
                onOpenInMushaf = { openNoteInMushaf(note) },
                onEdit = { editingNote = note },
                onDelete = {
                  scope.launch {
                    ayahNoteDao.deleteNote(note.id)
                    val res = snackbarHostState.showSnackbar(
                      message = deletedMsg,
                      actionLabel = undoLabel,
                      duration = SnackbarDuration.Short
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                      ayahNoteDao.addNote(
                        start = note.start,
                        end = note.end,
                        title = note.title,
                        body = note.body,
                        nowMillis = note.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                      )
                    }
                  }
                }
              )
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
          }
        }
      }
    }

    val activeEdit = editingNote
    if (activeEdit != null) {
      EditNoteBottomSheet(
        note = activeEdit,
        onDismiss = { editingNote = null },
        onSave = { newTitle, newBody ->
          scope.launch {
            ayahNoteDao.updateNote(activeEdit.id, newTitle, newBody)
            editingNote = null
          }
        }
      )
    }
  }

  @Composable
  private fun NoteOptionPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
  ) {
    Surface(
      shape = RoundedCornerShape(999.dp),
      color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
      border = BorderStroke(
        width = 1.dp,
        color = if (selected) accent.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
      ),
      modifier = Modifier
        .clip(RoundedCornerShape(999.dp))
        .clickable(role = Role.Button, onClick = onClick)
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
      )
    }
  }

  @Composable
  private fun AyahNoteCard(
    note: AyahNote,
    arabicSnippet: String?,
    translationText: String?,
    arabicStyle: CollectionArabicStyle,
    useDark: Boolean,
    quranFont: FontFamily,
    onOpenInMushaf: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
  ) {
    val ctx = LocalContext.current
    val inkColorArgb = MaterialTheme.colorScheme.onSurface.toArgb()
    var menuExpanded by remember { mutableStateOf(false) }
    val rangeLabel = remember(note.startSura, note.startAyah, note.endSura, note.endAyah) {
      collectionRangeLabel(
        context = ctx,
        quranDisplayData = quranDisplayData,
        startSura = note.startSura,
        startAyah = note.startAyah,
        endSura = note.endSura,
        endAyah = note.endAyah
      )
    }

    // Lazily load Mushaf page snippet(s) when Mushaf display mode is selected
    var mushafBitmaps by remember(note.id, note.start, note.end, arabicStyle, useDark) {
      mutableStateOf<List<Bitmap>>(emptyList())
    }
    LaunchedEffect(note.id, note.start, note.end, arabicStyle, useDark) {
      if (arabicStyle != CollectionArabicStyle.MUSHAF) {
        mushafBitmaps = emptyList()
        return@LaunchedEffect
      }
      val loadedBitmaps = withContext(Dispatchers.IO) {
        val ayahs = collectNoteAyahs(note)
        val byPage = LinkedHashMap<Int, MutableList<SuraAyah>>()
        for (a in ayahs) {
          val p = quranInfo.getPageFromSuraAyah(a.sura, a.ayah)
          byPage.getOrPut(p) { mutableListOf() }.add(a)
        }
        val bitmaps = ArrayList<Bitmap>(byPage.size)
        for ((p, pageAyahs) in byPage) {
          val bmp = runCatching {
            mushafSnippetLoader.loadSnippet(
              page = p,
              ayahs = pageAyahs,
              isNightMode = useDark,
              inkColor = inkColorArgb
            )
          }.getOrNull()
          if (bmp != null) {
            bitmaps.add(bmp)
          }
        }
        bitmaps
      }
      mushafBitmaps = loadedBitmaps
    }

    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
      modifier = Modifier
        .fillMaxWidth()
        .clickable(onClick = onOpenInMushaf)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
          ) {
            Text(
              text = rangeLabel,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
          Spacer(modifier = Modifier.weight(1f))
          Box {
            IconButton(
              onClick = { menuExpanded = true },
              modifier = Modifier.size(32.dp)
            ) {
              Icon(
                painter = painterResource(R.drawable.ic_more_vert_24),
                contentDescription = stringResource(R.string.collection_entry_options),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
              )
            }
            DropdownMenu(
              expanded = menuExpanded,
              onDismissRequest = { menuExpanded = false }
            ) {
              DropdownMenuItem(
                text = { Text(stringResource(R.string.ayah_note_edit)) },
                onClick = {
                  menuExpanded = false
                  onEdit()
                }
              )
              DropdownMenuItem(
                text = {
                  Text(
                    text = stringResource(R.string.ayah_note_delete),
                    color = MaterialTheme.colorScheme.error
                  )
                },
                onClick = {
                  menuExpanded = false
                  onDelete()
                }
              )
            }
          }
        }

        if (arabicStyle == CollectionArabicStyle.MUSHAF && mushafBitmaps.isNotEmpty()) {
          Spacer(modifier = Modifier.height(10.dp))
          Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            mushafBitmaps.forEach { bmp ->
              Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = rangeLabel,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth()
              )
            }
          }
        } else if (!arabicSnippet.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(10.dp))
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
              text = arabicSnippet,
              fontFamily = quranFont,
              fontSize = 18.sp,
              lineHeight = 32.sp,
              color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
              modifier = Modifier.fillMaxWidth()
            )
          }
        }

        if (!translationText.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = translationText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 19.sp,
            modifier = Modifier.fillMaxWidth()
          )
        }

        if (note.title.isNotBlank()) {
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = note.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
          )
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = note.body,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          lineHeight = 21.sp
        )
      }
    }
  }

  @Composable
  private fun EditNoteBottomSheet(
    note: AyahNote,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
  ) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(note.id) { mutableStateOf(note.title) }
    var body by remember(note.id) { mutableStateOf(note.body) }
    val ctx = LocalContext.current
    val rangeLabel = remember(note) {
      collectionRangeLabel(
        context = ctx,
        quranDisplayData = quranDisplayData,
        startSura = note.startSura,
        startAyah = note.startAyah,
        endSura = note.endSura,
        endAyah = note.endAyah
      )
    }

    ModalBottomSheet(
      onDismissRequest = onDismiss,
      sheetState = sheetState
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 20.dp)
      ) {
        Text(
          text = stringResource(R.string.ayah_note_edit_header),
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = rangeLabel,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text(stringResource(R.string.ayah_note_title_hint)) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = body,
          onValueChange = { body = it },
          label = { Text(stringResource(R.string.ayah_note_body_hint)) },
          minLines = 4,
          maxLines = 8,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
        ) {
          OutlinedButton(onClick = onDismiss) {
            Text(stringResource(android.R.string.cancel))
          }
          Button(
            enabled = body.isNotBlank(),
            onClick = { onSave(title.trim(), body.trim()) }
          ) {
            Text(stringResource(R.string.ayah_note_save))
          }
        }
      }
    }
  }

  private fun openNoteInMushaf(note: AyahNote) {
    val page = quranInfo.getPageFromSuraAyah(note.startSura, note.startAyah)
    val targetClass = if (readerReadinessTracker.isReady(quranSettings.pageType)) {
      PagerActivity::class.java
    } else {
      QuranDataActivity::class.java
    }
    val intent = Intent(this, targetClass).apply {
      putExtra("page", page)
      putExtra(PagerActivity.EXTRA_HIGHLIGHT_SURA, note.startSura)
      putExtra(PagerActivity.EXTRA_HIGHLIGHT_AYAH, note.startAyah)
      putExtra(PagerActivity.EXTRA_START_IMMERSIVE, true)
      if (!note.isSingleAyah) {
        putExtra(PagerActivity.EXTRA_HIGHLIGHT_END_SURA, note.endSura)
        putExtra(PagerActivity.EXTRA_HIGHLIGHT_END_AYAH, note.endAyah)
      }
    }
    startActivity(intent)
  }

  private enum class AyahNoteSort(
    val key: String,
    val labelRes: Int,
    val shortLabelRes: Int
  ) {
    RECENT("recent", R.string.ayah_notes_sort_recent_full, R.string.ayah_notes_sort_recent),
    OLDEST("oldest", R.string.ayah_notes_sort_oldest_full, R.string.ayah_notes_sort_oldest),
    QURAN_ASC("quran_asc", R.string.ayah_notes_sort_quran_asc_full, R.string.ayah_notes_sort_quran),
    QURAN_DESC("quran_desc", R.string.ayah_notes_sort_quran_desc_full, R.string.ayah_notes_sort_quran_desc),
    TITLE_ASC("title_asc", R.string.ayah_notes_sort_title_full, R.string.ayah_notes_sort_title);

    companion object {
      fun fromKey(key: String?): AyahNoteSort =
        entries.firstOrNull { it.key == key } ?: RECENT
    }
  }

  companion object {
    private const val PREFS_NAME = "muroja_ayah_notes"
    private const val KEY_NOTES_SORT = "sort_order"
    private const val KEY_NOTES_ARABIC_STYLE = "arabic_style"
    private const val KEY_NOTES_SHOW_TRANSLATION = "show_translation"
    private const val MAX_SNIPPET_AYAHS = 15

    fun intent(context: Context): Intent = Intent(context, AyahNotesActivity::class.java)
  }
}
