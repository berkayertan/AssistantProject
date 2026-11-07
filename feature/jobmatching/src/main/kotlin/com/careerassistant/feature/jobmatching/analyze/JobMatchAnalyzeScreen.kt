package com.careerassistant.feature.jobmatching.analyze

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.CareerTextField
import com.careerassistant.core.designsystem.component.CareerTopAppBar
import com.careerassistant.core.designsystem.component.ConfirmationDialog
import com.careerassistant.core.designsystem.component.LoadingState
import com.careerassistant.core.designsystem.component.PrimaryButton
import com.careerassistant.core.designsystem.component.SecondaryButton
import com.careerassistant.core.designsystem.component.TertiaryButton
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.CareerAssistantTheme
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.domain.model.FieldError
import com.careerassistant.core.domain.model.JobPostingField
import com.careerassistant.core.domain.model.JobPostingValidator
import com.careerassistant.core.ui.messageRes
import com.careerassistant.core.ui.sentences
import com.careerassistant.feature.jobmatching.R
import com.careerassistant.feature.jobmatching.component.jobMatchResultItems

@Composable
fun JobMatchAnalyzeScreen(
    onNavigateBack: () -> Unit,
    onOpenCv: () -> Unit,
    onPracticeInterview: () -> Unit,
    onSaved: (Long) -> Unit,
    viewModel: JobMatchAnalyzeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.savedMatchId) { state.savedMatchId?.let(onSaved) }
    JobMatchAnalyzeContent(
        state = state,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        onOpenCv = onOpenCv,
        onPracticeInterview = onPracticeInterview,
    )
}

@Composable
internal fun JobMatchAnalyzeContent(
    state: JobMatchAnalyzeUiState,
    onAction: (JobMatchAnalyzeAction) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenCv: () -> Unit,
    onPracticeInterview: () -> Unit,
) {
    val showingResult = state.stage is AnalyzeStage.Result
    // From a result, back returns to the posting instead of discarding everything.
    BackHandler(enabled = showingResult) { onAction(JobMatchAnalyzeAction.BackToEditing) }

    Scaffold(
        modifier = Modifier.testTag(JobMatchAnalyzeTestTags.SCREEN),
        topBar = {
            CareerTopAppBar(
                title = stringResource(if (showingResult) R.string.feature_jobmatching_result_title else R.string.feature_jobmatching_new_title),
                onNavigateBack = if (showingResult) ({ onAction(JobMatchAnalyzeAction.BackToEditing) }) else onNavigateBack,
            )
        },
        bottomBar = {
            (state.stage as? AnalyzeStage.Result)?.let { ResultActions(it, onAction) }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedContent(
                targetState = state.stage,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                contentKey = { it::class },
                label = "analyzeStage",
            ) { stage ->
                when (stage) {
                    AnalyzeStage.Editing -> when (state.resumes) {
                        null -> LoadingState()
                        else -> PostingForm(state, onAction, onOpenCv)
                    }
                    AnalyzeStage.Analyzing -> Analyzing(state.selectedResumeTitle)
                    is AnalyzeStage.Result -> LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                            .testTag(JobMatchAnalyzeTestTags.RESULT),
                        contentPadding = PaddingValues(Spacing.screenHorizontal, Spacing.sm, Spacing.screenHorizontal, Spacing.xxl),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xxl),
                    ) {
                        jobMatchResultItems(stage.match, state.selectedResumeTitle, onPracticeInterview)
                    }
                }
            }
        }
    }

    state.failure?.let { failure ->
        ConfirmationDialog(
            title = stringResource(
                if (failure == AnalyzeFailure.SaveFailed) R.string.feature_jobmatching_save_failed_title else R.string.feature_jobmatching_failed_title,
            ),
            message = when (failure) {
                is AnalyzeFailure.Ai -> stringResource(failure.error.messageRes)
                AnalyzeFailure.ResumeMissing -> stringResource(R.string.feature_jobmatching_resume_missing)
                AnalyzeFailure.SaveFailed -> stringResource(R.string.feature_jobmatching_save_failed)
                AnalyzeFailure.Unexpected -> stringResource(R.string.feature_jobmatching_unexpected)
            },
            confirmLabel = stringResource(R.string.feature_jobmatching_try_again),
            onConfirm = {
                onAction(JobMatchAnalyzeAction.DismissFailure)
                when (failure) {
                    is AnalyzeFailure.Ai -> onAction(JobMatchAnalyzeAction.Analyze)
                    AnalyzeFailure.SaveFailed -> onAction(JobMatchAnalyzeAction.Save)
                    AnalyzeFailure.ResumeMissing -> Unit
                    AnalyzeFailure.Unexpected -> onAction(JobMatchAnalyzeAction.Analyze)
                }
            },
            onDismiss = { onAction(JobMatchAnalyzeAction.DismissFailure) },
            icon = CareerIcons.Warning,
        )
    }
}

