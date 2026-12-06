package com.kvsuno.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kvsuno.app.ui.theme.KVSunoTheme
import com.kvsuno.app.ui.theme.KVSunoType

sealed class NavScreen(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val unselectedIcon: ImageVector = icon
) {
    data object Home : NavScreen(
        route = "home",
        title = "Home",
        icon = YtmIcons.HomeFilled,
        unselectedIcon = YtmIcons.HomeOutline
    )

    data object Search : NavScreen(
        route = "search",
        title = "Explore",
        icon = YtmIcons.ExploreFilled,
        unselectedIcon = YtmIcons.ExploreOutline
    )

    data object Studio : NavScreen(
        route = "studio",
        title = "Studio",
        icon = YtmIcons.Spark24,
        unselectedIcon = YtmIcons.Spark24
    )

    data object Library : NavScreen(
        route = "library",
        title = "Library",
        icon = YtmIcons.LibraryFilled,
        unselectedIcon = YtmIcons.LibraryOutline
    )

    data object Settings : NavScreen(
        route = "settings",
        title = "Settings",
        icon = YtmIcons.SettingsGear24,
        unselectedIcon = YtmIcons.SettingsGear24
    )
}

val topLevelNavScreens = listOf(
    NavScreen.Home,
    NavScreen.Search,
    NavScreen.Studio,
    NavScreen.Library,
    NavScreen.Settings
)

/**
 * Floating translucent capsule Tab Bar for compact Phone & unfolded Foldable Portrait.
 * Respects liquid-glass.md: floating functional layer, monochrome unselected items,
 * single-word labels >= 11sp, >= 48dp interactive hit height.
 */
