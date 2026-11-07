package com.careerassistant.feature.interview.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerassistant.core.common.result.catchingFailures
import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.InterviewDifficulty
import com.careerassistant.core.domain.model.InterviewProgress
import com.careerassistant.core.domain.model.InterviewSessionSummary
import com.careerassistant.core.domain.model.InterviewType
import com.careerassistant.core.domain.model.JobMatch
import com.careerassistant.core.domain.usecase.InterviewTrack
import com.careerassistant.core.domain.usecase.ObserveJobMatchUseCase
import com.careerassistant.feature.interview.navigation.ARG_MATCH_ID
import com.careerassistant.feature.interview.navigation.NO_MATCH
import com.careerassistant.core.domain.usecase.InterviewStartResult
import com.careerassistant.core.domain.usecase.ObserveInterviewProgressUseCase
import com.careerassistant.core.domain.usecase.ObserveInterviewSessionsUseCase
import com.careerassistant.core.domain.usecase.StartInterviewUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InterviewHomeUiState(
    /** The saved job match the interview will be tailored to, if any. */
    val job: JobMatch? = null,
    val type: InterviewType = InterviewType.AndroidDeveloper,
    val difficulty: InterviewDifficulty = InterviewDifficulty.MidLevel,
    /** Null while loading. */
    val sessions: List<InterviewSessionSummary>? = null,
    val progress: InterviewProgress = InterviewProgress.None,
    val isStarting: Boolean = false,
    val startError: AiError? = null,
    /** Starting failed for a reason other than the AI, e.g. storage. */
    val startFailedUnexpectedly: Boolean = false,
    /** Set once a session has started, to open it. */
    val startedSessionId: Long? = null,
)

sealed interface InterviewHomeAction {
    data class SelectType(val type: InterviewType) : InterviewHomeAction
    data class SelectDifficulty(val difficulty: InterviewDifficulty) : InterviewHomeAction
    data object Start : InterviewHomeAction
    data object DismissError : InterviewHomeAction
    data object SessionOpened : InterviewHomeAction

    /** Practise generally instead of for the selected job. */
    data object ClearJob : InterviewHomeAction
}

@HiltViewModel
class InterviewHomeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeJobMatch: ObserveJobMatchUseCase,
    observeSessions: ObserveInterviewSessionsUseCase,
    observeProgress: ObserveInterviewProgressUseCase,
    private val startInterview: StartInterviewUseCase,
) : ViewModel() {

    private val local = MutableStateFlow(InterviewHomeUiState())

    val uiState: StateFlow<InterviewHomeUiState> = combine(local, observeSessions(), observeProgress()) { state, sessions, progress ->
        state.copy(sessions = sessions, progress = progress)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), InterviewHomeUiState())

    init {
        val matchId = savedStateHandle.get<Long>(ARG_MATCH_ID)?.takeIf { it != NO_MATCH }
        if (matchId != null) {
            viewModelScope.launch {
                val match = catchingFailures { observeJobMatch(matchId).first() }.getOrNull() ?: return@launch
                // Start from the track and level the job suggests; the user can still change them.
                local.update {
                    it.copy(
                        job = match,
                        type = InterviewTrack.forJobTitle(match.posting.title),
                        difficulty = InterviewTrack.levelForJobTitle(match.posting.title),
                    )
                }
            }
        }
    }

    fun onAction(action: InterviewHomeAction) {
        when (action) {
            is InterviewHomeAction.SelectType -> local.update { it.copy(type = action.type) }
            is InterviewHomeAction.SelectDifficulty -> local.update { it.copy(difficulty = action.difficulty) }
            InterviewHomeAction.Start -> start()
            InterviewHomeAction.DismissError -> local.update { it.copy(startError = null, startFailedUnexpectedly = false) }
            InterviewHomeAction.SessionOpened -> local.update { it.copy(startedSessionId = null) }
            InterviewHomeAction.ClearJob -> local.update { it.copy(job = null) }
        }
    }

    private fun start() {
        val state = local.value
        if (state.isStarting) return
        local.update { it.copy(isStarting = true, startError = null) }
        viewModelScope.launch {
            val result = catchingFailures {
                startInterview(state.type, state.difficulty, state.job?.jobDescriptionId)
            }.getOrNull()
            local.update {
                when (result) {
                    is InterviewStartResult.Started -> it.copy(isStarting = false, startedSessionId = result.sessionId)
                    is InterviewStartResult.Failed -> it.copy(isStarting = false, startError = result.error)
                    null -> it.copy(isStarting = false, startFailedUnexpectedly = true)
                }
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
