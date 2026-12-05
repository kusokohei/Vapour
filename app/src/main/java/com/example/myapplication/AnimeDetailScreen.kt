package com.example.myapplication

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.myapplication.data.Anime
import com.example.myapplication.data.AnimeCache
import com.example.myapplication.data.AnimeDetail
import com.example.myapplication.data.AnimeDetailRepository
import com.example.myapplication.data.Tag
import com.example.myapplication.ui.theme.EntryPalettes
import com.example.myapplication.ui.theme.VapourBackground
import java.io.File
import java.util.Locale

/**
 * The detail screen is a stack of cards, like a stat sheet: hero art, then score,
 * facts, status, synopsis and genres. Everything is driven by the anime's own cover
 * colour, which is why the accent is passed down rather than read from the theme.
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

    // Rankings, tags and studios are a second, per-anime request with its own cache file.
    // The list query stays cheap, and this screen keeps working offline once seen.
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

    // Every role the cards read comes from the entry's own hue, so one override here
    // recolours the whole screen without any card knowing about the palette.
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

    MaterialTheme(colorScheme = entryScheme) {
        Box(modifier = modifier.fillMaxSize()) {
            // A faint wash of the entry's hue at the top of the page.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(560.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(palette.wash, Color.Transparent),
                        ),
                    ),
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
        item { Hero(anime = anime, accent = accent, onBack = onBack) }
        item { TitleBlock(anime = anime, accent = accent) }
        item { ScoreCard(anime = anime, accent = accent) }

        if (detail == null && loadingDetail) {
            item { SkeletonCard() }
        }

        detail?.let { loaded ->
            val cells = buildRankingCells(loaded, anime.seasonYear)
            if (cells.isNotEmpty()) {
                item { RankingsCard(cells = cells, accent = accent) }
            }
        }

        if (facts.isNotEmpty()) {
            item { FactsCard(facts = facts) }
        }
        if (!anime.status.isNullOrBlank()) {
            item { StatusCard(status = anime.status, accent = accent) }
        }
        if (description.isNotEmpty()) {
            item { SynopsisCard(text = description) }
        }
        if (anime.genres.isNotEmpty()) {
            item { GenresCard(genres = anime.genres) }
        }

        detail?.let { loaded ->
            if (loaded.tags.isNotEmpty()) {
                item { TagsCard(tags = loaded.tags, accent = accent) }
            }
            if (loaded.studios.isNotEmpty()) {
                item { StudiosCard(studios = loaded.studios) }
            }
        }
            }
        }
    }
}

/** Banner art with a fade into the page, plus the floating back button. */
@Composable
private fun Hero(anime: Anime, accent: Color, onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .background(accent),
    ) {
        AsyncImage(
            // Many entries have no banner, so fall back to the poster.
            model = anime.bannerImage ?: anime.coverImageUrl,
            contentDescription = anime.title,
            contentScale = ContentScale.Crop,
            placeholder = ColorPainter(accent),
            error = ColorPainter(accent),
            modifier = Modifier.fillMaxSize(),
        )

        // Fades the bottom of the art into the page background.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.55f to Color.Transparent,
                        1f to VapourBackground,
                    ),
                ),
        )

        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f)),
        ) {
            Text(
                text = "\u2190",
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
            )
        }
    }
}

@Composable
private fun TitleBlock(anime: Anime, accent: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Text(
            text = anime.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
        )

        Spacer(Modifier.height(10.dp))

        // Thin accent bar, in the anime's own colour.
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accent),
        )
    }
}

