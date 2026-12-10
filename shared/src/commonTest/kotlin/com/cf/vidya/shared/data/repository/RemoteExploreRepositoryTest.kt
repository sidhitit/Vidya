package com.cf.vidya.shared.data.repository

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.Page
import com.cf.vidya.shared.core.network.createHttpClient
import com.cf.vidya.shared.data.remote.explore.ExploreApi
import com.cf.vidya.shared.data.remote.me.MeApi
import com.cf.vidya.shared.data.remote.video.VideoApi
import com.cf.vidya.shared.domain.model.ExploreClip
import com.cf.vidya.shared.domain.model.SeriesPoster
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class RemoteExploreRepositoryTest {

    private val requests = mutableListOf<String>()

    private fun client(body: String) = createHttpClient(enableLogging = false, engine = MockEngine { request ->
        requests += "${request.method.value} ${request.url.encodedPath}${request.url.encodedQuery.let { if (it.isEmpty()) "" else "?$it" }}"
        respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
    })

    private fun explore(body: String) = RemoteExploreRepository(ExploreApi(client(body)))

    @Test
    fun clips() = runTest {
        // A real GET /explore response (one item, link shortened).
        val result = explore(
            """{"success":true,"data":[{"id":"2",
            "preview_url":"http://13.233.137.242:3001/media/hls/previews/2/master.m3u8?exp=1&sig=a",
            "preview_expires_at":"2026-12-09T16:54:11.000Z",
            "thumbnail_url":"http://13.233.137.242:3001/media/thumbs/previews/2/1.jpg",
            "duration_seconds":3,"bookmarked":true,
            "series":{"id":"7","title":"Professor Of How","cover_url":"http://13.233.137.242:3001/media/covers/series/7/1.jpg"},
            "episode":{"video_id":"35","episode_number":1}}],
            "meta":{"nextCursor":"abc","hasMore":true,"limit":10}}""",
        ).getClips(cursor = null)

        val page = assertIs<AppResult.Success<Page<ExploreClip>>>(result).data
        assertEquals(
            ExploreClip(
                id = "2",
                videoId = "35",
                episodeNumber = 1,
                series = SeriesPoster("7", "Professor Of How", "http://13.233.137.242:3001/media/covers/series/7/1.jpg"),
                clipUrl = "http://13.233.137.242:3001/media/hls/previews/2/master.m3u8?exp=1&sig=a",
                thumbnailUrl = "http://13.233.137.242:3001/media/thumbs/previews/2/1.jpg",
                isSaved = true,
            ),
            page.items.single(),
        )
        assertEquals("abc", page.nextCursor)
        assertEquals(listOf("GET /api/v1/explore?limit=10"), requests)
    }

    @Test
    fun lastPageHasNoCursor() = runTest {
        val result = explore("""{"success":true,"data":[],"meta":{"nextCursor":"abc","hasMore":false,"limit":10}}""")
            .getClips(cursor = "xyz")

        assertNull(assertIs<AppResult.Success<Page<ExploreClip>>>(result).data.nextCursor)
        assertEquals(listOf("GET /api/v1/explore?limit=10&cursor=xyz"), requests)
    }

    @Test
    fun freshLink() = runTest {
        val result = explore(
            """{"success":true,"data":{"id":"2","preview_url":"https://cdn/new.m3u8","expires_at":"2026-12-09T16:54:22.000Z"}}""",
        ).refreshClipUrl("2")

        assertEquals(AppResult.Success("https://cdn/new.m3u8"), result)
        assertEquals(listOf("GET /api/v1/explore/2/playback"), requests)
    }

    @Test
    fun bookmarkAndRemove() = runTest {
        val http = client("""{"success":true,"data":{"bookmarked":true}}""")
        val bookmarks = RemoteBookmarkRepository(VideoApi(http), MeApi(http))

        assertEquals(AppResult.Success(Unit), bookmarks.setBookmarked("35", true))
        assertEquals(AppResult.Success(Unit), bookmarks.setBookmarked("35", false))
        assertEquals(listOf("PUT /api/v1/videos/35/bookmark", "DELETE /api/v1/videos/35/bookmark"), requests)
    }
}
