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

/** [ApiService] whose answers are set per test; unset endpoints fail the test. Every call is logged. */
class FakeApiService : ApiService {
    var onConfig: suspend () -> ConfigDto = { error("config not stubbed") }
    var onCategories: suspend () -> List<CategoryDto> = { error("categories not stubbed") }
    var onLeaderboard: suspend (category: String) -> LeaderboardDto = { error("leaderboard not stubbed") }
    var onCreateSession: suspend (SessionCreateRequest) -> SessionCreatedDto = { error("createSession not stubbed") }
    var onCurrent: suspend (sessionId: String) -> CurrentDto = { error("current not stubbed") }
    var onAnswer: suspend (AnswerRequest) -> AnswerDto = { error("answer not stubbed") }
    var onFinish: suspend (FinishRequest) -> FinishDto = { error("finish not stubbed") }

    /** Ordered log, e.g. "current", "answer:412:1650", "answer:412:null". Entries are added when a call starts. */
    val log = mutableListOf<String>()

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

    override suspend fun createSession(body: SessionCreateRequest): SessionCreatedDto {
        log += "session:${body.category}"
        return onCreateSession(body)
    }

    override suspend fun current(sessionId: String): CurrentDto {
        log += "current"
        return onCurrent(sessionId)
    }

    override suspend fun answer(sessionId: String, body: AnswerRequest): AnswerDto {
        log += "answer:${body.questionId}:${body.choiceId}"
        return onAnswer(body)
    }

    override suspend fun finish(sessionId: String, body: FinishRequest): FinishDto {
        log += "finish:${body.playerName}"
        return onFinish(body)
    }
}

val sampleCategories = listOf(
    CategoryDto("yazilim", "Yazılım", "Diller, araçlar ve kodlama kültürü", "code", "#3B82F6", 20),
    CategoryDto("fizik", "Fizik", "Kuvvet, enerji, ışık ve evren", "atom", "#EC4899", 20),
)
