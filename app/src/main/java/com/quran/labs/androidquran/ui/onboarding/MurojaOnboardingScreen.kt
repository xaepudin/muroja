package com.quran.labs.androidquran.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.ui.preference.AppLanguageOption
import com.quran.labs.androidquran.ui.util.TypefaceManager
import com.quran.labs.androidquran.util.QuranUtils
import java.util.Locale

data class OnboardingDownloadUiState(
  val isDownloading: Boolean = false,
  val isProcessing: Boolean = false,
  val progressPercent: Int = 0,
  val downloadedBytes: Long = 0L,
  val totalBytes: Long = 0L,
  val processedFiles: Int = 0,
  val totalFiles: Int = 0,
  val temporaryErrorMessage: String? = null
)

@Composable
fun MurojaOnboardingScreen(
  needsDownload: Boolean,
  isReplayMode: Boolean,
  downloadState: OnboardingDownloadUiState = OnboardingDownloadUiState(),
  onStartDownload: () -> Unit,
  onSkipDownload: () -> Unit,
  onCancelDownload: () -> Unit = {},
  onFinishReplay: () -> Unit = {}
) {
  val isDark = isSystemInDarkTheme()
  val bg = if (isDark) Color(0xFF0F1512) else Color(0xFFFAF9F5)
  val surface = if (isDark) Color(0xFF161F1B) else Color(0xFFFFFFFF)
  val surfaceSoft = if (isDark) Color(0xFF1C2722) else Color(0xFFF1EFE8)
  val ink = if (isDark) Color(0xFFEDF3EF) else Color(0xFF16201B)
  val muted = if (isDark) Color(0xFF98A99F) else Color(0xFF5B6860)
  val border = if (isDark) Color(0x1AEDF3EF) else Color(0x1A16201B)
  val emerald = if (isDark) Color(0xFF44B788) else Color(0xFF186B4B)
  val onEmerald = if (isDark) Color(0xFF081C13) else Color(0xFFFFFFFF)
  val amber = if (isDark) Color(0xFFE8AB4C) else Color(0xFFC47F1B)

  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  val activeLangCode = QuranUtils.getCurrentLocale().language.lowercase(Locale.ROOT)
  val isIndonesian = activeLangCode == "id" || activeLangCode == "in"
  val tabLabels = listOf(
    stringResource(R.string.onboarding_tab_hifz),
    stringResource(R.string.onboarding_tab_library),
    stringResource(R.string.onboarding_tab_search),
    stringResource(R.string.onboarding_tab_khatam)
  )
  val captions = listOf(
    stringResource(R.string.onboarding_hifz_caption),
    stringResource(R.string.onboarding_library_caption),
    stringResource(R.string.onboarding_search_caption),
    stringResource(R.string.onboarding_khatam_caption)
  )
  val isBusyDownloading = downloadState.isDownloading || downloadState.isProcessing

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(bg)
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(horizontal = 22.dp, vertical = 14.dp)
  ) {
    // Top bar: Muroja emblem + step dots + quiet Skip
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f)
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(emerald.copy(alpha = 0.14f))
        ) {
          MushafBookGlyph(color = emerald, modifier = Modifier.size(19.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = stringResource(R.string.app_name),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = ink
          )
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(4) { index ->
              val active = index == selectedTab
              Box(
                modifier = Modifier
                  .height(5.dp)
                  .width(if (active) 18.dp else 5.dp)
                  .clip(CircleShape)
                  .background(if (active) emerald else border)
              )
            }
          }
        }
      }

      if (!isBusyDownloading) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          OnboardingLanguageToggle(
            isIndonesian = isIndonesian,
            surfaceSoft = surfaceSoft,
            surface = surface,
            ink = ink,
            muted = muted,
            emerald = emerald,
            onSelectLanguage = { option ->
              val currentlyIndonesian = isIndonesian
              val wantIndonesian = option == AppLanguageOption.INDONESIAN
              if (currentlyIndonesian != wantIndonesian) {
                AppLanguageOption.apply(option)
              }
            }
          )
          TextButton(
            onClick = {
              if (isReplayMode) {
                onFinishReplay()
              } else if (selectedTab < 3) {
                selectedTab = 3
              } else if (needsDownload) {
                onSkipDownload()
              } else {
                onFinishReplay()
              }
            }
          ) {
            Text(
              text = stringResource(R.string.onboarding_skip),
              fontSize = 13.5.sp,
              fontWeight = FontWeight.SemiBold,
              color = muted
            )
          }
        }
      }
    }

    // Main scrollable content (hero + tabs + interactive stage)
    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(top = 18.dp, bottom = 14.dp)
    ) {
      Text(
        text = stringResource(R.string.onboarding_title),
        fontSize = 26.sp,
        lineHeight = 31.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
        color = ink
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = stringResource(R.string.onboarding_subtitle),
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = muted
      )

      Spacer(modifier = Modifier.height(18.dp))

      // Connected 4-pillar segmented switcher (Option C)
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = surfaceSoft,
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
          tabLabels.forEachIndexed { idx, label ->
            val selected = idx == selectedTab
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (selected) surface else Color.Transparent,
              shadowElevation = if (selected) 1.dp else 0.dp,
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(role = Role.Tab) { selectedTab = idx }
            ) {
              Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) ink else muted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp)
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Interactive stage card
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = surface,
        border = BorderStroke(1.dp, border),
        modifier = Modifier.fillMaxWidth()
      ) {
        AnimatedContent(
          targetState = selectedTab,
          transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
          label = "onboarding_stage"
        ) { tab ->
          when (tab) {
            0 -> PlayableHifzStage(
              isDark = isDark,
              ink = ink,
              muted = muted,
              emerald = emerald,
              onEmerald = onEmerald,
              surfaceSoft = surfaceSoft,
              border = border
            )
            1 -> InteractiveLibraryStage(
              bg = bg,
              ink = ink,
              muted = muted,
              emerald = emerald,
              amber = amber,
              border = border
            )
            2 -> InteractiveSearchStage(
              bg = bg,
              surface = surface,
              surfaceSoft = surfaceSoft,
              ink = ink,
              muted = muted,
              emerald = emerald,
              amber = amber,
              border = border
            )
            else -> InteractiveKhatamStage(
              isDark = isDark,
              surfaceSoft = surfaceSoft,
              ink = ink,
              muted = muted,
              emerald = emerald,
              amber = amber,
              border = border
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      Text(
        text = captions[selectedTab],
        fontSize = 13.5.sp,
        lineHeight = 19.5.sp,
        color = muted
      )
    }

    // Bottom primary action (Option B Next -> Prepare Mushaf / inline download)
    if (isBusyDownloading) {
      InlineDownloadProgressCard(
        state = downloadState,
        surface = surface,
        surfaceSoft = surfaceSoft,
        ink = ink,
        muted = muted,
        emerald = emerald,
        border = border,
        onCancel = onCancelDownload
      )
    } else if (selectedTab < 3) {
      Button(
        onClick = { selectedTab += 1 },
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = emerald, contentColor = onEmerald),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
      ) {
        Text(
          text = stringResource(R.string.onboarding_next),
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold
        )
      }
    } else {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        val ctaLabel = when {
          isReplayMode -> stringResource(R.string.onboarding_done)
          needsDownload -> stringResource(R.string.onboarding_prepare_mushaf)
          else -> stringResource(R.string.onboarding_begin)
        }
        Button(
          onClick = {
            when {
              isReplayMode -> onFinishReplay()
              needsDownload -> onStartDownload()
              else -> onFinishReplay()
            }
          },
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = emerald, contentColor = onEmerald),
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
        ) {
          Text(
            text = ctaLabel,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
          )
        }

        if (!isReplayMode && needsDownload) {
          Text(
            text = stringResource(R.string.onboarding_download_footnote),
            fontSize = 12.sp,
            color = muted,
            textAlign = TextAlign.Center
          )
          TextButton(onClick = onSkipDownload) {
            Text(
              text = stringResource(R.string.onboarding_download_later),
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Medium,
              color = muted
            )
          }
        }
      }
    }
  }
}

