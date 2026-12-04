package com.cf.vidya.shared.presentation.series

import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.domain.model.PlayTarget
import com.cf.vidya.shared.domain.model.SeriesDetail

data class SeriesState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val series: SeriesDetail? = null,
    /** The big button ("Play Ep 1", "Resume Ep 2", "Watch again"); null when there are no episodes. */
    val playTarget: PlayTarget? = null,
)

sealed interface SeriesEvent {
    data object RetryClicked : SeriesEvent
    data object BackClicked : SeriesEvent
    /** The big Play / Resume / Watch again button. */
    data object PlayClicked : SeriesEvent
    data class EpisodeClicked(val videoId: String) : SeriesEvent

    /** The page is in view again (e.g. back from the player): refresh progress quietly. */
    data object ScreenResumed : SeriesEvent
}

sealed interface SeriesEffect {
    data object GoBack : SeriesEffect
    data class OpenVideo(val videoId: String) : SeriesEffect
}
