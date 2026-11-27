package com.cf.vidya.shared.data.remote.series

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.network.apiCall
import io.ktor.client.HttpClient
import io.ktor.client.request.get

/** The Series page's data. Both work without a login; with one, episodes may carry progress. */
class SeriesApi(private val client: HttpClient) {

    suspend fun getSeries(id: String): AppResult<SeriesDetailDto> = client.apiCall { get("series/$id") }

    /** In episode order. */
    suspend fun getEpisodes(id: String): AppResult<List<EpisodeDto>> = client.apiCall { get("series/$id/episodes") }
}
