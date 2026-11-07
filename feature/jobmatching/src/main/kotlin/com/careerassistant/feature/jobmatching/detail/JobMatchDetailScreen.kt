package com.careerassistant.feature.jobmatching.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerassistant.core.designsystem.component.CareerTopAppBar
import com.careerassistant.core.designsystem.component.ConfirmationDialog
import com.careerassistant.core.designsystem.component.EmptyState
import com.careerassistant.core.designsystem.component.LoadingState
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.feature.jobmatching.R
import com.careerassistant.feature.jobmatching.component.MatchNextSteps
import com.careerassistant.feature.jobmatching.component.jobMatchResultItems

@Composable
fun JobMatchDetailScreen(
    onNavigateBack: () -> Unit,
    onPracticeForMatch: (matchId: Long) -> Unit,
    onWriteCoverLetter: (matchId: Long) -> Unit,
    onTrackApplication: (matchId: Long) -> Unit,
    onOpenApplication: (applicationId: Long) -> Unit,
    viewModel: JobMatchDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isDeleted by viewModel.isDeleted.collectAsStateWithLifecycle()
    val deleteFailed by viewModel.deleteFailed.collectAsStateWithLifecycle()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isDeleted) { if (isDeleted) onNavigateBack() }

    Scaffold(
        modifier = Modifier.testTag(JobMatchDetailTestTags.SCREEN),
        topBar = {
            CareerTopAppBar(
                title = stringResource(R.string.feature_jobmatching_detail_title),
                onNavigateBack = onNavigateBack,
                actions = {
                    if (uiState is JobMatchDetailUiState.Success && !deleting) {
                        IconButton(onClick = { confirmDelete = true }, modifier = Modifier.testTag(JobMatchDetailTestTags.DELETE)) {
                            Icon(CareerIcons.Delete, contentDescription = stringResource(R.string.feature_jobmatching_delete))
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
            when (val state = uiState) {
                JobMatchDetailUiState.Loading -> LoadingState()
                // Briefly NotFound while a delete completes: don't flash the empty state.
                JobMatchDetailUiState.NotFound -> if (deleting) {
                    LoadingState()
                } else {
                    EmptyState(
                        icon = CareerIcons.MatchJob,
                        title = stringResource(R.string.feature_jobmatching_not_found_title),
                        message = stringResource(R.string.feature_jobmatching_not_found_message),
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                is JobMatchDetailUiState.Success -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                        .testTag(JobMatchDetailTestTags.RESULT),
                    contentPadding = PaddingValues(Spacing.screenHorizontal, Spacing.sm, Spacing.screenHorizontal, Spacing.xxxl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xxl),
                ) {
                    val matchId = state.match.id
                    jobMatchResultItems(
                        match = state.match,
                        resumeTitle = state.resumeTitle,
                        onPracticeInterview = { onPracticeForMatch(matchId) },
                        nextSteps = MatchNextSteps(
                            onWriteCoverLetter = { onWriteCoverLetter(matchId) },
                            trackedStatus = state.application?.details?.status,
                            onTrackApplication = {
                                val application = state.application
                                if (application != null) onOpenApplication(application.id) else onTrackApplication(matchId)
                            },
                        ),
                    )
                }
            }
        }
    }

    LaunchedEffect(deleteFailed) { if (deleteFailed) deleting = false }
    if (deleteFailed) {
        ConfirmationDialog(
            title = stringResource(R.string.feature_jobmatching_delete_failed),
            message = stringResource(R.string.feature_jobmatching_unexpected),
            confirmLabel = stringResource(R.string.feature_jobmatching_ok),
            onConfirm = viewModel::onDeleteFailureShown,
            onDismiss = viewModel::onDeleteFailureShown,
            icon = CareerIcons.Warning,
        )
    }
    if (confirmDelete) {
        ConfirmationDialog(
            title = stringResource(R.string.feature_jobmatching_delete_title),
            message = stringResource(R.string.feature_jobmatching_delete_message),
            confirmLabel = stringResource(R.string.feature_jobmatching_delete),
            onConfirm = {
                confirmDelete = false
                deleting = true
                viewModel.onDelete()
            },
            onDismiss = { confirmDelete = false },
            isDestructive = true,
            icon = CareerIcons.Delete,
        )
    }
}

object JobMatchDetailTestTags {
    const val SCREEN = "jobmatch-detail:screen"
    const val RESULT = "jobmatch-detail:result"
    const val DELETE = "jobmatch-detail:delete"
}
