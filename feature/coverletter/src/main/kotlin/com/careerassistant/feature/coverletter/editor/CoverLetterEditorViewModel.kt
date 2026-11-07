package com.careerassistant.feature.coverletter.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerassistant.core.common.result.catchingFailures
import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.CoverLetterField
import com.careerassistant.core.domain.model.CoverLetterInput
import com.careerassistant.core.domain.model.CoverLetterTone
import com.careerassistant.core.domain.model.FieldError
import com.careerassistant.core.domain.model.ResumeOverview
import com.careerassistant.core.domain.model.SaveResult
import com.careerassistant.core.domain.usecase.CoverLetterGeneration
import com.careerassistant.core.domain.usecase.DeleteCoverLetterUseCase
import com.careerassistant.core.domain.usecase.GenerateCoverLetterUseCase
import com.careerassistant.core.domain.usecase.ObserveCoverLetterUseCase
import com.careerassistant.core.domain.usecase.ObserveJobMatchUseCase
import com.careerassistant.core.domain.usecase.ObserveResumesUseCase
import com.careerassistant.core.domain.usecase.SaveCoverLetterUseCase
import com.careerassistant.feature.coverletter.navigation.ARG_LETTER_ID
import com.careerassistant.feature.coverletter.navigation.ARG_MATCH_ID
import com.careerassistant.feature.coverletter.navigation.NONE
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class EditorMessage { Saved, Copied }

sealed interface EditorFailure {
    data class Generation(val error: AiError) : EditorFailure
    data object ResumeMissing : EditorFailure
    data object SaveFailed : EditorFailure
    data object Unexpected : EditorFailure
}

data class CoverLetterEditorUiState(
    val isLoading: Boolean = true,
    /** Null until the letter is saved for the first time. */
    val letterId: Long? = null,
    val input: CoverLetterInput = CoverLetterInput(),
    val content: String = "",
    /** The content as last saved, to know whether there are unsaved edits. */
    val savedContent: String? = null,
    val resumes: List<ResumeOverview> = emptyList(),
    val selectedResumeId: Long? = null,
    val errors: Map<CoverLetterField, FieldError> = emptyMap(),
    val isGenerating: Boolean = false,
    val isSaving: Boolean = false,
    /** Who wrote the current draft; null when it was loaded or typed. */
    val source: AnalysisSource? = null,
    val failure: EditorFailure? = null,
    val message: EditorMessage? = null,
    val isDeleted: Boolean = false,
) {
    val hasDraft: Boolean get() = content.isNotBlank()
    val hasUnsavedChanges: Boolean get() = hasDraft && content != savedContent
    val canGenerate: Boolean get() = !isGenerating && selectedResumeId != null
}

sealed interface CoverLetterEditorAction {
    data class CompanyChanged(val value: String) : CoverLetterEditorAction
    data class PositionChanged(val value: String) : CoverLetterEditorAction
    data class DescriptionChanged(val value: String) : CoverLetterEditorAction
    data class ToneSelected(val tone: CoverLetterTone) : CoverLetterEditorAction
    data class ResumeSelected(val id: Long) : CoverLetterEditorAction
    data class ContentChanged(val value: String) : CoverLetterEditorAction
    data object Generate : CoverLetterEditorAction
    data object Save : CoverLetterEditorAction
    data object Copied : CoverLetterEditorAction
    data object Delete : CoverLetterEditorAction
    data object DismissFailure : CoverLetterEditorAction
    data object MessageShown : CoverLetterEditorAction
}

