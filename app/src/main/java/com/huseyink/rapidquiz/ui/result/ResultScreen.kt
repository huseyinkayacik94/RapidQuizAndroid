package com.huseyink.rapidquiz.ui.result

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huseyink.rapidquiz.R
import com.huseyink.rapidquiz.ui.components.PrimaryButton
import com.huseyink.rapidquiz.ui.quiz.QuizViewModel
import com.huseyink.rapidquiz.ui.theme.BgGradientFrom
import com.huseyink.rapidquiz.ui.theme.BgGradientTo
import com.huseyink.rapidquiz.ui.theme.ButtonShape
import com.huseyink.rapidquiz.ui.theme.MaxContentWidth
import com.huseyink.rapidquiz.ui.theme.ScreenPadding
import com.huseyink.rapidquiz.util.formatScore
import com.huseyink.rapidquiz.util.formatSeconds
import com.huseyink.rapidquiz.util.withLocative

/**
 * Quiz summary. Faz A3 shows the numbers and the two buttons; Faz A4 adds the name form,
 * saving to the leaderboard, count-up and confetti.
 */
@Composable
fun ResultScreen(
    viewModel: QuizViewModel,
    onPlayAgain: () -> Unit,
    onChangeCategory: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val summary = state.summary
    BackHandler(onBack = onChangeCategory)

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgGradientFrom, BgGradientTo)))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = MaxContentWidth)
                .verticalScroll(rememberScrollState())
                .padding(ScreenPadding),
        ) {
            Text(
                text = stringResource(R.string.result_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .padding(top = 32.dp)
                    .semantics { heading() },
            )
            Text(
                text = formatScore(summary?.totalScore ?: state.totalScore),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.result_points),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (summary != null) {
                Text(
                    text = stringResource(
                        R.string.result_correct,
                        summary.correctCount,
                        withLocative(summary.totalQuestions),
                    ),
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
            PrimaryButton(
                text = stringResource(R.string.result_play_again),
                onClick = onPlayAgain,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
            )
            OutlinedButton(
                onClick = onChangeCategory,
                shape = ButtonShape,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.result_change_category), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
