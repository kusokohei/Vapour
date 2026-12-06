package com.vapour.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.vapour.data.Anime
import com.vapour.data.LocalAnimePalette
import com.vapour.data.WatchStatus
import com.vapour.theme.BorderDim
import com.vapour.theme.ChipFill
import com.vapour.theme.ImageShape
import com.vapour.theme.TextMuted
import com.vapour.theme.TextPrimary
import com.vapour.theme.TextSecondary
import com.vapour.theme.TileShape
import com.vapour.theme.VapourText
import com.vapour.ui.components.AnimeListRow
import com.vapour.ui.components.EmptyState
import com.vapour.ui.components.ErrorState
import com.vapour.ui.components.SearchField
import com.vapour.ui.components.SectionHeader
import com.vapour.ui.components.ShimmerBox
import com.vapour.ui.components.glass
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    store: SearchStore,
    onOpenAnime: (Anime) -> Unit,
    onPaletteRequest: (Anime) -> Unit,
) {
    val palette = LocalAnimePalette.current
    val scope = rememberCoroutineScope()
    val active = if (store.query.isBlank()) store.trending else store.results

    LaunchedEffect(Unit) { store.loadTrending() }
    LaunchedEffect(store.query) {
        val term = store.query.trim()
        if (term.isEmpty()) {
            store.clearResults()
            return@LaunchedEffect
        }
        delay(250)
        store.runSearch(term)
    }
    LaunchedEffect(active.firstOrNull()?.id) {
        active.firstOrNull()?.let(onPaletteRequest)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        Column(
            modifier = Modifier.padding(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 12.dp,
            ),
        ) {
            Text(
                text = "DISCOVER",
                style = VapourText.overline,
                color = palette.accent,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Search",
                style = VapourText.screenTitle,
                color = TextPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Every title, genre and studio on your shelf.",
                style = VapourText.caption,
                color = TextMuted,
            )
            Spacer(Modifier.height(12.dp))
            SearchField(
                value = store.query,
                onValueChange = store::updateQuery,
                placeholder = "Search titles, genres, studios",
                onSearch = { store.rememberQuery(store.query) },
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = 120.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (store.query.isBlank()) {
                discoverContent(
                    store = store,
                    onOpenAnime = onOpenAnime,
                )
            } else {
                searchContent(
                    store = store,
                    onOpenAnime = onOpenAnime,
                    onRetry = { term -> scope.launch { store.runSearch(term) } },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun androidx.compose.foundation.lazy.LazyListScope.discoverContent(
    store: SearchStore,
    onOpenAnime: (Anime) -> Unit,
) {
    if (store.recent.isNotEmpty()) {
        item(key = "recent-header") {
            SectionHeader(
                title = "Recent searches",
                supporting = "Pick up where you left off",
                actionLabel = "Clear",
                onAction = store::clearRecent,
            )
        }
        item(key = "recent-chips") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                store.recent.forEach { term ->
                    RecentChip(term = term, onClick = { store.updateQuery(term) })
                }
            }
        }
    }

    if (store.trending.isEmpty() && (!store.trendingStarted || store.trendingLoading)) {
        item(key = "trending-header") {
            SectionHeader(
                title = "Trending now",
                supporting = "Popular on your watchlist",
            )
        }
        items(count = 4) {
            SearchSkeletonRow()
        }
    } else if (store.trending.isNotEmpty()) {
        item(key = "trending-header") {
            SectionHeader(
                title = "Trending now",
                supporting = "Popular on your watchlist",
            )
        }
        items(items = store.trending, key = { it.id }) { anime ->
            AnimeListRow(
                anime = anime,
                showStatus = true,
                showProgress = anime.status == WatchStatus.WATCHING,
                onClick = { onOpenAnime(anime) },
            )
        }
    }

    if (!store.trendingLoading && store.trending.isEmpty() && store.recent.isEmpty()) {
        item(key = "search-empty") {
            EmptyState(
                icon = Icons.Rounded.Search,
                title = "Search your shelf",
                message = "Try a title, a genre like Fantasy, or a studio name.",
            )
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.searchContent(
    store: SearchStore,
    onOpenAnime: (Anime) -> Unit,
    onRetry: (String) -> Unit,
) {
    val term = store.query.trim()
    val current = store.searchedQuery == term

    if (!current || store.loading) {
        items(count = 4) {
            SearchSkeletonRow()
        }
        return
    }

    val error = store.error
    if (error != null) {
        item(key = "search-error") {
            ErrorState(
                message = error,
                onRetry = { onRetry(term) },
            )
        }
        return
    }

    if (store.results.isEmpty() && !store.loading) {
        item(key = "search-none") {
            EmptyState(
                icon = Icons.Rounded.Search,
                title = "No matches for “$term”",
                message = "Try a different title, genre or studio.",
                actionLabel = "Clear search",
                onAction = { store.updateQuery("") },
            )
        }
        return
    }

    item(key = "search-results-header") {
        SectionHeader(
            title = if (store.results.size == 1) "1 result" else "${store.results.size} results",
            supporting = "Matches for “$term”",
        )
    }
    items(items = store.results, key = { it.id }) { anime ->
        AnimeListRow(
            anime = anime,
            showStatus = true,
            showProgress = anime.status == WatchStatus.WATCHING,
            onClick = { onOpenAnime(anime) },
        )
    }
}

@Composable
private fun RecentChip(
    term: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(ChipFill)
            .border(1.dp, BorderDim, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = term,
            style = VapourText.chip,
            color = TextSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun SearchSkeletonRow() {
    val palette = LocalAnimePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glass(palette, TileShape)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShimmerBox(
            modifier = Modifier
                .width(56.dp)
                .height(84.dp),
            shape = ImageShape,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(16.dp),
                shape = CircleShape,
            )
            Spacer(Modifier.height(8.dp))
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth(0.46f)
                    .height(12.dp),
                shape = CircleShape,
            )
            Spacer(Modifier.height(8.dp))
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth(0.30f)
                    .height(12.dp),
                shape = CircleShape,
            )
        }
    }
}
