package com.careerassistant.core.domain.usecase

import app.cash.turbine.test
import com.careerassistant.core.domain.model.AiMode
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.domain.model.CvAnalysis
import com.careerassistant.core.domain.model.CvCategoryScore
import com.careerassistant.core.domain.model.CvFinding
import com.careerassistant.core.domain.model.CvScoreCategory
import com.careerassistant.core.domain.model.FindingCode
import com.careerassistant.core.domain.model.FindingSeverity
import com.careerassistant.core.domain.model.InterviewProgress
import com.careerassistant.core.domain.model.PersonalInfo
import com.careerassistant.core.domain.model.Recommendation
import com.careerassistant.core.domain.model.ResumeContent
import com.careerassistant.core.domain.model.UserProfile
import com.careerassistant.core.testing.TEST_NOW
import com.careerassistant.core.testing.repository.FakeAiRepository
import com.careerassistant.core.testing.repository.FakeApplicationRepository
import com.careerassistant.core.testing.repository.FakeInterviewRepository
import com.careerassistant.core.testing.repository.FakeJobMatchRepository
import com.careerassistant.core.testing.repository.FakeProfileRepository
import com.careerassistant.core.testing.repository.FakeResumeRepository
import com.careerassistant.core.testing.testApplication
import com.careerassistant.core.testing.testJobMatch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.ZoneOffset

class ObserveDashboardUseCaseTest {

    private val clock = Clock.fixed(TEST_NOW, ZoneOffset.UTC)
    private val profiles = FakeProfileRepository(UserProfile.Empty.copy(personalInfo = PersonalInfo(fullName = "Deniz Kaya")))
    private val applications = FakeApplicationRepository()
    private val resumes = FakeResumeRepository()
    private val matches = FakeJobMatchRepository()
    private val interviews = FakeInterviewRepository()
    private val ai = FakeAiRepository(AiMode.Demo)
    private val useCase = ObserveDashboardUseCase(
        ObserveUserSummaryUseCase(profiles),
        ObserveApplicationStatsUseCase(applications, clock),
        resumes,
        matches,
        interviews,
        ai,
    )

    private fun analysis(resumeId: Long, score: Int, findings: List<CvFinding> = emptyList()) = CvAnalysis(
        resumeId = resumeId,
        overallScore = score,
        categoryScores = listOf(CvCategoryScore(CvScoreCategory.Keywords, score)),
        targetRole = "Android Engineer",
        matchedKeywords = emptyList(),
        missingKeywords = emptyList(),
        findings = findings,
        source = AnalysisSource.DemoAi,
        createdAt = TEST_NOW,
    )

    @Test
    fun `with no data the dashboard is empty but complete`() = runTest {
        useCase().test {
            val dashboard = awaitItem()
            assertEquals("Deniz", dashboard.user.firstName)
            assertNull(dashboard.cvScore)
            assertNull(dashboard.primaryResumeId)
            assertEquals(0, dashboard.applicationStats.total)
            assertEquals(InterviewProgress.None, dashboard.interviewProgress)
            assertTrue(dashboard.recentMatches.isEmpty())
            assertTrue(dashboard.recommendations.isEmpty())
            assertTrue(dashboard.isAiDemoMode)
        }
    }

    @Test
    fun `shows the primary CV's latest score and follows primary changes`() = runTest {
        val first = resumes.createResume("First", null, "", ResumeContent())
        val second = resumes.createResume("Second", null, "", ResumeContent())
        resumes.saveAnalysis(analysis(first, 61))
        resumes.saveAnalysis(analysis(second, 88))

        useCase().test {
            val dashboard = awaitItem()
            assertEquals(first, dashboard.primaryResumeId)
            assertEquals(61, dashboard.cvScore!!.overallScore)

            resumes.setPrimary(second)
            val updated = expectMostRecentItemMatching { it.primaryResumeId == second }
            assertEquals(88, updated.cvScore!!.overallScore)
        }
    }

    @Test
    fun `combines tracker stats, newest matches first, limited`() = runTest {
        applications.applications.value = listOf(
            testApplication(1, status = ApplicationStatus.Applied),
            testApplication(2, status = ApplicationStatus.Offer),
        )
        (1..7).forEach { matches.saveMatch(testJobMatch(title = "Job $it", createdAt = TEST_NOW - Duration.ofHours(10L - it))) }

        useCase().test {
            val dashboard = awaitItem()
            assertEquals(2, dashboard.applicationStats.total)
            assertEquals(1, dashboard.applicationStats.countOf(ApplicationStatus.Offer))
            assertEquals(ObserveDashboardUseCase.MAX_RECENT_MATCHES, dashboard.recentMatches.size)
            assertEquals("Job 7", dashboard.recentMatches.first().jobTitle)
        }
    }

    @Test
    fun `recommendations mix CV fixes with the newest match's advice`() = runTest {
        val id = resumes.createResume("CV", null, "", ResumeContent())
        val finding = CvFinding(CvScoreCategory.ExperiencePresentation, FindingSeverity.High, FindingCode.NoMetrics, "Dev")
        resumes.saveAnalysis(analysis(id, 70, listOf(finding)))
        val matchId = matches.saveMatch(testJobMatch(improvements = listOf("Add GraphQL"), topics = listOf("Compose")))

        useCase().test {
            val recommendations = awaitItem().recommendations
            assertEquals(
                listOf(
                    Recommendation.ImproveCv(id, finding),
                    Recommendation.TailorForJob(matchId, "Senior Android Engineer", "Northwind Labs", "Add GraphQL"),
                    Recommendation.PrepareTopic(matchId, "Senior Android Engineer", "Northwind Labs", "Compose"),
                ),
                recommendations,
            )
        }
    }

    @Test
    fun `live AI mode is not flagged as demo`() = runTest {
        ai.mode = AiMode.Live
        useCase().test { assertFalse(awaitItem().isAiDemoMode) }
    }

    @Test
    fun `re-emits when the profile or the applications change`() = runTest {
        useCase().test {
            assertEquals(0, awaitItem().applicationStats.total)

            applications.saveApplication(null, testApplication(0).details)
            assertEquals(1, awaitItem().applicationStats.total)

            profiles.savePersonalInfo(PersonalInfo(fullName = "Ada Lovelace"))
            assertEquals("Ada", awaitItem().user.firstName)
        }
    }

    private suspend fun <T> app.cash.turbine.ReceiveTurbine<T>.expectMostRecentItemMatching(predicate: (T) -> Boolean): T {
        while (true) {
            val item = awaitItem()
            if (predicate(item)) return item
        }
    }
}
