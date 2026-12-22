package com.quran.labs.androidquran.ui.collection

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.quran.data.model.SuraAyah
import com.quran.data.model.highlight.HighlightColor
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.ui.util.TypefaceManager
import com.quran.mobile.collection.AyahCollectionDao
import com.quran.mobile.collection.model.AyahCollection
import com.quran.mobile.collection.model.AyahCollectionEntry
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

enum class ShareCardTheme {
  PARCHMENT,
  SAPPHIRE,
  NIGHT_GOLD
}

/**
 * Editorial Verse Share Card renderer and JSON Collection export/import utilities.
 */
object CollectionSharing {

  fun exportCollectionToJson(
    collection: AyahCollection,
    entries: List<AyahCollectionEntry>
  ): String {
    val root = JSONObject()
    root.put("format", "quran_collection_v1")
    root.put("name", collection.name)
    root.put("note", collection.note)
    collection.color?.let { root.put("color", it.name) }
    root.put("showOnPage", collection.showOnPage)
    root.put("isWird", collection.isWird)
    val arr = JSONArray()
    for (entry in entries) {
      val obj = JSONObject()
      obj.put("name", entry.name)
      obj.put("startSura", entry.startSura)
      obj.put("startAyah", entry.startAyah)
      obj.put("endSura", entry.endSura)
      obj.put("endAyah", entry.endAyah)
      if (entry.note.isNotBlank()) obj.put("note", entry.note)
      if (entry.targetCount > 1) obj.put("targetCount", entry.targetCount)
      arr.put(obj)
    }
    root.put("entries", arr)
    return root.toString(2)
  }

