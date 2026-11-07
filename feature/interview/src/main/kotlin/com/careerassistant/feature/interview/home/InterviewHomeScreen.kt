package com.careerassistant.feature.interview.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.CareerTopAppBar
import com.careerassistant.core.designsystem.component.ConfirmationDialog
import com.careerassistant.core.designsystem.component.IconBadge
import com.careerassistant.core.designsystem.component.Pill
import com.careerassistant.core.designsystem.component.PrimaryButton
import com.careerassistant.core.designsystem.component.ProgressTrack
import com.careerassistant.core.designsystem.component.ScoreRing
import com.careerassistant.core.designsystem.component.SectionHeader
import com.careerassistant.core.designsystem.component.TrendLineChart
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.designsystem.util.formatMediumDate
import com.careerassistant.core.domain.model.InterviewDifficulty
import com.careerassistant.core.domain.model.InterviewProgress
import com.careerassistant.core.domain.model.InterviewSession
import com.careerassistant.core.domain.model.InterviewSessionSummary
import com.careerassistant.core.domain.model.InterviewType
import com.careerassistant.core.domain.model.JobMatch
import com.careerassistant.core.ui.messageRes
import com.careerassistant.feature.interview.R
import com.careerassistant.feature.interview.descriptionRes
import com.careerassistant.feature.interview.icon
import com.careerassistant.feature.interview.labelRes
import java.time.ZoneId

@Composable
fun InterviewHomeScreen(
    onNavigateBack: () -> Unit,
    onOpenSession: (Long) -> Unit,
    viewModel: InterviewHomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.startedSessionId) {
        state.startedSessionId?.let {
            viewModel.onAction(InterviewHomeAction.SessionOpened)
            onOpenSession(it)
        }
    }
    InterviewHomeContent(state, viewModel::onAction, onNavigateBack, onOpenSession)
}

@Composable
internal fun InterviewHomeContent(
    state: InterviewHomeUiState,
    onAction: (InterviewHomeAction) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenSession: (Long) -> Unit,
) {
    Scaffold(
        modifier = Modifier.testTag(InterviewHomeTestTags.SCREEN),
        topBar = { CareerTopAppBar(title = stringResource(R.string.feature_interview_title), onNavigateBack = onNavigateBack) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val listState = rememberLazyListState()
            // The job card arrives after the first frame; keep it in view rather than scrolled past.
            LaunchedEffect(state.job?.id) { if (state.job != null) listState.scrollToItem(0) }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(Spacing.screenHorizontal, Spacing.sm, Spacing.screenHorizontal, Spacing.xxxl),
                verticalArrangement = Arrangement.spacedBy(Spacing.lg),
            ) {
                state.job?.let { job ->
                    item(key = "job") { JobCard(job, onClear = { onAction(InterviewHomeAction.ClearJob) }) }
                }
                item(key = "setup") { SetupCard(state, onAction) }
                item(key = "progress") { ProgressCard(state.progress) }
                val sessions = state.sessions.orEmpty()
                if (sessions.isNotEmpty()) {
                    item(key = "historyHeader") { SectionHeader(title = stringResource(R.string.feature_interview_history)) }
                    items(sessions, key = { it.id }) { session ->
                        SessionCard(session, onClick = { onOpenSession(session.id) }, modifier = Modifier.animateItem())
                    }
                }
            }
        }
    }
    if (state.startError != null || state.startFailedUnexpectedly) {
        ConfirmationDialog(
            title = stringResource(R.string.feature_interview_start_failed),
            message = state.startError?.let { stringResource(it.messageRes) } ?: stringResource(R.string.feature_interview_unexpected),
            confirmLabel = stringResource(R.string.feature_interview_try_again),
            onConfirm = {
                onAction(InterviewHomeAction.DismissError)
                onAction(InterviewHomeAction.Start)
            },
            onDismiss = { onAction(InterviewHomeAction.DismissError) },
            icon = CareerIcons.Warning,
        )
    }
}

