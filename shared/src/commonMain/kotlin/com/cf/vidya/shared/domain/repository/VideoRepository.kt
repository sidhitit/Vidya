package com.cf.vidya.shared.domain.repository

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.domain.model.PlaybackSession
import com.cf.vidya.shared.domain.model.VideoDetail

interface VideoRepository {
    suspend fun getVideo(id: String): AppResult<VideoDetail>
    suspend fun getPlayback(id: String): AppResult<PlaybackSession>
    suspend fun saveProgress(id: String, positionSeconds: Int, durationSeconds: Int?): AppResult<Unit>
}
