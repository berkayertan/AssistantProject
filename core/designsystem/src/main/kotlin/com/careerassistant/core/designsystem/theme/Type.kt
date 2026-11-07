package com.careerassistant.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.careerassistant.core.designsystem.R

/**
 * Manrope variable font (SIL OFL 1.1), one file serving every weight.
 * `variationSettings` is experimental in Compose UI 1.11 and stable from 1.12;
 * without it every weight would render as the font's default instance.
 */
@OptIn(ExperimentalTextApi::class)
private fun manrope(weight: FontWeight) = Font(
    resId = R.font.manrope,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

val Manrope = FontFamily(
    manrope(FontWeight.Normal),
    manrope(FontWeight.Medium),
    manrope(FontWeight.SemiBold),
    manrope(FontWeight.Bold),
    manrope(FontWeight.ExtraBold),
)

private fun style(size: Int, lineHeight: Int, weight: FontWeight, tracking: Double) = TextStyle(
    fontFamily = Manrope,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = tracking.em,
)

internal val CareerTypography = Typography(
    displayLarge = style(52, 60, FontWeight.ExtraBold, -0.02),
    displayMedium = style(44, 52, FontWeight.ExtraBold, -0.02),
    displaySmall = style(36, 44, FontWeight.Bold, -0.015),
    headlineLarge = style(32, 40, FontWeight.Bold, -0.01),
    headlineMedium = style(28, 36, FontWeight.Bold, -0.01),
    headlineSmall = style(24, 32, FontWeight.Bold, -0.005),
    titleLarge = style(20, 28, FontWeight.Bold, 0.0),
    titleMedium = style(16, 24, FontWeight.SemiBold, 0.005),
    titleSmall = style(14, 20, FontWeight.SemiBold, 0.005),
    bodyLarge = style(16, 24, FontWeight.Normal, 0.005),
    bodyMedium = style(14, 20, FontWeight.Normal, 0.01),
    bodySmall = style(12, 16, FontWeight.Normal, 0.02),
    labelLarge = style(14, 20, FontWeight.SemiBold, 0.01),
    labelMedium = style(12, 16, FontWeight.SemiBold, 0.03),
    labelSmall = style(11, 16, FontWeight.SemiBold, 0.04),
)
