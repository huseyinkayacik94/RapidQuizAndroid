package com.huseyink.rapidquiz.data

import com.huseyink.rapidquiz.Network
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Decoding of the sample responses in src/test/resources (shapes taken from the live API). */
class JsonParsingTest {

    private val json: Json = Network.json

    private fun resource(name: String): String =
        requireNotNull(javaClass.classLoader?.getResource(name)) { "missing test resource $name" }.readText()

    private inline fun <reified T> decode(name: String): T = json.decodeFromString(resource(name))

    @Test
    fun config() {
        val dto = decode<ConfigDto>("config.json")
        assertEquals("1.0.0", dto.minSupportedVersion)
        assertEquals(5000, dto.timeLimitMs)
        assertEquals(500, dto.answerGraceMs)
    }

    @Test
    fun categories_keepServerOrder() {
        val list = decode<List<CategoryDto>>("categories.json")
        assertEquals(listOf("yazilim", "yapay-zeka", "bilgisayar-muhendisligi", "ulkeler", "fizik"), list.map { it.slug })
        assertEquals("Bilgisayar Mühendisliği", list[2].name)
        assertEquals("#14B8A6", list[2].color)
        assertEquals(20, list[0].totalQuestions)
    }

    @Test
    fun sessionCreated_keepsChoiceOrder() {
        val dto = decode<SessionCreatedDto>("session_created.json")
        assertEquals("8f3c2a1e-5b6d-4e7f-8a9b-0c1d2e3f4a5b", dto.sessionId)
        assertEquals("yapay-zeka", dto.category.slug)
        assertEquals(412L, dto.question.id)
        assertEquals(listOf(1650L, 1648L, 1651L, 1649L), dto.question.choices.map { it.id })
        assertEquals("2026-12-03T15:10:00.123456Z", dto.expiresAt)
    }

    @Test
    fun current() {
        val dto = decode<CurrentDto>("current.json")
        assertEquals(4980, dto.remainingMs)
        assertEquals(0, dto.totalScore)
        assertEquals(1, dto.question.position)
    }

    @Test
    fun answer_midQuiz_withNullSummary() {
        val dto = decode<AnswerDto>("answer_mid.json")
        assertTrue(dto.isCorrect)
        assertFalse(dto.finished)
        assertEquals(132, dto.scoreGained)
        assertEquals(377L, dto.nextQuestion?.id)
        assertNull(dto.summary)
    }

    @Test
    fun answer_midQuiz_withoutSummaryField() {
        val dto = decode<AnswerDto>("answer_mid_no_summary.json")
        assertNull(dto.summary)
        assertEquals(378L, dto.nextQuestion?.id)
    }

    @Test
    fun answer_final() {
        val dto = decode<AnswerDto>("answer_final.json")
        assertTrue(dto.finished)
        assertTrue(dto.timedOut)
        assertNull(dto.nextQuestion)
        assertEquals(15, dto.summary?.correctCount)
        assertEquals(2140, dto.summary?.averageElapsedMs)
    }

    @Test
    fun answer_final_nullAverage() {
        val dto = decode<AnswerDto>("answer_final_no_average.json")
        assertNull(dto.summary?.averageElapsedMs)
    }

    @Test
    fun answer_ignoresUnknownFields() {
        val dto = decode<AnswerDto>("answer_with_unknown_fields.json")
        assertEquals(1270, dto.totalScore)
        assertEquals(4, dto.nextQuestion?.choices?.size)
    }

    @Test
    fun finish() {
        val dto = decode<FinishDto>("finish.json")
        assertEquals(4, dto.rank)
        assertTrue(dto.inTop10)
        assertEquals("Ayşe", dto.playerName)
        assertEquals(listOf(false, true), dto.leaderboard.map { it.isYou })
    }

    @Test
    fun leaderboard_all_hasNullCategoryAndNoIsYou() {
        val dto = decode<LeaderboardDto>("leaderboard_all.json")
        assertNull(dto.category)
        assertEquals("HuseyinReis", dto.leaderboard.single().playerName)
        assertFalse(dto.leaderboard.single().isYou)
    }

    @Test
    fun leaderboard_empty() {
        val dto = decode<LeaderboardDto>("leaderboard_empty.json")
        assertEquals("fizik", dto.category)
        assertTrue(dto.leaderboard.isEmpty())
    }

    @Test
    fun answerRequest_timeout_encodesExplicitNullChoice() {
        val body = json.encodeToString(AnswerRequest.serializer(), AnswerRequest(questionId = 412, choiceId = null))
        val obj = json.parseToJsonElement(body).jsonObject
        assertTrue("choice_id must be present", obj.containsKey("choice_id"))
        assertEquals(JsonNull, obj["choice_id"])
        assertEquals("412", obj["question_id"].toString())
    }

    @Test
    fun answerRequest_withChoice() {
        val body = json.encodeToString(AnswerRequest.serializer(), AnswerRequest(questionId = 412, choiceId = 1650))
        assertEquals("""{"question_id":412,"choice_id":1650}""", body)
    }
}
