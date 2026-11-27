package com.cf.vidya.shared.presentation.home

import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.domain.model.ContinueWatching
import com.cf.vidya.shared.domain.model.SeriesPoster

data class HomeState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    /** The carousel. */
    val newSeries: List<SeriesPoster> = emptyList(),
    val continueWatching: List<ContinueWatching> = emptyList(),
)

sealed interface HomeEvent {
    /** Home is in view again (back from the player, another tab or the background): refresh quietly. */
    data object ScreenResumed : HomeEvent
    data object RetryClicked : HomeEvent
    data object SearchClicked : HomeEvent
    data object ProfileClicked : HomeEvent
    data class SeriesClicked(val seriesId: String) : HomeEvent
    data class VideoClicked(val videoId: String) : HomeEvent
}

sealed interface HomeEffect {
    data object OpenSearch : HomeEffect
    data object OpenProfile : HomeEffect
    data class OpenSeries(val seriesId: String) : HomeEffect
    data class OpenVideo(val videoId: String) : HomeEffect
}
