package com.careerassistant.feature.jobmatching.component

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.Pill
import com.careerassistant.core.designsystem.component.ScoreRing
import com.careerassistant.core.designsystem.component.SecondaryButton
import com.careerassistant.core.designsystem.component.SectionHeader
import com.careerassistant.core.designsystem.component.TertiaryButton
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.CareerTheme
import com.careerassistant.core.designsystem.theme.ScoreTone
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.designsystem.theme.color
import com.careerassistant.core.designsystem.util.formatMediumDate
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.domain.model.JobMatch
import com.careerassistant.core.domain.model.JobPosting
import com.careerassistant.core.ui.labelRes
import com.careerassistant.feature.jobmatching.R
import java.time.ZoneId
import com.careerassistant.core.ui.R as UiR

/**
 * The full result of a job match, as items of the caller's LazyColumn. Shared by the
 * unsaved result after analysing and by the saved match screen.
 */
internal fun LazyListScope.jobMatchResultItems(
    match: JobMatch,
    resumeTitle: String?,
    onPracticeInterview: () -> Unit,
    /** Next steps for a saved match; null for an unsaved result. */
    nextSteps: MatchNextSteps? = null,
) {
    item(key = "hero") { MatchHeroCard(match, resumeTitle) }
    nextSteps?.let { steps ->
        item(key = "nextSteps") { NextStepsRow(steps, onPracticeInterview) }
    }
    item(key = "why") {
        CareerCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.feature_jobmatching_why), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(Spacing.sm))
            Text(match.explanation, style = MaterialTheme.typography.bodyMedium)
        }
    }
    item(key = "skills") { SkillsCard(match) }
    bulletSection(
        key = "experience",
        title = R.string.feature_jobmatching_relevant_experience,
        items = match.relevantExperience,
        icon = CareerIcons.Success,
        tint = { CareerTheme.extendedColors.success },
    )
    bulletSection(
        key = "qualifications",
        title = R.string.feature_jobmatching_missing_qualifications,
        items = match.missingQualifications,
        icon = CareerIcons.Warning,
        tint = { CareerTheme.extendedColors.warning },
    )
    bulletSection(
        key = "improvements",
        title = R.string.feature_jobmatching_improvements,
        items = match.recommendedImprovements,
        icon = CareerIcons.Tip,
        tint = { CareerTheme.extendedColors.info },
    )
    bulletSection(
        key = "topics",
        title = R.string.feature_jobmatching_interview_topics,
        items = match.interviewTopics,
        icon = CareerIcons.Interview,
        tint = { MaterialTheme.colorScheme.tertiary },
        footer = {
            SecondaryButton(
                text = stringResource(R.string.feature_jobmatching_practice_interview),
                onClick = onPracticeInterview,
                leadingIcon = CareerIcons.Interview,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    )
    item(key = "posting") { PostingCard(match.posting) }
}

/** Actions offered on a saved match; all prefill from the stored posting. */
internal class MatchNextSteps(
    val onWriteCoverLetter: () -> Unit,
    /** Status of the application tracked for this job, or null if there is none yet. */
    val trackedStatus: ApplicationStatus?,
    val onTrackApplication: () -> Unit,
)

@Composable
private fun NextStepsRow(steps: MatchNextSteps, onPracticeInterview: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            SecondaryButton(
                text = stringResource(R.string.feature_jobmatching_write_cover_letter),
                onClick = steps.onWriteCoverLetter,
                leadingIcon = CareerIcons.CoverLetter,
                modifier = Modifier.weight(1f),
            )
            SecondaryButton(
                text = stringResource(R.string.feature_jobmatching_practice_short),
                onClick = onPracticeInterview,
                leadingIcon = CareerIcons.Interview,
                modifier = Modifier.weight(1f),
            )
        }
        val status = steps.trackedStatus
        SecondaryButton(
            text = if (status == null) {
                stringResource(R.string.feature_jobmatching_track_application)
            } else {
                stringResource(R.string.feature_jobmatching_tracked, stringResource(status.labelRes))
            },
            onClick = steps.onTrackApplication,
            leadingIcon = if (status == null) CareerIcons.Add else CareerIcons.Applications,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(JobMatchResultTestTags.TRACK),
        )
    }
}

