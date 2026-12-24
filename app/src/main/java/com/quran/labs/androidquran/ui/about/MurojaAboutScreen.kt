@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.quran.labs.androidquran.ui.about

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.quran.labs.androidquran.BuildConfig
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.ui.core.QuranIcons

@Immutable
private data class AboutColors(
  val canvas: Color,
  val card: Color,
  val stroke: Color,
  val textPrimary: Color,
  val textMuted: Color,
  val accent: Color,
  val accentSoft: Color,
  val chipBg: Color
)

@Immutable
private data class AboutCreditItem(
  @StringRes val titleRes: Int,
  @StringRes val summaryRes: Int,
  @StringRes val urlRes: Int? = null
)

@Immutable
private data class AboutLibraryItem(
  @StringRes val nameRes: Int,
  @StringRes val urlRes: Int
)

private val CardShape = RoundedCornerShape(18.dp)
private val PillShape = RoundedCornerShape(999.dp)
private val ChipShape = RoundedCornerShape(10.dp)

@Composable
private fun rememberAboutColors(): AboutColors {
  val context = LocalContext.current
  val isDark = isSystemInDarkTheme()
  return remember(context, isDark) {
    val accent = Color(ContextCompat.getColor(context, R.color.accent_navy_gold))
    AboutColors(
      canvas = Color(ContextCompat.getColor(context, R.color.surface)),
      card = Color(ContextCompat.getColor(context, R.color.secondary_dark_background)),
      stroke = Color(ContextCompat.getColor(context, R.color.card_stroke_color)),
      textPrimary = Color(ContextCompat.getColor(context, R.color.text_primary)),
      textMuted = Color(ContextCompat.getColor(context, R.color.sura_details_color)),
      accent = accent,
      accentSoft = accent.copy(alpha = if (isDark) 0.18f else 0.12f),
      chipBg = Color(ContextCompat.getColor(context, R.color.chip_background_unselected))
    )
  }
}

@Composable
private fun rememberAppIconBitmap(): Bitmap? {
  val context = LocalContext.current
  return remember(context) {
    runCatching {
      val drawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher) ?: return@runCatching null
      val size = (72 * context.resources.displayMetrics.density).toInt().coerceAtLeast(128)
      val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bitmap)
      drawable.setBounds(0, 0, size, size)
      drawable.draw(canvas)
      bitmap
    }.getOrNull()
  }
}

