package com.cf.vidya.shared.data.remote.home

import com.cf.vidya.shared.core.network.mediaUrl
import com.cf.vidya.shared.domain.model.ContinueWatching
import com.cf.vidya.shared.domain.model.SeriesPoster
import com.cf.vidya.shared.domain.model.Video

/** API shape → app shape. If the backend renames a field, only this file and the DTOs change. */
fun VideoDto.toDomain() = Video(
    id = id,
    title = title,
    thumbnailUrl = mediaUrl(thumbnailPath).orEmpty(),
    durationSeconds = durationSeconds,
    isFree = isFree,
    creatorName = creator?.name,
)

fun SeriesSummaryDto.toDomain() = SeriesPoster(
    id = id,
    title = title,
    posterUrl = mediaUrl(coverUrl ?: coverPath).orEmpty(),
)

/** Null when the video has no progress or is finished, so it doesn't belong in Continue Watching. */
fun VideoDto.toContinueWatching(): ContinueWatching? {
    val progress = progress ?: return null
    if (progress.completed) return null
    return ContinueWatching(video = toDomain(), positionSeconds = progress.positionSeconds)
}
