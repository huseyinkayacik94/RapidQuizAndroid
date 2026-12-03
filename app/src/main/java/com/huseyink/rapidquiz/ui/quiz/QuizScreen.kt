package com.huseyink.rapidquiz.ui.quiz

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huseyink.rapidquiz.R
import com.huseyink.rapidquiz.data.ApiError
import com.huseyink.rapidquiz.data.QuestionDto
import com.huseyink.rapidquiz.ui.components.ErrorState
import com.huseyink.rapidquiz.ui.components.LoadingState
import com.huseyink.rapidquiz.ui.components.PrimaryButton
import com.huseyink.rapidquiz.ui.theme.Accent
import com.huseyink.rapidquiz.ui.theme.AnswerPalette
import com.huseyink.rapidquiz.ui.theme.CardShape
import com.huseyink.rapidquiz.ui.theme.DangerDark
import com.huseyink.rapidquiz.ui.theme.MaxContentWidth
import com.huseyink.rapidquiz.ui.theme.ScreenPadding
import com.huseyink.rapidquiz.ui.theme.SuccessDark
import com.huseyink.rapidquiz.ui.theme.TextColor
import com.huseyink.rapidquiz.util.formatScore
import com.huseyink.rapidquiz.util.AnswerHaptics
import com.huseyink.rapidquiz.util.rememberReducedMotion

private val Letters = listOf("A", "B", "C", "D")

@Composable
fun QuizScreen(
    viewModel: QuizViewModel,
    onExit: () -> Unit,
    onFinished: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val reducedMotion = rememberReducedMotion()
    var confirmExit by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.phase) {
        if (state.phase == QuizPhase.Finished) onFinished()
    }

    // The server clock does not stop in the background: resync when we come back (CLAUDE.md §7.5).
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onAppBackground() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onAppForeground() }

    KeepScreenOn()

    // Vibrate once per answered question (Confirm / Reject); keyed by the question shown with feedback.
    val feedback = state.feedback
    AnswerHaptics(
        key = if (state.phase == QuizPhase.Feedback && feedback != null) state.questionToken else null,
        isCorrect = feedback?.isCorrect,
    )

    val inProgress = state.phase != QuizPhase.Finished && state.phase != QuizPhase.Error
    BackHandler {
        if (inProgress) confirmExit = true else onExit()
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .focusRequester(focusRequester)
            .focusable()
            // Physical keyboard / emulator: 1–4 and A–D pick a choice.
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val index = keyToChoiceIndex(event.key) ?: return@onPreviewKeyEvent false
                val choices = state.question?.choices.orEmpty()
                if (index >= choices.size) return@onPreviewKeyEvent false
                viewModel.answer(choices[index].id)
                true
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = MaxContentWidth),
        ) {
            TopRow(
                categoryName = state.categoryName,
                totalScore = state.totalScore,
                reducedMotion = reducedMotion,
                onClose = { if (inProgress) confirmExit = true else onExit() },
            )
            when (state.phase) {
                QuizPhase.Loading, QuizPhase.Finished -> LoadingState(Modifier.padding(top = 48.dp))
                QuizPhase.Ready -> ReadyCountdown(state.readyCount, state.categoryName, reducedMotion)
                QuizPhase.Question, QuizPhase.Feedback -> QuestionContent(state, reducedMotion, viewModel::answer)
                QuizPhase.Error -> QuizError(
                    error = state.error ?: ApiError(ApiError.ERROR, ""),
                    onRetry = viewModel::resume,
                    onRestart = viewModel::start,
                    onExit = onExit,
                )
            }
        }
    }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text(stringResource(R.string.quiz_exit_title)) },
            text = { Text(stringResource(R.string.quiz_exit_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmExit = false
                    onExit()
                }) { Text(stringResource(R.string.quiz_exit_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmExit = false }) { Text(stringResource(R.string.quiz_exit_cancel)) }
            },
        )
    }
}

private fun keyToChoiceIndex(key: Key): Int? = when (key) {
    Key.One, Key.NumPad1, Key.A -> 0
    Key.Two, Key.NumPad2, Key.B -> 1
    Key.Three, Key.NumPad3, Key.C -> 2
    Key.Four, Key.NumPad4, Key.D -> 3
    else -> null
}

/** Keeps the screen on only while the quiz screen is shown. */
@Composable
private fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

