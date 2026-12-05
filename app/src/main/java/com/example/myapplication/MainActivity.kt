package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
        enableEdgeToEdge()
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

    // Simple navigation: null means "show the grid", a value means "show that anime".
    var selectedAnime by remember { mutableStateOf<Anime?>(null) }

    // Search/sort/filter live up here, so they survive opening a detail screen.
    var query by rememberSaveable { mutableStateOf("") }
    var sortBy by rememberSaveable { mutableStateOf(SortBy.TITLE) }
    var genre by rememberSaveable { mutableStateOf<String?>(null) }

    val detail = selectedAnime

    if (detail != null) {
        // The phone back button returns to the grid instead of closing the app.
        BackHandler { selectedAnime = null }
        AnimeDetailScreen(
            anime = detail,
            onBack = { selectedAnime = null },
            modifier = modifier,
        )
    } else {
        when (val current = state) {
            is HomeUiState.Loading -> CenterBox(modifier) { CircularProgressIndicator() }
            is HomeUiState.Error -> CenterBox(modifier) {
                Text(
                    text = "Couldn't load your list.\n${current.message}",
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
            is HomeUiState.Success -> BrowseScreen(
                all = current.anime,
                query = query,
                onQueryChange = { query = it },
                sortBy = sortBy,
                onSortChange = { sortBy = it },
                genre = genre,
                onGenreChange = { genre = it },
                onAnimeClick = { selectedAnime = it },
                modifier = modifier,
            )
        }
    }
}

/** Keeps the loading and error states centred on screen. */
@Composable
private fun CenterBox(modifier: Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}