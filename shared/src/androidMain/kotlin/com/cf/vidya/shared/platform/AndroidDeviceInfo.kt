package com.cf.vidya.shared.platform

import android.content.Context
import android.os.Build
import com.cf.vidya.shared.data.local.DeviceInfo
import java.util.UUID

class AndroidDeviceInfo(context: Context) : DeviceInfo {

    private val prefs = context.getSharedPreferences("vidya_device", Context.MODE_PRIVATE)

    // A random id made on first use and then kept. Hardware ids are restricted on Android
    // for privacy, so a per-install id is the standard choice; it changes only on reinstall.
    override val deviceId: String by lazy {
        prefs.getString(KEY_ID, null)
            ?: UUID.randomUUID().toString().also { prefs.edit().putString(KEY_ID, it).apply() }
    }

    override val deviceName: String = "${Build.MANUFACTURER} ${Build.MODEL}"
    override val platform: String = "android"

    private companion object {
        const val KEY_ID = "device_id"
    }
}