@HiltViewModel
class CoverLetterEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeResumes: ObserveResumesUseCase,
    observeLetter: ObserveCoverLetterUseCase,
    observeJobMatch: ObserveJobMatchUseCase,
    private val generate: GenerateCoverLetterUseCase,
    private val save: SaveCoverLetterUseCase,
    private val delete: DeleteCoverLetterUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CoverLetterEditorUiState())
    val uiState: StateFlow<CoverLetterEditorUiState> = _uiState.asStateFlow()

    init {
        val letterId = savedStateHandle.get<Long>(ARG_LETTER_ID)?.takeIf { it != NONE }
        val matchId = savedStateHandle.get<Long>(ARG_MATCH_ID)?.takeIf { it != NONE }
        viewModelScope.launch {
            val letter = letterId?.let { observeLetter(it).first() }
            val match = matchId?.let { observeJobMatch(it).first() }
            _uiState.update { state ->
                when {
                    letter != null -> state.copy(
                        letterId = letter.id,
                        input = CoverLetterInput(letter.companyName, letter.positionTitle, "", letter.tone),
                        content = letter.content,
                        savedContent = letter.content,
                    )
                    match != null -> state.copy(
                        input = state.input.copy(
                            companyName = match.posting.company,
                            positionTitle = match.posting.title,
                            jobDescription = match.posting.description,
                        ),
                        selectedResumeId = match.resumeId,
                    )
                    else -> state
                }.copy(isLoading = false)
            }
            observeResumes().collect { resumes ->
                _uiState.update { state ->
                    val selected = state.selectedResumeId?.takeIf { id -> resumes.any { it.id == id } }
                        ?: resumes.firstOrNull { it.isPrimary }?.id
                        ?: resumes.firstOrNull()?.id
                    state.copy(resumes = resumes, selectedResumeId = selected)
                }
            }
        }
    }

    fun onAction(action: CoverLetterEditorAction) {
        when (action) {
            is CoverLetterEditorAction.CompanyChanged -> editInput(CoverLetterField.CompanyName) { it.copy(companyName = action.value) }
            is CoverLetterEditorAction.PositionChanged -> editInput(CoverLetterField.PositionTitle) { it.copy(positionTitle = action.value) }
            is CoverLetterEditorAction.DescriptionChanged -> editInput(CoverLetterField.JobDescription) { it.copy(jobDescription = action.value) }
            is CoverLetterEditorAction.ToneSelected -> editInput(null) { it.copy(tone = action.tone) }
            is CoverLetterEditorAction.ResumeSelected -> _uiState.update { it.copy(selectedResumeId = action.id) }
            is CoverLetterEditorAction.ContentChanged -> _uiState.update {
                it.copy(content = action.value, errors = it.errors - CoverLetterField.Content)
            }
            CoverLetterEditorAction.Generate -> generateLetter()
            CoverLetterEditorAction.Save -> saveLetter()
            CoverLetterEditorAction.Copied -> _uiState.update { it.copy(message = EditorMessage.Copied) }
            CoverLetterEditorAction.Delete -> deleteLetter()
            CoverLetterEditorAction.DismissFailure -> _uiState.update { it.copy(failure = null) }
            CoverLetterEditorAction.MessageShown -> _uiState.update { it.copy(message = null) }
        }
    }

    private fun editInput(field: CoverLetterField?, edit: (CoverLetterInput) -> CoverLetterInput) = _uiState.update {
        it.copy(input = edit(it.input), errors = if (field == null) it.errors else it.errors - field)
    }

    private fun generateLetter() {
        val state = _uiState.value
        val resumeId = state.selectedResumeId
        if (!state.canGenerate || resumeId == null) return
        _uiState.update { it.copy(isGenerating = true, failure = null) }
        viewModelScope.launch {
            val result = catchingFailures { generate(resumeId, state.input) }.getOrNull()
            _uiState.update {
                when (result) {
                    null -> it.copy(isGenerating = false, failure = EditorFailure.Unexpected)
                    is CoverLetterGeneration.Generated -> it.copy(
                        isGenerating = false,
                        content = result.letter.text,
                        source = result.letter.source,
                        errors = emptyMap(),
                    )
                    is CoverLetterGeneration.Invalid -> it.copy(isGenerating = false, errors = result.errors)
                    CoverLetterGeneration.ResumeNotFound -> it.copy(isGenerating = false, failure = EditorFailure.ResumeMissing)
                    is CoverLetterGeneration.Failed -> it.copy(isGenerating = false, failure = EditorFailure.Generation(result.error))
                }
            }
        }
    }

    private fun saveLetter() {
        val state = _uiState.value
        if (state.isSaving) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                val (id, result) = save(state.letterId, state.input, state.content)
                _uiState.update {
                    when (result) {
                        SaveResult.Saved -> it.copy(isSaving = false, letterId = id, savedContent = state.content, message = EditorMessage.Saved)
                        is SaveResult.Invalid -> it.copy(isSaving = false, errors = result.errors)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, failure = EditorFailure.SaveFailed) }
            }
        }
    }

    private fun deleteLetter() {
        val id = _uiState.value.letterId ?: return
        viewModelScope.launch {
            catchingFailures { delete(id) }
                .onSuccess { _uiState.update { it.copy(isDeleted = true) } }
                .onFailure { _uiState.update { it.copy(failure = EditorFailure.Unexpected) } }
        }
    }
}