@Composable
fun BottomNavBar(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    studioTagCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val colors = KVSunoTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            strong = true,
            elevation = 12.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 62.dp)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                topLevelNavScreens.forEach { screen ->
                    val isSelected = currentRoute == screen.route
                    val tint = if (isSelected) colors.accent else colors.labelSecondary
                    val labelColor = if (isSelected) colors.accent else colors.labelSecondary
                    val tabIcon = if (isSelected) screen.icon else screen.unselectedIcon
                    val interactionSource = remember { MutableInteractionSource() }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(if (isSelected) colors.accentSoft else Color.Transparent)
                            .selectable(
                                selected = isSelected,
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = { onNavigate(screen.route) }
                            )
                            .padding(horizontal = 2.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = tabIcon,
                                contentDescription = screen.title,
                                tint = tint,
                                modifier = Modifier.size(21.dp)
                            )
                            if (screen == NavScreen.Studio && studioTagCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .padding(start = 14.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = screen.title,
                            style = KVSunoType.caption2.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = labelColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact 84dp Navigation Rail for Medium Landscape, Foldable Book, and collapsed Sidebar.
 */
@Composable
fun AppNavigationRail(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    studioTagCount: Int = 0,
    onToggleExpandSidebar: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = KVSunoTheme.colors
    Row(
        modifier = modifier
            .fillMaxHeight()
            .background(colors.bgSecondary)
    ) {
        Column(
            modifier = Modifier
                .width(84.dp)
                .fillMaxHeight()
                .windowInsetsPadding(
                    WindowInsets.systemBars.only(
                        WindowInsetsSides.Start + WindowInsetsSides.Top + WindowInsetsSides.Bottom
                    )
                )
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (onToggleExpandSidebar != null) {
                IconButton(
                    onClick = onToggleExpandSidebar,
                    modifier = Modifier
                        .size(44.dp)
                        .appleHoverFocus(CircleShape)
                ) {
                    Icon(
                        imageVector = YtmIcons.Sidebar24,
                        contentDescription = "Expand sidebar",
                        tint = colors.labelSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            } else {
                KvSunoBrandMark(modifier = Modifier.size(34.dp))
                Spacer(modifier = Modifier.height(14.dp))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                topLevelNavScreens.forEach { screen ->
                    val isSelected = currentRoute == screen.route
                    val tint = if (isSelected) colors.accent else colors.labelSecondary
                    val labelColor = if (isSelected) colors.labelPrimary else colors.labelSecondary
                    val tabIcon = if (isSelected) screen.icon else screen.unselectedIcon
                    val shape = RoundedCornerShape(14.dp)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clip(shape)
                            .background(if (isSelected) colors.accentSoft else Color.Transparent)
                            .appleHoverFocus(shape)
                            .selectable(
                                selected = isSelected,
                                role = Role.Tab,
                                onClick = { onNavigate(screen.route) }
                            )
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = tabIcon,
                                contentDescription = screen.title,
                                tint = tint,
                                modifier = Modifier.size(21.dp)
                            )
                            if (screen == NavScreen.Studio && studioTagCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = screen.title,
                            style = KVSunoType.caption2.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = labelColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        VerticalDivider(thickness = 0.5.dp, color = colors.separator)
    }
}

/**
 * Collapsible 244dp Studio Sidebar for Tablet Landscape (>= 960dp) and Desktop (>= 1200dp).
 * Follows sidebars.md: max 2 hierarchy levels, succinct labels, no critical actions pinned at bottom.
 */
@Composable
fun AppSidebar(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    studioTagCount: Int = 0,
    onCollapseSidebar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KVSunoTheme.colors
    Row(
        modifier = modifier
            .fillMaxHeight()
            .background(colors.bgSecondary)
    ) {
        Column(
            modifier = Modifier
                .width(244.dp)
                .fillMaxHeight()
                .windowInsetsPadding(
                    WindowInsets.systemBars.only(
                        WindowInsetsSides.Start + WindowInsetsSides.Top + WindowInsetsSides.Bottom
                    )
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            // Brand lockup + collapse button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    KvSunoBrandMark(modifier = Modifier.size(30.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "KV Suno",
                            style = KVSunoType.headline,
                            color = colors.labelPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "Studio",
                            style = KVSunoType.caption2,
                            color = colors.labelSecondary,
                            maxLines = 1
                        )
                    }
                }
                IconButton(
                    onClick = onCollapseSidebar,
                    modifier = Modifier
                        .size(38.dp)
                        .appleHoverFocus(CircleShape)
                ) {
                    Icon(
                        imageVector = YtmIcons.Sidebar24,
                        contentDescription = "Collapse sidebar",
                        tint = colors.labelSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            SidebarSectionTitle("BROWSE")
            SidebarNavRow(
                screen = NavScreen.Home,
                isSelected = currentRoute == NavScreen.Home.route,
                onClick = { onNavigate(NavScreen.Home.route) }
            )
            SidebarNavRow(
                screen = NavScreen.Search,
                isSelected = currentRoute == NavScreen.Search.route,
                onClick = { onNavigate(NavScreen.Search.route) }
            )
            SidebarNavRow(
                screen = NavScreen.Studio,
                isSelected = currentRoute == NavScreen.Studio.route,
                badgeText = if (studioTagCount > 0) studioTagCount.toString() else null,
                onClick = { onNavigate(NavScreen.Studio.route) }
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(thickness = 0.5.dp, color = colors.separator)
            Spacer(modifier = Modifier.height(14.dp))

            SidebarSectionTitle("COLLECTION")
            SidebarNavRow(
                screen = NavScreen.Library,
                isSelected = currentRoute == NavScreen.Library.route,
                onClick = { onNavigate(NavScreen.Library.route) }
            )
            SidebarNavRow(
                screen = NavScreen.Settings,
                isSelected = currentRoute == NavScreen.Settings.route,
                onClick = { onNavigate(NavScreen.Settings.route) }
            )

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(thickness = 0.5.dp, color = colors.separator)
            Spacer(modifier = Modifier.height(14.dp))

            SidebarSectionTitle("ACTIVE DNA")
            Surface(
                onClick = { onNavigate(NavScreen.Studio.route) },
                shape = RoundedCornerShape(12.dp),
                color = colors.bgTertiary,
                border = BorderStroke(0.5.dp, colors.separator),
                modifier = Modifier
                    .fillMaxWidth()
                    .appleHoverFocus(RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = if (studioTagCount > 0) {
                            "$studioTagCount Acoustic Tags Ready"
                        } else {
                            "No Tags Queued"
                        },
                        style = KVSunoType.footnote.copy(fontWeight = FontWeight.SemiBold),
                        color = if (studioTagCount > 0) colors.accent else colors.labelPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (studioTagCount > 0) {
                            "Open Prompt Studio to score & compose"
                        } else {
                            "Tap + DNA on any track to collect tags"
                        },
                        style = KVSunoType.caption1,
                        color = colors.labelSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        VerticalDivider(thickness = 0.5.dp, color = colors.separator)
    }
}

@Composable
private fun SidebarSectionTitle(text: String) {
    Text(
        text = text,
        style = KVSunoType.caption2,
        color = KVSunoTheme.colors.labelTertiary,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

@Composable
private fun SidebarNavRow(
    screen: NavScreen,
    isSelected: Boolean,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    val colors = KVSunoTheme.colors
    val shape = RoundedCornerShape(10.dp)
    val icon = if (isSelected) screen.icon else screen.unselectedIcon
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .clip(shape)
            .background(if (isSelected) colors.accentSoft else Color.Transparent)
            .appleHoverFocus(shape)
            .selectable(
                selected = isSelected,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isSelected) colors.accent else colors.labelSecondary,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = screen.title,
            style = KVSunoType.subheadline.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (isSelected) colors.labelPrimary else colors.labelSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!badgeText.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.accent
            ) {
                Text(
                    text = badgeText,
                    style = KVSunoType.caption2,
                    color = colors.onAccent,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}
