@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.quran.labs.androidquran.ui.hafiz

import android.content.Context
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import kotlinx.coroutines.launch

/**
 * Configuration for a Takrar (memorization audio repetition) session in Hifz mode.
 */
data class TakrarConfig(
  val repeatPerAyah: Int = 3,
  val repeatRange: Int = 1, // -1 means infinite
  val playbackSpeed: Float = 1.0f,
  val pauseSeconds: Int = 0,
  val cumulativeChain: Boolean = false
)

/**
 * Compose Material 3 bottom sheet for configuring Takrar audio loops (ayah repeat, range repeat,
 * speed, recite-along silence pause, and traditional 3-3-3 cumulative chain memorization).
 */
class HifzTakrarSheetWrapper(
  context: Context,
  private val useDarkTheme: Boolean,
  private val scopeLabel: String,
  private val initialConfig: TakrarConfig,
  private val isTakrarActive: Boolean,
  private val onStartTakrar: (TakrarConfig) -> Unit,
  private val onStopTakrar: () -> Unit,
  private val onDismissed: () -> Unit
) : FrameLayout(context) {

  private var hasDismissed = false

  init {
    val composeView = ComposeView(context).apply {
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
      setContent {
        QuranTheme(useDarkTheme = useDarkTheme) {
          TakrarSheet()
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

  @OptIn(ExperimentalLayoutApi::class)
  @Composable
  private fun TakrarSheet() {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var repeatPerAyah by remember { mutableIntStateOf(initialConfig.repeatPerAyah) }
    var repeatRange by remember { mutableIntStateOf(initialConfig.repeatRange) }
    var playbackSpeed by remember { mutableFloatStateOf(initialConfig.playbackSpeed) }
    var pauseSeconds by remember { mutableIntStateOf(initialConfig.pauseSeconds) }
    var cumulativeChain by remember { mutableStateOf(initialConfig.cumulativeChain) }

    fun closeSheet(after: (() -> Unit)? = null) {
      scope.launch {
        try {
          sheetState.hide()
        } finally {
          dismissOnce()
          after?.invoke()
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
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.hafiz_takrar_title),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold
            )
            Text(
              text = scopeLabel,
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

        Spacer(modifier = Modifier.height(14.dp))

        // Cumulative Chain toggle (3-3-3 method)
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (cumulativeChain) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
          } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
          },
          border = BorderStroke(
            width = 1.dp,
            color = if (cumulativeChain) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outlineVariant
          ),
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { cumulativeChain = !cumulativeChain }
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.hafiz_takrar_cumulative),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = stringResource(R.string.hafiz_takrar_cumulative_sub),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
              checked = cumulativeChain,
              onCheckedChange = { cumulativeChain = it }
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
          text = stringResource(R.string.hafiz_takrar_repeat_ayah),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(1, 2, 3, 5, 7).forEach { count ->
            FilterChip(
              selected = repeatPerAyah == count,
              onClick = { repeatPerAyah = count },
              label = { Text("${count}×") }
            )
          }
        }

        if (!cumulativeChain) {
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = stringResource(R.string.hafiz_takrar_repeat_range),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Spacer(modifier = Modifier.height(6.dp))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 3, 5, -1).forEach { count ->
              val label = if (count < 0) stringResource(R.string.hafiz_takrar_infinite) else "${count}×"
              FilterChip(
                selected = repeatRange == count,
                onClick = { repeatRange = count },
                label = { Text(label) }
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = stringResource(R.string.hafiz_takrar_pause),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(0, 2, 4, 6).forEach { sec ->
            val label = if (sec == 0) stringResource(R.string.hafiz_takrar_pause_off) else "${sec}s"
            FilterChip(
              selected = pauseSeconds == sec,
              onClick = { pauseSeconds = sec },
              label = { Text(label) }
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = stringResource(R.string.hafiz_takrar_speed),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(0.75f, 1.0f, 1.25f).forEach { spd ->
            FilterChip(
              selected = playbackSpeed == spd,
              onClick = { playbackSpeed = spd },
              label = { Text("${spd}×") }
            )
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Button(
          onClick = {
            val cfg = TakrarConfig(
              repeatPerAyah = repeatPerAyah,
              repeatRange = repeatRange,
              playbackSpeed = playbackSpeed,
              pauseSeconds = pauseSeconds,
              cumulativeChain = cumulativeChain
            )
            closeSheet { onStartTakrar(cfg) }
          },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(stringResource(R.string.hafiz_takrar_start))
        }

        if (isTakrarActive) {
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedButton(
            onClick = { closeSheet(onStopTakrar) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(stringResource(R.string.hafiz_takrar_stop))
          }
        }
      }
    }
  }

  companion object {
    fun show(
      context: Context,
      hostContainer: ViewGroup,
      useDarkTheme: Boolean,
      scopeLabel: String,
      initialConfig: TakrarConfig,
      isTakrarActive: Boolean,
      onStartTakrar: (TakrarConfig) -> Unit,
      onStopTakrar: () -> Unit,
      onDismissed: () -> Unit = {}
    ) {
      lateinit var wrapper: HifzTakrarSheetWrapper
      wrapper = HifzTakrarSheetWrapper(
        context = context,
        useDarkTheme = useDarkTheme,
        scopeLabel = scopeLabel,
        initialConfig = initialConfig,
        isTakrarActive = isTakrarActive,
        onStartTakrar = onStartTakrar,
        onStopTakrar = onStopTakrar,
        onDismissed = {
          hostContainer.removeView(wrapper)
          onDismissed()
        }
      )
      hostContainer.addView(
        wrapper,
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
      )
    }
  }
}
