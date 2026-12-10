package com.cf.vidya.shared.data.repository

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.map
import com.cf.vidya.shared.core.network.mediaUrl
import com.cf.vidya.shared.data.remote.home.toDomain
import com.cf.vidya.shared.data.remote.me.MeApi
import com.cf.vidya.shared.data.remote.video.VideoApi
import com.cf.vidya.shared.domain.model.SavedVideo
import com.cf.vidya.shared.domain.repository.BookmarkRepository

class RemoteBookmarkRepository(
    private val videoApi: VideoApi,
    private val meApi: MeApi,
) : BookmarkRepository {

    override suspend fun getBookmarks(): AppResult<List<SavedVideo>> =
        meApi.getBookmarks().map { items ->
            items.map { dto ->
                SavedVideo(
                    videoId = dto.id,
                    title = dto.title,
                    thumbnailUrl = mediaUrl(dto.thumbnailUrl ?: dto.thumbnailPath).orEmpty(),
                    series = dto.series?.toDomain(),
                    episodeNumber = dto.episodeNumber,
                )
            }
        }

    override suspend fun setBookmarked(videoId: String, bookmarked: Boolean): AppResult<Unit> =
        (if (bookmarked) videoApi.bookmark(videoId) else videoApi.removeBookmark(videoId)).map { }
}
