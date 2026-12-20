package com.example.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.MainActivity
import com.example.R
import com.example.VesperApplication
import com.example.domain.model.RepeatModeSetting
import com.example.domain.model.SavedSession
import com.example.domain.rules.LibraryRules
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Single owner of ExoPlayer and MediaSession.
 * Survives activity recreation, tab switches, rotation, and leaving the app.
 */
@OptIn(UnstableApi::class)
class VesperPlaybackService : MediaSessionService() {

    companion object {
        const val CHANNEL_ID = "vesper_playback_channel"
        const val EXTRA_OPEN_PLAYER = "com.example.OPEN_PLAYER"

        const val ACTION_STOP_CLEAR = "com.example.ACTION_STOP_CLEAR"
        const val ACTION_SET_SLEEP_TIMER = "com.example.ACTION_SET_SLEEP_TIMER"
        const val ACTION_CANCEL_SLEEP_TIMER = "com.example.ACTION_CANCEL_SLEEP_TIMER"
        const val EXTRA_SLEEP_MINUTES = "sleep_minutes"
        const val EXTRA_SLEEP_END_MS = "sleep_end_ms"

        val CMD_STOP_CLEAR = SessionCommand(ACTION_STOP_CLEAR, Bundle.EMPTY)
        val CMD_SET_SLEEP_TIMER = SessionCommand(ACTION_SET_SLEEP_TIMER, Bundle.EMPTY)
        val CMD_CANCEL_SLEEP_TIMER = SessionCommand(ACTION_CANCEL_SLEEP_TIMER, Bundle.EMPTY)

        @Volatile
        var sleepTimerEndMs: Long? = null
            private set

        @Volatile
        var lastErrorMessage: String? = null
            private set
    }

    private lateinit var player: ExoPlayer
    private var mediaSession: MediaSession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var positionPersistJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var pauseOnDisconnect = true
    private var resumeAfterInterruption = true
    private var wasPlayingBeforeTransientLoss = false
    private var lastRecordedMediaId: String? = null

    private val appContainer
        get() = (application as VesperApplication).container

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        player.addListener(playerListener)