@Composable
private fun SetupCard(state: InterviewHomeUiState, onAction: (InterviewHomeAction) -> Unit) {
    CareerCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.feature_interview_setup_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(Spacing.xs))
        Text(
            pluralStringResource(R.plurals.feature_interview_setup_message, InterviewSession.QUESTIONS_PER_SESSION, InterviewSession.QUESTIONS_PER_SESSION),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.lg))
        Text(stringResource(R.string.feature_interview_track), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(Spacing.sm))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            InterviewType.entries.forEach { type ->
                FilterChip(
                    selected = type == state.type,
                    onClick = { onAction(InterviewHomeAction.SelectType(type)) },
                    label = { Text(stringResource(type.labelRes)) },
                    leadingIcon = { Icon(type.icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag(InterviewHomeTestTags.type(type)),
                )
            }
        }
        Text(
            stringResource(state.type.descriptionRes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.lg))
        Text(stringResource(R.string.feature_interview_level), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(Spacing.sm))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            InterviewDifficulty.entries.forEachIndexed { index, difficulty ->
                SegmentedButton(
                    selected = difficulty == state.difficulty,
                    onClick = { onAction(InterviewHomeAction.SelectDifficulty(difficulty)) },
                    shape = SegmentedButtonDefaults.itemShape(index, InterviewDifficulty.entries.size),
                ) {
                    Text(stringResource(difficulty.labelRes), maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(Spacing.xl))
        PrimaryButton(
            text = stringResource(R.string.feature_interview_start),
            onClick = { onAction(InterviewHomeAction.Start) },
            leadingIcon = CareerIcons.Interview,
            loading = state.isStarting,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(InterviewHomeTestTags.START),
        )
    }
}

@Composable
private fun JobCard(job: JobMatch, onClear: () -> Unit) {
    CareerCard(Modifier.fillMaxWidth().testTag(InterviewHomeTestTags.JOB)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = CareerIcons.MatchJob, tint = MaterialTheme.colorScheme.secondary, size = 40.dp, iconSize = 20.dp)
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.feature_interview_job_title), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                Text(
                    jobLabel(job.posting.title, job.posting.company),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(onClick = onClear) { Text(stringResource(R.string.feature_interview_job_clear)) }
        }
        // Short labels only: "Kotlin language features" from "Kotlin language features: …", plus missing skills.
        val focus = (job.interviewTopics.filter { ':' in it }.map { it.substringBefore(':') } + job.missingSkills)
            .distinct()
            .take(4)
        if (focus.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.sm))
            Text(
                stringResource(R.string.feature_interview_job_focus, focus.joinToString(" · ")),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProgressCard(progress: InterviewProgress) {
    val accent = MaterialTheme.colorScheme.tertiary
    CareerCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = CareerIcons.TrendingUp, tint = accent)
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.feature_interview_progress), style = MaterialTheme.typography.titleMedium)
                Text(
                    pluralStringResource(R.plurals.feature_interview_completed, progress.completedSessions, progress.completedSessions),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            progress.averageScore?.let {
                ScoreRing(score = it, size = 52.dp, strokeWidth = 5.dp, numberStyle = MaterialTheme.typography.titleSmall, showOutOf = false)
            }
        }
        Spacer(Modifier.height(Spacing.lg))
        Text(
            stringResource(R.string.feature_interview_week, progress.sessionsThisWeek, progress.weeklyGoal),
            style = MaterialTheme.typography.labelLarge,
        )
        Spacer(Modifier.height(Spacing.sm))
        ProgressTrack(fraction = progress.weeklyGoalProgress, color = accent)
        if (progress.recentScores.size >= 2) {
            Spacer(Modifier.height(Spacing.lg))
            TrendLineChart(
                values = progress.recentScores,
                contentDescription = stringResource(R.string.feature_interview_trend, progress.recentScores.joinToString()),
                lineColor = accent,
            )
        }
    }
}

@Composable
private fun SessionCard(session: InterviewSessionSummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    CareerCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = session.type.icon, tint = MaterialTheme.colorScheme.tertiary, size = 40.dp, iconSize = 20.dp)
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.feature_interview_session_title, stringResource(session.type.labelRes), stringResource(session.difficulty.labelRes)),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                session.jobTitle?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        jobLabel(it, session.jobCompany.orEmpty()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    formatMediumDate(session.startedAt.atZone(ZoneId.systemDefault()).toLocalDate()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val score = session.overallScore
            when {
                session.isComplete && score != null ->
                    ScoreRing(score = score, size = 44.dp, strokeWidth = 4.dp, numberStyle = MaterialTheme.typography.labelLarge, showOutOf = false)
                session.isComplete -> Pill(text = stringResource(R.string.feature_interview_ended), color = MaterialTheme.colorScheme.outline)
                else -> Pill(
                    text = stringResource(R.string.feature_interview_in_progress, session.answeredCount, InterviewSession.QUESTIONS_PER_SESSION),
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@Composable
internal fun jobLabel(title: String, company: String): String =
    listOf(title, company).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { stringResource(R.string.feature_interview_job_untitled) }

object InterviewHomeTestTags {
    const val SCREEN = "interview-home:screen"
    const val JOB = "interview-home:job"
    const val START = "interview-home:start"

    fun type(type: InterviewType) = "interview-home:type:${type.name}"
}
