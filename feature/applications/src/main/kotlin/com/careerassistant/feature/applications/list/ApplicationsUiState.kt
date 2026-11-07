package com.careerassistant.feature.applications.list

import com.careerassistant.core.domain.model.ApplicationStats
import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.domain.model.JobApplication
import java.time.LocalDate

sealed interface ApplicationsUiState {
    data object Loading : ApplicationsUiState

    data class Success(
        val stats: ApplicationStats,
        val nextInterview: JobApplication?,
        /** Applications matching the current filter. */
        val applications: List<JobApplication>,
        /** False when nothing is tracked at all, as opposed to nothing matching the filter. */
        val hasAnyApplications: Boolean,
        val today: LocalDate,
    ) : ApplicationsUiState

    data object Error : ApplicationsUiState
}

sealed interface ApplicationsAction {
    data object Retry : ApplicationsAction
    data class QueryChanged(val query: String) : ApplicationsAction
    /** `null` shows every status. */
    data class StatusSelected(val status: ApplicationStatus?) : ApplicationsAction
    data object ClearFilters : ApplicationsAction
}
