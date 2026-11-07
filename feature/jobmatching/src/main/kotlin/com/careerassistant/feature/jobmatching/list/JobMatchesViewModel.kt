package com.careerassistant.feature.jobmatching.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerassistant.core.domain.model.JobMatch
import com.careerassistant.core.domain.usecase.ObserveJobMatchesUseCase
import com.careerassistant.core.domain.usecase.ObserveResumesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface JobMatchesUiState {
    data object Loading : JobMatchesUiState

    data class Success(
        /** Saved matches, most recent first. */
        val matches: List<JobMatch>,
        /** Matching needs a CV; without one the screen points to the CV tab. */
        val hasResume: Boolean,
    ) : JobMatchesUiState
}

@HiltViewModel
class JobMatchesViewModel @Inject constructor(
    observeJobMatches: ObserveJobMatchesUseCase,
    observeResumes: ObserveResumesUseCase,
) : ViewModel() {

    val uiState: StateFlow<JobMatchesUiState> = combine(observeJobMatches(), observeResumes()) { matches, resumes ->
        JobMatchesUiState.Success(matches = matches, hasResume = resumes.isNotEmpty())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), JobMatchesUiState.Loading)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
