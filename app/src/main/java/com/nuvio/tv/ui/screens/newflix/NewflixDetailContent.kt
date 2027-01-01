package com.nuvio.tv.ui.screens.newflix

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.size.Precision
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.NextToWatch
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.domain.model.WatchProgress
import com.nuvio.tv.domain.model.isSeriesLikeType
import com.nuvio.tv.ui.screens.home.HeroBackdropState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Netflix TV / Newflix Title Page:
 * - Right-aligned full-bleed artwork fading smoothly to pure OLED black on left & bottom
 * - Left column: logo (or bold display title), metadata, 3-line plot, cast, green thumbs-up match %,
 *   solid white pill Resume/Play button with inline red progress bar, vertical icon action list
 * - Episodes & "More like this" rows directly below.
 */
@OptIn(ExperimentalFoundationApi::class)
private object DetailOnlyIfHidden : BringIntoViewSpec

@OptIn(ExperimentalFoundationApi::class)
private class HorizontalEdgeBringIntoViewSpec(private val edgePx: Float) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val leading = edgePx.coerceAtMost(containerSize * 0.2f)
        val trailing = containerSize - leading
        return when {
            offset < leading -> offset - leading
            offset + size > trailing -> (offset + size) - trailing
            else -> 0f
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NewflixDetailContent(
    meta: Meta,
    heroBackdropUrl: String?,
    nextToWatch: NextToWatch?,
    isInLibrary: Boolean,
    seasons: List<Int>,
    selectedSeason: Int,
    episodesForSeason: List<Video>,
    episodeProgressMap: Map<Pair<Int, Int>, WatchProgress>,
    moreLikeThis: List<MetaPreview>,
    hasTrailer: Boolean,
    onPlayClick: () -> Unit,
    onSelectSourceClick: () -> Unit,
    onEpisodeClick: (Video) -> Unit,
    onSeasonSelected: (Int) -> Unit,
    onToggleLibrary: () -> Unit,
    onTrailerClick: () -> Unit,
    onRelatedClick: (MetaPreview) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val playRequester = remember { FocusRequester() }
    val isSeries = isSeriesLikeType(meta.apiType)
    val backdrop = heroBackdropUrl ?: meta.backdropUrl ?: meta.poster

    LaunchedEffect(meta.id) {
        listState.scrollToItem(0)
        runCatching { playRequester.requestFocus() }
        // Prevent BringIntoView from scrolling the tall hero item down and clipping the top logo.
        listState.scrollToItem(0)
    }

    val resumeProgress = nextToWatch?.watchProgress
    val progressFraction = if (nextToWatch?.isResume == true && resumeProgress != null) {
        when {
            resumeProgress.progressPercent != null -> (resumeProgress.progressPercent / 100f).coerceIn(0f, 1f)
            resumeProgress.duration > 0L -> (resumeProgress.position.toFloat() / resumeProgress.duration.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }
    } else 0f

    val remainingLabel = if (nextToWatch?.isResume == true && resumeProgress != null && resumeProgress.duration > resumeProgress.position) {
        val remMin = ((resumeProgress.duration - resumeProgress.position) / 60_000L).coerceAtLeast(1L)
        "${remMin}m"
    } else null

    val matchPercent = meta.imdbRating?.takeIf { it > 0f }?.let { (it * 10f).roundToInt().coerceIn(1, 99) }
    val metadataLine = buildList {
        meta.releaseInfo?.takeIf { it.isNotBlank() }?.let { add(it.take(4)) }
        meta.genres.take(2).takeIf { it.isNotEmpty() }?.let { add(it.joinToString(", ")) }
        if (isSeries && seasons.isNotEmpty()) {
            add(if (seasons.size == 1) "1 season" else "${seasons.size} seasons")
        } else {
            meta.runtime?.takeIf { it.isNotBlank() }?.let { add(it) }
        }
        meta.ageRating?.takeIf { it.isNotBlank() }?.let { add(it) }
    }.joinToString("  ·  ")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NewflixColors.Background)
    ) {
        // Right-aligned full-bleed artwork with smooth black vignette
        if (!backdrop.isNullOrBlank()) {
            val detailContext = LocalContext.current
            AsyncImage(
                model = remember(backdrop) {
                    ImageRequest.Builder(detailContext)
                        .data(backdrop)
                        .size(1280, 720)
                        .precision(Precision.INEXACT)
                        .build()
                },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopEnd,
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .fillMaxHeight(0.90f)
                    .align(Alignment.TopEnd)
                    .graphicsLayer {
                        val fade = if (listState.firstVisibleItemIndex > 0) 1f
                        else (listState.firstVisibleItemScrollOffset / 320f).coerceIn(0f, 1f)
                        alpha = 1f - 0.85f * fade
                    }
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color.Black,
                            0.28f to Color.Black,
                            0.52f to Color.Black.copy(alpha = 0.65f),
                            0.85f to Color.Black.copy(alpha = 0.08f),
                            1.0f to Color.Transparent
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.58f to Color.Black.copy(alpha = 0.25f),
                            0.82f to Color.Black.copy(alpha = 0.92f),
                            1.0f to Color.Black
                        )
                    )
            )
        }

        CompositionLocalProvider(LocalBringIntoViewSpec provides DetailOnlyIfHidden) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 24.dp, bottom = 52.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Hero block
            item(key = "nf_detail_hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.54f)
                        .padding(start = NewflixDimens.SidePadding, end = 16.dp)
                ) {
                    if (!meta.logo.isNullOrBlank()) {
                        AsyncImage(
                            model = meta.logo,
                            contentDescription = meta.name,
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.CenterStart,
                            modifier = Modifier
                                .height(56.dp)
                                .fillMaxWidth(0.85f)
                        )
                    } else {
                        Text(
                            text = meta.name,
                            color = NewflixColors.TextPrimary,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    if (metadataLine.isNotBlank()) {
                        Text(
                            text = metadataLine,
                            color = NewflixColors.TextPrimary.copy(alpha = 0.9f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    meta.description?.takeIf { it.isNotBlank() }?.let { plot ->
                        Text(
                            text = plot,
                            color = NewflixColors.TextPrimary.copy(alpha = 0.88f),
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    if (meta.cast.isNotEmpty()) {
                        Text(
                            text = "Cast: ${meta.cast.take(3).joinToString(", ")}",
                            color = NewflixColors.TextSecondary,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(12.dp))
                    }

                    if (matchPercent != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ThumbUp,
                                contentDescription = null,
                                tint = NewflixColors.MatchGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$matchPercent% audience rating",
                                color = NewflixColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                    }

                    // Primary solid white pill Resume / Play button with inline red progress bar
                    val playLabel = nextToWatch?.displayText?.takeIf { it.isNotBlank() } ?: "Play"
                    Surface(
                        onClick = onPlayClick,
                        modifier = Modifier
                            .focusRequester(playRequester)
                            .onFocusChanged { state ->
                                if (state.isFocused && (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0)) {
                                    scope.launch { listState.animateScrollToItem(0) }
                                }
                            },
                        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(26.dp)),
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = Color.White,
                            focusedContainerColor = Color.White,
                            contentColor = Color.Black,
                            focusedContentColor = Color.Black
                        ),
                        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = playLabel,
                                color = Color.Black,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (progressFraction > 0f && remainingLabel != null) {
                                Box(
                                    modifier = Modifier
                                        .width(64.dp)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color(0xFFD0D0D0))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(progressFraction)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(NewflixColors.NetflixRed)
                                    )
                                }
                                Text(
                                    text = remainingLabel,
                                    color = Color.Black.copy(alpha = 0.72f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Vertical stacked secondary actions
                    NewflixDetailActionRow(
                        icon = Icons.Default.SwapHoriz,
                        label = "Choose source",
                        onClick = onSelectSourceClick
                    )
                    if (isSeries && episodesForSeason.isNotEmpty()) {
                        NewflixDetailActionRow(
                            icon = Icons.Outlined.VideoLibrary,
                            label = "Episodes",
                            onClick = { scope.launch { listState.animateScrollToItem(1) } }
                        )
                    }
                    NewflixDetailActionRow(
                        icon = if (isInLibrary) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                        label = if (isInLibrary) "In Library" else "Add to Library",
                        onClick = onToggleLibrary
                    )
                    if (moreLikeThis.isNotEmpty()) {
                        NewflixDetailActionRow(
                            icon = Icons.Outlined.GridView,
                            label = "More like this",
                            onClick = {
                                val target = if (isSeries && episodesForSeason.isNotEmpty()) 2 else 1
                                scope.launch { listState.animateScrollToItem(target) }
                            }
                        )
                    }
                    if (hasTrailer) {
                        NewflixDetailActionRow(
                            icon = Icons.Outlined.SmartDisplay,
                            label = "Trailer",
                            onClick = onTrailerClick
                        )
                    }
                }
            }

            // Episodes section for series
            if (isSeries && episodesForSeason.isNotEmpty()) {
                item(key = "nf_detail_episodes") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = NewflixDimens.SidePadding),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Episodes",
                                color = NewflixColors.TextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(8.dp))
                            LazyRow(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(seasons, key = { "season_$it" }) { season ->
                                    val selected = season == selectedSeason
                                    Surface(
                                        onClick = { onSeasonSelected(season) },
                                        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(16.dp)),
                                        colors = ClickableSurfaceDefaults.colors(
                                            containerColor = if (selected) NewflixColors.PillActive else Color.Transparent,
                                            focusedContainerColor = NewflixColors.KeyFill
                                        )
                                    ) {
                                        Text(
                                            text = "S$season",
                                            color = if (selected) Color.White else NewflixColors.TextSecondary,
                                            fontSize = 14.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }

                        val rowEdgePx = with(LocalDensity.current) { NewflixDimens.SidePadding.toPx() }
                        val rowBringIntoView = remember(rowEdgePx) { HorizontalEdgeBringIntoViewSpec(rowEdgePx) }
                        CompositionLocalProvider(LocalBringIntoViewSpec provides rowBringIntoView) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = NewflixDimens.SidePadding),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(
                                items = episodesForSeason,
                                key = { "ep_${it.id}" }
                            ) { video ->
                                val epProgress = if (video.season != null && video.episode != null) {
                                    episodeProgressMap[video.season to video.episode]
                                } else null
                                val frac = epProgress?.let { p ->
                                    when {
                                        p.progressPercent != null -> (p.progressPercent / 100f).coerceIn(0f, 1f)
                                        p.duration > 0L -> (p.position.toFloat() / p.duration.toFloat()).coerceIn(0f, 1f)
                                        else -> 0f
                                    }
                                } ?: 0f
                                NewflixEpisodeCard(
                                    video = video,
                                    fallbackThumb = meta.backdropUrl ?: meta.poster,
                                    progress = frac,
                                    onClick = { onEpisodeClick(video) }
                                )
                            }
                        }
                        }
                    }
                }
            }

            // More like this row
            if (moreLikeThis.isNotEmpty()) {
                item(key = "nf_detail_similar") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "More like this",
                            color = NewflixColors.TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = NewflixDimens.SidePadding)
                        )
                        val simEdgePx = with(LocalDensity.current) { NewflixDimens.SidePadding.toPx() }
                        val simBringIntoView = remember(simEdgePx) { HorizontalEdgeBringIntoViewSpec(simEdgePx) }
                        CompositionLocalProvider(LocalBringIntoViewSpec provides simBringIntoView) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = NewflixDimens.SidePadding),
                            horizontalArrangement = Arrangement.spacedBy(NewflixDimens.RowSpacing)
                        ) {
                            itemsIndexed(
                                items = moreLikeThis,
                                key = { i, item -> "nf_sim_${item.id}_$i" }
                            ) { _, item ->
                                NewflixPosterCard(
                                    item = item,
                                    width = 180.dp,
                                    height = 270.dp,
                                    onClick = {
                                        HeroBackdropState.update(item.backdropUrl ?: item.background ?: item.poster)
                                        onRelatedClick(item)
                                    }
                                )
                            }
                        }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun NewflixDetailActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Surface(
        onClick = onClick,
        modifier = Modifier
            .offset(x = (-10).dp)
            .onFocusChanged { focused = it.isFocused }
            .then(
                if (focused) Modifier.border(1.5.dp, NewflixColors.FocusBorder, shape)
                else Modifier
            ),
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            focusedContainerColor = NewflixColors.KeyFill
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (focused) Color.White else NewflixColors.TextSecondary,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                color = if (focused) Color.White else NewflixColors.TextPrimary.copy(alpha = 0.85f),
                fontSize = 15.sp,
                fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun NewflixEpisodeCard(
    video: Video,
    fallbackThumb: String?,
    progress: Float,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = Modifier.width(236.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier
                .width(236.dp)
                .height(133.dp)
                .onFocusChanged { focused = it.isFocused },
            shape = ClickableSurfaceDefaults.shape(shape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = NewflixColors.Surface,
                focusedContainerColor = NewflixColors.Surface
            ),
            border = ClickableSurfaceDefaults.border(
                border = Border.None,
                focusedBorder = Border(BorderStroke(2.dp, NewflixColors.FocusBorder), shape = shape)
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
        ) {
            Box(Modifier.fillMaxSize()) {
                AsyncImage(
                    model = video.thumbnail ?: fallbackThumb,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (progress > 0f) {
                    NewflixProgressBar(
                        progress = progress,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 7.dp)
                    )
                }
            }
        }
        val epLabel = buildString {
            if (video.episode != null) append("${video.episode}. ")
            append(video.title.ifBlank { "Episode ${video.episode ?: ""}" })
        }
        Text(
            text = epLabel,
            color = if (focused) Color.White else NewflixColors.TextPrimary.copy(alpha = 0.9f),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