@Composable
private fun OnboardingLanguageToggle(
  isIndonesian: Boolean,
  surfaceSoft: Color,
  surface: Color,
  ink: Color,
  muted: Color,
  emerald: Color,
  onSelectLanguage: (AppLanguageOption) -> Unit
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = surfaceSoft
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(2.dp),
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(3.dp)
    ) {
      val options = listOf(
        Triple("EN", !isIndonesian, AppLanguageOption.ENGLISH),
        Triple("ID", isIndonesian, AppLanguageOption.INDONESIAN)
      )
      options.forEach { (label, selected, option) ->
        Surface(
          shape = RoundedCornerShape(7.dp),
          color = if (selected) surface else Color.Transparent,
          shadowElevation = if (selected) 1.dp else 0.dp,
          modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .clickable(role = Role.RadioButton) { onSelectLanguage(option) }
        ) {
          Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) emerald else muted,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }
      }
    }
  }
}

private data class SampleHifzAyah(
  val numberArabic: String,
  val firstWord: String,
  val restText: String
)

@Composable
private fun PlayableHifzStage(
  isDark: Boolean,
  ink: Color,
  muted: Color,
  emerald: Color,
  onEmerald: Color,
  surfaceSoft: Color,
  border: Color
) {
  val context = LocalContext.current
  val meQuranFamily = remember(context) {
    runCatching { FontFamily(TypefaceManager.getMeQuranTypeface(context)) }.getOrDefault(FontFamily.Serif)
  }
  val mushafBg = if (isDark) Color(0xFF111815) else Color(0xFFFDFBF4)
  val maskTint = if (isDark) Color(0x2E44B788) else Color(0x21186B4B)
  val ayahs = remember {
    listOf(
      SampleHifzAyah("١", "تَبَارَكَ", "الَّذِي بِيَدِهِ الْمُلْكُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ"),
      SampleHifzAyah("٢", "الَّذِي", "خَلَقَ الْمَوْتَ وَالْحَيَاةَ لِيَبْلُوَكُمْ أَيُّكُمْ أَحْسَنُ عَمَلًا"),
      SampleHifzAyah("٣", "الَّذِي", "خَلَقَ سَبْعَ سَمَاوَاتٍ طِبَاقًا مَّا تَرَىٰ فِي خَلْقِ الرَّحْمَٰنِ")
    )
  }

  var revealedSet by remember { mutableStateOf(setOf(0)) }
  var showFirstWordHint by remember { mutableStateOf(false) }
  val allRevealed = revealedSet.size == ayahs.size

  fun revealNextOrRestart() {
    if (allRevealed) {
      revealedSet = setOf(0)
    } else {
      val nextIndex = (0 until ayahs.size).firstOrNull { it !in revealedSet }
      if (nextIndex != null) {
        revealedSet = revealedSet + nextIndex
      }
    }
  }

  Column(
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = Modifier
      .fillMaxWidth()
      .background(mushafBg)
      .padding(16.dp)
  ) {
    Row(
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.fillMaxWidth()
    ) {
      Text(
        text = "Al-Mulk · Juz 29",
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = muted
      )
      Text(
        text = stringResource(R.string.onboarding_hifz_try_hint),
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = emerald
      )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
      Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        ayahs.forEachIndexed { idx, ayah ->
          val isRevealed = idx in revealedSet
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isRevealed) Color.Transparent else maskTint,
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .clickable(role = Role.Button) {
                revealedSet = if (isRevealed && idx > 0) {
                  revealedSet - idx
                } else {
                  revealedSet + idx
                }
              }
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
              val displayText = when {
                isRevealed -> "${ayah.firstWord} ${ayah.restText}"
                showFirstWordHint -> "${ayah.firstWord}  •••"
                else -> "${ayah.firstWord} ${ayah.restText}"
              }
              Text(
                text = displayText,
                fontFamily = meQuranFamily,
                fontSize = 17.sp,
                lineHeight = 29.sp,
                color = when {
                  isRevealed -> ink
                  showFirstWordHint -> emerald
                  else -> Color.Transparent
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
              )
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .size(24.dp)
                  .clip(CircleShape)
                  .border(1.dp, emerald.copy(alpha = 0.55f), CircleShape)
              ) {
                Text(
                  text = ayah.numberArabic,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = emerald
                )
              }
            }
          }
        }
      }
    }

    // Mini playable Glass Capsule mirroring Muroja's real Hifz capsule
    Row(
      horizontalArrangement = Arrangement.End,
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 4.dp)
    ) {
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (isDark) Color(0xFF1A2520) else Color.White,
        border = BorderStroke(1.dp, border),
        shadowElevation = 2.dp
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp)
        ) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = emerald.copy(alpha = 0.14f)
          ) {
            Text(
              text = stringResource(R.string.hafiz_preset_murajaah),
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
              color = emerald,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }

          // First-word hint Eye toggle
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .size(30.dp)
              .clip(CircleShape)
              .background(if (showFirstWordHint) emerald.copy(alpha = 0.18f) else surfaceSoft)
              .clickable(role = Role.Button) { showFirstWordHint = !showFirstWordHint }
          ) {
            EyeToggleGlyph(
              color = if (showFirstWordHint) emerald else muted,
              active = showFirstWordHint,
              modifier = Modifier.size(16.dp)
            )
          }

          Text(
            text = "${revealedSet.size}/${ayahs.size}",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = muted,
            modifier = Modifier.padding(horizontal = 2.dp)
          )

          // Standout Next / Restart button
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .size(32.dp)
              .clip(CircleShape)
              .background(emerald)
              .clickable(role = Role.Button) { revealNextOrRestart() }
          ) {
            StepOrRestartGlyph(
              isRestart = allRevealed,
              color = onEmerald,
              modifier = Modifier.size(16.dp)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun InteractiveLibraryStage(
  bg: Color,
  ink: Color,
  muted: Color,
  emerald: Color,
  amber: Color,
  border: Color
) {
  val context = LocalContext.current
  val meQuranFamily = remember(context) {
    runCatching { FontFamily(TypefaceManager.getMeQuranTypeface(context)) }.getOrDefault(FontFamily.Serif)
  }
  var noteExpanded by remember { mutableStateOf(true) }
  var duasExpanded by remember { mutableStateOf(false) }

  Column(
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = Modifier
      .fillMaxWidth()
      .padding(16.dp)
  ) {
    // Tadabbur Note preview with amber dot badge
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = bg,
      border = BorderStroke(1.dp, border),
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .clickable(role = Role.Button) { noteExpanded = !noteExpanded }
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(12.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Box(
            modifier = Modifier
              .width(4.dp)
              .height(30.dp)
              .clip(CircleShape)
              .background(amber)
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.ayah_notes_title),
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Bold,
              color = ink
            )
            Text(
              text = "Al-Mulk 67:2 · Reflections on excellence",
              fontSize = 11.5.sp,
              color = muted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          // Mini rosette with amber dot
          Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .border(1.dp, emerald.copy(alpha = 0.6f), CircleShape)
            ) {
              Text(text = "٢", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = emerald)
            }
            Box(
              modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-1).dp, y = 1.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(amber)
            )
          }
        }
        AnimatedVisibility(visible = noteExpanded) {
          Text(
            text = "\"Which of you is best in deed\" — quality and sincerity matter more than quantity.",
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = muted,
            modifier = Modifier.padding(start = 14.dp, top = 2.dp)
          )
        }
      }
    }

    // Curated Quranic Duas collection (clickable to preview verses)
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = bg,
      border = BorderStroke(1.dp, if (duasExpanded) emerald.copy(alpha = 0.45f) else border),
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .clickable(role = Role.Button) { duasExpanded = !duasExpanded }
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(12.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Box(
            modifier = Modifier
              .width(4.dp)
              .height(30.dp)
              .clip(CircleShape)
              .background(emerald)
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Quranic Duas",
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Bold,
              color = ink
            )
            Text(
              text = "40 curated prayers · Tap to preview",
              fontSize = 11.5.sp,
              color = muted
            )
          }
          Text(
            text = if (duasExpanded) "▴" else "▾",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = emerald
          )
        }

        AnimatedVisibility(visible = duasExpanded) {
          Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 14.dp, top = 2.dp)
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = "Al-Baqarah 2:201 · Goodness in both worlds",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = emerald
              )
              CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                  text = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً",
                  fontFamily = meQuranFamily,
                  fontSize = 15.5.sp,
                  lineHeight = 26.sp,
                  color = ink,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.fillMaxWidth()
                )
              }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = "Ali 'Imran 3:8 · Steadfastness of heart",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = emerald
              )
              CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                  text = "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا",
                  fontFamily = meQuranFamily,
                  fontSize = 15.5.sp,
                  lineHeight = 26.sp,
                  color = ink,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.fillMaxWidth()
                )
              }
            }
          }
        }
      }
    }

    // Colored reading bookmark preview
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = bg,
      border = BorderStroke(1.dp, border),
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(12.dp)
      ) {
        Box(
          modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(Color(0xFF00897B))
        )
        Text(
          text = "Reading bookmark · Al-Kahf · p. 293",
          fontSize = 12.5.sp,
          fontWeight = FontWeight.SemiBold,
          color = ink,
          modifier = Modifier.weight(1f)
        )
      }
    }
  }
}

