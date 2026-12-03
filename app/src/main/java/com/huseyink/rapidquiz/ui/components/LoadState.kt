package com.huseyink.rapidquiz.ui.components

import com.huseyink.rapidquiz.data.ApiError

/** Loading / error / content state of one screen section backed by an API call. */
sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Error(val error: ApiError) : LoadState<Nothing>
    data class Content<T>(val data: T) : LoadState<T>
}

fun <T> Result<T>.toLoadState(): LoadState<T> = fold(
    onSuccess = { LoadState.Content(it) },
    // Every failure from QuizRepository is an ApiError; anything else is treated as a generic error.
    onFailure = { LoadState.Error(it as? ApiError ?: ApiError(ApiError.ERROR, "", cause = it)) },
)
