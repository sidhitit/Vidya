package com.cf.vidya.feature.player

import androidx.annotation.OptIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import com.cf.vidya.R
import com.cf.vidya.designsystem.theme.VidyaColors
import com.cf.vidya.designsystem.theme.VidyaSpacing
import kotlinx.coroutines.delay

/** What the controls show about the player. Read from ExoPlayer, never sent to the ViewModel. */
@Immutable
data class PlaybackUi(
    val isPlaying: Boolean = false,
    /** True when the big button should show Play (paused, ended, or not started yet). */
    val showPlayButton: Boolean = true,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val isMuted: Boolean = false,
)

/** What a control asks the player to do. */
sealed interface PlayerAction {
    data object PlayPause : PlayerAction
    data object SeekBack : PlayerAction
    data object SeekForward : PlayerAction
    data class SeekTo(val positionMs: Long) : PlayerAction
    data object ToggleMute : PlayerAction
}

/**
 * Keeps [PlaybackUi] in step with the player: right away when it changes state (play, pause, mute),
 * and 4 times a second for the position, which the player doesn't announce.
 */
@OptIn(UnstableApi::class)
@Composable
fun rememberPlaybackUi(player: Player?): PlaybackUi {
    var ui by remember(player) { mutableStateOf(player?.toPlaybackUi() ?: PlaybackUi()) }
    if (player != null) {
        DisposableEffect(player) {
            val listener = object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    ui = player.toPlaybackUi()
                }
            }
            player.addListener(listener)
            onDispose { player.removeListener(listener) }
        }
        LaunchedEffect(player) {
            while (true) {
                delay(250)
                ui = player.toPlaybackUi()
            }
        }
    }
    return ui
}

@OptIn(UnstableApi::class)
private fun Player.toPlaybackUi() = PlaybackUi(
    isPlaying = isPlaying,
    showPlayButton = Util.shouldShowPlayButton(this),
    positionMs = currentPosition.coerceAtLeast(0),
    durationMs = duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: 0,
    isMuted = volume == 0f,
)

/** Carries out a [PlayerAction] on the player. */
@OptIn(UnstableApi::class)
fun Player.perform(action: PlayerAction) {
    when (action) {
        // Also restarts a finished video and retries an idle one.
        PlayerAction.PlayPause -> Util.handlePlayPauseButtonAction(this)
        PlayerAction.SeekBack -> seekBack()
        PlayerAction.SeekForward -> seekForward()
        is PlayerAction.SeekTo -> seekTo(action.positionMs)
        PlayerAction.ToggleMute -> volume = if (volume == 0f) 1f else 0f
    }
}

/**
 * The XD's player controls, over the video:
 * back and mute at the top; title, subtitle, seek bar and -10 s / play / +10 s at the bottom.
 *
 * @param onDraggingChange true while the user drags the seek bar, so the controls don't hide meanwhile.
 */
@Composable
fun BoxScope.PlayerControls(
    playback: PlaybackUi,
    title: String,
    subtitle: String?,
    onBack: () -> Unit,
    onAction: (PlayerAction) -> Unit,
    onDraggingChange: (Boolean) -> Unit,
) {
    // Darkens the top and bottom so the white icons and text stay readable on any video.
    Box(
        Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .fillMaxHeight(0.18f)
            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent))),
    )
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .fillMaxHeight(0.4f)
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)))),
    )

    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .statusBarsPadding()
            // The buttons' touch area is wider than the 24 dp circle; this puts the circle 14 dp in, as in the XD.
            .padding(horizontal = 6.dp, vertical = VidyaSpacing.s),
    ) {
        CircleIconButton(R.drawable.ic_player_back, stringResource(R.string.back), onBack)
        if (playback.isMuted) {
            // The XD has no muted icon: a standard one, scaled to sit inside the circle.
            CircleIconButton(R.drawable.ic_volume_off, stringResource(R.string.unmute), { onAction(PlayerAction.ToggleMute) }, iconSize = 16.dp)
        } else {
            CircleIconButton(R.drawable.ic_volume_up, stringResource(R.string.mute), { onAction(PlayerAction.ToggleMute) })
        }
    }

    Column(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = VidyaSpacing.l, vertical = VidyaSpacing.xl),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = VidyaColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = VidyaColors.TextSecondary)
        }
        Spacer(Modifier.height(VidyaSpacing.l))
        SeekRow(playback, onSeek = { onAction(PlayerAction.SeekTo(it)) }, onDraggingChange = onDraggingChange)
        Spacer(Modifier.height(VidyaSpacing.l))
        Row(
            horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            SeekButton(forward = false, onClick = { onAction(PlayerAction.SeekBack) })
            PlayPauseButton(showPlay = playback.showPlayButton, onClick = { onAction(PlayerAction.PlayPause) })
            SeekButton(forward = true, onClick = { onAction(PlayerAction.SeekForward) })
        }
    }
}

