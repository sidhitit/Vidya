package com.cf.vidya.shared.data.repository

import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.network.createHttpClient
import com.cf.vidya.shared.data.remote.me.MeApi
import com.cf.vidya.shared.domain.model.UserProfile
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class RemoteProfileRepositoryTest {

    private fun repository(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        RemoteProfileRepository(
            MeApi(createHttpClient(enableLogging = false, engine = MockEngine {
                respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
            })),
        )

    @Test
    fun freeUser() = runTest {
        // A real GET /me response for a new account.
        val result = repository(
            """{"success":true,"data":{"id":"16","phone":"9876543298","name":null,"preferred_language":"hi",
            "status":"active","access":{"has_access":false,"access_ends_at":null,
            "free_videos_remaining_today":3,"free_videos_limit":3},"created_at":"2026-11-26T08:38:49.374Z"}}""",
        ).getProfile()

        assertEquals(AppResult.Success(UserProfile(id = "16", isPremium = false)), result)
    }

    @Test
    fun userWithAPlanIsPremium() = runTest {
        val result = repository(
            """{"success":true,"data":{"id":"7","phone":"9876543210",
            "access":{"has_access":true,"access_ends_at":"2026-12-26T00:00:00.000Z"}}}""",
        ).getProfile()

        assertEquals(AppResult.Success(UserProfile(id = "7", isPremium = true)), result)
    }

    @Test
    fun signedOutIsUnauthorized() = runTest {
        val result = repository(
            """{"success":false,"error":{"code":"UNAUTHORIZED","message":"Missing access token."}}""",
            HttpStatusCode.Unauthorized,
        ).getProfile()

        assertEquals(AppResult.Failure(AppError.Unauthorized), result)
    }
}
