package com.careerassistant.feature.dashboard

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.careerassistant.core.domain.model.CvCategoryScore
import com.careerassistant.core.domain.model.Dashboard
import java.time.LocalTime

sealed interface DashboardUiState {
    data object Loading : DashboardUiState

    @Immutable
    data class Success(
        val greeting: Greeting,
        val dashboard: Dashboard,
        /** Whole days since the last CV analysis, or null if the CV was never analysed. */
        val cvAnalyzedDaysAgo: Long?,
        /** The weakest CV category, highlighted as the next thing to improve. */
        val cvFocusArea: CvCategoryScore?,
    ) : DashboardUiState

    data object Error : DashboardUiState
}

sealed interface DashboardAction {
    data object Retry : DashboardAction
}

enum class Greeting(@param:StringRes val textRes: Int) {
    Morning(R.string.feature_dashboard_greeting_morning),
    Afternoon(R.string.feature_dashboard_greeting_afternoon),
    Evening(R.string.feature_dashboard_greeting_evening),
    ;

    companion object {
        fun at(time: LocalTime): Greeting = when (time.hour) {
            in 5..11 -> Morning
            in 12..17 -> Afternoon
            else -> Evening
        }
    }
}
