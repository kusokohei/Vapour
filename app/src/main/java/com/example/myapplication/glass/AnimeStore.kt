package com.example.myapplication.glass

import android.content.Context
import com.example.myapplication.data.Anime
import kotlinx.coroutines.delay

/** The four library tabs. Only PLANNED is populated by the live list today. */
enum class WatchStatus(val label: String) {
    PLANNED("Planned"),
    WATCHING("Watching"),
    COMPLETED("Completed"),
    DROPPED("Dropped"),
}

enum class LibrarySort(val label: String) {
    TITLE("Title"),
    SCORE("Score"),
    POPULARITY("Popularity"),
    ADDED("Recently added"),
}

/** Everything the filter sheet can narrow by. An empty set means "any". */
data class LibraryFilters(
    val genres: Set<String> = emptySet(),
    val formats: Set<String> = emptySet(),
    val years: Set<Int> = emptySet(),
) {
    val isEmpty: Boolean get() = genres.isEmpty() && formats.isEmpty() && years.isEmpty()
}

data class Page(val items: List<Anime>, val total: Int, val hasMore: Boolean)

/**
 * A hand-written repository over the list AniList already gave us. Paging, sorting,
 * filtering and search all run here, with a deliberate delay so loading states are
 * exercised rather than skipped on a fast connection.
 */
object AnimeStore {

    private var all: List<Anime> = emptyList()
    private val statuses = HashMap<Int, WatchStatus>()

    const val PAGE_SIZE = 30

    fun install(list: List<Anime>) {
        all = list
    }

    val size: Int get() = all.size

    fun statusOf(id: Int): WatchStatus = statuses[id] ?: WatchStatus.PLANNED

    fun setStatus(id: Int, status: WatchStatus) {
        statuses[id] = status
    }

    fun count(status: WatchStatus): Int =
        all.count { statusOf(it.id) == status }

    fun genres(): List<String> = all.flatMap { it.genres }.distinct().sorted()

    fun formats(): List<String> =
        all.mapNotNull { it.format }.distinct().sorted()

    fun years(): List<Int> = all.mapNotNull { it.seasonYear }.distinct().sortedDescending()

    suspend fun page(
        status: WatchStatus,
        offset: Int,
        limit: Int = PAGE_SIZE,
        query: String = "",
        sort: LibrarySort = LibrarySort.TITLE,
        filters: LibraryFilters = LibraryFilters(),
    ): Page {
        delay(700)

        val filtered = all.filter { anime ->
            statusOf(anime.id) == status &&
                (query.isBlank() || anime.title.contains(query, ignoreCase = true)) &&
                (filters.genres.isEmpty() || anime.genres.any { it in filters.genres }) &&
                (filters.formats.isEmpty() || (anime.format != null && anime.format in filters.formats)) &&
                (filters.years.isEmpty() || (anime.seasonYear != null && anime.seasonYear in filters.years))
        }

        val sorted = when (sort) {
            LibrarySort.TITLE -> filtered.sortedBy { it.title.lowercase() }
            LibrarySort.SCORE -> filtered.sortedByDescending { it.averageScore ?: 0 }
            LibrarySort.POPULARITY -> filtered.sortedByDescending { it.popularity ?: 0 }
            LibrarySort.ADDED -> filtered.sortedByDescending { it.id }
        }

        val slice = sorted.drop(offset).take(limit)
        return Page(
            items = slice,
            total = sorted.size,
            hasMore = offset + slice.size < sorted.size,
        )
    }

    /** Immediate count for the filter sheet; no delay, no coroutine. */
    fun countMatching(status: WatchStatus, query: String, filters: LibraryFilters): Int =
        all.count { anime ->
            statusOf(anime.id) == status &&
                (query.isBlank() || anime.title.contains(query, ignoreCase = true)) &&
                (filters.genres.isEmpty() || anime.genres.any { it in filters.genres }) &&
                (filters.formats.isEmpty() || (anime.format != null && anime.format in filters.formats)) &&
                (filters.years.isEmpty() || (anime.seasonYear != null && anime.seasonYear in filters.years))
        }

    suspend fun byId(id: Int): Anime? = all.firstOrNull { it.id == id }

    /** Five covers for the spotlight, best scored first and requiring a wide image. */
    suspend fun featured(): List<Anime> {
        delay(300)
        return all
            .filter { it.bannerImage != null }
            .sortedByDescending { it.averageScore ?: 0 }
            .take(5)
    }

    /** Same dominant genre, scored, never the anime you are already looking at. */
    suspend fun similar(anime: Anime, limit: Int = 8): List<Anime> {
        val genre = anime.genres.firstOrNull() ?: return emptyList()
        return all
            .filter { it.id != anime.id && it.genres.contains(genre) }
            .sortedByDescending { it.averageScore ?: 0 }
            .take(limit)
    }

    /**
     * Warms the palette cache for the page after the one on screen. Runs sequentially
     * so extraction cannot starve the scroll on a slow device.
     */
    suspend fun prefetchPalettes(context: Context, items: List<Anime>) {
        items.forEach { anime ->
            PaletteExtractor.of(context, anime.id.toString(), anime.coverImageUrl)
        }
    }
}