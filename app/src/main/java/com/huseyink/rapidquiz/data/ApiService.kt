package com.huseyink.rapidquiz.data

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * v1 API (CLAUDE.md §5.2). Base URL ends with "/", so paths here must NOT start with "/".
 */
interface ApiService {

    @GET("config/")
    suspend fun config(): ConfigDto

    @GET("categories/")
    suspend fun categories(): List<CategoryDto>

    @POST("sessions/")
    suspend fun createSession(@Body body: SessionCreateRequest): SessionCreatedDto

    /** Starts the server-side timer for the current question; calling again does not reset it. */
    @GET("sessions/{sessionId}/current/")
    suspend fun current(@Path("sessionId") sessionId: String): CurrentDto

    @POST("sessions/{sessionId}/answers/")
    suspend fun answer(
        @Path("sessionId") sessionId: String,
        @Body body: AnswerRequest,
    ): AnswerDto

    @POST("sessions/{sessionId}/finish/")
    suspend fun finish(
        @Path("sessionId") sessionId: String,
        @Body body: FinishRequest,
    ): FinishDto

    /** [category] is a slug or "all". */
    @GET("leaderboard/")
    suspend fun leaderboard(
        @Query("category") category: String,
        @Query("period") period: String = "all",
        @Query("limit") limit: Int = 10,
    ): LeaderboardDto
}
