package com.quran.labs.androidquran.ui.hafiz

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.data.HafizPracticeMode
import com.quran.labs.androidquran.data.HafizRevealStyle

/**
 * Immutable UI state for the Option A Mushaf-adaptive Glass Capsule floating toolbar.
 */
data class HafizCapsuleUiState(
  val practiceMode: HafizPracticeMode = HafizPracticeMode.MURAJAAH,
  val shortPressStyle: HafizRevealStyle = HafizRevealStyle.REVEAL,
  val revealedAyahs: Int = 0,
  val totalAyahs: Int = 0,
  val revealedWords: Int = 0,
  val firstWordsCount: Int = 0,
  val flaggedCountOnPage: Int = 0,
  val collapsed: Boolean = false,
  val isNightPaper: Boolean = false,
  val isSepiaPaper: Boolean = false,
  val activeEntryTitle: String? = null,
  val queuePositionLabel: String? = null
) {
  val allRevealed: Boolean
    get() = totalAyahs > 0 && revealedAyahs >= totalAyahs

  val canUndo: Boolean
    get() = revealedAyahs > 0 || revealedWords > 0

  val progressFraction: Float
    get() = if (totalAyahs <= 0) 0f else (revealedAyahs.toFloat() / totalAyahs.toFloat()).coerceIn(0f, 1f)
}

internal fun modeAccentColor(mode: HafizPracticeMode, isDark: Boolean): Color = when (mode) {
  HafizPracticeMode.MURAJAAH -> if (isDark) Color(0xFFE2A03F) else Color(0xFFC58122)
  HafizPracticeMode.LEARNING -> if (isDark) Color(0xFF38C28F) else Color(0xFF187A59)
  HafizPracticeMode.EXAM -> if (isDark) Color(0xFFE66770) else Color(0xFFC7414B)
  HafizPracticeMode.CUSTOM -> if (isDark) Color(0xFF7C8CF8) else Color(0xFF5A68D8)
}

internal fun modeLabelRes(mode: HafizPracticeMode): Int = when (mode) {
  HafizPracticeMode.MURAJAAH -> R.string.hafiz_preset_murajaah
  HafizPracticeMode.LEARNING -> R.string.hafiz_preset_learning
  HafizPracticeMode.EXAM -> R.string.hafiz_preset_exam
  HafizPracticeMode.CUSTOM -> R.string.hafiz_preset_custom
}

