package com.example.ui.library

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AlbumSummary
import com.example.domain.model.ArtistSummary
import com.example.domain.model.Track
import com.example.domain.model.ViewMode
import com.example.domain.rules.LibraryRules
import com.example.ui.components.ArtworkBucket
import com.example.ui.components.ArtworkImage
import com.example.ui.components.CollectionCard
import com.example.ui.components.CollectionListRow
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PlaceholderKind
import com.example.ui.components.TrackListRow
import com.example.ui.components.TrackMenuActions
import com.example.ui.theme.VesperTheme

@Composable
fun AlbumsScreen(
    albums: List<AlbumSummary>,
    bottomInsetPadding: Dp,
    onToggleViewMode: () -> Unit,
    onOpenAlbum: (AlbumSummary) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = VesperTheme.tokens
    val viewMode = tokens.settings.albumsViewMode
    val columns = tokens.settings.gridColumns.coerceIn(2, 4)

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.nav_albums), style = MaterialTheme.typography.headlineMedium)
                Text("${albums.size} albums", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onToggleViewMode) {
                Icon(
                    imageVector = if (viewMode == ViewMode.LIST) Icons.Rounded.GridView else Icons.AutoMirrored.Rounded.ViewList,
                    contentDescription = "Switch layout",
                )
            }
        }

        if (albums.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.Album,
                title = "No albums yet",
                body = "Albums appear here once audio files are scanned.",
            )
        } else if (viewMode == ViewMode.CARDS) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = bottomInsetPadding + 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(albums, key = { it.key }) { album ->
                    CollectionCard(
                        title = album.title,
                        subtitle = "${album.artist} • ${album.trackCount}",
                        artworkUri = album.artworkUri,
                        placeholderKind = PlaceholderKind.ALBUM,
                        onClick = { onOpenAlbum(album) },
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = bottomInsetPadding + 24.dp),
            ) {
                items(albums, key = { it.key }) { album ->
                    CollectionListRow(
                        title = album.title,
                        subtitle = "${album.artist} • ${album.trackCount} tracks",
                        artworkUri = album.artworkUri,
                        placeholderKind = PlaceholderKind.ALBUM,
                        onClick = { onOpenAlbum(album) },
                    )
                }
            }
        }
    }
}

@Composable
fun ArtistsScreen(
    artists: List<ArtistSummary>,
    bottomInsetPadding: Dp,
    onOpenArtist: (ArtistSummary) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(stringResource(R.string.nav_artists), style = MaterialTheme.typography.headlineMedium)
            Text("${artists.size} artists", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (artists.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.Person,
                title = "No artists yet",
                body = "Artists appear here once audio files are scanned.",
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = bottomInsetPadding + 24.dp),
            ) {
                items(artists, key = { it.key }) { artist ->
                    CollectionListRow(
                        title = artist.name,
                        subtitle = "${artist.albumCount} albums • ${artist.trackCount} tracks",
                        artworkUri = artist.artworkUri,
                        placeholderKind = PlaceholderKind.ARTIST,
                        onClick = { onOpenArtist(artist) },
                    )
                }
            }
        }
    }
}

@Composable
fun CollectionDetailScreen(
    title: String,
    subtitle: String,
    artworkUri: String?,
    placeholderKind: PlaceholderKind,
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
    val totalDur = LibraryRules.formatDuration(tracks.sumOf { it.durationMs })

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomInsetPadding + 24.dp),
    ) {
        item(key = "detail_header") {
            Column(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.padding(start = 8.dp, top = 8.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ArtworkImage(
                        artworkUri = artworkUri,
                        contentDescription = title,
                        bucket = ArtworkBucket.CARD,
                        placeholderKind = placeholderKind,
                        monogramLabel = title,
                        modifier = Modifier.size(104.dp),
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "${tracks.size} tracks • $totalDur",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (tracks.isNotEmpty()) {
                    PlayShuffleRow(
                        onPlay = { onPlayTracks(tracks, 0, false) },
                        onShuffle = { onPlayTracks(tracks, 0, true) },
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
            }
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
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}
