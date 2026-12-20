package com.example.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.PlayerBackgroundStyle
import com.example.domain.model.PlayerPreset
import com.example.domain.model.PlayerState
import com.example.domain.model.ProgressState
import com.example.domain.model.ProgressStyle
import com.example.domain.model.RepeatModeSetting
import com.example.domain.model.SecondaryControl
import com.example.domain.model.Track
import com.example.domain.model.TransportStyle
import com.example.domain.rules.LibraryRules
import com.example.ui.components.ArtworkBucket
import com.example.ui.components.ArtworkImage
import com.example.ui.components.GlassPanel
import com.example.ui.components.SleepTimerDialog
import com.example.ui.components.TrackDetailsDialog
import com.example.ui.theme.VesperBase
import com.example.ui.theme.VesperFavorite
import com.example.ui.theme.VesperSurface
import com.example.ui.theme.VesperTheme
import kotlinx.coroutines.flow.StateFlow

@Composable
fun FullPlayerScreen(
    playerState: PlayerState,
    progressFlow: StateFlow<ProgressState>,
    onAttachProgress: () -> Unit,
    onDetachProgress: () -> Unit,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenQueue: () -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onGoToAlbum: (Track) -> Unit,
    onGoToArtist: (Track) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    val tokens = VesperTheme.tokens
    val settings = tokens.settings
    val track = playerState.currentTrack
    val preset = settings.playerPreset

    DisposableEffect(Unit) {
        onAttachProgress()
        onDispose { onDetachProgress() }
    }

    var menuExpanded by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showDetailsDialog by remember { mutableStateOf(false) }

    val animateAmbient = settings.playerBackgroundStyle == PlayerBackgroundStyle.AMBIENT &&
        settings.playerGradientAnimation &&
        tokens.ambientEnabled &&
        !tokens.reduceMotion

    val shift = if (animateAmbient) {
        val transition = rememberInfiniteTransition(label = "player_ambient")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12_000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "player_ambient_shift",
        )
        value
    } else {
        0.25f
    }

    val backgroundBrush = remember(
        settings.playerBackgroundStyle,
        tokens.ambientEnabled,
        tokens.accentSecondary,
        tokens.accentTertiary,
        shift,
    ) {
        when (settings.playerBackgroundStyle) {
            PlayerBackgroundStyle.SOLID -> Brush.verticalGradient(listOf(VesperBase, VesperBase))
            PlayerBackgroundStyle.TRANSLUCENT -> Brush.verticalGradient(
                listOf(
                    VesperSurface.copy(alpha = 0.94f),
                    VesperBase.copy(alpha = 0.98f),
                ),
            )
            PlayerBackgroundStyle.AMBIENT -> {
                if (!tokens.ambientEnabled) {
                    Brush.verticalGradient(listOf(Color(0xFF151923), VesperBase))
                } else {
                    val topColor = lerp(tokens.accentSecondary, tokens.accentTertiary, shift).copy(alpha = 0.88f)
                    val midColor = lerp(tokens.accentTertiary, VesperBase, 0.55f)
                    Brush.linearGradient(
                        colors = listOf(topColor, midColor, VesperBase),
                        start = Offset(0f, 0f),
                        end = Offset(600f * (0.5f + shift * 0.5f), 1400f),
                    )
                }
            }
        }
    }

    // Subtle scale settle (0.96 -> 1.0) on track change; no looping animation.
    val artScale = remember { Animatable(1f) }
    LaunchedEffect(playerState.mediaId, tokens.reduceMotion) {
        if (!tokens.reduceMotion) {
            artScale.snapTo(0.96f)
            artScale.animateTo(1f, animationSpec = tween(260))
        } else {
            artScale.snapTo(1f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VesperBase)
            .background(backgroundBrush),
    ) {
        if (preset == PlayerPreset.EDGE_TO_EDGE) {
            EdgeToEdgePlayerContent(
                playerState = playerState,
                track = track,
                progressFlow = progressFlow,
                artScale = artScale.value,
                menuExpanded = menuExpanded,
                onMenuExpandedChange = { menuExpanded = it },
                onClose = onClose,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onSeek = onSeek,
                onToggleShuffle = onToggleShuffle,
                onCycleRepeat = onCycleRepeat,
                onOpenSpeed = { showSpeedDialog = true },
                onToggleFavorite = { track?.let { onToggleFavorite(it.id) } },
                onOpenQueue = onOpenQueue,
                onAddToPlaylist = { track?.let(onAddToPlaylist) },
                onGoToAlbum = { track?.let(onGoToAlbum) },
                onGoToArtist = { track?.let(onGoToArtist) },
                onOpenSleep = { showSleepDialog = true },
                onOpenDetails = { showDetailsDialog = true },
            )
        } else {
            StandardPlayerContent(
                preset = preset,
                playerState = playerState,
                track = track,
                progressFlow = progressFlow,
                artScale = artScale.value,
                menuExpanded = menuExpanded,
                onMenuExpandedChange = { menuExpanded = it },
                onClose = onClose,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onSeek = onSeek,
                onToggleShuffle = onToggleShuffle,
                onCycleRepeat = onCycleRepeat,
                onOpenSpeed = { showSpeedDialog = true },
                onToggleFavorite = { track?.let { onToggleFavorite(it.id) } },
                onOpenQueue = onOpenQueue,
                onAddToPlaylist = { track?.let(onAddToPlaylist) },
                onGoToAlbum = { track?.let(onGoToAlbum) },
                onGoToArtist = { track?.let(onGoToArtist) },
                onOpenSleep = { showSleepDialog = true },
                onOpenDetails = { showDetailsDialog = true },
            )
        }
    }

    if (showSpeedDialog) {
        SpeedPickerDialog(
            currentSpeed = playerState.speed,
            onSelect = { speed ->
                onSetSpeed(speed)
                showSpeedDialog = false
            },
            onDismiss = { showSpeedDialog = false },
        )
    }

    if (showSleepDialog) {
        SleepTimerDialog(
            activeEndMs = playerState.sleepTimerEndMs,
            onSelectMinutes = onSetSleepTimer,
            onDismiss = { showSleepDialog = false },
        )
    }

    if (showDetailsDialog && track != null) {
        TrackDetailsDialog(track = track, onDismiss = { showDetailsDialog = false })
    }
}

