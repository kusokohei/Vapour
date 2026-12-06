package com.vapour.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.vapour.data.AnimePalette
import com.vapour.data.LocalAnimePalette

private val VapourDarkScheme = darkColorScheme(
    primary = BrandAccent,
    onPrimary = BgBottom,
    primaryContainer = Color(0xFF24314C),
    onPrimaryContainer = TextPrimary,
    secondary = Warm,
    onSecondary = OnWarm,
    tertiary = BrandAccent,
    onTertiary = BgBottom,
    background = BgBottom,
    onBackground = TextPrimary,
    surface = Color(0xFF121A28),
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFF232E40),
    onSurfaceVariant = TextSecondary,
    outline = BorderBright,
    outlineVariant = BorderDim,
    error = Color(0xFFE08A8A),
    onError = BgBottom,
    scrim = Color(0x99060A12),
)

/** Always dark, never dynamic. Screens may supply an anime palette via AppBackdrop. */
@Composable
fun VapourTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAnimePalette provides AnimePalette.Neutral) {
        MaterialTheme(
            colorScheme = VapourDarkScheme,
            typography = VapourTypography,
            shapes = VapourShapes,
            content = content,
        )
    }
}