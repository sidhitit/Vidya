package com.cf.vidya.feature.series

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.cf.vidya.R
import com.cf.vidya.designsystem.components.ErrorState
import com.cf.vidya.designsystem.theme.VidyaColors
import com.cf.vidya.designsystem.theme.VidyaSpacing
import com.cf.vidya.designsystem.theme.VidyaTheme
import com.cf.vidya.feature.common.userMessage
import com.cf.vidya.feature.player.CircleIconButton
import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.domain.model.Episode
import com.cf.vidya.shared.domain.model.PlayAction
import com.cf.vidya.shared.domain.model.PlayTarget
import com.cf.vidya.shared.domain.model.SeriesDetail
import com.cf.vidya.shared.domain.model.Video
import com.cf.vidya.shared.domain.model.WatchProgress
import com.cf.vidya.shared.domain.model.playTarget
import com.cf.vidya.shared.presentation.series.SeriesEvent
import com.cf.vidya.shared.presentation.series.SeriesState

/** XD "Home – 7": cover with the title over it, "Play Ep 1", then the episode list. */
@Composable
fun SeriesScreen(state: SeriesState, onEvent: (SeriesEvent) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize().background(VidyaColors.Background)) {
        val error = state.error
        val series = state.series
        when {
            state.isLoading -> CircularProgressIndicator(color = VidyaColors.Gold, modifier = Modifier.align(Alignment.Center))
            error != null -> ErrorState(message = error.userMessage(), onRetry = { onEvent(SeriesEvent.RetryClicked) })
            series != null -> SeriesContent(series, state.playTarget, onEvent)
        }
        BackButton(
            onClick = { onEvent(SeriesEvent.BackClicked) },
            modifier = Modifier.statusBarsPadding().padding(VidyaSpacing.l),
        )
    }
}

@Composable
private fun SeriesContent(series: SeriesDetail, playTarget: PlayTarget?, onEvent: (SeriesEvent) -> Unit) {
    val total = series.episodes.size
    LazyColumn(
        contentPadding = PaddingValues(bottom = VidyaSpacing.xl),
        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
    ) {
        item(key = "cover") { Cover(series) }
        if (playTarget != null) {
            item(key = "play") {
                PlayButton(
                    text = playTarget.label(),
                    onClick = { onEvent(SeriesEvent.PlayClicked) },
                    modifier = Modifier.padding(horizontal = VidyaSpacing.l, vertical = VidyaSpacing.m),
                )
            }
        }
        item(key = "episodes_title") {
            Text(
                text = stringResource(R.string.episodes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = VidyaColors.TextPrimary,
                modifier = Modifier.padding(start = VidyaSpacing.l, end = VidyaSpacing.l, top = VidyaSpacing.s, bottom = VidyaSpacing.m),
            )
        }
        if (total == 0) {
            item(key = "no_episodes") {
                Text(
                    text = stringResource(R.string.series_no_episodes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VidyaColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = VidyaSpacing.l),
                )
            }
        }
        items(series.episodes, key = { it.video.id }) { episode ->
            EpisodeRow(
                episode = episode,
                total = total,
                onClick = { onEvent(SeriesEvent.EpisodeClicked(episode.video.id)) },
            )
        }
    }
}

/** The cover, fading into the background at the bottom, with the title and episode count over it. */
@Composable
private fun Cover(series: SeriesDetail) {
    Box(modifier = Modifier.fillMaxWidth().aspectRatio(CoverAspectRatio)) {
        AsyncImage(
            model = series.coverUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().background(VidyaColors.Surface),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        1f to VidyaColors.Background,
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = VidyaSpacing.l),
        ) {
            Text(
                text = series.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium,
                color = VidyaColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = pluralStringResource(R.plurals.episode_count, series.episodes.size, series.episodes.size),
                style = MaterialTheme.typography.bodyMedium,
                color = VidyaColors.TextPrimary,
            )
        }
    }
}

/** Taller than wide, like the XD's poster (348 × 380). */
private const val CoverAspectRatio = 0.92f

@Composable
private fun PlayTarget.label(): String = when (action) {
    PlayAction.Play -> stringResource(R.string.play_episode, episode.number)
    PlayAction.Resume -> stringResource(R.string.resume_episode, episode.number)
    PlayAction.WatchAgain -> stringResource(R.string.watch_again)
}

