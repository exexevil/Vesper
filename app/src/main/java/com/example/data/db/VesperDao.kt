package com.example.data.db

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class TrackWithMeta(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    @ColumnInfo(name = "album_id") val albumId: Long,
    @ColumnInfo(name = "duration_ms") val durationMs: Long,
    @ColumnInfo(name = "track_number") val trackNumber: Int,
    val year: Int,
    @ColumnInfo(name = "date_added_sec") val dateAddedSec: Long,
    @ColumnInfo(name = "date_modified_sec") val dateModifiedSec: Long,
    @ColumnInfo(name = "content_uri") val contentUri: String,
    @ColumnInfo(name = "file_path") val filePath: String,
    @ColumnInfo(name = "folder_key") val folderKey: String,
    @ColumnInfo(name = "folder_name") val folderName: String,
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long,
    @ColumnInfo(name = "mime_type") val mimeType: String,
    @ColumnInfo(name = "artwork_uri") val artworkUri: String,
    @ColumnInfo(name = "has_missing_title") val hasMissingTitle: Boolean,
    @ColumnInfo(name = "has_missing_artist") val hasMissingArtist: Boolean,
    @ColumnInfo(name = "is_favorite") val isFavorite: Boolean,
    @ColumnInfo(name = "play_count") val playCount: Int?,
    @ColumnInfo(name = "last_played_ms") val lastPlayedMs: Long?,
    @ColumnInfo(name = "last_position_ms") val lastPositionMs: Long?,
)

data class PlaylistRow(
    val id: Long,
    val name: String,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
    @ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
    @ColumnInfo(name = "track_count") val trackCount: Int,
    @ColumnInfo(name = "artwork_uri") val artworkUri: String?,
)

@Dao
interface VesperDao {

    @Query(
        """
        SELECT t.*,
               CASE WHEN f.track_id IS NOT NULL THEN 1 ELSE 0 END AS is_favorite,
               h.play_count AS play_count,
               h.last_played_ms AS last_played_ms,
               h.last_position_ms AS last_position_ms
        FROM tracks t
        LEFT JOIN favorites f ON f.track_id = t.id
        LEFT JOIN play_history h ON h.track_id = t.id
        LEFT JOIN hidden_tracks ht ON ht.track_id = t.id
        LEFT JOIN excluded_folders ef ON ef.folder_key = t.folder_key
        WHERE ht.track_id IS NULL AND ef.folder_key IS NULL
        ORDER BY t.title COLLATE NOCASE ASC
        """
    )
    fun observeVisibleTracks(): Flow<List<TrackWithMeta>>

    @Query(
        """
        SELECT t.*,
               CASE WHEN f.track_id IS NOT NULL THEN 1 ELSE 0 END AS is_favorite,
               h.play_count AS play_count,
               h.last_played_ms AS last_played_ms,
               h.last_position_ms AS last_position_ms
        FROM tracks t
        LEFT JOIN favorites f ON f.track_id = t.id
        LEFT JOIN play_history h ON h.track_id = t.id
        WHERE t.id IN (:ids)
        """
    )
    suspend fun getTracksByIds(ids: List<String>): List<TrackWithMeta>

    @Query("SELECT id FROM tracks")
    suspend fun getAllTrackIds(): List<String>

    @Query("SELECT COUNT(*) FROM tracks")
    suspend fun getTrackCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTracks(tracks: List<TrackEntity>)

    @Query("DELETE FROM tracks WHERE id IN (:ids)")
    suspend fun deleteTracksByIds(ids: List<String>)

    @Query("DELETE FROM tracks WHERE id = :id")
    suspend fun deleteTrackById(id: String)

    @Transaction
    suspend fun replaceScanResults(scanned: List<TrackEntity>, idsToDelete: List<String>) {
        // Insert/update in batches so SQLite parameter limits are never hit.
        scanned.chunked(250).forEach { batch -> upsertTracks(batch) }
        idsToDelete.chunked(250).forEach { batch -> deleteTracksByIds(batch) }
    }

    @Query("SELECT * FROM tracks WHERE id LIKE '%' || :query || '%' LIMIT 1")
    suspend fun findTrackPlaceholder(query: String): TrackEntity?

    // Favorites
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE track_id = :trackId")
    suspend fun deleteFavorite(trackId: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE track_id = :trackId)")
    suspend fun isFavorite(trackId: String): Boolean

    // Play history
    @Query("SELECT * FROM play_history WHERE track_id = :trackId")
    suspend fun getPlayHistory(trackId: String): PlayHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlayHistory(entry: PlayHistoryEntity)

    @Query("UPDATE play_history SET last_position_ms = :positionMs WHERE track_id = :trackId")
    suspend fun updateTrackPosition(trackId: String, positionMs: Long)

    // Hidden tracks
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun hideTrack(entity: HiddenTrackEntity)

    @Query("DELETE FROM hidden_tracks WHERE track_id = :trackId")
    suspend fun unhideTrack(trackId: String)

    @Query("SELECT COUNT(*) FROM hidden_tracks")
    fun observeHiddenTrackCount(): Flow<Int>

    @Query("DELETE FROM hidden_tracks")
    suspend fun clearHiddenTracks()

    // Excluded folders
    @Query("SELECT * FROM excluded_folders ORDER BY display_name COLLATE NOCASE ASC")
    fun observeExcludedFolders(): Flow<List<ExcludedFolderEntity>>

