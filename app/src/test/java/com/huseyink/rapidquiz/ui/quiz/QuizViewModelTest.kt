@file:OptIn(ExperimentalCoroutinesApi::class)

package com.huseyink.rapidquiz.ui.quiz

import com.huseyink.rapidquiz.Network
import com.huseyink.rapidquiz.data.ApiError
import com.huseyink.rapidquiz.data.EntryDto
import com.huseyink.rapidquiz.data.FinishDto
import com.huseyink.rapidquiz.data.LastFinishStore
import com.huseyink.rapidquiz.util.NameCheck
import com.huseyink.rapidquiz.data.QuizRepository
import com.huseyink.rapidquiz.testing.FakeApiService
import com.huseyink.rapidquiz.testing.FakeQuizServer
import com.huseyink.rapidquiz.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

/** CLAUDE.md §7 / §10: the quiz flow against a fake server, on virtual time. */
class QuizViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val api = FakeApiService()
    private val server = FakeQuizServer(api, totalQuestions = 3)
    private val repository = QuizRepository(api, Network.json)

    private val lastFinish = LastFinishStore()

    private fun newViewModel() = QuizViewModel(repository, categorySlug = "fizik", lastFinish = lastFinish)

    /** Creates the view model and runs the 3-2-1 countdown up to the first question. */
    private fun TestScope.startedQuiz(): QuizViewModel {
        val vm = newViewModel()
        runCurrent()
        advanceTimeBy(3000)
        runCurrent()
        assertEquals(QuizPhase.Question, vm.state.value.phase)
        return vm
    }

    private fun TestScope.afterFeedback() {
        advanceTimeBy(QuizViewModel.FEEDBACK_MS)
        runCurrent()
    }

    @Test
    fun start_readyCountdown_thenQuestion_andCurrentCalledWhenShown() = runTest(main.dispatcher) {
        val vm = newViewModel()
        assertEquals(QuizPhase.Loading, vm.state.value.phase)

        runCurrent()
        assertEquals(QuizPhase.Ready, vm.state.value.phase)
        assertEquals(3, vm.state.value.readyCount)
        assertEquals("Fizik", vm.state.value.categoryName)
        assertEquals(listOf("session:fizik"), api.log) // the question's clock has not started yet

        advanceTimeBy(1000); runCurrent()
        assertEquals(2, vm.state.value.readyCount)
        advanceTimeBy(1000); runCurrent()
        assertEquals(1, vm.state.value.readyCount)
        advanceTimeBy(1000); runCurrent()

        val s = vm.state.value
        assertEquals(QuizPhase.Question, s.phase)
        assertEquals(101L, s.question?.id)
        assertEquals(5000, s.questionBudgetMs)
        assertEquals(listOf("session:fizik", "current"), api.log)
    }

    @Test
    fun answer_showsFeedbackFor800ms_thenNextQuestion_andCurrentAgain() = runTest(main.dispatcher) {
        val vm = startedQuiz()
        val token = vm.state.value.questionToken

        vm.answer(server.correctChoice(1))
        runCurrent()

        val s = vm.state.value
        assertEquals(QuizPhase.Feedback, s.phase)
        assertTrue(s.feedback!!.isCorrect)
        assertEquals(server.correctChoice(1), s.feedback.correctChoiceId)
        assertEquals(150, s.totalScore)
        assertEquals(1, s.answers.size)

        advanceTimeBy(QuizViewModel.FEEDBACK_MS - 1); runCurrent()
        assertEquals(QuizPhase.Feedback, vm.state.value.phase)
        advanceTimeBy(1); runCurrent()

        assertEquals(QuizPhase.Question, vm.state.value.phase)
        assertEquals(102L, vm.state.value.question?.id)
        assertEquals(token + 1, vm.state.value.questionToken)
        assertEquals(listOf("session:fizik", "current", "answer:101:${server.correctChoice(1)}", "current"), api.log)
    }

    @Test
    fun wrongAnswer_feedbackKeepsSelection() = runTest(main.dispatcher) {
        val vm = startedQuiz()

        vm.answer(server.wrongChoice(1))
        runCurrent()

        val feedback = vm.state.value.feedback!!
        assertFalse(feedback.isCorrect)
        assertEquals(server.wrongChoice(1), feedback.selectedChoiceId)
        assertEquals(server.correctChoice(1), feedback.correctChoiceId)
    }

    @Test
    fun timeout_after5s_sendsNullChoice() = runTest(main.dispatcher) {
        val vm = startedQuiz()

        advanceTimeBy(4999); runCurrent()
        assertEquals(QuizPhase.Question, vm.state.value.phase)
        advanceTimeBy(1); runCurrent()

        assertTrue("answer:101:null" in api.log)
        assertTrue(vm.state.value.feedback!!.timedOut)
        assertTrue(vm.state.value.answers.single().timedOut)
    }

    @Test
    fun answer_waitsForPendingCurrent_beforePosting() = runTest(main.dispatcher) {
        val gate = CompletableDeferred<Unit>()
        server.currentGate = gate
        val vm = newViewModel()
        runCurrent(); advanceTimeBy(3000); runCurrent()
        assertEquals(QuizPhase.Question, vm.state.value.phase)

        vm.answer(server.correctChoice(1)) // a very fast tap while /current/ is still in flight
        runCurrent()
        assertTrue(vm.state.value.submitting)
        assertFalse(api.log.any { it.startsWith("answer") })

        gate.complete(Unit)
        runCurrent()

        assertEquals(listOf("session:fizik", "current", "answer:101:${server.correctChoice(1)}"), api.log)
        assertEquals(QuizPhase.Feedback, vm.state.value.phase)
        assertTrue(vm.state.value.feedback!!.isCorrect)
    }

    @Test
    fun doubleTap_sendsOneAnswer() = runTest(main.dispatcher) {
        val vm = startedQuiz()

        vm.answer(server.correctChoice(1))
        vm.answer(server.wrongChoice(1))
        runCurrent()
        vm.answer(server.wrongChoice(1)) // during feedback
        runCurrent()

        assertEquals(1, api.log.count { it.startsWith("answer") })
    }

    @Test
    fun answerIgnored_duringReadyCountdown() = runTest(main.dispatcher) {
        val vm = newViewModel()
        runCurrent()

        vm.answer(server.correctChoice(1))
        runCurrent()

        assertEquals(QuizPhase.Ready, vm.state.value.phase)
        assertFalse(api.log.any { it.startsWith("answer") })
    }

    @Test
    fun networkErrorOnAnswer_isRetriedOnce() = runTest(main.dispatcher) {
        val vm = startedQuiz()
        server.answerFailures += IOException("offline")

        vm.answer(server.correctChoice(1))
        runCurrent()

        assertEquals(2, api.log.count { it.startsWith("answer") })
        assertEquals(QuizPhase.Feedback, vm.state.value.phase)
    }

    @Test
    fun lostResponse_thenWrongQuestion_syncsAndRecordsUnknown() = runTest(main.dispatcher) {
        val vm = startedQuiz()
        // The server takes the answer but the response never arrives; the retry then hits wrong_question.
        server.lostResponses += IOException("connection reset")

        vm.answer(server.correctChoice(1))
        runCurrent()

        val s = vm.state.value
        assertEquals(QuizPhase.Question, s.phase)
        assertEquals(102L, s.question?.id)
        val lost = s.answers.single()
        assertEquals(101L, lost.questionId)
        assertNull(lost.isCorrect)
        assertEquals(0, lost.scoreGained)
        assertEquals(150, s.totalScore) // the server's score, from /current/
    }

    @Test
    fun questionNotServed_syncsAndShowsSameQuestionAgain() = runTest(main.dispatcher) {
        server.currentFailures += IOException("offline")
        server.currentFailures += IOException("offline") // the repository's retry fails too
        val vm = startedQuiz()
        runCurrent()
        server.remainingMs = 4200

        vm.answer(server.correctChoice(1)) // server never served q1 → question_not_served
        runCurrent()

        val s = vm.state.value
        assertEquals(QuizPhase.Question, s.phase)
        assertEquals(101L, s.question?.id)
        assertEquals(4200, s.questionBudgetMs)
        assertTrue(s.answers.isEmpty())
        assertFalse(s.submitting)
    }

    @Test
    fun alreadyFinished_buildsLocalSummary() = runTest(main.dispatcher) {
        val vm = startedQuiz()
        vm.answer(server.correctChoice(1)); runCurrent()
        afterFeedback()
        server.finished = true // e.g. finished from another device / server side

        vm.answer(server.wrongChoice(2))
        runCurrent()

        val s = vm.state.value
        assertEquals(QuizPhase.Finished, s.phase)
        assertEquals(150, s.summary?.totalScore)
        assertEquals(1, s.summary?.correctCount)
        assertEquals(3, s.summary?.totalQuestions)
        assertEquals(1000, s.summary?.averageElapsedMs)
    }

    @Test
    fun lastAnswer_finishesWithServerSummary_afterFeedback() = runTest(main.dispatcher) {
        val vm = startedQuiz()
        vm.answer(server.correctChoice(1)); runCurrent(); afterFeedback()
        vm.answer(server.wrongChoice(2)); runCurrent(); afterFeedback()
        advanceTimeBy(5000); runCurrent() // q3 times out

        assertEquals(QuizPhase.Feedback, vm.state.value.phase)
        afterFeedback()

        val s = vm.state.value
        assertEquals(QuizPhase.Finished, s.phase)
        assertEquals(150, s.summary?.totalScore)
        assertEquals(1, s.summary?.correctCount)
        assertEquals(3, s.answers.size)
        assertEquals(listOf(true, false, false), s.answers.map { it.isCorrect })
        assertEquals(listOf(false, false, true), s.answers.map { it.timedOut })
    }

    @Test
    fun sessionExpired_showsError_andStartOpensNewSession() = runTest(main.dispatcher) {
        val vm = startedQuiz()
        server.answerFailures += ApiError(ApiError.SESSION_EXPIRED, "Oturumun süresi doldu.", 410)

        vm.answer(server.correctChoice(1))
        runCurrent()

        assertEquals(QuizPhase.Error, vm.state.value.phase)
        assertEquals(ApiError.SESSION_EXPIRED, vm.state.value.error?.code)

        vm.start()
        runCurrent()
        assertEquals(QuizPhase.Ready, vm.state.value.phase)
        assertEquals(2, api.log.count { it.startsWith("session") })
        assertTrue(vm.state.value.answers.isEmpty())
    }

    @Test
    fun createSessionFails_errorThenRetryStartsAgain() = runTest(main.dispatcher) {
        server.sessionFailure = ApiError(ApiError.RATE_LIMITED, "Çok fazla istek.", 429, retryAfter = 42)
        val vm = newViewModel()
        runCurrent()

        assertEquals(QuizPhase.Error, vm.state.value.phase)
        assertEquals(1, api.log.count { it.startsWith("session") }) // POST /sessions/ is never retried

        server.sessionFailure = null
        vm.resume() // no session yet → starts over
        runCurrent()
        assertEquals(QuizPhase.Ready, vm.state.value.phase)
    }

    @Test
    fun networkDown_errorScreen_thenResumeContinuesWithServerRemaining() = runTest(main.dispatcher) {
        val vm = startedQuiz()
        repeat(2) { server.answerFailures += IOException("offline") }
        repeat(2) { server.currentFailures += IOException("offline") }

        vm.answer(server.correctChoice(1))
        runCurrent()

        assertEquals(QuizPhase.Error, vm.state.value.phase)
        assertEquals(ApiError.NETWORK_ERROR, vm.state.value.error?.code)

        server.remainingMs = 3200
        vm.resume()
        runCurrent()

        val s = vm.state.value
        assertEquals(QuizPhase.Question, s.phase)
        assertEquals(101L, s.question?.id)
        assertEquals(3200, s.questionBudgetMs)

        // The timeout now follows the server's remaining time.
        advanceTimeBy(3200); runCurrent()
        assertTrue("answer:101:null" in api.log)
    }

    @Test
    fun backgroundAndForeground_resyncsWithServerClock() = runTest(main.dispatcher) {
        val vm = startedQuiz()
        val token = vm.state.value.questionToken

        vm.onAppBackground()
        server.remainingMs = 1000
        vm.onAppForeground()
        runCurrent()

        assertEquals(QuizPhase.Question, vm.state.value.phase)
        assertEquals(1000, vm.state.value.questionBudgetMs)
        assertTrue(vm.state.value.questionToken > token)
    }

    @Test
    fun foregroundWithoutBackground_doesNothing() = runTest(main.dispatcher) {
        val vm = startedQuiz()
        val calls = api.log.size

        vm.onAppForeground() // first ON_START of the screen
        runCurrent()

        assertEquals(calls, api.log.size)
    }

    @Test
    fun slowCurrent_lowRemaining_adjustsBudget() = runTest(main.dispatcher) {
        server.remainingMs = 4300 // more than 500 ms below the limit
        val vm = startedQuiz()
        runCurrent()

        assertEquals(4300, vm.state.value.questionBudgetMs)
    }

    // ---- Result screen: saving the name (Faz A4, CLAUDE.md §5.3-6) ----

    private fun finishDto(name: String) = FinishDto(
        rank = 4, inTop10 = true, totalScore = 150, playerName = name, category = "fizik",
        leaderboard = listOf(EntryDto(4, name, 150, 1, "2026-12-03T15:07:41Z", isYou = true)),
    )

    /** Plays the 3-question quiz to the result screen. */
    private fun TestScope.finishedQuiz(): QuizViewModel {
        val vm = startedQuiz()
        repeat(3) { n ->
            vm.answer(server.correctChoice(n + 1)); runCurrent(); afterFeedback()
        }
        assertEquals(QuizPhase.Finished, vm.state.value.phase)
        return vm
    }

    @Test
    fun saveName_success_storesResult_andOpensLeaderboardOnce() = runTest(main.dispatcher) {
        val vm = finishedQuiz()
        api.onFinish = { finishDto("Ayşe") } // the server's cleaned name wins

        vm.onNameChange("  ayşe  ")
        vm.saveName()
        runCurrent()

        val s = vm.state.value
        assertTrue("finish:ayşe" in api.log) // trimmed before sending
        assertEquals("Ayşe", s.finishResult?.playerName)
        assertEquals("Ayşe", s.playerName)
        assertTrue(s.openLeaderboard)
        assertFalse(s.saving)
        assertEquals(s.finishResult, lastFinish.value)

        vm.onLeaderboardOpened()
        assertFalse(vm.state.value.openLeaderboard)

        vm.saveName() // a successful finish happens once
        vm.onNameChange("Başka")
        runCurrent()
        assertEquals(1, api.log.count { it.startsWith("finish") })
        assertEquals("Ayşe", vm.state.value.playerName)
    }

    @Test
    fun saveName_clientCheckFails_noRequest() = runTest(main.dispatcher) {
        val vm = finishedQuiz()

        vm.onNameChange(" a ")
        vm.saveName()
        runCurrent()
        assertEquals(NameCheck.TooShort, vm.state.value.nameCheck)

        vm.onNameChange("<script>")
        vm.saveName()
        runCurrent()
        assertEquals(NameCheck.InvalidChars, vm.state.value.nameCheck)
        assertFalse(api.log.any { it.startsWith("finish") })

        vm.onNameChange("<script")
        assertNull(vm.state.value.nameCheck) // typing clears the error
    }

    @Test
    fun saveName_validationError_showsServerMessage_andCanRetry() = runTest(main.dispatcher) {
        val vm = finishedQuiz()
        api.onFinish = { throw ApiError(ApiError.VALIDATION_ERROR, "Bu isim kullanılamaz.", 400) }

        vm.onNameChange("Kötü İsim")
        vm.saveName()
        runCurrent()

        assertEquals("Bu isim kullanılamaz.", vm.state.value.nameServerError)
        assertNull(vm.state.value.finishResult)
        assertFalse(vm.state.value.saving)

        api.onFinish = { finishDto("Ayşe") }
        vm.onNameChange("Ayşe")
        assertNull(vm.state.value.nameServerError)
        vm.saveName()
        runCurrent()

        assertEquals(2, api.log.count { it.startsWith("finish") })
        assertEquals(4, vm.state.value.finishResult?.rank)
    }

    @Test
    fun saveName_networkError_notRetried_userCanPressAgain() = runTest(main.dispatcher) {
        val vm = finishedQuiz()
        api.onFinish = { throw IOException("offline") }

        vm.onNameChange("Ayşe")
        vm.saveName()
        runCurrent()

        assertEquals(1, api.log.count { it.startsWith("finish") })
        assertEquals(ApiError.NETWORK_ERROR, vm.state.value.finishError?.code)
        assertNull(vm.state.value.nameServerError)

        api.onFinish = { finishDto("Ayşe") }
        vm.saveName()
        runCurrent()
        assertNull(vm.state.value.finishError)
        assertEquals("Ayşe", vm.state.value.finishResult?.playerName)
    }

    @Test
    fun saveName_doubleTap_sendsOnce() = runTest(main.dispatcher) {
        val vm = finishedQuiz()
        val gate = CompletableDeferred<Unit>()
        api.onFinish = { gate.await(); finishDto("Ayşe") }

        vm.onNameChange("Ayşe")
        vm.saveName()
        runCurrent()
        assertTrue(vm.state.value.saving)
        vm.saveName()
        vm.onNameChange("Değişti") // the field is locked while saving
        runCurrent()

        gate.complete(Unit)
        runCurrent()
        assertEquals(1, api.log.count { it.startsWith("finish") })
        assertEquals("Ayşe", vm.state.value.playerName)
    }

    @Test
    fun saveName_ignoredBeforeFinished() = runTest(main.dispatcher) {
        val vm = startedQuiz()
        vm.onNameChange("Ayşe")
        vm.saveName()
        runCurrent()
        assertFalse(api.log.any { it.startsWith("finish") })
    }
}
