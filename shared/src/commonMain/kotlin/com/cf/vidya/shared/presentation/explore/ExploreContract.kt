package com.cf.vidya.shared.presentation.explore

import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.domain.model.ExploreClip

data class ExploreState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val clips: List<ExploreClip> = emptyList(),
    /** Where the next page starts; null when every clip is loaded. */
    val nextCursor: String? = null,
    val isLoadingMore: Boolean = false,
)

sealed interface ExploreEvent {
    data object RetryClicked : ExploreEvent
    /** A swipe finished on clip [index]: near the end, the next page loads. */
    data class ClipShown(val index: Int) : ExploreEvent
    /** The clip couldn't play; most likely its link expired. */
    data class ClipFailed(val clipId: String) : ExploreEvent
    data class SaveClicked(val clipId: String) : ExploreEvent
    data class ShareClicked(val clipId: String) : ExploreEvent
    data class WatchNowClicked(val clipId: String) : ExploreEvent
}

sealed interface ExploreEffect {
    data class OpenSeries(val seriesId: String) : ExploreEffect
    data class ShareSeries(val seriesTitle: String) : ExploreEffect
}
