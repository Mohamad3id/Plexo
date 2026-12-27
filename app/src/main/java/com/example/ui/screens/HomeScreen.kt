@file:kotlin.OptIn(ExperimentalLayoutApi::class)

package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.ServerSyncProgress
import com.example.data.local.ServerConnectionEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.translation.LocalMetadataTranslator
import com.example.localization.PlexoStrings
import com.example.model.AppUpdateInfo
import com.example.model.FollowedTeam
import com.example.model.HomeSectionVisibility
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.PlexoProfileMode
import com.example.model.TeamDetailsUiState
import com.example.model.WeatherCondition
import com.example.model.WeatherInfo
import com.example.model.WorldSportsEvent
import com.example.ui.components.AquaButton
import com.example.ui.components.AquaPalette
import com.example.ui.components.AquaStyle
import com.example.ui.components.HomeSportsSchedulePanel
import com.example.ui.components.tvFocusHighlight
import com.example.ui.state.HomeCursorState
import com.example.ui.state.rememberOneShotFocusRestorer
import com.example.ui.state.rememberPageFocus
import com.example.ui.theme.LocalSeasonalOccasion
import com.example.ui.theme.SeasonalOccasion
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
    homeVisibility: HomeSectionVisibility = HomeSectionVisibility(),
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
    onEditActiveMode: () -> Unit = {},
    activeServer: ServerConnectionEntity? = null,
    weatherInfo: WeatherInfo? = null,
    appUpdateInfo: AppUpdateInfo? = null,
    onRefreshWeather: () -> Unit = {},
    isRefreshingServer: Boolean = false,
    serverSyncProgress: ServerSyncProgress = ServerSyncProgress(),
    refreshServerMessage: String? = null,
    onRefreshServerCatalog: () -> Unit = {},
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
    completedDownloadsCount: Int = 0,
    onOpenDownloads: () -> Unit = {},
    onOpenQrPairing: () -> Unit,
    onOpenShareAppQr: () -> Unit = {},
    onOpenSpeedTest: () -> Unit = {},
    onOpenScreenCast: (() -> Unit)? = null,
    onOpenSettings: () -> Unit,
    onSwitchServer: () -> Unit = {},
    onExitApp: () -> Unit = {},
) {
    val context = LocalContext.current
    val themeSpec = LocalPlexoPalette.current

    val featuredPool = remember(latestAdditions, pickedMovies, pickedSeries, catalog) {
        val primary = latestAdditions.ifEmpty {
            (pickedMovies.take(6) + pickedSeries.take(4)).ifEmpty {
                catalog.filter { it.type != MediaType.LIVE && (it.backdropUrl.isNotBlank() || it.posterUrl.isNotBlank()) }
                    .sortedByDescending { it.addedTimestamp }
                    .take(10)
            }
        }
        primary.distinctBy { it.id }.take(12)
    }

    var localHeroIndex by remember(featuredPool.size) { mutableIntStateOf(cursorState?.heroIndex ?: 0) }
    val heroIndex = (cursorState?.heroIndex ?: localHeroIndex).coerceIn(0, (featuredPool.lastIndex).coerceAtLeast(0))
    val updateHeroIndex: (Int) -> Unit = { next ->
        val bounded = if (featuredPool.isEmpty()) 0 else ((next % featuredPool.size) + featuredPool.size) % featuredPool.size
        if (cursorState != null) cursorState.heroIndex = bounded else localHeroIndex = bounded
    }
    val heroItem = featuredPool.getOrNull(heroIndex)

    val isSportsScheduleActive = profileMode == PlexoProfileMode.SPORTS && homeVisibility.showSportsHub
    val effectiveOccasion = if (homeVisibility.showSeasonalDecor) LocalSeasonalOccasion.current else SeasonalOccasion.NONE

    // Auto-cycle latest additions backdrop smoothly every 10s (disabled in Sports Schedule mode or when hidden)
    LaunchedEffect(featuredPool.size, isSportsScheduleActive, homeVisibility.showHeroSpotlight) {
        if (!isSportsScheduleActive && homeVisibility.showHeroSpotlight && featuredPool.size > 1) {
            while (true) {
                delay(10_000L)
                updateHeroIndex(heroIndex + 1)
            }
        }
    }

    // Fetch live movie/series promo details for the visible hero item
    LaunchedEffect(heroItem?.id, isSportsScheduleActive, homeVisibility.showHeroSpotlight) {
        if (!isSportsScheduleActive && homeVisibility.showHeroSpotlight && heroItem != null && heroItem.type != MediaType.LIVE) {
            onEnrichFocusedMovie(heroItem)
        }
    }

    // Refresh weather if missing
    LaunchedEffect(Unit) {
        if (weatherInfo == null) onRefreshWeather()
    }

    // Live clock & date updated every 15s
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
        SimpleDateFormat("EEEE, dd MMM yyyy", locale).format(Date(nowMs))
    }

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
        null -> if (strings.isArabic) "الطقس" else "Weather"
    }

    val rememberHomeFocus: (String) -> Unit = { key ->
        cursorState?.lastFocusedKey = key
        onRememberFocusedKey(key)
    }
    val (activeRestoreKey, restoreFocusRequester) = rememberOneShotFocusRestorer(
        sessionKey = "home_fullscreen_${profileMode.name}",
        savedFocusKey = cursorState?.lastFocusedKey ?: lastFocusedKey,
        defaultFocusKey = if (homeVisibility.showQuickAccess) "home_btn_live" else "home_settings_button",
        isReady = true,
    )

    // Subscription expiry calculation
    val emeraldColor = LiveEmerald
    val errorColor = ErrorRose
    val goldColor = RoyalGold
    val expiryInfo = remember(activeServer, nowMs, strings.isArabic, emeraldColor, errorColor, goldColor) {
        val srv = activeServer ?: return@remember null
        val expMs = srv.expDateMs
        if (expMs <= 0L) {
            Triple(
                srv.name.ifBlank { if (strings.isArabic) "اشتراك نشط" else "Active" },
                strings.unlimitedSubscriptionLabel,
                emeraldColor,
            )
        } else {
            val diffDays = ((expMs - nowMs) / 86_400_000L).toInt()
            val formattedDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(expMs))
            when {
                diffDays <= 0 -> Triple(
                    srv.name,
                    "${strings.serverExpiredBadge} ($formattedDate)",
                    errorColor,
                )
                diffDays <= 7 -> Triple(
                    srv.name,
                    if (strings.isArabic) "باقي $diffDays يوم • $formattedDate" else "$diffDays days left • $formattedDate",
                    goldColor,
                )
                else -> Triple(
                    srv.name,
                    if (strings.isArabic) "باقي $diffDays يوم • $formattedDate" else "$diffDays days left • $formattedDate",
                    emeraldColor,
                )
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag("home_fullscreen_dashboard"),
    ) {
        val isCompact = maxWidth < 600.dp
        val isShort = maxHeight < 520.dp
        val screenWidth = maxWidth
        val screenHeight = maxHeight
        val edgePad = if (isCompact) 14.dp else 24.dp

        // 1. SOFT AMBIENT BACKDROP (stadium glow in Sports Mode, cinematic backdrop otherwise)
        if (homeVisibility.showAmbientBackdrop && isSportsScheduleActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(
                                LiveEmerald.copy(alpha = 0.24f),
                                Color(0xFF0A1D18),
                                ObsidianBlack,
                            )
                        )
                    )
            )
        } else if (homeVisibility.showAmbientBackdrop) {
            Crossfade(
                targetState = heroItem,
                animationSpec = tween(durationMillis = 550),
                label = "home_hero_backdrop",
                modifier = Modifier.fillMaxSize(),
            ) { item ->
                val ambientUrl = item?.let { it.backdropUrl.ifBlank { it.posterUrl } }.orEmpty()
                var isLandscapeBg by remember(ambientUrl) { mutableStateOf(false) }
                if (ambientUrl.isNotBlank()) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(ambientUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            onSuccess = { state ->
                                val d = state.result.drawable
                                val w = d.intrinsicWidth
                                val h = d.intrinsicHeight
                                if (w > 0 && h > 0) {
                                    isLandscapeBg = (w.toFloat() / h.toFloat()) >= 1.38f
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(if (isLandscapeBg) 0.62f else 0.24f)
                                .testTag("home_fullscreen_hero_image"),
                        )
                        // Subtle atmospheric scrims for crystal-clear typography without over-darkening
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to ObsidianBlack.copy(alpha = 0.72f),
                                        0.25f to ObsidianBlack.copy(alpha = 0.24f),
                                        0.58f to ObsidianBlack.copy(alpha = 0.48f),
                                        0.82f to ObsidianBlack.copy(alpha = 0.86f),
                                        1.0f to ObsidianBlack.copy(alpha = 0.96f),
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            ObsidianBlack.copy(alpha = 0.64f),
                                            Color.Transparent,
                                            ObsidianBlack.copy(alpha = 0.45f),
                                        )
                                    )
                                )
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        themeSpec.primary.copy(alpha = 0.22f),
                                        MidnightSurface,
                                        ObsidianBlack,
                                    )
                                )
                            )
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack)
            )
        }

        if (homeVisibility.showSeasonalDecor) {
            com.example.ui.components.SeasonalAmbientOverlay(
                modifier = Modifier.fillMaxSize(),
            )
        }

        // 2. FOREGROUND FULL-SCREEN HUD: TOP INFO BAR + HERO DETAILS + PRIMARY ACTION BUTTONS
        // Uses verticalScroll + heightIn(min = screenHeight) so short mobile landscape screens never clip bottom buttons.
        val hudScrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(hudScrollState)
                .heightIn(min = screenHeight)
                .padding(horizontal = edgePad, vertical = if (isShort) 8.dp else 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // --- TOP HUD: TIME, DATE, WEATHER, SUBSCRIPTION EXPIRY, QUICK UTILS ---
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(if (isShort) 6.dp else 8.dp),
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Left/Start group: Clock, Date & Weather (or compact logo if hidden)
                    if (homeVisibility.showWeatherClock) {
                        Surface(
                            color = ObsidianBlack.copy(alpha = 0.58f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("home_clock_weather_display"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                com.example.ui.components.SeasonalPlexoLogo(
                                    size = if (isCompact) 34.dp else 40.dp,
                                    occasion = effectiveOccasion,
                                    cornerRadius = 11.dp,
                                    showShadow = false,
                                    animate = homeVisibility.showSeasonalDecor,
                                )
                                Column {
                                    Text(
                                        text = timeStr,
                                        style = if (isCompact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = dateStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(30.dp)
                                        .background(Color.White.copy(alpha = 0.25f)),
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.clickable { onRefreshWeather() },
                                ) {
                                    Icon(
                                        imageVector = weatherIcon,
                                        contentDescription = weatherLabel,
                                        tint = if (weatherInfo?.condition == WeatherCondition.CLEAR) RoyalGold else ElectricSky,
                                        modifier = Modifier.size(24.dp),
                                    )
                                    Column {
                                        Text(
                                            text = if (weatherInfo != null) "${weatherInfo.temperatureC}°C • $weatherLabel" else weatherLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                        )
                                        if (weatherInfo != null && weatherInfo.city.isNotBlank()) {
                                            Text(
                                                text = weatherInfo.city,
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
                    } else {
                        com.example.ui.components.SeasonalPlexoLogo(
                            size = if (isCompact) 36.dp else 44.dp,
                            occasion = effectiveOccasion,
                            cornerRadius = 12.dp,
                            showShadow = false,
                            animate = homeVisibility.showSeasonalDecor,
                        )
                    }

                    if (homeVisibility.showSeasonalDecor) {
                        com.example.ui.components.SeasonalGreetingPill(
                            isArabic = strings.isArabic,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                    }

                    // Right/End group: Subscription Expiry + Modes / Settings / Switch Server / Exit
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (homeVisibility.showSubscriptionInfo && expiryInfo != null) {
                            val (srvName, expText, expColor) = expiryInfo
                            Surface(
                                color = ObsidianBlack.copy(alpha = 0.62f),
                                border = BorderStroke(1.2.dp, expColor.copy(alpha = 0.72f)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.testTag("home_subscription_chip"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = expColor,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Column {
                                        Text(
                                            text = srvName.ifBlank { if (strings.isArabic) "الاشتراك" else "Subscription" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = expText,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = expColor,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        if (appUpdateInfo?.isUpdateAvailable == true) {
                            Surface(
                                onClick = onOpenAppUpdateDialog,
                                color = LiveEmerald.copy(alpha = 0.90f),
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(48.dp)
                                    .tvFocusHighlight(CircleShape, borderColor = Color.White)
                                    .testTag("home_app_update_chip"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Download, contentDescription = strings.downloadUpdateAction, tint = ObsidianBlack, modifier = Modifier.size(20.dp))
                                }
                            }
                        }

                        if (onOpenScreenCast != null && !isCompact) {
                            HomeUtilityIconButton(
                                icon = Icons.Default.Cast,
                                contentDescription = if (strings.isArabic) "بث الشاشة إلى التلفاز" else "Cast to TV",
                                tint = ElectricSky,
                                testTag = "home_cast_screen_button",
                                onClick = onOpenScreenCast,
                            )
                        }
                        HomeUtilityIconButton(
                            icon = Icons.Default.Tune,
                            contentDescription = strings.watchModesQuickLabel,
                            tint = RoyalGold,
                            testTag = "home_modes_button",
                            onClick = onSwitchWatchingMode,
                        )
                        HomeUtilityIconButton(
                            icon = Icons.Default.Settings,
                            contentDescription = strings.appSettingsTitle,
                            tint = ElectricSky,
                            testTag = "home_settings_button",
                            onClick = onOpenSettings,
                        )
                        HomeUtilityIconButton(
                            icon = Icons.Default.SwapHoriz,
                            contentDescription = strings.switchServerQuickLabel,
                            tint = TextPrimary,
                            testTag = "home_switch_server_button",
                            onClick = onSwitchServer,
                        )
                        HomeUtilityIconButton(
                            icon = Icons.Default.PowerSettingsNew,
                            contentDescription = strings.exitAppButton,
                            tint = ErrorRose,
                            testTag = "home_exit_button",
                            onClick = onExitApp,
                        )
                    }
                }

                // Always-visible live server sync counter banner (Live -> Series -> Movies)
                AnimatedVisibility(visible = isRefreshingServer || serverSyncProgress.isSyncing) {
                    val showPercent = serverSyncProgress.percent > 0
                    val stageText = serverSyncProgress.stageLabel(strings.isArabic)
                        .ifBlank { strings.homeRefreshingServerSubtitle }
                    val totalCount = serverSyncProgress.syncedCount
                    val countText = if (strings.isArabic) {
                        if (totalCount > 0 && showPercent) "$totalCount عنصر • ${serverSyncProgress.percent}%"
                        else if (totalCount > 0) "$totalCount عنصر"
                        else if (showPercent) "${serverSyncProgress.percent}%"
                        else "جاري العد..."
                    } else {
                        if (totalCount > 0 && showPercent) "$totalCount items • ${serverSyncProgress.percent}%"
                        else if (totalCount > 0) "$totalCount items"
                        else if (showPercent) "${serverSyncProgress.percent}%"
                        else "Counting..."
                    }
                    Surface(
                        color = ObsidianBlack.copy(alpha = 0.84f),
                        border = BorderStroke(1.2.dp, LiveEmerald.copy(alpha = 0.72f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .testTag("home_always_visible_sync_banner"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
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
                                    CircularProgressIndicator(
                                        color = LiveEmerald,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = stageText,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                                Text(
                                    text = countText,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = LiveEmerald,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.testTag("home_always_visible_sync_counter"),
                                )
                            }
                            if (serverSyncProgress.liveCount > 0 || serverSyncProgress.seriesCount > 0 || serverSyncProgress.moviesCount > 0) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = if (strings.isArabic) "القنوات: ${serverSyncProgress.liveCount}" else "Live: ${serverSyncProgress.liveCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                    )
                                    Text(
                                        text = if (strings.isArabic) "المسلسلات: ${serverSyncProgress.seriesCount}" else "Series: ${serverSyncProgress.seriesCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                    )
                                    Text(
                                        text = if (strings.isArabic) "الأفلام: ${serverSyncProgress.moviesCount}" else "Movies: ${serverSyncProgress.moviesCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                            if (showPercent) {
                                LinearProgressIndicator(
                                    progress = { (serverSyncProgress.percent / 100f).coerceIn(0f, 1f) },
                                    color = LiveEmerald,
                                    trackColor = ElevatedSlate,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .testTag("home_always_visible_sync_progress"),
                                )
                            } else {
                                LinearProgressIndicator(
                                    color = LiveEmerald,
                                    trackColor = ElevatedSlate,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .testTag("home_always_visible_sync_progress"),
                                )
                            }
                        }
                    }
                }
            }

            // --- BOTTOM AREA: SPORTS SCHEDULE (in Sports Mode) OR HERO LATEST ADDITION + PRIMARY ACTION BUTTONS ---
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(if (isShort) 10.dp else 16.dp),
            ) {
                if (isSportsScheduleActive) {
                    val scheduleHeight = when {
                        isShort -> (screenHeight * 0.42f).coerceIn(140.dp, 220.dp)
                        isCompact -> (screenHeight * 0.42f).coerceIn(240.dp, 360.dp)
                        else -> (screenHeight * 0.46f).coerceIn(250.dp, 440.dp)
                    }
                    HomeSportsSchedulePanel(
                        strings = strings,
                        events = worldSportsEvents,
                        catalog = catalog,
                        isLoading = isLoadingSportsEvents,
                        hasError = sportsEventsError,
                        timezoneId = weatherInfo?.timezoneId.orEmpty(),
                        locationCity = weatherInfo?.city.orEmpty(),
                        followedTeams = followedTeams,
                        selectedTeamDetails = selectedTeamDetails,
                        scheduleHeight = scheduleHeight,
                        isCompact = isCompact,
                        isShort = isShort,
                        onRefresh = onRefreshWorldSports,
                        onPlayChannel = onPlayNow,
                        onOpenAllSportsChannels = onSeeAllLive,
                        onToggleFollowTeam = onToggleFollowTeam,
                        onOpenTeamDetails = onOpenTeamDetails,
                        onCloseTeamDetails = onCloseTeamDetails,
                    )
                } else if (homeVisibility.showHeroSpotlight && heroItem != null) {
                    val localizedType = when (heroItem.type) {
                        MediaType.MOVIE -> if (strings.isArabic) "فيلم" else "Movie"
                        MediaType.SERIES -> if (strings.isArabic) "مسلسل" else "Series"
                        MediaType.LIVE -> if (strings.isArabic) "مباشر" else "Live"
                    }
                    val localizedCategory = remember(heroItem.categoryName, strings.isArabic) {
                        LocalMetadataTranslator.translateLabel(heroItem.categoryName, strings.isArabic)
                    }
                    val ratingStr = remember(heroItem.rating) {
                        String.format(Locale.US, "%.1f", heroItem.rating.takeIf { it.isFinite() } ?: 0.0)
                    }
                    val overviewText = remember(heroItem.overviewAr, heroItem.overview, strings.isArabic) {
                        if (strings.isArabic && heroItem.overviewAr.isNotBlank()) heroItem.overviewAr
                        else heroItem.overview
                    }

                    val heroPosterUrl = heroItem.posterUrl.ifBlank { heroItem.backdropUrl }
                    val compactPosterHeight = (screenHeight * 0.29f).coerceIn(138.dp, 220.dp)
                    val widePosterHeight = if (isShort) {
                        (screenHeight * 0.30f).coerceIn(96.dp, 136.dp)
                    } else {
                        (screenHeight * 0.44f).coerceIn(165.dp, 275.dp)
                    }

                    if (homeVisibility.showHeroPoster && isCompact && heroPosterUrl.isNotBlank()) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                color = ObsidianBlack.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.2.dp, RoyalGold.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .height(compactPosterHeight)
                                    .aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectMedia(heroItem.id) }
                                    .testTag("home_hero_poster_card"),
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(heroPosterUrl)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = heroItem.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(2.dp),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(max = 720.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // Badges strip
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    color = PlexoCrimson,
                                    shape = RoundedCornerShape(999.dp),
                                ) {
                                    Text(
                                        text = strings.netflixNewBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                HeroMetaPill(text = localizedType, tint = ElectricSky)
                                if (heroItem.qualityLabel.isNotBlank()) {
                                    HeroMetaPill(text = heroItem.qualityLabel, tint = RoyalGold)
                                }
                                if (heroItem.year > 1900) {
                                    HeroMetaPill(text = heroItem.year.toString(), tint = TextPrimary)
                                }
                                if (heroItem.rating > 0.0) {
                                    Surface(
                                        color = ObsidianBlack.copy(alpha = 0.65f),
                                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(Icons.Default.Star, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(13.dp))
                                            Text(ratingStr, style = MaterialTheme.typography.labelSmall, color = RoyalGold, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                if (localizedCategory.isNotBlank()) {
                                    HeroMetaPill(text = localizedCategory, tint = LiveEmerald)
                                }
                            }

                            // Hero Title
                            Text(
                                text = heroItem.title,
                                style = when {
                                    isShort -> MaterialTheme.typography.titleLarge.copy(lineHeight = 26.sp)
                                    isCompact -> MaterialTheme.typography.headlineMedium.copy(lineHeight = 32.sp)
                                    else -> MaterialTheme.typography.displaySmall.copy(lineHeight = 42.sp)
                                },
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                maxLines = if (isShort) 1 else 2,
                                overflow = TextOverflow.Ellipsis,
                            )

                            // Hero Overview
                            if (overviewText.isNotBlank() && (!isShort || screenHeight >= 430.dp)) {
                                Text(
                                    text = overviewText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = if (isShort) 1 else 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            // Watch Now & Info Actions
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AquaButton(
                                    onClick = {
                                        rememberHomeFocus("hero_watch_button")
                                        if (heroItem.type == MediaType.SERIES) {
                                            onSelectMedia(heroItem.id)
                                        } else {
                                            onPlayNow(heroItem)
                                        }
                                    },
                                    style = AquaStyle.CORAL,
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .rememberPageFocus("hero_watch_button", activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                        .testTag("hero_watch_button"),
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.watchNow, color = Color.White, fontWeight = FontWeight.ExtraBold)
                                }

                                AquaButton(
                                    onClick = {
                                        rememberHomeFocus("hero_info_button")
                                        onSelectMedia(heroItem.id)
                                    },
                                    style = AquaStyle.FROST,
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .rememberPageFocus("hero_info_button", activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                        .testTag("hero_info_button"),
                                ) {
                                    Icon(Icons.Default.Info, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.moreInfoLabel, color = Color.White, fontWeight = FontWeight.Bold)
                                }

                                if (featuredPool.size > 1) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        IconButton(
                                            onClick = { updateHeroIndex(heroIndex - 1) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(ObsidianBlack.copy(alpha = 0.55f))
                                                .tvFocusHighlight(CircleShape, borderColor = RoyalGold)
                                                .testTag("hero_prev_button"),
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous", tint = Color.White)
                                        }
                                        IconButton(
                                            onClick = { updateHeroIndex(heroIndex + 1) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(ObsidianBlack.copy(alpha = 0.55f))
                                                .tvFocusHighlight(CircleShape, borderColor = RoyalGold)
                                                .testTag("hero_next_button"),
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next", tint = Color.White)
                                        }
                                    }
                                }
                            }
                        }

                        // Proportional framed poster + dots on wide TV / tablet screens
                        if (!isCompact) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (homeVisibility.showHeroPoster && heroPosterUrl.isNotBlank()) {
                                    Surface(
                                        color = ObsidianBlack.copy(alpha = 0.85f),
                                        shape = RoundedCornerShape(18.dp),
                                        border = BorderStroke(1.5.dp, RoyalGold.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .height(widePosterHeight)
                                            .aspectRatio(2f / 3f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .tvFocusHighlight(RoundedCornerShape(18.dp), borderColor = RoyalGold)
                                            .clickable { onSelectMedia(heroItem.id) }
                                            .testTag("home_hero_poster_card"),
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(heroPosterUrl)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = heroItem.title,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(3.dp),
                                        )
                                    }
                                }
                                if (featuredPool.size > 1) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        featuredPool.indices.forEach { idx ->
                                            val active = idx == heroIndex
                                            Box(
                                                modifier = Modifier
                                                    .height(6.dp)
                                                    .width(if (active) 24.dp else 8.dp)
                                                    .clip(CircleShape)
                                                    .background(if (active) RoyalGold else Color.White.copy(alpha = 0.42f))
                                                    .clickable { updateHeroIndex(idx) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (homeVisibility.showQuickAccess) {
                // --- PRIMARY ACTION BUTTONS ---
                // Live Channels • Movies • Series • Favorites • Pair Phone • Refresh Server
                val refreshLabel = when {
                    isRefreshingServer && serverSyncProgress.percent > 0 ->
                        if (strings.isArabic) "تحديث ${serverSyncProgress.percent}%" else "Sync ${serverSyncProgress.percent}%"
                    isRefreshingServer ->
                        if (strings.isArabic) "جاري التحديث..." else "Syncing..."
                    else ->
                        if (strings.isArabic) "تحديث السيرفر" else "Refresh Server"
                }
                val pairPhoneLabel = if (strings.isArabic) "الربط بالهاتف" else "Pair Phone"

                val useTwoRowMediumGrid = !isCompact && screenWidth < 920.dp
                if (useTwoRowMediumGrid) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_primary_buttons_bar"),
                        verticalArrangement = Arrangement.spacedBy(if (isShort) 6.dp else 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HomePrimaryActionTile(
                                label = if (strings.isArabic) "القنوات" else "Live TV",
                                icon = Icons.Default.LiveTv,
                                style = AquaStyle.LAGOON,
                                focusKey = "home_btn_live",
                                activeRestoreKey = activeRestoreKey,
                                restoreFocusRequester = restoreFocusRequester,
                                onRememberFocus = rememberHomeFocus,
                                compact = isShort,
                                onClick = onSeeAllLive,
                                modifier = Modifier.weight(1f),
                            )
                            HomePrimaryActionTile(
                                label = if (strings.isArabic) "الأفلام" else "Movies",
                                icon = Icons.Default.Movie,
                                style = AquaStyle.OCEAN,
                                focusKey = "home_btn_movies",
                                activeRestoreKey = activeRestoreKey,
                                restoreFocusRequester = restoreFocusRequester,
                                onRememberFocus = rememberHomeFocus,
                                compact = isShort,
                                onClick = onSeeAllMovies,
                                modifier = Modifier.weight(1f),
                            )
                            HomePrimaryActionTile(
                                label = if (strings.isArabic) "المسلسلات" else "Series",
                                icon = Icons.Default.Tv,
                                style = AquaStyle.AMETHYST,
                                focusKey = "home_btn_series",
                                activeRestoreKey = activeRestoreKey,
                                restoreFocusRequester = restoreFocusRequester,
                                onRememberFocus = rememberHomeFocus,
                                compact = isShort,
                                onClick = onSeeAllSeries,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HomePrimaryActionTile(
                                label = if (strings.isArabic) "المفضلة" else "Favorites",
                                icon = Icons.Default.Favorite,
                                style = AquaStyle.CORAL,
                                focusKey = "home_btn_favorites",
                                activeRestoreKey = activeRestoreKey,
                                restoreFocusRequester = restoreFocusRequester,
                                onRememberFocus = rememberHomeFocus,
                                compact = isShort,
                                onClick = onOpenFavorites,
                                modifier = Modifier.weight(1f),
                            )
                            HomePrimaryActionTile(
                                label = pairPhoneLabel,
                                icon = Icons.Default.QrCode2,
                                style = AquaStyle.SKY,
                                focusKey = "home_btn_pair_phone",
                                activeRestoreKey = activeRestoreKey,
                                restoreFocusRequester = restoreFocusRequester,
                                onRememberFocus = rememberHomeFocus,
                                compact = isShort,
                                onClick = onOpenQrPairing,
                                modifier = Modifier.weight(1f),
                            )
                            HomePrimaryActionTile(
                                label = refreshLabel,
                                icon = Icons.Default.Refresh,
                                style = AquaStyle.AMBER,
                                isLoading = isRefreshingServer,
                                focusKey = "home_btn_refresh",
                                activeRestoreKey = activeRestoreKey,
                                restoreFocusRequester = restoreFocusRequester,
                                onRememberFocus = rememberHomeFocus,
                                compact = isShort,
                                onClick = { if (!isRefreshingServer) onRefreshServerCatalog() },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else if (isCompact) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_primary_buttons_bar"),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HomePrimaryActionTile(
                                label = if (strings.isArabic) "القنوات" else "Live TV",
                                icon = Icons.Default.LiveTv,
                                style = AquaStyle.LAGOON,
                                focusKey = "home_btn_live",
                                activeRestoreKey = activeRestoreKey,
                                restoreFocusRequester = restoreFocusRequester,
                                onRememberFocus = rememberHomeFocus,
                                onClick = onSeeAllLive,
                                modifier = Modifier.weight(1f),
                            )
                            HomePrimaryActionTile(
                                label = if (strings.isArabic) "الأفلام" else "Movies",
                                icon = Icons.Default.Movie,
                                style = AquaStyle.OCEAN,
                                focusKey = "home_btn_movies",
                                activeRestoreKey = activeRestoreKey,
                                restoreFocusRequester = restoreFocusRequester,
                                onRememberFocus = rememberHomeFocus,
                                onClick = onSeeAllMovies,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HomePrimaryActionTile(
                                label = if (strings.isArabic) "المسلسلات" else "Series",
                                icon = Icons.Default.Tv,
                                style = AquaStyle.AMETHYST,
                                focusKey = "home_btn_series",
                                activeRestoreKey = activeRestoreKey,
                                restoreFocusRequester = restoreFocusRequester,
                                onRememberFocus = rememberHomeFocus,
                                onClick = onSeeAllSeries,
                                modifier = Modifier.weight(1f),
                            )
                            HomePrimaryActionTile(
                                label = if (strings.isArabic) "المفضلة" else "Favorites",
                                icon = Icons.Default.Favorite,
                                style = AquaStyle.CORAL,
                                focusKey = "home_btn_favorites",
                                activeRestoreKey = activeRestoreKey,
                                restoreFocusRequester = restoreFocusRequester,
                                onRememberFocus = rememberHomeFocus,
                                onClick = onOpenFavorites,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HomePrimaryActionTile(
                                label = pairPhoneLabel,
                                icon = Icons.Default.QrCode2,
                                style = AquaStyle.SKY,
                                focusKey = "home_btn_pair_phone",
                                activeRestoreKey = activeRestoreKey,
                                restoreFocusRequester = restoreFocusRequester,
                                onRememberFocus = rememberHomeFocus,
                                onClick = onOpenQrPairing,
                                modifier = Modifier.weight(1f),
                            )
                            HomePrimaryActionTile(
                                label = refreshLabel,
                                icon = Icons.Default.Refresh,
                                style = AquaStyle.AMBER,
                                isLoading = isRefreshingServer,
                                focusKey = "home_btn_refresh",
                                activeRestoreKey = activeRestoreKey,
                                restoreFocusRequester = restoreFocusRequester,
                                onRememberFocus = rememberHomeFocus,
                                onClick = { if (!isRefreshingServer) onRefreshServerCatalog() },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (onOpenScreenCast != null) {
                            HomePrimaryActionTile(
                                label = if (strings.isArabic) "بث الشاشة إلى التلفاز" else "Cast Screen to TV",
                                icon = Icons.Default.Cast,
                                style = AquaStyle.OCEAN,
                                focusKey = "home_btn_cast_screen",
                                activeRestoreKey = activeRestoreKey,
                                restoreFocusRequester = restoreFocusRequester,
                                onRememberFocus = rememberHomeFocus,
                                onClick = onOpenScreenCast,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_primary_buttons_bar"),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HomePrimaryActionTile(
                            label = if (strings.isArabic) "القنوات" else "Live TV",
                            icon = Icons.Default.LiveTv,
                            style = AquaStyle.LAGOON,
                            focusKey = "home_btn_live",
                            activeRestoreKey = activeRestoreKey,
                            restoreFocusRequester = restoreFocusRequester,
                            onRememberFocus = rememberHomeFocus,
                            compact = isShort,
                            onClick = onSeeAllLive,
                            modifier = Modifier.weight(1f),
                        )
                        HomePrimaryActionTile(
                            label = if (strings.isArabic) "الأفلام" else "Movies",
                            icon = Icons.Default.Movie,
                            style = AquaStyle.OCEAN,
                            focusKey = "home_btn_movies",
                            activeRestoreKey = activeRestoreKey,
                            restoreFocusRequester = restoreFocusRequester,
                            onRememberFocus = rememberHomeFocus,
                            compact = isShort,
                            onClick = onSeeAllMovies,
                            modifier = Modifier.weight(1f),
                        )
                        HomePrimaryActionTile(
                            label = if (strings.isArabic) "المسلسلات" else "Series",
                            icon = Icons.Default.Tv,
                            style = AquaStyle.AMETHYST,
                            focusKey = "home_btn_series",
                            activeRestoreKey = activeRestoreKey,
                            restoreFocusRequester = restoreFocusRequester,
                            onRememberFocus = rememberHomeFocus,
                            compact = isShort,
                            onClick = onSeeAllSeries,
                            modifier = Modifier.weight(1f),
                        )
                        HomePrimaryActionTile(
                            label = if (strings.isArabic) "المفضلة" else "Favorites",
                            icon = Icons.Default.Favorite,
                            style = AquaStyle.CORAL,
                            focusKey = "home_btn_favorites",
                            activeRestoreKey = activeRestoreKey,
                            restoreFocusRequester = restoreFocusRequester,
                            onRememberFocus = rememberHomeFocus,
                            compact = isShort,
                            onClick = onOpenFavorites,
                            modifier = Modifier.weight(1f),
                        )
                        HomePrimaryActionTile(
                            label = pairPhoneLabel,
                            icon = Icons.Default.QrCode2,
                            style = AquaStyle.SKY,
                            focusKey = "home_btn_pair_phone",
                            activeRestoreKey = activeRestoreKey,
                            restoreFocusRequester = restoreFocusRequester,
                            onRememberFocus = rememberHomeFocus,
                            compact = isShort,
                            onClick = onOpenQrPairing,
                            modifier = Modifier.weight(1f),
                        )
                        HomePrimaryActionTile(
                            label = refreshLabel,
                            icon = Icons.Default.Refresh,
                            style = AquaStyle.AMBER,
                            isLoading = isRefreshingServer,
                            focusKey = "home_btn_refresh",
                            activeRestoreKey = activeRestoreKey,
                            restoreFocusRequester = restoreFocusRequester,
                            onRememberFocus = rememberHomeFocus,
                            compact = isShort,
                            onClick = { if (!isRefreshingServer) onRefreshServerCatalog() },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun HomePrimaryActionTile(
    label: String,
    icon: ImageVector,
    style: AquaStyle,
    focusKey: String,
    activeRestoreKey: String?,
    restoreFocusRequester: FocusRequester,
    onRememberFocus: (String) -> Unit,
    isLoading: Boolean = false,
    compact: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = AquaPalette.spec(style)
    AquaButton(
        onClick = {
            onRememberFocus(focusKey)
            onClick()
        },
        colors = spec,
        shape = RoundedCornerShape(if (compact) 14.dp else 16.dp),
        contentPadding = if (compact) {
            PaddingValues(horizontal = 10.dp, vertical = 8.dp)
        } else {
            PaddingValues(horizontal = 14.dp, vertical = 12.dp)
        },
        modifier = modifier
            .heightIn(min = if (compact) 48.dp else 56.dp)
            .rememberPageFocus(focusKey, activeRestoreKey, restoreFocusRequester, onRememberFocus)
            .testTag(focusKey),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = spec.contentColor,
                strokeWidth = 2.2.dp,
                modifier = Modifier.size(if (compact) 18.dp else 20.dp),
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(if (compact) 18.dp else 22.dp),
            )
        }
        Spacer(modifier = Modifier.width(if (compact) 6.dp else 8.dp))
        Text(
            text = label,
            style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HeroMetaPill(
    text: String,
    tint: Color,
) {
    Surface(
        color = ObsidianBlack.copy(alpha = 0.62f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun HomeUtilityIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = ObsidianBlack.copy(alpha = 0.60f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        shape = CircleShape,
        modifier = Modifier
            .size(48.dp)
            .tvFocusHighlight(CircleShape, borderColor = tint)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
