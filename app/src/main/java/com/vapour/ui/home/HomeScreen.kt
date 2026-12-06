package com.vapour.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vapour.data.Anime
import com.vapour.data.AnimeSort
import com.vapour.data.LibraryFilters
import com.vapour.data.LocalAnimePalette
import com.vapour.data.PaletteExtractor
import com.vapour.data.WatchStatus
import com.vapour.theme.BgBottom
import com.vapour.theme.CardShape
import com.vapour.theme.ImageShape
import com.vapour.theme.OnWarm
import com.vapour.theme.TextMuted
import com.vapour.theme.TextPrimary
import com.vapour.theme.TextSecondary
import com.vapour.theme.TileShape
import com.vapour.theme.VapourText
import com.vapour.theme.Warm
import com.vapour.ui.components.ErrorState
import com.vapour.ui.components.EmptyState
import com.vapour.ui.components.GlassIconButton
import com.vapour.ui.components.MetaChip
import com.vapour.ui.components.PosterCard
import com.vapour.ui.components.ProgressTrack
import com.vapour.ui.components.ScorePill
import com.vapour.ui.components.SectionHeader
import com.vapour.ui.components.ShimmerBox
import com.vapour.ui.components.StatusBadge
import com.vapour.ui.components.VapourImage
import com.vapour.ui.components.glass
import com.vapour.ui.components.innerTopHighlight
import com.vapour.ui.components.progressLabel
import com.vapour.ui.components.shortMeta
import java.time.LocalTime
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    store: HomeStore,
    onSearch: () -> Unit,
    onBrowse: (WatchStatus, AnimeSort, LibraryFilters) -> Unit,
    onOpenAnime: (Anime) -> Unit,
    onPaletteRequest: (Anime) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { store.load() }
    LaunchedEffect(store.featured) {
        if (store.featured.isNotEmpty()) {
            PaletteExtractor.prefetch(
                context,
                store.featured.map { it.id to it.imageUrl },
            )
        }
    }

    when {
        store.featured.isEmpty() && store.error == null && (!store.hasLoaded || store.loading) -> HomeSkeleton()
        store.error != null && store.featured.isEmpty() -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
            ) {
                Spacer(Modifier.height(8.dp))
                ErrorState(
                    message = store.error ?: "Could not reach your collection.",
                    onRetry = { scope.launch { store.retry() } },
                )
            }
        }
        store.featured.isEmpty() && store.hasLoaded && !store.loading && store.error == null -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
            ) {
                EmptyState(
                    icon = Icons.Rounded.Search,
                    title = "Your shelf is quiet",
                    message = "Add a few titles and this space will fill with worlds.",
                    actionLabel = "Open library",
                    onAction = {
                        onBrowse(WatchStatus.PLANNED, AnimeSort.RECENT, LibraryFilters())
                    },
                )
            }
        }
        else -> HomeContent(
            store = store,
            onSearch = onSearch,
            onBrowse = onBrowse,
            onOpenAnime = onOpenAnime,
            onPaletteRequest = onPaletteRequest,
        )
    }
}

