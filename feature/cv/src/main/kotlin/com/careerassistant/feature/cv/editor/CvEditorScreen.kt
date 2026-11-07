package com.careerassistant.feature.cv.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerassistant.core.designsystem.component.CareerBottomSheet
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.CareerTextField
import com.careerassistant.core.designsystem.component.CareerTopAppBar
import com.careerassistant.core.designsystem.component.ConfirmationDialog
import com.careerassistant.core.designsystem.component.EmptyState
import com.careerassistant.core.designsystem.component.LoadingState
import com.careerassistant.core.designsystem.component.PrimaryButton
import com.careerassistant.core.designsystem.component.SectionHeader
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.domain.model.ResumeField
import com.careerassistant.core.ui.EducationCard
import com.careerassistant.core.ui.EducationFields
import com.careerassistant.core.ui.ExperienceCard
import com.careerassistant.core.ui.ExperienceFields
import com.careerassistant.core.ui.RemovableChips
import com.careerassistant.core.ui.SkillFields
import com.careerassistant.core.ui.messageRes
import com.careerassistant.core.ui.sentences
import com.careerassistant.core.ui.skillChips
import com.careerassistant.core.ui.words
import com.careerassistant.feature.cv.R
import com.careerassistant.core.designsystem.R as DesignR

@Composable
fun CvEditorScreen(
    onNavigateBack: () -> Unit,
    viewModel: CvEditorViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState) { if (uiState == CvEditorUiState.Finished) onNavigateBack() }
    BackHandler(enabled = uiState is CvEditorUiState.Editing) { viewModel.onAction(CvEditorAction.Close) }
    CvEditorContent(uiState, viewModel::onAction, onNavigateBack)
}

@Composable
internal fun CvEditorContent(
    uiState: CvEditorUiState,
    onAction: (CvEditorAction) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val editing = uiState as? CvEditorUiState.Editing
    Scaffold(
        modifier = Modifier.testTag(CvEditorTestTags.SCREEN),
        topBar = {
            CareerTopAppBar(
                title = stringResource(R.string.feature_cv_editor_title),
                onNavigateBack = { if (editing != null) onAction(CvEditorAction.Close) else onNavigateBack() },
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
                CvEditorUiState.Loading, CvEditorUiState.Finished -> LoadingState()
                CvEditorUiState.NotFound -> EmptyState(
                    icon = CareerIcons.Cv,
                    title = stringResource(R.string.feature_cv_not_found_title),
                    message = stringResource(R.string.feature_cv_not_found_message),
                    modifier = Modifier.align(Alignment.Center),
                )
                is CvEditorUiState.Editing -> EditorForm(uiState, onAction)
            }
        }
    }
    editing?.sheet?.let { EntrySheetContent(it, onAction) }
    if (editing?.confirmDiscard == true) {
        ConfirmationDialog(
            title = stringResource(R.string.feature_cv_discard_title),
            message = stringResource(R.string.feature_cv_discard_message),
            confirmLabel = stringResource(DesignR.string.core_designsystem_discard),
            onConfirm = { onAction(CvEditorAction.ConfirmDiscard) },
            onDismiss = { onAction(CvEditorAction.DismissDiscard) },
            isDestructive = true,
        )
    }
}

