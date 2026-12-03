package com.huseyink.rapidquiz.testing

import com.huseyink.rapidquiz.data.AnswerDto
import com.huseyink.rapidquiz.data.ApiError
import com.huseyink.rapidquiz.data.CategoryRefDto
import com.huseyink.rapidquiz.data.ChoiceDto
import com.huseyink.rapidquiz.data.CurrentDto
import com.huseyink.rapidquiz.data.QuestionDto
import com.huseyink.rapidquiz.data.SessionCreatedDto
import com.huseyink.rapidquiz.data.SummaryDto
import kotlinx.coroutines.CompletableDeferred

/**
 * A tiny in-memory version of the backend's session rules, wired into [FakeApiService]:
 * /current/ serves the question, answers need a served question, the right question, an unfinished session.
 * Question n has id 100+n; its first choice (id n*10+1) is correct and is worth 150 points.
 */
class FakeQuizServer(val api: FakeApiService, private val totalQuestions: Int = 3) {

    val questions = (1..totalQuestions).map { n ->
        QuestionDto(
            id = 100L + n,
            position = n,
            text = "Soru $n?",
            choices = (1..4).map { c -> ChoiceDto(id = n * 10L + c, text = "Şık $n.$c") },
        )
    }

    var index = 0
        private set
    var served = false
        private set
    var finished = false
    var totalScore = 0
        private set
    private var correctCount = 0
    private val elapsed = mutableListOf<Int>()

    /** What /current/ reports as remaining time. */
    var remainingMs = 5000

    /** When set, /current/ suspends until it completes. */
    var currentGate: CompletableDeferred<Unit>? = null

    /** Thrown by the next /current/ calls (one per call) before anything else. */
    val currentFailures = ArrayDeque<Exception>()

    /** Thrown by the next /answers/ calls (one per call) before the server looks at them. */
    val answerFailures = ArrayDeque<Exception>()

    /** Thrown by the next /answers/ calls AFTER the server processed the answer (response lost). */
    val lostResponses = ArrayDeque<Exception>()

    /** Thrown by POST /sessions/. */
    var sessionFailure: Exception? = null

    init {
        api.onCreateSession = {
            sessionFailure?.let { throw it }
            SessionCreatedDto(
                sessionId = "s-1",
                category = CategoryRefDto("fizik", "Fizik"),
                totalQuestions = totalQuestions,
                timeLimitMs = 5000,
                expiresAt = "2026-12-03T15:10:00Z",
                question = questions[0],
            )
        }
        api.onCurrent = {
            currentGate?.await()
            currentFailures.removeFirstOrNull()?.let { throw it }
            if (finished) throw ApiError(ApiError.ALREADY_FINISHED, "Quiz bitti.", 409)
            served = true
            CurrentDto("s-1", totalQuestions, 5000, remainingMs, totalScore, "2026-12-03T15:10:00Z", questions[index])
        }
        api.onAnswer = { request ->
            answerFailures.removeFirstOrNull()?.let { throw it }
            if (finished) throw ApiError(ApiError.ALREADY_FINISHED, "Quiz bitti.", 409)
            if (request.questionId != questions[index].id) throw ApiError(ApiError.WRONG_QUESTION, "Yanlış soru.", 409)
            if (!served) throw ApiError(ApiError.QUESTION_NOT_SERVED, "Soru sunulmadı.", 409)

            val question = questions[index]
            val correctId = question.choices.first().id
            val timedOut = request.choiceId == null
            val correct = request.choiceId == correctId
            val gained = if (correct) 150 else 0
            totalScore += gained
            if (correct) correctCount++
            if (!timedOut) elapsed += 1000
            index++
            served = false
            finished = index >= totalQuestions
            val response = AnswerDto(
                isCorrect = correct,
                timedOut = timedOut,
                correctChoiceId = correctId,
                scoreGained = gained,
                totalScore = totalScore,
                elapsedMs = if (timedOut) 5000 else 1000,
                finished = finished,
                nextQuestion = if (finished) null else questions[index],
                summary = if (finished) {
                    SummaryDto(totalScore, correctCount, totalQuestions, elapsed.takeIf { it.isNotEmpty() }?.average()?.toInt())
                } else {
                    null
                },
            )
            lostResponses.removeFirstOrNull()?.let { throw it }
            response
        }
    }

    fun correctChoice(n: Int): Long = questions[n - 1].choices.first().id
    fun wrongChoice(n: Int): Long = questions[n - 1].choices.last().id
}