@Composable
private fun InteractiveSearchStage(
  bg: Color,
  surface: Color,
  surfaceSoft: Color,
  ink: Color,
  muted: Color,
  emerald: Color,
  amber: Color,
  border: Color
) {
  val context = LocalContext.current
  val meQuranFamily = remember(context) {
    runCatching { FontFamily(TypefaceManager.getMeQuranTypeface(context)) }.getOrDefault(FontFamily.Serif)
  }
  var scopeIdx by remember { mutableIntStateOf(0) }
  val scopes = listOf(
    stringResource(R.string.search_tab_quran),
    stringResource(R.string.search_tab_meaning),
    stringResource(R.string.search_tab_library)
  )
  val queries = listOf("lakum dinukum", "patience and prayer", "Al-Mulk note")

  Column(
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = Modifier
      .fillMaxWidth()
      .padding(16.dp)
  ) {
    // Pill omnibar
    Surface(
      shape = RoundedCornerShape(999.dp),
      color = bg,
      border = BorderStroke(1.dp, border),
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
      ) {
        Text(
          text = queries[scopeIdx],
          fontSize = 13.5.sp,
          fontWeight = FontWeight.SemiBold,
          color = ink
        )
        if (scopeIdx == 0) {
          Text(
            text = "Phonetic",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = emerald
          )
        }
      }
    }

    // Mini scope switcher
    Surface(
      shape = RoundedCornerShape(11.dp),
      color = surfaceSoft,
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
      ) {
        scopes.forEachIndexed { i, title ->
          val active = i == scopeIdx
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (active) surface else Color.Transparent,
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .clickable(role = Role.Tab) { scopeIdx = i }
          ) {
            Text(
              text = title,
              fontSize = 11.5.sp,
              fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
              color = if (active) emerald else muted,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(vertical = 6.dp)
            )
          }
        }
      }
    }

    when (scopeIdx) {
      0 -> {
        Surface(
          shape = RoundedCornerShape(13.dp),
          color = bg,
          border = BorderStroke(1.dp, emerald.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
          ) {
            Row(
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.fillMaxWidth()
            ) {
              Text(
                text = "Al-Kafirun 109:6",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = emerald
              )
              Text(
                text = "Page 603 · Phonetic match",
                fontSize = 11.sp,
                color = muted
              )
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
              Text(
                text = "لَكُمْ دِينُكُمْ وَلِيَ دِينِ",
                fontFamily = meQuranFamily,
                fontSize = 18.sp,
                lineHeight = 30.sp,
                color = ink,
                modifier = Modifier.fillMaxWidth()
              )
            }
          }
        }
      }
      1 -> {
        Surface(
          shape = RoundedCornerShape(13.dp),
          color = bg,
          border = BorderStroke(1.dp, border),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(12.dp)
          ) {
            Text(
              text = "Al-Baqarah 2:45",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = emerald
            )
            Text(
              text = "And seek help through patience and prayer…",
              fontSize = 12.5.sp,
              color = ink
            )
          }
        }
      }
      else -> {
        Surface(
          shape = RoundedCornerShape(13.dp),
          color = bg,
          border = BorderStroke(1.dp, border),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(12.dp)
          ) {
            Box(
              modifier = Modifier
                .width(4.dp)
                .height(26.dp)
                .clip(CircleShape)
                .background(amber)
            )
            Column {
              Text(
                text = "Reflections on excellence",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = ink
              )
              Text(
                text = "Tadabbur note · Al-Mulk 67:2",
                fontSize = 11.5.sp,
                color = muted
              )
            }
          }
        }
      }
    }
  }
}