@Composable
private fun HomeContent(
    store: HomeStore,
    onSearch: () -> Unit,
    onBrowse: (WatchStatus, AnimeSort, LibraryFilters) -> Unit,
    onOpenAnime: (Anime) -> Unit,
    onPaletteRequest: (Anime) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = 120.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item(key = "home-header") {
            HomeHeader(
                planned = store.plannedCount,
                watching = store.watchingCount,
                onSearch = onSearch,
            )
        }

        if (store.featured.isNotEmpty()) {
            item(key = "home-featured") {
                FeaturedSection(
                    items = store.featured,
                    onOpenAnime = onOpenAnime,
                    onPaletteRequest = onPaletteRequest,
                )
            }
        }

        if (store.continueWatching.isNotEmpty()) {
            item(key = "home-continue") {
                ContinueSection(
                    items = store.continueWatching,
                    onOpenAnime = onOpenAnime,
                    onSeeAll = {
                        onBrowse(WatchStatus.WATCHING, AnimeSort.RECENT, LibraryFilters())
                    },
                )
            }
        }

        if (store.newest.isNotEmpty()) {
            item(key = "home-newest") {
                PosterRailSection(
                    title = "New this season",
                    supporting = "Fresh from ${store.seasonYear}",
                    items = store.newest,
                    onOpenAnime = onOpenAnime,
                    onSeeAll = {
                        onBrowse(
                            WatchStatus.PLANNED,
                            AnimeSort.RECENT,
                            LibraryFilters(years = setOf(store.seasonYear)),
                        )
                    },
                )
            }
        }

        if (store.topRated.isNotEmpty()) {
            item(key = "home-top") {
                PosterRailSection(
                    title = "Top rated",
                    supporting = "The highest scores on your shelf",
                    items = store.topRated,
                    onOpenAnime = onOpenAnime,
                    onSeeAll = {
                        onBrowse(WatchStatus.PLANNED, AnimeSort.SCORE, LibraryFilters())
                    },
                )
            }
        }

        if (store.because.isNotEmpty()) {
            item(key = "home-because") {
                PosterRailSection(
                    title = "Because you like ${store.becauseGenre}",
                    supporting = "More ${store.becauseGenre.lowercase()} picks to queue",
                    items = store.because,
                    onOpenAnime = onOpenAnime,
                    onSeeAll = {
                        onBrowse(
                            WatchStatus.PLANNED,
                            AnimeSort.SCORE,
                            LibraryFilters(genres = setOf(store.becauseGenre)),
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun HomeHeader(
    planned: Int,
    watching: Int,
    onSearch: () -> Unit,
) {
    val palette = LocalAnimePalette.current
    val greeting = remember { greetingText() }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "VAPOUR",
                style = VapourText.overline,
                color = palette.accent,
                modifier = Modifier.weight(1f),
            )
            GlassIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = "Search",
                onClick = onSearch,
            )
            Spacer(Modifier.width(8.dp))
            AvatarBadge()
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = greeting,
            style = VapourText.screenTitle,
            color = TextPrimary,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetaChip("$planned planned")
            MetaChip("$watching watching")
        }
    }
}

@Composable
private fun AvatarBadge() {
    val palette = LocalAnimePalette.current
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Warm, palette.accent)))
            .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = "V", style = VapourText.chip, color = OnWarm)
    }
}

@Composable
private fun FeaturedSection(
    items: List<Anime>,
    onOpenAnime: (Anime) -> Unit,
    onPaletteRequest: (Anime) -> Unit,
) {
    val palette = LocalAnimePalette.current
    val pagerState = rememberPagerState(pageCount = { items.size })

    LaunchedEffect(pagerState.currentPage, items) {
        items.getOrNull(pagerState.currentPage)?.let(onPaletteRequest)
    }

    Column {
        SectionHeader(
            title = "Featured tonight",
            supporting = "Five hand-picked worlds",
        )
        Spacer(Modifier.height(12.dp))
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp),
            pageSpacing = 12.dp,
            beyondViewportPageCount = 1,
        ) { page ->
            FeaturedCard(
                anime = items[page],
                index = page + 1,
                onClick = { onOpenAnime(items[page]) },
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.indices.forEach { index ->
                val selected = index == pagerState.currentPage
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .width(if (selected) 20.dp else 6.dp)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(if (selected) palette.accent else Color.White.copy(alpha = 0.18f)),
                )
            }
        }
    }
}

