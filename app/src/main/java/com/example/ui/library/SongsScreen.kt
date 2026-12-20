package com.example.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.ScanState
import com.example.domain.model.SortConfig
import com.example.domain.model.Track
import com.example.domain.model.ViewMode
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassPanel
import com.example.ui.components.PermissionRequestPanel
import com.example.ui.components.SortFilterSheet
import com.example.ui.components.TrackGridCard
import com.example.ui.components.TrackListRow
import com.example.ui.components.TrackMenuActions
import com.example.ui.theme.VesperTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongsScreen(
    tracks: List<Track>,
    currentMediaId: String?,
    hasPermission: Boolean,
    isPermanentlyDenied: Boolean,
    scanState: ScanState,
    sortConfig: SortConfig,
    selectedIds: Set<String>,
    bottomInsetPadding: Dp,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onRescan: () -> Unit,
    onSortUpdate: (SortConfig) -> Unit,
    onToggleViewMode: () -> Unit,
    onPlayContext: (List<Track>, Int, Boolean?) -> Unit,
    onToggleSelection: (String) -> Unit,
    onClearSelection: () -> Unit,
    onAddSelectedToQueue: () -> Unit,
    onAddSelectedToPlaylist: () -> Unit,
    onFavoriteSelected: () -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onGoToAlbum: (Track) -> Unit,
    onGoToArtist: (Track) -> Unit,
    onDetails: (Track) -> Unit,
    onHide: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = VesperTheme.tokens
    val viewMode = tokens.settings.songsViewMode
    val columns = tokens.settings.gridColumns.coerceIn(2, 4)
    val selectionMode = selectedIds.isNotEmpty()
    var showSortSheet by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        if (selectionMode) {
            SelectionActionBar(
                count = selectedIds.size,
                onClear = onClearSelection,
                onPlay = {
                    val chosen = tracks.filter { it.id in selectedIds }
                    onPlayContext(chosen, 0, false)
                    onClearSelection()
                },
                onQueue = onAddSelectedToQueue,
                onPlaylist = onAddSelectedToPlaylist,
                onFavorite = onFavoriteSelected,
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.nav_songs),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = "${tracks.size} tracks",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = { showSortSheet = true },
                    modifier = Modifier.testTag("songs_sort_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = stringResource(R.string.sort_and_filter),
                    )
                }
                IconButton(
                    onClick = onToggleViewMode,
                    modifier = Modifier.testTag("songs_view_mode_toggle"),
                ) {
                    Icon(
                        imageVector = if (viewMode == ViewMode.LIST) Icons.Rounded.GridView else Icons.AutoMirrored.Rounded.ViewList,
                        contentDescription = "Switch layout",
                    )
                }
            }
        }

        if (!hasPermission) {
            PermissionRequestPanel(
                isPermanentlyDenied = isPermanentlyDenied,
                onRequestPermission = onRequestPermission,
                onOpenSettings = onOpenAppSettings,
            )
            return@Column
        }

        PullToRefreshBox(
            isRefreshing = scanState is ScanState.Scanning,
            onRefresh = onRescan,
            modifier = Modifier.fillMaxSize(),
        ) {
            if (tracks.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Rounded.LibraryMusic,
                    title = stringResource(R.string.empty_library_title),
                    body = stringResource(R.string.empty_library_body),
                    primaryLabel = stringResource(R.string.rescan),
                    onPrimaryAction = onRescan,
                )
            } else if (viewMode == ViewMode.LIST) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 8.dp,
                        end = 8.dp,
                        top = 4.dp,
                        bottom = bottomInsetPadding + 24.dp,
                    ),
                ) {
                    item(key = "songs_play_bar") {
                        PlayShuffleRow(
                            onPlay = { onPlayContext(tracks, 0, false) },
                            onShuffle = { onPlayContext(tracks, 0, true) },
                        )
                    }
                    itemsIndexed(
                        items = tracks,
                        key = { _, t -> t.id },
                        contentType = { _, _ -> "track_row" },
                    ) { index, track ->
                        TrackListRow(
                            track = track,
                            isCurrent = track.id == currentMediaId,
                            isSelected = track.id in selectedIds,
                            selectionMode = selectionMode,
                            onClick = {
                                if (selectionMode) onToggleSelection(track.id)
                                else onPlayContext(tracks, index, null)
                            },
                            onLongClick = { onToggleSelection(track.id) },
                            menuActions = TrackMenuActions(
                                onPlayNext = { onPlayNext(track) },
                                onAddToQueue = { onAddToQueue(track) },
                                onAddToPlaylist = { onAddToPlaylist(track) },
                                onToggleFavorite = { onToggleFavorite(track) },
                                onGoToAlbum = { onGoToAlbum(track) },
                                onGoToArtist = { onGoToArtist(track) },
                                onDetails = { onDetails(track) },
                                onHide = { onHide(track) },
                            ),
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    PlayShuffleRow(
                        onPlay = { onPlayContext(tracks, 0, false) },
                        onShuffle = { onPlayContext(tracks, 0, true) },
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = 4.dp,
                            bottom = bottomInsetPadding + 24.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(
                            items = tracks,
                            key = { _, t -> t.id },
                            contentType = { _, _ -> "track_card" },
                        ) { index, track ->
                            TrackGridCard(
                                track = track,
                                isCurrent = track.id == currentMediaId,
                                isSelected = track.id in selectedIds,
                                selectionMode = selectionMode,
                                onClick = {
                                    if (selectionMode) onToggleSelection(track.id)
                                    else onPlayContext(tracks, index, null)
                                },
                                onLongClick = { onToggleSelection(track.id) },
                                menuActions = TrackMenuActions(
                                    onPlayNext = { onPlayNext(track) },
                                    onAddToQueue = { onAddToQueue(track) },
                                    onAddToPlaylist = { onAddToPlaylist(track) },
                                    onToggleFavorite = { onToggleFavorite(track) },
                                    onGoToAlbum = { onGoToAlbum(track) },
                                    onGoToArtist = { onGoToArtist(track) },
                                    onDetails = { onDetails(track) },
                                    onHide = { onHide(track) },
                                ),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSortSheet) {
        SortFilterSheet(
            config = sortConfig,
            onUpdate = onSortUpdate,
            onDismiss = { showSortSheet = false },
        )
    }
}

@Composable
fun PlayShuffleRow(
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FilledTonalButton(
            onClick = onPlay,
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.play_all))
        }
        OutlinedButton(
            onClick = onShuffle,
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.shuffle_all))
        }
    }
}

@Composable
fun SelectionActionBar(
    count: Int,
    onClear: () -> Unit,
    onPlay: () -> Unit,
    onQueue: () -> Unit,
    onPlaylist: () -> Unit,
    onFavorite: () -> Unit,
) {
    GlassPanel(
        elevated = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClear) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cancel))
            }
            Text(
                text = "$count selected",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onPlay) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play selected")
            }
            IconButton(onClick = onQueue) {
                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Add selected to queue")
            }
            IconButton(onClick = onPlaylist) {
                Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = "Add selected to playlist")
            }
            IconButton(onClick = onFavorite) {
                Icon(Icons.Rounded.Favorite, contentDescription = "Favorite selected")
            }
        }
    }
}
