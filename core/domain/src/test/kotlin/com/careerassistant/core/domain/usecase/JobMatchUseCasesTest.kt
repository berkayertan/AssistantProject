package com.careerassistant.core.domain.usecase

import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.FieldError
import com.careerassistant.core.domain.model.JobPosting
import com.careerassistant.core.domain.model.JobPostingField
import com.careerassistant.core.domain.model.PersonalInfo
import com.careerassistant.core.domain.model.ResumeContent
import com.careerassistant.core.domain.model.UserProfile
import com.careerassistant.core.testing.TEST_NOW
import com.careerassistant.core.testing.repository.FakeAiRepository
import com.careerassistant.core.testing.repository.FakeJobMatchRepository
import com.careerassistant.core.testing.repository.FakeProfileRepository
import com.careerassistant.core.testing.repository.FakeResumeRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.ZoneOffset

class JobMatchUseCasesTest {

    private val resumes = FakeResumeRepository()
    private val profile = FakeProfileRepository(UserProfile.Empty.copy(personalInfo = PersonalInfo(headline = "Android Developer")))
    private val ai = FakeAiRepository()
    private val matches = FakeJobMatchRepository()
    private val analyze = AnalyzeJobMatchUseCase(resumes, profile, ai, Clock.fixed(TEST_NOW, ZoneOffset.UTC))
    private val description = "We are looking for a Senior Android Engineer with Kotlin and Compose experience. ".repeat(2)

    @Test
    fun `a valid posting is compared with the CV and returned unsaved`() = runTest {
        val id = resumes.createResume("CV", null, "text", ResumeContent(fullName = "Ada"))

        val outcome = analyze(id, JobPosting(title = " Android Lead ", description = "  $description  ")) as JobMatchOutcome.Matched

        val match = outcome.match
        assertEquals(0L, match.id)
        assertEquals(id, match.resumeId)
        assertEquals("Android Lead", match.posting.title)
        assertEquals(description.trim(), match.posting.description)
        assertEquals(72, match.matchScore)
        assertEquals(AnalysisSource.DemoAi, match.source)
        assertEquals(TEST_NOW, match.createdAt)
        assertEquals("Android Developer", ai.jobMatchRequests.single().profile.personalInfo.headline)
        assertTrue(matches.matches.value.isEmpty())
    }

    @Test
    fun `empty title, company and location are filled from the posting`() = runTest {
        val id = resumes.createResume("CV", null, "text", ResumeContent())

        val match = (analyze(id, JobPosting(description = description, company = "Acme")) as JobMatchOutcome.Matched).match

        assertEquals("Senior Android Engineer", match.posting.title)
        assertEquals("Acme", match.posting.company)
        assertEquals("Remote", match.posting.location)
    }

    @Test
    fun `invalid input is rejected before calling the AI`() = runTest {
        val id = resumes.createResume("CV", null, "text", ResumeContent())

        val outcome = analyze(id, JobPosting(description = "Too short", sourceUrl = "not a link"))

        assertEquals(
            JobMatchOutcome.Invalid(mapOf(JobPostingField.Description to FieldError.TooShort, JobPostingField.SourceUrl to FieldError.InvalidUrl)),
            outcome,
        )
        assertTrue(ai.jobMatchRequests.isEmpty())
    }

    @Test
    fun `a missing CV and AI failures are reported`() = runTest {
        assertEquals(JobMatchOutcome.ResumeNotFound, analyze(42, JobPosting(description = description)))

        val id = resumes.createResume("CV", null, "text", ResumeContent())
        ai.failWith = AiError.Timeout
        assertEquals(JobMatchOutcome.Failed(AiError.Timeout), analyze(id, JobPosting(description = description)))
    }

    @Test
    fun `saving stores a new match and deleting removes it`() = runTest {
        val id = resumes.createResume("CV", null, "text", ResumeContent())
        val match = (analyze(id, JobPosting(description = description)) as JobMatchOutcome.Matched).match

        val savedId = SaveJobMatchUseCase(matches)(match)
        assertEquals(match.copy(id = savedId, jobDescriptionId = savedId + FakeJobMatchRepository.JOB_ID_OFFSET), ObserveJobMatchUseCase(matches)(savedId).first())

        DeleteJobMatchUseCase(matches)(savedId)
        assertTrue(ObserveJobMatchesUseCase(matches)().first().isEmpty())
    }
}
