package com.huseyink.rapidquiz.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * A short vibration when the answer's feedback appears, in place of the web's sounds (CLAUDE.md §9):
 * Confirm for a correct answer, Reject for a wrong one or a timeout. [key] identifies the answered
 * question; each key vibrates once (also across recreation, thanks to rememberSaveable).
 */
@Composable
fun AnswerHaptics(key: Int?, isCorrect: Boolean?) {
    val haptics = LocalHapticFeedback.current
    var lastKey by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(key) {
        if (key == null || isCorrect == null || key == lastKey) return@LaunchedEffect
        lastKey = key
        haptics.performHapticFeedback(if (isCorrect) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
    }
}
