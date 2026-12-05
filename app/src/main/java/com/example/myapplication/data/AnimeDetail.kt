package com.example.myapplication.data

/**
 * The heavy metadata for one anime: facts that would be expensive to request for
 * 205 entries at once. Fetched only when a detail screen opens, and cached per ID.
 */
data class AnimeDetail(
    val rankings: List<Ranking>,
    val tags: List<Tag>,
    val studios: List<String>,
)

/** One AniList ranking, e.g. "#132 highest rated of all time". */
data class Ranking(
    val rank: Int,
    val type: String,     // RATED / POPULAR
    val allTime: Boolean,
    val season: String?,
    val year: Int?,
)

/** A community tag with its popularity 0-100. Spoiler tags are dropped while parsing. */
data class Tag(
    val name: String,
    val rank: Int,
)