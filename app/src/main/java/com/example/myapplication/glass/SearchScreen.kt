package com.example.myapplication.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.Anime
import kotlinx.coroutines.delay

/** Search: a debounced query over the whole list, with recent terms kept in memory. */
@Composable
fun SearchScreen(all: List<Anime>, onOpen: (Anime) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var recents by remember { mutableStateOf(listOf<String>()) }
    var results by remember { mutableStateOf(listOf<Anime>()) }
    var loading by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }

    // Cancelling the previous coroutine is the debounce: only the last keystroke lands.
    LaunchedEffect(query) {
        if (query.isBlank()) {
            results = emptyList()
            loading = false
            return@LaunchedEffect
        }
        loading = true
        delay(250)
        results = all
            .filter { it.title.contains(query, ignoreCase = true) }
            .sortedByDescending { it.averageScore ?: 0 }
        loading = false
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    AppBackdrop(AnimePalette.Neutral) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(112.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Gap.screen,
                end = Gap.screen,
                top = topInset + Gap.screen,
                bottom = 108.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(Gap.grid),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Text("Search", style = Type.screenTitle, color = Ink.TextPrimary)
                    Spacer(Modifier.height(16.dp))
                    SearchBar(query, focused, { focused = it }, { query = it })
                }
            }

            if (query.isBlank() && recents.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(recents) { term ->
                            PillChip(label = term, onClick = { query = term })
                        }
                    }
                }
            }

            if (loading) {
                items(6, key = { "skeleton-" + it }) { SkeletonCell() }
            }

            items(results, key = { it.id }, contentType = { "poster" }) { anime ->
                Box(Modifier.graphicsLayer { alpha = if (loading) 0.4f else 1f }) {
                    PosterCard(
                        title = anime.title,
                        imageUrl = anime.coverImageUrl,
                        score = anime.averageScore?.let { String.format(java.util.Locale.US, "%.1f", it / 10f) },
                        width = null,
                        onClick = {
                            recents = (listOf(query) + recents).distinct().take(6)
                            onOpen(anime)
                        },
                    )
                }
            }

            if (!loading && query.isNotBlank() && results.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    GlassCard(palette = AnimePalette.Neutral) {
                        Text(
                            text = "Nothing matches \"" + query + "\".",
                            style = Type.body,
                            color = Ink.TextSecondary,
                        )
                    }
                }
            }

            if (query.isBlank()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = "Search every title in your list.",
                        style = Type.caption,
                        color = Ink.TextMuted,
                    )
                }
            }
        }
    }
}