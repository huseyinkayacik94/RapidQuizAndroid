package com.huseyink.rapidquiz.data

import com.huseyink.rapidquiz.Network
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

/** Retry policy (CLAUDE.md §7.4), using a fake [ApiService] that fails on demand. */
class QuizRepositoryRetryTest {

    private val question = QuestionDto(1, 1, "Soru?", listOf(ChoiceDto(10, "a"), ChoiceDto(11, "b")))
    private val currentDto = CurrentDto("s", 20, 5000, 4900, 0, "2026-12-03T15:10:00Z", question)
    private val answerDto = AnswerDto(
        isCorrect = true, timedOut = false, correctChoiceId = 10, scoreGained = 140,
        totalScore = 140, elapsedMs = 1000, finished = false, nextQuestion = question,
    )

    /** Fails the first [failures] calls of every method with [error], then succeeds. */
    private class FakeApi(var failures: Int, val error: Exception, val ok: () -> Any) : ApiService {
        var calls = 0
        private fun <T> next(): T {
            calls++
            if (calls <= failures) throw error
            @Suppress("UNCHECKED_CAST")
            return ok() as T
        }
        override suspend fun config(): ConfigDto = next()
        override suspend fun categories(): List<CategoryDto> = next()
        override suspend fun createSession(body: SessionCreateRequest): SessionCreatedDto = next()
        override suspend fun current(sessionId: String): CurrentDto = next()
        override suspend fun answer(sessionId: String, body: AnswerRequest): AnswerDto = next()
        override suspend fun finish(sessionId: String, body: FinishRequest): FinishDto = next()
        override suspend fun leaderboard(category: String, period: String, limit: Int): LeaderboardDto = next()
    }

    private fun repo(api: ApiService) = QuizRepository(api, Network.json)

    @Test
    fun current_retriesOnceAfterNetworkError() = runTest {
        val api = FakeApi(failures = 1, error = IOException("offline")) { currentDto }

        val result = repo(api).current("s")

        assertTrue(result.isSuccess)
        assertEquals(2, api.calls)
    }

    @Test
    fun answer_retriesOnceAfterNetworkError() = runTest {
        val api = FakeApi(failures = 1, error = IOException("offline")) { answerDto }

        val result = repo(api).submitAnswer("s", 1, 10)

        assertTrue(result.isSuccess)
        assertEquals(2, api.calls)
    }

    @Test
    fun current_givesUpAfterSecondNetworkError() = runTest {
        val api = FakeApi(failures = 5, error = IOException("offline")) { currentDto }

        val result = repo(api).current("s")

        assertEquals(ApiError.NETWORK_ERROR, result.apiError?.code)
        assertEquals(2, api.calls)
    }

    @Test
    fun createSession_isNotRetried() = runTest {
        val api = FakeApi(failures = 1, error = IOException("offline")) { error("unused") }

        val result = repo(api).createSession("fizik")

        assertEquals(ApiError.NETWORK_ERROR, result.apiError?.code)
        assertEquals(1, api.calls)
    }

    @Test
    fun finish_isNotRetried() = runTest {
        val api = FakeApi(failures = 1, error = IOException("offline")) { error("unused") }

        repo(api).finish("s", "Ayşe")

        assertEquals(1, api.calls)
    }

    @Test
    fun cancellation_isRethrown_notWrapped() = runTest {
        val api = FakeApi(failures = 1, error = CancellationException("cancelled")) { currentDto }

        try {
            repo(api).current("s")
            fail("CancellationException expected")
        } catch (_: CancellationException) {
            // expected
        }
        assertEquals(1, api.calls)
    }
}