/** The XD's small gold "▶ Play Ep 1" button (GoldButton is full width). */
@Composable
private fun PlayButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(start = VidyaSpacing.m, end = VidyaSpacing.l),
        colors = ButtonDefaults.buttonColors(containerColor = VidyaColors.Gold, contentColor = VidyaColors.OnGold),
        modifier = modifier.height(44.dp),
    ) {
        Icon(painterResource(R.drawable.ic_play), contentDescription = null, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(VidyaSpacing.xs))
        Text(text = text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun EpisodeRow(episode: Episode, total: Int, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = VidyaSpacing.l, vertical = VidyaSpacing.s),
    ) {
        Thumbnail(episode)
        Spacer(Modifier.width(VidyaSpacing.m))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = episode.video.title,
                style = MaterialTheme.typography.bodyMedium,
                color = VidyaColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            episode.watchedFraction()?.let { progress ->
                Spacer(Modifier.height(VidyaSpacing.xs))
                WatchProgressBar(progress)
            }
            Spacer(Modifier.height(VidyaSpacing.xxs))
            Row(horizontalArrangement = Arrangement.spacedBy(VidyaSpacing.m)) {
                EpisodeMeta(stringResource(R.string.episode_label, episode.number, total))
                episode.video.durationSeconds?.let { EpisodeMeta(stringResource(R.string.episode_length, formatLength(it))) }
            }
        }
        Spacer(Modifier.width(VidyaSpacing.m))
        // The whole row is the button; this circle only shows that it plays (XD asset, drawn as is).
        Image(painterResource(R.drawable.ic_play_circle), contentDescription = null, modifier = Modifier.size(30.dp))
    }
}

/** Episode thumbnail with its number in a gold tag at the bottom right. */
@Composable
private fun Thumbnail(episode: Episode) {
    Box(
        modifier = Modifier
            .size(width = 72.dp, height = 96.dp)
            .clip(RoundedCornerShape(4.dp))
            .border(1.dp, VidyaColors.CardOutline, RoundedCornerShape(4.dp))
            .background(VidyaColors.Surface),
    ) {
        AsyncImage(
            model = episode.video.thumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Text(
            text = episode.number.toString(),
            color = VidyaColors.OnGold,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .background(VidyaColors.Gold, RoundedCornerShape(topStart = 4.dp))
                .padding(horizontal = 6.dp, vertical = 1.dp),
        )
    }
}

/** How much of the episode was watched, in red over a faint track; full when finished. */
@Composable
private fun WatchProgressBar(progress: Float) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(ProgressBarHeight)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.2f)),
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(VidyaColors.ProgressRed),
        )
    }
}

private val ProgressBarHeight = 4.dp

/** How much of the episode was watched, 0..1; null when it hasn't been started. */
private fun Episode.watchedFraction(): Float? {
    val progress = progress ?: return null
    if (progress.completed) return 1f
    val duration = video.durationSeconds?.takeIf { it > 0 } ?: return null
    return (progress.positionSeconds.toFloat() / duration).coerceIn(0f, 1f).takeIf { it > 0f }
}

@Composable
private fun EpisodeMeta(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = VidyaColors.TextSecondary)
}

/** 1110 s → "18:30". */
private fun formatLength(seconds: Int): String {
    val minutes = seconds / 60
    val rest = seconds % 60
    return "$minutes:${rest.toString().padStart(2, '0')}"
}

@Composable
private fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    CircleIconButton(R.drawable.ic_player_back, stringResource(R.string.back), onClick, modifier)
}

private val previewSeries = SeriesDetail(
    id = "1",
    title = "Redemption : New Show",
    description = null,
    coverUrl = "",
    creatorName = "Seekho Academy",
    episodes = (1..3).map {
        Episode(
            number = it,
            video = Video("$it", "Multiple Loans kaise Manage karein?", "", 1110, isFree = false, creatorName = null),
            // Ep 1 finished, Ep 2 half watched (most recently), Ep 3 not started.
            progress = when (it) {
                1 -> WatchProgress(1110, completed = true, lastWatchedAt = null)
                2 -> WatchProgress(555, completed = false, lastWatchedAt = kotlin.time.Instant.parse("2026-12-02T13:00:00Z"))
                else -> null
            },
        )
    },
)

@Preview(widthDp = 360, heightDp = 780)
@Composable
private fun SeriesPreview() {
    VidyaTheme {
        SeriesScreen(
            SeriesState(isLoading = false, series = previewSeries, playTarget = previewSeries.episodes.playTarget()),
            onEvent = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 780)
@Composable
private fun SeriesNoEpisodesPreview() {
    VidyaTheme { SeriesScreen(SeriesState(isLoading = false, series = previewSeries.copy(episodes = emptyList())), onEvent = {}) }
}

@Preview(widthDp = 360, heightDp = 780)
@Composable
private fun SeriesErrorPreview() {
    VidyaTheme { SeriesScreen(SeriesState(isLoading = false, error = AppError.Network), onEvent = {}) }
}
