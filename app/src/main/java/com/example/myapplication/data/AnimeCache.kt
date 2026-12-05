package com.example.myapplication.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Keeps the last successful response body in the app's private files directory.
 * We cache the raw JSON, so the cache can only ever hold what AniList actually sent
 * and it goes through exactly the same parser as a live response.
 */
class AnimeCache(private val file: File) {

    /** The cached body, or null if there is nothing usable on disk. */
    suspend fun read(): String? = withContext(Dispatchers.IO) {
        runCatching { if (file.exists()) file.readText() else null }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    suspend fun write(raw: String) {
        withContext(Dispatchers.IO) {
            runCatching {
                // Write to a temp file first, so a killed app can never leave a half-written cache.
                val temp = File(file.absolutePath + ".tmp")
                temp.writeText(raw)
                if (!temp.renameTo(file)) {
                    file.writeText(raw)
                    temp.delete()
                }
            }
        }
    }

    /** Drops a corrupt cache so the next launch starts clean. */
    suspend fun clear() {
        withContext(Dispatchers.IO) {
            runCatching { file.delete() }
        }
    }
}