@Composable
private fun EditorForm(state: CvEditorUiState.Editing, onAction: (CvEditorAction) -> Unit) {
    val content = state.content
    val setContent = { new: com.careerassistant.core.domain.model.ResumeContent -> onAction(CvEditorAction.UpdateContent(new)) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        SectionHeader(title = stringResource(R.string.feature_cv_editor_details))
        CareerTextField(
            value = state.title,
            onValueChange = { onAction(CvEditorAction.UpdateTitle(it)) },
            label = stringResource(R.string.feature_cv_field_title),
            placeholder = stringResource(R.string.feature_cv_field_title_placeholder),
            isError = ResumeField.Title in state.errors,
            supportingText = state.errors[ResumeField.Title]?.let { stringResource(it.messageRes) },
            keyboardOptions = words(),
            modifier = Modifier.testTag(CvEditorTestTags.TITLE),
        )
        CareerTextField(
            value = content.fullName,
            onValueChange = { setContent(content.copy(fullName = it)) },
            label = stringResource(R.string.feature_cv_field_name),
            keyboardOptions = words(),
        )
        CareerTextField(
            value = content.email,
            onValueChange = { setContent(content.copy(email = it)) },
            label = stringResource(R.string.feature_cv_field_email),
            leadingIcon = CareerIcons.Email,
            isError = ResumeField.Email in state.errors,
            supportingText = state.errors[ResumeField.Email]?.let { stringResource(it.messageRes) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )
        CareerTextField(
            value = content.phone,
            onValueChange = { setContent(content.copy(phone = it)) },
            label = stringResource(R.string.feature_cv_field_phone),
            leadingIcon = CareerIcons.Phone,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
        )
        CareerTextField(
            value = content.summary,
            onValueChange = { setContent(content.copy(summary = it)) },
            label = stringResource(R.string.feature_cv_field_summary),
            singleLine = false,
            minLines = 4,
            keyboardOptions = sentences(),
        )

        EditorSection(stringResource(R.string.feature_cv_section_experience), onAdd = { onAction(CvEditorAction.OpenExperience(null)) }) {
            content.experiences.forEachIndexed { index, item ->
                ExperienceCard(experience = item, onClick = { onAction(CvEditorAction.OpenExperience(index)) })
            }
            if (content.experiences.isEmpty()) NoneYet()
        }
        EditorSection(stringResource(R.string.feature_cv_section_education), onAdd = { onAction(CvEditorAction.OpenEducation(null)) }) {
            content.education.forEachIndexed { index, item ->
                EducationCard(education = item, onClick = { onAction(CvEditorAction.OpenEducation(index)) })
            }
            if (content.education.isEmpty()) NoneYet()
        }
        EditorSection(stringResource(R.string.feature_cv_section_skills), onAdd = { onAction(CvEditorAction.OpenSkill) }) {
            if (content.skills.isEmpty()) {
                NoneYet()
            } else {
                RemovableChips(items = skillChips(content.skills), onRemove = { onAction(CvEditorAction.RemoveSkill(it)) })
            }
        }
        ListKind.entries.forEach { kind ->
            EditorSection(stringResource(kind.titleRes), onAdd = { onAction(CvEditorAction.OpenListItem(kind)) }) {
                val items = content.list(kind)
                if (items.isEmpty()) NoneYet()
                items.forEachIndexed { index, text ->
                    StringRow(text = text, onRemove = { onAction(CvEditorAction.RemoveListItem(kind, index)) })
                }
            }
        }

        if (state.saveFailed) {
            Text(
                stringResource(R.string.feature_cv_save_failed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Spacer(Modifier.height(Spacing.sm))
        PrimaryButton(
            text = stringResource(DesignR.string.core_designsystem_save),
            onClick = { onAction(CvEditorAction.Save) },
            loading = state.isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(CvEditorTestTags.SAVE),
        )
        Spacer(Modifier.height(Spacing.xl))
    }
}

@Composable
private fun EditorSection(title: String, onAdd: () -> Unit, content: @Composable () -> Unit) {
    Spacer(Modifier.height(Spacing.sm))
    SectionHeader(title = title, actionLabel = stringResource(DesignR.string.core_designsystem_add), onActionClick = onAdd)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) { content() }
}

@Composable
private fun StringRow(text: String, onRemove: () -> Unit) {
    CareerCard(modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = Spacing.lg, end = Spacing.xs, top = Spacing.xs, bottom = Spacing.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = onRemove) {
                Icon(CareerIcons.Close, contentDescription = stringResource(com.careerassistant.core.ui.R.string.core_ui_remove, text))
            }
        }
    }
}

@Composable
private fun NoneYet() {
    Text(stringResource(R.string.feature_cv_none_yet), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntrySheetContent(sheet: EntrySheet, onAction: (CvEditorAction) -> Unit) {
    val update = { new: EntrySheet -> onAction(CvEditorAction.UpdateSheet(new)) }
    val isExisting = (sheet is EntrySheet.ExperienceEntry && sheet.index != null) ||
        (sheet is EntrySheet.EducationEntry && sheet.index != null)
    CareerBottomSheet(
        onDismissRequest = { onAction(CvEditorAction.DismissSheet) },
        title = stringResource(sheet.titleRes),
        modifier = Modifier.testTag(CvEditorTestTags.SHEET),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            when (sheet) {
                is EntrySheet.ExperienceEntry -> ExperienceFields(sheet.value, sheet.errors) { update(sheet.copy(value = it)) }
                is EntrySheet.EducationEntry -> EducationFields(sheet.value, sheet.errors) { update(sheet.copy(value = it)) }
                is EntrySheet.SkillEntry -> SkillFields(sheet.value, sheet.errors) { update(sheet.copy(value = it)) }
                is EntrySheet.ListEntry -> CareerTextField(
                    value = sheet.value,
                    onValueChange = { update(sheet.copy(value = it)) },
                    label = stringResource(sheet.kind.fieldRes),
                    singleLine = sheet.kind == ListKind.Languages,
                    minLines = if (sheet.kind == ListKind.Projects) 3 else 1,
                    keyboardOptions = sentences(),
                )
            }
            Spacer(Modifier.height(Spacing.xs))
            PrimaryButton(
                text = stringResource(if (isExisting) DesignR.string.core_designsystem_save else DesignR.string.core_designsystem_add),
                onClick = { onAction(CvEditorAction.SaveSheet) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(CvEditorTestTags.SHEET_SAVE),
            )
            if (isExisting) {
                TextButton(onClick = { onAction(CvEditorAction.DeleteSheetEntry) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.feature_cv_delete_entry), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

private val ListKind.titleRes: Int
    get() = when (this) {
        ListKind.Projects -> R.string.feature_cv_section_projects
        ListKind.Certifications -> R.string.feature_cv_section_certifications
        ListKind.Languages -> R.string.feature_cv_section_languages
    }

private val ListKind.fieldRes: Int
    get() = when (this) {
        ListKind.Projects -> R.string.feature_cv_field_project
        ListKind.Certifications -> R.string.feature_cv_field_certification
        ListKind.Languages -> R.string.feature_cv_field_language
    }

private val EntrySheet.titleRes: Int
    get() = when (this) {
        is EntrySheet.ExperienceEntry -> if (index == null) R.string.feature_cv_add_experience else R.string.feature_cv_edit_experience
        is EntrySheet.EducationEntry -> if (index == null) R.string.feature_cv_add_education else R.string.feature_cv_edit_education
        is EntrySheet.SkillEntry -> R.string.feature_cv_add_skill
        is EntrySheet.ListEntry -> when (kind) {
            ListKind.Projects -> R.string.feature_cv_add_project
            ListKind.Certifications -> R.string.feature_cv_add_certification
            ListKind.Languages -> R.string.feature_cv_add_language
        }
    }

object CvEditorTestTags {
    const val SCREEN = "cv-editor:screen"
    const val TITLE = "cv-editor:title"
    const val SAVE = "cv-editor:save"
    const val SHEET = "cv-editor:sheet"
    const val SHEET_SAVE = "cv-editor:sheet-save"
}
