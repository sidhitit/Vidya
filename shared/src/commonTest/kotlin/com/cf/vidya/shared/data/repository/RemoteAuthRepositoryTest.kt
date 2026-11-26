package com.cf.vidya.shared.data.repository

import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.network.createHttpClient
import com.cf.vidya.shared.core.session.SessionEvents
import com.cf.vidya.shared.data.local.AuthTokens
import com.cf.vidya.shared.data.local.DeviceInfo
import com.cf.vidya.shared.data.local.TokenStore
import com.cf.vidya.shared.data.remote.auth.AuthApi
import com.cf.vidya.shared.data.remote.auth.installBearerAuth
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RemoteAuthRepositoryTest {

    private class MemoryTokenStore : TokenStore {
        var tokens: AuthTokens? = null
        override fun save(tokens: AuthTokens) { this.tokens = tokens }
        override fun get() = tokens
        override fun clear() { tokens = null }
    }

    private object TestDevice : DeviceInfo {
        override val deviceId = "device-1"
        override val deviceName = "Test Phone"
        override val platform = "android"
    }

    private val tokenStore = MemoryTokenStore()
    private val requests = mutableListOf<HttpRequestData>()

    /** A repository talking to a fake server that answers every request with [reply]. */
    private fun repository(reply: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        RemoteAuthRepository(
            api = AuthApi(
                createHttpClient(
                    enableLogging = false,
                    engine = MockEngine { request ->
                        requests += request
                        reply(request)
                    },
                    // Same token handling as the app, so the tests see the real headers.
                    auth = { installBearerAuth(tokenStore, SessionEvents()) },
                ),
            ),
            tokenStore = tokenStore,
            device = TestDevice,
        )

    private fun MockRequestHandleScope.json(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

    @Test
    fun verifySendsPhoneCodeAndDeviceThenSavesTokens() = runTest {
        val repo = repository {
            json(
                """{"success":true,"data":{"accessToken":"access-1","refreshToken":"refresh-1",
                "expiresIn":900,"tokenType":"Bearer",
                "user":{"id":"1","phone":"9876543210","name":null,"preferredLanguage":"hi"}}}""",
            )
        }

        val result = repo.verifyOtp("9876543210", "123456")

        assertEquals(AppResult.Success(Unit), result)
        assertEquals(AuthTokens("access-1", "refresh-1"), tokenStore.tokens)
        val request = requests.single()
        assertEquals("/api/v1/auth/otp/verify", request.url.encodedPath)
        val body = request.body.toByteArray().decodeToString()
        assertTrue("\"code\":\"123456\"" in body && "\"deviceId\":\"device-1\"" in body, body)
    }

    @Test
    fun serverErrorKeepsItsCodeAndMessageAndSavesNothing() = runTest {
        val repo = repository {
            json(
                """{"success":false,"error":{"code":"OTP_EXPIRED","message":"OTP expired. Please request a new one."}}""",
                HttpStatusCode.Unauthorized,
            )
        }

        val result = repo.verifyOtp("9876543210", "000000")

        assertEquals(AppResult.Failure(AppError.Api("OTP_EXPIRED", "OTP expired. Please request a new one.")), result)
        assertNull(tokenStore.tokens)
    }

    @Test
    fun noConnectionIsANetworkError() = runTest {
        val repo = repository { throw IOException("unreachable") }

        assertEquals(AppResult.Failure(AppError.Network), repo.sendOtp("9876543210"))
    }

    @Test
    fun responseThatIsNotTheEnvelopeIsAnErrorNotACrash() = runTest {
        val repo = repository { respond("<html>Bad Gateway</html>", HttpStatusCode.BadGateway) }

        assertTrue((repo.sendOtp("9876543210") as AppResult.Failure).error is AppError.Unknown)
    }

    @Test
    fun logoutEndsTheServerSessionAndClearsTokensEvenIfTheServerFails() = runTest {
        tokenStore.save(AuthTokens("access-1", "refresh-1"))
        val repo = repository { json("""{"success":false}""", HttpStatusCode.InternalServerError) }

        assertEquals(AppResult.Success(Unit), repo.logout())
        assertNull(tokenStore.tokens)
        val request = requests.single()
        assertEquals("/api/v1/auth/logout", request.url.encodedPath)
        assertEquals("Bearer access-1", request.headers[HttpHeaders.Authorization])
    }

    @Test
    fun wrongOtpSendsNoTokenAndDoesNotTriggerARefresh() = runTest {
        tokenStore.save(AuthTokens("old-access", "old-refresh")) // e.g. left over from a previous session
        val repo = repository {
            json("""{"success":false,"error":{"code":"OTP_INVALID","message":"Incorrect OTP."}}""", HttpStatusCode.Unauthorized)
        }

        repo.verifyOtp("9876543210", "000000")

        val request = requests.single() // no refresh call after the 401
        assertNull(request.headers[HttpHeaders.Authorization])
    }

    @Test
    fun isLoggedInFollowsTheSavedSession() = runTest {
        val repo = repository { json("""{"success":true,"data":{}}""") }
        assertEquals(false, repo.isLoggedIn())

        tokenStore.save(AuthTokens("access-1", "refresh-1"))
        assertEquals(true, repo.isLoggedIn())

        repo.logout()
        assertEquals(false, repo.isLoggedIn())
    }
}
