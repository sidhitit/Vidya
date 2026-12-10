package com.cf.vidya.shared.presentation.library

import androidx.lifecycle.viewModelScope
import com.cf.vidya.shared.core.MviViewModel
import com.cf.vidya.shared.core.onFailure
import com.cf.vidya.shared.core.onSuccess
import com.cf.vidya.shared.domain.usecase.GetSavedVideosUseCase
import kotlinx.coroutines.launch

class LibraryViewModel(
    private val getSavedVideos: GetSavedVideosUseCase,
) : MviViewModel<LibraryState, LibraryEvent, LibraryEffect>(LibraryState()) {

    init {
        load()
    }

    override fun onEvent(event: LibraryEvent) {
        when (event) {
            LibraryEvent.ScreenShown -> refresh()
            LibraryEvent.RetryClicked -> load()
            LibraryEvent.ExploreClicked -> sendEffect(LibraryEffect.OpenExplore)
            is LibraryEvent.VideoClicked -> currentState.videos.firstOrNull { it.videoId == event.videoId }?.let { saved ->
                // A saved episode opens its series; a video outside any series just plays.
                val series = saved.series
                sendEffect(if (series != null) LibraryEffect.OpenSeries(series.id) else LibraryEffect.OpenVideo(saved.videoId))
            }
        }
    }

    /** Reloads without the skeleton, so the grid doesn't flash. Skipped while the first load runs. */
    private fun refresh() {
        if (currentState.isLoading) return
        viewModelScope.launch {
            getSavedVideos().onSuccess { setState { copy(videos = it, error = null) } }
        }
    }

    private fun load() {
        viewModelScope.launch {
            setState { copy(isLoading = true, error = null) }
            getSavedVideos()
                .onSuccess { setState { copy(isLoading = false, videos = it) } }
                .onFailure { setState { copy(isLoading = false, error = it) } }
        }
    }
}
