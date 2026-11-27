package com.cf.vidya.shared.data.repository

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.map
import com.cf.vidya.shared.data.remote.home.HomeApi
import com.cf.vidya.shared.data.remote.home.toContinueWatching
import com.cf.vidya.shared.data.remote.home.toDomain
import com.cf.vidya.shared.data.remote.me.MeApi
import com.cf.vidya.shared.domain.model.ContinueWatching
import com.cf.vidya.shared.domain.model.HomeFeed
import com.cf.vidya.shared.domain.repository.SeriesRepository

/** Home data from the real backend (GET /home), and the user's watch history. */
class RemoteSeriesRepository(
    private val homeApi: HomeApi,
    private val meApi: MeApi,
) : SeriesRepository {

    override suspend fun getHomeFeed(): AppResult<HomeFeed> =
        homeApi.getHome().map { dto ->
            HomeFeed(
                newSeries = dto.newSeries.map { it.toDomain() },
                // Empty when the request had no valid token: the server then answers as for a guest.
                continueWatching = dto.continueWatching.mapNotNull { it.toContinueWatching() },
            )
        }

    /** Unfinished videos from the watch history (Profile screen). */
    override suspend fun getContinueWatching(): AppResult<List<ContinueWatching>> =
        meApi.getHistory().map { history -> history.mapNotNull { it.toContinueWatching() } }
}
