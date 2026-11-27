package com.cf.vidya.shared.presentation.player

import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.domain.model.Video

data class PlayerState(
    val isLoading: Boolean = true,
    /** Loading the video or its link failed. */
    val error: AppError? = null,
    val video: Video? = null,
    val description: String? = null,
    /** The user may not watch this video; show "Get Premium" instead of the player. */
    val isLocked: Boolean = false,
    /** What the player should load. A new value (e.g. after a link expired) makes the screen reload it. */
    val stream: StreamSource? = null,
    /** The stream itself wouldn't play, even with a fresh link. */
    val streamFailed: Boolean = false,
)

/** An HLS link plus where to start in it. [attempt] changes on every reload, even if the URL is the same. */
data class StreamSource(val url: String, val startPositionMs: Long, val attempt: Int = 0)

/**
 * Besides taps, the screen reports what the player is doing: the ViewModel decides when
 * to save progress and when to fetch a new link, so that logic is testable without ExoPlayer.
 * Durations are null while the player doesn't know them yet.
 */
sealed interface PlayerEvent {
    data object RetryClicked : PlayerEvent
    data object BackClicked : PlayerEvent
    data object GetPremiumClicked : PlayerEvent

    /** Sent about once a second while the video is playing. */
    data class PositionChanged(val positionMs: Long, val durationMs: Long?) : PlayerEvent

    /** Paused by the user, or the app/screen was left: save progress now. */
    data class Paused(val positionMs: Long, val durationMs: Long?) : PlayerEvent

    /** Played to the end. */
    data class Ended(val durationMs: Long?) : PlayerEvent

    /** ExoPlayer reported an error, e.g. the signed link expired (403) or the network dropped. */
    data class StreamError(val positionMs: Long) : PlayerEvent
}

sealed interface PlayerEffect {
    data object GoBack : PlayerEffect
    data object OpenPremium : PlayerEffect
}
