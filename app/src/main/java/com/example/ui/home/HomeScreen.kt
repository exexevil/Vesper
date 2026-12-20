package com.example.ui.home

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AlbumSummary
import com.example.domain.model.ArtistSummary
import com.example.domain.model.FolderSummary
import com.example.domain.model.HomeContent
import com.example.domain.model.HomeSection
import com.example.domain.model.PlaylistSummary
import com.example.domain.model.ScanState
import com.example.domain.model.Track
import com.example.ui.components.ArtworkBucket
import com.example.ui.components.ArtworkImage
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassPanel
import com.example.ui.components.PermissionRequestPanel
import com.example.ui.components.PlaceholderKind
import com.example.ui.components.ScanStatusBanner
import com.example.ui.theme.VesperFavorite
import com.example.ui.theme.VesperTheme

@Composable
fun HomeScreen(
    content: HomeContent,
    totalTracksCount: Int,
    hasPermission: Boolean,
    isPermanentlyDenied: Boolean,
    scanState: ScanState,
    bottomInsetPadding: Dp,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onRescan: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSongs: () -> Unit,
    onOpenAlbums: () -> Unit,
    onOpenArtists: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenAlbum: (AlbumSummary) -> Unit,
    onOpenArtist: (ArtistSummary) -> Unit,
    onOpenFolder: (FolderSummary) -> Unit,
    onOpenPlaylist: (PlaylistSummary) -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = VesperTheme.tokens
    val orderedVisible = tokens.settings.homeSectionOrder.filter { it in tokens.settings.visibleHomeSections }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomInsetPadding + 24.dp),
    ) {
        item(key = "home_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (hasPermission && totalTracksCount > 0) {
                        Text(
                            text = "$totalTracksCount local tracks",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (hasPermission) {
                    IconButton(
                        onClick = onRescan,
                        enabled = scanState !is ScanState.Scanning,
                        modifier = Modifier.testTag("home_rescan_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.rescan),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("home_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.nav_settings),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        item(key = "scan_banner") {
            ScanStatusBanner(scanState = scanState)
        }

        if (!hasPermission) {
            item(key = "permission_panel") {
                PermissionRequestPanel(
                    isPermanentlyDenied = isPermanentlyDenied,
                    onRequestPermission = onRequestPermission,
                    onOpenSettings = onOpenAppSettings,
                )
            }
        } else {
            // Quick access shortcuts so Artists, Folders, Favorites, Songs are always one tap away
            item(key = "quick_links") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        QuickLinkChip(Icons.Rounded.LibraryMusic, stringResource(R.string.nav_songs), onOpenSongs)
                    }
                    item {
                        QuickLinkChip(Icons.Rounded.Favorite, stringResource(R.string.nav_favorites), onOpenFavorites, iconTint = VesperFavorite)
                    }
                    item {
                        QuickLinkChip(Icons.Rounded.Person, stringResource(R.string.nav_artists), onOpenArtists)
                    }
                    item {
                        QuickLinkChip(Icons.Rounded.Folder, stringResource(R.string.nav_folders), onOpenFolders)
                    }
                }
            }

            if (totalTracksCount == 0 && scanState !is ScanState.Scanning) {
                item(key = "empty_library") {
                    EmptyStatePanel(
                        icon = Icons.Rounded.LibraryMusic,
                        title = stringResource(R.string.empty_library_title),
                        body = stringResource(R.string.empty_library_body),
                        primaryLabel = stringResource(R.string.rescan),
                        onPrimaryAction = onRescan,
                        secondaryLabel = "Excluded folders",
                        onSecondaryAction = onOpenSettings,
                    )
                }
            } else {
                orderedVisible.forEach { section ->
                    when (section) {
                        HomeSection.CONTINUE_LISTENING -> if (content.continueListening.isNotEmpty()) {
                            item(key = "sec_continue") {
                                TrackRailSection(
                                    title = stringResource(R.string.section_continue_listening),
                                    tracks = content.continueListening,
                                    onSeeAll = null,
                                    onPlay = { idx -> onPlayTracks(content.continueListening, idx) },
                                )
                            }
                        }
                        HomeSection.RECENTLY_PLAYED -> if (content.recentlyPlayed.isNotEmpty()) {
                            item(key = "sec_recent_played") {
                                TrackRailSection(
                                    title = stringResource(R.string.section_recently_played),
                                    tracks = content.recentlyPlayed,
                                    onSeeAll = onOpenSongs,
                                    onPlay = { idx -> onPlayTracks(content.recentlyPlayed, idx) },
                                )
                            }
                        }
                        HomeSection.RECENTLY_ADDED -> if (content.recentlyAdded.isNotEmpty()) {
                            item(key = "sec_recent_added") {
                                TrackRailSection(
                                    title = stringResource(R.string.section_recently_added),
                                    tracks = content.recentlyAdded,
                                    onSeeAll = onOpenSongs,
                                    onPlay = { idx -> onPlayTracks(content.recentlyAdded, idx) },
                                )
                            }
                        }
                        HomeSection.MOST_PLAYED -> if (content.mostPlayed.isNotEmpty()) {
                            item(key = "sec_most_played") {
                                TrackRailSection(
                                    title = stringResource(R.string.section_most_played),
                                    tracks = content.mostPlayed,
                                    onSeeAll = onOpenSongs,
                                    onPlay = { idx -> onPlayTracks(content.mostPlayed, idx) },
                                )
                            }
                        }
                        HomeSection.FAVORITES -> if (content.favorites.isNotEmpty()) {
                            item(key = "sec_favorites") {
                                TrackRailSection(
                                    title = stringResource(R.string.section_favorites),
                                    tracks = content.favorites,
                                    onSeeAll = onOpenFavorites,
                                    onPlay = { idx -> onPlayTracks(content.favorites, idx) },
                                )
                            }
                        }
                        HomeSection.PLAYLISTS -> if (content.playlists.isNotEmpty()) {
                            item(key = "sec_playlists") {
                                SectionHeader(
                                    title = stringResource(R.string.section_playlists),
                                    onSeeAll = onOpenPlaylists,
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(content.playlists, key = { it.id }) { pl ->
                                        RailCard(
                                            title = pl.name,
                                            subtitle = "${pl.trackCount} tracks",
                                            artworkUri = pl.artworkUri,
                                            kind = PlaceholderKind.ALBUM,
                                            onClick = { onOpenPlaylist(pl) },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                            }
                        }
                        HomeSection.ALBUMS -> if (content.albums.isNotEmpty()) {
                            item(key = "sec_albums") {
                                SectionHeader(
                                    title = stringResource(R.string.section_albums),
                                    onSeeAll = onOpenAlbums,
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(content.albums, key = { it.key }) { album ->
                                        RailCard(
                                            title = album.title,
                                            subtitle = album.artist,
                                            artworkUri = album.artworkUri,
                                            kind = PlaceholderKind.ALBUM,
                                            onClick = { onOpenAlbum(album) },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                            }
                        }
                        HomeSection.ARTISTS -> if (content.artists.isNotEmpty()) {
                            item(key = "sec_artists") {
                                SectionHeader(
                                    title = stringResource(R.string.section_artists),
                                    onSeeAll = onOpenArtists,
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(content.artists, key = { it.key }) { artist ->
                                        RailCard(
                                            title = artist.name,
                                            subtitle = "${artist.trackCount} tracks",
                                            artworkUri = artist.artworkUri,
                                            kind = PlaceholderKind.ARTIST,
                                            onClick = { onOpenArtist(artist) },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                            }
                        }
                        HomeSection.FOLDERS -> if (content.folders.isNotEmpty()) {
                            item(key = "sec_folders") {
                                SectionHeader(
                                    title = stringResource(R.string.section_folders),
                                    onSeeAll = onOpenFolders,
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(content.folders, key = { it.folderKey }) { folder ->
                                        RailCard(
                                            title = folder.displayName,
                                            subtitle = "${folder.trackCount} tracks",
                                            artworkUri = folder.artworkUri,
                                            kind = PlaceholderKind.FOLDER,
                                            onClick = { onOpenFolder(folder) },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickLinkChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    iconTint: androidx.compose.ui.graphics.Color? = null,
) {
    val tokens = VesperTheme.tokens
    GlassPanel(
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint ?: tokens.accent,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    onSeeAll: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (onSeeAll != null) {
            TextButton(onClick = onSeeAll) {
                Text(stringResource(R.string.see_all), color = VesperTheme.tokens.accent)
            }
        }
    }
}

@Composable
private fun TrackRailSection(
    title: String,
    tracks: List<Track>,
    onSeeAll: (() -> Unit)?,
    onPlay: (Int) -> Unit,
) {
    SectionHeader(title = title, onSeeAll = onSeeAll)
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(tracks, key = { _, t -> "${title}_${t.id}" }) { index, track ->
            RailCard(
                title = track.title,
                subtitle = track.artist,
                artworkUri = track.artworkUri,
                kind = PlaceholderKind.TRACK,
                onClick = { onPlay(index) },
            )
        }
    }
    Spacer(Modifier.height(14.dp))
}

@Composable
private fun RailCard(
    title: String,
    subtitle: String,
    artworkUri: String?,
    kind: PlaceholderKind,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(136.dp)
            .clip(RoundedCornerShape(VesperTheme.tokens.cardCorner))
            .clickable(onClick = onClick),
    ) {
        ArtworkImage(
            artworkUri = artworkUri,
            contentDescription = title,
            bucket = ArtworkBucket.CARD,
            placeholderKind = kind,
            monogramLabel = title,
            modifier = Modifier.size(136.dp),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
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
}
