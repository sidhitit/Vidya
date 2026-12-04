package com.cf.vidya.feature.player

import android.view.LayoutInflater
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.cf.vidya.R
import com.cf.vidya.designsystem.components.ErrorState
import com.cf.vidya.designsystem.components.GoldButton
import com.cf.vidya.designsystem.theme.VidyaColors
import com.cf.vidya.designsystem.theme.VidyaSpacing
import com.cf.vidya.designsystem.theme.VidyaTheme
import com.cf.vidya.feature.common.userMessage
import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.domain.model.Episode
import com.cf.vidya.shared.domain.model.Video
import com.cf.vidya.shared.presentation.player.PlayerEvent
import com.cf.vidya.shared.presentation.player.PlayerState
import com.cf.vidya.shared.presentation.player.StreamSource
import com.cf.vidya.shared.presentation.player.UpNext
import kotlinx.coroutines.delay

/**
 * The video fills the whole portrait screen, with the XD's custom controls on top.
 * Tapping the video shows or hides the controls; they hide on their own after 3 s of playing.
 *
 * @param player null in previews, where there's no ExoPlayer.
 * @param playback what the controls show, read from the player (see [rememberPlaybackUi]).
 */
@Composable
fun PlayerScreen(
    state: PlayerState,
    player: Player?,
    playback: PlaybackUi,
    onEvent: (PlayerEvent) -> Unit,
    onPlayerAction: (PlayerAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onBack = { onEvent(PlayerEvent.BackClicked) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxSize().background(Color.Black),
    ) {
        val error = state.error
        when {
            state.isLoading -> CircularProgressIndicator(color = VidyaColors.Gold)
            error != null -> ErrorState(message = error.userMessage(), onRetry = { onEvent(PlayerEvent.RetryClicked) })
            state.isLocked -> LockedPanel(
                thumbnailUrl = state.video?.thumbnailUrl,
                onGetPremium = { onEvent(PlayerEvent.GetPremiumClicked) },
            )
            state.streamFailed -> StreamErrorPanel(onRetry = { onEvent(PlayerEvent.RetryClicked) })
            state.stream != null -> {
                if (player != null) VideoSurface(player)
                VideoWithControls(
                    playback = playback,
                    title = state.video?.title.orEmpty(),
                    subtitle = state.video?.creatorName,
                    onBack = onBack,
                    onAction = onPlayerAction,
                )
                state.upNext?.let { upNext ->
                    UpNextCard(
                        upNext = upNext,
                        onPlay = { onEvent(PlayerEvent.UpNextPlayClicked) },
                        onCancel = { onEvent(PlayerEvent.UpNextCancelled) },
                    )
                }
                return@Box
            }
        }
        // Not playing (loading, error, locked): keep a way back.
        Box(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(VidyaSpacing.l)) {
            CircleIconButton(R.drawable.ic_player_back, stringResource(R.string.back), onBack)
        }
    }
}

@Composable
private fun BoxScope.VideoWithControls(
    playback: PlaybackUi,
    title: String,
    subtitle: String?,
    onBack: () -> Unit,
    onAction: (PlayerAction) -> Unit,
) {
    var controlsVisible by remember { mutableStateOf(true) }
    var isDragging by remember { mutableStateOf(false) }
    // Bumped on every tap of a control, which restarts the hide timer.
    var interactions by remember { mutableIntStateOf(0) }

    LaunchedEffect(controlsVisible, playback.isPlaying, isDragging, interactions) {
        if (controlsVisible && playback.isPlaying && !isDragging) {
            delay(CONTROLS_HIDE_DELAY_MS)
            controlsVisible = false
        }
    }

    // An invisible layer over the video that catches taps (the PlayerView itself ignores them).
    Box(
        Modifier
            .fillMaxSize()
            .clickable(interactionSource = null, indication = null) { controlsVisible = !controlsVisible },
    )
    AnimatedVisibility(visible = controlsVisible, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize()) {
            PlayerControls(
                playback = playback,
                title = title,
                subtitle = subtitle,
                onBack = onBack,
                onAction = { interactions++; onAction(it) },
                onDraggingChange = { isDragging = it },
            )
        }
    }
}

private const val CONTROLS_HIDE_DELAY_MS = 3_000L

/** Media3's PlayerView, only for the picture (settings in res/layout/player_view.xml). */
@Composable
private fun VideoSurface(player: Player) {
    AndroidView(
        factory = { context -> LayoutInflater.from(context).inflate(R.layout.player_view, null) as PlayerView },
        update = { it.player = player },
        onRelease = { it.player = null },
        modifier = Modifier.fillMaxSize(),
    )
}

/**
 * Shown when an episode ends: the next episode's number and title, and a gold Play button
 * with a ring that empties over the countdown. Cancel keeps the user on this episode.
 */
