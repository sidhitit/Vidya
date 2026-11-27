package com.cf.vidya.shared.presentation.player

import androidx.lifecycle.viewModelScope
import com.cf.vidya.shared.core.MviViewModel
import com.cf.vidya.shared.core.onFailure
import com.cf.vidya.shared.core.onSuccess
import com.cf.vidya.shared.domain.usecase.GetPlaybackUseCase
import com.cf.vidya.shared.domain.usecase.OpenVideoUseCase
import com.cf.vidya.shared.domain.usecase.SaveWatchProgressUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * @param backgroundScope outlives this screen, so the last progress save still finishes
 *   after the user presses Back (viewModelScope is cancelled at that moment).
 */
class PlayerViewModel(
    private val videoId: String,
    private val openVideo: OpenVideoUseCase,
    private val getPlayback: GetPlaybackUseCase,
    private val saveProgress: SaveWatchProgressUseCase,
    private val backgroundScope: CoroutineScope,
) : MviViewModel<PlayerState, PlayerEvent, PlayerEffect>(PlayerState()) {

    /** Last position the player reported, so a retry continues from there. */
    private var lastPositionMs = 0L
    private var lastSavedSeconds = -1
    /** Fresh links fetched since playback last moved; stops endless retrying of a broken stream. */
    private var linkRefreshes = 0

    init {
        load()
    }

    override fun onEvent(event: PlayerEvent) {
        when (event) {
            PlayerEvent.RetryClicked -> if (currentState.streamFailed) refreshLink(lastPositionMs) else load()
            PlayerEvent.BackClicked -> sendEffect(PlayerEffect.GoBack)
            PlayerEvent.GetPremiumClicked -> sendEffect(PlayerEffect.OpenPremium)
            is PlayerEvent.PositionChanged -> {
                lastPositionMs = event.positionMs
                linkRefreshes = 0 // it's playing, so the current link works
                val seconds = (event.positionMs / 1000).toInt()
                if (abs(seconds - lastSavedSeconds) >= SAVE_EVERY_SECONDS) save(seconds, event.durationMs)
            }
            is PlayerEvent.Paused -> {
                lastPositionMs = event.positionMs
                val seconds = (event.positionMs / 1000).toInt()
                if (seconds != lastSavedSeconds) save(seconds, event.durationMs)
            }
            is PlayerEvent.Ended -> {
                val duration = durationSeconds(event.durationMs)
                if (duration != null) save(duration, event.durationMs)
            }
            is PlayerEvent.StreamError -> {
                lastPositionMs = event.positionMs
                // Most likely the signed link expired: get a new one once and continue where we were.
                if (linkRefreshes < MAX_LINK_REFRESHES) {
                    refreshLink(event.positionMs)
                } else {
                    setState { copy(streamFailed = true) }
                }
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            setState { copy(isLoading = true, error = null, streamFailed = false) }
            openVideo(videoId)
                .onSuccess { content ->
                    val session = content.session
                    setState {
                        copy(
                            isLoading = false,
                            video = content.detail.video,
                            description = content.detail.description,
                            isLocked = session == null,
                            stream = session?.let { StreamSource(it.manifestUrl, it.resumePositionSeconds * 1000L) },
                        )
                    }
                }
                .onFailure { setState { copy(isLoading = false, error = it) } }
        }
    }

    private fun refreshLink(positionMs: Long) {
        linkRefreshes++
        viewModelScope.launch {
            setState { copy(streamFailed = false) }
            getPlayback(videoId, currentState.video?.durationSeconds)
                .onSuccess { session ->
                    setState {
                        val attempt = (stream?.attempt ?: 0) + 1
                        copy(stream = StreamSource(session.manifestUrl, positionMs, attempt))
                    }
                }
                .onFailure { setState { copy(streamFailed = true) } }
        }
    }

    private fun save(positionSeconds: Int, playerDurationMs: Long?) {
        lastSavedSeconds = positionSeconds
        val duration = durationSeconds(playerDurationMs)
        // Fire and forget: a missed save only means Continue Watching is a few seconds behind.
        // UNDISPATCHED: the save is counted as pending right now, before Back can bring Home up.
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { saveProgress(videoId, positionSeconds, duration) }
    }

    /** The player measures the real length; the API's value may still be missing. */
    private fun durationSeconds(playerDurationMs: Long?): Int? =
        playerDurationMs?.takeIf { it > 0 }?.let { ((it + 999) / 1000).toInt() }
            ?: currentState.video?.durationSeconds

    private companion object {
        const val SAVE_EVERY_SECONDS = 15
        const val MAX_LINK_REFRESHES = 1
    }
}
