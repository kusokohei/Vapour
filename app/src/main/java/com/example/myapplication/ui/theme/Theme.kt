package com.example.myapplication.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// The app is always dark, so one scheme is all we need.
private val VapourDarkScheme = darkColorScheme(
    primary = VapourPrimary,
    onPrimary = VapourOnPrimary,
    secondary = VapourSecondary,
    onSecondary = VapourBackground,
    background = VapourBackground,
    onBackground = VapourOnBackground,
    surface = VapourSurface,
    onSurface = VapourOnSurface,
    surfaceVariant = VapourSurfaceVariant,
    onSurfaceVariant = VapourOnSurfaceVariant,
    error = VapourError,
    onError = VapourBackground,
)

/** Always dark, always our colours - no dynamic colour, no light scheme. */
@Composable
fun MyApplicationTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VapourDarkScheme,
        typography = Typography,
        content = content,
    )
}