package app.vapour.android.ui.screens.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.vapour.android.domain.plan.BacklogDropCandidate
import app.vapour.android.domain.plan.BacklogRow
import app.vapour.android.domain.plan.PlanPick
import app.vapour.android.domain.plan.WatchPlan
import app.vapour.android.ui.components.AniActionPill
import app.vapour.android.ui.components.AniContentCard
import app.vapour.android.ui.components.AniEmptyState
import app.vapour.android.ui.components.AniIconButton
import app.vapour.android.ui.components.AniProgressBar
import app.vapour.android.ui.components.AniScreenHeader
import app.vapour.android.ui.components.AniScreenScaffold
import app.vapour.android.ui.components.AniStatTile
import app.vapour.android.ui.components.Phase3NoticeCard
import app.vapour.android.ui.components.RatingBadge
import app.vapour.android.ui.components.RemoteArtwork
import app.vapour.android.ui.components.SectionHeading
import app.vapour.android.ui.theme.AniLayout
import app.vapour.android.ui.theme.AniRadius
import app.vapour.android.ui.theme.AniSpacingScale
import app.vapour.android.ui.theme.LocalAniInsets
import app.vapour.android.ui.theme.LocalAniSurfaces
import app.vapour.android.ui.theme.pressScale

/**
 * Watch Plan (Gilded Night). Derives a daily episode plan and a triage queue from the local
 * library, which is where an AniList Planning list lands after a sync. Every action writes
 * through the library repository so the change queues back to the connected provider.
 */
