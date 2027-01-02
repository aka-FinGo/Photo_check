package com.fingo.photocheck.ui.kids

import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.fingo.photocheck.R
import com.fingo.photocheck.model.MediaItem
import com.fingo.photocheck.model.MediaType
import com.fingo.photocheck.ui.theme.PhotoCheckThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class IndexedMediaItem(
    val globalIndex: Int,
    val item: MediaItem
)

private data class MediaDateGroup(
    val label: String,
    val items: List<IndexedMediaItem>
)

private fun groupMediaByDate(
    items: List<MediaItem>,
    todayLabel: String,
    yesterdayLabel: String
): List<MediaDateGroup> {
    if (items.isEmpty()) return emptyList()

    val todayCal = Calendar.getInstance()
    val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val monthFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

    val buckets = LinkedHashMap<String, MutableList<IndexedMediaItem>>()

    items.forEachIndexed { index, media ->
        val millis = if (media.dateAdded > 10_000_000_000L) media.dateAdded else media.dateAdded * 1000L
        val itemCal = Calendar.getInstance().apply { timeInMillis = millis }

        val label = when {
            itemCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                itemCal.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR) -> todayLabel
            itemCal.get(Calendar.YEAR) == yesterdayCal.get(Calendar.YEAR) &&
                itemCal.get(Calendar.DAY_OF_YEAR) == yesterdayCal.get(Calendar.DAY_OF_YEAR) -> yesterdayLabel
            else -> monthFormat.format(Date(millis)).replaceFirstChar { it.titlecase(Locale.getDefault()) }
        }

        buckets.getOrPut(label) { mutableListOf() }.add(IndexedMediaItem(index, media))
    }

    return buckets.map { (label, list) -> MediaDateGroup(label, list) }
}

