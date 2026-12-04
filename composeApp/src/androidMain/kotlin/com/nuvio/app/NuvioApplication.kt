package com.nuvio.app

import android.app.Application
import android.os.Build
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.request.allowRgb565
import com.nuvio.app.core.ui.LightMode
import com.nuvio.app.core.ui.LightModeStorage
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.network.cachecontrol.CacheControlCacheStrategy
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.crossfade
import coil3.svg.SvgDecoder
import com.nuvio.app.core.network.DnsPlatform
import com.nuvio.app.core.network.SharedOkHttpClient
import com.nuvio.app.core.poster.CustomPosterFallbackInterceptor
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp

/**
 * Custom Application class that implements [SingletonImageLoader.Factory] to guarantee
 * the Coil ImageLoader (with [CustomPosterFallbackInterceptor]) is created before any
 * image request. Without this, Coil's auto-init ContentProvider creates the singleton
 * before MainActivity.onCreate, and interceptors registered later are ignored.
 */
class NuvioApplication : Application(), SingletonImageLoader.Factory {

    override fun onCreate() {
        super.onCreate()
        LightModeStorage.initialize(this)
        com.nuvio.app.features.trakt.TraktCredentialsStorage.initialize(this)
        // Filet de sécurité : si l'APK de mise à jour est resté (installation déjà faite), on le supprime.
        Thread { runCatching { java.io.File(cacheDir, "updates").deleteRecursively() } }.start()
        DnsPlatform.initialize(this)
    }

    override fun newImageLoader(context: android.content.Context): ImageLoader {
        // Light mode: smaller memory cache, 16-bit images, no fade, so weak devices don't run out of memory.
        val light = LightMode.isActive
        return ImageLoader.Builder(context)
            .crossfade(!light)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .apply {
                if (light) {
                    memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.10).build() }
                    allowRgb565(true)
                }
            }
            .components {
                add(com.nuvio.app.core.poster.PosterOverrideInterceptor())
                    add(CustomPosterFallbackInterceptor())
                add(SvgDecoder.Factory())
                add(
                    KtorNetworkFetcherFactory(
                        httpClient = {
                            HttpClient(OkHttp) { engine { preconfigured = SharedOkHttpClient.base } }
                        },
                        cacheStrategy = { CacheControlCacheStrategy() },
                    ),
                )
                if (Build.VERSION.SDK_INT >= 28) {
                    add(AnimatedImageDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .build()
    }
}
