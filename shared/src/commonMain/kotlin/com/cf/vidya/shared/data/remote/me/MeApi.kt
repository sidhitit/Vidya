package com.cf.vidya.shared.data.remote.me

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.network.apiCall
import com.cf.vidya.shared.data.remote.home.VideoDto
import io.ktor.client.HttpClient
import io.ktor.client.request.get

/** The signed-in user's own data. All of these need the login token (the Auth plugin adds it). */
class MeApi(private val client: HttpClient) {

    suspend fun getMe(): AppResult<MeDto> = client.apiCall { get("me") }

    /** Videos the user has watched, most recent first, each with its progress. */
    suspend fun getHistory(): AppResult<List<VideoDto>> = client.apiCall { get("me/history") }

    /** Saved videos (My Library), most recently saved first. */
    suspend fun getBookmarks(): AppResult<List<SavedVideoDto>> = client.apiCall { get("me/bookmarks") }
}