@Composable
private fun ScoreCard(anime: Anime, accent: Color) {
    InfoCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScoreRing(score = anime.averageScore, accent = accent)

            Spacer(Modifier.size(18.dp))

            Column {
                Text(
                    text = "SCORE",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.2.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = verdict(anime.averageScore),
                    style = MaterialTheme.typography.titleLarge,
                )
                anime.popularity?.let {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${formatCount(it)} popularity",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** The score in a dashed ring - drawn with Canvas, so no extra dependency. */
@Composable
private fun ScoreRing(score: Int?, accent: Color) {
    Box(
        modifier = Modifier.size(88.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 3.dp.toPx()
            val diameter = this.size.minDimension - strokeWidth * 2
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = 360f,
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

/** Two facts per row, skipping anything AniList left empty. */
@Composable
private fun FactsCard(facts: List<Pair<String, String>>) {
    InfoCard {
        facts.chunked(2).forEachIndexed { index, rowFacts ->
            if (index > 0) Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rowFacts.forEach { fact ->
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = fact.first,
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.2.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = fact.second,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
                // A lone last cell should not stretch across the whole card.
                if (rowFacts.size == 1) Spacer(Modifier.weight(1f))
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
            Text(
                text = "STATUS",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.2.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Spacer(Modifier.width(8.dp))
            Text(text = prettyEnum(status), style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun SynopsisCard(text: String) {
    var expanded by remember { mutableStateOf(false) }

    InfoCard {
        Text(
            text = "Synopsis",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (expanded) Int.MAX_VALUE else 6,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.animateContentSize(),
        )
        TextButton(
            onClick = { expanded = !expanded },
            contentPadding = PaddingValues(0.dp),
        ) {
            Text(if (expanded) "Show less" else "Show more")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GenresCard(genres: List<String>) {
    InfoCard {
        Text(
            text = "Genres",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(12.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            genres.forEach { genre -> Pill(text = genre) }
        }
    }
}

@Composable
private fun Pill(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

/** Shared card shell: rounded, slightly lifted from the background, no borders. */
@Composable
private fun InfoCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(18.dp),
        content = content,
    )
}

private fun buildFacts(anime: Anime): List<Pair<String, String>> = listOfNotNull(
    formatDuration(anime.duration)?.let { "DURATION" to it },
    formatSeason(anime.season, anime.seasonYear)?.let { "SEASON" to it },
    countryName(anime.countryOfOrigin)?.let { "ORIGIN" to it },
    anime.format?.let { "FORMAT" to formatLabel(it) },
    anime.source?.let { "SOURCE" to prettyEnum(it) },
    anime.episodes?.let { "EPISODES" to it.toString() },
)

private fun formatScore(score: Int): String = String.format(Locale.US, "%.1f", score / 10f)

private fun verdict(score: Int?): String = when {
    score == null -> "Not rated"
    score >= 85 -> "Excellent"
    score >= 75 -> "Great"
    score >= 65 -> "Good"
    score >= 55 -> "Average"
    else -> "Weak"
}

private fun formatCount(value: Int): String = when {
    value >= 1_000_000 -> String.format(Locale.US, "%.1fM", value / 1_000_000f)
    value >= 1_000 -> "${value / 1_000}K"
    else -> value.toString()
}

private fun formatDuration(minutes: Int?): String? {
    if (minutes == null || minutes <= 0) return null
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours == 0 -> "${rest}m"
        rest == 0 -> "${hours}h"
        else -> "${hours}h ${rest}m"
    }
}

private fun formatSeason(season: String?, year: Int?): String? {
    val name = season?.takeIf { it.isNotBlank() } ?: return null
    return if (year != null) "$name $year" else name
}

private fun countryName(code: String?): String? = when (code) {
    null -> null
    "JP" -> "Japan"
    "CN" -> "China"
    "KR" -> "South Korea"
    "TW" -> "Taiwan"
    "US" -> "United States"
    else -> code
}

/** Format names are acronyms upstream, so they get explicit labels instead of casing rules. */
private fun formatLabel(value: String): String = when (value) {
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
private fun cleanDescription(raw: String?): String =
    raw?.replace(Regex("<br\\s*/?>"), "\n")?.trim().orEmpty()

/** Placeholder with the shape of a real card, so the page does not jump when data lands. */
@Composable
private fun SkeletonCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(96.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)),
    )
}

private data class RankingCell(val label: String, val rank: String, val caption: String)

@Composable
private fun RankingsCard(cells: List<RankingCell>, accent: Color) {
    InfoCard {
        cells.chunked(2).forEachIndexed { index, rowCells ->
            if (index > 0) Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rowCells.forEach { cell ->
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = cell.label,
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.2.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = cell.rank,
                            style = MaterialTheme.typography.headlineSmall,
                            color = accent,
                        )
                        Text(
                            text = cell.caption,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (rowCells.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagsCard(tags: List<Tag>, accent: Color) {
    var expanded by remember { mutableStateOf(false) }
    val shown = if (expanded) tags else tags.take(8)

    InfoCard {
        SectionTitle(text = "Tags")
        Spacer(Modifier.height(12.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.animateContentSize(),
        ) {
            shown.forEach { tag -> TagPill(name = tag.name, percent = tag.rank, accent = accent) }
            if (tags.size > 8) {
                MorePill(
                    text = if (expanded) "Less" else "More (${tags.size - 8})",
                    onClick = { expanded = !expanded },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudiosCard(studios: List<String>) {
    var expanded by remember { mutableStateOf(false) }
    val shown = if (expanded) studios else studios.take(4)

    InfoCard {
        SectionTitle(text = "Studios")
        Spacer(Modifier.height(12.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.animateContentSize(),
        ) {
            shown.forEach { studio -> Pill(text = studio) }
            if (studios.size > 4) {
                MorePill(
                    text = if (expanded) "Less" else "More (${studios.size - 4})",
                    onClick = { expanded = !expanded },
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
}

/** A tag pill whose background is filled in proportion to how popular the tag is. */
@Composable
private fun TagPill(name: String, percent: Int, accent: Color) {
    Text(
        text = "${name} ${percent}%",
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .drawBehind {
                if (percent > 0) {
                    val radius = CornerRadius(this.size.height / 2f, this.size.height / 2f)
                    drawRoundRect(
                        color = accent.copy(alpha = 0.20f),
                        size = Size(this.size.width * (percent / 100f), this.size.height),
                        cornerRadius = radius,
                    )
                }
            }
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

@Composable
private fun MorePill(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

/** Picks the four ranking cells the reference shows, skipping anything AniList omits. */
private fun buildRankingCells(detail: AnimeDetail, year: Int?): List<RankingCell> {
    val cells = mutableListOf<RankingCell>()

    detail.rankings.firstOrNull { it.type == "RATED" && it.allTime }?.let {
        cells.add(RankingCell("HIGHEST RATED", "#${it.rank}", "All Time"))
    }
    detail.rankings.firstOrNull { it.type == "POPULAR" && it.allTime }?.let {
        cells.add(RankingCell("MOST POPULAR", "#${it.rank}", "All Time"))
    }
    if (year != null) {
        detail.rankings.firstOrNull { it.type == "RATED" && !it.allTime && it.year == year }?.let {
            cells.add(RankingCell("HIGHEST RATED", "#${it.rank}", year.toString()))
        }
        detail.rankings.firstOrNull { it.type == "POPULAR" && !it.allTime && it.year == year }?.let {
            cells.add(RankingCell("MOST POPULAR", "#${it.rank}", year.toString()))
        }
    }
    return cells
}