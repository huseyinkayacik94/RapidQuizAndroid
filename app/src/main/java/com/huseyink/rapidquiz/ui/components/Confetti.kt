package com.huseyink.rapidquiz.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import com.huseyink.rapidquiz.ui.theme.Accent
import com.huseyink.rapidquiz.ui.theme.Primary
import com.huseyink.rapidquiz.ui.theme.Secondary
import com.huseyink.rapidquiz.ui.theme.Success
import kotlin.math.sin
import kotlin.random.Random

private val ConfettiColors = listOf(Primary, Secondary, Accent, Success, Color(0xFF3B82F6))

private class Piece(
    val x: Float, // 0..1 of the width
    val delay: Float, // seconds before it starts falling
    val speed: Float, // screen heights per second
    val sway: Float,
    val spin: Float,
    val size: Float,
    val color: Color,
)

/**
 * A short burst of falling paper pieces drawn on a Canvas (no library). Draws nothing once finished.
 * Callers skip it entirely when animations are off (reduced motion).
 */
@Composable
fun Confetti(pieces: Int, modifier: Modifier = Modifier, durationSeconds: Float = 3.2f) {
    val parts = remember(pieces) {
        val random = Random(pieces)
        List(pieces) {
            Piece(
                x = random.nextFloat(),
                delay = random.nextFloat() * 0.8f,
                speed = 0.35f + random.nextFloat() * 0.35f,
                sway = random.nextFloat() * 6f,
                spin = 180f + random.nextFloat() * 360f,
                size = 6f + random.nextFloat() * 8f,
                color = ConfettiColors[random.nextInt(ConfettiColors.size)],
            )
        }
    }
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(parts) {
        val start = withFrameNanos { it }
        while (time < durationSeconds) {
            withFrameNanos { now -> time = (now - start) / 1_000_000_000f }
        }
    }
    if (time >= durationSeconds) return

    Canvas(modifier) {
        val density = this.density
        parts.forEach { p ->
            val t = time - p.delay
            if (t <= 0f) return@forEach
            val y = -20f + t * p.speed * size.height
            if (y > size.height + 20f) return@forEach
            val x = p.x * size.width + sin(t * 3f + p.sway) * 24f * density
            val w = p.size * density
            rotate(degrees = t * p.spin, pivot = Offset(x, y)) {
                drawRect(p.color, topLeft = Offset(x - w / 2, y - w / 4), size = Size(w, w / 2))
            }
        }
    }
}
