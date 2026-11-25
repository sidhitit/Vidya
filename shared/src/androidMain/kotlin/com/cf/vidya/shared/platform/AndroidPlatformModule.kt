package com.cf.vidya.shared.platform

import com.cf.vidya.shared.data.local.DeviceInfo
import com.cf.vidya.shared.data.local.TokenStore
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** Android implementations of the platform interfaces the shared code needs. */
val androidPlatformModule = module {
    single<TokenStore> { AndroidTokenStore(androidContext()) }
    single<DeviceInfo> { AndroidDeviceInfo(androidContext()) }
}