@Composable
private fun TopRow(categoryName: String?, totalScore: Int, reducedMotion: Boolean, onClose: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = ScreenPadding, top = 4.dp, bottom = 4.dp),
    ) {
        IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.quiz_exit))
        }
        Text(
            text = categoryName.orEmpty(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        val shown by animateIntAsState(
            targetValue = totalScore,
            animationSpec = if (reducedMotion) snap() else tween(500),
            label = "score",
        )
        val description = stringResource(R.string.quiz_score, formatScore(totalScore))
        Box(
            modifier = Modifier
                .background(Accent, RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .semantics(mergeDescendants = true) {}
                .widthIn(min = 48.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = formatScore(shown),
                style = MaterialTheme.typography.titleMedium,
                color = TextColor,
                modifier = Modifier.semantics { this.contentDescription = description },
            )
        }
    }
}

@Composable
private fun ReadyCountdown(count: Int, categoryName: String?, reducedMotion: Boolean) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(count) {
        if (reducedMotion) return@LaunchedEffect
        scale.snapTo(1.6f)
        scale.animateTo(1f, tween(400))
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(ScreenPadding),
    ) {
        Text(
            text = categoryName.orEmpty(),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.quiz_get_ready),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.size(24.dp))
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.displayLarge.copy(fontSize = MaterialTheme.typography.displayLarge.fontSize * 2),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun QuestionContent(state: QuizUiState, reducedMotion: Boolean, onAnswer: (Long) -> Unit) {
    val question = state.question ?: return
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenPadding),
    ) {
        ProgressSegments(
            total = state.totalQuestions,
            answers = state.answers,
            currentPosition = question.position,
        )
        Spacer(Modifier.size(12.dp))
        CountdownRing(
            budgetMs = state.questionBudgetMs,
            timeLimitMs = state.timeLimitMs,
            token = state.questionToken,
            running = state.phase == QuizPhase.Question && !state.submitting,
            reducedMotion = reducedMotion,
        )
        Spacer(Modifier.size(12.dp))
        // A new question appears at once: short entrance, never an exit animation (CLAUDE.md §7.3).
        key(question.id) {
            val enter = remember { Animatable(if (reducedMotion) 1f else 0f) }
            LaunchedEffect(Unit) { enter.animateTo(1f, tween(180)) }
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.graphicsLayer {
                    alpha = enter.value
                    translationY = (1f - enter.value) * 16.dp.toPx()
                },
            ) {
                QuestionCard(question)
                FeedbackLine(state, question)
                question.choices.forEachIndexed { index, choice ->
                    val letter = Letters.getOrElse(index) { (index + 1).toString() }
                    AnswerButton(
                        letter = letter,
                        text = choice.text,
                        colors = AnswerPalette[index % AnswerPalette.size],
                        look = lookFor(state, choice.id),
                        enabled = state.phase == QuizPhase.Question && !state.submitting,
                        contentDescription = stringResource(R.string.quiz_choice_description, letter, choice.text),
                        reducedMotion = reducedMotion,
                        onClick = { onAnswer(choice.id) },
                    )
                }
                Spacer(Modifier.size(8.dp))
            }
        }
    }
}

private fun lookFor(state: QuizUiState, choiceId: Long): AnswerLook {
    val feedback = state.feedback
    return when {
        feedback != null -> when (choiceId) {
            feedback.correctChoiceId -> AnswerLook.Correct
            feedback.selectedChoiceId -> AnswerLook.Wrong
            else -> AnswerLook.Dimmed
        }
        state.submitting && choiceId == state.pendingChoiceId -> AnswerLook.Selected
        else -> AnswerLook.Normal
    }
}

@Composable
private fun QuestionCard(question: QuestionDto) {
    Card(
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = question.text,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .semantics { heading() },
        )
    }
}

/** "Doğru! +132" / "Yanlış. Doğru cevap: …" / "Süre doldu", announced politely. Keeps its height. */
@Composable
private fun FeedbackLine(state: QuizUiState, question: QuestionDto) {
    val feedback = state.feedback
    val text = when {
        feedback == null -> ""
        feedback.timedOut -> stringResource(R.string.quiz_feedback_timeout)
        feedback.isCorrect -> stringResource(R.string.quiz_feedback_correct, feedback.scoreGained)
        else -> stringResource(
            R.string.quiz_feedback_wrong,
            question.choices.firstOrNull { it.id == feedback.correctChoiceId }?.text.orEmpty(),
        )
    }
    val color = when {
        feedback == null -> MaterialTheme.colorScheme.onBackground
        feedback.isCorrect -> SuccessDark
        feedback.timedOut -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> DangerDark
    }
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = color,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 28.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun QuizError(error: ApiError, onRetry: () -> Unit, onRestart: () -> Unit, onExit: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp, start = ScreenPadding, end = ScreenPadding),
    ) {
        when (error.code) {
            ApiError.SESSION_EXPIRED -> {
                Text(
                    text = stringResource(R.string.quiz_session_expired),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                Spacer(Modifier.size(8.dp))
                PrimaryButton(text = stringResource(R.string.quiz_restart), onClick = onRestart)
            }
            // The session or category does not exist: retrying cannot help.
            ApiError.NOT_FOUND -> ErrorState(error = error, onRetry = null)
            else -> ErrorState(error = error, onRetry = onRetry)
        }
        TextButton(onClick = onExit) { Text(stringResource(R.string.back_to_categories)) }
    }
}
