package com.cf.vidya.shared.domain.model

/** The Series page: the series itself and its episodes in order. */
data class SeriesDetail(
    val id: String,
    val title: String,
    val description: String?,
    val coverUrl: String,
    val creatorName: String?,
    val episodes: List<Episode>,
)

data class Episode(
    /** 1 for the first episode. */
    val number: Int,
    val video: Video,
)
