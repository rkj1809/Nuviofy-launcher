package com.nuvio.tv.ui.screens.newflix

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Pure-black OLED Newflix palette & dimensions inspired by Netflix TV / Nuviofy Newflix.
 * Zero blur and flat layers keep rendering fast on 2 GB RAM STBs like JHSD200.
 */
object NewflixColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF141414)
    val KeyFill = Color(0xFF232323)
    val PillActive = Color(0xFF3E3E3E)
    val ProgressTrack = Color(0xFF4D4D4D)
    val NetflixRed = Color(0xFFE50914)
    val MatchGreen = Color(0xFF46D369)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFB3B3B3)
    val TextMuted = Color(0xFF808080)
    val FocusBorder = Color(0xFFFFFFFF)
    val ProfileBlue = Color(0xFF2B7FFF)
}

object NewflixDimens {
    val SidePadding = 38.dp
    val TopNavHeight = 64.dp
    val CardCorner = 8.dp
    val FocusStroke = 2.dp
    val PosterWidth = 196.dp
    val PosterHeight = 294.dp
    val CwCollapsedWidth = 176.dp
    val CwExpandedWidth = 396.dp
    val CwHeight = 256.dp
    val RowSpacing = 12.dp
}

enum class NewflixTab {
    SEARCH,
    HOME,
    DISCOVER,
    LIBRARY,
    APPS,
    SETTINGS
}

@Immutable
data class NewflixNavActions(
    val onOpenTab: (NewflixTab) -> Unit = {},
    val onSwitchProfile: (() -> Unit)? = null,
    val profileInitial: String = "?",
    val showDiscover: Boolean = true
)

val LocalNewflixNav = compositionLocalOf { NewflixNavActions() }
val LocalNewflixMode = compositionLocalOf { false }
val LocalNewflixFullscreen = compositionLocalOf { false }
