package com.careerassistant.feature.coverletter.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.careerassistant.feature.coverletter.editor.CoverLetterEditorScreen
import com.careerassistant.feature.coverletter.list.CoverLetterListScreen
import kotlinx.serialization.Serializable

/** Saved cover letters. */
@Serializable
data object CoverLetterRoute

/**
 * Write a new letter or edit a saved one ([letterId]); a new letter can be prefilled from
 * a saved job match ([matchId]). [NONE] means not set. Property names match the ARG_ keys.
 */
@Serializable
data class CoverLetterEditorRoute(val letterId: Long = NONE, val matchId: Long = NONE)

const val ARG_LETTER_ID = "letterId"
const val ARG_MATCH_ID = "matchId"
const val NONE = -1L

fun NavController.navigateToCoverLetter(navOptions: NavOptions? = null) = navigate(CoverLetterRoute, navOptions)

/** Opens a new letter prefilled from a job match. */
fun NavController.navigateToCoverLetterForMatch(matchId: Long) = navigate(CoverLetterEditorRoute(matchId = matchId))

fun NavGraphBuilder.coverLetterScreens(navController: NavController) {
    composable<CoverLetterRoute> {
        CoverLetterListScreen(
            onNavigateBack = navController::popBackStack,
            onNewLetter = { navController.navigate(CoverLetterEditorRoute()) },
            onOpenLetter = { id -> navController.navigate(CoverLetterEditorRoute(letterId = id)) },
        )
    }
    composable<CoverLetterEditorRoute> {
        CoverLetterEditorScreen(onNavigateBack = navController::popBackStack)
    }
}
