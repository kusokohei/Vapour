package com.example.myapplication.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Fetches the PLANNING list from AniList. Uses OkHttp for the request and the
 * built-in org.json library for parsing, so no extra JSON dependency is needed.
 */
class AnimeRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build(),
) {
    /** Returns every PLANNING entry, with all the user's lists merged into one flat list. */
    suspend fun fetchPlanningList(userName: String): List<Anime> =
        parsePlanningList(fetchRawPlanningList(userName))

    /**
     * Returns the raw GraphQL body. Kept separate from parsing so the body can be
     * cached on disk and replayed through [parsePlanningList] on the next launch.
     */
    suspend fun fetchRawPlanningList(userName: String): String = withContext(Dispatchers.IO) {
        val response = client.newCall(buildRequest(userName)).execute()

        response.use { res ->
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                throw IOException("AniList returned HTTP ${res.code}")
            }
            body
        }
    }

    private fun buildRequest(userName: String): Request {
        // Variables are sent as JSON so the username is safely encoded.
        val variables = JSONObject().put("user", userName)
        val jsonBody = JSONObject()
            .put("query", QUERY)
            .put("variables", variables)
            .toString()

        return Request.Builder()
            .url(URL)
            .post(jsonBody.toRequestBody(JSON))
            .build()
    }

    /** Parses a body from [fetchRawPlanningList]. No IO, so the cache can reuse it. */
    fun parsePlanningList(raw: String): List<Anime> {
        val root = JSONObject(raw)

        // AniList reports problems (bad user name, etc.) in an "errors" array.
        root.optJSONArray("errors")?.optJSONObject(0)?.optString("message")
            ?.takeIf { it.isNotEmpty() }
            ?.let { message -> throw IOException(message) }

        val collection = root.optJSONObject("data")?.optJSONObject("MediaListCollection")
            ?: throw IOException("Unexpected response from AniList")

        val result = mutableListOf<Anime>()
        val lists = collection.optJSONArray("lists")
        if (lists != null) {
            for (i in 0 until lists.length()) {
                val entries = lists.optJSONObject(i)?.optJSONArray("entries") ?: continue
                for (j in 0 until entries.length()) {
                    val media = entries.optJSONObject(j)?.optJSONObject("media") ?: continue
                    result.add(parseMedia(media))
                }
            }
        }
        return result
    }

    private fun parseMedia(media: JSONObject): Anime {
        val title = media.optJSONObject("title")
        val cover = media.optJSONObject("coverImage")
        val genres = mutableListOf<String>()
        media.optJSONArray("genres")?.let { array ->
            for (k in 0 until array.length()) genres.add(array.optString(k))
        }

        return Anime(
            id = media.optInt("id"),
            // Prefer the English title; fall back to romaji, then a placeholder.
            title = nonBlank(title?.optString("english"))
                ?: nonBlank(title?.optString("romaji"))
                ?: "Untitled",
            coverImageUrl = nonBlank(cover?.optString("extraLarge")) ?: nonBlank(cover?.optString("large")),
            coverColor = nonBlank(cover?.optString("color")),
            bannerImage = nonBlank(media.optString("bannerImage")),
            genres = genres,
            averageScore = nullableInt(media, "averageScore"),
            episodes = nullableInt(media, "episodes"),
            format = nonBlank(media.optString("format")),
            seasonYear = nullableInt(media, "seasonYear"),
            description = nonBlank(media.optString("description")),
            popularity = nullableInt(media, "popularity"),
            duration = nullableInt(media, "duration"),
            season = nonBlank(media.optString("season")),
            countryOfOrigin = nonBlank(media.optString("countryOfOrigin")),
            source = nonBlank(media.optString("source")),
            status = nonBlank(media.optString("status")),
        )
    }

    /** org.json returns "" for missing strings and "null" for JSON nulls. Treat both as absent. */
    private fun nonBlank(value: String?): String? =
        value?.takeUnless { it.isBlank() || it == "null" }

    /** Returns null instead of 0 when the field is missing. */
    private fun nullableInt(obj: JSONObject, key: String): Int? =
        if (obj.isNull(key)) null else obj.optInt(key)

    private companion object {
        const val URL = "https://graphql.anilist.co"
        val JSON = "application/json; charset=utf-8".toMediaType()

        // Same shape the project brief asks for.
        const val QUERY = """
            query (${'$'}user: String) {
              MediaListCollection(userName: ${'$'}user, type: ANIME, status: PLANNING) {
                lists {
                  entries {
                    media {
                      id
                      title { romaji english }
                      coverImage { extraLarge large color }
                      bannerImage
                      genres
                      averageScore
                      popularity
                      duration
                      season
                      countryOfOrigin
                      source
                      status
                      episodes
                      format
                      seasonYear
                      description(asHtml: false)
                    }
                  }
                }
              }
            }
        """
    }
}