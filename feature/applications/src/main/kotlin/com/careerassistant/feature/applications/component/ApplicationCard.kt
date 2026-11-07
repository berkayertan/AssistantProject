package com.careerassistant.feature.applications.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.Pill
import com.careerassistant.core.designsystem.component.initialsOf
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.designsystem.util.formatMediumDate
import com.careerassistant.core.domain.model.JobApplication
import com.careerassistant.core.ui.color
import com.careerassistant.core.ui.labelRes
import com.careerassistant.feature.applications.R
import com.careerassistant.feature.applications.list.ApplicationsTestTags
import com.careerassistant.feature.applications.list.InterviewTiming
import java.time.LocalDate

@Composable
internal fun ApplicationCard(
    application: JobApplication,
    today: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val details = application.details
    val statusColor = details.status.color
    CareerCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag(ApplicationsTestTags.card(application.id)),
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.Top) {
            CompanyMonogram(company = details.company, color = statusColor)
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(
                    text = details.position,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOf(details.company, details.location).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(Spacing.sm))
            Pill(text = stringResource(details.status.labelRes), color = statusColor)
        }
        val appliedDate = details.appliedDate
        val interviewDate = details.interviewDate
        if (appliedDate != null || interviewDate != null) {
            Spacer(Modifier.height(Spacing.md))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                if (appliedDate != null) {
                    DateLabel(
                        icon = CareerIcons.Calendar,
                        text = stringResource(R.string.feature_applications_applied_on, formatMediumDate(appliedDate)),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (interviewDate != null) {
                    val timing = InterviewTiming.of(interviewDate, today)
                    DateLabel(
                        icon = CareerIcons.Event,
                        text = interviewTimingText(timing),
                        color = if (timing is InterviewTiming.Past) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.tertiary
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun interviewTimingText(timing: InterviewTiming): String = when (timing) {
    InterviewTiming.Today -> stringResource(R.string.feature_applications_interview_today)
    InterviewTiming.Tomorrow -> stringResource(R.string.feature_applications_interview_tomorrow)
    is InterviewTiming.InDays ->
        pluralStringResource(R.plurals.feature_applications_interview_in_days, timing.days, timing.days)
    is InterviewTiming.Past ->
        stringResource(R.string.feature_applications_interviewed_on, formatMediumDate(timing.date))
}

@Composable
private fun DateLabel(icon: ImageVector, text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(Spacing.xs))
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

/** Company initials on a square tinted with the status color. */
@Composable
internal fun CompanyMonogram(company: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(color.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = initialsOf(company), style = MaterialTheme.typography.titleSmall, color = color)
    }
}
