package com.cf.vidya.shared.data.remote.home
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HomeDto(
    val trending: List<VideoDto> = emptyList(),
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
)

@Serializable
data class CreatorDto(val id: String, val name: String)