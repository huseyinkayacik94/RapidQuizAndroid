package com.huseyink.rapidquiz.util

const val PLAYER_NAME_MAX = 20

/** Letters (Turkish included), digits, space and `_ - .`, 2–20 characters (CLAUDE.md §8.3). */
private val PlayerNamePattern = Regex("""^[\p{L}\p{N} _.\-]{2,20}$""")

enum class NameCheck { Ok, TooShort, TooLong, InvalidChars }

/**
 * Client-side pre-check of the trimmed name. The server has the final word (and may reject more,
 * e.g. offensive names); its message is shown under the form.
 */
fun checkPlayerName(raw: String): NameCheck {
    val name = raw.trim()
    return when {
        name.length < 2 -> NameCheck.TooShort
        name.length > PLAYER_NAME_MAX -> NameCheck.TooLong
        !PlayerNamePattern.matches(name) -> NameCheck.InvalidChars
        else -> NameCheck.Ok
    }
}
