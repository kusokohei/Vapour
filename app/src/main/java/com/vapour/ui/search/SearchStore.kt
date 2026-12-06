package com.vapour.ui.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.vapour.data.Anime
import com.vapour.data.AnimeRepository
import com.vapour.data.AnimeSort
import com.vapour.data.WatchStatus
import kotlinx.coroutines.CancellationException

/**
 * Search keeps recent queries in memory for the session, debounces through
 * the screen effect, and guards against a slow old result overwriting a new one.
 */
class SearchStore(
    private val repository: AnimeRepository = AnimeRepository,
) {

    var query by mutableStateOf("")
        private set
    var results by mutableStateOf<List<Anime>>(emptyList())
        private set
    var searchedQuery by mutableStateOf("")
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    var trending by mutableStateOf<List<Anime>>(emptyList())
        private set
    var trendingLoading by mutableStateOf(false)
        private set
    var trendingStarted by mutableStateOf(false)
        private set

    var recent by mutableStateOf<List<String>>(emptyList())
        private set

    private var trendingLoaded = false
    private var generation = 0

    fun updateQuery(value: String) {
        if (query != value) query = value
    }

    fun rememberQuery(value: String) {
        val term = value.trim()
        if (term.isEmpty()) return
        recent = (listOf(term) + recent.filterNot { it.equals(term, ignoreCase = true) })
            .take(6)
    }

    fun clearRecent() {
        if (recent.isNotEmpty()) recent = emptyList()
    }

    fun clearResults() {
        generation += 1
        results = emptyList()
        searchedQuery = ""
        loading = false
        error = null
    }

    suspend fun runSearch(term: String) {
        val token = ++generation
        loading = true
        error = null
        results = emptyList()
        searchedQuery = ""
        try {
            val found = repository.search(term, limit = 60)
            if (token != generation) return
            results = found
            searchedQuery = term
            rememberQuery(term)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (failure: Throwable) {
            if (token == generation) {
                error = failure.message ?: "Search is unavailable right now."
                searchedQuery = term
            }
        } finally {
            if (token == generation) loading = false
        }
    }

    suspend fun loadTrending() {
        if (trendingLoaded || trendingLoading) return
        trendingStarted = true
        trendingLoading = true
        try {
            trending = repository.page(
                status = WatchStatus.PLANNED,
                offset = 0,
                limit = 8,
                sort = AnimeSort.POPULARITY,
            ).items
            trendingLoaded = true
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Throwable) {
            // Trending is a nice-to-have; the search field still works offline.
        } finally {
            trendingLoading = false
        }
    }
}
