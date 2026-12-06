package com.example.myapplication.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import kotlinx.coroutines.delay

/** The page behind everything: navy gradient with a blue glow in the top-left. */
@Composable
fun Backdrop(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Ink.BgTop, Ink.BgBottom))),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Ink.Glow.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(0f, 0f),
                        radius = 1100f,
                    ),
                ),
        )
        content()
    }
}

/** Translucent veil + hairline border. No elevation, ever. */
fun Modifier.glass(
    shape: Shape = CardShape,
    fill: Color = Ink.GlassFill,
    border: Color = Ink.GlassBorder,
): Modifier = this
    .clip(shape)
    .background(fill)
    .border(1.dp, border, shape)

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    palette: AnimePalette? = null,
    contentPadding: Dp = Gap.card,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (palette != null) Modifier.glass(palette) else Modifier.glass())
            .innerTopHighlight()
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun SectionCard(
    title: String?,
    modifier: Modifier = Modifier,
    palette: AnimePalette? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassCard(modifier = modifier, palette = palette) {
        if (title != null) {
            // Card titles are always the quiet uppercase label, never a heading.
            Text(title.uppercase(), style = Type.overline, color = Ink.TextMuted)
            Spacer(Modifier.height(16.dp))
        }
        content()
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(label, style = Type.body, color = Ink.TextSecondary)
        Text(
            text = value,
            style = Type.body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
            color = Ink.TextPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.padding(start = 16.dp),
        )
    }
}

/** A nested tile: one step lighter than the card it sits in. */
@Composable
fun InfoTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(TileShape)
            .background(Ink.TileFill)
            .padding(horizontal = Gap.tileH, vertical = Gap.tileV),
    ) {
        Text(label.uppercase(), style = Type.overline, color = Ink.TextMuted)
        Spacer(Modifier.height(6.dp))
        Text(value, style = Type.value, color = Ink.TextPrimary)
    }
}

/** Fade and lift a card into place, staggered by its position in the page. */
/**
 * The lit card treatment: a tinted ambient shadow, a vertical white veil, the
 * anime wash, and a border that is brighter at the top-left than the bottom-right.
 * The shadow is drawn by the graphics layer and is silently skipped below API 28.
 */
fun Modifier.glass(palette: AnimePalette, shape: Shape = CardShape): Modifier = this
    .graphicsLayer {
        this.shape = shape
        shadowElevation = 20.dp.toPx()
        ambientShadowColor = palette.glow
        spotShadowColor = palette.glow
    }
    .clip(shape)
    .background(Brush.verticalGradient(listOf(Ink.GlassTop, Ink.GlassBottom)))
    .background(palette.wash.copy(alpha = 0.10f))
    .border(
        width = 1.dp,
        brush = Brush.linearGradient(listOf(Ink.BorderBright, Ink.BorderDim)),
        shape = shape,
    )

/** A 1dp specular rim along the top inner edge, brighter in the middle. */
fun Modifier.innerTopHighlight(): Modifier = this.drawWithContent {
    drawContent()
    val inset = 18.dp.toPx()
    drawLine(
        brush = Brush.horizontalGradient(
            0f to Color.Transparent,
            0.5f to Color.White.copy(alpha = 0.14f),
            1f to Color.Transparent,
        ),
        start = Offset(inset, 1.dp.toPx()),
        end = Offset(size.width - inset, 1.dp.toPx()),
        strokeWidth = 1.dp.toPx(),
    )
}
@Composable
fun Reveal(index: Int, content: @Composable () -> Unit) {
    val progress = remember { Animatable(0f) }
    val density = LocalDensity.current.density
    LaunchedEffect(Unit) {
        delay(60L * index)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 320))
    }
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 12f * density
        },
    ) {
        content()
    }
}