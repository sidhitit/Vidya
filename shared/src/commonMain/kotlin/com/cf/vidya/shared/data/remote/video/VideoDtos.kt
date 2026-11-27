package com.cf.vidya.shared.data.remote.video

import com.cf.vidya.shared.data.remote.home.CreatorDto
import com.cf.vidya.shared.data.remote.home.ProgressDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** GET /videos/:id — one video with whether this user may play it. */
@Serializable
data class VideoDetailDto(
    val id: String,
    val title: String,
    val description: String? = null,
    @SerialName("duration_seconds") val durationSeconds: Int? = null,
    @SerialName("is_free") val isFree: Boolean = false,
    @SerialName("thumbnail_path") val thumbnailPath: String? = null,
    val creator: CreatorDto? = null,
    val access: VideoAccessDto,
    /** Where this user stopped last time; null if never watched (or logged out). */
    val progress: ProgressDto? = null,
)

/** e.g. {"can_play": true, "reason": "open_access"} or {"can_play": false, "reason": "login_required"}. */
@Serializable
data class VideoAccessDto(
    @SerialName("can_play") val canPlay: Boolean,
    val reason: String? = null,
)

/** GET /videos/:id/playback — a signed HLS link that works for a limited time. */
@Serializable
data class PlaybackDto(
    @SerialName("manifest_url") val manifestUrl: String,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("resume_position_seconds") val resumePositionSeconds: Int = 0,
)

/** Body of PUT /videos/:id/progress. duration_seconds must be at least 1, so it's left out when unknown. */
@Serializable
data class SaveProgressRequest(
    @SerialName("position_seconds") val positionSeconds: Int,
    @SerialName("duration_seconds") val durationSeconds: Int? = null,
)
