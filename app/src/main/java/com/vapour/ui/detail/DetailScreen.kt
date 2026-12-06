package com.vapour.ui.detail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RectangleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vapour.data.Anime
import com.vapour.data.LocalAnimePalette
import com.vapour.data.PaletteExtractor
import com.vapour.data.Rank
import com.vapour.data.Tag
import com.vapour.data.WatchStatus
import com.vapour.theme.BgBottom
import com.vapour.theme.BgTop
import com.vapour.theme.BorderDim
import com.vapour.theme.CardShape
import com.vapour.theme.ChipFill
import com.vapour.theme.ImageShape
import com.vapour.theme.TextMuted
import com.vapour.theme.TextPrimary
import com.vapour.theme.TextSecondary
import com.vapour.theme.VapourText
import com.vapour.ui.components.ErrorState
import com.vapour.ui.components.GlassCard
import com.vapour.ui.components.GlassIconButton
import com.vapour.ui.components.MetaChip
import com.vapour.ui.components.PosterCard
import com.vapour.ui.components.PrimaryButton
import com.vapour.ui.components.ProgressTrack
import com.vapour.ui.components.QuietButton
import com.vapour.ui.components.ScorePill
import com.vapour.ui.components.SectionCard
import com.vapour.ui.components.SectionHeader
import com.vapour.ui.components.ShimmerBox
import com.vapour.ui.components.StatusBadge
import com.vapour.ui.components.VapourImage
import com.vapour.ui.components.progressLabel
import com.vapour.ui.components.title
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private enum class DetailPhase { Loading, Content, Error }

/**
 * The full-screen detail page. It owns its scroll position and watch controls;
 * the route itself is a hand-written stack in AppRoot.
 */
@Composable
fun DetailScreen(
    store: DetailStore,
    onBack: () -> Unit,
    onOpenAnime: (Anime) -> Unit,
    onPaletteRequest: (Anime) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val palette = LocalAnimePalette.current

    LaunchedEffect(store) { store.load() }
    LaunchedEffect(store.anime?.id) {
        store.anime?.let(onPaletteRequest)
    }
    LaunchedEffect(store.similar) {
        if (store.similar.isNotEmpty()) {
            PaletteExtractor.prefetch(
                context,
                store.similar.map { it.id to it.imageUrl },
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgTop, BgBottom)))
            .background(palette.wash.copy(alpha = 0.18f))
            .navigationBarsPadding(),
    ) {
        val phase = when {
            store.anime != null -> DetailPhase.Content
            store.error != null -> DetailPhase.Error
            else -> DetailPhase.Loading
        }
        AnimatedContent(
            targetState = phase,
            transitionSpec = {
                fadeIn(tween(250)) togetherWith fadeOut(tween(150))
            },
            label = "detail-state",
            modifier = Modifier.fillMaxSize(),
        ) { state ->
            when (state) {
                DetailPhase.Content -> DetailContent(
                    anime = store.anime!!,
                    listState = store.scrollState,
                    similar = store.similar,
                    similarLoading = store.similarLoading,
                    similarStarted = store.similarStarted,
                    similarError = store.similarError,
                    onOpenAnime = onOpenAnime,
                    onRetrySimilar = { scope.launch { store.retrySimilar() } },
                    onStatus = store::selectStatus,
                    onStep = store::stepProgress,
                    onAdvance = store::advance,
                )
                DetailPhase.Error -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ErrorState(
                        message = store.error ?: "Could not open this title.",
                        onRetry = { scope.launch { store.retry() } },
                    )
                }
                DetailPhase.Loading -> DetailSkeleton()
            }
        }

        DetailTopBar(
            onBack = onBack,
            status = store.anime?.status,
            modifier = Modifier.align(Alignment.TopStart),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailContent(
    anime: Anime,
    listState: LazyListState,
    similar: List<Anime>,
    similarLoading: Boolean,
    similarStarted: Boolean,
    similarError: Boolean,
    onOpenAnime: (Anime) -> Unit,
    onRetrySimilar: () -> Unit,
    onStatus: (WatchStatus) -> Unit,
    onStep: (Int) -> Unit,
    onAdvance: () -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 40.dp),
    ) {
        item(key = "detail-hero") {
            DetailHero(anime)
        }
        item(key = "detail-body") {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(16.dp))
                GenreRow(anime.genres)
                Spacer(Modifier.height(20.dp))
                WatchControlCard(
                    anime = anime,
                    onStatus = onStatus,
                    onStep = onStep,
                    onAdvance = onAdvance,
                )
                Spacer(Modifier.height(32.dp))
                RankingsSection(anime.ranks)
                Spacer(Modifier.height(32.dp))
                StorySection(anime.synopsis)
                Spacer(Modifier.height(32.dp))
                TagsSection(anime.tags)
                Spacer(Modifier.height(32.dp))
                InformationSection(anime)
                Spacer(Modifier.height(32.dp))
                SimilarSection(
                    genre = anime.primaryGenre,
                    items = similar,
                    loading = similarLoading,
                    started = similarStarted,
                    failed = similarError,
                    onRetry = onRetrySimilar,
                    onOpenAnime = onOpenAnime,
                )
            }
        }
    }
}

