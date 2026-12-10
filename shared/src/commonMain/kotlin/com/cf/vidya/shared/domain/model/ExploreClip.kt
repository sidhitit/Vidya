package com.cf.vidya.shared.domain.model

/** One clip in the Explore feed: a few seconds cut from an episode, to make people want the series. */
data class ExploreClip(
    val id: String,
    /** The episode the clip comes from: Save bookmarks this video. */
    val videoId: String,
    val episodeNumber: Int?,
    val series: SeriesPoster,
    /** The short clip itself (HLS), not the full episode. */
    val clipUrl: String,
    /** Shown while the clip loads; empty if there is none. */
    val thumbnailUrl: String,
    /** Whether the episode is in My Library. */
    val isSaved: Boolean = false,
)
