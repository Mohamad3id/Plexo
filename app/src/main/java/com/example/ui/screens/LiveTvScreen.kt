package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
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
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ProfileCategoryConfigEntity
import com.example.localization.PlexoStrings
import com.example.model.CategoryOrderHelper
import com.example.model.ChannelEpgSummary
import com.example.model.EpgProgram
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.ui.components.SectionHeader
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
    val channels = remember(catalog) { catalog.filter { it.type == MediaType.LIVE } }
    val visibleChannels = remember(channels, lockedCategories, unlockedCategories) {
        channels.filter { ch ->
            val cat = ch.categoryName.trim()
            cat !in lockedCategories || cat in unlockedCategories
        }
    }
    val favoriteChannels = remember(visibleChannels, favoriteIds) {
        visibleChannels.filter { it.id in favoriteIds }
    }
    val favFilterKey = "__LIVE_FAVORITES__"
    val orderedCategories = remember(channels, categoryConfigs) {
        CategoryOrderHelper.orderedVisibleCategories(channels, categoryConfigs, MediaType.LIVE)
    }
    val bouquetEntries = remember(orderedCategories, channels, visibleChannels, favoriteChannels, strings.allLabel, strings.channelFavoritesTitle) {
        buildList {
            add(Triple(favFilterKey, strings.channelFavoritesTitle, favoriteChannels.size))
            add(Triple(strings.allLabel, strings.allLabel, visibleChannels.size))
            orderedCategories.forEach { cat ->
                val count = channels.count { it.categoryName.trim() == cat }
                add(Triple(cat, cat, count))
            }
        }
    }

    var selectedCategory by remember(bouquetEntries, strings.allLabel) {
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

    var activeChannelId by remember(filtered) {
        mutableStateOf(filtered.firstOrNull()?.id)
    }
    val activeIndex = remember(filtered, activeChannelId) {
        filtered.indexOfFirst { it.id == activeChannelId }.takeIf { it >= 0 } ?: 0
    }
    val currentChannel = filtered.getOrNull(activeIndex)
    val previousChannel = if (filtered.size > 1) {
        filtered[(activeIndex - 1 + filtered.size) % filtered.size]
    } else null
    val nextChannel = if (filtered.size > 1) {
        filtered[(activeIndex + 1) % filtered.size]
    } else null

    LaunchedEffect(filtered, currentChannel?.id) {
        val batch = buildList {
            if (currentChannel != null) add(currentChannel)
            addAll(filtered.take(12))
        }.distinctBy { it.id }
        if (batch.isNotEmpty()) {
            onLoadEpgForChannels(batch)
        }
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
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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

        // Current / Previous / Next Channel Bar with Bouquet & Thumbnail Preview
        if (currentChannel != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.48f)),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(PlexoCrimson.copy(alpha = 0.14f), RoyalGold.copy(alpha = 0.08f), Color.Transparent)
                            )
                        )
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ChannelThumbnailBox(
                            channel = currentChannel,
                            channelNumber = activeIndex + 1,
                            width = 92.dp,
                            height = 54.dp,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(color = LiveEmerald, shape = RoundedCornerShape(4.dp)) {
                                    Text(
                                        text = strings.currentChannelLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ObsidianBlack,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                                Text(
                                    text = currentChannel.qualityLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalGold,
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = currentChannel.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${strings.bouquetsTitle}: ${currentChannel.categoryName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Button(
                            onClick = { onPlayChannel(currentChannel) },
                            colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(42.dp)
                                .tvFocusHighlight(RoundedCornerShape(12.dp))
                                .testTag("live_play_selected_fullscreen"),
                        ) {
                            Icon(Icons.Default.Fullscreen, contentDescription = strings.fullscreenModeLabel, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.watchNow, style = MaterialTheme.typography.labelSmall, color = Color.White)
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

                    // Up/Down Channel Switching Strip (Previous ▲ | Next ▼)
                    if (previousChannel != null && nextChannel != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    activeChannelId = previousChannel.id
                                    onPlayChannel(previousChannel)
                                },
                                border = BorderStroke(1.dp, BorderSubtle),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .tvFocusHighlight(RoundedCornerShape(12.dp))
                                    .testTag("live_prev_channel_btn"),
                            ) {
                                Icon(Icons.Default.KeyboardArrowUp, contentDescription = strings.previousChannelLabel, tint = RoyalGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.previousChannelLabel, style = MaterialTheme.typography.labelSmall, color = RoyalGold, maxLines = 1)
                                    Text(previousChannel.title, style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    activeChannelId = nextChannel.id
                                    onPlayChannel(nextChannel)
                                },
                                border = BorderStroke(1.dp, BorderSubtle),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .tvFocusHighlight(RoundedCornerShape(12.dp))
                                    .testTag("live_next_channel_btn"),
                            ) {
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = strings.nextChannelLabel, tint = LiveEmerald, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.nextChannelLabel, style = MaterialTheme.typography.labelSmall, color = LiveEmerald, maxLines = 1)
                                    Text(nextChannel.title, style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(14.dp),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RoyalGold)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (strings.isArabic) "محرك تحسين الصورة الفوري للقنوات المباشرة" else "Live Channel Picture Enhancement Ready",
                        style = MaterialTheme.typography.titleSmall,
                        color = RoyalGold,
                    )
                }
            }
        }

        // Simultaneous Two-Pane Bouquets ("الباقات") + Channels ("القنوات") Guide
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val isWide = maxWidth >= 600.dp
            val bouquetPaneWidth = if (isWide) 220.dp else 128.dp
            val selectedBouquetLabel = bouquetEntries.firstOrNull { it.first == selectedCategory }?.second ?: strings.allLabel

            Row(modifier = Modifier.fillMaxSize()) {
                // Start Pane: Bouquets / Packages ("الباقات")
                Column(
                    modifier = Modifier
                        .width(bouquetPaneWidth)
                        .fillMaxHeight()
                        .background(MidnightSurface.copy(alpha = 0.65f)),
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
                                            text = label,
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

                VerticalDivider(color = BorderSubtle, thickness = 1.dp)

                // End Pane: Channels ("القنوات") belonging to selected bouquet
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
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
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("live_channels_list"),
                        ) {
                            itemsIndexed(filtered, key = { _, it -> it.id }) { idx, ch ->
                                val isFav = ch.id in favoriteIds
                                val isSelected = ch.id == currentChannel?.id
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .tvFocusHighlight(RoundedCornerShape(14.dp))
                                        .clickable {
                                            activeChannelId = ch.id
                                            onPlayChannel(ch)
                                        }
                                        .testTag("live_channel_${ch.id}"),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) MidnightSurface else ElevatedSlate,
                                    ),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.6.dp else 1.dp,
                                        color = if (isSelected) RoyalGold else BorderSubtle,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        ChannelThumbnailBox(
                                            channel = ch,
                                            channelNumber = idx + 1,
                                            width = if (isWide) 94.dp else 68.dp,
                                            height = if (isWide) 56.dp else 44.dp,
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .clip(CircleShape)
                                                        .background(LiveEmerald)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(ch.qualityLabel, style = MaterialTheme.typography.labelSmall, color = RoyalGold, maxLines = 1)
                                            }
                                            Text(
                                                text = ch.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (isSelected) RoyalGold else TextPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            val rowProg = epgMap[ch.id]?.current
                                            if (rowProg != null) {
                                                Text(
                                                    text = "${strings.epgNowLabel}: ${rowProg.title}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = LiveEmerald,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            } else {
                                                Text(
                                                    text = ch.categoryName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onToggleFavorite(ch.id) },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .tvFocusHighlight(CircleShape),
                                        ) {
                                            Icon(
                                                imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                contentDescription = "Favorite",
                                                tint = if (isFav) PlexoCrimson else TextSecondary,
                                                modifier = Modifier.size(18.dp),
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
}

@Composable
fun ChannelThumbnailBox(
    channel: MediaItem,
    channelNumber: Int?,
    width: androidx.compose.ui.unit.Dp,
    height: androidx.compose.ui.unit.Dp,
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
            modifier = Modifier.size(26.dp),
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