  fun shareCollectionJson(
    context: Context,
    collection: AyahCollection,
    entries: List<AyahCollectionEntry>
  ) {
    val json = exportCollectionToJson(collection, entries)
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, collection.name)
      putExtra(Intent.EXTRA_TEXT, json)
    }
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.collection_export_json)))
  }

  data class ImportedCollectionResult(
    val collectionId: Long,
    val name: String,
    val entryCount: Int
  )

  suspend fun importCollectionFromJson(
    rawJson: String,
    dao: AyahCollectionDao
  ): ImportedCollectionResult? {
    return runCatching {
      val trimmed = rawJson.trim()
      val jsonStart = trimmed.indexOf('{')
      val jsonEnd = trimmed.lastIndexOf('}')
      if (jsonStart < 0 || jsonEnd <= jsonStart) return null
      val root = JSONObject(trimmed.substring(jsonStart, jsonEnd + 1))
      val name = root.optString("name", "").trim()
      if (name.isEmpty()) return null
      val note = root.optString("note", "").trim()
      val colorRaw = root.optString("color", "")
      val color = HighlightColor.entries.firstOrNull { it.name.equals(colorRaw, ignoreCase = true) }
      val showOnPage = root.optBoolean("showOnPage", false)
      val isWird = root.optBoolean("isWird", false)
      val arr = root.optJSONArray("entries") ?: JSONArray()

      val collectionId = dao.createCollection(
        name = name,
        note = note,
        color = color,
        showOnPage = color != null && showOnPage,
        isWird = isWird
      )
      var importedCount = 0
      for (i in 0 until arr.length()) {
        val item = arr.optJSONObject(i) ?: continue
        val sSura = item.optInt("startSura", -1)
        val sAyah = item.optInt("startAyah", -1)
        val eSura = item.optInt("endSura", sSura)
        val eAyah = item.optInt("endAyah", sAyah)
        if (sSura !in 1..114 || eSura !in 1..114 || sAyah < 1 || eAyah < 1) continue
        val entryName = item.optString("name", "$sSura:$sAyah").trim().ifEmpty { "$sSura:$sAyah" }
        val entryNote = item.optString("note", "").trim()
        val targetCount = item.optInt("targetCount", 1).coerceAtLeast(1)
        val start = minOf(SuraAyah(sSura, sAyah), SuraAyah(eSura, eAyah))
        val end = maxOf(SuraAyah(sSura, sAyah), SuraAyah(eSura, eAyah))
        dao.addEntry(
          collectionId = collectionId,
          name = entryName,
          start = start,
          end = end,
          note = entryNote,
          targetCount = targetCount
        )
        importedCount++
      }
      ImportedCollectionResult(collectionId, name, importedCount)
    }.getOrNull()
  }

  /**
   * Renders a high-DPI editorial verse share card bitmap ready for sharing as a PNG.
   */
  fun renderVerseShareCardBitmap(
    context: Context,
    arabicText: String,
    translationText: String?,
    reference: String,
    collectionTitle: String?,
    theme: ShareCardTheme
  ): Bitmap {
    val width = 1080
    val padX = 96
    val padTop = 112
    val padBottom = 104
    val contentWidth = width - padX * 2

    val (bgColor, cardSurface, primaryText, mutedText, accentColor) = when (theme) {
      ShareCardTheme.PARCHMENT -> CardPalette(
        bg = Color.parseColor("#FAF8F5"),
        surface = Color.parseColor("#FFFFFF"),
        primary = Color.parseColor("#1C1E21"),
        muted = Color.parseColor("#5E646E"),
        accent = Color.parseColor("#1B5E98")
      )
      ShareCardTheme.SAPPHIRE -> CardPalette(
        bg = Color.parseColor("#102A43"),
        surface = Color.parseColor("#173756"),
        primary = Color.parseColor("#F8FAFC"),
        muted = Color.parseColor("#CBD5E1"),
        accent = Color.parseColor("#E2AF56")
      )
      ShareCardTheme.NIGHT_GOLD -> CardPalette(
        bg = Color.parseColor("#141517"),
        surface = Color.parseColor("#1E2024"),
        primary = Color.parseColor("#F2EFEA"),
        muted = Color.parseColor("#A1A1AA"),
        accent = Color.parseColor("#E2AF56")
      )
    }

    val arabicPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = primaryText
      textSize = 58f
      typeface = TypefaceManager.getMeQuranTypeface(context)
    }
    val arabicLayout = StaticLayout.Builder
      .obtain(arabicText.trim(), 0, arabicText.trim().length, arabicPaint, contentWidth)
      .setAlignment(Layout.Alignment.ALIGN_CENTER)
      .setLineSpacing(18f, 1.35f)
      .setIncludePad(true)
      .build()

    val cleanTranslation = translationText?.trim()?.takeIf { it.isNotEmpty() }
    val translationPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = mutedText
      textSize = 34f
      typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    val translationLayout = cleanTranslation?.let { tr ->
      StaticLayout.Builder
        .obtain(tr, 0, tr.length, translationPaint, contentWidth)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setLineSpacing(10f, 1.25f)
        .build()
    }

    val refPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accentColor
      textSize = 30f
      typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    }
    val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = mutedText
      textSize = 24f
      alpha = 180
      typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }

    val headerH = if (!collectionTitle.isNullOrBlank()) 64 else 20
    val trBlockH = if (translationLayout != null) translationLayout.height + 54 else 0
    val footerH = 110
    val totalHeight = (padTop + headerH + arabicLayout.height + trBlockH + footerH + padBottom)
      .coerceAtLeast(760)
      .coerceAtMost(2400)

    val bitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(bgColor)

    // Subtle framed editorial inner sheet
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = cardSurface
      style = Paint.Style.FILL
    }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accentColor
      alpha = 55
      style = Paint.Style.STROKE
      strokeWidth = 3f
    }
    val cardRect = RectF(44f, 44f, (width - 44).toFloat(), (totalHeight - 44).toFloat())
    canvas.drawRoundRect(cardRect, 36f, 36f, cardPaint)
    canvas.drawRoundRect(cardRect, 36f, 36f, borderPaint)

    // Accent bar at top center
    val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accentColor
      style = Paint.Style.FILL
    }
    canvas.drawRoundRect(
      RectF(width / 2f - 48f, 84f, width / 2f + 48f, 92f),
      4f, 4f, barPaint
    )

    var y = padTop.toFloat()
    if (!collectionTitle.isNullOrBlank()) {
      val titleW = brandPaint.measureText(collectionTitle)
      canvas.drawText(collectionTitle, (width - titleW) / 2f, y + 24f, brandPaint)
      y += 64f
    } else {
      y += 20f
    }

    canvas.save()
    canvas.translate(padX.toFloat(), y)
    arabicLayout.draw(canvas)
    canvas.restore()
    y += arabicLayout.height + 44f

    if (translationLayout != null) {
      // Hairline divider
      val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        alpha = 65
        strokeWidth = 2f
      }
      canvas.drawLine(width / 2f - 80f, y - 16f, width / 2f + 80f, y - 16f, divPaint)

      canvas.save()
      canvas.translate(padX.toFloat(), y + 10f)
      translationLayout.draw(canvas)
      canvas.restore()
      y += translationLayout.height + 54f
    }

    val refW = refPaint.measureText(reference)
    canvas.drawText(reference, (width - refW) / 2f, y + 24f, refPaint)

    val appLabel = context.getString(R.string.app_name)
    val appW = brandPaint.measureText(appLabel)
    canvas.drawText(appLabel, (width - appW) / 2f, (totalHeight - 84).toFloat(), brandPaint)

    return bitmap
  }

  fun shareVerseCardBitmap(
    context: Context,
    bitmap: Bitmap,
    reference: String
  ) {
    val dir = File(context.cacheDir, "share-cards").apply { mkdirs() }
    val outFile = File(dir, "ayah_card_${System.currentTimeMillis()}.png")
    FileOutputStream(outFile).use { stream ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 96, stream)
    }
    val authority = context.getString(R.string.file_authority)
    val uri = FileProvider.getUriForFile(context, authority, outFile)
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "image/png"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, reference)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
      Intent.createChooser(intent, context.getString(R.string.collection_share_card))
    )
  }

  private data class CardPalette(
    val bg: Int,
    val surface: Int,
    val primary: Int,
    val muted: Int,
    val accent: Int
  )
}
