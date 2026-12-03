package com.huseyink.rapidquiz.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.huseyink.rapidquiz.R

/** Headings: Poppins (bundled static files). */
val Poppins = FontFamily(
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold),
)

/** Body: Inter (one bundled variable font, weight picked by variation settings; minSdk 26 supports it). */
@OptIn(ExperimentalTextApi::class)
private fun inter(weight: FontWeight) = Font(
    resId = R.font.inter_variable,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

val Inter = FontFamily(
    inter(FontWeight.Normal),
    inter(FontWeight.Medium),
    inter(FontWeight.SemiBold),
    inter(FontWeight.Bold),
)

private fun heading(size: Int, line: Int) = TextStyle(
    fontFamily = Poppins,
    fontWeight = FontWeight.Bold,
    fontSize = size.sp,
    lineHeight = line.sp,
)

private fun body(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = Inter,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
)

val Typography = Typography(
    displayLarge = heading(57, 64),
    displayMedium = heading(45, 52),
    displaySmall = heading(36, 44),
    headlineLarge = heading(32, 40),
    headlineMedium = heading(28, 36),
    headlineSmall = heading(24, 32),
    // Question text is 22 sp.
    titleLarge = heading(22, 30),
    titleMedium = body(18, 26, FontWeight.SemiBold),
    titleSmall = body(16, 22, FontWeight.SemiBold),
    bodyLarge = body(16, 24),
    bodyMedium = body(14, 20),
    bodySmall = body(12, 16),
    labelLarge = body(16, 22, FontWeight.SemiBold),
    labelMedium = body(14, 20, FontWeight.Medium),
    labelSmall = body(12, 16, FontWeight.Medium),
)
