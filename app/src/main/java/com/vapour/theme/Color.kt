package com.vapour.theme

import androidx.compose.ui.graphics.Color

// Surfaces are never pure black and are never flat.
val BgTop = Color(0xFF1A2231)
val BgBottom = Color(0xFF0D1320)

// Glass fills and rims.
val GlassTop = Color.White.copy(alpha = 0.075f)
val GlassBottom = Color.White.copy(alpha = 0.03f)
val BorderBright = Color.White.copy(alpha = 0.16f)
val BorderDim = Color.White.copy(alpha = 0.04f)
val TileFill = Color.White.copy(alpha = 0.06f)
val ChipFill = Color.White.copy(alpha = 0.06f)
val ChipFillHigh = Color.White.copy(alpha = 0.11f)

// Text. These values are never tinted by an anime palette.
val TextPrimary = Color(0xFFEDF2FB)
val TextSecondary = Color(0xFFA7B4C9)
val TextMuted = Color(0xFF8B98AD)

// Accents that do not come from a poster.
val BrandAccent = Color(0xFF7F9DF0)
val Warm = Color(0xFFF0B27A)
val OnWarm = Color(0xFF1A1208)