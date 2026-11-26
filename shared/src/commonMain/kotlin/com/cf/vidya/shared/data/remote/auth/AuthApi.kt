package com.cf.vidya.shared.data.remote.auth

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.network.apiCall
import io.ktor.client.HttpClient
import io.ktor.client.plugins.auth.AuthCircuitBreaker
import io.ktor.client.plugins.auth.clearAuthTokens
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlinx.serialization.json.JsonElement

/** The /auth endpoints, one function each. Just HTTP; no app logic. */
class AuthApi(private val client: HttpClient) {

    // The OTP calls are public and answer 401 for a wrong code, so they skip the Auth plugin:
    // otherwise a wrong OTP would look like an expired token and trigger a refresh.
    suspend fun sendOtp(phone: String): AppResult<SendOtpResponse> =
        client.apiCall {
            post("auth/otp/send") {
                attributes.put(AuthCircuitBreaker, Unit)
                setBody(SendOtpRequest(phone))
            }
        }

    suspend fun verifyOtp(request: VerifyOtpRequest): AppResult<AuthTokensDto> =
        client.apiCall {
            post("auth/otp/verify") {
                attributes.put(AuthCircuitBreaker, Unit)
                setBody(request)
            }
        }

    /** Swaps a refresh token for a new pair. The old refresh token stops working (rotation). */
    suspend fun refresh(refreshToken: String): AppResult<AuthTokensDto> =
        client.apiCall {
            post("auth/token/refresh") {
                // Tells the Auth plugin to leave this request alone: no access token,
                // and no refresh-on-401 (which would loop).
                attributes.put(AuthCircuitBreaker, Unit)
                setBody(RefreshTokenRequest(refreshToken))
            }
        }

    /** Ends this session on the server. The Auth plugin attaches the access token. The response body isn't used. */
    suspend fun logout(): AppResult<JsonElement> = client.apiCall { post("auth/logout") }

    /** The Auth plugin keeps tokens in memory; call after login and logout so it re-reads TokenStore. */
    fun clearAuthCache() = client.clearAuthTokens()
}
