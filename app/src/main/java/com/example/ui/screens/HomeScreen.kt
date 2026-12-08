@file:kotlin.OptIn(ExperimentalLayoutApi::class)

package com.example.ui.screens

import android.view.ViewGroup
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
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
import com.example.player.PlexoPlayerFactory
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
    isKidsMode: Boolean = false,
    activeServer: ServerConnectionEntity? = null,
    weatherInfo: WeatherInfo? = null,
    appUpdateInfo: AppUpdateInfo? = null,
    onRefreshWeather: () -> Unit = {},
    onOpenAppUpdateDialog: () -> Unit = {},
    onSelectMedia: (String) -> Unit,
    onPlayNow: (MediaItem) -> Unit,
    onEnrichFocusedMovie: (MediaItem) -> Unit = {},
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

    var focusedPromoMovieId by remember { mutableStateOf<String?>(null) }
    val focusedPromoMovie = remember(catalog, focusedPromoMovieId) {
        focusedPromoMovieId?.let { id ->
            catalog.firstOrNull { it.id == id && it.type == MediaType.MOVIE }
        }
    }

    LaunchedEffect(focusedPromoMovie?.id) {
        val m = focusedPromoMovie ?: return@LaunchedEffect
        delay(250L)
        onEnrichFocusedMovie(m)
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

        // Compact Side-by-Side Unique Quick Actions (No duplicate Settings/QR buttons already in TopBar)
        item(key = "quick_access_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("quick_access_bar"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuickCategoryButton(
                    title = strings.switchServerQuickLabel,
                    countText = null,
                    icon = Icons.Default.SwapHoriz,
                    accent = RoyalGold,
                    onClick = onSwitchServer,
                    testTag = "quick_switch_server_button",
                    modifier = Modifier.weight(1f),
                )
                QuickCategoryButton(
                    title = strings.shareLinkAction,
                    countText = null,
                    icon = Icons.Default.Share,
                    accent = LiveEmerald,
                    onClick = onOpenShareAppQr,
                    testTag = "quick_share_app_qr_button",
                    modifier = Modifier.weight(1f),
                )
                QuickCategoryButton(
                    title = strings.exitAppButton,
                    countText = null,
                    icon = Icons.Default.PowerSettingsNew,
                    accent = ErrorRose,
                    onClick = onExitApp,
                    testTag = "quick_exit_app_button",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Live Promo & Arabic Movie Info Spotlight (appears automatically on focusing any movie card)
        if (focusedPromoMovie != null) {
            item(key = "focused_movie_promo") {
                MoviePromoSpotlightBanner(
                    strings = strings,
                    movie = focusedPromoMovie,
                    isFavorite = focusedPromoMovie.id in favoriteIds,
                    onWatchNow = { onPlayNow(focusedPromoMovie) },
                    onMoreInfo = { onSelectMedia(focusedPromoMovie.id) },
                    onToggleFavorite = { onToggleFavorite(focusedPromoMovie.id) },
                    onDismiss = { focusedPromoMovieId = null },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
        }

        // Netflix-Style Latest Added Movies Billboard Carousel (hidden in Kids Mode)
        if (!isKidsMode && heroShowcaseList.isNotEmpty()) {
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
                        var isHistoryFocused by remember { mutableStateOf(false) }
                        Card(
                            modifier = Modifier
                                .width(200.dp)
                                .onFocusChanged { isHistoryFocused = it.isFocused || it.hasFocus }
                                .tvFocusHighlight(RoundedCornerShape(14.dp), borderColor = LiveEmerald)
                                .clickable { onResumeHistory(h) },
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
                    items(pickedMovies, key = { "picked_m_${it.id}" }) { pick ->
                        MediaPosterCard(
                            item = pick,
                            isFavorite = pick.id in favoriteIds,
                            onClick = { onSelectMedia(pick.id) },
                            onToggleFavorite = { onToggleFavorite(pick.id) },
                            onFocused = { focusedPromoMovieId = pick.id },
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
                    items(pickedSeries, key = { "picked_s_${it.id}" }) { pick ->
                        MediaPosterCard(
                            item = pick,
                            isFavorite = pick.id in favoriteIds,
                            onClick = { onSelectMedia(pick.id) },
                            onToggleFavorite = { onToggleFavorite(pick.id) },
                        )
                    }
                }
            }
        }

        // Latest Added Movies — Hidden when Kids Mode is active
        if (!isKidsMode && latestMovies.isNotEmpty()) {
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
                            onFocused = { focusedPromoMovieId = movie.id },
                        )
                    }
                }
            }
        }

        // Latest Added Series — Hidden when Kids Mode is active
        if (!isKidsMode && latestSeries.isNotEmpty()) {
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
                            onFocused = {
                                if (fav.type == MediaType.MOVIE) focusedPromoMovieId = fav.id
                            },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Live muted video promo + Arabic movie details banner triggered when focusing any movie card.
 */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun MoviePromoSpotlightBanner(
    strings: PlexoStrings,
    movie: MediaItem,
    isFavorite: Boolean,
    onWatchNow: () -> Unit,
    onMoreInfo: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val promoController = remember(context) {
        runCatching { PlexoPlayerFactory.createController(context) }.getOrNull()
    }
    var isPromoMuted by remember { mutableStateOf(true) }
    var promoVideoFailed by remember(movie.id) { mutableStateOf(false) }

    DisposableEffect(promoController) {
        val player = promoController?.player
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                promoVideoFailed = true
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    promoVideoFailed = false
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

    LaunchedEffect(movie.id, movie.streamUrl, isPromoMuted) {
        val player = promoController?.player ?: return@LaunchedEffect
        promoVideoFailed = false
        player.volume = if (isPromoMuted) 0f else 1f
        if (movie.streamUrl.isBlank()) {
            player.stop()
            return@LaunchedEffect
        }
        delay(320L)
        runCatching {
            promoController.setUserAgent(PlexoPlayerFactory.UA_IPTV_SMARTERS)
            player.setMediaItem(PlexoPlayerFactory.buildMediaItem(movie.streamUrl, isOffline = false))
            player.prepare()
            player.playWhenReady = true
        }.onFailure {
            promoVideoFailed = true
        }
    }

    val arabicGenres = remember(movie.id, movie.genres, movie.categoryName) {
        val raw = movie.genres.ifEmpty { listOf(movie.categoryName) }
        LocalMetadataTranslator.translateGenres(raw, targetArabic = true).take(4)
    }
    val arabicSynopsis = remember(movie.id, movie.overviewAr, movie.overview, movie.director, movie.cast) {
        LocalMetadataTranslator.buildDisplaySynopsis(movie, targetArabic = true)
    }

    Surface(
        color = MidnightSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.2.dp, RoyalGold.copy(alpha = 0.72f)),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("movie_promo_spotlight"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianBlack),
            ) {
                val player = promoController?.player
                if (player != null && movie.streamUrl.isNotBlank() && !promoVideoFailed) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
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
                } else {
                    AsyncImage(
                        model = movie.backdropUrl.ifBlank { movie.posterUrl },
                        contentDescription = movie.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.85f))
                            )
                        )
                )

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
                        Icon(Icons.Default.Movie, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = strings.moviePromoBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = { isPromoMuted = !isPromoMuted },
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(ObsidianBlack.copy(alpha = 0.72f))
                            .tvFocusHighlight(CircleShape),
                    ) {
                        Icon(
                            imageVector = if (isPromoMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = strings.audioVolumeLabel,
                            tint = if (isPromoMuted) ErrorRose else RoyalGold,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(ObsidianBlack.copy(alpha = 0.72f))
                            .tvFocusHighlight(CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                ) {
                    Text(
                        text = movie.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "★ ${String.format("%.1f", movie.rating)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalGold,
                            fontWeight = FontWeight.Bold,
                        )
                        if (movie.year > 1900) {
                            Text(
                                text = "• ${movie.year}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                            )
                        }
                        if (movie.durationMinutes > 0) {
                            Text(
                                text = "• ${movie.durationMinutes} دقيقة",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricSky,
                            )
                        }
                        if (arabicGenres.isNotEmpty()) {
                            Text(
                                text = "• ${arabicGenres.joinToString(" • ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = LiveEmerald,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Full Arabic Description & Credits
            Text(
                text = arabicSynopsis,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )

            if (movie.director.isNotBlank() || movie.cast.isNotEmpty()) {
                val creditsAr = buildString {
                    if (movie.director.isNotBlank()) append("المخرج: ${movie.director}")
                    if (movie.cast.isNotEmpty()) {
                        if (isNotEmpty()) append(" • ")
                        append("بطولة: ${movie.cast.take(3).joinToString("، ")}")
                    }
                }
                Text(
                    text = creditsAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onWatchNow,
                    colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .height(48.dp)
                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                        .testTag("promo_watch_button"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.watchNow, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onMoreInfo,
                    border = BorderStroke(1.dp, BorderSubtle),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                        .testTag("promo_info_button"),
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.moreInfoLabel, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onToggleFavorite,
                    border = BorderStroke(1.dp, if (isFavorite) PlexoCrimson else BorderSubtle),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .tvFocusHighlight(RoundedCornerShape(10.dp)),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = strings.addToFavorites,
                        tint = if (isFavorite) PlexoCrimson else TextPrimary,
                    )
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
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        color = ElevatedSlate,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .height(48.dp)
            .tvFocusHighlight(RoundedCornerShape(14.dp))
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(accent.copy(alpha = 0.22f), Color.Transparent)
                    )
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!countText.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(4.dp))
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
    onFocused: (() -> Unit)? = null,
) {
    val translatedGenres = remember(movie.id, strings.isArabic) {
        LocalMetadataTranslator.translateGenres(movie.genres, strings.isArabic)
    }
    val synopsis = remember(movie.id, strings.isArabic) {
        LocalMetadataTranslator.buildDisplaySynopsis(movie, strings.isArabic)
    }

    var isCardFocused by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier
            .width(292.dp)
            .onFocusChanged { focusState ->
                val focused = focusState.isFocused || focusState.hasFocus
                isCardFocused = focused
                if (focused) {
                    onFocused?.invoke()
                }
            }
            .tvFocusHighlight(RoundedCornerShape(16.dp), borderColor = LiveEmerald)
            .testTag("latest_movie_card_${movie.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCardFocused) LiveEmerald.copy(alpha = 0.16f) else ElevatedSlate,
        ),
        border = BorderStroke(
            width = if (isCardFocused) 2.5.dp else 1.dp,
            color = if (isCardFocused) LiveEmerald else BorderSubtle.copy(alpha = 0.65f),
        ),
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
