package com.cf.vidya.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.cf.vidya.R
import com.cf.vidya.designsystem.components.EmptyState
import com.cf.vidya.designsystem.components.ErrorState
import com.cf.vidya.designsystem.components.PosterCard
import com.cf.vidya.designsystem.components.SkeletonBox
import com.cf.vidya.designsystem.theme.VidyaColors
import com.cf.vidya.designsystem.theme.VidyaSpacing
import com.cf.vidya.designsystem.theme.VidyaTheme
import com.cf.vidya.feature.common.userMessage
import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.domain.model.SavedVideo
import com.cf.vidya.shared.domain.model.SeriesPoster
import com.cf.vidya.shared.presentation.library.LibraryEvent
import com.cf.vidya.shared.presentation.library.LibraryState

/** Posters in the design are 3:4 (width:height). */
private const val PosterAspectRatio = 3f / 4f

/** 2 columns on phones in portrait, more on landscape and tablets. */
private val GridColumns = GridCells.Adaptive(minSize = 130.dp)

@Composable
fun LibraryScreen(
    state: LibraryState,
    onEvent: (LibraryEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VidyaColors.Background)
            .statusBarsPadding(),
    ) {
        Text(
            text = stringResource(R.string.my_library),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = VidyaColors.TextPrimary,
            modifier = Modifier.padding(horizontal = VidyaSpacing.l, vertical = VidyaSpacing.m),
        )

        val error = state.error
        when {
            state.isLoading -> LibrarySkeleton()
            error != null -> ErrorState(
                message = error.userMessage(),
                onRetry = { onEvent(LibraryEvent.RetryClicked) },
            )
            state.isEmpty -> EmptyState(
                icon = R.drawable.ic_bookmark_outlined,
                title = stringResource(R.string.library_empty_title),
                message = stringResource(R.string.library_empty_message),
                actionText = stringResource(R.string.library_empty_action),
                onAction = { onEvent(LibraryEvent.ExploreClicked) },
                // Keeps the button above the floating bottom bar.
                modifier = Modifier.padding(bottom = VidyaSpacing.bottomBarClearance),
            )
            else -> SavedGrid(
                videos = state.videos,
                onVideoClick = { onEvent(LibraryEvent.VideoClicked(it)) },
            )
        }
    }
}

@Composable
private fun SavedGrid(videos: List<SavedVideo>, onVideoClick: (String) -> Unit) {
    // Like LazyColumn, but arranges items in columns and only builds the visible ones.
    LazyVerticalGrid(
        columns = GridColumns,
        horizontalArrangement = Arrangement.spacedBy(VidyaSpacing.m),
        verticalArrangement = Arrangement.spacedBy(VidyaSpacing.l),
        contentPadding = PaddingValues(
            start = VidyaSpacing.l,
            end = VidyaSpacing.l,
            top = VidyaSpacing.xs,
            bottom = VidyaSpacing.bottomBarClearance,
        ),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(videos, key = { it.videoId }) { video ->
            SavedTile(video = video, onClick = { onVideoClick(video.videoId) })
        }
    }
}

/** The episode's thumbnail, with its series and episode number underneath. */
@Composable
private fun SavedTile(video: SavedVideo, onClick: () -> Unit) {
    val name = video.series?.title ?: video.title
    Column {
        PosterCard(
            posterUrl = video.thumbnailUrl.ifEmpty { video.series?.posterUrl.orEmpty() },
            contentDescription = name,
            viewCount = null,
            onClick = onClick,
            modifier = Modifier.aspectRatio(PosterAspectRatio),
        )
        Spacer(Modifier.height(VidyaSpacing.s))
        Text(
            text = name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = VidyaColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        video.episodeNumber?.let {
            Text(
                text = stringResource(R.string.episode_number, it),
                style = MaterialTheme.typography.bodySmall,
                color = VidyaColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun LibrarySkeleton() {
    LazyVerticalGrid(
        columns = GridColumns,
        horizontalArrangement = Arrangement.spacedBy(VidyaSpacing.m),
        verticalArrangement = Arrangement.spacedBy(VidyaSpacing.m),
        contentPadding = PaddingValues(horizontal = VidyaSpacing.l, vertical = VidyaSpacing.xs),
        userScrollEnabled = false,
        modifier = Modifier.fillMaxSize(),
    ) {
        items(6) { SkeletonBox(modifier = Modifier.aspectRatio(PosterAspectRatio)) }
    }
}

// region Previews

private val previewVideos = List(6) { index ->
    SavedVideo(
        videoId = "v$index",
        title = "Episode title",
        thumbnailUrl = "",
        series = SeriesPoster("s$index", "Redemption", ""),
        episodeNumber = index + 1,
    )
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun LibraryContentPreview() {
    VidyaTheme { LibraryScreen(state = LibraryState(isLoading = false, videos = previewVideos), onEvent = {}) }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun LibraryEmptyPreview() {
    VidyaTheme { LibraryScreen(state = LibraryState(isLoading = false), onEvent = {}) }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun LibraryLoadingPreview() {
    VidyaTheme { LibraryScreen(state = LibraryState(), onEvent = {}) }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun LibraryErrorPreview() {
    VidyaTheme { LibraryScreen(state = LibraryState(isLoading = false, error = AppError.Network), onEvent = {}) }
}

// endregion
