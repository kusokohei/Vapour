package com.example.myapplication

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.myapplication.data.Anime
import com.example.myapplication.data.AnimeCache
import com.example.myapplication.data.AnimeDetail
import com.example.myapplication.data.AnimeDetailRepository
import com.example.myapplication.data.Tag
import com.example.myapplication.ui.theme.EntryPalettes
import com.example.myapplication.ui.theme.LABEL_TRACKING
import com.example.myapplication.ui.theme.Shape2
import com.example.myapplication.ui.theme.ShimmerBox
import com.example.myapplication.ui.theme.Space
import com.example.myapplication.ui.theme.VapourBackground
import java.io.File
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * The detail screen as a stack of cards: blurred hero, score, rankings, facts,
 * status, synopsis, genres, tags and studios. Cards fade and lift into place as the
 * screen opens, and the top bar appears once the banner has scrolled away.
 */
@Composable
fun AnimeDetailScreen(
    anime: Anime,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = remember(anime.coverColor) {
        EntryPalettes.of(parseCoverColor(anime.coverColor))
    }
    val accent = palette.primary
    val facts = buildFacts(anime)
    val description = cleanDescription(anime.description)

    // Rankings, tags and studios are a second request with its own cache file.
    val context = LocalContext.current
    val detailRepository = remember { AnimeDetailRepository() }
    var detail by remember(anime.id) { mutableStateOf<AnimeDetail?>(null) }
    var loadingDetail by remember(anime.id) { mutableStateOf(true) }

    LaunchedEffect(anime.id) {
        val cache = AnimeCache(File(context.filesDir, "detail_" + anime.id + ".json"))
        cache.read()?.let { raw ->
            runCatching { detailRepository.parse(raw) }.getOrNull()?.let { detail = it }
        }
        runCatching { detailRepository.fetchRaw(anime.id) }
            .onSuccess { raw ->
                runCatching { detailRepository.parse(raw) }.getOrNull()?.let { parsed ->
                    detail = parsed
                    cache.write(raw)
                }
            }
        loadingDetail = false
    }

    val entryScheme = MaterialTheme.colorScheme.copy(
        primary = palette.primary,
        onPrimary = palette.onPrimary,
        primaryContainer = palette.primaryContainer,
        onPrimaryContainer = palette.onPrimaryContainer,
        secondary = palette.secondary,
        surface = palette.surface,
        onSurface = palette.onSurface,
        surfaceVariant = palette.surfaceVariant,
        onSurfaceVariant = palette.onSurfaceVariant,
        outline = palette.outline,
    )

    // How far the banner has scrolled past, 0..1: drives the bar and the parallax.
    val listState = rememberLazyListState()
    val heroHeightPx = with(LocalDensity.current) { 220.dp.toPx() }
    val scrolled = listState.firstVisibleItemScrollOffset / heroHeightPx
    val barProgress = if (listState.firstVisibleItemIndex == 0) scrolled else 1f

    MaterialTheme(colorScheme = entryScheme) {
        Box(modifier = modifier.fillMaxSize()) {
            // A faint wash of the entry hue at the top of the page.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(560.dp)
                    .background(Brush.radialGradient(listOf(palette.wash, Color.Transparent))),
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(Space.stack),
            ) {
                item {
                    Hero(
                        anime = anime,
                        accent = accent,
                        bannerOffset = scrolled,
                        onBack = onBack,
                    )
                }

                item { Reveal(index = 0) { TitleBlock(anime = anime, accent = accent) } }
                item { Reveal(index = 1) { ScoreCard(anime = anime, accent = accent) } }

                if (detail == null && loadingDetail) {
                    item { Reveal(index = 2) { ShimmerCard() } }
                }

                detail?.let { loaded ->
                    val cells = buildRankingCells(loaded)
                    if (cells.isNotEmpty()) {
                        item { Reveal(index = 2) { RankingsCard(cells = cells) } }
                    }
                }

                if (facts.isNotEmpty()) {
                    item { Reveal(index = 3) { FactsCard(facts = facts) } }
                }
                anime.status?.takeIf { it.isNotBlank() }?.let { status ->
                    item { Reveal(index = 4) { StatusCard(status = status, accent = accent) } }
                }
                if (description.isNotEmpty()) {
                    item { Reveal(index = 5) { SynopsisCard(text = description) } }
                }
                if (anime.genres.isNotEmpty()) {
                    item { Reveal(index = 6) { GenresCard(genres = anime.genres) } }
                }

                detail?.let { loaded ->
                    val tags = loaded.tags.distinctBy { it.name }.filter { it.rank > 0 }
                    if (tags.isNotEmpty()) {
                        item { Reveal(index = 7) { TagsCard(tags = tags, accent = accent) } }
                    }
                    // AniList lists a studio as both animation and production studio.
                    val studios = loaded.studios.distinct()
                    if (studios.isNotEmpty()) {
                        item { Reveal(index = 8) { StudiosCard(studios = studios) } }
                    }
                }
            }

            if (barProgress > 0.02f) {
                TopBar(
                    title = anime.title,
                    bannerUrl = anime.bannerImage ?: anime.coverImageUrl,
                    progress = barProgress.coerceIn(0f, 1f),
                    onBack = onBack,
                )
            }
        }
    }
}

