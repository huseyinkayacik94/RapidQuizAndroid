package com.huseyink.rapidquiz.data

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import retrofit2.HttpException
import java.io.IOException

/**
 * Every failure the data layer reports (CLAUDE.md §6). Behavior is chosen by [code];
 * [message] is the server's Turkish text and may be shown to the user. For client-side
 * errors ([NETWORK_ERROR], unparseable bodies) [message] is empty: the UI shows its own text.
 */
class ApiError(
    val code: String,
    override val message: String,
    val status: Int? = null,
    val fields: Map<String, List<String>>? = null,
    /** Seconds to wait, for 429 rate_limited. */
    val retryAfter: Int? = null,
    cause: Throwable? = null,
) : Exception(message, cause) {

    override fun toString(): String = "ApiError(code=$code, status=$status, message=$message)"

    companion object {
        const val VALIDATION_ERROR = "validation_error"
        const val NOT_FOUND = "not_found"
        const val WRONG_QUESTION = "wrong_question"
        const val QUESTION_NOT_SERVED = "question_not_served"
        const val ALREADY_FINISHED = "already_finished"
        const val QUIZ_NOT_COMPLETED = "quiz_not_completed"
        const val SESSION_EXPIRED = "session_expired"
        const val RATE_LIMITED = "rate_limited"

        /** Generic server error, or a body that could not be understood. */
        const val ERROR = "error"

        /** Client side: no connection or timeout. */
        const val NETWORK_ERROR = "network_error"

        /**
         * Converts any throwable from a Retrofit call into an [ApiError].
         * [CancellationException] must never reach here; callers rethrow it.
         */
        fun from(throwable: Throwable, json: Json): ApiError = when (throwable) {
            is ApiError -> throwable
            is HttpException -> fromHttp(throwable, json)
            // Includes timeouts (SocketTimeoutException) and no connection (UnknownHost/Connect).
            is IOException -> ApiError(code = NETWORK_ERROR, message = "", cause = throwable)
            // A 2xx body that is not the expected JSON (e.g. the web site's index.html).
            is SerializationException, is IllegalArgumentException ->
                ApiError(code = ERROR, message = "", cause = throwable)
            else -> ApiError(code = ERROR, message = "", cause = throwable)
        }

        private fun fromHttp(e: HttpException, json: Json): ApiError {
            val status = e.code()
            val headerRetryAfter = e.response()?.headers()?.get("Retry-After")?.trim()?.toIntOrNull()
            val raw = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
            val error = raw?.let { parseErrorObject(it, json) }
                ?: return ApiError(
                    code = ERROR,
                    message = "",
                    status = status,
                    retryAfter = headerRetryAfter,
                    cause = e,
                )

            return ApiError(
                code = error.string("code") ?: ERROR,
                message = error.string("message").orEmpty(),
                status = status,
                fields = (error["fields"] as? JsonObject)?.let(::parseFields),
                retryAfter = (error["retry_after"] as? JsonPrimitive)?.intOrNull ?: headerRetryAfter,
                cause = e,
            )
        }

        /** Returns the inner `error` object of `{ "error": { ... } }`, or null if the body is not that shape. */
        private fun parseErrorObject(body: String, json: Json): JsonObject? = runCatching {
            json.parseToJsonElement(body).jsonObject["error"]?.jsonObject
        }.getOrNull()

        private fun JsonObject.string(key: String): String? =
            (this[key] as? JsonPrimitive)?.contentOrNull

        /** `{"player_name": ["..."]}`; a bare string value is accepted too. */
        private fun parseFields(obj: JsonObject): Map<String, List<String>> =
            obj.mapValues { (_, value) ->
                when (value) {
                    is JsonArray -> value.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                    is JsonPrimitive -> listOfNotNull(value.contentOrNull)
                    else -> emptyList()
                }
            }
    }
}

/**
 * Runs an API call and wraps the outcome. Cancellation is rethrown so coroutines stop cleanly.
 */
internal suspend inline fun <T> apiCall(json: Json, block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(ApiError.from(e, json))
    }

/** The [ApiError] of a failed result (every failure from [QuizRepository] is one). */
val Result<*>.apiError: ApiError?
    get() = exceptionOrNull() as? ApiError
