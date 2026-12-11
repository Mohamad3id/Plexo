@file:kotlin.OptIn(ExperimentalLayoutApi::class)

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ServerConnectionEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.translation.LocalMetadataTranslator
import com.example.localization.PlexoStrings
import com.example.model.AppUpdateInfo
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.WeatherCondition
import com.example.model.WeatherInfo
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.LocalPlexoPalette
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlexoCrimson
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThemeHomeLayout
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    strings: PlexoStrings,
    catalog: List<MediaItem>,
    pickedMovies: List<MediaItem>,
    pickedSeries: List<MediaItem>,
    watchHistory: List<WatchHistoryEntity>,
    favoriteIds: Set<String>,
    watchedIds: Set<String> = emptySet(),
    listState: LazyListState = rememberLazyListState(),
    lastFocusedKey: String? = null,
    onRememberFocusedKey: (String) -> Unit = {},
    isKidsMode: Boolean = false,
    activeServer: ServerConnectionEntity? = null,
    weatherInfo: WeatherInfo? = null,
    appUpdateInfo: AppUpdateInfo? = null,
    onRefreshWeather: () -> Unit = {},
    onOpenAppUpdateDialog: () -> Unit = {},
    onSelectMedia: (String) -> Unit,
    onPlayNow: (MediaItem) -> Unit,
    onWatchTrailer: (MediaItem) -> Unit = {},
    onEnrichFocusedMovie: (MediaItem) -> Unit = {},
    onResumeHistory: (WatchHistoryEntity) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSeeAllLive: () -> Unit,
    onSeeAllMovies: () -> Unit,
    onSeeAllSeries: () -> Unit,
    onOpenSmartSearch: () -> Unit = {},
    onOpenFavorites: () -> Unit,
    onOpenQrPairing: () -> Unit,
    onOpenShareAppQr: () -> Unit = {},
    onOpenSpeedTest: () -> Unit = {},
    onOpenScreenCast: (() -> Unit)? = null,
    onOpenSettings: () -> Unit,
    onSwitchServer: () -> Unit = {},
    onExitApp: () -> Unit = {},
) {
    val themeSpec = LocalPlexoPalette.current
    val homeLayout = themeSpec.homeLayout
    val posterCardWidth = when (homeLayout) {
        ThemeHomeLayout.CINEMA_BANNER_ROWS -> 146.dp
        ThemeHomeLayout.COMPACT_TILES_GRID -> 124.dp
        ThemeHomeLayout.SPOTLIGHT_SPLIT -> 158.dp
    }
    val favoriteItems = remember(catalog, favoriteIds) {
        catalog.filter { it.id in favoriteIds }
    }
    val featuredPool = remember(pickedMovies, pickedSeries) {
        (pickedMovies.take(4) + pickedSeries.take(2)).distinctBy { it.id }
    }
    var heroIndex by remember(featuredPool.size) { mutableIntStateOf(0) }

    val activeRestoreKey = remember(lastFocusedKey, strings.isArabic, featuredPool.isNotEmpty()) {
        lastFocusedKey ?: if (strings.isArabic) {
            if (featuredPool.isNotEmpty()) "hero_watch_button" else "home_speed_test_chip"
        } else null
    }
    val restoreFocusRequester = remember(activeRestoreKey) { FocusRequester() }
    LaunchedEffect(activeRestoreKey) {
        if (activeRestoreKey != null) {
            delay(90L)
            runCatching { restoreFocusRequester.requestFocus() }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        themeSpec.brandGlowTop.copy(alpha = 0.16f),
                        ObsidianBlack,
                        ObsidianBlack,
                    )
                )
            ),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        // Kids & Anime Safe Mode Active Banner
        if (isKidsMode) {
            item(key = "kids_mode_banner") {
                Surface(
                    color = LiveEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("kids_mode_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.ChildCare, contentDescription = null, tint = LiveEmerald, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.kidsModeBannerTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = LiveEmerald,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = strings.kidsModeBannerSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }
        }

        // Live Clock, Location, Weather & Subscription Days Remaining Strip
        item(key = "home_status_bar") {
            var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
            LaunchedEffect(Unit) {
                while (true) {
                    nowMs = System.currentTimeMillis()
                    delay(15_000L)
                }
            }
            val locale = remember(strings.isArabic) {
                if (strings.isArabic) Locale("ar") else Locale.ENGLISH
            }
            val timeStr = remember(nowMs, locale) {
                SimpleDateFormat("hh:mm a", locale).format(Date(nowMs))
            }
            val dateStr = remember(nowMs, locale) {
                SimpleDateFormat("EEE, dd MMM", locale).format(Date(nowMs))
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                modifier = Modifier.testTag("home_status_bar"),
            ) {
                // Merged Clock, Date, Location & Weather into ONE compact chip
                item(key = "status_clock_weather") {
                    val weatherIcon = when (weatherInfo?.condition) {
                        WeatherCondition.CLEAR -> Icons.Default.WbSunny
                        WeatherCondition.CLOUDY -> Icons.Default.Cloud
                        WeatherCondition.FOG -> Icons.Default.Cloud
                        WeatherCondition.RAIN -> Icons.Default.Grain
                        WeatherCondition.STORM -> Icons.Default.Thunderstorm
                        WeatherCondition.SNOW -> Icons.Default.AcUnit
                        null -> Icons.Default.LocationOn
                    }
                    val weatherLabel = when (weatherInfo?.condition) {
                        WeatherCondition.CLEAR -> strings.weatherClearLabel
                        WeatherCondition.CLOUDY -> strings.weatherCloudyLabel
                        WeatherCondition.FOG -> strings.weatherFogLabel
                        WeatherCondition.RAIN -> strings.weatherRainLabel
                        WeatherCondition.STORM -> strings.weatherStormLabel
                        WeatherCondition.SNOW -> strings.weatherSnowLabel
                        null -> if (strings.isArabic) "تحديث الموقع والطقس" else "Tap to load weather"
                    }
                    val weatherSubtitle = if (weatherInfo != null) {
                        "${weatherInfo.city} • ${weatherInfo.temperatureC}°C • $weatherLabel"
                    } else {
                        if (strings.isArabic) "الموقع والطقس" else "Location & Weather"
                    }
                    HomeInfoChip(
                        icon = weatherIcon,
                        title = "$timeStr • $dateStr",
                        subtitle = weatherSubtitle,
                        accent = ElectricSky,
                        onClick = onRefreshWeather,
                        testTag = "home_clock_weather_chip",
                    )
                }

                // Active Server Subscription Days Remaining
                if (activeServer != null) {
                    item(key = "status_subscription") {
                        val expMs = activeServer.expDateMs
                        val (subTitle, subColor) = if (expMs == null) {
                            strings.unlimitedSubscriptionLabel to LiveEmerald
                        } else {
                            val diffDays = ((expMs - nowMs) / 86_400_000L).toInt()
                            when {
                                diffDays <= 0 -> strings.serverExpiredBadge to ErrorRose
                                diffDays <= 7 -> "${strings.remainingDaysLabel}: $diffDays ${if (strings.isArabic) "يوم" else "days"}" to RoyalGold
                                else -> "${strings.remainingDaysLabel}: $diffDays ${if (strings.isArabic) "يوم" else "days"}" to LiveEmerald
                            }
                        }
                        HomeInfoChip(
                            icon = Icons.Default.Verified,
                            title = activeServer.name,
                            subtitle = subTitle,
                            accent = subColor,
                            testTag = "home_subscription_chip",
                        )
                    }
                }

                // Internet Speed Test Chip
                item(key = "status_speed_test") {
                    HomeInfoChip(
                        icon = Icons.Default.Speed,
                        title = strings.internetSpeedAction,
                        subtitle = if (strings.isArabic) "فحص الشبكة و 4K" else "Test Network & 4K",
                        accent = ElectricSky,
                        onClick = {
                            onRememberFocusedKey("home_speed_test_chip")
                            onOpenSpeedTest()
                        },
                        focusRequester = if (activeRestoreKey == "home_speed_test_chip") restoreFocusRequester else null,
                        onFocused = { onRememberFocusedKey("home_speed_test_chip") },
                        testTag = "home_speed_test_chip",
                    )
                }

                // App Update Available Badge
                if (appUpdateInfo?.isUpdateAvailable == true) {
                    item(key = "status_app_update") {
                        HomeInfoChip(
                            icon = Icons.Default.Download,
                            title = "${strings.newVersionLabel}: v${appUpdateInfo.latestVersionName}",
                            subtitle = strings.downloadUpdateAction,
                            accent = LiveEmerald,
                            onClick = onOpenAppUpdateDialog,
                            testTag = "home_app_update_chip",
                        )
                    }
                }
            }
        }

        // Theme-Styled Full-Bleed Cinematic Featured Hero Showcase
        if (featuredPool.isNotEmpty()) {
            item(key = "theme_hero_spotlight") {
                val safeIndex = heroIndex.coerceIn(0, featuredPool.lastIndex)
                val hero = featuredPool[safeIndex]
                val heroSynopsis = remember(hero.id, strings.isArabic) {
                    LocalMetadataTranslator.buildDisplaySynopsis(hero, strings.isArabic)
                }
                val isHeroWatched = hero.id in watchedIds
                Card(
                    onClick = {
                        onRememberFocusedKey("hero_watch_button")
                        onSelectMedia(hero.id)
                    },
                    shape = MaterialTheme.shapes.extraLarge,
                    border = BorderStroke(1.2.dp, themeSpec.primary.copy(alpha = 0.55f)),
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .tvFocusHighlight(MaterialTheme.shapes.extraLarge, borderColor = themeSpec.secondary)
                        .testTag("home_featured_hero_card"),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(228.dp),
                    ) {
                        AsyncImage(
                            model = hero.backdropUrl.ifBlank { hero.posterUrl },
                            contentDescription = hero.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            themeSpec.brandGlowTop.copy(alpha = 0.18f),
                                            ObsidianBlack.copy(alpha = 0.45f),
                                            ObsidianBlack.copy(alpha = 0.94f),
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    color = themeSpec.primary,
                                    shape = MaterialTheme.shapes.small,
                                ) {
                                    Text(
                                        text = themeSpec.badgeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                Surface(
                                    color = ObsidianBlack.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                                    shape = MaterialTheme.shapes.small,
                                ) {
                                    Text(
                                        text = "★ ${String.format(Locale.US, "%.1f", hero.rating.takeIf { it.isFinite() } ?: 0.0)} • ${hero.qualityLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoyalGold,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                if (isHeroWatched) {
                                    Surface(
                                        color = LiveEmerald,
                                        shape = MaterialTheme.shapes.small,
                                    ) {
                                        Text(
                                            text = strings.watchedBadgeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ObsidianBlack,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                            if (featuredPool.size > 1) {
                                IconButton(
                                    onClick = { heroIndex = (safeIndex + 1) % featuredPool.size },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(ObsidianBlack.copy(alpha = 0.6f))
                                        .tvFocusHighlight(CircleShape),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Next Featured",
                                        tint = Color.White,
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = hero.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = heroSynopsis,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Button(
                                    onClick = {
                                        onRememberFocusedKey("hero_watch_button")
                                        onPlayNow(hero)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PlexoCrimson,
                                        contentColor = Color.White,
                                    ),
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .let { if (activeRestoreKey == "hero_watch_button") it.focusRequester(restoreFocusRequester) else it }
                                        .onFocusChanged { if (it.isFocused || it.hasFocus) onRememberFocusedKey("hero_watch_button") }
                                        .tvFocusHighlight(MaterialTheme.shapes.medium)
                                        .testTag("hero_watch_button"),
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.watchNow, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onSelectMedia(hero.id) },
                                    border = BorderStroke(1.dp, BorderSubtle),
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .tvFocusHighlight(MaterialTheme.shapes.medium),
                                ) {
                                    Icon(Icons.Default.Info, contentDescription = strings.moreInfoLabel, tint = TextPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Last Watched ("آخر ما تم مشاهدته")
        if (watchHistory.isNotEmpty()) {
            item(key = "continue_header") {
                SectionHeader(title = strings.continueWatching)
            }
            item(key = "continue_row") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    itemsIndexed(watchHistory.take(12), key = { idx, h -> "hist_${h.profileId}_${h.mediaId}_$idx" }) { _, h ->
                        val progress = if (h.durationMs > 0L) (h.positionMs.toFloat() / h.durationMs).coerceIn(0f, 1f) else 0f
                        var isHistoryFocused by remember { mutableStateOf(false) }
                        val histKey = "hist_${h.mediaId}"
                        Card(
                            modifier = Modifier
                                .width(200.dp)
                                .let { if (activeRestoreKey == histKey) it.focusRequester(restoreFocusRequester) else it }
                                .onFocusChanged {
                                    isHistoryFocused = it.isFocused || it.hasFocus
                                    if (isHistoryFocused) onRememberFocusedKey(histKey)
                                }
                                .tvFocusHighlight(RoundedCornerShape(14.dp), borderColor = LiveEmerald)
                                .clickable {
                                    onRememberFocusedKey(histKey)
                                    onResumeHistory(h)
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isHistoryFocused) LiveEmerald.copy(alpha = 0.16f) else ElevatedSlate,
                            ),
                            border = BorderStroke(
                                width = if (isHistoryFocused) 2.5.dp else 1.dp,
                                color = if (isHistoryFocused) LiveEmerald else BorderSubtle.copy(alpha = 0.5f),
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(110.dp),
                                ) {
                                    AsyncImage(
                                        model = h.posterUrl,
                                        contentDescription = h.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Surface(
                                        color = LiveEmerald,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = strings.watchedBadgeLabel,
                                            tint = ObsidianBlack,
                                            modifier = Modifier
                                                .padding(3.dp)
                                                .size(13.dp),
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(ObsidianBlack.copy(alpha = 0.72f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = PlexoCrimson,
                                    trackColor = BorderSubtle,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp),
                                )
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(h.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(h.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Split Picked For You — Movies ("اخترنا لك • أفلام")
        if (pickedMovies.isNotEmpty()) {
            item(key = "picked_movies_header") {
                SectionHeader(
                    title = strings.pickedMoviesTitle,
                    actionLabel = if (strings.isArabic) "عرض الكل" else "View All",
                    onAction = onSeeAllMovies,
                )
            }
            item(key = "picked_movies_row") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    itemsIndexed(pickedMovies, key = { idx, pick -> "picked_m_${pick.id}_$idx" }) { _, pick ->
                        val cardKey = "picked_m_${pick.id}"
                        MediaPosterCard(
                            item = pick,
                            isFavorite = pick.id in favoriteIds,
                            isWatched = pick.id in watchedIds,
                            cardWidth = posterCardWidth,
                            focusRequester = if (activeRestoreKey == cardKey) restoreFocusRequester else null,
                            onClick = {
                                onRememberFocusedKey(cardKey)
                                onSelectMedia(pick.id)
                            },
                            onToggleFavorite = { onToggleFavorite(pick.id) },
                            onFocused = { onRememberFocusedKey(cardKey) },
                        )
                    }
                }
            }
        }

        // Split Picked For You — Series ("اخترنا لك • مسلسلات")
        if (pickedSeries.isNotEmpty()) {
            item(key = "picked_series_header") {
                SectionHeader(
                    title = strings.pickedSeriesTitle,
                    actionLabel = if (strings.isArabic) "عرض الكل" else "View All",
                    onAction = onSeeAllSeries,
                )
            }
            item(key = "picked_series_row") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    itemsIndexed(pickedSeries, key = { idx, pick -> "picked_s_${pick.id}_$idx" }) { _, pick ->
                        val cardKey = "picked_s_${pick.id}"
                        MediaPosterCard(
                            item = pick,
                            isFavorite = pick.id in favoriteIds,
                            isWatched = pick.id in watchedIds,
                            cardWidth = posterCardWidth,
                            focusRequester = if (activeRestoreKey == cardKey) restoreFocusRequester else null,
                            onClick = {
                                onRememberFocusedKey(cardKey)
                                onSelectMedia(pick.id)
                            },
                            onToggleFavorite = { onToggleFavorite(pick.id) },
                            onFocused = { onRememberFocusedKey(cardKey) },
                        )
                    }
                }
            }
        }

        // Favorites Row
        if (favoriteItems.isNotEmpty()) {
            item(key = "fav_header") {
                SectionHeader(
                    title = strings.favoritesTitle,
                    actionLabel = if (strings.isArabic) "عرض الكل" else "View All",
                    onAction = onOpenFavorites,
                )
            }
            item(key = "fav_row") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    itemsIndexed(favoriteItems, key = { idx, fav -> "home_fav_${fav.id}_$idx" }) { _, fav ->
                        val cardKey = "home_fav_${fav.id}"
                        MediaPosterCard(
                            item = fav,
                            isFavorite = true,
                            isWatched = fav.id in watchedIds,
                            cardWidth = posterCardWidth,
                            focusRequester = if (activeRestoreKey == cardKey) restoreFocusRequester else null,
                            onClick = {
                                onRememberFocusedKey(cardKey)
                                if (fav.type == MediaType.LIVE) onPlayNow(fav)
                                else onSelectMedia(fav.id)
                            },
                            onToggleFavorite = { onToggleFavorite(fav.id) },
                            onFocused = { onRememberFocusedKey(cardKey) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeInfoChip(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: (() -> Unit)? = null,
    testTag: String,
    compact: Boolean = false,
    focusRequester: FocusRequester? = null,
    onFocused: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 12.dp,
                vertical = if (compact) 10.dp else 8.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (compact) Arrangement.Center else Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(if (compact) 18.dp else 20.dp),
            )
            if (compact) {
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }

    val shape = MaterialTheme.shapes.medium
    if (onClick != null) {
        Surface(
            onClick = onClick,
            color = MidnightSurface,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            shape = shape,
            modifier = modifier
                .let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
                .onFocusChanged {
                    if (it.isFocused || it.hasFocus) onFocused?.invoke()
                }
                .tvFocusHighlight(shape)
                .testTag(testTag),
            content = content,
        )
    } else {
        Surface(
            color = MidnightSurface,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            shape = shape,
            modifier = modifier.testTag(testTag),
            content = content,
        )
    }
}
