package com.cf.vidya.shared.core.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Counts watch-progress saves that are still on their way to the server.
 *
 * On Back from the player, its last save and Home's reload start at almost the same moment.
 * Home waits here first, so it doesn't read the old position before the new one is stored.
 */
class PendingProgressSaves {
    private val count = MutableStateFlow(0)

    /** Runs [save], counted as pending until it finishes (or fails). */
    suspend fun <T> track(save: suspend () -> T): T {
        count.update { it + 1 }
        try {
            return save()
        } finally {
            count.update { it - 1 }
        }
    }

    /** Returns once no save is pending, or after [timeoutMs] so a slow network can't stall the caller. */
    suspend fun awaitNone(timeoutMs: Long = DEFAULT_TIMEOUT_MS) {
        withTimeoutOrNull(timeoutMs) { count.first { it == 0 } }
    }

    private companion object {
        const val DEFAULT_TIMEOUT_MS = 5_000L
    }
}
