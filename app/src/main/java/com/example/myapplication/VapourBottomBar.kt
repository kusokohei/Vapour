package com.example.myapplication

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.theme.Shape2
import com.example.myapplication.ui.theme.Space

/** The two destinations the app has. Everything else is an overlay. */
enum class VapourTab(val label: String) {
    HOME("Home"),
    LIBRARY("Library"),
}

/**
 * A floating bar, the way Anymex and Dantotsu hang theirs: translucent plate,
 * accent dot on the active tab, and the shuffle action sitting on the right.
 */
@Composable
fun VapourBottomBar(
    selected: VapourTab,
    onSelect: (VapourTab) -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Space.page, vertical = Space.md)
            .clip(Shape2.card)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f))
            .padding(horizontal = Space.sm, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        VapourTab.entries.forEach { tab ->
            TabItem(
                label = tab.label,
                selected = tab == selected,
                onClick = { onSelect(tab) },
                modifier = Modifier.weight(1f),
            )
        }

        Box(
            modifier = Modifier
                .clip(Shape2.pill)
                .background(MaterialTheme.colorScheme.primary)
                .clickable(onClick = onShuffle)
                .padding(horizontal = Space.lg, vertical = Space.md),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Shuffle",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun TabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "tabColor",
    )
    // A dot under the active label, growing in rather than popping.
    val dot by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        label = "tabDot",
    )

    Column(
        modifier = modifier
            .clip(Shape2.inner)
            .clickable(onClick = onClick)
            .padding(vertical = Space.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = color,
        )
        Box(
            modifier = Modifier
                .padding(top = 3.dp)
                .size(4.dp)
                .graphicsLayer {
                    alpha = dot
                    scaleX = dot
                    scaleY = dot
                }
                .clip(Shape2.pill)
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}