@Composable
private fun StandardPlayerContent(
    preset: PlayerPreset,
    playerState: PlayerState,
    track: Track?,
    progressFlow: StateFlow<ProgressState>,
    artScale: Float,
    menuExpanded: Boolean,
    onMenuExpandedChange: (Boolean) -> Unit,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenSpeed: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onGoToAlbum: () -> Unit,
    onGoToArtist: () -> Unit,
    onOpenSleep: () -> Unit,
    onOpenDetails: () -> Unit,
) {
    val tokens = VesperTheme.tokens
    val userArtScale = tokens.settings.playerArtworkScale

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .widthIn(max = 560.dp)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PlayerTopBar(
            subtitle = track?.album?.ifBlank { "Now playing" } ?: "Now playing",
            menuExpanded = menuExpanded,
            hasTrack = track != null,
            onMenuExpandedChange = onMenuExpandedChange,
            onClose = onClose,
            onAddToPlaylist = onAddToPlaylist,
            onGoToAlbum = onGoToAlbum,
            onGoToArtist = onGoToArtist,
            onOpenSpeed = onOpenSpeed,
            onOpenSleep = onOpenSleep,
            onOpenDetails = onOpenDetails,
        )

        if (preset == PlayerPreset.COMPACT) {
            Spacer(Modifier.weight(0.5f))
            GlassPanel(
                modifier = Modifier.fillMaxWidth(),
                elevated = true,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedContent(
                        targetState = playerState.artworkUri,
                        transitionSpec = {
                            fadeIn(tween(if (tokens.reduceMotion) 0 else 220)) togetherWith
                                fadeOut(tween(if (tokens.reduceMotion) 0 else 180))
                        },
                        label = "compact_art",
                    ) { uri ->
                        ArtworkImage(
                            artworkUri = uri,
                            contentDescription = playerState.title,
                            bucket = ArtworkBucket.CARD,
                            monogramLabel = playerState.title,
                            modifier = Modifier
                                .size((96f * userArtScale).dp)
                                .graphicsLayer {
                                    scaleX = artScale
                                    scaleY = artScale
                                },
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    TrackMetaBlock(
                        title = playerState.title,
                        artist = playerState.artist,
                        album = playerState.album,
                        isFavorite = track?.isFavorite == true,
                        showFavorite = SecondaryControl.FAVORITE in tokens.settings.visibleSecondaryControls,
                        onGoToAlbum = onGoToAlbum,
                        onGoToArtist = onGoToArtist,
                        onToggleFavorite = onToggleFavorite,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
        } else {
            val weightTop = if (preset == PlayerPreset.STACKED) 0.8f else 0.4f
            Spacer(Modifier.weight(weightTop))

            val baseFraction = if (preset == PlayerPreset.STACKED) 0.72f else 0.90f
            val artFraction = (baseFraction * userArtScale).coerceIn(0.55f, 0.96f)

            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val maxSide = (maxWidth * artFraction).coerceAtMost(360.dp)
                AnimatedContent(
                    targetState = playerState.artworkUri,
                    transitionSpec = {
                        fadeIn(tween(if (tokens.reduceMotion) 0 else 280)) togetherWith
                            fadeOut(tween(if (tokens.reduceMotion) 0 else 220))
                    },
                    label = "player_art",
                ) { uri ->
                    ArtworkImage(
                        artworkUri = uri,
                        contentDescription = playerState.title,
                        bucket = ArtworkBucket.PLAYER,
                        monogramLabel = playerState.title,
                        modifier = Modifier
                            .size(maxSide)
                            .graphicsLayer {
                                scaleX = artScale
                                scaleY = artScale
                            },
                    )
                }
            }

            Spacer(Modifier.height(if (preset == PlayerPreset.STACKED) 24.dp else 32.dp))

            TrackMetaBlock(
                title = playerState.title,
                artist = playerState.artist,
                album = playerState.album,
                isFavorite = track?.isFavorite == true,
                showFavorite = SecondaryControl.FAVORITE in tokens.settings.visibleSecondaryControls,
                onGoToAlbum = onGoToAlbum,
                onGoToArtist = onGoToArtist,
                onToggleFavorite = onToggleFavorite,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(20.dp))
        }

        IsolatedPlayerSeekBar(
            progressFlow = progressFlow,
            durationMs = playerState.durationMs,
            onSeek = onSeek,
        )

        Spacer(Modifier.height(16.dp))

        TransportControls(
            playerState = playerState,
            onTogglePlayPause = onTogglePlayPause,
            onNext = onNext,
            onPrevious = onPrevious,
            onToggleShuffle = onToggleShuffle,
            onCycleRepeat = onCycleRepeat,
        )

        Spacer(Modifier.height(16.dp))

        PlayerFooterBar(
            playerState = playerState,
            onOpenQueue = onOpenQueue,
            onOpenSpeed = onOpenSpeed,
            onOpenSleep = onOpenSleep,
        )

        Spacer(Modifier.weight(if (preset == PlayerPreset.STACKED) 0.9f else 0.5f))
    }
}

@Composable
private fun EdgeToEdgePlayerContent(
    playerState: PlayerState,
    track: Track?,
    progressFlow: StateFlow<ProgressState>,
    artScale: Float,
    menuExpanded: Boolean,
    onMenuExpandedChange: (Boolean) -> Unit,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenSpeed: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onGoToAlbum: () -> Unit,
    onGoToArtist: () -> Unit,
    onOpenSleep: () -> Unit,
    onOpenDetails: () -> Unit,
) {
    val tokens = VesperTheme.tokens
    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            AnimatedContent(
                targetState = playerState.artworkUri,
                transitionSpec = {
                    fadeIn(tween(if (tokens.reduceMotion) 0 else 280)) togetherWith
                        fadeOut(tween(if (tokens.reduceMotion) 0 else 200))
                },
                label = "edge_art",
            ) { uri ->
                ArtworkImage(
                    artworkUri = uri,
                    contentDescription = playerState.title,
                    bucket = ArtworkBucket.PLAYER,
                    cornerRadius = 0.dp,
                    monogramLabel = playerState.title,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = artScale
                            scaleY = artScale
                        },
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black.copy(alpha = 0.45f),
                                0.35f to Color.Transparent,
                                0.72f to VesperBase.copy(alpha = 0.7f),
                                1.0f to VesperBase,
                            ),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                PlayerTopBar(
                    subtitle = "",
                    menuExpanded = menuExpanded,
                    hasTrack = track != null,
                    onMenuExpandedChange = onMenuExpandedChange,
                    onClose = onClose,
                    onAddToPlaylist = onAddToPlaylist,
                    onGoToAlbum = onGoToAlbum,
                    onGoToArtist = onGoToArtist,
                    onOpenSpeed = onOpenSpeed,
                    onOpenSleep = onOpenSleep,
                    onOpenDetails = onOpenDetails,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(VesperBase)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp)
                .padding(top = 8.dp, bottom = 20.dp),
        ) {
            TrackMetaBlock(
                title = playerState.title,
                artist = playerState.artist,
                album = playerState.album,
                isFavorite = track?.isFavorite == true,
                showFavorite = SecondaryControl.FAVORITE in tokens.settings.visibleSecondaryControls,
                onGoToAlbum = onGoToAlbum,
                onGoToArtist = onGoToArtist,
                onToggleFavorite = onToggleFavorite,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            IsolatedPlayerSeekBar(
                progressFlow = progressFlow,
                durationMs = playerState.durationMs,
                onSeek = onSeek,
            )
            Spacer(Modifier.height(14.dp))
            TransportControls(
                playerState = playerState,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onToggleShuffle = onToggleShuffle,
                onCycleRepeat = onCycleRepeat,
            )
            Spacer(Modifier.height(12.dp))
            PlayerFooterBar(
                playerState = playerState,
                onOpenQueue = onOpenQueue,
                onOpenSpeed = onOpenSpeed,
                onOpenSleep = onOpenSleep,
            )
        }
    }
}

@Composable
private fun PlayerTopBar(
    subtitle: String,
    menuExpanded: Boolean,
    hasTrack: Boolean,
    onMenuExpandedChange: (Boolean) -> Unit,
    onClose: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onGoToAlbum: () -> Unit,
    onGoToArtist: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenSleep: () -> Unit,
    onOpenDetails: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onClose,
            modifier = Modifier.testTag("player_close_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(R.string.close),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(28.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box {
            IconButton(
                onClick = { onMenuExpandedChange(true) },
                enabled = hasTrack,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.more_options),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { onMenuExpandedChange(false) },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.add_to_playlist)) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null) },
                    onClick = {
                        onMenuExpandedChange(false)
                        onAddToPlaylist()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.go_to_album)) },
                    leadingIcon = { Icon(Icons.Rounded.Album, null) },
                    onClick = {
                        onMenuExpandedChange(false)
                        onGoToAlbum()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.go_to_artist)) },
                    leadingIcon = { Icon(Icons.Rounded.Person, null) },
                    onClick = {
                        onMenuExpandedChange(false)
                        onGoToArtist()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Playback speed") },
                    leadingIcon = { Icon(Icons.Rounded.Speed, null) },
                    onClick = {
                        onMenuExpandedChange(false)
                        onOpenSpeed()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.sleep_timer)) },
                    leadingIcon = { Icon(Icons.Rounded.Bedtime, null) },
                    onClick = {
                        onMenuExpandedChange(false)
                        onOpenSleep()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.track_details)) },
                    leadingIcon = { Icon(Icons.Rounded.Info, null) },
                    onClick = {
                        onMenuExpandedChange(false)
                        onOpenDetails()
                    },
                )
            }
        }
    }
}

