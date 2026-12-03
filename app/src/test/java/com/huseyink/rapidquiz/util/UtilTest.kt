package com.huseyink.rapidquiz.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Science
import androidx.compose.ui.graphics.Color
import com.huseyink.rapidquiz.data.ConfigDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionCheckTest {

    private fun config(min: String, latest: String) = ConfigDto(min, latest, 20, 5000, 500)

    @Test
    fun compare_numericNotLexical() {
        assertTrue(compareVersions("1.0.10", "1.0.9") > 0)
        assertTrue(compareVersions("1.9.0", "1.10.0") < 0)
        assertTrue(compareVersions("2.0.0", "1.99.99") > 0)
    }

    @Test
    fun compare_missingPartsAreZero() {
        assertEquals(0, compareVersions("1.2", "1.2.0"))
        assertEquals(0, compareVersions("1", "1.0.0"))
    }

    @Test
    fun compare_ignoresSuffixes() {
        assertEquals(0, compareVersions("1.0.0-beta", "1.0.0"))
        assertEquals(0, compareVersions("v1.0.0+5", "1.0.0"))
    }

    @Test
    fun status() {
        assertEquals(VersionStatus.UpToDate, versionStatus("1.0.0", config("1.0.0", "1.0.0")))
        assertEquals(VersionStatus.UpdateAvailable, versionStatus("1.0.0", config("1.0.0", "1.1.0")))
        assertEquals(VersionStatus.UpdateRequired, versionStatus("1.0.0", config("1.0.1", "1.1.0")))
        assertEquals(VersionStatus.UpToDate, versionStatus("1.2.0", config("1.0.0", "1.1.0")))
    }
}

class CategoryIconsTest {

    @Test
    fun knownKeys() {
        assertSame(Icons.Rounded.Code, categoryIcon("code"))
        assertSame(Icons.Rounded.Psychology, categoryIcon("brain"))
        assertSame(Icons.Rounded.Memory, categoryIcon("cpu"))
        assertSame(Icons.Rounded.Public, categoryIcon("globe"))
        assertSame(Icons.Rounded.Science, categoryIcon("atom"))
    }

    @Test
    fun unknownKey_fallsBack() {
        assertSame(Icons.Rounded.Quiz, categoryIcon("rocket"))
        assertSame(Icons.Rounded.Quiz, categoryIcon(""))
    }

    @Test
    fun parseHexColor_valid() {
        assertEquals(Color(0xFF3B82F6), parseHexColor("#3B82F6", Color.Black))
        assertEquals(Color(0x803B82F6), parseHexColor("#803B82F6", Color.Black))
        assertEquals(Color(0xFFEC4899), parseHexColor("ec4899", Color.Black))
    }

    @Test
    fun parseHexColor_invalid_usesFallback() {
        val fallback = Color(0xFF7C3AED)
        assertEquals(fallback, parseHexColor(null, fallback))
        assertEquals(fallback, parseHexColor("", fallback))
        assertEquals(fallback, parseHexColor("#FFF", fallback))
        assertEquals(fallback, parseHexColor("#GGGGGG", fallback))
        assertEquals(fallback, parseHexColor("blue", fallback))
    }
}

class FormatTest {

    @Test
    fun turkishThousandsSeparator() {
        assertEquals("1.799", formatScore(1799))
        assertEquals("2.410", formatScore(2410))
        assertEquals("0", formatScore(0))
        assertEquals("132", formatScore(132))
    }

    @Test
    fun secondsWithTurkishComma() {
        assertEquals("2,1", formatSeconds(2140))
        assertEquals("0,5", formatSeconds(500))
        assertEquals("5,0", formatSeconds(5000))
    }

    @Test
    fun locativeSuffix() {
        assertEquals("20'de", withLocative(20))
        assertEquals("10'da", withLocative(10))
        assertEquals("15'te", withLocative(15))
        assertEquals("6'da", withLocative(6))
        assertEquals("40'ta", withLocative(40))
        assertEquals("70'te", withLocative(70))
        assertEquals("100'de", withLocative(100))
        assertEquals("0'da", withLocative(0))
    }
}

class PlayerNameTest {

    @Test
    fun valid_turkishLettersDigitsAndPunctuation() {
        assertEquals(NameCheck.Ok, checkPlayerName("Ayşe"))
        assertEquals(NameCheck.Ok, checkPlayerName("  Çağrı_Öz-2.0 "))
        assertEquals(NameCheck.Ok, checkPlayerName("İğ"))
        assertEquals(NameCheck.Ok, checkPlayerName("a".repeat(20)))
    }

    @Test
    fun length_isCheckedAfterTrim() {
        assertEquals(NameCheck.TooShort, checkPlayerName(""))
        assertEquals(NameCheck.TooShort, checkPlayerName("  a  "))
        assertEquals(NameCheck.TooLong, checkPlayerName("a".repeat(21)))
    }

    @Test
    fun invalidCharacters() {
        assertEquals(NameCheck.InvalidChars, checkPlayerName("Ayşe!"))
        assertEquals(NameCheck.InvalidChars, checkPlayerName("<b>ad</b>"))
        assertEquals(NameCheck.InvalidChars, checkPlayerName("emoji 🎉"))
    }
}