@Composable
private fun DetailTopBar(
    onBack: () -> Unit,
    status: WatchStatus?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        BgBottom.copy(alpha = 0.84f),
                        BgBottom.copy(alpha = 0.32f),
                        Color.Transparent,
                    ),
                ),
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassIconButton(
            icon = Icons.Rounded.ArrowBack,
            contentDescription = "Back",
            onClick = onBack,
        )
        Spacer(Modifier.weight(1f))
        if (status != null) {
            StatusBadge(status = status)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailHero(anime: Anime) {
    val palette = LocalAnimePalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(420.dp)
            .background(BgTop),
    ) {
        VapourImage(
            url = anime.heroUrl,
            widthPx = 1200,
            heightPx = 675,
            contentDescription = anime.title,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to BgBottom.copy(alpha = 0.58f),
                        0.22f to Color.Transparent,
                        0.58f to Color.Transparent,
                        0.82f to BgBottom.copy(alpha = 0.72f),
                        1.0f to BgBottom,
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .width(2.dp)
                        .height(12.dp)
                        .background(palette.accent, CircleShape),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = anime.primaryGenre.uppercase() + " · " + anime.year,
                    style = VapourText.overline,
                    color = palette.accent,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = anime.title,
                style = VapourText.screenTitle,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ScorePill(score = anime.score)
                MetaChip(anime.scoreLabel)
                MetaChip(memberCount(anime.members) + " members")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GenreRow(genres: List<String>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        genres.forEach { genre ->
            MetaChip(genre)
        }
    }
}

@Composable
private fun WatchControlCard(
    anime: Anime,
    onStatus: (WatchStatus) -> Unit,
    onStep: (Int) -> Unit,
    onAdvance: () -> Unit,
) {
    val palette = LocalAnimePalette.current
    val episodes = anime.episodes.coerceAtLeast(1)
    val percent = (anime.progressFraction * 100f).roundToInt()

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "YOUR LIST",
                    style = VapourText.overline,
                    color = palette.accent,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = anime.status.title(),
                    style = VapourText.valueXl,
                    color = TextPrimary,
                )
            }
            Text(
                text = percent.toString() + "%",
                style = VapourText.valueXl,
                color = palette.accent,
            )
        }

        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            WatchStatus.entries.forEach { status ->
                StatusChoice(
                    status = status,
                    selected = status == anime.status,
                    onClick = { onStatus(status) },
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (anime.status == WatchStatus.COMPLETED) {
                        episodes.toString() + " episodes · complete"
                    } else {
                        anime.progressLabel()
                    },
                    style = VapourText.caption,
                    color = TextSecondary,
                    maxLines = 1,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = supportingLine(anime),
                    style = VapourText.caption,
                    color = TextMuted,
                    maxLines = 1,
                )
            }
            if (anime.status == WatchStatus.WATCHING) {
                StepButton(
                    icon = Icons.Rounded.Remove,
                    contentDescription = "Previous episode",
                    enabled = anime.progress > 1,
                    onClick = { onStep(-1) },
                )
                Spacer(Modifier.width(8.dp))
                StepButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Next episode",
                    enabled = anime.progress < episodes,
                    onClick = { onStep(1) },
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        ProgressTrack(fraction = anime.progressFraction)
        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            text = primaryAction(anime),
            onClick = onAdvance,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun RowScope.StatusChoice(
    status: WatchStatus,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalAnimePalette.current
    val background by animateColorAsState(
        targetValue = if (selected) palette.accent.copy(alpha = 0.20f) else ChipFill,
        animationSpec = tween(durationMillis = 150),
        label = "status-background",
    )
    val rim by animateColorAsState(
        targetValue = if (selected) palette.accent.copy(alpha = 0.55f) else BorderDim,
        animationSpec = tween(durationMillis = 150),
        label = "status-rim",
    )
    Box(
        modifier = Modifier
            .weight(1f)
            .height(44.dp)
            .clip(CircleShape)
            .background(background)
            .border(1.dp, rim, CircleShape)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = status.title(),
            style = VapourText.caption,
            color = if (selected) palette.accent else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StepButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalAnimePalette.current
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (enabled) ChipFill else Color.White.copy(alpha = 0.03f))
            .border(1.dp, BorderDim, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) palette.accent else TextMuted.copy(alpha = 0.35f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun RankingsSection(ranks: List<Rank>) {
    SectionHeader(
        title = "Rankings",
        supporting = "Where it lands on AniList",
    )
    Spacer(Modifier.height(12.dp))
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
    ) {
        if (ranks.isEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RankIcon()
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Not ranked yet",
                        style = VapourText.chip,
                        color = TextPrimary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "It is still finding its audience.",
                        style = VapourText.caption,
                        color = TextMuted,
                    )
                }
            }
        } else {
            ranks.forEachIndexed { index, rank ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RankIcon()
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (rank.rated) "Highest rated" else "Most popular",
                            style = VapourText.chip,
                            color = TextPrimary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = rank.scope,
                            style = VapourText.caption,
                            color = TextMuted,
                        )
                    }
                    Text(
                        text = rank.place,
                        style = VapourText.valueXl,
                        color = LocalAnimePalette.current.accent,
                        maxLines = 1,
                    )
                }
                if (index != ranks.lastIndex) {
                    Spacer(Modifier.height(12.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color.White.copy(alpha = 0.06f)),
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun RankIcon() {
    val palette = LocalAnimePalette.current
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(ChipFill),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun StorySection(synopsis: String) {
    SectionHeader(
        title = "Story",
        supporting = "The premise",
    )
    Spacer(Modifier.height(12.dp))
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp),
    ) {
        Text(
            text = synopsis,
            style = VapourText.body,
            color = TextSecondary,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagsSection(tags: List<Tag>) {
    SectionHeader(
        title = "Tags",
        supporting = "How viewers read this title",
    )
    Spacer(Modifier.height(12.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tags.forEach { tag ->
            TagChip(tag)
        }
    }
}

@Composable
private fun TagChip(tag: Tag) {
    val palette = LocalAnimePalette.current
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(ChipFill)
            .border(1.dp, BorderDim, CircleShape)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = tag.name,
            style = VapourText.caption,
            color = TextSecondary,
            maxLines = 1,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = tag.percent.toString() + "%",
            style = VapourText.overline,
            color = palette.accent,
            maxLines = 1,
        )
    }
}

@Composable
private fun InformationSection(anime: Anime) {
    val rows = listOf(
        "Format" to anime.format,
        "Episodes" to anime.episodes.toString(),
        "Episode length" to anime.episodeLength,
        "Season" to anime.season,
        "Source" to anime.source,
        "Country" to anime.country,
        "Studios" to anime.studios.joinToString(", "),
        "Popularity" to anime.popularity,
        "Members" to memberCount(anime.members),
    )
    SectionHeader(
        title = "Information",
        supporting = "At a glance",
    )
    Spacer(Modifier.height(12.dp))
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        rows.forEachIndexed { index, (label, value) ->
            InfoRow(label = label, value = value)
            if (index != rows.lastIndex) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.06f)),
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = VapourText.caption,
            color = TextMuted,
            modifier = Modifier.width(112.dp),
        )
        Text(
            text = value,
            style = VapourText.caption,
            color = TextPrimary,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SimilarSection(
    genre: String,
    items: List<Anime>,
    loading: Boolean,
    started: Boolean,
    failed: Boolean,
    onRetry: () -> Unit,
    onOpenAnime: (Anime) -> Unit,
) {
    SectionHeader(
        title = "More like this",
        supporting = "Because it shares " + genre,
    )
    Spacer(Modifier.height(12.dp))
    when {
        items.isEmpty() && (loading || !started) -> SimilarSkeleton()
        items.isEmpty() && failed -> SectionCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
        ) {
            Text(
                text = "Could not find close neighbours.",
                style = VapourText.caption,
                color = TextMuted,
            )
            Spacer(Modifier.height(8.dp))
            QuietButton(text = "Try again", onClick = onRetry)
        }
        items.isEmpty() -> SectionCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
        ) {
            Text(
                text = "No close neighbours on your shelf yet.",
                style = VapourText.caption,
                color = TextMuted,
            )
        }
        else -> LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(end = 4.dp),
        ) {
            items(items = items, key = { it.id }) { anime ->
                PosterCard(
                    anime = anime,
                    modifier = Modifier.width(132.dp),
                    onClick = { onOpenAnime(anime) },
                )
            }
        }
    }
}

