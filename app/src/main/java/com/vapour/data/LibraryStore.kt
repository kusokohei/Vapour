package com.vapour.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException

data class LibraryQuery(
    val sort: AnimeSort = AnimeSort.RECENT,
    val query: String = "",
    val filters: LibraryFilters = LibraryFilters(),
)

/**
 * Hand-written library state. Each tab owns its page list, offset and loading
 * flags, so switching tabs keeps both data and (in the screen) scroll position.
 * The store never launches work itself; the screen's effects own cancellation.
 */
class LibraryStore(
    private val repository: AnimeRepository = AnimeRepository,
) {

    var sort by mutableStateOf(AnimeSort.RECENT)
        private set
    var query by mutableStateOf("")
        private set
    var filters by mutableStateOf(LibraryFilters())
        private set

    val tabs: Map<WatchStatus, LibraryTab> = WatchStatus.entries.associateWith { status ->
        LibraryTab(status, repository)
    }

    val queryKey: LibraryQuery get() = LibraryQuery(sort, query.trim(), filters)

    fun tab(status: WatchStatus): LibraryTab = tabs.getValue(status)

    fun updateSort(value: AnimeSort) {
        if (sort != value) sort = value
    }

    fun updateQuery(value: String) {
        if (query != value) query = value
    }

    fun updateFilters(value: LibraryFilters) {
        if (filters != value) filters = value
    }

    fun resetFilters() {
        if (!filters.isEmpty) filters = LibraryFilters()
    }

    fun count(status: WatchStatus): Int = repository.count(status, query, filters)

    fun count(status: WatchStatus, candidateFilters: LibraryFilters): Int =
        repository.count(status, query, candidateFilters)

    fun activeFilterCount(): Int =
        filters.genres.size + filters.formats.size + filters.years.size
}

class LibraryTab internal constructor(
    val status: WatchStatus,
    private val repository: AnimeRepository,
) {

    companion object {
        const val PAGE_SIZE = 30
    }

    val items = mutableStateListOf<Anime>()

    /** Titles whose poster palette has already been requested by the screen. */
    val prefetchedPalettes: MutableSet<String> = mutableSetOf()

    var total by mutableStateOf(0)
        private set
    var loading by mutableStateOf(false)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var endReached by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var moreError by mutableStateOf(false)
        private set

    var activeQuery: LibraryQuery? = null
        private set

    /** True after a successful first page for [activeQuery], including an empty result. */
    var hasLoaded by mutableStateOf(false)
        private set

    private var generation = 0

    val isEmpty: Boolean get() = items.isEmpty()
    val initialLoading: Boolean get() = loading && items.isEmpty()
    val refreshing: Boolean get() = loading && items.isNotEmpty()
    val canLoadMore: Boolean get() = !loading && !loadingMore && !endReached && items.isNotEmpty()

    suspend fun load(query: LibraryQuery, force: Boolean = false) {
        if (!force && activeQuery == query && hasLoaded) return
        if (!force && loading && activeQuery == query) return

        val changed = activeQuery != query
        if (changed) {
            // Keep the previous page visible while the new one resolves; the
            // screen dims it with a slim progress line instead of flashing a
            // full skeleton for every keystroke.
            endReached = false
            moreError = false
        }
        activeQuery = query
        loading = true
        loadingMore = false
        hasLoaded = false
        error = null

        val token = ++generation
        try {
            val page = repository.page(
                status = status,
                offset = 0,
                limit = PAGE_SIZE,
                query = query.query,
                sort = query.sort,
                filters = query.filters,
            )
            if (token != generation) return
            items.clear()
            items.addAll(page.items)
            total = page.total
            endReached = items.size >= page.total
            moreError = false
            error = null
            hasLoaded = true
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (failure: Throwable) {
            if (token == generation) {
                error = failure.message ?: "Could not reach the library."
            }
        } finally {
            if (token == generation) loading = false
        }
    }

    suspend fun retry() {
        val query = activeQuery ?: return
        load(query, force = true)
    }

    suspend fun loadMore() {
        val query = activeQuery ?: return
        if (loading || loadingMore || endReached) return

        val token = generation
        loadingMore = true
        moreError = false
        try {
            val page = repository.page(
                status = status,
                offset = items.size,
                limit = PAGE_SIZE,
                query = query.query,
                sort = query.sort,
                filters = query.filters,
            )
            if (token != generation) return
            val known = items.mapTo(HashSet(items.size)) { it.id }
            items.addAll(page.items.filter { it.id !in known })
            total = page.total
            endReached = items.size >= page.total || page.items.isEmpty()
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (failure: Throwable) {
            if (token == generation) moreError = true
        } finally {
            if (token == generation) loadingMore = false
        }
    }
}