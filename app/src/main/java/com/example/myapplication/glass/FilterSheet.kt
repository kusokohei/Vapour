package com.example.myapplication.glass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Genre, format and year in one sheet, with a live count on the apply button. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(
    status: WatchStatus,
    initial: LibraryFilters,
    query: String,
    onDismiss: () -> Unit,
    onApply: (LibraryFilters) -> Unit,
) {
    var draft by remember { mutableStateOf(initial) }

    val genres = remember { AnimeStore.genres() }
    val formats = remember { AnimeStore.formats() }
    val years = remember { AnimeStore.years() }
    val count = AnimeStore.countMatching(status, query, draft)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Ink.BgTop,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Gap.screen)
                .padding(bottom = 32.dp),
        ) {
            Text("Filters", style = Type.sectionTitle, color = Ink.TextPrimary)
            Spacer(Modifier.height(Gap.card))

            FilterGroup("Genre") {
                genres.forEach { genre ->
                    PillChip(
                        label = genre,
                        accent = genre in draft.genres,
                        onClick = { draft = draft.copy(genres = draft.genres.toggle(genre)) },
                    )
                }
            }

            Spacer(Modifier.height(Gap.between))

            FilterGroup("Format") {
                formats.forEach { format ->
                    PillChip(
                        label = format,
                        accent = format in draft.formats,
                        onClick = { draft = draft.copy(formats = draft.formats.toggle(format)) },
                    )
                }
            }

            Spacer(Modifier.height(Gap.between))

            FilterGroup("Year") {
                years.forEach { year ->
                    val label = year.toString()
                    PillChip(
                        label = label,
                        accent = year in draft.years,
                        onClick = { draft = draft.copy(years = draft.years.toggle(year)) },
                    )
                }
            }

            Spacer(Modifier.height(Gap.card))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PillChip(
                    label = "Reset",
                    onClick = { draft = LibraryFilters() },
                )
                PillChip(
                    label = "Show " + count,
                    accent = true,
                    onClick = { onApply(draft) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterGroup(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(title.uppercase(), style = Type.overline, color = Ink.TextMuted)
        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            content()
        }
    }
}

private fun <T> Set<T>.toggle(value: T): Set<T> =
    if (contains(value)) this - value else this + value