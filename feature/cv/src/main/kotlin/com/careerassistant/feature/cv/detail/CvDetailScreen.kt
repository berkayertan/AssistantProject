package com.careerassistant.feature.cv.detail

import kotlinx.coroutines.launch

import com.careerassistant.core.ui.R as UiR

import com.careerassistant.core.ui.pdf.resumePdfLabels

import com.careerassistant.core.ui.pdf.resumePdfContent

import com.careerassistant.core.ui.pdf.rememberPdfExport

import androidx.compose.runtime.rememberCoroutineScope

import androidx.compose.runtime.remember

import androidx.compose.material3.SnackbarHostState

import androidx.compose.material3.SnackbarHost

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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerassistant.core.designsystem.component.CareerBottomSheet
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.CareerTopAppBar
import com.careerassistant.core.designsystem.component.ConfirmationDialog
import com.careerassistant.core.designsystem.component.EmptyState
import com.careerassistant.core.designsystem.component.IconBadge
import com.careerassistant.core.designsystem.component.LoadingState
import com.careerassistant.core.designsystem.component.Pill
import com.careerassistant.core.designsystem.component.PrimaryButton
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
import com.careerassistant.core.domain.model.CvAnalysis
import com.careerassistant.core.domain.model.Resume
import com.careerassistant.core.ui.EducationCard
import com.careerassistant.core.ui.ExperienceCard
import com.careerassistant.feature.cv.R
import com.careerassistant.feature.cv.list.toLocalDate
import com.careerassistant.core.designsystem.R as DesignR

@Composable
fun CvDetailScreen(
    onNavigateBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpenAnalysis: (Long) -> Unit,
    viewModel: CvDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState) { if (uiState == CvDetailUiState.Deleted) onNavigateBack() }
    CvDetailContent(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        onEdit = { onEdit(viewModel.resumeId) },
        onOpenAnalysis = { onOpenAnalysis(viewModel.resumeId) },
    )
}

