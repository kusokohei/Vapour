package com.example.myapplication.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A shimmering placeholder block used while real data loads. The highlight sweeps
 * left to right, which reads as "working" rather than "broken".
 */
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    height: Dp = 88.dp,
    corner: RoundedCornerShape = Shape2.card,
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerShift",
    )

    val base = Color(0xFF17171C)
    val highlight = Color(0xFF26262E)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(corner)
            .background(
                Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(x = 1000f * shift, y = 0f),
                    end = Offset(x = 1000f * shift + 600f, y = 200f),
                ),
            ),
    )
}

/**
 * A soft glow drawn behind a poster so covers feel lit by their own colour rather
 * than pasted onto a flat surface. Cheap: one radial gradient, no shadow pass.
 */
fun glowBrush(color: Color): Brush = Brush.radialGradient(
    colors = listOf(color.copy(alpha = 0.35f), Color.Transparent),
)