package com.careerassistant.feature.applications.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.careerassistant.feature.applications.editor.ApplicationEditorScreen
import com.careerassistant.feature.applications.list.ApplicationsScreen
import kotlinx.serialization.Serializable

@Serializable
data object ApplicationsRoute

/** Add ([NEW]) or edit an application; a new one can be prefilled from a saved job match ([matchId]). */
@Serializable
data class ApplicationEditorRoute(val applicationId: Long = NEW, val matchId: Long = NO_MATCH) {
    companion object {
        const val NEW = 0L
        const val NO_MATCH = -1L

        /** Must match the property names above; type-safe navigation uses them as argument keys. */
        const val ARG_ID = "applicationId"
        const val ARG_MATCH_ID = "matchId"
    }
}

fun NavController.navigateToApplicationEditor(applicationId: Long = ApplicationEditorRoute.NEW) =
    navigate(ApplicationEditorRoute(applicationId))

/** A new application prefilled from a saved job match, marked as applied today. */
fun NavController.navigateToApplicationForMatch(matchId: Long) =
    navigate(ApplicationEditorRoute(matchId = matchId))

fun NavGraphBuilder.applicationsScreen(
    onAddApplication: () -> Unit,
    onOpenApplication: (Long) -> Unit,
) {
    composable<ApplicationsRoute> {
        ApplicationsScreen(onAddApplication = onAddApplication, onOpenApplication = onOpenApplication)
    }
}

fun NavGraphBuilder.applicationEditorScreen(onNavigateBack: () -> Unit) {
    composable<ApplicationEditorRoute> {
        ApplicationEditorScreen(onNavigateBack = onNavigateBack)
    }
}
