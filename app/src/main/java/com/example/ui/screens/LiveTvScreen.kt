package com.example.ui.screens

import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.local.ProfileCategoryConfigEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.translation.LocalMetadataTranslator
import com.example.localization.PlexoStrings
import com.example.model.CategoryOrderHelper
import com.example.model.ChannelEpgSummary
import com.example.model.EpgProgram
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.PlayerEngineMode
import com.example.ui.components.AquaButton
import com.example.ui.components.AquaIconButton
import com.example.ui.components.AquaPalette
import com.example.ui.components.AquaStyle
import com.example.ui.components.LocalMeasuredResolutions
import com.example.ui.components.SectionSearchBar
import com.example.ui.components.aquaGlassBorder
import com.example.ui.components.aquaLiquidSurface
import com.example.ui.components.filterAndRankSectionItems
import com.example.model.PlexoProfileMode
import com.example.player.PlayerTelemetry
import com.example.player.PlexoPlayerFactory
import com.example.ui.components.tvFocusHighlight
import com.example.ui.state.LiveTvCursorState
import com.example.ui.state.rememberOneShotFocusRestorer
import com.example.ui.state.rememberPageFocus
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlexoCrimson
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveTvScreen(
    strings: PlexoStrings,
    catalog: List<MediaItem>,
    categoryConfigs: List<ProfileCategoryConfigEntity>,
    favoriteIds: Set<String>,
    watchHistory: List<WatchHistoryEntity> = emptyList(),
    isKidsMode: Boolean = false,
    profileMode: PlexoProfileMode = PlexoProfileMode.ORIGINAL,
    playerEngine: PlayerEngineMode = PlayerEngineMode.ULTRA_4K,
    epgMap: Map<String, ChannelEpgSummary> = emptyMap(),
    scheduledReminderIds: Set<String> = emptySet(),
    lockedCategories: Set<String> = emptySet(),
    unlockedCategories: Set<String> = emptySet(),
    initialChannelId: String? = null,
    initialCategory: String? = null,
    cursorState: LiveTvCursorState? = null,
    bouquetListState: LazyListState = cursorState?.bouquetListState ?: rememberLazyListState(),
    channelListState: LazyListState = cursorState?.channelListState ?: rememberLazyListState(),
    onBack: () -> Unit = {},
    onOpenSmartSearch: () -> Unit = {},
    onPreviewChannelChanged: (MediaItem) -> Unit = {},
    onLoadEpgForChannels: (List<MediaItem>) -> Unit = {},
    onToggleReminder: (MediaItem, EpgProgram) -> Unit = { _, _ -> },
    onRequestUnlockCategory: (String) -> Unit = {},
    onPlayChannel: (MediaItem) -> Unit,
    onResolutionMeasured: (mediaId: String, width: Int, height: Int) -> Unit = { _, _, _ -> },
    onToggleFavorite: (String) -> Unit,
) {
    val context = LocalContext.current
    val favFilterKey = "__LIVE_FAVORITES__"
    val recentFilterKey = "__LIVE_RECENTLY_WATCHED__"
    val recentLiveTimestampMap = remember(watchHistory) {
        val map = LinkedHashMap<String, Long>()
        for (entry in watchHistory) {
            if (entry.mediaType == MediaType.LIVE.name) {
                val prev = map[entry.mediaId]
                if (prev == null || entry.lastWatchedAt > prev) {
                    map[entry.mediaId] = entry.lastWatchedAt
                }
            }
        }
        map
    }
    fun computeLiveSnapshot(
        items: List<MediaItem>,
        configs: List<ProfileCategoryConfigEntity>,
        favIds: Set<String>,
        recentIds: Set<String>,
        locked: Set<String>,
        unlocked: Set<String>,
        allLabel: String,
        favTitle: String,
        recentTitle: String,
    ): Triple<List<MediaItem>, List<MediaItem>, List<Triple<String, String, Int>>> {
        val chList = if (items.all { it.type == MediaType.LIVE }) items else items.filter { it.type == MediaType.LIVE }
        val counts = LinkedHashMap<String, Int>(64)
        val visible = ArrayList<MediaItem>(chList.size)
        var favCount = 0
        var recentCount = 0
        val noLocks = locked.isEmpty()
        for (ch in chList) {
            val cat = ch.categoryName.trim()
            counts[cat] = (counts[cat] ?: 0) + 1
            if (noLocks || cat !in locked || cat in unlocked) {
                visible.add(ch)
                if (favIds.isNotEmpty() && ch.id in favIds) {
                    favCount++
                }
                if (recentIds.isNotEmpty() && ch.id in recentIds) {
                    recentCount++
                }
            }
        }
        val orderedCats = CategoryOrderHelper.orderedVisibleCategories(chList, configs, MediaType.LIVE)
        val entries = buildList(orderedCats.size + 3) {
            add(Triple(recentFilterKey, recentTitle, recentCount))
            add(Triple(favFilterKey, favTitle, favCount))
            add(Triple(allLabel, allLabel, visible.size))
            orderedCats.forEach { cat ->
                add(Triple(cat, cat, counts[cat] ?: 0))
            }
        }
        return Triple(chList, visible, entries)
    }

    val initialPreparedLive = remember {
        if (catalog.size <= 15_000) {
            computeLiveSnapshot(
                items = catalog,
                configs = categoryConfigs,
                favIds = favoriteIds,
                recentIds = recentLiveTimestampMap.keys,
                locked = lockedCategories,
                unlocked = unlockedCategories,
                allLabel = strings.allLabel,
                favTitle = strings.channelFavoritesTitle,
                recentTitle = strings.recentlyWatchedChannelsTitle,
            )
        } else {
            Triple(
                emptyList(),
                emptyList(),
                listOf(
                    Triple(recentFilterKey, strings.recentlyWatchedChannelsTitle, 0),
                    Triple(favFilterKey, strings.channelFavoritesTitle, 0),
                    Triple(strings.allLabel, strings.allLabel, 0),
                ),
            )
        }
    }
    val preparedLive by produceState(
        initialValue = initialPreparedLive,
        catalog,
        categoryConfigs,
        favoriteIds,
        recentLiveTimestampMap,
        lockedCategories,
        unlockedCategories,
        strings.allLabel,
        strings.channelFavoritesTitle,
        strings.recentlyWatchedChannelsTitle,
    ) {
        value = withContext(Dispatchers.Default) {
            computeLiveSnapshot(
                items = catalog,
                configs = categoryConfigs,
                favIds = favoriteIds,
                recentIds = recentLiveTimestampMap.keys,
                locked = lockedCategories,
                unlocked = unlockedCategories,
                allLabel = strings.allLabel,
                favTitle = strings.channelFavoritesTitle,
                recentTitle = strings.recentlyWatchedChannelsTitle,
            )
        }
    }
    val channels = preparedLive.first
    val visibleChannels = preparedLive.second
    val bouquetEntries = preparedLive.third

    val savedChannelFallbackCat = remember(initialChannelId, initialCategory, channels) {
        initialCategory?.trim()?.takeIf { it.isNotBlank() }
            ?: initialChannelId?.let { id -> channels.firstOrNull { it.id == id }?.categoryName?.trim() }
    }

    val liveScrollScope = rememberCoroutineScope()
    var bouquetSwitchNonce by remember { mutableIntStateOf(0) }
    var selectedCategory by remember(strings.allLabel, savedChannelFallbackCat) {
        val validCat = savedChannelFallbackCat?.takeIf { cat -> bouquetEntries.any { it.first == cat } }
        mutableStateOf(validCat ?: strings.allLabel)
    }
    LaunchedEffect(bouquetEntries, strings.allLabel) {
        if (bouquetEntries.none { it.first == selectedCategory }) {
            selectedCategory = strings.allLabel
        }
    }
    var localShowListsOverlay by remember { mutableStateOf(cursorState?.showListsOverlay ?: true) }
    val showListsOverlay = cursorState?.showListsOverlay ?: localShowListsOverlay
    val setShowListsOverlay: (Boolean) -> Unit = { next ->
        if (cursorState != null) cursorState.showListsOverlay = next else localShowListsOverlay = next
    }

    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val isSearchFiltering = searchQuery.trim().length >= 2

    BackHandler(enabled = showSearchBar) {
        searchQuery = ""
        showSearchBar = false
    }

    val recentLiveChannels = remember(visibleChannels, recentLiveTimestampMap) {
        if (recentLiveTimestampMap.isEmpty()) emptyList()
        else visibleChannels
            .filter { it.id in recentLiveTimestampMap }
            .sortedByDescending { recentLiveTimestampMap[it.id] ?: 0L }
    }

    val categoryFiltered = remember(
        channels,
        visibleChannels,
        recentLiveChannels,
        selectedCategory,
        strings.allLabel,
        favoriteIds,
        lockedCategories,
        unlockedCategories,
    ) {
        when (selectedCategory) {
            recentFilterKey -> recentLiveChannels
            favFilterKey -> visibleChannels.filter { it.id in favoriteIds }
            strings.allLabel -> visibleChannels
            else -> {
                val isCatLocked = selectedCategory in lockedCategories && selectedCategory !in unlockedCategories
                if (isCatLocked) emptyList() else channels.filter { it.categoryName.trim() == selectedCategory }
            }
        }
    }

    val filtered by produceState(
        initialValue = categoryFiltered,
        categoryFiltered,
        visibleChannels,
        searchQuery,
    ) {
        value = if (searchQuery.trim().length >= 2) {
            withContext(Dispatchers.Default) {
                filterAndRankSectionItems(
                    items = visibleChannels,
                    rawQuery = searchQuery,
                    maxResults = 300,
                )
            }
        } else {
            categoryFiltered
        }
    }

    // Track explicit channel clicked for live inline preview; second click opens Fullscreen.
    var previewChannelId by remember(initialChannelId) { mutableStateOf(initialChannelId) }
    val resolvedPreviewId = previewChannelId?.takeIf { id -> filtered.any { it.id == id } }
        ?: filtered.firstOrNull()?.id
    val activeIndex = remember(filtered, resolvedPreviewId) {
        filtered.indexOfFirst { it.id == resolvedPreviewId }.takeIf { it >= 0 } ?: 0
    }
    val currentChannel = filtered.getOrNull(activeIndex)
    val previousChannel = if (filtered.size > 1) {
        filtered[(activeIndex - 1 + filtered.size) % filtered.size]
    } else null
    val nextChannel = if (filtered.size > 1) {
        filtered[(activeIndex + 1) % filtered.size]
    } else null

    val rememberLiveFocus: (String) -> Unit = { key ->
        cursorState?.lastFocusedKey = key
    }
    val defaultLiveFocusKey = resolvedPreviewId?.let { "live_channel_$it" } ?: "live_back_button"
    val (restoreFocusKey, restoreFocusRequester) = rememberOneShotFocusRestorer(
        sessionKey = "live_${showListsOverlay}",
        savedFocusKey = cursorState?.lastFocusedKey,
        defaultFocusKey = defaultLiveFocusKey,
        isReady = !showListsOverlay || filtered.isNotEmpty() || bouquetEntries.isNotEmpty(),
    )

    // Preserve exact scroll offsets on return; only align to saved channel on initial cold entry
    LaunchedEffect(showListsOverlay, filtered.isNotEmpty(), bouquetEntries.isNotEmpty()) {
        if (showListsOverlay && cursorState?.hasInitializedScroll != true && (filtered.isNotEmpty() || bouquetEntries.isNotEmpty())) {
            val bqIdx = bouquetEntries.indexOfFirst { it.first == selectedCategory }
            if (bqIdx >= 0 && bouquetListState.firstVisibleItemIndex == 0 && bouquetListState.firstVisibleItemScrollOffset == 0) {
                runCatching { bouquetListState.scrollToItem(bqIdx) }
            }
            if (resolvedPreviewId != null && channelListState.firstVisibleItemIndex == 0 && channelListState.firstVisibleItemScrollOffset == 0) {
                val chIdx = filtered.indexOfFirst { it.id == resolvedPreviewId }
                if (chIdx >= 0) {
                    runCatching { channelListState.scrollToItem(chIdx) }
                }
            }
            cursorState?.hasInitializedScroll = true
        }
    }
    LaunchedEffect(bouquetSwitchNonce, filtered) {
        if (bouquetSwitchNonce > 0) {
            runCatching { channelListState.scrollToItem(0) }
        }
    }

    var isPreviewMuted by remember { mutableStateOf(false) }

    val isUltra4k = PlexoPlayerFactory.resolveOptimalEngine(
        preferredEngine = playerEngine,
        qualityLabel = currentChannel?.qualityLabel.orEmpty(),
        title = currentChannel?.title.orEmpty(),
        categoryName = currentChannel?.categoryName.orEmpty(),
        streamUrl = currentChannel?.streamUrl.orEmpty(),
        isLive = true,
        isOffline = false,
    ) == PlayerEngineMode.ULTRA_4K
    var isTransitioningToFullscreen by remember { mutableStateOf(false) }
    // Lightweight dedicated Live Preview Player reused across all channel switches (released before fullscreen or on dispose)
    val previewController = remember(context) {
        runCatching {
            PlexoPlayerFactory.createController(
                context = context,
                ultra4kMode = isUltra4k,
                isPreview = true,
                isLive = true,
            )
        }.getOrNull()
    }
    var previewError by remember { mutableStateOf(false) }
    var previewTelemetry by remember(currentChannel?.id) { mutableStateOf(PlayerTelemetry()) }
    var lastPreviewReportedKey by remember { mutableStateOf("") }
    val latestCurrentChannel by rememberUpdatedState(currentChannel)
    val latestOnResolutionMeasured by rememberUpdatedState(onResolutionMeasured)
    val previewAttempts = remember(currentChannel?.id, currentChannel?.streamUrl) {
        val url = currentChannel?.streamUrl.orEmpty()
        if (url.isBlank()) emptyList()
        else PlexoPlayerFactory.buildPlaybackAttempts(streamUrl = url, isLive = true, isOffline = false)
    }
    var previewAttemptIndex by remember(currentChannel?.id, currentChannel?.streamUrl) { mutableIntStateOf(0) }
    var previewAttemptDelayMs by remember(currentChannel?.id, currentChannel?.streamUrl) { mutableLongStateOf(0L) }
    val previewFailedUaCountByUrl = remember(currentChannel?.id, currentChannel?.streamUrl) { mutableMapOf<String, Int>() }
    val latestPreviewAttempts by rememberUpdatedState(previewAttempts)
    val latestPreviewAttemptIndex by rememberUpdatedState(previewAttemptIndex)

    DisposableEffect(previewController) {
        val player = previewController?.player
        val reportSize: (Int, Int) -> Unit = { w, h ->
            val ch = latestCurrentChannel
            if (ch != null && w > 0 && h > 0) {
                val read = player?.let { PlexoPlayerFactory.readTelemetry(it) } ?: PlayerTelemetry()
                val resText = read.resolutionLabel.ifBlank {
                    "${w}x${h} • ${com.example.data.network.MediaGroupingUtils.formatResolutionLabel(w, h)}"
                }
                previewTelemetry = read.copy(resolutionLabel = resText, width = w, height = h)
                val key = "${ch.id}|${w}x${h}"
                if (lastPreviewReportedKey != key) {
                    lastPreviewReportedKey = key
                    latestOnResolutionMeasured(ch.id, w, h)
                }
            }
        }
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                val httpCode = PlexoPlayerFactory.extractHttpResponseCode(error)
                val failedUrl = latestPreviewAttempts.getOrNull(latestPreviewAttemptIndex)?.streamUrl.orEmpty()
                val failedUaCount = if (failedUrl.isNotEmpty()) {
                    val updated = (previewFailedUaCountByUrl[failedUrl] ?: 0) + 1
                    previewFailedUaCountByUrl[failedUrl] = updated
                    updated
                } else {
                    1
                }
                val recovery = PlexoPlayerFactory.resolveNextPlaybackRecovery(
                    attempts = latestPreviewAttempts,
                    currentAttemptIndex = latestPreviewAttemptIndex,
                    httpCode = httpCode,
                    isLive = true,
                    liveReconnectCount = 0,
                    maxLiveReconnects = 0,
                    isNetworkOrHttpFailure = true,
                    failedUaCountForCurrentUrl = failedUaCount,
                )
                val nextIdx = recovery.nextAttemptIndex
                if (nextIdx != null) {
                    previewError = false
                    previewAttemptDelayMs = recovery.delayMs
                    previewAttemptIndex = nextIdx
                } else {
                    previewError = true
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    reportSize(videoSize.width, videoSize.height)
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val read = player?.let { PlexoPlayerFactory.readTelemetry(it) } ?: return
                if (read.resolutionLabel.isNotBlank()) {
                    previewTelemetry = read
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    previewError = false
                    previewFailedUaCountByUrl.clear()
                    latestPreviewAttempts.getOrNull(latestPreviewAttemptIndex)?.let {
                        PlexoPlayerFactory.rememberLivePlaybackSuccess(it)
                    }
                    val vf = player?.videoFormat
                    if (vf != null && vf.width > 0 && vf.height > 0) {
                        reportSize(vf.width, vf.height)
                    }
                }
            }
        }
        player?.addListener(listener)
        onDispose {
            runCatching {
                player?.removeListener(listener)
                previewController?.release()
            }
        }
    }

    LaunchedEffect(isPreviewMuted, previewController) {
        runCatching { previewController?.player?.volume = if (isPreviewMuted) 0f else 1f }
    }

    LaunchedEffect(
        currentChannel?.id,
        currentChannel?.streamUrl,
        previewAttemptIndex,
        isTransitioningToFullscreen,
    ) {
        val player = previewController?.player ?: return@LaunchedEffect
        if (isTransitioningToFullscreen) return@LaunchedEffect
        val ch = currentChannel
        previewError = false
        if (ch == null || ch.streamUrl.isBlank()) {
            runCatching { player.stop() }
        } else {
            val attempt = previewAttempts.getOrNull(previewAttemptIndex)
                ?: return@LaunchedEffect
            // Brief debounce avoids flooding the IPTV server when rapidly pressing CH+/CH-
            val retryDelayMs = previewAttemptDelayMs
            if (retryDelayMs > 0L) {
                runCatching {
                    player.playWhenReady = false
                    player.stop()
                    player.clearMediaItems()
                }
            }
            val delayMs = retryDelayMs.coerceAtLeast(80L)
            previewAttemptDelayMs = 0L
            kotlinx.coroutines.delay(delayMs)
            runCatching {
                previewController.setUserAgent(attempt.userAgent)
                player.volume = if (isPreviewMuted) 0f else 1f
                player.setMediaItem(
                    PlexoPlayerFactory.buildMediaItem(
                        streamUrl = attempt.streamUrl,
                        isOffline = false,
                        isLive = true,
                        ultra4kMode = false,
                    )
                )
                player.prepare()
                player.playWhenReady = true
            }.onFailure {
                if (previewAttemptIndex + 1 < previewAttempts.size) {
                    previewAttemptDelayMs = 250L
                    previewAttemptIndex++
                } else {
                    previewError = true
                }
            }
        }
    }

    LaunchedEffect(filtered, currentChannel?.id) {
        kotlinx.coroutines.delay(500L)
        val batch = buildList {
            if (currentChannel != null) add(currentChannel)
            addAll(filtered.take(12))
        }.distinctBy { it.id }
        if (batch.isNotEmpty()) {
            onLoadEpgForChannels(batch)
        }
    }

    val openFullscreenChannel: (MediaItem) -> Unit = { ch ->
        isTransitioningToFullscreen = true
        runCatching {
            previewController?.release()
        }
        onPlayChannel(ch)
    }

    val innerLayoutDirection = LocalLayoutDirection.current
    val previewVideoSurface: @Composable (Modifier, Boolean) -> Unit = { mod, isFullScreenMode ->
        val player = previewController?.player
        Box(
            modifier = mod
                .background(ObsidianBlack)
                .testTag(if (isFullScreenMode) "live_fullscreen_preview_box" else "live_inline_preview_box"),
            contentAlignment = Alignment.Center,
        ) {
            if (!isTransitioningToFullscreen &&
                player != null &&
                currentChannel != null &&
                currentChannel.streamUrl.isNotBlank() &&
                !previewError
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            keepScreenOn = true
                            isFocusable = false
                            isFocusableInTouchMode = false
                            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                            resizeMode = if (isFullScreenMode) {
                                AspectRatioFrameLayout.RESIZE_MODE_FILL
                            } else {
                                AspectRatioFrameLayout.RESIZE_MODE_FIT
                            }
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            this.player = player
                        }
                    },
                    update = { pv ->
                        if (pv.player !== player) pv.player = player
                        pv.resizeMode = if (isFullScreenMode) {
                            AspectRatioFrameLayout.RESIZE_MODE_FILL
                        } else {
                            AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                    },
                    onRelease = { pv ->
                        pv.player = null
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (currentChannel != null) {
                val previewBackdrop = currentChannel.posterUrl.ifBlank { currentChannel.backdropUrl }
                if (previewBackdrop.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(previewBackdrop)
                            .size(640, 360)
                            .crossfade(false)
                            .build(),
                        contentDescription = currentChannel.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.LiveTv,
                        contentDescription = currentChannel.title,
                        tint = PlexoCrimson.copy(alpha = 0.65f),
                        modifier = Modifier.size(48.dp),
                    )
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF071322),
                        ObsidianBlack,
                        Color(0xFF050C16),
                    )
                )
            ),
    ) {
        // Expand video to full screen only when lists overlay is hidden
        if (!showListsOverlay) {
            previewVideoSurface(Modifier.fillMaxSize(), true)
        }

        // Full-Screen Live TV Layout: small preview window anchored on the physical LEFT side
        Column(modifier = Modifier.fillMaxSize()) {
            if (showListsOverlay) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianBlack.copy(alpha = 0.68f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    IconButton(
                        onClick = {
                            rememberLiveFocus("live_back_button")
                            onBack()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MidnightSurface.copy(alpha = 0.78f))
                            .rememberPageFocus("live_back_button", restoreFocusKey, restoreFocusRequester, rememberLiveFocus)
                            .tvFocusHighlight(CircleShape, borderColor = LiveEmerald)
                            .testTag("live_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backLabel,
                            tint = TextPrimary,
                        )
                    }
                    Text(
                        text = strings.navLive,
                        style = MaterialTheme.typography.titleMedium,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    if (currentChannel != null) {
                        Text(
                            text = currentChannel.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(0.6f, fill = false),
                        )
                    }
                    AquaButton(
                        onClick = {
                            rememberLiveFocus("live_search_button")
                            showSearchBar = !showSearchBar
                            if (!showSearchBar) searchQuery = ""
                        },
                        style = if (showSearchBar || isSearchFiltering) AquaStyle.AMBER else AquaStyle.SKY,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .rememberPageFocus("live_search_button", restoreFocusKey, restoreFocusRequester, rememberLiveFocus)
                            .testTag("live_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = if (strings.isArabic) "بحث في القنوات" else "Search channels",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (strings.isArabic) "بحث" else "Search",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                        )
                    }
                }
            }

            if (showListsOverlay) {
                SectionSearchBar(
                    visible = showSearchBar,
                    query = searchQuery,
                    placeholder = if (strings.isArabic) "ابحث في القنوات (حرفين أو أكثر)..." else "Search live channels (2+ chars)...",
                    resultCount = filtered.size,
                    isArabic = strings.isArabic,
                    fieldTestTag = "live_search_input",
                    clearTestTag = "live_search_clear",
                    closeTestTag = "live_search_close",
                    accentColor = LiveEmerald,
                    onQueryChange = { next -> searchQuery = next },
                    onClose = {
                        searchQuery = ""
                        showSearchBar = false
                    },
                )
            }

            val showLiveModeBanner = isKidsMode || profileMode != PlexoProfileMode.ORIGINAL
            if (showLiveModeBanner) {
                val (bannerText, bannerColor, bannerIcon) = when {
                    isKidsMode || profileMode == PlexoProfileMode.KIDS -> Triple(
                        "${strings.kidsModeBannerTitle} • ${strings.kidsModeBannerSubtitle}",
                        LiveEmerald,
                        Icons.Default.ChildCare,
                    )
                    profileMode == PlexoProfileMode.SPORTS -> Triple(
                        "${strings.sportsModeBannerTitle} • ${strings.sportsModeBannerSubtitle}",
                        ElectricSky,
                        Icons.Default.SportsSoccer,
                    )
                    else -> Triple(
                        "${strings.customModeBannerTitle} • ${strings.customModeBannerSubtitle}",
                        RoyalGold,
                        Icons.Default.Tune,
                    )
                }
                Surface(
                    color = ObsidianBlack.copy(alpha = 0.52f),
                    border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(bannerIcon, contentDescription = null, tint = bannerColor)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = bannerText,
                            style = MaterialTheme.typography.labelMedium,
                            color = bannerColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val isWide = maxWidth >= 600.dp
                val bouquetPaneWidth = if (isWide) 196.dp else 118.dp
                val selectedBouquetRaw = bouquetEntries.firstOrNull { it.first == selectedCategory }?.second ?: strings.allLabel
                val selectedBouquetLabel = remember(selectedBouquetRaw, strings.isArabic) {
                    if (selectedBouquetRaw == strings.allLabel ||
                        selectedBouquetRaw == strings.channelFavoritesTitle ||
                        selectedBouquetRaw == strings.recentlyWatchedChannelsTitle
                    ) {
                        selectedBouquetRaw
                    } else {
                        LocalMetadataTranslator.translateLabel(selectedBouquetRaw, strings.isArabic)
                    }
                }

                // Transparent Vertical Bouquets Column
                val bouquetsPane: @Composable (Modifier) -> Unit = { mod ->
                    Column(
                        modifier = mod.background(ObsidianBlack.copy(alpha = 0.34f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.List, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "${strings.bouquetsTitle} (${bouquetEntries.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = RoyalGold,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.4f))

                        LazyColumn(
                            state = bouquetListState,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("live_bouquets_list"),
                        ) {
                            itemsIndexed(bouquetEntries, key = { idx, entry -> "bouquet_${entry.first}_$idx" }) { _, (key, label, count) ->
                                val selected = selectedCategory == key
                                val isLockedBouquet = key in lockedCategories && key !in unlockedCategories
                                val localizedLabel = remember(label, strings.isArabic) {
                                    if (key == favFilterKey || key == recentFilterKey || key == strings.allLabel) label
                                    else LocalMetadataTranslator.translateLabel(label, strings.isArabic)
                                }
                                val bqFocusKey = "live_bouquet_$key"
                                Surface(
                                    onClick = {
                                        rememberLiveFocus(bqFocusKey)
                                        if (isLockedBouquet) {
                                            onRequestUnlockCategory(key)
                                        } else {
                                            selectedCategory = key
                                            val firstInBouquet = when (key) {
                                                recentFilterKey -> recentLiveChannels.firstOrNull()
                                                favFilterKey -> visibleChannels.firstOrNull { it.id in favoriteIds }
                                                strings.allLabel -> visibleChannels.firstOrNull()
                                                else -> visibleChannels.firstOrNull { it.categoryName.trim() == key }
                                            }
                                            previewChannelId = firstInBouquet?.id
                                            if (firstInBouquet != null) {
                                                onPreviewChannelChanged(firstInBouquet)
                                            }
                                            bouquetSwitchNonce++
                                            liveScrollScope.launch {
                                                runCatching { channelListState.scrollToItem(0, 0) }
                                            }
                                        }
                                    },
                                    color = if (selected) PlexoCrimson.copy(alpha = 0.72f) else MidnightSurface.copy(alpha = 0.40f),
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = when {
                                            isLockedBouquet -> ErrorRose.copy(alpha = 0.65f)
                                            selected -> RoyalGold
                                            key == recentFilterKey -> ElectricSky.copy(alpha = 0.55f)
                                            else -> BorderSubtle.copy(alpha = 0.38f)
                                        },
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .rememberPageFocus(bqFocusKey, restoreFocusKey, restoreFocusRequester, rememberLiveFocus)
                                        .tvFocusHighlight(RoundedCornerShape(12.dp))
                                        .testTag(
                                            when (key) {
                                                recentFilterKey -> "live_recent_chip"
                                                favFilterKey -> "live_favorites_chip"
                                                else -> "live_bouquet_$key"
                                            }
                                        ),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (isLockedBouquet) {
                                                Icon(
                                                    imageVector = Icons.Default.Lock,
                                                    contentDescription = strings.lockedBadge,
                                                    tint = RoyalGold,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                            }
                                            Text(
                                                text = localizedLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) Color.White else TextPrimary,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Text(
                                            text = if (isLockedBouquet) "$count • ${strings.lockedBadge}" else "$count",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isLockedBouquet) ErrorRose else if (selected) RoyalGold else TextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Transparent Vertical Channels Column
                val channelsPane: @Composable (Modifier) -> Unit = { mod ->
                    Column(
                        modifier = mod.background(ObsidianBlack.copy(alpha = 0.28f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (isSearchFiltering) {
                                    if (strings.isArabic) "نتائج البحث" else "Search Results"
                                } else {
                                    selectedBouquetLabel
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSearchFiltering) LiveEmerald else TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${filtered.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = RoyalGold,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.4f))

                        if (filtered.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = when {
                                        isSearchFiltering -> if (strings.isArabic) "لا توجد قنوات مطابقة لبحثك" else "No channels match your search"
                                        selectedCategory == recentFilterKey -> strings.noRecentlyWatchedChannelsMessage
                                        selectedCategory == favFilterKey -> if (strings.isArabic) "لم تضف أي قناة إلى مفضلة القنوات بعد" else "No favorite channels saved yet"
                                        else -> if (strings.isArabic) "لا توجد قنوات بث مباشر في هذه الباقة" else "No live channels in this package"
                                    },
                                    color = TextPrimary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        } else {
                            val activeChannelListState = if (bouquetSwitchNonce == 0) {
                                channelListState
                            } else {
                                remember(selectedCategory, bouquetSwitchNonce) {
                                    LazyListState(firstVisibleItemIndex = 0, firstVisibleItemScrollOffset = 0)
                                }
                            }
                            key(selectedCategory, bouquetSwitchNonce) {
                            LazyColumn(
                                state = activeChannelListState,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("live_channels_list"),
                            ) {
                                itemsIndexed(filtered, key = { idx, it -> "live_ch_${it.id}_$idx" }) { idx, ch ->
                                    val isFav = ch.id in favoriteIds
                                    val isPreviewing = ch.id == currentChannel?.id
                                    val localizedCat = remember(ch.categoryName, strings.isArabic) {
                                        LocalMetadataTranslator.translateLabel(ch.categoryName, strings.isArabic)
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        val chFocusKey = "live_channel_${ch.id}"
                                        Surface(
                                            onClick = {
                                                rememberLiveFocus(chFocusKey)
                                                if (bouquetSwitchNonce > 0) {
                                                    liveScrollScope.launch {
                                                        runCatching { channelListState.scrollToItem(idx.coerceAtLeast(0)) }
                                                    }
                                                }
                                                if (previewChannelId == ch.id) {
                                                    openFullscreenChannel(ch)
                                                } else {
                                                    previewChannelId = ch.id
                                                    onPreviewChannelChanged(ch)
                                                }
                                            },
                                            color = if (isPreviewing) ObsidianBlack.copy(alpha = 0.58f) else MidnightSurface.copy(alpha = 0.38f),
                                            border = BorderStroke(
                                                width = if (isPreviewing) 1.6.dp else 1.dp,
                                                color = if (isPreviewing) RoyalGold else BorderSubtle.copy(alpha = 0.36f),
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .rememberPageFocus(chFocusKey, restoreFocusKey, restoreFocusRequester, rememberLiveFocus)
                                                .tvFocusHighlight(RoundedCornerShape(14.dp))
                                                .testTag("live_channel_${ch.id}"),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                ChannelThumbnailBox(
                                                    channel = ch,
                                                    channelNumber = idx + 1,
                                                    width = if (isWide) 78.dp else 58.dp,
                                                    height = if (isWide) 48.dp else 38.dp,
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(7.dp)
                                                                .clip(CircleShape)
                                                                .background(if (isPreviewing) PlexoCrimson else LiveEmerald)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = if (isPreviewing) "${strings.livePreviewBadge} • ${ch.qualityLabel}" else ch.qualityLabel,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (isPreviewing) LiveEmerald else RoyalGold,
                                                            maxLines = 1,
                                                        )
                                                    }
                                                    Text(
                                                        text = ch.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = if (isPreviewing) RoyalGold else TextPrimary,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    val rowProg = epgMap[ch.id]?.current
                                                    Text(
                                                        text = if (rowProg != null) "${strings.epgNowLabel}: ${rowProg.title}" else localizedCat,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (rowProg != null) LiveEmerald else TextSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }

                                        // Separate D-pad focusable Favorite toggle button
                                        val favBtnKey = "live_fav_${ch.id}"
                                        Surface(
                                            onClick = {
                                                rememberLiveFocus(favBtnKey)
                                                onToggleFavorite(ch.id)
                                            },
                                            color = if (isFav) PlexoCrimson.copy(alpha = 0.28f) else MidnightSurface.copy(alpha = 0.42f),
                                            border = BorderStroke(1.dp, if (isFav) PlexoCrimson else BorderSubtle.copy(alpha = 0.42f)),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .size(48.dp)
                                                .rememberPageFocus(favBtnKey, restoreFocusKey, restoreFocusRequester, rememberLiveFocus)
                                                .tvFocusHighlight(RoundedCornerShape(12.dp))
                                                .testTag("live_fav_${ch.id}"),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                    contentDescription = strings.addToFavorites,
                                                    tint = if (isFav) PlexoCrimson else TextPrimary,
                                                    modifier = Modifier.size(20.dp),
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

                // Live Preview Pane (Physical LEFT side): small framed 16:9 live preview + Info + EPG
                val previewOverlayPane: @Composable (Modifier, Boolean) -> Unit = { mod, compactMode ->
                    Column(
                        modifier = mod
                            .background(Color(0xD9050F1D))
                            .then(if (!compactMode) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!compactMode && showListsOverlay) {
                            Surface(
                                onClick = {
                                    currentChannel?.let { openFullscreenChannel(it) }
                                },
                                color = ObsidianBlack,
                                border = BorderStroke(1.5.dp, AquaPalette.ocean.topGloss.copy(alpha = 0.72f)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .tvFocusHighlight(RoundedCornerShape(16.dp), borderColor = RoyalGold)
                                    .testTag("live_small_preview_card"),
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    previewVideoSurface(Modifier.fillMaxSize(), false)
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(8.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(ObsidianBlack.copy(alpha = 0.72f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (previewError) ErrorRose else LiveEmerald),
                                        )
                                        Text(
                                            text = strings.livePreviewBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(6.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(ObsidianBlack.copy(alpha = 0.65f))
                                            .padding(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Fullscreen,
                                            contentDescription = strings.fullscreenModeLabel,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Aqua Crystal Live Channel Info Card: Channel Name + Bouquet & Real Displayed Resolution
                        val measuredMap = LocalMeasuredResolutions.current
                        val displayedResText = remember(previewTelemetry, currentChannel?.id, measuredMap) {
                            previewTelemetry.resolutionLabel.ifBlank {
                                currentChannel?.id?.let { measuredMap[it] }.orEmpty()
                            }
                        }
                        val bouquetDisplayName = remember(currentChannel?.categoryName, strings.isArabic) {
                            currentChannel?.categoryName?.takeIf { it.isNotBlank() }?.let {
                                LocalMetadataTranslator.translateLabel(it, strings.isArabic)
                            }.orEmpty()
                        }
                        Surface(
                            color = Color(0xCC061C30),
                            border = aquaGlassBorder(AquaPalette.ocean.topGloss, width = 1.3.dp),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                // Top mini strip: LIVE badge + quick action droplets
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.aquaLiquidSurface(
                                            colors = AquaPalette.coral,
                                            shape = RoundedCornerShape(999.dp),
                                            borderWidth = 1.dp,
                                            shadowElevation = 3.dp,
                                            focusedScale = 1f,
                                        ),
                                    ) {
                                        Text(
                                            text = strings.livePreviewBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.weight(1f))

                                    AquaIconButton(
                                        onClick = { isPreviewMuted = !isPreviewMuted },
                                        icon = if (isPreviewMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = strings.audioVolumeLabel,
                                        style = if (isPreviewMuted) AquaStyle.CORAL else AquaStyle.AMBER,
                                        visualSize = 40.dp,
                                        iconSize = 19.dp,
                                    )

                                    if (currentChannel != null) {
                                        val isCurrentFav = currentChannel.id in favoriteIds
                                        AquaIconButton(
                                            onClick = { onToggleFavorite(currentChannel.id) },
                                            icon = if (isCurrentFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = strings.addToFavorites,
                                            style = if (isCurrentFav) AquaStyle.CORAL else AquaStyle.FROST,
                                            visualSize = 40.dp,
                                            iconSize = 19.dp,
                                            modifier = Modifier.testTag("preview_favorite_button"),
                                        )
                                    }

                                    AquaIconButton(
                                        onClick = {
                                            rememberLiveFocus("live_toggle_overlay_button")
                                            setShowListsOverlay(!showListsOverlay)
                                        },
                                        icon = if (showListsOverlay) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle Lists",
                                        style = AquaStyle.OCEAN,
                                        visualSize = 40.dp,
                                        iconSize = 19.dp,
                                        modifier = Modifier
                                            .rememberPageFocus("live_toggle_overlay_button", restoreFocusKey, restoreFocusRequester, rememberLiveFocus)
                                            .testTag("live_toggle_overlay_button"),
                                    )
                                }

                                // Large bold Channel Name + Bouquet & Displayed Video Resolution directly underneath
                                if (currentChannel != null) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = currentChannel.title,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            if (bouquetDisplayName.isNotBlank()) {
                                                Box(
                                                    modifier = Modifier.aquaLiquidSurface(
                                                        colors = AquaPalette.ocean,
                                                        shape = RoundedCornerShape(999.dp),
                                                        borderWidth = 1.dp,
                                                        shadowElevation = 2.dp,
                                                        focusedScale = 1f,
                                                    ),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.LiveTv,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(13.dp),
                                                        )
                                                        Text(
                                                            text = bouquetDisplayName,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = Color.White,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                            }
                                            if (displayedResText.isNotBlank()) {
                                                val resColors = if (displayedResText.contains("4K", true) || displayedResText.contains("8K", true)) {
                                                    AquaPalette.amber
                                                } else {
                                                    AquaPalette.lagoon
                                                }
                                                Box(
                                                    modifier = Modifier.aquaLiquidSurface(
                                                        colors = resColors,
                                                        shape = RoundedCornerShape(999.dp),
                                                        borderWidth = 1.dp,
                                                        shadowElevation = 2.dp,
                                                        focusedScale = 1f,
                                                    ),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.HighQuality,
                                                            contentDescription = null,
                                                            tint = resColors.contentColor,
                                                            modifier = Modifier.size(14.dp),
                                                        )
                                                        Text(
                                                            text = buildString {
                                                                append(displayedResText)
                                                                if (previewTelemetry.codecLabel.isNotBlank()) {
                                                                    append(" • ")
                                                                    append(previewTelemetry.codecLabel)
                                                                }
                                                            },
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = resColors.contentColor,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            maxLines = 1,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = strings.tapAgainFullscreenHint,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AquaPalette.ocean.topGloss,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        AquaButton(
                                            onClick = {
                                                rememberLiveFocus("live_play_selected_fullscreen")
                                                openFullscreenChannel(currentChannel)
                                            },
                                            style = AquaStyle.CORAL,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .rememberPageFocus("live_play_selected_fullscreen", restoreFocusKey, restoreFocusRequester, rememberLiveFocus)
                                                .testTag("live_play_selected_fullscreen"),
                                        ) {
                                            Icon(Icons.Default.Fullscreen, contentDescription = strings.fullscreenModeLabel, tint = Color.White, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(strings.fullscreenModeLabel, style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }

                        // Dedicated Channel EPG Guide Overlay inside Channel Preview
                        if (currentChannel != null) {
                            val currentEpg = epgMap[currentChannel.id]
                            val currentProgram = currentEpg?.current
                            val nextProgram = currentEpg?.next
                            val upcoming = currentEpg?.upcoming.orEmpty()
                            val formatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

                            Surface(
                                color = ObsidianBlack.copy(alpha = 0.52f),
                                border = BorderStroke(1.dp, BorderSubtle.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("live_preview_epg_card"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = if (strings.isArabic) "الدليل الإلكتروني للقناة" else "Channel EPG Guide",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = RoyalGold,
                                        fontWeight = FontWeight.Bold,
                                    )

                                    if (currentProgram != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = "${strings.epgNowLabel}: ${currentProgram.title}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = LiveEmerald,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = "${formatter.format(Date(currentProgram.startTimeMs))}–${formatter.format(Date(currentProgram.endTimeMs))}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = RoyalGold,
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { currentProgram.progressAt() },
                                            color = LiveEmerald,
                                            trackColor = ObsidianBlack.copy(alpha = 0.7f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp)),
                                        )
                                        if (!compactMode && currentProgram.description.isNotBlank()) {
                                            Text(
                                                text = currentProgram.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (nextProgram != null) {
                                            val isReminded = nextProgram.id in scheduledReminderIds
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Text(
                                                    text = "${strings.epgNextLabel}: ${nextProgram.title} (${formatter.format(Date(nextProgram.startTimeMs))})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Surface(
                                                    onClick = { onToggleReminder(currentChannel, nextProgram) },
                                                    color = if (isReminded) LiveEmerald.copy(alpha = 0.25f) else PlexoCrimson.copy(alpha = 0.25f),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .tvFocusHighlight(RoundedCornerShape(8.dp))
                                                        .testTag("epg_reminder_button"),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isReminded) Icons.Default.NotificationsActive else Icons.Default.Notifications,
                                                            contentDescription = strings.epgRemindMe,
                                                            tint = if (isReminded) LiveEmerald else RoyalGold,
                                                            modifier = Modifier.size(14.dp),
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = if (isReminded) strings.epgReminderSet else strings.epgRemindMe,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (isReminded) LiveEmerald else RoyalGold,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (!compactMode && upcoming.size > 2) {
                                            upcoming.drop(2).take(2).forEach { later ->
                                                Text(
                                                    text = "• ${formatter.format(Date(later.startTimeMs))} ${later.title}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = if (strings.isArabic) "لا يتوفر دليل برامج إلكتروني لهذه القناة حالياً" else "No EPG schedule available for this channel yet",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                        )
                                    }
                                }
                            }
                        }

                        // Up/Down Preview Switching Buttons
                        if (previousChannel != null && nextChannel != null && !compactMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AquaButton(
                                    onClick = { previewChannelId = previousChannel.id },
                                    style = AquaStyle.SKY,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("live_prev_channel_btn"),
                                ) {
                                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = strings.previousChannelLabel, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(previousChannel.title, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                AquaButton(
                                    onClick = { previewChannelId = nextChannel.id },
                                    style = AquaStyle.LAGOON,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("live_next_channel_btn"),
                                ) {
                                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = strings.nextChannelLabel, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(nextChannel.title, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = showListsOverlay,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (isWide) {
                        // Always keep the small live preview window anchored on the physical LEFT side
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                CompositionLocalProvider(LocalLayoutDirection provides innerLayoutDirection) {
                                    previewOverlayPane(
                                        Modifier
                                            .weight(0.92f)
                                            .fillMaxHeight(),
                                        false,
                                    )
                                }
                                VerticalDivider(color = BorderSubtle.copy(alpha = 0.45f), thickness = 1.dp)
                                if (strings.isArabic) {
                                    CompositionLocalProvider(LocalLayoutDirection provides innerLayoutDirection) {
                                        channelsPane(
                                            Modifier
                                                .weight(1.08f)
                                                .fillMaxHeight()
                                        )
                                    }
                                    VerticalDivider(color = BorderSubtle.copy(alpha = 0.40f), thickness = 1.dp)
                                    CompositionLocalProvider(LocalLayoutDirection provides innerLayoutDirection) {
                                        bouquetsPane(
                                            Modifier
                                                .width(bouquetPaneWidth)
                                                .fillMaxHeight()
                                        )
                                    }
                                } else {
                                    CompositionLocalProvider(LocalLayoutDirection provides innerLayoutDirection) {
                                        bouquetsPane(
                                            Modifier
                                                .width(bouquetPaneWidth)
                                                .fillMaxHeight()
                                        )
                                    }
                                    VerticalDivider(color = BorderSubtle.copy(alpha = 0.40f), thickness = 1.dp)
                                    CompositionLocalProvider(LocalLayoutDirection provides innerLayoutDirection) {
                                        channelsPane(
                                            Modifier
                                                .weight(1.08f)
                                                .fillMaxHeight()
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xD9050F1D))
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(
                                        onClick = { currentChannel?.let { openFullscreenChannel(it) } },
                                        color = ObsidianBlack,
                                        border = BorderStroke(1.2.dp, AquaPalette.ocean.topGloss.copy(alpha = 0.7f)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .width(156.dp)
                                            .aspectRatio(16f / 9f)
                                            .testTag("live_small_preview_card"),
                                    ) {
                                        previewVideoSurface(Modifier.fillMaxSize(), false)
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides innerLayoutDirection) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = currentChannel?.title ?: strings.navLive,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                AquaIconButton(
                                                    onClick = { isPreviewMuted = !isPreviewMuted },
                                                    icon = if (isPreviewMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                                    contentDescription = strings.audioVolumeLabel,
                                                    style = if (isPreviewMuted) AquaStyle.CORAL else AquaStyle.AMBER,
                                                    visualSize = 36.dp,
                                                    iconSize = 16.dp,
                                                )
                                                if (currentChannel != null) {
                                                    AquaIconButton(
                                                        onClick = { openFullscreenChannel(currentChannel) },
                                                        icon = Icons.Default.Fullscreen,
                                                        contentDescription = strings.fullscreenModeLabel,
                                                        style = AquaStyle.CORAL,
                                                        visualSize = 36.dp,
                                                        iconSize = 16.dp,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = BorderSubtle.copy(alpha = 0.35f), thickness = 1.dp)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            ) {
                                bouquetsPane(
                                    Modifier
                                        .width(bouquetPaneWidth)
                                        .fillMaxHeight()
                                )
                                VerticalDivider(color = BorderSubtle.copy(alpha = 0.35f), thickness = 1.dp)
                                channelsPane(
                                    Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }

                // Floating restore button when lists are hidden so user watches pure video and can toggle back anytime
                if (!showListsOverlay) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AquaButton(
                            onClick = { setShowListsOverlay(true) },
                            style = AquaStyle.OCEAN,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .rememberPageFocus("live_show_lists_btn", restoreFocusKey, restoreFocusRequester, rememberLiveFocus),
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.channelListTitle, color = Color.White, fontWeight = FontWeight.ExtraBold)
                        }
                        if (currentChannel != null) {
                            AquaButton(
                                onClick = { openFullscreenChannel(currentChannel) },
                                style = AquaStyle.CORAL,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Default.Fullscreen, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.fullscreenModeLabel, color = Color.White, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChannelThumbnailBox(
    channel: MediaItem,
    channelNumber: Int?,
    width: Dp,
    height: Dp,
) {
    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.linearGradient(
                    listOf(MidnightSurface.copy(alpha = 0.65f), ObsidianBlack.copy(alpha = 0.85f))
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.LiveTv,
            contentDescription = null,
            tint = PlexoCrimson.copy(alpha = 0.55f),
            modifier = Modifier.size(24.dp),
        )
        val thumb = channel.posterUrl.ifBlank { channel.backdropUrl }
        if (thumb.isNotBlank()) {
            val context = LocalContext.current
            val req = remember(thumb) {
                ImageRequest.Builder(context)
                    .data(thumb)
                    .size(192, 120)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = req,
                contentDescription = channel.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.45f))
                    )
                )
        )
        if (channelNumber != null) {
            Surface(
                color = ObsidianBlack.copy(alpha = 0.78f),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp),
            ) {
                Text(
                    text = String.format("%02d", channelNumber),
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalGold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                )
            }
        }
    }
}
