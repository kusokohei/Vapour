package com.vapour.data

import kotlinx.coroutines.delay

enum class AnimeSort(val label: String) {
    TITLE("Title"),
    SCORE("Score"),
    POPULARITY("Popularity"),
    RECENT("Recently added"),
}

data class LibraryFilters(
    val genres: Set<String> = emptySet(),
    val formats: Set<String> = emptySet(),
    val years: Set<Int> = emptySet(),
) {
    val isEmpty: Boolean
        get() = genres.isEmpty() && formats.isEmpty() && years.isEmpty()

    fun matches(anime: Anime): Boolean {
        if (genres.isNotEmpty() && anime.genres.none { it in genres }) return false
        if (formats.isNotEmpty() && anime.format !in formats) return false
        if (years.isNotEmpty() && anime.year !in years) return false
        return true
    }
}

data class Page(
    val items: List<Anime>,
    val total: Int,
) {
    val hasMore: Boolean get() = items.size < total
}

object AnimeRepository {

    private const val PAGE_DELAY_MS = 700L

    private val all: List<Anime> = DemoData.animes

    private val sortedGenres: List<String> = all.flatMap { it.genres }.distinct().sorted()
    private val sortedFormats: List<String> = all.map { it.format }.distinct().sorted()
    private val sortedYears: List<Int> = all.map { it.year }.distinct().sortedDescending()

    fun availableGenres(): List<String> = sortedGenres
    fun availableFormats(): List<String> = sortedFormats
    fun availableYears(): List<Int> = sortedYears

    suspend fun page(
        status: WatchStatus,
        offset: Int,
        limit: Int,
        query: String = "",
        sort: AnimeSort = AnimeSort.RECENT,
        filters: LibraryFilters = LibraryFilters(),
    ): Page {
        delay(PAGE_DELAY_MS)
        val filtered = filtered(status, query, filters)
        val ordered = sorted(filtered, sort)
        val from = offset.coerceIn(0, ordered.size)
        val to = (from + limit.coerceAtLeast(0)).coerceAtMost(ordered.size)
        return Page(items = ordered.subList(from, to), total = ordered.size)
    }

    suspend fun byId(id: String): Anime? {
        delay(180)
        return all.firstOrNull { it.id == id }
    }

    /**
     * Cross-status search used by the Search tab. Titles whose name starts with
     * the term rank above plain mentions, then scores break the tie.
     */
    suspend fun search(term: String, limit: Int = 60): List<Anime> {
        delay(650)
        val query = term.trim()
        if (query.isEmpty()) return emptyList()
        return all.asSequence()
            .filter { it.matches(query) }
            .sortedWith(
                compareByDescending<Anime> { it.title.startsWith(query, ignoreCase = true) }
                    .thenByDescending { it.title.contains(query, ignoreCase = true) }
                    .thenByDescending { it.score }
                    .thenBy { it.title },
            )
            .take(limit.coerceAtLeast(0))
            .toList()
    }

    fun byIdNow(id: String): Anime? = all.firstOrNull { it.id == id }

    /** Five curated top picks for the home spotlight, one per lead genre where possible. */
    suspend fun featured(): List<Anime> {
        delay(650)
        val ordered = all.asSequence()
            .filter { it.status != WatchStatus.DROPPED }
            .sortedWith(compareByDescending<Anime> { it.score }.thenByDescending { it.members })
            .toList()

        val picks = ArrayList<Anime>(5)
        for (anime in ordered) {
            if (picks.size == 5) break
            if (picks.none { it.primaryGenre == anime.primaryGenre }) picks += anime
        }
        if (picks.size < 5) {
            for (anime in ordered) {
                if (picks.size == 5) break
                if (picks.none { it.id == anime.id }) picks += anime
            }
        }
        return picks
    }

    suspend fun similar(anime: Anime, limit: Int): List<Anime> {
        delay(450)
        val genre = anime.primaryGenre
        return all.asSequence()
            .filter { it.id != anime.id && genre in it.genres }
            .sortedWith(compareByDescending<Anime> { it.score }.thenBy { it.title })
            .take(limit)
            .toList()
    }

    /** Synchronous count for segment badges and the filter sheet. */
    fun count(
        status: WatchStatus,
        query: String = "",
        filters: LibraryFilters = LibraryFilters(),
    ): Int = filtered(status, query, filters).size

    fun totalFor(status: WatchStatus): Int = all.count { it.status == status }

    private fun filtered(
        status: WatchStatus,
        query: String,
        filters: LibraryFilters,
    ): List<Anime> {
        val term = query.trim()
        return all.filter { anime ->
            anime.status == status &&
                filters.matches(anime) &&
                (term.isEmpty() || anime.matches(term))
        }
    }

    private fun Anime.matches(term: String): Boolean =
        title.contains(term, ignoreCase = true) ||
            genres.any { it.contains(term, ignoreCase = true) } ||
            studios.any { it.contains(term, ignoreCase = true) }

    private fun sorted(items: List<Anime>, sort: AnimeSort): List<Anime> = when (sort) {
        AnimeSort.TITLE -> items.sortedWith { first, second ->
            val byTitle = first.title.compareTo(second.title, ignoreCase = true)
            if (byTitle != 0) byTitle else first.id.compareTo(second.id)
        }
        AnimeSort.SCORE -> items.sortedWith(compareByDescending<Anime> { it.score }.thenBy { it.title })
        AnimeSort.POPULARITY -> items.sortedWith(compareByDescending<Anime> { it.members }.thenBy { it.title })
        AnimeSort.RECENT -> items.sortedWith(compareByDescending<Anime> { it.addedAt }.thenBy { it.id })
    }
}