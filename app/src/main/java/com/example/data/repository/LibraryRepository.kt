package com.example.data.repository

import com.example.data.db.ExcludedFolderEntity
import com.example.data.db.FavoriteEntity
import com.example.data.db.HiddenTrackEntity
import com.example.data.db.PlayHistoryEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistRow
import com.example.data.db.SearchHistoryEntity
import com.example.data.db.TrackWithMeta
import com.example.data.db.VesperDao
import com.example.data.media.MediaStoreScanner
import com.example.domain.model.AlbumSummary
import com.example.domain.model.ArtistSummary
import com.example.domain.model.FolderSummary
import com.example.domain.model.PlaylistSummary
import com.example.domain.model.ScanState
import com.example.domain.model.SearchResults
import com.example.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class LibraryRepository(
    private val dao: VesperDao,
    private val scanner: MediaStoreScanner,
    private val settingsRepository: SettingsRepository,
) {
    private val scanMutex = Mutex()
    private val _scanState = MutableStateFlow<ScanState>(ScanState.Idle)
    val scanState: StateFlow<ScanState> = _scanState.asStateFlow()

    val visibleTracks: Flow<List<Track>> = dao.observeVisibleTracks().map { list ->
        list.map { it.toDomain() }
    }

    val playlists: Flow<List<PlaylistSummary>> = dao.observePlaylists().map { list ->
        list.map { it.toDomain() }
    }

    val excludedFolders: Flow<List<ExcludedFolderEntity>> = dao.observeExcludedFolders()
    val hiddenTrackCount: Flow<Int> = dao.observeHiddenTrackCount()

    val searchHistory: Flow<List<String>> = dao.observeSearchHistory().map { list ->
        list.map { it.query }
    }

    val albums: Flow<List<AlbumSummary>> = visibleTracks.map { tracks ->
        deriveAlbums(tracks)
    }

    val artists: Flow<List<ArtistSummary>> = visibleTracks.map { tracks ->
        deriveArtists(tracks)
    }

    val folders: Flow<List<FolderSummary>> = visibleTracks.map { tracks ->
        deriveFolders(tracks)
    }

    fun observePlaylistTracks(playlistId: Long): Flow<List<Track>> {
        return dao.observePlaylistTracks(playlistId).map { list -> list.map { it.toDomain() } }
    }

    suspend fun getTracksByIds(ids: List<String>): List<Track> = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext emptyList()
        val fetched = ids.chunked(400).flatMap { batch -> dao.getTracksByIds(batch) }
        val byId = fetched.associateBy { it.id }
        ids.mapNotNull { byId[it]?.toDomain() }
    }

    suspend fun hasCompletedInitialScan(): Boolean = settingsRepository.hasCompletedInitialScan()

    suspend fun triggerScanIfNeeded(minDurationSeconds: Int) {
        if (hasCompletedInitialScan()) return
        rescanLibrary(minDurationSeconds = minDurationSeconds, refreshArtworkKey = false)
    }

    suspend fun rescanLibrary(
        minDurationSeconds: Int,
        refreshArtworkKey: Boolean = false,
    ): ScanState {
        if (!scanMutex.tryLock()) {
            return _scanState.value
        }
        return try {
            _scanState.value = ScanState.Scanning("Scanning device audio…")
            val result = scanner.scanAudio(
                minDurationSeconds = minDurationSeconds,
                refreshArtworkKey = refreshArtworkKey,
            )
            if (!result.providerReturnedResult) {
                val error = ScanState.Error("Unable to access device audio right now.")
                _scanState.value = error
                return error
            }

            _scanState.value = ScanState.Scanning("Updating library…")
            val existingIds = withContext(Dispatchers.IO) { dao.getAllTrackIds() }.toSet()
            val scannedIds = result.tracks.mapTo(HashSet(result.tracks.size)) { it.id }
            val removedIds = existingIds.filterNot { it in scannedIds }

            // Safety guard: never wipe a non-empty library if a transient provider glitch returned zero
            // when the user didn't explicitly filter everything out.
            val safeToDelete = if (result.tracks.isEmpty() && existingIds.size > 5) {
                emptyList()
            } else {
                removedIds
            }

            withContext(Dispatchers.IO) {
                dao.replaceScanResults(result.tracks, safeToDelete)
            }
            settingsRepository.setInitialScanCompleted(true)
            val completed = ScanState.Completed(
                trackCount = result.tracks.size,
                removedCount = safeToDelete.size,
                timestampMs = System.currentTimeMillis(),
            )
            _scanState.value = completed
            completed
        } catch (e: Exception) {
            val error = ScanState.Error("Scan failed. Keeping your existing library.")
            _scanState.value = error
            error
        } finally {
            scanMutex.unlock()
        }
    }

    suspend fun clearScanStatus() {
        if (_scanState.value !is ScanState.Scanning) {
            _scanState.value = ScanState.Idle
        }
    }

    suspend fun removeMissingTrack(trackId: String) = withContext(Dispatchers.IO) {
        dao.deleteTrackById(trackId)
    }

    // Favorites
    suspend fun setFavorite(trackId: String, favorite: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (favorite) {
                dao.insertFavorite(FavoriteEntity(trackId = trackId, addedAtMs = System.currentTimeMillis()))
            } else {
                dao.deleteFavorite(trackId)
            }
        }
    }

    suspend fun toggleFavorite(trackId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val currently = dao.isFavorite(trackId)
            if (currently) {
                dao.deleteFavorite(trackId)
                false
            } else {
                dao.insertFavorite(FavoriteEntity(trackId = trackId, addedAtMs = System.currentTimeMillis()))
                true
            }
        }
    }

    // Play history
    suspend fun recordTrackStarted(trackId: String) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val existing = dao.getPlayHistory(trackId)
        val entry = PlayHistoryEntity(
            trackId = trackId,
            lastPlayedMs = now,
            playCount = (existing?.playCount ?: 0) + 1,
            lastPositionMs = existing?.lastPositionMs ?: 0L,
        )
        dao.upsertPlayHistory(entry)
    }

    suspend fun updateTrackPosition(trackId: String, positionMs: Long) = withContext(Dispatchers.IO) {
        val existing = dao.getPlayHistory(trackId)
        if (existing != null) {
            dao.updateTrackPosition(trackId, positionMs.coerceAtLeast(0L))
        } else {
            dao.upsertPlayHistory(
                PlayHistoryEntity(
                    trackId = trackId,
                    lastPlayedMs = System.currentTimeMillis(),
                    playCount = 1,
                    lastPositionMs = positionMs.coerceAtLeast(0L),
                ),
            )
        }
    }

    // Hidden tracks & Excluded folders
    suspend fun hideTrack(trackId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { dao.hideTrack(HiddenTrackEntity(trackId, System.currentTimeMillis())) }
    }

    suspend fun restoreHiddenTracks(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { dao.clearHiddenTracks() }
    }

    suspend fun excludeFolder(folderKey: String, displayName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            dao.insertExcludedFolder(
                ExcludedFolderEntity(
                    folderKey = folderKey,
                    displayName = displayName,
                    addedAtMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    suspend fun includeFolder(folderKey: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { dao.deleteExcludedFolder(folderKey) }
    }

    // Playlists
    suspend fun createPlaylist(name: String, initialTrackIds: List<String> = emptyList()): Result<Long> =
        withContext(Dispatchers.IO) {
            val clean = name.trim()
            if (clean.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Name is required"))
            runCatching {
                val now = System.currentTimeMillis()
                val id = dao.insertPlaylist(
                    PlaylistEntity(name = clean, createdAtMs = now, updatedAtMs = now),
                )
                if (initialTrackIds.isNotEmpty()) {
                    dao.replacePlaylistEntries(id, initialTrackIds, now)
                }
                id
            }
        }

    suspend fun renamePlaylist(playlistId: Long, newName: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val clean = newName.trim()
            if (clean.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Name is required"))
            runCatching { dao.renamePlaylist(playlistId, clean, System.currentTimeMillis()) }
        }

    suspend fun deletePlaylist(playlistId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { dao.deletePlaylist(playlistId) }
    }

    suspend fun addTracksToPlaylist(playlistId: Long, trackIds: List<String>): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (trackIds.isEmpty()) return@withContext Result.success(Unit)
            runCatching {
                dao.appendTracksToPlaylist(playlistId, trackIds, System.currentTimeMillis())
            }
        }

    suspend fun replacePlaylistOrder(playlistId: Long, orderedTrackIds: List<String>): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                dao.replacePlaylistEntries(playlistId, orderedTrackIds, System.currentTimeMillis())
            }
        }

    // Search
    suspend fun search(query: String, limitPerGroup: Int = 8): SearchResults = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) return@withContext SearchResults()
        val tracks = dao.searchTracks(clean, limitPerGroup * 2).map { it.toDomain() }
        val playlists = dao.searchPlaylists(clean, limitPerGroup).map { it.toDomain() }
        val allVisible = visibleTracks.first()
        val lower = clean.lowercase()
        val matchedAlbums = deriveAlbums(allVisible)
            .filter { it.title.lowercase().contains(lower) || it.artist.lowercase().contains(lower) }
            .take(limitPerGroup)
        val matchedArtists = deriveArtists(allVisible)
            .filter { it.name.lowercase().contains(lower) }
            .take(limitPerGroup)
        val matchedFolders = deriveFolders(allVisible)
            .filter { it.displayName.lowercase().contains(lower) || it.folderKey.lowercase().contains(lower) }
            .take(limitPerGroup)

        SearchResults(
            query = clean,
            tracks = tracks.take(limitPerGroup),
            albums = matchedAlbums,
            artists = matchedArtists,
            playlists = playlists,
            folders = matchedFolders,
        )
    }

    suspend fun saveSearchQuery(query: String) = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext
        dao.insertSearchHistory(SearchHistoryEntity(query = clean, timestampMs = System.currentTimeMillis()))
        dao.trimSearchHistory()
    }

    suspend fun clearSearchHistory() = withContext(Dispatchers.IO) {
        dao.clearSearchHistory()
    }

    companion object {
        fun deriveAlbums(tracks: List<Track>): List<AlbumSummary> {
            return tracks.groupBy { "${it.albumId}::${it.album.lowercase()}" }
                .map { (key, items) ->
                    val first = items.first()
                    AlbumSummary(
                        key = key,
                        albumId = first.albumId,
                        title = first.album,
                        artist = items.map { it.artist }.distinct().singleOrNull() ?: first.artist,
                        trackCount = items.size,
                        artworkUri = items.firstOrNull { it.artworkUri.isNotBlank() }?.artworkUri.orEmpty(),
                        totalDurationMs = items.sumOf { it.durationMs },
                        year = items.maxOfOrNull { it.year } ?: 0,
                    )
                }
                .sortedBy { it.title.lowercase() }
        }

        fun deriveArtists(tracks: List<Track>): List<ArtistSummary> {
            return tracks.groupBy { it.artist.lowercase() }
                .map { (key, items) ->
                    val first = items.first()
                    ArtistSummary(
                        key = key,
                        name = first.artist,
                        trackCount = items.size,
                        albumCount = items.map { "${it.albumId}::${it.album.lowercase()}" }.distinct().size,
                        artworkUri = items.firstOrNull { it.artworkUri.isNotBlank() }?.artworkUri.orEmpty(),
                    )
                }
                .sortedBy { it.name.lowercase() }
        }

        fun deriveFolders(tracks: List<Track>): List<FolderSummary> {
            return tracks.groupBy { it.folderKey }
                .map { (key, items) ->
                    FolderSummary(
                        folderKey = key,
                        displayName = items.first().folderName,
                        trackCount = items.size,
                        artworkUri = items.firstOrNull { it.artworkUri.isNotBlank() }?.artworkUri.orEmpty(),
                    )
                }
                .sortedBy { it.displayName.lowercase() }
        }
    }
}

private fun TrackWithMeta.toDomain(): Track = Track(
    id = id,
    title = title,
    artist = artist,
    album = album,
    albumId = albumId,
    durationMs = durationMs,
    trackNumber = trackNumber,
    year = year,
    dateAddedSec = dateAddedSec,
    dateModifiedSec = dateModifiedSec,
    contentUri = contentUri,
    filePath = filePath,
    folderKey = folderKey,
    folderName = folderName,
    sizeBytes = sizeBytes,
    mimeType = mimeType,
    artworkUri = artworkUri,
    hasMissingTitle = hasMissingTitle,
    hasMissingArtist = hasMissingArtist,
    isFavorite = isFavorite,
    playCount = playCount ?: 0,
    lastPlayedMs = lastPlayedMs ?: 0L,
    lastPositionMs = lastPositionMs ?: 0L,
)

private fun PlaylistRow.toDomain(): PlaylistSummary = PlaylistSummary(
    id = id,
    name = name,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
    trackCount = trackCount,
    artworkUri = artworkUri,
)
