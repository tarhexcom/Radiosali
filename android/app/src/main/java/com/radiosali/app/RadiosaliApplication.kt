package com.radiosali.app

import android.app.Application
import com.radiosali.app.data.local.RadiosaliDatabase
import com.radiosali.app.data.local.UserPreferences
import com.radiosali.app.playback.DownloadManager
import com.radiosali.app.playback.PlayerController

class RadiosaliApplication : Application() {
    lateinit var database: RadiosaliDatabase
        private set
    lateinit var preferences: UserPreferences
        private set
    lateinit var downloadManager: DownloadManager
        private set
    lateinit var playerController: PlayerController
        private set

    override fun onCreate() {
        super.onCreate()
        database = RadiosaliDatabase.getInstance(this)
        preferences = UserPreferences(this)
        downloadManager = DownloadManager(this, database.libraryDao())
        playerController = PlayerController(this, database.libraryDao(), downloadManager)
    }
}
