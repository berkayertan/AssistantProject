package com.careerassistant.feature.applications.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerassistant.core.domain.model.ApplicationDetails
import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.domain.usecase.DeleteApplicationUseCase
import com.careerassistant.core.domain.usecase.ObserveJobMatchUseCase
import com.careerassistant.core.domain.usecase.ObserveApplicationUseCase
import com.careerassistant.core.domain.usecase.SaveApplicationResult
import com.careerassistant.core.domain.usecase.SaveApplicationUseCase
import com.careerassistant.feature.applications.navigation.ApplicationEditorRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class ApplicationEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val observeApplication: ObserveApplicationUseCase,
    private val saveApplication: SaveApplicationUseCase,
    private val deleteApplication: DeleteApplicationUseCase,
    private val observeJobMatch: ObserveJobMatchUseCase,
    private val clock: Clock,
) : ViewModel() {

    /** Null for a new application. Read by key so the ViewModel stays unit-testable. */
    private val applicationId: Long? =
        savedStateHandle.get<Long>(ApplicationEditorRoute.ARG_ID)?.takeIf { it != ApplicationEditorRoute.NEW }

    private val _uiState = MutableStateFlow(
        if (applicationId == null) {
            val blank = ApplicationDetails()
            ApplicationEditorUiState.Editing(isNew = true, details = blank, original = blank)
        } else {
            ApplicationEditorUiState.Loading
        },
    )
    val uiState: StateFlow<ApplicationEditorUiState> = _uiState.asStateFlow()

    private val matchId: Long? = savedStateHandle.get<Long>(ApplicationEditorRoute.ARG_MATCH_ID)
        ?.takeIf { it != ApplicationEditorRoute.NO_MATCH }

    init {
        if (applicationId != null) load(applicationId) else if (matchId != null) prefillFromMatch(matchId)
    }

    /** Fills a new application from a saved job match; nothing is stored until the user saves. */
    private fun prefillFromMatch(id: Long) = viewModelScope.launch {
        val match = observeJobMatch(id).first() ?: return@launch
        val posting = match.posting
        val details = ApplicationDetails(
            company = posting.company,
            position = posting.title,
            location = posting.location,
            jobUrl = posting.sourceUrl.orEmpty(),
            status = ApplicationStatus.Applied,
            appliedDate = LocalDate.now(clock),
            jobDescriptionId = match.jobDescriptionId,
        )
        updateEditing { it.copy(details = details) }
    }

    private fun load(id: Long) = viewModelScope.launch {
        val application = observeApplication(id).first()
        _uiState.value = if (application == null) {
            ApplicationEditorUiState.NotFound
        } else {
            ApplicationEditorUiState.Editing(isNew = false, details = application.details, original = application.details)
        }
    }

    fun onAction(action: ApplicationEditorAction) {
        when (action) {
            is ApplicationEditorAction.Update -> updateEditing { state ->
                state.copy(details = action.details.withAutoDates(previous = state.details), errors = emptyMap())
            }
            ApplicationEditorAction.Save -> save()
            ApplicationEditorAction.Close -> {
                val state = _uiState.value
                if (state is ApplicationEditorUiState.Editing && state.hasChanges) {
                    updateEditing { it.copy(dialog = EditorDialog.ConfirmDiscard) }
                } else {
                    _uiState.value = ApplicationEditorUiState.Finished
                }
            }
            ApplicationEditorAction.ConfirmDiscard -> _uiState.value = ApplicationEditorUiState.Finished
            ApplicationEditorAction.RequestDelete -> updateEditing { it.copy(dialog = EditorDialog.ConfirmDelete) }
            ApplicationEditorAction.ConfirmDelete -> delete()
            ApplicationEditorAction.DismissDialog -> updateEditing { it.copy(dialog = null) }
        }
    }

    /**
     * Moving an application past "Interested" without an applied date sets it to today,
     * the most likely value; the user can still change or clear it.
     */
    private fun ApplicationDetails.withAutoDates(previous: ApplicationDetails): ApplicationDetails {
        val leftInterested = previous.status == ApplicationStatus.Interested && status != ApplicationStatus.Interested
        return if (leftInterested && appliedDate == null) copy(appliedDate = LocalDate.now(clock)) else this
    }

    private fun save() {
        val state = _uiState.value as? ApplicationEditorUiState.Editing ?: return
        if (state.isSaving) return
        _uiState.value = state.copy(isSaving = true, failure = null)
        viewModelScope.launch {
            try {
                when (val result = saveApplication(applicationId, state.details)) {
                    is SaveApplicationResult.Saved -> _uiState.value = ApplicationEditorUiState.Finished
                    is SaveApplicationResult.Invalid ->
                        updateEditing { it.copy(isSaving = false, errors = result.errors) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateEditing { it.copy(isSaving = false, failure = EditorFailure.Save) }
            }
        }
    }

    private fun delete() {
        val id = applicationId ?: return
        updateEditing { it.copy(dialog = null, failure = null) }
        viewModelScope.launch {
            try {
                deleteApplication(id)
                _uiState.value = ApplicationEditorUiState.Finished
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateEditing { it.copy(failure = EditorFailure.Delete) }
            }
        }
    }

    private inline fun updateEditing(transform: (ApplicationEditorUiState.Editing) -> ApplicationEditorUiState.Editing) {
        _uiState.update { state -> if (state is ApplicationEditorUiState.Editing) transform(state) else state }
    }
}
