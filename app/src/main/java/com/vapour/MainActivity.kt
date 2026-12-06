package com.vapour

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.vapour.data.AnimePalette
import com.vapour.data.DemoData
import com.vapour.data.PaletteExtractor
import com.vapour.data.WatchStatus
import com.vapour.theme.ImageShape
import com.vapour.theme.TextMuted
import com.vapour.theme.TextPrimary
import com.vapour.theme.TextSecondary
import com.vapour.theme.VapourText
import com.vapour.theme.VapourTheme
import com.vapour.ui.components.AppBackdrop
import com.vapour.ui.components.GlassCard
import com.vapour.ui.components.SectionCard
import com.vapour.ui.components.glass
import com.vapour.ui.components.innerTopHighlight

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            VapourTheme {
                FoundationPreview()
            }
        }
    }
}

/**
 * Temporary Phase 1 harness. It exercises the palette pipeline, the glass
 * shading and the animated backdrop end to end; AppRoot and Home replace it
 * in Phase 3.
 */
@Composable
private fun FoundationPreview() {
    val samples = remember {
        listOf(
            "vapour-aurora" to "https://picsum.photos/seed/vapour-aurora/400/600",
            "vapour-ember" to "https://picsum.photos/seed/vapour-ember/400/600",
            "vapour-tide" to "https://picsum.photos/seed/vapour-tide/400/600",
        )
    }
    var index by rememberSaveable { mutableIntStateOf(0) }
    val sample = samples[index]
    var palette by remember { mutableStateOf(PaletteExtractor.fallback(sample.first)) }
    val context = LocalContext.current
    val counts = remember { DemoData.animes.groupingBy { it.status }.eachCount() }

    LaunchedEffect(sample.first) {
        palette = PaletteExtractor.of(context, sample.first, sample.second)
    }

    AppBackdrop(palette = palette) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PHASE 01",
                        style = VapourText.overline,
                        color = TextMuted,
                    )
                    Text(
                        text = "Vapour",
                        style = VapourText.screenTitle,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Palette and glass foundation",
                        style = VapourText.meta,
                        color = TextSecondary,
                    )
                    Text(
                        text = "${counts[WatchStatus.PLANNED] ?: 0} planned · " +
                            "${counts[WatchStatus.WATCHING] ?: 0} watching · " +
                            "${counts[WatchStatus.COMPLETED] ?: 0} completed · " +
                            "${counts[WatchStatus.DROPPED] ?: 0} dropped",
                        style = VapourText.caption,
                        color = TextMuted,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .glass(palette, CircleShape)
                        .innerTopHighlight(CircleShape),
                )
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = sample.second,
                        contentDescription = null,
                        modifier = Modifier
                            .size(width = 88.dp, height = 132.dp)
                            .clip(ImageShape),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "POSTER PALETTE",
                            style = VapourText.overline,
                            color = TextMuted,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent),
                            )
                            Text(
                                text = sample.first,
                                style = VapourText.caption,
                                color = TextPrimary,
                            )
                        }
                        Text(
                            text = "Glow, rim, wash and indicator all crossfade in 600ms.",
                            style = VapourText.body,
                            color = TextSecondary,
                        )
                        Text(
                            text = "NEXT PALETTE",
                            style = VapourText.chip,
                            color = palette.accent,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.accent.copy(alpha = 0.14f))
                                .border(1.dp, palette.accent.copy(alpha = 0.34f), CircleShape)
                                .clickable { index = (index + 1) % samples.size }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "SHADING",
                    style = VapourText.overline,
                    color = TextMuted,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Lit top edge, gradient rim, tinted shadow.",
                    style = VapourText.value,
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(16.dp))
                SectionCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "INNER TILE",
                        style = VapourText.overline,
                        color = TextMuted,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "TileFill, 20dp radius, 1dp 5% rim, no shadow",
                        style = VapourText.caption,
                        color = TextSecondary,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PaletteSwatch("ACCENT", palette.accent, Modifier.weight(1f))
                PaletteSwatch("WASH", palette.wash, Modifier.weight(1f))
                PaletteSwatch("SEED", palette.seed, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PaletteSwatch(label: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(ImageShape)
                .background(color),
        )
        Text(
            text = label,
            style = VapourText.overline,
            color = TextMuted,
        )
    }
}