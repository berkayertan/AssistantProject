package com.careerassistant.feature.jobmatching.analyze

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerassistant.core.common.result.catchingFailures
import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.FieldError
import com.careerassistant.core.domain.model.JobMatch
import com.careerassistant.core.domain.model.JobPosting
import com.careerassistant.core.domain.model.JobPostingField
import com.careerassistant.core.domain.model.ResumeOverview
import com.careerassistant.core.domain.usecase.AnalyzeJobMatchUseCase
import com.careerassistant.core.domain.usecase.GetSampleJobPostingUseCase
import com.careerassistant.core.domain.usecase.JobMatchOutcome
import com.careerassistant.core.domain.usecase.ObserveResumesUseCase
import com.careerassistant.core.domain.usecase.SaveJobMatchUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** What the user typed about the job. */
data class JobPostingForm(
    val title: String = "",
    val company: String = "",
    val location: String = "",
    val description: String = "",
    val sourceUrl: String = "",
) {
    fun toPosting() = JobPosting(title, company, location, description, sourceUrl.ifBlank { null })

    companion object {
        fun from(posting: JobPosting) = JobPostingForm(
            title = posting.title,
            company = posting.company,
            location = posting.location,
            description = posting.description,
            sourceUrl = posting.sourceUrl.orEmpty(),
        )
    }
}

sealed interface AnalyzeStage {
    data object Editing : AnalyzeStage
    data object Analyzing : AnalyzeStage

    /** The comparison is ready and can be saved. */
    data class Result(val match: JobMatch, val isSaving: Boolean = false) : AnalyzeStage
}

sealed interface AnalyzeFailure {
    data class Ai(val error: AiError) : AnalyzeFailure

    /** The selected CV was deleted meanwhile. */
    data object ResumeMissing : AnalyzeFailure
    data object SaveFailed : AnalyzeFailure

    /** Something other than the AI failed, e.g. reading the CV from storage. */
    data object Unexpected : AnalyzeFailure
}

data class JobMatchAnalyzeUiState(
    val form: JobPostingForm = JobPostingForm(),
    val errors: Map<JobPostingField, FieldError> = emptyMap(),
    /** The user's CVs, primary first; null while loading. */
    val resumes: List<ResumeOverview>? = null,
    val selectedResumeId: Long? = null,
    val stage: AnalyzeStage = AnalyzeStage.Editing,
    val failure: AnalyzeFailure? = null,
    /** Set once the match is saved, to navigate to it. */
    val savedMatchId: Long? = null,
) {
    val canAnalyze: Boolean
        get() = stage == AnalyzeStage.Editing && selectedResumeId != null && form.description.isNotBlank()

    val selectedResumeTitle: String?
        get() = resumes?.firstOrNull { it.id == selectedResumeId }?.title
}

sealed interface JobMatchAnalyzeAction {
    data class TitleChanged(val value: String) : JobMatchAnalyzeAction
    data class CompanyChanged(val value: String) : JobMatchAnalyzeAction
    data class LocationChanged(val value: String) : JobMatchAnalyzeAction
    data class DescriptionChanged(val value: String) : JobMatchAnalyzeAction
    data class SourceUrlChanged(val value: String) : JobMatchAnalyzeAction
    data class ResumeSelected(val id: Long) : JobMatchAnalyzeAction
    data object UseSample : JobMatchAnalyzeAction
    data object Analyze : JobMatchAnalyzeAction

    /** Leave the result to change the posting; the unsaved result is discarded. */
    data object BackToEditing : JobMatchAnalyzeAction
    data object Save : JobMatchAnalyzeAction
    data object DismissFailure : JobMatchAnalyzeAction
}

