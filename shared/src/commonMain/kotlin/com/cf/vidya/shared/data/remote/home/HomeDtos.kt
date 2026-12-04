package com.cf.vidya.shared.data.remote.home
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HomeDto(
    /** The Home carousel. (The response also has "trending" videos, which the app doesn't show.) */
    @SerialName("new_series") val newSeries: List<SeriesSummaryDto> = emptyList(),
    // Only filled for a logged-in user (needs a valid token).
    @SerialName("continue_watching") val continueWatching: List<VideoDto> = emptyList(),
)

@Serializable
data class VideoDto(
    val id: String,
    val title: String,
    val description: String? = null,
    @SerialName("duration_seconds") val durationSeconds: Int? = null,
    @SerialName("is_free") val isFree: Boolean = false,
    @SerialName("thumbnail_path") val thumbnailPath: String? = null,
    val creator: CreatorDto? = null,
    /** Where the user stopped; only in Continue Watching and history. */
    val progress: ProgressDto? = null,
)

@Serializable
data class ProgressDto(
    @SerialName("position_seconds") val positionSeconds: Int,
    val completed: Boolean = false,
    /** ISO-8601 time, e.g. "2026-12-02T13:00:10.551Z". */
    @SerialName("last_watched_at") val lastWatchedAt: String? = null,
)

/** A series as Home lists it: enough for a poster that opens the Series page. */
@Serializable
data class SeriesSummaryDto(
    val id: String,
    val title: String,
    @SerialName("cover_path") val coverPath: String? = null,
    @SerialName("cover_url") val coverUrl: String? = null,
)

@Serializable
data class CreatorDto(val id: String, val name: String)