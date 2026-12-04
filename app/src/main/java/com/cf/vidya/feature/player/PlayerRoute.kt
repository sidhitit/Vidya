package com.cf.vidya.feature.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.cf.vidya.shared.presentation.player.PlayerEffect
import com.cf.vidya.shared.presentation.player.PlayerEvent
import com.cf.vidya.shared.presentation.player.PlayerViewModel
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Connects [PlayerViewModel] to [PlayerScreen] and owns the ExoPlayer:
 * - loads each [com.cf.vidya.shared.presentation.player.StreamSource] the ViewModel hands over,
 * - reports position, pause, end and errors back as events (the ViewModel decides what to save),
 * - carries out the custom controls' actions (play/pause, seek, mute),
 * - pauses when the app goes to the background and releases the player when the screen closes.
 */
@Composable
fun PlayerRoute(
    videoId: String,
    seriesId: String?,
    onBack: () -> Unit,
    onOpenPremium: () -> Unit,
    onPlayEpisode: (videoId: String) -> Unit,
    viewModel: PlayerViewModel = koinViewModel { parametersOf(videoId, seriesId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val back by rememberUpdatedState(onBack)
    val openPremium by rememberUpdatedState(onOpenPremium)
    val playEpisode by rememberUpdatedState(onPlayEpisode)
    val onEvent by rememberUpdatedState(viewModel::onEvent)

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                PlayerEffect.GoBack -> back()
                PlayerEffect.OpenPremium -> openPremium()
                is PlayerEffect.PlayEpisode -> playEpisode(effect.videoId)
            }
        }
    }

    // One ExoPlayer for as long as this screen is open.
    val context = LocalContext.current
    val player = remember {
        ExoPlayer.Builder(context)
            .setSeekBackIncrementMs(SEEK_STEP_MS) // the -10 s / +10 s buttons
            .setSeekForwardIncrementMs(SEEK_STEP_MS)
            .build()
    }

    // Load the stream whenever the ViewModel gives a new one (first open, or a fresh link after expiry).
    val stream = state.stream
    LaunchedEffect(stream) {
        if (stream == null) return@LaunchedEffect
        player.setMediaItem(MediaItem.fromUri(stream.url), stream.startPositionMs)
        player.prepare()
        player.playWhenReady = true
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                // Not playing because the user (or the app going to the background) paused it;
                // buffering also stops playback, but then playWhenReady is still true.
                if (!isPlaying && !player.playWhenReady && player.playbackState == Player.STATE_READY) {
                    onEvent(PlayerEvent.Paused(player.currentPosition, player.knownDurationMs()))
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) onEvent(PlayerEvent.Ended(player.knownDurationMs()))
            }

            override fun onPlayerError(error: PlaybackException) {
                onEvent(PlayerEvent.StreamError(player.currentPosition))
            }
        }
        player.addListener(listener)
        onDispose {
            // Leaving the screen: save where we were, but only if something was actually watched.
            if (player.currentMediaItem != null && player.currentPosition > 0 &&
                player.playbackState != Player.STATE_ENDED
            ) {
                onEvent(PlayerEvent.Paused(player.currentPosition, player.knownDurationMs()))
            }
            player.removeListener(listener)
            player.release()
        }
    }

    // About once a second while playing; the ViewModel saves every 15 s of it.
    LaunchedEffect(player) {
        while (true) {
            delay(1_000)
            if (player.isPlaying) {
                onEvent(PlayerEvent.PositionChanged(player.currentPosition, player.knownDurationMs()))
            }
        }
    }

    // App sent to the background (Home button, phone call): pause, which also saves progress.
    // It also stops the Up next countdown, so the next episode doesn't start playing in the background.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        player.pause()
        onEvent(PlayerEvent.ScreenStopped)
    }

    PlayerScreen(
        state = state,
        player = player,
        playback = rememberPlaybackUi(player),
        onEvent = viewModel::onEvent,
        onPlayerAction = player::perform,
    )
}

/** The XD's skip buttons say 30. */
private const val SEEK_STEP_MS = 30_000L

/** The video's length once the player knows it, else null. */
private fun Player.knownDurationMs(): Long? = duration.takeIf { it != C.TIME_UNSET && it > 0 }
