package com.huseyink.rapidquiz.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Science
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** API `icon` key → Material icon (CLAUDE.md §8.1). Unknown keys get a default icon. */
fun categoryIcon(key: String): ImageVector = when (key) {
    "code" -> Icons.Rounded.Code
    "brain" -> Icons.Rounded.Psychology
    "cpu" -> Icons.Rounded.Memory
    "globe" -> Icons.Rounded.Public
    "atom" -> Icons.Rounded.Science
    else -> Icons.Rounded.Quiz
}

/**
 * Parses the API `color` ("#RRGGBB" or "#AARRGGBB", same formats as android.graphics.Color.parseColor).
 * Returns [fallback] when the value is not valid. Pure Kotlin so it runs in JVM unit tests.
 */
fun parseHexColor(hex: String?, fallback: Color): Color {
    val digits = hex?.trim()?.removePrefix("#") ?: return fallback
    if (digits.length != 6 && digits.length != 8) return fallback
    val value = digits.toLongOrNull(16) ?: return fallback
    val argb = if (digits.length == 6) value or 0xFF000000L else value
    return Color(argb.toInt())
}
