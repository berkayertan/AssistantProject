package com.careerassistant.feature.interview.session

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.CareerTextField
import com.careerassistant.core.designsystem.component.CareerTopAppBar
import com.careerassistant.core.designsystem.component.ConfirmationDialog
import com.careerassistant.core.designsystem.component.EmptyState
import com.careerassistant.core.designsystem.component.LoadingState
import com.careerassistant.core.designsystem.component.PrimaryButton
import com.careerassistant.core.designsystem.component.ScoreRing
import com.careerassistant.core.designsystem.component.SecondaryButton
import com.careerassistant.core.designsystem.component.TertiaryButton
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.CareerTheme
import com.careerassistant.core.designsystem.theme.ScoreTone
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.designsystem.theme.color
import com.careerassistant.core.domain.model.InterviewMessage
import com.careerassistant.core.domain.model.InterviewRole
import com.careerassistant.core.domain.model.InterviewSession
import com.careerassistant.core.domain.usecase.SubmitInterviewAnswerUseCase
import com.careerassistant.core.ui.messageRes
import com.careerassistant.core.ui.sentences
import com.careerassistant.feature.interview.R
import com.careerassistant.feature.interview.home.jobLabel
import com.careerassistant.feature.interview.labelRes

@Composable
fun InterviewSessionScreen(
    onNavigateBack: () -> Unit,
    onOpenSession: (Long) -> Unit,
    viewModel: InterviewSessionViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navigation by viewModel.navigation.collectAsStateWithLifecycle()
    LaunchedEffect(navigation) {
        when (val target = navigation) {
            null -> Unit
            InterviewSessionViewModel.CLOSE -> onNavigateBack()
            else -> onOpenSession(target)
        }
    }
    InterviewSessionContent(state, viewModel::onAction, onNavigateBack, isClosing = navigation != null)
}

@Composable
internal fun InterviewSessionContent(
    state: InterviewSessionUiState,
    onAction: (InterviewSessionAction) -> Unit,
    onNavigateBack: () -> Unit,
    isClosing: Boolean = false,
) {
    var confirmFinish by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val active = state as? InterviewSessionUiState.Active

    Scaffold(
        modifier = Modifier.testTag(InterviewSessionTestTags.SCREEN),
        topBar = {
            CareerTopAppBar(
                title = active?.session?.let {
                    stringResource(R.string.feature_interview_session_title, stringResource(it.type.labelRes), stringResource(it.difficulty.labelRes))
                } ?: stringResource(R.string.feature_interview_title),
                onNavigateBack = onNavigateBack,
                actions = {
                    if (active != null && !active.session.isComplete) {
                        TextButton(onClick = { confirmFinish = true }, enabled = active.busy == null) {
                            Text(stringResource(R.string.feature_interview_end))
                        }
                    }
                    if (active != null && active.session.isComplete) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(CareerIcons.Delete, contentDescription = stringResource(R.string.feature_interview_delete))
                        }
                    }
                },
            )
        },
        bottomBar = { if (active != null && !isClosing) BottomBar(active, onAction) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when {
                isClosing || state == InterviewSessionUiState.Loading -> LoadingState()
                state == InterviewSessionUiState.NotFound -> EmptyState(
                    icon = CareerIcons.Interview,
                    title = stringResource(R.string.feature_interview_not_found),
                    message = stringResource(R.string.feature_interview_not_found_message),
                    modifier = Modifier.align(Alignment.Center),
                )
                active != null -> Conversation(active, onAction, onNavigateBack)
            }
        }
    }

    if (confirmFinish) {
        ConfirmationDialog(
            title = stringResource(R.string.feature_interview_end_title),
            message = stringResource(R.string.feature_interview_end_message),
            confirmLabel = stringResource(R.string.feature_interview_end),
            onConfirm = {
                confirmFinish = false
                onAction(InterviewSessionAction.Finish)
            },
            onDismiss = { confirmFinish = false },
            icon = CareerIcons.Stop,
        )
    }
    if (confirmDelete) {
        ConfirmationDialog(
            title = stringResource(R.string.feature_interview_delete_title),
            message = stringResource(R.string.feature_interview_delete_message),
            confirmLabel = stringResource(R.string.feature_interview_delete),
            onConfirm = {
                confirmDelete = false
                onAction(InterviewSessionAction.Delete)
            },
            onDismiss = { confirmDelete = false },
            isDestructive = true,
            icon = CareerIcons.Delete,
        )
    }
}

