package com.careerassistant.feature.dashboard.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.IconBadge
import com.careerassistant.core.designsystem.component.SectionHeader
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.domain.model.FindingCode
import com.careerassistant.core.domain.model.Recommendation
import com.careerassistant.core.ui.findingAdvice
import com.careerassistant.core.ui.findingTitle
import com.careerassistant.feature.dashboard.R

@Composable
internal fun RecommendationsSection(
    recommendations: List<Recommendation>,
    onRecommendationClick: (Recommendation) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SectionHeader(title = stringResource(R.string.feature_dashboard_recommendations))
        Spacer(Modifier.height(Spacing.md))
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            recommendations.forEach { recommendation ->
                RecommendationCard(recommendation = recommendation, onClick = { onRecommendationClick(recommendation) })
            }
        }
        Spacer(Modifier.height(Spacing.md))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = CareerIcons.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.height(16.dp),
            )
            Spacer(Modifier.width(Spacing.xs))
            Text(
                text = stringResource(R.string.feature_dashboard_recommendations_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RecommendationCard(
    recommendation: Recommendation,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CareerCard(modifier = modifier, onClick = onClick) {
        Row {
            IconBadge(icon = recommendation.icon, tint = recommendation.tint, size = 40.dp, iconSize = 20.dp)
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(
                    text = recommendation.title(),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(Spacing.xxs))
                Text(
                    text = recommendation.description(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(Spacing.sm))
            Icon(
                imageVector = CareerIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }
    }
}

@Composable
private fun Recommendation.title(): String = when (this) {
    // Free-text AI findings can be long; their text goes in the description instead.
    is Recommendation.ImproveCv ->
        if (finding.code == FindingCode.Custom) stringResource(R.string.feature_dashboard_rec_ai_cv) else findingTitle(finding)
    is Recommendation.TailorForJob -> stringResource(R.string.feature_dashboard_rec_tailor, jobLabel(jobTitle, company))
    is Recommendation.PrepareTopic -> stringResource(R.string.feature_dashboard_rec_prepare, jobLabel(jobTitle, company))
}

@Composable
private fun Recommendation.description(): String = when (this) {
    is Recommendation.ImproveCv ->
        if (finding.code == FindingCode.Custom) finding.subject.orEmpty() else findingAdvice(finding).orEmpty()
    is Recommendation.TailorForJob -> improvement
    is Recommendation.PrepareTopic -> topic
}

@Composable
private fun jobLabel(title: String, company: String): String = when {
    title.isNotBlank() && company.isNotBlank() -> stringResource(R.string.feature_dashboard_job_at_company, title, company)
    title.isNotBlank() -> title
    company.isNotBlank() -> company
    else -> stringResource(R.string.feature_dashboard_untitled_role)
}
