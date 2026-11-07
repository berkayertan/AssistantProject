package com.careerassistant.feature.cv.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerassistant.core.common.result.DataResult
import com.careerassistant.core.common.result.asResult
import com.careerassistant.core.domain.model.ResumeOverview
import com.careerassistant.core.domain.usecase.CvImportResult
import com.careerassistant.core.domain.usecase.ImportCvUseCase
import com.careerassistant.core.domain.usecase.ImportSampleCvUseCase
import com.careerassistant.core.domain.usecase.ObserveResumesUseCase
import com.careerassistant.feature.cv.importing.ImportFailure
import com.careerassistant.feature.cv.importing.toFailure
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface CvListUiState {
    data object Loading : CvListUiState
    data class Success(val resumes: List<ResumeOverview>) : CvListUiState
    data object Error : CvListUiState
}

/** Progress and outcome of an import started from this screen. */
data class ImportState(
    val isImporting: Boolean = false,
    val failure: ImportFailure? = null,
    /** Set once a CV was imported; the screen opens it and reports [CvListAction.ResumeOpened]. */
    val importedResumeId: Long? = null,
    /** The imported CV was read from a scan with OCR, so its text deserves a second look. */
    val importedWithOcr: Boolean = false,
)

sealed interface CvListAction {
    data object Retry : CvListAction
    data class ImportPdf(val uri: String) : CvListAction
    data object ImportSample : CvListAction
    data object DismissFailure : CvListAction
    data object ResumeOpened : CvListAction
}

@HiltViewModel
class CvListViewModel @Inject constructor(
    observeResumes: ObserveResumesUseCase,
    private val importCv: ImportCvUseCase,
    private val importSampleCv: ImportSampleCvUseCase,
) : ViewModel() {

    private val loadRequests = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<CvListUiState> = loadRequests
        .flatMapLatest { observeResumes().asResult() }
        .map { result ->
            when (result) {
                DataResult.Loading -> CvListUiState.Loading
                is DataResult.Success -> CvListUiState.Success(result.data)
                is DataResult.Error -> CvListUiState.Error
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CvListUiState.Loading)

    private val _importState = MutableStateFlow(ImportState())
    val importState: StateFlow<ImportState> = _importState.asStateFlow()

    fun onAction(action: CvListAction) {
        when (action) {
            CvListAction.Retry -> loadRequests.update { it + 1 }
            is CvListAction.ImportPdf -> runImport { importCv.fromPdf(action.uri) }
            CvListAction.ImportSample -> runImport { importSampleCv() }
            CvListAction.DismissFailure -> _importState.update { it.copy(failure = null) }
            CvListAction.ResumeOpened -> _importState.update { it.copy(importedResumeId = null) }
        }
    }

    private fun runImport(block: suspend () -> CvImportResult) {
        if (_importState.value.isImporting) return
        _importState.value = ImportState(isImporting = true)
        viewModelScope.launch {
            val result = try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                CvImportResult.Unreadable
            }
            _importState.value = ImportState(
                failure = result.toFailure(),
                importedResumeId = (result as? CvImportResult.Imported)?.resumeId,
                importedWithOcr = (result as? CvImportResult.Imported)?.usedOcr == true,
            )
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
