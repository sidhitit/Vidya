package com.cf.vidya.shared.data.repository

import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.network.ApiConfig
import com.cf.vidya.shared.core.network.createHttpClient
import com.cf.vidya.shared.data.remote.home.HomeApi
import com.cf.vidya.shared.data.remote.me.MeApi
import com.cf.vidya.shared.domain.model.ContinueWatching
import com.cf.vidya.shared.domain.model.HomeFeed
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
import kotlin.test.assertTrue

class RemoteSeriesRepositoryTest {

    private var requestedUrl: String? = null

    private fun repository(body: String, status: HttpStatusCode = HttpStatusCode.OK): RemoteSeriesRepository {
        val client = createHttpClient(enableLogging = false, engine = MockEngine { request ->
            requestedUrl = request.url.toString()
            respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
        })
        return RemoteSeriesRepository(HomeApi(client), MeApi(client))
    }

    @Test
    fun mapsNewSeriesAndContinueWatchingFromHome() = runTest {
        val result = repository(HOME_JSON).getHomeFeed()

        assertEquals(ApiConfig.BASE_URL + ApiConfig.API_PATH + "home", requestedUrl)
        val feed = assertIs<AppResult.Success<HomeFeed>>(result).data
        assertEquals(
            listOf(
                SeriesPoster("1", "Business Starter", "http://13.233.137.242:3001/media/covers/business-starter.jpg"),
                SeriesPoster("4", "Excel", ApiConfig.MEDIA_BASE_URL + "covers/excel.jpg"), // only a path, no leading slash
            ),
            feed.newSeries,
        )

        val video = feed.continueWatching.single().video
        assertEquals(ApiConfig.MEDIA_BASE_URL + "thumbs/english.jpg", video.thumbnailUrl)
        assertEquals(360, video.durationSeconds)
        assertEquals("Seekho Academy", video.creatorName)
        val resume = feed.continueWatching.single() // the finished video is left out
        assertEquals("2", resume.video.id)
        assertEquals(120, resume.positionSeconds)
        assertEquals(1f / 3, resume.progress)
    }

    @Test
    fun profileContinueWatchingIsTheUnfinishedHistory() = runTest {
        val result = repository(HISTORY_JSON).getContinueWatching()

        assertEquals(ApiConfig.BASE_URL + ApiConfig.API_PATH + "me/history", requestedUrl)
        val items = assertIs<AppResult.Success<List<ContinueWatching>>>(result).data
        assertEquals(listOf("2"), items.map { it.video.id })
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
          "continue_watching":[
            {"id":"2","title":"Spoken English Day 1","duration_seconds":360,"is_free":false,"thumbnail_path":"/thumbs/english.jpg",
             "creator":{"id":"1","name":"Seekho Academy"},
             "progress":{"position_seconds":120,"completed":false,"last_watched_at":"2026-11-26T08:38:56.162Z"}},
            {"id":"1","title":"Stock Market Basics","duration_seconds":420,"is_free":true,
             "progress":{"position_seconds":420,"completed":true,"last_watched_at":"2026-11-25T08:00:00.000Z"}}
          ],
          "trending":[
            {"id":"3","title":"Testing","slug":"testing","description":null,"language":"hi","duration_seconds":null,
             "is_free":false,"status":"published","thumbnail_path":"g.png","published_at":"2026-11-18T08:32:39.227Z",
             "creator":{"id":"2","name":"Business workshop","slug":"business-workshop","bio":null,"avatar_path":null},
             "category":{"id":"3","parent_id":null,"name":"Study","slug":"study","icon_path":null,"sort_order":0}},
            {"id":"2","title":"Spoken English Day 1","duration_seconds":360,"is_free":false,
             "thumbnail_path":"/thumbs/english.jpg","creator":{"id":"1","name":"Seekho Academy"}}
          ],
          "new_series":[
            {"id":"1","title":"Business Starter","slug":"business-starter","description":"Short business series.","language":"hi",
             "cover_path":"/covers/business-starter.jpg","cover_url":"http://13.233.137.242:3001/media/covers/business-starter.jpg",
             "status":"published","creator":{"id":"1","name":"Seekho Academy","slug":"seekho-academy"}},
            {"id":"4","title":"Excel","cover_path":"covers/excel.jpg"}
          ]
        }}"""

        // A real GET /me/history response shape.
        const val HISTORY_JSON = """
        {"success":true,"data":[
          {"id":"2","title":"Spoken English Day 1","duration_seconds":360,"is_free":false,"thumbnail_path":"/thumbs/english.jpg",
           "creator":{"id":"1","name":"Seekho Academy"},
           "progress":{"position_seconds":120,"completed":false,"last_watched_at":"2026-11-26T08:38:56.162Z"}},
          {"id":"1","title":"Stock Market Basics","duration_seconds":420,"is_free":true,
           "progress":{"position_seconds":420,"completed":true,"last_watched_at":"2026-11-25T08:00:00.000Z"}}
        ]}"""
    }
}
