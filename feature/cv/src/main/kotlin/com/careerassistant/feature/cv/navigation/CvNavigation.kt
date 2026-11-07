package com.careerassistant.feature.cv.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.careerassistant.feature.cv.analysis.CvAnalysisScreen
import com.careerassistant.feature.cv.detail.CvDetailScreen
import com.careerassistant.feature.cv.editor.CvEditorScreen
import com.careerassistant.feature.cv.list.CvListScreen
import com.careerassistant.feature.cv.paste.CvPasteScreen
import kotlinx.serialization.Serializable

/** The "My CV" tab: the list of imported CVs. */
@Serializable
data object CvRoute

/** Route arguments are read by key in the ViewModels; keep the property names in sync with [ARG_RESUME_ID]. */
@Serializable
data class CvDetailRoute(val resumeId: Long)

@Serializable
data class CvEditorRoute(val resumeId: Long)

@Serializable
data class CvAnalysisRoute(val resumeId: Long)

@Serializable
data object CvPasteRoute

const val ARG_RESUME_ID = "resumeId"

/** All CV destinations. Navigation inside the feature is handled here; nothing else needs to know it. */
fun NavGraphBuilder.cvScreens(navController: NavController) {
    val openDetail = { id: Long -> navController.navigate(CvDetailRoute(id)) }
    composable<CvRoute> {
        CvListScreen(
            onOpenResume = openDetail,
            onPasteText = { navController.navigate(CvPasteRoute) },
        )
    }
    composable<CvPasteRoute> {
        CvPasteScreen(
            onNavigateBack = navController::popBackStack,
            onImported = { id ->
                navController.navigate(CvDetailRoute(id)) {
                    popUpTo<CvPasteRoute> { inclusive = true }
                }
            },
        )
    }
    composable<CvDetailRoute> {
        CvDetailScreen(
            onNavigateBack = navController::popBackStack,
            onEdit = { id -> navController.navigate(CvEditorRoute(id)) },
            onOpenAnalysis = { id -> navController.navigate(CvAnalysisRoute(id)) },
        )
    }
    composable<CvEditorRoute> {
        CvEditorScreen(onNavigateBack = navController::popBackStack)
    }
    composable<CvAnalysisRoute> {
        CvAnalysisScreen(
            onNavigateBack = navController::popBackStack,
            onEdit = { id -> navController.navigate(CvEditorRoute(id)) },
        )
    }
}
