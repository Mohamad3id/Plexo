package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlexoCrimson
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VibrantViolet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    strings: PlexoStrings,
    catalog: List<MediaItem>,
    pickedForYou: List<MediaItem>,
    watchHistory: List<WatchHistoryEntity>,
    favoriteIds: Set<String>,
    isKidsMode: Boolean = false,
    activeServer: ServerConnectionEntity? = null,
    weatherInfo: WeatherInfo? = null,
    appUpdateInfo: AppUpdateInfo? = null,
    onRefreshWeather: () -> Unit = {},
    onOpenAppUpdateDialog: () -> Unit = {},
    onSelectMedia: (String) -> Unit,
    onPlayNow: (MediaItem) -> Unit,
    onResumeHistory: (WatchHistoryEntity) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSeeAllLive: () -> Unit,
    onSeeAllMovies: () -> Unit,
    onSeeAllSeries: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenQrPairing: () -> Unit,
    onOpenShareAppQr: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onSwitchServer: () -> Unit = {},
    onExitApp: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val serverVod = remember(catalog) {
        catalog.filter { it.type != MediaType.LIVE }
    }
    val liveChannels = remember(catalog) { catalog.filter { it.type == MediaType.LIVE } }
    val movies = remember(catalog) { catalog.filter { it.type == MediaType.MOVIE } }
    val series = remember(catalog) { catalog.filter { it.type == MediaType.SERIES } }
    val latestMovies = remember(movies) {
        movies.sortedByDescending { it.addedTimestamp }.distinctBy { it.groupKey }.take(15)
    }
    val heroShowcaseList = remember(latestMovies, serverVod, catalog) {
        when {
            latestMovies.isNotEmpty() -> latestMovies.take(8)
            serverVod.isNotEmpty() -> serverVod.take(6)
            else -> catalog.take(4)
        }
    }
    val latestSeries = remember(series) {
        series.sortedByDescending { it.addedTimestamp }.distinctBy { it.groupKey }.take(15)
    }
    val favoriteItems = remember(catalog, favoriteIds) {
        catalog.filter { it.id in favoriteIds }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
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
                // Live Clock & Date
                item(key = "status_clock") {
                    HomeInfoChip(
                        icon = Icons.Default.Schedule,
                        title = timeStr,
                        subtitle = dateStr,
                        accent = RoyalGold,
                        testTag = "home_clock_chip",
                    )
                }

                // Location & Live Weather
                item(key = "status_weather") {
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
                    val weatherTitle = if (weatherInfo != null) {
                        "${weatherInfo.city} • ${weatherInfo.temperatureC}°C"
                    } else {
                        if (strings.isArabic) "الموقع والطقس" else "Location & Weather"
                    }
                    HomeInfoChip(
                        icon = weatherIcon,
                        title = weatherTitle,
                        subtitle = weatherLabel,
                        accent = ElectricSky,
                        onClick = onRefreshWeather,
                        testTag = "home_weather_chip",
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

        // Single Action Strip (Switch Server, Exit, Share QR, QR Pairing, Settings — without duplicating Top/Bottom Tabs)
        item(key = "quick_access_bar") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            ) {
                item(key = "qa_switch_server") {
                    QuickCategoryButton(
                        title = strings.switchServerQuickLabel,
                        countText = null,
                        icon = Icons.Default.SwapHoriz,
                        accent = RoyalGold,
                        onClick = onSwitchServer,
                        testTag = "quick_switch_server_button",
                    )
                }
                item(key = "qa_exit_app") {
                    QuickCategoryButton(
                        title = strings.exitAppButton,
                        countText = null,
                        icon = Icons.Default.PowerSettingsNew,
                        accent = ErrorRose,
                        onClick = onExitApp,
                        testTag = "quick_exit_app_button",
                    )
                }
                item(key = "qa_share_app") {
                    QuickCategoryButton(
                        title = strings.shareLinkAction,
                        countText = "QR",
                        icon = Icons.Default.Share,
                        accent = LiveEmerald,
                        onClick = onOpenShareAppQr,
                        testTag = "quick_share_app_qr_button",
                    )
                }
                item(key = "qa_qr") {
                    QuickCategoryButton(
                        title = "QR",
                        countText = null,
                        icon = Icons.Default.QrCode2,
                        accent = ElectricSky,
                        onClick = onOpenQrPairing,
                        testTag = "quick_qr_button",
                    )
                }
                item(key = "qa_settings") {
                    QuickCategoryButton(
                        title = strings.appSettingsTitle,
                        countText = null,
                        icon = Icons.Default.Settings,
                        accent = RoyalGold,
                        onClick = onOpenSettings,
                        testTag = "quick_settings_button",
                    )
                }
            }
        }

        // Netflix-Style Latest Added Movies Billboard Carousel
        if (heroShowcaseList.isNotEmpty()) {
            item(key = "netflix_hero_carousel") {
                val pagerState = rememberPagerState(pageCount = { heroShowcaseList.size })
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        pageSpacing = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_hero_card"),
                    ) { pageIndex ->
                        val featured = heroShowcaseList[pageIndex]
                        val translatedGenres = remember(featured.id, strings.isArabic) {
                            LocalMetadataTranslator.translateGenres(featured.genres, strings.isArabic)
                        }
                        val synopsisText = remember(featured.id, strings.isArabic) {
                            LocalMetadataTranslator.buildDisplaySynopsis(featured, strings.isArabic)
                        }
                        val isFav = featured.id in favoriteIds

                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            border = BorderStroke(1.dp, BorderSubtle.copy(alpha = 0.7f)),
                            color = MidnightSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(410.dp),
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AsyncImage(
                                    model = featured.backdropUrl.ifBlank { featured.posterUrl },
                                    contentDescription = featured.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to ObsidianBlack.copy(alpha = 0.45f),
                                                0.35f to Color.Transparent,
                                                0.62f to ObsidianBlack.copy(alpha = 0.78f),
                                                1.0f to ObsidianBlack.copy(alpha = 0.98f),
                                            )
                                        )
                                )

                                // Top Netflix-style New Release & Quality Pills
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        color = PlexoCrimson,
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Text(
                                            text = "P • ${strings.netflixNewBadge}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        )
                                    }
                                    Surface(
                                        color = RoyalGold,
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Text(
                                            text = featured.qualityLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ObsidianBlack,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                    Surface(
                                        color = ObsidianBlack.copy(alpha = 0.75f),
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Default.Star, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(13.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(String.format("%.1f", featured.rating), style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                        }
                                    }
                                }

                                // TV-friendly Hero Carousel Prev/Next Controls
                                if (heroShowcaseList.size > 1) {
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        IconButton(
                                            onClick = {
                                                val prev = (pagerState.currentPage - 1 + heroShowcaseList.size) % heroShowcaseList.size
                                                scope.launch { pagerState.animateScrollToPage(prev) }
                                            },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(ObsidianBlack.copy(alpha = 0.7f))
                                                .tvFocusHighlight(CircleShape),
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous", tint = TextPrimary)
                                        }
                                        IconButton(
                                            onClick = {
                                                val next = (pagerState.currentPage + 1) % heroShowcaseList.size
                                                scope.launch { pagerState.animateScrollToPage(next) }
                                            },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(ObsidianBlack.copy(alpha = 0.7f))
                                                .tvFocusHighlight(CircleShape),
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next", tint = TextPrimary)
                                        }
                                    }
                                }

                                // Bottom Full Movie Metadata + Netflix Actions
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                ) {
                                    Text(
                                        text = featured.title,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))

                                    // Genre & Runtime & Year Metadata Bar
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        if (featured.year > 1900) {
                                            Text(
                                                text = featured.year.toString(),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = RoyalGold,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        if (featured.durationMinutes > 0) {
                                            val durUnit = if (strings.isArabic) "دقيقة" else "min"
                                            Text(
                                                text = "• ${featured.durationMinutes} $durUnit",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextPrimary,
                                            )
                                        }
                                        val genreLine = translatedGenres.take(3).joinToString(" • ")
                                        if (genreLine.isNotBlank()) {
                                            Text(
                                                text = "• $genreLine",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ElectricSky,
                                                fontWeight = FontWeight.Medium,
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = synopsisText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )

                                    if (featured.director.isNotBlank() || featured.cast.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(5.dp))
                                        val creditsSummary = buildString {
                                            if (featured.director.isNotBlank()) {
                                                append(if (strings.isArabic) "إخراج: ${featured.director}" else "Dir: ${featured.director}")
                                            }
                                            if (featured.cast.isNotEmpty()) {
                                                if (isNotEmpty()) append(" • ")
                                                append(featured.cast.take(2).joinToString("، "))
                                            }
                                        }
                                        Text(
                                            text = creditsSummary,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RoyalGold.copy(alpha = 0.9f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Button(
                                            onClick = {
                                                if (featured.type == MediaType.SERIES) onSelectMedia(featured.id)
                                                else onPlayNow(featured)
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color.White,
                                                contentColor = ObsidianBlack,
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1.1f)
                                                .height(48.dp)
                                                .tvFocusHighlight(RoundedCornerShape(10.dp))
                                                .testTag("hero_watch_now_button"),
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(strings.watchNow, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = { onSelectMedia(featured.id) },
                                            border = BorderStroke(1.dp, BorderSubtle),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = ElevatedSlate.copy(alpha = 0.72f),
                                                contentColor = TextPrimary,
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .tvFocusHighlight(RoundedCornerShape(10.dp))
                                                .testTag("hero_more_info_button"),
                                        ) {
                                            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(strings.moreInfoLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        OutlinedButton(
                                            onClick = { onToggleFavorite(featured.id) },
                                            border = BorderStroke(1.dp, if (isFav) PlexoCrimson else BorderSubtle),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .tvFocusHighlight(RoundedCornerShape(10.dp)),
                                        ) {
                                            Icon(
                                                imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                contentDescription = strings.addToFavorites,
                                                tint = if (isFav) PlexoCrimson else TextPrimary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Carousel Pager Indicators
                    if (heroShowcaseList.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            heroShowcaseList.forEachIndexed { idx, _ ->
                                val selected = pagerState.currentPage == idx
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .width(if (selected) 24.dp else 8.dp)
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) PlexoCrimson else BorderSubtle)
                                        .clickable {
                                            scope.launch { pagerState.animateScrollToPage(idx) }
                                        }
                                )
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
                    items(watchHistory.take(12), key = { "${it.profileId}_${it.mediaId}" }) { h ->
                        val progress = if (h.durationMs > 0L) (h.positionMs.toFloat() / h.durationMs).coerceIn(0f, 1f) else 0f
                        Card(
                            modifier = Modifier
                                .width(200.dp)
                                .tvFocusHighlight(RoundedCornerShape(14.dp))
                                .clickable { onResumeHistory(h) },
                            colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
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

        // Interactive Recommendations ("اخترنا لك • قد تحب مشاهدته")
        if (pickedForYou.isNotEmpty()) {
            item(key = "picked_header") {
                SectionHeader(title = strings.pickedForYouTitle)
            }
            item(key = "picked_row") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    items(pickedForYou, key = { "picked_${it.id}" }) { pick ->
                        MediaPosterCard(
                            item = pick,
                            isFavorite = pick.id in favoriteIds,
                            onClick = {
                                if (pick.type == MediaType.LIVE) onPlayNow(pick)
                                else onSelectMedia(pick.id)
                            },
                            onToggleFavorite = { onToggleFavorite(pick.id) },
                        )
                    }
                }
            }
        }

        // Latest Added Movies ("أحدث الأفلام المضافة") — Netflix-style Landscape Cards with Full Details
        if (latestMovies.isNotEmpty()) {
            item(key = "latest_movies_header") {
                SectionHeader(
                    title = strings.latestMoviesTitle,
                    actionLabel = if (strings.isArabic) "عرض الكل" else "View All",
                    onAction = onSeeAllMovies,
                )
            }
            item(key = "latest_movies_row") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    items(latestMovies, key = { "latest_m_${it.id}" }) { movie ->
                        NetflixLatestMovieCard(
                            strings = strings,
                            movie = movie,
                            isFavorite = movie.id in favoriteIds,
                            onSelectMedia = { onSelectMedia(movie.id) },
                            onPlayNow = { onPlayNow(movie) },
                            onToggleFavorite = { onToggleFavorite(movie.id) },
                        )
                    }
                }
            }
        }

        // Latest Added Series ("أحدث المسلسلات المضافة")
        if (latestSeries.isNotEmpty()) {
            item(key = "latest_series_header") {
                SectionHeader(
                    title = strings.latestSeriesTitle,
                    actionLabel = if (strings.isArabic) "عرض الكل" else "View All",
                    onAction = onSeeAllSeries,
                )
            }
            item(key = "latest_series_row") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    items(latestSeries, key = { "latest_s_${it.id}" }) { item ->
                        MediaPosterCard(
                            item = item,
                            isFavorite = item.id in favoriteIds,
                            onClick = { onSelectMedia(item.id) },
                            onToggleFavorite = { onToggleFavorite(item.id) },
                        )
                    }
                }
            }
        }

        // Live Channels Strip (Exact Server Order + User Category Order)
        if (liveChannels.isNotEmpty()) {
            item(key = "live_header") {
                SectionHeader(
                    title = strings.liveChannelsNow,
                    actionLabel = if (strings.isArabic) "عرض الكل" else "View All",
                    onAction = onSeeAllLive,
                )
            }
            item(key = "live_row") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    items(liveChannels.take(15), key = { it.id }) { ch ->
                        Card(
                            modifier = Modifier
                                .width(190.dp)
                                .tvFocusHighlight(RoundedCornerShape(14.dp))
                                .clickable { onPlayNow(ch) },
                            colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                            border = BorderStroke(1.dp, BorderSubtle),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ObsidianBlack),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (ch.posterUrl.isNotBlank()) {
                                        AsyncImage(model = ch.posterUrl, contentDescription = ch.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    } else {
                                        Icon(Icons.Default.LiveTv, contentDescription = null, tint = PlexoCrimson)
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(LiveEmerald)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("LIVE • ${ch.qualityLabel}", style = MaterialTheme.typography.labelSmall, color = LiveEmerald)
                                    }
                                    Text(ch.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = LocalMetadataTranslator.translateLabel(ch.categoryName, strings.isArabic),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Movies Row (Exact Server Order + User Category Order)
        if (movies.isNotEmpty()) {
            item(key = "movies_header") {
                SectionHeader(
                    title = strings.moviesSection,
                    actionLabel = if (strings.isArabic) "عرض الكل" else "View All",
                    onAction = onSeeAllMovies,
                )
            }
            item(key = "movies_row") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    items(movies.take(25), key = { it.id }) { movie ->
                        MediaPosterCard(
                            item = movie,
                            isFavorite = movie.id in favoriteIds,
                            onClick = { onSelectMedia(movie.id) },
                            onToggleFavorite = { onToggleFavorite(movie.id) },
                        )
                    }
                }
            }
        }

        // Series Row (Exact Server Order + User Category Order)
        if (series.isNotEmpty()) {
            item(key = "series_header") {
                SectionHeader(
                    title = strings.seriesSection,
                    actionLabel = if (strings.isArabic) "عرض الكل" else "View All",
                    onAction = onSeeAllSeries,
                )
            }
            item(key = "series_row") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    items(series.take(25), key = { it.id }) { item ->
                        MediaPosterCard(
                            item = item,
                            isFavorite = item.id in favoriteIds,
                            onClick = { onSelectMedia(item.id) },
                            onToggleFavorite = { onToggleFavorite(item.id) },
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
                    items(favoriteItems, key = { it.id }) { fav ->
                        MediaPosterCard(
                            item = fav,
                            isFavorite = true,
                            onClick = {
                                if (fav.type == MediaType.LIVE) onPlayNow(fav)
                                else onSelectMedia(fav.id)
                            },
                            onToggleFavorite = { onToggleFavorite(fav.id) },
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
) {
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                )
            }
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            color = MidnightSurface,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .tvFocusHighlight(RoundedCornerShape(14.dp))
                .testTag(testTag),
            content = content,
        )
    } else {
        Surface(
            color = MidnightSurface,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.testTag(testTag),
            content = content,
        )
    }
}

@Composable
private fun QuickCategoryButton(
    title: String,
    countText: String?,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        color = ElevatedSlate,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .tvFocusHighlight(RoundedCornerShape(16.dp))
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(accent.copy(alpha = 0.22f), Color.Transparent)
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
            )
            if (!countText.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    color = accent.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NetflixLatestMovieCard(
    strings: PlexoStrings,
    movie: MediaItem,
    isFavorite: Boolean,
    onSelectMedia: () -> Unit,
    onPlayNow: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val translatedGenres = remember(movie.id, strings.isArabic) {
        LocalMetadataTranslator.translateGenres(movie.genres, strings.isArabic)
    }
    val synopsis = remember(movie.id, strings.isArabic) {
        LocalMetadataTranslator.buildDisplaySynopsis(movie, strings.isArabic)
    }

    Card(
        modifier = Modifier
            .width(292.dp)
            .testTag("latest_movie_card_${movie.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
        border = BorderStroke(1.dp, BorderSubtle.copy(alpha = 0.65f)),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .background(MidnightSurface),
            ) {
                AsyncImage(
                    model = movie.backdropUrl.ifBlank { movie.posterUrl },
                    contentDescription = movie.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    ObsidianBlack.copy(alpha = 0.88f),
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(color = PlexoCrimson, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = strings.netflixNewBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                    Surface(color = RoyalGold, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = movie.qualityLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianBlack,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(36.dp)
                        .tvFocusHighlight(CircleShape),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = strings.addToFavorites,
                        tint = if (isFavorite) PlexoCrimson else Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Surface(
                    onClick = onPlayNow,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(44.dp)
                        .tvFocusHighlight(CircleShape),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = strings.watchNow,
                            tint = ObsidianBlack,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = String.format("%.1f", movie.rating),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (movie.year > 1900) {
                        Text(
                            text = movie.year.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalGold,
                        )
                    }
                    if (movie.durationMinutes > 0) {
                        val unit = if (strings.isArabic) "د" else "m"
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Schedule, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "${movie.durationMinutes}$unit",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = movie.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val genreLine = translatedGenres.take(3).joinToString(" • ").ifBlank {
                    LocalMetadataTranslator.translateLabel(movie.categoryName, strings.isArabic)
                }
                Text(
                    text = genreLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricSky,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = synopsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onPlayNow,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PlexoCrimson,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                            .testTag("latest_watch_${movie.id}"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.watchNow, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onSelectMedia,
                        border = BorderStroke(1.dp, BorderSubtle),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                            .testTag("latest_info_${movie.id}"),
                    ) {
                        Icon(Icons.Default.Info, contentDescription = strings.moreInfoLabel, tint = RoyalGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.moreInfoLabel, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
