package com.cf.vidya.shared.presentation.series

import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.domain.model.SeriesDetail

data class SeriesState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val series: SeriesDetail? = null,
)

sealed interface SeriesEvent {
    data object RetryClicked : SeriesEvent
    data object BackClicked : SeriesEvent
    /** The "Play Ep 1" button. */
    data object PlayFirstClicked : SeriesEvent
    data class EpisodeClicked(val videoId: String) : SeriesEvent
}

sealed interface SeriesEffect {
    data object GoBack : SeriesEffect
    data class OpenVideo(val videoId: String) : SeriesEffect
}
