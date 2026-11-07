package com.careerassistant.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.IconBadge
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.designsystem.util.formatMonthYear
import com.careerassistant.core.domain.model.Education
import com.careerassistant.core.domain.model.Skill
import com.careerassistant.core.domain.model.WorkExperience
import java.time.LocalDate

@Composable
fun ExperienceCard(experience: WorkExperience, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    TimelineCard(
        icon = CareerIcons.Jobs,
        title = experience.title,
        subtitle = listOf(experience.company, experience.location).filter { it.isNotBlank() }.joinToString(" · "),
        period = periodText(experience.startDate, experience.endDate, experience.isCurrent),
        description = experience.description,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
fun EducationCard(education: Education, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    TimelineCard(
        icon = CareerIcons.Education,
        title = education.institution,
        subtitle = listOf(education.degree, education.fieldOfStudy).filter { it.isNotBlank() }.joinToString(", "),
        period = periodText(education.startDate, education.endDate, isCurrent = false),
        description = education.description,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
private fun TimelineCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    period: String?,
    description: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    CareerCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.Top) {
            IconBadge(icon = icon, tint = MaterialTheme.colorScheme.secondary, size = 40.dp, iconSize = 20.dp)
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                if (subtitle.isNotBlank()) {
                    Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (period != null) {
                    Text(text = period, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (description.isNotBlank()) {
                    Spacer(Modifier.height(Spacing.sm))
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** "Mar 2022 – Present", "Jun 2019 – Feb 2022"; null when no dates are known. */
@Composable
fun periodText(start: LocalDate?, end: LocalDate?, isCurrent: Boolean): String? {
    // CV parsing stores a bare year ("2014 - 2018") as 1 January. Showing "Jan 2014" would
    // invent a month, so when every known date is 1 January only the years are shown.
    val yearsOnly = listOfNotNull(start, end).let { dates -> dates.isNotEmpty() && dates.all { it.dayOfYear == 1 } }
    val format = { date: LocalDate -> if (yearsOnly) date.year.toString() else formatMonthYear(date) }
    val endText = when {
        isCurrent -> stringResource(R.string.core_ui_present)
        end != null -> format(end)
        else -> null
    }
    val startText = start?.let(format)
    return when {
        startText != null && endText != null -> "$startText – $endText"
        startText != null -> startText
        else -> endText
    }
}

/** Chips with a remove icon, e.g. skills or preferred positions. Tapping a chip removes it. */
@Composable
fun RemovableChips(
    items: List<Pair<String, String>>,
    onRemove: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        // Chips already reserve a 48dp touch target, which spaces the rows.
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        items.forEachIndexed { index, (label, supporting) ->
            val removeDescription = stringResource(R.string.core_ui_remove, label)
            InputChip(
                selected = false,
                onClick = { onRemove(index) },
                label = { Text(text = if (supporting.isBlank()) label else "$label · $supporting") },
                trailingIcon = {
                    Icon(
                        imageVector = CareerIcons.Close,
                        contentDescription = removeDescription,
                        modifier = Modifier.size(InputChipDefaults.IconSize),
                    )
                },
                shape = MaterialTheme.shapes.small,
            )
        }
    }
}

@Composable
fun skillChips(skills: List<Skill>): List<Pair<String, String>> =
    skills.map { skill -> skill.name to (skill.level?.let { stringResource(it.labelRes) } ?: "") }
