package com.careerassistant.feature.coverletter.editor

import kotlinx.coroutines.launch

import com.careerassistant.core.ui.pdf.rememberPdfExport

import com.careerassistant.core.ui.pdf.letterPdfContent

import androidx.compose.runtime.rememberCoroutineScope

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.CareerTextField
import com.careerassistant.core.designsystem.component.CareerTopAppBar
import com.careerassistant.core.designsystem.component.ConfirmationDialog
import com.careerassistant.core.designsystem.component.LoadingState
import com.careerassistant.core.designsystem.component.Pill
import com.careerassistant.core.designsystem.component.PrimaryButton
import com.careerassistant.core.designsystem.component.SecondaryButton
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.CoverLetterField
import com.careerassistant.core.domain.model.CoverLetterTone
import com.careerassistant.core.ui.labelRes
import com.careerassistant.core.ui.messageRes
import com.careerassistant.core.ui.sentences
import com.careerassistant.core.ui.R as UiR
import com.careerassistant.feature.coverletter.R
import com.careerassistant.feature.coverletter.descriptionRes
import com.careerassistant.feature.coverletter.labelRes as toneLabelRes

@Composable
fun CoverLetterEditorScreen(
    onNavigateBack: () -> Unit,
    viewModel: CoverLetterEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.isDeleted) { if (state.isDeleted) onNavigateBack() }
    CoverLetterEditorContent(state, viewModel::onAction, onNavigateBack)
}

@Composable
internal fun CoverLetterEditorContent(
    state: CoverLetterEditorUiState,
    onAction: (CoverLetterEditorAction) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var confirmReplace by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val savedText = stringResource(R.string.feature_coverletter_saved_message)
    val copiedText = stringResource(R.string.feature_coverletter_copied)
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbar.showSnackbar(if (message == EditorMessage.Saved) savedText else copiedText)
        onAction(CoverLetterEditorAction.MessageShown)
    }
    val back = { if (state.hasUnsavedChanges) confirmDiscard = true else onNavigateBack() }
    val scope = rememberCoroutineScope()
    val pdfSaved = stringResource(UiR.string.core_ui_pdf_saved)
    val pdfFailed = stringResource(UiR.string.core_ui_pdf_failed)
    val exportPdf = rememberPdfExport(
        content = { letterPdfContent(state.content) },
        onDone = { ok -> scope.launch { snackbar.showSnackbar(if (ok) pdfSaved else pdfFailed) } },
    )

    Scaffold(
        modifier = Modifier.testTag(CoverLetterEditorTestTags.SCREEN),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            CareerTopAppBar(
                title = stringResource(if (state.letterId == null) R.string.feature_coverletter_new else R.string.feature_coverletter_edit_title),
                onNavigateBack = back,
                actions = {
                    if (state.letterId != null) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(CareerIcons.Delete, contentDescription = stringResource(R.string.feature_coverletter_delete))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (state.isLoading) {
                LoadingState()
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    JobSection(
                        state = state,
                        onAction = onAction,
                        // Generating over existing text asks first.
                        onGenerate = { if (state.hasDraft) confirmReplace = true else onAction(CoverLetterEditorAction.Generate) },
                    )
                    if (state.isGenerating) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = Spacing.md)) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(Spacing.md))
                            Text(stringResource(R.string.feature_coverletter_generating), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (state.hasDraft || state.letterId != null) {
                        LetterSection(
                            state = state,
                            onAction = onAction,
                            onCopy = {
                                copyToClipboard(context, state.content)
                                onAction(CoverLetterEditorAction.Copied)
                            },
                            onExportPdf = {
                                exportPdf(listOf(state.input.companyName, state.input.positionTitle).filter { it.isNotBlank() }.joinToString(" - "))
                            },
                        )
                    }
                    Spacer(Modifier.height(Spacing.xxl))
                }
            }
        }
    }

    if (confirmReplace) {
        ConfirmationDialog(
            title = stringResource(R.string.feature_coverletter_replace_title),
            message = stringResource(R.string.feature_coverletter_replace_message),
            confirmLabel = stringResource(R.string.feature_coverletter_replace),
            onConfirm = {
                confirmReplace = false
                onAction(CoverLetterEditorAction.Generate)
            },
            onDismiss = { confirmReplace = false },
            icon = CareerIcons.Refresh,
        )
    }
    if (confirmDelete) {
        ConfirmationDialog(
            title = stringResource(R.string.feature_coverletter_delete_title),
            message = stringResource(R.string.feature_coverletter_delete_message),
            confirmLabel = stringResource(R.string.feature_coverletter_delete),
            onConfirm = {
                confirmDelete = false
                onAction(CoverLetterEditorAction.Delete)
            },
            onDismiss = { confirmDelete = false },
            isDestructive = true,
            icon = CareerIcons.Delete,
        )
    }
    if (confirmDiscard) {
        ConfirmationDialog(
            title = stringResource(R.string.feature_coverletter_discard_title),
            message = stringResource(R.string.feature_coverletter_discard_message),
            confirmLabel = stringResource(R.string.feature_coverletter_discard),
            onConfirm = {
                confirmDiscard = false
                onNavigateBack()
            },
            onDismiss = { confirmDiscard = false },
            isDestructive = true,
        )
    }
    state.failure?.let { failure ->
        ConfirmationDialog(
            title = stringResource(R.string.feature_coverletter_failed_title),
            message = when (failure) {
                is EditorFailure.Generation -> stringResource(failure.error.messageRes)
                EditorFailure.ResumeMissing -> stringResource(R.string.feature_coverletter_resume_missing)
                EditorFailure.SaveFailed -> stringResource(R.string.feature_coverletter_save_failed)
                EditorFailure.Unexpected -> stringResource(R.string.feature_coverletter_unexpected)
            },
            confirmLabel = stringResource(R.string.feature_coverletter_ok),
            onConfirm = { onAction(CoverLetterEditorAction.DismissFailure) },
            onDismiss = { onAction(CoverLetterEditorAction.DismissFailure) },
            icon = CareerIcons.Warning,
        )
    }
}

