package com.careerassistant.app.ui

import com.careerassistant.feature.interview.navigation.navigateToInterview

import com.careerassistant.feature.applications.navigation.navigateToApplicationEditor

import com.careerassistant.app.reminders.OpenTarget

import androidx.compose.runtime.LaunchedEffect

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationItemColors
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.careerassistant.app.navigation.CareerNavHost
import com.careerassistant.app.navigation.TopLevelDestination

/**
 * Root composable: adaptive navigation (bottom bar on phones, rail on larger
 * screens) around the nav host. Navigation is hidden on detail screens.
 */
@Composable
fun CareerAssistantApp(
    navController: NavHostController = rememberNavController(),
    openTarget: OpenTarget? = null,
    onOpenTargetHandled: () -> Unit = {},
) {
    // A tapped reminder opens its screen on top of the current tab.
    LaunchedEffect(openTarget) {
        when (openTarget) {
            null -> return@LaunchedEffect
            is OpenTarget.Application -> navController.navigateToApplicationEditor(openTarget.id)
            OpenTarget.Interview -> navController.navigateToInterview()
        }
        onOpenTargetHandled()
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showNavigation = currentDestination == null || currentDestination.isTopLevel()

    val navigationSuiteType = if (showNavigation) {
        NavigationSuiteScaffoldDefaults.navigationSuiteType(currentWindowAdaptiveInfo())
    } else {
        NavigationSuiteType.None
    }
    val itemColors = brandNavigationItemColors()

    NavigationSuiteScaffold(
        navigationSuiteType = navigationSuiteType,
        containerColor = MaterialTheme.colorScheme.background,
        navigationSuiteColors = NavigationSuiteDefaults.colors(
            shortNavigationBarContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        navigationItems = {
            TopLevelDestination.entries.forEach { destination ->
                val selected = currentDestination.isOn(destination)
                NavigationSuiteItem(
                    selected = selected,
                    onClick = { navController.navigateToTopLevel(destination) },
                    icon = {
                        Icon(
                            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                            contentDescription = null,
                        )
                    },
                    label = { Text(stringResource(destination.labelRes)) },
                    navigationSuiteType = navigationSuiteType,
                    colors = itemColors,
                    modifier = Modifier.testTag(AppTestTags.navItem(destination)),
                )
            }
        },
    ) {
        CareerNavHost(
            navController = navController,
            onNavigateToTopLevel = navController::navigateToTopLevel,
        )
    }
}

/** Brand-tinted selection (indigo) instead of Material's default secondary container. */
@Composable
private fun brandNavigationItemColors(): NavigationItemColors {
    val colors = MaterialTheme.colorScheme
    return ShortNavigationBarItemDefaults.colors(
        selectedIconColor = colors.onPrimaryContainer,
        selectedTextColor = colors.primary,
        selectedIndicatorColor = colors.primaryContainer,
        unselectedIconColor = colors.onSurfaceVariant,
        unselectedTextColor = colors.onSurfaceVariant,
    )
}

private fun NavDestination?.isOn(destination: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(destination.route::class) } == true

private fun NavDestination.isTopLevel(): Boolean =
    TopLevelDestination.entries.any { this.isOn(it) }

/**
 * Switches tabs the standard way: one copy of each tab on the back stack, with
 * scroll and screen state saved and restored when the user returns.
 */
internal fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

object AppTestTags {
    fun navItem(destination: TopLevelDestination) = "nav:${destination.name}"
}
