package com.careerassistant.app

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTextInput
import com.careerassistant.app.navigation.TopLevelDestination
import com.careerassistant.feature.applications.editor.ApplicationEditorTestTags
import com.careerassistant.feature.applications.list.ApplicationsTestTags
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
class ApplicationFlowTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun aNewApplicationAppearsInTheTracker() {
        compose.openTab(TopLevelDestination.Applications)
        // An empty tracker shows its own "add" button.
        compose.clickTag(ApplicationsTestTags.ADD_FIRST)
        compose.waitForTag(ApplicationEditorTestTags.SCREEN)

        compose.onAllNodes(hasTestTag(ApplicationEditorTestTags.COMPANY)).onFirst().performTextInput("Acme Robotics")
        compose.onAllNodes(hasTestTag(ApplicationEditorTestTags.POSITION)).onFirst().performTextInput("Android Engineer")
        compose.clickTag(ApplicationEditorTestTags.SAVE)

        compose.waitForTag(ApplicationsTestTags.LIST)
        compose.waitForText("Acme Robotics")
    }
}
