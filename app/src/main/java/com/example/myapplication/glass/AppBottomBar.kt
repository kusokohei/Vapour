package com.example.myapplication.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Floating glass bar: two text destinations and a warm Shuffle pill. The pill is
 * the only warm surface in the app, which is what makes it read as an action.
 */
@Composable
fun AppBottomBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Gap.screen, end = Gap.screen, bottom = Gap.screen + navBottom),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .glass(CardShape, fill = Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BarLabel("Home", selected == 0, { onSelect(0) }, Modifier.weight(1f))
            BarLabel("Library", selected == 1, { onSelect(1) }, Modifier.weight(1f))
            BarLabel("Search", selected == 2, { onSelect(2) }, Modifier.weight(1f))

            Box(
                modifier = Modifier
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(Ink.Warm)
                    .clickable(onClick = onShuffle)
                    .padding(horizontal = 28.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Shuffle",
                    style = Type.chip.copy(fontWeight = FontWeight.SemiBold),
                    color = Ink.OnWarm,
                )
            }
        }
    }
}

@Composable
private fun BarLabel(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dot by animateFloatAsState(targetValue = if (active) 1f else 0f, label = "barDot")

    Column(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = Type.chip.copy(fontWeight = FontWeight.SemiBold),
            color = if (active) Ink.TextPrimary else Ink.TextMuted,
        )
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .size(4.dp)
                .graphicsLayer {
                    alpha = dot
                    scaleX = dot
                    scaleY = dot
                }
                .clip(CircleShape)
                .background(Ink.Accent),
        )
    }
}