package com.careerassistant.feature.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerassistant.core.designsystem.component.ErrorState
import com.careerassistant.core.designsystem.theme.CareerAssistantTheme
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.domain.model.Recommendation
import com.careerassistant.feature.dashboard.component.CvScoreHeroCard
import com.careerassistant.feature.dashboard.component.DashboardHeader
import com.careerassistant.feature.dashboard.component.DashboardSkeleton
import com.careerassistant.feature.dashboard.component.InterviewProgressCard
import com.careerassistant.feature.dashboard.component.PipelineSection
import com.careerassistant.feature.dashboard.component.ProfileCompletionCard
import com.careerassistant.feature.dashboard.component.QuickActionsSection
import com.careerassistant.feature.dashboard.component.RecentMatchesSection
import com.careerassistant.feature.dashboard.component.RecommendationsSection
import com.careerassistant.feature.dashboard.component.StatsRow

/** Navigation callbacks the dashboard needs. Wired up by the app's navigation graph. */
@Immutable
data class DashboardNavigationActions(
    /** Opens the CV tab, to import or pick a CV. */
    val onAnalyzeCv: () -> Unit,
    val onOpenCvAnalysis: (resumeId: Long) -> Unit,
    /** Starts a new job match. */
    val onMatchJob: () -> Unit,
    /** Opens the Jobs tab with all saved matches. */
    val onOpenJobs: () -> Unit,
    val onOpenJobMatch: (matchId: Long) -> Unit,
    val onPracticeInterview: () -> Unit,
    /** Interview practice tailored to a saved job match. */
    val onPracticeForMatch: (matchId: Long) -> Unit,
    val onGenerateCoverLetter: () -> Unit,
    val onOpenApplications: () -> Unit,
    val onOpenProfile: () -> Unit,
) {
    fun forRecommendation(recommendation: Recommendation): () -> Unit = when (recommendation) {
        is Recommendation.ImproveCv -> { { onOpenCvAnalysis(recommendation.resumeId) } }
        is Recommendation.TailorForJob -> { { onOpenJobMatch(recommendation.matchId) } }
        is Recommendation.PrepareTopic -> { { onPracticeForMatch(recommendation.matchId) } }
    }
}

@Composable
fun DashboardScreen(
    actions: DashboardNavigationActions,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardContent(
        uiState = uiState,
        actions = actions,
        onRetry = { viewModel.onAction(DashboardAction.Retry) },
        modifier = modifier,
    )
}

@Composable
internal fun DashboardContent(
    uiState: DashboardUiState,
    actions: DashboardNavigationActions,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedContent(
            targetState = uiState,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            contentKey = { it::class },
            label = "dashboardState",
        ) { state ->
            when (state) {
                DashboardUiState.Loading -> DashboardSkeleton(Modifier.testTag(DashboardTestTags.LOADING))
                DashboardUiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ErrorState(onRetry = onRetry, modifier = Modifier.testTag(DashboardTestTags.ERROR))
                }
                is DashboardUiState.Success -> DashboardFeed(state = state, actions = actions)
            }
        }
    }
}

@Composable
private fun DashboardFeed(
    state: DashboardUiState.Success,
    actions: DashboardNavigationActions,
) {
    val dashboard = state.dashboard
    val itemModifier = Modifier.padding(horizontal = Spacing.screenHorizontal)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = MaxContentWidth)
            .testTag(DashboardTestTags.FEED),
        contentPadding = PaddingValues(top = Spacing.lg, bottom = Spacing.xxxl),
        verticalArrangement = Arrangement.spacedBy(Spacing.section),
    ) {
        item(key = "header") {
            DashboardHeader(
                greeting = state.greeting,
                user = dashboard.user,
                isAiDemoMode = dashboard.isAiDemoMode,
                onOpenProfile = actions.onOpenProfile,
                modifier = itemModifier,
            )
        }
        item(key = "cvScore") {
            CvScoreHeroCard(
                cvScore = dashboard.cvScore,
                analyzedDaysAgo = state.cvAnalyzedDaysAgo,
                focusArea = state.cvFocusArea,
                onImproveCv = {
                    val resumeId = dashboard.primaryResumeId
                    if (resumeId != null && dashboard.cvScore != null) actions.onOpenCvAnalysis(resumeId) else actions.onAnalyzeCv()
                },
                modifier = itemModifier,
            )
        }
        item(key = "stats") {
            StatsRow(
                applicationStats = dashboard.applicationStats,
                interviewProgress = dashboard.interviewProgress,
                onOpenApplications = actions.onOpenApplications,
                onPracticeInterview = actions.onPracticeInterview,
                modifier = itemModifier,
            )
        }
        item(key = "quickActions") {
            QuickActionsSection(actions = actions, modifier = itemModifier)
        }
        item(key = "recentMatches") {
            RecentMatchesSection(
                matches = dashboard.recentMatches,
                onSeeAll = actions.onOpenJobs,
                onMatchJob = actions.onMatchJob,
                onMatchClick = { actions.onOpenJobMatch(it.id) },
                horizontalPadding = Spacing.screenHorizontal,
            )
        }
        if (dashboard.recommendations.isNotEmpty()) {
            item(key = "recommendations") {
                RecommendationsSection(
                    recommendations = dashboard.recommendations,
                    onRecommendationClick = { actions.forRecommendation(it)() },
                    modifier = itemModifier,
                )
            }
        }
        item(key = "interview") {
            InterviewProgressCard(
                progress = dashboard.interviewProgress,
                onPracticeInterview = actions.onPracticeInterview,
                modifier = itemModifier,
            )
        }
        item(key = "pipeline") {
            PipelineSection(
                stats = dashboard.applicationStats,
                onOpenApplications = actions.onOpenApplications,
                modifier = itemModifier,
            )
        }
        item(key = "profile") {
            ProfileCompletionCard(
                user = dashboard.user,
                onOpenProfile = actions.onOpenProfile,
                modifier = itemModifier,
            )
        }
    }
}

private val MaxContentWidth = 840.dp

object DashboardTestTags {
    const val FEED = "dashboard:feed"
    const val LOADING = "dashboard:loading"
    const val ERROR = "dashboard:error"
}

@PreviewLightDark
@Composable
private fun DashboardPreview() {
    CareerAssistantTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            DashboardContent(
                uiState = DashboardPreviewData.successState,
                actions = DashboardPreviewData.noOpActions,
                onRetry = {},
            )
        }
    }
}
