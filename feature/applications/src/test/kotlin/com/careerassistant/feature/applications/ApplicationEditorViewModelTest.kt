package com.careerassistant.feature.applications

import androidx.lifecycle.SavedStateHandle
import com.careerassistant.core.domain.model.ApplicationDetails
import com.careerassistant.core.domain.model.ApplicationField
import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.domain.model.FieldError
import com.careerassistant.core.domain.usecase.DeleteApplicationUseCase
import com.careerassistant.core.domain.usecase.ObserveApplicationUseCase
import com.careerassistant.core.domain.usecase.ObserveJobMatchUseCase
import com.careerassistant.core.domain.usecase.SaveApplicationUseCase
import com.careerassistant.core.testing.MainDispatcherRule
import com.careerassistant.core.testing.TEST_NOW
import com.careerassistant.core.testing.TEST_TODAY
import com.careerassistant.core.testing.repository.FakeApplicationRepository
import com.careerassistant.core.testing.repository.FakeJobMatchRepository
import com.careerassistant.core.testing.testJobMatch
import com.careerassistant.core.testing.testApplication
import com.careerassistant.feature.applications.editor.ApplicationEditorAction
import com.careerassistant.feature.applications.editor.ApplicationEditorUiState
import com.careerassistant.feature.applications.editor.ApplicationEditorViewModel
import com.careerassistant.feature.applications.editor.EditorDialog
import com.careerassistant.feature.applications.editor.EditorFailure
import com.careerassistant.feature.applications.navigation.ApplicationEditorRoute
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.ZoneOffset

class ApplicationEditorViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeApplicationRepository(listOf(testApplication(5, company = "Orbitly", status = ApplicationStatus.Interview)))

    private val matches = FakeJobMatchRepository()

    private fun viewModel(id: Long = ApplicationEditorRoute.NEW, matchId: Long = ApplicationEditorRoute.NO_MATCH) = ApplicationEditorViewModel(
        savedStateHandle = SavedStateHandle(mapOf(ApplicationEditorRoute.ARG_ID to id, ApplicationEditorRoute.ARG_MATCH_ID to matchId)),
        observeApplication = ObserveApplicationUseCase(repository),
        saveApplication = SaveApplicationUseCase(repository),
        deleteApplication = DeleteApplicationUseCase(repository),
        observeJobMatch = ObserveJobMatchUseCase(matches),
        clock = Clock.fixed(TEST_NOW, ZoneOffset.UTC),
    )

    @Test
    fun `an application from a job match is prefilled, applied today and linked to the posting`() = runTest {
        val matchId = matches.saveMatch(testJobMatch(title = "Android Lead", company = "Acme"))
        val viewModel = viewModel(matchId = matchId)

        val details = viewModel.editing.details
        assertEquals("Acme", details.company)
        assertEquals("Android Lead", details.position)
        assertEquals(ApplicationStatus.Applied, details.status)
        assertEquals(TEST_NOW.atZone(ZoneOffset.UTC).toLocalDate(), details.appliedDate)
        assertEquals(matchId + FakeJobMatchRepository.JOB_ID_OFFSET, details.jobDescriptionId)

        viewModel.onAction(ApplicationEditorAction.Save)
        assertEquals(details.jobDescriptionId, repository.applications.value.last().details.jobDescriptionId)
    }

    private val ApplicationEditorViewModel.editing get() = uiState.value as ApplicationEditorUiState.Editing

    @Test
    fun `new application starts blank and saving it creates one`() {
        val viewModel = viewModel()
        assertTrue(viewModel.editing.isNew)

        viewModel.onAction(ApplicationEditorAction.Update(ApplicationDetails(company = "Acme", position = "Android Lead")))
        viewModel.onAction(ApplicationEditorAction.Save)

        assertEquals(ApplicationEditorUiState.Finished, viewModel.uiState.value)
        assertEquals(2, repository.applications.value.size)
    }

    @Test
    fun `invalid input shows field errors, and editing clears them`() {
        val viewModel = viewModel()
        viewModel.onAction(ApplicationEditorAction.Save)

        assertEquals(
            mapOf(ApplicationField.Company to FieldError.Required, ApplicationField.Position to FieldError.Required),
            viewModel.editing.errors,
        )
        viewModel.onAction(ApplicationEditorAction.Update(ApplicationDetails(company = "A")))
        assertTrue(viewModel.editing.errors.isEmpty())
        assertEquals(1, repository.applications.value.size)
    }

    @Test
    fun `existing application loads and updates in place`() {
        val viewModel = viewModel(id = 5)
        val loaded = viewModel.editing
        assertEquals("Orbitly", loaded.details.company)

        viewModel.onAction(ApplicationEditorAction.Update(loaded.details.copy(status = ApplicationStatus.Offer)))
        viewModel.onAction(ApplicationEditorAction.Save)

        assertEquals(ApplicationEditorUiState.Finished, viewModel.uiState.value)
        assertEquals(ApplicationStatus.Offer, repository.applications.value.single().details.status)
    }

    @Test
    fun `unknown id shows not found`() {
        assertEquals(ApplicationEditorUiState.NotFound, viewModel(id = 404).uiState.value)
    }

    @Test
    fun `leaving Interested fills in today's applied date once`() {
        val viewModel = viewModel()
        viewModel.onAction(ApplicationEditorAction.Update(ApplicationDetails(status = ApplicationStatus.Applied)))
        assertEquals(TEST_TODAY, viewModel.editing.details.appliedDate)

        // A cleared date stays cleared while the status doesn't leave Interested again.
        viewModel.onAction(ApplicationEditorAction.Update(viewModel.editing.details.copy(appliedDate = null, status = ApplicationStatus.Interview)))
        assertNull(viewModel.editing.details.appliedDate)
    }

    @Test
    fun `closing with unsaved changes asks first`() {
        val viewModel = viewModel(id = 5)
        viewModel.onAction(ApplicationEditorAction.Close)
        assertEquals(ApplicationEditorUiState.Finished, viewModel.uiState.value)

        val edited = viewModel(id = 5)
        edited.onAction(ApplicationEditorAction.Update(edited.editing.details.copy(notes = "changed")))
        edited.onAction(ApplicationEditorAction.Close)
        assertEquals(EditorDialog.ConfirmDiscard, edited.editing.dialog)

        edited.onAction(ApplicationEditorAction.DismissDialog)
        assertNull(edited.editing.dialog)
        edited.onAction(ApplicationEditorAction.Close)
        edited.onAction(ApplicationEditorAction.ConfirmDiscard)
        assertEquals(ApplicationEditorUiState.Finished, edited.uiState.value)
        assertEquals("", repository.applications.value.single().details.notes)
    }

    @Test
    fun `delete asks for confirmation, then removes the application`() {
        val viewModel = viewModel(id = 5)
        viewModel.onAction(ApplicationEditorAction.RequestDelete)
        assertEquals(EditorDialog.ConfirmDelete, viewModel.editing.dialog)

        viewModel.onAction(ApplicationEditorAction.ConfirmDelete)
        assertEquals(ApplicationEditorUiState.Finished, viewModel.uiState.value)
        assertTrue(repository.applications.value.isEmpty())
    }

    @Test
    fun `storage failure keeps the form and reports it`() {
        val viewModel = viewModel(id = 5)
        repository.failWrites = IOException("disk full")

        viewModel.onAction(ApplicationEditorAction.Save)
        assertEquals(EditorFailure.Save, viewModel.editing.failure)
        assertEquals(false, viewModel.editing.isSaving)

        viewModel.onAction(ApplicationEditorAction.ConfirmDelete)
        assertEquals(EditorFailure.Delete, viewModel.editing.failure)
    }
}
