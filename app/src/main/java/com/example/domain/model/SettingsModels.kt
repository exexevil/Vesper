package com.example.domain.model

import androidx.compose.runtime.Immutable

enum class AccentPreset(val label: String, val argb: Long) {
    ICE_BLUE("Ice Blue", 0xFF8EC5FF),
    SOFT_TEAL("Mist Teal", 0xFF7FD1C8),
    WARM_SAND("Warm Sand", 0xFFE2C799),
    SLATE_LILAC("Slate Lilac", 0xFFB8B5FF),
    CORAL_ROSE("Muted Rose", 0xFFE5A4B4),
    FROM_ARTWORK("From artwork", 0xFF8EC5FF),
}

enum class SurfaceStyle(val label: String) {
    TRANSLUCENT("Translucent"),
    SOLID("Solid"),
}

enum class TextScaleOption(val label: String, val multiplier: Float) {
    COMPACT("Compact", 0.92f),
    DEFAULT("System", 1.0f),
    LARGE("Large", 1.12f),
}

enum class DensityOption(val label: String, val spacingMultiplier: Float) {
    COMPACT("Compact", 0.85f),
    COMFORTABLE("Comfortable", 1.0f),
}

enum class ViewMode(val label: String) {
    CARDS("Cards"),
    LIST("List"),
}

enum class ThumbnailSize(val label: String, val listDp: Int, val decodePx: Int) {
    SMALL("Small", 42, 128),
    MEDIUM("Medium", 48, 192),
    LARGE("Large", 56, 256),
}