@Composable
internal fun CvDetailContent(
    uiState: CvDetailUiState,
    onAction: (CvDetailAction) -> Unit,
    onNavigateBack: () -> Unit,
    onEdit: () -> Unit,
    onOpenAnalysis: () -> Unit,
) {
    val success = uiState as? CvDetailUiState.Success
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val savedText = stringResource(UiR.string.core_ui_pdf_saved)
    val failedText = stringResource(UiR.string.core_ui_pdf_failed)
    val labels = resumePdfLabels()
    val exportPdf = rememberPdfExport(
        content = { resumePdfContent(checkNotNull(success).resume, labels) },
        onDone = { ok -> scope.launch { snackbar.showSnackbar(if (ok) savedText else failedText) } },
    )
    Scaffold(
        modifier = Modifier.testTag(CvDetailTestTags.SCREEN),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            CareerTopAppBar(
                title = success?.resume?.title.orEmpty(),
                onNavigateBack = onNavigateBack,
                actions = {
                    if (success != null) {
                        IconButton(
                            onClick = { exportPdf(success.resume.content.fullName.ifBlank { success.resume.title }) },
                            modifier = Modifier.testTag(CvDetailTestTags.EXPORT),
                        ) {
                            Icon(imageVector = CareerIcons.Download, contentDescription = stringResource(UiR.string.core_ui_pdf_export))
                        }
                        IconButton(onClick = onEdit, modifier = Modifier.testTag(CvDetailTestTags.EDIT)) {
                            Icon(imageVector = CareerIcons.Edit, contentDescription = stringResource(R.string.feature_cv_edit))
                        }
                        IconButton(onClick = { onAction(CvDetailAction.RequestDelete) }) {
                            Icon(imageVector = CareerIcons.Delete, contentDescription = stringResource(R.string.feature_cv_delete))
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
                CvDetailUiState.Loading, CvDetailUiState.Deleted -> LoadingState()
                CvDetailUiState.NotFound -> EmptyState(
                    icon = CareerIcons.Cv,
                    title = stringResource(R.string.feature_cv_not_found_title),
                    message = stringResource(R.string.feature_cv_not_found_message),
                    modifier = Modifier.align(Alignment.Center),
                )
                is CvDetailUiState.Success -> DetailSections(uiState, onAction, onEdit, onOpenAnalysis)
            }
        }
    }
    if (success?.confirmDelete == true) {
        ConfirmationDialog(
            title = stringResource(R.string.feature_cv_delete_title),
            message = stringResource(R.string.feature_cv_delete_message),
            confirmLabel = stringResource(DesignR.string.core_designsystem_delete),
            onConfirm = { onAction(CvDetailAction.ConfirmDelete) },
            onDismiss = { onAction(CvDetailAction.DismissDelete) },
            isDestructive = true,
            icon = CareerIcons.Delete,
        )
    }
    if (success?.showRawText == true) RawTextSheet(success.resume.rawText) { onAction(CvDetailAction.HideRawText) }
}

@Composable
private fun DetailSections(
    state: CvDetailUiState.Success,
    onAction: (CvDetailAction) -> Unit,
    onEdit: () -> Unit,
    onOpenAnalysis: () -> Unit,
) {
    val resume = state.resume
    val content = resume.content
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .testTag(CvDetailTestTags.CONTENT),
        contentPadding = PaddingValues(Spacing.screenHorizontal, Spacing.sm, Spacing.screenHorizontal, Spacing.xxxl),
        verticalArrangement = Arrangement.spacedBy(Spacing.xxl),
    ) {
        if (resume.isUnreviewed) item(key = "review") { ReviewBanner(onEdit) }
        item(key = "header") { HeaderCard(resume, onSetPrimary = { onAction(CvDetailAction.SetPrimary) }) }
        item(key = "analysis") { AnalysisCard(state.latestAnalysis, onOpenAnalysis) }
        item(key = "contact") {
            Section(stringResource(R.string.feature_cv_section_contact)) {
                CareerCard(Modifier.fillMaxWidth()) {
                    LabeledValue(stringResource(R.string.feature_cv_field_name), content.fullName)
                    Spacer(Modifier.height(Spacing.md))
                    LabeledValue(stringResource(R.string.feature_cv_field_email), content.email)
                    Spacer(Modifier.height(Spacing.md))
                    LabeledValue(stringResource(R.string.feature_cv_field_phone), content.phone)
                }
            }
        }
        item(key = "summary") {
            Section(stringResource(R.string.feature_cv_section_summary)) {
                if (content.summary.isBlank()) {
                    NotFound()
                } else {
                    CareerCard(Modifier.fillMaxWidth()) { Text(content.summary, style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
        item(key = "experience") {
            Section(stringResource(R.string.feature_cv_section_experience)) {
                if (content.experiences.isEmpty()) NotFound()
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    content.experiences.forEach { ExperienceCard(experience = it, onClick = null) }
                }
            }
        }
        item(key = "education") {
            Section(stringResource(R.string.feature_cv_section_education)) {
                if (content.education.isEmpty()) NotFound()
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    content.education.forEach { EducationCard(education = it, onClick = null) }
                }
            }
        }
        item(key = "skills") {
            Section(stringResource(R.string.feature_cv_section_skills)) {
                if (content.skills.isEmpty()) {
                    NotFound()
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        content.skills.forEach { Pill(text = it.name, color = MaterialTheme.colorScheme.primary) }
                    }
                }
            }
        }
        listSection("projects", R.string.feature_cv_section_projects, content.projects)
        listSection("certifications", R.string.feature_cv_section_certifications, content.certifications)
        listSection("languages", R.string.feature_cv_section_languages, content.languages)
        item(key = "raw") {
            TertiaryButton(
                text = stringResource(R.string.feature_cv_view_text),
                onClick = { onAction(CvDetailAction.ShowRawText) },
                trailingIcon = CareerIcons.View,
            )
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.listSection(key: String, titleRes: Int, items: List<String>) {
    item(key = key) {
        Section(stringResource(titleRes)) {
            if (items.isEmpty()) {
                NotFound()
            } else {
                CareerCard(Modifier.fillMaxWidth()) {
                    items.forEachIndexed { index, text ->
                        if (index > 0) Spacer(Modifier.height(Spacing.sm))
                        Text(text = "•  $text", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewBanner(onReview: () -> Unit) {
    CareerCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            IconBadge(icon = CareerIcons.Info, tint = CareerTheme.extendedColors.info, size = 40.dp, iconSize = 20.dp)
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.feature_cv_review_title), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    stringResource(R.string.feature_cv_review_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TertiaryButton(
                    text = stringResource(R.string.feature_cv_review_action),
                    onClick = onReview,
                    trailingIcon = CareerIcons.ChevronRight,
                    modifier = Modifier.testTag(CvDetailTestTags.REVIEW),
                )
            }
        }
    }
}

@Composable
private fun HeaderCard(resume: Resume, onSetPrimary: () -> Unit) {
    CareerCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = CareerIcons.Cv, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(
                    text = resume.sourceFileName ?: stringResource(R.string.feature_cv_source_pasted),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(R.string.feature_cv_imported_on, formatMediumDate(resume.createdAt.toLocalDate())),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(Spacing.md))
        if (resume.isPrimary) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(text = stringResource(R.string.feature_cv_primary), color = MaterialTheme.colorScheme.primary, icon = CareerIcons.Primary)
                Spacer(Modifier.width(Spacing.sm))
                Text(
                    text = stringResource(R.string.feature_cv_primary_explanation),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            SecondaryButton(
                text = stringResource(R.string.feature_cv_set_primary),
                onClick = onSetPrimary,
                leadingIcon = CareerIcons.Primary,
                modifier = Modifier.testTag(CvDetailTestTags.SET_PRIMARY),
            )
        }
    }
}

@Composable
private fun AnalysisCard(analysis: CvAnalysis?, onOpenAnalysis: () -> Unit) {
    CareerCard(modifier = Modifier.fillMaxWidth(), onClick = if (analysis != null) onOpenAnalysis else null) {
        Text(stringResource(R.string.feature_cv_analysis_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(Spacing.md))
        if (analysis == null) {
            Text(
                stringResource(R.string.feature_cv_analysis_cta_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.lg))
            PrimaryButton(
                text = stringResource(R.string.feature_cv_analyze),
                onClick = onOpenAnalysis,
                leadingIcon = CareerIcons.AnalyzeCv,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(CvDetailTestTags.ANALYZE),
            )
        } else {
            val tone = ScoreTone.fromScore(analysis.overallScore)
            Row(verticalAlignment = Alignment.CenterVertically) {
                ScoreRing(
                    score = analysis.overallScore,
                    size = 72.dp,
                    strokeWidth = 7.dp,
                    numberStyle = MaterialTheme.typography.titleLarge,
                    showOutOf = false,
                )
                Spacer(Modifier.width(Spacing.lg))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(tone.labelRes), style = MaterialTheme.typography.titleLarge, color = tone.color)
                    Text(
                        text = stringResource(R.string.feature_cv_checked_on, formatMediumDate(analysis.createdAt.toLocalDate())),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(CareerIcons.ChevronRight, contentDescription = stringResource(R.string.feature_cv_view_analysis))
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column {
        SectionHeader(title = title)
        Spacer(Modifier.height(Spacing.sm))
        content()
    }
}

@Composable
private fun LabeledValue(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value.ifBlank { stringResource(R.string.feature_cv_not_found) },
            style = MaterialTheme.typography.bodyMedium,
            color = if (value.isBlank()) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun NotFound() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(CareerIcons.Info, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(Spacing.xs))
        Text(
            stringResource(R.string.feature_cv_not_found),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RawTextSheet(text: String, onDismiss: () -> Unit) {
    CareerBottomSheet(onDismissRequest = onDismiss, title = stringResource(R.string.feature_cv_extracted_text)) {
        SelectionContainer {
            Text(text = text, style = MaterialTheme.typography.bodySmall)
        }
    }
}

object CvDetailTestTags {
    const val SCREEN = "cv-detail:screen"
    const val CONTENT = "cv-detail:content"
    const val EDIT = "cv-detail:edit"
    const val EXPORT = "cv-detail:export"
    const val REVIEW = "cv-detail:review"
    const val ANALYZE = "cv-detail:analyze"
    const val SET_PRIMARY = "cv-detail:set-primary"
}
