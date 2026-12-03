package com.huseyink.rapidquiz.ui.theme

import androidx.compose.ui.graphics.Color

// Design tokens (CLAUDE.md §8.1). The app always uses the light theme.
val Bg = Color(0xFFFFF8F1)
val BgGradientFrom = Color(0xFFFFE9F3)
val BgGradientTo = Color(0xFFE8F0FF)
val Surface = Color(0xFFFFFFFF)

val Primary = Color(0xFF7C3AED)
val PrimaryDark = Color(0xFF5B21B6)
val Secondary = Color(0xFFFF4D8D)
val Accent = Color(0xFFFFC233)

val Success = Color(0xFF22C55E)
val SuccessDark = Color(0xFF15803D)
val Danger = Color(0xFFEF4444)
val DangerDark = Color(0xFFB91C1C)

val TextColor = Color(0xFF1E1B4B)
val TextMuted = Color(0xFF5B5B7D)

/** Answer button colors (A–D): fill + bottom "thick shadow". */
data class AnswerColors(val fill: Color, val shadow: Color)

val AnswerPalette = listOf(
    AnswerColors(fill = Color(0xFF2563EB), shadow = Color(0xFF1E40AF)), // A blue
    AnswerColors(fill = Color(0xFFC2410C), shadow = Color(0xFF7C2D12)), // B orange
    AnswerColors(fill = Color(0xFF0F766E), shadow = Color(0xFF134E4A)), // C teal
    AnswerColors(fill = Color(0xFFBE185D), shadow = Color(0xFF831843)), // D pink
)
