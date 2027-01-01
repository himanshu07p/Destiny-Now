package com.destiny.now.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import com.destiny.now.data.prefs.AccentPalette

data class AccentSwatch(
    val palette: AccentPalette,
    val previewColor: Color
)

// Official Material 3 showcase seed colors
val AccentSwatches: List<AccentSwatch> = listOf(
    AccentSwatch(AccentPalette.LAVENDER, Color(0xFF6750A4)), // M3 Baseline
    AccentSwatch(AccentPalette.INDIGO, Color(0xFF3E5AA9)),   // M3 Indigo
    AccentSwatch(AccentPalette.OCEAN, Color(0xFF006A6A)),    // M3 Teal
    AccentSwatch(AccentPalette.SAGE, Color(0xFF386A20)),     // M3 Forest Green
    AccentSwatch(AccentPalette.AMBER, Color(0xFF825500))     // M3 Warm Gold
)

val CuratedSeedColors: List<Color> = listOf(
    Color(0xFF6750A4), // M3 Baseline Purple
    Color(0xFF3E5AA9), // M3 Indigo
    Color(0xFF0061A4), // M3 Blue
    Color(0xFF006A6A), // M3 Teal
    Color(0xFF006D3B), // M3 Emerald
    Color(0xFF386A20), // M3 Green
    Color(0xFF606200), // M3 Olive
    Color(0xFF825500), // M3 Gold
    Color(0xFF9A4522), // M3 Terracotta
    Color(0xFF9C4146), // M3 Rose
    Color(0xFF8E4585), // M3 Plum
    Color(0xFF535F70)  // M3 Neutral Slate
)

fun schemeFor(palette: AccentPalette, darkTheme: Boolean): ColorScheme {
    val swatch = AccentSwatches.firstOrNull { it.palette == palette } ?: AccentSwatches.first()
    return schemeFromSeed(swatch.previewColor, darkTheme)
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFF6750A4)): Color {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6) return fallback
    return runCatching {
        Color((0xFF000000L or clean.toLong(16)).toInt())
    }.getOrDefault(fallback)
}

fun colorToHex(color: Color): String {
    val r = (color.red * 255f).toInt().coerceIn(0, 255)
    val g = (color.green * 255f).toInt().coerceIn(0, 255)
    val b = (color.blue * 255f).toInt().coerceIn(0, 255)
    return "#%02X%02X%02X".format(r, g, b)
}

/**
 * Material 3 Tonal-Spot-aligned ColorScheme generator:
 * crisp primary (L=40/80), calm balanced containers (L=90/30), low-chroma neutral surfaces.
 */
fun schemeFromSeed(seed: Color, darkTheme: Boolean): ColorScheme {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(
        android.graphics.Color.rgb(
            (seed.red * 255f).toInt(),
            (seed.green * 255f).toInt(),
            (seed.blue * 255f).toInt()
        ),
        hsl
    )
    val h = hsl[0]
    val pSat = hsl[1].coerceIn(0.32f, 0.62f)
    val sSat = (pSat * 0.34f).coerceIn(0.12f, 0.24f)
    val tHue = (h + 52f) % 360f
    val tSat = (pSat * 0.48f).coerceIn(0.18f, 0.38f)
    val nSat = (pSat * 0.08f).coerceIn(0.03f, 0.07f)

    fun tone(hue: Float, sat: Float, light: Float): Color =
        Color(ColorUtils.HSLToColor(floatArrayOf(hue, sat, light.coerceIn(0f, 1f))))

    return if (darkTheme) {
        darkColorScheme(
            primary = tone(h, pSat, 0.80f),
            onPrimary = tone(h, pSat, 0.20f),
            primaryContainer = tone(h, pSat * 0.82f, 0.30f),
            onPrimaryContainer = tone(h, pSat, 0.91f),
            secondary = tone(h, sSat, 0.80f),
            onSecondary = tone(h, sSat, 0.20f),
            secondaryContainer = tone(h, sSat, 0.29f),
            onSecondaryContainer = tone(h, sSat, 0.91f),
            tertiary = tone(tHue, tSat, 0.80f),
            onTertiary = tone(tHue, tSat, 0.20f),
            tertiaryContainer = tone(tHue, tSat * 0.82f, 0.30f),
            onTertiaryContainer = tone(tHue, tSat, 0.91f),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6),
            background = tone(h, nSat, 0.075f),
            onBackground = tone(h, nSat, 0.90f),
            surface = tone(h, nSat, 0.075f),
            onSurface = tone(h, nSat, 0.90f),
            surfaceVariant = tone(h, nSat * 1.6f, 0.26f),
            onSurfaceVariant = tone(h, nSat * 1.2f, 0.77f),
            surfaceContainerLowest = tone(h, nSat, 0.05f),
            surfaceContainerLow = tone(h, nSat, 0.105f),
            surfaceContainer = tone(h, nSat, 0.13f),
            surfaceContainerHigh = tone(h, nSat, 0.17f),
            surfaceContainerHighest = tone(h, nSat, 0.215f),
            surfaceDim = tone(h, nSat, 0.055f),
            surfaceBright = tone(h, nSat, 0.24f),
            inverseSurface = tone(h, nSat, 0.90f),
            inverseOnSurface = tone(h, nSat, 0.14f),
            inversePrimary = tone(h, pSat, 0.40f),
            surfaceTint = tone(h, pSat, 0.80f),
            outline = tone(h, nSat * 1.3f, 0.55f),
            outlineVariant = tone(h, nSat * 1.3f, 0.28f)
        )
    } else {
        lightColorScheme(
            primary = tone(h, pSat, 0.40f),
            onPrimary = Color.White,
            primaryContainer = tone(h, pSat * 0.80f, 0.91f),
            onPrimaryContainer = tone(h, pSat, 0.14f),
            secondary = tone(h, sSat, 0.40f),
            onSecondary = Color.White,
            secondaryContainer = tone(h, sSat, 0.91f),
            onSecondaryContainer = tone(h, sSat, 0.15f),
            tertiary = tone(tHue, tSat, 0.40f),
            onTertiary = Color.White,
            tertiaryContainer = tone(tHue, tSat * 0.80f, 0.91f),
            onTertiaryContainer = tone(tHue, tSat, 0.15f),
            error = Color(0xFFBA1A1A),
            onError = Color.White,
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002),
            background = tone(h, nSat, 0.985f),
            onBackground = tone(h, nSat, 0.11f),
            surface = tone(h, nSat, 0.985f),
            onSurface = tone(h, nSat, 0.11f),
            surfaceVariant = tone(h, nSat * 1.6f, 0.90f),
            onSurfaceVariant = tone(h, nSat * 1.2f, 0.30f),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = tone(h, nSat, 0.96f),
            surfaceContainer = tone(h, nSat, 0.94f),
            surfaceContainerHigh = tone(h, nSat, 0.915f),
            surfaceContainerHighest = tone(h, nSat, 0.89f),
            surfaceDim = tone(h, nSat, 0.86f),
            surfaceBright = tone(h, nSat, 0.985f),
            inverseSurface = tone(h, nSat, 0.18f),
            inverseOnSurface = tone(h, nSat, 0.94f),
            inversePrimary = tone(h, pSat, 0.80f),
            surfaceTint = tone(h, pSat, 0.40f),
            outline = tone(h, nSat * 1.3f, 0.47f),
            outlineVariant = tone(h, nSat * 1.3f, 0.78f)
        )
    }
}
