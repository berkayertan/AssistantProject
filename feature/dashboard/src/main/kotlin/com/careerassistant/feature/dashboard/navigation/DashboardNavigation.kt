package com.careerassistant.feature.dashboard.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.careerassistant.feature.dashboard.DashboardNavigationActions
import com.careerassistant.feature.dashboard.DashboardScreen
import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute

fun NavGraphBuilder.dashboardScreen(actions: DashboardNavigationActions) {
    composable<DashboardRoute> {
        DashboardScreen(actions = actions)
    }
}
