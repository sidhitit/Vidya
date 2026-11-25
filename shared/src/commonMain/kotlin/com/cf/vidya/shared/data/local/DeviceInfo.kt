package com.cf.vidya.shared.data.local

/** Sent when logging in; the backend ties each session to a device. Implemented per platform. */
interface DeviceInfo {
    /** Same value for the lifetime of the install. */
    val deviceId: String
    val deviceName: String
    /** "android", "ios" or "web", as the API expects. */
    val platform: String
}
