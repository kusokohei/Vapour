package com.example.myapplication.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.myapplication.data.Anime
import kotlin.random.Random
import java.util.Locale

/** Pull one title out of the list, never the one currently on screen. */
fun chooseRandom(pool: List<Anime>, avoid: Anime?): Anime? {
    if (pool.isEmpty()) return null
    val candidates = if (pool.size > 1 && avoid != null) pool.filter { it.id != avoid.id } else pool
    return candidates[Random.nextInt(candidates.size)]
}

/** The sheet that lands after Shuffle: blurred cover, title, two actions. */
@Composable
fun ShuffleSheet(
    anime: Anime,
    onAgain: () -> Unit,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    val settle = remember { Animatable(0f) }
    LaunchedEffect(anime.id) {
        settle.snapTo(0f)
        settle.animateTo(1f, tween(durationMillis = 280))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .padding(Gap.screen)
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = settle.value
                    scaleX = 0.94f + 0.06f * settle.value
                    scaleY = 0.94f + 0.06f * settle.value
                }
                .clip(CardShape)
                .border(1.dp, Ink.GlassBorder, CardShape)
                .background(Ink.BgTop.copy(alpha = 0.92f))
                .clickable(enabled = false, onClick = {}),
        ) {
            // The cover, blurred and dimmed, becomes the sheet background.
            AsyncImage(
                model = anime.bannerImage ?: anime.coverImageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                placeholder = ColorPainter(Ink.BgBottom),
                error = ColorPainter(Ink.BgBottom),
                modifier = Modifier
                    .matchParentSize()
                    .blur(40.dp)
                    .graphicsLayer { alpha = 0.35f },
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Ink.BgBottom.copy(alpha = 0.55f)),
            )

            Column(
                modifier = Modifier.padding(Gap.card),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("SHUFFLED", style = Type.overline, color = Ink.Warm)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(96.dp)
                            .height(136.dp)
                            .clip(ImageShape)
                            .border(1.dp, Ink.GlassBorder, ImageShape),
                    ) {
                        AsyncImage(
                            model = anime.coverImageUrl,
                            contentDescription = anime.title,
                            contentScale = ContentScale.Crop,
                            placeholder = ColorPainter(Ink.TileFill),
                            error = ColorPainter(Ink.TileFill),
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(
                            text = anime.title,
                            style = Type.value,
                            color = Ink.TextPrimary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(subtitleOf(anime), style = Type.caption, color = Ink.TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = anime.averageScore?.let {
                                String.format(Locale.US, "%.1f", it / 10f) + " average"
                            } ?: "Unscored",
                            style = Type.caption,
                            color = Ink.TextMuted,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(Ink.ChipFill)
                            .clickable(onClick = onAgain),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Again",
                            style = Type.chip.copy(fontWeight = FontWeight.SemiBold),
                            color = Ink.TextPrimary,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(Ink.Warm)
                            .clickable(onClick = onOpen),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Open",
                            style = Type.chip.copy(fontWeight = FontWeight.SemiBold),
                            color = Ink.OnWarm,
                        )
                    }
                }
            }
        }
    }
}

private fun subtitleOf(anime: Anime): String {
    val parts = mutableListOf<String>()
    anime.format?.let { parts.add(if (it == "TV") "TV" else it.lowercase()) }
    anime.seasonYear?.let { parts.add(it.toString()) }
    anime.episodes?.let { parts.add(it.toString() + " ep") }
    return if (parts.isEmpty()) "Planned" else parts.joinToString("  \u00B7  ")
}