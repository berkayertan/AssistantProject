package com.careerassistant.feature.jobmatching

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.FieldError
import com.careerassistant.core.domain.model.JobPosting
import com.careerassistant.core.domain.model.JobPostingField
import com.careerassistant.core.domain.model.ResumeContent
import com.careerassistant.core.domain.usecase.AnalyzeJobMatchUseCase
import com.careerassistant.core.domain.usecase.DeleteJobMatchUseCase
import com.careerassistant.core.domain.usecase.GetSampleJobPostingUseCase
import com.careerassistant.core.domain.usecase.ObserveApplicationForJobUseCase
import com.careerassistant.core.domain.usecase.ObserveJobMatchUseCase
import com.careerassistant.core.domain.usecase.ObserveJobMatchesUseCase
import com.careerassistant.core.domain.usecase.ObserveResumesUseCase
import com.careerassistant.core.domain.usecase.SaveJobMatchUseCase
import com.careerassistant.core.testing.MainDispatcherRule
import com.careerassistant.core.testing.TEST_NOW
import com.careerassistant.core.testing.awaitSettledItem
import com.careerassistant.core.testing.repository.FakeAiRepository
import com.careerassistant.core.testing.repository.FakeApplicationRepository
import com.careerassistant.core.testing.repository.FakeJobMatchRepository
import com.careerassistant.core.testing.repository.FakeProfileRepository
import com.careerassistant.core.testing.repository.FakeResumeRepository
import com.careerassistant.core.testing.repository.FakeUserDataRepository
import com.careerassistant.core.testing.testJobMatch
import com.careerassistant.feature.jobmatching.analyze.AnalyzeFailure
import com.careerassistant.feature.jobmatching.analyze.AnalyzeStage
import com.careerassistant.feature.jobmatching.analyze.JobMatchAnalyzeAction
import com.careerassistant.feature.jobmatching.analyze.JobMatchAnalyzeViewModel
import com.careerassistant.feature.jobmatching.detail.JobMatchDetailUiState
import com.careerassistant.feature.jobmatching.detail.JobMatchDetailViewModel
import com.careerassistant.feature.jobmatching.list.JobMatchesUiState
import com.careerassistant.feature.jobmatching.list.JobMatchesViewModel
import com.careerassistant.feature.jobmatching.navigation.ARG_MATCH_ID
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.ZoneOffset

class JobMatchingViewModelsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val resumes = FakeResumeRepository()
    private val matches = FakeJobMatchRepository()
    private val ai = FakeAiRepository()
    private val applications = FakeApplicationRepository()
    private val sample = JobPosting(title = "Sample role", company = "Acme", description = "Kotlin and Compose. ".repeat(10))
    private val description = "We are hiring an Android engineer with Kotlin, Compose and Room experience. ".repeat(2)

    private fun analyzeViewModel() = JobMatchAnalyzeViewModel(
        ObserveResumesUseCase(resumes),
        AnalyzeJobMatchUseCase(resumes, FakeProfileRepository(), ai, Clock.fixed(TEST_NOW, ZoneOffset.UTC)),
        SaveJobMatchUseCase(matches),
        GetSampleJobPostingUseCase(FakeUserDataRepository(sampleJob = sample)),
    )

    private suspend fun cv(title: String) = resumes.createResume(title, null, "text", ResumeContent())

    // ---- List ------------------------------------------------------------------

    @Test
    fun `the list shows saved matches and whether a CV exists`() = runTest {
        val viewModel = JobMatchesViewModel(ObserveJobMatchesUseCase(matches), ObserveResumesUseCase(resumes))
        viewModel.uiState.test {
            assertEquals(JobMatchesUiState.Success(emptyList(), hasResume = false), awaitSettledItem { it == JobMatchesUiState.Loading })

            cv("CV")
            val id = matches.saveMatch(testJobMatch())
            val state = awaitSettledItem { (it as JobMatchesUiState.Success).matches.isEmpty() } as JobMatchesUiState.Success
            assertTrue(state.hasResume)
            assertEquals(listOf(id), state.matches.map { it.id })
        }
    }

    // ---- New match --------------------------------------------------------------

    @Test
    fun `the primary CV is selected by default and analysis needs a description`() = runTest {
        cv("Old CV")
        val second = cv("New CV")
        resumes.setPrimary(second)
        val viewModel = analyzeViewModel()

        viewModel.uiState.test {
            val state = awaitSettledItem { it.resumes == null }
            assertEquals(second, state.selectedResumeId)
            assertFalse(state.canAnalyze)

            viewModel.onAction(JobMatchAnalyzeAction.DescriptionChanged(description))
            assertTrue(awaitItem().canAnalyze)
        }
    }

    @Test
    fun `analysing shows the result, which can be saved`() = runTest {
        val id = cv("CV")
        val viewModel = analyzeViewModel()
        viewModel.uiState.test {
            awaitSettledItem { it.resumes == null }
            viewModel.onAction(JobMatchAnalyzeAction.DescriptionChanged(description))
            viewModel.onAction(JobMatchAnalyzeAction.Analyze)

            val result = awaitSettledItem { it.stage !is AnalyzeStage.Result }.stage as AnalyzeStage.Result
            assertEquals(id, result.match.resumeId)
            assertEquals("Senior Android Engineer", result.match.posting.title)
            assertTrue(matches.matches.value.isEmpty())

            viewModel.onAction(JobMatchAnalyzeAction.Save)
            val saved = awaitSettledItem { it.savedMatchId == null }
            assertEquals(matches.matches.value.single().id, saved.savedMatchId)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `invalid input shows field errors that clear when edited`() = runTest {
        cv("CV")
        val viewModel = analyzeViewModel()
        viewModel.uiState.test {
            awaitSettledItem { it.resumes == null }
            viewModel.onAction(JobMatchAnalyzeAction.DescriptionChanged("Too short"))
            viewModel.onAction(JobMatchAnalyzeAction.Analyze)
            val invalid = awaitSettledItem { it.errors.isEmpty() }
            assertEquals(mapOf(JobPostingField.Description to FieldError.TooShort), invalid.errors)
            assertEquals(AnalyzeStage.Editing, invalid.stage)

            viewModel.onAction(JobMatchAnalyzeAction.DescriptionChanged(description))
            assertTrue(awaitSettledItem { it.errors.isNotEmpty() }.errors.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `AI failures are reported and the form is kept`() = runTest {
        cv("CV")
        ai.failWith = AiError.RateLimited
        val viewModel = analyzeViewModel()
        viewModel.uiState.test {
            awaitSettledItem { it.resumes == null }
            viewModel.onAction(JobMatchAnalyzeAction.DescriptionChanged(description))
            viewModel.onAction(JobMatchAnalyzeAction.Analyze)

            val failed = awaitSettledItem { it.failure == null }
            assertEquals(AnalyzeFailure.Ai(AiError.RateLimited), failed.failure)
            assertEquals(AnalyzeStage.Editing, failed.stage)
            assertEquals(description, failed.form.description)

            viewModel.onAction(JobMatchAnalyzeAction.DismissFailure)
            assertNull(awaitItem().failure)
        }
    }

    @Test
    fun `the sample posting fills the form and a result can be edited again`() = runTest {
        cv("CV")
        val viewModel = analyzeViewModel()
        viewModel.uiState.test {
            awaitSettledItem { it.resumes == null }
            viewModel.onAction(JobMatchAnalyzeAction.UseSample)
            assertEquals("Acme", awaitItem().form.company)

            viewModel.onAction(JobMatchAnalyzeAction.Analyze)
            awaitSettledItem { it.stage !is AnalyzeStage.Result }
            viewModel.onAction(JobMatchAnalyzeAction.BackToEditing)
            val editing = awaitSettledItem { it.stage is AnalyzeStage.Result }
            assertEquals(AnalyzeStage.Editing, editing.stage)
            assertEquals("Sample role", editing.form.title)
        }
    }

    @Test
    fun `a failed save keeps the result and reports it`() = runTest {
        cv("CV")
        matches.failWrites = IOException("disk full")
        val viewModel = analyzeViewModel()
        viewModel.uiState.test {
            awaitSettledItem { it.resumes == null }
            viewModel.onAction(JobMatchAnalyzeAction.DescriptionChanged(description))
            viewModel.onAction(JobMatchAnalyzeAction.Analyze)
            awaitSettledItem { it.stage !is AnalyzeStage.Result }

            viewModel.onAction(JobMatchAnalyzeAction.Save)
            val failed = awaitSettledItem { it.failure == null }
            assertEquals(AnalyzeFailure.SaveFailed, failed.failure)
            assertFalse((failed.stage as AnalyzeStage.Result).isSaving)
            assertNull(failed.savedMatchId)
        }
    }

    // ---- Saved match ----------------------------------------------------------------

    private fun detailViewModel(id: Long) = JobMatchDetailViewModel(
        SavedStateHandle(mapOf(ARG_MATCH_ID to id)),
        ObserveJobMatchUseCase(matches),
        ObserveResumesUseCase(resumes),
        ObserveApplicationForJobUseCase(applications),
        DeleteJobMatchUseCase(matches),
    )

    @Test
    fun `a saved match shows the CV it was compared with, or none if deleted`() = runTest {
        val resumeId = cv("Android CV")
        val matchId = matches.saveMatch(testJobMatch(resumeId = resumeId))
        val viewModel = detailViewModel(matchId)

        viewModel.uiState.test {
            val state = awaitSettledItem { it == JobMatchDetailUiState.Loading } as JobMatchDetailUiState.Success
            assertEquals("Android CV", state.resumeTitle)

            resumes.deleteResume(resumeId)
            assertNull((awaitItem() as JobMatchDetailUiState.Success).resumeTitle)
        }
    }

    @Test
    fun `deleting a match removes it and closes the screen`() = runTest {
        val matchId = matches.saveMatch(testJobMatch())
        val viewModel = detailViewModel(matchId)

        viewModel.onDelete()

        assertTrue(viewModel.isDeleted.value)
        assertTrue(matches.matches.value.isEmpty())
        viewModel.uiState.test {
            assertEquals(JobMatchDetailUiState.NotFound, awaitSettledItem { it == JobMatchDetailUiState.Loading })
        }
    }
}
