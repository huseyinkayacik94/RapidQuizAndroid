package com.huseyink.rapidquiz.util

import java.text.NumberFormat
import java.util.Locale

private val turkish: Locale = Locale.forLanguageTag("tr-TR")

/** Score in Turkish format: 1799 → "1.799". */
fun formatScore(score: Int): String = NumberFormat.getIntegerInstance(turkish).format(score)

/** Average answer time in seconds with one decimal, Turkish style: 2140 → "2,1". */
fun formatSeconds(ms: Int): String = String.format(turkish, "%.1f", ms / 1000.0)

/**
 * A number with the Turkish locative suffix, as in "20'de 15 doğru": 20 → "20'de", 10 → "10'da", 5 → "5'te".
 * The suffix follows the last spoken word of the number (vowel harmony + consonant hardening).
 */
fun withLocative(n: Int): String {
    val suffix = when {
        n == 0 -> "da" // sıfır
        n % 1000 == 0 -> "de" // bin
        n % 100 == 0 -> "de" // yüz
        n % 10 != 0 -> when (n % 10) {
            1, 2, 7, 8 -> "de" // bir, iki, yedi, sekiz
            3, 4, 5 -> "te" // üç, dört, beş
            else -> "da" // 6 altı, 9 dokuz
        }
        else -> when ((n % 100) / 10) {
            1, 3, 9 -> "da" // on, otuz, doksan
            4, 6 -> "ta" // kırk, altmış
            7 -> "te" // yetmiş
            else -> "de" // yirmi, elli, seksen
        }
    }
    return "$n'$suffix"
}
