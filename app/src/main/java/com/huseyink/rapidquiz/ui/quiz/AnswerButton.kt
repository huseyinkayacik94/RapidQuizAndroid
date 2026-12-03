package com.huseyink.rapidquiz.ui.quiz

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.huseyink.rapidquiz.ui.theme.AnswerColors
import com.huseyink.rapidquiz.ui.theme.ButtonShape
import com.huseyink.rapidquiz.ui.theme.DangerDark
import com.huseyink.rapidquiz.ui.theme.SuccessDark

/** How a choice looks: before answering, or during the feedback step. */
enum class AnswerLook { Normal, Selected, Correct, Wrong, Dimmed }

private val CorrectShadow = Color(0xFF14532D)
private val WrongShadow = Color(0xFF7F1D1D)
private val ShadowHeight = 4.dp

/**
 * A full-width answer button (min 56 dp) with a letter badge and a 4 dp "thick shadow" at the bottom
 * that disappears while pressed. Feedback is shown with color AND an icon (CLAUDE.md §8.3, §9).
 */
@Composable
fun AnswerButton(
    letter: String,
    text: String,
    colors: AnswerColors,
    look: AnswerLook,
    enabled: Boolean,
    contentDescription: String,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val (fill, shadow) = when (look) {
        AnswerLook.Correct -> SuccessDark to CorrectShadow
        AnswerLook.Wrong -> DangerDark to WrongShadow
        else -> colors.fill to colors.shadow
    }
    val sunk = (pressed && enabled) || look == AnswerLook.Selected

    // Short horizontal shake on the user's wrong choice.
    val shake = remember { Animatable(0f) }
    LaunchedEffect(look) {
        if (look == AnswerLook.Wrong && !reducedMotion) {
            shake.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 360
                    -10f at 60
                    10f at 120
                    -8f at 180
                    8f at 240
                    -4f at 300
                },
            )
        } else {
            shake.snapTo(0f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = shake.value * density }
            .alpha(if (look == AnswerLook.Dimmed) 0.5f else 1f)
            .semantics(mergeDescendants = true) { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Box(
            Modifier
                .matchParentSize()
                .padding(top = ShadowHeight)
                .background(shadow, ButtonShape),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .padding(bottom = ShadowHeight)
                .offset(y = if (sunk) ShadowHeight else 0.dp)
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .background(fill, ButtonShape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .background(Color.White.copy(alpha = 0.22f), CircleShape),
            ) {
                Text(letter, style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            when (look) {
                AnswerLook.Correct -> Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White)
                AnswerLook.Wrong -> Icon(Icons.Rounded.Cancel, contentDescription = null, tint = Color.White)
                else -> Unit
            }
        }
    }
}
