package com.cf.vidya.shared.domain.model

/** A single playable video, e.g. a Home "trending" item. */
data class Video(
    val id: String,
    val title: String,
    val thumbnailUrl: String,
    /** Null while the backend hasn't processed the video yet. */
    val durationSeconds: Int?,
    val isFree: Boolean,
    val creatorName: String?,
)
