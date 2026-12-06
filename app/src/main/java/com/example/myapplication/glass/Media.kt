package com.example.myapplication.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/** The banner at the top of a detail page, with a floating back button. */
@Composable
fun HeroHeader(
    imageUrl: String?,
    height: Dp = 320.dp,
    onBack: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth().height(height)) {
        AsyncImage(
            model = imageUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            placeholder = ColorPainter(Ink.BgTop),
            error = ColorPainter(Ink.BgTop),
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.5f to Ink.BgBottom.copy(alpha = 0.55f),
                        0.82f to Ink.BgBottom.copy(alpha = 0.95f),
                        1f to Ink.BgBottom,
                    ),
                ),
        )

        if (onBack != null) {
            Box(
                modifier = Modifier
                    .padding(
                        start = Gap.screen,
                        top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + Gap.screen,
                    )
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .clickable(onClick = onBack)
                    .width(40.dp)
                    .height(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.width(16.dp).height(16.dp)) {
                    val path = Path()
                    path.moveTo(size.width * 0.66f, 0f)
                    path.lineTo(size.width * 0.30f, size.height / 2f)
                    path.lineTo(size.width * 0.66f, size.height)
                    drawPath(
                        path = path,
                        color = Ink.TextPrimary,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = androidx.compose.ui.graphics.StrokeJoin.Round,
                        ),
                    )
                }
            }
        }

        Box(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth()) {
            content()
        }
    }
}

/** A shelf cover: poster, optional score badge, title underneath. */
@Composable
fun PosterCard(
    title: String,
    imageUrl: String?,
    score: String?,
    width: Dp? = 124.dp,
    onClick: () -> Unit = {},
) {
    // A null width means "fill the grid cell I was given".
    val sizing = if (width == null) Modifier.fillMaxWidth() else Modifier.width(width)

    Column(
        modifier = sizing.clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(ImageShape)
                .background(Ink.TileFill)
                .border(1.dp, Ink.GlassBorder, ImageShape),
        ) {
            AsyncImage(
                model = imageUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                placeholder = ColorPainter(Ink.TileFill),
                error = ColorPainter(Ink.TileFill),
                modifier = Modifier.fillMaxSize(),
            )

            if (score != null) {
                Text(
                    text = score,
                    style = Type.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = Ink.TextPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = title,
            style = Type.caption,
            color = Ink.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The featured cover at the top of Home. */
@Composable
fun TopPickCard(
    overline: String,
    title: String,
    meta: String,
    score: String?,
    imageUrl: String?,
    onClick: () -> Unit = {},
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .clip(CardShape)
            .background(Ink.TileFill)
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            placeholder = ColorPainter(Ink.BgTop),
            error = ColorPainter(Ink.BgTop),
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.6f to Color.Black.copy(alpha = 0.20f),
                        1f to Color.Black.copy(alpha = 0.70f),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(Gap.card),
        ) {
            Text(overline.uppercase(), style = Type.overline, color = Ink.Warm)
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                style = Type.sectionTitle.copy(fontSize = 22.sp),
                color = Ink.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(meta, style = Type.meta, color = Ink.TextSecondary)
        }

        if (score != null) {
            Text(
                text = score,
                style = Type.caption.copy(fontWeight = FontWeight.SemiBold),
                color = Ink.TextPrimary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(Gap.card)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}