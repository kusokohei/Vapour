package app.vapour.android.ui.screens.plan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.vapour.android.core.AppResult
import app.vapour.android.core.runSuspendCatching
import app.vapour.android.core.userMessage
import app.vapour.android.data.local.datastore.KeyValueStore
import app.vapour.android.domain.model.ActivityItem
import app.vapour.android.domain.model.LibraryItem
import app.vapour.android.domain.model.LibraryQuery
import app.vapour.android.domain.model.Provider
import app.vapour.android.domain.model.SyncTrigger
import app.vapour.android.domain.model.TrackingStatus
import app.vapour.android.domain.plan.BacklogRow
import app.vapour.android.domain.plan.PlanPick
import app.vapour.android.domain.plan.PlanPickKind
import app.vapour.android.domain.plan.PlanStateCodec
import app.vapour.android.domain.plan.WatchPlan
import app.vapour.android.domain.plan.WatchPlanEngine
import app.vapour.android.domain.repository.LibraryRepository
import app.vapour.android.domain.usecase.SyncProviderUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class PlanUiState(
    val isLoading: Boolean = true,
    val plan: WatchPlan = WatchPlan(),
    val isSyncing: Boolean = false,
    val message: String? = null,
    val messageIsError: Boolean = false,
    val busyAnimeIds: Set<Long> = emptySet(),
)

/**
 * Watch Plan state. The backlog and daily picks are derived on device from the local library
 * (which is where an AniList Planning list lands after sync). Writes go through LibraryRepository
 * so watching or dropping a title also syncs back to the connected provider.
 */
@HiltViewModel
class PlanViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val syncProvider: SyncProviderUseCase,
    private val keyValueStore: KeyValueStore,
) : ViewModel() {

    private val zone: ZoneId = ZoneId.systemDefault()
    private val _uiState = MutableStateFlow(PlanUiState())
    val uiState: StateFlow<PlanUiState> = _uiState.asStateFlow()

    private var library: List<LibraryItem> = emptyList()
    private var activity: List<ActivityItem> = emptyList()
    private var libraryLoaded = false
    private var activityLoaded = false
    private var prefsLoaded = false
    private var dailyGoal = WatchPlanEngine.DEFAULT_DAILY_GOAL
    private var skippedTodayIds: Set<Long> = emptySet()
    private var dismissedDropIds: Set<Long> = emptySet()
    private var skippedDate: LocalDate = LocalDate.now(zone)
    private var message: String? = null
    private var messageIsError = false
    private var isSyncing = false
    private var busyAnimeIds: Set<Long> = emptySet()

    init {
        viewModelScope.launch {
            dailyGoal = WatchPlanEngine.normalizeGoal(
                runSuspendCatching { keyValueStore.get(PlanStateCodec.KEY_DAILY_GOAL) }
                    .getOrNull()?.trim()?.toIntOrNull() ?: WatchPlanEngine.DEFAULT_DAILY_GOAL,
            )
            dismissedDropIds = PlanStateCodec.decodeIds(
                runSuspendCatching { keyValueStore.get(PlanStateCodec.KEY_DISMISSED_DROP_IDS) }.getOrNull(),
            )
            skippedDate = LocalDate.now(zone)
            val storedDate = runSuspendCatching {
                keyValueStore.get(PlanStateCodec.KEY_SKIPPED_DATE)
            }.getOrNull()
            skippedTodayIds = if (storedDate == skippedDate.toString()) {
                PlanStateCodec.decodeIds(
                    runSuspendCatching { keyValueStore.get(PlanStateCodec.KEY_SKIPPED_IDS) }.getOrNull(),
                )
            } else {
                emptySet()
            }
            prefsLoaded = true
            recompute()
        }
        viewModelScope.launch {
            libraryRepository.observeLibrary(LibraryQuery()).collect { items ->
                library = items
                libraryLoaded = true
                recompute()
            }
        }
        viewModelScope.launch {
            libraryRepository.observeRecentActivity(limit = ACTIVITY_LIMIT).collect { items ->
                activity = items
                activityLoaded = true
                recompute()
            }
        }
    }

    fun setDailyGoal(goal: Int) {
        val normalized = WatchPlanEngine.normalizeGoal(goal)
        if (normalized == dailyGoal) return
        dailyGoal = normalized
        recompute()
        viewModelScope.launch {
            runSuspendCatching {
                keyValueStore.put(PlanStateCodec.KEY_DAILY_GOAL, normalized.toString())
            }
        }
    }

    fun watchNext(pick: PlanPick) {
        val animeId = pick.item.anime.id
        if (animeId in busyAnimeIds) return
        busyAnimeIds = busyAnimeIds + animeId
        recompute()
        viewModelScope.launch {
            val result = if (pick.kind == PlanPickKind.START) {
                when (val statusResult = libraryRepository.updateStatus(animeId, TrackingStatus.WATCHING)) {
                    is AppResult.Success -> libraryRepository.incrementEpisode(animeId)
                    is AppResult.Failure -> statusResult
                }
            } else {
                libraryRepository.incrementEpisode(animeId)
            }
            when (result) {
                is AppResult.Success -> {
                    message = "Logged EP ${result.data.currentEpisode} of ${pick.item.anime.preferredTitle}."
                    messageIsError = false
                }
                is AppResult.Failure -> {
                    message = result.error.userMessage()
                    messageIsError = true
                }
            }
            busyAnimeIds = busyAnimeIds - animeId
            recompute()
        }
    }

    fun watchBacklog(row: BacklogRow) {
        watchNext(
            PlanPick(
                item = row.item,
                kind = PlanPickKind.START,
                nextEpisode = row.item.entry.currentEpisode + 1,
                remainingEpisodes = row.remainingEpisodes,
                reason = row.priorityReason,
                estimatedMinutes = WatchPlanEngine.episodeMinutes(row.item.anime),
            ),
        )
    }

    fun skipToday(animeId: Long) {
        if (animeId in skippedTodayIds) return
        val today = LocalDate.now(zone)
        skippedDate = today
        skippedTodayIds = skippedTodayIds + animeId
        recompute()
        persistSkipped(today, skippedTodayIds)
    }

    fun dropAnime(animeId: Long) {
        if (animeId in busyAnimeIds) return
        busyAnimeIds = busyAnimeIds + animeId
        message = null
        recompute()
        viewModelScope.launch {
            val title = library.firstOrNull { it.anime.id == animeId }?.anime?.preferredTitle ?: "Title"
            when (val result = libraryRepository.updateStatus(animeId, TrackingStatus.DROPPED)) {
                is AppResult.Success -> {
                    message = "Dropped $title. Backlog is lighter."
                    messageIsError = false
                }
                is AppResult.Failure -> {
                    message = result.error.userMessage()
                    messageIsError = true
                }
            }
            busyAnimeIds = busyAnimeIds - animeId
            recompute()
        }
    }

    fun keepDropCandidate(animeId: Long) {
        if (animeId in dismissedDropIds) return
        dismissedDropIds = dismissedDropIds + animeId
        recompute()
        viewModelScope.launch {
            val snapshot = dismissedDropIds
            runSuspendCatching {
                keyValueStore.put(PlanStateCodec.KEY_DISMISSED_DROP_IDS, PlanStateCodec.encodeIds(snapshot))
            }
        }
    }

    fun syncAniList() {
        if (isSyncing) return
        isSyncing = true
        message = null
        messageIsError = false
        recompute()
        viewModelScope.launch {
            when (val res = syncProvider(Provider.ANILIST, SyncTrigger.MANUAL)) {
                is AppResult.Success -> {
                    val results = res.data.results
                    message = when {
                        res.data.cancelled -> "AniList sync was cancelled."
                        results.isEmpty() -> "No connected AniList account. Connect one in Settings first."
                        else -> results.joinToString("\n") {
                            "${it.provider.displayName}: ${it.record.message}"
                        }
                    }
                    messageIsError = results.isEmpty()
                }
                is AppResult.Failure -> {
                    message = res.error.userMessage()
                    messageIsError = true
                }
            }
            isSyncing = false
            recompute()
        }
    }

    fun dismissMessage() {
        message = null
        messageIsError = false
        recompute()
    }

    private fun persistSkipped(date: LocalDate, ids: Set<Long>) {
        viewModelScope.launch {
            runSuspendCatching {
                keyValueStore.put(PlanStateCodec.KEY_SKIPPED_DATE, date.toString())
                keyValueStore.put(PlanStateCodec.KEY_SKIPPED_IDS, PlanStateCodec.encodeIds(ids))
            }
        }
    }

    private fun recompute() {
        if (!prefsLoaded || !libraryLoaded || !activityLoaded) {
            _uiState.value = PlanUiState(
                isLoading = true,
                plan = _uiState.value.plan,
                isSyncing = isSyncing,
                message = message,
                messageIsError = messageIsError,
                busyAnimeIds = busyAnimeIds,
            )
            return
        }
        val today = LocalDate.now(zone)
        if (skippedDate != today) {
            skippedDate = today
            if (skippedTodayIds.isNotEmpty()) {
                skippedTodayIds = emptySet()
                persistSkipped(today, emptySet())
            }
        }
        val (todayStart, tomorrowStart) = WatchPlanEngine.dayBounds(today, zone)
        val plan = WatchPlanEngine.build(
            library = library,
            activity = activity,
            dailyGoal = dailyGoal,
            skippedTodayIds = skippedTodayIds,
            dismissedDropIds = dismissedDropIds,
            todayStartMillis = todayStart,
            tomorrowStartMillis = tomorrowStart,
        )
        _uiState.value = PlanUiState(
            isLoading = false,
            plan = plan,
            isSyncing = isSyncing,
            message = message,
            messageIsError = messageIsError,
            busyAnimeIds = busyAnimeIds,
        )
    }

    private companion object {
        const val ACTIVITY_LIMIT = 400
    }
}
