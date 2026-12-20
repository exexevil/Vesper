package com.example.ui.navigation

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.domain.model.NavTab
import com.example.domain.model.Track
import com.example.domain.model.ViewMode
import com.example.ui.VesperViewModel
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.PlaceholderKind
import com.example.ui.components.TrackDetailsDialog
import com.example.ui.components.VesperBackdrop
import com.example.ui.components.VesperBottomNavBar
import com.example.ui.components.VesperMiniPlayer
import com.example.ui.home.HomeScreen
import com.example.ui.library.AlbumsScreen
import com.example.ui.library.ArtistsScreen
import com.example.ui.library.CollectionDetailScreen
import com.example.ui.library.FavoritesScreen
import com.example.ui.library.FoldersScreen
import com.example.ui.library.PlaylistDetailScreen
import com.example.ui.library.PlaylistsScreen
import com.example.ui.library.SongsScreen
import com.example.ui.player.FullPlayerScreen
import com.example.ui.player.QueueSheet
import com.example.ui.search.SearchScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.VesperAppTheme

@Composable
fun VesperApp(
    viewModel: VesperViewModel,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val dynamicPalette by viewModel.dynamicPalette.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val sortedSongs by viewModel.sortedSongs.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val excludedFolders by viewModel.excludedFolders.collectAsStateWithLifecycle()
    val hiddenTrackCount by viewModel.hiddenTrackCount.collectAsStateWithLifecycle()
    val homeContent by viewModel.homeContent.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val songsSort by viewModel.songsSort.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedTrackIds.collectAsStateWithLifecycle()
    val hasPermission by viewModel.hasAudioPermission.collectAsStateWithLifecycle()
    val permissionDeniedOnce by viewModel.permissionDeniedOnce.collectAsStateWithLifecycle()
    val cacheSizeLabel by viewModel.cacheSizeLabel.collectAsStateWithLifecycle()
    val isFullPlayerOpen by viewModel.isFullPlayerOpen.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var tracksForPlaylistSheet by remember { mutableStateOf<List<Track>?>(null) }
    var trackForDetails by remember { mutableStateOf<Track?>(null) }
    var showQueueSheet by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* Notification permission is optional; audio playback continues either way. */ }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onPermissionResult(granted)
        if (granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Refresh permission state when returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionState(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val openAppSettings = {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        )
        context.startActivity(intent)
    }

    val navigateToTab: (NavTab) -> Unit = { tab ->
        viewModel.clearSelection()
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val showBottomChrome = currentRoute != VesperRoutes.SETTINGS
    val activeTabs = settings.activeNavTabs
    val miniPlayerHeight = if (playerState.hasActiveQueue && showBottomChrome) {
        if (settings.miniPlayerCompactHeight) 70.dp else 80.dp
    } else 0.dp
    val navBarHeight = if (showBottomChrome) {
        if (settings.navShowLabels) 72.dp else 60.dp
    } else 0.dp
    val bottomInsetPadding = miniPlayerHeight + navBarHeight + 16.dp

    VesperAppTheme(
        settings = settings,
        dynamicPalette = dynamicPalette,
    ) {
        val reduceMotion = settings.reduceAnimations
        val navTransitionMs = if (reduceMotion) 0 else 200

        VesperBackdrop(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .padding(bottom = bottomInsetPadding)
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    )
                },
            ) { _ ->
                Box(modifier = Modifier.fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = VesperRoutes.HOME,
                        enterTransition = { fadeIn(tween(navTransitionMs)) },
                        exitTransition = { fadeOut(tween(navTransitionMs)) },
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.statusBars),
                    ) {
                        composable(VesperRoutes.HOME) {
                            HomeScreen(
                                content = homeContent,
                                totalTracksCount = allTracks.size,
                                hasPermission = hasPermission,
                                isPermanentlyDenied = permissionDeniedOnce,
                                scanState = scanState,
                                bottomInsetPadding = bottomInsetPadding,
                                onRequestPermission = { audioPermissionLauncher.launch(VesperViewModel.requiredAudioPermission()) },
                                onOpenAppSettings = openAppSettings,
                                onRescan = { viewModel.rescanLibrary() },
                                onOpenSettings = { navController.navigate(VesperRoutes.SETTINGS) },
                                onOpenSongs = { navigateToTab(NavTab.SONGS) },
                                onOpenAlbums = { navigateToTab(NavTab.ALBUMS) },
                                onOpenArtists = { navController.navigate(VesperRoutes.ARTISTS) },
                                onOpenFolders = { navController.navigate(VesperRoutes.FOLDERS) },
                                onOpenPlaylists = { navigateToTab(NavTab.PLAYLISTS) },
                                onOpenFavorites = { navController.navigate(VesperRoutes.FAVORITES) },
                                onOpenAlbum = { album -> navController.navigate(VesperRoutes.albumDetail(album.key)) },
                                onOpenArtist = { artist -> navController.navigate(VesperRoutes.artistDetail(artist.key)) },
                                onOpenFolder = { folder -> navController.navigate(VesperRoutes.folderDetail(folder.folderKey)) },
                                onOpenPlaylist = { pl -> navController.navigate(VesperRoutes.playlistDetail(pl.id)) },
                                onPlayTracks = { list, idx -> viewModel.playTracks(list, idx) },
                            )
                        }

                        composable(VesperRoutes.SONGS) {
                            SongsScreen(
                                tracks = sortedSongs,
                                currentMediaId = playerState.mediaId,
                                hasPermission = hasPermission,
                                isPermanentlyDenied = permissionDeniedOnce,
                                scanState = scanState,
                                sortConfig = songsSort,
                                selectedIds = selectedIds,
                                bottomInsetPadding = bottomInsetPadding,
                                onRequestPermission = { audioPermissionLauncher.launch(VesperViewModel.requiredAudioPermission()) },
                                onOpenAppSettings = openAppSettings,
                                onRescan = { viewModel.rescanLibrary() },
                                onSortUpdate = viewModel::updateSongsSort,
                                onToggleViewMode = {
                                    viewModel.updateSettings {
                                        val next = if (it.songsViewMode == ViewMode.LIST) ViewMode.CARDS else ViewMode.LIST
                                        it.copy(songsViewMode = next)
                                    }
                                },
                                onPlayContext = { list, idx, shuffle -> viewModel.playTracks(list, idx, shuffle) },
                                onToggleSelection = viewModel::toggleSelection,
                                onClearSelection = viewModel::clearSelection,
                                onAddSelectedToQueue = {
                                    val chosen = sortedSongs.filter { it.id in selectedIds }
                                    viewModel.addToQueue(chosen)
                                    viewModel.clearSelection()
                                },
                                onAddSelectedToPlaylist = {
                                    tracksForPlaylistSheet = sortedSongs.filter { it.id in selectedIds }
                                },
                                onFavoriteSelected = {
                                    viewModel.setFavoriteForTracks(selectedIds, true)
                                },
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = { viewModel.addToQueue(listOf(it)) },
                                onAddToPlaylist = { tracksForPlaylistSheet = listOf(it) },
                                onToggleFavorite = { viewModel.toggleFavorite(it.id) },
                                onGoToAlbum = { track ->
                                    navController.navigate(VesperRoutes.albumDetail("${track.albumId}::${track.album.lowercase()}"))
                                },
                                onGoToArtist = { track ->
                                    navController.navigate(VesperRoutes.artistDetail(track.artist.lowercase()))
                                },
                                onDetails = { trackForDetails = it },
                                onHide = { viewModel.hideTrack(it.id) },
                            )
                        }

                        composable(VesperRoutes.ALBUMS) {
                            AlbumsScreen(
                                albums = albums,
                                bottomInsetPadding = bottomInsetPadding,
                                onToggleViewMode = {
                                    viewModel.updateSettings {
                                        val next = if (it.albumsViewMode == ViewMode.LIST) ViewMode.CARDS else ViewMode.LIST
                                        it.copy(albumsViewMode = next)
                                    }
                                },
                                onOpenAlbum = { album -> navController.navigate(VesperRoutes.albumDetail(album.key)) },
                            )
                        }

                        composable(
                            route = VesperRoutes.ALBUM_DETAIL,
                            arguments = listOf(navArgument("albumKey") { type = NavType.StringType }),
                        ) { entry ->
                            val rawKey = entry.arguments?.getString("albumKey").orEmpty()
                            val albumKey = Uri.decode(rawKey)
                            val album = albums.firstOrNull { it.key == albumKey }
                            val tracks = remember(allTracks, albumKey) {
                                allTracks.filter { "${it.albumId}::${it.album.lowercase()}" == albumKey }
                                    .sortedWith(compareBy({ it.trackNumber }, { it.title.lowercase() }))
                            }
                            CollectionDetailScreen(
                                title = album?.title ?: "Album",
                                subtitle = album?.artist ?: "Unknown artist",
                                artworkUri = album?.artworkUri,
                                placeholderKind = PlaceholderKind.ALBUM,
                                tracks = tracks,
                                currentMediaId = playerState.mediaId,
                                bottomInsetPadding = bottomInsetPadding,
                                onBack = { navController.popBackStack() },
                                onPlayTracks = { list, idx, shuffle -> viewModel.playTracks(list, idx, shuffle) },
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = { viewModel.addToQueue(listOf(it)) },
                                onAddToPlaylist = { tracksForPlaylistSheet = listOf(it) },
                                onToggleFavorite = { viewModel.toggleFavorite(it.id) },
                                onGoToAlbum = {},
                                onGoToArtist = { track -> navController.navigate(VesperRoutes.artistDetail(track.artist.lowercase())) },
                                onDetails = { trackForDetails = it },
                            )
                        }

                        composable(VesperRoutes.ARTISTS) {
                            ArtistsScreen(
                                artists = artists,
                                bottomInsetPadding = bottomInsetPadding,
                                onOpenArtist = { artist -> navController.navigate(VesperRoutes.artistDetail(artist.key)) },
                            )
                        }

                        composable(
                            route = VesperRoutes.ARTIST_DETAIL,
                            arguments = listOf(navArgument("artistKey") { type = NavType.StringType }),
                        ) { entry ->
                            val artistKey = Uri.decode(entry.arguments?.getString("artistKey").orEmpty())
                            val artist = artists.firstOrNull { it.key == artistKey }
                            val tracks = remember(allTracks, artistKey) {
                                allTracks.filter { it.artist.lowercase() == artistKey }
                                    .sortedWith(compareBy({ it.album.lowercase() }, { it.trackNumber }, { it.title.lowercase() }))
                            }
                            CollectionDetailScreen(
                                title = artist?.name ?: "Artist",
                                subtitle = "${artist?.albumCount ?: 0} albums",
                                artworkUri = artist?.artworkUri,
                                placeholderKind = PlaceholderKind.ARTIST,
                                tracks = tracks,
                                currentMediaId = playerState.mediaId,
                                bottomInsetPadding = bottomInsetPadding,
                                onBack = { navController.popBackStack() },
                                onPlayTracks = { list, idx, shuffle -> viewModel.playTracks(list, idx, shuffle) },
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = { viewModel.addToQueue(listOf(it)) },
                                onAddToPlaylist = { tracksForPlaylistSheet = listOf(it) },
                                onToggleFavorite = { viewModel.toggleFavorite(it.id) },
                                onGoToAlbum = { track -> navController.navigate(VesperRoutes.albumDetail("${track.albumId}::${track.album.lowercase()}")) },
                                onGoToArtist = {},
                                onDetails = { trackForDetails = it },
                            )
                        }

                        composable(VesperRoutes.FOLDERS) {
                            FoldersScreen(
                                folders = folders,
                                bottomInsetPadding = bottomInsetPadding,
                                onOpenFolder = { f -> navController.navigate(VesperRoutes.folderDetail(f.folderKey)) },
                                onExcludeFolder = { f -> viewModel.excludeFolder(f.folderKey, f.displayName) },
                            )
                        }

                        composable(
                            route = VesperRoutes.FOLDER_DETAIL,
                            arguments = listOf(navArgument("folderKey") { type = NavType.StringType }),
                        ) { entry ->
                            val folderKey = Uri.decode(entry.arguments?.getString("folderKey").orEmpty())
                            val folder = folders.firstOrNull { it.folderKey == folderKey }
                            val tracks = remember(allTracks, folderKey) {
                                allTracks.filter { it.folderKey == folderKey }
                                    .sortedBy { it.title.lowercase() }
                            }
                            CollectionDetailScreen(
                                title = folder?.displayName ?: "Folder",
                                subtitle = folderKey,
                                artworkUri = folder?.artworkUri,
                                placeholderKind = PlaceholderKind.FOLDER,
                                tracks = tracks,
                                currentMediaId = playerState.mediaId,
                                bottomInsetPadding = bottomInsetPadding,
                                onBack = { navController.popBackStack() },
                                onPlayTracks = { list, idx, shuffle -> viewModel.playTracks(list, idx, shuffle) },
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = { viewModel.addToQueue(listOf(it)) },
                                onAddToPlaylist = { tracksForPlaylistSheet = listOf(it) },
                                onToggleFavorite = { viewModel.toggleFavorite(it.id) },
                                onGoToAlbum = { track -> navController.navigate(VesperRoutes.albumDetail("${track.albumId}::${track.album.lowercase()}")) },
                                onGoToArtist = { track -> navController.navigate(VesperRoutes.artistDetail(track.artist.lowercase())) },
                                onDetails = { trackForDetails = it },
                            )
                        }

                        composable(VesperRoutes.PLAYLISTS) {
                            PlaylistsScreen(
                                playlists = playlists,
                                favoritesCount = favorites.size,
                                bottomInsetPadding = bottomInsetPadding,
                                onToggleViewMode = {
                                    viewModel.updateSettings {
                                        val next = if (it.playlistsViewMode == ViewMode.LIST) ViewMode.CARDS else ViewMode.LIST
                                        it.copy(playlistsViewMode = next)
                                    }
                                },
                                onOpenFavorites = { navController.navigate(VesperRoutes.FAVORITES) },
                                onOpenPlaylist = { pl -> navController.navigate(VesperRoutes.playlistDetail(pl.id)) },
                                onCreatePlaylist = { name -> viewModel.createPlaylist(name) },
                            )
                        }

                        composable(
                            route = VesperRoutes.PLAYLIST_DETAIL,
                            arguments = listOf(navArgument("playlistId") { type = NavType.LongType }),
                        ) { entry ->
                            val playlistId = entry.arguments?.getLong("playlistId") ?: return@composable
                            val playlist = playlists.firstOrNull { it.id == playlistId } ?: return@composable
                            val plTracks by remember(playlistId) {
                                viewModel.observePlaylistTracks(playlistId)
                            }.collectAsStateWithLifecycle(initialValue = emptyList())

                            PlaylistDetailScreen(
                                playlist = playlist,
                                tracks = plTracks,
                                currentMediaId = playerState.mediaId,
                                bottomInsetPadding = bottomInsetPadding,
                                onBack = { navController.popBackStack() },
                                onRename = { name -> viewModel.renamePlaylist(playlistId, name) },
                                onDelete = { viewModel.deletePlaylist(playlistId) },
                                onReplaceOrder = { ordered -> viewModel.replacePlaylistOrder(playlistId, ordered) },
                                onPlayTracks = { list, idx, shuffle -> viewModel.playTracks(list, idx, shuffle) },
                            )
                        }

                        composable(VesperRoutes.FAVORITES) {
                            FavoritesScreen(
                                tracks = favorites,
                                currentMediaId = playerState.mediaId,
                                bottomInsetPadding = bottomInsetPadding,
                                onBack = { navController.popBackStack() },
                                onPlayTracks = { list, idx, shuffle -> viewModel.playTracks(list, idx, shuffle) },
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = { viewModel.addToQueue(listOf(it)) },
                                onAddToPlaylist = { tracksForPlaylistSheet = listOf(it) },
                                onToggleFavorite = { viewModel.toggleFavorite(it.id) },
                                onGoToAlbum = { track -> navController.navigate(VesperRoutes.albumDetail("${track.albumId}::${track.album.lowercase()}")) },
                                onGoToArtist = { track -> navController.navigate(VesperRoutes.artistDetail(track.artist.lowercase())) },
                                onDetails = { trackForDetails = it },
                            )
                        }

                        composable(VesperRoutes.SEARCH) {
                            SearchScreen(
                                query = searchQuery,
                                results = searchResults,
                                history = searchHistory,
                                currentMediaId = playerState.mediaId,
                                bottomInsetPadding = bottomInsetPadding,
                                onQueryChange = viewModel::updateSearchQuery,
                                onCommitQuery = viewModel::commitSearchQuery,
                                onClearHistory = viewModel::clearSearchHistory,
                                onPlayTracks = { list, idx -> viewModel.playTracks(list, idx) },
                                onOpenAlbum = { album -> navController.navigate(VesperRoutes.albumDetail(album.key)) },
                                onOpenArtist = { artist -> navController.navigate(VesperRoutes.artistDetail(artist.key)) },
                                onOpenFolder = { folder -> navController.navigate(VesperRoutes.folderDetail(folder.folderKey)) },
                                onOpenPlaylist = { pl -> navController.navigate(VesperRoutes.playlistDetail(pl.id)) },
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = { viewModel.addToQueue(listOf(it)) },
                                onAddToPlaylist = { tracksForPlaylistSheet = listOf(it) },
                                onToggleFavorite = { viewModel.toggleFavorite(it.id) },
                                onGoToAlbum = { track -> navController.navigate(VesperRoutes.albumDetail("${track.albumId}::${track.album.lowercase()}")) },
                                onGoToArtist = { track -> navController.navigate(VesperRoutes.artistDetail(track.artist.lowercase())) },
                                onDetails = { trackForDetails = it },
                            )
                        }

                        composable(VesperRoutes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                folders = folders,
                                excludedFolders = excludedFolders,
                                hiddenTrackCount = hiddenTrackCount,
                                cacheSizeLabel = cacheSizeLabel,
                                hasPermission = hasPermission,
                                isPermanentlyDenied = permissionDeniedOnce,
                                bottomInsetPadding = 16.dp,
                                onBack = { navController.popBackStack() },
                                onUpdate = viewModel::updateSettings,
                                onRescan = { viewModel.rescanLibrary(refreshArtworkKey = false) },
                                onRefreshArtwork = { viewModel.rescanLibrary(refreshArtworkKey = true) },
                                onClearArtworkCache = viewModel::clearArtworkCache,
                                onExcludeFolder = { f -> viewModel.excludeFolder(f.folderKey, f.displayName) },
                                onIncludeFolder = viewModel::includeFolder,
                                onRestoreHiddenTracks = viewModel::restoreHiddenTracks,
                                onRequestPermission = { audioPermissionLauncher.launch(VesperViewModel.requiredAudioPermission()) },
                                onOpenAppSettings = openAppSettings,
                            )
                        }
                    }

                    // Bottom chrome: Mini-player stacked cleanly above customizable bottom navigation bar
                    if (showBottomChrome) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(),
                        ) {
                            AnimatedVisibility(
                                visible = playerState.hasActiveQueue,
                                enter = slideInVertically(tween(if (reduceMotion) 0 else 220)) { it / 2 } + fadeIn(tween(if (reduceMotion) 0 else 180)),
                                exit = slideOutVertically(tween(if (reduceMotion) 0 else 180)) { it / 2 } + fadeOut(tween(if (reduceMotion) 0 else 140)),
                            ) {
                                VesperMiniPlayer(
                                    playerState = playerState,
                                    progressFlow = viewModel.progressState,
                                    onAttachProgress = viewModel::onAttachProgress,
                                    onDetachProgress = viewModel::onDetachProgress,
                                    onExpand = viewModel::openFullPlayer,
                                    onTogglePlayPause = viewModel::togglePlayPause,
                                    onNext = viewModel::next,
                                    onDismissSession = viewModel::clearQueue,
                                )
                            }
                            VesperBottomNavBar(
                                tabs = activeTabs,
                                currentRoute = currentRoute,
                                onSelectTab = navigateToTab,
                            )
                        }
                    }
                }
            }

            // Full-screen player overlay (stops ambient animation immediately when closed/hidden)
            AnimatedVisibility(
                visible = isFullPlayerOpen && playerState.hasActiveQueue,
                enter = slideInVertically(tween(if (reduceMotion) 0 else 260)) { it } + fadeIn(tween(if (reduceMotion) 0 else 200)),
                exit = slideOutVertically(tween(if (reduceMotion) 0 else 220)) { it } + fadeOut(tween(if (reduceMotion) 0 else 180)),
            ) {
                FullPlayerScreen(
                    playerState = playerState,
                    progressFlow = viewModel.progressState,
                    onAttachProgress = viewModel::onAttachProgress,
                    onDetachProgress = viewModel::onDetachProgress,
                    onClose = viewModel::closeFullPlayer,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onNext = viewModel::next,
                    onPrevious = viewModel::previous,
                    onSeek = viewModel::seekTo,
                    onToggleShuffle = viewModel::toggleShuffle,
                    onCycleRepeat = viewModel::cycleRepeatMode,
                    onSetSpeed = viewModel::setSpeed,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onOpenQueue = { showQueueSheet = true },
                    onAddToPlaylist = { track -> tracksForPlaylistSheet = listOf(track) },
                    onGoToAlbum = { track ->
                        viewModel.closeFullPlayer()
                        navController.navigate(VesperRoutes.albumDetail("${track.albumId}::${track.album.lowercase()}"))
                    },
                    onGoToArtist = { track ->
                        viewModel.closeFullPlayer()
                        navController.navigate(VesperRoutes.artistDetail(track.artist.lowercase()))
                    },
                    onSetSleepTimer = viewModel::setSleepTimer,
                )
            }

            // Sheets & Dialogs
            if (showQueueSheet) {
                QueueSheet(
                    playerState = playerState,
                    allTracks = allTracks,
                    onJumpToIndex = viewModel::jumpToQueueIndex,
                    onMoveItem = viewModel::moveQueueItem,
                    onRemoveItem = viewModel::removeFromQueue,
                    onClearQueue = viewModel::clearQueue,
                    onSaveAsPlaylist = viewModel::saveQueueAsPlaylist,
                    onDismiss = { showQueueSheet = false },
                )
            }

            tracksForPlaylistSheet?.let { tracks ->
                AddToPlaylistSheet(
                    playlists = playlists,
                    trackCount = tracks.size,
                    onSelectPlaylist = { playlistId ->
                        viewModel.addTracksToPlaylist(playlistId, tracks.map { it.id })
                        viewModel.clearSelection()
                    },
                    onCreateNewPlaylist = { name ->
                        viewModel.createPlaylist(name, tracks.map { it.id })
                        viewModel.clearSelection()
                    },
                    onDismiss = { tracksForPlaylistSheet = null },
                )
            }

            trackForDetails?.let { track ->
                TrackDetailsDialog(track = track, onDismiss = { trackForDetails = null })
            }
        }
    }
}
