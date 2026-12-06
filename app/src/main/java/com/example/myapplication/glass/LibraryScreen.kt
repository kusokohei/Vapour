package com.example.myapplication.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.Anime
import kotlinx.coroutines.delay

/** Library: every planned title, thirty at a time, with tabs, search and sort. */
@Composable
fun LibraryScreen(initialQuery: String = "", onOpen: (Anime) -> Unit) {
    val store = remember { LibraryStore() }
    val gridState = rememberLazyGridState()
    var queryInput by rememberSaveable(initialQuery) { mutableStateOf(initialQuery) }
    var showFilters by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(store.status, store.sort) {
        gridState.scrollToItem(0)
        store.refresh()
    }

    // 250ms debounce; the previous results stay until the next page arrives.
    LaunchedEffect(queryInput) {
        delay(250)
        store.query = queryInput
        store.refresh()
    }

    LaunchedEffect(store) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { last -> if (last >= store.items.size - 8) store.loadMore() }
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    AppBackdrop(AnimePalette.Neutral) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(112.dp),
            state = gridState,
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
                    Text("Library", style = Type.screenTitle, color = Ink.TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = store.items.size.toString() + " of " + store.total + " planned",
                        style = Type.meta,
                        color = Ink.TextSecondary,
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) { LibraryTabs(store) }
            item(span = { GridItemSpan(maxLineSpan) }) { SearchField(queryInput) { queryInput = it } }
            item(span = { GridItemSpan(maxLineSpan) }) { SortRow(store) }
            item(span = { GridItemSpan(maxLineSpan) }) { FiltersBar(store) { showFilters = true } }

            items(store.items, key = { it.id }, contentType = { "poster" }) { anime ->
                PosterCard(
                    title = anime.title,
                    imageUrl = anime.coverImageUrl,
                    score = anime.averageScore?.let { String.format(java.util.Locale.US, "%.1f", it / 10f) },
                    width = null,
                    onClick = { onOpen(anime) },
                )
            }

            if (store.loading) {
                items(6, key = { "skeleton-" + it }) { SkeletonCell() }
            }

            if (store.isEmpty) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "empty") {
                    GlassCard(palette = AnimePalette.Neutral) {
                        Text(
                            text = if (queryInput.isBlank()) "Nothing here yet." else "No title matches that.",
                            style = Type.body,
                            color = Ink.TextSecondary,
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }, key = "footer") { LibraryFooter(store) }
        }

        if (showFilters) {
            FilterSheet(
                status = store.status,
                initial = store.filters,
                query = store.query,
                onDismiss = { showFilters = false },
                onApply = { next ->
                    store.filters = next
                    showFilters = false
                    scope.launch { store.refresh() }
                },
            )
        }
    }
}

@Composable
private fun LibraryTabs(store: LibraryStore) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WatchStatus.entries.forEach { status ->
            PillChip(
                label = status.label + " " + store.count(status),
                accent = store.status == status,
                onClick = { store.status = status },
            )
        }
    }
}

@Composable
private fun SortRow(store: LibraryStore) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LibrarySort.entries.forEach { key ->
            PillChip(
                label = key.label,
                accent = store.sort == key,
                onClick = { store.sort = key },
            )
        }
    }
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = Type.body.copy(color = Ink.TextPrimary),
        cursorBrush = SolidColor(Ink.Accent),
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ChipShape)
                    .background(Ink.ChipFill)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                if (value.isEmpty()) {
                    Text("Search your list", style = Type.body, color = Ink.TextMuted)
                }
                inner()
            }
        },
    )
}

@Composable
private fun LibraryFooter(store: LibraryStore) {
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        when {
            store.error != null -> PillChip(
                label = "Retry",
                accent = true,
                onClick = { scope.launch { store.refresh() } },
            )
            store.loadingMore -> Text("Loading more", style = Type.caption, color = Ink.TextMuted)
            !store.hasMore && store.items.isNotEmpty() -> Text(
                text = "Showing " + store.items.size + " of " + store.total,
                style = Type.caption,
                color = Ink.TextMuted,
            )
        }
    }
}

@Composable
private fun SkeletonCell() {
    Box(Modifier.fillMaxWidth().height(168.dp).clip(ImageShape).background(Ink.ChipFill))
}

@Composable
private fun FiltersBar(store: LibraryStore, onOpen: () -> Unit) {
    val active = store.filters.genres.size + store.filters.formats.size + store.filters.years.size
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PillChip(
            label = if (active == 0) "Filters" else "Filters " + active,
            accent = active > 0,
            onClick = onOpen,
        )
        if (active > 0) {
            Text(
                text = if (active == 1) "1 active" else active.toString() + " active",
                style = Type.caption,
                color = Ink.TextMuted,
            )
        }
    }
}