@Composable
fun PlanScreen(
    onBack: () -> Unit,
    onOpenAnime: (Long) -> Unit,
    viewModel: PlanViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val plan = state.plan
    var pendingDrop by remember { mutableStateOf<BacklogDropCandidate?>(null) }

    AniScreenScaffold {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = AniSpacingScale.space1,
                bottom = LocalAniInsets.current.contentBottom,
            ),
            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space3),
        ) {
            item(key = "plan_header") {
                AniScreenHeader(
                    title = PLAN_TITLE,
                    subtitle = PLAN_SUBTITLE,
                    onBack = onBack,
                    trailing = {
                        PlanSyncControl(
                            isSyncing = state.isSyncing,
                            onSync = viewModel::syncAniList,
                        )
                    },
                )
            }

            state.message?.let { message ->
                item(key = "plan_message") {
                    Phase3NoticeCard(
                        label = if (state.messageIsError) PLAN_NOTICE_ERROR_LABEL else PLAN_NOTICE_INFO_LABEL,
                        text = message,
                        onDismiss = viewModel::dismissMessage,
                        modifier = Modifier.padding(horizontal = AniLayout.screenHorizontal),
                    )
                }
            }

            if (state.isLoading) {
                item(key = "plan_loading") {
                    PlanLoadingCard(
                        modifier = Modifier.padding(horizontal = AniLayout.screenHorizontal),
                    )
                }
                return@LazyColumn
            }

            item(key = "plan_summary") {
                PlanSummaryCard(
                    plan = plan,
                    onSelectGoal = viewModel::setDailyGoal,
                    modifier = Modifier.padding(horizontal = AniLayout.screenHorizontal),
                )
            }

            item(key = "plan_today_heading") {
                SectionHeading(
                    title = PLAN_TODAY_TITLE,
                    subtitle = todayPlanSubtitle(plan),
                    modifier = Modifier.padding(top = AniSpacingScale.space2),
                )
            }

            if (plan.goalReached && plan.todayPicks.isNotEmpty()) {
                item(key = "plan_goal_reached") {
                    PlanGoalReachedCard(
                        watchedToday = plan.watchedToday,
                        dailyGoal = plan.dailyGoal,
                        modifier = Modifier.padding(horizontal = AniLayout.screenHorizontal),
                    )
                }
            }

            if (plan.todayPicks.isEmpty()) {
                item(key = "plan_today_empty") {
                    val empty = planEmptyPresentation(plan)
                    AniEmptyState(
                        icon = if (plan.goalReached) Icons.Rounded.CheckCircle else Icons.Rounded.Timelapse,
                        title = empty.title,
                        message = empty.message,
                        modifier = Modifier.padding(horizontal = AniLayout.screenHorizontal),
                        actionLabel = empty.actionLabel,
                        onAction = if (empty.action == PlanEmptyAction.SYNC_ANILIST) {
                            ({ viewModel.syncAniList() })
                        } else {
                            null
                        },
                    )
                }
            } else {
                items(
                    items = plan.todayPicks,
                    key = { pick -> "plan_pick_" + pick.item.anime.id },
                ) { pick ->
                    PlanPickCard(
                        pick = pick,
                        isBusy = pick.item.anime.id in state.busyAnimeIds,
                        onWatch = { viewModel.watchNext(pick) },
                        onSkip = { viewModel.skipToday(pick.item.anime.id) },
                        onOpen = { onOpenAnime(pick.item.anime.id) },
                        modifier = Modifier.padding(horizontal = AniLayout.screenHorizontal),
                    )
                }
            }

            if (plan.dropCandidates.isNotEmpty()) {
                item(key = "plan_drop_heading") {
                    SectionHeading(
                        title = PLAN_DROP_TITLE,
                        subtitle = PLAN_DROP_SUBTITLE,
                        modifier = Modifier.padding(top = AniSpacingScale.space2),
                    )
                }
                items(
                    items = plan.dropCandidates,
                    key = { candidate -> "plan_drop_" + candidate.item.anime.id },
                ) { candidate ->
                    PlanDropCandidateCard(
                        candidate = candidate,
                        isBusy = candidate.item.anime.id in state.busyAnimeIds,
                        onDrop = { pendingDrop = candidate },
                        onKeep = { viewModel.keepDropCandidate(candidate.item.anime.id) },
                        onOpen = { onOpenAnime(candidate.item.anime.id) },
                        modifier = Modifier.padding(horizontal = AniLayout.screenHorizontal),
                    )
                }
            }

            if (plan.backlogQueue.isNotEmpty()) {
                item(key = "plan_queue_heading") {
                    SectionHeading(
                        title = PLAN_QUEUE_TITLE,
                        subtitle = queueSubtitle(plan),
                        modifier = Modifier.padding(top = AniSpacingScale.space2),
                    )
                }
                items(
                    items = plan.backlogQueue,
                    key = { row -> "plan_queue_" + row.item.anime.id },
                ) { row ->
                    PlanQueueCard(
                        row = row,
                        isBusy = row.item.anime.id in state.busyAnimeIds,
                        onWatch = { viewModel.watchBacklog(row) },
                        onSkip = { viewModel.skipToday(row.item.anime.id) },
                        onOpen = { onOpenAnime(row.item.anime.id) },
                        modifier = Modifier.padding(horizontal = AniLayout.screenHorizontal),
                    )
                }
            }

            item(key = "plan_footer") {
                Spacer(Modifier.height(AniSpacingScale.space2))
            }
        }
    }

    pendingDrop?.let { candidate ->
        PlanDropDialog(
            candidate = candidate,
            onDismiss = { pendingDrop = null },
            onConfirm = {
                pendingDrop = null
                viewModel.dropAnime(candidate.item.anime.id)
            },
        )
    }
}

@Composable
private fun PlanSyncControl(
    isSyncing: Boolean,
    onSync: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!isSyncing) {
        AniIconButton(
            icon = Icons.Rounded.Sync,
            contentDescription = PLAN_SYNC_CONTENT_DESCRIPTION,
            onClick = onSync,
            modifier = modifier,
        )
        return
    }
    val shape = CircleShape
    val outline = MaterialTheme.colorScheme.outlineVariant
    Box(
        modifier = modifier
            .size(AniLayout.touchTargetMin)
            .clearAndSetSemantics {
                role = Role.Button
                contentDescription = PLAN_SYNC_BUSY_CONTENT_DESCRIPTION
                disabled()
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(shape)
                .background(LocalAniSurfaces.current.contentSurfaceRaised, shape)
                .border(1.dp, outline, shape),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2.dp,
            )
        }
    }
}

