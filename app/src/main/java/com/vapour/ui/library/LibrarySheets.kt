package com.vapour.ui.library

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.vapour.data.AnimeSort
import com.vapour.data.LibraryFilters
import com.vapour.data.LocalAnimePalette
import com.vapour.data.WatchStatus
import com.vapour.theme.BgBottom
import com.vapour.theme.BorderDim
import com.vapour.theme.ChipFill
import com.vapour.theme.SheetShape
import com.vapour.theme.TextMuted
import com.vapour.theme.TextPrimary
import com.vapour.theme.TextSecondary
import com.vapour.theme.TileShape
import com.vapour.theme.VapourText
import com.vapour.ui.components.GlassIconButton
import com.vapour.ui.components.PrimaryButton
import com.vapour.ui.components.QuietButton
import com.vapour.ui.components.glass
import com.vapour.ui.components.innerTopHighlight
import com.vapour.ui.components.title

private fun <T> Set<T>.toggle(value: T): Set<T> =
    if (value in this) this - value else this + value

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(
    status: WatchStatus,
    initial: LibraryFilters,
    genres: List<String>,
    formats: List<String>,
    years: List<Int>,
    countFor: (LibraryFilters) -> Int,
    onApply: (LibraryFilters) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalAnimePalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(initial) { mutableStateOf(initial) }
    val count = countFor(draft)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        contentColor = TextPrimary,
        scrimColor = BgBottom.copy(alpha = 0.72f),
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glass(palette, SheetShape)
                .innerTopHighlight(SheetShape)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.20f)),
            )
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(text = "Filters", style = VapourText.valueXl, color = TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Narrow ${status.title().lowercase()} by genre, format and year.",
                        style = VapourText.caption,
                        color = TextMuted,
                    )
                }
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close filters",
                    onClick = onDismiss,
                )
            }
            Spacer(Modifier.height(16.dp))
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                FilterGroup(
                    title = "GENRES",
                    values = genres,
                    selected = draft.genres,
                    label = { it },
                    onToggle = { genre ->
                        draft = draft.copy(genres = draft.genres.toggle(genre))
                    },
                )
                FilterGroup(
                    title = "FORMATS",
                    values = formats,
                    selected = draft.formats,
                    label = { it },
                    onToggle = { format ->
                        draft = draft.copy(formats = draft.formats.toggle(format))
                    },
                )
                FilterGroup(
                    title = "YEARS",
                    values = years,
                    selected = draft.years,
                    label = { it.toString() },
                    onToggle = { year ->
                        draft = draft.copy(years = draft.years.toggle(year))
                    },
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuietButton(
                    text = "Clear all",
                    onClick = { draft = LibraryFilters() },
                )
                PrimaryButton(
                    text = if (count == 1) "Show 1 result" else "Show $count results",
                    onClick = { onApply(draft) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> FilterGroup(
    title: String,
    values: List<T>,
    selected: Set<T>,
    label: (T) -> String,
    onToggle: (T) -> Unit,
) {
    Text(text = title, style = VapourText.overline, color = TextMuted)
    Spacer(Modifier.height(8.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        values.forEach { value ->
            FilterChip(
                label = label(value),
                selected = value in selected,
                onClick = { onToggle(value) },
            )
        }
    }
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun FilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalAnimePalette.current
    val background by animateColorAsState(
        targetValue = if (selected) palette.accent.copy(alpha = 0.16f) else ChipFill,
        animationSpec = tween(150),
        label = "filter-background",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.accent.copy(alpha = 0.36f) else BorderDim,
        animationSpec = tween(150),
        label = "filter-border",
    )
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(background)
            .border(1.dp, borderColor, CircleShape)
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onClick() })
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(14.dp),
            )
        }
        Text(
            text = label,
            style = VapourText.chip,
            color = if (selected) palette.accent else TextSecondary,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortSheet(
    selected: AnimeSort,
    onSelect: (AnimeSort) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalAnimePalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val options = listOf(
        AnimeSort.RECENT,
        AnimeSort.TITLE,
        AnimeSort.SCORE,
        AnimeSort.POPULARITY,
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        contentColor = TextPrimary,
        scrimColor = BgBottom.copy(alpha = 0.72f),
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glass(palette, SheetShape)
                .innerTopHighlight(SheetShape)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.20f)),
            )
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(text = "Sort by", style = VapourText.valueXl, color = TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Order the current tab.",
                        style = VapourText.caption,
                        color = TextMuted,
                    )
                }
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close sort options",
                    onClick = onDismiss,
                )
            }
            Spacer(Modifier.height(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEach { option ->
                    val isSelected = option == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(TileShape)
                            .background(
                                if (isSelected) palette.accent.copy(alpha = 0.12f) else Color.Transparent,
                            )
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { onSelect(option) },
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = option.label,
                            style = VapourText.body,
                            color = if (isSelected) palette.accent else TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
