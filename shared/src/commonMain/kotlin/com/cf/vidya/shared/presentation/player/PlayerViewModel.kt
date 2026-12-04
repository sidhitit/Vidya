package com.cf.vidya.shared.presentation.player

import androidx.lifecycle.viewModelScope
import com.cf.vidya.shared.core.MviViewModel
import com.cf.vidya.shared.core.onFailure
import com.cf.vidya.shared.core.onSuccess
import com.cf.vidya.shared.domain.model.Episode
import com.cf.vidya.shared.domain.usecase.GetPlaybackUseCase
import com.cf.vidya.shared.domain.usecase.GetSeriesEpisodesUseCase
import com.cf.vidya.shared.domain.usecase.OpenVideoUseCase
import com.cf.vidya.shared.domain.usecase.SaveWatchProgressUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * @param seriesId set when the video was opened from a series: when it ends, the next episode
 *   plays after a short countdown. Null (e.g. opened from Continue Watching) means no autoplay,
 *   because a video doesn't say which series it belongs to.
 * @param backgroundScope outlives this screen, so the last progress save still finishes
 *   after the user presses Back (viewModelScope is cancelled at that moment).
 */
class PlayerViewModel(
    private val videoId: String,
    private val seriesId: String?,
    private val getEpisodes: GetSeriesEpisodesUseCase,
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
    /** The episode after this one; null for the last episode, outside a series, or if the list didn't load. */
    private var nextEpisode: Episode? = null
    private var countdown: Job? = null
    private var nextRequested = false

    init {
        load()
        loadNextEpisode()
    }

    override fun onEvent(event: PlayerEvent) {
        when (event) {
            PlayerEvent.RetryClicked -> if (currentState.streamFailed) refreshLink(lastPositionMs) else load()
            PlayerEvent.BackClicked -> sendEffect(PlayerEffect.GoBack)
            PlayerEvent.GetPremiumClicked -> sendEffect(PlayerEffect.OpenPremium)
            is PlayerEvent.PositionChanged -> {
                if (currentState.upNext != null) cancelUpNext() // playing again: the user chose to rewatch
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
                nextEpisode?.let(::startCountdown)
            }
            PlayerEvent.UpNextPlayClicked -> currentState.upNext?.let { playNext(it.episode) }
            PlayerEvent.UpNextCancelled -> cancelUpNext()
            PlayerEvent.ScreenStopped -> {
                // Don't open the next episode while the app is in the background; wait for a tap.
                countdown?.cancel()
                setState { copy(upNext = upNext?.copy(secondsLeft = null)) }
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

    private fun loadNextEpisode() {
        val seriesId = seriesId ?: return
        viewModelScope.launch {
            getEpisodes(seriesId).onSuccess { episodes ->
                val index = episodes.indexOfFirst { it.video.id == videoId }
                nextEpisode = if (index >= 0) episodes.getOrNull(index + 1) else null
            }
            // A failure only means no autoplay; the video itself still plays.
        }
    }

    private fun startCountdown(episode: Episode) {
        countdown?.cancel()
        countdown = viewModelScope.launch {
            for (seconds in UP_NEXT_SECONDS downTo 1) {
                setState { copy(upNext = UpNext(episode, seconds)) }
                delay(1_000)
            }
            playNext(episode)
        }
    }

    private fun playNext(episode: Episode) {
        if (nextRequested) return // e.g. Play tapped just as the countdown ran out: open it once
        nextRequested = true
        countdown?.cancel()
        sendEffect(PlayerEffect.PlayEpisode(episode.video.id))
    }

    private fun cancelUpNext() {
        countdown?.cancel()
        setState { copy(upNext = null) }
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
        const val UP_NEXT_SECONDS = 5
    }
}
