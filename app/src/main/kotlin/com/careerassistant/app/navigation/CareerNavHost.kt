package com.careerassistant.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import com.careerassistant.feature.applications.navigation.applicationEditorScreen
import com.careerassistant.feature.applications.navigation.applicationsScreen
import com.careerassistant.feature.applications.navigation.navigateToApplicationEditor
import com.careerassistant.feature.applications.navigation.navigateToApplicationForMatch
import com.careerassistant.feature.coverletter.navigation.coverLetterScreens
import com.careerassistant.feature.coverletter.navigation.navigateToCoverLetterForMatch
import com.careerassistant.feature.coverletter.navigation.navigateToCoverLetter
import com.careerassistant.feature.cv.navigation.CvAnalysisRoute
import com.careerassistant.feature.cv.navigation.cvScreens
import com.careerassistant.feature.dashboard.DashboardNavigationActions
import com.careerassistant.feature.dashboard.navigation.DashboardRoute
import com.careerassistant.feature.dashboard.navigation.dashboardScreen
import com.careerassistant.feature.interview.navigation.interviewScreens
import com.careerassistant.feature.interview.navigation.navigateToInterview
import com.careerassistant.feature.interview.navigation.navigateToInterviewForMatch
import com.careerassistant.feature.jobmatching.navigation.jobMatchingScreens
import com.careerassistant.feature.jobmatching.navigation.navigateToJobMatch
import com.careerassistant.feature.jobmatching.navigation.navigateToJobMatchAnalyze
import com.careerassistant.feature.profile.navigation.profileScreen

/**
 * The app's navigation graph. Feature modules expose their destinations as
 * NavGraphBuilder extensions; only this module knows how they connect.
 */
@Composable
fun CareerNavHost(
    navController: NavHostController,
    onNavigateToTopLevel: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val openInterview = { navController.navigateToInterview() }
    val openCoverLetter = { navController.navigateToCoverLetter() }

    NavHost(
        navController = navController,
        startDestination = DashboardRoute,
        modifier = modifier,
    ) {
        dashboardScreen(
            actions = DashboardNavigationActions(
                onAnalyzeCv = { onNavigateToTopLevel(TopLevelDestination.Cv) },
                onOpenCvAnalysis = { id -> navController.navigate(CvAnalysisRoute(id)) },
                onMatchJob = navController::navigateToJobMatchAnalyze,
                onOpenJobs = { onNavigateToTopLevel(TopLevelDestination.Jobs) },
                onOpenJobMatch = navController::navigateToJobMatch,
                onPracticeInterview = openInterview,
                onPracticeForMatch = navController::navigateToInterviewForMatch,
                onGenerateCoverLetter = openCoverLetter,
                onOpenApplications = { onNavigateToTopLevel(TopLevelDestination.Applications) },
                onOpenProfile = { onNavigateToTopLevel(TopLevelDestination.Profile) },
            ),
        )
        cvScreens(navController)
        jobMatchingScreens(
            navController = navController,
            onOpenCv = { onNavigateToTopLevel(TopLevelDestination.Cv) },
            onPracticeInterview = openInterview,
            onGenerateCoverLetter = openCoverLetter,
            onWriteCoverLetter = navController::navigateToCoverLetterForMatch,
            onPracticeForMatch = navController::navigateToInterviewForMatch,
            onTrackApplication = navController::navigateToApplicationForMatch,
            onOpenApplication = navController::navigateToApplicationEditor,
        )
        applicationsScreen(
            onAddApplication = { navController.navigateToApplicationEditor() },
            onOpenApplication = navController::navigateToApplicationEditor,
        )
        applicationEditorScreen(onNavigateBack = navController::popBackStack)
        profileScreen()
        interviewScreens(navController)
        coverLetterScreens(navController)
    }
}
