package com.cf.vidya.shared.domain.usecase

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.domain.model.Episode
import com.cf.vidya.shared.domain.model.SeriesDetail
import com.cf.vidya.shared.domain.repository.SeriesDetailRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** A series with its episodes. Both requests go out together, so the page waits for the slower one only. */
class GetSeriesUseCase(private val repository: SeriesDetailRepository) {
    suspend operator fun invoke(id: String): AppResult<SeriesDetail> = coroutineScope {
        val series = async { repository.getSeries(id) }
        val episodes = async { repository.getEpisodes(id) }
        when (val seriesResult = series.await()) {
            is AppResult.Failure -> seriesResult
            is AppResult.Success -> when (val episodesResult = episodes.await()) {
                is AppResult.Failure -> episodesResult
                is AppResult.Success -> AppResult.Success(seriesResult.data.copy(episodes = episodesResult.data))
            }
        }
    }
}

/** Just the episodes, in order: the player uses them to find what plays next. */
class GetSeriesEpisodesUseCase(private val repository: SeriesDetailRepository) {
    suspend operator fun invoke(seriesId: String): AppResult<List<Episode>> = repository.getEpisodes(seriesId)
}
