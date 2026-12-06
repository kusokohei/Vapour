package com.example.myapplication.glass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.Anime
import java.util.Locale

/** Home: the greeting, one featured cover, then two shelves. */
@Composable
fun HomeScreen(
    all: List<Anime>,
    userName: String,
    onOpen: (Anime) -> Unit,
    onShuffle: () -> Unit,
) {
    val topRated = all
        .filter { it.averageScore != null }
        .sortedByDescending { it.averageScore }
    val newest = all.sortedWith(compareByDescending<Anime> { it.seasonYear ?: 0 }.thenByDescending { it.id })
    val pick = topRated.firstOrNull() ?: all.firstOrNull()

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Backdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Gap.screen),
        ) {
            Spacer(Modifier.height(topInset + Gap.screen))

            Reveal(0) {
                Column {
                    Text("Vapour", style = Type.sectionTitle.copy(fontSize = 28.sp), color = Ink.TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = all.size.toString() + " planned \u00B7 @" + userName,
                        style = Type.meta,
                        color = Ink.TextSecondary,
                    )
                }
            }

            Spacer(Modifier.height(Gap.between))

            if (pick != null) {
                Reveal(1) {
                    TopPickCard(
                        overline = "TOP PICK",
                        title = pick.title,
                        meta = metaOf(pick),
                        score = pick.averageScore?.let { oneDecimal(it) },
                        imageUrl = pick.bannerImage ?: pick.coverImageUrl,
                        onClick = { onOpen(pick) },
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            Reveal(2) {
                Column {
                    Text("Top rated", style = Type.sectionTitle, color = Ink.TextPrimary)
                    Spacer(Modifier.height(12.dp))
                    Shelf(topRated.take(14), onOpen)
                }
            }

            Spacer(Modifier.height(28.dp))

            Reveal(3) {
                Column {
                    Text("Newest", style = Type.sectionTitle, color = Ink.TextPrimary)
                    Spacer(Modifier.height(12.dp))
                    Shelf(newest.take(14), onOpen)
                }
            }

            Spacer(Modifier.height(96.dp))
        }
    }
}

@Composable
private fun Shelf(list: List<Anime>, onOpen: (Anime) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(end = 4.dp),
    ) {
        items(list, key = { it.id }) { anime ->
            PosterCard(
                title = anime.title,
                imageUrl = anime.coverImageUrl,
                score = anime.averageScore?.let { oneDecimal(it) },
                onClick = { onOpen(anime) },
            )
        }
    }
}

private fun metaOf(anime: Anime): String {
    val parts = mutableListOf<String>()
    anime.format?.let { parts.add(if (it == "TV") "TV" else it.lowercase().replaceFirstChar { c -> c.uppercase() }) }
    anime.seasonYear?.let { parts.add(it.toString()) }
    return if (parts.isEmpty()) "Planned" else parts.joinToString(" \u00B7 ")
}

private fun oneDecimal(value: Int): String = String.format(Locale.US, "%.1f", value / 10f)