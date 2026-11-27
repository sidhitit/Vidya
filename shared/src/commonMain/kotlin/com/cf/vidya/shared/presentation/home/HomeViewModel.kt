package com.cf.vidya.shared.presentation.home

import androidx.lifecycle.viewModelScope
import com.cf.vidya.shared.core.MviViewModel
import com.cf.vidya.shared.core.onFailure
import com.cf.vidya.shared.core.onSuccess
import com.cf.vidya.shared.core.session.PendingProgressSaves
import com.cf.vidya.shared.domain.usecase.GetHomeFeedUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class HomeViewModel(
    private val getHomeFeed: GetHomeFeedUseCase,
    private val pendingSaves: PendingProgressSaves,
) : MviViewModel<HomeState, HomeEvent, HomeEffect>(HomeState()) {

    /** The first resume is the screen opening, which `init` already loads. */
    private var hasResumed = false
    private var refreshJob: Job? = null

    init {
        load()
    }

    override fun onEvent(event: HomeEvent) {
        when (event) {
            HomeEvent.RetryClicked -> load()
            HomeEvent.ScreenResumed -> if (hasResumed) refresh() else hasResumed = true
            HomeEvent.SearchClicked -> sendEffect(HomeEffect.OpenSearch)
            HomeEvent.ProfileClicked -> sendEffect(HomeEffect.OpenProfile)
            is HomeEvent.SeriesClicked -> sendEffect(HomeEffect.OpenSeries(event.seriesId))
            is HomeEvent.VideoClicked -> sendEffect(HomeEffect.OpenVideo(event.videoId))
        }
    }

    private fun load() {
        viewModelScope.launch {
            setState { copy(isLoading = true, error = null) }
            getHomeFeed()
                .onSuccess { feed ->
                    setState {
                        copy(
                            isLoading = false,
                            newSeries = feed.newSeries,
                            continueWatching = feed.continueWatching,
                        )
                    }
                }
                .onFailure { error -> setState { copy(isLoading = false, error = error) } }
        }
    }

    /**
     * Reloads the feed without the skeleton, so Continue Watching shows the latest progress.
     * Only while the feed is on screen: during the first load or an error there's nothing to update.
     * If it fails, what's on screen stays.
     */
    private fun refresh() {
        val state = currentState
        if (state.isLoading || state.error != null || refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            // Coming back from the player: let its last save reach the server first.
            pendingSaves.awaitNone()
            getHomeFeed().onSuccess { feed ->
                setState { copy(newSeries = feed.newSeries, continueWatching = feed.continueWatching) }
            }
        }
    }
}
