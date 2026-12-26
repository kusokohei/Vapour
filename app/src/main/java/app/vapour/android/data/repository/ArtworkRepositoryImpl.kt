package app.vapour.android.data.repository

import android.util.Log
import androidx.room.withTransaction
import app.vapour.android.core.AppError
import app.vapour.android.core.AppResult
import app.vapour.android.core.ProviderException
import app.vapour.android.core.appCall
import app.vapour.android.data.local.VapourDatabase
import app.vapour.android.data.local.dao.AnimeDao
import app.vapour.android.data.local.dao.CachedArtworkDao
import app.vapour.android.data.local.mapper.toDomain
import app.vapour.android.data.local.mapper.toEntity
import app.vapour.android.data.local.mapper.toSelection
import app.vapour.android.domain.artwork.ArtworkKind
import app.vapour.android.domain.artwork.ArtworkPolicy
import app.vapour.android.domain.artwork.ArtworkResolver
import app.vapour.android.domain.artwork.ResolvedArtwork
import app.vapour.android.domain.repository.ArtworkRepository
import app.vapour.android.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ArtworkRepositoryImpl @Inject constructor(
    private val database: VapourDatabase,
    private val animeDao: AnimeDao,
    private val cachedArtworkDao: CachedArtworkDao,
    private val preferencesRepository: PreferencesRepository,
    private val resolver: ArtworkResolver,
) : ArtworkRepository {

    override suspend fun resolve(animeId: Long, forceRefresh: Boolean): AppResult<ResolvedArtwork> = appCall {
        if (!forceRefresh) {
            val cached = cachedArtworkDao.getForAnime(animeId)
            val poster = cached.firstOrNull {
                it.kind == ArtworkKind.POSTER && it.isSelected && ArtworkPolicy.isValidImageUrl(it.url)
            }?.toSelection()
            val banner = cached.firstOrNull {
                it.kind == ArtworkKind.BANNER && it.isSelected && ArtworkPolicy.isValidImageUrl(it.url)
            }?.toSelection()
            if (poster != null) {
                return@appCall ResolvedArtwork(
                    animeId = animeId,
                    poster = poster,
                    banner = banner,
                    alternatives = cached.filter { it.kind == ArtworkKind.ALTERNATIVE }.map { it.toSelection() },
                    resolvedAt = cached.maxOfOrNull { it.lastCheckedAt } ?: 0L,
                )
            }
        }

        val anime = animeDao.getById(animeId)?.toDomain()
            ?: throw ProviderException(AppError.NotFound(detail = "Anime $animeId not found for artwork"))
        val prefs = preferencesRepository.get()
        val now = System.currentTimeMillis()

        val resolved = resolver.resolve(
            anime = anime,
            highQualityOnly = prefs.highQualityArtworkOnly,
            providerPriority = prefs.providerPriority,
            now = now,
        )

        Log.d(
            TAG,
            "Resolved artwork for id=$animeId: poster=${resolved.poster?.sourceLabel}",
        )

        val entities = buildList {
            resolved.poster?.let { add(it.toEntity(animeId, selected = true, verified = false, now = now)) }
            resolved.banner?.let { add(it.toEntity(animeId, selected = true, verified = false, now = now)) }
            resolved.alternatives.forEach { add(it.toEntity(animeId, selected = false, verified = false, now = now)) }
        }
        database.withTransaction {
            cachedArtworkDao.deleteForAnime(animeId)
            if (entities.isNotEmpty()) {
                cachedArtworkDao.upsertAll(entities)
            }
        }
        resolved
    }

    override fun observeArtwork(animeId: Long): Flow<ResolvedArtwork?> =
        cachedArtworkDao.observeForAnime(animeId).map { entries ->
            val poster = entries.firstOrNull {
                it.kind == ArtworkKind.POSTER && it.isSelected && ArtworkPolicy.isValidImageUrl(it.url)
            }?.toSelection()
            val banner = entries.firstOrNull {
                it.kind == ArtworkKind.BANNER && it.isSelected && ArtworkPolicy.isValidImageUrl(it.url)
            }?.toSelection()
            if (poster == null && banner == null) return@map null
            ResolvedArtwork(
                animeId = animeId,
                poster = poster,
                banner = banner,
                alternatives = entries.filter { it.kind == ArtworkKind.ALTERNATIVE }.map { it.toSelection() },
                resolvedAt = entries.maxOfOrNull { it.lastCheckedAt } ?: 0L,
            )
        }

    override suspend fun invalidate(animeId: Long) {
        cachedArtworkDao.deleteForAnime(animeId)
    }

    companion object {
        private const val TAG = "ArtworkRepository"
    }
}