@Composable
fun MurojaAboutScreen(
  onOpenUrl: (String) -> Unit
) {
  val colors = rememberAboutColors()
  val appIcon = rememberAppIconBitmap()

  val imageCredit = remember {
    when (BuildConfig.FLAVOR) {
      "naskh" -> AboutCreditItem(
        titleRes = R.string.about_images,
        summaryRes = R.string.about_naskh_images,
        urlRes = R.string.about_naskh_images_url
      )
      "qaloon" -> AboutCreditItem(
        titleRes = R.string.about_images,
        summaryRes = R.string.about_qaloon_images,
        urlRes = null
      )
      else -> AboutCreditItem(
        titleRes = R.string.about_images,
        summaryRes = R.string.about_madani_images,
        urlRes = R.string.about_madani_images_url
      )
    }
  }

  val dataSources = remember(imageCredit) {
    listOf(
      imageCredit,
      AboutCreditItem(R.string.about_quranicaudio, R.string.about_quranicaudio_summary, R.string.about_quranicaudio_url),
      AboutCreditItem(R.string.about_quran_ksu, R.string.about_quran_ksu_summary, R.string.about_quran_ksu_url),
      AboutCreditItem(R.string.about_furqan, R.string.about_furqan_summary, R.string.about_furqan_url),
      AboutCreditItem(R.string.about_quran_enc, R.string.about_quran_enc_summary, R.string.about_quran_enc_url),
      AboutCreditItem(R.string.about_tanzil, R.string.about_tanzil_summary, R.string.about_tanzil_url),
      AboutCreditItem(R.string.about_noorhidayat, R.string.about_noorhidayat_summary, R.string.about_noorhidayat_url)
    )
  }

  val openSourceLibraries = remember {
    listOf(
      AboutLibraryItem(R.string.about_lafzi, R.string.about_lafzi_url),
      AboutLibraryItem(R.string.about_androidx, R.string.about_androidx_url),
      AboutLibraryItem(R.string.about_kotlin, R.string.about_kotlin_url),
      AboutLibraryItem(R.string.about_dagger2, R.string.about_dagger2_url),
      AboutLibraryItem(R.string.about_okhttp, R.string.about_okhttp_url),
      AboutLibraryItem(R.string.about_rxjava, R.string.about_rxjava_url),
      AboutLibraryItem(R.string.about_rxandroid, R.string.about_rxandroid_url),
      AboutLibraryItem(R.string.about_moshi, R.string.about_moshi_url),
      AboutLibraryItem(R.string.about_sliding_panel, R.string.about_sliding_panel_url),
      AboutLibraryItem(R.string.about_timber, R.string.about_timber_url),
      AboutLibraryItem(R.string.about_material_components, R.string.about_material_components_url),
      AboutLibraryItem(R.string.about_dnsjava, R.string.about_dnsjava_url),
      AboutLibraryItem(R.string.about_numberPicker, R.string.about_numberPicker_url)
    )
  }

  val murojaUrl = stringResource(R.string.about_mengaji_url)
  val upstreamUrl = stringResource(R.string.about_original_project_url)
  val contributorsUrl = stringResource(R.string.about_contributors_url)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.canvas)
      .verticalScroll(rememberScrollState())
      .navigationBarsPadding()
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // 1. Hero Brand Card
    AboutCard(colors) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 22.dp)
      ) {
        if (appIcon != null) {
          Box(
            modifier = Modifier
              .size(68.dp)
              .clip(RoundedCornerShape(18.dp))
              .border(1.dp, colors.stroke, RoundedCornerShape(18.dp))
          ) {
            Image(
              bitmap = appIcon.asImageBitmap(),
              contentDescription = stringResource(R.string.app_name),
              modifier = Modifier.fillMaxSize()
            )
          }
          Spacer(modifier = Modifier.height(12.dp))
        }

        Text(
          text = stringResource(R.string.app_name),
          fontSize = 22.sp,
          fontWeight = FontWeight.Bold,
          color = colors.textPrimary
        )

        Spacer(modifier = Modifier.height(6.dp))

        Surface(
          shape = PillShape,
          color = colors.accentSoft
        ) {
          Text(
            text = stringResource(R.string.about_version_format, BuildConfig.VERSION_NAME),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.accent,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text = stringResource(R.string.about_mengaji_description),
          fontSize = 13.5.sp,
          lineHeight = 20.sp,
          color = colors.textMuted,
          textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          AboutPillAction(
            icon = QuranIcons.OpenInNew,
            label = stringResource(R.string.about_source_code),
            accent = true,
            colors = colors,
            onClick = { onOpenUrl(murojaUrl) },
            modifier = Modifier.weight(1f)
          )
          AboutPillAction(
            icon = QuranIcons.MenuBook,
            label = stringResource(R.string.about_original_project_title),
            accent = false,
            colors = colors,
            onClick = { onOpenUrl(upstreamUrl) },
            modifier = Modifier.weight(1f)
          )
        }
      }
    }

    // 2. Original Project & Contributors
    SectionKicker(stringResource(R.string.about_original_project), colors)
    AboutCard(colors) {
      AboutLinkRow(
        title = stringResource(R.string.about_original_project_title),
        summary = stringResource(R.string.about_description),
        colors = colors,
        onClick = { onOpenUrl(upstreamUrl) }
      )
      AboutDivider(colors)
      AboutLinkRow(
        title = stringResource(R.string.about_contributors),
        summary = stringResource(R.string.about_contributors_summary),
        colors = colors,
        onClick = { onOpenUrl(contributorsUrl) }
      )
    }

    // 3. Data Sources
    SectionKicker(stringResource(R.string.about_data_sources), colors)
    AboutCard(colors) {
      dataSources.forEachIndexed { index, item ->
        if (index > 0) AboutDivider(colors)
        val url = item.urlRes?.let { stringResource(it) }
        AboutLinkRow(
          title = stringResource(item.titleRes),
          summary = stringResource(item.summaryRes),
          colors = colors,
          onClick = url?.let { target -> { onOpenUrl(target) } }
        )
      }
    }

    // 4. Open Source Libraries (compact wrap chips)
    SectionKicker(stringResource(R.string.about_open_source), colors)
    AboutCard(colors) {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp)
      ) {
        Text(
          text = stringResource(R.string.about_open_source_hint),
          fontSize = 12.sp,
          color = colors.textMuted
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          openSourceLibraries.forEach { lib ->
            val libUrl = stringResource(lib.urlRes)
            Surface(
              shape = ChipShape,
              color = colors.chipBg,
              border = BorderStroke(1.dp, colors.stroke),
              modifier = Modifier
                .clip(ChipShape)
                .clickable(role = Role.Button) { onOpenUrl(libUrl) }
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
              ) {
                Text(
                  text = stringResource(lib.nameRes),
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.Medium,
                  color = colors.textPrimary,
                  maxLines = 1
                )
                Icon(
                  imageVector = QuranIcons.OpenInNew,
                  contentDescription = null,
                  tint = colors.textMuted,
                  modifier = Modifier.size(12.dp)
                )
              }
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))
  }
}

