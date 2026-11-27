package com.cf.vidya.shared.data.repository

import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.network.createHttpClient
import com.cf.vidya.shared.data.remote.series.SeriesApi
import com.cf.vidya.shared.domain.model.Episode
import com.cf.vidya.shared.domain.model.SeriesDetail
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class RemoteSeriesDetailRepositoryTest {

    private val requestedPaths = mutableListOf<String>()

    private fun repository(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        RemoteSeriesDetailRepository(
            SeriesApi(createHttpClient(enableLogging = false, engine = MockEngine { request ->
                requestedPaths += request.url.encodedPath
                respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
            })),
        )

    @Test
    fun series() = runTest {
        // A real GET /series/1 response (trimmed).
        val result = repository(
            """{"success":true,"data":{"id":"1","title":"Business Starter","slug":"business-starter",
            "description":"Short business series.","language":"hi","cover_path":"/covers/business-starter.jpg",
            "cover_url":"http://13.233.137.242:3001/media/covers/business-starter.jpg","status":"published",
            "creator":{"id":"1","name":"Seekho Academy","slug":"seekho-academy"}}}""",
        ).getSeries("1")

        val series = assertIs<AppResult.Success<SeriesDetail>>(result).data
        assertEquals("Business Starter", series.title)
        assertEquals("Short business series.", series.description)
        assertEquals("http://13.233.137.242:3001/media/covers/business-starter.jpg", series.coverUrl)
        assertEquals("Seekho Academy", series.creatorName)
        assertEquals(listOf("/api/v1/series/1"), requestedPaths)
    }

    @Test
    fun coverFallsBackToThePath() = runTest {
        val result = repository(
            """{"success":true,"data":{"id":"1","title":"Business Starter","cover_path":"/covers/a.jpg"}}""",
        ).getSeries("1")

        assertTrue(assertIs<AppResult.Success<SeriesDetail>>(result).data.coverUrl.endsWith("/media/covers/a.jpg"))
    }

    @Test
    fun episodesWithTheVideoNested() = runTest {
        val result = repository(
            """{"success":true,"data":[
              {"episode_number":1,"video":{"id":"11","title":"wednesday","duration_seconds":1110,"thumbnail_path":"thumbs/11.jpg"}},
              {"episode_number":2,"video":{"id":"8","title":"second"}}
            ]}""",
        ).getEpisodes("1")

        val episodes = assertIs<AppResult.Success<List<Episode>>>(result).data
        assertEquals(listOf(1 to "11", 2 to "8"), episodes.map { it.number to it.video.id })
        assertEquals(1110, episodes[0].video.durationSeconds)
        assertTrue(episodes[0].video.thumbnailUrl.endsWith("/media/thumbs/11.jpg"))
        assertEquals(listOf("/api/v1/series/1/episodes"), requestedPaths)
    }

    @Test
    fun episodesWithTheVideoFieldsAtTheTop() = runTest {
        val result = repository(
            """{"success":true,"data":[
              {"episode_number":1,"id":"11","title":"wednesday","duration_seconds":1110},
              {"id":"8","title":"second"},
              {"episode_number":3}
            ]}""",
        ).getEpisodes("1")

        val episodes = assertIs<AppResult.Success<List<Episode>>>(result).data
        // A missing number falls back to the position; an item without a video is skipped.
        assertEquals(listOf(1 to "11", 2 to "8"), episodes.map { it.number to it.video.id })
        assertEquals("wednesday", episodes[0].video.title)
    }

    @Test
    fun unknownSeriesKeepsTheServerMessage() = runTest {
        val result = repository(
            """{"success":false,"error":{"code":"SERIES_NOT_FOUND","message":"Series not found."}}""",
            HttpStatusCode.NotFound,
        ).getSeries("2")

        assertEquals(AppResult.Failure(AppError.Api("SERIES_NOT_FOUND", "Series not found.")), result)
    }
}