@Composable
private fun TrackMetaBlock(
    title: String,
    artist: String,
    album: String,
    isFavorite: Boolean,
    showFavorite: Boolean,
    onGoToAlbum: () -> Unit,
    onGoToArtist: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title.ifBlank { stringResource(R.string.unknown_title) },
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = artist.ifBlank { stringResource(R.string.unknown_artist) },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(onClick = onGoToArtist),
            )
            if (album.isNotBlank()) {
                Text(
                    text = album,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onGoToAlbum),
                )
            }
        }
        if (showFavorite) {
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("player_favorite_button"),
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(R.string.cd_favorite),
                    tint = if (isFavorite) VesperFavorite else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

@Composable
private fun IsolatedPlayerSeekBar(
    progressFlow: StateFlow<ProgressState>,
    durationMs: Long,
    onSeek: (Long) -> Unit,
) {
    val tokens = VesperTheme.tokens
    val progress by progressFlow.collectAsStateWithLifecycle()
    val safeDuration = durationMs.coerceAtLeast(1L)

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }

    val displayedFraction = if (isScrubbing) {
        scrubFraction
    } else {
        (progress.positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    }
    val displayedMs = if (isScrubbing) {
        (scrubFraction * safeDuration).toLong()
    } else {
        progress.positionMs.coerceIn(0L, safeDuration)
    }

    val trackHeight = if (tokens.settings.progressStyle == ProgressStyle.THICK) 7.dp else 3.dp

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = displayedFraction,
            onValueChange = { value ->
                isScrubbing = true
                scrubFraction = value
            },
            onValueChangeFinished = {
                val target = (scrubFraction * safeDuration).toLong()
                onSeek(target)
                isScrubbing = false
            },
            colors = SliderDefaults.colors(
                thumbColor = tokens.accent,
                activeTrackColor = tokens.accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(if (tokens.settings.progressStyle == ProgressStyle.THICK) 32.dp else 28.dp)
                .testTag("player_seek_slider"),
        )
        // Subtle thickness visual line reinforcement if THICK
        if (tokens.settings.progressStyle == ProgressStyle.THICK) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(displayedFraction)
                        .height(trackHeight)
                        .clip(RoundedCornerShape(4.dp))
                        .background(tokens.accent),
                )
            }
            Spacer(Modifier.height(6.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = LibraryRules.formatDuration(displayedMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = LibraryRules.formatDuration(durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TransportControls(
    playerState: PlayerState,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
) {
    val tokens = VesperTheme.tokens
    val secondary = tokens.settings.visibleSecondaryControls
    val isFilled = tokens.settings.transportStyle == TransportStyle.FILLED

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (SecondaryControl.SHUFFLE in secondary) {
            IconButton(
                onClick = onToggleShuffle,
                modifier = Modifier.testTag("player_shuffle_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = stringResource(R.string.cd_shuffle),
                    tint = if (playerState.shuffleEnabled) tokens.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        IconButton(
            onClick = onPrevious,
            modifier = Modifier.size(56.dp).testTag("player_prev_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = stringResource(R.string.cd_previous),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(34.dp),
            )
        }

        if (isFilled) {
            Surface(
                onClick = onTogglePlayPause,
                shape = CircleShape,
                color = tokens.accent,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .size(72.dp)
                    .testTag("player_play_pause_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(
                            if (playerState.isPlaying) R.string.cd_pause else R.string.cd_play,
                        ),
                        modifier = Modifier.size(38.dp),
                    )
                }
            }
        } else {
            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier
                    .size(72.dp)
                    .testTag("player_play_pause_button"),
            ) {
                Icon(
                    imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(
                        if (playerState.isPlaying) R.string.cd_pause else R.string.cd_play,
                    ),
                    tint = tokens.accent,
                    modifier = Modifier.size(48.dp),
                )
            }
        }

        IconButton(
            onClick = onNext,
            modifier = Modifier.size(56.dp).testTag("player_next_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = stringResource(R.string.cd_next),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(34.dp),
            )
        }

        if (SecondaryControl.REPEAT in secondary) {
            IconButton(
                onClick = onCycleRepeat,
                modifier = Modifier.testTag("player_repeat_button"),
            ) {
                val icon = if (playerState.repeatMode == RepeatModeSetting.ONE) {
                    Icons.Rounded.RepeatOne
                } else {
                    Icons.Rounded.Repeat
                }
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(R.string.cd_repeat),
                    tint = if (playerState.repeatMode != RepeatModeSetting.OFF) {
                        tokens.accent
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun PlayerFooterBar(
    playerState: PlayerState,
    onOpenQueue: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenSleep: () -> Unit,
) {
    val tokens = VesperTheme.tokens
    val showSpeed = SecondaryControl.SPEED in tokens.settings.visibleSecondaryControls

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showSpeed) {
            TextButton(onClick = onOpenSpeed) {
                Icon(Icons.Rounded.Speed, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("${formatSpeed(playerState.speed)}x")
            }
        } else {
            Spacer(Modifier.width(48.dp))
        }

        IconButton(onClick = onOpenSleep) {
            Icon(
                imageVector = Icons.Rounded.Bedtime,
                contentDescription = stringResource(R.string.sleep_timer),
                tint = if (playerState.sleepTimerEndMs != null) tokens.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }

        TextButton(
            onClick = onOpenQueue,
            modifier = Modifier.testTag("player_queue_button"),
        ) {
            Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Queue (${playerState.queueIds.size})")
        }
    }
}

@Composable
private fun SpeedPickerDialog(
    currentSpeed: Float,
    onSelect: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Playback speed") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.speed_pitch_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                LibraryRules.supportedPlaybackSpeeds.forEach { speed ->
                    val selected = kotlin.math.abs(currentSpeed - speed) < 0.02f
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(speed) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${formatSpeed(speed)}x",
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (selected) VesperTheme.tokens.accent else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        },
    )
}

private fun formatSpeed(speed: Float): String {
    return if (speed % 1f == 0f) "${speed.toInt()}" else String.format("%.2f", speed).trimEnd('0')
}
