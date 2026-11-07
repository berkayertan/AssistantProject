package com.careerassistant.feature.dashboard.component

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.IconBadge
import com.careerassistant.core.designsystem.component.SectionHeader
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.CareerTheme
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.feature.dashboard.DashboardNavigationActions
import com.careerassistant.feature.dashboard.R

private enum class QuickAction(
    @param:StringRes val titleRes: Int,
    @param:StringRes val subtitleRes: Int,
    val icon: ImageVector,
) {
    AnalyzeCv(R.string.feature_dashboard_action_analyze_cv, R.string.feature_dashboard_action_analyze_cv_subtitle, CareerIcons.AnalyzeCv),
    MatchJob(R.string.feature_dashboard_action_match_job, R.string.feature_dashboard_action_match_job_subtitle, CareerIcons.MatchJob),
    PracticeInterview(R.string.feature_dashboard_action_interview, R.string.feature_dashboard_action_interview_subtitle, CareerIcons.Interview),
    CoverLetter(R.string.feature_dashboard_action_cover_letter, R.string.feature_dashboard_action_cover_letter_subtitle, CareerIcons.CoverLetter),
}

@Composable
internal fun QuickActionsSection(
    actions: DashboardNavigationActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SectionHeader(title = stringResource(R.string.feature_dashboard_quick_actions))
        Spacer(Modifier.height(Spacing.md))
        QuickAction.entries.chunked(2).forEachIndexed { index, rowActions ->
            if (index > 0) Spacer(Modifier.height(Spacing.md))
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                rowActions.forEach { action ->
                    QuickActionCard(
                        action = action,
                        tint = action.tint(),
                        onClick = actions.handlerFor(action),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    action: QuickAction,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CareerCard(modifier = modifier, onClick = onClick) {
        IconBadge(icon = action.icon, tint = tint)
        Spacer(Modifier.height(Spacing.md))
        Text(
            text = stringResource(action.titleRes),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            text = stringResource(action.subtitleRes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun QuickAction.tint(): Color = when (this) {
    QuickAction.AnalyzeCv -> MaterialTheme.colorScheme.primary
    QuickAction.MatchJob -> MaterialTheme.colorScheme.secondary
    QuickAction.PracticeInterview -> MaterialTheme.colorScheme.tertiary
    QuickAction.CoverLetter -> CareerTheme.extendedColors.info
}

private fun DashboardNavigationActions.handlerFor(action: QuickAction): () -> Unit = when (action) {
    QuickAction.AnalyzeCv -> onAnalyzeCv
    QuickAction.MatchJob -> onMatchJob
    QuickAction.PracticeInterview -> onPracticeInterview
    QuickAction.CoverLetter -> onGenerateCoverLetter
}
