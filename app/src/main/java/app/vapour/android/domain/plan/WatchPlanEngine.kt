package app.vapour.android.domain.plan

import app.vapour.android.domain.model.ActivityItem
import app.vapour.android.domain.model.AiringStatus
import app.vapour.android.domain.model.Anime
import app.vapour.android.domain.model.AnimeFormat
import app.vapour.android.domain.model.LibraryItem
import app.vapour.android.domain.model.TrackingStatus
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.ceil

enum class PlanPickKind { CONTINUE, START }

/** One episode Vapour suggests for today. */
data class PlanPick(
    val item: LibraryItem,
    val kind: PlanPickKind,
    val nextEpisode: Int,
    val remainingEpisodes: Int?,
    val reason: String,
    val estimatedMinutes: Int,
)

/** One Planning entry in the backlog queue. */
data class BacklogRow(
    val item: LibraryItem,
    val remainingEpisodes: Int?,
    val estimatedMinutes: Int?,
    val priorityReason: String,
    val skippedToday: Boolean = false,
)

/** A dry Planning entry that is a good candidate to let go of. */
data class BacklogDropCandidate(
    val item: LibraryItem,
    val reason: String,
)

/** Output of the on-device Watch Plan engine. Nothing here is remote or persisted. */
data class WatchPlan(
    val todayPicks: List<PlanPick> = emptyList(),
    val backlogQueue: List<BacklogRow> = emptyList(),
    val dropCandidates: List<BacklogDropCandidate> = emptyList(),
    val watchedToday: Int = 0,
    val dailyGoal: Int = WatchPlanEngine.DEFAULT_DAILY_GOAL,
    val backlogCount: Int = 0,
    val backlogEpisodes: Int = 0,
    val backlogUnknownCount: Int = 0,
    val backlogMinutes: Int = 0,
    val daysToClear: Int? = null,
    val watchingCount: Int = 0,
    val skippedTodayCount: Int = 0,
) {
    val goalReached: Boolean get() = dailyGoal > 0 && watchedToday >= dailyGoal
    val backlogCleared: Boolean get() = backlogCount == 0
    val hasAnything: Boolean get() = backlogCount > 0 || watchingCount > 0
}

/**
 * Builds a daily watch plan from the local library (synced from AniList or added directly).
 * The plan favours short, well-rated and airing Planning entries, keeps one slot for a title
 * already in progress when possible, and surfaces long or low-rated backlog entries to let go.
 */
object WatchPlanEngine {
    const val DEFAULT_DAILY_GOAL = 2
    val DAILY_GOALS: List<Int> = listOf(1, 2, 3)

    fun normalizeGoal(goal: Int): Int = DAILY_GOALS.firstOrNull { it == goal } ?: DEFAULT_DAILY_GOAL

    /** Typical episode length in minutes for a title's format. Unknown counts are never invented. */
    fun episodeMinutes(anime: Anime): Int = when (anime.format) {
        AnimeFormat.MOVIE -> 100
        AnimeFormat.TV_SHORT -> 12
        AnimeFormat.MUSIC -> 5
        AnimeFormat.TV, AnimeFormat.OVA, AnimeFormat.ONA, AnimeFormat.SPECIAL, AnimeFormat.UNKNOWN -> 24
    }

    fun totalEpisodes(item: LibraryItem): Int? = item.entry.totalEpisodes ?: item.anime.episodeCount

    /** Remaining episodes, or null when the provider never supplied an episode count. */
    fun remainingEpisodes(item: LibraryItem): Int? {
        if (item.entry.status == TrackingStatus.COMPLETED) return 0
        val total = totalEpisodes(item) ?: return null
        return (total - item.entry.currentEpisode).coerceAtLeast(0)
    }

