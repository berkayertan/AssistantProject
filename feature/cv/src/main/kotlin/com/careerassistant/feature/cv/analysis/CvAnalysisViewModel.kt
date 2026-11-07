package com.careerassistant.feature.cv.analysis

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.CvAnalysis
import com.careerassistant.core.domain.usecase.AnalyzeCvUseCase
import com.careerassistant.core.domain.usecase.ObserveCvAnalysisUseCase
import com.careerassistant.core.domain.usecase.ObserveResumeUseCase
import com.careerassistant.feature.cv.navigation.ARG_RESUME_ID
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface CvAnalysisUiState {
    data object Loading : CvAnalysisUiState
    data object NotFound : CvAnalysisUiState

    /** The first check for this CV is running. */
    data object Analyzing : CvAnalysisUiState

    data class Ready(
        val analysis: CvAnalysis,
        /** A newer check is running; the previous result stays visible meanwhile. */
        val isRerunning: Boolean,
        val rerunFailed: Boolean,
        /** Set when the latest run couldn't reach the AI and fell back to the on-device check. */
        val aiError: AiError? = null,
    ) : CvAnalysisUiState

    data object Failed : CvAnalysisUiState
}

sealed interface CvAnalysisAction {
    data object Rerun : CvAnalysisAction
}

@HiltViewModel
class CvAnalysisViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeResume: ObserveResumeUseCase,
    private val observeAnalysis: ObserveCvAnalysisUseCase,
    private val analyzeCv: AnalyzeCvUseCase,
) : ViewModel() {

    val resumeId: Long = checkNotNull(savedStateHandle.get<Long>(ARG_RESUME_ID))

    private val running = MutableStateFlow(false)
    private val failed = MutableStateFlow(false)
    private val aiError = MutableStateFlow<AiError?>(null)

    val uiState: StateFlow<CvAnalysisUiState> = combine(
        observeResume(resumeId),
        observeAnalysis(resumeId),
        running,
        failed,
        aiError,
    ) { resume, analysis, isRunning, hasFailed, lastAiError ->
        when {
            resume == null -> CvAnalysisUiState.NotFound
            analysis != null -> CvAnalysisUiState.Ready(
                analysis = analysis,
                isRerunning = isRunning,
                rerunFailed = hasFailed,
                // Only relevant while the fallback result is the one on screen.
                aiError = lastAiError?.takeIf { !analysis.source.isAi },
            )
            hasFailed -> CvAnalysisUiState.Failed
            // No result yet: the first check is running or about to start.
            else -> CvAnalysisUiState.Analyzing
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CvAnalysisUiState.Loading)

    init {
        // Opening the screen for a CV that was never checked runs the check right away.
        viewModelScope.launch {
            if (observeAnalysis(resumeId).first() == null) run()
        }
    }

    fun onAction(action: CvAnalysisAction) {
        when (action) {
            CvAnalysisAction.Rerun -> viewModelScope.launch { run() }
        }
    }

    private suspend fun run() {
        if (running.value) return
        running.value = true
        failed.value = false
        try {
            aiError.value = analyzeCv(resumeId)?.aiError
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed.value = true
        } finally {
            running.value = false
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
