package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.data.Anime
import com.example.myapplication.ui.HomeUiState
import com.example.myapplication.ui.HomeViewModel
import com.example.myapplication.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The UI is always dark, so the system bars always need light icons.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    HomeScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Navigation: null means the tabs, a value means that entry is open.
    var selectedAnime by remember { mutableStateOf<Anime?>(null) }
    var tab by rememberSaveable { mutableStateOf(VapourTab.HOME) }

    // Search/sort/filter live up here, so they survive opening a detail screen.
    var query by rememberSaveable { mutableStateOf("") }
    var sortBy by rememberSaveable { mutableStateOf(SortBy.TITLE) }
    var genre by rememberSaveable { mutableStateOf<String?>(null) }

    // The shuffle sheet sits above everything, so it works from either tab.
    var picked by remember { mutableStateOf<Anime?>(null) }
    val list = (state as? HomeUiState.Success)?.anime.orEmpty()

    // The phone back button closes the sheet first, then the detail screen.
    BackHandler(enabled = picked != null || selectedAnime != null) {
        if (picked != null) picked = null else selectedAnime = null
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = selectedAnime,
            transitionSpec = {
                (fadeIn(tween(durationMillis = 220)) +
                    slideInHorizontally(animationSpec = tween(durationMillis = 300)) { it / 10 })
                    .togetherWith(fadeOut(tween(durationMillis = 160)))
            },
            label = "screen",
        ) { detail ->
            if (detail != null) {
                AnimeDetailScreen(
                    anime = detail,
                    onBack = { selectedAnime = null },
                )
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f)) {
                        when (val current = state) {
                            is HomeUiState.Loading -> CenterBox {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator()
                                    Spacer(Modifier.height(16.dp))
                                    Text(
                                        text = "Loading your list",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            is HomeUiState.Error -> CenterBox {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Couldn't load your list.\n" + current.message,
                                        color = MaterialTheme.colorScheme.error,
                                        textAlign = TextAlign.Center,
                                    )
                                    Spacer(Modifier.height(16.dp))
                                    Button(onClick = { viewModel.retry() }) {
                                        Text("Retry")
                                    }
                                }
                            }
                            is HomeUiState.Success -> when (tab) {
                                VapourTab.HOME -> FeedScreen(
                                    all = current.anime,
                                    userName = HomeViewModel.USER_NAME,
                                    onAnimeClick = { selectedAnime = it },
                                )
                                VapourTab.LIBRARY -> BrowseScreen(
                                    all = current.anime,
                                    query = query,
                                    onQueryChange = { query = it },
                                    sortBy = sortBy,
                                    onSortChange = { sortBy = it },
                                    genre = genre,
                                    onGenreChange = { genre = it },
                                    onAnimeClick = { selectedAnime = it },
                                )
                            }
                        }
                    }

                    if (state is HomeUiState.Success) {
                        VapourBottomBar(
                            selected = tab,
                            onSelect = { tab = it },
                            onShuffle = { picked = chooseRandom(list, null) },
                        )
                    }
                }
            }
        }

        picked?.let { choice ->
            AnimePicker(
                anime = choice,
                onShuffle = { picked = chooseRandom(list, choice) },
                onOpen = {
                    picked = null
                    selectedAnime = choice
                },
                onDismiss = { picked = null },
            )
        }
    }
}

/** Keeps the loading and error states centred on screen. */
@Composable
private fun CenterBox(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}