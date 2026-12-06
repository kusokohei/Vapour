package com.example.myapplication.glass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.Anime

private enum class SortKey(val label: String) {
    TOP("Top rated"),
    NEW("Newest"),
    AZ("A-Z"),
}

/** Library: every planned title, with search, sort and a genre shelf. */
@Composable
fun LibraryScreen(
    all: List<Anime>,
    onOpen: (Anime) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(SortKey.TOP) }
    var genre by rememberSaveable { mutableStateOf<String?>(null) }

    val genres = remember(all) { all.flatMap { it.genres }.distinct().sorted() }

    val visible = remember(all, query, sort, genre) {
        all.filter { anime ->
            val matchesText = query.isBlank() || anime.title.contains(query, ignoreCase = true)
            val matchesGenre = genre == null || anime.genres.contains(genre)
            matchesText && matchesGenre
        }.let { list ->
            when (sort) {
                SortKey.TOP -> list.sortedByDescending { it.averageScore ?: 0 }
                SortKey.NEW -> list.sortedWith(
                    compareByDescending<Anime> { it.seasonYear ?: 0 }.thenByDescending { it.id },
                )
                SortKey.AZ -> list.sortedBy { it.title.lowercase() }
            }
        }
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Backdrop {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Gap.screen,
                end = Gap.screen,
                top = topInset + Gap.screen,
                bottom = 108.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(Gap.grid),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Text("Library", style = Type.sectionTitle.copy(fontSize = 28.sp), color = Ink.TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = visible.size.toString() + " of " + all.size + " planned",
                        style = Type.meta,
                        color = Ink.TextSecondary,
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                SearchField(query) { query = it }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SortKey.entries.forEach { key ->
                        PillChip(
                            label = key.label,
                            accent = sort == key,
                            onClick = { sort = key },
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        PillChip(
                            label = "All genres",
                            accent = genre == null,
                            onClick = { genre = null },
                        )
                    }
                    items(genres) { name ->
                        PillChip(
                            label = name,
                            accent = genre == name,
                            onClick = { genre = if (genre == name) null else name },
                        )
                    }
                }
            }

            items(visible, key = { it.id }) { anime ->
                PosterCard(
                    title = anime.title,
                    imageUrl = anime.coverImageUrl,
                    score = anime.averageScore?.let {
                        String.format(java.util.Locale.US, "%.1f", it / 10f)
                    },
                    width = null,
                    onClick = { onOpen(anime) },
                )
            }

            if (visible.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    GlassCard {
                        Text(
                            text = "Nothing in your planning list matches that.",
                            style = Type.body,
                            color = Ink.TextSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glass(ChipShape, fill = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.06f))
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        if (value.isEmpty()) {
            Text("Search titles", style = Type.body, color = Ink.TextMuted)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = Type.body.copy(color = Ink.TextPrimary),
            cursorBrush = SolidColor(Ink.Accent),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
