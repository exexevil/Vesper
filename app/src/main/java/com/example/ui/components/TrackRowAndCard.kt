package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.Track
import com.example.domain.rules.LibraryRules
import com.example.ui.theme.VesperFavorite
import com.example.ui.theme.VesperTheme

data class TrackMenuActions(
    val onPlayNext: () -> Unit,
    val onAddToQueue: () -> Unit,
    val onAddToPlaylist: () -> Unit,
    val onToggleFavorite: () -> Unit,
    val onGoToAlbum: () -> Unit,
    val onGoToArtist: () -> Unit,
    val onDetails: () -> Unit,
    val onHide: (() -> Unit)? = null,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackListRow(
    track: Track,
    isCurrent: Boolean,
    isSelected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    menuActions: TrackMenuActions,
    modifier: Modifier = Modifier,
) {
    val tokens = VesperTheme.tokens
    val thumbSize = tokens.settings.thumbnailSize.listDp.dp
    val durationLabel = remember(track.durationMs) { LibraryRules.formatDuration(track.durationMs) }
    var menuExpanded by remember { mutableStateOf(false) }

    val rowHighlight = when {
        isSelected -> tokens.accent.copy(alpha = 0.16f)
        isCurrent -> tokens.accent.copy(alpha = 0.10f)
        else -> Color.Transparent
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(rowHighlight)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
            .testTag("track_row_${track.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectionMode) {
            Icon(
                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (isSelected) tokens.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(end = 10.dp)
                    .size(22.dp),
            )
        }

        Box(modifier = Modifier.size(thumbSize)) {
            ArtworkImage(
                artworkUri = track.artworkUri,
                contentDescription = track.title,
                bucket = ArtworkBucket.LIST_THUMB,
                cornerRadius = 10.dp,
                monogramLabel = track.title,
                modifier = Modifier.size(thumbSize),
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) tokens.accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (track.isFavorite) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = VesperFavorite,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(12.dp),
                    )
                }
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        Text(
            text = durationLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )

        if (!selectionMode) {
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("track_menu_${track.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.more_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                TrackOverflowMenu(
                    expanded = menuExpanded,
                    isFavorite = track.isFavorite,
                    onDismiss = { menuExpanded = false },
                    actions = menuActions,
                )
            }
        } else {
            Spacer(Modifier.width(8.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackGridCard(
    track: Track,
    isCurrent: Boolean,
    isSelected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    menuActions: TrackMenuActions,
    modifier: Modifier = Modifier,
) {
    val tokens = VesperTheme.tokens
    var menuExpanded by remember { mutableStateOf(false) }

    GlassPanel(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("track_card_${track.id}"),
        borderColor = when {
            isSelected -> tokens.accent.copy(alpha = 0.8f)
            isCurrent -> tokens.accent.copy(alpha = 0.45f)
            else -> tokens.hairline
        },
        borderWidth = if (isSelected || isCurrent) 1.2.dp else 0.75.dp,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
            ) {
                ArtworkImage(
                    artworkUri = track.artworkUri,
                    contentDescription = track.title,
                    bucket = ArtworkBucket.CARD,
                    cornerRadius = 0.dp,
                    monogramLabel = track.title,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)),
                            ),
                        ),
                )
                if (selectionMode) {
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isSelected) tokens.accent else Color.White.copy(alpha = 0.9f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                            .padding(2.dp)
                            .size(20.dp),
                    )
                } else if (isCurrent) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                            .padding(4.dp)
                            .size(16.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 0.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isCurrent) tokens.accent else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!selectionMode) {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.more_options),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        TrackOverflowMenu(
                            expanded = menuExpanded,
                            isFavorite = track.isFavorite,
                            onDismiss = { menuExpanded = false },
                            actions = menuActions,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CollectionCard(
    title: String,
    subtitle: String,
    artworkUri: String?,
    placeholderKind: PlaceholderKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassPanel(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            ArtworkImage(
                artworkUri = artworkUri,
                contentDescription = title,
                bucket = ArtworkBucket.CARD,
                placeholderKind = placeholderKind,
                monogramLabel = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun CollectionListRow(
    title: String,
    subtitle: String,
    artworkUri: String?,
    placeholderKind: PlaceholderKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val thumbSize = VesperTheme.tokens.settings.thumbnailSize.listDp.dp
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ArtworkImage(
            artworkUri = artworkUri,
            contentDescription = title,
            bucket = ArtworkBucket.LIST_THUMB,
            placeholderKind = placeholderKind,
            cornerRadius = 10.dp,
            monogramLabel = title,
            modifier = Modifier.size(thumbSize),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailing?.invoke()
    }
}

@Composable
private fun TrackOverflowMenu(
    expanded: Boolean,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    actions: TrackMenuActions,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.play_next)) },
            leadingIcon = { Icon(Icons.Rounded.QueuePlayNext, null) },
            onClick = {
                onDismiss()
                actions.onPlayNext()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.add_to_queue)) },
            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, null) },
            onClick = {
                onDismiss()
                actions.onAddToQueue()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.add_to_playlist)) },
            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null) },
            onClick = {
                onDismiss()
                actions.onAddToPlaylist()
            },
        )
        DropdownMenuItem(
            text = { Text(if (isFavorite) "Remove favorite" else "Add to favorites") },
            leadingIcon = {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = null,
                    tint = if (isFavorite) VesperFavorite else MaterialTheme.colorScheme.onSurface,
                )
            },
            onClick = {
                onDismiss()
                actions.onToggleFavorite()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.go_to_album)) },
            leadingIcon = { Icon(Icons.Rounded.Album, null) },
            onClick = {
                onDismiss()
                actions.onGoToAlbum()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.go_to_artist)) },
            leadingIcon = { Icon(Icons.Rounded.Person, null) },
            onClick = {
                onDismiss()
                actions.onGoToArtist()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.track_details)) },
            leadingIcon = { Icon(Icons.Rounded.Info, null) },
            onClick = {
                onDismiss()
                actions.onDetails()
            },
        )
        actions.onHide?.let { hide ->
            DropdownMenuItem(
                text = { Text(stringResource(R.string.hide_track)) },
                leadingIcon = { Icon(Icons.Rounded.VisibilityOff, null) },
                onClick = {
                    onDismiss()
                    hide()
                },
            )
        }
    }
}