@Composable
private fun MatchHeroCard(match: JobMatch, resumeTitle: String?) {
    val tone = ScoreTone.fromScore(match.matchScore)
    CareerCard(Modifier.fillMaxWidth().testTag(JobMatchResultTestTags.HERO)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScoreRing(score = match.matchScore)
            Spacer(Modifier.width(Spacing.xl))
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                Text(
                    text = match.posting.title.ifBlank { stringResource(R.string.feature_jobmatching_untitled_role) },
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                postingSubtitle(match.posting)?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    stringResource(R.string.feature_jobmatching_tone_match, stringResource(tone.labelRes)),
                    style = MaterialTheme.typography.titleSmall,
                    color = tone.color,
                )
            }
        }
        Spacer(Modifier.height(Spacing.md))
        Pill(text = stringResource(match.source.labelRes), color = MaterialTheme.colorScheme.secondary, icon = CareerIcons.Ai)
        Spacer(Modifier.height(Spacing.md))
        Text(
            text = if (resumeTitle != null) {
                stringResource(R.string.feature_jobmatching_compared_with, resumeTitle, matchDate(match))
            } else {
                stringResource(R.string.feature_jobmatching_compared_deleted, matchDate(match))
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.sm))
        Text(
            stringResource(R.string.feature_jobmatching_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (match.source == AnalysisSource.DemoAi) {
            Spacer(Modifier.height(Spacing.sm))
            Text(
                stringResource(UiR.string.core_ui_demo_ai_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SkillsCard(match: JobMatch) {
    CareerCard(Modifier.fillMaxWidth().testTag(JobMatchResultTestTags.SKILLS)) {
        Text(stringResource(R.string.feature_jobmatching_skills), style = MaterialTheme.typography.titleMedium)
        if (match.matchingSkills.isEmpty() && match.missingSkills.isEmpty()) {
            Spacer(Modifier.height(Spacing.sm))
            Text(
                stringResource(R.string.feature_jobmatching_no_skills_detected),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (match.matchingSkills.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.md))
            SkillGroup(
                label = stringResource(R.string.feature_jobmatching_matching_skills, match.matchingSkills.size),
                skills = match.matchingSkills,
                color = CareerTheme.extendedColors.success,
            )
        }
        if (match.missingSkills.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.md))
            SkillGroup(
                label = stringResource(R.string.feature_jobmatching_missing_skills, match.missingSkills.size),
                skills = match.missingSkills,
                color = CareerTheme.extendedColors.warning,
            )
        }
    }
}

@Composable
private fun SkillGroup(label: String, skills: List<String>, color: Color) {
    Text(label, style = MaterialTheme.typography.labelLarge)
    Spacer(Modifier.height(Spacing.sm))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        skills.forEach { Pill(text = it, color = color) }
    }
}

private fun LazyListScope.bulletSection(
    key: String,
    title: Int,
    items: List<String>,
    icon: ImageVector,
    tint: @Composable () -> Color,
    footer: (@Composable () -> Unit)? = null,
) {
    if (items.isEmpty()) return
    item(key = key) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            SectionHeader(title = stringResource(title))
            CareerCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    val color = tint()
                    items.forEach { text ->
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp).padding(top = 1.dp))
                            Spacer(Modifier.width(Spacing.sm))
                            Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        }
                    }
                    footer?.invoke()
                }
            }
        }
    }
}

@Composable
private fun PostingCard(posting: JobPosting) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    CareerCard(Modifier.fillMaxWidth().animateContentSize()) {
        Text(stringResource(R.string.feature_jobmatching_posting), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(Spacing.sm))
        Text(
            text = posting.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (expanded) Int.MAX_VALUE else COLLAPSED_LINES,
            overflow = TextOverflow.Ellipsis,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            TertiaryButton(
                text = stringResource(if (expanded) R.string.feature_jobmatching_show_less else R.string.feature_jobmatching_show_more),
                onClick = { expanded = !expanded },
            )
            posting.sourceUrl?.let { url ->
                Spacer(Modifier.weight(1f))
                TertiaryButton(
                    text = stringResource(R.string.feature_jobmatching_open_posting),
                    onClick = { runCatching { uriHandler.openUri(url) } },
                    trailingIcon = CareerIcons.Link,
                )
            }
        }
    }
}

@Composable
internal fun postingSubtitle(posting: JobPosting): String? =
    listOf(posting.company, posting.location).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { null }

private fun matchDate(match: JobMatch): String = formatMediumDate(match.createdAt.atZone(ZoneId.systemDefault()).toLocalDate())

private const val COLLAPSED_LINES = 6

object JobMatchResultTestTags {
    const val HERO = "jobmatch:result:hero"
    const val SKILLS = "jobmatch:result:skills"
    const val TRACK = "jobmatch:result:track"
}