/** Banner that drifts slower than the list, with a blurred copy behind it. */
@Composable
private fun Hero(
    anime: Anime,
    accent: Color,
    bannerOffset: Float,
    onBack: () -> Unit,
) {
    val parallax by animateFloatAsState(
        targetValue = bannerOffset.coerceIn(0f, 1f),
        label = "heroParallax",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .background(accent),
    ) {
        // A blurred copy fills the frame, so unusual banner ratios never letterbox.
        AsyncImage(
            model = anime.bannerImage ?: anime.coverImageUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            placeholder = ColorPainter(accent),
            error = ColorPainter(accent),
            modifier = Modifier
                .fillMaxSize()
                .blur(24.dp),
        )

        AsyncImage(
            model = anime.bannerImage ?: anime.coverImageUrl,
            contentDescription = anime.title,
            contentScale = ContentScale.Crop,
            placeholder = ColorPainter(accent),
            error = ColorPainter(accent),
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(0, (parallax * -56f).dp.roundToPx()) },
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.5f to Color.Transparent,
                        1f to VapourBackground,
                    ),
                ),
        )

        BackButton(
            onBack = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(Space.md),
        )
    }
}

@Composable
private fun BackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onBack),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "\u2190",
            color = Color.White,
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

/**
 * Appears once the banner scrolls away: the banner, blurred, frosts the bar
 * while the title and back button sit on top of it.
 */
@Composable
private fun TopBar(
    title: String,
    bannerUrl: String?,
    progress: Float,
    onBack: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        if (bannerUrl != null) {
            AsyncImage(
                model = bannerUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(76.dp)
                    .alpha(progress)
                    .blur(28.dp),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            VapourBackground.copy(alpha = 0.94f * progress),
                            VapourBackground.copy(alpha = 0.78f * progress),
                        ),
                    ),
                )
                .padding(horizontal = Space.sm, vertical = Space.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BackButton(onBack = onBack)
            Spacer(Modifier.width(Space.sm))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Cover on the left, title and meta on the right, overlapping the banner line. */
@Composable
private fun TitleBlock(anime: Anime, accent: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.page),
        verticalAlignment = Alignment.Bottom,
    ) {
        Box(
            modifier = Modifier
                .width(94.dp)
                .aspectRatio(2f / 3f)
                .clip(Shape2.poster)
                .background(accent),
        ) {
            AsyncImage(
                model = anime.coverImageUrl,
                contentDescription = anime.title,
                contentScale = ContentScale.Crop,
                placeholder = ColorPainter(accent),
                error = ColorPainter(accent),
                modifier = Modifier.fillMaxSize(),
            )
        }

        Spacer(Modifier.width(Space.md))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = Space.xs),
        ) {
            Text(
                text = anime.title,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(Space.sm))

            Text(
                text = animeSubtitle(anime),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(Space.md))

            // Thin accent bar, in the entry's own colour.
            Box(
                modifier = Modifier
                    .size(width = 44.dp, height = 3.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
        }
    }
}

