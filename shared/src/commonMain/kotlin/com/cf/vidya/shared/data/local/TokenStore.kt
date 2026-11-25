package com.cf.vidya.shared.data.local

data class AuthTokens(val accessToken: String, val refreshToken: String)

/** Keeps the signed-in session between app launches. Implemented per platform. */
interface TokenStore {
    fun save(tokens: AuthTokens)
    fun get(): AuthTokens?
    fun clear()
}
