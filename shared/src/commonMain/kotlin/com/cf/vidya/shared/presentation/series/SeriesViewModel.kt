package com.cf.vidya.shared.presentation.series

import androidx.lifecycle.viewModelScope
import com.cf.vidya.shared.core.MviViewModel
import com.cf.vidya.shared.core.onFailure
import com.cf.vidya.shared.core.onSuccess
import com.cf.vidya.shared.core.session.PendingProgressSaves
import com.cf.vidya.shared.domain.model.SeriesDetail
import com.cf.vidya.shared.domain.model.playTarget
import com.cf.vidya.shared.domain.usecase.GetSeriesEpisodesUseCase
import com.cf.vidya.shared.domain.usecase.GetSeriesUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The Series page: cover, title, episode count, the Play / Resume button and the episode list. */
class SeriesViewModel(
    private val seriesId: String,
    private val getSeries: GetSeriesUseCase,
    private val getEpisodes: GetSeriesEpisodesUseCase,
    private val pendingSaves: PendingProgressSaves,
) : MviViewModel<SeriesState, SeriesEvent, SeriesEffect>(SeriesState()) {

    /** The first resume is the page opening, which init already loads for. */
    private var hasResumed = false
    private var refreshJob: Job? = null

    init {
        load()
    }

    override fun onEvent(event: SeriesEvent) {
        when (event) {
            SeriesEvent.RetryClicked -> load()
            SeriesEvent.BackClicked -> sendEffect(SeriesEffect.GoBack)
            SeriesEvent.PlayClicked -> currentState.playTarget?.let {
                sendEffect(SeriesEffect.OpenVideo(it.episode.video.id))
            }
            is SeriesEvent.EpisodeClicked -> sendEffect(SeriesEffect.OpenVideo(event.videoId))
            SeriesEvent.ScreenResumed -> if (hasResumed) refreshEpisodes() else hasResumed = true
        }
    }

    private fun load() {
        viewModelScope.launch {
            setState { copy(isLoading = true, error = null) }
            getSeries(seriesId)
                .onSuccess { show(it) }
                .onFailure { setState { copy(isLoading = false, error = it) } }
        }
    }

    /** Back from the player: progress changed, so the button and the bars may be out of date. No spinner. */
    private fun refreshEpisodes() {
        val series = currentState.series
        if (currentState.isLoading || series == null || refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            pendingSaves.awaitNone() // the player's last save, or we'd read the old position
            getEpisodes(seriesId).onSuccess { show(series.copy(episodes = it)) }
            // A failed refresh keeps what's on screen.
        }
    }

    private fun show(series: SeriesDetail) {
        setState { copy(isLoading = false, series = series, playTarget = series.episodes.playTarget()) }
    }
}
