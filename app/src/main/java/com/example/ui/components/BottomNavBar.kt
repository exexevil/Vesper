package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.NavBarStyle
import com.example.domain.model.NavIndicatorStyle
import com.example.domain.model.NavTab
import com.example.ui.theme.VesperSurface
import com.example.ui.theme.VesperTheme

@Composable
fun VesperBottomNavBar(
    tabs: List<NavTab>,
    currentRoute: String?,
    onSelectTab: (NavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = VesperTheme.tokens
    val settings = tokens.settings
    val barStyle = settings.navBarStyle
    val indicatorStyle = settings.navIndicatorStyle
    val showLabels = settings.navShowLabels
    val alpha = when (barStyle) {
        NavBarStyle.SOLID -> 1.0f
        NavBarStyle.TRANSLUCENT -> settings.navTranslucency.coerceIn(0.48f, 0.96f)
        NavBarStyle.GLASS -> settings.navTranslucency.coerceIn(0.45f, 0.90f)
    }

    val shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    val bgColor = VesperSurface.copy(alpha = alpha)
    val borderMod = if (barStyle == NavBarStyle.GLASS) {
        Modifier.border(0.75.dp, tokens.hairline, shape)
    } else {
        Modifier.border(0.5.dp, Color.White.copy(alpha = 0.05f), shape)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .then(borderMod)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (showLabels) 68.dp else 56.dp)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                val selected = currentRoute == tab.route
                val tint by animateColorAsState(
                    targetValue = if (selected) tokens.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(if (tokens.reduceMotion) 0 else 180),
                    label = "nav_tint",
                )
                val icon = navIcon(tab, selected)
                val interactionSource = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true, color = tokens.accent),
                            onClick = { onSelectTab(tab) },
                        )
                        .testTag("nav_tab_${tab.route}"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected && indicatorStyle == NavIndicatorStyle.TOP_LINE) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .width(26.dp)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(tokens.accent),
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = if (selected && indicatorStyle == NavIndicatorStyle.PILL) {
                                Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.accent.copy(alpha = 0.18f))
                                    .padding(horizontal = 14.dp, vertical = 4.dp)
                            } else {
                                Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        if (showLabels) {
                            Spacer(Modifier.height(1.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun navIcon(tab: NavTab, selected: Boolean): ImageVector = when (tab) {
    NavTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
    NavTab.SONGS -> if (selected) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic
    NavTab.ALBUMS -> if (selected) Icons.Rounded.Album else Icons.Outlined.Album
    NavTab.PLAYLISTS -> if (selected) Icons.AutoMirrored.Rounded.QueueMusic else Icons.AutoMirrored.Outlined.QueueMusic
    NavTab.SEARCH -> if (selected) Icons.Rounded.Search else Icons.Outlined.Search
    NavTab.ARTISTS -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
    NavTab.FOLDERS -> if (selected) Icons.Rounded.Folder else Icons.Outlined.Folder
    NavTab.FAVORITES -> if (selected) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder
}
