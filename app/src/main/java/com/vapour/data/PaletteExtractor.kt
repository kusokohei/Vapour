package com.vapour.data

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext

/**
 * Samples a poster at 192px, clamps the result into Vapour's contrast window,
 * and caches it by anime id. A failed or offline load still yields a distinct
 * deterministic palette, so a screen is never colourless.
 */
object PaletteExtractor {

    private val cache = LruCache<String, AnimePalette>(96)

    fun cached(id: String): AnimePalette? = cache.get(id)

    suspend fun of(context: Context, id: String, url: String?): AnimePalette {
        cache.get(id)?.let { return it }

        val extracted = if (url.isNullOrBlank()) {
            null
        } else {
            runCatching { extract(context, url) }.getOrNull()
        }

        val palette = extracted ?: fallback(id)
        cache.put(id, palette)
        return palette
    }

    /**
     * Warms the cache for the next pagination page. Four posters at a time;
     * cancellation propagates when the caller leaves the screen.
     */
    suspend fun prefetch(context: Context, entries: List<Pair<String, String?>>) {
        supervisorScope {
            entries.chunked(4).forEach { chunk ->
                chunk.map { (id, url) ->
                    async(Dispatchers.IO) {
                        if (cache.get(id) == null) of(context, id, url)
                    }
                }.awaitAll()
            }
        }
    }

    private suspend fun extract(context: Context, url: String): AnimePalette? {
        val request = ImageRequest.Builder(context)
            .data(url)
            .allowHardware(false)
            .size(192)
            .build()

        val bitmap: Bitmap = context.imageLoader.execute(request).drawable?.toBitmap() ?: return null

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
            ?: return null

        val seed = Color(swatch.rgb)
        val accent = seed.clampAccent()
        return AnimePalette(
            accent = accent,
            glow = accent.copy(alpha = 0.22f),
            wash = seed.toWash(),
            seed = seed,
        )
    }

    /** Same family every time, a different hue for every id. */
    fun fallback(id: String): AnimePalette {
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

    /** Never gray, never neon, always legible on the dark ground. */
    private fun Color.clampAccent(): Color {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(toArgb(), hsl)
        hsl[1] = hsl[1].coerceIn(0.38f, 0.72f)
        hsl[2] = hsl[2].coerceIn(0.62f, 0.76f)
        return Color(ColorUtils.HSLToColor(hsl))
    }

    private fun Color.toWash(): Color {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(toArgb(), hsl)
        hsl[1] = hsl[1].coerceIn(0.18f, 0.30f)
        hsl[2] = 0.10f
        return Color(ColorUtils.HSLToColor(hsl))
    }
}