package com.huseyink.rapidquiz.ui.quiz

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huseyink.rapidquiz.ui.theme.Accent
import com.huseyink.rapidquiz.ui.theme.Danger
import com.huseyink.rapidquiz.ui.theme.Success
import kotlin.math.ceil

/**
 * Circular countdown (visual only: the server scores, the view model sends the timeout).
 * Restarts whenever [token] changes, counting down from [budgetMs] on the frame clock (monotonic).
 * Freezes while [running] is false (feedback, submitting).
 */
@Composable
fun CountdownRing(
    budgetMs: Int,
    timeLimitMs: Int,
    token: Int,
    running: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
) {
    var remainingMs by remember(token) { mutableLongStateOf(budgetMs.toLong()) }

    LaunchedEffect(token, running) {
        if (!running) return@LaunchedEffect
        val from = remainingMs
        val startNanos = withFrameNanos { it }
        while (remainingMs > 0) {
            withFrameNanos { now ->
                remainingMs = (from - (now - startNanos) / 1_000_000).coerceAtLeast(0)
            }
        }
    }

    val color = when {
        remainingMs > 3000 -> Success
        remainingMs >= 2000 -> Accent
        else -> Danger
    }
    val pulsing = running && remainingMs in 1 until 2000 && !reducedMotion
    val scale = if (pulsing) {
        val transition = rememberInfiniteTransition(label = "pulse")
        transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(tween(300), RepeatMode.Reverse),
            label = "pulseScale",
        ).value
    } else {
        1f
    }
    val fraction = (remainingMs.toFloat() / timeLimitMs.coerceAtLeast(1)).coerceIn(0f, 1f)
    val track = MaterialTheme.colorScheme.surfaceVariant
    val seconds = ceil(remainingMs / 1000.0).toInt()

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            // Not announced every second (CLAUDE.md §9).
            .clearAndSetSemantics {},
    ) {
        Canvas(Modifier.size(size)) {
            val stroke = 8.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * fraction,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        Text(
            text = seconds.toString(),
            style = MaterialTheme.typography.headlineMedium,
            color = if (remainingMs < 2000) Danger else MaterialTheme.colorScheme.onBackground,
        )
    }
}

