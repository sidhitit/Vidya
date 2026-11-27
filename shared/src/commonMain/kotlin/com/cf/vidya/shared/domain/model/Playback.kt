package com.cf.vidya.shared.domain.model

/** A video as the player needs it: what it is, and whether this user may watch it. */
data class VideoDetail(
    val video: Video,
    val description: String?,
    val canPlay: Boolean,
    /** Why it can't be played, as the server says it (e.g. "login_required"); null when it can. */
    val lockReason: String?,
)

/** A ready-to-play stream. The link stops working after a while, so fetch a new one when it fails. */
data class PlaybackSession(
    /** The HLS master playlist (.m3u8) to hand to the player. */
    val manifestUrl: String,
    /** Where to start, in seconds; the server remembers where the user stopped. */
    val resumePositionSeconds: Int,
)
