package com.cf.vidya.shared.data.repository

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.map
import com.cf.vidya.shared.core.onSuccess
import com.cf.vidya.shared.data.local.AuthTokens
import com.cf.vidya.shared.data.local.DeviceInfo
import com.cf.vidya.shared.data.local.TokenStore
import com.cf.vidya.shared.data.remote.auth.AuthApi
import com.cf.vidya.shared.data.remote.auth.DeviceDto
import com.cf.vidya.shared.data.remote.auth.VerifyOtpRequest
import com.cf.vidya.shared.domain.repository.AuthRepository

/** Phone + OTP login against the backend. Keeps the tokens it gets in [tokenStore]. */
class RemoteAuthRepository(
    private val api: AuthApi,
    private val tokenStore: TokenStore,
    private val device: DeviceInfo,
) : AuthRepository {

    override suspend fun sendOtp(mobile: String): AppResult<Unit> =
        api.sendOtp(mobile).map { }

    override suspend fun verifyOtp(mobile: String, otp: String): AppResult<Unit> {
        val request = VerifyOtpRequest(
            phone = mobile,
            code = otp,
            device = DeviceDto(device.deviceId, device.deviceName, device.platform),
        )
        return api.verifyOtp(request)
            .onSuccess { tokenStore.save(AuthTokens(it.accessToken, it.refreshToken)) }
            .map { }
    }

    override suspend fun logout(): AppResult<Unit> {
        // Tell the server to end the session, but log out on this phone even if that fails
        // (e.g. no internet): the user asked to leave, and the token expires on its own.
        tokenStore.get()?.let { api.logout(it.accessToken) }
        tokenStore.clear()
        return AppResult.Success(Unit)
    }
}
