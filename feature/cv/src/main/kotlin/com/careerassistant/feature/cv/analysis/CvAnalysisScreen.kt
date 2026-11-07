package com.careerassistant.feature.cv.analysis

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.CareerTopAppBar
import com.careerassistant.core.designsystem.component.EmptyState
import com.careerassistant.core.designsystem.component.ErrorState
import com.careerassistant.core.designsystem.component.LoadingState
import com.careerassistant.core.designsystem.component.Pill
import com.careerassistant.core.designsystem.component.ScoreBar
import com.careerassistant.core.designsystem.component.ScoreRing
import com.careerassistant.core.designsystem.component.SecondaryButton
import com.careerassistant.core.designsystem.component.SectionHeader
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.CareerAssistantTheme
import com.careerassistant.core.designsystem.theme.CareerTheme
import com.careerassistant.core.designsystem.theme.ScoreTone
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.designsystem.theme.color
import com.careerassistant.core.designsystem.util.formatMediumDate
import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.CvAnalysis
import com.careerassistant.core.domain.model.CvCategoryScore
import com.careerassistant.core.domain.model.CvFinding
import com.careerassistant.core.domain.model.CvScoreCategory
import com.careerassistant.core.domain.model.FindingCode
import com.careerassistant.core.domain.model.FindingSeverity
import com.careerassistant.core.ui.color
import com.careerassistant.core.ui.findingAdvice
import com.careerassistant.core.ui.findingTitle
import com.careerassistant.core.ui.labelRes
import com.careerassistant.core.ui.messageRes
import com.careerassistant.feature.cv.R
import com.careerassistant.feature.cv.list.toLocalDate
import java.time.Instant
import com.careerassistant.core.ui.R as UiR

@Composable
fun CvAnalysisScreen(
    onNavigateBack: () -> Unit,
    onEdit: (Long) -> Unit,
    viewModel: CvAnalysisViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CvAnalysisContent(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        onEdit = { onEdit(viewModel.resumeId) },
    )
}

