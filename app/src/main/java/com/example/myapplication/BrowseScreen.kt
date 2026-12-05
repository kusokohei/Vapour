package com.example.myapplication

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.myapplication.data.Anime
import com.example.myapplication.ui.theme.Shape2
import com.example.myapplication.ui.theme.Space
import com.example.myapplication.ui.theme.glowBrush
import java.util.Locale

/** How the grid is ordered. */
enum class SortBy(val label: String) {
    TITLE("Title"),
    SCORE("Score"),
    YEAR("Year"),
}

@Composable
fun BrowseScreen(
    all: List<Anime>,
    query: String,
    onQueryChange: (String) -> Unit,
    sortBy: SortBy,
    onSortChange: (SortBy) -> Unit,
    genre: String?,
    onGenreChange: (String?) -> Unit,
    onAnimeClick: (Anime) -> Unit,
    modifier: Modifier = Modifier,
) {
    val genres = remember(all) { all.flatMap { it.genres }.distinct().sorted() }
    val visible = remember(all, query, sortBy, genre) { filterAndSort(all, query, sortBy, genre) }

    // The picker owns its own state, so the grid stays a self-contained screen.
    var picked by remember { mutableStateOf<Anime?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Space.page, end = Space.page, top = Space.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Vapour",
                        style = MaterialTheme.typography.displaySmall,
                    )
                    Text(
                        text = visible.size.toString() + " of " + all.size + " planned",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                ShuffleButton(
                    enabled = visible.isNotEmpty(),
                    onClick = { picked = pickRandom(visible, null) },
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space.page, vertical = Space.md),
                placeholder = { Text("Search titles") },
                singleLine = true,
                shape = Shape2.pill,
            )

            // Sort is a quiet text row now; three filled buttons competed with the posters.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space.page),
                horizontalArrangement = Arrangement.spacedBy(Space.xs),
            ) {
                SortBy.entries.forEach { option ->
                    val selected = option == sortBy
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .clip(Shape2.pill)
                            .clickable { onSortChange(option) }
                            .padding(horizontal = Space.md, vertical = Space.sm),
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = Space.page, vertical = Space.sm),
                horizontalArrangement = Arrangement.spacedBy(Space.sm),
            ) {
                item {
                    GenreChip(
                        label = "All",
                        selected = genre == null,
                        onClick = { onGenreChange(null) },
                    )
                }
                items(count = genres.size) { index ->
                    val name = genres[index]
                    GenreChip(
                        label = name,
                        selected = genre == name,
                        onClick = { onGenreChange(if (genre == name) null else name) },
                    )
                }
            }

            if (visible.isEmpty()) {
                EmptyState(modifier = Modifier.weight(1f))
            } else {
                PosterGrid(
                    anime = visible,
                    onAnimeClick = onAnimeClick,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        picked?.let { choice ->
            RandomPicker(
                anime = choice,
                onShuffle = { picked = pickRandom(visible, choice) },
                onOpen = {
                    picked = null
                    onAnimeClick(choice)
                },
                onDismiss = { picked = null },
            )
        }
    }
}

/** Picks something from the current filter, never the same entry twice in a row. */
private fun pickRandom(pool: List<Anime>, avoid: Anime?): Anime? {
    if (pool.isEmpty()) return null
    val candidates = pool.filter { it.id != avoid?.id }
    return candidates.randomOrNull() ?: pool.first()
}

@Composable
private fun ShuffleButton(enabled: Boolean, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        label = "shuffleScale",
    )

    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.4f
            }
            .clip(Shape2.pill)
            .background(MaterialTheme.colorScheme.primary)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = Space.lg, vertical = Space.md),
    ) {
        Text(
            text = "Shuffle",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

@Composable
private fun GenreChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = Shape2.pill,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        ),
    )
}

