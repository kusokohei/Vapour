package com.vapour.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val ImageShape = RoundedCornerShape(16.dp)
val TileShape = RoundedCornerShape(20.dp)
val CardShape = RoundedCornerShape(28.dp)
val SheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

val VapourShapes = Shapes(
    extraSmall = ImageShape,
    small = ImageShape,
    medium = TileShape,
    large = CardShape,
    extraLarge = CardShape,
)