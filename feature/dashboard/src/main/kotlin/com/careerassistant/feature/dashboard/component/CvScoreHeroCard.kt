package com.careerassistant.feature.dashboard.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.careerassistant.core.designsystem.component.ScoreRing
import com.careerassistant.core.designsystem.theme.CareerTheme
import com.careerassistant.core.designsystem.theme.ScoreTone
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.domain.model.CvCategoryScore
import com.careerassistant.core.domain.model.CvScoreSummary
import com.careerassistant.core.ui.labelRes
import com.careerassistant.feature.dashboard.R

/** Gradient hero card with the overall CV score, or an invitation to get one. */
@Composable
internal fun CvScoreHeroCard(
    cvScore: CvScoreSummary?,
    analyzedDaysAgo: Long?,
    focusArea: CvCategoryScore?,
    onImproveCv: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(CareerTheme.extendedColors.heroBrush)
            .padding(Spacing.xl),
    ) {
        if (cvScore == null) {
            NoCvContent(onAnalyzeCv = onImproveCv)
        } else {
            ScoreContent(cvScore, analyzedDaysAgo, focusArea, onImproveCv)
        }
    }
}

@Composable
private fun ScoreContent(
    cvScore: CvScoreSummary,
    analyzedDaysAgo: Long?,
    focusArea: CvCategoryScore?,
    onImproveCv: () -> Unit,
) {
    val onHero = CareerTheme.extendedColors.onHero
    val tone = ScoreTone.fromScore(cvScore.overallScore)

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) {},
            ) {
                Text(
                    text = stringResource(R.string.feature_dashboard_cv_score_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = onHero.copy(alpha = 0.8f),
                )
                Text(
                    text = stringResource(tone.labelRes),
                    style = MaterialTheme.typography.headlineSmall,
                    color = onHero,
                )
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(tone.messageRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = onHero.copy(alpha = 0.88f),
                )
            }
            Spacer(Modifier.width(Spacing.lg))
            ScoreRing(
                score = cvScore.overallScore,
                size = 104.dp,
                strokeWidth = 9.dp,
                color = onHero,
                trackColor = onHero.copy(alpha = 0.22f),
                numberColor = onHero,
            )
        }

        if (focusArea != null) {
            Spacer(Modifier.height(Spacing.lg))
            Text(
                text = stringResource(
                    R.string.feature_dashboard_cv_focus_area,
                    stringResource(focusArea.category.labelRes),
                    focusArea.score,
                ),
                style = MaterialTheme.typography.labelLarge,
                color = onHero,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .background(onHero.copy(alpha = 0.14f))
                    .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            )
        }

        Spacer(Modifier.height(Spacing.lg))
        Row(verticalAlignment = Alignment.CenterVertically) {
            HeroButton(text = stringResource(R.string.feature_dashboard_improve_cv), onClick = onImproveCv)
            if (analyzedDaysAgo != null) {
                Text(
                    text = analyzedLabel(analyzedDaysAgo),
                    style = MaterialTheme.typography.labelMedium,
                    color = onHero.copy(alpha = 0.78f),
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(Spacing.md))
        Text(
            text = stringResource(R.string.feature_dashboard_cv_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = onHero.copy(alpha = 0.7f),
        )
    }
}

@Composable
private fun NoCvContent(onAnalyzeCv: () -> Unit) {
    val onHero = CareerTheme.extendedColors.onHero
    Column {
        Text(
            text = stringResource(R.string.feature_dashboard_no_cv_title),
            style = MaterialTheme.typography.headlineSmall,
            color = onHero,
        )
        Spacer(Modifier.height(Spacing.sm))
        Text(
            text = stringResource(R.string.feature_dashboard_no_cv_message),
            style = MaterialTheme.typography.bodyMedium,
            color = onHero.copy(alpha = 0.88f),
        )
        Spacer(Modifier.height(Spacing.lg))
        HeroButton(text = stringResource(R.string.feature_dashboard_analyze_cv_cta), onClick = onAnalyzeCv)
    }
}

/** Inverted button that stays legible on the gradient in both themes. */
@Composable
private fun HeroButton(text: String, onClick: () -> Unit) {
    val colors = CareerTheme.extendedColors
    Button(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = colors.onHero, contentColor = colors.heroGradientStart),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun analyzedLabel(daysAgo: Long): String =
    if (daysAgo == 0L) {
        stringResource(R.string.feature_dashboard_cv_analyzed_today)
    } else {
        pluralStringResource(R.plurals.feature_dashboard_cv_analyzed_days_ago, daysAgo.toInt(), daysAgo.toInt())
    }

private val ScoreTone.messageRes: Int
    get() = when (this) {
        ScoreTone.Excellent -> R.string.feature_dashboard_cv_score_excellent
        ScoreTone.Good -> R.string.feature_dashboard_cv_score_good
        ScoreTone.Fair -> R.string.feature_dashboard_cv_score_fair
        ScoreTone.NeedsWork -> R.string.feature_dashboard_cv_score_needs_work
    }
