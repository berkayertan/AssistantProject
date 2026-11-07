package com.careerassistant.app

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTextInput
import com.careerassistant.app.navigation.TopLevelDestination
import com.careerassistant.core.domain.model.InterviewType
import com.careerassistant.feature.interview.home.InterviewHomeTestTags
import com.careerassistant.feature.interview.session.InterviewSessionTestTags
import com.careerassistant.feature.jobmatching.list.JobMatchingTestTags
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
class InterviewFlowTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun anAnswerGetsFeedbackAndTheNextQuestion() {
        compose.openTab(TopLevelDestination.Jobs)
        compose.clickTag(JobMatchingTestTags.INTERVIEW_TOOL)
        compose.clickTag(InterviewHomeTestTags.type(InterviewType.Behavioral))
        compose.clickTag(InterviewHomeTestTags.START)

        compose.waitForTag(InterviewSessionTestTags.ANSWER, AI_TIMEOUT_MS)
        compose.waitForText("Question 1 of 5")
        compose.onAllNodes(hasTestTag(InterviewSessionTestTags.ANSWER)).onFirst().performTextInput(
            "In my last team I led the migration of our checkout screen. I planned it with design, built it with two " +
                "teammates and we shipped it behind an experiment. As a result completion improved by 12%.",
        )
        compose.clickTag(InterviewSessionTestTags.SEND)

        compose.waitForTag(InterviewSessionTestTags.FEEDBACK, AI_TIMEOUT_MS)
        compose.waitForText("Question 2 of 5", AI_TIMEOUT_MS)
    }
}
