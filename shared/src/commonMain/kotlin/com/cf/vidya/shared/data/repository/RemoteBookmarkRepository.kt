package com.cf.vidya.shared.data.repository

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.map
import com.cf.vidya.shared.data.remote.video.VideoApi
import com.cf.vidya.shared.domain.repository.BookmarkRepository

class RemoteBookmarkRepository(private val api: VideoApi) : BookmarkRepository {

    override suspend fun setBookmarked(videoId: String, bookmarked: Boolean): AppResult<Unit> =
        (if (bookmarked) api.bookmark(videoId) else api.removeBookmark(videoId)).map { }
}
