package com.careerassistant.feature.cv.list

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.CareerTopAppBar
import com.careerassistant.core.designsystem.component.EmptyState
import com.careerassistant.core.designsystem.component.ErrorState
import com.careerassistant.core.designsystem.component.IconBadge
import com.careerassistant.core.designsystem.component.LoadingState
import com.careerassistant.core.designsystem.component.Pill
import com.careerassistant.core.designsystem.component.PrimaryButton
import com.careerassistant.core.designsystem.component.SecondaryButton
import com.careerassistant.core.designsystem.component.TertiaryButton
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.CareerAssistantTheme
import com.careerassistant.core.designsystem.theme.ScoreTone
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.designsystem.theme.color
import com.careerassistant.core.designsystem.util.formatMediumDate
import com.careerassistant.core.domain.model.ResumeOverview
import com.careerassistant.feature.cv.R
import com.careerassistant.feature.cv.importing.ImportFailureDialog
import java.time.Instant
import java.time.ZoneId

@Composable
fun CvListScreen(
    onOpenResume: (Long) -> Unit,
    onPasteText: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CvListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val pickPdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.onAction(CvListAction.ImportPdf(uri.toString()))
    }
    val context = LocalContext.current
    val ocrNotice = stringResource(R.string.feature_cv_ocr_imported)
    LaunchedEffect(importState.importedResumeId) {
        importState.importedResumeId?.let { id ->
            if (importState.importedWithOcr) Toast.makeText(context, ocrNotice, Toast.LENGTH_LONG).show()
            viewModel.onAction(CvListAction.ResumeOpened)
            onOpenResume(id)
        }
    }
    CvListContent(
        uiState = uiState,
        importState = importState,
        onAction = viewModel::onAction,
        onImportPdf = { pickPdf.launch(arrayOf(PDF_MIME_TYPE)) },
        onPasteText = onPasteText,
        onOpenResume = onOpenResume,
        modifier = modifier,
    )
}

