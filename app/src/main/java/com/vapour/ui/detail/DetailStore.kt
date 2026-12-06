package com.vapour.ui.detail

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.vapour.data.Anime
import com.vapour.data.AnimeRepository
import com.vapour.data.WatchStatus
import kotlinx.coroutines.CancellationException

/**
 * Everything the detail screen needs: the title, its neighbours, and the
 * in-memory watch state the user edits on this page.
 */
class DetailStore(private val animeId: String) {

    val scrollState = LazyListState()

    var anime by mutableStateOf<Anime?>(null)
        private set

    var loading by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    var similar by mutableStateOf<List<Anime>>(emptyList())
        private set

    var similarLoading by mutableStateOf(false)
        private set

    var similarStarted by mutableStateOf(false)
        private set

    var similarError by mutableStateOf(false)
        private set

    private var loaded = false

    suspend fun load() {
        if (loading || loaded) return
        loading = true
        error = null
        try {
            val found = AnimeRepository.byId(animeId)
            if (found == null) {
                error = "That title is no longer on your shelf."
                return
            }
            anime = found
            loaded = true
            loadSimilar(found)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (failure: Throwable) {
            error = failure.message ?: "Could not open this title."
        } finally {
            loading = false
        }
    }

    suspend fun retry() {
        loaded = false
        error = null
        load()
    }

    suspend fun retrySimilar() {
        anime?.let { loadSimilar(it) }
    }

    private suspend fun loadSimilar(target: Anime) {
        if (similarLoading) return
        similarStarted = true
        similarLoading = true
        similarError = false
        try {
            similar = AnimeRepository.similar(target, limit = 10)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (failure: Throwable) {
            similarError = true
        } finally {
            similarLoading = false
        }
    }

    fun selectStatus(next: WatchStatus) {
        val current = anime ?: return
        val episodes = current.episodes.coerceAtLeast(1)
        val progress = when (next) {
            WatchStatus.PLANNED -> 0
            WatchStatus.WATCHING -> when (current.status) {
                WatchStatus.PLANNED -> 1
                WatchStatus.DROPPED -> current.progress.coerceIn(1, episodes)
                WatchStatus.COMPLETED -> 1
                WatchStatus.WATCHING -> current.progress.coerceIn(1, episodes)
            }
            WatchStatus.COMPLETED -> episodes
            WatchStatus.DROPPED ->
                if (current.status == WatchStatus.COMPLETED) {
                    (episodes - 1).coerceAtLeast(1)
                } else {
                    current.progress.coerceIn(1, episodes)
                }
        }
        anime = current.copy(status = next, progress = progress)
    }

    fun stepProgress(delta: Int) {
        val current = anime ?: return
        if (current.status != WatchStatus.WATCHING) return
        val episodes = current.episodes.coerceAtLeast(1)
        val next = (current.progress + delta).coerceIn(1, episodes)
        anime = current.copy(
            progress = next,
            status = if (next >= episodes) WatchStatus.COMPLETED else WatchStatus.WATCHING,
        )
    }

    fun advance() {
        val current = anime ?: return
        val episodes = current.episodes.coerceAtLeast(1)
        val next = when (current.status) {
            WatchStatus.PLANNED -> current.copy(
                status = if (episodes <= 1) WatchStatus.COMPLETED else WatchStatus.WATCHING,
                progress = 1,
            )
            WatchStatus.WATCHING -> {
                val episode = (current.progress + 1).coerceAtMost(episodes)
                current.copy(
                    progress = episode,
                    status = if (episode >= episodes) WatchStatus.COMPLETED else WatchStatus.WATCHING,
                )
            }
            WatchStatus.COMPLETED -> current.copy(status = WatchStatus.WATCHING, progress = 1)
            WatchStatus.DROPPED -> current.copy(
                status = WatchStatus.WATCHING,
                progress = current.progress.coerceIn(1, episodes),
            )
        }
        anime = next
    }
}
