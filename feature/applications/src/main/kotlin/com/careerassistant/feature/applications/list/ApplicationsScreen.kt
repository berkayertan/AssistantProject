package com.careerassistant.feature.applications.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerassistant.core.designsystem.component.CareerTextField
import com.careerassistant.core.designsystem.component.CareerTopAppBar
import com.careerassistant.core.designsystem.component.EmptyState
import com.careerassistant.core.designsystem.component.ErrorState
import com.careerassistant.core.designsystem.component.LoadingState
import com.careerassistant.core.designsystem.component.PrimaryButton
import com.careerassistant.core.designsystem.component.SecondaryButton
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.CareerAssistantTheme
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.domain.model.ApplicationDetails
import com.careerassistant.core.domain.model.ApplicationFilter
import com.careerassistant.core.domain.model.ApplicationStats
import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.domain.model.JobApplication
import com.careerassistant.feature.applications.R
import com.careerassistant.feature.applications.component.ApplicationCard
import com.careerassistant.feature.applications.component.NextInterviewCard
import com.careerassistant.feature.applications.component.StatusFilterRow
import com.careerassistant.feature.applications.component.TrackerSummaryCard
import java.time.Instant
import java.time.LocalDate
import com.careerassistant.core.designsystem.R as DesignR

@Composable
fun ApplicationsScreen(
    onAddApplication: () -> Unit,
    onOpenApplication: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ApplicationsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    ApplicationsContent(
        uiState = uiState,
        filter = filter,
        onAction = viewModel::onAction,
        onAddApplication = onAddApplication,
        onOpenApplication = onOpenApplication,
        modifier = modifier,
    )
}

