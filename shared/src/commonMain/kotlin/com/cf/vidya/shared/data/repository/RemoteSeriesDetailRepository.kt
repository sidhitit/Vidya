package com.cf.vidya.shared.data.repository

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.map
import com.cf.vidya.shared.core.network.mediaUrl
import com.cf.vidya.shared.data.remote.home.toDomain
import com.cf.vidya.shared.data.remote.series.SeriesApi
import com.cf.vidya.shared.domain.model.Episode
import com.cf.vidya.shared.domain.model.SeriesDetail
import com.cf.vidya.shared.domain.model.WatchProgress
import com.cf.vidya.shared.domain.repository.SeriesDetailRepository
import kotlin.time.Instant

class RemoteSeriesDetailRepository(private val api: SeriesApi) : SeriesDetailRepository {

    override suspend fun getSeries(id: String): AppResult<SeriesDetail> =
        api.getSeries(id).map { dto ->
            SeriesDetail(
                id = dto.id,
                title = dto.title,
                description = dto.description,
                coverUrl = mediaUrl(dto.coverUrl ?: dto.coverPath).orEmpty(),
                creatorName = dto.creator?.name,
                episodes = emptyList(),
            )
        }

    override suspend fun getEpisodes(seriesId: String): AppResult<List<Episode>> =
        api.getEpisodes(seriesId).map { items ->
            items.mapIndexedNotNull { index, item ->
                val video = item.videoDto() ?: return@mapIndexedNotNull null
                // The list is already in order, so the position stands in if the number is missing.
                Episode(
                    number = item.episodeNumber ?: (index + 1),
                    video = video.toDomain(),
                    progress = video.progress?.let {
                        WatchProgress(
                            positionSeconds = it.positionSeconds,
                            completed = it.completed,
                            lastWatchedAt = it.lastWatchedAt?.let { time -> runCatching { Instant.parse(time) }.getOrNull() },
                        )
                    },
                )
            }
        }
}