/**
 * Option A Glass Capsule floating toolbar.
 *
 * - Collapsed pebble: Circular progress ring (tap to expand) + interactive Mode picker chip
 *   (`● Muraja'ah ▾` -> switches mode directly in 1 tap!).
 * - Expanded capsule: Progress ring (tap to collapse), mode-colored Hero (`Undo` + `Next`),
 *   explicit `Hint` button (`Hint Off` / `Hint 1..3`), 1-tap `Flag` (long-press opens review),
 *   `Options`, and 1-tap `Exit Hifz`.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HafizGlassCapsuleBar(
  state: HafizCapsuleUiState,
  onToggleCollapse: () -> Unit,
  onSelectMode: (HafizPracticeMode) -> Unit,
  onStepForward: () -> Unit,
  onStepLongPress: () -> Unit,
  onUndo: () -> Unit,
  onCycleFirstWords: () -> Unit,
  onFlagActiveAyah: () -> Unit,
  onOpenReviewSheet: () -> Unit,
  onOpenOptions: () -> Unit,
  onExitHifz: () -> Unit,
  modifier: Modifier = Modifier
) {
  val isDark = state.isNightPaper
  val isSepia = state.isSepiaPaper && !isDark
  val modeAccent = modeAccentColor(state.practiceMode, isDark)
  val amberAccent = if (isDark) Color(0xFFE8AB4C) else Color(0xFFC87D16)
  val roseAccent = if (isDark) Color(0xFFE66770) else Color(0xFFC7414B)

  val capsuleBg = when {
    isDark -> Color(0xEB181F1C)
    isSepia -> Color(0xECF5EAD4)
    else -> Color(0xEDFCF9F2)
  }
  val capsuleBorder = when {
    isDark -> Color(0x40D2AE66)
    isSepia -> Color(0x478C632B)
    else -> Color(0x3B826C42)
  }
  val btnBg = when {
    isDark -> Color(0x16FFFFFF)
    isSepia -> Color(0x122C2216)
    else -> Color(0x101F2421)
  }
  val inkColor = when {
    isDark -> Color(0xFFF1EDE2)
    isSepia -> Color(0xFF2C2216)
    else -> Color(0xFF1C221F)
  }
  val mutedInk = when {
    isDark -> Color(0xFF96A19B)
    isSepia -> Color(0xFF6E5C45)
    else -> Color(0xFF6B685E)
  }

  val animatedProgress by animateFloatAsState(
    targetValue = state.progressFraction,
    animationSpec = tween(durationMillis = 240),
    label = "capsuleProgress"
  )

  val stepLabel = when {
    state.allRevealed -> stringResource(R.string.hafiz_step_restart)
    state.practiceMode == HafizPracticeMode.EXAM -> stringResource(R.string.hafiz_step_check_ayah)
    state.shortPressStyle == HafizRevealStyle.WORD_BY_WORD -> stringResource(R.string.hafiz_step_next_word)
    else -> stringResource(R.string.hafiz_step_next_ayah)
  }

  val collapseDesc = stringResource(
    if (state.collapsed) R.string.hafiz_mini_expand else R.string.hafiz_mini_collapse
  )

  var modeMenuExpanded by remember { mutableStateOf(false) }

  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.End,
    verticalArrangement = Arrangement.spacedBy(5.dp)
  ) {
    // Context pill when opened from a specific Hifz tab target (e.g. "Berendah diri di awal doa")
    val entryTitle = state.activeEntryTitle?.takeIf { it.isNotBlank() }
    if (entryTitle != null) {
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = capsuleBg,
        border = BorderStroke(1.dp, capsuleBorder),
        shadowElevation = 0.dp,
        modifier = Modifier
          .clip(RoundedCornerShape(999.dp))
          .clickable(role = Role.Button, onClick = onOpenReviewSheet)
      ) {
        Row(
          modifier = Modifier
            .widthIn(max = 260.dp)
            .padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Box(
            modifier = Modifier
              .size(6.dp)
              .clip(CircleShape)
              .background(modeAccent)
          )
          Text(
            text = entryTitle,
            color = inkColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
          )
          val queueLabel = state.queuePositionLabel
          if (!queueLabel.isNullOrBlank()) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(modeAccent.copy(alpha = if (isDark) 0.22f else 0.14f))
                .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
              Text(
                text = queueLabel,
                color = modeAccent,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
              )
            }
          }
        }
      }
    }

    Surface(
      shape = RoundedCornerShape(999.dp),
      color = capsuleBg,
      border = BorderStroke(1.dp, capsuleBorder),
      shadowElevation = 0.dp
    ) {
      Box(modifier = Modifier.width(IntrinsicSize.Max)) {
        Row(
        modifier = Modifier.padding(
          start = 6.dp,
          end = if (state.collapsed) 8.dp else 6.dp,
          top = 5.dp,
          bottom = 6.dp
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        // Left: Progress Ring (toggles collapse/expand)
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(btnBg)
            .clickable(role = Role.Button, onClick = onToggleCollapse)
            .semantics { contentDescription = collapseDesc },
          contentAlignment = Alignment.Center
        ) {
          Canvas(modifier = Modifier.size(36.dp)) {
            val stroke = 2.5.dp.toPx()
            val inset = stroke / 2f + 1.5.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            drawArc(
              color = inkColor.copy(alpha = 0.14f),
              startAngle = -90f,
              sweepAngle = 360f,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            val sweep = (animatedProgress * 360f).coerceAtLeast(if (state.totalAyahs > 0) 10f else 0f)
            if (sweep > 0f) {
              drawArc(
                color = modeAccent,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
              )
            }
          }
          val ringText = if (state.totalAyahs > 0) {
            "${state.revealedAyahs}/${state.totalAyahs}"
          } else {
            "—"
          }
          Text(
            text = ringText,
            color = inkColor,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
          )
        }

        // Smooth single-surface transition between collapsed pebble and expanded capsule
        AnimatedContent(
          targetState = state.collapsed,
          transitionSpec = {
            (fadeIn(animationSpec = tween(durationMillis = 150, delayMillis = 45)) togetherWith
              fadeOut(animationSpec = tween(durationMillis = 80)))
              .using(
                SizeTransform(clip = true) { _, _ ->
                  tween(durationMillis = 220, easing = FastOutSlowInEasing)
                }
              )
          },
          label = "capsuleCollapseExpand"
        ) { isCollapsed ->
          if (isCollapsed) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
              Box {
                Row(
                  modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(modeAccent.copy(alpha = if (isDark) 0.18f else 0.12f))
                    .clickable(role = Role.Button) { modeMenuExpanded = true }
                    .padding(start = 9.dp, end = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                  Box(
                    modifier = Modifier
                      .size(6.dp)
                      .clip(CircleShape)
                      .background(modeAccent)
                  )
                  Text(
                    text = stringResource(modeLabelRes(state.practiceMode)),
                    color = inkColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                  )
                  Icon(
                    imageVector = QuranIcons.ExpandMore,
                    contentDescription = stringResource(R.string.hafiz_presets_title),
                    tint = mutedInk,
                    modifier = Modifier.size(15.dp)
                  )
                }

                if (modeMenuExpanded) {
                  DropdownMenu(
                    expanded = true,
                    onDismissRequest = { modeMenuExpanded = false }
                  ) {
                    HafizPracticeMode.entries.forEach { mode ->
                      val itemAccent = modeAccentColor(mode, isDark)
                      val isSelected = mode == state.practiceMode
                      DropdownMenuItem(
                        text = {
                          Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                          ) {
                            Box(
                              modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(itemAccent)
                            )
                            Text(
                              text = stringResource(modeLabelRes(mode)),
                              fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                              fontSize = 13.sp
                            )
                          }
                        },
                        trailingIcon = if (isSelected) {
                          {
                            Icon(
                              imageVector = QuranIcons.Check,
                              contentDescription = null,
                              tint = itemAccent,
                              modifier = Modifier.size(16.dp)
                            )
                          }
                        } else null,
                        onClick = {
                          modeMenuExpanded = false
                          onSelectMode(mode)
                        }
                      )
                    }
                  }
                }
              }

              Box(
                modifier = Modifier
                  .size(28.dp)
                  .clip(CircleShape)
                  .clickable(role = Role.Button, onClick = onToggleCollapse),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = QuranIcons.ChevronRight,
                  contentDescription = collapseDesc,
                  tint = mutedInk,
                  modifier = Modifier.size(16.dp)
                )
              }
            }
          } else {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              // Center Hero Group: Undo + Step Reveal
              Row(
                modifier = Modifier
                  .clip(RoundedCornerShape(999.dp))
                  .background(modeAccent)
                  .padding(2.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                val undoDesc = stringResource(R.string.hafiz_step_undo)
                Box(
                  modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (state.canUndo) 0.16f else 0.06f))
                    .alpha(if (state.canUndo) 1f else 0.4f)
                    .clickable(enabled = state.canUndo, role = Role.Button, onClick = onUndo)
                    .semantics { contentDescription = undoDesc },
                  contentAlignment = Alignment.Center
                ) {
                  UndoGlyph(tint = Color.White, modifier = Modifier.size(13.dp))
                }

                Row(
                  modifier = Modifier
                    .height(28.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .combinedClickable(
                      role = Role.Button,
                      onClick = onStepForward,
                      onLongClick = onStepLongPress
                    )
                    .padding(start = 8.dp, end = 9.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                  Text(
                    text = stepLabel,
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                  )
                  Text(
                    text = if (state.allRevealed) "↻" else "→",
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }

              // Explicit "Hint" button (Hint Off / Hint 1 / Hint 2 / Hint 3)
              val allowHints = state.practiceMode.allowFirstWords
              val hintActive = allowHints && state.firstWordsCount > 0
              val hintBg = if (hintActive) {
                modeAccent.copy(alpha = if (isDark) 0.22f else 0.14f)
              } else {
                btnBg
              }
              val hintBorder = if (hintActive) modeAccent.copy(alpha = 0.45f) else Color.Transparent
              val hintTint = when {
                !allowHints -> mutedInk
                hintActive -> modeAccent
                else -> inkColor
              }
              val hintText = if (!allowHints || state.firstWordsCount <= 0) {
                stringResource(R.string.hafiz_hint_off)
              } else {
                stringResource(R.string.hafiz_hint_count, state.firstWordsCount)
              }
              Box(
                modifier = Modifier
                  .height(32.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .background(hintBg)
                  .border(1.dp, hintBorder, RoundedCornerShape(999.dp))
                  .alpha(if (allowHints) 1f else 0.42f)
                  .clickable(role = Role.Button, onClick = onCycleFirstWords)
                  .padding(horizontal = 9.dp),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = hintText,
                  color = hintTint,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1
                )
              }

              // 1-tap Flag Mistake (long-press opens full review sheet)
              val hasFlags = state.flaggedCountOnPage > 0
              val flagDesc = stringResource(R.string.hafiz_flag_ayah_action)
              Row(
                modifier = Modifier
                  .height(32.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .background(if (hasFlags) amberAccent.copy(alpha = 0.18f) else btnBg)
                  .border(
                    width = 1.dp,
                    color = if (hasFlags) amberAccent.copy(alpha = 0.48f) else Color.Transparent,
                    shape = RoundedCornerShape(999.dp)
                  )
                  .combinedClickable(
                    role = Role.Button,
                    onClick = onFlagActiveAyah,
                    onLongClick = onOpenReviewSheet
                  )
                  .padding(horizontal = if (hasFlags) 8.dp else 9.dp)
                  .semantics { contentDescription = flagDesc },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
              ) {
                FlagGlyph(
                  tint = if (hasFlags) amberAccent else inkColor,
                  filled = hasFlags,
                  modifier = Modifier.size(13.dp)
                )
                if (hasFlags) {
                  Text(
                    text = state.flaggedCountOnPage.toString(),
                    color = amberAccent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                  )
                }
              }

              // Subtle divider
              Box(
                modifier = Modifier
                  .width(1.dp)
                  .height(16.dp)
                  .background(inkColor.copy(alpha = 0.14f))
              )

              // Options gear
              Box(
                modifier = Modifier
                  .size(32.dp)
                  .clip(CircleShape)
                  .background(btnBg)
                  .clickable(role = Role.Button, onClick = onOpenOptions),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = QuranIcons.Settings,
                  contentDescription = stringResource(R.string.hafiz_options_title),
                  tint = inkColor,
                  modifier = Modifier.size(17.dp)
                )
              }

              // 1-tap Exit Hifz mode button
              Box(
                modifier = Modifier
                  .size(32.dp)
                  .clip(CircleShape)
                  .background(roseAccent.copy(alpha = 0.14f))
                  .clickable(role = Role.Button, onClick = onExitHifz),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = QuranIcons.Close,
                  contentDescription = stringResource(R.string.hafiz_exit_mode),
                  tint = roseAccent,
                  modifier = Modifier.size(16.dp)
                )
              }
            }
          }
        }
      }

        // Integrated bottom hairline progress bar (fits intrinsic width of capsule!)
        Canvas(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .height(2.5.dp)
        ) {
          val r = CornerRadius(size.height / 2f, size.height / 2f)
          drawRoundRect(
            color = inkColor.copy(alpha = 0.12f),
            cornerRadius = r
          )
          val fillFrac = animatedProgress.coerceAtLeast(if (state.totalAyahs > 0) 0.06f else 0f)
          if (fillFrac > 0f) {
            drawRoundRect(
              color = modeAccent,
              size = Size(size.width * fillFrac, size.height),
              cornerRadius = r
            )
          }
        }
      }
    }
  }
}

@Composable
private fun UndoGlyph(
  tint: Color,
  modifier: Modifier = Modifier
) {
  Canvas(modifier = modifier) {
    val stroke = 1.7.dp.toPx()
    val pad = stroke
    val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
    drawArc(
      color = tint,
      startAngle = -155f,
      sweepAngle = 250f,
      useCenter = false,
      topLeft = Offset(pad, pad),
      size = arcSize,
      style = Stroke(width = stroke, cap = StrokeCap.Round)
    )
    val arrowPath = Path().apply {
      val ax = pad + size.width * 0.08f
      val ay = pad + size.height * 0.25f
      moveTo(ax, ay - 3.dp.toPx())
      lineTo(ax - 1.dp.toPx(), ay + 1.5.dp.toPx())
      lineTo(ax + 3.5.dp.toPx(), ay + 1.dp.toPx())
    }
    drawPath(
      path = arrowPath,
      color = tint,
      style = Stroke(width = stroke, cap = StrokeCap.Round)
    )
  }
}

@Composable
private fun FlagGlyph(
  tint: Color,
  filled: Boolean,
  modifier: Modifier = Modifier
) {
  Canvas(modifier = modifier) {
    val stroke = 1.5.dp.toPx()
    val poleX = size.width * 0.22f
    drawLine(
      color = tint,
      start = Offset(poleX, size.height * 0.14f),
      end = Offset(poleX, size.height * 0.88f),
      strokeWidth = stroke,
      cap = StrokeCap.Round
    )
    val flagPath = Path().apply {
      moveTo(poleX, size.height * 0.18f)
      lineTo(size.width * 0.84f, size.height * 0.30f)
      lineTo(poleX, size.height * 0.56f)
      close()
    }
    if (filled) {
      drawPath(path = flagPath, color = tint)
    } else {
      drawPath(
        path = flagPath,
        color = tint,
        style = Stroke(width = stroke, cap = StrokeCap.Round)
      )
    }
  }
}
