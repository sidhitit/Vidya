package com.cf.vidya.shared.data.repository

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.network.createHttpClient
import com.cf.vidya.shared.data.remote.me.MeApi
import com.cf.vidya.shared.data.remote.video.VideoApi
import com.cf.vidya.shared.domain.model.SavedVideo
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

class RemoteBookmarkRepositoryTest {

    private val requestedPaths = mutableListOf<String>()

    private fun repository(body: String): RemoteBookmarkRepository {
        val http = createHttpClient(enableLogging = false, engine = MockEngine { request ->
            requestedPaths += request.url.encodedPath
            respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        })
        return RemoteBookmarkRepository(VideoApi(http), MeApi(http))
    }

    @Test
    fun savedVideos() = runTest {
        // A real GET /me/bookmarks item (trimmed), plus one video that isn't in a series.
        val result = repository(
            """{"success":true,"data":[
            {"id":"40","title":"CJP vs Delhi Police","duration_seconds":86,"is_free":true,
            "thumbnail_path":"thumbs/videos/40/1.jpg","thumbnail_url":"http://13.233.137.242:3001/media/thumbs/videos/40/1.jpg",
            "series_id":"7","episode_number":6,"episode_label":"EP06",
            "series":{"id":"7","title":"Professor Of How","cover_path":"covers/series/7/1.jpg",
            "cover_url":"http://13.233.137.242:3001/media/covers/series/7/1.jpg","status":"published"}},
            {"id":"11","title":"wednesday","thumbnail_path":"thumbs/videos/11/1.jpg",
            "series_id":null,"episode_number":null,"series":null}]}""",
        ).getBookmarks()

        val saved = assertIs<AppResult.Success<List<SavedVideo>>>(result).data
        assertEquals(
            SavedVideo(
                videoId = "40",
                title = "CJP vs Delhi Police",
                thumbnailUrl = "http://13.233.137.242:3001/media/thumbs/videos/40/1.jpg",
                series = SeriesPoster("7", "Professor Of How", "http://13.233.137.242:3001/media/covers/series/7/1.jpg"),
                episodeNumber = 6,
            ),
            saved[0],
        )
        assertEquals(null, saved[1].series)
        assertEquals("http://13.233.137.242:3001/media/thumbs/videos/11/1.jpg", saved[1].thumbnailUrl)
        assertEquals(listOf("/api/v1/me/bookmarks"), requestedPaths)
    }
}