private data class SampleKhatamPage(
  val juz: Int,
  val sura: String,
  val page: Int,
  val ayahLine: String
)

@Composable
private fun InteractiveKhatamStage(
  isDark: Boolean,
  surfaceSoft: Color,
  ink: Color,
  muted: Color,
  emerald: Color,
  amber: Color,
  border: Color
) {
  val context = LocalContext.current
  val meQuranFamily = remember(context) {
    runCatching { FontFamily(TypefaceManager.getMeQuranTypeface(context)) }.getOrDefault(FontFamily.Serif)
  }
  val mushafBg = if (isDark) Color(0xFF111815) else Color(0xFFFDFBF4)
  val allJuzPages = remember {
    listOf(
      SampleKhatamPage(1, "Al-Baqarah", 2, "الم ۝ ذَٰلِكَ الْكِتَابُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ"),
      SampleKhatamPage(2, "Al-Baqarah", 22, "سَيَقُولُ السُّفَهَاءُ مِنَ النَّاسِ مَا وَلَّاهُمْ عَن قِبْلَتِهِمُ"),
      SampleKhatamPage(3, "Al-Baqarah", 42, "تِلْكَ الرُّسُلُ فَضَّلْنَا بَعْضَهُمْ عَلَىٰ بَعْضٍ"),
      SampleKhatamPage(4, "Ali 'Imran", 62, "لَن تَنَالُوا الْبِرَّ حَتَّىٰ تُنفِقُوا مِمَّا تُحِبُّونَ"),
      SampleKhatamPage(5, "An-Nisa", 82, "وَالْمُحْصَنَاتُ مِنَ النِّسَاءِ إِلَّا مَا مَلَكَتْ أَيْمَانُكُمْ"),
      SampleKhatamPage(6, "An-Nisa", 102, "لَّا يُحِبُّ اللَّهُ الْجَهْرَ بِالسُّوءِ مِنَ الْقَوْلِ"),
      SampleKhatamPage(7, "Al-Ma'idah", 121, "وَإِذَا سَمِعُوا مَا أُنزِلَ إِلَى الرَّسُولِ تَرَىٰ أَعْيُنَهُمْ"),
      SampleKhatamPage(8, "Al-An'am", 142, "وَلَوْ أَنَّنَا نَزَّلْنَا إِلَيْهِمُ الْمَلَائِكَةَ"),
      SampleKhatamPage(9, "Al-A'raf", 162, "قَالَ الْمَلَأُ الَّذِينَ اسْتَكْبَرُوا مِن قَوْمِهِ"),
      SampleKhatamPage(10, "Al-Anfal", 182, "وَاعْلَمُوا أَنَّمَا غَنِمْتُم مِّن شَيْءٍ فَأَنَّ لِلَّهِ خُمُسَهُ"),
      SampleKhatamPage(11, "At-Tawbah", 201, "يَعْتَذِرُونَ إِلَيْكُمْ إِذَا رَجَعْتُمْ إِلَيْهِمْ"),
      SampleKhatamPage(12, "Hud", 222, "وَمَا مِن دَابَّةٍ فِي الْأَرْضِ إِلَّا عَلَى اللَّهِ رِزْقُهَا"),
      SampleKhatamPage(13, "Yusuf", 242, "وَمَا أُبَرِّئُ نَفْسِي ۚ إِنَّ النَّفْسَ لَأَمَّارَةٌ بِالسُّوءِ"),
      SampleKhatamPage(14, "Al-Hijr", 262, "رُّبَمَا يَوَدُّ الَّذِينَ كَفَرُوا لَوْ كَانُوا مُسْلِمِينَ"),
      SampleKhatamPage(15, "Al-Isra", 282, "سُبْحَانَ الَّذِي أَسْرَىٰ بِعَبْدِهِ لَيْلًا مِّنَ الْمَسْجِدِ الْحَرَامِ"),
      SampleKhatamPage(16, "Al-Kahf", 302, "قَالَ أَلَمْ أَقُل لَّكَ إِنَّكَ لَن تَسْتَطِيعَ مَعِيَ صَبْرًا"),
      SampleKhatamPage(17, "Al-Anbiya", 322, "اقْتَرَبَ لِلنَّاسِ حِسَابُهُمْ وَهُمْ فِي غَفْلَةٍ مُّعْرِضُونَ"),
      SampleKhatamPage(18, "Al-Mu'minun", 342, "قَدْ أَفْلَحَ الْمُؤْمِنُونَ ۝ الَّذِينَ هُمْ فِي صَلَاتِهِمْ خَاشِعُونَ"),
      SampleKhatamPage(19, "Al-Furqan", 362, "وَقَالَ الَّذِينَ لَا يَرْجُونَ لِقَاءَنَا لَوْلَا أُنزِلَ عَلَيْنَا الْمَلَائِكَةُ"),
      SampleKhatamPage(20, "An-Naml", 382, "أَمَّنْ خَلَقَ السَّمَاوَاتِ وَالْأَرْضَ وَأَنزَلَ لَكُم مِّنَ السَّمَاءِ مَاءً"),
      SampleKhatamPage(21, "Al-'Ankabut", 402, "اتْلُ مَا أُوحِيَ إِلَيْكَ مِنَ الْكِتَابِ وَأَقِمِ الصَّلَاةَ"),
      SampleKhatamPage(22, "Al-Ahzab", 422, "وَمَن يَقْنُتْ مِنكُنَّ لِلَّهِ وَرَسُولِهِ وَتَعْمَلْ صَالِحًا"),
      SampleKhatamPage(23, "Ya-Sin", 442, "وَمَا أَنزَلْنَا عَلَىٰ قَوْمِهِ مِن بَعْدِهِ مِن جُندٍ مِّنَ السَّمَاءِ"),
      SampleKhatamPage(24, "Az-Zumar", 462, "فَمَنْ أَظْلَمُ مِمَّن كَذَبَ عَلَى اللَّهِ وَكَذَّبَ بِالصِّدْقِ"),
      SampleKhatamPage(25, "Fussilat", 482, "إِلَيْهِ يُرَدُّ عِلْمُ السَّاعَةِ ۚ وَمَا تَخْرُجُ مِن ثَمَرَاتٍ"),
      SampleKhatamPage(26, "Al-Ahqaf", 502, "حم ۝ تَنزِيلُ الْكِتَابِ مِنَ اللَّهِ الْعَزِيزِ الْحَكِيمِ"),
      SampleKhatamPage(27, "Adh-Dhariyat", 522, "قَالَ فَمَا خَطْبُكُمْ أَيُّهَا الْمُرْسَلُونَ"),
      SampleKhatamPage(28, "Al-Mujadila", 542, "قَدْ سَمِعَ اللَّهُ قَوْلَ الَّتِي تُجَادِلُكَ فِي زَوْجِهَا"),
      SampleKhatamPage(29, "Al-Mulk", 562, "تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ"),
      SampleKhatamPage(30, "An-Naba", 582, "عَمَّ يَتَسَاءَلُونَ ۝ عَنِ النَّبَإِ الْعَظِيمِ")
    )
  }
  var activeJuz by remember { mutableIntStateOf(1) }
  val sample = allJuzPages[(activeJuz - 1).coerceIn(0, allJuzPages.lastIndex)]

  fun advanceJuz(delta: Int) {
    activeJuz = (activeJuz + delta).coerceIn(1, 30)
  }

  Column(
    verticalArrangement = Arrangement.spacedBy(11.dp),
    modifier = Modifier
      .fillMaxWidth()
      .padding(16.dp)
  ) {
    // 30-Juz progress header & uniform emerald strip
    Row(
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.fillMaxWidth()
    ) {
      Text(
        text = "Juz $activeJuz of 30",
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = ink
      )
      Text(
        text = if (activeJuz == 30) "Khatam complete" else "$activeJuz / 30 Juz",
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = emerald
      )
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(2.dp),
      modifier = Modifier
        .fillMaxWidth()
        .height(22.dp)
    ) {
      for (juz in 1..30) {
        val filled = juz <= activeJuz
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(3.dp))
            .background(if (filled) emerald else surfaceSoft)
        )
      }
    }

    // Interactive swipeable mini Mushaf page (no instructional text clutter)
    var dragAccum by remember { mutableStateOf(0f) }
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = mushafBg,
      border = BorderStroke(1.dp, border),
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .pointerInput(Unit) {
          detectHorizontalDragGestures(
            onDragStart = { dragAccum = 0f },
            onHorizontalDrag = { change, dragAmount ->
              change.consume()
              dragAccum += dragAmount
            },
            onDragEnd = {
              if (dragAccum > 36f) {
                advanceJuz(+1)
              } else if (dragAccum < -36f) {
                advanceJuz(-1)
              }
              dragAccum = 0f
            }
          )
        }
        .clickable(role = Role.Button) {
          if (activeJuz >= 30) activeJuz = 1 else advanceJuz(+1)
        }
    ) {
      AnimatedContent(
        targetState = sample,
        transitionSpec = {
          val forward = targetState.juz >= initialState.juz
          (slideInHorizontally(tween(200)) { if (forward) -it / 3 else it / 3 } + fadeIn(tween(180))) togetherWith
            (slideOutHorizontally(tween(160)) { if (forward) it / 3 else -it / 3 } + fadeOut(tween(140)))
        },
        label = "khatam_mushaf_page"
      ) { current ->
        Column(
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
          Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = "Juz ${current.juz} · ${current.sura}",
              fontSize = 11.5.sp,
              fontWeight = FontWeight.SemiBold,
              color = muted
            )
            Text(
              text = "p. ${current.page}",
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
              color = emerald
            )
          }
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
              text = current.ayahLine,
              fontFamily = meQuranFamily,
              fontSize = 17.sp,
              lineHeight = 29.sp,
              color = ink,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.fillMaxWidth()
            )
          }
        }
      }
    }
  }
}

