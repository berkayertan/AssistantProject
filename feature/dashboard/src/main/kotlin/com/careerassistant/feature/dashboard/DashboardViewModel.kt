package com.careerassistant.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerassistant.core.common.result.DataResult
import com.careerassistant.core.common.result.asResult
import com.careerassistant.core.domain.model.Dashboard
import com.careerassistant.core.domain.usecase.ObserveDashboardUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.Clock
import java.time.Duration
import java.time.LocalTime
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val observeDashboard: ObserveDashboardUseCase,
    private val clock: Clock,
) : ViewModel() {

    /** Incremented on retry so the upstream flow is re-collected from scratch. */
    private val loadRequests = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<DashboardUiState> = loadRequests
        .flatMapLatest { observeDashboard().asResult() }
        .map { result ->
            when (result) {
                DataResult.Loading -> DashboardUiState.Loading
                is DataResult.Success -> result.data.toUiState()
                is DataResult.Error -> DashboardUiState.Error
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = DashboardUiState.Loading,
        )

    fun onAction(action: DashboardAction) {
        when (action) {
            DashboardAction.Retry -> loadRequests.update { it + 1 }
        }
    }

    private fun Dashboard.toUiState() = DashboardUiState.Success(
        greeting = Greeting.at(LocalTime.now(clock)),
        dashboard = this,
        cvAnalyzedDaysAgo = cvScore?.let { Duration.between(it.analyzedAt, clock.instant()).toDays().coerceAtLeast(0) },
        cvFocusArea = cvScore?.categories?.minByOrNull { it.score },
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
