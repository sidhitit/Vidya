package com.cf.vidya.shared.data.remote.me

import com.cf.vidya.shared.data.remote.home.SeriesSummaryDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** GET /me */
@Serializable
data class MeDto(
    val id: String,
    val phone: String,
    val name: String? = null,
    val access: AccessDto = AccessDto(),
)

@Serializable
data class AccessDto(
    /** True while a pass or subscription is active. */
    @SerialName("has_access") val hasAccess: Boolean = false,
    @SerialName("access_ends_at") val accessEndsAt: String? = null,
    @SerialName("free_videos_remaining_today") val freeVideosRemainingToday: Int? = null,
    @SerialName("free_videos_limit") val freeVideosLimit: Int? = null,
)

/** One item of GET /me/bookmarks: a saved video, with the series it belongs to (if any). */
@Serializable
data class SavedVideoDto(
    val id: String,
    val title: String,
    @SerialName("thumbnail_url") val thumbnailUrl: String? = null,
    @SerialName("thumbnail_path") val thumbnailPath: String? = null,
    @SerialName("episode_number") val episodeNumber: Int? = null,
    /** Null when the video isn't part of a series. */
    val series: SeriesSummaryDto? = null,
)
