package com.cf.vidya.shared.core.session

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Lets the network layer tell the UI "the session is over, show Login".
 * Fired when the server rejects the refresh token (expired, revoked, or reused).
 *
 * A Channel, not a SharedFlow: if no screen is listening at that moment (e.g. during a rotation),
 * the event waits until one is, and it's delivered once.
 */
class SessionEvents {
    private val _expired = Channel<Unit>(Channel.CONFLATED)
    val expired: Flow<Unit> = _expired.receiveAsFlow()

    fun onExpired() {
        _expired.trySend(Unit)
    }
}
