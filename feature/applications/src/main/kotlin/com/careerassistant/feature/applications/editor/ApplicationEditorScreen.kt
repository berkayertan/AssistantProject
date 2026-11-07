package com.careerassistant.feature.applications.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerassistant.core.designsystem.component.CareerDateField
import com.careerassistant.core.designsystem.component.CareerTextField
import com.careerassistant.core.designsystem.component.CareerTopAppBar
import com.careerassistant.core.designsystem.component.ConfirmationDialog
import com.careerassistant.core.designsystem.component.EmptyState
import com.careerassistant.core.designsystem.component.LoadingState
import com.careerassistant.core.designsystem.component.PrimaryButton
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.CareerAssistantTheme
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.domain.model.ApplicationDetails
import com.careerassistant.core.domain.model.ApplicationField
import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.ui.color
import com.careerassistant.core.ui.labelRes
import com.careerassistant.core.ui.messageRes
import com.careerassistant.feature.applications.R
import com.careerassistant.core.designsystem.R as DesignR

@Composable
fun ApplicationEditorScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ApplicationEditorViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState) {
        if (uiState is ApplicationEditorUiState.Finished) onNavigateBack()
    }
    BackHandler(enabled = uiState is ApplicationEditorUiState.Editing) {
        viewModel.onAction(ApplicationEditorAction.Close)
    }
    ApplicationEditorContent(uiState = uiState, onAction = viewModel::onAction, onNavigateBack = onNavigateBack, modifier = modifier)
}

