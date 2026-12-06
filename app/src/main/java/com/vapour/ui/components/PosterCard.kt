package com.vapour.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vapour.data.Anime
import com.vapour.data.LocalAnimePalette
import com.vapour.data.WatchStatus
import com.vapour.theme.ImageShape
import com.vapour.theme.TextMuted
import com.vapour.theme.TextPrimary
import com.vapour.theme.TextSecondary
import com.vapour.theme.TileFill
import com.vapour.theme.TileShape
import com.vapour.theme.VapourText

/**
 * A poster tile. Titles are given two lines and a fixed minLines so a rail
 * of cards keeps one baseline instead of stair-stepping.
 */
@Composable
fun PosterCard(
    anime: Anime,
    modifier: Modifier = Modifier,
    showStatus: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.then(
            if (onClick != null) {
                Modifier.clickable(role = Role.Button, onClick = onClick)
            } else {
                Modifier
            },
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(ImageShape)
                .background(TileFill),
        ) {
            VapourImage(
                url = anime.imageUrl,
                widthPx = 400,
                heightPx = 600,
                contentDescription = anime.title,
                modifier = Modifier.fillMaxSize(),
            )
            ScorePill(
                score = anime.score,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
            )
            if (showStatus) {
                StatusBadge(
                    status = anime.status,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = anime.title,
            style = VapourText.chip,
            color = TextPrimary,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${anime.format} · ${anime.year}",
            style = VapourText.caption,
            color = TextMuted,
            maxLines = 1,
        )
        if (anime.status == WatchStatus.WATCHING) {
            Spacer(Modifier.height(8.dp))
            ProgressTrack(fraction = anime.progressFraction)
        }
    }
}

/**
 * The one-row version used by the library list mode and search results.
 * The poster stays 2:3 and the text column owns the remaining width.
 */
@Composable
fun AnimeListRow(
    anime: Anime,
    modifier: Modifier = Modifier,
    showStatus: Boolean = false,
    showProgress: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val palette = LocalAnimePalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glass(palette, TileShape)
            .innerTopHighlight(TileShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VapourImage(
            url = anime.imageUrl,
            widthPx = 400,
            heightPx = 600,
            contentDescription = anime.title,
            modifier = Modifier
                .width(64.dp)
                .height(96.dp)
                .clip(ImageShape),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = anime.title,
                style = VapourText.chip,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = anime.shortMeta(),
                style = VapourText.caption,
                color = TextMuted,
                maxLines = 1,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = anime.genres.take(2).joinToString(" · "),
                style = VapourText.caption,
                color = TextSecondary,
                maxLines = 1,
            )
            if (showProgress) {
                Spacer(Modifier.height(8.dp))
                ProgressTrack(fraction = anime.progressFraction)
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            ScorePill(score = anime.score)
            if (showStatus) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = anime.status.title().uppercase(),
                    style = VapourText.overline,
                    color = if (anime.status == WatchStatus.WATCHING) palette.accent else TextMuted,
                    maxLines = 1,
                )
            }
        }
    }
}
