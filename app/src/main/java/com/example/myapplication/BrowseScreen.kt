package com.example.myapplication

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.myapplication.data.Anime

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
    // Only genres that actually appear in the list, so we never show an empty chip.
    val genres = remember(all) { all.flatMap { it.genres }.distinct().sorted() }
    val visible = remember(all, query, sortBy, genre) { filterAndSort(all, query, sortBy, genre) }

    Column(modifier = modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text("Search titles") },
            singleLine = true,
        )

        // Sort: the selected option is filled, the others are outlined.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SortBy.entries.forEach { option ->
                if (option == sortBy) {
                    Button(onClick = { onSortChange(option) }) {
                        Text(option.label)
                    }
                } else {
                    OutlinedButton(onClick = { onSortChange(option) }) {
                        Text(option.label)
                    }
                }
            }
        }

        // Genre chips scroll sideways so they stay on one line.
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = genre == null,
                    onClick = { onGenreChange(null) },
                    label = { Text("All") },
                )
            }
            items(count = genres.size) { index ->
                val name = genres[index]
                FilterChip(
                    selected = genre == name,
                    // Tapping the selected chip again clears the filter.
                    onClick = { onGenreChange(if (genre == name) null else name) },
                    label = { Text(name) },
                )
            }
        }

        if (visible.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No matches",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            PosterGrid(
                anime = visible,
                onAnimeClick = onAnimeClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Applies search, genre and sort in memory. Nothing here touches the network. */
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

    // -1 pushes anime with no score or year to the bottom of the list.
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

/** The poster wall: as many columns as fit, each poster at a 2:3 ratio. */
@Composable
private fun PosterGrid(
    anime: List<Anime>,
    onAnimeClick: (Anime) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        // Adaptive means wider screens get more columns automatically.
        columns = GridCells.Adaptive(minSize = 110.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
    // AniList gives us a hex colour per cover; fill the poster with it while loading.
    val placeholderColor = remember(anime.coverColor) { parseCoverColor(anime.coverColor) }

    // Press feedback: the poster shrinks slightly while held down.
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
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
        AsyncImage(
            model = anime.coverImageUrl,
            contentDescription = anime.title,
            contentScale = ContentScale.Crop,
            placeholder = ColorPainter(placeholderColor),
            error = ColorPainter(placeholderColor),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .background(placeholderColor),
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = anime.title,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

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