@Composable
private fun SectionKicker(title: String, colors: AboutColors) {
  Text(
    text = title.uppercase(),
    fontSize = 11.5.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = 0.8.sp,
    color = colors.textMuted,
    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
  )
}

@Composable
private fun AboutCard(
  colors: AboutColors,
  content: @Composable ColumnScope.() -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(CardShape)
      .background(colors.card)
      .border(1.dp, colors.stroke, CardShape),
    content = content
  )
}

@Composable
private fun AboutDivider(colors: AboutColors) {
  HorizontalDivider(
    thickness = 1.dp,
    color = colors.stroke,
    modifier = Modifier.padding(horizontal = 14.dp)
  )
}

@Composable
private fun AboutPillAction(
  icon: ImageVector,
  label: String,
  accent: Boolean,
  colors: AboutColors,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val bg = if (accent) colors.accentSoft else colors.chipBg
  val fg = if (accent) colors.accent else colors.textPrimary
  val borderColor = if (accent) colors.accent.copy(alpha = 0.35f) else colors.stroke
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .background(bg)
      .border(1.dp, borderColor, RoundedCornerShape(12.dp))
      .clickable(role = Role.Button, onClick = onClick)
      .padding(horizontal = 10.dp, vertical = 10.dp)
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = fg,
      modifier = Modifier.size(15.dp)
    )
    Text(
      text = label,
      fontSize = 12.5.sp,
      fontWeight = FontWeight.SemiBold,
      color = fg,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@Composable
private fun AboutLinkRow(
  title: String,
  summary: String,
  colors: AboutColors,
  onClick: (() -> Unit)?
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
      .fillMaxWidth()
      .then(
        if (onClick != null) {
          Modifier.clickable(role = Role.Button, onClick = onClick)
        } else {
          Modifier
        }
      )
      .padding(horizontal = 14.dp, vertical = 12.dp)
  ) {
    Column(
      verticalArrangement = Arrangement.spacedBy(3.dp),
      modifier = Modifier.weight(1f)
    ) {
      Text(
        text = title,
        fontSize = 14.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = colors.textPrimary
      )
      Text(
        text = summary,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
        color = colors.textMuted
      )
    }
    if (onClick != null) {
      Spacer(modifier = Modifier.width(10.dp))
      Icon(
        imageVector = QuranIcons.OpenInNew,
        contentDescription = null,
        tint = colors.textMuted,
        modifier = Modifier.size(16.dp)
      )
    }
  }
}
