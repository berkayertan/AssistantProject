package com.careerassistant.feature.dashboard.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.careerassistant.core.designsystem.component.StatTile
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.domain.model.ApplicationStats
import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.domain.model.InterviewProgress
import com.careerassistant.feature.dashboard.R

@Composable
internal fun StatsRow(
    applicationStats: ApplicationStats,
    interviewProgress: InterviewProgress,
    onOpenApplications: () -> Unit,
    onPracticeInterview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tileModifier = Modifier.fillMaxHeight()
    Row(
        modifier = modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        StatTile(
            icon = CareerIcons.Applications,
            value = applicationStats.total.toString(),
            label = stringResource(R.string.feature_dashboard_stat_applications),
            supportingText = stringResource(R.string.feature_dashboard_stat_added_this_week, applicationStats.addedThisWeek),
            tint = MaterialTheme.colorScheme.primary,
            onClick = onOpenApplications,
            modifier = tileModifier.weight(1f),
        )
        val offers = applicationStats.countOf(ApplicationStatus.Offer)
        StatTile(
            icon = CareerIcons.TrendingUp,
            value = applicationStats.inProgress.toString(),
            label = stringResource(R.string.feature_dashboard_stat_in_progress),
            supportingText = pluralStringResource(R.plurals.feature_dashboard_stat_offers, offers, offers),
            tint = MaterialTheme.colorScheme.secondary,
            onClick = onOpenApplications,
            modifier = tileModifier.weight(1f),
        )
        val sessions = interviewProgress.completedSessions
        StatTile(
            icon = CareerIcons.Interview,
            value = interviewProgress.averageScore?.toString()
                ?: stringResource(R.string.feature_dashboard_stat_no_value),
            label = stringResource(R.string.feature_dashboard_stat_avg_interview),
            supportingText = pluralStringResource(R.plurals.feature_dashboard_stat_sessions, sessions, sessions),
            tint = MaterialTheme.colorScheme.tertiary,
            onClick = onPracticeInterview,
            modifier = tileModifier.weight(1f),
        )
    }
}
