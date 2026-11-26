package com.cf.vidya.shared.data.remote.auth

import kotlinx.serialization.Serializable

// Shapes of the /auth JSON, field for field. Mapped to domain types in the repository.

@Serializable
data class SendOtpRequest(val phone: String)

@Serializable
data class SendOtpResponse(
    val sent: Boolean,
    val expiresIn: Int,
    val channel: String,
    /** Only in mock mode on staging: the OTP to type. */
    val devCode: String? = null,
)

@Serializable
data class VerifyOtpRequest(val phone: String, val code: String, val device: DeviceDto)

@Serializable
data class DeviceDto(val deviceId: String, val deviceName: String?, val platform: String)

@Serializable
data class AuthTokensDto(
    val accessToken: String,
    val refreshToken: String,
    /** Seconds until [accessToken] expires. */
    val expiresIn: Int,
    val tokenType: String,
    val user: UserDto? = null,
)

@Serializable
data class UserDto(
    // Ids are always strings in this API; never parse them to numbers.
    val id: String,
    val phone: String,
    val name: String? = null,
    val preferredLanguage: String? = null,
)

@Serializable
data class RefreshTokenRequest(val refreshToken: String)