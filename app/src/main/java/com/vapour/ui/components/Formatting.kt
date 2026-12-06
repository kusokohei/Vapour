package com.vapour.ui.components

import com.vapour.data.Anime
import com.vapour.data.WatchStatus
import kotlin.math.round

fun WatchStatus.title(): String = when (this) {
    WatchStatus.PLANNED -> "Planned"
    WatchStatus.WATCHING -> "Watching"
    WatchStatus.COMPLETED -> "Completed"
    WatchStatus.DROPPED -> "Dropped"
}

fun Anime.shortMeta(): String =
    if (episodes <= 1) "$format · $year · $episodeLength"
    else "$format · $year · $episodes eps"

fun Anime.progressLabel(): String = when (status) {
    WatchStatus.WATCHING -> "Episode $progress of $episodes"
    WatchStatus.COMPLETED -> "Completed"
    WatchStatus.DROPPED -> "Dropped at episode $progress"
    WatchStatus.PLANNED -> "Not started"
}

/** Always one decimal, independent of the device locale. */
fun scoreText(value: Double): String {
    val tenths = round(value * 10.0).toInt()
    return "${tenths / 10}.${tenths % 10}"
}
