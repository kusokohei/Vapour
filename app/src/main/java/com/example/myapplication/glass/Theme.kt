package com.example.myapplication.glass

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Every colour in the app. There is one accent and one warm tone for Shuffle. */
object Ink {
    val BgTop = Color(0xFF1A2231)
    val BgBottom = Color(0xFF0D1320)
    val Glow = Color(0xFF2E4370)
    val GlassFill = Color.White.copy(alpha = 0.05f)
    val GlassBorder = Color.White.copy(alpha = 0.09f)
    val GlassTop = Color.White.copy(alpha = 0.075f)
    val GlassBottom = Color.White.copy(alpha = 0.03f)
    val BorderBright = Color.White.copy(alpha = 0.16f)
    val BorderDim = Color.White.copy(alpha = 0.04f)
    val TileFill = Color.White.copy(alpha = 0.06f)
    val ChipFill = Color.White.copy(alpha = 0.06f)
    val ChipFillHigh = Color.White.copy(alpha = 0.10f)
    val TextPrimary = Color(0xFFEDF2FB)
    val TextSecondary = Color(0xFFA7B4C9)
    val TextMuted = Color(0xFF8B98AD)
    val Accent = Color(0xFF7F9DF0)
    val AccentDim = Color(0xFF5C6B85)
    val AccentSoft = Accent.copy(alpha = 0.14f)
    val Warm = Color(0xFFF0B27A)
    val OnWarm = Color(0xFF1A1208)
}

/** One spring and four durations, used everywhere. */
object Motion {
    val springy: SpringSpec<Float> = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow)
    const val press = 150
    const val state = 250
    const val expand = 400
    const val palette = 600
}

val CardShape = RoundedCornerShape(28.dp)
val TileShape = RoundedCornerShape(20.dp)
val ImageShape = RoundedCornerShape(16.dp)
val ChipShape = CircleShape

/** Spacing scale. Screen edges, card insets, and the gaps between them. */
object Gap {
    val screen = 16.dp
    val card = 20.dp
    val between = 16.dp
    val grid = 12.dp
    val tileH = 16.dp
    val tileV = 14.dp
}

/** The type scale: quiet overlines, bold values, muted captions. */
object Type {
    val overline = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        letterSpacing = 1.1.sp,
        lineHeight = 14.sp,
    )
    val value = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
    )
    val valueXl = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 28.sp,
    )
    val screenTitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
    )
    val sectionTitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    )
    val body = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp,
    )
    val caption = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 17.sp,
    )
    val chip = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
    )
    val meta = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
    )
    val score = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp,
    )
}

private val AppTypography = Typography(
    displaySmall = Type.valueXl,
    headlineMedium = Type.sectionTitle,
    headlineSmall = Type.sectionTitle,
    titleLarge = Type.value,
    titleMedium = Type.value,
    titleSmall = Type.caption,
    bodyLarge = Type.body,
    bodyMedium = Type.body,
    bodySmall = Type.caption,
    labelLarge = Type.chip,
    labelMedium = Type.meta,
    labelSmall = Type.overline,
)

private val AppShapes = Shapes(
    small = TileShape,
    medium = CardShape,
    large = CardShape,
)

private val AppScheme = darkColorScheme(
    background = Ink.BgBottom,
    surface = Ink.GlassFill,
    onBackground = Ink.TextPrimary,
    onSurface = Ink.TextPrimary,
    onSurfaceVariant = Ink.TextSecondary,
    primary = Ink.Accent,
    onPrimary = Ink.OnWarm,
    secondary = Ink.AccentDim,
    tertiary = Ink.Warm,
    outline = Ink.GlassBorder,
)

/** Always dark. The system theme is deliberately ignored. */
@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}