/** Time watched, the seek bar, total time. While dragging, the left time follows the finger. */
@Composable
private fun SeekRow(playback: PlaybackUi, onSeek: (Long) -> Unit, onDraggingChange: (Boolean) -> Unit) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val duration = playback.durationMs
    val fraction = dragFraction
        ?: if (duration > 0) (playback.positionMs.toFloat() / duration).coerceIn(0f, 1f) else 0f

    Row(verticalAlignment = Alignment.CenterVertically) {
        TimeText(if (dragFraction != null) (fraction * duration).toLong() else playback.positionMs)
        Spacer(Modifier.width(VidyaSpacing.s))
        SeekBar(
            fraction = fraction,
            enabled = duration > 0,
            onDrag = {
                if (dragFraction == null) onDraggingChange(true)
                dragFraction = it
            },
            onRelease = {
                onSeek((it * duration).toLong())
                dragFraction = null
                onDraggingChange(false)
            },
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(VidyaSpacing.s))
        TimeText(duration)
    }
}

/** Thin white track, gold for the part watched, gold dot at the current position. Tap or drag to seek. */
@Composable
private fun SeekBar(
    fraction: Float,
    enabled: Boolean,
    onDrag: (Float) -> Unit,
    onRelease: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var lastDrag by remember { mutableStateOf(0f) }
    Canvas(
        modifier = modifier
            .height(24.dp) // a comfortable touch target around the 4 dp track
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { onRelease((it.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                fun fractionAt(x: Float) = (x / size.width).coerceIn(0f, 1f)
                detectHorizontalDragGestures(
                    onDragStart = { lastDrag = fractionAt(it.x); onDrag(lastDrag) },
                    onHorizontalDrag = { change, _ -> lastDrag = fractionAt(change.position.x); onDrag(lastDrag) },
                    onDragEnd = { onRelease(lastDrag) },
                    onDragCancel = { onRelease(lastDrag) },
                )
            },
    ) {
        val trackHeight = 4.dp.toPx()
        val top = (size.height - trackHeight) / 2
        val radius = CornerRadius(trackHeight / 2)
        drawRoundRect(Color.White, Offset(0f, top), Size(size.width, trackHeight), radius)
        drawRoundRect(VidyaColors.Gold, Offset(0f, top), Size(size.width * fraction, trackHeight), radius)
        drawCircle(VidyaColors.Gold, radius = 6.dp.toPx(), center = Offset(size.width * fraction, size.height / 2))
    }
}

@Composable
private fun TimeText(ms: Long) {
    Text(text = formatTime(ms), color = VidyaColors.TextSecondary, fontSize = 11.sp)
}

/** 05:35, or 1:05:35 from an hour up. */
internal fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    fun Long.twoDigits() = toString().padStart(2, '0')
    return if (hours > 0) "$hours:${minutes.twoDigits()}:${seconds.twoDigits()}"
    else "${minutes.twoDigits()}:${seconds.twoDigits()}"
}

/** The XD's gold play button: a 40 dp circle with a light-to-deep gold gradient and a white glyph. */
@Composable
private fun PlayPauseButton(showPlay: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .drawBehind { drawRect(playButtonGradient(size)) },
        ) {
            Icon(
                painter = painterResource(if (showPlay) R.drawable.ic_play else R.drawable.ic_pause),
                contentDescription = stringResource(if (showPlay) R.string.play else R.string.pause),
                tint = Color.White,
                // The triangle sits a little right of centre, so it looks centred (as in the XD).
                modifier = if (showPlay) Modifier.size(15.dp).offset(x = 1.dp) else Modifier.size(20.dp),
            )
        }
    }
}

/** Light gold at the top right to deeper gold towards the bottom left; the points are the XD's, as fractions of the size. */
private fun playButtonGradient(size: Size) = Brush.linearGradient(
    colors = listOf(Color(0xFFFFEFBE), Color(0xFFF2C743)),
    start = Offset(size.width * 0.806f, size.height * 0.187f),
    end = Offset(size.width * 0.439f, size.height * 0.74f),
)

/** The XD's 28 dp skip button: a circular arrow with "30" inside. */
@Composable
private fun SeekButton(forward: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.25f)),
        ) {
            Icon(
                painter = painterResource(if (forward) R.drawable.ic_forward else R.drawable.ic_rewind),
                contentDescription = stringResource(if (forward) R.string.forward_30 else R.string.rewind_30),
                tint = Color.White,
                modifier = Modifier.size(28.dp),
            )
            Text(text = "30", color = Color.White, fontSize = 7.sp, modifier = Modifier.offset(y = 0.5.dp))
        }
    }
}

/**
 * The XD's small round button: a 24 dp circle, 50% black, with the icon inside.
 * XD icons already include their spacing, so they're drawn at the circle's size; pass a smaller
 * [iconSize] for a standard icon. The touch area is 40 dp, larger than the circle.
 */
@Composable
internal fun CircleIconButton(
    icon: Int,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
) {
    IconButton(onClick = onClick, modifier = modifier.size(40.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.5f)),
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = description,
                tint = VidyaColors.TextPrimary,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
