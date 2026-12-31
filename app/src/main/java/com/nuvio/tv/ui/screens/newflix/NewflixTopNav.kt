package com.nuvio.tv.ui.screens.newflix

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.nuvio.tv.ui.screens.home.HomeTopBarClock
import com.nuvio.tv.ui.screens.home.HomeVpnChip

/**
 * Centered pill top bar matching Newflix:
 * Left: Profile badge | Center: Search, Home, Discover, Library, Apps, Settings | Right: VPN toggle + clock.
 */
@Composable
fun NewflixTopNav(
    activeTab: NewflixTab,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    showClock: Boolean = true
) {
    val nav = LocalNewflixNav.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(NewflixDimens.TopNavHeight)
            .padding(horizontal = NewflixDimens.SidePadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left: Profile badge
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            var profileFocused by remember { mutableStateOf(false) }
            val profileShape = RoundedCornerShape(8.dp)
            Surface(
                onClick = { nav.onSwitchProfile?.invoke() ?: nav.onOpenTab(NewflixTab.SETTINGS) },
                modifier = Modifier.onFocusChanged { profileFocused = it.isFocused },
                shape = ClickableSurfaceDefaults.shape(profileShape),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent
                ),
                border = ClickableSurfaceDefaults.border(
                    border = Border.None,
                    focusedBorder = Border(BorderStroke(2.dp, NewflixColors.FocusBorder), shape = profileShape)
                ),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(NewflixColors.ProfileBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = nav.profileInitial.take(1).uppercase(),
                            color = NewflixColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (nav.onSwitchProfile != null) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = NewflixColors.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Center: Pill navigation (uses remaining width so it can never overlap left/right controls)
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NewflixIconNavButton(
                icon = Icons.Default.Search,
                contentDescription = "Search",
                active = activeTab == NewflixTab.SEARCH,
                onClick = { nav.onOpenTab(NewflixTab.SEARCH) }
            )
            NewflixPillNavButton(
                label = "Home",
                active = activeTab == NewflixTab.HOME,
                modifier = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier,
                onClick = { nav.onOpenTab(NewflixTab.HOME) }
            )
            if (nav.showDiscover) {
                NewflixPillNavButton(
                    label = "Discover",
                    active = activeTab == NewflixTab.DISCOVER,
                    onClick = { nav.onOpenTab(NewflixTab.DISCOVER) }
                )
            }
            NewflixPillNavButton(
                label = "Library",
                active = activeTab == NewflixTab.LIBRARY,
                onClick = { nav.onOpenTab(NewflixTab.LIBRARY) }
            )
            NewflixPillNavButton(
                label = "Apps",
                active = activeTab == NewflixTab.APPS,
                onClick = { nav.onOpenTab(NewflixTab.APPS) }
            )
        }

        // Right: One-click VPN toggle + Bluetooth switcher + clock + Settings gear
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HomeVpnChip()
            NewflixBluetoothChip()
            if (showClock) {
                HomeTopBarClock(color = NewflixColors.TextMuted)
            }
            NewflixIconNavButton(
                icon = Icons.Outlined.Settings,
                contentDescription = "Settings",
                active = activeTab == NewflixTab.SETTINGS,
                onClick = { nav.onOpenTab(NewflixTab.SETTINGS) }
            )
        }
    }
}

@Composable
private fun NewflixPillNavButton(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(22.dp)
    Surface(
        onClick = onClick,
        modifier = modifier.onFocusChanged { focused = it.isFocused },
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (active) NewflixColors.PillActive else Color.Transparent,
            focusedContainerColor = if (active) NewflixColors.PillActive else NewflixColors.KeyFill
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border.None,
            focusedBorder = Border(BorderStroke(NewflixDimens.FocusStroke, NewflixColors.FocusBorder), shape = shape)
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
    ) {
        Text(
            text = label,
            color = if (active || focused) NewflixColors.TextPrimary else NewflixColors.TextSecondary,
            fontSize = 15.sp,
            fontWeight = if (active || focused) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun NewflixIconNavButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        modifier = modifier
            .size(38.dp)
            .onFocusChanged { focused = it.isFocused },
        shape = ClickableSurfaceDefaults.shape(CircleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (active) NewflixColors.PillActive else Color.Transparent,
            focusedContainerColor = NewflixColors.KeyFill
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border.None,
            focusedBorder = Border(BorderStroke(NewflixDimens.FocusStroke, NewflixColors.FocusBorder), shape = CircleShape)
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active || focused) NewflixColors.TextPrimary else NewflixColors.TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
