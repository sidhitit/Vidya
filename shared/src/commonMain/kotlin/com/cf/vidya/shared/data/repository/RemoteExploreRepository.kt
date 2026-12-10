package com.cf.vidya.shared.data.repository

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.Page
import com.cf.vidya.shared.core.map
import com.cf.vidya.shared.core.network.mediaUrl
import com.cf.vidya.shared.data.remote.explore.ExploreApi
import com.cf.vidya.shared.domain.model.ExploreClip
import com.cf.vidya.shared.domain.model.SeriesPoster
import com.cf.vidya.shared.domain.repository.ExploreRepository

class RemoteExploreRepository(private val api: ExploreApi) : ExploreRepository {

    override suspend fun getClips(cursor: String?): AppResult<Page<ExploreClip>> =
        api.getClips(cursor, PAGE_SIZE).map { page ->
            Page(
                items = page.items.map { dto ->
                    ExploreClip(
                        id = dto.id,
                        videoId = dto.episode.videoId,
                        episodeNumber = dto.episode.episodeNumber,
                        series = SeriesPoster(
                            id = dto.series.id,
                            title = dto.series.title,
                            posterUrl = mediaUrl(dto.series.coverUrl).orEmpty(),
                        ),
                        clipUrl = dto.previewUrl,
                        thumbnailUrl = mediaUrl(dto.thumbnailUrl).orEmpty(),
                        isSaved = dto.bookmarked,
                    )
                },
                nextCursor = page.nextCursor,
            )
        }

    override suspend fun refreshClipUrl(clipId: String): AppResult<String> =
        api.getClipPlayback(clipId).map { it.previewUrl }

    private companion object {
        const val PAGE_SIZE = 10
    }
}