@Composable
internal fun CvAnalysisContent(
    uiState: CvAnalysisUiState,
    onAction: (CvAnalysisAction) -> Unit,
    onNavigateBack: () -> Unit,
    onEdit: () -> Unit,
) {
    Scaffold(
        modifier = Modifier.testTag(CvAnalysisTestTags.SCREEN),
        topBar = {
            CareerTopAppBar(
                title = stringResource(R.string.feature_cv_analysis_screen_title),
                onNavigateBack = onNavigateBack,
                actions = {
                    if (uiState is CvAnalysisUiState.Ready) {
                        IconButton(onClick = onEdit) {
                            Icon(CareerIcons.Edit, contentDescription = stringResource(R.string.feature_cv_edit))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (uiState) {
                CvAnalysisUiState.Loading -> LoadingState()
                CvAnalysisUiState.Analyzing -> Analyzing(Modifier.align(Alignment.Center))
                CvAnalysisUiState.NotFound -> EmptyState(
                    icon = CareerIcons.Cv,
                    title = stringResource(R.string.feature_cv_not_found_title),
                    message = stringResource(R.string.feature_cv_not_found_message),
                    modifier = Modifier.align(Alignment.Center),
                )
                CvAnalysisUiState.Failed -> ErrorState(
                    onRetry = { onAction(CvAnalysisAction.Rerun) },
                    message = stringResource(R.string.feature_cv_analysis_failed),
                    modifier = Modifier.align(Alignment.Center),
                )
                is CvAnalysisUiState.Ready -> Results(uiState, onAction)
            }
        }
    }
}

@Composable
private fun Analyzing(modifier: Modifier = Modifier) {
    Column(modifier = modifier.testTag(CvAnalysisTestTags.ANALYZING), horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator()
        Spacer(Modifier.height(Spacing.lg))
        Text(stringResource(R.string.feature_cv_analyzing), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun Results(state: CvAnalysisUiState.Ready, onAction: (CvAnalysisAction) -> Unit) {
    val analysis = state.analysis
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .testTag(CvAnalysisTestTags.RESULTS),
        contentPadding = PaddingValues(Spacing.screenHorizontal, Spacing.sm, Spacing.screenHorizontal, Spacing.xxxl),
        verticalArrangement = Arrangement.spacedBy(Spacing.xxl),
    ) {
        item(key = "hero") { ScoreHero(analysis) }
        state.aiError?.let { error ->
            item(key = "aiFallback") {
                AiFallbackCard(error = error, enabled = !state.isRerunning, onRetry = { onAction(CvAnalysisAction.Rerun) })
            }
        }
        analysis.summary?.let { summary ->
            item(key = "summary") {
                CareerCard(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.feature_cv_ai_summary), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(Spacing.sm))
                    Text(summary, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (analysis.strengths.isNotEmpty()) {
            item(key = "strengths") { StrengthsSection(analysis.strengths) }
        }
        item(key = "breakdown") {
            CareerCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.feature_cv_category_scores), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(Spacing.lg))
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    analysis.categoryScores.forEach { ScoreBar(label = stringResource(it.category.labelRes), score = it.score) }
                }
            }
        }
        if (analysis.topRecommendations.isNotEmpty()) {
            item(key = "top") {
                FindingSection(
                    title = stringResource(R.string.feature_cv_top_recommendations),
                    score = null,
                    findings = analysis.topRecommendations,
                )
            }
        }
        CvScoreCategory.entries.forEach { category ->
            item(key = category.name) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    FindingSection(
                        title = stringResource(category.labelRes),
                        score = analysis.scoreOf(category),
                        findings = analysis.findingsIn(category),
                    )
                    if (category == CvScoreCategory.Keywords) KeywordsCard(analysis)
                }
            }
        }
        item(key = "rerun") {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                if (state.rerunFailed) {
                    Text(
                        stringResource(R.string.feature_cv_analysis_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.height(Spacing.sm))
                }
                SecondaryButton(
                    text = stringResource(R.string.feature_cv_rerun),
                    onClick = { onAction(CvAnalysisAction.Rerun) },
                    leadingIcon = CareerIcons.Refresh,
                    enabled = !state.isRerunning,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(CvAnalysisTestTags.RERUN),
                )
            }
        }
    }
}

@Composable
private fun ScoreHero(analysis: CvAnalysis) {
    val tone = ScoreTone.fromScore(analysis.overallScore)
    CareerCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScoreRing(score = analysis.overallScore)
            Spacer(Modifier.width(Spacing.xl))
            Column(Modifier.weight(1f)) {
                Text(stringResource(tone.labelRes), style = MaterialTheme.typography.headlineSmall, color = tone.color)
                Spacer(Modifier.height(Spacing.xs))
                Pill(
                    text = stringResource(analysis.source.labelRes),
                    color = MaterialTheme.colorScheme.secondary,
                    icon = CareerIcons.AnalyzeCv,
                    modifier = Modifier.testTag(CvAnalysisTestTags.SOURCE),
                )
                Spacer(Modifier.height(Spacing.sm))
                Text(
                    text = stringResource(R.string.feature_cv_checked_on, formatMediumDate(analysis.createdAt.toLocalDate())),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(Spacing.lg))
        Text(stringResource(R.string.feature_cv_target_role, analysis.targetRole), style = MaterialTheme.typography.titleSmall)
        Text(
            stringResource(R.string.feature_cv_target_role_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.md))
        Text(
            stringResource(R.string.feature_cv_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (analysis.source == AnalysisSource.DemoAi) {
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
private fun AiFallbackCard(error: AiError, enabled: Boolean, onRetry: () -> Unit) {
    val warning = CareerTheme.extendedColors.warning
    CareerCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(CvAnalysisTestTags.AI_FALLBACK),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(CareerIcons.Warning, contentDescription = null, tint = warning, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.feature_cv_ai_fallback_title), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    stringResource(R.string.feature_cv_ai_fallback_message, stringResource(error.messageRes)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Spacing.sm))
                SecondaryButton(
                    text = stringResource(R.string.feature_cv_ai_retry),
                    onClick = onRetry,
                    leadingIcon = CareerIcons.Refresh,
                    enabled = enabled,
                )
            }
        }
    }
}

@Composable
private fun StrengthsSection(strengths: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        SectionHeader(title = stringResource(R.string.feature_cv_strengths))
        CareerCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                strengths.forEach { strength ->
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            CareerIcons.Success,
                            contentDescription = null,
                            tint = CareerTheme.extendedColors.success,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(Spacing.sm))
                        Text(strength, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun FindingSection(title: String, score: Int?, findings: List<CvFinding>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionHeader(title = title, modifier = Modifier.weight(1f))
            if (score != null) {
                val tone = ScoreTone.fromScore(score)
                Pill(text = score.toString(), color = tone.color)
            }
        }
        if (findings.isEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(CareerIcons.Success, contentDescription = null, tint = CareerTheme.extendedColors.success, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Spacing.sm))
                Text(
                    stringResource(R.string.feature_cv_no_issues),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        findings.forEach { FindingCard(it) }
    }
}

@Composable
private fun FindingCard(finding: CvFinding) {
    val color = finding.severity.color
    CareerCard(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = if (finding.severity == FindingSeverity.Low) CareerIcons.Tip else CareerIcons.Warning,
                contentDescription = stringResource(finding.severity.labelRes),
                tint = color,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(findingTitle(finding), style = MaterialTheme.typography.titleSmall)
                findingAdvice(finding)?.let { advice ->
                    Spacer(Modifier.height(Spacing.xs))
                    Text(advice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun KeywordsCard(analysis: CvAnalysis) {
    CareerCard(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.feature_cv_keywords_explanation, analysis.targetRole),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (analysis.missingKeywords.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.md))
            KeywordGroup(
                label = stringResource(R.string.feature_cv_keywords_missing) + " · " + analysis.missingKeywords.size,
                keywords = analysis.missingKeywords,
                color = CareerTheme.extendedColors.warning,
            )
        }
        if (analysis.matchedKeywords.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.md))
            KeywordGroup(
                label = stringResource(R.string.feature_cv_keywords_found) + " · " + analysis.matchedKeywords.size,
                keywords = analysis.matchedKeywords,
                color = CareerTheme.extendedColors.success,
            )
        }
    }
}

@Composable
private fun KeywordGroup(label: String, keywords: List<String>, color: androidx.compose.ui.graphics.Color) {
    Text(label, style = MaterialTheme.typography.labelLarge)
    Spacer(Modifier.height(Spacing.sm))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        keywords.forEach { Pill(text = it, color = color) }
    }
}

object CvAnalysisTestTags {
    const val SCREEN = "cv-analysis:screen"
    const val ANALYZING = "cv-analysis:analyzing"
    const val RESULTS = "cv-analysis:results"
    const val RERUN = "cv-analysis:rerun"
    const val SOURCE = "cv-analysis:source"
    const val AI_FALLBACK = "cv-analysis:ai-fallback"
}

@PreviewLightDark
@Composable
private fun CvAnalysisPreview() {
    val analysis = CvAnalysis(
        resumeId = 1,
        overallScore = 78,
        categoryScores = CvScoreCategory.entries.mapIndexed { i, c -> CvCategoryScore(c, 60 + i * 8) },
        targetRole = "Senior Android Engineer",
        matchedKeywords = listOf("Kotlin", "Jetpack Compose", "Room"),
        missingKeywords = listOf("Unit testing", "Accessibility"),
        findings = listOf(
            CvFinding(CvScoreCategory.ExperiencePresentation, FindingSeverity.Medium, FindingCode.NoMetrics, subject = "Android Developer"),
            CvFinding(CvScoreCategory.Formatting, FindingSeverity.Low, FindingCode.MissingDates, subject = "Junior Developer"),
        ),
        source = AnalysisSource.DemoAi,
        createdAt = Instant.EPOCH,
        summary = "A solid CV for a Senior Android Engineer role with about 7 years of experience.",
        strengths = listOf("Shows measurable impact, for example: \"Cut cold start time by 38%\"."),
    )
    CareerAssistantTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            CvAnalysisContent(CvAnalysisUiState.Ready(analysis, false, false), {}, {}, {})
        }
    }
}
