package com.quran.labs.androidquran.ui.khatam

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.data.core.QuranInfo
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.data.QuranDisplayData
import com.quran.labs.androidquran.khatam.KhatamGoalType
import com.quran.labs.androidquran.khatam.KhatamPlanRepository
import com.quran.labs.androidquran.khatam.KhatamPlanState

private const val TOTAL_JUZ = 30
private const val JUZ_GRID_COLUMNS = 10

/**
 * Option B — 30-Juz Manuscript Map for the Surahs tab and its interactive 30-Juz plan sheet.
 */
@Composable
fun KhatamPlanSection(
  repository: KhatamPlanRepository,
  quranInfo: QuranInfo,
  quranDisplayData: QuranDisplayData,
  totalPages: Int,
  latestReadingPage: () -> Int,
  onContinueReading: (page: Int) -> Unit
) {
  val state by repository.stateFlow.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.STARTED)
  var showSheet by remember { mutableStateOf(false) }
  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        val current = System.currentTimeMillis()
        if (current - nowMillis >= 60_000L) {
          nowMillis = current
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  KhatamPlanBanner(
    state = state,
    nowMillis = nowMillis,
    quranInfo = quranInfo,
    quranDisplayData = quranDisplayData,
    onContinueReading = { onContinueReading(state.nextPageToRead) },
    onStartNextCycle = { repository.startNextKhatamCycle(totalPages) },
    onOpenSheet = { showSheet = true }
  )

  if (showSheet) {
    KhatamPlanBottomSheet(
      state = state,
      quranInfo = quranInfo,
      quranDisplayData = quranDisplayData,
      totalPages = totalPages,
      latestReadingPage = latestReadingPage().coerceIn(1, totalPages.coerceAtLeast(1)),
      onSavePlan = { goalType, targetDays, fixedDaily, startPage, resetProgress ->
        repository.savePlan(
          goalType = goalType,
          targetDays = targetDays,
          fixedDailyPages = fixedDaily,
          startPage = startPage,
          totalPages = totalPages,
          resetProgress = resetProgress
        )
        showSheet = false
      },
      onSetCurrentPage = { page -> repository.setCurrentPageProgress(page) },
      onStartNextCycle = {
        repository.startNextKhatamCycle(totalPages)
        showSheet = false
      },
      onClearPlan = {
        repository.clearPlan()
        showSheet = false
      },
      onDismiss = { showSheet = false }
    )
  }
}

