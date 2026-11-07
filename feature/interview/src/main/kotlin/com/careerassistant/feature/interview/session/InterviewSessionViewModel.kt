package com.careerassistant.feature.interview.session

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerassistant.core.common.result.catchingFailures
import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.InterviewSession
import com.careerassistant.core.domain.usecase.AskNextQuestionUseCase
import com.careerassistant.core.domain.usecase.DeleteInterviewSessionUseCase
import com.careerassistant.core.domain.usecase.FinishInterviewUseCase
import com.careerassistant.core.domain.usecase.InterviewStartResult
import com.careerassistant.core.domain.usecase.InterviewStepResult
import com.careerassistant.core.domain.usecase.ObserveInterviewSessionUseCase
import com.careerassistant.core.domain.usecase.StartInterviewUseCase
import com.careerassistant.core.domain.usecase.SubmitInterviewAnswerUseCase
import com.careerassistant.feature.interview.navigation.ARG_SESSION_ID
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** What the screen is waiting for, if anything. */
enum class SessionBusy { Evaluating, Asking, Finishing, Starting }

sealed interface SessionError {
    /** The answer wasn't evaluated; it is still in the input to resend. */
    data class Evaluation(val error: AiError) : SessionError

    /** The next question couldn't be generated; retry asks again. */
    data class NextQuestion(val error: AiError) : SessionError
    data class Start(val error: AiError) : SessionError
    data object AnswerTooLong : SessionError

    /** Something other than the AI failed, e.g. storage. */
    data object Unexpected : SessionError
}

sealed interface InterviewSessionUiState {
    data object Loading : InterviewSessionUiState
    data object NotFound : InterviewSessionUiState

    data class Active(
        val session: InterviewSession,
        val draft: String,
        val busy: SessionBusy?,
        val error: SessionError?,
    ) : InterviewSessionUiState {
        val canAnswer: Boolean get() = busy == null && session.pendingQuestion != null
    }
}

sealed interface InterviewSessionAction {
    data class DraftChanged(val text: String) : InterviewSessionAction
    data object Send : InterviewSessionAction
    data object RetryNextQuestion : InterviewSessionAction
    data object Finish : InterviewSessionAction
    data object PracticeAgain : InterviewSessionAction
    data object Delete : InterviewSessionAction
    data object DismissError : InterviewSessionAction
}

@HiltViewModel
class InterviewSessionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeSession: ObserveInterviewSessionUseCase,
    private val submitAnswer: SubmitInterviewAnswerUseCase,
    private val askNextQuestion: AskNextQuestionUseCase,
    private val finishInterview: FinishInterviewUseCase,
    private val startInterview: StartInterviewUseCase,
    private val deleteSession: DeleteInterviewSessionUseCase,
) : ViewModel() {

    private val sessionId: Long = checkNotNull(savedStateHandle.get<Long>(ARG_SESSION_ID))

    private data class Local(val draft: String = "", val busy: SessionBusy? = null, val error: SessionError? = null)

    private val local = MutableStateFlow(Local())

    /** Set to leave the screen: a new session id, or [CLOSE] after deleting. */
    private val _navigation = MutableStateFlow<Long?>(null)
    val navigation: StateFlow<Long?> = _navigation

    val uiState: StateFlow<InterviewSessionUiState> = combine(observeSession(sessionId), local) { session, state ->
        if (session == null) {
            InterviewSessionUiState.NotFound
        } else {
            InterviewSessionUiState.Active(session, state.draft, state.busy, state.error)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), InterviewSessionUiState.Loading)

    fun onAction(action: InterviewSessionAction) {
        when (action) {
            is InterviewSessionAction.DraftChanged -> local.update { it.copy(draft = action.text) }
            InterviewSessionAction.Send -> send()
            InterviewSessionAction.RetryNextQuestion -> run(SessionBusy.Asking) { handle(askNextQuestion(sessionId)) }
            InterviewSessionAction.Finish -> run(SessionBusy.Finishing) { finishInterview(sessionId) }
            InterviewSessionAction.PracticeAgain -> practiceAgain()
            InterviewSessionAction.Delete -> viewModelScope.launch {
                catchingFailures { deleteSession(sessionId) }
                    .onSuccess { _navigation.value = CLOSE }
                    .onFailure { local.update { it.copy(error = SessionError.Unexpected) } }
            }
            InterviewSessionAction.DismissError -> local.update { it.copy(error = null) }
        }
    }

    private fun send() {
        val answer = local.value.draft
        if (answer.isBlank()) return
        run(SessionBusy.Evaluating) {
            when (val result = submitAnswer(sessionId, answer)) {
                is InterviewStepResult.EvaluationFailed -> local.update { it.copy(error = SessionError.Evaluation(result.error)) }
                InterviewStepResult.TooLong -> local.update { it.copy(error = SessionError.AnswerTooLong) }
                InterviewStepResult.EmptyAnswer, InterviewStepResult.NotWaitingForAnswer -> Unit
                else -> {
                    local.update { it.copy(draft = "") }
                    handle(result)
                }
            }
        }
    }

    private fun handle(result: InterviewStepResult) {
        if (result is InterviewStepResult.NextQuestionFailed) {
            local.update { it.copy(error = SessionError.NextQuestion(result.error)) }
        }
    }

    private fun practiceAgain() {
        val session = (uiState.value as? InterviewSessionUiState.Active)?.session ?: return
        run(SessionBusy.Starting) {
            when (val result = startInterview(session.type, session.difficulty, session.jobDescriptionId)) {
                is InterviewStartResult.Started -> _navigation.value = result.sessionId
                is InterviewStartResult.Failed -> local.update { it.copy(error = SessionError.Start(result.error)) }
            }
        }
    }

    private fun run(busy: SessionBusy, block: suspend () -> Unit) {
        if (local.value.busy != null) return
        local.update { it.copy(busy = busy, error = null) }
        viewModelScope.launch {
            catchingFailures { block() }.onFailure { local.update { it.copy(error = SessionError.Unexpected) } }
            local.update { it.copy(busy = null) }
        }
    }

    companion object {
        const val CLOSE = -1L
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
