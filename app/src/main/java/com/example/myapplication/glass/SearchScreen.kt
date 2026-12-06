package com.example.myapplication.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.Anime
import kotlinx.coroutines.delay

/**
 * Search runs over the whole list, not the current tab. The query is debounced by
 * cancelling the previous coroutine, and stale results stay on screen at 40% while
 * the next set is being computed, so typing never empties the page.
 */
@Composable
fun SearchScreen(all: List<Anime>, onOpen: (Anime) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var recents by remember { mutableStateOf(listOf<String>()) }
    var results by remember { mutableStateOf(listOf<Anime>()) }
    var loading by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        val term = query.trim()
        if (term.isEmpty()) {
            results = emptyList()
            loading = false
            return@LaunchedEffect
        }
        loading = true
        delay(250)
        results = all
            .filter { it.title.contains(term, ignoreCase = true) }
            .sortedByDescending { it.averageScore ?: 0 }
        loading = false
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val stale = loading && results.isNotEmpty()

    AppBackdrop(AnimePalette.Neutral) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(112.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Gap.screen,
                end = Gap.screen,
                top = topInset + Gap.screen,
                bottom = 108.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(Gap.grid),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Text("Search", style = Type.screenTitle, color = Ink.TextPrimary)
                    Spacer(Modifier.height(16.dp))
                    SearchField(
                        value = query,
                        focused = focused,
                        onFocusChange = { focused = it },
                        onValueChange = { query = it },
                        onClear = { query = "" },
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = when {
                            query.isBlank() -> all.size.toString() + " titles in your list"
                            stale -> "Searching"
                            else -> results.size.toString() + " matches"
                        },
                        style = Type.caption,
                        color = Ink.TextMuted,
                    )
                }
            }
            if (query.isBlank() && recents.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Text("Recent", style = Type.overline, color = Ink.TextMuted)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(recents) { term ->
                                PillChip(label = term, onClick = { query = term })
                            }
                        }
                    }
                }
            }

            if (loading && results.isEmpty()) {
                items(6, key = { "skeleton-" + it }) { SearchSkeleton() }
            }

            items(results, key = { it.id }, contentType = { "poster" }) { anime ->
                Box(Modifier.graphicsLayer { alpha = if (stale) 0.4f else 1f }) {
                    PosterCard(
                        title = anime.title,
                        imageUrl = anime.coverImageUrl,
                        score = anime.averageScore?.let { String.format(java.util.Locale.US, "%.1f", it / 10f) },
                        width = null,
                        onClick = {
                            recents = (listOf(query.trim()) + recents).distinct().take(6)
                            onOpen(anime)
                        },
                    )
                }
            }

            if (!loading && query.isNotBlank() && results.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    GlassCard(palette = AnimePalette.Neutral) {
                        Text(
                            text = "Nothing matches \"" + query.trim() + "\".",
                            style = Type.body,
                            color = Ink.TextSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    value: String,
    focused: Boolean,
    onFocusChange: (Boolean) -> Unit,
    onValueChange: (String) -> Unit,
    onClear: () -> Unit,
) {
    val border by animateColorAsState(
        targetValue = if (focused) Ink.BorderBright else Ink.BorderDim,
        animationSpec = tween(Motion.state),
        label = "searchFocus",
    )

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = Type.body.copy(color = Ink.TextPrimary),
        cursorBrush = SolidColor(Ink.Accent),
        modifier = Modifier.fillMaxWidth().onFocusChanged { onFocusChange(it.isFocused) },
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(Ink.ChipFill)
                    .border(1.dp, border, CircleShape)
                    .padding(start = 20.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text("Search anime", style = Type.body, color = Ink.TextMuted)
                    }
                    inner()
                }
                if (value.isNotEmpty()) {
                    Text(
                        text = "Clear",
                        style = Type.caption,
                        color = Ink.TextMuted,
                        modifier = Modifier.clickable(onClick = onClear),
                    )
                }
            }
        },
    )
}

@Composable
private fun SearchSkeleton() {
    Box(Modifier.fillMaxWidth().height(168.dp).clip(ImageShape).background(Ink.ChipFill))
}