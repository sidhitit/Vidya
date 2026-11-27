package com.cf.vidya.shared.domain.repository

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.domain.model.Episode
import com.cf.vidya.shared.domain.model.SeriesDetail

/** One series and its episodes, for the Series page. */
interface SeriesDetailRepository {
    /** The series without its episodes ([SeriesDetail.episodes] is empty); see [getEpisodes]. */
    suspend fun getSeries(id: String): AppResult<SeriesDetail>
    suspend fun getEpisodes(seriesId: String): AppResult<List<Episode>>
}
