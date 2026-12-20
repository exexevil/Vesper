package com.example.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.ExcludedFolderEntity
import com.example.domain.model.AccentPreset
import com.example.domain.model.AppSettings
import com.example.domain.model.DensityOption
import com.example.domain.model.FolderSummary
import com.example.domain.model.HomeSection
import com.example.domain.model.MiniPlayerStyle
import com.example.domain.model.NavBarStyle
import com.example.domain.model.NavIndicatorStyle
import com.example.domain.model.NavTab
import com.example.domain.model.PlayerBackgroundStyle
import com.example.domain.model.PlayerPreset
import com.example.domain.model.ProgressStyle
import com.example.domain.model.RepeatModeSetting
import com.example.domain.model.SecondaryControl
import com.example.domain.model.SortField
import com.example.domain.model.SurfaceStyle
import com.example.domain.model.TextScaleOption
import com.example.domain.model.ThumbnailSize
import com.example.domain.model.TransportStyle
import com.example.domain.model.ViewMode
import com.example.domain.rules.LibraryRules
import com.example.ui.components.GlassPanel
import com.example.ui.theme.VesperTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    folders: List<FolderSummary>,
    excludedFolders: List<ExcludedFolderEntity>,
    hiddenTrackCount: Int,
    cacheSizeLabel: String,
    hasPermission: Boolean,
    isPermanentlyDenied: Boolean,
    bottomInsetPadding: Dp,
    onBack: () -> Unit,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onRescan: () -> Unit,
    onRefreshArtwork: () -> Unit,
    onClearArtworkCache: () -> Unit,
    onExcludeFolder: (FolderSummary) -> Unit,
    onIncludeFolder: (String) -> Unit,
    onRestoreHiddenTracks: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            Text(stringResource(R.string.nav_settings), style = MaterialTheme.typography.headlineMedium)
        }

        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = bottomInsetPadding + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. APPEARANCE
            item(key = "sec_appearance") {
                SettingsCard(title = "Appearance") {
                    LabeledSlider(
                        label = "Glass intensity",
                        value = settings.glassIntensity,
                        valueRange = 0.42f..0.96f,
                        valueLabel = "${(settings.glassIntensity * 100).roundToInt()}%",
                        onValueChange = { v -> onUpdate { it.copy(glassIntensity = v) } },
                    )
                    ChipGroupRow(
                        label = "Surface style",
                        options = SurfaceStyle.entries,
                        selected = settings.surfaceStyle,
                        optionLabel = { it.label },
                        onSelect = { style -> onUpdate { it.copy(surfaceStyle = style) } },
                    )
                    Text("Accent color", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AccentPreset.entries.forEach { preset ->
                            val selected = settings.accentPreset == preset
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) Color(preset.argb).copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f))
                                    .border(
                                        width = if (selected) 1.dp else 0.5.dp,
                                        color = if (selected) Color(preset.argb) else VesperTheme.tokens.hairline,
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                    .clickable { onUpdate { it.copy(accentPreset = preset) } }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(preset.argb)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(10.dp))
                                    }
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(preset.label, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    ToggleRow(
                        title = "Dynamic artwork colors",
                        subtitle = "Extract restrained ambient tint from current cover art",
                        checked = settings.dynamicArtworkColors,
                        onCheckedChange = { c -> onUpdate { it.copy(dynamicArtworkColors = c) } },
                    )
                    LabeledSlider(
                        label = "Card corner radius",
                        value = settings.cardCornerRadiusDp.toFloat(),
                        valueRange = 8f..26f,
                        valueLabel = "${settings.cardCornerRadiusDp} dp",
                        onValueChange = { v -> onUpdate { it.copy(cardCornerRadiusDp = v.roundToInt()) } },
                    )
                    LabeledSlider(
                        label = "Artwork corner radius",
                        value = settings.artworkCornerRadiusDp.toFloat(),
                        valueRange = 4f..22f,
                        valueLabel = "${settings.artworkCornerRadiusDp} dp",
                        onValueChange = { v -> onUpdate { it.copy(artworkCornerRadiusDp = v.roundToInt()) } },
                    )
                    ChipGroupRow(
                        label = "Text scale",
                        options = TextScaleOption.entries,
                        selected = settings.textScale,
                        optionLabel = { it.label },
                        onSelect = { opt -> onUpdate { it.copy(textScale = opt) } },
                    )
                    ChipGroupRow(
                        label = "Spacing density",
                        options = DensityOption.entries,
                        selected = settings.density,
                        optionLabel = { it.label },
                        onSelect = { opt -> onUpdate { it.copy(density = opt) } },
                    )
                }
            }

            // 2. HOME & LIBRARY DISPLAY
            item(key = "sec_home") {
                SettingsCard(title = "Home & layout") {
                    ChipGroupRow(
                        label = "Default library view",
                        options = ViewMode.entries,
                        selected = settings.defaultViewMode,
                        optionLabel = { it.label },
                        onSelect = { mode ->
                            onUpdate {
                                it.copy(
                                    defaultViewMode = mode,
                                    songsViewMode = mode,
                                    albumsViewMode = mode,
                                    playlistsViewMode = mode,
                                )
                            }
                        },
                    )
                    ChipGroupRow(
                        label = "Grid columns",
                        options = listOf(2, 3, 4),
                        selected = settings.gridColumns,
                        optionLabel = { "$it cols" },
                        onSelect = { cols -> onUpdate { it.copy(gridColumns = cols) } },
                    )
                    ChipGroupRow(
                        label = "List thumbnail size",
                        options = ThumbnailSize.entries,
                        selected = settings.thumbnailSize,
                        optionLabel = { it.label },
                        onSelect = { sz -> onUpdate { it.copy(thumbnailSize = sz) } },
                    )
                    HorizontalDivider(color = VesperTheme.tokens.hairline)
                    Text("Home sections (show & reorder)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    settings.homeSectionOrder.forEachIndexed { idx, section ->
                        val visible = section in settings.visibleHomeSections
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = visible,
                                onCheckedChange = { checked ->
                                    onUpdate {
                                        val next = if (checked) it.visibleHomeSections + section else it.visibleHomeSections - section
                                        it.copy(visibleHomeSections = next)
                                    }
                                },
                            )
                            Text(section.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = {
                                    onUpdate { s ->
                                        val list = s.homeSectionOrder.toMutableList()
                                        if (idx > 0) {
                                            val item = list.removeAt(idx)
                                            list.add(idx - 1, item)
                                        }
                                        s.copy(homeSectionOrder = list)
                                    }
                                },
                                enabled = idx > 0,
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, "Move up", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    onUpdate { s ->
                                        val list = s.homeSectionOrder.toMutableList()
                                        if (idx < list.lastIndex) {
                                            val item = list.removeAt(idx)
                                            list.add(idx + 1, item)
                                        }
                                        s.copy(homeSectionOrder = list)
                                    }
                                },
                                enabled = idx < settings.homeSectionOrder.lastIndex,
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, "Move down", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // 3. FULL PLAYER
            item(key = "sec_player") {
                SettingsCard(title = "Full player") {
                    ChipGroupRow(
                        label = "Preset style",
                        options = PlayerPreset.entries,
                        selected = settings.playerPreset,
                        optionLabel = { it.label },
                        onSelect = { p -> onUpdate { it.copy(playerPreset = p) } },
                    )
                    LabeledSlider(
                        label = "Artwork size",
                        value = settings.playerArtworkScale,
                        valueRange = 0.78f..1.12f,
                        valueLabel = "${(settings.playerArtworkScale * 100).roundToInt()}%",
                        onValueChange = { v -> onUpdate { it.copy(playerArtworkScale = v) } },
                    )
                    ChipGroupRow(
                        label = "Background",
                        options = PlayerBackgroundStyle.entries,
                        selected = settings.playerBackgroundStyle,
                        optionLabel = { it.label },
                        onSelect = { b -> onUpdate { it.copy(playerBackgroundStyle = b) } },
                    )
                    ChipGroupRow(
                        label = "Progress bar style",
                        options = ProgressStyle.entries,
                        selected = settings.progressStyle,
                        optionLabel = { it.label },
                        onSelect = { s -> onUpdate { it.copy(progressStyle = s) } },
                    )
                    ChipGroupRow(
                        label = "Transport style",
                        options = TransportStyle.entries,
                        selected = settings.transportStyle,
                        optionLabel = { it.label },
                        onSelect = { t -> onUpdate { it.copy(transportStyle = t) } },
                    )
                    ToggleRow(
                        title = "Gradient animation",
                        subtitle = "Slow low-amplitude wash behind active player only",
                        checked = settings.playerGradientAnimation,
                        onCheckedChange = { c -> onUpdate { it.copy(playerGradientAnimation = c) } },
                    )
                    ToggleRow(
                        title = "Ambient artwork tint",
                        subtitle = "Blend album cover colors behind player controls",
                        checked = settings.playerAmbientTint,
                        onCheckedChange = { c -> onUpdate { it.copy(playerAmbientTint = c) } },
                    )
                    Text("Secondary controls", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryControl.entries.forEach { ctrl ->
                            val selected = ctrl in settings.visibleSecondaryControls
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdate {
                                        val next = if (selected) it.visibleSecondaryControls - ctrl else it.visibleSecondaryControls + ctrl
                                        it.copy(visibleSecondaryControls = next)
                                    }
                                },
                                label = { Text(ctrl.label) },
                            )
                        }
                    }
                }
            }

            // 4. MINI-PLAYER
            item(key = "sec_mini_player") {
                SettingsCard(title = "Mini-player") {
                    ChipGroupRow(
                        label = "Style",
                        options = MiniPlayerStyle.entries,
                        selected = settings.miniPlayerStyle,
                        optionLabel = { it.label },
                        onSelect = { s -> onUpdate { it.copy(miniPlayerStyle = s) } },
                    )
                    LabeledSlider(
                        label = "Translucency",
                        value = settings.miniPlayerTranslucency,
                        valueRange = 0.45f..0.96f,
                        valueLabel = "${(settings.miniPlayerTranslucency * 100).roundToInt()}%",
                        onValueChange = { v -> onUpdate { it.copy(miniPlayerTranslucency = v) } },
                    )
                    ToggleRow(
                        title = "Show next button",
                        checked = settings.miniPlayerShowNext,
                        onCheckedChange = { c -> onUpdate { it.copy(miniPlayerShowNext = c) } },
                    )
                    ToggleRow(
                        title = "Show progress line",
                        checked = settings.miniPlayerShowProgress,
                        onCheckedChange = { c -> onUpdate { it.copy(miniPlayerShowProgress = c) } },
                    )
                    ToggleRow(
                        title = "Gradient edge motion",
                        subtitle = "Active only for Gradient glass style",
                        checked = settings.miniPlayerGradientMotion,
                        onCheckedChange = { c -> onUpdate { it.copy(miniPlayerGradientMotion = c) } },
                    )
                    ToggleRow(
                        title = "Compact height",
                        checked = settings.miniPlayerCompactHeight,
                        onCheckedChange = { c -> onUpdate { it.copy(miniPlayerCompactHeight = c) } },
                    )
                }
            }

            // 5. NAVIGATION
            item(key = "sec_nav") {
                SettingsCard(title = "Navigation bar") {
                    ChipGroupRow(
                        label = "Bar style",
                        options = NavBarStyle.entries,
                        selected = settings.navBarStyle,
                        optionLabel = { it.label },
                        onSelect = { s -> onUpdate { it.copy(navBarStyle = s) } },
                    )
                    ChipGroupRow(
                        label = "Active indicator",
                        options = NavIndicatorStyle.entries,
                        selected = settings.navIndicatorStyle,
                        optionLabel = { it.label },
                        onSelect = { i -> onUpdate { it.copy(navIndicatorStyle = i) } },
                    )
                    LabeledSlider(
                        label = "Bar translucency",
                        value = settings.navTranslucency,
                        valueRange = 0.48f..0.98f,
                        valueLabel = "${(settings.navTranslucency * 100).roundToInt()}%",
                        onValueChange = { v -> onUpdate { it.copy(navTranslucency = v) } },
                    )
                    ToggleRow(
                        title = "Show labels",
                        checked = settings.navShowLabels,
                        onCheckedChange = { c -> onUpdate { it.copy(navShowLabels = c) } },
                    )
                    HorizontalDivider(color = VesperTheme.tokens.hairline)
                    Text(
                        "Tabs (up to 5 shown; Home kept if empty)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    settings.navTabsOrder.forEachIndexed { idx, tab ->
                        val checked = tab in settings.visibleNavTabs
                        val canCheck = checked || settings.visibleNavTabs.size < 5
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                enabled = canCheck,
                                onCheckedChange = { isChecked ->
                                    onUpdate { s ->
                                        val next = if (isChecked) {
                                            (s.visibleNavTabs + tab).distinct().take(5)
                                        } else {
                                            (s.visibleNavTabs - tab).ifEmpty { listOf(NavTab.HOME) }
                                        }
                                        s.copy(visibleNavTabs = next)
                                    }
                                },
                            )
                            Text(tab.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = {
                                    onUpdate { s ->
                                        val list = s.navTabsOrder.toMutableList()
                                        if (idx > 0) {
                                            val item = list.removeAt(idx)
                                            list.add(idx - 1, item)
                                        }
                                        s.copy(navTabsOrder = list)
                                    }
                                },
                                enabled = idx > 0,
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, "Move up", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    onUpdate { s ->
                                        val list = s.navTabsOrder.toMutableList()
                                        if (idx < list.lastIndex) {
                                            val item = list.removeAt(idx)
                                            list.add(idx + 1, item)
                                        }
                                        s.copy(navTabsOrder = list)
                                    }
                                },
                                enabled = idx < settings.navTabsOrder.lastIndex,
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, "Move down", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // 6. PLAYBACK
            item(key = "sec_playback") {
                SettingsCard(title = "Playback") {
                    ToggleRow(
                        title = "Shuffle default for new sessions",
                        checked = settings.defaultShuffle,
                        onCheckedChange = { c -> onUpdate { it.copy(defaultShuffle = c) } },
                    )
                    ChipGroupRow(
                        label = "Repeat default",
                        options = RepeatModeSetting.entries,
                        selected = settings.defaultRepeat,
                        optionLabel = { it.label },
                        onSelect = { r -> onUpdate { it.copy(defaultRepeat = r) } },
                    )
                    ToggleRow(
                        title = "Resume on launch",
                        subtitle = "Off by default — restores paused unless enabled",
                        checked = settings.resumeOnLaunch,
                        onCheckedChange = { c -> onUpdate { it.copy(resumeOnLaunch = c) } },
                    )
                    ToggleRow(
                        title = "Resume after interruption",
                        subtitle = "Continue after calls or navigation prompts",
                        checked = settings.resumeAfterInterruption,
                        onCheckedChange = { c -> onUpdate { it.copy(resumeAfterInterruption = c) } },
                    )
                    ToggleRow(
                        title = "Pause on disconnect",
                        subtitle = "Pause when headphones unplug",
                        checked = settings.pauseOnDisconnect,
                        onCheckedChange = { c -> onUpdate { it.copy(pauseOnDisconnect = c) } },
                    )
                    ChipGroupRow(
                        label = "Default speed (changes pitch)",
                        options = LibraryRules.supportedPlaybackSpeeds,
                        selected = settings.defaultSpeed,
                        optionLabel = { "${if (it % 1f == 0f) it.toInt() else it}x" },
                        onSelect = { spd -> onUpdate { it.copy(defaultSpeed = spd) } },
                    )
                    Text(
                        text = stringResource(R.string.supported_audio_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 7. LIBRARY
            item(key = "sec_library") {
                SettingsCard(title = "Library") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onRescan,
                            colors = ButtonDefaults.buttonColors(containerColor = VesperTheme.tokens.accent),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Rescan now")
                        }
                        OutlinedButton(
                            onClick = onRefreshArtwork,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Refresh art")
                        }
                    }
                    ChipGroupRow(
                        label = "Minimum track duration",
                        options = listOf(0, 15, 30, 60),
                        selected = settings.minDurationSeconds,
                        optionLabel = { if (it == 0) "All" else "${it}s" },
                        onSelect = { sec -> onUpdate { it.copy(minDurationSeconds = sec) } },
                    )
                    ChipGroupRow(
                        label = "Default sort",
                        options = SortField.entries,
                        selected = settings.defaultSortField,
                        optionLabel = { it.label },
                        onSelect = { f -> onUpdate { it.copy(defaultSortField = f) } },
                    )
                    ToggleRow(
                        title = "Sort ascending",
                        checked = settings.defaultSortAscending,
                        onCheckedChange = { c -> onUpdate { it.copy(defaultSortAscending = c) } },
                    )
                    if (hiddenTrackCount > 0) {
                        OutlinedButton(onClick = onRestoreHiddenTracks) {
                            Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Restore $hiddenTrackCount hidden tracks")
                        }
                    }
                    HorizontalDivider(color = VesperTheme.tokens.hairline)
                    Text("Excluded folders", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (excludedFolders.isEmpty()) {
                        Text(
                            "No folders excluded.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        excludedFolders.forEach { folder ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(folder.displayName, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onIncludeFolder(folder.folderKey) }) {
                                    Icon(Icons.Rounded.Restore, contentDescription = "Include folder")
                                }
                            }
                        }
                    }
                    if (folders.isNotEmpty()) {
                        Text(
                            "Exclude an active folder:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        folders.take(6).forEach { f ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onExcludeFolder(f) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(f.displayName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                Text("Exclude", style = MaterialTheme.typography.labelSmall, color = VesperTheme.tokens.accent)
                            }
                        }
                    }
                }
            }

            // 8. PERFORMANCE
            item(key = "sec_performance") {
                SettingsCard(title = "Performance") {
                    ToggleRow(
                        title = "Reduce animations",
                        subtitle = "Collapses motion across tabs, artwork, and sheets",
                        checked = settings.reduceAnimations,
                        onCheckedChange = { c -> onUpdate { it.copy(reduceAnimations = c) } },
                    )
                    ToggleRow(
                        title = "Disable ambient & gradient effects",
                        subtitle = "Best for older GPUs and battery life",
                        checked = settings.disableAmbientEffects,
                        onCheckedChange = { c -> onUpdate { it.copy(disableAmbientEffects = c) } },
                    )
                    ToggleRow(
                        title = "Lightweight artwork",
                        subtitle = "Smaller decode sizes and memory cap (takes full effect on restart)",
                        checked = settings.lightweightArtwork,
                        onCheckedChange = { c -> onUpdate { it.copy(lightweightArtwork = c) } },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Artwork cache", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Disk usage: $cacheSizeLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(onClick = onClearArtworkCache) {
                            Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Clear")
                        }
                    }
                }
            }

            // 9. PERMISSIONS
            item(key = "sec_permissions") {
                SettingsCard(title = "Permissions") {
                    Text(
                        text = if (hasPermission) {
                            "Audio access: Granted — Vesper can scan and play local audio on this device."
                        } else if (isPermanentlyDenied) {
                            "Audio access: Off (permanently denied). Enable it in Android app settings."
                        } else {
                            "Audio access: Not granted yet."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(R.string.permission_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!hasPermission) {
                            Button(
                                onClick = onRequestPermission,
                                colors = ButtonDefaults.buttonColors(containerColor = VesperTheme.tokens.accent),
                            ) {
                                Text(stringResource(R.string.grant_access))
                            }
                        }
                        OutlinedButton(onClick = onOpenAppSettings) {
                            Text(stringResource(R.string.open_settings))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassPanel(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = VesperTheme.tokens.accent,
            )
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = VesperTheme.tokens.accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = VesperTheme.tokens.accent,
                activeTrackColor = VesperTheme.tokens.accent,
            ),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipGroupRow(
    label: String,
    options: List<T>,
    selected: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(optionLabel(option)) },
                )
            }
        }
    }
}
