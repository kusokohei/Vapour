package com.example.myapplication.ui.theme

import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb

/**
 * The Material 3 roles for a single anime, generated from its cover colour.
 *
 * Compose only exposes wallpaper-based dynamic colour (API 31+), so the tonal map is
 * built here by hand in HSL: the hue always comes from the cover, saturation is crushed
 * for surfaces so they stay near-black, and lightness is clamped so text is still legible.
 */
data class EntryPalette(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    /** A very faint version of the primary, used for the wash behind the page. */
    val wash: Color,
)

object EntryPalettes {

    /** Grey or near-black covers have no usable hue, so they borrow the brand amber. */
    private val Fallback = Color(0xFFFFB86B)

    private const val MIN_SATURATION = 0.15f

    fun of(seed: Color): EntryPalette {
        val usable = if (hslOf(seed)[1] < MIN_SATURATION) Fallback else seed
        val hsl = hslOf(usable)
        val hue = hsl[0]
        val saturation = hsl[1]
        val lightness = hsl[2]

        // Keep the hue, but pull the primary into a band that reads on a black page.
        val primarySaturation = saturation.coerceIn(0.55f, 0.85f)
        val primaryLightness = lightness.coerceIn(0.62f, 0.80f)
        val primary = colorOf(hue, primarySaturation, primaryLightness)

        // Surfaces keep only a hint of the hue; enough to feel tinted, not enough to glow.
        val surfaceSaturation = saturation.coerceAtMost(0.35f)

        return EntryPalette(
            primary = primary,
            onPrimary = if (primary.luminance() > 0.45f) Color(0xFF15121A) else Color.White,
            primaryContainer = colorOf(hue, primarySaturation * 0.65f, 0.28f),
            onPrimaryContainer = colorOf(hue, primarySaturation * 0.35f, 0.92f),
            secondary = colorOf(hue + 30f, primarySaturation * 0.55f, 0.72f),
            surface = colorOf(hue, surfaceSaturation * 0.35f, 0.075f),
            onSurface = Color(0xFFECECEF),
            surfaceVariant = colorOf(hue, surfaceSaturation * 0.45f, 0.125f),
            onSurfaceVariant = colorOf(hue, surfaceSaturation * 0.45f, 0.74f),
            outline = colorOf(hue, surfaceSaturation * 0.50f, 0.32f),
            wash = primary.copy(alpha = 0.12f),
        )
    }

    private fun hslOf(color: Color): FloatArray {
        val hsl = FloatArray(3)
        AndroidColor.colorToHSL(color.toArgb(), hsl)
        return hsl
    }

    private fun colorOf(hue: Float, saturation: Float, lightness: Float): Color {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val l = lightness.coerceIn(0f, 1f)
        return Color(AndroidColor.HSLToColor(floatArrayOf(h, s, l)))
    }
}