package com.example.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val trackNumber: Int,
    val year: Int,
    val dateAddedSec: Long,
    val dateModifiedSec: Long,
    val contentUri: String,
    val filePath: String,
    val folderKey: String,
    val folderName: String,
    val sizeBytes: Long,
    val mimeType: String,
    val artworkUri: String,
    val hasMissingTitle: Boolean = false,
    val hasMissingArtist: Boolean = false,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedMs: Long = 0L,
    val lastPositionMs: Long = 0L,
)

@Immutable
data class AlbumSummary(
    val key: String,
    val albumId: Long,
    val title: String,
    val artist: String,
    val trackCount: Int,
    val artworkUri: String,
    val totalDurationMs: Long,
    val year: Int,
)

@Immutable
data class ArtistSummary(
    val key: String,
    val name: String,
    val trackCount: Int,
    val albumCount: Int,
    val artworkUri: String,
)

@Immutable
data class FolderSummary(
    val folderKey: String,
    val displayName: String,
    val trackCount: Int,
    val artworkUri: String,
)

@Immutable
data class PlaylistSummary(
    val id: Long,
    val name: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val trackCount: Int,
    val artworkUri: String?,
)

@Immutable
data class SearchResults(
    val query: String = "",
    val tracks: List<Track> = emptyList(),
    val albums: List<AlbumSummary> = emptyList(),
    val artists: List<ArtistSummary> = emptyList(),
    val playlists: List<PlaylistSummary> = emptyList(),
    val folders: List<FolderSummary> = emptyList(),
) {
    val isEmpty: Boolean
        get() = tracks.isEmpty() && albums.isEmpty() && artists.isEmpty() && playlists.isEmpty() && folders.isEmpty()
}

@Immutable
sealed interface ScanState {
    data object Idle : ScanState
    data class Scanning(val message: String) : ScanState
    data class Completed(val trackCount: Int, val removedCount: Int, val timestampMs: Long) : ScanState
    data class Error(val message: String) : ScanState
}

@Immutable
data class PlayerState(
    val currentTrack: Track? = null,
    val mediaId: String? = null,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artworkUri: String = "",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeSetting = RepeatModeSetting.OFF,
    val speed: Float = 1.0f,
    val durationMs: Long = 0L,
    val queueIds: List<String> = emptyList(),
    val currentIndex: Int = -1,
    val sleepTimerEndMs: Long? = null,
    val isConnected: Boolean = false,
    val hasActiveQueue: Boolean = false,
)

@Immutable
data class ProgressState(
    val positionMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
)

@Immutable
data class SavedSession(
    val queueIds: List<String> = emptyList(),
    val currentIndex: Int = 0,
    val positionMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeSetting = RepeatModeSetting.OFF,
    val speed: Float = 1.0f,
    val wasPlaying: Boolean = false,
)

enum class SortField(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    ALBUM("Album"),
    DATE_ADDED("Date added"),
    DURATION("Duration"),
    PLAY_COUNT("Play count"),
}

@Immutable
data class SortConfig(
    val field: SortField = SortField.TITLE,
    val ascending: Boolean = true,
    val favoritesOnly: Boolean = false,
)

@Immutable
data class PaletteAccent(
    val primaryArgb: Int,
    val secondaryArgb: Int,
    val tertiaryArgb: Int,
)

@Immutable
data class LibraryPermissionStatus(
    val hasAudioPermission: Boolean,
    val isPermanentlyDenied: Boolean,
    val explanationShown: Boolean,
)

@Immutable
data class HomeContent(
    val continueListening: List<Track> = emptyList(),
    val recentlyPlayed: List<Track> = emptyList(),
    val recentlyAdded: List<Track> = emptyList(),
    val mostPlayed: List<Track> = emptyList(),
    val favorites: List<Track> = emptyList(),
    val playlists: List<PlaylistSummary> = emptyList(),
    val albums: List<AlbumSummary> = emptyList(),
    val artists: List<ArtistSummary> = emptyList(),
    val folders: List<FolderSummary> = emptyList(),
)

enum class TrackContextType {
    SONGS,
    ALBUM,
    ARTIST,
    FOLDER,
    PLAYLIST,
    FAVORITES,
    RECENT,
    MOST_PLAYED,
    CONTINUE_LISTENING,
    SEARCH,
}