@Composable
private fun SimilarSkeleton() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(3) {
            Column(Modifier.width(132.dp)) {
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2f / 3f),
                    shape = ImageShape,
                )
                Spacer(Modifier.height(8.dp))
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp),
                    shape = CircleShape,
                )
                Spacer(Modifier.height(4.dp))
                ShimmerBox(
                    modifier = Modifier
                        .width(78.dp)
                        .height(11.dp),
                    shape = CircleShape,
                )
            }
        }
    }
}

@Composable
private fun DetailSkeleton() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 40.dp),
    ) {
        item(key = "detail-skeleton-hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
            ) {
                ShimmerBox(
                    modifier = Modifier.fillMaxSize(),
                    shape = RectangleShape,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to BgBottom.copy(alpha = 0.35f),
                                0.55f to Color.Transparent,
                                1.0f to BgBottom,
                            ),
                        ),
                )
            }
        }
        item(key = "detail-skeleton-body") {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) {
                        ShimmerBox(
                            modifier = Modifier
                                .width(76.dp)
                                .height(32.dp),
                            shape = CircleShape,
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(252.dp),
                    shape = CardShape,
                )
                Spacer(Modifier.height(32.dp))
                ShimmerBox(
                    modifier = Modifier
                        .width(140.dp)
                        .height(24.dp),
                    shape = CircleShape,
                )
                Spacer(Modifier.height(12.dp))
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp),
                    shape = CardShape,
                )
                Spacer(Modifier.height(32.dp))
                ShimmerBox(
                    modifier = Modifier
                        .width(110.dp)
                        .height(24.dp),
                    shape = CircleShape,
                )
                Spacer(Modifier.height(12.dp))
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp),
                    shape = CardShape,
                )
            }
        }
    }
}

private fun primaryAction(anime: Anime): String = when (anime.status) {
    WatchStatus.PLANNED -> "Start watching"
    WatchStatus.WATCHING ->
        if (anime.progress >= anime.episodes) "Finish series"
        else "Mark episode " + (anime.progress + 1) + " watched"
    WatchStatus.COMPLETED -> "Watch again"
    WatchStatus.DROPPED -> "Resume watching"
}

private fun supportingLine(anime: Anime): String {
    val episodes = anime.episodes.coerceAtLeast(1)
    return when (anime.status) {
        WatchStatus.WATCHING -> {
            val left = (episodes - anime.progress).coerceAtLeast(0)
            if (left == 0) "You are up to date" else "$left episodes left"
        }
        WatchStatus.PLANNED -> "Ready when you are"
        WatchStatus.COMPLETED -> "You finished this one"
        WatchStatus.DROPPED -> "Pick it back up when you are ready"
    }
}

private fun memberCount(count: Int): String = when {
    count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
    count >= 1_000 -> String.format(Locale.US, "%.0fK", count / 1_000.0)
    else -> count.toString()
}
