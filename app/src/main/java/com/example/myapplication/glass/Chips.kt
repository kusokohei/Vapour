package com.example.myapplication.glass

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/** A pill used for genres, studios and overflow counts. */
@Composable
fun PillChip(
    label: String,
    accent: Boolean = false,
    tint: Color = Ink.Accent,
    leadingIcon: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "chipPress",
    )

    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(ChipShape)
            .background(if (accent) tint.copy(alpha = 0.14f) else Ink.ChipFill)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = Type.chip,
            color = if (accent) tint else Ink.TextPrimary,
        )
    }
}

/** A pill whose background fills to the tag percentage, with a visible edge. */
@Composable
fun FillChip(label: String, percent: Int, tint: Color = Ink.Accent) {
    val target = (percent.coerceIn(0, 100)) / 100f
    val fill by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 500),
        label = "tagFill",
    )

    Box(
        modifier = Modifier
            .clip(ChipShape)
            .background(Ink.ChipFill)
            .drawBehind {
                val w = size.width * fill
                val edge = 1.dp.toPx()
                drawRect(tint.copy(alpha = 0.22f), size = Size(w, size.height))
                // The boundary line is what makes the fill readable as a percentage.
                drawRect(
                    color = tint.copy(alpha = 0.55f),
                    size = Size(edge, size.height),
                    topLeft = Offset(w - edge / 2f, 0f),
                )
            }
            .padding(horizontal = 16.dp, vertical = 9.dp),
    ) {
        Text(
            text = label + " " + percent + "%",
            style = Type.chip,
            color = Ink.TextPrimary,
        )
    }
}
