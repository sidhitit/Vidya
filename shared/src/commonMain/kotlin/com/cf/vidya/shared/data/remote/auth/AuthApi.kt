package com.cf.vidya.shared.data.remote.auth

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.network.apiCall
import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlinx.serialization.json.JsonElement

/** The /auth endpoints, one function each. Just HTTP; no app logic. */
class AuthApi(private val client: HttpClient) {

    suspend fun sendOtp(phone: String): AppResult<SendOtpResponse> =
        client.apiCall { post("auth/otp/send") { setBody(SendOtpRequest(phone)) } }

    suspend fun verifyOtp(request: VerifyOtpRequest): AppResult<AuthTokensDto> =
        client.apiCall { post("auth/otp/verify") { setBody(request) } }

    /** Ends this session on the server. The response body isn't used. */
    suspend fun logout(accessToken: String): AppResult<JsonElement> =
        client.apiCall { post("auth/logout") { bearerAuth(accessToken) } }
}
