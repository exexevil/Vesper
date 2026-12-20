package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class VesperApplication : Application(), ImageLoaderFactory {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var lightweightArtwork = false

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            lightweightArtwork = container.settingsRepository.settings.first().lightweightArtwork
        }
    }

    override fun newImageLoader(): ImageLoader {
        val memoryPercent = if (lightweightArtwork) 0.12 else 0.22
        val diskBytes = if (lightweightArtwork) 24L * 1024 * 1024 else 48L * 1024 * 1024

        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(memoryPercent)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("artwork_cache"))
                    .maxSizeBytes(diskBytes)
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(180)
            .build()
    }
}