@Composable
private fun PlanLoadingCard(modifier: Modifier = Modifier) {
    AniContentCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(AniSpacingScale.space5),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space3),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2.dp,
            )
            Text(
                text = PLAN_LOADING_LABEL,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanSummaryCard(
    plan: WatchPlan,
    onSelectGoal: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gold = MaterialTheme.colorScheme.primary
    val progress = dailyGoalProgress(plan.watchedToday, plan.dailyGoal)
    AniContentCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        raised = true,
        contentPadding = PaddingValues(AniSpacingScale.space4),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space3),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space1),
            ) {
                Text(
                    text = todayProgressLabel(plan.watchedToday, plan.dailyGoal),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = balanceLabel(plan.watchedToday, plan.dailyGoal),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(gold.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (plan.goalReached) Icons.Rounded.CheckCircle else Icons.Rounded.Timelapse,
                    contentDescription = null,
                    tint = gold,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Spacer(Modifier.height(AniSpacingScale.space3))
        AniProgressBar(
            progress = progress,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(AniSpacingScale.space4))
        Text(
            text = "Daily goal",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(AniSpacingScale.space2))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
        ) {
            planGoalChoices().forEach { goal ->
                AniActionPill(
                    label = dailyGoalLabel(goal),
                    onClick = { onSelectGoal(goal) },
                    primary = plan.dailyGoal == goal,
                )
            }
        }
        Spacer(Modifier.height(AniSpacingScale.space4))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
        ) {
            AniStatTile(
                value = plan.backlogCount.toString(),
                label = "In backlog",
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Bookmarks,
            )
            AniStatTile(
                value = plan.backlogEpisodes.toString(),
                label = "Episodes left",
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.PlayArrow,
            )
            AniStatTile(
                value = plan.daysToClear?.toString() ?: "TBA",
                label = "Days to clear",
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Schedule,
            )
        }
        Spacer(Modifier.height(AniSpacingScale.space2))
        Text(
            text = backlogEpisodesLabel(plan.backlogEpisodes, plan.backlogUnknownCount) +
                " · " + daysToClearLabel(plan.daysToClear, plan.dailyGoal),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PlanGoalReachedCard(
    watchedToday: Int,
    dailyGoal: Int,
    modifier: Modifier = Modifier,
) {
    val gold = MaterialTheme.colorScheme.primary
    AniContentCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(AniSpacingScale.space3),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space3),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(gold.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = gold,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = PLAN_GOAL_REACHED_TITLE,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = goalReachedMessage(watchedToday, dailyGoal),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanPickCard(
    pick: PlanPick,
    isBusy: Boolean,
    onWatch: () -> Unit,
    onSkip: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val anime = pick.item.anime
    val interactionSource = remember { MutableInteractionSource() }
    AniContentCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(AniSpacingScale.space3),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pressScale(interactionSource, 0.985f)
                .clip(RoundedCornerShape(AniRadius.compact))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = "Open $anime.preferredTitle",
                    onClick = onOpen,
                ),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 76.dp, height = 108.dp)
                    .clip(RoundedCornerShape(AniRadius.control)),
            ) {
                RemoteArtwork(
                    url = anime.posterImage ?: anime.coverImage,
                    modifier = Modifier.fillMaxSize(),
                    contentDescription = "$anime.preferredTitle poster",
                    sizePx = 228 to 324,
                )
                anime.averageRating?.let { rating ->
                    RatingBadge(
                        rating = rating,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(AniSpacingScale.space1),
                    )
                }
            }
            Spacer(Modifier.width(AniSpacingScale.space3))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = anime.preferredTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(AniSpacingScale.space1))
                Text(
                    text = pickMetaLine(pick),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(AniSpacingScale.space2))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Rounded.Timelapse,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(15.dp),
                    )
                    Spacer(Modifier.width(AniSpacingScale.space2))
                    Text(
                        text = pick.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Spacer(Modifier.height(AniSpacingScale.space3))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
        ) {
            AniActionPill(
                label = if (isBusy) "Saving…" else pickActionLabel(pick),
                onClick = onWatch,
                primary = true,
                leadingIcon = Icons.Rounded.PlayArrow,
                enabled = !isBusy,
            )
            AniActionPill(
                label = "Skip today",
                onClick = onSkip,
                leadingIcon = Icons.Rounded.Close,
                enabled = !isBusy,
            )
            AniActionPill(
                label = "Details",
                onClick = onOpen,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanDropCandidateCard(
    candidate: BacklogDropCandidate,
    isBusy: Boolean,
    onDrop: () -> Unit,
    onKeep: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val anime = candidate.item.anime
    val interactionSource = remember { MutableInteractionSource() }
    AniContentCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(AniSpacingScale.space3),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pressScale(interactionSource, 0.985f)
                .clip(RoundedCornerShape(AniRadius.compact))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = "Open $anime.preferredTitle",
                    onClick = onOpen,
                ),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 64.dp, height = 92.dp)
                    .clip(RoundedCornerShape(AniRadius.control)),
            ) {
                RemoteArtwork(
                    url = anime.posterImage ?: anime.coverImage,
                    modifier = Modifier.fillMaxSize(),
                    contentDescription = "$anime.preferredTitle poster",
                    sizePx = 192 to 276,
                )
            }
            Spacer(Modifier.width(AniSpacingScale.space3))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = anime.preferredTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(AniSpacingScale.space2))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(15.dp),
                    )
                    Spacer(Modifier.width(AniSpacingScale.space2))
                    Text(
                        text = candidate.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Spacer(Modifier.height(AniSpacingScale.space3))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
        ) {
            AniActionPill(
                label = "Drop",
                onClick = onDrop,
                leadingIcon = Icons.Rounded.DeleteOutline,
                enabled = !isBusy,
            )
            AniActionPill(
                label = "Keep",
                onClick = onKeep,
                leadingIcon = Icons.Rounded.Check,
                enabled = !isBusy,
            )
            AniActionPill(
                label = "Details",
                onClick = onOpen,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanQueueCard(
    row: BacklogRow,
    isBusy: Boolean,
    onWatch: () -> Unit,
    onSkip: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val anime = row.item.anime
    val interactionSource = remember { MutableInteractionSource() }
    AniContentCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(AniSpacingScale.space3),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pressScale(interactionSource, 0.985f)
                .clip(RoundedCornerShape(AniRadius.compact))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = "Open $anime.preferredTitle",
                    onClick = onOpen,
                ),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 56.dp, height = 80.dp)
                    .clip(RoundedCornerShape(AniRadius.compact)),
            ) {
                RemoteArtwork(
                    url = anime.posterImage ?: anime.coverImage,
                    modifier = Modifier.fillMaxSize(),
                    contentDescription = "$anime.preferredTitle poster",
                    sizePx = 168 to 240,
                )
            }
            Spacer(Modifier.width(AniSpacingScale.space3))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = anime.preferredTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(AniSpacingScale.space1))
                Text(
                    text = queueMetaLine(row),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(AniSpacingScale.space1))
                Text(
                    text = row.priorityReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(AniSpacingScale.space3))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
        ) {
            if (row.skippedToday) {
                AniActionPill(
                    label = "Skipped today",
                    onClick = {},
                    enabled = false,
                )
            } else {
                AniActionPill(
                    label = if (isBusy) "Saving…" else queueActionLabel(row),
                    onClick = onWatch,
                    primary = true,
                    leadingIcon = Icons.Rounded.PlayArrow,
                    enabled = !isBusy,
                )
                AniActionPill(
                    label = "Skip today",
                    onClick = onSkip,
                    leadingIcon = Icons.Rounded.Close,
                    enabled = !isBusy,
                )
            }
            AniActionPill(
                label = "Details",
                onClick = onOpen,
            )
        }
    }
}

@Composable
private fun PlanDropDialog(
    candidate: BacklogDropCandidate,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = LocalAniSurfaces.current.contentSurfaceRaised,
        title = {
            Text(
                text = "Drop from your plan?",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Text(
                text = "\u201C${candidate.item.anime.preferredTitle}\u201D will move to Dropped in your library. You can set it back to Planning anytime.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = "Drop",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Keep",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
    )
}