@Composable
private fun Conversation(state: InterviewSessionUiState.Active, onAction: (InterviewSessionAction) -> Unit, onNavigateBack: () -> Unit) {
    val session = state.session
    val listState = rememberLazyListState()
    val itemCount = session.messages.size + (if (state.busy != null) 1 else 0) + (if (session.isComplete) 1 else 0)
    LaunchedEffect(itemCount) { if (itemCount > 0) listState.animateScrollToItem(itemCount - 1) }

    // Question numbers by message position, computed up front: lazy items compose out of order.
    val questionNumbers = session.messages.runningFold(0) { count, message ->
        if (message.role == InterviewRole.Question) count + 1 else count
    }.drop(1)
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .testTag(InterviewSessionTestTags.CONVERSATION),
        contentPadding = PaddingValues(Spacing.screenHorizontal, Spacing.sm, Spacing.screenHorizontal, Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        session.job?.let { job ->
            item(key = "job") {
                Text(
                    stringResource(R.string.feature_interview_session_job, jobLabel(job.title, job.company)),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
        itemsIndexed(session.messages, key = { _, message -> message.id }) { index, message ->
            when (message.role) {
                InterviewRole.Question -> QuestionBubble(message, questionNumbers[index])
                InterviewRole.Answer -> AnswerBubble(message)
                InterviewRole.Feedback -> FeedbackCard(message)
            }
        }
        state.busy?.let { busy ->
            item(key = "busy") { BusyRow(busy, session) }
        }
        if (session.isComplete) {
            item(key = "summary") { SummaryCard(session, state.busy != null, onAction, onNavigateBack) }
        }
    }
}

@Composable
private fun QuestionBubble(message: InterviewMessage, number: Int) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.tertiaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(CareerIcons.Interview, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(Spacing.sm))
        Column(
            Modifier
                .weight(1f, fill = false)
                .clip(BubbleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(Spacing.md),
        ) {
            Text(
                stringResource(R.string.feature_interview_question_number, number, InterviewSession.QUESTIONS_PER_SESSION),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.tertiary,
            )
            Spacer(Modifier.height(Spacing.xxs))
            Text(message.content, style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.width(Spacing.xxl))
    }
}

@Composable
private fun AnswerBubble(message: InterviewMessage) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Spacer(Modifier.width(Spacing.xxxl))
        Text(
            text = message.content,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier
                .clip(BubbleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(Spacing.md),
        )
    }
}

@Composable
private fun FeedbackCard(message: InterviewMessage) {
    var showAnswer by rememberSaveable(message.id) { mutableStateOf(false) }
    val score = message.score ?: 0
    val tone = ScoreTone.fromScore(score)
    CareerCard(
        Modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag(InterviewSessionTestTags.FEEDBACK),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScoreRing(score = score, size = 48.dp, strokeWidth = 5.dp, numberStyle = MaterialTheme.typography.titleSmall, showOutOf = false)
            Spacer(Modifier.width(Spacing.md))
            Column {
                Text(stringResource(R.string.feature_interview_feedback), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(tone.labelRes), style = MaterialTheme.typography.labelLarge, color = tone.color)
            }
        }
        if (message.strengths.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.md))
            FeedbackList(stringResource(R.string.feature_interview_strengths), message.strengths, CareerIcons.Success, CareerTheme.extendedColors.success)
        }
        if (message.weaknesses.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.md))
            FeedbackList(stringResource(R.string.feature_interview_weaknesses), message.weaknesses, CareerIcons.Tip, CareerTheme.extendedColors.warning)
        }
        message.improvedAnswer?.takeIf { it.isNotBlank() }?.let { improved ->
            TertiaryButton(
                text = stringResource(if (showAnswer) R.string.feature_interview_hide_better else R.string.feature_interview_show_better),
                onClick = { showAnswer = !showAnswer },
            )
            if (showAnswer) {
                Text(
                    improved,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(Spacing.md),
                )
            }
        }
    }
}