@Composable
private fun InlineDownloadProgressCard(
  state: OnboardingDownloadUiState,
  surface: Color,
  surfaceSoft: Color,
  ink: Color,
  muted: Color,
  emerald: Color,
  border: Color,
  onCancel: () -> Unit
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = surface,
      border = BorderStroke(1.dp, border),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(14.dp)
      ) {
        Row(
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = if (state.isProcessing) {
              stringResource(R.string.onboarding_extracting_title)
            } else {
              stringResource(R.string.onboarding_preparing_title)
            },
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = ink
          )
          if (state.progressPercent >= 0) {
            Text(
              text = "${state.progressPercent}%",
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              color = emerald
            )
          }
        }

        if (state.progressPercent >= 0) {
          LinearProgressIndicator(
            progress = { (state.progressPercent / 100f).coerceIn(0f, 1f) },
            color = emerald,
            trackColor = surfaceSoft,
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(CircleShape)
          )
        } else {
          LinearProgressIndicator(
            color = emerald,
            trackColor = surfaceSoft,
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(CircleShape)
          )
        }

        val detail = state.temporaryErrorMessage ?: when {
          state.isProcessing && state.totalFiles > 0 ->
            "${state.processedFiles} / ${state.totalFiles}"
          state.totalBytes > 0L -> {
            val doneMb = state.downloadedBytes / (1024f * 1024f)
            val totalMb = state.totalBytes / (1024f * 1024f)
            String.format(Locale.US, "%.1f / %.1f MB", doneMb, totalMb)
          }
          else -> stringResource(R.string.onboarding_download_footnote)
        }
        Text(
          text = detail,
          fontSize = 12.sp,
          color = muted
        )
      }
    }

    TextButton(onClick = onCancel) {
      Text(
        text = stringResource(android.R.string.cancel),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = muted
      )
    }
  }
}

