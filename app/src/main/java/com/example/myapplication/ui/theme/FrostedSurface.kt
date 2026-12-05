package com.example.myapplication.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Frosted glass for bars and floating buttons. The caller places this over content
 * that has already been drawn behind it; on Android 12+ that content is blurred, and
 * on older devices the denser scrim does the work instead.
 *
 * Note: Modifier.blur blurs the modifier's own content, so this is used for layers
 * that carry their own background rather than as a mask over siblings.
 */
@Composable
fun FrostedSurface(
    modifier: Modifier = Modifier,
    blurRadius: Dp = 20.dp,
    scrim: Color = Color(0xCC0B0B0F),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .then(if (supportsRealBlur) Modifier.blur(blurRadius) else Modifier)
            .background(scrim),
        content = content,
    )
}