@Composable
private fun ScoreCard(anime: Anime, accent: Color) {
    InfoCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScoreRing(score = anime.averageScore, accent = accent)

            Spacer(Modifier.size(Space.lg))

            Column {
                Text(
                    text = "SCORE",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = LABEL_TRACKING,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Space.xs))
                Text(
                    text = verdict(anime.averageScore),
                    style = MaterialTheme.typography.titleLarge,
                )
                anime.popularity?.let {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = formatCount(it) + " popularity",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** The ring draws itself on open; the dashes keep it reading as a dial. */
@Composable
private fun ScoreRing(score: Int?, accent: Color) {
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(score) {
        sweep.animateTo(targetValue = 1f, animationSpec = tween(durationMillis = 900))
    }

    Box(
        modifier = Modifier.size(88.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 3.dp.toPx()
            val diameter = size.minDimension - strokeWidth * 2
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = 360f * sweep.value,
                useCenter = false,
                topLeft = Offset(strokeWidth, strokeWidth),
                size = Size(diameter, diameter),
                style = Stroke(
                    width = strokeWidth,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f),
                ),
            )
        }

        Text(
            text = score?.let { formatScore(it) } ?: "--",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Cards lift and fade in, staggered by their position in the stack. */
@Composable
private fun Reveal(index: Int, content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(60L * index)
        shown = true
    }

    val progress by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "reveal",
    )

    Box(
        modifier = Modifier.offset { IntOffset(0, ((1f - progress) * 26f).dp.roundToPx()) },
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                alpha = progress
            },
        ) {
            content()
        }
    }
}

/** Shared card shell: rounded, tinted, breathing room. No borders anywhere. */
@Composable
private fun InfoCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Space.page)
            .clip(Shape2.card)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(Space.lg),
        content = content,
    )
}

/** Shimmering stand-in while the ranking query is in flight. */
@Composable
private fun ShimmerCard() {
    InfoCard {
        ShimmerBox(modifier = Modifier.fillMaxWidth(), height = 14.dp)
        Spacer(Modifier.height(Space.md))
        ShimmerBox(modifier = Modifier.fillMaxWidth(0.6f), height = 14.dp)
        Spacer(Modifier.height(Space.md))
        ShimmerBox(modifier = Modifier.fillMaxWidth(0.8f), height = 14.dp)
    }
}

private data class RankingCell(val label: String, val value: String, val note: String)

