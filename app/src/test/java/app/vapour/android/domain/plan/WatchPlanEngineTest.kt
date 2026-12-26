package app.vapour.android.domain.plan

import app.vapour.android.domain.model.ActivityItem
import app.vapour.android.domain.model.AiringStatus
import app.vapour.android.domain.model.Anime
import app.vapour.android.domain.model.AnimeFormat
import app.vapour.android.domain.model.LibraryEntry
import app.vapour.android.domain.model.LibraryItem
import app.vapour.android.domain.model.TrackingStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class WatchPlanEngineTest {

    private val now = 1_800_000_000_000L
    private val todayStart = now - 12 * 3_600_000L
    private val tomorrowStart = todayStart + 86_400_000L
    private val dayMillis = 86_400_000L

    private fun item(
        id: Long,
        status: TrackingStatus = TrackingStatus.PLANNING,
        totalEpisodes: Int? = 12,
        currentEpisode: Int = 0,
        rating: Double? = 8.0,
        airing: AiringStatus = AiringStatus.FINISHED,
        format: AnimeFormat = AnimeFormat.TV,
        createdAt: Long = 0L,
        updatedAt: Long = 0L,
        entryTotal: Int? = totalEpisodes,
        animeTotal: Int? = totalEpisodes,
    ): LibraryItem = LibraryItem(
        entry = LibraryEntry(
            animeId = id,
            status = status,
            currentEpisode = currentEpisode,
            totalEpisodes = entryTotal,
            createdAt = createdAt,
            updatedAt = updatedAt,
        ),
        anime = Anime(
            id = id,
            title = "Show $id",
            format = format,
            episodeCount = animeTotal,
            airingStatus = airing,
            averageRating = rating,
        ),
    )

    private fun activity(id: Long, watchedAt: Long): ActivityItem = ActivityItem(
        animeId = id,
        animeTitle = "Show $id",
        episodeNumber = 1,
        totalEpisodes = 12,
        watchedAt = watchedAt,
        artworkUrl = null,
    )

    private fun build(
        library: List<LibraryItem>,
        activity: List<ActivityItem> = emptyList(),
        goal: Int = 2,
        skipped: Set<Long> = emptySet(),
        dismissed: Set<Long> = emptySet(),
    ): WatchPlan = WatchPlanEngine.build(
        library = library,
        activity = activity,
        dailyGoal = goal,
        skippedTodayIds = skipped,
        dismissedDropIds = dismissed,
        todayStartMillis = todayStart,
        tomorrowStartMillis = tomorrowStart,
        nowMillis = now,
    )

    @Test
    fun goalAllocationKeepsPlanningSlotAndFillsRemainingWithWatching() {
        val library = listOf(
            item(1L, status = TrackingStatus.WATCHING, currentEpisode = 2),
            item(2L, status = TrackingStatus.WATCHING, currentEpisode = 4),
            item(3L, status = TrackingStatus.PLANNING, totalEpisodes = 12),
            item(4L, status = TrackingStatus.PLANNING, totalEpisodes = 6),
        )

        val plan = build(library, goal = 2)

        assertEquals(2, plan.todayPicks.size)
        assertEquals(PlanPickKind.CONTINUE, plan.todayPicks[0].kind)
        assertEquals(1L, plan.todayPicks[0].item.anime.id)
        assertEquals(3, plan.todayPicks[0].nextEpisode)
        assertEquals(PlanPickKind.START, plan.todayPicks[1].kind)
        assertEquals(4L, plan.todayPicks[1].item.anime.id)
        assertEquals(1, plan.todayPicks[1].nextEpisode)

        val generousPlan = build(library, goal = 3)
        assertEquals(3, generousPlan.todayPicks.size)
        assertEquals(PlanPickKind.CONTINUE, generousPlan.todayPicks[0].kind)
        assertEquals(PlanPickKind.CONTINUE, generousPlan.todayPicks[1].kind)
        assertEquals(PlanPickKind.START, generousPlan.todayPicks[2].kind)
    }

    @Test
    fun goalAllocationUsesOnlyPlanningWhenNothingIsWatchingAndAllowsBonusWhenGoalIsZero() {
        val library = listOf(
            item(1L, status = TrackingStatus.PLANNING, totalEpisodes = 12),
            item(2L, status = TrackingStatus.PLANNING, totalEpisodes = 6),
        )

        val plan = build(library, goal = 2)
        assertEquals(listOf(1L, 2L), plan.todayPicks.map { it.item.anime.id }.sorted())

        val oneGoal = build(library, goal = 1)
        assertEquals(1, oneGoal.todayPicks.size)
        assertEquals(2L, oneGoal.todayPicks.single().item.anime.id)

        val invalidGoal = build(library, goal = 99)
        assertEquals(WatchPlanEngine.DEFAULT_DAILY_GOAL, invalidGoal.dailyGoal)
        assertEquals(2, invalidGoal.todayPicks.size)
    }

    @Test
    fun planningOrderingPrefersShortThenRatedThenAiringThenOldest() {
        val library = listOf(
            item(1L, totalEpisodes = 24, rating = 9.5),
            item(2L, totalEpisodes = 12, rating = 7.5, airing = AiringStatus.AIRING),
            item(3L, totalEpisodes = 12, rating = 8.5, airing = AiringStatus.FINISHED, createdAt = 200L),
            item(4L, totalEpisodes = 12, rating = 8.5, airing = AiringStatus.AIRING, createdAt = 400L),
            item(5L, totalEpisodes = 12, rating = 8.5, airing = AiringStatus.FINISHED, createdAt = 100L),
            item(6L, totalEpisodes = null, rating = 9.9),
        )

        val plan = build(library, goal = 3)

        assertEquals(listOf(4L, 5L, 3L), plan.todayPicks.map { it.item.anime.id })
        assertEquals(
            listOf(4L, 5L, 3L, 2L, 1L, 6L),
            plan.backlogQueue.map { it.item.anime.id },
        )
    }

    @Test
    fun backlogStatsAggregateKnownEpisodesAndDaysToClear() {
        val library = listOf(
            item(1L, totalEpisodes = 12),
            item(2L, totalEpisodes = 6, format = AnimeFormat.TV_SHORT),
            item(3L, status = TrackingStatus.WATCHING, currentEpisode = 1, totalEpisodes = 12),
            item(4L, status = TrackingStatus.COMPLETED, currentEpisode = 12, totalEpisodes = 12),
        )

        val plan = build(library, goal = 2)

        assertEquals(2, plan.backlogCount)
        assertEquals(18, plan.backlogEpisodes)
        assertEquals(0, plan.backlogUnknownCount)
        assertEquals(9, plan.daysToClear)
        assertEquals(12 * 24 + 6 * 12, plan.backlogMinutes)
        assertEquals(1, plan.watchingCount)
        assertFalse(plan.backlogCleared)
    }

    @Test
    fun unknownEpisodeCountsAreNeverInvented() {
        val library = listOf(
            item(1L, totalEpisodes = 12),
            item(2L, entryTotal = null, animeTotal = null, rating = null),
        )

        val plan = build(library, goal = 2)

        assertEquals(2, plan.backlogCount)
        assertEquals(12, plan.backlogEpisodes)
        assertEquals(1, plan.backlogUnknownCount)
        assertNull(plan.daysToClear)
        assertTrue(plan.backlogQueue.any { it.remainingEpisodes == null && it.estimatedMinutes == null })
    }

    @Test
    fun episodeMinutesFollowFormat() {
        assertEquals(100, WatchPlanEngine.episodeMinutes(Anime(id = 1L, title = "Movie", format = AnimeFormat.MOVIE)))
        assertEquals(12, WatchPlanEngine.episodeMinutes(Anime(id = 2L, title = "Short", format = AnimeFormat.TV_SHORT)))
        assertEquals(5, WatchPlanEngine.episodeMinutes(Anime(id = 3L, title = "Music", format = AnimeFormat.MUSIC)))
        assertEquals(24, WatchPlanEngine.episodeMinutes(Anime(id = 4L, title = "TV", format = AnimeFormat.TV)))
        assertEquals(24, WatchPlanEngine.episodeMinutes(Anime(id = 5L, title = "OVA", format = AnimeFormat.OVA)))
        assertEquals(24, WatchPlanEngine.episodeMinutes(Anime(id = 6L, title = "Unknown", format = AnimeFormat.UNKNOWN)))
    }

    @Test
    fun skipTodayRemovesPicksAndMovesRowsToBottomWithFlag() {
        val library = listOf(
            item(1L, status = TrackingStatus.WATCHING, currentEpisode = 2),
            item(2L, totalEpisodes = 12, rating = 9.0),
            item(3L, totalEpisodes = 6, rating = 8.0),
        )

        val plan = build(library, goal = 2, skipped = setOf(1L, 2L))

        assertEquals(listOf(3L), plan.todayPicks.map { it.item.anime.id })
        assertEquals(PlanPickKind.START, plan.todayPicks.single().kind)
        assertEquals(2, plan.skippedTodayCount)
        assertEquals(listOf(3L, 2L), plan.backlogQueue.map { it.item.anime.id })
        val skippedRow = plan.backlogQueue.last()
        assertTrue(skippedRow.skippedToday)
        assertEquals("Skipped today", skippedRow.priorityReason)
        assertFalse(plan.backlogQueue.first().skippedToday)
    }

    @Test
    fun allPicksSkippedLeavesTodayEmpty() {
        val library = listOf(
            item(1L, status = TrackingStatus.WATCHING, currentEpisode = 0),
            item(2L, totalEpisodes = 12),
        )

        val plan = build(library, goal = 2, skipped = setOf(1L, 2L))

        assertTrue(plan.todayPicks.isEmpty())
        assertEquals(2, plan.skippedTodayCount)
        assertFalse(plan.goalReached)
    }

    @Test
    fun dropCandidatesSurfaceLowRatedLongAndStaleThenLimitToThree() {
        val library = listOf(
            item(1L, totalEpisodes = 24, rating = 7.9, createdAt = now - 10 * dayMillis),
            item(2L, totalEpisodes = 12, rating = 6.4, createdAt = now - 10 * dayMillis),
            item(3L, totalEpisodes = 12, rating = 8.1, createdAt = now - 200 * dayMillis),
            item(4L, totalEpisodes = 12, rating = 8.0, createdAt = now - 10 * dayMillis),
            item(5L, totalEpisodes = 50, rating = 7.8, createdAt = now - 10 * dayMillis),
            item(6L, status = TrackingStatus.WATCHING, totalEpisodes = 50, rating = 5.0, createdAt = now - 400 * dayMillis),
        )

        val plan = build(library, goal = 2)

        assertEquals(listOf(2L, 5L, 1L), plan.dropCandidates.map { it.item.anime.id })
        assertEquals("Rated 6.4/10", plan.dropCandidates[0].reason)
        assertEquals("50 episodes · long commitment", plan.dropCandidates[1].reason)
        assertTrue(plan.dropCandidates.none { it.item.anime.id == 4L })
        assertTrue(plan.dropCandidates.none { it.item.anime.id == 6L })
    }

    @Test
    fun staleAndDismissedDropCandidatesAreHandled() {
        val stale = item(1L, totalEpisodes = 12, rating = 8.0, createdAt = now - 190 * dayMillis)
        val dismissed = item(2L, totalEpisodes = 12, rating = 5.0)

        val plan = build(listOf(stale, dismissed), goal = 2, dismissed = setOf(2L))

        assertEquals(listOf(1L), plan.dropCandidates.map { it.item.anime.id })
        assertTrue(plan.dropCandidates.single().reason.contains("months ago"))
    }

    @Test
    fun watchedTodayCountsOnlyActivityInsideTodayAndMarksGoalReached() {
        val library = listOf(item(1L, totalEpisodes = 12))
        val activity = listOf(
            activity(1L, todayStart),
            activity(1L, now),
            activity(1L, todayStart - 1),
            activity(1L, tomorrowStart),
        )

        val plan = build(library, activity = activity, goal = 2)

        assertEquals(2, plan.watchedToday)
        assertTrue(plan.goalReached)
    }

    @Test
    fun dayBoundsReturnStartAndNextMidnightInUtc() {
        val date = LocalDate.of(2026, 12, 27)
        val (start, end) = WatchPlanEngine.dayBounds(date, ZoneOffset.UTC)

        assertEquals(date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(), start)
        assertEquals(dayMillis, end - start)
    }

    @Test
    fun planStateCodecRoundTripsIdsAndIgnoresBlankValues() {
        assertEquals(emptySet<Long>(), PlanStateCodec.decodeIds(null))
        assertEquals(emptySet<Long>(), PlanStateCodec.decodeIds("  ,  "))
        assertEquals(setOf(3L, 7L), PlanStateCodec.decodeIds(" 7, bad,3 "))
        assertEquals("3,7", PlanStateCodec.encodeIds(setOf(7L, 3L)))
    }
}