@Composable
fun KidsSafeGalleryScreen(
    mediaList: List<MediaItem>,
    whitelistedAlbums: Set<String>,
    remainingSeconds: Long,
    isTimerExpired: Boolean,
    timerLimitMinutes: Int = 30,
    isScreenPinned: Boolean = false,
    showTwoMinWarning: Boolean = true,
    showQuickExtend: Boolean = true,
    onToggleScreenPinning: (Boolean) -> Unit = {},
    onRequestBiometricAuth: (title: String, onSuccess: () -> Unit) -> Unit = { _, s -> s() },
    onSetImmersiveMode: (Boolean) -> Unit = {},
    onGetVideoPosition: (Long) -> Long = { 0L },
    onSaveVideoPosition: (Long, Long) -> Unit = { _, _ -> },
    onOpenParentSettings: () -> Unit,
    onUnlockTimerRequest: () -> Unit,
    onExtendTimerMinutes: (Int) -> Unit = {}
) {
    val colorScheme = MaterialTheme.colorScheme
    val todayLabel = stringResource(R.string.kids_date_today)
    val yesterdayLabel = stringResource(R.string.kids_date_yesterday)

    var selectedTab by remember { mutableStateOf(KidsTab.FEED) }
    var selectedAlbumFilter by remember { mutableStateOf("BARCHASI") }
    var viewingItemIndex by remember { mutableStateOf<Int?>(null) }
    val gridState = rememberLazyGridState()
    val coroutineScope = rememberCoroutineScope()

    // Dismiss fullscreen viewer if bedtime sleep lock triggers
    LaunchedEffect(isTimerExpired) {
        if (isTimerExpired) {
            viewingItemIndex = null
        }
    }

    // Use immersive sticky fullscreen inside viewer or when screen is pinned;
    // restore normal OS bars when browsing unpinned.
    LaunchedEffect(viewingItemIndex, isScreenPinned) {
        onSetImmersiveMode(isScreenPinned || viewingItemIndex != null)
    }

    // Back from Albums tab returns to Feed cleanly instead of exiting app
    BackHandler(enabled = viewingItemIndex == null && !isTimerExpired && selectedTab == KidsTab.ALBUMS) {
        selectedTab = KidsTab.FEED
    }

    // Allowed media strictly limited to parent-whitelisted albums
    val allowedMedia = remember(mediaList, whitelistedAlbums) {
        if (whitelistedAlbums.isEmpty()) {
            mediaList
        } else {
            mediaList.filter { it.bucketName in whitelistedAlbums }
        }
    }

    val filteredMedia = remember(allowedMedia, selectedAlbumFilter) {
        if (selectedAlbumFilter == "BARCHASI") {
            allowedMedia
        } else {
            allowedMedia.filter { it.bucketName.equals(selectedAlbumFilter, ignoreCase = true) }
        }
    }

    val dateGroups = remember(filteredMedia, todayLabel, yesterdayLabel) {
        groupMediaByDate(filteredMedia, todayLabel, yesterdayLabel)
    }

    val availableTabs = remember(allowedMedia, whitelistedAlbums) {
        val albums = if (whitelistedAlbums.isEmpty()) {
            allowedMedia.map { it.bucketName }.filter { it.isNotBlank() }.distinct().sorted()
        } else {
            whitelistedAlbums.sorted()
        }
        listOf("BARCHASI") + albums
    }

    val albumsCount = remember(allowedMedia) {
        allowedMedia.map { it.bucketName }.filter { it.isNotBlank() }.distinct().size
    }

    // Reset filter if the currently selected album was removed from whitelist
    LaunchedEffect(availableTabs) {
        if (selectedAlbumFilter != "BARCHASI" && availableTabs.none { it.equals(selectedAlbumFilter, ignoreCase = true) }) {
            selectedAlbumFilter = "BARCHASI"
        }
    }

    // Map each global media index to its exact LazyVerticalGrid item index (accounting for headers & Bento row)
    val mediaIndexToGridSlot = remember(dateGroups) {
        val map = mutableMapOf<Int, Int>()
        var slot = 0
        dateGroups.forEachIndexed { groupIdx, group ->
            slot += 1 // date header
            val useBentoHero = groupIdx == 0 && group.items.size >= 3
            if (useBentoHero) {
                map[group.items[0].globalIndex] = slot
                map[group.items[1].globalIndex] = slot
                map[group.items[2].globalIndex] = slot
                slot += 1 // bento hero row
                group.items.drop(3).forEach { entry ->
                    map[entry.globalIndex] = slot
                    slot += 1
                }
            } else {
                group.items.forEach { entry ->
                    map[entry.globalIndex] = slot
                    slot += 1
                }
            }
        }
        map
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        if (isTimerExpired) {
            KidsSleepLockedScreen(
                onUnlock = onUnlockTimerRequest,
                showQuickExtend = showQuickExtend,
                onExtendMinutes = onExtendTimerMinutes
            )
        } else if (viewingItemIndex != null && filteredMedia.isNotEmpty()) {
            val initialIndex = viewingItemIndex!!.coerceIn(0, filteredMedia.size - 1)
            KidsSystemGalleryViewer(
                mediaList = filteredMedia,
                initialIndex = initialIndex,
                remainingSeconds = remainingSeconds,
                timerLimitMinutes = timerLimitMinutes,
                showTwoMinWarning = showTwoMinWarning,
                onGetVideoPosition = onGetVideoPosition,
                onSaveVideoPosition = onSaveVideoPosition,
                onClose = { lastIndex ->
                    viewingItemIndex = null
                    coroutineScope.launch {
                        val targetSlot = mediaIndexToGridSlot[lastIndex] ?: 0
                        gridState.scrollToItem(targetSlot.coerceAtLeast(0))
                    }
                }
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                KidsSafeHeader(
                    title = if (selectedTab == KidsTab.FEED) {
                        stringResource(R.string.kids_title_gallery)
                    } else {
                        stringResource(R.string.kids_title_albums)
                    },
                    subtitleOverride = if (selectedTab == KidsTab.ALBUMS) {
                        stringResource(R.string.kids_albums_count_format, albumsCount)
                    } else {
                        null
                    },
                    remainingSeconds = remainingSeconds,
                    timerLimitMinutes = timerLimitMinutes,
                    isScreenPinned = isScreenPinned,
                    onToggleScreenPinning = onToggleScreenPinning,
                    onRequestBiometricAuth = onRequestBiometricAuth,
                    onOpenSettings = onOpenParentSettings
                )

                // Soft 2-minute warning banner (toggleable in Parent Settings)
                val showLowTimeBanner = showTwoMinWarning && timerLimitMinutes > 0 && remainingSeconds in 1L..120L
                AnimatedVisibility(
                    visible = showLowTimeBanner,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    val warnTokens = PhotoCheckThemeTokens.colors
                    val formattedLeft = String.format(Locale.US, "%02d:%02d", remainingSeconds / 60, remainingSeconds % 60)
                    Surface(
                        color = warnTokens.warningSoft,
                        border = BorderStroke(1.dp, warnTokens.warning.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = warnTokens.warning,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.kids_two_min_warning_format, formattedLeft),
                                style = MaterialTheme.typography.labelMedium,
                                color = warnTokens.warning
                            )
                        }
                    }
                }

                if (selectedTab == KidsTab.ALBUMS) {
                    KidsAlbumCardsView(
                        mediaList = allowedMedia,
                        onAlbumClick = { albumName ->
                            selectedAlbumFilter = albumName
                            selectedTab = KidsTab.FEED
                        },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    // Whitelisted Album Filter Pills
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(availableTabs) { tab ->
                            val isSelected = tab.equals(selectedAlbumFilter, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = if (isSelected) colorScheme.onBackground else colorScheme.surfaceVariant,
                                border = if (isSelected) null else BorderStroke(1.dp, PhotoCheckThemeTokens.colors.border),
                                modifier = Modifier
                                    .height(36.dp)
                                    .clickable { selectedAlbumFilter = tab }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (tab == "BARCHASI") stringResource(R.string.kids_filter_all) else tab,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) colorScheme.background else colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Date-grouped Bento Media Grid
                    if (filteredMedia.isNotEmpty()) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            state = gridState,
                            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 108.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            dateGroups.forEachIndexed { groupIdx, group ->
                                item(
                                    key = "header_${group.label}",
                                    span = { GridItemSpan(3) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                start = 2.dp,
                                                end = 2.dp,
                                                top = if (groupIdx == 0) 2.dp else 14.dp,
                                                bottom = 4.dp
                                            ),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = group.label,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colorScheme.onBackground
                                        )
                                        Text(
                                            text = stringResource(R.string.kids_files_count_format, group.items.size),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // Featured Bento highlight row on the first group when 3+ items exist
                                val useBentoHero = groupIdx == 0 && group.items.size >= 3
                                val gridItems = if (useBentoHero) group.items.drop(3) else group.items

                                if (useBentoHero) {
                                    item(
                                        key = "bento_${group.label}",
                                        span = { GridItemSpan(3) }
                                    ) {
                                        KidsBentoHeroRow(
                                            hero = group.items[0],
                                            topSide = group.items[1],
                                            bottomSide = group.items[2],
                                            onOpenIndex = { viewingItemIndex = it }
                                        )
                                    }
                                }

                                itemsIndexed(
                                    items = gridItems,
                                    key = { _, entry -> entry.item.id }
                                ) { _, entry ->
                                    KidsMediaGridTile(
                                        item = entry.item,
                                        cornerRadius = 14.dp,
                                        onClick = { viewingItemIndex = entry.globalIndex }
                                    )
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(bottom = 96.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(28.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = colorScheme.surfaceVariant,
                                    modifier = Modifier.size(72.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.PhotoLibrary,
                                            contentDescription = null,
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = stringResource(R.string.kids_empty_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colorScheme.onBackground,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.kids_empty_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Detached Floating Frosted-Glass Pill Bar (clean 2-tab capsule — no duplicate lock button)
            KidsFloatingNavBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun KidsBentoHeroRow(
    hero: IndexedMediaItem,
    topSide: IndexedMediaItem,
    bottomSide: IndexedMediaItem,
    onOpenIndex: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(228.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(2f)
                .fillMaxSize()
        ) {
            KidsMediaGridTile(
                item = hero.item,
                cornerRadius = 20.dp,
                showCaptionOverlay = true,
                onClick = { onOpenIndex(hero.globalIndex) },
                modifier = Modifier.fillMaxSize()
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            KidsMediaGridTile(
                item = topSide.item,
                cornerRadius = 16.dp,
                onClick = { onOpenIndex(topSide.globalIndex) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
            KidsMediaGridTile(
                item = bottomSide.item,
                cornerRadius = 16.dp,
                onClick = { onOpenIndex(bottomSide.globalIndex) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

@Composable
private fun KidsMediaGridTile(
    item: MediaItem,
    cornerRadius: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.aspectRatio(1f),
    showCaptionOverlay: Boolean = false
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(cornerRadius)
    val imageRequest = remember(item.uri, item.mediaType) {
        ImageRequest.Builder(context)
            .data(item.uri)
            .apply {
                if (item.mediaType == MediaType.VIDEO) {
                    videoFrameMillis(1000L)
                    decoderFactory(VideoFrameDecoder.Factory())
                }
            }
            .crossfade(true)
            .build()
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = item.displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        if (showCaptionOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.58f))
                        )
                    )
            )
            Text(
                text = item.bucketName.ifBlank { item.displayName },
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            )
        }

        if (item.mediaType == MediaType.VIDEO) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.Black.copy(alpha = 0.62f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(if (showCaptionOverlay) 10.dp else 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    if (item.formattedDuration.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = item.formattedDuration,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

// 1:1 System Gallery (Mi Gallery Style) Swipeable Fullscreen Viewer with Zoom
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KidsSystemGalleryViewer(
    mediaList: List<MediaItem>,
    initialIndex: Int,
    remainingSeconds: Long = 0L,
    timerLimitMinutes: Int = 30,
    showTwoMinWarning: Boolean = true,
    onGetVideoPosition: (Long) -> Long = { 0L },
    onSaveVideoPosition: (Long, Long) -> Unit = { _, _ -> },
    onClose: (lastViewedIndex: Int) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, (mediaList.size - 1).coerceAtLeast(0)),
        pageCount = { mediaList.size }
    )
    var showControls by remember { mutableStateOf(true) }
    var isVideoTouchLocked by remember { mutableStateOf(false) }

    // Reset touch lock if user leaves a video page
    LaunchedEffect(pagerState.currentPage) {
        if (mediaList.getOrNull(pagerState.currentPage)?.mediaType != MediaType.VIDEO) {
            isVideoTouchLocked = false
        }
    }

    // Intercept hardware / gesture back button (ignored while video touch lock is active)
    BackHandler {
        if (!isVideoTouchLocked) {
            onClose(pagerState.currentPage)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Fullscreen Horizontal Pager (swipe disabled while toddler touch lock is active)
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !isVideoTouchLocked,
            modifier = Modifier.fillMaxSize(),
            key = { page -> mediaList[page].id }
        ) { page ->
            val item = mediaList[page]
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (item.mediaType == MediaType.VIDEO) {
                    val savedPos = remember(item.id) { onGetVideoPosition(item.id) }
                    KidsVideoPlayer(
                        uri = item.uri,
                        initialPositionMs = savedPos,
                        onSavePosition = { posMs -> onSaveVideoPosition(item.id, posMs) },
                        isTouchLocked = isVideoTouchLocked,
                        onToggleTouchLock = { locked ->
                            isVideoTouchLocked = locked
                            if (locked) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        }
                    )
                } else {
                    KidsZoomableImage(
                        model = item.uri,
                        contentDescription = item.displayName,
                        onSingleTap = { showControls = !showControls }
                    )
                }
            }
        }

        // Frosted Glass Top Bar (hidden while video touch lock is active)
        AnimatedVisibility(
            visible = showControls && !isVideoTouchLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onClose(pagerState.currentPage) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBackIosNew,
                        contentDescription = "Ortga",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier.height(38.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${mediaList.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.size(48.dp))
            }
        }

        // Soft 2-minute warning pill inside viewer
        val showViewerWarning = showTwoMinWarning && timerLimitMinutes > 0 && remainingSeconds in 1L..120L && !isVideoTouchLocked
        AnimatedVisibility(
            visible = showViewerWarning,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 72.dp)
        ) {
            val formattedLeft = String.format(Locale.US, "%02d:%02d", remainingSeconds / 60, remainingSeconds % 60)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF78350F).copy(alpha = 0.88f),
                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = Color(0xFFFDE047),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.kids_two_min_warning_format, formattedLeft),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFFEF3C7)
                    )
                }
            }
        }

        // Subtle 2-second press-and-hold unlock pill when video touch lock is active
        if (isVideoTouchLocked) {
            var isHoldingUnlock by remember { mutableStateOf(false) }
            val unlockProgress by animateFloatAsState(
                targetValue = if (isHoldingUnlock) 1f else 0f,
                animationSpec = if (isHoldingUnlock) {
                    tween(durationMillis = 2000, easing = LinearEasing)
                } else {
                    tween(durationMillis = 150)
                },
                label = "videoTouchUnlockProgress"
            )
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Black.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 16.dp, end = 16.dp)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            isHoldingUnlock = true
                            var unlocked = false
                            val job = coroutineScope.launch {
                                delay(2000L)
                                unlocked = true
                                isHoldingUnlock = false
                                isVideoTouchLocked = false
                                showControls = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            waitForUpOrCancellation()
                            if (!unlocked) {
                                job.cancel()
                                isHoldingUnlock = false
                            }
                        }
                    }
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = Color(0xFFFDE047),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.video_touch_unlock_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                    if (unlockProgress > 0.01f) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(136.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.2f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(unlockProgress)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(0xFFFDE047))
                            )
                        }
                    }
                }
            }
        }

        // Floating Left Navigation Arrow (Previous)
        AnimatedVisibility(
            visible = showControls && !isVideoTouchLocked && pagerState.currentPage > 0,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 12.dp)
        ) {
            IconButton(
                onClick = {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBackIosNew,
                    contentDescription = "Oldingi",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Floating Right Navigation Arrow (Next)
        AnimatedVisibility(
            visible = showControls && !isVideoTouchLocked && pagerState.currentPage < mediaList.size - 1,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp)
        ) {
            IconButton(
                onClick = {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowForwardIos,
                    contentDescription = "Keyingi",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// Pinch-to-zoom (2-finger) & Smooth Double-tap Zoom In / Zoom Out (unconsumed horizontal swipe so HorizontalPager swipes freely)
@Composable
fun KidsZoomableImage(
    model: Any?,
    contentDescription: String?,
    onSingleTap: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    // Tap tracking
    var lastTapTime by remember { mutableLongStateOf(0L) }
    var lastTapPos by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downTime = System.currentTimeMillis()
                    val downPos = down.position
                    var pastTouchSlop = false
                    val touchSlop = viewConfiguration.touchSlop

                    do {
                        val event = awaitPointerEvent()
                        val pointerCount = event.changes.size

                        if (pointerCount >= 2) {
                            // 2-finger Pinch Zoom
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val newScale = (scale * zoomChange).coerceIn(1f, 4.5f)
                            scale = newScale

                            if (newScale > 1.05f) {
                                val maxOffsetX = 900f * (newScale - 1f)
                                val maxOffsetY = 900f * (newScale - 1f)
                                offset = Offset(
                                    x = (offset.x + panChange.x * newScale).coerceIn(-maxOffsetX, maxOffsetX),
                                    y = (offset.y + panChange.y * newScale).coerceIn(-maxOffsetY, maxOffsetY)
                                )
                            } else {
                                scale = 1f
                                offset = Offset.Zero
                            }
                            event.changes.forEach { it.consume() }
                        } else if (pointerCount == 1 && scale > 1.05f) {
                            // 1-finger pan while zoomed in: consume event so Pager doesn't swipe
                            val panChange = event.calculatePan()
                            val maxOffsetX = 900f * (scale - 1f)
                            val maxOffsetY = 900f * (scale - 1f)
                            offset = Offset(
                                x = (offset.x + panChange.x).coerceIn(-maxOffsetX, maxOffsetX),
                                y = (offset.y + panChange.y).coerceIn(-maxOffsetY, maxOffsetY)
                            )
                            event.changes.forEach { it.consume() }
                        } else {
                            // 1 finger and NOT zoomed:
                            // CRITICAL: DO NOT CONSUME!
                            // HorizontalPager will detect horizontal drag and swipe between photos smoothly!
                            val currentPos = event.changes.firstOrNull()?.position ?: downPos
                            if ((currentPos - downPos).getDistance() > touchSlop) {
                                pastTouchSlop = true
                            }
                        }
                    } while (event.changes.any { it.pressed })

                    // Gesture ended (all pointers lifted)
                    val upTime = System.currentTimeMillis()
                    val tapDuration = upTime - downTime

                    if (!pastTouchSlop && tapDuration < 300L) {
                        // It was a tap (not a drag)!
                        val timeSinceLast = upTime - lastTapTime
                        val distSinceLast = (downPos - lastTapPos).getDistance()

                        if (timeSinceLast in 40L..350L && distSinceLast < 100f) {
                            // DOUBLE TAP!
                            lastTapTime = 0L // reset so next tap is fresh
                            coroutineScope.launch {
                                if (scale > 1.15f) {
                                    // Smooth Zoom Out to 1f
                                    val startScale = scale
                                    val startOffsetX = offset.x
                                    val startOffsetY = offset.y
                                    androidx.compose.animation.core.animate(
                                        initialValue = 0f,
                                        targetValue = 1f,
                                        animationSpec = androidx.compose.animation.core.tween(
                                            durationMillis = 250,
                                            easing = androidx.compose.animation.core.FastOutSlowInEasing
                                        )
                                    ) { fraction, _ ->
                                        scale = startScale + (1f - startScale) * fraction
                                        offset = Offset(
                                            x = startOffsetX * (1f - fraction),
                                            y = startOffsetY * (1f - fraction)
                                        )
                                    }
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    // Smooth Zoom In to 2.5f
                                    val targetScale = 2.5f
                                    val startScale = scale
                                    androidx.compose.animation.core.animate(
                                        initialValue = 0f,
                                        targetValue = 1f,
                                        animationSpec = androidx.compose.animation.core.tween(
                                            durationMillis = 250,
                                            easing = androidx.compose.animation.core.FastOutSlowInEasing
                                        )
                                    ) { fraction, _ ->
                                        scale = startScale + (targetScale - startScale) * fraction
                                    }
                                    scale = targetScale
                                }
                            }
                        } else {
                            // Potential SINGLE TAP
                            lastTapTime = upTime
                            lastTapPos = downPos
                            coroutineScope.launch {
                                kotlinx.coroutines.delay(350L)
                                if (lastTapTime == upTime) {
                                    onSingleTap()
                                }
                            }
                        }
                    }

                    if (scale <= 1.05f) {
                        scale = 1f
                        offset = Offset.Zero
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
        )
    }
}

// Built-in Native Android Video Player with Interactive Timeline for Kids
@Composable
fun KidsVideoPlayer(
    uri: Uri,
    initialPositionMs: Long = 0L,
    onSavePosition: (Long) -> Unit = {},
    isTouchLocked: Boolean = false,
    onToggleTouchLock: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentPositionMs by remember { mutableLongStateOf(initialPositionMs) }
    var totalDurationMs by remember { mutableLongStateOf(0L) }
    var showControls by remember { mutableStateOf(true) }
    var didResumeHint by remember { mutableStateOf(false) }
    var hasRestoredPosition by remember(uri) { mutableStateOf(false) }

    val previewRequest = remember(uri) {
        ImageRequest.Builder(context)
            .data(uri)
            .videoFrameMillis(1000L)
            .decoderFactory(VideoFrameDecoder.Factory())
            .crossfade(true)
            .build()
    }

    // Live progress tracker loop & periodic resume position save (every ~2s)
    LaunchedEffect(videoViewRef, isPlaying) {
        var tick = 0
        while (true) {
            videoViewRef?.let { vv ->
                try {
                    val pos = vv.currentPosition.toLong().coerceAtLeast(0L)
                    val dur = vv.duration.toLong()
                    if (dur > 0) totalDurationMs = dur
                    isPlaying = vv.isPlaying
                    if (vv.isPlaying || pos > 0L) {
                        currentPositionMs = pos
                    }
                    tick++
                    if (vv.isPlaying && tick % 8 == 0 && pos >= 2000L && (dur <= 0L || pos < dur - 3000L)) {
                        onSavePosition(pos)
                    }
                } catch (_: Exception) {
                    // ignore
                }
            }
            kotlinx.coroutines.delay(250L)
        }
    }

    // Save position cleanly when exiting or swiping away
    DisposableEffect(uri) {
        onDispose {
            val dur = totalDurationMs
            val pos = currentPositionMs
            if (dur > 0L && pos >= dur - 3000L) {
                onSavePosition(0L)
            } else {
                onSavePosition(pos)
            }
        }
    }

    // Fade out resume hint pill after 2.5s
    LaunchedEffect(didResumeHint) {
        if (didResumeHint) {
            kotlinx.coroutines.delay(2500L)
            didResumeHint = false
        }
    }

    // Auto-hide controls after 3.5s
    LaunchedEffect(showControls, isPlaying) {
        if (showControls && isPlaying) {
            kotlinx.coroutines.delay(3500L)
            showControls = false
        }
    }

    fun formatTime(ms: Long): String {
        val totalSec = ms / 1000
        val m = totalSec / 60
        val s = totalSec % 60
        return String.format("%02d:%02d", m, s)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(isTouchLocked) {
                if (isTouchLocked) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downPos = down.position
                    val downTime = System.currentTimeMillis()
                    var moved = false
                    val touchSlop = viewConfiguration.touchSlop
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.any { (it.position - downPos).getDistance() > touchSlop }) {
                            moved = true
                        }
                    } while (event.changes.any { it.pressed })
                    if (!moved && System.currentTimeMillis() - downTime < 300L) {
                        showControls = !showControls
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { ctx ->
                VideoView(ctx).apply {
                    setVideoURI(uri)
                    setOnPreparedListener { mp ->
                        mp.isLooping = true
                        val dur = duration.toLong()
                        totalDurationMs = dur
                        if (!hasRestoredPosition && initialPositionMs >= 2000L && dur > 5000L && initialPositionMs < dur - 3000L) {
                            seekTo(initialPositionMs.toInt())
                            currentPositionMs = initialPositionMs
                            didResumeHint = true
                            hasRestoredPosition = true
                        }
                        if (isPlaying) {
                            start()
                        }
                    }
                    setOnCompletionListener {
                        isPlaying = false
                        onSavePosition(0L)
                    }
                    videoViewRef = this
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Video Preview Backdrop until video is actively playing
        if (!isPlaying) {
            AsyncImage(
                model = previewRequest,
                contentDescription = "Video Preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Subtle resume pill
        AnimatedVisibility(
            visible = didResumeHint && !isTouchLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 148.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Black.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
            ) {
                Text(
                    text = stringResource(R.string.video_resumed_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Center Play/Pause Overlay Button
        AnimatedVisibility(
            visible = (showControls || !isPlaying) && !isTouchLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            IconButton(
                onClick = {
                    videoViewRef?.let { vv ->
                        if (vv.isPlaying) {
                            vv.pause()
                            isPlaying = false
                            onSavePosition(vv.currentPosition.toLong().coerceAtLeast(0L))
                        } else {
                            vv.start()
                            isPlaying = true
                        }
                        showControls = true
                    }
                },
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0F172A).copy(alpha = 0.85f))
                    .border(2.dp, Color(0xFF38BDF8), CircleShape)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "To'xtatish" else "Ijro",
                    tint = Color(0xFFFDE047),
                    modifier = Modifier.size(42.dp)
                )
            }
        }

        // Bottom Interactive Timeline & Controls Bar (with Touch Lock button)
        AnimatedVisibility(
            visible = (showControls || !isPlaying) && !isTouchLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp, start = 16.dp, end = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF0F1420).copy(alpha = 0.88f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatTime(currentPositionMs),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Slider(
                            value = if (totalDurationMs > 0) currentPositionMs.toFloat() else 0f,
                            onValueChange = { newPos ->
                                currentPositionMs = newPos.toLong()
                                videoViewRef?.seekTo(newPos.toInt())
                            },
                            valueRange = 0f..(totalDurationMs.toFloat().coerceAtLeast(1f)),
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF38BDF8),
                                activeTrackColor = Color(0xFF38BDF8),
                                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatTime(totalDurationMs),
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                videoViewRef?.let { vv ->
                                    val newPos = (vv.currentPosition - 10000).coerceAtLeast(0)
                                    vv.seekTo(newPos)
                                }
                            }
                        ) {
                            Icon(Icons.Default.Replay10, contentDescription = "10s ortga", tint = Color.White)
                        }

                        IconButton(
                            onClick = {
                                videoViewRef?.let { vv ->
                                    if (vv.isPlaying) {
                                        vv.pause()
                                        isPlaying = false
                                        onSavePosition(vv.currentPosition.toLong().coerceAtLeast(0L))
                                    } else {
                                        vv.start()
                                        isPlaying = true
                                    }
                                }
                            }
                        ) {
                            Icon(
                                if (isPlaying) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                                contentDescription = "Play/Pause",
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                videoViewRef?.let { vv ->
                                    val newPos = (vv.currentPosition + 10000).coerceAtMost(vv.duration)
                                    vv.seekTo(newPos)
                                }
                            }
                        ) {
                            Icon(Icons.Default.Forward10, contentDescription = "10s oldinga", tint = Color.White)
                        }

                        // Toddler Touch Lock button
                        IconButton(
                            onClick = { onToggleTouchLock(true) }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = stringResource(R.string.video_touch_lock),
                                tint = Color(0xFFFDE047)
                            )
                        }
                    }
                }
            }
        }

        // Transparent touch-consuming overlay while toddler Touch Lock is enabled
        if (isTouchLocked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitPointerEvent().changes.forEach { it.consume() }
                        }
                    }
            )
        }
    }
}

@Composable
fun KidsSafeHeader(
    remainingSeconds: Long,
    timerLimitMinutes: Int = 30,
    isScreenPinned: Boolean = false,
    onToggleScreenPinning: (Boolean) -> Unit = {},
    onRequestBiometricAuth: (title: String, onSuccess: () -> Unit) -> Unit = { _, s -> s() },
    onOpenSettings: () -> Unit,
    title: String = stringResource(R.string.kids_title_gallery),
    subtitleOverride: String? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val tokens = PhotoCheckThemeTokens.colors
    val isUnlimited = timerLimitMinutes <= 0
    val isLowTime = !isUnlimited && remainingSeconds < 180
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val formattedTime = if (isUnlimited) {
        stringResource(R.string.kids_timer_unlimited)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 8.dp, bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            // Left: Editorial title with hidden 1.5s hold gesture to open Parent Settings
            val haptic = LocalHapticFeedback.current
            val holdScope = rememberCoroutineScope()
            var isHoldingParent by remember { mutableStateOf(false) }
            val holdProgress by animateFloatAsState(
                targetValue = if (isHoldingParent) 1f else 0f,
                animationSpec = if (isHoldingParent) {
                    tween(durationMillis = 1500, easing = LinearEasing)
                } else {
                    tween(durationMillis = 160)
                },
                label = "parentHoldProgress"
            )
            val parentHoldHint = "Ota-ona sozlamalarini ochish uchun 1.5 soniya bosib turing"

            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = parentHoldHint }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            isHoldingParent = true
                            var triggered = false
                            val timerJob = holdScope.launch {
                                delay(1500L)
                                triggered = true
                                isHoldingParent = false
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOpenSettings()
                            }
                            waitForUpOrCancellation()
                            if (!triggered) {
                                timerJob.cancel()
                                isHoldingParent = false
                            }
                        }
                    }
            ) {
                if (subtitleOverride != null) {
                    Text(
                        text = subtitleOverride,
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isScreenPinned) tokens.success else colorScheme.primary)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isScreenPinned) {
                                stringResource(R.string.kids_status_pinned)
                            } else {
                                stringResource(R.string.kids_status_safe)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isScreenPinned) tokens.success else colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // Subtle hairline progress bar visible only while parent holds the title for 1.5s
                Box(
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .width(84.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (holdProgress > 0.01f) colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent
                        )
                ) {
                    if (holdProgress > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(holdProgress)
                                .clip(RoundedCornerShape(2.dp))
                                .background(colorScheme.primary)
                        )
                    }
                }
            }

            // Right: Compact pill controls (no visible settings button — hold title 1.5s!)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Screen Pinning toggle chip
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (isScreenPinned) tokens.successSoft else colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (isScreenPinned) tokens.success.copy(alpha = 0.4f) else tokens.border
                    ),
                    modifier = Modifier
                        .size(40.dp)
                        .clickable {
                            val actionTitle = if (isScreenPinned) "Qadashni bekor qilish" else "Ilovani ekranga qadash"
                            onRequestBiometricAuth(actionTitle) {
                                onToggleScreenPinning(!isScreenPinned)
                            }
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isScreenPinned) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = if (isScreenPinned) {
                                stringResource(R.string.kids_pinned_label)
                            } else {
                                stringResource(R.string.kids_pin_action)
                            },
                            tint = if (isScreenPinned) tokens.success else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Live countdown timer pill
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (isLowTime) tokens.dangerSoft else colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (isLowTime) colorScheme.error.copy(alpha = 0.5f) else tokens.border
                    ),
                    modifier = Modifier.height(40.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = if (isUnlimited) Icons.Rounded.AllInclusive else Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = if (isLowTime) colorScheme.error else tokens.warning,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isLowTime) colorScheme.error else colorScheme.onBackground,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Slim pinned status ribbon
        AnimatedVisibility(
            visible = isScreenPinned,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                color = tokens.successSoft,
                border = BorderStroke(1.dp, tokens.success.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = tokens.success,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.kids_pinned_banner),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = tokens.success,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.kids_unpin_action),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.success,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onRequestBiometricAuth("Qadashni bekor qilish") {
                                    onToggleScreenPinning(false)
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
