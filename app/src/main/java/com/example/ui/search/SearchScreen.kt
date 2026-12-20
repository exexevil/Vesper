package com.example.ui.search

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AlbumSummary
import com.example.domain.model.ArtistSummary
import com.example.domain.model.FolderSummary
import com.example.domain.model.PlaylistSummary
import com.example.domain.model.SearchResults
import com.example.domain.model.Track
import com.example.ui.components.CollectionListRow
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PlaceholderKind
import com.example.ui.components.TrackListRow
import com.example.ui.components.TrackMenuActions
import com.example.ui.theme.VesperSurfaceElevated
import com.example.ui.theme.VesperTheme

@Composable
fun SearchScreen(
    query: String,
    results: SearchResults,
    history: List<String>,
    currentMediaId: String?,
    bottomInsetPadding: Dp,
    onQueryChange: (String) -> Unit,
    onCommitQuery: (String) -> Unit,
    onClearHistory: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onOpenAlbum: (AlbumSummary) -> Unit,
    onOpenArtist: (ArtistSummary) -> Unit,
    onOpenFolder: (FolderSummary) -> Unit,
    onOpenPlaylist: (PlaylistSummary) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onGoToAlbum: (Track) -> Unit,
    onGoToArtist: (Track) -> Unit,
    onDetails: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = VesperTheme.tokens

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = stringResource(R.string.nav_search),
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.clear))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onCommitQuery(query) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = VesperSurfaceElevated,
                    unfocusedContainerColor = VesperSurfaceElevated.copy(alpha = 0.72f),
                    focusedBorderColor = tokens.accent,
                    unfocusedBorderColor = tokens.hairline,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input"),
            )
        }

        if (query.isBlank()) {
            if (history.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.recent_searches),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onClearHistory) {
                        Text(stringResource(R.string.clear))
                    }
                }
                LazyColumn(contentPadding = PaddingValues(bottom = bottomInsetPadding + 24.dp)) {
                    items(history, key = { it }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onQueryChange(item)
                                    onCommitQuery(item)
                                }
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(text = item, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            } else {
                EmptyStatePanel(
                    icon = Icons.Rounded.Search,
                    title = "Instant local search",
                    body = "Search indexed songs, albums, artists, playlists, and folders offline.",
                )
            }
        } else if (results.isEmpty && results.query == query.trim()) {
            EmptyStatePanel(
                icon = Icons.Rounded.Search,
                title = stringResource(R.string.empty_search_title),
                body = stringResource(R.string.empty_search_body),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 8.dp,
                    end = 8.dp,
                    bottom = bottomInsetPadding + 24.dp,
                ),
            ) {
                if (results.tracks.isNotEmpty()) {
                    item(key = "hdr_tracks") { SearchGroupHeader("Songs") }
                    itemsIndexed(results.tracks, key = { _, t -> "st_${t.id}" }) { index, track ->
                        TrackListRow(
                            track = track,
                            isCurrent = track.id == currentMediaId,
                            isSelected = false,
                            selectionMode = false,
                            onClick = {
                                onCommitQuery(query)
                                onPlayTracks(results.tracks, index)
                            },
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
                if (results.albums.isNotEmpty()) {
                    item(key = "hdr_albums") { SearchGroupHeader("Albums") }
                    items(results.albums, key = { "sa_${it.key}" }) { album ->
                        CollectionListRow(
                            title = album.title,
                            subtitle = "${album.artist} • ${album.trackCount} tracks",
                            artworkUri = album.artworkUri,
                            placeholderKind = PlaceholderKind.ALBUM,
                            onClick = {
                                onCommitQuery(query)
                                onOpenAlbum(album)
                            },
                        )
                    }
                }
                if (results.artists.isNotEmpty()) {
                    item(key = "hdr_artists") { SearchGroupHeader("Artists") }
                    items(results.artists, key = { "sar_${it.key}" }) { artist ->
                        CollectionListRow(
                            title = artist.name,
                            subtitle = "${artist.trackCount} tracks",
                            artworkUri = artist.artworkUri,
                            placeholderKind = PlaceholderKind.ARTIST,
                            onClick = {
                                onCommitQuery(query)
                                onOpenArtist(artist)
                            },
                        )
                    }
                }
                if (results.playlists.isNotEmpty()) {
                    item(key = "hdr_playlists") { SearchGroupHeader("Playlists") }
                    items(results.playlists, key = { "sp_${it.id}" }) { pl ->
                        CollectionListRow(
                            title = pl.name,
                            subtitle = "${pl.trackCount} tracks",
                            artworkUri = pl.artworkUri,
                            placeholderKind = PlaceholderKind.ALBUM,
                            onClick = {
                                onCommitQuery(query)
                                onOpenPlaylist(pl)
                            },
                        )
                    }
                }
                if (results.folders.isNotEmpty()) {
                    item(key = "hdr_folders") { SearchGroupHeader("Folders") }
                    items(results.folders, key = { "sf_${it.folderKey}" }) { folder ->
                        CollectionListRow(
                            title = folder.displayName,
                            subtitle = "${folder.trackCount} tracks",
                            artworkUri = folder.artworkUri,
                            placeholderKind = PlaceholderKind.FOLDER,
                            onClick = {
                                onCommitQuery(query)
                                onOpenFolder(folder)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchGroupHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = VesperTheme.tokens.accent,
        modifier = Modifier.padding(start = 14.dp, top = 14.dp, bottom = 4.dp),
    )
}
