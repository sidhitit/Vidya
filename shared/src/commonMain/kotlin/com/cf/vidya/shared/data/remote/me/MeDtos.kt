package com.cf.vidya.shared.data.remote.me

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
