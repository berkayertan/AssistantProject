package com.careerassistant.feature.applications.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.ChartSegment
import com.careerassistant.core.designsystem.component.Pill
import com.careerassistant.core.designsystem.component.SegmentedBarChart
import com.careerassistant.core.designsystem.theme.CareerTheme
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.domain.model.ApplicationStats
import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.ui.color
import com.careerassistant.core.ui.labelRes
import com.careerassistant.feature.applications.R

/** Headline numbers for the whole pipeline plus its status distribution. */
@Composable
internal fun TrackerSummaryCard(stats: ApplicationStats, modifier: Modifier = Modifier) {
    CareerCard(modifier = modifier.fillMaxWidth()) {
        Row {
            Text(
                text = stringResource(R.string.feature_applications_pipeline_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            if (stats.addedThisWeek > 0) {
                Pill(
                    text = pluralStringResource(
                        R.plurals.feature_applications_added_this_week,
                        stats.addedThisWeek,
                        stats.addedThisWeek,
                    ),
                    color = CareerTheme.extendedColors.success,
                )
            }
        }
        Spacer(Modifier.height(Spacing.lg))
        Row {
            Metric(stats.total, stringResource(R.string.feature_applications_metric_total), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
            Metric(stats.inProgress, stringResource(R.string.feature_applications_metric_in_progress), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            Metric(
                stats.countOf(ApplicationStatus.Interview),
                stringResource(R.string.feature_applications_metric_interviews),
                CareerTheme.extendedColors.warning,
                Modifier.weight(1f),
            )
            Metric(
                stats.countOf(ApplicationStatus.Offer),
                stringResource(R.string.feature_applications_metric_offers),
                CareerTheme.extendedColors.success,
                Modifier.weight(1f),
            )
        }
        if (stats.total > 0) {
            Spacer(Modifier.height(Spacing.lg))
            val segments = ApplicationStatus.entries.map { status ->
                ChartSegment(label = stringResource(status.labelRes), value = stats.countOf(status), color = status.color)
            }
            SegmentedBarChart(
                segments = segments,
                contentDescription = segments.joinToString { "${it.label} ${it.value}" },
                showLegend = false,
                barHeight = Spacing.sm,
            )
        }
    }
}

@Composable
private fun Metric(value: Int, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier.semantics(mergeDescendants = true) {}) {
        Text(text = value.toString(), style = MaterialTheme.typography.headlineSmall, color = color)
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