@Composable
internal fun ApplicationsContent(
    uiState: ApplicationsUiState,
    filter: ApplicationFilter,
    onAction: (ApplicationsAction) -> Unit,
    onAddApplication: () -> Unit,
    onOpenApplication: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    Scaffold(
        modifier = modifier.testTag(ApplicationsTestTags.SCREEN),
        topBar = { CareerTopAppBar(title = stringResource(R.string.feature_applications_title)) },
        floatingActionButton = {
            if (uiState is ApplicationsUiState.Success && uiState.hasAnyApplications) {
                ExtendedFloatingActionButton(
                    text = { Text(stringResource(R.string.feature_applications_add)) },
                    icon = { Icon(imageVector = CareerIcons.Add, contentDescription = null) },
                    expanded = fabExpanded,
                    onClick = onAddApplication,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag(ApplicationsTestTags.ADD),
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
                ApplicationsUiState.Loading -> LoadingState()
                ApplicationsUiState.Error -> ErrorState(
                    onRetry = { onAction(ApplicationsAction.Retry) },
                    modifier = Modifier.align(Alignment.Center),
                )
                is ApplicationsUiState.Success ->
                    if (uiState.hasAnyApplications) {
                        TrackerList(uiState, filter, listState, onAction, onOpenApplication)
                    } else {
                        NoApplications(onAddApplication, Modifier.align(Alignment.Center))
                    }
            }
        }
    }
}

@Composable
private fun TrackerList(
    state: ApplicationsUiState.Success,
    filter: ApplicationFilter,
    listState: LazyListState,
    onAction: (ApplicationsAction) -> Unit,
    onOpenApplication: (Long) -> Unit,
) {
    val horizontal = Spacing.screenHorizontal
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .testTag(ApplicationsTestTags.LIST),
        contentPadding = PaddingValues(top = Spacing.sm, bottom = FabClearance),
    ) {
        item(key = "summary") {
            TrackerSummaryCard(stats = state.stats, modifier = Modifier.padding(horizontal = horizontal))
        }
        val next = state.nextInterview
        if (next != null && !filter.isActive) {
            item(key = "next") {
                NextInterviewCard(
                    application = next,
                    today = state.today,
                    onClick = { onOpenApplication(next.id) },
                    modifier = Modifier.padding(start = horizontal, end = horizontal, top = Spacing.md),
                )
            }
        }
        item(key = "search") {
            SearchField(
                query = filter.query,
                onQueryChange = { onAction(ApplicationsAction.QueryChanged(it)) },
                modifier = Modifier.padding(start = horizontal, end = horizontal, top = Spacing.xl),
            )
        }
        item(key = "filters") {
            StatusFilterRow(
                selected = filter.status,
                stats = state.stats,
                onSelect = { onAction(ApplicationsAction.StatusSelected(it)) },
                contentPadding = PaddingValues(horizontal = horizontal),
                modifier = Modifier.padding(top = Spacing.md, bottom = Spacing.sm),
            )
        }
        if (state.applications.isEmpty()) {
            item(key = "no-results") {
                EmptyState(
                    icon = CareerIcons.Search,
                    title = stringResource(R.string.feature_applications_no_results_title),
                    message = stringResource(R.string.feature_applications_no_results_message),
                    action = {
                        SecondaryButton(
                            text = stringResource(R.string.feature_applications_clear_filters),
                            onClick = { onAction(ApplicationsAction.ClearFilters) },
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        items(state.applications, key = { it.id }) { application ->
            ApplicationCard(
                application = application,
                today = state.today,
                onClick = { onOpenApplication(application.id) },
                modifier = Modifier
                    .animateItem()
                    .padding(horizontal = horizontal, vertical = Spacing.xs + Spacing.xxs),
            )
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val focusManager = LocalFocusManager.current
    CareerTextField(
        value = query,
        onValueChange = onQueryChange,
        label = stringResource(R.string.feature_applications_search),
        leadingIcon = CareerIcons.Search,
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = CareerIcons.Close,
                        contentDescription = stringResource(DesignR.string.core_designsystem_clear_search),
                    )
                }
            }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        modifier = modifier.testTag(ApplicationsTestTags.SEARCH),
    )
}

@Composable
private fun NoApplications(onAddApplication: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier = modifier.verticalScroll(rememberScrollState())) {
        EmptyState(
            icon = CareerIcons.Applications,
            title = stringResource(R.string.feature_applications_empty_title),
            message = stringResource(R.string.feature_applications_empty_message),
            action = {
                PrimaryButton(
                    text = stringResource(R.string.feature_applications_add_first),
                    onClick = onAddApplication,
                    leadingIcon = CareerIcons.Add,
                    modifier = Modifier.testTag(ApplicationsTestTags.ADD_FIRST),
                )
            },
        )
    }
}

private val FabClearance = 96.dp

object ApplicationsTestTags {
    const val SCREEN = "applications:screen"
    const val LIST = "applications:list"
    const val SEARCH = "applications:search"
    const val ADD = "applications:add"
    const val ADD_FIRST = "applications:add-first"
    fun card(id: Long) = "applications:card:$id"
    fun filter(status: ApplicationStatus?) = "applications:filter:${status?.name ?: "all"}"
}

@PreviewLightDark
@Composable
private fun ApplicationsPreview() {
    val today = LocalDate.of(2026, 11, 5)
    val apps = listOf(
        JobApplication(
            id = 1,
            details = ApplicationDetails(
                company = "Orbitly",
                position = "Senior Android Developer",
                location = "Remote · EU",
                status = ApplicationStatus.Interview,
                appliedDate = today.minusDays(20),
                interviewDate = today.plusDays(3),
            ),
            createdAt = Instant.EPOCH,
            updatedAt = Instant.EPOCH,
        ),
        JobApplication(
            id = 2,
            details = ApplicationDetails(
                company = "Cobalt Bank",
                position = "Android Engineer",
                location = "Istanbul",
                status = ApplicationStatus.Applied,
                appliedDate = today.minusDays(4),
            ),
            createdAt = Instant.EPOCH,
            updatedAt = Instant.EPOCH,
        ),
    )
    CareerAssistantTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            ApplicationsContent(
                uiState = ApplicationsUiState.Success(
                    stats = ApplicationStats(
                        mapOf(ApplicationStatus.Interview to 1, ApplicationStatus.Applied to 1),
                        addedThisWeek = 1,
                    ),
                    nextInterview = apps.first(),
                    applications = apps,
                    hasAnyApplications = true,
                    today = today,
                ),
                filter = ApplicationFilter(),
                onAction = {},
                onAddApplication = {},
                onOpenApplication = {},
            )
        }
    }
}
