package com.careerassistant.app

import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import com.careerassistant.app.navigation.TopLevelDestination
import com.careerassistant.feature.cv.analysis.CvAnalysisTestTags
import com.careerassistant.feature.cv.detail.CvDetailTestTags
import com.careerassistant.feature.cv.list.CvTestTags
import com.careerassistant.feature.jobmatching.analyze.JobMatchAnalyzeTestTags
import com.careerassistant.feature.jobmatching.detail.JobMatchDetailTestTags
import com.careerassistant.feature.jobmatching.list.JobMatchingTestTags
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test

/** Importing a CV, analysing it with the demo AI and matching it against a job. */
@HiltAndroidTest
class CvFlowTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private fun importSampleCv() {
        compose.openTab(TopLevelDestination.Cv)
        compose.clickTag(CvTestTags.TRY_SAMPLE)
        compose.waitForTag(CvDetailTestTags.SCREEN)
    }

    @Test
    fun importedCvIsAnalysedByTheDemoAi() {
        importSampleCv()
        compose.scrollTo(hasTestTag(CvDetailTestTags.ANALYZE))
        compose.clickTag(CvDetailTestTags.ANALYZE)

        compose.waitForTag(CvAnalysisTestTags.RESULTS, AI_TIMEOUT_MS)
        // The pill's label is a child of the tagged row.
        compose.onAllNodes(
            hasTestTag(CvAnalysisTestTags.SOURCE) and hasAnyDescendant(hasText("Demo AI", substring = true)),
            useUnmergedTree = true,
        ).onFirst().assertExists()
    }

    @Test
    fun aSampleJobIsMatchedAgainstTheCvAndSaved() {
        importSampleCv()
        // The CV detail screen has no bottom bar; go back to the tabs.
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForTag(CvTestTags.SCREEN)
        compose.openTab(TopLevelDestination.Jobs)
        compose.clickTag(JobMatchingTestTags.NEW_MATCH)

        compose.clickTag(JobMatchAnalyzeTestTags.USE_SAMPLE)
        compose.scrollTo(hasTestTag(JobMatchAnalyzeTestTags.ANALYZE))
        compose.clickTag(JobMatchAnalyzeTestTags.ANALYZE)

        compose.waitForTag(JobMatchAnalyzeTestTags.RESULT, AI_TIMEOUT_MS)
        compose.waitForText("Northwind Labs")
        compose.clickTag(JobMatchAnalyzeTestTags.SAVE)

        compose.waitForTag(JobMatchDetailTestTags.RESULT)
    }
}
