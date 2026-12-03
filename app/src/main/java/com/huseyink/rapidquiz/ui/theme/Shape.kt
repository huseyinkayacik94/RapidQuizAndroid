package com.huseyink.rapidquiz.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Card corner radius. */
val CardShape = RoundedCornerShape(20.dp)

/** Button corner radius. */
val ButtonShape = RoundedCornerShape(16.dp)

/** Max content width; screens center their content within it. */
val MaxContentWidth = 640.dp

/** Horizontal screen padding. */
val ScreenPadding = 16.dp

val Shapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = ButtonShape,
    large = CardShape,
)