@HiltViewModel
class JobMatchAnalyzeViewModel @Inject constructor(
    observeResumes: ObserveResumesUseCase,
    private val analyzeJobMatch: AnalyzeJobMatchUseCase,
    private val saveJobMatch: SaveJobMatchUseCase,
    private val getSampleJobPosting: GetSampleJobPostingUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(JobMatchAnalyzeUiState())
    val uiState: StateFlow<JobMatchAnalyzeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            observeResumes().collect { resumes ->
                _uiState.update { state ->
                    // Keep the user's choice while it exists; otherwise default to the primary CV.
                    val selected = state.selectedResumeId?.takeIf { id -> resumes.any { it.id == id } }
                        ?: resumes.firstOrNull { it.isPrimary }?.id
                        ?: resumes.firstOrNull()?.id
                    state.copy(resumes = resumes, selectedResumeId = selected)
                }
            }
        }
    }

    fun onAction(action: JobMatchAnalyzeAction) {
        when (action) {
            is JobMatchAnalyzeAction.TitleChanged -> editForm(null) { it.copy(title = action.value) }
            is JobMatchAnalyzeAction.CompanyChanged -> editForm(null) { it.copy(company = action.value) }
            is JobMatchAnalyzeAction.LocationChanged -> editForm(null) { it.copy(location = action.value) }
            is JobMatchAnalyzeAction.DescriptionChanged -> editForm(JobPostingField.Description) { it.copy(description = action.value) }
            is JobMatchAnalyzeAction.SourceUrlChanged -> editForm(JobPostingField.SourceUrl) { it.copy(sourceUrl = action.value) }
            is JobMatchAnalyzeAction.ResumeSelected -> _uiState.update { it.copy(selectedResumeId = action.id) }
            JobMatchAnalyzeAction.UseSample -> _uiState.update {
                it.copy(form = JobPostingForm.from(getSampleJobPosting()), errors = emptyMap())
            }
            JobMatchAnalyzeAction.Analyze -> analyze()
            JobMatchAnalyzeAction.BackToEditing -> _uiState.update {
                if (it.stage is AnalyzeStage.Result && !it.stage.isSaving) it.copy(stage = AnalyzeStage.Editing) else it
            }
            JobMatchAnalyzeAction.Save -> save()
            JobMatchAnalyzeAction.DismissFailure -> _uiState.update { it.copy(failure = null) }
        }
    }

    private fun editForm(field: JobPostingField?, edit: (JobPostingForm) -> JobPostingForm) = _uiState.update {
        if (it.stage != AnalyzeStage.Editing) return@update it
        it.copy(form = edit(it.form), errors = if (field == null) it.errors else it.errors - field)
    }

    private fun analyze() {
        val state = _uiState.value
        val resumeId = state.selectedResumeId
        if (!state.canAnalyze || resumeId == null) return
        _uiState.update { it.copy(stage = AnalyzeStage.Analyzing, failure = null) }
        viewModelScope.launch {
            val outcome = catchingFailures { analyzeJobMatch(resumeId, state.form.toPosting()) }.getOrNull()
            _uiState.update {
                when (outcome) {
                    null -> it.copy(stage = AnalyzeStage.Editing, failure = AnalyzeFailure.Unexpected)
                    is JobMatchOutcome.Matched -> it.copy(stage = AnalyzeStage.Result(outcome.match), errors = emptyMap())
                    is JobMatchOutcome.Invalid -> it.copy(stage = AnalyzeStage.Editing, errors = outcome.errors)
                    JobMatchOutcome.ResumeNotFound -> it.copy(stage = AnalyzeStage.Editing, failure = AnalyzeFailure.ResumeMissing)
                    is JobMatchOutcome.Failed -> it.copy(stage = AnalyzeStage.Editing, failure = AnalyzeFailure.Ai(outcome.error))
                }
            }
        }
    }

    private fun save() {
        val result = _uiState.value.stage as? AnalyzeStage.Result ?: return
        if (result.isSaving) return
        _uiState.update { it.copy(stage = result.copy(isSaving = true)) }
        viewModelScope.launch {
            try {
                val id = saveJobMatch(result.match)
                _uiState.update { it.copy(savedMatchId = id) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(stage = result.copy(isSaving = false), failure = AnalyzeFailure.SaveFailed) }
            }
        }
    }
}
