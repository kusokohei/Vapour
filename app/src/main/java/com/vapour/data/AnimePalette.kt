package com.vapour.data

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The four colours one anime may contribute to the interface.
 * Text is never tinted with these values.
 */
data class AnimePalette(
    val accent: Color,
    val glow: Color,
    val wash: Color,
    val seed: Color,
) {
    companion object {
        /** Neutral world used before a poster has been sampled. */
        val Neutral = AnimePalette(
            accent = Color(0xFF7F9DF0),
            glow = Color(0xFF7F9DF0).copy(alpha = 0.22f),
            wash = Color(0xFF1A2231),
            seed = Color(0xFF7F9DF0),
        )
    }
}

/**
 * Current animated palette. AppBackdrop publishes it so every descendant
 * (rings, chips, indicators, shadows) crossfades with the page.
 */
val LocalAnimePalette = staticCompositionLocalOf { AnimePalette.Neutral }