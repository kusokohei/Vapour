package app.vapour.android.ui.screens.plan

import app.vapour.android.domain.model.Anime
import app.vapour.android.domain.model.LibraryEntry
import app.vapour.android.domain.model.LibraryItem
import app.vapour.android.domain.model.TrackingStatus
import app.vapour.android.domain.plan.BacklogRow
import app.vapour.android.domain.plan.PlanPick
import app.vapour.android.domain.plan.PlanPickKind
import app.vapour.android.domain.plan.WatchPlan
import app.vapour.android.domain.plan.WatchPlanEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanPresentationTest {

    private fun item(
        id: Long = 1L,
        status: TrackingStatus = TrackingStatus.PLANNING,
        currentEpisode: Int = 0,
        totalEpisodes: Int? = 12,
    ): LibraryItem = LibraryItem(
        entry = LibraryEntry(
            animeId = id,
            status = status,
            currentEpisode = currentEpisode,
            totalEpisodes = totalEpisodes,
        ),
        anime = Anime(id = id, title = "Show $id", episodeCount = totalEpisodes, averageRating = 8.0),
    )

    @Test
    fun goalChoicesAndLabels() {
        assertEquals(listOf(1, 2, 3), planGoalChoices())
        assertEquals("1 / day", dailyGoalLabel(1))
        assertEquals("3 / day", dailyGoalLabel(3))
        assertEquals("1 episode a day", dailyGoalDescription(1))
        assertEquals("2 episodes a day", dailyGoalDescription(2))
    }

    @Test
    fun todayProgressLabelCoversInProgressAndReached() {
        assertEquals("0 of 2 episodes today", todayProgressLabel(0, 2))
        assertEquals("0 of 1 episode today", todayProgressLabel(0, 1))
        assertEquals("1 of 2 episodes today", todayProgressLabel(1, 2))
        assertEquals("Goal reached · 1 episode today", todayProgressLabel(1, 1))
        assertEquals("Goal reached · 3 episodes today", todayProgressLabel(3, 2))
    }

    @Test
    fun minuteFormattingSwitchesAtAnHour() {
        assertEquals("0 min", formatMinutes(0))
        assertEquals("45 min", formatMinutes(45))
        assertEquals("1h", formatMinutes(60))
        assertEquals("2h 5m", formatMinutes(125))
        assertEquals("0 min", formatMinutes(-20))
    }

    @Test
    fun backlogAndDaysLabels() {
        assertEquals("0 episodes", backlogEpisodesLabel(0, 0))
        assertEquals("3 TBA", backlogEpisodesLabel(0, 3))
        assertEquals("12 + 2 TBA", backlogEpisodesLabel(12, 2))
        assertEquals("1 episode", backlogEpisodesLabel(1, 0))
        assertEquals("18 episodes", backlogEpisodesLabel(18, 0))

        assertEquals("Episode count TBA", daysToClearLabel(null, 2))
        assertEquals("Backlog clear", daysToClearLabel(0, 2))
        assertEquals("~1 day at 2 episodes a day", daysToClearLabel(1, 2))
        assertEquals("~9 days at 3 episodes a day", daysToClearLabel(9, 3))
    }

    @Test
    fun pickLabelsReflectStartOrContinueAndRemainingCount() {
        val startPick = PlanPick(
            item = item(id = 1L),
            kind = PlanPickKind.START,
            nextEpisode = 1,
            remainingEpisodes = 12,
            reason = "Short pick",
            estimatedMinutes = 24,
        )
        val continuePick = PlanPick(
            item = item(id = 2L, status = TrackingStatus.WATCHING, currentEpisode = 4),
            kind = PlanPickKind.CONTINUE,
            nextEpisode = 5,
            remainingEpisodes = null,
            reason = "Pick up",
            estimatedMinutes = 100,
        )

        assertEquals("Start EP 1", pickActionLabel(startPick))
        assertEquals("Watch EP 5", pickActionLabel(continuePick))
        assertEquals("EP 1 · 12 left · ~24 min", pickMetaLine(startPick))
        assertEquals("EP 5 · episodes TBA · ~1h 40m", pickMetaLine(continuePick))

        val lastEpisode = startPick.copy(remainingEpisodes = 1)
        assertEquals("EP 1 · 1 left · ~24 min", pickMetaLine(lastEpisode))
    }

    @Test
    fun queueLabelsAndActions() {
        val row = BacklogRow(
            item = item(id = 7L),
            remainingEpisodes = 12,
            estimatedMinutes = 288,
            priorityReason = "Next up",
        )
        assertEquals("12 episodes left · ~4h 48m", queueMetaLine(row))
        assertEquals("Start EP 1", queueActionLabel(row))

        val unknownRow = row.copy(remainingEpisodes = null, estimatedMinutes = null)
        assertEquals("Episode count TBA", queueMetaLine(unknownRow))

        val inProgressRow = row.copy(item = item(id = 8L, currentEpisode = 3))
        assertEquals("Watch EP 4", queueActionLabel(inProgressRow))
    }

    @Test
    fun balanceAndGoalProgress() {
        assertEquals("Done for today", balanceLabel(2, 2))
        assertEquals("Done for today", balanceLabel(4, 2))
        assertEquals("1 episode to hit today's goal", balanceLabel(1, 2))
        assertEquals("2 episodes to hit today's goal", balanceLabel(0, 2))
        assertEquals(0f, dailyGoalProgress(0, 2))
        assertEquals(0.5f, dailyGoalProgress(1, 2))
        assertEquals(1f, dailyGoalProgress(9, 2))
        assertEquals(0f, dailyGoalProgress(1, 0))
        assertEquals("You logged 1 today and hit your goal of 2. Anything else is bonus.", goalReachedMessage(1, 2))
    }

    @Test
    fun subtitlesReflectBacklogAndWatchingState() {
        assertEquals("No Planning titles yet", todayPlanSubtitle(WatchPlan()))
        assertEquals(
            "Keep your in-progress shows moving; nothing left in Planning",
            todayPlanSubtitle(WatchPlan(backlogCount = 0, watchingCount = 2)),
        )
        assertEquals(
            "In-progress first, then short picks from your backlog",
            todayPlanSubtitle(WatchPlan(backlogCount = 3, watchingCount = 1)),
        )
        assertEquals(
            "Short, well-rated Planning picks, one episode at a time",
            todayPlanSubtitle(WatchPlan(backlogCount = 3, watchingCount = 0)),
        )
        assertEquals(
            "3 planned · 12 + 1 TBA",
            queueSubtitle(WatchPlan(backlogCount = 3, backlogEpisodes = 12, backlogUnknownCount = 1)),
        )
    }

    @Test
    fun emptyPresentationCoversClearGoalSkippedAndFallback() {
        val empty = planEmptyPresentation(WatchPlan())
        assertEquals(PlanEmptyAction.SYNC_ANILIST, empty.action)
        assertEquals(PLAN_SYNC_LABEL, empty.actionLabel)
        assertTrue(empty.message.contains("AniList"))

        val goalDone = planEmptyPresentation(WatchPlan(watchedToday = 2, dailyGoal = 2))
        assertNull(goalDone.action)
        assertFalse(goalDone.title.contains("ready"))

        val skipped = planEmptyPresentation(WatchPlan(backlogCount = 1, skippedTodayCount = 1))
        assertEquals("No more picks today", skipped.title)
        assertNull(skipped.action)

        val fallback = planEmptyPresentation(WatchPlan(backlogCount = 0, watchingCount = 1))
        assertEquals("Nothing to watch yet", fallback.title)
        assertNull(fallback.action)
    }

    @Test
    fun libraryRowSummaryMentionsBacklogOrWatching() {
        assertTrue(watchPlanRowSummary(3, 1).contains("3 planned"))
        assertTrue(watchPlanRowSummary(3, 1).contains("1 watching"))
        assertTrue(watchPlanRowSummary(2, 0).contains("clear your backlog"))
        assertTrue(watchPlanRowSummary(0, 2).contains("keep the streak going"))
        assertNotNull(watchPlanRowSummary(0, 0))
    }
}
