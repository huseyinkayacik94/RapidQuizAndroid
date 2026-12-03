package com.huseyink.rapidquiz.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Models mirror the v1 API JSON one-to-one (CLAUDE.md §5.3). Unknown fields are ignored by the Json
// config; fields the server may omit have defaults. Timestamps stay as ISO 8601 strings.

// ---- Shared ----

@Serializable
data class ChoiceDto(
    val id: Long,
    val text: String,
)

@Serializable
data class QuestionDto(
    val id: Long,
    val position: Int,
    val text: String,
    val choices: List<ChoiceDto>,
)

// ---- GET /config/ ----

@Serializable
data class ConfigDto(
    @SerialName("min_supported_version") val minSupportedVersion: String,
    @SerialName("latest_version") val latestVersion: String,
    @SerialName("total_questions") val totalQuestions: Int,
    @SerialName("time_limit_ms") val timeLimitMs: Int,
    @SerialName("answer_grace_ms") val answerGraceMs: Int,
)

// ---- GET /categories/ ----

@Serializable
data class CategoryDto(
    val slug: String,
    val name: String,
    val description: String,
    val icon: String,
    val color: String,
    @SerialName("total_questions") val totalQuestions: Int,
)

// ---- POST /sessions/ ----

@Serializable
data class SessionCreateRequest(
    val category: String,
)

@Serializable
data class CategoryRefDto(
    val slug: String,
    val name: String,
)

@Serializable
data class SessionCreatedDto(
    @SerialName("session_id") val sessionId: String,
    val category: CategoryRefDto,
    @SerialName("total_questions") val totalQuestions: Int,
    @SerialName("time_limit_ms") val timeLimitMs: Int,
    @SerialName("expires_at") val expiresAt: String,
    val question: QuestionDto,
)

// ---- GET /sessions/{id}/current/ ----

@Serializable
data class CurrentDto(
    @SerialName("session_id") val sessionId: String,
    @SerialName("total_questions") val totalQuestions: Int,
    @SerialName("time_limit_ms") val timeLimitMs: Int,
    @SerialName("remaining_ms") val remainingMs: Int,
    @SerialName("total_score") val totalScore: Int,
    @SerialName("expires_at") val expiresAt: String,
    val question: QuestionDto,
)

// ---- POST /sessions/{id}/answers/ ----

/**
 * [choiceId] is null when time ran out. It has no default on purpose: the body must always contain
 * `"choice_id": null`, otherwise the server answers 400 validation_error.
 */
@Serializable
data class AnswerRequest(
    @SerialName("question_id") val questionId: Long,
    @SerialName("choice_id") val choiceId: Long?,
)

@Serializable
data class SummaryDto(
    @SerialName("total_score") val totalScore: Int,
    @SerialName("correct_count") val correctCount: Int,
    @SerialName("total_questions") val totalQuestions: Int,
    /** Null when no question was answered in time. */
    @SerialName("average_elapsed_ms") val averageElapsedMs: Int? = null,
)

@Serializable
data class AnswerDto(
    @SerialName("is_correct") val isCorrect: Boolean,
    @SerialName("timed_out") val timedOut: Boolean,
    @SerialName("correct_choice_id") val correctChoiceId: Long,
    @SerialName("score_gained") val scoreGained: Int,
    @SerialName("total_score") val totalScore: Int,
    @SerialName("elapsed_ms") val elapsedMs: Int,
    val finished: Boolean,
    @SerialName("next_question") val nextQuestion: QuestionDto? = null,
    val summary: SummaryDto? = null,
)

// ---- POST /sessions/{id}/finish/ ----

@Serializable
data class FinishRequest(
    @SerialName("player_name") val playerName: String,
)

/**
 * One leaderboard row. Used by both /finish/ (where `is_you` is present) and /leaderboard/
 * (where it is absent, so it defaults to false).
 */
@Serializable
data class EntryDto(
    val rank: Int,
    @SerialName("player_name") val playerName: String,
    val score: Int,
    @SerialName("correct_count") val correctCount: Int,
    @SerialName("finished_at") val finishedAt: String,
    @SerialName("is_you") val isYou: Boolean = false,
)

@Serializable
data class FinishDto(
    val rank: Int,
    @SerialName("in_top_10") val inTop10: Boolean,
    @SerialName("total_score") val totalScore: Int,
    /** The name as cleaned by the server; show this, not what the user typed. */
    @SerialName("player_name") val playerName: String,
    val category: String,
    val leaderboard: List<EntryDto> = emptyList(),
)

// ---- GET /leaderboard/ ----

@Serializable
data class LeaderboardDto(
    /** Null for the "all" tab. */
    val category: String? = null,
    val period: String = "all",
    val leaderboard: List<EntryDto> = emptyList(),
)
