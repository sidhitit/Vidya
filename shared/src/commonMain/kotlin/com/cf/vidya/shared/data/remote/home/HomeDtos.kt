package com.cf.vidya.shared.data.remote.home
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class HomeDto(
    val trending: List<VideoDto> = emptyList(),
    // Shape unknown until we're logged in; keep it raw for now
    @SerialName("continue_watching") val continueWatching: List<JsonElement> = emptyList(),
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
)

@Serializable
data class CreatorDto(val id: String, val name: String)