private fun filterAndSort(
    all: List<Anime>,
    query: String,
    sortBy: SortBy,
    genre: String?,
): List<Anime> {
    val text = query.trim()
    val filtered = all.filter { anime ->
        (text.isEmpty() || anime.title.contains(text, ignoreCase = true)) &&
            (genre == null || anime.genres.contains(genre))
    }

    return when (sortBy) {
        SortBy.TITLE -> filtered.sortedBy { it.title.lowercase() }
        SortBy.SCORE -> filtered.sortedWith(
            compareByDescending<Anime> { it.averageScore ?: -1 }.thenBy { it.title.lowercase() }
        )
        SortBy.YEAR -> filtered.sortedWith(
            compareByDescending<Anime> { it.seasonYear ?: -1 }.thenBy { it.title.lowercase() }
        )
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(240.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Nothing here",
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(Space.xs))
            Text(
                text = "Try a different search or genre.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PosterGrid(
    anime: List<Anime>,
    onAnimeClick: (Anime) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        // Fixed at two: adaptive sizing picks three on most phones, which hides the art.
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Space.page,
            end = Space.page,
            top = Space.xs,
            bottom = Space.xxl,
        ),
        horizontalArrangement = Arrangement.spacedBy(Space.md),
        verticalArrangement = Arrangement.spacedBy(Space.lg),
    ) {
        items(anime) { item ->
            PosterCell(
                anime = item,
                onClick = { onAnimeClick(item) },
                // Fades and slides when search, filter or sort changes the list.
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun PosterCell(
    anime: Anime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val placeholderColor = remember(anime.coverColor) { parseCoverColor(anime.coverColor) }

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        label = "posterScale",
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            ),
    ) {
        Box {
            // A soft glow of the cover colour behind the art.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(glowBrush(placeholderColor)),
            )

            AsyncImage(
                model = anime.coverImageUrl,
                contentDescription = anime.title,
                contentScale = ContentScale.Crop,
                placeholder = ColorPainter(placeholderColor),
                error = ColorPainter(placeholderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .clip(Shape2.poster)
                    .background(placeholderColor),
            )

            // Score badge, bottom-left, on its own dark plate.
            anime.averageScore?.let { score ->
                Text(
                    text = scoreText(score),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(Space.sm)
                        .clip(Shape2.pill)
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = Space.sm, vertical = Space.xs),
                )
            }
        }

        Spacer(Modifier.height(Space.sm))

        Text(
            text = anime.title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Text(
            text = subtitleFor(anime),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The picker sheet: one show, big cover, open it or roll again. */
@Composable
private fun RandomPicker(
    anime: Anime,
    onShuffle: () -> Unit,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(enabled = true) { onDismiss() }

    val accent = remember(anime.coverColor) { parseCoverColor(anime.coverColor) }
    val density = LocalDensity.current.density

    // Flipping in, rather than appearing, makes the pick feel deliberate.
    val enter = remember { Animatable(0f) }
    LaunchedEffect(anime.id) {
        enter.animateTo(targetValue = 1f, animationSpec = tween(durationMillis = 260))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(Space.xxl)
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = enter.value
                    scaleX = 0.9f + 0.1f * enter.value
                    scaleY = 0.9f + 0.1f * enter.value
                    rotationY = (1f - enter.value) * 24f
                    cameraDistance = 16f * density
                }
                .clip(Shape2.card)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                // Taps inside the card must not fall through to the scrim.
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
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
                    .width(180.dp)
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
                text = subtitleFor(anime),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(Space.xl))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.sm),
            ) {
                PickerButton(
                    label = "Again",
                    filled = false,
                    onClick = onShuffle,
                    modifier = Modifier.weight(1f),
                )
                PickerButton(
                    label = "Open",
                    filled = true,
                    onClick = onOpen,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PickerButton(
    label: String,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(Shape2.pill)
            .background(
                if (filled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                },
            )
            .clickable(onClick = onClick)
            .padding(vertical = Space.md),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (filled) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

/** "TV   -   2026   -   24 ep", skipping whatever AniList left empty. */
private fun subtitleFor(anime: Anime): String {
    val parts = mutableListOf<String>()
    anime.format?.let { parts.add(formatLabel(it)) }
    anime.seasonYear?.let { parts.add(it.toString()) }
    anime.episodes?.let { parts.add(it.toString() + " ep") }
    if (parts.isEmpty()) return "Planned"
    return parts.joinToString("   -   ")
}

private fun scoreText(score: Int): String = String.format(Locale.US, "%.1f", score / 10f)

/** Turns "#e4a15d" into a Compose Color, with a grey fallback if it is missing. */
internal fun parseCoverColor(hex: String?): Color {
    val fallback = Color(0xFF2A2A2E)
    if (hex.isNullOrBlank()) return fallback
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (e: IllegalArgumentException) {
        fallback
    }
}