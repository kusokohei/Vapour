package com.vapour.data

enum class WatchStatus { PLANNED, WATCHING, COMPLETED, DROPPED }

data class Rank(
    val place: String,
    val rated: Boolean,
    val popular: Boolean,
    val scope: String,
)

data class Tag(
    val name: String,
    val percent: Int,
)

data class Anime(
    val id: String,
    val title: String,
    val imageUrl: String,
    val heroUrl: String,
    val format: String,
    val year: Int,
    val episodes: Int,
    val episodeLength: String,
    val season: String,
    val source: String,
    val country: String,
    val score: Double,
    val scoreLabel: String,
    val popularity: String,
    val members: Int,
    val ranks: List<Rank>,
    val synopsis: String,
    val genres: List<String>,
    val tags: List<Tag>,
    val studios: List<String>,
    val status: WatchStatus,
    val progress: Int,
    val addedAt: Long,
) {
    val primaryGenre: String get() = genres.firstOrNull() ?: "Drama"
    val progressFraction: Float
        get() = if (episodes <= 0) 0f else (progress.toFloat() / episodes).coerceIn(0f, 1f)
}