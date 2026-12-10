package com.cf.vidya.shared.data.remote.explore

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One item of GET /explore: a short clip cut from an episode, with the series it comes from. */
@Serializable
data class ExploreClipDto(
    val id: String,
    /** Signed HLS link to the short clip (not the full episode); expires after about 30 min. */
    @SerialName("preview_url") val previewUrl: String,
    @SerialName("thumbnail_url") val thumbnailUrl: String? = null,
    @SerialName("duration_seconds") val durationSeconds: Int? = null,
    /** Whether this user saved the episode; always false for guests. */
    val bookmarked: Boolean = false,
    val series: ExploreSeriesDto,
    val episode: ExploreEpisodeDto,
)

@Serializable
data class ExploreSeriesDto(
    val id: String,
    val title: String,
    @SerialName("cover_url") val coverUrl: String? = null,
)

@Serializable
data class ExploreEpisodeDto(
    @SerialName("video_id") val videoId: String,
    @SerialName("episode_number") val episodeNumber: Int? = null,
)

/** GET /explore/:id/playback */
@Serializable
data class ExplorePlaybackDto(
    @SerialName("preview_url") val previewUrl: String,
)
