package com.nuvio.tv.data.repository

sealed interface ContentResult<out T> {
    data class Success<T>(
        val value: T,
        val isStale: Boolean = false
    ) : ContentResult<T>

    data class Failure(
        val error: ContentError
    ) : ContentResult<Nothing>
}

sealed interface ContentError {
    data object NetworkUnavailable : ContentError
    data object TimedOut : ContentError
    data class Http(val statusCode: Int) : ContentError
    data object Unauthorized : ContentError
    data object InvalidResponse : ContentError
    data object InvalidContent : ContentError
    data object Unknown : ContentError
}
