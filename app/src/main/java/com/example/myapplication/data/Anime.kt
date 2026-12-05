package com.example.myapplication.data

/**
 * One anime from the user's AniList PLANNING list.
 * Only the fields we actually use are kept.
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
)