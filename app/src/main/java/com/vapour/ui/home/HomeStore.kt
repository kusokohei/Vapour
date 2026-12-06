package com.vapour.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.vapour.data.Anime
import com.vapour.data.AnimeRepository
import com.vapour.data.AnimeSort
import com.vapour.data.LibraryFilters
import com.vapour.data.WatchStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/**
 * Home loads its five feeds in parallel and keeps them for the process, so
 * returning from another tab is instant. The screen owns the coroutine.
 */
class HomeStore(
    private val repository: AnimeRepository = AnimeRepository,
) {

    var featured by mutableStateOf<List<Anime>>(emptyList())
        private set
    var continueWatching by mutableStateOf<List<Anime>>(emptyList())
        private set
    var newest by mutableStateOf<List<Anime>>(emptyList())
        private set
    var topRated by mutableStateOf<List<Anime>>(emptyList())
        private set
    var because by mutableStateOf<List<Anime>>(emptyList())
        private set

    var seasonYear by mutableStateOf(2026)
        private set
    var becauseGenre by mutableStateOf("Fantasy")
        private set

    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    val plannedCount: Int = repository.totalFor(WatchStatus.PLANNED)
    val watchingCount: Int = repository.totalFor(WatchStatus.WATCHING)

    var hasLoaded by mutableStateOf(false)
        private set

    suspend fun load() {
        if (loading || hasLoaded) return
        loading = true
        error = null
        try {
            coroutineScope {
                val featuredCall = async { repository.featured() }
                val watchingCall = async {
                    repository.page(
                        status = WatchStatus.WATCHING,
                        offset = 0,
                        limit = 12,
                        sort = AnimeSort.RECENT,
                    )
                }

                val year = repository.availableYears().maxOrNull() ?: 2026
                val genre = listOf("Fantasy", "Sci-Fi", "Drama", "Mystery", "Slice of Life")
                    .firstOrNull { candidate ->
                        repository.count(
                            status = WatchStatus.PLANNED,
                            filters = LibraryFilters(genres = setOf(candidate)),
                        ) >= 8
                    } ?: "Fantasy"

                val newestCall = async {
                    repository.page(
                        status = WatchStatus.PLANNED,
                        offset = 0,
                        limit = 8,
                        sort = AnimeSort.RECENT,
                        filters = LibraryFilters(years = setOf(year)),
                    )
                }
                val topCall = async {
                    repository.page(
                        status = WatchStatus.PLANNED,
                        offset = 0,
                        limit = 10,
                        sort = AnimeSort.SCORE,
                    )
                }
                val becauseCall = async {
                    repository.page(
                        status = WatchStatus.PLANNED,
                        offset = 0,
                        limit = 12,
                        sort = AnimeSort.SCORE,
                        filters = LibraryFilters(genres = setOf(genre)),
                    )
                }

                val featuredPage = featuredCall.await()
                val watchingPage = watchingCall.await()
                val newestPage = newestCall.await()
                val topPage = topCall.await()
                val becausePage = becauseCall.await()

                val repeated = buildSet {
                    addAll(newestPage.items.map { it.id })
                    addAll(topPage.items.map { it.id })
                    addAll(featuredPage.map { it.id })
                }
                featured = featuredPage
                continueWatching = watchingPage.items
                newest = newestPage.items
                topRated = topPage.items
                because = becausePage.items
                    .filterNot { it.id in repeated }
                    .take(8)
                seasonYear = year
                becauseGenre = genre
            }
            hasLoaded = true
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (failure: Throwable) {
            error = failure.message ?: "Could not reach your collection."
        } finally {
            loading = false
        }
    }

    suspend fun retry() {
        hasLoaded = false
        load()
    }
}