@Composable
private fun FeedbackList(title: String, items: List<String>, icon: ImageVector, tint: Color) {
    Text(title, style = MaterialTheme.typography.labelLarge)
    Spacer(Modifier.height(Spacing.xs))
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        items.forEach { text ->
            Row(verticalAlignment = Alignment.Top) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                Spacer(Modifier.width(Spacing.sm))
                Text(text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BusyRow(busy: SessionBusy, session: InterviewSession) {
    val text = when (busy) {
        SessionBusy.Evaluating ->
            if (session.messages.lastOrNull()?.role == InterviewRole.Feedback) R.string.feature_interview_asking else R.string.feature_interview_evaluating
        SessionBusy.Asking -> R.string.feature_interview_asking
        SessionBusy.Finishing -> R.string.feature_interview_finishing
        SessionBusy.Starting -> R.string.feature_interview_starting
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.testTag(InterviewSessionTestTags.BUSY)) {
        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(Spacing.md))
        Text(stringResource(text), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SummaryCard(session: InterviewSession, busy: Boolean, onAction: (InterviewSessionAction) -> Unit, onNavigateBack: () -> Unit) {
    CareerCard(Modifier.fillMaxWidth().testTag(InterviewSessionTestTags.SUMMARY)) {
        Text(stringResource(R.string.feature_interview_complete), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(Spacing.md))
        val score = session.overallScore
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (score != null) {
                ScoreRing(score = score)
                Spacer(Modifier.width(Spacing.lg))
            }
            Text(
                if (score != null) {
                    pluralStringResource(R.plurals.feature_interview_summary, session.answeredCount, session.answeredCount, score)
                } else {
                    stringResource(R.string.feature_interview_summary_none)
                },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(Spacing.sm))
        Text(
            stringResource(R.string.feature_interview_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.lg))
        PrimaryButton(
            text = stringResource(R.string.feature_interview_again),
            onClick = { onAction(InterviewSessionAction.PracticeAgain) },
            leadingIcon = CareerIcons.Refresh,
            loading = busy,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(Spacing.sm))
        SecondaryButton(
            text = stringResource(R.string.feature_interview_back_to_practice),
            onClick = onNavigateBack,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun BottomBar(state: InterviewSessionUiState.Active, onAction: (InterviewSessionAction) -> Unit) {
    val session = state.session
    val error = state.error
    if (session.isComplete && error == null) return
    Surface(tonalElevation = 3.dp) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm),
        ) {
            if (error != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(CareerIcons.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(Spacing.sm))
                    Text(errorText(error), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                    when (error) {
                        is SessionError.NextQuestion -> TextButton(onClick = { onAction(InterviewSessionAction.RetryNextQuestion) }) {
                            Text(stringResource(R.string.feature_interview_try_again))
                        }
                        else -> TextButton(onClick = { onAction(InterviewSessionAction.DismissError) }) {
                            Text(stringResource(R.string.feature_interview_dismiss))
                        }
                    }
                }
            } else if (session.needsNextQuestion && state.busy == null) {
                // E.g. the app was closed while the next question was being prepared.
                SecondaryButton(
                    text = stringResource(R.string.feature_interview_next_question),
                    onClick = { onAction(InterviewSessionAction.RetryNextQuestion) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (session.pendingQuestion != null) {
                // Spoken text is appended, so an answer can mix typing and dictation.
                val startSpeech = rememberSpeechInput { spoken ->
                    val draft = state.draft.trimEnd()
                    onAction(InterviewSessionAction.DraftChanged(if (draft.isEmpty()) spoken else "$draft $spoken"))
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    CareerTextField(
                        value = state.draft,
                        onValueChange = { onAction(InterviewSessionAction.DraftChanged(it)) },
                        label = stringResource(R.string.feature_interview_answer_label),
                        placeholder = stringResource(R.string.feature_interview_answer_placeholder),
                        singleLine = false,
                        minLines = 2,
                        maxLines = 6,
                        enabled = state.busy == null,
                        isError = error == SessionError.AnswerTooLong,
                        supportingText = if (state.draft.length > SubmitInterviewAnswerUseCase.MAX_ANSWER_LENGTH * 3 / 4) {
                            "${state.draft.length} / ${SubmitInterviewAnswerUseCase.MAX_ANSWER_LENGTH}"
                        } else {
                            null
                        },
                        keyboardOptions = sentences(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag(InterviewSessionTestTags.ANSWER),
                    )
                    if (startSpeech != null) {
                        IconButton(
                            onClick = startSpeech,
                            enabled = state.canAnswer,
                            modifier = Modifier
                                .padding(bottom = Spacing.sm)
                                .testTag(InterviewSessionTestTags.VOICE),
                        ) {
                            Icon(CareerIcons.Mic, contentDescription = stringResource(R.string.feature_interview_voice))
                        }
                    }
                    Spacer(Modifier.width(Spacing.xs))
                    FilledIconButton(
                        onClick = { onAction(InterviewSessionAction.Send) },
                        enabled = state.canAnswer && state.draft.isNotBlank(),
                        modifier = Modifier
                            .padding(bottom = Spacing.sm)
                            .testTag(InterviewSessionTestTags.SEND),
                    ) {
                        Icon(CareerIcons.Send, contentDescription = stringResource(R.string.feature_interview_send))
                    }
                }
            }
        }
    }
}

@Composable
private fun errorText(error: SessionError): String = when (error) {
    is SessionError.Evaluation -> stringResource(R.string.feature_interview_evaluation_failed, stringResource(error.error.messageRes))
    is SessionError.NextQuestion -> stringResource(R.string.feature_interview_question_failed, stringResource(error.error.messageRes))
    is SessionError.Start -> stringResource(error.error.messageRes)
    SessionError.AnswerTooLong -> stringResource(R.string.feature_interview_too_long, SubmitInterviewAnswerUseCase.MAX_ANSWER_LENGTH)
    SessionError.Unexpected -> stringResource(R.string.feature_interview_unexpected)
}

private val BubbleShape = RoundedCornerShape(16.dp)

object InterviewSessionTestTags {
    const val SCREEN = "interview-session:screen"
    const val CONVERSATION = "interview-session:conversation"
    const val ANSWER = "interview-session:answer"
    const val SEND = "interview-session:send"
    const val VOICE = "interview-session:voice"
    const val FEEDBACK = "interview-session:feedback"
    const val BUSY = "interview-session:busy"
    const val SUMMARY = "interview-session:summary"
}
