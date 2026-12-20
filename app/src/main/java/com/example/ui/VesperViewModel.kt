package com.example.ui

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.Manifest
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.Coil
import coil.annotation.ExperimentalCoilApi
import com.example.VesperApplication
import com.example.data.db.ExcludedFolderEntity
import com.example.domain.model.AlbumSummary
import com.example.domain.model.AppSettings
import com.example.domain.model.ArtistSummary
import com.example.domain.model.FolderSummary
import com.example.domain.model.HomeContent
import com.example.domain.model.PaletteAccent
import com.example.domain.model.PlayerState
import com.example.domain.model.PlaylistSummary
import com.example.domain.model.ProgressState
import com.example.domain.model.ScanState
import com.example.domain.model.SearchResults
import com.example.domain.model.SortConfig
import com.example.domain.model.Track
import com.example.domain.rules.LibraryRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class VesperViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as VesperApplication).container
    private val libraryRepo = container.libraryRepository
    private val settingsRepo = container.settingsRepository
    private val playback = container.playbackController
    private val colorCache = container.artworkColorCache

    val settings: StateFlow<AppSettings> = settingsRepo.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val allTracks: StateFlow<List<Track>> = libraryRepo.visibleTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val albums: StateFlow<List<AlbumSummary>> = libraryRepo.albums
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val artists: StateFlow<List<ArtistSummary>> = libraryRepo.artists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val folders: StateFlow<List<FolderSummary>> = libraryRepo.folders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlists: StateFlow<List<PlaylistSummary>> = libraryRepo.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val excludedFolders: StateFlow<List<ExcludedFolderEntity>> = libraryRepo.excludedFolders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val hiddenTrackCount: StateFlow<Int> = libraryRepo.hiddenTrackCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val scanState: StateFlow<ScanState> = libraryRepo.scanState
    val playerState: StateFlow<PlayerState> = playback.playerState
    val progressState: StateFlow<ProgressState> = playback.progressState

    val favorites: StateFlow<List<Track>> = allTracks
        .map { list -> list.filter { it.isFavorite } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val homeContent: StateFlow<HomeContent> = combine(
        allTracks,
        albums,
        artists,
        folders,
        playlists,
    ) { tracks, albumList, artistList, folderList, playlistList ->
        val continueListening = tracks
            .filter { LibraryRules.isContinueListeningCandidate(it) }
            .sortedByDescending { it.lastPlayedMs }
            .take(10)
        val recentlyPlayed = tracks
            .filter { it.lastPlayedMs > 0L }
            .sortedByDescending { it.lastPlayedMs }
            .take(10)
        val recentlyAdded = tracks
            .sortedByDescending { it.dateAddedSec }
            .take(10)
        val mostPlayed = tracks
            .filter { it.playCount > 0 }
            .sortedByDescending { it.playCount }
            .take(10)
        val favs = tracks.filter { it.isFavorite }.take(10)

        HomeContent(
            continueListening = continueListening,
            recentlyPlayed = recentlyPlayed,
            recentlyAdded = recentlyAdded,
            mostPlayed = mostPlayed,
            favorites = favs,
            playlists = playlistList.take(10),
            albums = albumList.take(10),
            artists = artistList.take(10),
            folders = folderList.take(10),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeContent())

    // Sort & Filter
    private val _songsSort = MutableStateFlow(SortConfig())
    val songsSort: StateFlow<SortConfig> = _songsSort.asStateFlow()

    val sortedSongs: StateFlow<List<Track>> = combine(allTracks, _songsSort) { tracks, config ->
        LibraryRules.sortAndFilterTracks(tracks, config)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Search
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchHistory: StateFlow<List<String>> = libraryRepo.searchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val searchResults: StateFlow<SearchResults> = _searchQuery
        .debounce(200L)
        .distinctUntilChanged()
        .flatMapLatest { q ->
            if (q.isBlank()) {
                flowOf(SearchResults())
            } else {
                libraryRepo.visibleTracks.map {
                    libraryRepo.search(q, limitPerGroup = 8)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchResults())

    // Permission
    private val _hasAudioPermission = MutableStateFlow(checkAudioPermission(application))
    val hasAudioPermission: StateFlow<Boolean> = _hasAudioPermission.asStateFlow()

    private val _permissionDeniedOnce = MutableStateFlow(false)
    val permissionDeniedOnce: StateFlow<Boolean> = _permissionDeniedOnce.asStateFlow()

    // Multi-select
    private val _selectedTrackIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedTrackIds: StateFlow<Set<String>> = _selectedTrackIds.asStateFlow()

    // Dynamic ambient artwork palette
    private val _dynamicPalette = MutableStateFlow<PaletteAccent?>(null)
    val dynamicPalette: StateFlow<PaletteAccent?> = _dynamicPalette.asStateFlow()

    // Cache size estimate
    private val _cacheSizeLabel = MutableStateFlow("0 MB")
    val cacheSizeLabel: StateFlow<String> = _cacheSizeLabel.asStateFlow()

    // UI messages
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    // Full player modal state
    private val _isFullPlayerOpen = MutableStateFlow(false)
    val isFullPlayerOpen: StateFlow<Boolean> = _isFullPlayerOpen.asStateFlow()

    init {
        playback.connect()

        // Keep playback metadata lookup fresh from Room
        viewModelScope.launch {
            allTracks.collect { tracks -> playback.updateTrackLookup(tracks) }
        }

        // Extract dynamic colors once per track change off main thread
        viewModelScope.launch {
            combine(
                playerState.map { it.artworkUri }.distinctUntilChanged(),
                settings.map { it.dynamicArtworkColors to it.accentPreset.argb.toInt() }.distinctUntilChanged(),
            ) { artUri, (enabled, fallback) -> Triple(artUri, enabled, fallback) }
                .collect { (artUri, enabled, fallback) ->
                    if (!enabled || artUri.isBlank()) {
                        _dynamicPalette.value = null
                    } else {
                        _dynamicPalette.value = colorCache.extractPalette(artUri, fallback)
                    }
                }
        }

        // Forward playback errors to snackbar
        viewModelScope.launch {
            playback.errors.collect { msg -> _messages.tryEmit(msg) }
        }

        // Seed initial sort from saved settings once so live sort sheet edits aren't clobbered
        viewModelScope.launch {
            val appSettings = settingsRepo.settings.first()
            _songsSort.value = _songsSort.value.copy(
                field = appSettings.defaultSortField,
                ascending = appSettings.defaultSortAscending,
            )
            // Auto-scan only on first launch after permission granted (not on every tab switch)
            if (_hasAudioPermission.value) {
                libraryRepo.triggerScanIfNeeded(appSettings.minDurationSeconds)
            }
        }
        refreshCacheSize()
    }

    override fun onCleared() {
        playback.release()
        super.onCleared()
    }

    fun onPermissionResult(granted: Boolean) {
        _hasAudioPermission.value = granted
        if (granted) {
            _permissionDeniedOnce.value = false
            rescanLibrary()
        } else {
            _permissionDeniedOnce.value = true
        }
    }

    fun refreshPermissionState(context: Context) {
        val granted = checkAudioPermission(context)
        if (granted && !_hasAudioPermission.value) {
            _hasAudioPermission.value = true
            _permissionDeniedOnce.value = false
            viewModelScope.launch {
                libraryRepo.triggerScanIfNeeded(settings.value.minDurationSeconds)
            }
        } else {
            _hasAudioPermission.value = granted
        }
    }

    fun rescanLibrary(refreshArtworkKey: Boolean = false) {
        if (!_hasAudioPermission.value) {
            _messages.tryEmit("Grant audio access to scan your device library.")
            return
        }
        viewModelScope.launch {
            val state = libraryRepo.rescanLibrary(
                minDurationSeconds = settings.value.minDurationSeconds,
                refreshArtworkKey = refreshArtworkKey,
            )
            when (state) {
                is ScanState.Completed -> _messages.tryEmit("Library updated (${state.trackCount} tracks)")
                is ScanState.Error -> _messages.tryEmit(state.message)
                else -> Unit
            }
        }
    }

    // Settings updates
    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsRepo.update(transform)
        }
    }

    fun updateSongsSort(config: SortConfig) {
        _songsSort.value = config
    }

    // Player actions
    fun openFullPlayer() {
        if (playerState.value.hasActiveQueue) _isFullPlayerOpen.value = true
    }

    fun closeFullPlayer() {
        _isFullPlayerOpen.value = false
    }

    fun onAttachProgress() = playback.onProgressObserverAttached()
    fun onDetachProgress() = playback.onProgressObserverDetached()

    fun playTracks(tracks: List<Track>, startIndex: Int = 0, shuffle: Boolean? = null) {
        if (tracks.isEmpty()) return
        playback.playContext(tracks, startIndex, forceShuffle = shuffle)
    }

    fun togglePlayPause() = playback.togglePlayPause()
    fun seekTo(posMs: Long) = playback.seekTo(posMs)
    fun next() = playback.next()
    fun previous() = playback.previous()
    fun toggleShuffle() = playback.toggleShuffle()
    fun cycleRepeatMode() = playback.cycleRepeatMode()
    fun setSpeed(speed: Float) {
        playback.setSpeed(speed)
        updateSettings { it.copy(defaultSpeed = speed) }
    }

    fun playNext(track: Track) {
        playback.playNext(track)
        _messages.tryEmit("Playing next: ${track.title}")
    }

    fun addToQueue(tracks: List<Track>) {
        playback.addToQueue(tracks)
        val msg = if (tracks.size == 1) "Added to queue" else "Added ${tracks.size} tracks to queue"
        _messages.tryEmit(msg)
    }

    fun jumpToQueueIndex(index: Int) = playback.jumpToQueueIndex(index)
    fun removeFromQueue(index: Int) = playback.removeFromQueue(index)
    fun moveQueueItem(fromIndex: Int, toIndex: Int) = playback.moveQueueItem(fromIndex, toIndex)
    fun clearQueue() {
        playback.clearQueue()
        _isFullPlayerOpen.value = false
    }

    fun setSleepTimer(minutes: Int) {
        playback.setSleepTimer(minutes)
        _messages.tryEmit(if (minutes > 0) "Sleep timer set for $minutes min" else "Sleep timer turned off")
    }

    // Favorites
    fun toggleFavorite(trackId: String) {
        viewModelScope.launch {
            val result = libraryRepo.toggleFavorite(trackId)
            result.onFailure {
                _messages.tryEmit("Could not update favorite.")
            }
        }
    }

    fun setFavoriteForTracks(trackIds: Collection<String>, favorite: Boolean) {
        viewModelScope.launch {
            var failed = false
            for (id in trackIds) {
                libraryRepo.setFavorite(id, favorite).onFailure { failed = true }
            }
            if (failed) {
                _messages.tryEmit("Some favorites could not be saved.")
            } else {
                _messages.tryEmit(if (favorite) "Added to favorites" else "Removed from favorites")
            }
            clearSelection()
        }
    }

    // Playlists
    fun observePlaylistTracks(playlistId: Long) = libraryRepo.observePlaylistTracks(playlistId)

    fun createPlaylist(name: String, initialTrackIds: List<String> = emptyList()) {
        viewModelScope.launch {
            libraryRepo.createPlaylist(name, initialTrackIds)
                .onSuccess { _messages.tryEmit("Created playlist \"$name\"") }
                .onFailure { _messages.tryEmit("Could not create playlist.") }
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        viewModelScope.launch {
            libraryRepo.renamePlaylist(playlistId, newName)
                .onSuccess { _messages.tryEmit("Renamed playlist") }
                .onFailure { _messages.tryEmit("Could not rename playlist.") }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            libraryRepo.deletePlaylist(playlistId)
                .onSuccess { _messages.tryEmit("Playlist deleted") }
                .onFailure { _messages.tryEmit("Could not delete playlist.") }
        }
    }

    fun addTracksToPlaylist(playlistId: Long, trackIds: List<String>) {
        viewModelScope.launch {
            libraryRepo.addTracksToPlaylist(playlistId, trackIds)
                .onSuccess {
                    val msg = if (trackIds.size == 1) "Added to playlist" else "Added ${trackIds.size} tracks"
                    _messages.tryEmit(msg)
                }
                .onFailure { _messages.tryEmit("Could not add to playlist.") }
        }
    }

    fun replacePlaylistOrder(playlistId: Long, orderedTrackIds: List<String>) {
        viewModelScope.launch {
            libraryRepo.replacePlaylistOrder(playlistId, orderedTrackIds)
                .onFailure { _messages.tryEmit("Could not save playlist order.") }
        }
    }

    fun saveQueueAsPlaylist(name: String) {
        val ids = playerState.value.queueIds
        if (ids.isEmpty()) return
        createPlaylist(name, ids)
    }

    // Hidden tracks & excluded folders
    fun hideTrack(trackId: String) {
        viewModelScope.launch {
            libraryRepo.hideTrack(trackId)
                .onSuccess { _messages.tryEmit("Track hidden from library") }
                .onFailure { _messages.tryEmit("Could not hide track.") }
        }
    }

    fun restoreHiddenTracks() {
        viewModelScope.launch {
            libraryRepo.restoreHiddenTracks()
                .onSuccess { _messages.tryEmit("Hidden tracks restored") }
                .onFailure { _messages.tryEmit("Could not restore hidden tracks.") }
        }
    }

    fun excludeFolder(folderKey: String, displayName: String) {
        viewModelScope.launch {
            libraryRepo.excludeFolder(folderKey, displayName)
                .onSuccess { _messages.tryEmit("Excluded \"$displayName\"") }
                .onFailure { _messages.tryEmit("Could not exclude folder.") }
        }
    }

    fun includeFolder(folderKey: String) {
        viewModelScope.launch {
            libraryRepo.includeFolder(folderKey)
                .onSuccess {
                    _messages.tryEmit("Folder restored")
                    rescanLibrary()
                }
                .onFailure { _messages.tryEmit("Could not restore folder.") }
        }
    }

    // Search
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun commitSearchQuery(query: String) {
        viewModelScope.launch { libraryRepo.saveSearchQuery(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { libraryRepo.clearSearchHistory() }
    }

    // Multi-select
    fun toggleSelection(trackId: String) {
        val current = _selectedTrackIds.value
        _selectedTrackIds.value = if (trackId in current) current - trackId else current + trackId
    }

    fun clearSelection() {
        _selectedTrackIds.value = emptySet()
    }

    // Artwork cache
    @OptIn(ExperimentalCoilApi::class)
    fun clearArtworkCache() {
        viewModelScope.launch(Dispatchers.IO) {
            colorCache.clear()
            val loader = Coil.imageLoader(getApplication())
            loader.memoryCache?.clear()
            loader.diskCache?.clear()
            refreshCacheSize()
            _messages.tryEmit("Artwork cache cleared")
        }
    }

    fun refreshCacheSize() {
        viewModelScope.launch(Dispatchers.IO) {
            val dir = getApplication<Application>().cacheDir.resolve("artwork_cache")
            val bytes = if (dir.exists()) {
                dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            } else 0L
            val label = withContext(Dispatchers.Main) {
                if (bytes < 1024L * 1024L) {
                    "${bytes / 1024L} KB"
                } else {
                    String.format("%.1f MB", bytes / (1024f * 1024f))
                }
            }
            _cacheSizeLabel.value = label
        }
    }

    companion object {
        fun requiredAudioPermission(): String {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }
        }

        fun checkAudioPermission(context: Context): Boolean {
            return ContextCompat.checkSelfPermission(
                context,
                requiredAudioPermission(),
            ) == PackageManager.PERMISSION_GRANTED
        }
    }
}
