package com.example.domain.rules

import com.example.domain.model.SavedSession
import com.example.domain.model.SortConfig
import com.example.domain.model.SortField
import com.example.domain.model.Track
import kotlin.random.Random

/**
 * Pure domain rules for sorting, filtering, queue manipulation, duplicate handling,
 * and playback session restoration. Testable on the JVM without Android UI.
 */
object LibraryRules {

    const val CONTINUE_MIN_POSITION_MS = 5_000L
    const val CONTINUE_MIN_REMAINING_MS = 10_000L
    const val PREVIOUS_RESTART_THRESHOLD_MS = 3_500L

    val supportedPlaybackSpeeds: List<Float> = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    fun filterByMinDuration(tracks: List<Track>, minDurationSeconds: Int): List<Track> {
        if (minDurationSeconds <= 0) return tracks
        val minMs = minDurationSeconds * 1000L
        return tracks.filter { it.durationMs >= minMs }
    }

    fun filterByExcludedFolders(tracks: List<Track>, excludedFolderKeys: Set<String>): List<Track> {
        if (excludedFolderKeys.isEmpty()) return tracks
        return tracks.filterNot { it.folderKey in excludedFolderKeys }
    }

    fun sortAndFilterTracks(tracks: List<Track>, config: SortConfig): List<Track> {
        val base = if (config.favoritesOnly) tracks.filter { it.isFavorite } else tracks
        val comparator = trackComparator(config.field, config.ascending)
        return base.sortedWith(comparator)
    }

    fun trackComparator(field: SortField, ascending: Boolean): Comparator<Track> {
        val primary: Comparator<Track> = when (field) {
            SortField.TITLE -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            SortField.ARTIST -> compareBy<Track, String>(String.CASE_INSENSITIVE_ORDER) { it.artist }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.album }
                .thenBy { it.trackNumber }
            SortField.ALBUM -> compareBy<Track, String>(String.CASE_INSENSITIVE_ORDER) { it.album }
                .thenBy { it.trackNumber }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            SortField.DATE_ADDED -> compareBy<Track> { it.dateAddedSec }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            SortField.DURATION -> compareBy<Track> { it.durationMs }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            SortField.PLAY_COUNT -> compareBy<Track> { it.playCount }
                .thenBy { it.lastPlayedMs }
        }
        return if (ascending) primary else primary.reversed()
    }

    /**
     * Continue listening only includes unfinished tracks with meaningful progress.
     */
    fun isContinueListeningCandidate(track: Track): Boolean {
        if (track.durationMs <= CONTINUE_MIN_POSITION_MS + CONTINUE_MIN_REMAINING_MS) return false
        return track.lastPositionMs >= CONTINUE_MIN_POSITION_MS &&
            (track.durationMs - track.lastPositionMs) >= CONTINUE_MIN_REMAINING_MS
    }

    /**
     * Deduplicate scanned tracks by stable MediaStore id, keeping the latest metadata
     * even if the path string changed slightly.
     */
    fun deduplicateByStableId(tracks: List<Track>): List<Track> {
        val map = LinkedHashMap<String, Track>(tracks.size)
        for (track in tracks) {
            val existing = map[track.id]
            if (existing == null || track.dateModifiedSec >= existing.dateModifiedSec) {
                map[track.id] = track
            }
        }
        return map.values.toList()
    }

    /**
     * Insert trackId directly after currentIndex ("Play Next").
     * If queue is empty, creates a single-item queue.
     */
    fun insertPlayNext(
        queueIds: List<String>,
        currentIndex: Int,
        trackId: String,
    ): Pair<List<String>, Int> {
        if (queueIds.isEmpty()) return listOf(trackId) to 0
        val safeCurrent = currentIndex.coerceIn(0, queueIds.lastIndex)
        val mutable = queueIds.toMutableList()
        val insertPos = (safeCurrent + 1).coerceAtMost(mutable.size)
        mutable.add(insertPos, trackId)
        return mutable to safeCurrent
    }

    /**
     * Build a playback queue from a list context starting at tappedIndex.
     * When shuffle is on, keeps the tapped track first and shuffles upcoming tracks.
     */
    fun buildQueueFromContext(
        contextIds: List<String>,
        tappedIndex: Int,
        shuffle: Boolean,
        random: Random = Random.Default,
    ): Pair<List<String>, Int> {
        if (contextIds.isEmpty()) return emptyList<String>() to -1
        val safeIndex = tappedIndex.coerceIn(0, contextIds.lastIndex)
        if (!shuffle || contextIds.size <= 1) {
            return contextIds to safeIndex
        }
        val current = contextIds[safeIndex]
        val rest = contextIds.toMutableList().apply { removeAt(safeIndex) }
        rest.shuffle(random)
        return (listOf(current) + rest) to 0
    }

    /**
     * Move an item inside the queue and return the updated queue and adjusted current index.
     */
    fun moveQueueItem(
        queueIds: List<String>,
        currentIndex: Int,
        fromIndex: Int,
        toIndex: Int,
    ): Pair<List<String>, Int> {
        if (fromIndex == toIndex || fromIndex !in queueIds.indices || toIndex !in queueIds.indices) {
            return queueIds to currentIndex
        }
        val mutable = queueIds.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        val newCurrent = when {
            currentIndex == fromIndex -> toIndex
            fromIndex < currentIndex && toIndex >= currentIndex -> currentIndex - 1
            fromIndex > currentIndex && toIndex <= currentIndex -> currentIndex + 1
            else -> currentIndex
        }
        return mutable to newCurrent
    }

    /**
     * Standard previous-track rule: restart current track if well into it; otherwise go back.
     */
    fun shouldRestartCurrentOnPrevious(positionMs: Long): Boolean {
        return positionMs > PREVIOUS_RESTART_THRESHOLD_MS
    }

    /**
     * Cold-start auto-resume rule: never surprise-play unless the user explicitly enabled
     * resume-on-launch AND the previous session was actively playing.
     */
    fun shouldAutoPlayOnRestore(resumeOnLaunchSetting: Boolean, session: SavedSession): Boolean {
        return resumeOnLaunchSetting && session.wasPlaying && session.queueIds.isNotEmpty()
    }

    /**
     * Clamp restored position safely within track duration (avoid jumping straight to end).
     */
    fun clampRestoredPosition(positionMs: Long, durationMs: Long): Long {
        if (positionMs < 0L) return 0L
        if (durationMs <= 0L) return positionMs
        val maxSafe = (durationMs - 2_000L).coerceAtLeast(0L)
        return positionMs.coerceAtMost(maxSafe)
    }

    /**
     * Format milliseconds as m:ss or h:mm:ss.
     */
    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs.coerceAtLeast(0L)) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%d:%02d", minutes, seconds)
        }
    }

    fun normalizeFolderDisplayName(folderKey: String): String {
        val trimmed = folderKey.trim().trimEnd('/').trimStart('/')
        if (trimmed.isEmpty()) return "Internal storage"
        return trimmed.substringAfterLast('/').ifBlank { trimmed }
    }
}
