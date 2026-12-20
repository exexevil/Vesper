package com.example.data.media

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.example.data.db.TrackEntity
import com.example.domain.rules.LibraryRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class ScanBatchResult(
    val tracks: List<TrackEntity>,
    val providerReturnedResult: Boolean,
)

class MediaStoreScanner(private val context: Context) {

    suspend fun scanAudio(
        minDurationSeconds: Int,
        refreshArtworkKey: Boolean = false,
    ): ScanBatchResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val collection: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.YEAR)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.DATE_MODIFIED)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.DATA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
            add(MediaStore.Audio.Media.IS_MUSIC)
        }.toTypedArray()

        val selection = if (minDurationSeconds > 0) {
            "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
        } else {
            "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        }
        val selectionArgs = if (minDurationSeconds > 0) {
            arrayOf((minDurationSeconds * 1000L).toString())
        } else {
            null
        }

        val found = LinkedHashMap<String, TrackEntity>()
        val albumArtBase = Uri.parse("content://media/external/audio/albumart")
        val cursor = try {
            resolver.query(
                collection,
                projection,
                selection,
                selectionArgs,
                "${MediaStore.Audio.Media.DATE_ADDED} DESC",
            )
        } catch (_: SecurityException) {
            return@withContext ScanBatchResult(emptyList(), providerReturnedResult = false)
        } catch (_: Exception) {
            return@withContext ScanBatchResult(emptyList(), providerReturnedResult = false)
        }

        if (cursor == null) {
            return@withContext ScanBatchResult(emptyList(), providerReturnedResult = false)
        }

        cursor.use { c ->
            val idIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleIdx = c.getColumnIndex(MediaStore.Audio.Media.TITLE)
            val artistIdx = c.getColumnIndex(MediaStore.Audio.Media.ARTIST)
            val albumIdx = c.getColumnIndex(MediaStore.Audio.Media.ALBUM)
            val albumIdIdx = c.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
            val durationIdx = c.getColumnIndex(MediaStore.Audio.Media.DURATION)
            val trackIdx = c.getColumnIndex(MediaStore.Audio.Media.TRACK)
            val yearIdx = c.getColumnIndex(MediaStore.Audio.Media.YEAR)
            val addedIdx = c.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
            val modifiedIdx = c.getColumnIndex(MediaStore.Audio.Media.DATE_MODIFIED)
            val sizeIdx = c.getColumnIndex(MediaStore.Audio.Media.SIZE)
            val mimeIdx = c.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
            val dataIdx = c.getColumnIndex(MediaStore.Audio.Media.DATA)
            val relPathIdx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                c.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            } else -1

            while (c.moveToNext()) {
                val mediaId = c.getLong(idIdx)
                val mime = if (mimeIdx >= 0) c.getString(mimeIdx).orEmpty() else ""
                if (mime.isNotEmpty() && !mime.startsWith("audio/") && mime != "application/ogg") {
                    continue
                }
                val durationMs = if (durationIdx >= 0) c.getLong(durationIdx).coerceAtLeast(0L) else 0L
                if (minDurationSeconds > 0 && durationMs < minDurationSeconds * 1000L) {
                    continue
                }

                val rawTitle = if (titleIdx >= 0) c.getString(titleIdx)?.trim().orEmpty() else ""
                val rawArtist = if (artistIdx >= 0) c.getString(artistIdx)?.trim().orEmpty() else ""
                val rawAlbum = if (albumIdx >= 0) c.getString(albumIdx)?.trim().orEmpty() else ""
                val albumId = if (albumIdIdx >= 0) c.getLong(albumIdIdx) else 0L
                val filePath = if (dataIdx >= 0) c.getString(dataIdx).orEmpty() else ""
                val relPath = if (relPathIdx >= 0) c.getString(relPathIdx).orEmpty() else ""

                val folderKey = deriveFolderKey(relPath, filePath)
                val folderName = LibraryRules.normalizeFolderDisplayName(folderKey)

                val missingTitle = rawTitle.isBlank() || rawTitle.equals("<unknown>", ignoreCase = true)
                val missingArtist = rawArtist.isBlank() || rawArtist.equals("<unknown>", ignoreCase = true)
                val cleanTitle = if (!missingTitle) {
                    rawTitle
                } else {
                    filePath.substringAfterLast('/').substringBeforeLast('.').ifBlank { "Unknown title" }
                }
                val cleanArtist = if (!missingArtist) rawArtist else "Unknown artist"
                val cleanAlbum = if (rawAlbum.isNotBlank() && !rawAlbum.equals("<unknown>", ignoreCase = true)) {
                    rawAlbum
                } else {
                    "Unknown album"
                }

                val contentUri = ContentUris.withAppendedId(collection, mediaId).toString()
                val rawArtUri = if (albumId > 0L) {
                    ContentUris.withAppendedId(albumArtBase, albumId).toString()
                } else ""
                val artUri = if (refreshArtworkKey && rawArtUri.isNotEmpty()) {
                    "$rawArtUri?v=${System.currentTimeMillis()}"
                } else {
                    rawArtUri
                }

                val stableId = "ms:$mediaId"
                val modified = if (modifiedIdx >= 0) c.getLong(modifiedIdx) else 0L
                val existing = found[stableId]
                if (existing != null && existing.dateModifiedSec > modified) continue

                found[stableId] = TrackEntity(
                    id = stableId,
                    title = cleanTitle,
                    artist = cleanArtist,
                    album = cleanAlbum,
                    albumId = albumId,
                    durationMs = durationMs,
                    trackNumber = if (trackIdx >= 0) (c.getInt(trackIdx) % 1000).coerceAtLeast(0) else 0,
                    year = if (yearIdx >= 0) c.getInt(yearIdx).coerceAtLeast(0) else 0,
                    dateAddedSec = if (addedIdx >= 0) c.getLong(addedIdx) else 0L,
                    dateModifiedSec = modified,
                    contentUri = contentUri,
                    filePath = filePath,
                    folderKey = folderKey,
                    folderName = folderName,
                    sizeBytes = if (sizeIdx >= 0) c.getLong(sizeIdx).coerceAtLeast(0L) else 0L,
                    mimeType = mime.ifBlank { "audio/*" },
                    artworkUri = artUri,
                    hasMissingTitle = missingTitle,
                    hasMissingArtist = missingArtist,
                )
            }
        }

        ScanBatchResult(
            tracks = found.values.toList(),
            providerReturnedResult = true,
        )
    }

    private fun deriveFolderKey(relativePath: String, filePath: String): String {
        if (relativePath.isNotBlank()) {
            return relativePath.trim().trimEnd('/')
        }
        if (filePath.isNotBlank()) {
            val parent = File(filePath).parent ?: ""
            return parent.trim().trimEnd('/')
        }
        return "Music"
    }
}
