package com.example.ui.screens

import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.data.local.ProfileCategoryConfigEntity
import com.example.data.translation.LocalMetadataTranslator
import com.example.localization.PlexoStrings
import com.example.model.CategoryOrderHelper
import com.example.model.ChannelEpgSummary
import com.example.model.EpgProgram
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.player.PlexoPlayerFactory
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElevatedSlate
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

@OptIn(UnstableApi::class)
@Composable
fun LiveTvScreen(
    strings: PlexoStrings,
    catalog: List<MediaItem>,
    categoryConfigs: List<ProfileCategoryConfigEntity>,
    favoriteIds: Set<String>,
    isKidsMode: Boolean = false,
    epgMap: Map<String, ChannelEpgSummary> = emptyMap(),
    scheduledReminderIds: Set<String> = emptySet(),
    lockedCategories: Set<String> = emptySet(),
    unlockedCategories: Set<String> = emptySet(),
    onLoadEpgForChannels: (List<MediaItem>) -> Unit = {},
    onToggleReminder: (MediaItem, EpgProgram) -> Unit = { _, _ -> },
    onRequestUnlockCategory: (String) -> Unit = {},
    onPlayChannel: (MediaItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    val context = LocalContext.current
    val channels = remember(catalog) { catalog.filter { it.type == MediaType.LIVE } }
    val categoryCounts = remember(channels) {
        channels.groupingBy { it.categoryName.trim() }.eachCount()
    }
    val visibleChannels = remember(channels, lockedCategories, unlockedCategories) {
        channels.filter { ch ->
            val cat = ch.categoryName.trim()
            cat !in lockedCategories || cat in unlockedCategories
        }
    }
    val favoriteChannelsCount = remember(visibleChannels, favoriteIds) {
        visibleChannels.count { it.id in favoriteIds }
    }
    val favFilterKey = "__LIVE_FAVORITES__"
    val orderedCategories = remember(channels, categoryConfigs) {
        CategoryOrderHelper.orderedVisibleCategories(channels, categoryConfigs, MediaType.LIVE)
    }
    val bouquetEntries = remember(orderedCategories, categoryCounts, visibleChannels.size, favoriteChannelsCount, strings.allLabel, strings.channelFavoritesTitle) {
        buildList {
            add(Triple(favFilterKey, strings.channelFavoritesTitle, favoriteChannelsCount))
            add(Triple(strings.allLabel, strings.allLabel, visibleChannels.size))
            orderedCategories.forEach { cat ->
                add(Triple(cat, cat, categoryCounts[cat] ?: 0))
            }
        }
    }

    var selectedCategory by remember(strings.allLabel) {
        mutableStateOf(strings.allLabel)
    }

    val filtered = remember(channels, visibleChannels, selectedCategory, strings.allLabel, favoriteIds, lockedCategories, unlockedCategories) {
        when (selectedCategory) {
            favFilterKey -> visibleChannels.filter { it.id in favoriteIds }
            strings.allLabel -> visibleChannels
            else -> {
                val isCatLocked = selectedCategory in lockedCategories && selectedCategory !in unlockedCategories
                if (isCatLocked) emptyList() else channels.filter { it.categoryName.trim() == selectedCategory }
            }
        }
    }

    // Track explicit channel clicked for live inline preview; second click opens Fullscreen.
    var previewChannelId by remember { mutableStateOf<String?>(null) }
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

    var isPreviewMuted by remember { mutableStateOf(false) }

    // Dedicated Live Inline Preview Player (released immediately when navigating away or entering fullscreen)
    val previewController = remember(context) {
        runCatching { PlexoPlayerFactory.createController(context) }.getOrNull()
    }
    var previewError by remember { mutableStateOf(false) }

    DisposableEffect(previewController) {
        val player = previewController?.player
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                previewError = true
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    previewError = false
                }
            }
        }
        player?.addListener(listener)
        onDispose {
            runCatching {
                player?.removeListener(listener)
                player?.stop()
                player?.release()
            }
        }
    }

    LaunchedEffect(currentChannel?.id, currentChannel?.streamUrl, isPreviewMuted) {
        val player = previewController?.player ?: return@LaunchedEffect
        val ch = currentChannel
        previewError = false
        player.volume = if (isPreviewMuted) 0f else 1f
        if (ch == null || ch.streamUrl.isBlank()) {
            player.stop()
        } else {
            runCatching {
                previewController.setUserAgent(PlexoPlayerFactory.UA_IPTV_SMARTERS)
                player.setMediaItem(PlexoPlayerFactory.buildMediaItem(ch.streamUrl, isOffline = false))
                player.prepare()
                player.playWhenReady = true
            }
        }
    }

    LaunchedEffect(filtered, currentChannel?.id) {
        val batch = buildList {
            if (currentChannel != null) add(currentChannel)
            addAll(filtered.take(12))
        }.distinctBy { it.id }
        if (batch.isNotEmpty()) {
            onLoadEpgForChannels(batch)
        }
    }

    val openFullscreenChannel: (MediaItem) -> Unit = { ch ->
        runCatching {
            previewController?.player?.playWhenReady = false
            previewController?.player?.stop()
        }
        onPlayChannel(ch)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
    ) {
        if (isKidsMode) {
            Surface(
                color = LiveEmerald.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.ChildCare, contentDescription = null, tint = LiveEmerald)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${strings.kidsModeBannerTitle} • ${strings.kidsModeBannerSubtitle}",
                        style = MaterialTheme.typography.labelMedium,
                        color = LiveEmerald,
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
                if (selectedBouquetRaw == strings.allLabel || selectedBouquetRaw == strings.channelFavoritesTitle) {
                    selectedBouquetRaw
                } else {
                    LocalMetadataTranslator.translateLabel(selectedBouquetRaw, strings.isArabic)
                }
            }

            // Shared Vertical Bouquets Column
            val bouquetsPane: @Composable (Modifier) -> Unit = { mod ->
                Column(
                    modifier = mod.background(MidnightSurface.copy(alpha = 0.72f)),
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
                    HorizontalDivider(color = BorderSubtle)

                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("live_bouquets_list"),
                    ) {
                        items(bouquetEntries, key = { "bouquet_${it.first}" }) { (key, label, count) ->
                            val selected = selectedCategory == key
                            val isLockedBouquet = key in lockedCategories && key !in unlockedCategories
                            val localizedLabel = remember(label, strings.isArabic) {
                                if (key == favFilterKey || key == strings.allLabel) label
                                else LocalMetadataTranslator.translateLabel(label, strings.isArabic)
                            }
                            Surface(
                                onClick = {
                                    if (isLockedBouquet) {
                                        onRequestUnlockCategory(key)
                                    } else {
                                        selectedCategory = key
                                    }
                                },
                                color = if (selected) PlexoCrimson else ElevatedSlate,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = when {
                                        isLockedBouquet -> ErrorRose.copy(alpha = 0.65f)
                                        selected -> RoyalGold
                                        else -> BorderSubtle.copy(alpha = 0.6f)
                                    },
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tvFocusHighlight(RoundedCornerShape(12.dp))
                                    .testTag(if (key == favFilterKey) "live_favorites_chip" else "live_bouquet_$key"),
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

            // Shared Vertical Channels Column (1st click = Live Preview, 2nd click = Fullscreen, Sibling 48.dp Favorite Heart)
            val channelsPane: @Composable (Modifier) -> Unit = { mod ->
                Column(modifier = mod) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = selectedBouquetLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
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
                    HorizontalDivider(color = BorderSubtle)

                    if (filtered.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (selectedCategory == favFilterKey) {
                                    if (strings.isArabic) "لم تضف أي قناة إلى مفضلة القنوات بعد" else "No favorite channels saved yet"
                                } else {
                                    if (strings.isArabic) "لا توجد قنوات بث مباشر في هذه الباقة" else "No live channels in this package"
                                },
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("live_channels_list"),
                        ) {
                            itemsIndexed(filtered, key = { _, it -> it.id }) { idx, ch ->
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
                                    Surface(
                                        onClick = {
                                            if (previewChannelId == ch.id) {
                                                openFullscreenChannel(ch)
                                            } else {
                                                previewChannelId = ch.id
                                            }
                                        },
                                        color = if (isPreviewing) MidnightSurface else ElevatedSlate,
                                        border = BorderStroke(
                                            width = if (isPreviewing) 1.6.dp else 1.dp,
                                            color = if (isPreviewing) RoyalGold else BorderSubtle,
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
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
                                                width = if (isWide) 78.dp else 60.dp,
                                                height = if (isWide) 48.dp else 40.dp,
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

                                    // Separate D-pad focusable Favorite toggle button (never trapped inside parent Card click)
                                    Surface(
                                        onClick = { onToggleFavorite(ch.id) },
                                        color = if (isFav) PlexoCrimson.copy(alpha = 0.18f) else ElevatedSlate,
                                        border = BorderStroke(1.dp, if (isFav) PlexoCrimson else BorderSubtle),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                                            .testTag("live_fav_${ch.id}"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                contentDescription = strings.addToFavorites,
                                                tint = if (isFav) PlexoCrimson else TextSecondary,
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

            // Shared Side Live Video Preview Pane
            val sidePreviewPane: @Composable (Modifier, Boolean) -> Unit = { mod, compactMode ->
                Column(
                    modifier = mod
                        .background(MidnightSurface.copy(alpha = 0.5f))
                        .then(if (!compactMode) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Live Video Box (Click video box to jump to Fullscreen!)
                    Surface(
                        onClick = { if (currentChannel != null) openFullscreenChannel(currentChannel) },
                        color = ObsidianBlack,
                        border = BorderStroke(1.5.dp, RoyalGold.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (compactMode) Modifier.height(176.dp)
                                else Modifier.aspectRatio(16f / 9f)
                            )
                            .tvFocusHighlight(RoundedCornerShape(16.dp))
                            .testTag("live_inline_preview_box"),
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            val player = previewController?.player
                            if (player != null && currentChannel != null && currentChannel.streamUrl.isNotBlank() && !previewError) {
                                AndroidView(
                                    factory = { ctx ->
                                        PlayerView(ctx).apply {
                                            useController = false
                                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                            layoutParams = ViewGroup.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                            )
                                            this.player = player
                                        }
                                    },
                                    update = { pv ->
                                        if (pv.player !== player) pv.player = player
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else if (currentChannel != null) {
                                AsyncImage(
                                    model = currentChannel.posterUrl.ifBlank { currentChannel.backdropUrl },
                                    contentDescription = currentChannel.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            // Top-start Live Preview badge
                            Surface(
                                color = PlexoCrimson.copy(alpha = 0.9f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = strings.livePreviewBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            // Top-end Sound Mute Toggle
                            IconButton(
                                onClick = { isPreviewMuted = !isPreviewMuted },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ObsidianBlack.copy(alpha = 0.65f))
                                    .tvFocusHighlight(CircleShape),
                            ) {
                                Icon(
                                    imageVector = if (isPreviewMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = strings.audioVolumeLabel,
                                    tint = if (isPreviewMuted) ErrorRose else RoyalGold,
                                    modifier = Modifier.size(18.dp),
                                )
                            }

                            // Bottom Hint Overlay
                            Surface(
                                color = ObsidianBlack.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(8.dp),
                            ) {
                                Text(
                                    text = strings.tapAgainFullscreenHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    if (currentChannel != null) {
                        val isCurrentFav = currentChannel.id in favoriteIds
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentChannel.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${strings.bouquetsTitle}: ${LocalMetadataTranslator.translateLabel(currentChannel.categoryName, strings.isArabic)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            IconButton(
                                onClick = { onToggleFavorite(currentChannel.id) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(ElevatedSlate)
                                    .tvFocusHighlight(CircleShape)
                                    .testTag("preview_favorite_button"),
                            ) {
                                Icon(
                                    imageVector = if (isCurrentFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = strings.addToFavorites,
                                    tint = if (isCurrentFav) PlexoCrimson else TextPrimary,
                                )
                            }

                            Button(
                                onClick = { openFullscreenChannel(currentChannel) },
                                colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .tvFocusHighlight(RoundedCornerShape(12.dp))
                                    .testTag("live_play_selected_fullscreen"),
                            ) {
                                Icon(Icons.Default.Fullscreen, contentDescription = strings.fullscreenModeLabel, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.fullscreenModeLabel, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1)
                            }
                        }

                        // EPG Guide Strip (Now Playing + Up Next + Reminder)
                        val currentEpg = epgMap[currentChannel.id]
                        val currentProgram = currentEpg?.current
                        val nextProgram = currentEpg?.next
                        if (currentProgram != null) {
                            val formatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
                            Surface(
                                color = ElevatedSlate.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, BorderSubtle),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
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
                                        trackColor = ObsidianBlack,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp)),
                                    )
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
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Surface(
                                                onClick = { onToggleReminder(currentChannel, nextProgram) },
                                                color = if (isReminded) LiveEmerald.copy(alpha = 0.2f) else PlexoCrimson.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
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
                                }
                            }
                        }

                        // Up/Down Preview Switching Buttons
                        if (previousChannel != null && nextChannel != null && !compactMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { previewChannelId = previousChannel.id },
                                    border = BorderStroke(1.dp, BorderSubtle),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .tvFocusHighlight(RoundedCornerShape(12.dp))
                                        .testTag("live_prev_channel_btn"),
                                ) {
                                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = strings.previousChannelLabel, tint = RoyalGold, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(previousChannel.title, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                OutlinedButton(
                                    onClick = { previewChannelId = nextChannel.id },
                                    border = BorderStroke(1.dp, BorderSubtle),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .tvFocusHighlight(RoundedCornerShape(12.dp))
                                        .testTag("live_next_channel_btn"),
                                ) {
                                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = strings.nextChannelLabel, tint = LiveEmerald, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(nextChannel.title, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            if (isWide) {
                // Wide / TV / Tablet: Vertical Bouquets | Vertical Channels | Side Live Preview Pane
                Row(modifier = Modifier.fillMaxSize()) {
                    bouquetsPane(
                        Modifier
                            .width(bouquetPaneWidth)
                            .fillMaxHeight()
                    )
                    VerticalDivider(color = BorderSubtle, thickness = 1.dp)
                    channelsPane(
                        Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                    )
                    VerticalDivider(color = BorderSubtle, thickness = 1.dp)
                    sidePreviewPane(
                        Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        false,
                    )
                }
            } else {
                // Portrait Phone: Compact Live Preview on top + Vertical Bouquets & Vertical Channels below
                Column(modifier = Modifier.fillMaxSize()) {
                    sidePreviewPane(
                        Modifier
                            .fillMaxWidth(),
                        true,
                    )
                    HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        bouquetsPane(
                            Modifier
                                .width(bouquetPaneWidth)
                                .fillMaxHeight()
                        )
                        VerticalDivider(color = BorderSubtle, thickness = 1.dp)
                        channelsPane(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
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
                    listOf(MidnightSurface, ObsidianBlack)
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
            AsyncImage(
                model = thumb,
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
