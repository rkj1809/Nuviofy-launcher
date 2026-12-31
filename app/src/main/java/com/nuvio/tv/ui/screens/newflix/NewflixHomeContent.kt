package com.nuvio.tv.ui.screens.newflix

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.size.Precision
import com.nuvio.tv.domain.model.CatalogRow
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.catalogRowLegacyKey
import com.nuvio.tv.ui.screens.home.HeroBackdropState
import com.nuvio.tv.ui.screens.home.ContinueWatchingItem
import com.nuvio.tv.ui.screens.home.HomeRow
import com.nuvio.tv.ui.screens.home.HomeUiState
import kotlinx.coroutines.launch

/**
 * Pure-black OLED Newflix Home screen inspired by Netflix TV / Nuviofy Newflix:
 * - Centered top pill nav bar (with VPN toggle + clock)
 * - Continue Watching row where the focused card expands smoothly into a 16:9 landscape card
 *   with bottom-left logo/title and Netflix-red (#E50914) progress bar
 * - Clean 4-5 up large vertical poster rows with crisp white 2dp focus outlines and zero blur.
 */
@Composable
fun NewflixHomeContent(
    uiState: HomeUiState,
    onNavigateToDetail: (String, String, String) -> Unit,
    onContinueWatchingClick: (ContinueWatchingItem) -> Unit,
    onCatalogItemLongPress: (MetaPreview, String) -> Unit = { _, _ -> },
    onLoadMoreCatalog: (CatalogRow) -> Unit = {},
    onRequestLazyCatalogLoad: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val firstContentRequester = remember { FocusRequester() }
    val focusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    var lastFocusedKey by rememberSaveable { mutableStateOf<String?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val cwItems = if (uiState.continueWatchingEnabled) uiState.continueWatchingItems else emptyList()
    val catalogRows = remember(uiState.homeRows, uiState.catalogRows) {
        val fromHomeRows = uiState.homeRows.mapNotNull { (it as? HomeRow.Catalog)?.row }
        (if (fromHomeRows.isNotEmpty()) fromHomeRows else uiState.catalogRows)
            .filter { it.items.isNotEmpty() }
    }
    val hasContent = cwItems.isNotEmpty() || catalogRows.isNotEmpty()

    fun requesterFor(key: String): FocusRequester = focusRequesters.getOrPut(key) { FocusRequester() }

    suspend fun restoreContentFocus() {
        withFrameNanos { }
        val saved = lastFocusedKey?.let { focusRequesters[it] }
        if (saved != null && runCatching { saved.requestFocus() }.isSuccess) return
        runCatching { firstContentRequester.requestFocus() }
    }

    LaunchedEffect(hasContent) {
        if (hasContent) restoreContentFocus()
    }

    DisposableEffect(lifecycleOwner, hasContent) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && hasContent) {
                scope.launch { restoreContentFocus() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NewflixColors.Background)
    ) {
        NewflixTopNav(activeTab = NewflixTab.HOME)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp)
        ) {
            if (cwItems.isNotEmpty()) {
                item(key = "newflix_cw") {
                    NewflixContinueWatchingRow(
                        items = cwItems,
                        firstFocusRequester = firstContentRequester,
                        requesterFor = ::requesterFor,
                        onItemFocused = { key -> lastFocusedKey = key },
                        onItemClick = onContinueWatchingClick
                    )
                }
            }

            itemsIndexed(
                items = catalogRows,
                key = { idx, row -> "nf_cat_${row.addonId}_${row.catalogId}_$idx" }
            ) { rowIndex, row ->
                NewflixCatalogRow(
                    row = row,
                    firstFocusRequester = if (cwItems.isEmpty() && rowIndex == 0) firstContentRequester else null,
                    requesterFor = ::requesterFor,
                    onItemFocused = { key -> lastFocusedKey = key },
                    onItemClick = { item ->
                        if (!item.id.startsWith("__placeholder_")) {
                            HeroBackdropState.update(item.backdropUrl ?: item.background ?: item.poster)
                            onNavigateToDetail(item.id, item.apiType, row.addonBaseUrl)
                        }
                    },
                    onItemLongPress = { item ->
                        if (!item.id.startsWith("__placeholder_")) {
                            onCatalogItemLongPress(item, row.addonBaseUrl)
                        }
                    },
                    onNearEnd = {
                        if (row.hasMore) onLoadMoreCatalog(row)
                    },
                    onRequestLazyLoad = {
                        onRequestLazyCatalogLoad(
                            catalogRowLegacyKey(
                                addonId = row.addonId,
                                type = row.apiType,
                                catalogId = row.catalogId
                            )
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun NewflixContinueWatchingRow(
    items: List<ContinueWatchingItem>,
    firstFocusRequester: FocusRequester,
    requesterFor: (String) -> FocusRequester,
    onItemFocused: (String) -> Unit,
    onItemClick: (ContinueWatchingItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Continue watching",
            color = NewflixColors.TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = NewflixDimens.SidePadding)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = NewflixDimens.SidePadding),
            horizontalArrangement = Arrangement.spacedBy(NewflixDimens.RowSpacing)
        ) {
            itemsIndexed(
                items = items,
                key = { i, item ->
                    when (item) {
                        is ContinueWatchingItem.InProgress -> "cw_ip_${item.progress.contentId}_${item.progress.videoId}_$i"
                        is ContinueWatchingItem.NextUp -> "cw_nu_${item.info.contentId}_${item.info.videoId}_$i"
                    }
                }
            ) { idx, item ->
                val itemKey = when (item) {
                    is ContinueWatchingItem.InProgress -> "cw_ip_${item.progress.contentId}_${item.progress.videoId}"
                    is ContinueWatchingItem.NextUp -> "cw_nu_${item.info.contentId}_${item.info.videoId}"
                }
                NewflixContinueWatchingCard(
                    item = item,
                    modifier = Modifier
                        .focusRequester(if (idx == 0) firstFocusRequester else requesterFor(itemKey)),
                    onFocused = { onItemFocused(itemKey) },
                    onClick = { onItemClick(item) }
                )
            }
        }
    }
}

@Composable
private fun NewflixContinueWatchingCard(
    item: ContinueWatchingItem,
    modifier: Modifier = Modifier,
    onFocused: () -> Unit = {},
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var focused by remember { mutableStateOf(false) }
    val width by animateDpAsState(
        targetValue = if (focused) NewflixDimens.CwExpandedWidth else NewflixDimens.CwCollapsedWidth,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "nfCwWidth"
    )
    val shape = RoundedCornerShape(NewflixDimens.CardCorner)

    val title: String
    val posterUrl: String?
    val backdropUrl: String?
    val logoUrl: String?
    val progress: Float
    when (item) {
        is ContinueWatchingItem.InProgress -> {
            val p = item.progress
            title = p.name
            posterUrl = p.poster ?: item.originalPoster
            backdropUrl = p.backdrop ?: item.episodeThumbnail ?: item.customLandscapePoster ?: posterUrl
            logoUrl = p.logo
            progress = when {
                p.progressPercent != null -> (p.progressPercent / 100f).coerceIn(0f, 1f)
                p.duration > 0L -> (p.position.toFloat() / p.duration.toFloat()).coerceIn(0f, 1f)
                else -> 0.05f
            }
        }
        is ContinueWatchingItem.NextUp -> {
            val n = item.info
            title = n.name
            posterUrl = n.poster ?: item.originalPoster
            backdropUrl = n.backdrop ?: n.thumbnail ?: item.customLandscapePoster ?: posterUrl
            logoUrl = n.logo
            progress = 0f
        }
    }

    val imageUrl = if (focused) backdropUrl else posterUrl

    Surface(
        onClick = {
            HeroBackdropState.update(backdropUrl ?: posterUrl)
            onClick()
        },
        modifier = modifier
            .width(width)
            .height(NewflixDimens.CwHeight)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            },
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = NewflixColors.Surface,
            focusedContainerColor = NewflixColors.Surface
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border.None,
            focusedBorder = Border(BorderStroke(NewflixDimens.FocusStroke, NewflixColors.FocusBorder), shape = shape)
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
    ) {
        Box(Modifier.fillMaxSize()) {
            AsyncImage(
                model = remember(imageUrl, focused) {
                    ImageRequest.Builder(context)
                        .data(imageUrl)
                        .size(if (focused) 852 else 392, 480)
                        .precision(Precision.INEXACT)
                        .build()
                },
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Bottom gradient for readability on focused card or when progress bar is visible
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(if (focused) 110.dp else 44.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                        )
                    )
            )

            if (focused) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, end = 16.dp, bottom = if (progress > 0f) 20.dp else 14.dp)
                ) {
                    if (!logoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = logoUrl,
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.BottomStart,
                            modifier = Modifier
                                .height(46.dp)
                                .fillMaxWidth(0.55f)
                        )
                    } else {
                        Text(
                            text = title,
                            color = NewflixColors.TextPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (progress > 0f) {
                NewflixProgressBar(
                    progress = progress,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
private fun NewflixCatalogRow(
    row: CatalogRow,
    firstFocusRequester: FocusRequester?,
    requesterFor: (String) -> FocusRequester,
    onItemFocused: (String) -> Unit,
    onItemClick: (MetaPreview) -> Unit,
    onItemLongPress: (MetaPreview) -> Unit,
    onNearEnd: () -> Unit,
    onRequestLazyLoad: () -> Unit
) {
    val isPlaceholderRow = row.items.firstOrNull()?.id?.startsWith("__placeholder_") == true
    if (isPlaceholderRow) {
        LaunchedEffect(row.addonId, row.apiType, row.catalogId) {
            onRequestLazyLoad()
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = row.catalogName,
            color = NewflixColors.TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = NewflixDimens.SidePadding)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = NewflixDimens.SidePadding),
            horizontalArrangement = Arrangement.spacedBy(NewflixDimens.RowSpacing)
        ) {
            itemsIndexed(
                items = row.items,
                key = { idx, item -> "nf_${row.catalogId}_${item.id}_$idx" }
            ) { idx, item ->
                val isPlaceholder = item.id.startsWith("__placeholder_")
                if (!isPlaceholder && idx >= row.items.size - 4) {
                    LaunchedEffect(row.catalogId, row.items.size) { onNearEnd() }
                }
                if (isPlaceholder) {
                    Box(
                        modifier = Modifier
                            .width(NewflixDimens.PosterWidth)
                            .height(NewflixDimens.PosterHeight)
                            .clip(RoundedCornerShape(NewflixDimens.CardCorner))
                            .background(NewflixColors.Surface)
                    )
                } else {
                    val itemKey = "nf_${row.catalogId}_${item.id}"
                    NewflixPosterCard(
                        item = item,
                        modifier = Modifier.focusRequester(
                            if (idx == 0 && firstFocusRequester != null) firstFocusRequester else requesterFor(itemKey)
                        ),
                        onFocused = { onItemFocused(itemKey) },
                        onClick = { onItemClick(item) },
                        onLongClick = { onItemLongPress(item) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun NewflixPosterCard(
    item: MetaPreview,
    modifier: Modifier = Modifier,
    width: Dp? = NewflixDimens.PosterWidth,
    height: Dp? = NewflixDimens.PosterHeight,
    onFocused: (() -> Unit)? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(NewflixDimens.CardCorner)
    val posterUrl = item.poster ?: item.rawPosterUrl ?: item.background
    val sizedModifier = modifier
        .then(if (width != null) Modifier.width(width) else Modifier)
        .then(if (height != null) Modifier.height(height) else Modifier)
        .then(if (onFocused != null) Modifier.onFocusChanged { if (it.isFocused) onFocused() } else Modifier)

    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = sizedModifier,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = NewflixColors.Surface,
            focusedContainerColor = NewflixColors.Surface
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border.None,
            focusedBorder = Border(BorderStroke(NewflixDimens.FocusStroke, NewflixColors.FocusBorder), shape = shape)
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
    ) {
        Box(Modifier.fillMaxSize()) {
            if (!posterUrl.isNullOrBlank()) {
                AsyncImage(
                    model = remember(posterUrl) {
                        ImageRequest.Builder(context)
                            .data(posterUrl)
                            .size(392, 588)
                            .precision(Precision.INEXACT)
                            .build()
                    },
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Text(
                        text = item.name,
                        color = NewflixColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun NewflixProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    trackColor: Color = NewflixColors.ProgressTrack
) {
    Box(
        modifier = modifier
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(NewflixColors.NetflixRed)
        )
    }
}