@Composable
private fun MushafBookGlyph(color: Color, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
    val w = size.width
    val h = size.height
    drawRoundRect(
      color = color,
      topLeft = Offset(w * 0.14f, h * 0.10f),
      size = Size(w * 0.72f, h * 0.80f),
      cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx(), 3.dp.toPx()),
      style = stroke
    )
    drawLine(color, Offset(w * 0.34f, h * 0.34f), Offset(w * 0.68f, h * 0.34f), strokeWidth = stroke.width, cap = StrokeCap.Round)
    drawLine(color, Offset(w * 0.34f, h * 0.54f), Offset(w * 0.58f, h * 0.54f), strokeWidth = stroke.width, cap = StrokeCap.Round)
  }
}

@Composable
private fun EyeToggleGlyph(color: Color, active: Boolean, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round)
    val path = androidx.compose.ui.graphics.Path().apply {
      moveTo(w * 0.08f, h * 0.5f)
      quadraticTo(w * 0.5f, h * 0.12f, w * 0.92f, h * 0.5f)
      quadraticTo(w * 0.5f, h * 0.88f, w * 0.08f, h * 0.5f)
      close()
    }
    drawPath(path, color = color, style = stroke)
    if (active) {
      drawCircle(color = color, radius = w * 0.16f, center = Offset(w * 0.5f, h * 0.5f))
    } else {
      drawCircle(color = color, radius = w * 0.14f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
    }
  }
}

