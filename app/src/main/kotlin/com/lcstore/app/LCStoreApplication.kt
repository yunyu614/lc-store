package com.lcstore.app

import android.app.Application
import android.content.IntentFilter
import android.os.Build
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.ktor3.KtorNetworkFetcherFactory
import com.lcstore.app.data.platform.DebugLogging
import com.lcstore.app.di.dataModules
import com.lcstore.app.install.androidInstallPlatformModule
import com.lcstore.app.ui.di.appUiModule
import io.ktor.client.HttpClient
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.lsposed.hiddenapibypass.HiddenApiBypass

class LCStoreApplication : Application(), SingletonImageLoader.Factory {

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { HiddenApiBypass.addHiddenApiExemptions("") }
        }
        DebugLogging.enabled = BuildConfig.DEBUG

        startKoin {
            androidContext(this@LCStoreApplication)
            modules(
                dataModules + listOf(
                    androidInstallPlatformModule,
                    appUiModule,
                ),
            )
        }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        val httpClient = runCatching { get<HttpClient>() }.getOrNull()
        return ImageLoader.Builder(context)
            .components {
                if (httpClient != null) {
                    add(KtorNetworkFetcherFactory(httpClient))
                }
            }
            .build()
    }
}
