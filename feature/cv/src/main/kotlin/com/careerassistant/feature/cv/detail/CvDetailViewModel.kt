package com.careerassistant.feature.cv.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerassistant.core.domain.model.CvAnalysis
import com.careerassistant.core.domain.model.Resume
import com.careerassistant.core.domain.usecase.DeleteResumeUseCase
import com.careerassistant.core.domain.usecase.ObserveCvAnalysisUseCase
import com.careerassistant.core.domain.usecase.ObserveResumeUseCase
import com.careerassistant.core.domain.usecase.SetPrimaryResumeUseCase
import com.careerassistant.feature.cv.navigation.ARG_RESUME_ID
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface CvDetailUiState {
    data object Loading : CvDetailUiState
    data object NotFound : CvDetailUiState

    data class Success(
        val resume: Resume,
        val latestAnalysis: CvAnalysis?,
        val showRawText: Boolean = false,
        val confirmDelete: Boolean = false,
    ) : CvDetailUiState

    /** The CV was deleted; the screen closes. */
    data object Deleted : CvDetailUiState
}

sealed interface CvDetailAction {
    data object SetPrimary : CvDetailAction
    data object ShowRawText : CvDetailAction
    data object HideRawText : CvDetailAction
    data object RequestDelete : CvDetailAction
    data object ConfirmDelete : CvDetailAction
    data object DismissDelete : CvDetailAction
}

@HiltViewModel
class CvDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeResume: ObserveResumeUseCase,
    observeAnalysis: ObserveCvAnalysisUseCase,
    private val setPrimary: SetPrimaryResumeUseCase,
    private val deleteResume: DeleteResumeUseCase,
) : ViewModel() {

    val resumeId: Long = checkNotNull(savedStateHandle.get<Long>(ARG_RESUME_ID))

    private data class Overlay(val showRawText: Boolean = false, val confirmDelete: Boolean = false, val deleted: Boolean = false)

    private val overlay = MutableStateFlow(Overlay())

    val uiState: StateFlow<CvDetailUiState> = combine(
        observeResume(resumeId),
        observeAnalysis(resumeId),
        overlay,
    ) { resume, analysis, overlay ->
        when {
            overlay.deleted -> CvDetailUiState.Deleted
            resume == null -> CvDetailUiState.NotFound
            else -> CvDetailUiState.Success(resume, analysis, overlay.showRawText, overlay.confirmDelete)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CvDetailUiState.Loading)

    fun onAction(action: CvDetailAction) {
        when (action) {
            CvDetailAction.SetPrimary -> viewModelScope.launch { setPrimary(resumeId) }
            CvDetailAction.ShowRawText -> overlay.update { it.copy(showRawText = true) }
            CvDetailAction.HideRawText -> overlay.update { it.copy(showRawText = false) }
            CvDetailAction.RequestDelete -> overlay.update { it.copy(confirmDelete = true) }
            CvDetailAction.DismissDelete -> overlay.update { it.copy(confirmDelete = false) }
            CvDetailAction.ConfirmDelete -> viewModelScope.launch {
                // Mark first so the screen closes instead of briefly showing "not found".
                overlay.update { it.copy(confirmDelete = false, deleted = true) }
                deleteResume(resumeId)
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
