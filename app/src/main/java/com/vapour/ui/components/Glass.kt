package com.vapour.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.vapour.data.AnimePalette
import com.vapour.data.LocalAnimePalette
import com.vapour.theme.BorderBright
import com.vapour.theme.BorderDim
import com.vapour.theme.CardShape
import com.vapour.theme.GlassBottom
import com.vapour.theme.GlassTop
import com.vapour.theme.TileFill
import com.vapour.theme.TileShape

/**
 * Vapour glass: a tinted ambient + spot shadow, a vertical frost, the anime
 * wash at 10%, and a lit gradient rim. Light comes from the top-left.
 */
fun Modifier.glass(p: AnimePalette, shape: Shape = CardShape): Modifier {
    val targetShape = shape
    return this
        .graphicsLayer {
            this.shape = targetShape
            shadowElevation = 20.dp.toPx()
            ambientShadowColor = p.glow
            spotShadowColor = p.glow
        }
        .clip(targetShape)
        .background(Brush.verticalGradient(listOf(GlassTop, GlassBottom)))
        .background(p.wash.copy(alpha = 0.10f))
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(listOf(BorderBright, BorderDim)),
            shape = targetShape,
        )
}

/**
 * A 1dp, 14% white specular arc along the inner top edge. Clipped at both
 * horizontal ends so it dies into the corners instead of stopping hard.
 */
fun Modifier.innerTopHighlight(shape: Shape = CardShape): Modifier = drawWithCache {
    val stroke = 1.dp.toPx()
    val outline = shape.createOutline(
        size = Size(
            width = (size.width - stroke).coerceAtLeast(1f),
            height = (size.height - stroke).coerceAtLeast(1f),
        ),
        layoutDirection = layoutDirection,
        density = this,
    )
    val rim = Path().apply { addOutline(outline) }
    val brush = Brush.horizontalGradient(
        0f to Color.Transparent,
        0.07f to Color.White.copy(alpha = 0.14f),
        0.93f to Color.White.copy(alpha = 0.14f),
        1f to Color.Transparent,
    )

    onDrawWithContent {
        drawContent()
        clipRect(bottom = stroke * 1.6f) {
            translate(left = stroke / 2f, top = stroke / 2f) {
                drawPath(rim, brush, style = Stroke(width = stroke))
            }
        }
    }
}

/** The main glass card. 28dp radius, 20dp inner padding, no Material elevation. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = CardShape,
    palette: AnimePalette = LocalAnimePalette.current,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .glass(palette, shape)
            .innerTopHighlight(shape)
            .padding(contentPadding),
        content = content,
    )
}

/** Inner tile: TileFill, 20dp radius, 1dp 5% rim, deliberately no shadow. */
@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    shape: Shape = TileShape,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(shape)
            .background(TileFill)
            .border(1.dp, Color.White.copy(alpha = 0.05f), shape)
            .padding(contentPadding),
        content = content,
    )
}