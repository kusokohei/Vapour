package com.example.myapplication.data

/**
 * One anime from the user's AniList PLANNING list.
 * Only the fields we actually use are kept.
 *
 * The metadata block at the end is nullable on purpose: caches written before these
 * fields existed simply parse them as null, instead of failing to read.
 */
data class Anime(
    val id: Int,
    val title: String,        // English title, or romaji if English is missing
    val coverImageUrl: String?,
    val coverColor: String?,  // Hex colour like "#e4a15d", from coverImage.color
    val bannerImage: String?,
    val genres: List<String>,
    val averageScore: Int?,
    val episodes: Int?,
    val format: String?,
    val seasonYear: Int?,
    val description: String?,
    // --- Extra metadata for the stat sheet on the detail screen ---
    val popularity: Int? = null,
    val duration: Int? = null,      // minutes
    val season: String? = null,     // WINTER / SPRING / SUMMER / FALL
    val countryOfOrigin: String? = null, // "JP", "CN", ...
    val source: String? = null,     // MANGA, LIGHT_NOVEL, ORIGINAL, ...
    val status: String? = null,     // FINISHED, RELEASING, ...
)