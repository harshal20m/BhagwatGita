package com.gitaapp.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.gitaapp.R

/** Noto Serif: only for the transliteration, where italics help tell it from the translation. */
val NotoSerif = FontFamily(
    Font(R.font.noto_serif_regular, FontWeight.Normal),
    Font(R.font.noto_serif_bold, FontWeight.Bold),
    Font(R.font.noto_serif_italic, FontWeight.Normal, FontStyle.Italic)
)

val NotoSans = FontFamily(
    Font(R.font.noto_sans_regular, FontWeight.Normal),
    Font(R.font.noto_sans_medium, FontWeight.Medium)
)

@OptIn(ExperimentalTextApi::class)
private fun baloo(weight: FontWeight) =
    Font(R.font.baloo2, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

/** Baloo 2: rounded and bold, drawn for Latin and Devanagari together. One variable font file. */
val Baloo = FontFamily(
    baloo(FontWeight.Medium), baloo(FontWeight.SemiBold), baloo(FontWeight.Bold), baloo(FontWeight.ExtraBold)
)

private fun display(weight: FontWeight, size: Int, line: Int) =
    TextStyle(fontFamily = Baloo, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

private fun reading(size: Int, line: Int) =
    TextStyle(fontFamily = NotoSans, fontWeight = FontWeight.Normal, fontSize = size.sp, lineHeight = line.sp, letterSpacing = 0.1.sp)

/** Titles, shlokas and buttons in Baloo; anything longer than a line or two in Noto Sans. */
val GitaTypography = Typography(
    displayLarge   = display(FontWeight.ExtraBold, 56, 62),
    displayMedium  = display(FontWeight.ExtraBold, 44, 50),
    displaySmall   = display(FontWeight.ExtraBold, 36, 42),
    headlineLarge  = display(FontWeight.ExtraBold, 33, 39),
    headlineMedium = display(FontWeight.ExtraBold, 30, 36),
    headlineSmall  = display(FontWeight.ExtraBold, 26, 32),
    titleLarge     = display(FontWeight.Bold, 22, 30),
    titleMedium    = display(FontWeight.Bold, 17, 24),
    titleSmall     = display(FontWeight.SemiBold, 15, 21),
    bodyLarge      = reading(16, 26),
    bodyMedium     = reading(14, 22),
    bodySmall      = reading(13, 19),
    labelLarge     = display(FontWeight.SemiBold, 15, 20),
    labelMedium    = display(FontWeight.SemiBold, 13, 18),
    labelSmall     = display(FontWeight.Medium, 12, 16)
)