@Composable
internal fun CvListContent(
    uiState: CvListUiState,
    importState: ImportState,
    onAction: (CvListAction) -> Unit,
    onImportPdf: () -> Unit,
    onPasteText: () -> Unit,
    onOpenResume: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasResumes = uiState is CvListUiState.Success && uiState.resumes.isNotEmpty()
    Scaffold(
        modifier = modifier.testTag(CvTestTags.SCREEN),
        topBar = {
            CareerTopAppBar(
                title = stringResource(R.string.feature_cv_title),
                actions = {
                    if (hasResumes) {
                        IconButton(onClick = onPasteText) {
                            Icon(imageVector = CareerIcons.Paste, contentDescription = stringResource(R.string.feature_cv_paste_text))
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (hasResumes) {
                ExtendedFloatingActionButton(
                    text = { Text(stringResource(R.string.feature_cv_import_pdf)) },
                    icon = { Icon(imageVector = CareerIcons.Upload, contentDescription = null) },
                    onClick = onImportPdf,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag(CvTestTags.IMPORT),
                )
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (uiState) {
                CvListUiState.Loading -> LoadingState()
                CvListUiState.Error -> ErrorState(onRetry = { onAction(CvListAction.Retry) }, modifier = Modifier.align(Alignment.Center))
                is CvListUiState.Success ->
                    if (uiState.resumes.isEmpty()) {
                        NoCv(
                            onImportPdf = onImportPdf,
                            onPasteText = onPasteText,
                            onTrySample = { onAction(CvListAction.ImportSample) },
                            modifier = Modifier.align(Alignment.Center),
                        )
                    } else {
                        ResumeList(resumes = uiState.resumes, onOpenResume = onOpenResume)
                    }
            }
        }
    }
    if (importState.isImporting) ImportingDialog()
    importState.failure?.let { failure ->
        ImportFailureDialog(
            failure = failure,
            onDismiss = { onAction(CvListAction.DismissFailure) },
            onPasteInstead = {
                onAction(CvListAction.DismissFailure)
                onPasteText()
            },
        )
    }
}

@Composable
private fun ResumeList(resumes: List<ResumeOverview>, onOpenResume: (Long) -> Unit) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .testTag(CvTestTags.LIST),
        contentPadding = PaddingValues(start = Spacing.screenHorizontal, end = Spacing.screenHorizontal, top = Spacing.sm, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        items(resumes, key = { it.id }) { resume ->
            ResumeCard(resume = resume, onClick = { onOpenResume(resume.id) }, modifier = Modifier.animateItem())
        }
    }
}

@Composable
private fun ResumeCard(resume: ResumeOverview, onClick: () -> Unit, modifier: Modifier = Modifier) {
    CareerCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag(CvTestTags.card(resume.id)),
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = CareerIcons.Cv, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(text = resume.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = listOf(
                        resume.sourceFileName ?: stringResource(R.string.feature_cv_source_pasted),
                        stringResource(R.string.feature_cv_imported_on, formatMediumDate(resume.createdAt.toLocalDate())),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(Spacing.md))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            if (resume.isPrimary) {
                Pill(text = stringResource(R.string.feature_cv_primary), color = MaterialTheme.colorScheme.primary, icon = CareerIcons.Primary)
            }
            val score = resume.latestScore
            if (score == null) {
                Pill(text = stringResource(R.string.feature_cv_not_analyzed), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                val tone = ScoreTone.fromScore(score)
                Pill(text = stringResource(R.string.feature_cv_score_pill, score, stringResource(tone.labelRes)), color = tone.color)
            }
        }
    }
}

@Composable
private fun NoCv(
    onImportPdf: () -> Unit,
    onPasteText: () -> Unit,
    onTrySample: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.verticalScroll(rememberScrollState())) {
        EmptyState(
            icon = CareerIcons.Cv,
            title = stringResource(R.string.feature_cv_empty_title),
            message = stringResource(R.string.feature_cv_empty_message),
            action = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PrimaryButton(
                        text = stringResource(R.string.feature_cv_import_pdf),
                        onClick = onImportPdf,
                        leadingIcon = CareerIcons.Upload,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(CvTestTags.IMPORT_FIRST),
                    )
                    Spacer(Modifier.height(Spacing.md))
                    SecondaryButton(
                        text = stringResource(R.string.feature_cv_paste_text),
                        onClick = onPasteText,
                        leadingIcon = CareerIcons.Paste,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(Spacing.xs))
                    TertiaryButton(
                        text = stringResource(R.string.feature_cv_try_sample),
                        onClick = onTrySample,
                        modifier = Modifier.testTag(CvTestTags.TRY_SAMPLE),
                    )
                    Spacer(Modifier.height(Spacing.md))
                    Text(
                        text = stringResource(R.string.feature_cv_empty_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            },
        )
    }
}

/** Blocks the screen while a CV is being read; parsing a long PDF can take a moment. */
@Composable
private fun ImportingDialog() {
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(
                modifier = Modifier
                    .padding(Spacing.xxl)
                    .testTag(CvTestTags.IMPORTING),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator()
                Spacer(Modifier.height(Spacing.lg))
                Text(text = stringResource(R.string.feature_cv_reading), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(R.string.feature_cv_reading_detail),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

internal fun Instant.toLocalDate() = atZone(ZoneId.systemDefault()).toLocalDate()

private const val PDF_MIME_TYPE = "application/pdf"

object CvTestTags {
    const val SCREEN = "cv:screen"
    const val LIST = "cv:list"
    const val IMPORT = "cv:import"
    const val IMPORT_FIRST = "cv:import-first"
    const val TRY_SAMPLE = "cv:try-sample"
    const val IMPORTING = "cv:importing"
    fun card(id: Long) = "cv:card:$id"
}

@PreviewLightDark
@Composable
private fun CvListPreview() {
    CareerAssistantTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            CvListContent(
                uiState = CvListUiState.Success(
                    listOf(
                        ResumeOverview(1, "Deniz Kaya CV", "deniz-kaya-cv.pdf", true, Instant.EPOCH, Instant.EPOCH, 82),
                        ResumeOverview(2, "Backend CV", null, false, Instant.EPOCH, Instant.EPOCH, null),
                    ),
                ),
                importState = ImportState(),
                onAction = {},
                onImportPdf = {},
                onPasteText = {},
                onOpenResume = {},
            )
        }
    }
}
