package com.cf.vidya.shared.data.remote.explore

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.Page
import com.cf.vidya.shared.core.network.apiCall
import com.cf.vidya.shared.core.network.apiPage
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter

/**
 * Explore's short preview clips. Both work without a login, and playing a clip
 * doesn't count toward the free limit or watch history.
 */
class ExploreApi(private val client: HttpClient) {

    suspend fun getClips(cursor: String?, limit: Int): AppResult<Page<ExploreClipDto>> = client.apiPage {
        get("explore") {
            parameter("limit", limit)
            cursor?.let { parameter("cursor", it) }
        }
    }

    /** A fresh signed link for one clip, for when its old link has expired. */
    suspend fun getClipPlayback(id: String): AppResult<ExplorePlaybackDto> =
        client.apiCall { get("explore/$id/playback") }
}
