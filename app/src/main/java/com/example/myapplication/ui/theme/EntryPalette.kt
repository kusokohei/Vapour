package com.example.myapplication.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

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
        val seedHsl = toHsl(seed)
        val usable = if (seedHsl.s < MIN_SATURATION) Fallback else seed
        val hsl = toHsl(usable)
        val hue = hsl.h
        val saturation = hsl.s
        val lightness = hsl.l

        // Keep the hue, but pull the primary into a band that reads on a black page.
        val primarySaturation = saturation.coerceIn(0.55f, 0.85f)
        val primaryLightness = lightness.coerceIn(0.62f, 0.80f)
        val primary = fromHsl(hue, primarySaturation, primaryLightness)

        // Surfaces keep only a hint of the hue; enough to feel tinted, not enough to glow.
        val surfaceSaturation = saturation.coerceAtMost(0.35f)

        return EntryPalette(
            primary = primary,
            onPrimary = if (primary.luminance() > 0.45f) Color(0xFF15121A) else Color.White,
            primaryContainer = fromHsl(hue, primarySaturation * 0.65f, 0.28f),
            onPrimaryContainer = fromHsl(hue, primarySaturation * 0.35f, 0.92f),
            secondary = fromHsl(hue + 30f, primarySaturation * 0.55f, 0.72f),
            surface = fromHsl(hue, surfaceSaturation * 0.35f, 0.075f),
            onSurface = Color(0xFFECECEF),
            surfaceVariant = fromHsl(hue, surfaceSaturation * 0.45f, 0.125f),
            onSurfaceVariant = fromHsl(hue, surfaceSaturation * 0.45f, 0.74f),
            outline = fromHsl(hue, surfaceSaturation * 0.50f, 0.32f),
            wash = primary.copy(alpha = 0.12f),
        )
    }

    private data class Hsl(val h: Float, val s: Float, val l: Float)

    /** Standard HSL conversion on 0..1 channels, matching ColorUtils.colorToHSL. */
    private fun toHsl(color: Color): Hsl {
        val r = color.red
        val g = color.green
        val b = color.blue

        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val lightness = (max + min) / 2f

        if (max == min) return Hsl(0f, 0f, lightness)

        val delta = max - min
        val saturation = if (lightness > 0.5f) delta / (2f - max - min) else delta / (max + min)

        val rawHue = when (max) {
            r -> (g - b) / delta + if (g < b) 6f else 0f
            g -> (b - r) / delta + 2f
            else -> (r - g) / delta + 4f
        }

        return Hsl(rawHue * 60f, saturation, lightness)
    }

    /** Standard HSL conversion back to an opaque colour. Hue is in degrees. */
    private fun fromHsl(hue: Float, saturation: Float, lightness: Float): Color {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val l = lightness.coerceIn(0f, 1f)

        if (s == 0f) return Color(l, l, l)

        val q = if (l < 0.5f) l * (1f + s) else l + s - l * s
        val p = 2f * l - q
        val hk = h / 360f

        fun channel(t: Float): Float {
            val v = when {
                t < 0f -> t + 1f
                t > 1f -> t - 1f
                else -> t
            }
            return when {
                v < 1f / 6f -> p + (q - p) * 6f * v
                v < 1f / 2f -> q
                v < 2f / 3f -> p + (q - p) * (2f / 3f - v) * 6f
                else -> p
            }
        }

        return Color(channel(hk + 1f / 3f), channel(hk), channel(hk - 1f / 3f))
    }
}