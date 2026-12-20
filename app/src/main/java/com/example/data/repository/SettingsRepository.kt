package com.example.data.repository

import com.example.data.datastore.SettingsDataStore
import com.example.domain.model.AppSettings
import com.example.domain.model.SavedSession
import kotlinx.coroutines.flow.Flow

class SettingsRepository(private val dataStore: SettingsDataStore) {
    val settings: Flow<AppSettings> = dataStore.settingsFlow

    suspend fun update(transform: (AppSettings) -> AppSettings) = dataStore.update(transform)

    suspend fun hasCompletedInitialScan(): Boolean = dataStore.hasCompletedInitialScan()

    suspend fun setInitialScanCompleted(done: Boolean) = dataStore.setInitialScanCompleted(done)

    suspend fun loadSavedSession(): SavedSession = dataStore.loadSavedSession()

    suspend fun saveSession(session: SavedSession) = dataStore.saveSession(session)
}
