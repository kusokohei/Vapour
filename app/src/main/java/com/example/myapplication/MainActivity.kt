package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.data.Anime
import com.example.myapplication.glass.AppBottomBar
import com.example.myapplication.glass.SearchScreen
import com.example.myapplication.glass.AppTheme
import com.example.myapplication.glass.Backdrop
import com.example.myapplication.glass.CardShape
import com.example.myapplication.glass.DetailScreen
import com.example.myapplication.glass.Gap
import com.example.myapplication.glass.GlassCard
import com.example.myapplication.glass.HomeScreen
import com.example.myapplication.glass.ImageShape
import com.example.myapplication.glass.Ink
import com.example.myapplication.glass.LibraryScreen
import com.example.myapplication.glass.ShuffleSheet
import com.example.myapplication.glass.TileShape
import com.example.myapplication.glass.Type
import com.example.myapplication.glass.chooseRandom
import com.example.myapplication.ui.HomeUiState
import com.example.myapplication.ui.HomeViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Always dark, so the system bars keep light icons over transparent glass.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            AppTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot(viewModel: HomeViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var open by remember { mutableStateOf<Anime?>(null) }
    var tab by rememberSaveable { mutableStateOf(0) }
    var picked by remember { mutableStateOf<Anime?>(null) }
    var genre by remember { mutableStateOf("") }

    val list = (state as? HomeUiState.Success)?.anime.orEmpty()

    // Back closes the shuffled sheet first, then the detail page.
    BackHandler(enabled = picked != null || open != null) {
        if (picked != null) picked = null else open = null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Crossfade(
            targetState = open,
            animationSpec = tween(durationMillis = 220),
            label = "route",
        ) { detail ->
            if (detail != null) {
                DetailScreen(anime = detail, onBack = { open = null })
            } else {
                Tabs(
                    state = state,
                    tab = tab,
                    genre = genre,
                    onTab = { tab = it },
                    onOpen = { open = it },
                    onShuffle = { picked = chooseRandom(list, null) },
                    onRetry = { viewModel.retry() },
                    onGenre = { name ->
                        genre = name
                        tab = 1
                    },
                )
            }
        }

        picked?.let { choice ->
            ShuffleSheet(
                anime = choice,
                onAgain = { picked = chooseRandom(list, choice) },
                onOpen = {
                    picked = null
                    open = choice
                },
                onDismiss = { picked = null },
            )
        }
    }
}

/** Both tabs share one bottom bar, so the bar never fades during navigation. */
@Composable
private fun Tabs(
    state: HomeUiState,
    tab: Int,
    genre: String,
    onTab: (Int) -> Unit,
    onOpen: (Anime) -> Unit,
    onShuffle: () -> Unit,
    onRetry: () -> Unit,
    onGenre: (String) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        when (state) {
            is HomeUiState.Loading -> LoadingState()
            is HomeUiState.Error -> ErrorState(state.message, onRetry)
            is HomeUiState.Success -> if (tab == 0) {
                HomeScreen(
                    all = state.anime,
                    userName = HomeViewModel.USER_NAME,
                    onOpen = onOpen,
                    onShuffle = onShuffle,
                    onGenre = onGenre,
                )
            } else if (tab == 1) {
                LibraryScreen(initialQuery = genre, onOpen = onOpen)
            } else {
                SearchScreen(all = state.anime, onOpen = onOpen)
            }
        }

        if (state is HomeUiState.Success) {
            AppBottomBar(
                selected = tab,
                onSelect = onTab,
                onShuffle = onShuffle,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

/** Three pulsing plates in the shape of the home page while the list loads. */
@Composable
private fun LoadingState() {
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 900), RepeatMode.Reverse),
        label = "pulseAlpha",
    )

    Backdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 96.dp, start = Gap.screen, end = Gap.screen),
            verticalArrangement = Arrangement.spacedBy(Gap.between),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.45f)
                    .height(28.dp)
                    .clip(TileShape)
                    .background(Ink.TileFill)
                    .graphicsLayer { alpha = pulse },
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(CardShape)
                    .background(Ink.TileFill)
                    .graphicsLayer { alpha = pulse },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .width(104.dp)
                            .aspectRatio(2f / 3f)
                            .clip(ImageShape)
                            .background(Ink.TileFill)
                            .graphicsLayer { alpha = pulse },
                    )
                }
            }
        }
    }
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit) {
    Backdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            GlassCard {
                Text("Couldn't load your list.", style = Type.value, color = Ink.TextPrimary)
                Spacer(Modifier.height(8.dp))
                Text(message, style = Type.body, color = Ink.TextSecondary)
                Spacer(Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Ink.Warm)
                        .clickable(onClick = onRetry)
                        .padding(horizontal = 28.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Retry",
                        style = Type.chip.copy(fontWeight = FontWeight.SemiBold),
                        color = Ink.OnWarm,
                    )
                }
            }
        }
    }
}