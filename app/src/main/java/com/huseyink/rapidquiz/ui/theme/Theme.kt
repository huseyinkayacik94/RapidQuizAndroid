package com.huseyink.rapidquiz.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Always light, never dynamic color: the app mirrors the web design (CLAUDE.md §8).
private val LightColors = lightColorScheme(
    primary = Primary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE4FF),
    onPrimaryContainer = PrimaryDark,
    secondary = Secondary,
    onSecondary = Color.White,
    tertiary = Accent,
    onTertiary = TextColor,
    background = Bg,
    onBackground = TextColor,
    surface = Surface,
    onSurface = TextColor,
    surfaceVariant = Color(0xFFF3EEE9),
    onSurfaceVariant = TextMuted,
    outline = Color(0xFFD9D3E8),
    error = DangerDark,
    onError = Color.White,
)

@Composable
fun RapidQuizTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = Typography,
        shapes = Shapes,
        content = content,
    )
}