@Composable
private fun PostingForm(state: JobMatchAnalyzeUiState, onAction: (JobMatchAnalyzeAction) -> Unit, onOpenCv: () -> Unit) {
    val form = state.form
    Column(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm)
            .testTag(JobMatchAnalyzeTestTags.FORM),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Text(
            text = stringResource(R.string.feature_jobmatching_new_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ResumePicker(state, onAction, onOpenCv)
        CareerTextField(
            value = form.description,
            onValueChange = { onAction(JobMatchAnalyzeAction.DescriptionChanged(it)) },
            label = stringResource(R.string.feature_jobmatching_field_description),
            placeholder = stringResource(R.string.feature_jobmatching_field_description_placeholder),
            supportingText = state.errors[JobPostingField.Description]?.let { descriptionError(it) }
                ?: form.description.trim().length.let { pluralStringResource(R.plurals.feature_jobmatching_characters, it, it) },
            isError = JobPostingField.Description in state.errors,
            singleLine = false,
            minLines = 8,
            maxLines = 16,
            keyboardOptions = sentences(),
            modifier = Modifier.testTag(JobMatchAnalyzeTestTags.DESCRIPTION),
        )
        TertiaryButton(
            text = stringResource(R.string.feature_jobmatching_use_sample),
            onClick = { onAction(JobMatchAnalyzeAction.UseSample) },
            modifier = Modifier.testTag(JobMatchAnalyzeTestTags.USE_SAMPLE),
        )
        Text(
            text = stringResource(R.string.feature_jobmatching_optional_details),
            style = MaterialTheme.typography.titleSmall,
        )
        CareerTextField(
            value = form.title,
            onValueChange = { onAction(JobMatchAnalyzeAction.TitleChanged(it)) },
            label = stringResource(R.string.feature_jobmatching_field_title),
            leadingIcon = CareerIcons.Jobs,
            keyboardOptions = sentences(),
            modifier = Modifier.testTag(JobMatchAnalyzeTestTags.TITLE),
        )
        CareerTextField(
            value = form.company,
            onValueChange = { onAction(JobMatchAnalyzeAction.CompanyChanged(it)) },
            label = stringResource(R.string.feature_jobmatching_field_company),
            leadingIcon = CareerIcons.Company,
            keyboardOptions = sentences(),
        )
        CareerTextField(
            value = form.location,
            onValueChange = { onAction(JobMatchAnalyzeAction.LocationChanged(it)) },
            label = stringResource(R.string.feature_jobmatching_field_location),
            leadingIcon = CareerIcons.Location,
            keyboardOptions = sentences(),
        )
        CareerTextField(
            value = form.sourceUrl,
            onValueChange = { onAction(JobMatchAnalyzeAction.SourceUrlChanged(it)) },
            label = stringResource(R.string.feature_jobmatching_field_link),
            leadingIcon = CareerIcons.Link,
            isError = JobPostingField.SourceUrl in state.errors,
            supportingText = state.errors[JobPostingField.SourceUrl]?.let { stringResource(it.messageRes) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        )
        Text(
            text = stringResource(R.string.feature_jobmatching_privacy),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PrimaryButton(
            text = stringResource(R.string.feature_jobmatching_analyze),
            onClick = { onAction(JobMatchAnalyzeAction.Analyze) },
            leadingIcon = CareerIcons.Ai,
            enabled = state.canAnalyze,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = Spacing.xxl)
                .testTag(JobMatchAnalyzeTestTags.ANALYZE),
        )
    }
}

@Composable
private fun ResumePicker(state: JobMatchAnalyzeUiState, onAction: (JobMatchAnalyzeAction) -> Unit, onOpenCv: () -> Unit) {
    val resumes = state.resumes.orEmpty()
    if (resumes.isEmpty()) {
        CareerCard(Modifier.fillMaxWidth().testTag(JobMatchAnalyzeTestTags.NO_CV)) {
            Text(stringResource(R.string.feature_jobmatching_need_cv), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(Spacing.md))
            SecondaryButton(
                text = stringResource(R.string.feature_jobmatching_go_to_cv),
                onClick = onOpenCv,
                leadingIcon = CareerIcons.Cv,
            )
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(stringResource(R.string.feature_jobmatching_compare_with), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            resumes.forEach { resume ->
                FilterChip(
                    selected = resume.id == state.selectedResumeId,
                    onClick = { onAction(JobMatchAnalyzeAction.ResumeSelected(resume.id)) },
                    label = { Text(resume.title) },
                    leadingIcon = if (resume.isPrimary) {
                        { Icon(CareerIcons.Primary, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

@Composable
private fun Analyzing(resumeTitle: String?) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .padding(Spacing.xxl)
                .testTag(JobMatchAnalyzeTestTags.ANALYZING),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator()
            Spacer(Modifier.height(Spacing.lg))
            Text(
                stringResource(R.string.feature_jobmatching_analyzing),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            resumeTitle?.let {
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    stringResource(R.string.feature_jobmatching_analyzing_with, it),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ResultActions(result: AnalyzeStage.Result, onAction: (JobMatchAnalyzeAction) -> Unit) {
    Surface(tonalElevation = 3.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            SecondaryButton(
                text = stringResource(R.string.feature_jobmatching_edit_posting),
                onClick = { onAction(JobMatchAnalyzeAction.BackToEditing) },
                enabled = !result.isSaving,
                modifier = Modifier.weight(1f),
            )
            PrimaryButton(
                text = stringResource(R.string.feature_jobmatching_save),
                onClick = { onAction(JobMatchAnalyzeAction.Save) },
                leadingIcon = CareerIcons.Success,
                loading = result.isSaving,
                modifier = Modifier
                    .weight(1f)
                    .testTag(JobMatchAnalyzeTestTags.SAVE),
            )
        }
    }
}

@Composable
private fun descriptionError(error: FieldError): String = when (error) {
    FieldError.TooShort -> JobPostingValidator.MIN_DESCRIPTION_LENGTH.let { pluralStringResource(R.plurals.feature_jobmatching_description_too_short, it, it) }
    FieldError.TooLong -> JobPostingValidator.MAX_DESCRIPTION_LENGTH.let { pluralStringResource(R.plurals.feature_jobmatching_description_too_long, it, it) }
    else -> stringResource(error.messageRes)
}

object JobMatchAnalyzeTestTags {
    const val SCREEN = "jobmatch-analyze:screen"
    const val FORM = "jobmatch-analyze:form"
    const val NO_CV = "jobmatch-analyze:no-cv"
    const val DESCRIPTION = "jobmatch-analyze:description"
    const val TITLE = "jobmatch-analyze:title"
    const val USE_SAMPLE = "jobmatch-analyze:use-sample"
    const val ANALYZE = "jobmatch-analyze:analyze"
    const val ANALYZING = "jobmatch-analyze:analyzing"
    const val RESULT = "jobmatch-analyze:result"
    const val SAVE = "jobmatch-analyze:save"
}

@PreviewLightDark
@Composable
private fun JobMatchAnalyzePreview() {
    CareerAssistantTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            JobMatchAnalyzeContent(
                state = JobMatchAnalyzeUiState(resumes = emptyList()),
                onAction = {},
                onNavigateBack = {},
                onOpenCv = {},
                onPracticeInterview = {},
            )
        }
    }
}
