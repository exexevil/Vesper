package com.example.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.PlayerState
import com.example.domain.model.Track
import com.example.ui.components.ArtworkBucket
import com.example.ui.components.ArtworkImage
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.TextPromptDialog
import com.example.ui.theme.VesperTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(
    playerState: PlayerState,
    allTracks: List<Track>,
    onJumpToIndex: (Int) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onClearQueue: () -> Unit,
    onSaveAsPlaylist: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val trackMap = remember(allTracks) { allTracks.associateBy { it.id } }
    val queueTracks = remember(playerState.queueIds, trackMap) {
        playerState.queueIds.mapIndexed { idx, id -> idx to trackMap[id] }
    }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Playing queue",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                if (playerState.queueIds.isNotEmpty()) {
                    TextButton(onClick = { showSaveDialog = true }) {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save")
                    }
                    IconButton(onClick = { showClearConfirm = true }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear queue",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            HorizontalDivider(color = VesperTheme.tokens.hairline)

            if (queueTracks.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    title = stringResource(R.string.empty_queue_title),
                    body = stringResource(R.string.empty_queue_body),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    itemsIndexed(
                        items = queueTracks,
                        key = { index, (origIdx, track) -> "${track?.id ?: "missing"}_$index" },
                    ) { _, (origIdx, track) ->
                        val isCurrent = origIdx == playerState.currentIndex
                        val title = track?.title ?: stringResource(R.string.unknown_title)
                        val artist = track?.artist ?: stringResource(R.string.unknown_artist)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isCurrent) VesperTheme.tokens.accent.copy(alpha = 0.14f)
                                    else androidx.compose.ui.graphics.Color.Transparent,
                                )
                                .clickable { onJumpToIndex(origIdx) }
                                .padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ArtworkImage(
                                artworkUri = track?.artworkUri,
                                contentDescription = title,
                                bucket = ArtworkBucket.LIST_THUMB,
                                cornerRadius = 8.dp,
                                monogramLabel = title,
                                modifier = Modifier.size(42.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isCurrent) {
                                        Icon(
                                            imageVector = Icons.Rounded.GraphicEq,
                                            contentDescription = null,
                                            tint = VesperTheme.tokens.accent,
                                            modifier = Modifier
                                                .padding(end = 4.dp)
                                                .size(14.dp),
                                        )
                                    }
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isCurrent) VesperTheme.tokens.accent else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                                IconButton(
                                    onClick = { onMoveItem(origIdx, origIdx - 1) },
                                    enabled = origIdx > 0,
                                ) {
                                    Icon(
                                        Icons.Rounded.ArrowUpward,
                                        contentDescription = "Move up",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveItem(origIdx, origIdx + 1) },
                                    enabled = origIdx < queueTracks.lastIndex,
                                ) {
                                    Icon(
                                        Icons.Rounded.ArrowDownward,
                                        contentDescription = "Move down",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(onClick = { onRemoveItem(origIdx) }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Remove from queue",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        ConfirmDialog(
            title = "Clear queue?",
            body = "Playback will stop and all upcoming tracks will be removed.",
            confirmLabel = stringResource(R.string.clear),
            onConfirm = {
                onClearQueue()
                onDismiss()
            },
            onDismiss = { showClearConfirm = false },
        )
    }

    if (showSaveDialog) {
        TextPromptDialog(
            title = stringResource(R.string.save_as_playlist),
            label = "Playlist name",
            initialValue = "",
            confirmLabel = stringResource(R.string.save),
            onConfirm = { name ->
                onSaveAsPlaylist(name)
                showSaveDialog = false
            },
            onDismiss = { showSaveDialog = false },
        )
    }
}
