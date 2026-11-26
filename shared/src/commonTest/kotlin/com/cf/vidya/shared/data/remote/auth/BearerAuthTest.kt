package com.cf.vidya.shared.data.remote.auth

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.network.apiCall
import com.cf.vidya.shared.core.network.createHttpClient
import com.cf.vidya.shared.core.session.SessionEvents
import com.cf.vidya.shared.data.local.AuthTokens
import com.cf.vidya.shared.data.local.TokenStore
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.json.JsonElement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** The Auth plugin against a fake server that, like the real one, answers 401 with no WWW-Authenticate header. */
class BearerAuthTest {

    private class MemoryTokenStore : TokenStore {
        var tokens: AuthTokens? = null
        override fun save(tokens: AuthTokens) { this.tokens = tokens }
        override fun get() = tokens
        override fun clear() { tokens = null }
    }

    private val tokenStore = MemoryTokenStore().apply { save(AuthTokens("old-access", "old-refresh")) }
    private val sessionEvents = SessionEvents()
    private val requests = mutableListOf<HttpRequestData>()

    private fun client(reply: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        createHttpClient(
            enableLogging = false,
            engine = MockEngine { request ->
                requests += request
                reply(request)
            },
            auth = { installBearerAuth(tokenStore, sessionEvents) },
        )

    private fun MockRequestHandleScope.json(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

    /** /me works only with "new-access"; refresh gives the new pair. */
    private suspend fun MockRequestHandleScope.server(request: HttpRequestData): HttpResponseData =
        when (request.url.encodedPath) {
            "/api/v1/auth/token/refresh" -> json(
                """{"success":true,"data":{"accessToken":"new-access","refreshToken":"new-refresh","expiresIn":900,"tokenType":"Bearer"}}""",
            )
            else -> if (request.headers[HttpHeaders.Authorization] == "Bearer new-access") {
                json("""{"success":true,"data":{"id":"1"}}""")
            } else {
                json("""{"success":false,"error":{"code":"UNAUTHORIZED","message":"Token expired."}}""", HttpStatusCode.Unauthorized)
            }
        }

    private val refreshCalls get() = requests.count { it.url.encodedPath.endsWith("auth/token/refresh") }

    @Test
    fun expiredTokenIsRefreshedAndTheCallRetried() = runTest {
        val client = client { server(it) }

        val result = client.apiCall<JsonElement> { get("me") }

        assertIs<AppResult.Success<JsonElement>>(result)
        assertEquals(AuthTokens("new-access", "new-refresh"), tokenStore.tokens) // rotated pair saved
        assertEquals(listOf("/api/v1/me", "/api/v1/auth/token/refresh", "/api/v1/me"), requests.map { it.url.encodedPath })
        assertEquals("Bearer old-access", requests[0].headers[HttpHeaders.Authorization])
        val refresh = requests[1]
        assertNull(refresh.headers[HttpHeaders.Authorization]) // refresh call carries no access token
        assertEquals("""{"refreshToken":"old-refresh"}""", refresh.body.toByteArray().decodeToString())
    }

    @Test
    fun rejectedRefreshTokenEndsTheSession() = runTest {
        val client = client { request ->
            if (request.url.encodedPath.endsWith("auth/token/refresh")) {
                json("""{"success":false,"error":{"code":"REFRESH_REUSE","message":"Refresh token reuse detected."}}""", HttpStatusCode.Unauthorized)
            } else {
                server(request)
            }
        }
        val result = client.apiCall<JsonElement> { get("me") }

        assertIs<AppResult.Failure>(result)
        assertNull(tokenStore.tokens)
        sessionEvents.expired.first() // the UI is told to show Login (waits here if it wasn't)
        assertEquals(1, refreshCalls)
    }

    @Test
    fun noInternetDuringRefreshKeepsTheSession() = runTest {
        val client = client { request ->
            if (request.url.encodedPath.endsWith("auth/token/refresh")) throw IOException("offline") else server(request)
        }

        client.apiCall<JsonElement> { get("me") }

        assertEquals(AuthTokens("old-access", "old-refresh"), tokenStore.tokens)
    }

    @Test
    fun callsThatFailTogetherShareOneRefresh() = runTest {
        val client = client { request ->
            delay(10) // keep both first calls in flight at the same time
            server(request)
        }

        val results = List(3) { async { client.apiCall<JsonElement> { get("me") } } }.awaitAll()

        results.forEach { assertIs<AppResult.Success<JsonElement>>(it) }
        assertEquals(1, refreshCalls) // a second refresh with the same token would be REFRESH_REUSE
    }
}