/** Positions in a 2x2 block: all time, this season, and the year it aired. */
@Composable
private fun RankingsCard(cells: List<RankingCell>) {
    InfoCard {
        Text(
            text = "RANKINGS",
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = LABEL_TRACKING,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Space.md))

        cells.chunked(2).forEachIndexed { rowIndex, row ->
            if (rowIndex > 0) Spacer(Modifier.height(Space.md))
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { cell ->
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = cell.value,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = cell.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = cell.note,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                }
                // A lone cell must not stretch across the whole card.
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Label and value per row; empty fields never make it into the list. */
@Composable
private fun FactsCard(facts: List<Pair<String, String>>) {
    InfoCard {
        Text(
            text = "DETAILS",
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = LABEL_TRACKING,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Space.md))

        facts.forEachIndexed { index, fact ->
            if (index > 0) Spacer(Modifier.height(Space.md))
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = fact.first,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = fact.second,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StatusCard(status: String, accent: Color) {
    InfoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Spacer(Modifier.width(Space.sm))
            Text(
                text = prettyEnum(status),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

/** Long synopsis, clamped to six lines until asked for more. */
@Composable
private fun SynopsisCard(text: String) {
    var expanded by remember { mutableStateOf(false) }

    InfoCard {
        Text(
            text = "SYNOPSIS",
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = LABEL_TRACKING,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Space.md))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = if (expanded) Int.MAX_VALUE else 6,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.animateContentSize(),
        )
        Spacer(Modifier.height(Space.sm))
        Text(
            text = if (expanded) "Show less" else "Show more",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable { expanded = !expanded },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GenresCard(genres: List<String>) {
    InfoCard {
        Text(
            text = "GENRES",
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = LABEL_TRACKING,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Space.md))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
            verticalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            genres.forEach { genre -> Pill(text = genre) }
        }
    }
}

/** Each tag fills on open, showing how strongly it is associated with the entry. */
@Composable
private fun TagsCard(tags: List<Tag>, accent: Color) {
    InfoCard {
        Text(
            text = "TAGS",
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = LABEL_TRACKING,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Space.md))

        Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            tags.take(12).forEach { tag -> TagRow(tag = tag, accent = accent) }
        }
    }
}

@Composable
private fun TagRow(tag: Tag, accent: Color) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(120L)
        shown = true
    }
    val fill by animateFloatAsState(
        targetValue = if (shown) (tag.rank / 100f).coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 700),
        label = "tagFill",
    )

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
                .clip(Shape2.pill)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
                .drawBehind {
                    if (fill > 0f) {
                        drawRoundRect(
                            color = accent.copy(alpha = 0.35f),
                            size = Size(size.width * fill, size.height),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                        )
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = tag.name,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = Space.md),
            )
        }
        Spacer(Modifier.width(Space.sm))
        Text(
            text = tag.rank.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StudiosCard(studios: List<String>) {
    InfoCard {
        Text(
            text = "STUDIOS",
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = LABEL_TRACKING,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Space.md))
        studios.forEach { studio ->
            Text(
                text = studio,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun Pill(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier
            .clip(Shape2.pill)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
            .padding(horizontal = Space.md, vertical = Space.sm),
    )
}

/** Positions arrive as a flat list; fold them into at most four cells. */
private fun buildRankingCells(detail: AnimeDetail): List<RankingCell> {
    val cells = mutableListOf<RankingCell>()
    detail.rankings.forEach { ranking ->
        if (ranking.rank <= 0) return@forEach
        val label = if (ranking.allTime) "All time" else "This season"
        val note = formatLabel(ranking.type) +
            (ranking.year?.let { " " + it } ?: "")
        cells.add(RankingCell(label = label, value = "#" + ranking.rank, note = note))
    }
    return cells.distinctBy { it.label + it.note + it.value }.take(4)
}

/** Only the fields AniList actually filled in, in a sensible reading order. */
private fun buildFacts(anime: Anime): List<Pair<String, String>> {
    val facts = mutableListOf<Pair<String, String>>()
    anime.format?.let { facts.add("Format" to formatLabel(it)) }
    anime.episodes?.let { facts.add("Episodes" to it.toString()) }
    anime.duration?.takeIf { it > 0 }?.let { facts.add("Episode length" to formatDuration(it)) }
    anime.season?.takeIf { it.isNotBlank() }?.let {
        facts.add("Season" to formatSeason(it, anime.seasonYear))
    }
    anime.source?.let { facts.add("Source" to prettyEnum(it)) }
    anime.countryOfOrigin?.let { facts.add("Country" to countryName(it)) }
    return facts
}

private fun verdict(score: Int?): String = when {
    score == null -> "Not rated"
    score >= 85 -> "Excellent"
    score >= 75 -> "Great"
    score >= 65 -> "Good"
    score >= 55 -> "Average"
    else -> "Weak"
}

private fun formatScore(score: Int): String =
    String.format(Locale.US, "%.1f", score / 10f)

private fun formatCount(value: Int): String = when {
    value >= 1_000_000 -> String.format(Locale.US, "%.1fM", value / 1_000_000f)
    value >= 1_000 -> String.format(Locale.US, "%.0fK", value / 1_000f)
    else -> value.toString()
}

private fun formatDuration(minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours == 0 -> rest.toString() + "m"
        rest == 0 -> hours.toString() + "h"
        else -> hours.toString() + "h " + rest + "m"
    }
}

private fun formatSeason(season: String, year: Int?): String =
    if (year != null) prettyEnum(season) + " " + year else prettyEnum(season)

private fun countryName(code: String): String = when (code.uppercase()) {
    "JP" -> "Japan"
    "CN" -> "China"
    "KR" -> "South Korea"
    "TW" -> "Taiwan"
    "US" -> "United States"
    else -> code
}

/** Format names are acronyms upstream, so they get explicit labels instead of casing rules. */
internal fun formatLabel(value: String): String = when (value.uppercase()) {
    "TV" -> "TV"
    "TV_SHORT" -> "TV Short"
    "OVA" -> "OVA"
    "ONA" -> "ONA"
    "MOVIE" -> "Movie"
    "SPECIAL" -> "Special"
    "MUSIC" -> "Music"
    else -> prettyEnum(value)
}

/** LIGHT_NOVEL -> "Light Novel", FINISHED -> "Finished". */
private fun prettyEnum(value: String): String =
    value.lowercase().split("_").joinToString(" ") { word ->
        word.replaceFirstChar { it.uppercase() }
    }

/** AniList keeps <br> tags even with asHtml=false, so turn them into real newlines. */
private fun cleanDescription(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    return raw
        .replace(Regex("<br\\s*/?>"), "\n")
        .replace(Regex("<[^>]*>"), "")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#039;", "'")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()
}