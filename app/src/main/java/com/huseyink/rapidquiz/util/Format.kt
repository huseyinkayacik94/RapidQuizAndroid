package com.huseyink.rapidquiz.util

import java.text.NumberFormat
import java.util.Locale

private val turkish: Locale = Locale.forLanguageTag("tr-TR")

/** Score in Turkish format: 1799 → "1.799". */
fun formatScore(score: Int): String = NumberFormat.getIntegerInstance(turkish).format(score)
