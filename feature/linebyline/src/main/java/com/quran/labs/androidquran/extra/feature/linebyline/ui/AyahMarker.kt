package com.quran.labs.androidquran.extra.feature.linebyline.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer

@Composable
fun AyahMarker(
  lineId: Int,
  centerX: Float,
  centerY: Float,
  ringColor: Color,
  innerColor: Color,
  text: String,
  textColor: Color,
  textWidthRatio: Float,
  hasTadabburNote: Boolean = false,
  noteBadgeColor: Color = Color(0xFFD4912A)
) {
  val textMeasurer = rememberTextMeasurer()

  Canvas(modifier = Modifier.fillMaxSize()) {
    val width = this.size.width
    val strokeWidth = 0.003f * width
    val markerDimen = (0.025f * 2 * width).toInt()
    val radius = markerDimen / 2f

    val lastLineIndex = 14
    val lineHeight = this.size.width * 174 / 1080

    val xOffset = ((centerX * this.size.width) - (markerDimen / 2))
    val yStart = (this.size.height - lineHeight) / lastLineIndex * lineId
    val yOffset = (yStart + (centerY * lineHeight) - (markerDimen / 2))
    val center = Offset(xOffset + radius, yOffset + radius)

    drawCircle(innerColor, radius, center = center)
    drawCircle(
      color = ringColor,
      radius = radius,
      center = center,
      style = Stroke(width = strokeWidth)
    )

    val fontSize = (width * textWidthRatio).toSp()
    val measurement =
      textMeasurer.measure(text, TextStyle.Default.copy(color = textColor, fontSize = fontSize))

    drawText(
      measurement,
      topLeft = Offset(
        xOffset + (radius - (measurement.size.width / 2)),
        yOffset + (radius - (measurement.size.height / 2)) + 4 - 1
      )
    )

    if (hasTadabburNote) {
      val badgeRadius = radius * 0.36f
      val badgeCenter = Offset(
        center.x + radius * 0.78f,
        center.y - radius * 0.78f
      )
      drawCircle(
        color = innerColor,
        radius = badgeRadius + strokeWidth * 1.4f,
        center = badgeCenter
      )
      drawCircle(
        color = noteBadgeColor,
        radius = badgeRadius,
        center = badgeCenter
      )
    }
  }
}
