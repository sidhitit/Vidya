package com.cf.vidya.shared.data.repository

import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.network.ApiConfig
import com.cf.vidya.shared.core.network.createHttpClient
import com.cf.vidya.shared.data.remote.home.HomeApi
import com.cf.vidya.shared.domain.model.HomeFeed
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
import kotlin.test.assertTrue

class RemoteSeriesRepositoryTest {

    private var requestedUrl: String? = null

    private fun repository(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        RemoteSeriesRepository(
            HomeApi(createHttpClient(enableLogging = false, engine = MockEngine { request ->
                requestedUrl = request.url.toString()
                respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
            })),
        )

    @Test
    fun mapsTrendingVideosFromHome() = runTest {
        val result = repository(HOME_JSON).getHomeFeed()

        assertEquals(ApiConfig.BASE_URL + ApiConfig.API_PATH + "home", requestedUrl)
        val feed = assertIs<AppResult.Success<HomeFeed>>(result).data
        assertEquals(listOf("3", "2"), feed.trending.map { it.id })

        val first = feed.trending[0]
        assertEquals("Testing", first.title)
        assertNull(first.durationSeconds) // null in real data: must not crash
        assertEquals(false, first.isFree)
        assertEquals(ApiConfig.MEDIA_BASE_URL + "g.png", first.thumbnailUrl) // no leading slash in the API

        val second = feed.trending[1]
        assertEquals(ApiConfig.MEDIA_BASE_URL + "thumbs/english.jpg", second.thumbnailUrl)
        assertEquals(360, second.durationSeconds)
        assertEquals("Seekho Academy", second.creatorName)
        assertTrue(feed.continueWatching.isEmpty())
    }

    @Test
    fun serverErrorBecomesAppError() = runTest {
        val result = repository("""{"success":false}""", HttpStatusCode.InternalServerError).getHomeFeed()

        assertEquals(AppError.Server(500), assertIs<AppResult.Failure>(result).error)
    }

    private companion object {
        // Trimmed from a real staging response; unused keys (banners etc.) are kept to prove they're ignored.
        const val HOME_JSON = """
        {"success":true,"data":{
          "banners":[{"id":"1","title":"Start Learning","image_path":"/banners/home.jpg","target_type":"series","target_id":"1","target_url":null}],
          "categories":[{"id":"1","name":"Business","slug":"business","icon_path":"/icons/business.png"}],
          "continue_watching":[],
          "trending":[
            {"id":"3","title":"Testing","slug":"testing","description":null,"language":"hi","duration_seconds":null,
             "is_free":false,"status":"published","thumbnail_path":"g.png","published_at":"2026-11-18T08:32:39.227Z",
             "creator":{"id":"2","name":"Business workshop","slug":"business-workshop","bio":null,"avatar_path":null},
             "category":{"id":"3","parent_id":null,"name":"Study","slug":"study","icon_path":null,"sort_order":0}},
            {"id":"2","title":"Spoken English Day 1","duration_seconds":360,"is_free":false,
             "thumbnail_path":"/thumbs/english.jpg","creator":{"id":"1","name":"Seekho Academy"}}
          ],
          "new_series":[]
        }}"""
    }
}
