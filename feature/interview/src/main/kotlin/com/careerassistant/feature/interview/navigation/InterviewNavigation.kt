package com.careerassistant.feature.interview.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.careerassistant.feature.interview.home.InterviewHomeScreen
import com.careerassistant.feature.interview.session.InterviewSessionScreen
import kotlinx.serialization.Serializable

/**
 * Interview practice: choose a track and level, see progress and history. With [matchId]
 * (a saved job match) the interview is tailored to that job. Property name = [ARG_MATCH_ID].
 */
@Serializable
data class InterviewRoute(val matchId: Long = NO_MATCH)

const val ARG_MATCH_ID = "matchId"
const val NO_MATCH = -1L

/** One interview. The property name must stay in sync with [ARG_SESSION_ID]. */
@Serializable
data class InterviewSessionRoute(val sessionId: Long)

const val ARG_SESSION_ID = "sessionId"

fun NavController.navigateToInterview(navOptions: NavOptions? = null) = navigate(InterviewRoute(), navOptions)

/** Opens interview practice tailored to a saved job match. */
fun NavController.navigateToInterviewForMatch(matchId: Long) = navigate(InterviewRoute(matchId))

fun NavGraphBuilder.interviewScreens(navController: NavController) {
    composable<InterviewRoute> {
        InterviewHomeScreen(
            onNavigateBack = navController::popBackStack,
            onOpenSession = { id -> navController.navigate(InterviewSessionRoute(id)) },
        )
    }
    composable<InterviewSessionRoute> {
        InterviewSessionScreen(
            onNavigateBack = navController::popBackStack,
            onOpenSession = { id ->
                navController.navigate(InterviewSessionRoute(id)) {
                    popUpTo<InterviewSessionRoute> { inclusive = true }
                }
            },
        )
    }
}
