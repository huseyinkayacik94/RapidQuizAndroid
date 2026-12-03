package com.huseyink.rapidquiz.ui.result

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huseyink.rapidquiz.R
import com.huseyink.rapidquiz.data.SummaryDto
import com.huseyink.rapidquiz.ui.components.Confetti
import com.huseyink.rapidquiz.ui.components.PrimaryButton
import com.huseyink.rapidquiz.ui.components.apiErrorMessage
import com.huseyink.rapidquiz.ui.quiz.QuizPhase
import com.huseyink.rapidquiz.ui.quiz.QuizUiState
import com.huseyink.rapidquiz.ui.quiz.QuizViewModel
import com.huseyink.rapidquiz.ui.theme.BgGradientFrom
import com.huseyink.rapidquiz.ui.theme.BgGradientTo
import com.huseyink.rapidquiz.ui.theme.ButtonShape
import com.huseyink.rapidquiz.ui.theme.CardShape
import com.huseyink.rapidquiz.ui.theme.DangerDark
import com.huseyink.rapidquiz.ui.theme.MaxContentWidth
import com.huseyink.rapidquiz.ui.theme.RapidQuizTheme
import com.huseyink.rapidquiz.ui.theme.ScreenPadding
import com.huseyink.rapidquiz.ui.theme.SuccessDark
import com.huseyink.rapidquiz.util.NameCheck
import com.huseyink.rapidquiz.util.PLAYER_NAME_MAX
import com.huseyink.rapidquiz.util.formatScore
import com.huseyink.rapidquiz.util.formatSeconds
import com.huseyink.rapidquiz.util.rememberReducedMotion
import com.huseyink.rapidquiz.util.withLocative

/** Quiz summary + saving the score under a name (CLAUDE.md §8.3 "Sonuç"). */
@Composable
fun ResultScreen(
    viewModel: QuizViewModel,
    onPlayAgain: () -> Unit,
    onChangeCategory: () -> Unit,
    onOpenLeaderboard: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BackHandler(onBack = onChangeCategory)

    LaunchedEffect(state.openLeaderboard) {
        if (state.openLeaderboard) {
            viewModel.onLeaderboardOpened()
            onOpenLeaderboard()
        }
    }

    ResultContent(
        state = state,
        reducedMotion = rememberReducedMotion(),
        onNameChange = viewModel::onNameChange,
        onSave = viewModel::saveName,
        onShowLeaderboard = onOpenLeaderboard,
        onPlayAgain = onPlayAgain,
        onChangeCategory = onChangeCategory,
    )
}

/** Stateless screen body, used by previews and UI tests. */
@Composable
fun ResultContent(
    state: QuizUiState,
    reducedMotion: Boolean,
    onNameChange: (String) -> Unit,
    onSave: () -> Unit,
    onShowLeaderboard: () -> Unit,
    onPlayAgain: () -> Unit,
    onChangeCategory: () -> Unit,
) {
    val summary = state.summary
    // Count-up and light confetti only the first time the screen is shown (not when coming back).
    var celebrated by rememberSaveable { mutableStateOf(false) }
    val showConfetti = remember { !celebrated && !reducedMotion }
    LaunchedEffect(Unit) { celebrated = true }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgGradientFrom, BgGradientTo))),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = MaxContentWidth)
                .verticalScroll(rememberScrollState())
                .padding(ScreenPadding),
        ) {
            Text(
                text = stringResource(R.string.result_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .padding(top = 24.dp)
                    .semantics { heading() },
            )
            ScoreCountUp(score = summary?.totalScore ?: state.totalScore, animate = showConfetti)
            if (summary != null) SummaryLines(summary)

            NameCard(state = state, onNameChange = onNameChange, onSave = onSave, onShowLeaderboard = onShowLeaderboard)

            PrimaryButton(
                text = stringResource(R.string.result_play_again),
                onClick = onPlayAgain,
                enabled = !state.saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            )
            OutlinedButton(
                onClick = onChangeCategory,
                enabled = !state.saving,
                shape = ButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.result_change_category), style = MaterialTheme.typography.labelLarge)
            }
        }
        if (showConfetti) Confetti(pieces = 40, modifier = Modifier.fillMaxSize())
    }
}

