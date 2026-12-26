package app.vapour.android.domain.repository

import app.vapour.android.core.AppResult
import app.vapour.android.domain.model.ConflictResolution
import app.vapour.android.domain.model.Provider
import app.vapour.android.domain.model.SyncConflict
import app.vapour.android.domain.model.SyncOutcome
import app.vapour.android.domain.model.SyncRecord
import app.vapour.android.domain.model.SyncTrigger
import kotlinx.coroutines.flow.Flow

interface SyncRepository {
    fun observeHistory(provider: Provider?): Flow<List<SyncRecord>>
    fun observeConflicts(unresolvedOnly: Boolean): Flow<List<SyncConflict>>
    suspend fun getUnresolvedConflict(conflictId: Long): SyncConflict?

    /**
     * Imports and synchronizes the connected provider, or every connected provider in preference
     * order when [provider] is null. Manual sync is never destructive without the configured policy.
     */
    suspend fun sync(provider: Provider? = null, trigger: SyncTrigger = SyncTrigger.MANUAL): AppResult<SyncOutcome>
    suspend fun resolveConflict(conflictId: Long, resolution: ConflictResolution): AppResult<Unit>
}

interface ArtworkRepository {
    suspend fun resolve(animeId: Long, forceRefresh: Boolean = false): AppResult<app.vapour.android.domain.artwork.ResolvedArtwork>
    fun observeArtwork(animeId: Long): Flow<app.vapour.android.domain.artwork.ResolvedArtwork?>
    suspend fun invalidate(animeId: Long)
}

interface PreferencesRepository {
    val preferences: Flow<app.vapour.android.domain.model.UserPreferences>
    suspend fun get(): app.vapour.android.domain.model.UserPreferences
    suspend fun update(transform: (app.vapour.android.domain.model.UserPreferences) -> app.vapour.android.domain.model.UserPreferences): AppResult<app.vapour.android.domain.model.UserPreferences>
}