@Composable
private fun FeaturedCard(
    anime: Anime,
    index: Int,
    onClick: () -> Unit,
) {
    val palette = LocalAnimePalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(CardShape)
            .background(BgBottom)
            .border(1.dp, Color.White.copy(alpha = 0.10f), CardShape)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        VapourImage(
            url = anime.heroUrl,
            widthPx = 1200,
            heightPx = 675,
            contentDescription = anime.title,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .align(Alignment.TopStart)
                .background(
                    Brush.verticalGradient(
                        0f to BgBottom.copy(alpha = 0.42f),
                        1f to Color.Transparent,
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.35f to Color.Transparent,
                        0.62f to BgBottom.copy(alpha = 0.55f),
                        0.82f to BgBottom.copy(alpha = 0.94f),
                        1f to BgBottom,
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(20.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "FEATURED ${index.toString().padStart(2, '0')}",
                    style = VapourText.overline,
                    color = palette.accent,
                )
                Text(
                    text = anime.primaryGenre.uppercase(),
                    style = VapourText.overline,
                    color = TextMuted,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = anime.title,
                style = VapourText.screenTitle,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ScorePill(score = anime.score)
                Text(
                    text = anime.shortMeta(),
                    style = VapourText.caption,
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = anime.genres.take(3).joinToString(" · "),
                style = VapourText.caption,
                color = TextMuted,
                maxLines = 1,
            )
        }
        StatusBadge(
            status = anime.status,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp),
        )
    }
}

@Composable
private fun ContinueSection(
    items: List<Anime>,
    onOpenAnime: (Anime) -> Unit,
    onSeeAll: () -> Unit,
) {
    Column {
        SectionHeader(
            title = "Continue watching",
            supporting = "${items.size} in progress",
            actionLabel = "See all",
            onAction = onSeeAll,
        )
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items = items, key = { it.id }) { anime ->
                ContinueWatchingCard(
                    anime = anime,
                    onClick = { onOpenAnime(anime) },
                )
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    anime: Anime,
    onClick: () -> Unit,
) {
    val palette = LocalAnimePalette.current
    Column(
        modifier = Modifier
            .width(252.dp)
            .glass(palette, TileShape)
            .innerTopHighlight(TileShape)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        VapourImage(
            url = anime.heroUrl,
            widthPx = 1200,
            heightPx = 675,
            contentDescription = anime.title,
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp),
        )
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = anime.title,
                style = VapourText.value,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = anime.progressLabel(),
                style = VapourText.caption,
                color = TextMuted,
                maxLines = 1,
            )
            Spacer(Modifier.height(8.dp))
            ProgressTrack(fraction = anime.progressFraction)
        }
    }
}

@Composable
private fun PosterRailSection(
    title: String,
    supporting: String,
    items: List<Anime>,
    onOpenAnime: (Anime) -> Unit,
    onSeeAll: () -> Unit,
) {
    Column {
        SectionHeader(
            title = title,
            supporting = supporting,
            actionLabel = "See all",
            onAction = onSeeAll,
        )
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items = items, key = { it.id }) { anime ->
                PosterCard(
                    anime = anime,
                    modifier = Modifier.width(132.dp),
                    onClick = { onOpenAnime(anime) },
                )
            }
        }
    }
}

@Composable
private fun HomeSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                ShimmerBox(
                    modifier = Modifier
                        .width(80.dp)
                        .height(11.dp),
                    shape = CircleShape,
                )
                Spacer(Modifier.height(8.dp))
                ShimmerBox(
                    modifier = Modifier
                        .width(200.dp)
                        .height(32.dp),
                    shape = CircleShape,
                )
            }
            ShimmerBox(modifier = Modifier.size(44.dp), shape = CircleShape)
            Spacer(Modifier.width(8.dp))
            ShimmerBox(modifier = Modifier.size(40.dp), shape = CircleShape)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShimmerBox(
                modifier = Modifier
                    .width(88.dp)
                    .height(24.dp),
                shape = CircleShape,
            )
            ShimmerBox(
                modifier = Modifier
                    .width(96.dp)
                    .height(24.dp),
                shape = CircleShape,
            )
        }
        Spacer(Modifier.height(24.dp))
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp),
            shape = CardShape,
        )
        Spacer(Modifier.height(24.dp))
        ShimmerBox(
            modifier = Modifier
                .width(160.dp)
                .height(24.dp),
            shape = CircleShape,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(2) {
                Column(Modifier.width(132.dp)) {
                    ShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(2f / 3f),
                        shape = ImageShape,
                    )
                    Spacer(Modifier.height(8.dp))
                    ShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp),
                        shape = CircleShape,
                    )
                    Spacer(Modifier.height(4.dp))
                    ShimmerBox(
                        modifier = Modifier
                            .width(80.dp)
                            .height(11.dp),
                        shape = CircleShape,
                    )
                }
            }
        }
    }
}

private fun greetingText(): String {
    val hour = LocalTime.now().hour
    return when {
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else -> "Good evening"
    }
}
