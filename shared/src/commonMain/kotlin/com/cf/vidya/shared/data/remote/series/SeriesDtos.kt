package com.cf.vidya.shared.data.remote.series

import com.cf.vidya.shared.data.remote.home.CreatorDto
import com.cf.vidya.shared.data.remote.home.ProgressDto
import com.cf.vidya.shared.data.remote.home.VideoDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** GET /series/{id} (checked on staging 2026-11-27). */
@Serializable
data class SeriesDetailDto(
    val id: String,
    val title: String,
    val description: String? = null,
    @SerialName("cover_path") val coverPath: String? = null,
    @SerialName("cover_url") val coverUrl: String? = null,
    val creator: CreatorDto? = null,
)

/**
 * One item of GET /series/{id}/episodes.
 *
 * Staging has no series with episodes yet, so the exact shape is unconfirmed. This accepts both
 * shapes a backend usually sends: the video nested (`{"episode_number": 1, "video": {...}}`)
 * or the video's own fields at the top level next to `episode_number`.
 */
@Serializable
data class EpisodeDto(
    @SerialName("episode_number") val episodeNumber: Int? = null,
    val video: VideoDto? = null,
    // The flat shape: the video's fields directly on the item.
    val id: String? = null,
    val title: String? = null,
    @SerialName("duration_seconds") val durationSeconds: Int? = null,
    @SerialName("is_free") val isFree: Boolean = false,
    @SerialName("thumbnail_path") val thumbnailPath: String? = null,
    val creator: CreatorDto? = null,
    val progress: ProgressDto? = null,
) {
    /** The episode's video in either shape; null if the item has neither. */
    fun videoDto(): VideoDto? = video ?: if (id != null && title != null) {
        VideoDto(
            id = id,
            title = title,
            durationSeconds = durationSeconds,
            isFree = isFree,
            thumbnailPath = thumbnailPath,
            creator = creator,
            progress = progress,
        )
    } else {
        null
    }
}
