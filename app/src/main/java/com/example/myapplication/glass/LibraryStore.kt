package com.example.myapplication.glass

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.myapplication.data.Anime

/**
 * Holds the library screen state: tab, query, sort, filters and the pages loaded so
 * far. Paging is hand-rolled; [generation] invalidates in-flight requests so a fast
 * tab switch can never append rows from the previous filter.
 */
class LibraryStore {

    var status by mutableStateOf(WatchStatus.PLANNED)
    var query by mutableStateOf("")
    var sort by mutableStateOf(LibrarySort.TITLE)
    var filters by mutableStateOf(LibraryFilters())

    var grid by mutableStateOf(true)

    var items by mutableStateOf<List<Anime>>(emptyList())
    var total by mutableStateOf(0)
    var hasMore by mutableStateOf(false)

    var loading by mutableStateOf(false)
    var loadingMore by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    private var generation = 0

    val isEmpty: Boolean get() = !loading && items.isEmpty()

    fun count(status: WatchStatus): Int = AnimeStore.count(status)

    fun applyFilters(next: LibraryFilters) {
        filters = next
    }

    /** First page for the current tab, query, sort and filters. */
    suspend fun refresh() {
        generation++
        val mine = generation

        loading = true
        error = null

        runCatching {
            AnimeStore.page(
                status = status,
                offset = 0,
                query = query,
                sort = sort,
                filters = filters,
            )
        }.onSuccess { page ->
            if (mine != generation) return@onSuccess
            items = page.items
            total = page.total
            hasMore = page.hasMore
        }.onFailure { failure ->
            if (mine != generation) return@onFailure
            error = failure.message ?: "Something went wrong."
        }

        if (mine == generation) loading = false
    }

    /** Appends the next page. Safe to call repeatedly while a load is in flight. */
    suspend fun loadMore() {
        if (loading || loadingMore || !hasMore) return

        val mine = generation
        loadingMore = true

        runCatching {
            AnimeStore.page(
                status = status,
                offset = items.size,
                query = query,
                sort = sort,
                filters = filters,
            )
        }.onSuccess { page ->
            if (mine != generation) return@onSuccess
            // Guard against a duplicate page arriving after a fast scroll back and forth.
            val known = items.mapTo(HashSet()) { it.id }
            items = items + page.items.filterNot { it.id in known }
            total = page.total
            hasMore = page.hasMore
        }.onFailure { failure ->
            if (mine != generation) return@onFailure
            error = failure.message ?: "Something went wrong."
        }

        if (mine == generation) loadingMore = false
    }
}