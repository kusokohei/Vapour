package com.vapour.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.vapour.data.Anime
import com.vapour.data.AnimePalette
import com.vapour.data.AnimeSort
import com.vapour.data.LibraryFilters
import com.vapour.data.LibraryStore
import com.vapour.data.PaletteExtractor
import com.vapour.data.WatchStatus
import com.vapour.theme.BgBottom
import com.vapour.ui.components.AppBackdrop
import com.vapour.ui.components.VapourBottomBar
import com.vapour.ui.home.HomeScreen
import com.vapour.ui.home.HomeStore
import com.vapour.ui.library.LibraryScreen
import com.vapour.ui.search.SearchScreen
import com.vapour.ui.search.SearchStore

/**
 * The app shell: a hand-written tab host, the palette pipeline that recolours
 * the entire backdrop, and the persistent stores each screen reads from.
 */
@Composable
fun AppRoot() {
    val context = LocalContext.current
    val libraryStore = remember { LibraryStore() }
    val homeStore = remember { HomeStore() }
    val searchStore = remember { SearchStore() }
    val holder = rememberSaveableStateHolder()

    var tabName by rememberSaveable { mutableStateOf(AppTab.HOME.name) }
    var libraryStatusName by rememberSaveable { mutableStateOf(WatchStatus.PLANNED.name) }
    val tab = AppTab.entries.firstOrNull { it.name == tabName } ?: AppTab.HOME
    val libraryStatus = WatchStatus.entries
        .firstOrNull { it.name == libraryStatusName } ?: WatchStatus.PLANNED

    var paletteTarget by remember { mutableStateOf<Anime?>(null) }
    var palette by remember { mutableStateOf(AnimePalette.Neutral) }

    LaunchedEffect(paletteTarget?.id) {
        val target = paletteTarget ?: return@LaunchedEffect
        val cached = PaletteExtractor.cached(target.id)
        if (cached != null) {
            palette = cached
            return@LaunchedEffect
        }
        palette = PaletteExtractor.fallback(target.id)
        palette = PaletteExtractor.of(context, target.id, target.imageUrl)
    }

    val openLibrary: (WatchStatus, AnimeSort, LibraryFilters) -> Unit = { status, sort, filters ->
        libraryStore.updateQuery("")
        libraryStore.updateSort(sort)
        libraryStore.updateFilters(filters)
        libraryStatusName = status.name
        tabName = AppTab.LIBRARY.name
    }

    BackHandler(enabled = tab != AppTab.HOME) {
        tabName = AppTab.HOME.name
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgBottom),
    ) {
        AppBackdrop(
            palette = palette,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars),
                ) {
                    holder.SaveableStateProvider(tab.name) {
                        when (tab) {
                            AppTab.HOME -> HomeScreen(
                                store = homeStore,
                                onSearch = { tabName = AppTab.SEARCH.name },
                                onBrowse = openLibrary,
                                onPaletteRequest = { paletteTarget = it },
                            )
                            AppTab.LIBRARY -> LibraryScreen(
                                status = libraryStatus,
                                store = libraryStore,
                                onStatusChange = { libraryStatusName = it.name },
                                onPaletteRequest = { paletteTarget = it },
                            )
                            AppTab.SEARCH -> SearchScreen(
                                store = searchStore,
                                onPaletteRequest = { paletteTarget = it },
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars),
                ) {
                    // Let scrolling content fade out behind the floating bar.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        BgBottom.copy(alpha = 0.55f),
                                        BgBottom.copy(alpha = 0.92f),
                                    ),
                                ),
                            ),
                    )
                    VapourBottomBar(
                        selected = tab,
                        onSelect = { next -> tabName = next.name },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
    }
}
