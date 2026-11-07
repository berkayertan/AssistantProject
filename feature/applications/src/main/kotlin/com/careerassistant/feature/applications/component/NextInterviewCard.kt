package com.careerassistant.feature.applications.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.IconBadge
import com.careerassistant.core.designsystem.component.Pill
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.designsystem.util.formatMediumDate
import com.careerassistant.core.domain.model.JobApplication
import com.careerassistant.feature.applications.R
import com.careerassistant.feature.applications.list.InterviewTiming
import java.time.LocalDate

@Composable
internal fun NextInterviewCard(
    application: JobApplication,
    today: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val date = application.details.interviewDate ?: return
    CareerCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = CareerIcons.Event, tint = MaterialTheme.colorScheme.tertiary)
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.feature_applications_next_interview),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.tertiary,
                )
                Text(
                    text = "${application.details.company} — ${application.details.position}",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(Spacing.sm))
            Pill(text = shortTimingText(InterviewTiming.of(date, today)), color = MaterialTheme.colorScheme.tertiary)
            Icon(
                imageVector = CareerIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** "Today", "Tomorrow", "In 3 days". */
@Composable
private fun shortTimingText(timing: InterviewTiming): String = when (timing) {
    InterviewTiming.Today -> stringResource(R.string.feature_applications_timing_today)
    InterviewTiming.Tomorrow -> stringResource(R.string.feature_applications_timing_tomorrow)
    is InterviewTiming.InDays ->
        pluralStringResource(R.plurals.feature_applications_timing_in_days, timing.days, timing.days)
    is InterviewTiming.Past -> formatMediumDate(timing.date)
}
