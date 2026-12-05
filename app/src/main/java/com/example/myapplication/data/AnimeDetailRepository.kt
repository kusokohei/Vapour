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
 * Fetches rankings, tags and studios for a single anime.
 * Deliberately separate from [AnimeRepository]: a slow or failed detail request must
 * never affect the list of 205 entries.
 */
class AnimeDetailRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build(),
) {

    suspend fun fetchRaw(mediaId: Int): String = withContext(Dispatchers.IO) {
        val variables = JSONObject().put("id", mediaId)
        val jsonBody = JSONObject()
            .put("query", QUERY)
            .put("variables", variables)
            .toString()

        val request = Request.Builder()
            .url(URL)
            .post(jsonBody.toRequestBody(JSON))
            .build()

        client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("AniList returned HTTP ${response.code}")
            }
            text
        }
    }

    fun parse(raw: String): AnimeDetail {
        val root = JSONObject(raw)

        root.optJSONArray("errors")?.optJSONObject(0)?.optString("message")
            ?.takeIf { it.isNotEmpty() }
            ?.let { message -> throw IOException(message) }

        val media = root.optJSONObject("data")?.optJSONObject("Media")
            ?: throw IOException("Unexpected response from AniList")

        return AnimeDetail(
            rankings = parseRankings(media),
            tags = parseTags(media),
            studios = parseStudios(media),
        )
    }

    private fun parseRankings(media: JSONObject): List<Ranking> {
        val array = media.optJSONArray("rankings") ?: return emptyList()
        val result = mutableListOf<Ranking>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            result.add(
                Ranking(
                    rank = item.optInt("rank"),
                    type = item.optString("type"),
                    allTime = item.optBoolean("allTime"),
                    season = nonBlank(item.optString("season")),
                    year = if (item.isNull("year")) null else item.optInt("year"),
                )
            )
        }
        return result
    }

    private fun parseTags(media: JSONObject): List<Tag> {
        val array = media.optJSONArray("tags") ?: return emptyList()
        val result = mutableListOf<Tag>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            // Spoiler tags are meaningless on a planning list, so skip them entirely.
            if (item.optBoolean("isGeneralSpoiler") || item.optBoolean("isMediaSpoiler")) continue
            val name = nonBlank(item.optString("name")) ?: continue
            result.add(Tag(name = name, rank = item.optInt("rank")))
        }
        return result.sortedByDescending { it.rank }
    }

    private fun parseStudios(media: JSONObject): List<String> {
        val nodes = media.optJSONObject("studios")?.optJSONArray("nodes") ?: return emptyList()
        val result = mutableListOf<String>()
        for (i in 0 until nodes.length()) {
            nonBlank(nodes.optJSONObject(i)?.optString("name"))?.let { result.add(it) }
        }
        return result
    }

    /** org.json returns "" for missing strings and "null" for JSON nulls. Treat both as absent. */
    private fun nonBlank(value: String?): String? =
        value?.takeUnless { it.isBlank() || it == "null" }

    private companion object {
        const val URL = "https://graphql.anilist.co"
        val JSON = "application/json; charset=utf-8".toMediaType()

        const val QUERY = """
            query (${'$'}id: Int) {
              Media(id: ${'$'}id, type: ANIME) {
                rankings {
                  rank
                  type
                  allTime
                  season
                  year
                }
                tags {
                  name
                  rank
                  isGeneralSpoiler
                  isMediaSpoiler
                }
                studios {
                  nodes {
                    name
                  }
                }
              }
            }
        """
    }
}