/** The total score counting up from 0 (instant when animations are off). Read once by TalkBack. */
@Composable
private fun ScoreCountUp(score: Int, animate: Boolean) {
    val value = remember { Animatable(if (animate) 0f else score.toFloat()) }
    LaunchedEffect(score) {
        if (animate) {
            value.animateTo(score.toFloat(), tween(durationMillis = 1200, easing = FastOutSlowInEasing))
        } else {
            value.snapTo(score.toFloat())
        }
    }
    val points = stringResource(R.string.result_points)
    val description = "${formatScore(score)} $points"
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
    ) {
        Text(
            text = formatScore(value.value.toInt()),
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = points,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SummaryLines(summary: SummaryDto) {
    Text(
        text = stringResource(R.string.result_correct, summary.correctCount, withLocative(summary.totalQuestions)),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
    )
    Text(
        text = summary.averageElapsedMs?.let { stringResource(R.string.result_average, formatSeconds(it)) }
            ?: stringResource(R.string.result_average_none),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun NameCard(
    state: QuizUiState,
    onNameChange: (String) -> Unit,
    onSave: () -> Unit,
    onShowLeaderboard: () -> Unit,
) {
    Card(
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            val finish = state.finishResult
            if (finish != null) {
                Text(
                    text = stringResource(R.string.result_saved, finish.playerName, finish.rank),
                    style = MaterialTheme.typography.titleMedium,
                    color = SuccessDark,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                OutlinedButton(
                    onClick = onShowLeaderboard,
                    shape = ButtonShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.result_show_leaderboard), style = MaterialTheme.typography.labelLarge)
                }
            } else {
                NameForm(state = state, onNameChange = onNameChange, onSave = onSave)
            }
        }
    }
}

@Composable
private fun NameForm(state: QuizUiState, onNameChange: (String) -> Unit, onSave: () -> Unit) {
    val focusManager = LocalFocusManager.current
    val save = {
        focusManager.clearFocus()
        onSave()
    }
    val nameError = when (state.nameCheck) {
        NameCheck.TooShort -> stringResource(R.string.result_name_too_short)
        NameCheck.TooLong -> stringResource(R.string.result_name_too_long)
        NameCheck.InvalidChars -> stringResource(R.string.result_name_invalid)
        NameCheck.Ok, null -> state.nameServerError
    }
    OutlinedTextField(
        value = state.playerName,
        onValueChange = onNameChange,
        label = { Text(stringResource(R.string.result_name_label)) },
        singleLine = true,
        enabled = !state.saving,
        isError = nameError != null,
        supportingText = {
            Row(Modifier.fillMaxWidth()) {
                Text(
                    text = nameError ?: stringResource(R.string.result_name_hint),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { if (nameError != null) liveRegion = LiveRegionMode.Polite },
                )
                Text(stringResource(R.string.result_name_counter, state.playerName.length, PLAYER_NAME_MAX))
            }
        },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { save() }),
        modifier = Modifier.fillMaxWidth(),
    )
    state.finishError?.let { error ->
        Text(
            text = apiErrorMessage(error),
            style = MaterialTheme.typography.bodyMedium,
            color = DangerDark,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    if (state.saving) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
            CircularProgressIndicator(modifier = Modifier.size(40.dp))
        }
    } else {
        PrimaryButton(
            text = stringResource(R.string.result_save),
            onClick = save,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun ResultPreview() {
    RapidQuizTheme {
        ResultContent(
            state = QuizUiState(
                phase = QuizPhase.Finished,
                categorySlug = "fizik",
                summary = SummaryDto(totalScore = 1799, correctCount = 15, totalQuestions = 20, averageElapsedMs = 2140),
                playerName = "A",
                nameCheck = NameCheck.TooShort,
            ),
            reducedMotion = true,
            onNameChange = {}, onSave = {}, onShowLeaderboard = {}, onPlayAgain = {}, onChangeCategory = {},
        )
    }
}