@Composable
internal fun ApplicationEditorContent(
    uiState: ApplicationEditorUiState,
    onAction: (ApplicationEditorAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val editing = uiState as? ApplicationEditorUiState.Editing
    val title = when {
        editing?.isNew == true -> stringResource(R.string.feature_applications_editor_add_title)
        else -> stringResource(R.string.feature_applications_editor_edit_title)
    }
    Scaffold(
        modifier = modifier.testTag(ApplicationEditorTestTags.SCREEN),
        topBar = {
            CareerTopAppBar(
                title = title,
                onNavigateBack = {
                    if (editing != null) onAction(ApplicationEditorAction.Close) else onNavigateBack()
                },
                actions = {
                    if (editing != null && !editing.isNew) {
                        IconButton(
                            onClick = { onAction(ApplicationEditorAction.RequestDelete) },
                            modifier = Modifier.testTag(ApplicationEditorTestTags.DELETE),
                        ) {
                            Icon(
                                imageVector = CareerIcons.Delete,
                                contentDescription = stringResource(R.string.feature_applications_delete),
                            )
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
                ApplicationEditorUiState.Loading, ApplicationEditorUiState.Finished -> LoadingState()
                ApplicationEditorUiState.NotFound -> EmptyState(
                    icon = CareerIcons.Applications,
                    title = stringResource(R.string.feature_applications_not_found_title),
                    message = stringResource(R.string.feature_applications_not_found_message),
                    modifier = Modifier.align(Alignment.Center),
                )
                is ApplicationEditorUiState.Editing -> EditorForm(state = uiState, onAction = onAction)
            }
        }
    }
    editing?.dialog?.let { dialog -> EditorDialogs(dialog, onAction) }
}

@Composable
private fun EditorForm(
    state: ApplicationEditorUiState.Editing,
    onAction: (ApplicationEditorAction) -> Unit,
) {
    val details = state.details
    val update = { new: ApplicationDetails -> onAction(ApplicationEditorAction.Update(new)) }
    fun errorFor(field: ApplicationField) = state.errors[field]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        CareerTextField(
            value = details.company,
            onValueChange = { update(details.copy(company = it)) },
            label = stringResource(R.string.feature_applications_field_company),
            leadingIcon = CareerIcons.Company,
            isError = errorFor(ApplicationField.Company) != null,
            supportingText = errorFor(ApplicationField.Company)?.let { stringResource(it.messageRes) },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            modifier = Modifier.testTag(ApplicationEditorTestTags.COMPANY),
        )
        CareerTextField(
            value = details.position,
            onValueChange = { update(details.copy(position = it)) },
            label = stringResource(R.string.feature_applications_field_position),
            leadingIcon = CareerIcons.Jobs,
            isError = errorFor(ApplicationField.Position) != null,
            supportingText = errorFor(ApplicationField.Position)?.let { stringResource(it.messageRes) },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            modifier = Modifier.testTag(ApplicationEditorTestTags.POSITION),
        )
        CareerTextField(
            value = details.location,
            onValueChange = { update(details.copy(location = it)) },
            label = stringResource(R.string.feature_applications_field_location),
            leadingIcon = CareerIcons.Location,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        )
        CareerTextField(
            value = details.jobUrl,
            onValueChange = { update(details.copy(jobUrl = it)) },
            label = stringResource(R.string.feature_applications_field_url),
            leadingIcon = CareerIcons.Link,
            isError = errorFor(ApplicationField.JobUrl) != null,
            supportingText = errorFor(ApplicationField.JobUrl)?.let { stringResource(it.messageRes) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
        )

        Spacer(Modifier.height(Spacing.xs))
        Text(text = stringResource(R.string.feature_applications_field_status), style = MaterialTheme.typography.titleSmall)
        StatusPicker(selected = details.status, onSelect = { update(details.copy(status = it)) })

        Spacer(Modifier.height(Spacing.xs))
        // Stacked rather than side by side: full dates don't fit half a phone screen.
        CareerDateField(
            value = details.appliedDate,
            onValueChange = { update(details.copy(appliedDate = it)) },
            label = stringResource(R.string.feature_applications_field_applied_date),
        )
        CareerDateField(
            value = details.interviewDate,
            onValueChange = { update(details.copy(interviewDate = it)) },
            label = stringResource(R.string.feature_applications_field_interview_date),
        )
        CareerTextField(
            value = details.notes,
            onValueChange = { update(details.copy(notes = it)) },
            label = stringResource(R.string.feature_applications_field_notes),
            placeholder = stringResource(R.string.feature_applications_field_notes_placeholder),
            singleLine = false,
            minLines = 4,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )

        state.failure?.let { failure ->
            Text(
                text = stringResource(
                    when (failure) {
                        EditorFailure.Save -> R.string.feature_applications_save_failed
                        EditorFailure.Delete -> R.string.feature_applications_delete_failed
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        PrimaryButton(
            text = stringResource(DesignR.string.core_designsystem_save),
            onClick = { onAction(ApplicationEditorAction.Save) },
            loading = state.isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(ApplicationEditorTestTags.SAVE),
        )
        Spacer(Modifier.height(Spacing.xl))
    }
}

@Composable
private fun StatusPicker(selected: ApplicationStatus, onSelect: (ApplicationStatus) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        ApplicationStatus.entries.forEach { status ->
            val color = status.color
            FilterChip(
                selected = status == selected,
                onClick = { onSelect(status) },
                label = { Text(stringResource(status.labelRes)) },
                shape = MaterialTheme.shapes.small,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = color.copy(alpha = 0.16f),
                    selectedLabelColor = color,
                ),
                modifier = Modifier.testTag(ApplicationEditorTestTags.status(status)),
            )
        }
    }
}

@Composable
private fun EditorDialogs(dialog: EditorDialog, onAction: (ApplicationEditorAction) -> Unit) {
    when (dialog) {
        EditorDialog.ConfirmDelete -> ConfirmationDialog(
            title = stringResource(R.string.feature_applications_delete_title),
            message = stringResource(R.string.feature_applications_delete_message),
            confirmLabel = stringResource(DesignR.string.core_designsystem_delete),
            onConfirm = { onAction(ApplicationEditorAction.ConfirmDelete) },
            onDismiss = { onAction(ApplicationEditorAction.DismissDialog) },
            isDestructive = true,
            icon = CareerIcons.Delete,
        )
        EditorDialog.ConfirmDiscard -> ConfirmationDialog(
            title = stringResource(R.string.feature_applications_discard_title),
            message = stringResource(R.string.feature_applications_discard_message),
            confirmLabel = stringResource(DesignR.string.core_designsystem_discard),
            onConfirm = { onAction(ApplicationEditorAction.ConfirmDiscard) },
            onDismiss = { onAction(ApplicationEditorAction.DismissDialog) },
            isDestructive = true,
        )
    }
}

object ApplicationEditorTestTags {
    const val SCREEN = "application-editor:screen"
    const val COMPANY = "application-editor:company"
    const val POSITION = "application-editor:position"
    const val SAVE = "application-editor:save"
    const val DELETE = "application-editor:delete"
    fun status(status: ApplicationStatus) = "application-editor:status:${status.name}"
}

@PreviewLightDark
@Composable
private fun ApplicationEditorPreview() {
    val details = ApplicationDetails(company = "Orbitly", position = "Senior Android Developer", status = ApplicationStatus.Interview)
    CareerAssistantTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            ApplicationEditorContent(
                uiState = ApplicationEditorUiState.Editing(isNew = false, details = details, original = details),
                onAction = {},
                onNavigateBack = {},
            )
        }
    }
}
