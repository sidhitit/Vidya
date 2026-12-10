package com.cf.vidya.shared.core.network

import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.Page
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException

/**
 * Runs a request and converts the response envelope into an [AppResult].
 * Every API call goes through here, so errors are handled the same way everywhere.
 */
suspend inline fun <reified T> HttpClient.apiCall(request: HttpClient.() -> HttpResponse): AppResult<T> =
    apiEnvelope<T, T>(request) { data, _ -> data }

/** Like [apiCall], for list endpoints that page with a cursor: keeps the cursor for the next page. */
suspend inline fun <reified T> HttpClient.apiPage(request: HttpClient.() -> HttpResponse): AppResult<Page<T>> =
    apiEnvelope<List<T>, Page<T>>(request) { items, meta ->
        Page(items, nextCursor = meta?.nextCursor?.takeIf { meta.hasMore })
    }

suspend inline fun <reified T, R> HttpClient.apiEnvelope(
    request: HttpClient.() -> HttpResponse,
    convert: (data: T, meta: PageMeta?) -> R,
): AppResult<R> =
    try {
        val response = request()
        val envelope = response.body<ApiEnvelope<T>>()
        val data = envelope.data
        if (envelope.success && data != null) {
            AppResult.Success(convert(data, envelope.meta))
        } else {
            AppResult.Failure(envelope.error.toAppError(response.status.value))
        }
    } catch (e: CancellationException) {
        throw e // the screen was closed: let the coroutine stop
    } catch (e: IOException) {
        AppResult.Failure(AppError.Network) // no internet, timeout, server unreachable
    } catch (e: Exception) {
        AppResult.Failure(AppError.Unknown(e.message)) // e.g. the response wasn't the expected JSON
    }

/** Error codes the app reacts to specially; any other code keeps the server's own message. */
fun ApiErrorBody?.toAppError(httpStatus: Int): AppError = when (this?.code) {
    null -> AppError.Server(httpStatus)
    "UNAUTHORIZED", "SESSION_EXPIRED", "INVALID_REFRESH", "REFRESH_REUSE" -> AppError.Unauthorized
    else -> AppError.Api(code, message)
}
