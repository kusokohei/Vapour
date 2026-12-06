package com.vapour.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import com.vapour.data.AnimePalette
import com.vapour.data.LocalAnimePalette
import com.vapour.theme.BgBottom
import com.vapour.theme.BgTop
import kotlin.random.Random

/**
 * The single root backdrop used by every screen: base gradient, two palette
 * glows, a wash veil, an edge vignette and static film grain. All palette
 * layers crossfade in 600ms, and the animated palette is published to children.
 */
@Composable
fun AppBackdrop(
    palette: AnimePalette,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val accent by animateColorAsState(
        targetValue = palette.accent,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "palette-accent",
    )
    val glow by animateColorAsState(
        targetValue = palette.glow,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "palette-glow",
    )
    val wash by animateColorAsState(
        targetValue = palette.wash,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "palette-wash",
    )
    val seed by animateColorAsState(
        targetValue = palette.seed,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "palette-seed",
    )

    val animated = remember(accent, glow, wash, seed) {
        AnimePalette(accent = accent, glow = glow, wash = wash, seed = seed)
    }
    val grain = remember { grainBitmap() }
    val grainBrush = remember(grain) {
        ShaderBrush(ImageShader(grain, TileMode.Repeated, TileMode.Repeated))
    }

    CompositionLocalProvider(LocalAnimePalette provides animated) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .drawWithCache {
                    val base = Brush.verticalGradient(listOf(BgTop, BgBottom))
                    val topGlow = Brush.radialGradient(
                        colors = listOf(animated.glow, animated.glow.copy(alpha = 0f)),
                        center = Offset.Zero,
                        radius = 1200f,
                    )
                    val bottomGlow = Brush.radialGradient(
                        colors = listOf(
                            animated.accent.copy(alpha = 0.10f),
                            animated.accent.copy(alpha = 0f),
                        ),
                        center = Offset(size.width, size.height),
                        radius = 900f,
                    )
                    val vignette = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.58f to Color.Transparent,
                            1f to Color(0xFF05080F).copy(alpha = 0.35f),
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = maxOf(size.width, size.height) * 0.70f,
                    )

                    onDrawWithContent {
                        drawRect(brush = base)
                        drawRect(brush = topGlow)
                        drawRect(brush = bottomGlow)
                        drawRect(color = animated.wash.copy(alpha = 0.55f))
                        drawRect(brush = vignette)
                        drawRect(brush = grainBrush, alpha = 0.03f)
                        drawContent()
                    }
                },
            content = content,
        )
    }
}

/** Generated once with a fixed seed; never per frame. */
private fun grainBitmap(): ImageBitmap {
    val side = 96
    val random = Random(0)
    val pixels = IntArray(side * side)
    for (i in pixels.indices) {
        val v = random.nextInt(256)
        pixels[i] = android.graphics.Color.argb(10, v, v, v)
    }
    return Bitmap.createBitmap(pixels, side, side, Bitmap.Config.ARGB_8888).asImageBitmap()
}