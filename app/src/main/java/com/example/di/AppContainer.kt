package com.example.di

import android.content.Context
import com.example.data.datastore.SettingsDataStore
import com.example.data.db.VesperDatabase
import com.example.data.media.ArtworkColorCache
import com.example.data.media.MediaStoreScanner
import com.example.data.repository.LibraryRepository
import com.example.data.repository.SettingsRepository
import com.example.playback.PlaybackController

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: VesperDatabase = VesperDatabase.getInstance(appContext)
    val settingsDataStore: SettingsDataStore = SettingsDataStore(appContext)
    val settingsRepository: SettingsRepository = SettingsRepository(settingsDataStore)
    val mediaStoreScanner: MediaStoreScanner = MediaStoreScanner(appContext)
    val artworkColorCache: ArtworkColorCache = ArtworkColorCache(appContext)

    val libraryRepository: LibraryRepository = LibraryRepository(
        dao = database.dao(),
        scanner = mediaStoreScanner,
        settingsRepository = settingsRepository,
    )

    val playbackController: PlaybackController = PlaybackController(
        context = appContext,
        libraryRepository = libraryRepository,
        settingsRepository = settingsRepository,
    )
}
