package com.careerassistant.feature.dashboard.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.IconBadge
import com.careerassistant.core.designsystem.component.ProgressTrack
import com.careerassistant.core.designsystem.component.SecondaryButton
import com.careerassistant.core.designsystem.component.TrendLineChart
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.domain.model.InterviewProgress
import com.careerassistant.feature.dashboard.R
import kotlin.math.roundToInt

@Composable
internal fun InterviewProgressCard(
    progress: InterviewProgress,
    onPracticeInterview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.tertiary
    CareerCard(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = CareerIcons.Interview, tint = accent)
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.feature_dashboard_interview_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = pluralStringResource(
                        R.plurals.feature_dashboard_interview_weekly_goal,
                        progress.weeklyGoal,
                        progress.sessionsThisWeek,
                        progress.weeklyGoal,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.feature_dashboard_percent, (progress.weeklyGoalProgress * 100).roundToInt()),
                style = MaterialTheme.typography.titleMedium,
                color = accent,
            )
        }
        Spacer(Modifier.height(Spacing.md))
        ProgressTrack(fraction = progress.weeklyGoalProgress, color = accent)

        val average = progress.averageScore
        if (progress.recentScores.size >= 2 && average != null) {
            Spacer(Modifier.height(Spacing.xl))
            Text(
                text = stringResource(R.string.feature_dashboard_interview_recent_scores),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.sm))
            TrendLineChart(
                values = progress.recentScores,
                contentDescription = stringResource(
                    R.string.feature_dashboard_interview_trend_description,
                    progress.recentScores.joinToString(),
                ),
            )
            Spacer(Modifier.height(Spacing.sm))
            Text(
                text = pluralStringResource(
                    R.plurals.feature_dashboard_interview_summary,
                    progress.completedSessions,
                    progress.completedSessions,
                    average,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Spacer(Modifier.height(Spacing.md))
            Text(
                text = stringResource(R.string.feature_dashboard_interview_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(Spacing.lg))
        SecondaryButton(
            text = stringResource(R.string.feature_dashboard_interview_cta),
            onClick = onPracticeInterview,
            leadingIcon = CareerIcons.Interview,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
