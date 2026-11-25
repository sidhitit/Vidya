package com.cf.vidya.shared.data.repository

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.map
import com.cf.vidya.shared.data.remote.home.HomeApi
import com.cf.vidya.shared.data.remote.home.toDomain
import com.cf.vidya.shared.domain.model.ContinueWatching
import com.cf.vidya.shared.domain.model.HomeFeed
import com.cf.vidya.shared.domain.repository.SeriesRepository

/** Home data from the real backend (GET /home). */
class RemoteSeriesRepository(private val api: HomeApi) : SeriesRepository {

    override suspend fun getHomeFeed(): AppResult<HomeFeed> =
        api.getHome().map { dto ->
            HomeFeed(
                trending = dto.trending.map { it.toDomain() },
                // TODO: map dto.continueWatching once requests carry the login token
                //  (the server only fills it for a logged-in user) and we've seen its shape.
                continueWatching = emptyList(),
            )
        }

    // TODO: same as above; GET /me/continue-watching needs the login token.
    override suspend fun getContinueWatching(): AppResult<List<ContinueWatching>> =
        AppResult.Success(emptyList())
}
