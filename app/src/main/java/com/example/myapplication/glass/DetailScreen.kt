package com.example.myapplication.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.myapplication.data.Anime
import com.example.myapplication.data.AnimeDetail
import com.example.myapplication.data.AnimeDetailRepository
import com.example.myapplication.data.Ranking
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/** One ranking tile: the blob ring plus what the place refers to. */
private data class RankCell(
    val place: String,
    val kind: String,
    val caption: String,
    val ranked: Boolean,
)

@Composable
fun DetailScreen(anime: Anime, onBack: () -> Unit) {
    val context = LocalContext.current
    var detail by remember(anime.id) { mutableStateOf<AnimeDetail?>(null) }
    var expanded by remember(anime.id) { mutableStateOf(false) }

    // Neutral first, then the anime's own colours, crossfaded by AppBackdrop.
    var palette by remember(anime.id) {
        mutableStateOf(PaletteExtractor.cached(anime.id.toString()) ?: AnimePalette.Neutral)
    }

    LaunchedEffect(anime.id) {
        palette = PaletteExtractor.of(context, anime.id.toString(), anime.coverImageUrl)
    }

    LaunchedEffect(anime.id) {
        val cache = File(context.filesDir, "detail_" + anime.id + ".json")
        val repo = AnimeDetailRepository()

        // Cached detail paints instantly; the network only fills what is missing.
        withContext(Dispatchers.IO) {
            if (cache.exists()) {
                runCatching { repo.parse(cache.readText()) }.onSuccess { detail = it }
            }
        }

        if (detail == null) {
            runCatching { repo.fetchRaw(anime.id) }
                .onSuccess { raw ->
                    runCatching { repo.parse(raw) }.onSuccess { parsed ->
                        detail = parsed
                        withContext(Dispatchers.IO) { runCatching { cache.writeText(raw) } }
                    }
                }
        }
    }

    AppBackdrop(palette) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            HeroHeader(
                imageUrl = anime.bannerImage ?: anime.coverImageUrl,
                onBack = onBack,
            ) {}

            // The poster hangs over the banner line; the title block sits beside it.
            Row(
                modifier = Modifier
                    .padding(horizontal = Gap.screen)
                    .offset(y = (-56).dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(104.dp)
                        .aspectRatio(104f / 148f)
                        .clip(ImageShape)
                        .border(1.dp, Ink.GlassBorder, ImageShape)
                        .background(Ink.TileFill),
                ) {
                    AsyncImage(
                        model = anime.coverImageUrl,
                        contentDescription = anime.title,
                        contentScale = ContentScale.Crop,
                        placeholder = ColorPainter(Ink.TileFill),
                        error = ColorPainter(Ink.TileFill),
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Spacer(Modifier.width(16.dp))

                Column(modifier = Modifier.padding(top = 8.dp)) {
                    Text(
                        text = anime.title,
                        style = Type.sectionTitle.copy(fontSize = 26.sp),
                        color = Ink.TextPrimary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = metaLine(anime),
                        style = Type.meta,
                        color = Ink.TextSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .size(width = 40.dp, height = 3.dp)
                            .clip(CircleShape)
                            .background(palette.accent),
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = Gap.screen),
                verticalArrangement = Arrangement.spacedBy(Gap.between),
            ) {
                ScoreCard(anime, palette)

                SectionCard(title = "Rankings", palette = palette) {
                    val cells = rankCells(detail?.rankings.orEmpty())
                    Column(verticalArrangement = Arrangement.spacedBy(Gap.grid)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Gap.grid)) {
                            RankTile(cells[0], palette, Modifier.weight(1f))
                            RankTile(cells[1], palette, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(Gap.grid)) {
                            RankTile(cells[2], palette, Modifier.weight(1f))
                            RankTile(cells[3], palette, Modifier.weight(1f))
                        }
                    }
                }

                SectionCard(title = "Details", palette = palette) {
                    detailFacts(anime).forEachIndexed { index, fact ->
                        if (index > 0) Spacer(Modifier.height(8.dp))
                        InfoRow(label = fact.first, value = fact.second)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Status", style = Type.body, color = Ink.TextSecondary)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.9f)),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = anime.status?.let { pretty(it) } ?: "Finished",
                                style = Type.body.copy(fontWeight = FontWeight.SemiBold),
                                color = Ink.TextPrimary,
                            )
                        }
                    }
                }

                SectionCard(title = "Synopsis", palette = palette) {
                    Text(
                        text = cleanDescription(anime.description),
                        style = Type.body,
                        color = Ink.TextSecondary,
                        maxLines = if (expanded) Int.MAX_VALUE else 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (expanded) "Show less" else "Show more",
                        style = Type.meta.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.accent,
                        modifier = Modifier.clickable { expanded = !expanded },
                    )
                }

                SectionCard(title = "Genres", palette = palette) {
                    ChipFlow {
                        anime.genres.forEach { genre -> PillChip(genre) }
                    }
                }

                val tags = detail?.tags.orEmpty()
                if (tags.isNotEmpty()) {
                    SectionCard(title = "Tags", palette = palette) {
                        ChipFlow {
                            tags.take(8).forEach { tag ->
                                FillChip(label = tag.name, percent = tag.rank, tint = palette.accent)
                            }
                            if (tags.size > 8) {
                                PillChip("More (" + (tags.size - 8) + ")", accent = true, tint = palette.accent)
                            }
                        }
                    }
                }

                val studios = detail?.studios.orEmpty().distinct()
                if (studios.isNotEmpty()) {
                    SectionCard(title = "Studios", palette = palette) {
                        ChipFlow {
                            studios.take(4).forEach { studio -> PillChip(studio) }
                            if (studios.size > 4) {
                                PillChip("More (" + (studios.size - 4) + ")", accent = true, tint = palette.accent)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ScoreCard(anime: Anime, palette: AnimePalette) {
    GlassCard(palette = palette) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BlobRing(
                text = anime.averageScore?.let { score(it) } ?: "-",
                size = 72.dp,
                color = palette.accent,
            )
            Spacer(Modifier.width(20.dp))
            Column {
                Text("SCORE", style = Type.overline, color = Ink.TextMuted)
                Spacer(Modifier.height(6.dp))
                Text(verdict(anime.averageScore), style = Type.valueXl, color = Ink.TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = anime.popularity?.let { count(it) + " popularity" } ?: "Unranked",
                    style = Type.caption,
                    color = Ink.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun RankTile(cell: RankCell, palette: AnimePalette, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(TileShape)
            .background(Ink.TileFill)
            .padding(horizontal = Gap.tileH, vertical = Gap.tileV),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BlobRing(
            text = cell.place,
            size = 52.dp,
            color = if (cell.ranked) palette.accent else Ink.AccentDim,
            textStyle = Type.caption.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(cell.kind.uppercase(), style = Type.overline, color = Ink.TextMuted)
            Spacer(Modifier.height(4.dp))
            Text(cell.caption, style = Type.caption, color = Ink.TextMuted)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipFlow(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content()
    }
}

/** The four tiles: rated and popular, all-time and this season. */
private fun rankCells(rankings: List<Ranking>): List<RankCell> {
    fun cell(type: String, allTime: Boolean, kind: String): RankCell {
        val hit = rankings.firstOrNull {
            it.type.equals(type, ignoreCase = true) && it.allTime == allTime
        }
        val place = hit?.let { "#" + it.rank } ?: "-"
        val caption = if (allTime) "All time" else (hit?.year?.toString() ?: "This season")
        return RankCell(place = place, kind = kind, caption = caption, ranked = hit != null)
    }

    return listOf(
        cell("RATED", true, "Highest rated"),
        cell("POPULAR", true, "Most popular"),
        cell("RATED", false, "Highest rated"),
        cell("POPULAR", false, "Most popular"),
    )
}

private fun detailFacts(anime: Anime): List<Pair<String, String>> {
    val facts = mutableListOf<Pair<String, String>>()
    anime.format?.let { facts.add("Format" to pretty(it)) }
    anime.episodes?.let { facts.add("Episodes" to it.toString()) }
    anime.duration?.let { facts.add("Episode length" to it.toString() + "m") }
    anime.seasonYear?.let { year ->
        val season = anime.season?.let { pretty(it) + " " } ?: ""
        facts.add("Season" to season + year)
    }
    anime.source?.let { facts.add("Source" to pretty(it)) }
    anime.countryOfOrigin?.let { facts.add("Country" to country(it)) }
    return facts
}

private fun metaLine(anime: Anime): String {
    val parts = mutableListOf<String>()
    anime.format?.let { parts.add(pretty(it)) }
    anime.seasonYear?.let { parts.add(it.toString()) }
    anime.episodes?.let { parts.add(it.toString() + " ep") }
    return if (parts.isEmpty()) "Planned" else parts.joinToString(" \u00B7 ")
}

private fun score(value: Int): String = String.format(Locale.US, "%.1f", value / 10f)

private fun count(value: Int): String =
    if (value >= 1000) (value / 1000).toString() + "K" else value.toString()

private fun verdict(value: Int?): String = when {
    value == null -> "Unranked"
    value >= 85 -> "Excellent"
    value >= 70 -> "Strong"
    value >= 55 -> "Mixed"
    else -> "Weak"
}

private fun pretty(value: String): String {
    val words = value.lowercase().split("_").filter { it.isNotEmpty() }
    return words.joinToString(" ") { word ->
        if (word == "tv") "TV" else word.replaceFirstChar { it.uppercase() }
    }
}

private fun country(code: String): String = when (code.uppercase()) {
    "JP" -> "Japan"
    "KR" -> "South Korea"
    "CN" -> "China"
    "US" -> "United States"
    else -> code.uppercase()
}

private fun cleanDescription(raw: String?): String {
    if (raw.isNullOrBlank()) return "No synopsis has been written for this entry yet."
    return raw
        .replace("<br>", "\n")
        .replace(Regex("<[^>]+>"), "")
        .replace("&quot;", "\"")
        .replace("&amp;", "&")
        .replace("&mdash;", "-")
        .replace("&#039;", "\u0027")
        .trim()
}