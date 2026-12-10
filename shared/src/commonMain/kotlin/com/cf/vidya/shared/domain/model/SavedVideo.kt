package com.cf.vidya.shared.domain.model

/** An episode the user saved (e.g. from Explore). It shows in My Library and opens its series. */
data class SavedVideo(
    val videoId: String,
    val title: String,
    val thumbnailUrl: String,
    /** Null for a video that isn't part of a series: tapping it plays the video instead. */
    val series: SeriesPoster?,
    val episodeNumber: Int?,
)
