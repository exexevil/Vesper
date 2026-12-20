package com.example.ui.navigation

import android.net.Uri

object VesperRoutes {
    const val HOME = "home"
    const val SONGS = "songs"
    const val ALBUMS = "albums"
    const val ALBUM_DETAIL = "album_detail/{albumKey}"
    const val ARTISTS = "artists"
    const val ARTIST_DETAIL = "artist_detail/{artistKey}"
    const val FOLDERS = "folders"
    const val FOLDER_DETAIL = "folder_detail/{folderKey}"
    const val PLAYLISTS = "playlists"
    const val PLAYLIST_DETAIL = "playlist_detail/{playlistId}"
    const val FAVORITES = "favorites"
    const val SEARCH = "search"
    const val SETTINGS = "settings"

    fun albumDetail(albumKey: String): String = "album_detail/${Uri.encode(albumKey)}"
    fun artistDetail(artistKey: String): String = "artist_detail/${Uri.encode(artistKey)}"
    fun folderDetail(folderKey: String): String = "folder_detail/${Uri.encode(folderKey)}"
    fun playlistDetail(playlistId: Long): String = "playlist_detail/$playlistId"
}