@Composable
private fun UpNextCard(upNext: UpNext, onPlay: () -> Unit, onCancel: () -> Unit) {
    // The ring starts full and drains smoothly, one fifth per second.
    val ring = remember { Animatable(1f) }
    val secondsLeft = upNext.secondsLeft
    LaunchedEffect(secondsLeft) {
        if (secondsLeft == null) {
            ring.snapTo(1f) // countdown stopped: a full ring, waiting for a tap
        } else {
            ring.snapTo(secondsLeft / UP_NEXT_RING_SECONDS)
            ring.animateTo((secondsLeft - 1) / UP_NEXT_RING_SECONDS, tween(1_000, easing = LinearEasing))
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(260.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.75f))
            .padding(horizontal = VidyaSpacing.l, vertical = VidyaSpacing.l),
    ) {
        Text(
            text = stringResource(R.string.up_next),
            style = MaterialTheme.typography.labelMedium,
            color = VidyaColors.TextSecondary,
        )
        Spacer(Modifier.height(VidyaSpacing.xs))
        Text(
            text = stringResource(R.string.up_next_episode, upNext.episode.number),
            style = MaterialTheme.typography.labelLarge,
            color = VidyaColors.Gold,
        )
        Text(
            text = upNext.episode.video.title,
            style = MaterialTheme.typography.titleMedium,
            color = VidyaColors.TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(VidyaSpacing.m))
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(68.dp)) {
            CircularProgressIndicator(
                progress = { ring.value },
                color = VidyaColors.Gold,
                trackColor = Color.White.copy(alpha = 0.2f),
                strokeWidth = 3.dp,
                gapSize = 0.dp,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(VidyaColors.Gold)
                    .clickable(onClick = onPlay),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_play),
                    contentDescription = stringResource(R.string.play_next_episode),
                    tint = VidyaColors.OnGold,
                    modifier = Modifier.size(18.dp).offset(x = 2.dp),
                )
            }
        }
        if (secondsLeft != null) {
            Spacer(Modifier.height(VidyaSpacing.s))
            Text(
                text = stringResource(R.string.up_next_countdown, secondsLeft),
                style = MaterialTheme.typography.bodySmall,
                color = VidyaColors.TextSecondary,
            )
        }
        TextButton(onClick = onCancel) {
            Text(stringResource(R.string.cancel), color = VidyaColors.TextPrimary)
        }
    }
}

private const val UP_NEXT_RING_SECONDS = 5f

/** The user may not watch this video: its thumbnail, dimmed, with a way to Premium. */
@Composable
private fun LockedPanel(thumbnailUrl: String?, onGetPremium: () -> Unit) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        if (!thumbnailUrl.isNullOrEmpty()) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(Modifier.fillMaxSize().background(VidyaColors.Scrim))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(VidyaSpacing.l),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_crown),
                contentDescription = null,
                tint = VidyaColors.Gold,
                modifier = Modifier.size(32.dp),
            )
            Spacer(Modifier.height(VidyaSpacing.s))
            Text(
                text = stringResource(R.string.player_locked),
                style = MaterialTheme.typography.titleMedium,
                color = VidyaColors.TextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(VidyaSpacing.m))
            GoldButton(
                text = stringResource(R.string.get_premium),
                onClick = onGetPremium,
                modifier = Modifier.width(200.dp),
            )
        }
    }
}

@Composable
private fun StreamErrorPanel(onRetry: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().padding(VidyaSpacing.l),
    ) {
        Text(
            text = stringResource(R.string.player_stream_error),
            style = MaterialTheme.typography.bodyLarge,
            color = VidyaColors.TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(VidyaSpacing.m))
        GoldButton(text = stringResource(R.string.retry), onClick = onRetry, modifier = Modifier.width(160.dp))
    }
}

private val previewPlayback = PlaybackUi(positionMs = 335_000, durationMs = 1_110_000)

private val previewVideo = Video(
    id = "11",
    title = "Spoken English Day 1",
    thumbnailUrl = "",
    durationSeconds = 360,
    isFree = false,
    creatorName = "Business workshop",
)

@Preview(widthDp = 360, heightDp = 780)
@Composable
private fun PlayerPlayingPreview() {
    VidyaTheme {
        PlayerScreen(
            state = PlayerState(
                isLoading = false,
                video = previewVideo,
                stream = StreamSource("https://example.com/master.m3u8", 0),
            ),
            player = null,
            playback = previewPlayback,
            onEvent = {},
            onPlayerAction = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 780)
@Composable
private fun PlayerUpNextPreview() {
    VidyaTheme {
        PlayerScreen(
            state = PlayerState(
                isLoading = false,
                video = previewVideo,
                stream = StreamSource("https://example.com/master.m3u8", 0),
                upNext = UpNext(Episode(2, previewVideo.copy(id = "12", title = "Spoken English Day 2")), secondsLeft = 3),
            ),
            player = null,
            playback = previewPlayback.copy(positionMs = 1_110_000),
            onEvent = {},
            onPlayerAction = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 780)
@Composable
private fun PlayerLoadingPreview() {
    VidyaTheme {
        PlayerScreen(PlayerState(), player = null, playback = previewPlayback, onEvent = {}, onPlayerAction = {})
    }
}

@Preview(widthDp = 360, heightDp = 780)
@Composable
private fun PlayerLockedPreview() {
    VidyaTheme {
        PlayerScreen(
            state = PlayerState(isLoading = false, video = previewVideo, isLocked = true),
            player = null,
            playback = previewPlayback,
            onEvent = {},
            onPlayerAction = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 780)
@Composable
private fun PlayerStreamErrorPreview() {
    VidyaTheme {
        PlayerScreen(
            state = PlayerState(isLoading = false, video = previewVideo, streamFailed = true),
            player = null,
            playback = previewPlayback,
            onEvent = {},
            onPlayerAction = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 780)
@Composable
private fun PlayerErrorPreview() {
    VidyaTheme {
        PlayerScreen(
            state = PlayerState(isLoading = false, error = AppError.Network),
            player = null,
            playback = previewPlayback,
            onEvent = {},
            onPlayerAction = {},
        )
    }
}
