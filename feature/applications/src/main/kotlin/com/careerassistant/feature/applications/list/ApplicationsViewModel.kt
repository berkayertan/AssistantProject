package com.careerassistant.feature.applications.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerassistant.core.common.result.DataResult
import com.careerassistant.core.common.result.asResult
import com.careerassistant.core.domain.model.ApplicationFilter
import com.careerassistant.core.domain.usecase.ObserveApplicationTrackerUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class ApplicationsViewModel @Inject constructor(
    observeTracker: ObserveApplicationTrackerUseCase,
    private val clock: Clock,
) : ViewModel() {

    private val _filter = MutableStateFlow(ApplicationFilter())

    /**
     * Exposed separately from [uiState] so the search field reads its text
     * synchronously; routing keystrokes through the database flow could drop input.
     */
    val filter: StateFlow<ApplicationFilter> = _filter.asStateFlow()

    private val loadRequests = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ApplicationsUiState> = loadRequests
        .flatMapLatest { observeTracker(_filter).asResult() }
        .map { result ->
            when (result) {
                DataResult.Loading -> ApplicationsUiState.Loading
                is DataResult.Error -> ApplicationsUiState.Error
                is DataResult.Success -> with(result.data) {
                    ApplicationsUiState.Success(
                        stats = stats,
                        nextInterview = nextInterview,
                        applications = filtered,
                        hasAnyApplications = hasAnyApplications,
                        today = LocalDate.now(clock),
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = ApplicationsUiState.Loading,
        )

    fun onAction(action: ApplicationsAction) {
        when (action) {
            ApplicationsAction.Retry -> loadRequests.update { it + 1 }
            is ApplicationsAction.QueryChanged -> _filter.update { it.copy(query = action.query) }
            is ApplicationsAction.StatusSelected -> _filter.update { it.copy(status = action.status) }
            ApplicationsAction.ClearFilters -> _filter.value = ApplicationFilter()
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
