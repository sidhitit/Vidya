package com.cf.vidya.shared.data.remote.video

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.network.apiCall
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import kotlinx.serialization.json.JsonElement

/** The /videos/:id endpoints: details, playback, progress and bookmarks. The Auth plugin adds the login token. */
class VideoApi(private val client: HttpClient) {

    suspend fun getVideo(id: String): AppResult<VideoDetailDto> = client.apiCall { get("videos/$id") }

    /** Needs a login even for free videos. Call it right before playing: the link expires. */
    suspend fun getPlayback(id: String): AppResult<PlaybackDto> = client.apiCall { get("videos/$id/playback") }

    /** Saves where the user stopped, so Continue Watching can resume there. The response body isn't used. */
    suspend fun saveProgress(id: String, request: SaveProgressRequest): AppResult<JsonElement> =
        client.apiCall { put("videos/$id/progress") { setBody(request) } }

    /** Saves the video to My Library. Returns {"bookmarked": true}, which isn't used. */
    suspend fun bookmark(id: String): AppResult<JsonElement> = client.apiCall { put("videos/$id/bookmark") }

    suspend fun removeBookmark(id: String): AppResult<JsonElement> = client.apiCall { delete("videos/$id/bookmark") }
}
