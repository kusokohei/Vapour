package com.example.myapplication.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * One spacing scale and one corner scale for the whole app.
 * Every screen reads these instead of inventing its own 18.dp, so padding stops
 * drifting between cards.
 */
object Space {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 28.dp
    /** Horizontal gutter for full-width page content. */
    val page = 16.dp
    /** Gap between stacked cards. */
    val stack = 10.dp
}

object Shape2 {
    /** Hero cards, sheets. */
    val card = RoundedCornerShape(24.dp)
    /** Inner elements: rows, images inside a card. */
    val inner = RoundedCornerShape(16.dp)
    /** Poster thumbnails. */
    val poster = RoundedCornerShape(14.dp)
    /** Chips and pills. */
    val pill = RoundedCornerShape(50)
}

/** Letter spacing for the small uppercase labels that structure each card. */
val LABEL_TRACKING = 1.2.sp

/** Standard duration for a UI transition. */
const val MOTION_MS = 260