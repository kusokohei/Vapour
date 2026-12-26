package app.vapour.android.ui.screens.plan

import app.vapour.android.domain.plan.BacklogRow
import app.vapour.android.domain.plan.PlanPick
import app.vapour.android.domain.plan.PlanPickKind
import app.vapour.android.domain.plan.WatchPlan
import app.vapour.android.domain.plan.WatchPlanEngine

const val PLAN_TITLE = "Watch Plan"
const val PLAN_SUBTITLE = "Clear your backlog, one episode at a time"
const val PLAN_SYNC_LABEL = "Sync AniList"
const val PLAN_SYNC_BUSY_LABEL = "Syncing AniList"
const val PLAN_SYNC_CONTENT_DESCRIPTION = "Sync AniList"
const val PLAN_SYNC_BUSY_CONTENT_DESCRIPTION = "Syncing AniList"
const val PLAN_LOADING_LABEL = "Building today's plan…"
const val PLAN_NOTICE_ERROR_LABEL = "Plan needs attention"
const val PLAN_NOTICE_INFO_LABEL = "Plan updated"
const val PLAN_TODAY_TITLE = "Today's plan"
const val PLAN_GOAL_REACHED_TITLE = "Daily goal reached"
const val PLAN_DROP_TITLE = "Let it go?"
const val PLAN_DROP_SUBTITLE = "Long, low-rated or long-planned titles you could drop to lighten the backlog."
const val PLAN_QUEUE_TITLE = "Backlog queue"

/** Daily goal choices shown as compact pills. */
fun planGoalChoices(): List<Int> = WatchPlanEngine.DAILY_GOALS

fun dailyGoalLabel(goal: Int): String = "$goal / day"

fun dailyGoalDescription(goal: Int): String =
    if (goal == 1) "1 episode a day" else "$goal episodes a day"

fun todayProgressLabel(watchedToday: Int, goal: Int): String {
    val safeWatched = watchedToday.coerceAtLeast(0)
    val safeGoal = goal.coerceAtLeast(1)
    return if (safeWatched >= safeGoal) {
        "Goal reached · $safeWatched episode" + (if (safeWatched == 1) "" else "s") + " today"
    } else {
        "$safeWatched of $safeGoal episode" + (if (safeGoal == 1) "" else "s") + " today"
    }
}

fun formatMinutes(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    if (safe < 60) return "$safe min"
    val hours = safe / 60
    val rest = safe % 60
    return if (rest == 0) "${hours}h" else "${hours}h ${rest}m"
}

fun backlogEpisodesLabel(episodes: Int, unknownCount: Int): String {
    val known = episodes.coerceAtLeast(0)
    val unknown = unknownCount.coerceAtLeast(0)
    return when {
        known == 0 && unknown == 0 -> "0 episodes"
        unknown > 0 && known == 0 -> "$unknown TBA"
        unknown > 0 -> "$known + $unknown TBA"
        known == 1 -> "1 episode"
        else -> "$known episodes"
    }
}

fun daysToClearLabel(days: Int?, goal: Int): String = when {
    days == null -> "Episode count TBA"
    days <= 0 -> "Backlog clear"
    days == 1 -> "~1 day at ${dailyGoalDescription(goal)}"
    else -> "~$days days at ${dailyGoalDescription(goal)}"
}

fun pickActionLabel(pick: PlanPick): String =
    if (pick.kind == PlanPickKind.START) "Start EP ${pick.nextEpisode}" else "Watch EP ${pick.nextEpisode}"

fun pickMetaLine(pick: PlanPick): String {
    val parts = mutableListOf("EP ${pick.nextEpisode}")
    val remaining = pick.remainingEpisodes
    if (remaining != null) {
        parts += if (remaining == 1) "1 left" else "$remaining left"
    } else {
        parts += "episodes TBA"
    }
    parts += "~${formatMinutes(pick.estimatedMinutes)}"
    return parts.joinToString(" · ")
}

fun queueMetaLine(row: BacklogRow): String {
    val remaining = row.remainingEpisodes
    return if (remaining != null) {
        val episodes = if (remaining == 1) "1 episode" else "$remaining episodes"
        "$episodes left · ~${formatMinutes(row.estimatedMinutes ?: 0)}"
    } else {
        "Episode count TBA"
    }
}

fun balanceLabel(watchedToday: Int, goal: Int): String {
    val remaining = (goal - watchedToday).coerceAtLeast(0)
    return when {
        remaining == 0 -> "Done for today"
        remaining == 1 -> "1 episode to hit today's goal"
        else -> "$remaining episodes to hit today's goal"
    }
}

fun dailyGoalProgress(watchedToday: Int, goal: Int): Float =
    if (goal <= 0) 0f else (watchedToday.toFloat() / goal.toFloat()).coerceIn(0f, 1f)

fun goalReachedMessage(watchedToday: Int, goal: Int): String {
    val safeWatched = watchedToday.coerceAtLeast(0)
    val safeGoal = goal.coerceAtLeast(1)
    return "You logged $safeWatched today and hit your goal of $safeGoal. Anything else is bonus."
}

fun queueActionLabel(row: BacklogRow): String {
    val nextEpisode = row.item.entry.currentEpisode + 1
    return if (row.item.entry.currentEpisode > 0) "Watch EP $nextEpisode" else "Start EP $nextEpisode"
}

fun todayPlanSubtitle(plan: WatchPlan): String = when {
    plan.backlogCount == 0 && plan.watchingCount > 0 -> "Keep your in-progress shows moving; nothing left in Planning"
    plan.backlogCount == 0 -> "No Planning titles yet"
    plan.watchingCount > 0 -> "In-progress first, then short picks from your backlog"
    else -> "Short, well-rated Planning picks, one episode at a time"
}

fun queueSubtitle(plan: WatchPlan): String =
    "${plan.backlogCount} planned · ${backlogEpisodesLabel(plan.backlogEpisodes, plan.backlogUnknownCount)}"

enum class PlanEmptyAction { SYNC_ANILIST }

data class PlanEmptyPresentation(
    val title: String,
    val message: String,
    val actionLabel: String? = null,
    val action: PlanEmptyAction? = null,
)

fun planEmptyPresentation(plan: WatchPlan): PlanEmptyPresentation = when {
    !plan.hasAnything && !plan.goalReached -> PlanEmptyPresentation(
        title = "Your watch plan is ready",
        message = "Sync your AniList Planning list or add shows to your library, then Vapour picks your next episode.",
        actionLabel = PLAN_SYNC_LABEL,
        action = PlanEmptyAction.SYNC_ANILIST,
    )
    plan.goalReached -> PlanEmptyPresentation(
        title = "Today's goal is done",
        message = "You've hit your daily goal. Anything else is bonus — come back tomorrow for a fresh plan.",
    )
    plan.skippedTodayCount > 0 -> PlanEmptyPresentation(
        title = "No more picks today",
        message = "You skipped today's picks. They'll be back in tomorrow's plan.",
    )
    else -> PlanEmptyPresentation(
        title = "Nothing to watch yet",
        message = "Add or start a show in your library and Vapour will build today's plan around it.",
    )
}

fun watchPlanRowSummary(planningCount: Int, watchingCount: Int): String = when {
    planningCount > 0 && watchingCount > 0 ->
        "$planningCount planned · $watchingCount watching — build today's plan"
    planningCount > 0 ->
        "$planningCount planned — clear your backlog one episode at a time"
    watchingCount > 0 ->
        "$watchingCount watching — keep the streak going"
    else ->
        "Pick a few shows and Vapour plans your next episode"
}
