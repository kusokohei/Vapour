package com.example.myapplication

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.myapplication.data.Anime
import com.example.myapplication.ui.theme.Shape2
import com.example.myapplication.ui.theme.Space
import java.util.Locale

/** Picks something from the current pool, never the same entry twice in a row. */
fun chooseRandom(pool: List<Anime>, avoid: Anime?): Anime? {
    if (pool.isEmpty()) return null
    val candidates = pool.filter { it.id != avoid?.id }
    return candidates.randomOrNull() ?: pool.first()
}

/** The cover-line under a title: "TV   -   2026   -   24 ep". */
fun animeSubtitle(anime: Anime): String {
    val parts = mutableListOf<String>()
    anime.format?.let { parts.add(formatLabel(it)) }
    anime.seasonYear?.let { parts.add(it.toString()) }
    anime.episodes?.let { parts.add(it.toString() + " ep") }
    if (parts.isEmpty()) return "Planned"
    return parts.joinToString("   -   ")
}

fun animeScore(score: Int): String = String.format(Locale.US, "%.1f", score / 10f)

/**
 * The shuffle sheet, shared by the feed and the library: one cover, its metadata,
 * and a choice between rolling again and opening the entry.
 */
@Composable
fun AnimePicker(
    anime: Anime,
    onShuffle: () -> Unit,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(enabled = true) { onDismiss() }

    val accent = remember(anime.coverColor) { parseCoverColor(anime.coverColor) }
    val density = LocalDensity.current.density

    // Flipping in makes the pick feel deliberate rather than random.
    val enter = remember { Animatable(0f) }
    LaunchedEffect(anime.id) {
        enter.animateTo(targetValue = 1f, animationSpec = tween(durationMillis = 280))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.74f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .padding(Space.xxl)
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = enter.value
                    scaleX = 0.9f + 0.1f * enter.value
                    scaleY = 0.9f + 0.1f * enter.value
                    rotationY = (1f - enter.value) * 22f
                    cameraDistance = 16f * density
                }
                .clip(Shape2.card)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            // The cover, blurred, is the sheet's own backdrop. This is the one
            // place in the app where blur has real content behind it to soften.
            AsyncImage(
                model = anime.coverImageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .blur(40.dp),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Space.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
            Text(
                text = "SHUFFLED",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(Space.md))

            AsyncImage(
                model = anime.coverImageUrl,
                contentDescription = anime.title,
                contentScale = ContentScale.Crop,
                placeholder = ColorPainter(accent),
                error = ColorPainter(accent),
                modifier = Modifier
                    .width(176.dp)
                    .aspectRatio(2f / 3f)
                    .clip(Shape2.poster)
                    .background(accent),
            )

            Spacer(Modifier.height(Space.lg))

            Text(
                text = anime.title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(Space.xs))

            Text(
                text = animeSubtitle(anime),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            anime.averageScore?.let { score ->
                Spacer(Modifier.height(Space.sm))
                Text(
                    text = animeScore(score) + " average",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(Modifier.height(Space.xl))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.sm),
            ) {
                PickerAction(
                    label = "Again",
                    filled = false,
                    onClick = onShuffle,
                    modifier = Modifier.weight(1f),
                )
                PickerAction(
                    label = "Open",
                    filled = true,
                    onClick = onOpen,
                    modifier = Modifier.weight(1f),
                )
            }
            }
        }
    }
}

@Composable
private fun PickerAction(
    label: String,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(Shape2.pill)
            .background(
                if (filled) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
            )
            .clickable(onClick = onClick)
            .padding(vertical = Space.md),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (filled) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}