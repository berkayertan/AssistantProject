package com.careerassistant.feature.jobmatching.component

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.ScoreRing
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.ScoreTone
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.designsystem.theme.color
import com.careerassistant.core.designsystem.util.formatMediumDate
import com.careerassistant.core.domain.model.JobMatch
import com.careerassistant.feature.jobmatching.R
import java.time.ZoneId

/** A saved match in the Jobs list. */
@Composable
internal fun JobMatchCard(match: JobMatch, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val tone = ScoreTone.fromScore(match.matchScore)
    CareerCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScoreRing(
                score = match.matchScore,
                size = 52.dp,
                strokeWidth = 5.dp,
                numberStyle = MaterialTheme.typography.titleSmall,
                showOutOf = false,
            )
            Spacer(Modifier.width(Spacing.lg))
            Column(Modifier.weight(1f)) {
                Text(
                    text = match.posting.title.ifBlank { stringResource(R.string.feature_jobmatching_untitled_role) },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                postingSubtitle(match.posting)?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = stringResource(
                        R.string.feature_jobmatching_card_meta,
                        stringResource(R.string.feature_jobmatching_tone_match, stringResource(tone.labelRes)),
                        formatMediumDate(match.createdAt.atZone(ZoneId.systemDefault()).toLocalDate()),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = tone.color,
                )
            }
            Spacer(Modifier.width(Spacing.sm))
            Icon(CareerIcons.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
