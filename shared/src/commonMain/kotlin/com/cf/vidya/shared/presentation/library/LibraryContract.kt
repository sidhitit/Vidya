package com.cf.vidya.shared.presentation.library

import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.domain.model.SavedVideo

data class LibraryState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val videos: List<SavedVideo> = emptyList(),
) {
    val isEmpty: Boolean get() = !isLoading && error == null && videos.isEmpty()
}

sealed interface LibraryEvent {
    /** The tab became visible; picks up episodes saved elsewhere (e.g. from Explore). */
    data object ScreenShown : LibraryEvent
    data object RetryClicked : LibraryEvent
    data object ExploreClicked : LibraryEvent
    data class VideoClicked(val videoId: String) : LibraryEvent
}

sealed interface LibraryEffect {
    data object OpenExplore : LibraryEffect
    data class OpenSeries(val seriesId: String) : LibraryEffect
    /** For a saved video that isn't part of a series. */
    data class OpenVideo(val videoId: String) : LibraryEffect
}
