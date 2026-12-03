package com.huseyink.rapidquiz.data

import kotlinx.serialization.json.Json

/**
 * The only door to the API. Every call returns [Result]; a failure is always an [ApiError].
 *
 * Retry policy (CLAUDE.md §7.4): only [current] and [submitAnswer] retry, once, on a network error.
 * Creating a session and finishing are never retried (the user presses "Tekrar dene").
 */
class QuizRepository(
    private val api: ApiService,
    private val json: Json,
) {

    suspend fun config(): Result<ConfigDto> = apiCall(json) { api.config() }

    suspend fun categories(): Result<List<CategoryDto>> = apiCall(json) { api.categories() }

    suspend fun createSession(categorySlug: String): Result<SessionCreatedDto> =
        apiCall(json) { api.createSession(SessionCreateRequest(categorySlug)) }

    suspend fun current(sessionId: String): Result<CurrentDto> =
        retryOnceOnNetworkError { api.current(sessionId) }

    /** [choiceId] null = time ran out; it is still sent as `"choice_id": null`. */
    suspend fun submitAnswer(sessionId: String, questionId: Long, choiceId: Long?): Result<AnswerDto> =
        retryOnceOnNetworkError { api.answer(sessionId, AnswerRequest(questionId, choiceId)) }

    suspend fun finish(sessionId: String, playerName: String): Result<FinishDto> =
        apiCall(json) { api.finish(sessionId, FinishRequest(playerName)) }

    /** [categorySlug] null = "Tümü" tab. */
    suspend fun leaderboard(categorySlug: String?): Result<LeaderboardDto> =
        apiCall(json) {
            api.leaderboard(category = categorySlug ?: ALL_CATEGORIES, period = "all", limit = LEADERBOARD_LIMIT)
        }

    private suspend inline fun <T> retryOnceOnNetworkError(crossinline block: suspend () -> T): Result<T> {
        val first = apiCall(json) { block() }
        if (first.apiError?.code != ApiError.NETWORK_ERROR) return first
        return apiCall(json) { block() }
    }

    companion object {
        const val ALL_CATEGORIES = "all"
        const val LEADERBOARD_LIMIT = 10
    }
}
