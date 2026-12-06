package com.vapour.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * The complete type scale. Nothing outside this object is used for app text.
 */
object VapourText {
    val overline = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.1.sp,
    )
    val value = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
    val valueXl = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold)
    val sectionTitle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold)
    val screenTitle = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold)
    val body = TextStyle(fontSize = 15.sp, lineHeight = 23.sp)
    val caption = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium)
    val chip = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium)
    val meta = TextStyle(fontSize = 14.sp)
    val score = TextStyle(fontSize = 23.sp, fontWeight = FontWeight.Bold)
}

val VapourTypography = Typography(
    displayLarge = VapourText.screenTitle,
    displayMedium = VapourText.screenTitle,
    displaySmall = VapourText.sectionTitle,
    headlineLarge = VapourText.screenTitle,
    headlineMedium = VapourText.sectionTitle,
    headlineSmall = VapourText.valueXl,
    titleLarge = VapourText.valueXl,
    titleMedium = VapourText.value,
    titleSmall = VapourText.value,
    bodyLarge = VapourText.body,
    bodyMedium = VapourText.meta,
    bodySmall = VapourText.caption,
    labelLarge = VapourText.chip,
    labelMedium = VapourText.caption,
    labelSmall = VapourText.overline,
)