    @Query("SELECT folder_key FROM excluded_folders")
    suspend fun getExcludedFolderKeys(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExcludedFolder(folder: ExcludedFolderEntity)

    @Query("DELETE FROM excluded_folders WHERE folder_key = :folderKey")
    suspend fun deleteExcludedFolder(folderKey: String)

    // Playlists
    @Query(
        """
        SELECT p.id, p.name, p.created_at_ms, p.updated_at_ms,
               COUNT(e.track_id) AS track_count,
               COALESCE(
                   (SELECT t2.artwork_uri FROM tracks t2 WHERE t2.id = p.custom_artwork_track_id LIMIT 1),
                   (SELECT t3.artwork_uri FROM playlist_entries pe3
                    JOIN tracks t3 ON t3.id = pe3.track_id
                    WHERE pe3.playlist_id = p.id
                    ORDER BY pe3.position ASC LIMIT 1)
               ) AS artwork_uri
        FROM playlists p
        LEFT JOIN playlist_entries e ON e.playlist_id = p.id
        GROUP BY p.id
        ORDER BY p.updated_at_ms DESC
        """
    )
    fun observePlaylists(): Flow<List<PlaylistRow>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name, updated_at_ms = :updatedAtMs WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: Long, name: String, updatedAtMs: Long)

    @Query("UPDATE playlists SET updated_at_ms = :updatedAtMs WHERE id = :playlistId")
    suspend fun touchPlaylist(playlistId: Long, updatedAtMs: Long)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query(
        """
        SELECT t.*,
               CASE WHEN f.track_id IS NOT NULL THEN 1 ELSE 0 END AS is_favorite,
               h.play_count AS play_count,
               h.last_played_ms AS last_played_ms,
               h.last_position_ms AS last_position_ms
        FROM playlist_entries pe
        JOIN tracks t ON t.id = pe.track_id
        LEFT JOIN favorites f ON f.track_id = t.id
        LEFT JOIN play_history h ON h.track_id = t.id
        WHERE pe.playlist_id = :playlistId
        ORDER BY pe.position ASC
        """
    )
    fun observePlaylistTracks(playlistId: Long): Flow<List<TrackWithMeta>>

    @Query("SELECT track_id FROM playlist_entries WHERE playlist_id = :playlistId ORDER BY position ASC")
    suspend fun getPlaylistTrackIds(playlistId: Long): List<String>

    @Query("DELETE FROM playlist_entries WHERE playlist_id = :playlistId")
    suspend fun clearPlaylistEntries(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistEntries(entries: List<PlaylistEntryEntity>)

    @Transaction
    suspend fun replacePlaylistEntries(playlistId: Long, orderedTrackIds: List<String>, nowMs: Long) {
        clearPlaylistEntries(playlistId)
        val entries = orderedTrackIds.mapIndexed { index, trackId ->
            PlaylistEntryEntity(playlistId = playlistId, trackId = trackId, position = index)
        }
        entries.chunked(250).forEach { insertPlaylistEntries(it) }
        touchPlaylist(playlistId, nowMs)
    }

    @Transaction
    suspend fun appendTracksToPlaylist(playlistId: Long, trackIds: List<String>, nowMs: Long) {
        val current = getPlaylistTrackIds(playlistId)
        val combined = current + trackIds
        replacePlaylistEntries(playlistId, combined, nowMs)
    }

    // Search
    @Query(
        """
        SELECT t.*,
               CASE WHEN f.track_id IS NOT NULL THEN 1 ELSE 0 END AS is_favorite,
               h.play_count AS play_count,
               h.last_played_ms AS last_played_ms,
               h.last_position_ms AS last_position_ms
        FROM tracks t
        LEFT JOIN favorites f ON f.track_id = t.id
        LEFT JOIN play_history h ON h.track_id = t.id
        LEFT JOIN hidden_tracks ht ON ht.track_id = t.id
        LEFT JOIN excluded_folders ef ON ef.folder_key = t.folder_key
        WHERE ht.track_id IS NULL AND ef.folder_key IS NULL
          AND (
              t.title LIKE '%' || :query || '%' COLLATE NOCASE OR
              t.artist LIKE '%' || :query || '%' COLLATE NOCASE OR
              t.album LIKE '%' || :query || '%' COLLATE NOCASE OR
              t.folder_name LIKE '%' || :query || '%' COLLATE NOCASE
          )
        ORDER BY t.title COLLATE NOCASE ASC
        LIMIT :limit
        """
    )
    suspend fun searchTracks(query: String, limit: Int): List<TrackWithMeta>

    @Query(
        """
        SELECT p.id, p.name, p.created_at_ms, p.updated_at_ms,
               COUNT(e.track_id) AS track_count,
               (SELECT t3.artwork_uri FROM playlist_entries pe3
                JOIN tracks t3 ON t3.id = pe3.track_id
                WHERE pe3.playlist_id = p.id
                ORDER BY pe3.position ASC LIMIT 1) AS artwork_uri
        FROM playlists p
        LEFT JOIN playlist_entries e ON e.playlist_id = p.id
        WHERE p.name LIKE '%' || :query || '%' COLLATE NOCASE
        GROUP BY p.id
        ORDER BY p.updated_at_ms DESC
        LIMIT :limit
        """
    )
    suspend fun searchPlaylists(query: String, limit: Int): List<PlaylistRow>

    @Query("SELECT * FROM search_history ORDER BY timestamp_ms DESC LIMIT 12")
    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchHistory(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE timestamp_ms NOT IN (SELECT timestamp_ms FROM search_history ORDER BY timestamp_ms DESC LIMIT 12)")
    suspend fun trimSearchHistory()

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()
}
