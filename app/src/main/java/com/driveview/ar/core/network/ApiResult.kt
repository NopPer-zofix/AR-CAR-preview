package com.driveview.ar.core.network

import java.io.IOException
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException

sealed interface ApiResult<out T> {
    data class Success<T>(val value: T) : ApiResult<T>

    /** The API answered with an error status. [fields] names the invalid ones when the status is 422. */
    data class Rejected(val status: Int, val fields: Set<String> = emptySet()) : ApiResult<Nothing>

    /** No usable answer: no connection, a timeout or a response the app cannot read. */
    data object Unreachable : ApiResult<Nothing>
}

inline fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> = when (this) {
    is ApiResult.Success -> ApiResult.Success(transform(value))
    is ApiResult.Rejected -> this
    ApiResult.Unreachable -> ApiResult.Unreachable
}

suspend fun <T> apiCall(call: suspend () -> T): ApiResult<T> = try {
    ApiResult.Success(call())
} catch (error: HttpException) {
    ApiResult.Rejected(error.code(), invalidFields(error.response()?.errorBody()?.string().orEmpty()))
} catch (_: IOException) {
    ApiResult.Unreachable
} catch (_: SerializationException) {
    ApiResult.Unreachable
}

@Serializable
private data class ErrorBody(val errors: List<FieldError> = emptyList())

@Serializable
private data class FieldError(val field: String? = null)

private val errorJson = Json { ignoreUnknownKeys = true }

private fun invalidFields(body: String): Set<String> = try {
    errorJson.decodeFromString<ErrorBody>(body).errors.mapNotNull { it.field }.toSet()
} catch (_: SerializationException) {
    // A proxy in front of the API may answer with a page instead of JSON.
    emptySet()
}
