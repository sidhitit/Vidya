package com.cf.vidya.shared.data.remote.auth

import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.session.SessionEvents
import com.cf.vidya.shared.data.local.AuthTokens
import com.cf.vidya.shared.data.local.TokenStore
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer

/**
 * Adds "Authorization: Bearer <access token>" to every request, and when the server answers 401,
 * swaps the refresh token for a new pair and retries the request once. The user never notices.
 *
 * If several requests get a 401 at the same time, the plugin refreshes only once; that matters because
 * refresh tokens rotate, and using the same one twice makes the server end the session (REFRESH_REUSE).
 */
fun HttpClientConfig<*>.installBearerAuth(tokenStore: TokenStore, sessionEvents: SessionEvents) {
    install(Auth) {
        bearer {
            loadTokens { tokenStore.get()?.toBearer() }

            refreshTokens {
                val refreshToken = oldTokens?.refreshToken ?: return@refreshTokens null
                when (val result = AuthApi(client).refresh(refreshToken)) {
                    is AppResult.Success -> {
                        val tokens = AuthTokens(result.data.accessToken, result.data.refreshToken)
                        tokenStore.save(tokens)
                        tokens.toBearer()
                    }
                    is AppResult.Failure -> {
                        // Only a rejected refresh token ends the session. No internet or a server
                        // error does not: the tokens are kept and the next call tries again.
                        if (result.error is AppError.Unauthorized) {
                            tokenStore.clear()
                            sessionEvents.onExpired()
                        }
                        null
                    }
                }
            }
        }
    }
}

private fun AuthTokens.toBearer() = BearerTokens(accessToken, refreshToken)
