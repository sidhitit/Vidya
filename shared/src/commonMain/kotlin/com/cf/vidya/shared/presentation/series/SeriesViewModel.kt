package com.cf.vidya.shared.presentation.series

import androidx.lifecycle.viewModelScope
import com.cf.vidya.shared.core.MviViewModel
import com.cf.vidya.shared.core.onFailure
import com.cf.vidya.shared.core.onSuccess
import com.cf.vidya.shared.domain.usecase.GetSeriesUseCase
import kotlinx.coroutines.launch

/** The Series page: cover, title, episode count, "Play Ep 1" and the episode list. */
class SeriesViewModel(
    private val seriesId: String,
    private val getSeries: GetSeriesUseCase,
) : MviViewModel<SeriesState, SeriesEvent, SeriesEffect>(SeriesState()) {

    init {
        load()
    }

    override fun onEvent(event: SeriesEvent) {
        when (event) {
            SeriesEvent.RetryClicked -> load()
            SeriesEvent.BackClicked -> sendEffect(SeriesEffect.GoBack)
            SeriesEvent.PlayFirstClicked -> currentState.series?.episodes?.firstOrNull()?.let {
                sendEffect(SeriesEffect.OpenVideo(it.video.id))
            }
            is SeriesEvent.EpisodeClicked -> sendEffect(SeriesEffect.OpenVideo(event.videoId))
        }
    }

    private fun load() {
        viewModelScope.launch {
            setState { copy(isLoading = true, error = null) }
            getSeries(seriesId)
                .onSuccess { setState { copy(isLoading = false, series = it) } }
                .onFailure { setState { copy(isLoading = false, error = it) } }
        }
    }
}
