package com.example.myapplication.glass

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Shader
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import kotlin.math.max
import kotlin.random.Random

private const val GRAIN_SIZE = 96

/**
 * The page behind every screen: gradient, a glow in the anime hue, a second glow in
 * its accent, a wash veil, a vignette, and a faint tiled grain. All four palette
 * colours crossfade over 600ms, so moving between anime feels like a change of light.
 */
@Composable
fun AppBackdrop(palette: AnimePalette, content: @Composable BoxScope.() -> Unit) {
    val accent by animateColorAsState(
        targetValue = palette.accent,
        animationSpec = tween(Motion.palette, easing = FastOutSlowInEasing),
        label = "accent",
    )
    val glow by animateColorAsState(
        targetValue = palette.glow,
        animationSpec = tween(Motion.palette, easing = FastOutSlowInEasing),
        label = "glow",
    )
    val wash by animateColorAsState(
        targetValue = palette.wash,
        animationSpec = tween(Motion.palette, easing = FastOutSlowInEasing),
        label = "wash",
    )

    // The grain is generated once per process-wide composition and never redrawn.
    val grain = remember { GrainBitmap }
    val grainPaint = remember(grain) {
        Paint().apply {
            shader = BitmapShader(grain, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
            alpha = 0.03f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Ink.BgTop, Ink.BgBottom))),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Light from the top-left, in the anime hue.
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(glow.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset.Zero,
                    radius = 1200f,
                ),
            )
            // A second, weaker bloom from the bottom-right in the accent.
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(size.width, size.height),
                    radius = 900f,
                ),
            )
            // The wash veil keeps every anime in one visual family.
            drawRect(wash.copy(alpha = 0.55f))
            // Vignette: the corners never read as flat colour.
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f)),
                    center = center,
                    radius = max(size.width, size.height) * 0.75f,
                ),
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawIntoCanvas { canvas ->
                canvas.drawRect(Rect(Offset.Zero, size), grainPaint)
            }
        }

        content()
    }
}

/** Built once for the life of the process, never per frame and never per screen. */
private val GrainBitmap: Bitmap by lazy { grainBitmap() }

/** 96x96 of deterministic noise, tiled by the shader at 3% alpha. */
private fun grainBitmap(): Bitmap {
    val pixels = IntArray(GRAIN_SIZE * GRAIN_SIZE)
    val random = Random(0)
    for (i in pixels.indices) {
        val v = random.nextInt(256)
        pixels[i] = android.graphics.Color.argb(10, v, v, v)
    }
    return Bitmap.createBitmap(pixels, GRAIN_SIZE, GRAIN_SIZE, Bitmap.Config.ARGB_8888)
}