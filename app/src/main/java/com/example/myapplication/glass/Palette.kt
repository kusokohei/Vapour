package com.example.myapplication.glass

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The four colours one anime is allowed to contribute to the interface.
 * Text never takes these values; only fills, rings, glows and indicators do.
 */
data class AnimePalette(
    val accent: Color,
    val glow: Color,
    val wash: Color,
    val seed: Color,
) {
    companion object {
        /** What a page shows before extraction finishes. */
        val Neutral = AnimePalette(
            accent = Ink.Accent,
            glow = Ink.Accent.copy(alpha = 0.22f),
            wash = Ink.BgTop,
            seed = Ink.Accent,
        )
    }
}

/**
 * Derives a palette from a poster and caches it by anime id. Extraction is capped
 * at a 192px source and clamped in HSL, so a washed-out poster still yields a
 * readable accent and a vivid one never turns neon.
 */
object PaletteExtractor {

    private val cache = LruCache<String, AnimePalette>(96)

    /** Synchronous read for the first frame; null means "not extracted yet". */
    fun cached(id: String): AnimePalette? = cache.get(id)

    /**
     * Returns a palette for this anime, extracting it once. Never throws: an offline
     * or broken poster falls back to a hue derived from the id, which is still unique.
     */
    suspend fun of(context: Context, id: String, url: String?): AnimePalette {
        cache.get(id)?.let { return it }

        val extracted = url?.let { link ->
            runCatching { extract(context, link) }.getOrNull()
        }

        val palette = extracted ?: fallback(id)
        cache.put(id, palette)
        return palette
    }

    private suspend fun extract(context: Context, url: String): AnimePalette? {
        val request = ImageRequest.Builder(context)
            .data(url)
            .allowHardware(false)
            .size(192)
            .build()

        val drawable = context.imageLoader.execute(request).drawable ?: return null
        val bitmap: Bitmap = drawable.toBitmap()

        val palette = withContext(Dispatchers.Default) {
            Palette.from(bitmap)
                .maximumColorCount(16)
                .resizeBitmapSize(128)
                .generate()
        }

        val swatch = palette.lightVibrantSwatch
            ?: palette.vibrantSwatch
            ?: palette.mutedSwatch
            ?: palette.lightMutedSwatch
            ?: palette.dominantSwatch

        val raw = swatch?.rgb ?: palette.getDominantColor(AndroidColor.WHITE)
        val seed = Color(raw)

        return AnimePalette(
            accent = seed.clampAccent(),
            glow = seed.clampAccent().copy(alpha = 0.22f),
            wash = seed.toWash(),
            seed = seed,
        )
    }

    /** Same family every time, distinct hue every time. */
    private fun fallback(id: String): AnimePalette {
        val hue = ((id.hashCode() and 0x7fffffff) % 360).toFloat()
        val seed = Color(ColorUtils.HSLToColor(floatArrayOf(hue, 0.55f, 0.70f)))
        val accent = seed.clampAccent()
        return AnimePalette(
            accent = accent,
            glow = accent.copy(alpha = 0.22f),
            wash = seed.toWash(),
            seed = seed,
        )
    }

    /** Saturation and lightness are clamped so every accent reads on a dark page. */
    private fun Color.clampAccent(): Color {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(toArgb(), hsl)
        hsl[1] = hsl[1].coerceIn(0.38f, 0.72f)
        hsl[2] = hsl[2].coerceIn(0.62f, 0.76f)
        return Color(ColorUtils.HSLToColor(hsl))
    }

    /** The background veil: dark, faintly hued, never a second accent. */
    private fun Color.toWash(): Color {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(toArgb(), hsl)
        hsl[1] = hsl[1].coerceIn(0.18f, 0.30f)
        hsl[2] = 0.10f
        return Color(ColorUtils.HSLToColor(hsl))
    }
}