@Composable
private fun StepOrRestartGlyph(isRestart: Boolean, color: Color, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val sw = 2.dp.toPx()
    if (!isRestart) {
      drawLine(color, Offset(w * 0.2f, h * 0.5f), Offset(w * 0.8f, h * 0.5f), strokeWidth = sw, cap = StrokeCap.Round)
      drawLine(color, Offset(w * 0.54f, h * 0.24f), Offset(w * 0.8f, h * 0.5f), strokeWidth = sw, cap = StrokeCap.Round)
      drawLine(color, Offset(w * 0.54f, h * 0.76f), Offset(w * 0.8f, h * 0.5f), strokeWidth = sw, cap = StrokeCap.Round)
    } else {
      val inset = w * 0.16f
      drawArc(
        color = color,
        startAngle = 35f,
        sweepAngle = 280f,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = Size(w - inset * 2f, h - inset * 2f),
        style = Stroke(width = sw, cap = StrokeCap.Round)
      )
      drawLine(color, Offset(w * 0.78f, h * 0.22f), Offset(w * 0.78f, h * 0.44f), strokeWidth = sw, cap = StrokeCap.Round)
      drawLine(color, Offset(w * 0.78f, h * 0.44f), Offset(w * 0.56f, h * 0.44f), strokeWidth = sw, cap = StrokeCap.Round)
    }
  }
}
