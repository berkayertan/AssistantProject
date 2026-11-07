package com.careerassistant.feature.jobmatching.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.CareerTopAppBar
import com.careerassistant.core.designsystem.component.IconBadge
import com.careerassistant.core.designsystem.component.LoadingState
import com.careerassistant.core.designsystem.component.PrimaryButton
import com.careerassistant.core.designsystem.component.SecondaryButton
import com.careerassistant.core.designsystem.component.SectionHeader
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.CareerAssistantTheme
import com.careerassistant.core.designsystem.theme.CareerTheme
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.JobMatch
import com.careerassistant.core.domain.model.JobPosting
import com.careerassistant.feature.jobmatching.R
import com.careerassistant.feature.jobmatching.component.JobMatchCard
import java.time.Instant

/** Jobs tab: start a new match, browse saved ones, and jump to the preparation tools. */
@Composable
fun JobMatchingScreen(
    onNewMatch: () -> Unit,
    onOpenMatch: (Long) -> Unit,
    onOpenCv: () -> Unit,
    onPracticeInterview: () -> Unit,
    onGenerateCoverLetter: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: JobMatchesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    JobMatchingContent(
        uiState = uiState,
        onNewMatch = onNewMatch,
        onOpenMatch = onOpenMatch,
        onOpenCv = onOpenCv,
        onPracticeInterview = onPracticeInterview,
        onGenerateCoverLetter = onGenerateCoverLetter,
        modifier = modifier,
    )
}

@Composable
internal fun JobMatchingContent(
    uiState: JobMatchesUiState,
    onNewMatch: () -> Unit,
    onOpenMatch: (Long) -> Unit,
    onOpenCv: () -> Unit,
    onPracticeInterview: () -> Unit,
    onGenerateCoverLetter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.testTag(JobMatchingTestTags.SCREEN),
        topBar = { CareerTopAppBar(title = stringResource(R.string.feature_jobmatching_title)) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (uiState) {
                JobMatchesUiState.Loading -> LoadingState()
                is JobMatchesUiState.Success -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                        .testTag(JobMatchingTestTags.LIST),
                    contentPadding = PaddingValues(Spacing.screenHorizontal, Spacing.sm, Spacing.screenHorizontal, Spacing.xxxl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    item(key = "start") {
                        StartMatchCard(hasResume = uiState.hasResume, onNewMatch = onNewMatch, onOpenCv = onOpenCv)
                    }
                    item(key = "savedHeader") {
                        SectionHeader(
                            title = stringResource(R.string.feature_jobmatching_saved, uiState.matches.size),
                            modifier = Modifier.padding(top = Spacing.md),
                        )
                    }
                    if (uiState.matches.isEmpty()) {
                        item(key = "noMatches") {
                            Text(
                                text = stringResource(R.string.feature_jobmatching_no_saved),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(uiState.matches, key = { it.id }) { match ->
                        JobMatchCard(
                            match = match,
                            onClick = { onOpenMatch(match.id) },
                            modifier = Modifier
                                .animateItem()
                                .testTag(JobMatchingTestTags.match(match.id)),
                        )
                    }
                    item(key = "prepare") {
                        Column(
                            modifier = Modifier.padding(top = Spacing.md),
                            verticalArrangement = Arrangement.spacedBy(Spacing.md),
                        ) {
                            SectionHeader(title = stringResource(R.string.feature_jobmatching_prepare_title))
                            PreparationToolCard(
                                icon = CareerIcons.Interview,
                                tint = MaterialTheme.colorScheme.tertiary,
                                title = stringResource(R.string.feature_jobmatching_tool_interview),
                                description = stringResource(R.string.feature_jobmatching_tool_interview_description),
                                onClick = onPracticeInterview,
                                modifier = Modifier.testTag(JobMatchingTestTags.INTERVIEW_TOOL),
                            )
                            PreparationToolCard(
                                icon = CareerIcons.CoverLetter,
                                tint = CareerTheme.extendedColors.info,
                                title = stringResource(R.string.feature_jobmatching_tool_cover_letter),
                                description = stringResource(R.string.feature_jobmatching_tool_cover_letter_description),
                                onClick = onGenerateCoverLetter,
                                modifier = Modifier.testTag(JobMatchingTestTags.COVER_LETTER_TOOL),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StartMatchCard(hasResume: Boolean, onNewMatch: () -> Unit, onOpenCv: () -> Unit) {
    CareerCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = CareerIcons.MatchJob, tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.width(Spacing.md))
            Text(stringResource(R.string.feature_jobmatching_start_title), style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(Spacing.md))
        Text(
            text = stringResource(if (hasResume) R.string.feature_jobmatching_start_message else R.string.feature_jobmatching_need_cv),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.lg))
        if (hasResume) {
            PrimaryButton(
                text = stringResource(R.string.feature_jobmatching_start_cta),
                onClick = onNewMatch,
                leadingIcon = CareerIcons.Add,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(JobMatchingTestTags.NEW_MATCH),
            )
        } else {
            SecondaryButton(
                text = stringResource(R.string.feature_jobmatching_go_to_cv),
                onClick = onOpenCv,
                leadingIcon = CareerIcons.Cv,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(JobMatchingTestTags.GO_TO_CV),
            )
        }
    }
}

@Composable
private fun PreparationToolCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CareerCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = icon, tint = tint)
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(Spacing.xxs))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(Spacing.sm))
            Icon(
                imageVector = CareerIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

object JobMatchingTestTags {
    const val SCREEN = "jobmatching:screen"
    const val LIST = "jobmatching:list"
    const val NEW_MATCH = "jobmatching:new"
    const val GO_TO_CV = "jobmatching:go-to-cv"
    const val INTERVIEW_TOOL = "jobmatching:tool:interview"
    const val COVER_LETTER_TOOL = "jobmatching:tool:coverletter"

    fun match(id: Long) = "jobmatching:match:$id"
}

@PreviewLightDark
@Composable
private fun JobMatchingPreview() {
    val match = JobMatch(
        id = 1,
        posting = JobPosting("Senior Android Engineer", "Northwind Labs", "Remote (EU)", "…"),
        resumeId = 1,
        matchScore = 82,
        matchingSkills = emptyList(),
        missingSkills = emptyList(),
        relevantExperience = emptyList(),
        missingQualifications = emptyList(),
        recommendedImprovements = emptyList(),
        interviewTopics = emptyList(),
        explanation = "",
        source = AnalysisSource.DemoAi,
        createdAt = Instant.EPOCH,
    )
    CareerAssistantTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            JobMatchingContent(JobMatchesUiState.Success(listOf(match), hasResume = true), {}, {}, {}, {}, {})
        }
    }
}
