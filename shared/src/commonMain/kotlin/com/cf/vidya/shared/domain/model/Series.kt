package com.cf.vidya.shared.domain.model

data class Series(
    val id: String,
    val title: String,
    val posterUrl: String,
    val viewCount: Long,
    val totalEpisodes: Int,
    val isPremium: Boolean,
)

/** A series as a poster: Home's carousel. Tapping it opens the Series page. */
data class SeriesPoster(
    val id: String,
    val title: String,
    val posterUrl: String,
)

/** A video the user started and hasn't finished, with where they stopped. */
data class ContinueWatching(
    val video: Video,
    val positionSeconds: Int,
) {
    /** How far through the video the user is, from 0 to 1 (2 min of 6 → 0.33). 0 if the length is unknown. */
    val progress: Float
        get() {
            val duration = video.durationSeconds ?: return 0f
            if (duration <= 0) return 0f
            return (positionSeconds.toFloat() / duration).coerceIn(0f, 1f)
        }

    /** Whole minutes left, rounded up so a few seconds still reads "1 min"; null if the length is unknown. */
    val minutesLeft: Int?
        get() {
            val duration = video.durationSeconds ?: return null
            val secondsLeft = (duration - positionSeconds).coerceAtLeast(0)
            return (secondsLeft + 59) / 60
        }
}

data class HomeFeed(
    /** Home carousel: GET /home → new_series. */
    val newSeries: List<SeriesPoster>,
    val continueWatching: List<ContinueWatching>,
)
