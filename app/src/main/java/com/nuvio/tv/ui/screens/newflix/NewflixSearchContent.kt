package com.nuvio.tv.ui.screens.newflix

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.ui.screens.search.SearchUiState

private val KEYPAD_ROWS = listOf(
    listOf("a", "b", "c", "d", "e", "f"),
    listOf("g", "h", "i", "j", "k", "l"),
    listOf("m", "n", "o", "p", "q", "r"),
    listOf("s", "t", "u", "v", "w", "x"),
    listOf("y", "z", "1", "2", "3", "4"),
    listOf("5", "6", "7", "8", "9", "0")
)

private val QUICK_GENRES = listOf(
    "Action", "Adventure", "Animation", "Comedy",
    "Crime", "Documentary", "Drama", "Sci-Fi", "Thriller"
)

/**
 * Pure-black OLED Newflix Search screen matching `3-search.jpg`:
 * - Same centered Top Pill Nav (`Search` active)
 * - Left pane: Space + Backspace bar, 6-column A-Z/0-9 keypad, genre quick filters
 * - Right pane: active query / "For you" header + phone voice search hint + 4-column poster grid.
 */
@Composable
fun NewflixSearchContent(
    uiState: SearchUiState,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onNavigateToDetail: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val firstKeyRequester = remember { FocusRequester() }
    var showPhoneHint by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching { firstKeyRequester.requestFocus() }
    }

    val flatResults = remember(uiState.catalogRows) {
        uiState.catalogRows.flatMap { row ->
            row.items.map { item -> item to row.addonBaseUrl }
        }.distinctBy { (item, _) -> "${item.apiType}_${item.id}" }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NewflixColors.Background)
    ) {
        NewflixTopNav(activeTab = NewflixTab.SEARCH)

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = NewflixDimens.SidePadding, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            // Left pane: Space / Backspace, 6-column keypad, Genre shortcuts
            Column(
                modifier = Modifier
                    .width(268.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NewflixKeyButton(
                        onClick = {
                            val next = uiState.query + " "
                            onQueryChange(next)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SpaceBar,
                            contentDescription = "Space",
                            tint = NewflixColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    NewflixKeyButton(
                        onClick = {
                            val next = uiState.query.dropLast(1)
                            onQueryChange(next)
                        },
                        onLongClick = { onQueryChange("") },
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Backspace",
                            tint = NewflixColors.TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                KEYPAD_ROWS.forEachIndexed { rIdx, row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        row.forEachIndexed { cIdx, ch ->
                            NewflixKeyButton(
                                onClick = {
                                    val next = uiState.query + ch
                                    onQueryChange(next)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .then(
                                        if (rIdx == 0 && cIdx == 0) Modifier.focusRequester(firstKeyRequester)
                                        else Modifier
                                    )
                            ) {
                                Text(
                                    text = ch,
                                    color = NewflixColors.TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(QUICK_GENRES) { genre ->
                        var focused by remember { mutableStateOf(false) }
                        Surface(
                            onClick = {
                                onQueryChange(genre)
                                onSubmitQuery(genre)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { focused = it.isFocused },
                            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(6.dp)),
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = Color.Transparent,
                                focusedContainerColor = NewflixColors.KeyFill
                            ),
                            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
                        ) {
                            Text(
                                text = genre,
                                color = if (focused) Color.White else NewflixColors.TextSecondary,
                                fontSize = 15.sp,
                                fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // Right pane: Header + Phone Dictation hint + 4-column poster grid
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val heading = when {
                        uiState.query.isNotBlank() -> uiState.query
                        else -> "For you"
                    }
                    Text(
                        text = heading,
                        color = NewflixColors.TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = { showPhoneHint = !showPhoneHint },
                        shape = ClickableSurfaceDefaults.shape(CircleShape),
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = NewflixColors.KeyFill,
                            focusedContainerColor = NewflixColors.PillActive
                        )
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhoneAndroid,
                                contentDescription = "Phone voice search",
                                tint = NewflixColors.TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (showPhoneHint) {
                    Text(
                        text = "Phone voice search: open http://<STB-IP>:8099 on your phone",
                        color = NewflixColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }

                if (uiState.isSearching && flatResults.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Searching…",
                            color = NewflixColors.TextSecondary,
                            fontSize = 16.sp
                        )
                    }
                } else if (flatResults.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (uiState.query.isBlank()) "Type a title or pick a genre" else "No results found",
                            color = NewflixColors.TextSecondary,
                            fontSize = 16.sp
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 32.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(
                            items = flatResults,
                            key = { idx, (item, _) -> "nf_srch_${item.apiType}_${item.id}_$idx" }
                        ) { _, (item, baseUrl) ->
                            NewflixPosterCard(
                                item = item,
                                width = 180.dp,
                                height = 270.dp,
                                onClick = { onNavigateToDetail(item.id, item.apiType, baseUrl) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewflixKeyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(6.dp)
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .then(
                if (focused) Modifier.border(NewflixDimens.FocusStroke, NewflixColors.FocusBorder, shape)
                else Modifier
            ),
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = NewflixColors.KeyFill,
            focusedContainerColor = NewflixColors.PillActive
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}
