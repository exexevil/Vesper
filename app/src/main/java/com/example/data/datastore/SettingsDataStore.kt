package com.example.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AccentPreset
import com.example.domain.model.AppSettings
import com.example.domain.model.DensityOption
import com.example.domain.model.HomeSection
import com.example.domain.model.MiniPlayerStyle
import com.example.domain.model.NavBarStyle
import com.example.domain.model.NavIndicatorStyle
import com.example.domain.model.NavTab
import com.example.domain.model.PlayerBackgroundStyle
import com.example.domain.model.PlayerPreset
import com.example.domain.model.ProgressStyle
import com.example.domain.model.RepeatModeSetting
import com.example.domain.model.SavedSession
import com.example.domain.model.SecondaryControl
import com.example.domain.model.SortField
import com.example.domain.model.SurfaceStyle
import com.example.domain.model.TextScaleOption
import com.example.domain.model.ThumbnailSize
import com.example.domain.model.TransportStyle
import com.example.domain.model.ViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.vesperDataStore: DataStore<Preferences> by preferencesDataStore(name = "vesper_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val GLASS_INTENSITY = floatPreferencesKey("glass_intensity")
        val SURFACE_STYLE = stringPreferencesKey("surface_style")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val DYNAMIC_ARTWORK_COLORS = booleanPreferencesKey("dynamic_artwork_colors")
        val CARD_CORNER_DP = intPreferencesKey("card_corner_dp")
        val ARTWORK_CORNER_DP = intPreferencesKey("artwork_corner_dp")
        val TEXT_SCALE = stringPreferencesKey("text_scale")
        val DENSITY = stringPreferencesKey("density")

        val HOME_SECTION_ORDER = stringPreferencesKey("home_section_order")
        val VISIBLE_HOME_SECTIONS = stringPreferencesKey("visible_home_sections")
        val DEFAULT_VIEW_MODE = stringPreferencesKey("default_view_mode")
        val SONGS_VIEW_MODE = stringPreferencesKey("songs_view_mode")
        val ALBUMS_VIEW_MODE = stringPreferencesKey("albums_view_mode")
        val PLAYLISTS_VIEW_MODE = stringPreferencesKey("playlists_view_mode")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val THUMBNAIL_SIZE = stringPreferencesKey("thumbnail_size")

        val PLAYER_PRESET = stringPreferencesKey("player_preset")
        val PLAYER_ARTWORK_SCALE = floatPreferencesKey("player_artwork_scale")
        val PLAYER_SECONDARY_CONTROLS = stringPreferencesKey("player_secondary_controls")
        val PROGRESS_STYLE = stringPreferencesKey("progress_style")
        val TRANSPORT_STYLE = stringPreferencesKey("transport_style")
        val PLAYER_GRADIENT_ANIMATION = booleanPreferencesKey("player_gradient_animation")
        val PLAYER_AMBIENT_TINT = booleanPreferencesKey("player_ambient_tint")
        val PLAYER_BACKGROUND_STYLE = stringPreferencesKey("player_background_style")

        val MINI_PLAYER_STYLE = stringPreferencesKey("mini_player_style")
        val MINI_PLAYER_TRANSLUCENCY = floatPreferencesKey("mini_player_translucency")
        val MINI_PLAYER_SHOW_NEXT = booleanPreferencesKey("mini_player_show_next")
        val MINI_PLAYER_SHOW_PROGRESS = booleanPreferencesKey("mini_player_show_progress")
        val MINI_PLAYER_GRADIENT_MOTION = booleanPreferencesKey("mini_player_gradient_motion")
        val MINI_PLAYER_COMPACT_HEIGHT = booleanPreferencesKey("mini_player_compact_height")

        val NAV_TABS_ORDER = stringPreferencesKey("nav_tabs_order")
        val VISIBLE_NAV_TABS = stringPreferencesKey("visible_nav_tabs")
        val NAV_SHOW_LABELS = booleanPreferencesKey("nav_show_labels")
        val NAV_BAR_STYLE = stringPreferencesKey("nav_bar_style")
        val NAV_INDICATOR_STYLE = stringPreferencesKey("nav_indicator_style")
        val NAV_TRANSLUCENCY = floatPreferencesKey("nav_translucency")

        val DEFAULT_SHUFFLE = booleanPreferencesKey("default_shuffle")
        val DEFAULT_REPEAT = stringPreferencesKey("default_repeat")
        val RESUME_ON_LAUNCH = booleanPreferencesKey("resume_on_launch")
        val RESUME_AFTER_INTERRUPTION = booleanPreferencesKey("resume_after_interruption")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val PAUSE_ON_DISCONNECT = booleanPreferencesKey("pause_on_disconnect")

        val MIN_DURATION_SECONDS = intPreferencesKey("min_duration_seconds")
        val DEFAULT_SORT_FIELD = stringPreferencesKey("default_sort_field")
        val DEFAULT_SORT_ASCENDING = booleanPreferencesKey("default_sort_ascending")

        val REDUCE_ANIMATIONS = booleanPreferencesKey("reduce_animations")
        val DISABLE_AMBIENT_EFFECTS = booleanPreferencesKey("disable_ambient_effects")
        val LIGHTWEIGHT_ARTWORK = booleanPreferencesKey("lightweight_artwork")

        val PERMISSION_EXPLANATION_DISMISSED = booleanPreferencesKey("permission_explanation_dismissed")
        val HAS_COMPLETED_INITIAL_SCAN = booleanPreferencesKey("has_completed_initial_scan")

        // Saved playback session
        val SESSION_QUEUE_IDS = stringPreferencesKey("session_queue_ids")
        val SESSION_CURRENT_INDEX = intPreferencesKey("session_current_index")
        val SESSION_POSITION_MS = longPreferencesKey("session_position_ms")
        val SESSION_SHUFFLE = booleanPreferencesKey("session_shuffle")
        val SESSION_REPEAT = stringPreferencesKey("session_repeat")
        val SESSION_SPEED = floatPreferencesKey("session_speed")
        val SESSION_WAS_PLAYING = booleanPreferencesKey("session_was_playing")
    }

    val settingsFlow: Flow<AppSettings> = context.vesperDataStore.data.map { prefs ->
        val defaults = AppSettings()
        AppSettings(
            glassIntensity = prefs[Keys.GLASS_INTENSITY] ?: defaults.glassIntensity,
            surfaceStyle = enumOrDefault(prefs[Keys.SURFACE_STYLE], defaults.surfaceStyle),
            accentPreset = enumOrDefault(prefs[Keys.ACCENT_PRESET], defaults.accentPreset),
            dynamicArtworkColors = prefs[Keys.DYNAMIC_ARTWORK_COLORS] ?: defaults.dynamicArtworkColors,
            cardCornerRadiusDp = prefs[Keys.CARD_CORNER_DP] ?: defaults.cardCornerRadiusDp,
            artworkCornerRadiusDp = prefs[Keys.ARTWORK_CORNER_DP] ?: defaults.artworkCornerRadiusDp,
            textScale = enumOrDefault(prefs[Keys.TEXT_SCALE], defaults.textScale),
            density = enumOrDefault(prefs[Keys.DENSITY], defaults.density),

            homeSectionOrder = decodeEnumList(prefs[Keys.HOME_SECTION_ORDER], HomeSection.entries)
                .ifEmpty { defaults.homeSectionOrder }
                .let { saved -> saved + HomeSection.entries.filterNot { it in saved } },
            visibleHomeSections = decodeEnumList(prefs[Keys.VISIBLE_HOME_SECTIONS], HomeSection.entries)
                .takeIf { prefs[Keys.VISIBLE_HOME_SECTIONS] != null }?.toSet()
                ?: defaults.visibleHomeSections,
            defaultViewMode = enumOrDefault(prefs[Keys.DEFAULT_VIEW_MODE], defaults.defaultViewMode),
            songsViewMode = enumOrDefault(prefs[Keys.SONGS_VIEW_MODE], defaults.songsViewMode),
            albumsViewMode = enumOrDefault(prefs[Keys.ALBUMS_VIEW_MODE], defaults.albumsViewMode),
            playlistsViewMode = enumOrDefault(prefs[Keys.PLAYLISTS_VIEW_MODE], defaults.playlistsViewMode),
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: defaults.gridColumns).coerceIn(2, 4),
            thumbnailSize = enumOrDefault(prefs[Keys.THUMBNAIL_SIZE], defaults.thumbnailSize),

            playerPreset = enumOrDefault(prefs[Keys.PLAYER_PRESET], defaults.playerPreset),
            playerArtworkScale = (prefs[Keys.PLAYER_ARTWORK_SCALE] ?: defaults.playerArtworkScale).coerceIn(0.75f, 1.15f),
            visibleSecondaryControls = decodeEnumList(prefs[Keys.PLAYER_SECONDARY_CONTROLS], SecondaryControl.entries)
                .takeIf { prefs[Keys.PLAYER_SECONDARY_CONTROLS] != null }?.toSet()
                ?: defaults.visibleSecondaryControls,
            progressStyle = enumOrDefault(prefs[Keys.PROGRESS_STYLE], defaults.progressStyle),
            transportStyle = enumOrDefault(prefs[Keys.TRANSPORT_STYLE], defaults.transportStyle),
            playerGradientAnimation = prefs[Keys.PLAYER_GRADIENT_ANIMATION] ?: defaults.playerGradientAnimation,
            playerAmbientTint = prefs[Keys.PLAYER_AMBIENT_TINT] ?: defaults.playerAmbientTint,
            playerBackgroundStyle = enumOrDefault(prefs[Keys.PLAYER_BACKGROUND_STYLE], defaults.playerBackgroundStyle),

            miniPlayerStyle = enumOrDefault(prefs[Keys.MINI_PLAYER_STYLE], defaults.miniPlayerStyle),
            miniPlayerTranslucency = prefs[Keys.MINI_PLAYER_TRANSLUCENCY] ?: defaults.miniPlayerTranslucency,
            miniPlayerShowNext = prefs[Keys.MINI_PLAYER_SHOW_NEXT] ?: defaults.miniPlayerShowNext,
            miniPlayerShowProgress = prefs[Keys.MINI_PLAYER_SHOW_PROGRESS] ?: defaults.miniPlayerShowProgress,
            miniPlayerGradientMotion = prefs[Keys.MINI_PLAYER_GRADIENT_MOTION] ?: defaults.miniPlayerGradientMotion,
            miniPlayerCompactHeight = prefs[Keys.MINI_PLAYER_COMPACT_HEIGHT] ?: defaults.miniPlayerCompactHeight,

            navTabsOrder = decodeEnumList(prefs[Keys.NAV_TABS_ORDER], NavTab.entries)
                .ifEmpty { defaults.navTabsOrder }
                .let { saved -> saved + NavTab.entries.filterNot { it in saved } },
            visibleNavTabs = decodeEnumList(prefs[Keys.VISIBLE_NAV_TABS], NavTab.entries)
                .takeIf { prefs[Keys.VISIBLE_NAV_TABS] != null }
                ?.take(5)
                ?.ifEmpty { listOf(NavTab.HOME) }
                ?: defaults.visibleNavTabs,
            navShowLabels = prefs[Keys.NAV_SHOW_LABELS] ?: defaults.navShowLabels,
            navBarStyle = enumOrDefault(prefs[Keys.NAV_BAR_STYLE], defaults.navBarStyle),
            navIndicatorStyle = enumOrDefault(prefs[Keys.NAV_INDICATOR_STYLE], defaults.navIndicatorStyle),
            navTranslucency = prefs[Keys.NAV_TRANSLUCENCY] ?: defaults.navTranslucency,

            defaultShuffle = prefs[Keys.DEFAULT_SHUFFLE] ?: defaults.defaultShuffle,
            defaultRepeat = enumOrDefault(prefs[Keys.DEFAULT_REPEAT], defaults.defaultRepeat),
            resumeOnLaunch = prefs[Keys.RESUME_ON_LAUNCH] ?: defaults.resumeOnLaunch,
            resumeAfterInterruption = prefs[Keys.RESUME_AFTER_INTERRUPTION] ?: defaults.resumeAfterInterruption,
            defaultSpeed = prefs[Keys.DEFAULT_SPEED] ?: defaults.defaultSpeed,
            pauseOnDisconnect = prefs[Keys.PAUSE_ON_DISCONNECT] ?: defaults.pauseOnDisconnect,

            minDurationSeconds = prefs[Keys.MIN_DURATION_SECONDS] ?: defaults.minDurationSeconds,
            defaultSortField = enumOrDefault(prefs[Keys.DEFAULT_SORT_FIELD], defaults.defaultSortField),
            defaultSortAscending = prefs[Keys.DEFAULT_SORT_ASCENDING] ?: defaults.defaultSortAscending,

            reduceAnimations = prefs[Keys.REDUCE_ANIMATIONS] ?: defaults.reduceAnimations,
            disableAmbientEffects = prefs[Keys.DISABLE_AMBIENT_EFFECTS] ?: defaults.disableAmbientEffects,
            lightweightArtwork = prefs[Keys.LIGHTWEIGHT_ARTWORK] ?: defaults.lightweightArtwork,

            permissionExplanationDismissed = prefs[Keys.PERMISSION_EXPLANATION_DISMISSED] ?: false,
        )
    }

    suspend fun hasCompletedInitialScan(): Boolean {
        return context.vesperDataStore.data.first()[Keys.HAS_COMPLETED_INITIAL_SCAN] ?: false
    }

    suspend fun setInitialScanCompleted(done: Boolean) {
        context.vesperDataStore.edit { it[Keys.HAS_COMPLETED_INITIAL_SCAN] = done }
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        val current = settingsFlow.first()
        val updated = transform(current)
        context.vesperDataStore.edit { prefs ->
            prefs[Keys.GLASS_INTENSITY] = updated.glassIntensity.coerceIn(0.25f, 1.0f)
            prefs[Keys.SURFACE_STYLE] = updated.surfaceStyle.name
            prefs[Keys.ACCENT_PRESET] = updated.accentPreset.name
            prefs[Keys.DYNAMIC_ARTWORK_COLORS] = updated.dynamicArtworkColors
            prefs[Keys.CARD_CORNER_DP] = updated.cardCornerRadiusDp.coerceIn(6, 28)
            prefs[Keys.ARTWORK_CORNER_DP] = updated.artworkCornerRadiusDp.coerceIn(4, 24)
            prefs[Keys.TEXT_SCALE] = updated.textScale.name
            prefs[Keys.DENSITY] = updated.density.name

            prefs[Keys.HOME_SECTION_ORDER] = updated.homeSectionOrder.joinToString(",") { it.name }
            prefs[Keys.VISIBLE_HOME_SECTIONS] = updated.visibleHomeSections.joinToString(",") { it.name }
            prefs[Keys.DEFAULT_VIEW_MODE] = updated.defaultViewMode.name
            prefs[Keys.SONGS_VIEW_MODE] = updated.songsViewMode.name
            prefs[Keys.ALBUMS_VIEW_MODE] = updated.albumsViewMode.name
            prefs[Keys.PLAYLISTS_VIEW_MODE] = updated.playlistsViewMode.name
            prefs[Keys.GRID_COLUMNS] = updated.gridColumns.coerceIn(2, 4)
            prefs[Keys.THUMBNAIL_SIZE] = updated.thumbnailSize.name

            prefs[Keys.PLAYER_PRESET] = updated.playerPreset.name
            prefs[Keys.PLAYER_ARTWORK_SCALE] = updated.playerArtworkScale.coerceIn(0.75f, 1.15f)
            prefs[Keys.PLAYER_SECONDARY_CONTROLS] = updated.visibleSecondaryControls.joinToString(",") { it.name }
            prefs[Keys.PROGRESS_STYLE] = updated.progressStyle.name
            prefs[Keys.TRANSPORT_STYLE] = updated.transportStyle.name
            prefs[Keys.PLAYER_GRADIENT_ANIMATION] = updated.playerGradientAnimation
            prefs[Keys.PLAYER_AMBIENT_TINT] = updated.playerAmbientTint
            prefs[Keys.PLAYER_BACKGROUND_STYLE] = updated.playerBackgroundStyle.name

            prefs[Keys.MINI_PLAYER_STYLE] = updated.miniPlayerStyle.name
            prefs[Keys.MINI_PLAYER_TRANSLUCENCY] = updated.miniPlayerTranslucency.coerceIn(0.25f, 1.0f)
            prefs[Keys.MINI_PLAYER_SHOW_NEXT] = updated.miniPlayerShowNext
            prefs[Keys.MINI_PLAYER_SHOW_PROGRESS] = updated.miniPlayerShowProgress
            prefs[Keys.MINI_PLAYER_GRADIENT_MOTION] = updated.miniPlayerGradientMotion
            prefs[Keys.MINI_PLAYER_COMPACT_HEIGHT] = updated.miniPlayerCompactHeight

            prefs[Keys.NAV_TABS_ORDER] = updated.navTabsOrder.joinToString(",") { it.name }
            prefs[Keys.VISIBLE_NAV_TABS] = updated.visibleNavTabs.take(5).ifEmpty { listOf(NavTab.HOME) }.joinToString(",") { it.name }
            prefs[Keys.NAV_SHOW_LABELS] = updated.navShowLabels
            prefs[Keys.NAV_BAR_STYLE] = updated.navBarStyle.name
            prefs[Keys.NAV_INDICATOR_STYLE] = updated.navIndicatorStyle.name
            prefs[Keys.NAV_TRANSLUCENCY] = updated.navTranslucency.coerceIn(0.3f, 1.0f)

            prefs[Keys.DEFAULT_SHUFFLE] = updated.defaultShuffle
            prefs[Keys.DEFAULT_REPEAT] = updated.defaultRepeat.name
            prefs[Keys.RESUME_ON_LAUNCH] = updated.resumeOnLaunch
            prefs[Keys.RESUME_AFTER_INTERRUPTION] = updated.resumeAfterInterruption
            prefs[Keys.DEFAULT_SPEED] = updated.defaultSpeed
            prefs[Keys.PAUSE_ON_DISCONNECT] = updated.pauseOnDisconnect

            prefs[Keys.MIN_DURATION_SECONDS] = updated.minDurationSeconds.coerceAtLeast(0)
            prefs[Keys.DEFAULT_SORT_FIELD] = updated.defaultSortField.name
            prefs[Keys.DEFAULT_SORT_ASCENDING] = updated.defaultSortAscending

            prefs[Keys.REDUCE_ANIMATIONS] = updated.reduceAnimations
            prefs[Keys.DISABLE_AMBIENT_EFFECTS] = updated.disableAmbientEffects
            prefs[Keys.LIGHTWEIGHT_ARTWORK] = updated.lightweightArtwork

            prefs[Keys.PERMISSION_EXPLANATION_DISMISSED] = updated.permissionExplanationDismissed
        }
    }

    suspend fun loadSavedSession(): SavedSession {
        val prefs = context.vesperDataStore.data.first()
        val rawQueue = prefs[Keys.SESSION_QUEUE_IDS].orEmpty()
        val queueIds = if (rawQueue.isBlank()) emptyList() else rawQueue.split(",").filter { it.isNotBlank() }
        return SavedSession(
            queueIds = queueIds,
            currentIndex = prefs[Keys.SESSION_CURRENT_INDEX] ?: 0,
            positionMs = prefs[Keys.SESSION_POSITION_MS] ?: 0L,
            shuffleEnabled = prefs[Keys.SESSION_SHUFFLE] ?: false,
            repeatMode = enumOrDefault(prefs[Keys.SESSION_REPEAT], RepeatModeSetting.OFF),
            speed = prefs[Keys.SESSION_SPEED] ?: 1.0f,
            wasPlaying = prefs[Keys.SESSION_WAS_PLAYING] ?: false,
        )
    }

    suspend fun saveSession(session: SavedSession) {
        context.vesperDataStore.edit { prefs ->
            prefs[Keys.SESSION_QUEUE_IDS] = session.queueIds.joinToString(",")
            prefs[Keys.SESSION_CURRENT_INDEX] = session.currentIndex
            prefs[Keys.SESSION_POSITION_MS] = session.positionMs
            prefs[Keys.SESSION_SHUFFLE] = session.shuffleEnabled
            prefs[Keys.SESSION_REPEAT] = session.repeatMode.name
            prefs[Keys.SESSION_SPEED] = session.speed
            prefs[Keys.SESSION_WAS_PLAYING] = session.wasPlaying
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(value: String?, default: T): T {
        if (value.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(value) }.getOrDefault(default)
    }

    private fun <T : Enum<T>> decodeEnumList(raw: String?, entries: List<T>): List<T> {
        if (raw.isNullOrBlank()) return emptyList()
        val lookup = entries.associateBy { it.name }
        return raw.split(",").mapNotNull { lookup[it] }
    }
}
