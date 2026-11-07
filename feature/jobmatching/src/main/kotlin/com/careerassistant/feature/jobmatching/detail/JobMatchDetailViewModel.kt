package com.careerassistant.feature.jobmatching.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerassistant.core.common.result.catchingFailures
import com.careerassistant.core.domain.model.JobApplication
import com.careerassistant.core.domain.model.JobMatch
import com.careerassistant.core.domain.usecase.ObserveApplicationForJobUseCase
import com.careerassistant.core.domain.usecase.DeleteJobMatchUseCase
import com.careerassistant.core.domain.usecase.ObserveJobMatchUseCase
import com.careerassistant.core.domain.usecase.ObserveResumesUseCase
import com.careerassistant.feature.jobmatching.navigation.ARG_MATCH_ID
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface JobMatchDetailUiState {
    data object Loading : JobMatchDetailUiState
    data object NotFound : JobMatchDetailUiState

    data class Success(
        val match: JobMatch,
        /** Title of the CV the job was compared with; null if that CV was deleted. */
        val resumeTitle: String?,
        /** The application tracked for this job, if the user created one. */
        val application: JobApplication? = null,
    ) : JobMatchDetailUiState
}

@HiltViewModel
class JobMatchDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeJobMatch: ObserveJobMatchUseCase,
    observeResumes: ObserveResumesUseCase,
    observeApplicationForJob: ObserveApplicationForJobUseCase,
    private val deleteJobMatch: DeleteJobMatchUseCase,
) : ViewModel() {

    private val matchId: Long = checkNotNull(savedStateHandle.get<Long>(ARG_MATCH_ID))

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<JobMatchDetailUiState> = combine(observeJobMatch(matchId), observeResumes()) { match, resumes ->
        if (match == null) {
            JobMatchDetailUiState.NotFound
        } else {
            JobMatchDetailUiState.Success(match, resumes.firstOrNull { it.id == match.resumeId }?.title)
        }
    }.flatMapLatest { state ->
        if (state is JobMatchDetailUiState.Success) {
            observeApplicationForJob(state.match.jobDescriptionId).map { state.copy(application = it) }
        } else {
            flowOf(state)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), JobMatchDetailUiState.Loading)

    private val _isDeleted = MutableStateFlow(false)

    /** True once the match is deleted, so the screen can close. */
    val isDeleted: StateFlow<Boolean> = _isDeleted.asStateFlow()

    private val _deleteFailed = MutableStateFlow(false)

    /** True when the last delete failed, so the screen can say so and stay. */
    val deleteFailed: StateFlow<Boolean> = _deleteFailed.asStateFlow()

    fun onDelete() {
        viewModelScope.launch {
            catchingFailures { deleteJobMatch(matchId) }
                .onSuccess { _isDeleted.value = true }
                .onFailure { _deleteFailed.value = true }
        }
    }

    fun onDeleteFailureShown() {
        _deleteFailed.value = false
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
