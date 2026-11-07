package com.careerassistant.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Design tokens that Material's [androidx.compose.material3.ColorScheme] has no slot for. */
@Immutable
data class ExtendedColors(
    val cardSurface: Color,
    val cardBorder: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val info: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    val onHero: Color,
    /** Colors for categorical data (charts, pipeline stages). */
    val chartPalette: List<Color>,
) {
    val heroBrush: Brush
        get() = Brush.linearGradient(listOf(heroGradientStart, heroGradientEnd))
}

internal val LightExtendedColors = ExtendedColors(
    cardSurface = LightSurfaceContainerLowest,
    cardBorder = LightOutlineVariant,
    success = Green40,
    successContainer = Green90,
    warning = Amber40,
    warningContainer = Amber90,
    info = Sky40,
    heroGradientStart = Ink50,
    heroGradientEnd = Violet50,
    onHero = Color.White,
    chartPalette = listOf(LightOutline, Ink50, Sky40, Amber40, Green40, Coral40),
)

internal val DarkExtendedColors = ExtendedColors(
    cardSurface = DarkSurfaceContainerLow,
    cardBorder = DarkOutlineVariant,
    success = Green80,
    successContainer = Green20,
    warning = Amber80,
    warningContainer = Amber30,
    info = Sky80,
    heroGradientStart = Ink40,
    heroGradientEnd = Violet30,
    onHero = Color.White,
    chartPalette = listOf(DarkOutline, Ink80, Sky80, Amber80, Green80, Coral80),
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }
