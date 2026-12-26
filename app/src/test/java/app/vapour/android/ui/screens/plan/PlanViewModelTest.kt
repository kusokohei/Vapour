package app.vapour.android.ui.screens.plan

import app.vapour.android.core.AppError
import app.vapour.android.core.AppResult
import app.vapour.android.data.local.datastore.KeyValueStore
import app.vapour.android.domain.model.ActivityItem
import app.vapour.android.domain.model.AiringStatus
import app.vapour.android.domain.model.Anime
import app.vapour.android.domain.model.AnimeFormat
import app.vapour.android.domain.model.ConflictResolution
import app.vapour.android.domain.model.EpisodeProgress
import app.vapour.android.domain.model.LibraryEntry
import app.vapour.android.domain.model.LibraryItem
import app.vapour.android.domain.model.LibraryQuery
import app.vapour.android.domain.model.LibraryTombstone
import app.vapour.android.domain.model.Provider
import app.vapour.android.domain.model.SyncConflict
import app.vapour.android.domain.model.SyncOutcome
import app.vapour.android.domain.model.SyncRecord
import app.vapour.android.domain.model.SyncRunStatus
import app.vapour.android.domain.model.SyncSummary
import app.vapour.android.domain.model.SyncTrigger
import app.vapour.android.domain.model.TrackingStatus
import app.vapour.android.domain.plan.PlanPickKind
import app.vapour.android.domain.plan.PlanStateCodec
import app.vapour.android.domain.repository.LibraryRepository
import app.vapour.android.domain.repository.SyncRepository
import app.vapour.android.domain.usecase.SyncProviderUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class PlanViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun item(
        id: Long,
        status: TrackingStatus = TrackingStatus.PLANNING,
        totalEpisodes: Int? = 12,
        currentEpisode: Int = 0,
        rating: Double? = 8.0,
    ): LibraryItem = LibraryItem(
        entry = LibraryEntry(
            animeId = id,
            status = status,
            currentEpisode = currentEpisode,
            totalEpisodes = totalEpisodes,
        ),
        anime = Anime(
            id = id,
            title = "Show $id",
            format = AnimeFormat.TV,
            episodeCount = totalEpisodes,
            airingStatus = AiringStatus.FINISHED,
            averageRating = rating,
        ),
    )

    private fun libraryWith(vararg items: LibraryItem): FakePlanLibraryRepository =
        FakePlanLibraryRepository().apply { libraryFlow.value = items.toList() }

    private fun createViewModel(
        library: FakePlanLibraryRepository,
        store: FakePlanKeyValueStore = FakePlanKeyValueStore(),
        sync: FakePlanSyncRepository = FakePlanSyncRepository(),
    ): PlanViewModel = PlanViewModel(
        libraryRepository = library,
        syncProvider = SyncProviderUseCase(sync),
        keyValueStore = store,
    )

    @Test
    fun initialLoadDerivesPlanAndReactsToLibraryChanges() = runTest(dispatcher) {
        val library = libraryWith(
            item(1L, status = TrackingStatus.WATCHING, currentEpisode = 2),
            item(2L, totalEpisodes = 12),
            item(3L, totalEpisodes = 6),
        )
        val viewModel = createViewModel(library)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(2, state.plan.dailyGoal)
        assertEquals(2, state.plan.todayPicks.size)
        assertEquals(PlanPickKind.CONTINUE, state.plan.todayPicks[0].kind)
        assertEquals(3L, state.plan.todayPicks[1].item.anime.id)

        library.libraryFlow.value = listOf(item(9L, totalEpisodes = 4))
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.plan.backlogCount)
        assertEquals(9L, viewModel.uiState.value.plan.todayPicks.single().item.anime.id)
    }

    @Test
    fun setDailyGoalUpdatesPicksAndPersistsChoice() = runTest(dispatcher) {
        val store = FakePlanKeyValueStore()
        val library = libraryWith(
            item(1L, totalEpisodes = 4),
            item(2L, totalEpisodes = 8),
            item(3L, totalEpisodes = 12),
        )
        val viewModel = createViewModel(library, store)
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.plan.todayPicks.size)

        viewModel.setDailyGoal(1)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.plan.dailyGoal)
        assertEquals(1, viewModel.uiState.value.plan.todayPicks.size)
        assertEquals("1", store.values[PlanStateCodec.KEY_DAILY_GOAL])

        viewModel.setDailyGoal(3)
        advanceUntilIdle()
        assertEquals(3, viewModel.uiState.value.plan.dailyGoal)
        assertEquals(3, viewModel.uiState.value.plan.todayPicks.size)
        assertEquals("3", store.values[PlanStateCodec.KEY_DAILY_GOAL])
    }

    @Test
    fun watchNextStartsPlanningTitleLogsEpisodeAndClearsBusy() = runTest(dispatcher) {
        val library = libraryWith(item(1L, status = TrackingStatus.PLANNING, currentEpisode = 0))
        val viewModel = createViewModel(library)
        advanceUntilIdle()

        val pick = viewModel.uiState.value.plan.todayPicks.single()
        viewModel.watchNext(pick)
        advanceUntilIdle()

        assertEquals(listOf(1L to TrackingStatus.WATCHING), library.updateStatusCalls)
        assertEquals(listOf(1L), library.incrementCalls)
        val entry = library.libraryFlow.value.single().entry
        assertEquals(TrackingStatus.WATCHING, entry.status)
        assertEquals(1, entry.currentEpisode)
        assertTrue(viewModel.uiState.value.busyAnimeIds.isEmpty())
        assertEquals("Logged EP 1 of Show 1.", viewModel.uiState.value.message)
        assertFalse(viewModel.uiState.value.messageIsError)
        assertEquals(2, viewModel.uiState.value.plan.todayPicks.single().nextEpisode)
    }

    @Test
    fun watchNextInProgressOnlyIncrementsAndFailureReportsMessage() = runTest(dispatcher) {
        val library = libraryWith(item(1L, status = TrackingStatus.WATCHING, currentEpisode = 2))
        val viewModel = createViewModel(library)
        advanceUntilIdle()

        viewModel.watchNext(viewModel.uiState.value.plan.todayPicks.single())
        advanceUntilIdle()
        assertTrue(library.updateStatusCalls.isEmpty())
        assertEquals(listOf(1L), library.incrementCalls)
        assertEquals(3, library.libraryFlow.value.single().entry.currentEpisode)

        library.failIncrement = true
        viewModel.watchNext(viewModel.uiState.value.plan.todayPicks.single())
        advanceUntilIdle()
        assertEquals("Increment failed", viewModel.uiState.value.message)
        assertTrue(viewModel.uiState.value.messageIsError)
        assertTrue(viewModel.uiState.value.busyAnimeIds.isEmpty())
    }

    @Test
    fun skipTodayPersistsDateAndIdsAndClearsThePick() = runTest(dispatcher) {
        val today = LocalDate.now().toString()
        val store = FakePlanKeyValueStore()
        val library = libraryWith(item(1L, totalEpisodes = 12), item(2L, totalEpisodes = 12))
        val viewModel = createViewModel(library, store)
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L), viewModel.uiState.value.plan.todayPicks.map { it.item.anime.id })

        viewModel.skipToday(1L)
        advanceUntilIdle()

        assertEquals(listOf(2L), viewModel.uiState.value.plan.todayPicks.map { it.item.anime.id })
        assertEquals(1, viewModel.uiState.value.plan.skippedTodayCount)
        assertTrue(viewModel.uiState.value.plan.backlogQueue.last().skippedToday)
        assertEquals(today, store.values[PlanStateCodec.KEY_SKIPPED_DATE])
        assertEquals("1", store.values[PlanStateCodec.KEY_SKIPPED_IDS])
    }

    @Test
    fun staleSkippedDateFromYesterdayIsIgnoredOnLoad() = runTest(dispatcher) {
        val store = FakePlanKeyValueStore()
        store.values[PlanStateCodec.KEY_SKIPPED_DATE] = LocalDate.now().minusDays(1).toString()
        store.values[PlanStateCodec.KEY_SKIPPED_IDS] = "1"
        val library = libraryWith(item(1L, totalEpisodes = 12))
        val viewModel = createViewModel(library, store)
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.plan.todayPicks.size)
        assertEquals(0, viewModel.uiState.value.plan.skippedTodayCount)
    }

    @Test
    fun keepDropCandidateDismissesAndPersists() = runTest(dispatcher) {
        val store = FakePlanKeyValueStore()
        val library = libraryWith(item(1L, totalEpisodes = 12, rating = 5.5))
        val viewModel = createViewModel(library, store)
        advanceUntilIdle()
        assertEquals(listOf(1L), viewModel.uiState.value.plan.dropCandidates.map { it.item.anime.id })

        viewModel.keepDropCandidate(1L)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.plan.dropCandidates.isEmpty())
        assertEquals("1", store.values[PlanStateCodec.KEY_DISMISSED_DROP_IDS])
    }

    @Test
    fun dropAnimeMovesTitleToDroppedAndLowersBacklog() = runTest(dispatcher) {
        val library = libraryWith(item(1L, totalEpisodes = 12, rating = 5.5))
        val viewModel = createViewModel(library)
        advanceUntilIdle()

        viewModel.dropAnime(1L)
        advanceUntilIdle()

        assertEquals(listOf(1L to TrackingStatus.DROPPED), library.updateStatusCalls)
        assertEquals(0, viewModel.uiState.value.plan.backlogCount)
        assertTrue(viewModel.uiState.value.plan.dropCandidates.isEmpty())
        assertEquals("Dropped Show 1. Backlog is lighter.", viewModel.uiState.value.message)
        assertFalse(viewModel.uiState.value.messageIsError)
    }

    @Test
    fun syncAniListUsesManualAniListTriggerAndReportsOutcome() = runTest(dispatcher) {
        val sync = FakePlanSyncRepository().apply {
            outcome = AppResult.Success(
                SyncOutcome(
                    results = listOf(
                        SyncSummary(
                            provider = Provider.ANILIST,
                            record = SyncRecord(
                                provider = Provider.ANILIST,
                                trigger = SyncTrigger.MANUAL,
                                status = SyncRunStatus.SUCCESS,
                                startedAt = 1L,
                                message = "Synced 3 entries",
                            ),
                        ),
                    ),
                ),
            )
        }
        val viewModel = createViewModel(libraryWith(item(1L)), sync = sync)
        advanceUntilIdle()

        viewModel.syncAniList()
        advanceUntilIdle()

        assertEquals(listOf(Provider.ANILIST to SyncTrigger.MANUAL), sync.calls)
        assertEquals("AniList: Synced 3 entries", viewModel.uiState.value.message)
        assertFalse(viewModel.uiState.value.messageIsError)
        assertFalse(viewModel.uiState.value.isSyncing)

        viewModel.dismissMessage()
        assertTrue(viewModel.uiState.value.message == null)
    }

    @Test
    fun syncAniListWithoutAccountAndFailureSetErrorNotice() = runTest(dispatcher) {
        val sync = FakePlanSyncRepository()
        val viewModel = createViewModel(libraryWith(item(1L)), sync = sync)
        advanceUntilIdle()

        viewModel.syncAniList()
        advanceUntilIdle()
        assertEquals("No connected AniList account. Connect one in Settings first.", viewModel.uiState.value.message)
        assertTrue(viewModel.uiState.value.messageIsError)

        viewModel.dismissMessage()
        sync.outcome = AppResult.Failure(AppError.Network(detail = "offline"))
        viewModel.syncAniList()
        advanceUntilIdle()
        assertEquals("offline", viewModel.uiState.value.message)
        assertTrue(viewModel.uiState.value.messageIsError)
        assertFalse(viewModel.uiState.value.isSyncing)
    }
}

private class FakePlanKeyValueStore : KeyValueStore {
    val values = mutableMapOf<String, String>()

    override suspend fun get(key: String): String? = values[key]

    override suspend fun put(key: String, value: String) {
        values[key] = value
    }

    override suspend fun remove(key: String) {
        values.remove(key)
    }

    override suspend fun removeAll(keys: Collection<String>) {
        keys.forEach { values.remove(it) }
    }
}

private class FakePlanLibraryRepository : LibraryRepository {
    val libraryFlow = MutableStateFlow<List<LibraryItem>>(emptyList())
    val activityFlow = MutableStateFlow<List<ActivityItem>>(emptyList())
    val updateStatusCalls = mutableListOf<Pair<Long, TrackingStatus>>()
    val incrementCalls = mutableListOf<Long>()
    var failIncrement = false

    override fun observeLibrary(query: LibraryQuery): Flow<List<LibraryItem>> = libraryFlow

    override fun observeRecentActivity(limit: Int): Flow<List<ActivityItem>> = activityFlow

    override fun observeEntry(animeId: Long): Flow<LibraryEntry?> = flowOf(null)

    override suspend fun getEntry(animeId: Long): LibraryEntry? = null

    override suspend fun getAllEntries(): List<LibraryEntry> = emptyList()

    override suspend fun getTombstones(): List<LibraryTombstone> = emptyList()

    override fun observeEpisodeProgress(animeId: Long): Flow<List<EpisodeProgress>> = flowOf(emptyList())

    override suspend fun addAnime(
        anime: Anime,
        status: TrackingStatus,
        currentEpisode: Int,
        rating: Double?,
        startDate: LocalDate?,
        finishDate: LocalDate?,
        notes: String,
        isFavourite: Boolean,
    ): AppResult<LibraryEntry> = error("unused")

    override suspend fun removeAnime(animeId: Long): AppResult<Unit> = error("unused")

    override suspend fun updateStatus(animeId: Long, status: TrackingStatus): AppResult<LibraryEntry> {
        updateStatusCalls += animeId to status
        val current = libraryFlow.value.firstOrNull { it.anime.id == animeId }
            ?: return AppResult.Failure(AppError.NotFound())
        val updated = current.entry.copy(status = status)
        libraryFlow.value = libraryFlow.value.map { item ->
            if (item.anime.id == animeId) item.copy(entry = updated) else item
        }
        return AppResult.Success(updated)
    }

    override suspend fun setProgress(animeId: Long, episode: Int, autoComplete: Boolean): AppResult<LibraryEntry> =
        error("unused")

    override suspend fun incrementEpisode(animeId: Long): AppResult<LibraryEntry> {
        incrementCalls += animeId
        if (failIncrement) return AppResult.Failure(AppError.Unknown("Increment failed"))
        val current = libraryFlow.value.firstOrNull { it.anime.id == animeId }
            ?: return AppResult.Failure(AppError.NotFound())
        val updated = current.entry.copy(currentEpisode = current.entry.currentEpisode + 1)
        libraryFlow.value = libraryFlow.value.map { item ->
            if (item.anime.id == animeId) item.copy(entry = updated) else item
        }
        return AppResult.Success(updated)
    }

    override suspend fun decrementEpisode(animeId: Long): AppResult<LibraryEntry> = error("unused")

    override suspend fun updateRating(animeId: Long, rating: Double?): AppResult<LibraryEntry> = error("unused")

    override suspend fun setFavourite(animeId: Long, isFavourite: Boolean): AppResult<LibraryEntry> = error("unused")

    override suspend fun toggleFavourite(animeId: Long): AppResult<LibraryEntry> = error("unused")

    override suspend fun updateDates(
        animeId: Long,
        startDate: LocalDate?,
        finishDate: LocalDate?,
    ): AppResult<LibraryEntry> = error("unused")

    override suspend fun updateNotes(animeId: Long, notes: String): AppResult<LibraryEntry> = error("unused")
}

private class FakePlanSyncRepository : SyncRepository {
    var outcome: AppResult<SyncOutcome> = AppResult.Success(SyncOutcome(emptyList()))
    val calls = mutableListOf<Pair<Provider?, SyncTrigger>>()

    override fun observeHistory(provider: Provider?): Flow<List<SyncRecord>> = flowOf(emptyList())

    override fun observeConflicts(unresolvedOnly: Boolean): Flow<List<SyncConflict>> = flowOf(emptyList())

    override suspend fun getUnresolvedConflict(conflictId: Long): SyncConflict? = null

    override suspend fun sync(provider: Provider?, trigger: SyncTrigger): AppResult<SyncOutcome> {
        calls += provider to trigger
        return outcome
    }

    override suspend fun resolveConflict(conflictId: Long, resolution: ConflictResolution): AppResult<Unit> =
        AppResult.Success(Unit)
}
