package com.example.myapplication.glass

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.myapplication.data.Anime
import kotlinx.coroutines.delay
import kotlin.math.abs

/** Home: one featured carousel whose palette repaints the whole screen. */
@Composable
fun HomeScreen(
    all: List<Anime>,
    userName: String,
    onOpen: (Anime) -> Unit,
    onShuffle: () -> Unit,
    onGenre: (String) -> Unit,
) {
    val featured = remember(all) {
        all.filter { !it.bannerImage.isNullOrBlank() }
            .sortedByDescending { it.averageScore ?: 0 }
            .take(5)
    }

    val pagerState = rememberPagerState(pageCount = { featured.size })
    val context = LocalContext.current

    var palette by remember { mutableStateOf(AnimePalette.Neutral) }
    val current = featured.getOrNull(pagerState.currentPage)

    // The page in front decides the colour of the entire screen.
    LaunchedEffect(current?.id) {
        val anime = current ?: return@LaunchedEffect
        palette = PaletteExtractor.of(context, anime.id.toString(), anime.bannerImage ?: anime.coverImageUrl)
    }

    // A slow, interruptible auto-advance that yields the moment a finger lands.
    LaunchedEffect(featured.size) {
        if (featured.size < 2) return@LaunchedEffect
        while (true) {
            delay(6000)
            if (!pagerState.isScrollInProgress) {
                pagerState.animateScrollToPage((pagerState.currentPage + 1) % featured.size)
            }
        }
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val latest = remember(all) { all.sortedByDescending { it.id }.take(14) }
    val topRated = remember(all) { all.sortedByDescending { it.averageScore ?: 0 }.take(14) }
    val fantasy = remember(all) {
        all.filter { it.genres.any { g -> g.equals("Fantasy", true) } }
            .sortedByDescending { it.averageScore ?: 0 }
            .take(14)
    }
    val genres = remember(all) { all.flatMap { it.genres }.distinct().take(10) }

    AppBackdrop(palette) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = topInset + 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Gap.screen),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Vapour", style = Type.screenTitle, color = Ink.TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = all.size.toString() + " planned  ·  @" + userName,
                        style = Type.meta,
                        color = Ink.TextSecondary,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .glass(palette, CircleShape),
                )
            }

            Spacer(Modifier.height(Gap.card))

            if (featured.isEmpty()) {
                Box(Modifier.padding(horizontal = Gap.screen)) {
                    GlassCard(palette = palette) {
                        Text("Nothing featured yet.", style = Type.body, color = Ink.TextSecondary)
                    }
                }
            } else {
                HorizontalPager(state = pagerState) { page ->
                    SpotlightPage(
                        anime = featured[page],
                        accent = palette.accent,
                        offset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction,
                        onOpen = { onOpen(featured[page]) },
                    )
                }
                Spacer(Modifier.height(14.dp))
                PageIndicator(
                    count = featured.size,
                    current = pagerState.currentPage,
                    accent = palette.accent,
                )
            }

            Spacer(Modifier.height(Gap.card))

            if (topRated.isNotEmpty()) {
                SectionHeader("Top rated") { onGenre(genres.firstOrNull() ?: "") }
                Spacer(Modifier.height(12.dp))
                Rail(topRated, onOpen)
                Spacer(Modifier.height(Gap.card))
            }

            if (latest.isNotEmpty()) {
                SectionHeader("Newest this season", "See all") { onGenre("") }
                Spacer(Modifier.height(12.dp))
                Rail(latest, onOpen)
                Spacer(Modifier.height(Gap.card))
            }

            if (fantasy.isNotEmpty()) {
                SectionHeader("Because you like Fantasy") { onGenre("Fantasy") }
                Spacer(Modifier.height(12.dp))
                Rail(fantasy, onOpen)
                Spacer(Modifier.height(Gap.card))
            }

            if (genres.isNotEmpty()) {
                SectionHeader("Browse by genre") { }
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Gap.screen),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(genres) { genre ->
                        PillChip(label = genre, onClick = { onGenre(genre) })
                    }
                }
            }

            Spacer(Modifier.height(96.dp))
        }
    }
}

@Composable
private fun SectionHeader(title: String, action: String? = null, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Gap.screen),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = Type.sectionTitle, color = Ink.TextPrimary)
        Spacer(Modifier.weight(1f))
        if (action != null) {
            Text(action, style = Type.caption, color = Ink.TextMuted)
        }
    }
}

@Composable
private fun Rail(pool: List<Anime>, onOpen: (Anime) -> Unit) {
    LazyRow(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Gap.screen),
        horizontalArrangement = Arrangement.spacedBy(Gap.grid),
    ) {
        items(pool, key = { it.id }, contentType = { "poster" }) { anime ->
            PosterCard(
                title = anime.title,
                imageUrl = anime.coverImageUrl,
                score = anime.averageScore?.let { String.format(java.util.Locale.US, "%.1f", it / 10f) },
                onClick = { onOpen(anime) },
            )
        }
    }
}

@Composable
private fun PageIndicator(count: Int, current: Int, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            val width by animateDpAsState(
                targetValue = if (index == current) 26.dp else 8.dp,
                animationSpec = tween(250),
                label = "indicator",
            )
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .size(width = width, height = 4.dp)
                    .clip(CircleShape)
                    .background(if (index == current) accent else Color.White.copy(alpha = 0.22f)),
            )
        }
    }
}

@Composable
private fun SpotlightPage(anime: Anime, accent: Color, offset: Float, onOpen: () -> Unit) {
    Box(
        modifier = Modifier.padding(horizontal = Gap.screen).fillMaxWidth().height(380.dp).clip(CardShape),
    ) {
        AsyncImage(
            model = anime.bannerImage ?: anime.coverImageUrl,
            contentDescription = anime.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                val p = abs(offset).coerceIn(0f, 1f)
                scaleX = 1.1f - 0.1f * p
                scaleY = 1.1f - 0.1f * p
                translationX = -offset * size.width * 0.18f
            },
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Ink.BgBottom.copy(alpha = 0.35f), Ink.BgBottom.copy(alpha = 0.96f)),
                ),
            ),
        )
        anime.averageScore?.let { raw ->
            Text(
                text = String.format(java.util.Locale.US, "%.1f", raw / 10f),
                style = Type.score,
                color = Ink.TextPrimary,
                modifier = Modifier.align(Alignment.TopEnd).padding(14.dp)
                    .clip(ChipShape).background(Color.Black.copy(alpha = 0.22f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
            Text("TOP PICK", style = Type.overline, color = accent)
            Spacer(Modifier.height(8.dp))
            Text(
                text = anime.title,
                style = Type.screenTitle.copy(fontSize = 26.sp, lineHeight = 31.sp),
                color = Ink.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = listOfNotNull(anime.format, anime.seasonYear?.toString(), anime.episodes?.let { it.toString() + " ep" }).joinToString("  ·  "),
                style = Type.meta,
                color = Ink.TextSecondary,
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillChip(label = "Details", accent = true, tint = accent, onClick = onOpen)
                PillChip(label = "+ Plan", onClick = onOpen)
            }
        }
    }
}
