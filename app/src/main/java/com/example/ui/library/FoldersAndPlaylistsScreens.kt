package com.example.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.PlaylistRemove
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.FolderSummary
import com.example.domain.model.PlaylistSummary
import com.example.domain.model.Track
import com.example.domain.model.ViewMode
import com.example.ui.components.ArtworkBucket
import com.example.ui.components.ArtworkImage
import com.example.ui.components.CollectionCard
import com.example.ui.components.CollectionListRow
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PlaceholderKind
import com.example.ui.components.TextPromptDialog
import com.example.ui.components.TrackListRow
import com.example.ui.components.TrackMenuActions
import com.example.ui.theme.VesperTheme

@Composable
fun FoldersScreen(
    folders: List<FolderSummary>,
    bottomInsetPadding: Dp,
    onOpenFolder: (FolderSummary) -> Unit,
    onExcludeFolder: (FolderSummary) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(stringResource(R.string.nav_folders), style = MaterialTheme.typography.headlineMedium)
            Text("${folders.size} folders", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (folders.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.Folder,
                title = "No folders yet",
                body = "Scanned audio folders appear here.",
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = bottomInsetPadding + 24.dp),
            ) {
                items(folders, key = { it.folderKey }) { folder ->
                    CollectionListRow(
                        title = folder.displayName,
                        subtitle = "${folder.trackCount} tracks • ${folder.folderKey}",
                        artworkUri = folder.artworkUri,
                        placeholderKind = PlaceholderKind.FOLDER,
                        onClick = { onOpenFolder(folder) },
                        trailing = {
                            IconButton(onClick = { onExcludeFolder(folder) }) {
                                Icon(
                                    imageVector = Icons.Rounded.VisibilityOff,
                                    contentDescription = "Exclude folder",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun PlaylistsScreen(
    playlists: List<PlaylistSummary>,
    favoritesCount: Int,
    bottomInsetPadding: Dp,
    onToggleViewMode: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenPlaylist: (PlaylistSummary) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = VesperTheme.tokens
    val viewMode = tokens.settings.playlistsViewMode
    val columns = tokens.settings.gridColumns.coerceIn(2, 4)
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = tokens.accent,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .padding(bottom = bottomInsetPadding)
                    .testTag("create_playlist_fab"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create playlist")
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.nav_playlists), style = MaterialTheme.typography.headlineMedium)
                    Text("${playlists.size} custom", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onToggleViewMode) {
                    Icon(
                        imageVector = if (viewMode == ViewMode.LIST) Icons.Rounded.GridView else Icons.AutoMirrored.Rounded.ViewList,
                        contentDescription = "Switch layout",
                    )
                }
            }

            // Smart Favorites row always pinned cleanly
            CollectionListRow(
                title = stringResource(R.string.nav_favorites),
                subtitle = "$favoritesCount tracks • Smart list",
                artworkUri = null,
                placeholderKind = PlaceholderKind.TRACK,
                onClick = onOpenFavorites,
                modifier = Modifier.padding(horizontal = 8.dp),
            )

            if (playlists.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    title = "No custom playlists yet",
                    body = "Tap the + button to build your first playlist.",
                )
            } else if (viewMode == ViewMode.CARDS) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = bottomInsetPadding + 88.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(playlists, key = { it.id }) { pl ->
                        CollectionCard(
                            title = pl.name,
                            subtitle = "${pl.trackCount} tracks",
                            artworkUri = pl.artworkUri,
                            placeholderKind = PlaceholderKind.ALBUM,
                            onClick = { onOpenPlaylist(pl) },
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = bottomInsetPadding + 88.dp),
                ) {
                    items(playlists, key = { it.id }) { pl ->
                        CollectionListRow(
                            title = pl.name,
                            subtitle = "${pl.trackCount} tracks",
                            artworkUri = pl.artworkUri,
                            placeholderKind = PlaceholderKind.ALBUM,
                            onClick = { onOpenPlaylist(pl) },
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        TextPromptDialog(
            title = "New playlist",
            label = "Playlist name",
            initialValue = "",
            confirmLabel = stringResource(R.string.create),
            onConfirm = { name ->
                onCreatePlaylist(name)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false },
        )
    }
}

@Composable
fun PlaylistDetailScreen(
    playlist: PlaylistSummary,
    tracks: List<Track>,
    currentMediaId: String?,
    bottomInsetPadding: Dp,
    onBack: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onReplaceOrder: (List<String>) -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showRename by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    playlist.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${tracks.size} tracks",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { showRename = true }) {
                Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.rename))
            }
            IconButton(onClick = { showDeleteConfirm = true }) {
                Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.delete))
            }
        }

        if (tracks.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                title = stringResource(R.string.empty_playlist_title),
                body = stringResource(R.string.empty_playlist_body),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 12.dp, end = 8.dp, bottom = bottomInsetPadding + 24.dp),
            ) {
                item(key = "pl_actions") {
                    PlayShuffleRow(
                        onPlay = { onPlayTracks(tracks, 0, false) },
                        onShuffle = { onPlayTracks(tracks, 0, true) },
                    )
                    Spacer(Modifier.height(4.dp))
                }
                itemsIndexed(tracks, key = { index, t -> "${t.id}_$index" }) { index, track ->
                    val isCurrent = track.id == currentMediaId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isCurrent) VesperTheme.tokens.accent.copy(alpha = 0.12f)
                                else Color.Transparent,
                            )
                            .clickable { onPlayTracks(tracks, index, null) }
                            .padding(start = 8.dp, end = 0.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ArtworkImage(
                            artworkUri = track.artworkUri,
                            contentDescription = track.title,
                            bucket = ArtworkBucket.LIST_THUMB,
                            cornerRadius = 8.dp,
                            monogramLabel = track.title,
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                track.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isCurrent) VesperTheme.tokens.accent else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                track.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = {
                                val ids = tracks.map { it.id }.toMutableList()
                                val item = ids.removeAt(index)
                                ids.add(index - 1, item)
                                onReplaceOrder(ids)
                            },
                            enabled = index > 0,
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                val ids = tracks.map { it.id }.toMutableList()
                                val item = ids.removeAt(index)
                                ids.add(index + 1, item)
                                onReplaceOrder(ids)
                            },
                            enabled = index < tracks.lastIndex,
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                val ids = tracks.map { it.id }.toMutableList()
                                ids.removeAt(index)
                                onReplaceOrder(ids)
                            },
                        ) {
                            Icon(Icons.Rounded.PlaylistRemove, contentDescription = "Remove from playlist", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showRename) {
        TextPromptDialog(
            title = "Rename playlist",
            label = "New name",
            initialValue = playlist.name,
            confirmLabel = stringResource(R.string.rename),
            onConfirm = {
                onRename(it)
                showRename = false
            },
            onDismiss = { showRename = false },
        )
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = "Delete \"${playlist.name}\"?",
            body = "The playlist will be removed. Your audio files stay on this device.",
            confirmLabel = stringResource(R.string.delete),
            onConfirm = {
                onDelete()
                onBack()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

@Composable
fun FavoritesScreen(
    tracks: List<Track>,
    currentMediaId: String?,
    bottomInsetPadding: Dp,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean?) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onGoToAlbum: (Track) -> Unit,
    onGoToArtist: (Track) -> Unit,
    onDetails: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            Column {
                Text(stringResource(R.string.nav_favorites), style = MaterialTheme.typography.headlineSmall)
                Text("${tracks.size} tracks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (tracks.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.Favorite,
                title = stringResource(R.string.empty_favorites_title),
                body = stringResource(R.string.empty_favorites_body),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp).let {
                    PaddingValues(start = 8.dp, end = 8.dp, bottom = bottomInsetPadding + 24.dp)
                },
            ) {
                item(key = "fav_actions") {
                    PlayShuffleRow(
                        onPlay = { onPlayTracks(tracks, 0, false) },
                        onShuffle = { onPlayTracks(tracks, 0, true) },
                    )
                }
                itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                    TrackListRow(
                        track = track,
                        isCurrent = track.id == currentMediaId,
                        isSelected = false,
                        selectionMode = false,
                        onClick = { onPlayTracks(tracks, index, null) },
                        onLongClick = {},
                        menuActions = TrackMenuActions(
                            onPlayNext = { onPlayNext(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onAddToPlaylist = { onAddToPlaylist(track) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onGoToAlbum = { onGoToAlbum(track) },
                            onGoToArtist = { onGoToArtist(track) },
                            onDetails = { onDetails(track) },
                        ),
                    )
                }
            }
        }
    }
}
