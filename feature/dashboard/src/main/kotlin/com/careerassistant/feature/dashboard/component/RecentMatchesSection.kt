package com.careerassistant.feature.dashboard.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.ScoreRing
import com.careerassistant.core.designsystem.component.SectionHeader
import com.careerassistant.core.designsystem.component.initialsOf
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.ScoreTone
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.designsystem.theme.color
import com.careerassistant.core.designsystem.util.formatMediumDate
import com.careerassistant.core.domain.model.JobMatchPreview
import com.careerassistant.feature.dashboard.R
import java.time.ZoneId

@Composable
internal fun RecentMatchesSection(
    matches: List<JobMatchPreview>,
    onSeeAll: () -> Unit,
    onMatchJob: () -> Unit,
    onMatchClick: (JobMatchPreview) -> Unit,
    horizontalPadding: Dp,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SectionHeader(
            title = stringResource(R.string.feature_dashboard_recent_matches),
            actionLabel = stringResource(R.string.feature_dashboard_see_all),
            onActionClick = onSeeAll,
            modifier = Modifier.padding(horizontal = horizontalPadding),
        )
        Spacer(Modifier.height(Spacing.sm))
        if (matches.isEmpty()) {
            CareerCard(modifier = Modifier.padding(horizontal = horizontalPadding), onClick = onMatchJob) {
                Text(
                    text = stringResource(R.string.feature_dashboard_no_matches),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                items(items = matches, key = { it.id }) { match ->
                    JobMatchCard(match = match, onClick = { onMatchClick(match) }, modifier = Modifier.width(264.dp))
                }
            }
        }
    }
}

@Composable
private fun JobMatchCard(
    match: JobMatchPreview,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tone = ScoreTone.fromScore(match.matchScore)
    CareerCard(modifier = modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CompanyMonogram(company = match.company.ifBlank { match.jobTitle })
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(
                    text = match.jobTitle.ifBlank { stringResource(R.string.feature_dashboard_untitled_role) },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = match.company.ifBlank { stringResource(R.string.feature_dashboard_unknown_company) },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(Spacing.md))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (match.location.isBlank()) CareerIcons.Calendar else CareerIcons.Location,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(Spacing.xs))
            Text(
                text = match.location.ifBlank { formatMediumDate(match.analyzedAt.atZone(ZoneId.systemDefault()).toLocalDate()) },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(Spacing.lg))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScoreRing(
                score = match.matchScore,
                size = 46.dp,
                strokeWidth = 4.dp,
                numberStyle = MaterialTheme.typography.labelLarge,
                showOutOf = false,
            )
            Spacer(Modifier.width(Spacing.md))
            Column {
                Text(
                    text = stringResource(R.string.feature_dashboard_match_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(tone.labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    color = tone.color,
                )
            }
        }
    }
}

@Composable
private fun CompanyMonogram(company: String) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initialsOf(company),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}
