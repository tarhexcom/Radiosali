package com.radiosali.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.radiosali.app.auth.RadiosaliAuthManager
import com.radiosali.app.billing.BazaarBillingManager
import com.radiosali.app.data.local.CatalogCache
import com.radiosali.app.data.local.LastSessionStore
import com.radiosali.app.data.local.RadiosaliDatabase
import com.radiosali.app.data.local.ResumeProgressStore
import com.radiosali.app.data.local.UserPreferences
import com.radiosali.app.data.remote.NetworkModule
import com.radiosali.app.playback.DownloadManager
import com.radiosali.app.playback.PlayerController

class RadiosaliApplication : Application(), ImageLoaderFactory {
    lateinit var database: RadiosaliDatabase
        private set
    lateinit var preferences: UserPreferences
        private set
    lateinit var catalogCache: CatalogCache
        private set
    lateinit var resumeStore: ResumeProgressStore
        private set
    lateinit var lastSessionStore: LastSessionStore
        private set
    lateinit var billingManager: BazaarBillingManager
        private set
    lateinit var authManager: RadiosaliAuthManager
        private set
    lateinit var downloadManager: DownloadManager
        private set
    lateinit var playerController: PlayerController
        private set

    override fun onCreate() {
        super.onCreate()
        database = RadiosaliDatabase.getInstance(this)
        preferences = UserPreferences(this)
        catalogCache = CatalogCache(this)
        resumeStore = ResumeProgressStore(this)
        lastSessionStore = LastSessionStore(this)
        billingManager = BazaarBillingManager(this, preferences)
        authManager = RadiosaliAuthManager(this, preferences)
        downloadManager = DownloadManager(this, database.libraryDao())
        playerController = PlayerController(
            this,
            database.libraryDao(),
            downloadManager,
            resumeStore,
            lastSessionStore,
            isAdFreeProvider = { billingManager.state.value.isAdFree }
        )
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient(NetworkModule.okHttpClient)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("radiosali_img_cache"))
                    .maxSizeBytes(64L * 1024L * 1024L)
                    .build()
            }
            .crossfade(true)
            .respectCacheHeaders(false)
            .build()
    }
}