@Composable
private fun KhatamPlanBanner(
  state: KhatamPlanState,
  nowMillis: Long,
  quranInfo: QuranInfo,
  quranDisplayData: QuranDisplayData,
  onContinueReading: () -> Unit,
  onStartNextCycle: () -> Unit,
  onOpenSheet: () -> Unit
) {
  val context = LocalContext.current
  val isDark = isSystemInDarkTheme()
  val activeJuzColor = if (isDark) Color(0xFFE4A84B) else Color(0xFFC47F1B)

  if (!state.isActive) {
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 4.dp)
        .clip(RoundedCornerShape(18.dp))
        .clickable(role = Role.Button, onClick = onOpenSheet)
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 12.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = stringResource(R.string.khatam_empty_juz_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
          )
          FilledTonalButton(
            onClick = onOpenSheet,
            shape = RoundedCornerShape(999.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
            modifier = Modifier.height(32.dp)
          ) {
            Text(
              text = stringResource(R.string.khatam_plan_start),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold
            )
          }
        }

        JuzManuscriptStrip(
          completedJuzCount = 0,
          activeJuz = null,
          activeJuzFillFraction = 0f,
          activeJuzColor = activeJuzColor
        )

        Text(
          text = if (state.completedKhatams > 0) {
            pluralStringResource(
              R.plurals.khatam_completed_count,
              state.completedKhatams,
              state.completedKhatams
            )
          } else {
            stringResource(R.string.khatam_empty_juz_subtitle)
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
    return
  }

  val now = nowMillis
  val dailyTarget = state.dailyTargetPages(now)
  val goalMet = state.isDailyGoalMet(now)
  val currentPage = state.nextPageToRead
  val activeJuz = remember(currentPage, state.isCycleComplete) {
    if (state.isCycleComplete) {
      TOTAL_JUZ
    } else {
      quranInfo.getJuzFromPage(currentPage).coerceIn(1, TOTAL_JUZ)
    }
  }
  val completedJuzCount = if (state.isCycleComplete) TOTAL_JUZ else (activeJuz - 1).coerceAtLeast(0)
  val activeJuzFillFraction = remember(activeJuz, state.pagesCompletedInCycle, state.totalPages, state.isCycleComplete) {
    if (state.isCycleComplete) {
      1f
    } else {
      val juzStart = quranInfo.getStartingPageForJuz(activeJuz).coerceIn(1, state.totalPages.coerceAtLeast(1))
      val juzEnd = if (activeJuz < TOTAL_JUZ) {
        (quranInfo.getStartingPageForJuz(activeJuz + 1) - 1).coerceAtLeast(juzStart)
      } else {
        state.totalPages.coerceAtLeast(juzStart)
      }
      val juzPages = (juzEnd - juzStart + 1).coerceAtLeast(1)
      val completedInJuz = (state.pagesCompletedInCycle - (juzStart - 1)).coerceIn(0, juzPages)
      (completedInJuz.toFloat() / juzPages.toFloat()).coerceIn(0f, 1f)
    }
  }
  val suraName = remember(currentPage) {
    quranDisplayData.getSuraNameFromPage(context, currentPage, false)
  }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(
      width = 1.dp,
      color = if (goalMet || state.isCycleComplete) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
      } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
      }
    ),
    modifier = Modifier
      .fillMaxWidth()
      .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 4.dp)
      .clip(RoundedCornerShape(18.dp))
      .clickable(
        role = Role.Button,
        onClick = if (state.isCycleComplete) onOpenSheet else onContinueReading
      )
  ) {
    Column(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = if (state.isCycleComplete) {
            stringResource(R.string.khatam_cycle_complete_title)
          } else {
            stringResource(R.string.khatam_juz_of_total, activeJuz)
          },
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f)
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
          if (goalMet || state.isCycleComplete) {
            Icon(
              imageVector = QuranIcons.Check,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp)
            )
          }
          Text(
            text = if (goalMet || state.isCycleComplete) {
              stringResource(R.string.khatam_today_done)
            } else {
              stringResource(R.string.khatam_today_short, state.todayPagesRead, dailyTarget)
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (goalMet || state.isCycleComplete) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            }
          )
        }
      }

      JuzManuscriptStrip(
        completedJuzCount = completedJuzCount,
        activeJuz = if (state.isCycleComplete) null else activeJuz,
        activeJuzFillFraction = activeJuzFillFraction,
        activeJuzColor = activeJuzColor
      )

      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = if (state.isCycleComplete) {
            stringResource(R.string.khatam_cycle_complete_summary, state.totalPages)
          } else {
            stringResource(R.string.khatam_page_sura_summary, currentPage, suraName)
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        TextButton(
          onClick = onOpenSheet,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
          modifier = Modifier.height(32.dp)
        ) {
          Text(
            text = stringResource(R.string.khatam_map_button),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        if (state.isCycleComplete) {
          Button(
            onClick = onStartNextCycle,
            shape = RoundedCornerShape(999.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
            modifier = Modifier.height(32.dp)
          ) {
            Text(
              text = stringResource(R.string.khatam_start_next),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold
            )
          }
        } else {
          Button(
            onClick = onContinueReading,
            shape = RoundedCornerShape(999.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
            modifier = Modifier.height(32.dp)
          ) {
            Text(
              text = stringResource(R.string.khatam_continue_short),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }
    }
  }
}

@Composable
private fun JuzManuscriptStrip(
  completedJuzCount: Int,
  activeJuz: Int?,
  activeJuzFillFraction: Float,
  activeJuzColor: Color,
  modifier: Modifier = Modifier
) {
  val completedColor = MaterialTheme.colorScheme.primary
  val upcomingColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(11.dp)
  ) {
    val gap = 2.dp.toPx()
    val cornerPx = 2.5.dp.toPx()
    val blockWidth = ((size.width - gap * (TOTAL_JUZ - 1)) / TOTAL_JUZ).coerceAtLeast(1f)
    val radius = CornerRadius(cornerPx, cornerPx)

    for (juzIndex in 0 until TOTAL_JUZ) {
      val juz = juzIndex + 1
      val left = juzIndex * (blockWidth + gap)
      when {
        juz <= completedJuzCount -> {
          drawRoundRect(
            color = completedColor,
            topLeft = Offset(left, 0f),
            size = Size(blockWidth, size.height),
            cornerRadius = radius
          )
        }
        juz == activeJuz -> {
          drawRoundRect(
            color = upcomingColor,
            topLeft = Offset(left, 0f),
            size = Size(blockWidth, size.height),
            cornerRadius = radius
          )
          val fillWidth = (blockWidth * activeJuzFillFraction.coerceIn(0.18f, 1f)).coerceAtMost(blockWidth)
          drawRoundRect(
            color = activeJuzColor,
            topLeft = Offset(left, 0f),
            size = Size(fillWidth, size.height),
            cornerRadius = radius
          )
        }
        else -> {
          drawRoundRect(
            color = upcomingColor,
            topLeft = Offset(left, 0f),
            size = Size(blockWidth, size.height),
            cornerRadius = radius
          )
        }
      }
    }
  }
}

private enum class KhatamPresetChoice {
  DAYS_30,
  DAYS_60,
  PAGES_4,
  CUSTOM
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KhatamPlanBottomSheet(
  state: KhatamPlanState,
  quranInfo: QuranInfo,
  quranDisplayData: QuranDisplayData,
  totalPages: Int,
  latestReadingPage: Int,
  onSavePlan: (
    goalType: KhatamGoalType,
    targetDays: Int,
    fixedDailyPages: Int,
    startPage: Int,
    resetProgress: Boolean
  ) -> Unit,
  onSetCurrentPage: (Int) -> Unit,
  onStartNextCycle: () -> Unit,
  onClearPlan: () -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val initialPreset = remember(state) {
    when {
      !state.isActive -> KhatamPresetChoice.DAYS_30
      state.goalType == KhatamGoalType.FINISH_IN_DAYS && state.targetDays == 30 -> KhatamPresetChoice.DAYS_30
      state.goalType == KhatamGoalType.FINISH_IN_DAYS && state.targetDays == 60 -> KhatamPresetChoice.DAYS_60
      state.goalType == KhatamGoalType.PAGES_PER_DAY && state.fixedDailyPages == 4 -> KhatamPresetChoice.PAGES_4
      else -> KhatamPresetChoice.CUSTOM
    }
  }

  var preset by remember { mutableStateOf(initialPreset) }
  var goalType by remember { mutableStateOf(state.goalType) }
  var targetDaysText by remember { mutableStateOf(state.targetDays.toString()) }
  var dailyPagesText by remember { mutableStateOf(state.fixedDailyPages.toString()) }
  var startPageText by remember {
    mutableStateOf(
      if (state.isActive) state.currentPage.toString() else "1"
    )
  }

  val parsedDays = targetDaysText.toIntOrNull()?.coerceIn(1, 365) ?: 30
  val parsedDaily = dailyPagesText.toIntOrNull()?.coerceIn(1, totalPages) ?: 10
  val parsedStartPage = startPageText.toIntOrNull()?.coerceIn(1, totalPages) ?: 1
  val selectedJuz = remember(parsedStartPage) {
    quranInfo.getJuzFromPage(parsedStartPage).coerceIn(1, TOTAL_JUZ)
  }
  val selectedSura = remember(parsedStartPage) {
    quranDisplayData.getSuraNameFromPage(context, parsedStartPage, false)
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .imePadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 22.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.khatam_map_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = stringResource(R.string.khatam_map_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = QuranIcons.Close,
            contentDescription = stringResource(R.string.hafiz_close)
          )
        }
      }

      if (state.isActive && state.isCycleComplete) {
        Spacer(modifier = Modifier.height(12.dp))
        Button(
          onClick = onStartNextCycle,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(stringResource(R.string.khatam_start_next))
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Interactive compact 3x10 30-Juz Manuscript Grid (1-10, 11-20, 21-30)
      Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        for (row in 0 until (TOTAL_JUZ / JUZ_GRID_COLUMNS)) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            for (col in 0 until JUZ_GRID_COLUMNS) {
              val juz = row * JUZ_GRID_COLUMNS + col + 1
              val isDone = juz < selectedJuz
              val isCurrent = juz == selectedJuz
              val bgColor = when {
                isCurrent -> MaterialTheme.colorScheme.primary
                isDone -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                else -> MaterialTheme.colorScheme.surfaceContainerLow
              }
              val borderColor = when {
                isCurrent -> MaterialTheme.colorScheme.primary
                isDone -> MaterialTheme.colorScheme.primary.copy(alpha = 0.36f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
              }
              val textColor = when {
                isCurrent -> MaterialTheme.colorScheme.onPrimary
                isDone -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurfaceVariant
              }
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .weight(1f)
                  .height(28.dp)
                  .clip(RoundedCornerShape(7.dp))
                  .background(bgColor)
                  .border(1.dp, borderColor, RoundedCornerShape(7.dp))
                  .clickable(role = Role.Button) {
                    val juzStart = quranInfo.getStartingPageForJuz(juz).coerceIn(1, totalPages)
                    startPageText = juzStart.toString()
                  }
              ) {
                Text(
                  text = juz.toString(),
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = textColor,
                  maxLines = 1
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Quiet editorial summary rows
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      SummaryLineRow(
        label = stringResource(R.string.khatam_active_juz_label),
        value = stringResource(R.string.khatam_juz_starts_page, selectedJuz, parsedStartPage, selectedSura)
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      if (state.completedKhatams > 0) {
        SummaryLineRow(
          label = stringResource(R.string.khatam_completed_cycles_label),
          value = pluralStringResource(
            R.plurals.khatam_completed_count,
            state.completedKhatams,
            state.completedKhatams
          )
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      }

      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = stringResource(R.string.khatam_presets_header),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Spacer(modifier = Modifier.height(8.dp))

      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        PresetCard(
          title = stringResource(R.string.khatam_preset_30d_title),
          subtitle = stringResource(R.string.khatam_preset_30d_sub),
          selected = preset == KhatamPresetChoice.DAYS_30,
          onClick = {
            preset = KhatamPresetChoice.DAYS_30
            goalType = KhatamGoalType.FINISH_IN_DAYS
            targetDaysText = "30"
          },
          modifier = Modifier.weight(1f)
        )
        PresetCard(
          title = stringResource(R.string.khatam_preset_60d_title),
          subtitle = stringResource(R.string.khatam_preset_60d_sub),
          selected = preset == KhatamPresetChoice.DAYS_60,
          onClick = {
            preset = KhatamPresetChoice.DAYS_60
            goalType = KhatamGoalType.FINISH_IN_DAYS
            targetDaysText = "60"
          },
          modifier = Modifier.weight(1f)
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        PresetCard(
          title = stringResource(R.string.khatam_preset_4p_title),
          subtitle = stringResource(R.string.khatam_preset_4p_sub),
          selected = preset == KhatamPresetChoice.PAGES_4,
          onClick = {
            preset = KhatamPresetChoice.PAGES_4
            goalType = KhatamGoalType.PAGES_PER_DAY
            dailyPagesText = "4"
          },
          modifier = Modifier.weight(1f)
        )
        PresetCard(
          title = stringResource(R.string.khatam_preset_custom_title),
          subtitle = stringResource(R.string.khatam_preset_custom_sub),
          selected = preset == KhatamPresetChoice.CUSTOM,
          onClick = { preset = KhatamPresetChoice.CUSTOM },
          modifier = Modifier.weight(1f)
        )
      }

      AnimatedVisibility(visible = preset == KhatamPresetChoice.CUSTOM) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Spacer(modifier = Modifier.height(14.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            ModeSegmentButton(
              label = stringResource(R.string.khatam_goal_by_days),
              selected = goalType == KhatamGoalType.FINISH_IN_DAYS,
              onClick = { goalType = KhatamGoalType.FINISH_IN_DAYS },
              modifier = Modifier.weight(1f)
            )
            ModeSegmentButton(
              label = stringResource(R.string.khatam_goal_by_pages),
              selected = goalType == KhatamGoalType.PAGES_PER_DAY,
              onClick = { goalType = KhatamGoalType.PAGES_PER_DAY },
              modifier = Modifier.weight(1f)
            )
          }

          Spacer(modifier = Modifier.height(10.dp))
          if (goalType == KhatamGoalType.FINISH_IN_DAYS) {
            val approxPerDay = ((totalPages + parsedDays - 1) / parsedDays).coerceAtLeast(1)
            OutlinedTextField(
              value = targetDaysText,
              onValueChange = { input -> targetDaysText = input.filter { it.isDigit() }.take(3) },
              label = { Text(stringResource(R.string.khatam_target_days_label)) },
              supportingText = {
                Text(stringResource(R.string.khatam_approx_pages_per_day, approxPerDay))
              },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth()
            )
          } else {
            val approxDays = ((totalPages + parsedDaily - 1) / parsedDaily).coerceAtLeast(1)
            OutlinedTextField(
              value = dailyPagesText,
              onValueChange = { input -> dailyPagesText = input.filter { it.isDigit() }.take(3) },
              label = { Text(stringResource(R.string.khatam_daily_pages_label)) },
              supportingText = {
                Text(stringResource(R.string.khatam_approx_days_to_finish, approxDays))
              },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth()
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        OutlinedTextField(
          value = startPageText,
          onValueChange = { input -> startPageText = input.filter { it.isDigit() }.take(3) },
          label = {
            Text(
              stringResource(
                if (state.isActive) R.string.khatam_current_page_label else R.string.khatam_start_page_label
              )
            )
          },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f)
        )
        if (latestReadingPage > 1 && latestReadingPage.toString() != startPageText) {
          OutlinedButton(
            onClick = { startPageText = latestReadingPage.toString() },
            shape = RoundedCornerShape(12.dp)
          ) {
            Text(stringResource(R.string.khatam_use_last_page, latestReadingPage))
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
      ) {
        if (state.isActive) {
          TextButton(onClick = onClearPlan) {
            Text(
              text = stringResource(R.string.khatam_remove_plan),
              color = MaterialTheme.colorScheme.error
            )
          }
        }
        Spacer(modifier = Modifier.weight(1f))
        Button(
          shape = RoundedCornerShape(999.dp),
          onClick = {
            val pageChanged = state.isActive && parsedStartPage != state.currentPage
            if (pageChanged) {
              onSetCurrentPage(parsedStartPage)
            }
            onSavePlan(
              goalType,
              parsedDays,
              parsedDaily,
              parsedStartPage,
              !state.isActive
            )
          }
        ) {
          Text(
            stringResource(
              if (state.isActive) R.string.khatam_save_plan else R.string.khatam_plan_start
            )
          )
        }
      }
    }
  }
}

@Composable
private fun SummaryLineRow(
  label: String,
  value: String
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 10.dp)
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.width(12.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@Composable
private fun PresetCard(
  title: String,
  subtitle: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (selected) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
      MaterialTheme.colorScheme.surface
    },
    border = BorderStroke(
      width = if (selected) 1.5.dp else 1.dp,
      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    ),
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

@Composable
private fun ModeSegmentButton(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = if (selected) {
      MaterialTheme.colorScheme.primaryContainer
    } else {
      MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    },
    border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
    modifier = modifier
      .height(38.dp)
      .clip(RoundedCornerShape(10.dp))
      .clickable(onClick = onClick)
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
      )
    }
  }
}
