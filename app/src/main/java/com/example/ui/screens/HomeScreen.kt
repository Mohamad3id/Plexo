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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.local.ServerConnectionEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.translation.LocalMetadataTranslator
import com.example.localization.PlexoStrings
import com.example.model.AppUpdateInfo
import com.example.model.FollowedTeam
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.PlexoProfileMode
import com.example.model.SportCategory
import com.example.model.TeamDetailsUiState
import com.example.model.TeamScheduleItem
import com.example.model.TeamStatMetric
import com.example.model.WeatherCondition
import com.example.model.WeatherInfo
import com.example.model.WorldSportsEvent
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.tvFocusHighlight
import com.example.ui.state.HomeCursorState
import com.example.ui.state.rememberOneShotFocusRestorer
import com.example.ui.state.rememberPageFocus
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
    latestAdditions: List<MediaItem> = emptyList(),
    watchHistory: List<WatchHistoryEntity>,
    favoriteIds: Set<String>,
    watchedIds: Set<String> = emptySet(),
    cursorState: HomeCursorState? = null,
    listState: LazyListState = cursorState?.listState ?: rememberLazyListState(),
    lastFocusedKey: String? = cursorState?.lastFocusedKey,
    onRememberFocusedKey: (String) -> Unit = { cursorState?.lastFocusedKey = it },
    isKidsMode: Boolean = false,
    profileMode: PlexoProfileMode = PlexoProfileMode.ORIGINAL,
    worldSportsEvents: List<WorldSportsEvent> = emptyList(),
    isLoadingSportsEvents: Boolean = false,
    sportsEventsError: Boolean = false,
    followedTeams: List<FollowedTeam> = emptyList(),
    selectedTeamDetails: TeamDetailsUiState? = null,
    onToggleFollowTeam: (FollowedTeam) -> Unit = {},
    onOpenTeamDetails: (FollowedTeam) -> Unit = {},
    onCloseTeamDetails: () -> Unit = {},
    onRefreshWorldSports: () -> Unit = {},
    onSwitchWatchingMode: () -> Unit = {},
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
    val effectiveKidsMode = isKidsMode || profileMode == PlexoProfileMode.KIDS
    val isSportsMode = profileMode == PlexoProfileMode.SPORTS
    val isCustomMode = profileMode == PlexoProfileMode.CUSTOM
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
    val featuredPool = remember(latestAdditions, pickedMovies, pickedSeries) {
        (latestAdditions.ifEmpty { pickedMovies.take(4) + pickedSeries.take(2) }).distinctBy { it.id }
    }
    var localHeroIndex by remember(featuredPool.size) { mutableIntStateOf(cursorState?.heroIndex ?: 0) }
    val heroIndex = cursorState?.heroIndex ?: localHeroIndex
    val updateHeroIndex: (Int) -> Unit = { next ->
        if (cursorState != null) cursorState.heroIndex = next else localHeroIndex = next
    }
    LaunchedEffect(featuredPool.size) {
        if (featuredPool.isNotEmpty() && heroIndex > featuredPool.lastIndex) {
            updateHeroIndex(0)
        }
    }
    val continueRowState = cursorState?.continueRowState ?: rememberLazyListState()
    val pickedMoviesRowState = cursorState?.pickedMoviesRowState ?: rememberLazyListState()
    val pickedSeriesRowState = cursorState?.pickedSeriesRowState ?: rememberLazyListState()
    val favRowState = cursorState?.favRowState ?: rememberLazyListState()
    var selectedSportCategory by remember { mutableStateOf(SportCategory.ALL) }

    val savedHomeFocusKey = cursorState?.lastFocusedKey ?: lastFocusedKey
    val rememberHomeFocus: (String) -> Unit = { key ->
        cursorState?.lastFocusedKey = key
        onRememberFocusedKey(key)
    }
    val defaultHomeFocus = if (strings.isArabic) {
        when {
            isSportsMode -> "sport_cat_all"
            featuredPool.isNotEmpty() -> "hero_watch_button"
            else -> "home_speed_test_chip"
        }
    } else null
    val (activeRestoreKey, restoreFocusRequester) = rememberOneShotFocusRestorer(
        sessionKey = "${effectiveKidsMode}_${profileMode.name}_${featuredPool.isNotEmpty()}",
        savedFocusKey = savedHomeFocusKey,
        defaultFocusKey = defaultHomeFocus,
    )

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
        // Active Mode Banner (Kids & Anime, Sports, or Custom Mode)
        if (effectiveKidsMode || isSportsMode || isCustomMode) {
            item(key = "active_mode_banner") {
                val (bannerTitle, bannerSub, bannerAccent, bannerIcon) = when {
                    effectiveKidsMode -> listOf(
                        strings.kidsModeBannerTitle,
                        strings.kidsModeBannerSubtitle,
                        LiveEmerald,
                        Icons.Default.ChildCare,
                    )
                    isSportsMode -> listOf(
                        strings.sportsModeBannerTitle,
                        strings.sportsModeBannerSubtitle,
                        ElectricSky,
                        Icons.Default.SportsSoccer,
                    )
                    else -> listOf(
                        strings.customModeBannerTitle,
                        strings.customModeBannerSubtitle,
                        RoyalGold,
                        Icons.Default.Tune,
                    )
                }
                val accent = bannerAccent as Color
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag(
                            when {
                                effectiveKidsMode -> "kids_mode_banner"
                                isSportsMode -> "sports_mode_banner"
                                else -> "custom_mode_banner"
                            }
                        ),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(bannerIcon as ImageVector, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bannerTitle as String,
                                style = MaterialTheme.typography.titleSmall,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = bannerSub as String,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onSwitchWatchingMode,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(RoundedCornerShape(12.dp))
                                .testTag("home_switch_mode_button"),
                        ) {
                            Text(
                                text = strings.switchModeActionLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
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
                        onClick = {
                            rememberHomeFocus("home_clock_weather_chip")
                            onRefreshWeather()
                        },
                        focusRequester = if (activeRestoreKey == "home_clock_weather_chip") restoreFocusRequester else null,
                        onFocused = { rememberHomeFocus("home_clock_weather_chip") },
                        testTag = "home_clock_weather_chip",
                    )
                }

                // Active Server Subscription Days Remaining
                if (activeServer != null) {
                    item(key = "status_subscription") {
                        val expMs = activeServer.expDateMs
                        val (subTitle, subColor) = if (expMs <= 0L) {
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

                // Switch Watching Mode ("من يشاهد الآن؟")
                item(key = "status_switch_mode") {
                    HomeInfoChip(
                        icon = Icons.Default.SwapHoriz,
                        title = strings.switchModeActionLabel,
                        subtitle = strings.whoIsWatching,
                        accent = RoyalGold,
                        onClick = {
                            rememberHomeFocus("home_switch_mode_chip")
                            onSwitchWatchingMode()
                        },
                        focusRequester = if (activeRestoreKey == "home_switch_mode_chip") restoreFocusRequester else null,
                        onFocused = { rememberHomeFocus("home_switch_mode_chip") },
                        testTag = "home_switch_mode_chip",
                    )
                }

                // Internet Speed Test Chip
                item(key = "status_speed_test") {
                    HomeInfoChip(
                        icon = Icons.Default.Speed,
                        title = strings.internetSpeedAction,
                        subtitle = if (strings.isArabic) "فحص الشبكة و 4K" else "Test Network & 4K",
                        accent = ElectricSky,
                        onClick = {
                            rememberHomeFocus("home_speed_test_chip")
                            onOpenSpeedTest()
                        },
                        focusRequester = if (activeRestoreKey == "home_speed_test_chip") restoreFocusRequester else null,
                        onFocused = { rememberHomeFocus("home_speed_test_chip") },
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
                            onClick = {
                                rememberHomeFocus("home_app_update_chip")
                                onOpenAppUpdateDialog()
                            },
                            focusRequester = if (activeRestoreKey == "home_app_update_chip") restoreFocusRequester else null,
                            onFocused = { rememberHomeFocus("home_app_update_chip") },
                            testTag = "home_app_update_chip",
                        )
                    }
                }
            }
        }

        // World Sports Events Hub ("أهم الأحداث الرياضية في العالم") on HomeScreen in Sports Mode
        if (isSportsMode) {
            item(key = "sports_quick_navigation") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("sports_quick_nav_row"),
                ) {
                    item(key = "sports_jump_live") {
                        Button(
                            onClick = onSeeAllLive,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricSky.copy(alpha = 0.2f), contentColor = TextPrimary),
                            border = BorderStroke(1.dp, ElectricSky.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(RoundedCornerShape(14.dp))
                                .testTag("sports_quick_live_btn"),
                        ) {
                            Icon(Icons.Default.LiveTv, contentDescription = null, tint = ElectricSky, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.sportsQuickLiveBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                    item(key = "sports_jump_movies") {
                        Button(
                            onClick = onSeeAllMovies,
                            colors = ButtonDefaults.buttonColors(containerColor = LiveEmerald.copy(alpha = 0.18f), contentColor = TextPrimary),
                            border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(RoundedCornerShape(14.dp))
                                .testTag("sports_quick_movies_btn"),
                        ) {
                            Icon(Icons.Default.Movie, contentDescription = null, tint = LiveEmerald, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.sportsQuickMoviesBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                    item(key = "sports_jump_series") {
                        Button(
                            onClick = onSeeAllSeries,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold.copy(alpha = 0.18f), contentColor = TextPrimary),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(RoundedCornerShape(14.dp))
                                .testTag("sports_quick_series_btn"),
                        ) {
                            Icon(Icons.Default.Tv, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.sportsQuickSeriesBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item(key = "world_sports_hub") {
                val filteredSports = remember(worldSportsEvents, selectedSportCategory) {
                    if (selectedSportCategory == SportCategory.ALL) worldSportsEvents
                    else worldSportsEvents.filter { it.category == selectedSportCategory }
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface.copy(alpha = 0.94f)),
                    border = BorderStroke(1.2.dp, ElectricSky.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("world_sports_hub"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(26.dp))
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = strings.worldSportsHubTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        Surface(
                                            color = LiveEmerald.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.6f)),
                                        ) {
                                            Text(
                                                text = strings.arabAndWorldSportsTag,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LiveEmerald,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = strings.worldSportsHubSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                            IconButton(
                                onClick = onRefreshWorldSports,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(ElevatedSlate)
                                    .tvFocusHighlight(CircleShape)
                                    .testTag("world_sports_refresh_button"),
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = strings.sportsRetryAction, tint = ElectricSky)
                            }
                        }

                        // Followed Teams Quick Access Strip
                        if (followedTeams.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = strings.followedTeamsTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RoyalGold,
                                    fontWeight = FontWeight.Bold,
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.testTag("followed_teams_strip"),
                                ) {
                                    items(followedTeams, key = { "${it.leagueSlug}_${it.teamId}_${it.teamName}" }) { team ->
                                        Surface(
                                            onClick = { onOpenTeamDetails(team) },
                                            color = ElevatedSlate,
                                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f)),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .tvFocusHighlight(RoundedCornerShape(14.dp))
                                                .testTag("followed_team_chip_${team.teamId}"),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            ) {
                                                TeamLogoBadge(logoUrl = team.logoUrl, size = 24.dp)
                                                Text(
                                                    text = team.displayName(strings.isArabic),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = TextPrimary,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                )
                                                Icon(
                                                    imageVector = Icons.Default.Star,
                                                    contentDescription = null,
                                                    tint = RoyalGold,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Category Filter Strip per Sport
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.testTag("world_sports_category_strip"),
                        ) {
                            items(SportCategory.entries, key = { it.name }) { sportCat ->
                                val catSelected = selectedSportCategory == sportCat
                                val catLabel = when (sportCat) {
                                    SportCategory.ALL -> strings.sportCatAll
                                    SportCategory.FOOTBALL -> strings.sportCatFootball
                                    SportCategory.BASKETBALL -> strings.sportCatBasketball
                                    SportCategory.MOTORSPORT -> strings.sportCatMotorsport
                                    SportCategory.TENNIS -> strings.sportCatTennis
                                    SportCategory.COMBAT -> strings.sportCatCombat
                                }
                                val catTag = "sport_cat_${sportCat.name.lowercase()}"
                                Surface(
                                    onClick = {
                                        rememberHomeFocus(catTag)
                                        selectedSportCategory = sportCat
                                    },
                                    color = if (catSelected) ElectricSky else ElevatedSlate,
                                    border = BorderStroke(1.dp, if (catSelected) RoyalGold else BorderSubtle),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .rememberPageFocus(catTag, activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                        .tvFocusHighlight(RoundedCornerShape(12.dp))
                                        .testTag(catTag),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    ) {
                                        Text(
                                            text = catLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (catSelected) ObsidianBlack else TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        when {
                            isLoadingSportsEvents && filteredSports.isEmpty() -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CircularProgressIndicator(
                                        color = ElectricSky,
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.5.dp,
                                    )
                                    Text(strings.sportsLoadingEvents, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }

                            sportsEventsError && filteredSports.isEmpty() -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = strings.sportsErrorEvents,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ErrorRose,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = onRefreshWorldSports,
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Text(strings.sportsRetryAction, color = ElectricSky)
                                    }
                                }
                            }

                            filteredSports.isEmpty() -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = strings.sportsEmptyEvents,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = onRefreshWorldSports,
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Text(strings.sportsRetryAction, color = ElectricSky)
                                    }
                                }
                            }

                            else -> {
                                val followedIdsSet = remember(followedTeams) { followedTeams.map { "${it.leagueSlug}_${it.teamId}" }.toSet() }
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.testTag("world_sports_events_row"),
                                ) {
                                    items(filteredSports, key = { it.id }) { event ->
                                        val statusColor = when {
                                            event.isLiveNow -> PlexoCrimson
                                            event.isCompleted -> LiveEmerald
                                            else -> RoyalGold
                                        }
                                        val catEmoji = when (event.category) {
                                            SportCategory.ALL -> "🏆"
                                            SportCategory.FOOTBALL -> "⚽"
                                            SportCategory.BASKETBALL -> "🏀"
                                            SportCategory.MOTORSPORT -> "🏎️"
                                            SportCategory.TENNIS -> "🎾"
                                            SportCategory.COMBAT -> "🥊"
                                        }
                                        val hasMatchupTeams = event.homeTeamName.isNotBlank() && event.awayTeamName.isNotBlank()
                                        val homeFollowTeam = if (event.homeTeamId.isNotBlank()) {
                                            FollowedTeam(
                                                teamId = event.homeTeamId,
                                                teamName = event.homeTeamName,
                                                teamNameAr = event.homeTeamName,
                                                logoUrl = event.homeTeamLogo,
                                                sportSlug = event.sportSlug.ifBlank { "soccer" },
                                                leagueSlug = event.leagueSlug.ifBlank { "eng.1" },
                                                leagueName = event.leagueName,
                                            )
                                        } else null
                                        val awayFollowTeam = if (event.awayTeamId.isNotBlank()) {
                                            FollowedTeam(
                                                teamId = event.awayTeamId,
                                                teamName = event.awayTeamName,
                                                teamNameAr = event.awayTeamName,
                                                logoUrl = event.awayTeamLogo,
                                                sportSlug = event.sportSlug.ifBlank { "soccer" },
                                                leagueSlug = event.leagueSlug.ifBlank { "eng.1" },
                                                leagueName = event.leagueName,
                                            )
                                        } else null

                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                                            border = BorderStroke(
                                                width = if (event.isLiveNow) 1.5.dp else 1.dp,
                                                color = if (event.isLiveNow) PlexoCrimson else BorderSubtle,
                                            ),
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier
                                                .width(302.dp)
                                                .tvFocusHighlight(RoundedCornerShape(16.dp))
                                                .clickable { onSeeAllLive() }
                                                .testTag("sports_event_card_${event.id}"),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Text(
                                                        text = "$catEmoji ${event.leagueName}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = ElectricSky,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Surface(
                                                        color = statusColor.copy(alpha = 0.20f),
                                                        shape = RoundedCornerShape(6.dp),
                                                    ) {
                                                        Text(
                                                            text = event.statusBadge.ifBlank {
                                                                if (event.isLiveNow) strings.sportsLiveNowBadge else strings.sportsScheduledBadge
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = statusColor,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        )
                                                    }
                                                }

                                                if (hasMatchupTeams) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                    ) {
                                                        // Home Club
                                                        Column(
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .clickable(enabled = homeFollowTeam != null) {
                                                                    homeFollowTeam?.let(onOpenTeamDetails)
                                                                }
                                                                .padding(4.dp),
                                                        ) {
                                                            TeamLogoBadge(logoUrl = event.homeTeamLogo, size = 34.dp)
                                                            Spacer(modifier = Modifier.height(4.dp))
                                                            Text(
                                                                text = event.homeTeamName,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = TextPrimary,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                        }

                                                        // Center Score / VS
                                                        Column(
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            modifier = Modifier.padding(horizontal = 6.dp),
                                                        ) {
                                                            val hasScore = event.homeScore.isNotBlank() && event.awayScore.isNotBlank()
                                                            Text(
                                                                text = if (hasScore) "${event.homeScore} - ${event.awayScore}" else "VS",
                                                                style = MaterialTheme.typography.titleMedium,
                                                                color = RoyalGold,
                                                                fontWeight = FontWeight.ExtraBold,
                                                            )
                                                        }

                                                        // Away Club
                                                        Column(
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .clickable(enabled = awayFollowTeam != null) {
                                                                    awayFollowTeam?.let(onOpenTeamDetails)
                                                                }
                                                                .padding(4.dp),
                                                        ) {
                                                            TeamLogoBadge(logoUrl = event.awayTeamLogo, size = 34.dp)
                                                            Spacer(modifier = Modifier.height(4.dp))
                                                            Text(
                                                                text = event.awayTeamName,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = TextPrimary,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                        }
                                                    }

                                                    // Follow & Team Stats Actions
                                                    if (homeFollowTeam != null || awayFollowTeam != null) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        ) {
                                                            homeFollowTeam?.let { ht ->
                                                                val isFollowed = "${ht.leagueSlug}_${ht.teamId}" in followedIdsSet
                                                                Surface(
                                                                    onClick = { onToggleFollowTeam(ht) },
                                                                    color = if (isFollowed) RoyalGold.copy(alpha = 0.22f) else MidnightSurface,
                                                                    border = BorderStroke(1.dp, if (isFollowed) RoyalGold else BorderSubtle),
                                                                    shape = RoundedCornerShape(10.dp),
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .heightIn(min = 48.dp)
                                                                        .tvFocusHighlight(RoundedCornerShape(10.dp)),
                                                                ) {
                                                                    Row(
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.Center,
                                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = if (isFollowed) Icons.Default.Star else Icons.Default.StarBorder,
                                                                            contentDescription = null,
                                                                            tint = if (isFollowed) RoyalGold else TextSecondary,
                                                                            modifier = Modifier.size(16.dp),
                                                                        )
                                                                        Spacer(modifier = Modifier.width(4.dp))
                                                                        Text(
                                                                            text = if (isFollowed) strings.followingTeamAction else "${strings.followTeamAction} ${ht.displayName(strings.isArabic)}",
                                                                            style = MaterialTheme.typography.labelSmall,
                                                                            color = if (isFollowed) RoyalGold else TextPrimary,
                                                                            maxLines = 1,
                                                                            overflow = TextOverflow.Ellipsis,
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                            awayFollowTeam?.let { at ->
                                                                val isFollowed = "${at.leagueSlug}_${at.teamId}" in followedIdsSet
                                                                Surface(
                                                                    onClick = { onToggleFollowTeam(at) },
                                                                    color = if (isFollowed) RoyalGold.copy(alpha = 0.22f) else MidnightSurface,
                                                                    border = BorderStroke(1.dp, if (isFollowed) RoyalGold else BorderSubtle),
                                                                    shape = RoundedCornerShape(10.dp),
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .heightIn(min = 48.dp)
                                                                        .tvFocusHighlight(RoundedCornerShape(10.dp)),
                                                                ) {
                                                                    Row(
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.Center,
                                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = if (isFollowed) Icons.Default.Star else Icons.Default.StarBorder,
                                                                            contentDescription = null,
                                                                            tint = if (isFollowed) RoyalGold else TextSecondary,
                                                                            modifier = Modifier.size(16.dp),
                                                                        )
                                                                        Spacer(modifier = Modifier.width(4.dp))
                                                                        Text(
                                                                            text = if (isFollowed) strings.followingTeamAction else "${strings.followTeamAction} ${at.displayName(strings.isArabic)}",
                                                                            style = MaterialTheme.typography.labelSmall,
                                                                            color = if (isFollowed) RoyalGold else TextPrimary,
                                                                            maxLines = 1,
                                                                            overflow = TextOverflow.Ellipsis,
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    Text(
                                                        text = event.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = TextPrimary,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    if (event.scoreSummary.isNotBlank() && event.scoreSummary != event.title) {
                                                        Text(
                                                            text = event.scoreSummary,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = RoyalGold,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }

                                                val meta = listOfNotNull(
                                                    event.subtitle.takeIf { it.isNotBlank() },
                                                    event.venue.takeIf { it.isNotBlank() && !event.subtitle.contains(it) },
                                                ).joinToString(" • ")
                                                if (meta.isNotBlank()) {
                                                    Text(
                                                        text = meta,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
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

        // Theme-Styled Latest Server Additions Showcase with Arabic IMDb Synopsis & Left/Right Switchers
        if (featuredPool.isNotEmpty()) {
            item(key = "theme_hero_spotlight") {
                val safeIndex = heroIndex.coerceIn(0, featuredPool.lastIndex)
                val hero = featuredPool[safeIndex]
                LaunchedEffect(hero.id) {
                    onEnrichFocusedMovie(hero)
                }
                val heroSynopsis = remember(hero.id, hero.overviewAr, hero.overview, hero.director, hero.cast, strings.isArabic) {
                    LocalMetadataTranslator.buildDisplaySynopsis(hero, strings.isArabic)
                }
                val isHeroWatched = hero.id in watchedIds
                Card(
                    onClick = {
                        rememberHomeFocus("hero_card")
                        onSelectMedia(hero.id)
                    },
                    shape = MaterialTheme.shapes.extraLarge,
                    border = BorderStroke(1.2.dp, themeSpec.primary.copy(alpha = 0.55f)),
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .rememberPageFocus("hero_card", activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                        .tvFocusHighlight(MaterialTheme.shapes.extraLarge, borderColor = themeSpec.secondary)
                        .testTag("home_featured_hero_card"),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(276.dp),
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
                                            ObsidianBlack.copy(alpha = 0.52f),
                                            ObsidianBlack.copy(alpha = 0.96f),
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
                                modifier = Modifier.weight(1f),
                            ) {
                                Surface(
                                    color = themeSpec.primary,
                                    shape = MaterialTheme.shapes.small,
                                ) {
                                    Text(
                                        text = strings.latestAdditionsShowcaseTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                if (hero.overviewAr.isNotBlank()) {
                                    Surface(
                                        color = LiveEmerald.copy(alpha = 0.9f),
                                        shape = MaterialTheme.shapes.small,
                                    ) {
                                        Text(
                                            text = strings.imdbArabicBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ObsidianBlack,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        )
                                    }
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
                                        maxLines = 1,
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
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                            if (featuredPool.size > 1) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        IconButton(
                                            onClick = {
                                                rememberHomeFocus("hero_prev_button")
                                                updateHeroIndex((safeIndex - 1 + featuredPool.size) % featuredPool.size)
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(ObsidianBlack.copy(alpha = 0.68f))
                                                .rememberPageFocus("hero_prev_button", activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                                .tvFocusHighlight(CircleShape)
                                                .testTag("hero_prev_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                                contentDescription = strings.previousAdditionDesc,
                                                tint = Color.White,
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                rememberHomeFocus("hero_next_button")
                                                updateHeroIndex((safeIndex + 1) % featuredPool.size)
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(ObsidianBlack.copy(alpha = 0.68f))
                                                .rememberPageFocus("hero_next_button", activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                                .tvFocusHighlight(CircleShape)
                                                .testTag("hero_next_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = strings.nextAdditionDesc,
                                                tint = Color.White,
                                            )
                                        }
                                    }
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
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Button(
                                    onClick = {
                                        rememberHomeFocus("hero_watch_button")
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
                                        .rememberPageFocus("hero_watch_button", activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                        .tvFocusHighlight(MaterialTheme.shapes.medium)
                                        .testTag("hero_watch_button"),
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.watchNow, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        rememberHomeFocus("hero_info_button")
                                        onSelectMedia(hero.id)
                                    },
                                    border = BorderStroke(1.dp, BorderSubtle),
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .rememberPageFocus("hero_info_button", activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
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
                    state = continueRowState,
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
                                    if (isHistoryFocused) rememberHomeFocus(histKey)
                                }
                                .tvFocusHighlight(RoundedCornerShape(14.dp), borderColor = LiveEmerald)
                                .clickable {
                                    rememberHomeFocus(histKey)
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
                    state = pickedMoviesRowState,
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
                                rememberHomeFocus(cardKey)
                                onSelectMedia(pick.id)
                            },
                            onToggleFavorite = { onToggleFavorite(pick.id) },
                            onFocused = { rememberHomeFocus(cardKey) },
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
                    state = pickedSeriesRowState,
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
                                rememberHomeFocus(cardKey)
                                onSelectMedia(pick.id)
                            },
                            onToggleFavorite = { onToggleFavorite(pick.id) },
                            onFocused = { rememberHomeFocus(cardKey) },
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
                    state = favRowState,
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
                                rememberHomeFocus(cardKey)
                                if (fav.type == MediaType.LIVE) onPlayNow(fav)
                                else onSelectMedia(fav.id)
                            },
                            onToggleFavorite = { onToggleFavorite(fav.id) },
                            onFocused = { rememberHomeFocus(cardKey) },
                        )
                    }
                }
            }
        }
    }

    selectedTeamDetails?.let { details ->
        val isFollowed = followedTeams.any {
            it.teamId == details.team.teamId && it.leagueSlug == details.team.leagueSlug
        }
        TeamDetailsModalDialog(
            strings = strings,
            details = details,
            isFollowed = isFollowed,
            onToggleFollow = { onToggleFollowTeam(details.team) },
            onDismiss = onCloseTeamDetails,
        )
    }
}

@Composable
private fun TeamLogoBadge(
    logoUrl: String,
    size: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MidnightSurface.copy(alpha = 0.85f)),
        contentAlignment = Alignment.Center,
    ) {
        if (logoUrl.isNotBlank()) {
            AsyncImage(
                model = logoUrl,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp),
            )
        } else {
            Icon(
                imageVector = Icons.Default.SportsSoccer,
                contentDescription = null,
                tint = RoyalGold,
                modifier = Modifier.size(size * 0.65f),
            )
        }
    }
}

@Composable
private fun TeamDetailsModalDialog(
    strings: PlexoStrings,
    details: TeamDetailsUiState,
    isFollowed: Boolean,
    onToggleFollow: () -> Unit,
    onDismiss: () -> Unit,
) {
    var activeTab by remember(details.team.teamId) { mutableIntStateOf(0) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = MidnightSurface,
            border = BorderStroke(1.5.dp, ElectricSky.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .heightIn(max = 640.dp)
                .testTag("team_details_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TeamLogoBadge(logoUrl = details.team.logoUrl, size = 54.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = details.team.displayName(strings.isArabic),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val subtitleLine = listOfNotNull(
                            details.team.leagueName.takeIf { it.isNotBlank() },
                            details.recordSummary.takeIf { it.isNotBlank() },
                            details.standingSummary.takeIf { it.isNotBlank() },
                        ).joinToString(" • ")
                        if (subtitleLine.isNotBlank()) {
                            Text(
                                text = subtitleLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricSky,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ElevatedSlate)
                            .testTag("team_details_close_button"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = strings.backLabel, tint = TextPrimary)
                    }
                }

                Button(
                    onClick = onToggleFollow,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFollowed) RoyalGold else PlexoCrimson,
                        contentColor = if (isFollowed) ObsidianBlack else Color.White,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("team_details_follow_button"),
                ) {
                    Icon(
                        imageVector = if (isFollowed) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isFollowed) strings.followingTeamAction else strings.followTeamAction,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        strings.teamStatsTab,
                        strings.teamUpcomingTab,
                        strings.teamResultsTab,
                    ).forEachIndexed { idx, tabTitle ->
                        val selected = activeTab == idx
                        Surface(
                            onClick = { activeTab = idx },
                            color = if (selected) ElectricSky else ElevatedSlate,
                            border = BorderStroke(1.dp, if (selected) RoyalGold else BorderSubtle),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("team_details_tab_$idx"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = tabTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) ObsidianBlack else TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                if (details.isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = ElectricSky)
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        when (activeTab) {
                            0 -> {
                                if (details.stats.isEmpty()) {
                                    Text(strings.teamNoStats, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                } else {
                                    details.stats.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            pair.forEach { metric ->
                                                Surface(
                                                    color = ElevatedSlate,
                                                    border = BorderStroke(1.dp, BorderSubtle),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                                    ) {
                                                        Text(
                                                            text = metric.label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = TextSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        Text(
                                                            text = metric.value,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            color = RoyalGold,
                                                            fontWeight = FontWeight.ExtraBold,
                                                        )
                                                    }
                                                }
                                            }
                                            if (pair.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }

                            1 -> {
                                if (details.upcomingMatches.isEmpty()) {
                                    Text(strings.teamNoUpcoming, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                } else {
                                    details.upcomingMatches.forEach { item ->
                                        TeamScheduleRow(item = item)
                                    }
                                }
                            }

                            else -> {
                                if (details.recentResults.isEmpty()) {
                                    Text(strings.teamNoResults, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                } else {
                                    details.recentResults.forEach { item ->
                                        TeamScheduleRow(item = item)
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
private fun TeamScheduleRow(item: TeamScheduleItem) {
    Surface(
        color = ElevatedSlate,
        border = BorderStroke(1.dp, BorderSubtle),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.leagueName,
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricSky,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = item.statusBadge.ifBlank { item.dateLabel },
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalGold,
                    fontWeight = FontWeight.Bold,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    TeamLogoBadge(logoUrl = item.homeTeamLogo, size = 24.dp)
                    Text(
                        text = item.homeTeamName.ifBlank { item.title },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (item.scoreLine.isNotBlank()) {
                    Text(
                        text = item.scoreLine,
                        style = MaterialTheme.typography.labelMedium,
                        color = RoyalGold,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = item.awayTeamName,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    TeamLogoBadge(logoUrl = item.awayTeamLogo, size = 24.dp)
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
