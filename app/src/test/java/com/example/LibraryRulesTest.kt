package com.example

import com.example.domain.model.SavedSession
import com.example.domain.model.SortConfig
import com.example.domain.model.SortField
import com.example.domain.model.Track
import com.example.domain.rules.LibraryRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LibraryRulesTest {

    private fun track(
        id: String,
        title: String = "Title $id",
        artist: String = "Artist $id",
        album: String = "Album $id",
        durationMs: Long = 180_000L,
        dateAddedSec: Long = 100L,
        dateModifiedSec: Long = 100L,
        folderKey: String = "Music/Rock",
        isFavorite: Boolean = false,
        playCount: Int = 0,
        lastPositionMs: Long = 0L,
    ) = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        albumId = 1L,
        durationMs = durationMs,
        trackNumber = 1,
        year = 2024,
        dateAddedSec = dateAddedSec,
        dateModifiedSec = dateModifiedSec,
        contentUri = "content://media/external/audio/media/$id",
        filePath = "/storage/emulated/0/$folderKey/$id.mp3",
        folderKey = folderKey,
        folderName = folderKey.substringAfterLast('/'),
        sizeBytes = 4_000_000L,
        mimeType = "audio/mpeg",
        artworkUri = "",
        isFavorite = isFavorite,
        playCount = playCount,
        lastPositionMs = lastPositionMs,
    )

    @Test
    fun insertPlayNext_emptyQueue_createsSingleItem() {
        val (queue, current) = LibraryRules.insertPlayNext(emptyList(), -1, "t1")
        assertEquals(listOf("t1"), queue)
        assertEquals(0, current)
    }

    @Test
    fun insertPlayNext_middleQueue_insertsImmediatelyAfterCurrent() {
        val (queue, current) = LibraryRules.insertPlayNext(listOf("a", "b", "c"), 1, "x")
        assertEquals(listOf("a", "b", "x", "c"), queue)
        assertEquals(1, current)
    }

    @Test
    fun buildQueueFromContext_shuffleKeepsTappedFirst() {
        val ids = listOf("1", "2", "3", "4", "5")
        val (queue, start) = LibraryRules.buildQueueFromContext(ids, 2, shuffle = true, random = Random(42))
        assertEquals(0, start)
        assertEquals("3", queue.first())
        assertEquals(ids.toSet(), queue.toSet())
    }

    @Test
    fun moveQueueItem_adjustsCurrentIndexAccurately() {
        val (q1, idx1) = LibraryRules.moveQueueItem(listOf("a", "b", "c", "d"), currentIndex = 2, fromIndex = 3, toIndex = 1)
        assertEquals(listOf("a", "d", "b", "c"), q1)
        assertEquals(3, idx1)

        val (q2, idx2) = LibraryRules.moveQueueItem(listOf("a", "b", "c", "d"), currentIndex = 2, fromIndex = 2, toIndex = 0)
        assertEquals(listOf("c", "a", "b", "d"), q2)
        assertEquals(0, idx2)
    }

    @Test
    fun filterByMinDuration_filtersShortClips() {
        val list = listOf(
            track("short", durationMs = 12_000L),
            track("exact", durationMs = 30_000L),
            track("long", durationMs = 210_000L),
        )
        assertEquals(listOf("exact", "long"), LibraryRules.filterByMinDuration(list, 30).map { it.id })
        assertEquals(3, LibraryRules.filterByMinDuration(list, 0).size)
    }

    @Test
    fun sortAndFilterTracks_supportsAllFieldsAndFavorites() {
        val a = track("a", title = "Zephyr", durationMs = 100_000L, playCount = 2, isFavorite = true)
        val b = track("b", title = "Alpha", durationMs = 300_000L, playCount = 8, isFavorite = false)
        val c = track("c", title = "Middle", durationMs = 200_000L, playCount = 5, isFavorite = true)

        assertEquals(
            listOf("b", "c", "a"),
            LibraryRules.sortAndFilterTracks(listOf(a, b, c), SortConfig(SortField.TITLE, ascending = true)).map { it.id },
        )
        assertEquals(
            listOf("b", "c", "a"),
            LibraryRules.sortAndFilterTracks(listOf(a, b, c), SortConfig(SortField.PLAY_COUNT, ascending = false)).map { it.id },
        )
        assertEquals(
            listOf("a", "c"),
            LibraryRules.sortAndFilterTracks(listOf(a, b, c), SortConfig(SortField.DURATION, ascending = true, favoritesOnly = true)).map { it.id },
        )
    }

    @Test
    fun deduplicateByStableId_keepsNewestMetadata() {
        val older = track("ms:7", title = "Old Title", dateModifiedSec = 100L, folderKey = "Music/A")
        val newer = track("ms:7", title = "New Title", dateModifiedSec = 200L, folderKey = "Music/B")
        val result = LibraryRules.deduplicateByStableId(listOf(older, newer))
        assertEquals(1, result.size)
        assertEquals("New Title", result.first().title)
    }

    @Test
    fun shouldRestartCurrentOnPrevious_respectsThreshold() {
        assertFalse(LibraryRules.shouldRestartCurrentOnPrevious(2_000L))
        assertTrue(LibraryRules.shouldRestartCurrentOnPrevious(5_000L))
    }

    @Test
    fun shouldAutoPlayOnRestore_neverSurprisePlaysByDefault() {
        val activeSession = SavedSession(queueIds = listOf("a"), currentIndex = 0, positionMs = 15_000L, wasPlaying = true)
        val pausedSession = SavedSession(queueIds = listOf("a"), currentIndex = 0, positionMs = 15_000L, wasPlaying = false)

        assertFalse(LibraryRules.shouldAutoPlayOnRestore(resumeOnLaunchSetting = false, activeSession))
        assertFalse(LibraryRules.shouldAutoPlayOnRestore(resumeOnLaunchSetting = true, pausedSession))
        assertTrue(LibraryRules.shouldAutoPlayOnRestore(resumeOnLaunchSetting = true, activeSession))
    }

    @Test
    fun clampRestoredPosition_avoidsJumpingPastEnd() {
        assertEquals(0L, LibraryRules.clampRestoredPosition(-500L, 100_000L))
        assertEquals(98_000L, LibraryRules.clampRestoredPosition(100_000L, 100_000L))
        assertEquals(42_000L, LibraryRules.clampRestoredPosition(42_000L, 100_000L))
    }

    @Test
    fun continueListeningCandidate_requiresMeaningfulMiddleProgress() {
        assertFalse(LibraryRules.isContinueListeningCandidate(track("1", durationMs = 180_000L, lastPositionMs = 2_000L)))
        assertFalse(LibraryRules.isContinueListeningCandidate(track("2", durationMs = 180_000L, lastPositionMs = 175_000L)))
        assertTrue(LibraryRules.isContinueListeningCandidate(track("3", durationMs = 180_000L, lastPositionMs = 45_000L)))
    }
}
