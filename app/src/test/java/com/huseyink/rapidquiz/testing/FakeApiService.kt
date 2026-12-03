package com.huseyink.rapidquiz.testing

import com.huseyink.rapidquiz.data.AnswerDto
import com.huseyink.rapidquiz.data.AnswerRequest
import com.huseyink.rapidquiz.data.ApiService
import com.huseyink.rapidquiz.data.CategoryDto
import com.huseyink.rapidquiz.data.ConfigDto
import com.huseyink.rapidquiz.data.CurrentDto
import com.huseyink.rapidquiz.data.FinishDto
import com.huseyink.rapidquiz.data.FinishRequest
import com.huseyink.rapidquiz.data.LeaderboardDto
import com.huseyink.rapidquiz.data.SessionCreateRequest
import com.huseyink.rapidquiz.data.SessionCreatedDto

/** [ApiService] whose answers are set per test; unset endpoints fail the test. */
class FakeApiService : ApiService {
    var onConfig: suspend () -> ConfigDto = { error("config not stubbed") }
    var onCategories: suspend () -> List<CategoryDto> = { error("categories not stubbed") }
    var onLeaderboard: suspend (category: String) -> LeaderboardDto = { error("leaderboard not stubbed") }

    val leaderboardCalls = mutableListOf<String>()
    var categoriesCalls = 0

    override suspend fun config(): ConfigDto = onConfig()

    override suspend fun categories(): List<CategoryDto> {
        categoriesCalls++
        return onCategories()
    }

    override suspend fun leaderboard(category: String, period: String, limit: Int): LeaderboardDto {
        leaderboardCalls += category
        return onLeaderboard(category)
    }

    override suspend fun createSession(body: SessionCreateRequest): SessionCreatedDto = error("not stubbed")
    override suspend fun current(sessionId: String): CurrentDto = error("not stubbed")
    override suspend fun answer(sessionId: String, body: AnswerRequest): AnswerDto = error("not stubbed")
    override suspend fun finish(sessionId: String, body: FinishRequest): FinishDto = error("not stubbed")
}

val sampleCategories = listOf(
    CategoryDto("yazilim", "Yazılım", "Diller, araçlar ve kodlama kültürü", "code", "#3B82F6", 20),
    CategoryDto("fizik", "Fizik", "Kuvvet, enerji, ışık ve evren", "atom", "#EC4899", 20),
)
