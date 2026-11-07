package com.careerassistant.app.navigation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.careerassistant.app.R
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.feature.applications.navigation.ApplicationsRoute
import com.careerassistant.feature.cv.navigation.CvRoute
import com.careerassistant.feature.dashboard.navigation.DashboardRoute
import com.careerassistant.feature.jobmatching.navigation.JobMatchingRoute
import com.careerassistant.feature.profile.navigation.ProfileRoute

/** Destinations shown in the bottom bar / navigation rail, in display order. */
enum class TopLevelDestination(
    val route: Any,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    @param:StringRes val labelRes: Int,
) {
    Home(DashboardRoute, CareerIcons.Home, CareerIcons.HomeOutlined, R.string.nav_home),
    Cv(CvRoute, CareerIcons.Cv, CareerIcons.CvOutlined, R.string.nav_cv),
    Jobs(JobMatchingRoute, CareerIcons.Jobs, CareerIcons.JobsOutlined, R.string.nav_jobs),
    Applications(ApplicationsRoute, CareerIcons.Applications, CareerIcons.Applications, R.string.nav_applications),
    Profile(ProfileRoute, CareerIcons.Profile, CareerIcons.ProfileOutlined, R.string.nav_profile),
}
