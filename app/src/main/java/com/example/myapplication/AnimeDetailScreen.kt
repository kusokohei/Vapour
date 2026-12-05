package com.example.myapplication

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.myapplication.data.Anime

@Composable
fun AnimeDetailScreen(
    anime: Anime,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The anime's own colour, used behind the header and as a bar under the title.
    val accent = parseCoverColor(anime.coverColor)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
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

            // Floating back arrow, dark so it stays visible on bright banners.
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

        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = anime.title,
                style = MaterialTheme.typography.headlineSmall,
            )

            Spacer(Modifier.height(10.dp))

            // Thin accent bar so the detail screen echoes the poster colour.
            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = 3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent),
            )

            val score = anime.averageScore?.let { "$it / 100" }
            val facts = factsLine(anime)
            if (score != null || facts.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (score != null) {
                        Text(
                            text = score,
                            style = MaterialTheme.typography.titleSmall,
                            // A near-black cover colour would vanish on black, so fall back to amber.
                            color = if (accent.luminance() < 0.35f) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                accent
                            },
                        )
                    }
                    if (facts.isNotEmpty()) {
                        Text(
                            text = facts,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (anime.genres.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = anime.genres.joinToString(" \u00B7 "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val description = cleanDescription(anime.description)
            if (description.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** "12 episodes <sep> 2024 <sep> TV", skipping anything AniList left empty. */
private fun factsLine(anime: Anime): String {
    val parts = mutableListOf<String>()
    anime.episodes?.let { parts.add(if (it == 1) "1 episode" else "$it episodes") }
    anime.seasonYear?.let { parts.add(it.toString()) }
    anime.format?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
    return parts.joinToString(" \u00B7 ")
}

/** AniList keeps <br> tags even with asHtml=false, so turn them into real newlines. */
private fun cleanDescription(raw: String?): String =
    raw?.replace(Regex("<br\\s*/?>"), "\n")?.trim().orEmpty()