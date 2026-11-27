package com.cf.vidya.shared.data.repository

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.map
import com.cf.vidya.shared.core.network.mediaUrl
import com.cf.vidya.shared.data.remote.video.SaveProgressRequest
import com.cf.vidya.shared.data.remote.video.VideoApi
import com.cf.vidya.shared.domain.model.PlaybackSession
import com.cf.vidya.shared.domain.model.Video
import com.cf.vidya.shared.domain.model.VideoDetail
import com.cf.vidya.shared.domain.repository.VideoRepository

class RemoteVideoRepository(private val api: VideoApi) : VideoRepository {

    override suspend fun getVideo(id: String): AppResult<VideoDetail> =
        api.getVideo(id).map { dto ->
            VideoDetail(
                video = Video(
                    id = dto.id,
                    title = dto.title,
                    thumbnailUrl = mediaUrl(dto.thumbnailPath).orEmpty(),
                    durationSeconds = dto.durationSeconds,
                    isFree = dto.isFree,
                    creatorName = dto.creator?.name,
                ),
                description = dto.description,
                canPlay = dto.access.canPlay,
                lockReason = dto.access.reason.takeUnless { dto.access.canPlay },
            )
        }

    override suspend fun getPlayback(id: String): AppResult<PlaybackSession> =
        api.getPlayback(id).map { PlaybackSession(it.manifestUrl, it.resumePositionSeconds) }

    override suspend fun saveProgress(id: String, positionSeconds: Int, durationSeconds: Int?): AppResult<Unit> =
        api.saveProgress(
            id,
            SaveProgressRequest(
                positionSeconds = positionSeconds.coerceAtLeast(0),
                durationSeconds = durationSeconds?.takeIf { it >= 1 },
            ),
        ).map { }
}
