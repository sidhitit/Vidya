package com.cf.vidya.shared.domain.model

import kotlin.time.Instant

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
    /** Null when the user hasn't watched it (or isn't logged in). */
    val progress: WatchProgress? = null,
)

data class WatchProgress(
    val positionSeconds: Int,
    /** Set by the backend once the episode was watched to the end. */
    val completed: Boolean,
    val lastWatchedAt: Instant?,
)

/** What the Series page's big button does: which episode, and whether it's a fresh start or a resume. */
data class PlayTarget(val episode: Episode, val action: PlayAction)

enum class PlayAction {
    /** Not started: "Play Ep 3". */
    Play,

    /** Partly watched: "Resume Ep 3". */
    Resume,

    /** Every episode is finished: "Watch again", from episode 1. */
    WatchAgain,
}

/**
 * Picks the episode for the big button, following what the user was last doing:
 * 1. Nothing watched yet: the first episode.
 * 2. The most recently watched episode, if it isn't finished.
 * 3. Otherwise the next unfinished episode after it,
 * 4. or, if it was the last one, the first unfinished episode in the series.
 * 5. Everything finished: watch again from the first episode.
 *
 * Null only when there are no episodes.
 */
fun List<Episode>.playTarget(): PlayTarget? {
    if (isEmpty()) return null
    val lastIndex = withIndex()
        .filter { it.value.progress?.lastWatchedAt != null }
        .maxByOrNull { it.value.progress!!.lastWatchedAt!! }
        ?.index
        ?: return start(first())

    val unfinished = { episode: Episode -> episode.progress?.completed != true }
    val next = getOrNull(lastIndex)?.takeIf(unfinished)
        ?: drop(lastIndex + 1).firstOrNull(unfinished)
        ?: firstOrNull(unfinished)
        ?: return PlayTarget(first(), PlayAction.WatchAgain)
    return start(next)
}

private fun start(episode: Episode): PlayTarget {
    val started = (episode.progress?.positionSeconds ?: 0) > 0 && episode.progress?.completed != true
    return PlayTarget(episode, if (started) PlayAction.Resume else PlayAction.Play)
}