enum class HomeSection(val label: String) {
    CONTINUE_LISTENING("Continue listening"),
    RECENTLY_PLAYED("Recently played"),
    RECENTLY_ADDED("Recently added"),
    MOST_PLAYED("Most played"),
    FAVORITES("Favorites"),
    PLAYLISTS("Playlists"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    FOLDERS("Folders"),
}

enum class NavTab(val label: String, val route: String) {
    HOME("Home", "home"),
    SONGS("Songs", "songs"),
    ALBUMS("Albums", "albums"),
    PLAYLISTS("Playlists", "playlists"),
    SEARCH("Search", "search"),
    ARTISTS("Artists", "artists"),
    FOLDERS("Folders", "folders"),
    FAVORITES("Favorites", "favorites"),
}

enum class NavBarStyle(val label: String) {
    SOLID("Solid tonal"),
    TRANSLUCENT("Translucent"),
    GLASS("Glass hairline"),
}

enum class NavIndicatorStyle(val label: String) {
    PILL("Pill"),
    TOP_LINE("Top line"),
    TINT("Tint only"),
}

enum class PlayerPreset(val label: String) {
    IMMERSIVE("Immersive"),
    STACKED("Stacked"),
    EDGE_TO_EDGE("Edge-to-edge"),
    COMPACT("Compact"),
}

enum class PlayerBackgroundStyle(val label: String) {
    AMBIENT("Ambient"),
    TRANSLUCENT("Translucent"),
    SOLID("Solid"),
}

enum class ProgressStyle(val label: String) {
    THIN("Thin line"),
    THICK("Thick bar"),
}

enum class TransportStyle(val label: String) {
    FILLED("Filled circles"),
    PLAIN("Plain glyphs"),
}

enum class SecondaryControl(val label: String) {
    SHUFFLE("Shuffle"),
    REPEAT("Repeat"),
    SPEED("Speed"),
    FAVORITE("Favorite"),
}

enum class MiniPlayerStyle(val label: String) {
    TRANSPARENT_GLASS("Transparent glass"),
    GRADIENT_GLASS("Gradient glass"),
    AMBIENT_ARTWORK("Ambient artwork"),
    MINIMAL("Minimal"),
}

enum class RepeatModeSetting(val label: String) {
    OFF("Off"),
    ALL("All"),
    ONE("One"),
}

@Immutable
data class AppSettings(
    // Appearance
    val glassIntensity: Float = 0.68f,
    val surfaceStyle: SurfaceStyle = SurfaceStyle.TRANSLUCENT,
    val accentPreset: AccentPreset = AccentPreset.ICE_BLUE,
    val dynamicArtworkColors: Boolean = true,
    val cardCornerRadiusDp: Int = 18,
    val artworkCornerRadiusDp: Int = 14,
    val textScale: TextScaleOption = TextScaleOption.DEFAULT,
    val density: DensityOption = DensityOption.COMFORTABLE,

    // Home & Library display
    val homeSectionOrder: List<HomeSection> = HomeSection.entries.toList(),
    val visibleHomeSections: Set<HomeSection> = setOf(
        HomeSection.CONTINUE_LISTENING,
        HomeSection.RECENTLY_PLAYED,
        HomeSection.ALBUMS,
        HomeSection.ARTISTS,
        HomeSection.PLAYLISTS,
    ),
    val defaultViewMode: ViewMode = ViewMode.LIST,
    val songsViewMode: ViewMode = ViewMode.LIST,
    val albumsViewMode: ViewMode = ViewMode.CARDS,
    val playlistsViewMode: ViewMode = ViewMode.CARDS,
    val gridColumns: Int = 2,
    val thumbnailSize: ThumbnailSize = ThumbnailSize.MEDIUM,

    // Full player
    val playerPreset: PlayerPreset = PlayerPreset.IMMERSIVE,
    val playerArtworkScale: Float = 1.0f,
    val visibleSecondaryControls: Set<SecondaryControl> = SecondaryControl.entries.toSet(),
    val progressStyle: ProgressStyle = ProgressStyle.THIN,
    val transportStyle: TransportStyle = TransportStyle.FILLED,
    val playerGradientAnimation: Boolean = true,
    val playerAmbientTint: Boolean = true,
    val playerBackgroundStyle: PlayerBackgroundStyle = PlayerBackgroundStyle.AMBIENT,

    // Mini-player
    val miniPlayerStyle: MiniPlayerStyle = MiniPlayerStyle.TRANSPARENT_GLASS,
    val miniPlayerTranslucency: Float = 0.78f,
    val miniPlayerShowNext: Boolean = true,
    val miniPlayerShowProgress: Boolean = true,
    val miniPlayerGradientMotion: Boolean = true,
    val miniPlayerCompactHeight: Boolean = false,

    // Navigation
    val navTabsOrder: List<NavTab> = listOf(
        NavTab.HOME,
        NavTab.SONGS,
        NavTab.ALBUMS,
        NavTab.PLAYLISTS,
        NavTab.SEARCH,
        NavTab.ARTISTS,
        NavTab.FOLDERS,
        NavTab.FAVORITES,
    ),
    val visibleNavTabs: List<NavTab> = listOf(
        NavTab.HOME,
        NavTab.SONGS,
        NavTab.ALBUMS,
        NavTab.PLAYLISTS,
        NavTab.SEARCH,
    ),
    val navShowLabels: Boolean = true,
    val navBarStyle: NavBarStyle = NavBarStyle.GLASS,
    val navIndicatorStyle: NavIndicatorStyle = NavIndicatorStyle.PILL,
    val navTranslucency: Float = 0.82f,

    // Playback
    val defaultShuffle: Boolean = false,
    val defaultRepeat: RepeatModeSetting = RepeatModeSetting.OFF,
    val resumeOnLaunch: Boolean = false,
    val resumeAfterInterruption: Boolean = true,
    val defaultSpeed: Float = 1.0f,
    val pauseOnDisconnect: Boolean = true,

    // Library
    val minDurationSeconds: Int = 30,
    val defaultSortField: SortField = SortField.TITLE,
    val defaultSortAscending: Boolean = true,

    // Performance
    val reduceAnimations: Boolean = false,
    val disableAmbientEffects: Boolean = false,
    val lightweightArtwork: Boolean = false,

    // Onboarding
    val permissionExplanationDismissed: Boolean = false,
) {
    val activeNavTabs: List<NavTab>
        get() {
            val filtered = navTabsOrder.filter { it in visibleNavTabs }.take(5)
            return if (filtered.isEmpty()) listOf(NavTab.HOME) else filtered
        }
}
