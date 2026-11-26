package com.cf.vidya.shared.domain.repository

import com.cf.vidya.shared.core.AppResult

interface AuthRepository {
    suspend fun sendOtp(mobile: String): AppResult<Unit>
    suspend fun verifyOtp(mobile: String, otp: String): AppResult<Unit>
    suspend fun logout(): AppResult<Unit>

    /** True when a session is saved on this device, so the app can skip Login on launch. */
    fun isLoggedIn(): Boolean
}