    fun dayBounds(date: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Pair<Long, Long> {
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return start to end
    }

    fun countWatchedToday(activity: List<ActivityItem>, todayStartMillis: Long, tomorrowStartMillis: Long): Int =
        activity.count { it.watchedAt >= todayStartMillis && it.watchedAt < tomorrowStartMillis }

    fun build(
        library: List<LibraryItem>,
        activity: List<ActivityItem>,
        dailyGoal: Int = DEFAULT_DAILY_GOAL,
        skippedTodayIds: Set<Long> = emptySet(),
        dismissedDropIds: Set<Long> = emptySet(),
        todayStartMillis: Long,
        tomorrowStartMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
    ): WatchPlan {
        val goal = normalizeGoal(dailyGoal)
        val watchedToday = countWatchedToday(activity, todayStartMillis, tomorrowStartMillis)

        val watching = library
            .filter { it.entry.status == TrackingStatus.WATCHING }
            .filter { remainingEpisodes(it) != 0 }
        val planning = library
            .filter { it.entry.status == TrackingStatus.PLANNING }
            .filter { remainingEpisodes(it) != 0 }

        val watchingSorted = watching.sortedWith(watchingPriority)
        val planningSorted = planning.sortedWith(planningPriority)

        val availableWatching = watchingSorted.filterNot { it.anime.id in skippedTodayIds }
        val availablePlanning = planningSorted.filterNot { it.anime.id in skippedTodayIds }

        val picks = mutableListOf<PlanPick>()
        val continueSlots = when {
            availableWatching.isEmpty() -> 0
            availablePlanning.isEmpty() -> goal
            goal <= 1 -> 1
            else -> minOf(availableWatching.size, goal - 1)
        }
        availableWatching.take(continueSlots).forEach { item ->
            picks += PlanPick(
                item = item,
                kind = PlanPickKind.CONTINUE,
                nextEpisode = item.entry.currentEpisode + 1,
                remainingEpisodes = remainingEpisodes(item),
                reason = continueReason(item),
                estimatedMinutes = episodeMinutes(item.anime),
            )
        }
        val startSlots = (goal - picks.size).coerceAtLeast(0)
        availablePlanning.take(startSlots).forEach { item ->
            picks += PlanPick(
                item = item,
                kind = PlanPickKind.START,
                nextEpisode = item.entry.currentEpisode + 1,
                remainingEpisodes = remainingEpisodes(item),
                reason = planningReason(item, nowMillis),
                estimatedMinutes = episodeMinutes(item.anime),
            )
        }

        val backlogQueue = planning
            .sortedWith { a, b ->
                val aSkipped = if (a.anime.id in skippedTodayIds) 1 else 0
                val bSkipped = if (b.anime.id in skippedTodayIds) 1 else 0
                if (aSkipped != bSkipped) aSkipped.compareTo(bSkipped) else planningPriority.compare(a, b)
            }
            .map { item ->
                val remaining = remainingEpisodes(item)
                BacklogRow(
                    item = item,
                    remainingEpisodes = remaining,
                    estimatedMinutes = remaining?.let { it * episodeMinutes(item.anime) },
                    priorityReason = if (item.anime.id in skippedTodayIds) {
                        "Skipped today"
                    } else {
                        planningReason(item, nowMillis)
                    },
                    skippedToday = item.anime.id in skippedTodayIds,
                )
            }

        val knownEpisodes = planning.sumOf { remainingEpisodes(it) ?: 0 }
        val unknownCount = planning.count { remainingEpisodes(it) == null }
        val backlogMinutes = planning.sumOf { item ->
            val remaining = remainingEpisodes(item) ?: return@sumOf 0
            remaining * episodeMinutes(item.anime)
        }
        val daysToClear = when {
            planning.isEmpty() -> 0
            unknownCount > 0 -> null
            knownEpisodes <= 0 -> 0
            else -> ceil(knownEpisodes.toDouble() / goal.toDouble()).toInt().coerceAtLeast(1)
        }

        val dropCandidates = planning
            .filterNot { it.anime.id in dismissedDropIds }
            .filter { item ->
                val total = totalEpisodes(item)
                val rating = item.anime.averageRating
                val ageDays = plannedAgeDays(item, nowMillis)
                (total != null && total >= LONG_COMMITMENT_EPISODES) ||
                    (rating != null && rating < LOW_RATING_THRESHOLD) ||
                    ageDays >= STALE_PLAN_DAYS
            }
            .sortedWith(
                compareBy<LibraryItem> { it.anime.averageRating ?: Double.MAX_VALUE }
                    .thenByDescending { totalEpisodes(it) ?: 0 }
                    .thenBy { it.entry.createdAt.takeIf { createdAt -> createdAt > 0 } ?: Long.MAX_VALUE }
                    .thenBy { it.anime.id },
            )
            .take(3)
            .map { item ->
                val rating = item.anime.averageRating
                val total = totalEpisodes(item)
                val months = plannedMonths(item, nowMillis)
                val reason = when {
                    rating != null && rating < LOW_RATING_THRESHOLD ->
                        "Rated " + String.format(Locale.US, "%.1f", rating) + "/10"
                    total != null && total >= LONG_COMMITMENT_EPISODES -> "$total episodes · long commitment"
                    months >= 6 -> "Planned $months months ago"
                    else -> "Sitting in Planning"
                }
                BacklogDropCandidate(item = item, reason = reason)
            }

        return WatchPlan(
            todayPicks = picks,
            backlogQueue = backlogQueue,
            dropCandidates = dropCandidates,
            watchedToday = watchedToday,
            dailyGoal = goal,
            backlogCount = planning.size,
            backlogEpisodes = knownEpisodes,
            backlogUnknownCount = unknownCount,
            backlogMinutes = backlogMinutes,
            daysToClear = daysToClear,
            watchingCount = watching.size,
            skippedTodayCount = skippedTodayIds.count { id -> (watching + planning).any { it.anime.id == id } },
        )
    }

    private const val LONG_COMMITMENT_EPISODES = 24
    private const val LOW_RATING_THRESHOLD = 7.0
    private const val STALE_PLAN_DAYS = 180L

    private val watchingPriority: Comparator<LibraryItem> =
        compareByDescending<LibraryItem> { if (it.anime.airingStatus == AiringStatus.AIRING) 1 else 0 }
            .thenByDescending { if (it.entry.currentEpisode > 0) 1 else 0 }
            .thenByDescending { it.anime.averageRating ?: -1.0 }
            .thenByDescending { it.entry.updatedAt }
            .thenBy { it.anime.id }

    private val planningPriority: Comparator<LibraryItem> =
        compareBy<LibraryItem> { totalEpisodes(it) ?: Int.MAX_VALUE }
            .thenByDescending { it.anime.averageRating ?: -1.0 }
            .thenByDescending { if (it.anime.airingStatus == AiringStatus.AIRING) 1 else 0 }
            .thenBy { it.entry.createdAt.takeIf { createdAt -> createdAt > 0 } ?: Long.MAX_VALUE }
            .thenBy { it.anime.id }

    private fun continueReason(item: LibraryItem): String = when {
        item.anime.airingStatus == AiringStatus.AIRING -> "Airing now · keep up"
        item.entry.currentEpisode > 0 -> "Pick up where you left off"
        else -> "Start your first episode"
    }

    private fun planningReason(item: LibraryItem, nowMillis: Long): String {
        val total = totalEpisodes(item)
        val rating = item.anime.averageRating
        val months = plannedMonths(item, nowMillis)
        return when {
            total != null && total <= 13 -> "Short pick · $total episode" + if (total == 1) "" else "s"
            rating != null && rating >= 8.0 -> "Top rated in your backlog"
            item.anime.airingStatus == AiringStatus.AIRING -> "Airing now · catch up"
            months >= 6 -> "Planned $months months ago"
            else -> "Next up in your backlog"
        }
    }

    private fun plannedAgeDays(item: LibraryItem, nowMillis: Long): Long {
        val createdAt = item.entry.createdAt
        if (createdAt <= 0L) return 0L
        return ((nowMillis - createdAt) / 86_400_000L).coerceAtLeast(0L)
    }

    private fun plannedMonths(item: LibraryItem, nowMillis: Long): Int =
        (plannedAgeDays(item, nowMillis) / 30L).toInt()
}
