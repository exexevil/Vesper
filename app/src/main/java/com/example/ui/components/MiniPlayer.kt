package com.example.ui.components

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.MiniPlayerStyle
import com.example.domain.model.PlayerState
import com.example.domain.model.ProgressState
import com.example.ui.theme.VesperSurfaceElevated
import com.example.ui.theme.VesperTheme
import kotlinx.coroutines.flow.StateFlow

/**
 * Mini-player with all four styles: Transparent glass, Gradient glass, Ambient artwork, Minimal.
 * Progress line is isolated into its own composable so ticks never rebuild the library or artwork.
 */
@Composable
fun VesperMiniPlayer(
    playerState: PlayerState,
    progressFlow: StateFlow<ProgressState>,
    onAttachProgress: () -> Unit,
    onDetachProgress: () -> Unit,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onDismissSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!playerState.hasActiveQueue) return

    val tokens = VesperTheme.tokens
    val settings = tokens.settings
    val style = settings.miniPlayerStyle
    val isMinimal = style == MiniPlayerStyle.MINIMAL
    val isCompact = settings.miniPlayerCompactHeight || isMinimal
    val barHeight = if (isCompact) 58.dp else 68.dp
    val thumbSize = if (isCompact) 40.dp else 48.dp
    val shape = RoundedCornerShape(18.dp)
    val barAlpha = settings.miniPlayerTranslucency.coerceIn(0.45f, 0.96f)

    DisposableEffect(Unit) {
        onAttachProgress()
        onDispose { onDetachProgress() }
    }

    val animateGradientEdge = style == MiniPlayerStyle.GRADIENT_GLASS &&
        settings.miniPlayerGradientMotion &&
        !tokens.reduceMotion &&
        !settings.disableAmbientEffects

    val gradientShift = if (animateGradientEdge) {
        val transition = rememberInfiniteTransition(label = "mini_grad")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "mini_shift",
        )
        value
    } else {
        0.35f
    }

    val bgBrush = when (style) {
        MiniPlayerStyle.TRANSPARENT_GLASS -> Brush.horizontalGradient(
            listOf(
                VesperSurfaceElevated.copy(alpha = barAlpha),
                VesperSurfaceElevated.copy(alpha = barAlpha),
            ),
        )
        MiniPlayerStyle.GRADIENT_GLASS -> Brush.horizontalGradient(
            colors = listOf(
                tokens.accent.copy(alpha = (0.14f + 0.08f * gradientShift)),
                VesperSurfaceElevated.copy(alpha = barAlpha),
                tokens.accentSecondary.copy(alpha = 0.28f + 0.12f * (1f - gradientShift)),
            ),
        )
        MiniPlayerStyle.AMBIENT_ARTWORK -> Brush.horizontalGradient(
            colors = listOf(
                tokens.accentSecondary.copy(alpha = barAlpha.coerceAtLeast(0.75f)),
                VesperSurfaceElevated.copy(alpha = barAlpha),
            ),
        )
        MiniPlayerStyle.MINIMAL -> Brush.horizontalGradient(
            listOf(
                VesperSurfaceElevated.copy(alpha = barAlpha.coerceAtLeast(0.84f)),
                VesperSurfaceElevated.copy(alpha = barAlpha.coerceAtLeast(0.84f)),
            ),
        )
    }

    val borderBrush = if (style == MiniPlayerStyle.GRADIENT_GLASS) {
        Brush.horizontalGradient(
            listOf(
                tokens.accent.copy(alpha = 0.35f + 0.25f * gradientShift),
                tokens.hairline,
                tokens.accent.copy(alpha = 0.20f + 0.20f * (1f - gradientShift)),
            ),
        )
    } else {
        Brush.horizontalGradient(listOf(tokens.hairline, tokens.hairline))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(shape)
            .background(bgBrush, shape)
            .border(0.9.dp, borderBrush, shape)
            .clickable(onClick = onExpand)
            .testTag("mini_player"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .padding(start = 10.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedContent(
                    targetState = playerState.artworkUri to playerState.title,
                    transitionSpec = {
                        fadeIn(tween(if (tokens.reduceMotion) 0 else 200)) togetherWith
                            fadeOut(tween(if (tokens.reduceMotion) 0 else 160))
                    },
                    label = "mini_art",
                ) { (artUri, title) ->
                    ArtworkImage(
                        artworkUri = artUri,
                        contentDescription = title,
                        bucket = ArtworkBucket.LIST_THUMB,
                        cornerRadius = 10.dp,
                        monogramLabel = title,
                        modifier = Modifier.size(thumbSize),
                    )
                }

                Spacer(Modifier.width(12.dp))

                AnimatedContent(
                    targetState = playerState.title to playerState.artist,
                    transitionSpec = {
                        fadeIn(tween(if (tokens.reduceMotion) 0 else 180)) togetherWith
                            fadeOut(tween(if (tokens.reduceMotion) 0 else 140))
                    },
                    modifier = Modifier.weight(1f),
                    label = "mini_meta",
                ) { (title, artist) ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = title.ifBlank { stringResource(R.string.unknown_title) },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!isMinimal) {
                            Text(
                                text = artist.ifBlank { stringResource(R.string.unknown_artist) },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_player_play_pause"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(tokens.accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(
                                if (playerState.isPlaying) R.string.cd_pause else R.string.cd_play,
                            ),
                            tint = tokens.accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                if (settings.miniPlayerShowNext && !isMinimal) {
                    IconButton(
                        onClick = onNext,
                        modifier = Modifier.testTag("mini_player_next"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.cd_next),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                if (!isMinimal) {
                    IconButton(
                        onClick = onDismissSession,
                        modifier = Modifier.testTag("mini_player_close"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_stop_playback),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (settings.miniPlayerShowProgress && !isMinimal) {
                IsolatedMiniProgressBar(
                    progressFlow = progressFlow,
                    durationMs = playerState.durationMs,
                    color = tokens.accent,
                )
            }
        }
    }
}

@Composable
private fun IsolatedMiniProgressBar(
    progressFlow: StateFlow<ProgressState>,
    durationMs: Long,
    color: Color,
) {
    val progress by progressFlow.collectAsStateWithLifecycle()
    val fraction = if (durationMs > 0L) {
        (progress.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.5.dp)
            .background(Color.White.copy(alpha = 0.08f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(2.5.dp)
                .background(color),
        )
    }
}
