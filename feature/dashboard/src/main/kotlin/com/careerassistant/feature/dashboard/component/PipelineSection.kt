package com.careerassistant.feature.dashboard.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.ChartSegment
import com.careerassistant.core.designsystem.component.SectionHeader
import com.careerassistant.core.designsystem.component.SegmentedBarChart
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.domain.model.ApplicationStats
import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.ui.color
import com.careerassistant.core.ui.labelRes
import com.careerassistant.feature.dashboard.R

@Composable
internal fun PipelineSection(
    stats: ApplicationStats,
    onOpenApplications: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SectionHeader(
            title = stringResource(R.string.feature_dashboard_pipeline_title),
            actionLabel = stringResource(R.string.feature_dashboard_see_all),
            onActionClick = onOpenApplications,
        )
        Spacer(Modifier.height(Spacing.sm))
        CareerCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenApplications) {
            if (stats.total == 0) {
                Text(
                    text = stringResource(R.string.feature_dashboard_pipeline_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val segments = ApplicationStatus.entries.map { status ->
                    ChartSegment(
                        label = stringResource(status.labelRes),
                        value = stats.countOf(status),
                        color = status.color,
                    )
                }
                SegmentedBarChart(
                    segments = segments,
                    contentDescription = stringResource(
                        R.string.feature_dashboard_pipeline_description,
                        segments.joinToString { "${it.label} ${it.value}" },
                    ),
                )
            }
        }
    }
}
