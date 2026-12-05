package com.example.myapplication

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.myapplication.data.Anime
import com.example.myapplication.ui.theme.Shape2
import com.example.myapplication.ui.theme.ShimmerBox
import com.example.myapplication.ui.theme.Space
import com.example.myapplication.ui.theme.VapourBackground

/** A named row of covers, the unit the home feed is built from. */
private data class Shelf(val title: String, val items: List<Anime>)

/**
 * Home: a featured cover, then shelves of covers. Everything is derived from the
 * planning list, so a shelf is never empty and never needs another request.
 */
@Composable
fun FeedScreen(
    all: List<Anime>,
    userName: String,
    onAnimeClick: (Anime) -> Unit,
    modifier: Modifier = Modifier,
) {
    val featured = remember(all) {
        all.filter { it.averageScore != null }
            .sortedWith(compareByDescending<Anime> { it.averageScore }.thenByDescending { it.seasonYear ?: 0 })
            .firstOrNull()
            ?: all.firstOrNull()
    }

    val shelves = remember(all) { buildShelves(all) }

    Box(modifier = modifier.fillMaxSize()) {
        // Ambient backdrop: the featured cover, blurred, tinting the top of
        // the page. It is the entry's own art, so the colour always belongs.
        featured?.let { hero ->
            AsyncImage(
                model = hero.bannerImage ?: hero.coverImageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .alpha(0.30f)
                    .blur(56.dp),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                VapourBackground.copy(alpha = 0.10f),
                                VapourBackground.copy(alpha = 0.90f),
                                VapourBackground,
                            ),
                        ),
                    ),
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 108.dp),
        ) {
        item {
            Header(userName = userName, total = all.size)
        }

        featured?.let { hero ->
            item {
                HeroCard(
                    anime = hero,
                    onClick = { onAnimeClick(hero) },
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = Space.page, vertical = Space.md),
                )
            }
        }

        items(shelves.size) { index ->
            val shelf = shelves[index]
            ShelfRow(
                shelf = shelf,
                onAnimeClick = onAnimeClick,
                modifier = Modifier
                    .animateItem()
                    .padding(bottom = Space.lg),
            )
        }
        }
    }
}

@Composable
private fun Header(userName: String, total: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Space.page, end = Space.page, top = Space.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Vapour",
                style = MaterialTheme.typography.displaySmall,
            )
            Text(
                text = total.toString() + " planned  -  @" + userName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The top pick: full-bleed cover, gradient, title over it. */
@Composable
private fun HeroCard(
    anime: Anime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = remember(anime.coverColor) { parseCoverColor(anime.coverColor) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .clip(Shape2.card)
            .background(accent)
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = anime.bannerImage ?: anime.coverImageUrl,
            contentDescription = anime.title,
            contentScale = ContentScale.Crop,
            placeholder = ColorPainter(accent),
            error = ColorPainter(accent),
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.25f to Color.Transparent,
                        1f to VapourBackground.copy(alpha = 0.95f),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(Space.lg),
        ) {
            Text(
                text = "TOP PICK",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(Space.xs))
            Text(
                text = anime.title,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Space.xs))
            Text(
                text = animeSubtitle(anime),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        anime.averageScore?.let { score ->
            Text(
                text = animeScore(score),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(Space.md)
                    .clip(Shape2.pill)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = Space.sm, vertical = Space.xs),
            )
        }
    }
}

@Composable
private fun ShelfRow(
    shelf: Shelf,
    onAnimeClick: (Anime) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = shelf.title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = Space.page, end = Space.page, bottom = Space.sm),
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = Space.page),
            horizontalArrangement = Arrangement.spacedBy(Space.md),
        ) {
            items(shelf.items) { item ->
                ShelfCell(
                    anime = item,
                    onClick = { onAnimeClick(item) },
                )
            }
        }
    }
}

@Composable
private fun ShelfCell(anime: Anime, onClick: () -> Unit) {
    val accent = remember(anime.coverColor) { parseCoverColor(anime.coverColor) }

    Column(
        modifier = Modifier
            .width(124.dp)
            .clickable(onClick = onClick),
    ) {
        Box {
            AsyncImage(
                model = anime.coverImageUrl,
                contentDescription = anime.title,
                contentScale = ContentScale.Crop,
                placeholder = ColorPainter(accent),
                error = ColorPainter(accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .clip(Shape2.poster)
                    .background(accent),
            )

            anime.averageScore?.let { score ->
                Text(
                    text = animeScore(score),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(Space.xs)
                        .clip(Shape2.pill)
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = Space.xs, vertical = 1.dp),
                )
            }
        }

        Spacer(Modifier.height(Space.xs))

        Text(
            text = anime.title,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Three shelves that are always meaningful: best, newest, and a genre. */
private fun buildShelves(all: List<Anime>): List<Shelf> {
    val shelves = mutableListOf<Shelf>()

    val topRated = all.filter { it.averageScore != null }
        .sortedByDescending { it.averageScore }
        .take(14)
    if (topRated.isNotEmpty()) shelves.add(Shelf("Top rated", topRated))

    val newest = all.filter { it.seasonYear != null }
        .sortedWith(compareByDescending<Anime> { it.seasonYear }.thenByDescending { it.averageScore ?: 0 })
        .take(14)
    if (newest.isNotEmpty()) shelves.add(Shelf("Newest", newest))

    // The genre the list leans on most, so the shelf is never a one-off oddity.
    val genre = all.flatMap { it.genres }
        .groupingBy { it }
        .eachCount()
        .maxByOrNull { it.value }
        ?.key
    if (genre != null) {
        val picks = all.filter { it.genres.contains(genre) }
            .sortedByDescending { it.averageScore ?: 0 }
            .take(14)
        if (picks.isNotEmpty()) shelves.add(Shelf(genre, picks))
    }

    return shelves
}

/**
 * The shape of the feed, drawn in shimmer: header, hero, then two shelves. It
 * keeps the first launch from feeling like a blank screen with a spinner on it.
 */
@Composable
fun FeedSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(Space.page),
    ) {
        Box(modifier = Modifier.fillMaxWidth(0.42f)) {
            ShimmerBox(height = 34.dp, corner = Shape2.inner)
        }
        Spacer(Modifier.height(Space.sm))
        Box(modifier = Modifier.fillMaxWidth(0.30f)) {
            ShimmerBox(height = 12.dp, corner = Shape2.inner)
        }

        Spacer(Modifier.height(Space.lg))

        ShimmerBox(height = 210.dp)

        repeat(2) {
            Spacer(Modifier.height(Space.lg))
            Box(modifier = Modifier.fillMaxWidth(0.28f)) {
                ShimmerBox(height = 16.dp, corner = Shape2.inner)
            }
            Spacer(Modifier.height(Space.md))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                repeat(3) {
                    Box(modifier = Modifier.weight(1f)) {
                        ShimmerBox(height = 128.dp, corner = Shape2.poster)
                    }
                }
            }
        }
    }
}