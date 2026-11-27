package com.cf.vidya.shared.domain.usecase

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.session.PendingProgressSaves
import com.cf.vidya.shared.domain.model.PlaybackSession
import com.cf.vidya.shared.domain.model.VideoDetail
import com.cf.vidya.shared.domain.repository.VideoRepository

/** What the player screen opens with. [session] is null when the user isn't allowed to watch. */
data class PlayerContent(val detail: VideoDetail, val session: PlaybackSession?)

/**
 * Loads the video, then (only if the user may watch it) a fresh stream link.
 * A locked video is a normal result, not an error: the screen shows "Get Premium" instead.
 */
class OpenVideoUseCase(
    private val repository: VideoRepository,
    private val getPlayback: GetPlaybackUseCase,
) {
    suspend operator fun invoke(videoId: String): AppResult<PlayerContent> {
        val detail = when (val result = repository.getVideo(videoId)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.data
        }
        if (!detail.canPlay) return AppResult.Success(PlayerContent(detail, session = null))

        return when (val playback = getPlayback(videoId, detail.video.durationSeconds)) {
            is AppResult.Failure -> playback
            is AppResult.Success -> AppResult.Success(PlayerContent(detail, playback.data))
        }
    }
}

/** A new stream link: on open, and again when the old link has expired mid-video. */
class GetPlaybackUseCase(private val repository: VideoRepository) {

    suspend operator fun invoke(videoId: String, durationSeconds: Int?): AppResult<PlaybackSession> =
        when (val result = repository.getPlayback(videoId)) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                val session = result.data
                // Finished (or nearly) last time: start again from the beginning instead of at the end.
                val finished = durationSeconds != null &&
                    session.resumePositionSeconds >= durationSeconds - FINISHED_MARGIN_SECONDS
                AppResult.Success(if (finished) session.copy(resumePositionSeconds = 0) else session)
            }
        }

    private companion object {
        const val FINISHED_MARGIN_SECONDS = 5
    }
}

/**
 * Remembers where the user stopped (PUT /videos/:id/progress).
 * Each save counts as pending until it finishes, so Home can wait before reloading Continue Watching.
 */
class SaveWatchProgressUseCase(
    private val repository: VideoRepository,
    private val pendingSaves: PendingProgressSaves,
) {

    suspend operator fun invoke(videoId: String, positionSeconds: Int, durationSeconds: Int?): AppResult<Unit> =
        pendingSaves.track { repository.saveProgress(videoId, positionSeconds, durationSeconds) }
}
