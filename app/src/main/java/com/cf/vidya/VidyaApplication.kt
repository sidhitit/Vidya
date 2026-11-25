package com.cf.vidya

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.request.crossfade
import com.cf.vidya.shared.di.HTTP_LOGGING_PROPERTY
import com.cf.vidya.shared.di.sharedModules
import com.cf.vidya.shared.platform.androidPlatformModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class VidyaApplication : Application(), SingletonImageLoader.Factory {

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@VidyaApplication)
            // Request/response logs contain phone numbers and tokens, so debug builds only.
            properties(mapOf(HTTP_LOGGING_PROPERTY to BuildConfig.DEBUG))
            modules(sharedModules + androidPlatformModule)
        }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .crossfade(true)
            .build()
}