@Composable
private fun JobSection(state: CoverLetterEditorUiState, onAction: (CoverLetterEditorAction) -> Unit, onGenerate: () -> Unit) {
    val input = state.input
    Text(stringResource(R.string.feature_coverletter_job_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (state.resumes.isEmpty()) {
        CareerCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.feature_coverletter_need_cv), style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        Text(stringResource(R.string.feature_coverletter_based_on), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            state.resumes.forEach { resume ->
                FilterChip(
                    selected = resume.id == state.selectedResumeId,
                    onClick = { onAction(CoverLetterEditorAction.ResumeSelected(resume.id)) },
                    label = { Text(resume.title) },
                )
            }
        }
    }
    CareerTextField(
        value = input.companyName,
        onValueChange = { onAction(CoverLetterEditorAction.CompanyChanged(it)) },
        label = stringResource(R.string.feature_coverletter_company),
        leadingIcon = CareerIcons.Company,
        isError = CoverLetterField.CompanyName in state.errors,
        supportingText = state.errors[CoverLetterField.CompanyName]?.let { stringResource(it.messageRes) },
        keyboardOptions = sentences(),
        modifier = Modifier.testTag(CoverLetterEditorTestTags.COMPANY),
    )
    CareerTextField(
        value = input.positionTitle,
        onValueChange = { onAction(CoverLetterEditorAction.PositionChanged(it)) },
        label = stringResource(R.string.feature_coverletter_position),
        leadingIcon = CareerIcons.Jobs,
        isError = CoverLetterField.PositionTitle in state.errors,
        supportingText = state.errors[CoverLetterField.PositionTitle]?.let { stringResource(it.messageRes) },
        keyboardOptions = sentences(),
        modifier = Modifier.testTag(CoverLetterEditorTestTags.POSITION),
    )
    CareerTextField(
        value = input.jobDescription,
        onValueChange = { onAction(CoverLetterEditorAction.DescriptionChanged(it)) },
        label = stringResource(R.string.feature_coverletter_description),
        placeholder = stringResource(R.string.feature_coverletter_description_placeholder),
        isError = CoverLetterField.JobDescription in state.errors,
        supportingText = state.errors[CoverLetterField.JobDescription]?.let { stringResource(it.messageRes) },
        singleLine = false,
        minLines = 3,
        maxLines = 8,
        keyboardOptions = sentences(),
    )
    Text(stringResource(R.string.feature_coverletter_tone), style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        CoverLetterTone.entries.forEach { tone ->
            FilterChip(
                selected = tone == input.tone,
                onClick = { onAction(CoverLetterEditorAction.ToneSelected(tone)) },
                label = { Text(stringResource(tone.toneLabelRes)) },
                modifier = Modifier.testTag(CoverLetterEditorTestTags.tone(tone)),
            )
        }
    }
    Text(stringResource(input.tone.descriptionRes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    val generateLabel = stringResource(if (state.hasDraft) R.string.feature_coverletter_regenerate else R.string.feature_coverletter_generate)
    if (state.hasDraft) {
        SecondaryButton(
            text = generateLabel,
            onClick = onGenerate,
            leadingIcon = CareerIcons.Refresh,
            enabled = state.canGenerate,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(CoverLetterEditorTestTags.GENERATE),
        )
    } else {
        PrimaryButton(
            text = generateLabel,
            onClick = onGenerate,
            leadingIcon = CareerIcons.Ai,
            enabled = state.canGenerate,
            loading = state.isGenerating,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(CoverLetterEditorTestTags.GENERATE),
        )
    }
}

@Composable
private fun LetterSection(
    state: CoverLetterEditorUiState,
    onAction: (CoverLetterEditorAction) -> Unit,
    onCopy: () -> Unit,
    onExportPdf: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = Spacing.md)) {
        Text(stringResource(R.string.feature_coverletter_letter), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        state.source?.let { Pill(text = stringResource(it.labelRes), color = MaterialTheme.colorScheme.secondary, icon = CareerIcons.Ai) }
    }
    if (state.source == AnalysisSource.DemoAi) {
        Text(stringResource(UiR.string.core_ui_demo_ai_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    CareerTextField(
        value = state.content,
        onValueChange = { onAction(CoverLetterEditorAction.ContentChanged(it)) },
        label = stringResource(R.string.feature_coverletter_letter_label),
        isError = CoverLetterField.Content in state.errors,
        supportingText = state.errors[CoverLetterField.Content]?.let { stringResource(it.messageRes) }
            ?: stringResource(R.string.feature_coverletter_review_hint),
        singleLine = false,
        minLines = 12,
        keyboardOptions = sentences(),
        modifier = Modifier.testTag(CoverLetterEditorTestTags.CONTENT),
    )
    SecondaryButton(
        text = stringResource(UiR.string.core_ui_pdf_export),
        onClick = onExportPdf,
        leadingIcon = CareerIcons.Download,
        enabled = state.hasDraft,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(CoverLetterEditorTestTags.EXPORT),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        SecondaryButton(
            text = stringResource(R.string.feature_coverletter_copy),
            onClick = onCopy,
            leadingIcon = CareerIcons.Copy,
            enabled = state.hasDraft,
            modifier = Modifier.weight(1f),
        )
        PrimaryButton(
            text = stringResource(if (state.hasUnsavedChanges || state.letterId == null) R.string.feature_coverletter_save else R.string.feature_coverletter_saved_state),
            onClick = { onAction(CoverLetterEditorAction.Save) },
            leadingIcon = CareerIcons.Success,
            enabled = state.hasUnsavedChanges,
            loading = state.isSaving,
            modifier = Modifier
                .weight(1f)
                .testTag(CoverLetterEditorTestTags.SAVE),
        )
    }
}

private fun copyToClipboard(context: Context, text: String) {
    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Cover letter", text))
}

object CoverLetterEditorTestTags {
    const val SCREEN = "coverletter-editor:screen"
    const val COMPANY = "coverletter-editor:company"
    const val POSITION = "coverletter-editor:position"
    const val GENERATE = "coverletter-editor:generate"
    const val CONTENT = "coverletter-editor:content"
    const val SAVE = "coverletter-editor:save"
    const val EXPORT = "coverletter-editor:export"

    fun tone(tone: CoverLetterTone) = "coverletter-editor:tone:${tone.name}"
}
