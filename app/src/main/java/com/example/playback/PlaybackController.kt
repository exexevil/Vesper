package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.repository.LibraryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.model.PlayerState
import com.example.domain.model.ProgressState
import com.example.domain.model.RepeatModeSetting
import com.example.domain.model.Track
import com.example.domain.rules.LibraryRules
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Connects UI / ViewModel to VesperPlaybackService via MediaController.
 * Never creates an ExoPlayer instance of its own.
 */
class PlaybackController(
    private val context: Context,
    private val libraryRepository: LibraryRepository,
    private val settingsRepository: SettingsRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    private val _playerState = MutableStateFlow(PlayerState())
    val playerState: StateFlow<PlayerState> = _playerState.asStateFlow()

    // Isolated progress flow so ticks never recompose the library lists or artwork.
    private val _progressState = MutableStateFlow(ProgressState())
    val progressState: StateFlow<ProgressState> = _progressState.asStateFlow()

    private val _errors = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val errors: SharedFlow<String> = _errors.asSharedFlow()

    private var tracksByIdCache: Map<String, Track> = emptyMap()
    private var progressJob: Job? = null
    private var progressSubscribersCount = 0
    private var hasAttemptedSessionRestore = false
    private var lastCommandTimeMs = 0L

    fun updateTrackLookup(tracks: List<Track>) {
        tracksByIdCache = tracks.associateBy { it.id }
        syncStateFromController()
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, VesperPlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                val c = runCatching { future.get() }.getOrNull() ?: return@addListener
                controller = c
                c.addListener(controllerListener)
                syncStateFromController()
                maybeRestoreSavedSession(c)
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun release() {
        progressJob?.cancel()
        controller?.removeListener(controllerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }

    /**
     * Progress polling only runs while a player surface or mini-player explicitly requests it.
     */
    fun onProgressObserverAttached() {
        progressSubscribersCount++
        restartProgressLoopIfNeeded()
    }

    fun onProgressObserverDetached() {
        progressSubscribersCount = (progressSubscribersCount - 1).coerceAtLeast(0)
        if (progressSubscribersCount == 0) {
            progressJob?.cancel()
            progressJob = null
        }
    }

    private fun restartProgressLoopIfNeeded() {
        if (progressSubscribersCount <= 0 || progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (isActive && progressSubscribersCount > 0) {
                val c = controller
                if (c != null && c.mediaItemCount > 0) {
                    _progressState.value = ProgressState(
                        positionMs = c.currentPosition.coerceAtLeast(0L),
                        bufferedPositionMs = c.bufferedPosition.coerceAtLeast(0L),
                    )
                }
                delay(if (c?.isPlaying == true) 350L else 1_200L)
            }
        }
    }

    private fun maybeRestoreSavedSession(c: MediaController) {
        if (hasAttemptedSessionRestore) return
        hasAttemptedSessionRestore = true
        if (c.mediaItemCount > 0) return

        scope.launch {
            val saved = settingsRepository.loadSavedSession()
            if (saved.queueIds.isEmpty()) return@launch
            val settings = settingsRepository.settings.first()
            val tracks = libraryRepository.getTracksByIds(saved.queueIds)
            if (tracks.isEmpty()) return@launch

            val mediaItems = tracks.map { it.toMediaItem() }
            val safeIndex = saved.currentIndex.coerceIn(0, tracks.lastIndex)
            val safePos = LibraryRules.clampRestoredPosition(saved.positionMs, tracks[safeIndex].durationMs)

            c.setMediaItems(mediaItems, safeIndex, safePos)
            c.shuffleModeEnabled = saved.shuffleEnabled
            c.repeatMode = saved.repeatMode.toMedia3Repeat()
            c.setPlaybackSpeed(saved.speed.coerceIn(0.5f, 2.5f))
            c.prepare()

            val shouldPlay = LibraryRules.shouldAutoPlayOnRestore(settings.resumeOnLaunch, saved)
            if (shouldPlay) {
                c.play()
            } else {
                c.pause()
            }
            syncStateFromController()
        }
    }

    fun playContext(
        tracks: List<Track>,
        startIndex: Int,
        forceShuffle: Boolean? = null,
    ) {
        if (tracks.isEmpty()) return
        val c = controller ?: return
        scope.launch {
            val settings = settingsRepository.settings.first()
            val useShuffle = forceShuffle ?: settings.defaultShuffle
            val ids = tracks.map { it.id }
            val (orderedIds, orderedStart) = LibraryRules.buildQueueFromContext(
                contextIds = ids,
                tappedIndex = startIndex,
                shuffle = useShuffle,
            )
            val byId = tracks.associateBy { it.id }
            val orderedTracks = orderedIds.mapNotNull { byId[it] }
            if (orderedTracks.isEmpty()) return@launch

            val items = orderedTracks.map { it.toMediaItem() }
            c.setMediaItems(items, orderedStart, 0L)
            c.shuffleModeEnabled = false // Order is already shuffled with tapped song kept first
            c.repeatMode = (if (c.mediaItemCount == 0) settings.defaultRepeat else _playerState.value.repeatMode).toMedia3Repeat()
            c.setPlaybackSpeed(if (c.playbackParameters.speed > 0f) c.playbackParameters.speed else settings.defaultSpeed)
            c.prepare()
            c.play()
            syncStateFromController()
        }
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (isTooRapid()) return
        if (c.isPlaying) {
            c.pause()
        } else {
            if (c.mediaItemCount > 0) {
                if (c.playbackState == Player.STATE_ENDED) {
                    c.seekTo(0, 0L)
                }
                c.prepare()
                c.play()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val c = controller ?: return
        val clamped = positionMs.coerceIn(0L, c.duration.takeIf { it > 0 } ?: Long.MAX_VALUE)
        c.seekTo(clamped)
        _progressState.value = _progressState.value.copy(positionMs = clamped)
    }

    fun next() {
        val c = controller ?: return
        if (isTooRapid()) return
        if (c.hasNextMediaItem()) {
            c.seekToNextMediaItem()
        } else if (c.mediaItemCount > 0) {
            c.seekTo(0, 0L)
        }
        c.prepare()
        syncStateFromController()
    }

    fun previous() {
        val c = controller ?: return
        if (isTooRapid()) return
        if (LibraryRules.shouldRestartCurrentOnPrevious(c.currentPosition)) {
            c.seekTo(0L)
        } else if (c.hasPreviousMediaItem()) {
            c.seekToPreviousMediaItem()
        } else {
            c.seekTo(0L)
        }
        syncStateFromController()
    }

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
        syncStateFromController()
    }

    fun cycleRepeatMode() {
        val c = controller ?: return
        val next = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        c.repeatMode = next
        syncStateFromController()
    }

    fun setRepeatMode(mode: RepeatModeSetting) {
        val c = controller ?: return
        c.repeatMode = mode.toMedia3Repeat()
        syncStateFromController()
    }

    fun setSpeed(speed: Float) {
        val c = controller ?: return
        val clamped = speed.coerceIn(0.5f, 2.5f)
        c.setPlaybackSpeed(clamped)
        syncStateFromController()
    }

    fun playNext(track: Track) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) {
            playContext(listOf(track), 0, forceShuffle = false)
            return
        }
        val insertIndex = (c.currentMediaItemIndex + 1).coerceAtMost(c.mediaItemCount)
        c.addMediaItem(insertIndex, track.toMediaItem())
        syncStateFromController()
    }

    fun addToQueue(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val c = controller ?: return
        if (c.mediaItemCount == 0) {
            playContext(tracks, 0, forceShuffle = false)
            return
        }
        c.addMediaItems(tracks.map { it.toMediaItem() })
        syncStateFromController()
    }

    fun jumpToQueueIndex(index: Int) {
        val c = controller ?: return
        if (index !in 0 until c.mediaItemCount) return
        c.seekTo(index, 0L)
        c.prepare()
        c.play()
        syncStateFromController()
    }

    fun removeFromQueue(index: Int) {
        val c = controller ?: return
        if (index !in 0 until c.mediaItemCount) return
        val wasOnly = c.mediaItemCount == 1
        c.removeMediaItem(index)
        if (wasOnly) {
            c.stop()
        }
        syncStateFromController()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val c = controller ?: return
        if (fromIndex == toIndex || fromIndex !in 0 until c.mediaItemCount || toIndex !in 0 until c.mediaItemCount) {
            return
        }
        c.moveMediaItem(fromIndex, toIndex)
        syncStateFromController()
    }

    fun clearQueue() {
        val c = controller ?: return
        c.sendCustomCommand(VesperPlaybackService.CMD_STOP_CLEAR, Bundle.EMPTY)
        c.stop()
        c.clearMediaItems()
        _progressState.value = ProgressState()
        syncStateFromController()
    }

    fun setSleepTimer(minutes: Int) {
        val c = controller ?: return
        if (minutes <= 0) {
            c.sendCustomCommand(VesperPlaybackService.CMD_CANCEL_SLEEP_TIMER, Bundle.EMPTY)
        } else {
            val args = Bundle().apply { putInt(VesperPlaybackService.EXTRA_SLEEP_MINUTES, minutes) }
            c.sendCustomCommand(VesperPlaybackService.CMD_SET_SLEEP_TIMER, args)
        }
        scope.launch {
            delay(80L)
            syncStateFromController()
        }
    }

    private fun isTooRapid(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastCommandTimeMs < 140L) return true
        lastCommandTimeMs = now
        return false
    }

    private val controllerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncStateFromController()
            restartProgressLoopIfNeeded()
        }

        override fun onPlayerError(error: PlaybackException) {
            val msg = VesperPlaybackService.lastErrorMessage ?: "Unable to play this audio file."
            _errors.tryEmit(msg)
            syncStateFromController()
        }
    }

    private fun syncStateFromController() {
        val c = controller
        if (c == null) {
            _playerState.value = PlayerState(isConnected = false)
            return
        }
        val count = c.mediaItemCount
        val queueIds = ArrayList<String>(count)
        for (i in 0 until count) {
            queueIds.add(c.getMediaItemAt(i).mediaId)
        }
        val idx = if (count > 0) c.currentMediaItemIndex.coerceIn(0, count - 1) else -1
        val currentItem = c.currentMediaItem
        val mediaId = currentItem?.mediaId
        val cachedTrack = mediaId?.let { tracksByIdCache[it] }
        val meta = currentItem?.mediaMetadata

        val repeat = when (c.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeSetting.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeSetting.ONE
            else -> RepeatModeSetting.OFF
        }

        val duration = c.duration.takeIf { it > 0L } ?: cachedTrack?.durationMs ?: 0L

        _playerState.value = PlayerState(
            currentTrack = cachedTrack,
            mediaId = mediaId,
            title = cachedTrack?.title ?: meta?.title?.toString().orEmpty(),
            artist = cachedTrack?.artist ?: meta?.artist?.toString().orEmpty(),
            album = cachedTrack?.album ?: meta?.albumTitle?.toString().orEmpty(),
            artworkUri = cachedTrack?.artworkUri ?: meta?.artworkUri?.toString().orEmpty(),
            isPlaying = c.isPlaying,
            isBuffering = c.playbackState == Player.STATE_BUFFERING,
            shuffleEnabled = c.shuffleModeEnabled,
            repeatMode = repeat,
            speed = c.playbackParameters.speed,
            durationMs = duration,
            queueIds = queueIds,
            currentIndex = idx,
            sleepTimerEndMs = VesperPlaybackService.sleepTimerEndMs,
            isConnected = true,
            hasActiveQueue = count > 0,
        )

        if (count > 0) {
            _progressState.value = ProgressState(
                positionMs = c.currentPosition.coerceAtLeast(0L),
                bufferedPositionMs = c.bufferedPosition.coerceAtLeast(0L),
            )
        }
    }

    private fun Track.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(artworkUri.takeIf { it.isNotBlank() }?.let { Uri.parse(it) })
            .build()
        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(Uri.parse(contentUri))
            .setMediaMetadata(metadata)
            .build()
    }

    private fun RepeatModeSetting.toMedia3Repeat(): Int = when (this) {
        RepeatModeSetting.OFF -> Player.REPEAT_MODE_OFF
        RepeatModeSetting.ALL -> Player.REPEAT_MODE_ALL
        RepeatModeSetting.ONE -> Player.REPEAT_MODE_ONE
    }
}
