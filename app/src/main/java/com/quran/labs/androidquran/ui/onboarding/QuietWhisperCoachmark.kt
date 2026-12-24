package com.quran.labs.androidquran.ui.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.labs.androidquran.R

enum class WhisperCaretPosition {
  NONE,
  TOP_CENTER,
  TOP_END,
  BOTTOM_END
}

/**
 * Style 1: Quiet Whisper Pill.
 * Calm, non-blocking single-step contextual coachmark with zero screen dimming and
 * an accurate directional pointer aligned to the target icon or control.
 */
@Composable
fun QuietWhisperCoachmark(
  visible: Boolean,
  message: String,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
  caret: WhisperCaretPosition = WhisperCaretPosition.NONE,
  caretEndInset: Dp = 28.dp,
  isAmberAccent: Boolean = false,
  useDarkTheme: Boolean = isSystemInDarkTheme()
) {
  val pillBg = if (useDarkTheme) Color(0xF5EEF4F0) else Color(0xF216201B)
  val pillInk = if (useDarkTheme) Color(0xFF111C16) else Color(0xFFF8FAF8)
  val actionColor = when {
    isAmberAccent && useDarkTheme -> Color(0xFFA7650E)
    isAmberAccent -> Color(0xFFF3BD65)
    useDarkTheme -> Color(0xFF146646)
    else -> Color(0xFF7EE0B4)
  }

  val isTopCaret = caret == WhisperCaretPosition.TOP_END || caret == WhisperCaretPosition.TOP_CENTER

  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(tween(200)) + slideInVertically(tween(200)) { if (isTopCaret) -12 else 12 },
    exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { if (isTopCaret) -8 else 8 },
    modifier = modifier
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
    ) {
      if (caret == WhisperCaretPosition.TOP_CENTER) {
        Box(
          modifier = Modifier.fillMaxWidth(),
          contentAlignment = Alignment.Center
        ) {
          WhisperTriangle(pointingUp = true, color = pillBg)
        }
      } else if (caret == WhisperCaretPosition.TOP_END) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(end = caretEndInset),
          contentAlignment = Alignment.CenterEnd
        ) {
          WhisperTriangle(pointingUp = true, color = pillBg)
        }
      }

      Surface(
        shape = RoundedCornerShape(15.dp),
        color = pillBg,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp)
        ) {
          if (isAmberAccent) {
            Box(
              modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(actionColor)
            )
          }
          Text(
            text = message,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
            color = pillInk,
            modifier = Modifier.weight(1f)
          )
          Text(
            text = stringResource(R.string.coachmark_got_it),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = actionColor,
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .clickable(role = Role.Button, onClick = onDismiss)
              .padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }
      }

      if (caret == WhisperCaretPosition.BOTTOM_END) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(end = caretEndInset),
          contentAlignment = Alignment.CenterEnd
        ) {
          WhisperTriangle(pointingUp = false, color = pillBg)
        }
      }
    }
  }
}

@Composable
private fun WhisperTriangle(pointingUp: Boolean, color: Color) {
  Canvas(
    modifier = Modifier
      .width(12.dp)
      .height(6.dp)
  ) {
    val path = Path().apply {
      if (pointingUp) {
        moveTo(size.width / 2f, 0f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
      } else {
        moveTo(0f, 0f)
        lineTo(size.width, 0f)
        lineTo(size.width / 2f, size.height)
      }
      close()
    }
    drawPath(path, color = color)
  }
}
