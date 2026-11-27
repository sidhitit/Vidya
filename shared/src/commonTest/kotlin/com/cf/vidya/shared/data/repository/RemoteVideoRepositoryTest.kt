package com.cf.vidya.shared.data.repository

import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.network.createHttpClient
import com.cf.vidya.shared.data.remote.video.VideoApi
import com.cf.vidya.shared.domain.model.PlaybackSession
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RemoteVideoRepositoryTest {

    private val requests = mutableListOf<HttpRequestData>()

    private fun repository(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        RemoteVideoRepository(
            VideoApi(createHttpClient(enableLogging = false, engine = MockEngine { request ->
                requests += request
                respondJson(body, status)
            })),
        )

    private fun MockRequestHandleScope.respondJson(body: String, status: HttpStatusCode) =
        respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

    @Test
    fun videoTheUserMayWatch() = runTest {
        // A real GET /videos/8 response (trimmed).
        val result = repository(
            """{"success":true,"data":{"id":"8","title":"second","slug":"second","description":null,"language":"hi",
            "duration_seconds":null,"is_free":false,"status":"published",
            "thumbnail_path":"thumbs/videos/8/1795691732456.jpg",
            "creator":{"id":"2","name":"Business workshop","slug":"business-workshop"},
            "tags":[],"access":{"can_play":true,"reason":"open_access"},"progress":null,"bookmarked":false}}""",
        ).getVideo("8")

        val detail = (result as AppResult.Success).data
        assertEquals("second", detail.video.title)
        assertEquals("Business workshop", detail.video.creatorName)
        assertTrue(detail.video.thumbnailUrl.endsWith("/media/thumbs/videos/8/1795691732456.jpg"))
        assertTrue(detail.canPlay)
        assertNull(detail.lockReason)
        assertEquals("/api/v1/videos/8", requests.single().url.encodedPath)
    }

    @Test
    fun lockedVideoKeepsTheReason() = runTest {
        val result = repository(
            """{"success":true,"data":{"id":"8","title":"second",
            "access":{"can_play":false,"reason":"login_required"}}}""",
        ).getVideo("8")

        val detail = (result as AppResult.Success).data
        assertFalse(detail.canPlay)
        assertEquals("login_required", detail.lockReason)
    }

    @Test
    fun playbackLink() = runTest {
        // A real GET /videos/11/playback response (signature shortened).
        val result = repository(
            """{"success":true,"data":{"manifest_url":"http://13.233.137.242:3001/media/hls/videos/11/master.m3u8?exp=1795775157&sig=c89",
            "expires_at":"2026-11-27T10:25:57.000Z","resume_position_seconds":42,
            "cdn":{"path_prefix":"hls/videos/11","token":"0964"},"access":{"can_play":true,"reason":"open_access"}}}""",
        ).getPlayback("11")

        assertEquals(
            AppResult.Success(
                PlaybackSession(
                    manifestUrl = "http://13.233.137.242:3001/media/hls/videos/11/master.m3u8?exp=1795775157&sig=c89",
                    resumePositionSeconds = 42,
                ),
            ),
            result,
        )
    }

    @Test
    fun unknownVideoKeepsTheServerMessage() = runTest {
        val result = repository(
            """{"success":false,"error":{"code":"VIDEO_NOT_FOUND","message":"Video not found."}}""",
            HttpStatusCode.NotFound,
        ).getPlayback("999")

        assertEquals(AppResult.Failure(AppError.Api("VIDEO_NOT_FOUND", "Video not found.")), result)
    }

    @Test
    fun savesProgressWithItsDuration() = runTest {
        val result = repository("""{"success":true,"data":{}}""").saveProgress("11", 42, 180)

        assertEquals(AppResult.Success(Unit), result)
        val request = requests.single()
        assertEquals(HttpMethod.Put, request.method)
        assertEquals("/api/v1/videos/11/progress", request.url.encodedPath)
        assertEquals("""{"position_seconds":42,"duration_seconds":180}""", (request.body as TextContent).text)
    }

    @Test
    fun unknownDurationIsLeftOut() = runTest {
        // The API rejects duration_seconds below 1, so a missing length must not be sent as 0.
        repository("""{"success":true,"data":{}}""").saveProgress("8", 10, null)

        assertEquals("""{"position_seconds":10}""", (requests.single().body as TextContent).text)
    }
}
