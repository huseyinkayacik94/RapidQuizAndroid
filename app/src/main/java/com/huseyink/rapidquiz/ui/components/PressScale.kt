package com.huseyink.rapidquiz.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.huseyink.rapidquiz.util.rememberReducedMotion

/** Shrinks to 97 % while [pressed]; no animation when the user turned animations off. */
@Composable
fun Modifier.pressScale(pressed: Boolean): Modifier {
    val reducedMotion = rememberReducedMotion()
    val target = if (pressed && !reducedMotion) 0.97f else 1f
    val scale by animateFloatAsState(targetValue = target, animationSpec = tween(120), label = "pressScale")
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
