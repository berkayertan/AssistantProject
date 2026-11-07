package com.careerassistant.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.careerassistant.app.navigation.TopLevelDestination
import com.careerassistant.feature.applications.list.ApplicationsTestTags
import com.careerassistant.feature.cv.list.CvTestTags
import com.careerassistant.feature.dashboard.DashboardTestTags
import com.careerassistant.feature.interview.home.InterviewHomeTestTags
import com.careerassistant.feature.jobmatching.list.JobMatchingTestTags
import com.careerassistant.feature.profile.ProfileTestTags
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
class NavigationTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun everyTabOpensItsScreen() {
        compose.waitForTag(DashboardTestTags.FEED)

        compose.openTab(TopLevelDestination.Cv)
        compose.waitForTag(CvTestTags.SCREEN)

        compose.openTab(TopLevelDestination.Jobs)
        compose.waitForTag(JobMatchingTestTags.SCREEN)

        compose.openTab(TopLevelDestination.Applications)
        compose.waitForTag(ApplicationsTestTags.SCREEN)

        compose.openTab(TopLevelDestination.Profile)
        compose.waitForTag(ProfileTestTags.CONTENT)

        compose.openTab(TopLevelDestination.Home)
        compose.waitForTag(DashboardTestTags.FEED)
    }

    @Test
    fun theInterviewSimulatorOpensFromTheJobsTabAndBackReturns() {
        compose.openTab(TopLevelDestination.Jobs)
        compose.clickTag(JobMatchingTestTags.INTERVIEW_TOOL)
        compose.waitForTag(InterviewHomeTestTags.SCREEN)

        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForTag(JobMatchingTestTags.SCREEN)
    }
}