        val sessionActivityIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_PLAYER, true)
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            sessionActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopButton = CommandButton.Builder()
            .setDisplayName(getString(R.string.action_stop))
            .setIconResId(android.R.drawable.ic_menu_close_clear_cancel)
            .setSessionCommand(CMD_STOP_CLEAR)
            .build()

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(sessionCallback)
            .setCustomLayout(ImmutableList.of(stopButton))
            .build()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(CHANNEL_ID)
            .setChannelName(R.string.notification_channel_name)
            .build()
        notificationProvider.setSmallIcon(android.R.drawable.ic_media_play)
        setMediaNotificationProvider(notificationProvider)

        observeSettings()
        startPositionPersistenceLoop()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        persistSessionState()
        val p = player
        if (!p.playWhenReady || p.mediaItemCount == 0 || p.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        persistSessionState()
        sleepTimerJob?.cancel()
        positionPersistJob?.cancel()
        serviceScope.cancel()
        mediaSession?.run {
            player.removeListener(playerListener)
            player.release()
            release()
            mediaSession = null
        }
        sleepTimerEndMs = null
        super.onDestroy()
    }

    private fun observeSettings() {
        serviceScope.launch {
            appContainer.settingsRepository.settings.collect { settings ->
                pauseOnDisconnect = settings.pauseOnDisconnect
                resumeAfterInterruption = settings.resumeAfterInterruption
                player.setHandleAudioBecomingNoisy(pauseOnDisconnect)
            }
        }
    }

    private fun startPositionPersistenceLoop() {
        positionPersistJob?.cancel()
        positionPersistJob = serviceScope.launch {
            while (isActive) {
                delay(5_000L)
                if (player.isPlaying) {
                    val mediaId = player.currentMediaItem?.mediaId ?: continue
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    appContainer.libraryRepository.updateTrackPosition(mediaId, pos)
                    persistSessionState()
                }
            }
        }
    }

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                .add(CMD_STOP_CLEAR)
                .add(CMD_SET_SLEEP_TIMER)
                .add(CMD_CANCEL_SLEEP_TIMER)
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            when (customCommand.customAction) {
                ACTION_STOP_CLEAR -> {
                    stopAndClear()
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                ACTION_SET_SLEEP_TIMER -> {
                    val minutes = args.getInt(EXTRA_SLEEP_MINUTES, 0)
                    setSleepTimer(minutes)
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                ACTION_CANCEL_SLEEP_TIMER -> {
                    cancelSleepTimer()
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            }
            return super.onCustomCommand(session, controller, customCommand, args)
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            lastErrorMessage = null
            val mediaId = mediaItem?.mediaId
            if (!mediaId.isNullOrBlank() && mediaId != lastRecordedMediaId) {
                lastRecordedMediaId = mediaId
                serviceScope.launch {
                    appContainer.libraryRepository.recordTrackStarted(mediaId)
                }
            }
            persistSessionState()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                lastErrorMessage = null
                wasPlayingBeforeTransientLoss = false
                val mediaId = player.currentMediaItem?.mediaId
                if (!mediaId.isNullOrBlank() && mediaId != lastRecordedMediaId) {
                    lastRecordedMediaId = mediaId
                    serviceScope.launch {
                        appContainer.libraryRepository.recordTrackStarted(mediaId)
                    }
                }
            } else {
                val mediaId = player.currentMediaItem?.mediaId
                val pos = player.currentPosition.coerceAtLeast(0L)
                if (!mediaId.isNullOrBlank()) {
                    serviceScope.launch {
                        appContainer.libraryRepository.updateTrackPosition(mediaId, pos)
                    }
                }
            }
            persistSessionState()
        }

        override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
            if (playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS) {
                wasPlayingBeforeTransientLoss = player.playWhenReady
                if (!resumeAfterInterruption) {
                    player.playWhenReady = false
                }
            } else if (
                playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_NONE &&
                wasPlayingBeforeTransientLoss &&
                resumeAfterInterruption
            ) {
                wasPlayingBeforeTransientLoss = false
                player.playWhenReady = true
            }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            persistSessionState()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            persistSessionState()
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            persistSessionState()
        }

        override fun onPlayerError(error: PlaybackException) {
            val failedItem = player.currentMediaItem
            val failedId = failedItem?.mediaId
            val isFileMissing = error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ||
                error.cause?.message?.contains("ENOENT", ignoreCase = true) == true ||
                error.cause?.message?.contains("No such file", ignoreCase = true) == true

            lastErrorMessage = if (isFileMissing) {
                getString(R.string.playback_file_missing)
            } else {
                getString(R.string.playback_error_generic)
            }

            if (isFileMissing && !failedId.isNullOrBlank()) {
                val idx = player.currentMediaItemIndex
                serviceScope.launch {
                    appContainer.libraryRepository.removeMissingTrack(failedId)
                }
                if (idx in 0 until player.mediaItemCount) {
                    val hasOther = player.mediaItemCount > 1
                    player.removeMediaItem(idx)
                    if (hasOther) {
                        player.prepare()
                        player.play()
                    } else {
                        player.stop()
                    }
                    persistSessionState()
                }
                return
            }

            // For non-missing codec/corrupt errors, skip if another item is ahead.
            if (player.hasNextMediaItem()) {
                player.seekToNextMediaItem()
                player.prepare()
                player.play()
            } else {
                player.pause()
            }
        }
    }

    private fun stopAndClear() {
        cancelSleepTimer()
        persistSessionState(forceWasPlaying = false)
        player.stop()
        player.clearMediaItems()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun setSleepTimer(minutes: Int) {
        cancelSleepTimer()
        if (minutes <= 0) return
        val endMs = System.currentTimeMillis() + minutes * 60_000L
        sleepTimerEndMs = endMs
        sleepTimerJob = serviceScope.launch {
            delay(minutes * 60_000L)
            sleepTimerEndMs = null
            player.pause()
            persistSessionState()
        }
    }

    private fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        sleepTimerEndMs = null
    }

    private fun persistSessionState(forceWasPlaying: Boolean? = null) {
        val count = player.mediaItemCount
        val ids = ArrayList<String>(count)
        for (i in 0 until count) {
            player.getMediaItemAt(i).mediaId.takeIf { it.isNotBlank() }?.let { ids.add(it) }
        }
        val currentIdx = player.currentMediaItemIndex.coerceAtLeast(0)
        val pos = player.currentPosition.coerceAtLeast(0L)
        val repeat = when (player.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeSetting.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeSetting.ONE
            else -> RepeatModeSetting.OFF
        }
        val speed = player.playbackParameters.speed
        val shuffle = player.shuffleModeEnabled
        val playing = forceWasPlaying ?: player.isPlaying

        serviceScope.launch(Dispatchers.IO) {
            appContainer.settingsRepository.saveSession(
                SavedSession(
                    queueIds = ids,
                    currentIndex = currentIdx,
                    positionMs = pos,
                    shuffleEnabled = shuffle,
                    repeatMode = repeat,
                    speed = speed,
                    wasPlaying = playing,
                ),
            )
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }
}
