package com.vapour.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.vapour.data.Anime
import com.vapour.data.AnimeRepository
import com.vapour.data.LibraryTab
import com.vapour.data.LibraryStore
import com.vapour.data.LocalAnimePalette
import com.vapour.data.PaletteExtractor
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
import com.vapour.ui.components.PosterCard
import com.vapour.ui.components.SearchField
import com.vapour.ui.components.ShimmerBox
import com.vapour.ui.components.ToolbarPill
import com.vapour.ui.components.glass
import com.vapour.ui.components.title
import kotlinx.coroutines.launch

@Composable
fun LibraryScreen(
    status: WatchStatus,
    store: LibraryStore,
    onStatusChange: (WatchStatus) -> Unit,
    onOpenAnime: (Anime) -> Unit,
    onPaletteRequest: (Anime) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tab = store.tab(status)
    val queryKey = store.queryKey
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()
    var isGrid by rememberSaveable { mutableStateOf(true) }
    var showSort by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    val counts = WatchStatus.entries.associateWith { store.count(it) }
    val statusCount = counts.getValue(status)
    val genres = remember { AnimeRepository.availableGenres() }
    val formats = remember { AnimeRepository.availableFormats() }
    val years = remember { AnimeRepository.availableYears() }

    LaunchedEffect(status, queryKey) {
        store.tab(status).load(queryKey)
    }
    LaunchedEffect(tab.items.firstOrNull()?.id) {
        tab.items.firstOrNull()?.let(onPaletteRequest)
    }
    LaunchedEffect(status, queryKey, tab.items.size) {
        val fresh = tab.items.filter { it.id !in tab.prefetchedPalettes }
        if (fresh.isEmpty()) return@LaunchedEffect
        tab.prefetchedPalettes.addAll(fresh.map { it.id })
        PaletteExtractor.prefetch(context, fresh.map { it.id to it.imageUrl })
    }

    var lastStatus by remember { mutableStateOf(status) }
    LaunchedEffect(status) {
        if (lastStatus != status) {
            lastStatus = status
            gridState.scrollToItem(0)
            listState.scrollToItem(0)
        }
    }

    var lastQueryKey by remember { mutableStateOf(queryKey) }
    LaunchedEffect(queryKey) {
        if (lastQueryKey != queryKey) {
            lastQueryKey = queryKey
            if (isGrid) gridState.scrollToItem(0) else listState.scrollToItem(0)
        }
    }

    val gridNearEnd by remember {
        derivedStateOf {
            val info = gridState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 4
        }
    }
    val listNearEnd by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 4
        }
    }
    LaunchedEffect(status, gridNearEnd) {
        if (gridNearEnd) tab.loadMore()
    }
    LaunchedEffect(status, listNearEnd) {
        if (listNearEnd) tab.loadMore()
    }

    val filtered = store.query.isNotBlank() || !store.filters.isEmpty
    val waitingForFirstPage = tab.items.isEmpty() && !tab.hasLoaded && tab.error == null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        if (isGrid) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 120.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(
                    key = "library-header",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    LibraryHeader(
                        status = status,
                        statusCount = statusCount,
                        counts = counts,
                        query = store.query,
                        onQueryChange = store::updateQuery,
                        sortLabel = store.sort.label,
                        activeFilters = store.activeFilterCount(),
                        refreshing = tab.refreshing,
                        isGrid = true,
                        onGridChange = { isGrid = it },
                        onStatusChange = { next ->
                            if (next != status) {
                                store.updateQuery("")
                                onStatusChange(next)
                            }
                        },
                        onSort = { showSort = true },
                        onFilter = { showFilters = true },
                    )
                }

                when {
                    tab.error != null -> {
                        item(key = "library-error", span = { GridItemSpan(maxLineSpan) }) {
                            ErrorState(
                                message = tab.error ?: "Could not reach the library.",
                                onRetry = { scope.launch { tab.retry() } },
                            )
                        }
                    }
                    waitingForFirstPage -> {
                        items(count = 6, key = { "library-skeleton-$it" }) {
                            GridSkeletonItem()
                        }
                    }
                    tab.items.isEmpty() -> {
                        item(key = "library-empty", span = { GridItemSpan(maxLineSpan) }) {
                            LibraryEmpty(
                                status = status,
                                filtered = filtered,
                                onClear = {
                                    store.updateQuery("")
                                    store.resetFilters()
                                },
                            )
                        }
                    }
                    else -> {
                        items(items = tab.items, key = { it.id }) { anime ->
                            PosterCard(
                                anime = anime,
                                onClick = { onOpenAnime(anime) },
                            )
                        }
                        item(key = "library-footer", span = { GridItemSpan(maxLineSpan) }) {
                            LibraryFooter(
                                tab = tab,
                                onRetry = { scope.launch { tab.loadMore() } },
                            )
                        }
                    }
                }
            }
        } else {
            androidx.compose.foundation.lazy.LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 120.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "library-header") {
                    LibraryHeader(
                        status = status,
                        statusCount = statusCount,
                        counts = counts,
                        query = store.query,
                        onQueryChange = store::updateQuery,
                        sortLabel = store.sort.label,
                        activeFilters = store.activeFilterCount(),
                        refreshing = tab.refreshing,
                        isGrid = false,
                        onGridChange = { isGrid = it },
                        onStatusChange = { next ->
                            if (next != status) {
                                store.updateQuery("")
                                onStatusChange(next)
                            }
                        },
                        onSort = { showSort = true },
                        onFilter = { showFilters = true },
                    )
                }
                when {
                    tab.error != null -> {
                        item(key = "library-error") {
                            ErrorState(
                                message = tab.error ?: "Could not reach the library.",
                                onRetry = { scope.launch { tab.retry() } },
                            )
                        }
                    }
                    waitingForFirstPage -> {
                        items(count = 4, key = { "library-skeleton-$it" }) {
                            ListSkeletonItem()
                        }
                    }
                    tab.items.isEmpty() -> {
                        item(key = "library-empty") {
                            LibraryEmpty(
                                status = status,
                                filtered = filtered,
                                onClear = {
                                    store.updateQuery("")
                                    store.resetFilters()
                                },
                            )
                        }
                    }
                    else -> {
                        items(items = tab.items, key = { it.id }) { anime ->
                            AnimeListRow(
                                anime = anime,
                                showProgress = anime.status == WatchStatus.WATCHING,
                                onClick = { onOpenAnime(anime) },
                            )
                        }
                        item(key = "library-footer") {
                            LibraryFooter(
                                tab = tab,
                                onRetry = { scope.launch { tab.loadMore() } },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSort) {
        SortSheet(
            selected = store.sort,
            onSelect = {
                store.updateSort(it)
                showSort = false
            },
            onDismiss = { showSort = false },
        )
    }
    if (showFilters) {
        FilterSheet(
            status = status,
            initial = store.filters,
            genres = genres,
            formats = formats,
            years = years,
            countFor = { candidate -> store.count(status, candidate) },
            onApply = {
                store.updateFilters(it)
                showFilters = false
            },
            onDismiss = { showFilters = false },
        )
    }
}

@Composable
private fun LibraryHeader(
    status: WatchStatus,
    statusCount: Int,
    counts: Map<WatchStatus, Int>,
    query: String,
    onQueryChange: (String) -> Unit,
    sortLabel: String,
    activeFilters: Int,
    refreshing: Boolean,
    isGrid: Boolean,
    onGridChange: (Boolean) -> Unit,
    onStatusChange: (WatchStatus) -> Unit,
    onSort: () -> Unit,
    onFilter: () -> Unit,
) {
    val palette = LocalAnimePalette.current
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(text = "LIBRARY", style = VapourText.overline, color = palette.accent)
                Spacer(Modifier.height(4.dp))
                Text(text = "Library", style = VapourText.screenTitle, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$statusCount ${status.title().lowercase()}",
                    style = VapourText.caption,
                    color = TextMuted,
                )
            }
            ViewToggleGroup(isGrid = isGrid, onGridChange = onGridChange)
        }
        Spacer(Modifier.height(12.dp))
        SearchField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = "Filter this shelf",
        )
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items = WatchStatus.entries, key = { it.name }) { entry ->
                StatusSegment(
                    status = entry,
                    count = counts[entry] ?: 0,
                    selected = entry == status,
                    onClick = { onStatusChange(entry) },
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolbarPill(
                icon = Icons.Rounded.Sort,
                label = sortLabel,
                onClick = onSort,
            )
            ToolbarPill(
                icon = Icons.Rounded.Tune,
                label = "Filter",
                onClick = onFilter,
                active = activeFilters > 0,
                badge = activeFilters,
            )
        }
        if (refreshing) {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .clip(CircleShape),
                color = palette.accent,
                trackColor = ChipFill,
            )
        }
    }
}

