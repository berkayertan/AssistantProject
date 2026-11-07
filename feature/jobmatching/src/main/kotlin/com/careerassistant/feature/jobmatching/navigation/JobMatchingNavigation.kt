package com.careerassistant.feature.jobmatching.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.careerassistant.feature.jobmatching.analyze.JobMatchAnalyzeScreen
import com.careerassistant.feature.jobmatching.detail.JobMatchDetailScreen
import com.careerassistant.feature.jobmatching.list.JobMatchingScreen
import kotlinx.serialization.Serializable

/** The Jobs tab: saved matches and preparation tools. */
@Serializable
data object JobMatchingRoute

/** Enter a job posting and compare it with a CV. */
@Serializable
data object JobMatchAnalyzeRoute

/** A saved match. The property name must stay in sync with [ARG_MATCH_ID]. */
@Serializable
data class JobMatchDetailRoute(val matchId: Long)

const val ARG_MATCH_ID = "matchId"

fun NavController.navigateToJobMatchAnalyze() = navigate(JobMatchAnalyzeRoute)

fun NavController.navigateToJobMatch(matchId: Long) = navigate(JobMatchDetailRoute(matchId))

/** All job matching destinations; navigation inside the feature is handled here. */
fun NavGraphBuilder.jobMatchingScreens(
    navController: NavController,
    onOpenCv: () -> Unit,
    onPracticeInterview: () -> Unit,
    onGenerateCoverLetter: () -> Unit,
    onWriteCoverLetter: (matchId: Long) -> Unit,
    onPracticeForMatch: (matchId: Long) -> Unit,
    onTrackApplication: (matchId: Long) -> Unit,
    onOpenApplication: (applicationId: Long) -> Unit,
) {
    composable<JobMatchingRoute> {
        JobMatchingScreen(
            onNewMatch = navController::navigateToJobMatchAnalyze,
            onOpenMatch = navController::navigateToJobMatch,
            onOpenCv = onOpenCv,
            onPracticeInterview = onPracticeInterview,
            onGenerateCoverLetter = onGenerateCoverLetter,
        )
    }
    composable<JobMatchAnalyzeRoute> {
        JobMatchAnalyzeScreen(
            onNavigateBack = navController::popBackStack,
            onOpenCv = onOpenCv,
            onPracticeInterview = onPracticeInterview,
            onSaved = { id ->
                navController.navigate(JobMatchDetailRoute(id)) {
                    popUpTo<JobMatchAnalyzeRoute> { inclusive = true }
                }
            },
        )
    }
    composable<JobMatchDetailRoute> {
        JobMatchDetailScreen(
            onNavigateBack = navController::popBackStack,
            onPracticeForMatch = onPracticeForMatch,
            onWriteCoverLetter = onWriteCoverLetter,
            onTrackApplication = onTrackApplication,
            onOpenApplication = onOpenApplication,
        )
    }
}