@Composable
private fun ViewToggleGroup(
    isGrid: Boolean,
    onGridChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(ChipFill)
            .border(1.dp, BorderDim, CircleShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ViewToggleButton(
            icon = Icons.Rounded.GridView,
            description = "Grid view",
            selected = isGrid,
            onClick = { onGridChange(true) },
        )
        ViewToggleButton(
            icon = Icons.Rounded.ViewList,
            description = "List view",
            selected = !isGrid,
            onClick = { onGridChange(false) },
        )
    }
}

@Composable
private fun ViewToggleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalAnimePalette.current
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (selected) palette.accent.copy(alpha = 0.16f) else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (selected) palette.accent else TextMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun StatusSegment(
    status: WatchStatus,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalAnimePalette.current
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) palette.accent.copy(alpha = 0.16f) else ChipFill)
            .border(
                1.dp,
                if (selected) palette.accent.copy(alpha = 0.36f) else BorderDim,
                CircleShape,
            )
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = status.title(),
            style = VapourText.chip,
            color = if (selected) palette.accent else TextSecondary,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = count.toString(),
            style = VapourText.caption,
            color = if (selected) palette.accent.copy(alpha = 0.8f) else TextMuted,
        )
    }
}

@Composable
private fun LibraryEmpty(
    status: WatchStatus,
    filtered: Boolean,
    onClear: () -> Unit,
) {
    if (filtered) {
        EmptyState(
            icon = Icons.Rounded.CollectionsBookmark,
            title = "No matches",
            message = "Try a broader search or clear the filters.",
            actionLabel = "Clear search & filters",
            onAction = onClear,
        )
    } else {
        EmptyState(
            icon = Icons.Rounded.CollectionsBookmark,
            title = "Nothing in ${status.title().lowercase()} yet",
            message = "Titles you mark as ${status.title().lowercase()} will collect here.",
        )
    }
}

@Composable
private fun LibraryFooter(
    tab: LibraryTab,
    onRetry: () -> Unit,
) {
    val palette = LocalAnimePalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            tab.loadingMore -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = palette.accent,
                    strokeWidth = 2.dp,
                )
                Text(
                    text = "Loading more",
                    style = VapourText.caption,
                    color = TextMuted,
                )
            }
            tab.moreError -> Text(
                text = "Couldn't load more · Retry",
                style = VapourText.caption,
                color = palette.accent,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onRetry)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
            else -> Text(
                text = "Showing ${tab.items.size} of ${tab.total}",
                style = VapourText.caption,
                color = TextMuted,
            )
        }
    }
}

@Composable
private fun GridSkeletonItem() {
    Column {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f),
            shape = ImageShape,
        )
        Spacer(Modifier.height(8.dp))
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(14.dp),
            shape = CircleShape,
        )
        Spacer(Modifier.height(4.dp))
        ShimmerBox(
            modifier = Modifier
                .width(64.dp)
                .height(11.dp),
            shape = CircleShape,
        )
    }
}

@Composable
private fun ListSkeletonItem() {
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
        }
    }
}
