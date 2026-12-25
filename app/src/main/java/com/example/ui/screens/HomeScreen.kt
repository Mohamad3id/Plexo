@file:kotlin.OptIn(ExperimentalLayoutApi::class)

package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.ServerSyncProgress
import com.example.data.local.ServerConnectionEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.network.WorldSportsService
import com.example.data.translation.LocalMetadataTranslator
import com.example.localization.PlexoStrings
import com.example.model.AppUpdateInfo
import com.example.model.FollowedTeam
import com.example.model.HomeSectionVisibility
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
import com.example.ui.components.AquaButton
import com.example.ui.components.AquaPalette
import com.example.ui.components.AquaStyle
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.ThemeArtworkBadge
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
import com.example.ui.theme.ThemeHeroStyle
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
    val effectiveKidsMode = isKidsMode || profileMode == PlexoProfileMode.KIDS
    val isSportsMode = profileMode == PlexoProfileMode.SPORTS
    val themeSpec = LocalPlexoPalette.current
    val homeLayout = themeSpec.homeLayout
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
    var localSportCategory by remember { mutableStateOf(cursorState?.selectedSportCategory) }
    val selectedSportCategory: SportCategory? = if (cursorState != null) cursorState.selectedSportCategory else localSportCategory
    val setSportCategory: (SportCategory?) -> Unit = { next ->
        if (cursorState != null) cursorState.selectedSportCategory = next else localSportCategory = next
    }
    var localSportsWindow by remember { mutableStateOf(cursorState?.selectedSportsWindow) }
    val selectedSportsWindow: Int? = if (cursorState != null) cursorState.selectedSportsWindow else localSportsWindow
    val setSportsWindow: (Int?) -> Unit = { next ->
        if (cursorState != null) cursorState.selectedSportsWindow = next else localSportsWindow = next
    }
    var localTournamentLeague by remember { mutableStateOf(cursorState?.selectedTournamentLeague ?: "ALL") }
    val selectedTournamentLeague = cursorState?.selectedTournamentLeague ?: localTournamentLeague
    val setTournamentLeague: (String) -> Unit = { next ->
        if (cursorState != null) cursorState.selectedTournamentLeague = next else localTournamentLeague = next
    }
    var selectedBroadcastEvent by remember { mutableStateOf<WorldSportsEvent?>(null) }
    var topToolsExpanded by remember { mutableStateOf(false) }

    val savedHomeFocusKey = cursorState?.lastFocusedKey ?: lastFocusedKey
    val rememberHomeFocus: (String) -> Unit = { key ->
        cursorState?.lastFocusedKey = key
        onRememberFocusedKey(key)
    }
    val defaultHomeFocus = if (strings.isArabic) {
        when {
            isSportsMode -> "sport_cat_all"
            featuredPool.isNotEmpty() -> "hero_watch_button"
            else -> "home_top_tools_toggle"
        }
    } else null
    val (activeRestoreKey, restoreFocusRequester) = rememberOneShotFocusRestorer(
        sessionKey = "${effectiveKidsMode}_${profileMode.name}",
        savedFocusKey = savedHomeFocusKey,
        defaultFocusKey = defaultHomeFocus,
        isReady = catalog.isNotEmpty() || featuredPool.isNotEmpty() || isSportsMode,
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactWidth = maxWidth < 540.dp
        val isMediumWidth = maxWidth in 540.dp..839.dp
        val horizontalGutter = when {
            isCompactWidth -> 12.dp
            isMediumWidth -> 16.dp
            else -> 20.dp
        }
        val buttonHeight = if (isCompactWidth) 48.dp else 52.dp
        val adaptivePosterWidth = when (homeLayout) {
            ThemeHomeLayout.CINEMA_BANNER_ROWS -> when {
                isCompactWidth -> 124.dp
                isMediumWidth -> 144.dp
                else -> 158.dp
            }
            ThemeHomeLayout.COMPACT_TILES_GRID -> when {
                isCompactWidth -> 108.dp
                isMediumWidth -> 124.dp
                else -> 136.dp
            }
            ThemeHomeLayout.SPOTLIGHT_SPLIT -> when {
                isCompactWidth -> 132.dp
                isMediumWidth -> 154.dp
                else -> 170.dp
            }
        }

        LaunchedEffect(Unit) {
            if (weatherInfo == null) onRefreshWeather()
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
        // Frameless Ambient Clock & Weather + Screen-Adapted Tools Toggle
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

            @Composable
            fun AmbientClockWeatherStrip(modifier: Modifier = Modifier) {
                Row(
                    modifier = modifier.testTag("home_clock_weather_display"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = timeStr,
                            style = if (isCompactWidth) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                        )
                        Text(
                            text = dateStr,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(26.dp)
                            .background(TextSecondary.copy(alpha = 0.28f)),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = weatherIcon,
                            contentDescription = weatherLabel,
                            tint = if (weatherInfo?.condition == WeatherCondition.CLEAR) RoyalGold else ElectricSky,
                            modifier = Modifier.size(if (isCompactWidth) 22.dp else 26.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = if (weatherInfo != null) "${weatherInfo.temperatureC}°C • $weatherLabel" else weatherLabel,
                                style = if (isCompactWidth) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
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

            @Composable
            fun ToolsToggleChip(modifier: Modifier = Modifier) {
                val toggleStyle = if (topToolsExpanded) AquaStyle.AMETHYST else AquaStyle.OCEAN
                val toggleColors = AquaPalette.spec(toggleStyle)
                AquaButton(
                    onClick = {
                        rememberHomeFocus("home_top_tools_toggle")
                        topToolsExpanded = !topToolsExpanded
                    },
                    colors = toggleColors,
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(
                        horizontal = if (isCompactWidth) 12.dp else 16.dp,
                        vertical = 8.dp,
                    ),
                    modifier = modifier
                        .then(if (isCompactWidth) Modifier.fillMaxWidth() else Modifier)
                        .heightIn(min = buttonHeight)
                        .rememberPageFocus("home_top_tools_toggle", activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                        .testTag("home_top_tools_toggle"),
                ) {
                    if (isRefreshingServer) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = strings.topToolsToggleShowLabel,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            isRefreshingServer && serverSyncProgress.percent > 0 ->
                                if (strings.isArabic) "تحديث ${serverSyncProgress.percent}% (${serverSyncProgress.syncedCount})"
                                else "Sync ${serverSyncProgress.percent}% (${serverSyncProgress.syncedCount})"
                            topToolsExpanded -> strings.topToolsToggleHideLabel
                            else -> strings.topToolsToggleShowLabel
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (appUpdateInfo?.isUpdateAvailable == true) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = LiveEmerald,
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = "v${appUpdateInfo.latestVersionName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianBlack,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = if (topToolsExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (isCompactWidth) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalGutter),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (homeVisibility.showWeatherClock) {
                            AmbientClockWeatherStrip(modifier = Modifier.fillMaxWidth())
                        }
                        ToolsToggleChip(modifier = Modifier.fillMaxWidth())
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalGutter),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (homeVisibility.showWeatherClock) Arrangement.SpaceBetween else Arrangement.End,
                    ) {
                        if (homeVisibility.showWeatherClock) {
                            AmbientClockWeatherStrip(modifier = Modifier.weight(1f))
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                        ToolsToggleChip()
                    }
                }

                // Always-visible live server loading / refresh counter banner (shown even when top tools are collapsed)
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
                        color = MidnightSurface.copy(alpha = 0.96f),
                        border = BorderStroke(1.2.dp, LiveEmerald.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalGutter)
                            .testTag("home_always_visible_sync_banner"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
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
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = countText,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = LiveEmerald,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier.testTag("home_always_visible_sync_counter"),
                                )
                            }
                            if (serverSyncProgress.liveCount > 0 || serverSyncProgress.moviesCount > 0 || serverSyncProgress.seriesCount > 0) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (serverSyncProgress.liveCount > 0) {
                                        Text(
                                            text = if (strings.isArabic) "القنوات: ${serverSyncProgress.liveCount}" else "Live: ${serverSyncProgress.liveCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                        )
                                    }
                                    if (serverSyncProgress.moviesCount > 0) {
                                        Text(
                                            text = if (strings.isArabic) "الأفلام: ${serverSyncProgress.moviesCount}" else "Movies: ${serverSyncProgress.moviesCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                        )
                                    }
                                    if (serverSyncProgress.seriesCount > 0) {
                                        Text(
                                            text = if (strings.isArabic) "المسلسلات: ${serverSyncProgress.seriesCount}" else "Series: ${serverSyncProgress.seriesCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                        )
                                    }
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

                AnimatedVisibility(visible = topToolsExpanded) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = horizontalGutter, vertical = 4.dp),
                        modifier = Modifier.testTag("home_status_bar"),
                    ) {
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

                        // Refresh Server Catalog Chip
                        item(key = "status_refresh_server") {
                            Surface(
                                onClick = {
                                    rememberHomeFocus("home_refresh_server_chip")
                                    if (!isRefreshingServer) {
                                        onRefreshServerCatalog()
                                    }
                                },
                                color = MidnightSurface,
                                border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.55f)),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .rememberPageFocus("home_refresh_server_chip", activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                    .tvFocusHighlight(MaterialTheme.shapes.medium)
                                    .testTag("home_refresh_server_chip"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (isRefreshingServer) {
                                        CircularProgressIndicator(
                                            color = LiveEmerald,
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.2.dp,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = strings.homeRefreshServerAction,
                                            tint = LiveEmerald,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.widthIn(max = 220.dp)) {
                                        val isActivelyCounting = isRefreshingServer && (serverSyncProgress.isSyncing || serverSyncProgress.percent > 0)
                                        Text(
                                            text = if (isActivelyCounting && serverSyncProgress.percent > 0) {
                                                "${strings.homeRefreshServerAction} • ${serverSyncProgress.percent}%"
                                            } else {
                                                strings.homeRefreshServerAction
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = when {
                                                isActivelyCounting && serverSyncProgress.syncedCount > 0 ->
                                                    if (strings.isArabic) {
                                                        "${serverSyncProgress.stageLabelAr.ifBlank { strings.homeRefreshingServerSubtitle }} • ${serverSyncProgress.syncedCount} عنصر"
                                                    } else {
                                                        "${serverSyncProgress.stageLabelEn.ifBlank { strings.homeRefreshingServerSubtitle }} • ${serverSyncProgress.syncedCount} items"
                                                    }
                                                isRefreshingServer -> strings.homeRefreshingServerSubtitle
                                                !refreshServerMessage.isNullOrBlank() -> refreshServerMessage
                                                else -> strings.homeRefreshServerSubtitle
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LiveEmerald,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (isActivelyCounting) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            LinearProgressIndicator(
                                                progress = { (serverSyncProgress.percent / 100f).coerceIn(0.05f, 1f) },
                                                color = LiveEmerald,
                                                trackColor = ElevatedSlate,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .testTag("home_refresh_progress_bar"),
                                            )
                                        }
                                    }
                                }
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
            }
        }

        // Screen-Scaled Quick Section Shortcuts (Proportional to Phone, Tablet, and TV Widths)
        if (!isSportsMode && homeVisibility.showQuickAccess) {
            item(key = "home_quick_access_row") {
                val offlineLabel = if (completedDownloadsCount > 0) {
                    "${strings.homeWatchOfflineLabel} ($completedDownloadsCount)"
                } else {
                    strings.homeWatchOfflineLabel
                }
                val quickEntries = remember(strings.isArabic, offlineLabel) {
                    listOf(
                        Triple("qa_live", strings.navLive, Icons.Default.LiveTv to themeSpec.emerald),
                        Triple("qa_movies", strings.navMovies, Icons.Default.Movie to themeSpec.primary),
                        Triple("qa_series", strings.navSeries, Icons.Default.Tv to themeSpec.secondary),
                        Triple("qa_favorites", strings.navFavorites, Icons.Default.Favorite to themeSpec.errorRose),
                        Triple("qa_offline", offlineLabel, Icons.Default.OfflinePin to themeSpec.emerald),
                        Triple("qa_search", strings.smartSearchShortLabel, Icons.Default.AutoAwesome to themeSpec.secondary),
                    )
                }

                @Composable
                fun QuickSectionTile(
                    entry: Triple<String, String, Pair<ImageVector, Color>>,
                    modifier: Modifier = Modifier,
                ) {
                    val (keyTag, label, iconPair) = entry
                    val (iconVec, tintColor) = iconPair
                    val clickHandler: () -> Unit = {
                        rememberHomeFocus(keyTag)
                        when (keyTag) {
                            "qa_live" -> onSeeAllLive()
                            "qa_movies" -> onSeeAllMovies()
                            "qa_series" -> onSeeAllSeries()
                            "qa_favorites" -> onOpenFavorites()
                            "qa_offline" -> onOpenDownloads()
                            else -> onOpenSmartSearch()
                        }
                    }
                    val tileStyle = when (keyTag) {
                        "qa_live" -> AquaStyle.LAGOON
                        "qa_movies" -> AquaStyle.OCEAN
                        "qa_series" -> AquaStyle.AMETHYST
                        "qa_favorites" -> AquaStyle.CORAL
                        "qa_offline" -> AquaStyle.LAGOON
                        else -> AquaStyle.AMBER
                    }
                    val tileColors = AquaPalette.spec(tileStyle)
                    AquaButton(
                        onClick = clickHandler,
                        colors = tileColors,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(
                            horizontal = if (isCompactWidth) 8.dp else 14.dp,
                            vertical = 8.dp,
                        ),
                        modifier = modifier
                            .heightIn(min = buttonHeight)
                            .rememberPageFocus(keyTag, activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                            .testTag(keyTag),
                    ) {
                        Icon(
                            imageVector = iconVec,
                            contentDescription = label,
                            modifier = Modifier.size(if (isCompactWidth) 17.dp else 20.dp),
                        )
                        Spacer(modifier = Modifier.width(if (isCompactWidth) 5.dp else 7.dp))
                        Text(
                            text = label,
                            style = if (isCompactWidth) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (isCompactWidth) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalGutter, vertical = 6.dp)
                            .testTag("home_quick_access_row"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            quickEntries.take(3).forEach { entry ->
                                QuickSectionTile(entry = entry, modifier = Modifier.weight(1f))
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            quickEntries.drop(3).forEach { entry ->
                                QuickSectionTile(entry = entry, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalGutter, vertical = 6.dp)
                            .testTag("home_quick_access_row"),
                    ) {
                        quickEntries.forEach { entry ->
                            QuickSectionTile(entry = entry, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // World Sports Events Hub ("أهم الأحداث الرياضية في العالم") on HomeScreen in Sports Mode
        if (isSportsMode && homeVisibility.showSportsQuickNav) {
            item(key = "sports_quick_navigation") {
                @Composable
                fun SportsJumpBtn(
                    keyTag: String,
                    label: String,
                    icon: ImageVector,
                    accent: Color,
                    onClick: () -> Unit,
                    modifier: Modifier = Modifier,
                ) {
                    val jumpColors = remember(accent) { AquaPalette.fromAccent(accent, vibrant = true) }
                    AquaButton(
                        onClick = {
                            rememberHomeFocus(keyTag)
                            onClick()
                        },
                        colors = jumpColors,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = modifier
                            .heightIn(min = buttonHeight)
                            .rememberPageFocus(keyTag, activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                            .testTag(keyTag),
                    ) {
                        Icon(icon, contentDescription = null, tint = jumpColors.contentColor, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(label, color = jumpColors.contentColor, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                val sportsOfflineLabel = if (completedDownloadsCount > 0) {
                    "${strings.homeWatchOfflineSportsBtn} ($completedDownloadsCount)"
                } else {
                    strings.homeWatchOfflineSportsBtn
                }
                if (isCompactWidth) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalGutter, vertical = 4.dp)
                            .testTag("sports_quick_nav_row"),
                    ) {
                        SportsJumpBtn("sports_quick_live_btn", strings.sportsQuickLiveBtn, Icons.Default.LiveTv, ElectricSky, onSeeAllLive, Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            SportsJumpBtn("sports_quick_movies_btn", strings.sportsQuickMoviesBtn, Icons.Default.Movie, LiveEmerald, onSeeAllMovies, Modifier.weight(1f))
                            SportsJumpBtn("sports_quick_series_btn", strings.sportsQuickSeriesBtn, Icons.Default.Tv, RoyalGold, onSeeAllSeries, Modifier.weight(1f))
                        }
                        SportsJumpBtn("sports_quick_offline_btn", sportsOfflineLabel, Icons.Default.OfflinePin, themeSpec.emerald, onOpenDownloads, Modifier.fillMaxWidth())
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalGutter, vertical = 4.dp)
                            .testTag("sports_quick_nav_row"),
                    ) {
                        SportsJumpBtn("sports_quick_live_btn", strings.sportsQuickLiveBtn, Icons.Default.LiveTv, ElectricSky, onSeeAllLive, Modifier.weight(1f))
                        SportsJumpBtn("sports_quick_movies_btn", strings.sportsQuickMoviesBtn, Icons.Default.Movie, LiveEmerald, onSeeAllMovies, Modifier.weight(1f))
                        SportsJumpBtn("sports_quick_series_btn", strings.sportsQuickSeriesBtn, Icons.Default.Tv, RoyalGold, onSeeAllSeries, Modifier.weight(1f))
                        SportsJumpBtn("sports_quick_offline_btn", sportsOfflineLabel, Icons.Default.OfflinePin, themeSpec.emerald, onOpenDownloads, Modifier.weight(1f))
                    }
                }
            }
        }

        if (isSportsMode && homeVisibility.showSportsHub) {
            item(key = "world_sports_hub") {
                val hasSelectedSportAndDay = selectedSportCategory != null && selectedSportsWindow != null
                val effectiveTz = weatherInfo?.timezoneId.orEmpty()
                val categoryScopedEvents = remember(worldSportsEvents, selectedSportCategory) {
                    when (selectedSportCategory) {
                        null -> emptyList()
                        SportCategory.ALL -> worldSportsEvents
                        else -> worldSportsEvents.filter { it.category == selectedSportCategory }
                    }
                }
                val filteredSports = remember(categoryScopedEvents, selectedSportsWindow, effectiveTz) {
                    when (selectedSportsWindow) {
                        null -> emptyList()
                        1 -> categoryScopedEvents.filter {
                            it.isLiveNow || it.isTodayEvent ||
                                com.example.data.network.WorldSportsService.isEventOnLocalDayOffset(it.startTimeMs, 0, timezoneId = effectiveTz)
                        }
                        4 -> categoryScopedEvents.filter {
                            com.example.data.network.WorldSportsService.isEventOnLocalDayOffset(it.startTimeMs, 1, timezoneId = effectiveTz)
                        }
                        2 -> categoryScopedEvents.filter { !it.isCompleted }
                        3 -> categoryScopedEvents.filter { it.isCompleted }
                        else -> categoryScopedEvents
                    }
                }
                val availableTournaments = remember(filteredSports) {
                    val map = LinkedHashMap<String, Int>()
                    for (ev in filteredSports) {
                        val league = ev.leagueName.trim().ifBlank { continue }
                        map[league] = (map[league] ?: 0) + 1
                    }
                    map.entries.map { it.key to it.value }
                }
                LaunchedEffect(availableTournaments) {
                    if (selectedTournamentLeague != "ALL" && availableTournaments.none { it.first == selectedTournamentLeague }) {
                        setTournamentLeague("ALL")
                    }
                }
                val tournamentScopedSports = remember(filteredSports, selectedTournamentLeague) {
                    if (selectedTournamentLeague == "ALL") filteredSports
                    else filteredSports.filter { it.leagueName.trim() == selectedTournamentLeague }
                }
                val groupedByTournament = remember(tournamentScopedSports) {
                    val groups = LinkedHashMap<String, MutableList<WorldSportsEvent>>()
                    for (ev in tournamentScopedSports) {
                        val key = ev.leagueName.trim().ifBlank { strings.allTournamentsLabel }
                        groups.getOrPut(key) { mutableListOf() }.add(ev)
                    }
                    groups.entries.map { it.key to it.value.toList() }
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface.copy(alpha = 0.94f)),
                    border = BorderStroke(1.2.dp, ElectricSky.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalGutter, vertical = 6.dp)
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
                                                text = strings.googleSportsSourceBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LiveEmerald,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            )
                                        }
                                        val cityText = weatherInfo?.city.orEmpty()
                                        if (cityText.isNotBlank()) {
                                            Surface(
                                                color = ElectricSky.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, ElectricSky.copy(alpha = 0.55f)),
                                                modifier = Modifier.testTag("sports_location_time_badge"),
                                            ) {
                                                Text(
                                                    text = "📍 $cityText",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ElectricSky,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                )
                                            }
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
                                onClick = {
                                    rememberHomeFocus("world_sports_refresh_button")
                                    onRefreshWorldSports()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(ElevatedSlate)
                                    .rememberPageFocus("world_sports_refresh_button", activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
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
                                        val teamChipKey = "followed_team_chip_${team.teamId}_${team.leagueSlug}"
                                        Surface(
                                            onClick = {
                                                rememberHomeFocus(teamChipKey)
                                                onOpenTeamDetails(team)
                                            },
                                            color = ElevatedSlate,
                                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f)),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .rememberPageFocus(teamChipKey, activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                                .tvFocusHighlight(RoundedCornerShape(14.dp))
                                                .testTag("followed_team_chip_${team.teamId}"),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            ) {
                                                TeamLogoBadge(
                                                    logoUrl = team.logoUrl,
                                                    teamName = team.displayName(strings.isArabic),
                                                    lookupName = team.teamName,
                                                    size = 26.dp,
                                                    sportSlug = team.sportSlug,
                                                    teamId = team.teamId,
                                                )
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

                        // Step 1: Choose Sport
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (selectedSportCategory != null) "${strings.sportsStepSportLabel} ✓" else strings.sportsStepSportLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selectedSportCategory != null) LiveEmerald else ElectricSky,
                                fontWeight = FontWeight.Bold,
                            )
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
                                            setSportCategory(sportCat)
                                            if (worldSportsEvents.isEmpty() && !isLoadingSportsEvents) {
                                                onRefreshWorldSports()
                                            }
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
                        }

                        // Step 2: Choose Day
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (selectedSportsWindow != null) "${strings.sportsStepDayLabel} ✓" else strings.sportsStepDayLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selectedSportsWindow != null) LiveEmerald else ElectricSky,
                                fontWeight = FontWeight.Bold,
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.testTag("world_sports_window_strip"),
                            ) {
                                val windows = listOf(
                                    1 to strings.sportsWindowToday,
                                    4 to strings.sportsWindowTomorrow,
                                    2 to strings.sportsWindowUpcoming,
                                    3 to strings.sportsWindowResults,
                                    0 to strings.sportsWindowAll,
                                )
                                items(windows, key = { it.first }) { (winIdx, winLabel) ->
                                    val isWinSelected = selectedSportsWindow == winIdx
                                    val winTag = "sport_window_$winIdx"
                                    Surface(
                                        onClick = {
                                            rememberHomeFocus(winTag)
                                            setSportsWindow(winIdx)
                                            if (worldSportsEvents.isEmpty() && !isLoadingSportsEvents) {
                                                onRefreshWorldSports()
                                            }
                                        },
                                        color = if (isWinSelected) LiveEmerald else MidnightSurface,
                                        border = BorderStroke(1.dp, if (isWinSelected) RoyalGold else BorderSubtle),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .rememberPageFocus(winTag, activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                                            .testTag(winTag),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        ) {
                                            Text(
                                                text = winLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isWinSelected) ObsidianBlack else TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Tournament / Championship Filter Strip (only after both Sport & Day are selected)
                        if (hasSelectedSportAndDay && availableTournaments.size > 1) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.testTag("world_sports_tournament_strip"),
                            ) {
                                item(key = "tournament_all") {
                                    val isAllSelected = selectedTournamentLeague == "ALL"
                                    val allTag = "sport_tournament_all"
                                    Surface(
                                        onClick = {
                                            rememberHomeFocus(allTag)
                                            setTournamentLeague("ALL")
                                        },
                                        color = if (isAllSelected) RoyalGold else MidnightSurface,
                                        border = BorderStroke(1.dp, if (isAllSelected) RoyalGold else BorderSubtle),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .rememberPageFocus(allTag, activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                                            .testTag(allTag),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        ) {
                                            Text(
                                                text = strings.allTournamentsLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isAllSelected) ObsidianBlack else TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                                itemsIndexed(availableTournaments, key = { idx, item -> "tour_${idx}_${item.first}" }) { idx, (leagueTitle, matchCount) ->
                                    val isTourSelected = selectedTournamentLeague == leagueTitle
                                    val tourTag = "sport_tournament_$idx"
                                    Surface(
                                        onClick = {
                                            rememberHomeFocus(tourTag)
                                            setTournamentLeague(leagueTitle)
                                        },
                                        color = if (isTourSelected) RoyalGold else ElevatedSlate,
                                        border = BorderStroke(1.dp, if (isTourSelected) RoyalGold else BorderSubtle),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .rememberPageFocus(tourTag, activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                                            .testTag(tourTag),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        ) {
                                            Text(
                                                text = "$leagueTitle ($matchCount)",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isTourSelected) ObsidianBlack else TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        when {
                            !hasSelectedSportAndDay -> {
                                val promptText = when {
                                    selectedSportCategory == null && selectedSportsWindow == null -> strings.sportsSelectBothPrompt
                                    selectedSportCategory != null -> strings.sportsSelectDayPrompt
                                    else -> strings.sportsSelectSportPrompt
                                }
                                Surface(
                                    color = ElevatedSlate.copy(alpha = 0.7f),
                                    border = BorderStroke(1.dp, ElectricSky.copy(alpha = 0.4f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("sports_selection_prompt"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.EmojiEvents,
                                            contentDescription = null,
                                            tint = RoyalGold,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Text(
                                            text = promptText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }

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
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .tvFocusHighlight(RoundedCornerShape(12.dp)),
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
                                        text = strings.sportsEmptyForSelection,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = onRefreshWorldSports,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .tvFocusHighlight(RoundedCornerShape(12.dp)),
                                    ) {
                                        Text(strings.sportsRetryAction, color = ElectricSky)
                                    }
                                }
                            }

                            else -> {
                                val followedIdsSet = remember(followedTeams) {
                                    followedTeams.map { "${it.leagueSlug}_${it.teamId}" }.toSet()
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    groupedByTournament.forEachIndexed { groupIdx, (tournamentTitle, groupEvents) ->
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("tournament_header_$groupIdx"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.EmojiEvents,
                                                    contentDescription = null,
                                                    tint = RoyalGold,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Text(
                                                    text = tournamentTitle,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = RoyalGold,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                )
                                                Surface(
                                                    color = ElectricSky.copy(alpha = 0.16f),
                                                    shape = RoundedCornerShape(6.dp),
                                                ) {
                                                    Text(
                                                        text = "${groupEvents.size}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = ElectricSky,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                modifier = Modifier.testTag(
                                                    if (groupIdx == 0) "world_sports_events_row" else "world_sports_row_$groupIdx"
                                                ),
                                            ) {
                                                items(groupEvents, key = { it.id }) { event ->
                                        val statusColor = when {
                                            event.isLiveNow -> PlexoCrimson
                                            event.isCompleted -> LiveEmerald
                                            event.isTodayEvent -> ElectricSky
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
                                        val homeFollowTeam = if (event.homeTeamName.isNotBlank()) {
                                            val homeEn = event.homeTeamNameEn.ifBlank { event.homeTeamName }
                                            FollowedTeam(
                                                teamId = event.homeTeamId.ifBlank { "name_${homeEn.lowercase(Locale.ROOT)}" },
                                                teamName = homeEn,
                                                teamNameAr = event.homeTeamName,
                                                logoUrl = event.homeTeamLogo,
                                                sportSlug = event.sportSlug.ifBlank { "soccer" },
                                                leagueSlug = event.leagueSlug.ifBlank { "eng.1" },
                                                leagueName = event.leagueName,
                                            )
                                        } else null
                                        val awayFollowTeam = if (event.awayTeamName.isNotBlank()) {
                                            val awayEn = event.awayTeamNameEn.ifBlank { event.awayTeamName }
                                            FollowedTeam(
                                                teamId = event.awayTeamId.ifBlank { "name_${awayEn.lowercase(Locale.ROOT)}" },
                                                teamName = awayEn,
                                                teamNameAr = event.awayTeamName,
                                                logoUrl = event.awayTeamLogo,
                                                sportSlug = event.sportSlug.ifBlank { "soccer" },
                                                leagueSlug = event.leagueSlug.ifBlank { "eng.1" },
                                                leagueName = event.leagueName,
                                            )
                                        } else null

                                        // Non-clickable Card container so D-pad lands directly on teams, follow buttons & details!
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                                            border = BorderStroke(
                                                width = if (event.isLiveNow) 1.5.dp else 1.dp,
                                                color = if (event.isLiveNow) PlexoCrimson else BorderSubtle,
                                            ),
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier
                                                .width(316.dp)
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
                                                                when {
                                                                    event.isLiveNow -> strings.sportsLiveNowBadge
                                                                    event.isTodayEvent -> strings.sportsTodayBadge
                                                                    else -> strings.sportsScheduledBadge
                                                                }
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = statusColor,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        )
                                                    }
                                                }

                                                if (hasMatchupTeams) {
                                                    val homeBtnKey = "sport_team_home_${event.id}"
                                                    val awayBtnKey = "sport_team_away_${event.id}"
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                    ) {
                                                        // Home Club (Directly D-pad focusable for Stats, Schedule & Results)
                                                        Surface(
                                                            onClick = {
                                                                rememberHomeFocus(homeBtnKey)
                                                                homeFollowTeam?.let(onOpenTeamDetails)
                                                            },
                                                            enabled = homeFollowTeam != null,
                                                            color = MidnightSurface.copy(alpha = 0.55f),
                                                            border = BorderStroke(1.dp, BorderSubtle.copy(alpha = 0.6f)),
                                                            shape = RoundedCornerShape(12.dp),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .heightIn(min = 76.dp)
                                                                .rememberPageFocus(homeBtnKey, activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                                                .tvFocusHighlight(RoundedCornerShape(12.dp), borderColor = RoyalGold)
                                                                .testTag(homeBtnKey),
                                                        ) {
                                                            Column(
                                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                                verticalArrangement = Arrangement.Center,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                                            ) {
                                                                TeamLogoBadge(
                                                                    logoUrl = event.homeTeamLogo,
                                                                    teamName = event.homeTeamName,
                                                                    lookupName = event.homeTeamNameEn,
                                                                    size = 38.dp,
                                                                    sportSlug = event.sportSlug,
                                                                    teamId = event.homeTeamId,
                                                                )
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
                                                        }

                                                        // Center Score / VS & Local Kick-off Clock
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
                                                            val kickOffClock = remember(event.startTimeMs, weatherInfo?.timezoneId) {
                                                                WorldSportsService.formatKickOffClock(
                                                                    startTimeMs = event.startTimeMs,
                                                                    timezoneId = weatherInfo?.timezoneId.orEmpty(),
                                                                )
                                                            }
                                                            if (kickOffClock.isNotBlank() && !event.isCompleted) {
                                                                Spacer(modifier = Modifier.height(2.dp))
                                                                Surface(
                                                                    color = if (event.isLiveNow) PlexoCrimson.copy(alpha = 0.22f) else ElectricSky.copy(alpha = 0.16f),
                                                                    shape = RoundedCornerShape(6.dp),
                                                                ) {
                                                                    Text(
                                                                        text = kickOffClock,
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = if (event.isLiveNow) PlexoCrimson else ElectricSky,
                                                                        fontWeight = FontWeight.Bold,
                                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                                    )
                                                                }
                                                            }
                                                        }

                                                        // Away Club (Directly D-pad focusable for Stats, Schedule & Results)
                                                        Surface(
                                                            onClick = {
                                                                rememberHomeFocus(awayBtnKey)
                                                                awayFollowTeam?.let(onOpenTeamDetails)
                                                            },
                                                            enabled = awayFollowTeam != null,
                                                            color = MidnightSurface.copy(alpha = 0.55f),
                                                            border = BorderStroke(1.dp, BorderSubtle.copy(alpha = 0.6f)),
                                                            shape = RoundedCornerShape(12.dp),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .heightIn(min = 76.dp)
                                                                .rememberPageFocus(awayBtnKey, activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                                                .tvFocusHighlight(RoundedCornerShape(12.dp), borderColor = RoyalGold)
                                                                .testTag(awayBtnKey),
                                                        ) {
                                                            Column(
                                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                                verticalArrangement = Arrangement.Center,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                                            ) {
                                                                TeamLogoBadge(
                                                                    logoUrl = event.awayTeamLogo,
                                                                    teamName = event.awayTeamName,
                                                                    lookupName = event.awayTeamNameEn,
                                                                    size = 38.dp,
                                                                    sportSlug = event.sportSlug,
                                                                    teamId = event.awayTeamId,
                                                                )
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
                                                    }

                                                    // Follow Actions + Explicit Stats & Results Trigger
                                                    if (homeFollowTeam != null || awayFollowTeam != null) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        ) {
                                                            homeFollowTeam?.let { ht ->
                                                                val isFollowed = "${ht.leagueSlug}_${ht.teamId}" in followedIdsSet
                                                                val followHomeKey = "sport_follow_home_${event.id}"
                                                                Surface(
                                                                    onClick = {
                                                                        rememberHomeFocus(followHomeKey)
                                                                        onToggleFollowTeam(ht)
                                                                    },
                                                                    color = if (isFollowed) RoyalGold.copy(alpha = 0.22f) else MidnightSurface,
                                                                    border = BorderStroke(1.dp, if (isFollowed) RoyalGold else BorderSubtle),
                                                                    shape = RoundedCornerShape(10.dp),
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .heightIn(min = 48.dp)
                                                                        .rememberPageFocus(followHomeKey, activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                                                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                                                                        .testTag(followHomeKey),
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
                                                                val followAwayKey = "sport_follow_away_${event.id}"
                                                                Surface(
                                                                    onClick = {
                                                                        rememberHomeFocus(followAwayKey)
                                                                        onToggleFollowTeam(at)
                                                                    },
                                                                    color = if (isFollowed) RoyalGold.copy(alpha = 0.22f) else MidnightSurface,
                                                                    border = BorderStroke(1.dp, if (isFollowed) RoyalGold else BorderSubtle),
                                                                    shape = RoundedCornerShape(10.dp),
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .heightIn(min = 48.dp)
                                                                        .rememberPageFocus(followAwayKey, activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                                                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                                                                        .testTag(followAwayKey),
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

                                                        val primaryTeam = homeFollowTeam ?: awayFollowTeam
                                                        if (primaryTeam != null) {
                                                            val detailsBtnKey = "sport_details_${event.id}"
                                                            Surface(
                                                                onClick = {
                                                                    rememberHomeFocus(detailsBtnKey)
                                                                    onOpenTeamDetails(primaryTeam)
                                                                },
                                                                color = ElectricSky.copy(alpha = 0.14f),
                                                                border = BorderStroke(1.dp, ElectricSky.copy(alpha = 0.65f)),
                                                                shape = RoundedCornerShape(10.dp),
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .heightIn(min = 48.dp)
                                                                    .rememberPageFocus(detailsBtnKey, activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                                                    .tvFocusHighlight(RoundedCornerShape(10.dp))
                                                                    .testTag(detailsBtnKey),
                                                            ) {
                                                                Box(
                                                                    contentAlignment = Alignment.Center,
                                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                                ) {
                                                                    Text(
                                                                        text = strings.sportsOpenTeamStatsHint,
                                                                        style = MaterialTheme.typography.labelMedium,
                                                                        color = ElectricSky,
                                                                        fontWeight = FontWeight.Bold,
                                                                        maxLines = 1,
                                                                    )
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

                                                val watchBroadcastKey = "sport_broadcast_channels_${event.id}"
                                                Surface(
                                                    onClick = {
                                                        rememberHomeFocus(watchBroadcastKey)
                                                        selectedBroadcastEvent = event
                                                    },
                                                    color = LiveEmerald.copy(alpha = 0.16f),
                                                    border = BorderStroke(1.2.dp, LiveEmerald.copy(alpha = 0.78f)),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                        .rememberPageFocus(watchBroadcastKey, activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                                        .tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = RoyalGold)
                                                        .testTag(watchBroadcastKey),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.LiveTv,
                                                            contentDescription = null,
                                                            tint = LiveEmerald,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = strings.sportsWatchBroadcastAction,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = LiveEmerald,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }

                                                if (event.broadcastNetworks.isNotEmpty()) {
                                                    Text(
                                                        text = event.broadcastNetworks.take(3).joinToString(" • "),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = RoyalGold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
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
                }
            }
        }

        // Theme-Styled Latest Server Additions Showcase with Crystal-Clear Poster, Arabic IMDb Synopsis & Left/Right Switchers
        if (featuredPool.isNotEmpty() && homeVisibility.showHeroSpotlight) {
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
                val clearPosterUrl = hero.posterUrl.ifBlank { hero.backdropUrl }
                val ambientBackdropUrl = hero.backdropUrl.ifBlank { hero.posterUrl }
                val heroStyle = themeSpec.heroStyle

                @Composable
                fun HeroBadgeRow(modifier: Modifier = Modifier) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = modifier,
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
                                color = themeSpec.emerald.copy(alpha = 0.9f),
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
                            color = ObsidianBlack.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, themeSpec.secondary.copy(alpha = 0.65f)),
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Text(
                                text = "★ ${String.format(Locale.US, "%.1f", hero.rating.takeIf { it.isFinite() } ?: 0.0)} • ${hero.qualityLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = themeSpec.secondary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        if (isHeroWatched) {
                            Surface(
                                color = themeSpec.emerald,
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
                }

                @Composable
                fun HeroPagerControls() {
                    if (featuredPool.size > 1) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    onClick = {
                                        rememberHomeFocus("hero_prev_button")
                                        updateHeroIndex((safeIndex - 1 + featuredPool.size) % featuredPool.size)
                                    },
                                    color = ObsidianBlack.copy(alpha = 0.82f),
                                    border = BorderStroke(1.dp, themeSpec.secondary.copy(alpha = 0.65f)),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .rememberPageFocus("hero_prev_button", activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                        .tvFocusHighlight(CircleShape, borderColor = themeSpec.secondary)
                                        .testTag("hero_prev_button"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = strings.previousAdditionDesc,
                                            tint = Color.White,
                                        )
                                    }
                                }
                                Surface(
                                    color = ObsidianBlack.copy(alpha = 0.78f),
                                    shape = MaterialTheme.shapes.small,
                                    border = BorderStroke(1.dp, BorderSubtle.copy(alpha = 0.55f)),
                                ) {
                                    Text(
                                        text = "${safeIndex + 1} / ${featuredPool.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                                Surface(
                                    onClick = {
                                        rememberHomeFocus("hero_next_button")
                                        updateHeroIndex((safeIndex + 1) % featuredPool.size)
                                    },
                                    color = ObsidianBlack.copy(alpha = 0.82f),
                                    border = BorderStroke(1.dp, themeSpec.secondary.copy(alpha = 0.65f)),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .rememberPageFocus("hero_next_button", activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                        .tvFocusHighlight(CircleShape, borderColor = themeSpec.secondary)
                                        .testTag("hero_next_button"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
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
                }

                @Composable
                fun HeroActionButtons() {
                    Row(
                        modifier = if (isCompactWidth) Modifier.fillMaxWidth() else Modifier,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AquaButton(
                            onClick = {
                                rememberHomeFocus("hero_watch_button")
                                onPlayNow(hero)
                            },
                            style = AquaStyle.CORAL,
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(
                                horizontal = if (isCompactWidth) 14.dp else 20.dp,
                                vertical = 8.dp,
                            ),
                            modifier = Modifier
                                .then(if (isCompactWidth) Modifier.weight(1f) else Modifier)
                                .height(buttonHeight)
                                .rememberPageFocus("hero_watch_button", activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                .testTag("hero_watch_button"),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = strings.watchNow,
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        AquaButton(
                            onClick = {
                                rememberHomeFocus("hero_info_button")
                                onSelectMedia(hero.id)
                            },
                            style = AquaStyle.OCEAN,
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = if (isCompactWidth) 12.dp else 16.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(buttonHeight)
                                .rememberPageFocus("hero_info_button", activeRestoreKey, restoreFocusRequester, rememberHomeFocus)
                                .testTag("hero_info_button"),
                        ) {
                            Icon(Icons.Default.Info, contentDescription = strings.moreInfoLabel, tint = Color.White, modifier = Modifier.size(19.dp))
                        }
                    }
                }

                @Composable
                fun HeroPosterArt(widthDp: androidx.compose.ui.unit.Dp, heightDp: androidx.compose.ui.unit.Dp) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = ObsidianBlack,
                        border = BorderStroke(1.8.dp, themeSpec.secondary.copy(alpha = 0.85f)),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .width(widthDp)
                            .height(heightDp)
                            .testTag("hero_clear_poster"),
                    ) {
                        if (clearPosterUrl.isNotBlank()) {
                            val homeCtx = LocalContext.current
                            val memCfg = remember(homeCtx) { com.example.util.DeviceMemoryProfile.of(homeCtx) }
                            val clearReq = remember(clearPosterUrl, memCfg) {
                                ImageRequest.Builder(homeCtx)
                                    .data(clearPosterUrl)
                                    .size(memCfg.posterDecodeWidthPx, memCfg.posterDecodeHeightPx)
                                    .allowRgb565(memCfg.preferRgb565)
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = clearReq,
                                contentDescription = hero.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(ObsidianBlack),
                            )
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(ElevatedSlate),
                            ) {
                                Icon(
                                    imageVector = if (hero.type == MediaType.SERIES) Icons.Default.Tv else Icons.Default.Movie,
                                    contentDescription = hero.title,
                                    tint = themeSpec.secondary,
                                    modifier = Modifier.size(40.dp),
                                )
                            }
                        }
                    }
                }

                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    border = BorderStroke(1.4.dp, themeSpec.primary.copy(alpha = 0.65f)),
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalGutter, vertical = 6.dp)
                        .testTag("home_featured_hero_card"),
                ) {
                    when (heroStyle) {
                        ThemeHeroStyle.FULL_BLEED_BANNER -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 270.dp),
                            ) {
                                if (ambientBackdropUrl.isNotBlank()) {
                                    val homeCtx = LocalContext.current
                                    val memCfg = remember(homeCtx) { com.example.util.DeviceMemoryProfile.of(homeCtx) }
                                    val bgReq = remember(ambientBackdropUrl, memCfg) {
                                        ImageRequest.Builder(homeCtx)
                                            .data(ambientBackdropUrl)
                                            .size(memCfg.heroDecodeWidthPx, memCfg.heroDecodeHeightPx)
                                            .allowRgb565(memCfg.preferRgb565)
                                            .crossfade(false)
                                            .build()
                                    }
                                    AsyncImage(
                                        model = bgReq,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        alpha = 0.48f,
                                        modifier = Modifier.matchParentSize(),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    ObsidianBlack.copy(alpha = 0.42f),
                                                    MidnightSurface.copy(alpha = 0.72f),
                                                    ObsidianBlack.copy(alpha = 0.96f),
                                                )
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        HeroBadgeRow(modifier = Modifier.weight(1f))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        HeroPagerControls()
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        HeroPosterArt(
                                            widthDp = if (isCompactWidth) 96.dp else 118.dp,
                                            heightDp = if (isCompactWidth) 142.dp else 172.dp,
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = hero.title,
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = heroSynopsis,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            HeroActionButtons()
                                        }
                                    }
                                }
                            }
                        }

                        ThemeHeroStyle.EDITORIAL_MAGAZINE -> {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    themeSpec.primary.copy(alpha = 0.28f),
                                                    themeSpec.secondary.copy(alpha = 0.14f),
                                                )
                                            )
                                        )
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    HeroBadgeRow(modifier = Modifier.weight(1f))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    HeroPagerControls()
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = hero.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = heroSynopsis,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        HeroActionButtons()
                                    }
                                    HeroPosterArt(
                                        widthDp = if (isCompactWidth) 108.dp else 142.dp,
                                        heightDp = if (isCompactWidth) 158.dp else 208.dp,
                                    )
                                }
                            }
                        }

                        ThemeHeroStyle.COMPACT_GRID_HEADER -> {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (ambientBackdropUrl.isNotBlank()) {
                                    val homeCtx = LocalContext.current
                                    val memCfg = remember(homeCtx) { com.example.util.DeviceMemoryProfile.of(homeCtx) }
                                    val bgReq = remember(ambientBackdropUrl, memCfg) {
                                        ImageRequest.Builder(homeCtx)
                                            .data(ambientBackdropUrl)
                                            .size(memCfg.heroDecodeWidthPx, memCfg.heroDecodeHeightPx)
                                            .allowRgb565(memCfg.preferRgb565)
                                            .crossfade(false)
                                            .build()
                                    }
                                    AsyncImage(
                                        model = bgReq,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        alpha = 0.14f,
                                        modifier = Modifier.matchParentSize(),
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    HeroPosterArt(
                                        widthDp = if (isCompactWidth) 88.dp else 104.dp,
                                        heightDp = if (isCompactWidth) 130.dp else 152.dp,
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            HeroBadgeRow(modifier = Modifier.weight(1f))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            HeroPagerControls()
                                        }
                                        Text(
                                            text = hero.title,
                                            style = MaterialTheme.typography.titleMedium,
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
                                        HeroActionButtons()
                                    }
                                }
                            }
                        }

                        ThemeHeroStyle.SPLIT_POSTER_CARD -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 246.dp),
                            ) {
                                if (ambientBackdropUrl.isNotBlank()) {
                                    val homeCtx = LocalContext.current
                                    val memCfg = remember(homeCtx) { com.example.util.DeviceMemoryProfile.of(homeCtx) }
                                    val bgReq = remember(ambientBackdropUrl, memCfg) {
                                        ImageRequest.Builder(homeCtx)
                                            .data(ambientBackdropUrl)
                                            .size(memCfg.heroDecodeWidthPx, memCfg.heroDecodeHeightPx)
                                            .allowRgb565(memCfg.preferRgb565)
                                            .crossfade(false)
                                            .build()
                                    }
                                    AsyncImage(
                                        model = bgReq,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        alpha = 0.16f,
                                        modifier = Modifier.matchParentSize(),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    themeSpec.brandGlowTop.copy(alpha = 0.16f),
                                                    MidnightSurface.copy(alpha = 0.74f),
                                                    ObsidianBlack.copy(alpha = 0.90f),
                                                )
                                            )
                                        )
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    HeroPosterArt(
                                        widthDp = if (isCompactWidth) 110.dp else 150.dp,
                                        heightDp = if (isCompactWidth) 164.dp else 222.dp,
                                    )
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 218.dp),
                                        verticalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top,
                                        ) {
                                            HeroBadgeRow(modifier = Modifier.weight(1f))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            HeroPagerControls()
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = hero.title,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = heroSynopsis,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                maxLines = 4,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        HeroActionButtons()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Last Watched ("آخر ما تم مشاهدته")
        if (watchHistory.isNotEmpty() && homeVisibility.showContinueWatching) {
            item(key = "continue_header") {
                SectionHeader(title = strings.continueWatching)
            }
            item(key = "continue_row") {
                LazyRow(
                    state = continueRowState,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = horizontalGutter, vertical = 4.dp),
                ) {
                    itemsIndexed(watchHistory.take(12), key = { idx, h -> "hist_${h.profileId}_${h.mediaId}_$idx" }) { _, h ->
                        val progress = if (h.durationMs > 0L) (h.positionMs.toFloat() / h.durationMs).coerceIn(0f, 1f) else 0f
                        var isHistoryFocused by remember { mutableStateOf(false) }
                        val histKey = "hist_${h.mediaId}"
                        Card(
                            modifier = Modifier
                                .width(if (isCompactWidth) 176.dp else 210.dp)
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
                                        .height(124.dp)
                                        .background(ObsidianBlack),
                                ) {
                                    val histCtx = LocalContext.current
                                    val memCfg = remember(histCtx) { com.example.util.DeviceMemoryProfile.of(histCtx) }
                                    val histReq = remember(h.posterUrl, memCfg) {
                                        ImageRequest.Builder(histCtx)
                                            .data(h.posterUrl)
                                            .size(memCfg.posterDecodeWidthPx, memCfg.posterDecodeHeightPx)
                                            .allowRgb565(memCfg.preferRgb565)
                                            .crossfade(false)
                                            .build()
                                    }
                                    AsyncImage(
                                        model = histReq,
                                        contentDescription = h.title,
                                        contentScale = ContentScale.Fit,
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
        if (pickedMovies.isNotEmpty() && homeVisibility.showPickedMovies) {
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
                    contentPadding = PaddingValues(horizontal = horizontalGutter, vertical = 4.dp),
                ) {
                    itemsIndexed(pickedMovies, key = { idx, pick -> "picked_m_${pick.id}_$idx" }) { _, pick ->
                        val cardKey = "picked_m_${pick.id}"
                        MediaPosterCard(
                            item = pick,
                            isFavorite = pick.id in favoriteIds,
                            isWatched = pick.id in watchedIds,
                            cardWidth = adaptivePosterWidth,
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
        if (pickedSeries.isNotEmpty() && homeVisibility.showPickedSeries) {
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
                    contentPadding = PaddingValues(horizontal = horizontalGutter, vertical = 4.dp),
                ) {
                    itemsIndexed(pickedSeries, key = { idx, pick -> "picked_s_${pick.id}_$idx" }) { _, pick ->
                        val cardKey = "picked_s_${pick.id}"
                        MediaPosterCard(
                            item = pick,
                            isFavorite = pick.id in favoriteIds,
                            isWatched = pick.id in watchedIds,
                            cardWidth = adaptivePosterWidth,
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
        if (favoriteItems.isNotEmpty() && homeVisibility.showFavorites) {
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
                    contentPadding = PaddingValues(horizontal = horizontalGutter, vertical = 4.dp),
                ) {
                    itemsIndexed(favoriteItems, key = { idx, fav -> "home_fav_${fav.id}_$idx" }) { _, fav ->
                        val cardKey = "home_fav_${fav.id}"
                        MediaPosterCard(
                            item = fav,
                            isFavorite = true,
                            isWatched = fav.id in watchedIds,
                            cardWidth = adaptivePosterWidth,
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

    selectedBroadcastEvent?.let { event ->
        val matchedChannels = remember(event.id, catalog, strings.isArabic) {
            WorldSportsService.findBroadcastChannelsForEvent(
                event = event,
                catalog = catalog,
                isArabic = strings.isArabic,
            )
        }
        SportsEventBroadcastersDialog(
            strings = strings,
            event = event,
            matchedChannels = matchedChannels,
            onWatchChannel = { ch ->
                selectedBroadcastEvent = null
                onPlayNow(ch)
            },
            onOpenAllSportsChannels = {
                selectedBroadcastEvent = null
                onSeeAllLive()
            },
            onDismiss = { selectedBroadcastEvent = null },
        )
    }
}

@Composable
private fun SportsEventBroadcastersDialog(
    strings: PlexoStrings,
    event: WorldSportsEvent,
    matchedChannels: List<MediaItem>,
    onWatchChannel: (MediaItem) -> Unit,
    onOpenAllSportsChannels: () -> Unit,
    onDismiss: () -> Unit,
) {
    val firstActionFocusRequester = remember { FocusRequester() }
    LaunchedEffect(event.id) {
        delay(60L)
        runCatching { firstActionFocusRequester.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = MidnightSurface,
            border = BorderStroke(1.5.dp, LiveEmerald.copy(alpha = 0.72f)),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .heightIn(max = 660.dp)
                .testTag("sports_event_broadcasters_dialog"),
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (event.homeTeamName.isNotBlank() && event.awayTeamName.isNotBlank()) {
                        TeamLogoBadge(
                            logoUrl = event.homeTeamLogo,
                            teamName = event.homeTeamName,
                            lookupName = event.homeTeamNameEn,
                            size = 38.dp,
                            sportSlug = event.sportSlug,
                            teamId = event.homeTeamId,
                        )
                        TeamLogoBadge(
                            logoUrl = event.awayTeamLogo,
                            teamName = event.awayTeamName,
                            lookupName = event.awayTeamNameEn,
                            size = 38.dp,
                            sportSlug = event.sportSlug,
                            teamId = event.awayTeamId,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.LiveTv,
                            contentDescription = null,
                            tint = LiveEmerald,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.sportsBroadcastDialogTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = LiveEmerald,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val infoLine = listOfNotNull(
                            event.leagueName.takeIf { it.isNotBlank() },
                            event.statusBadge.takeIf { it.isNotBlank() },
                        ).joinToString(" • ")
                        if (infoLine.isNotBlank()) {
                            Text(
                                text = infoLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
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
                            .tvFocusHighlight(CircleShape)
                            .testTag("broadcast_dialog_close_button"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = strings.backLabel, tint = TextPrimary)
                    }
                }

                if (event.broadcastNetworks.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.sportsKnownBroadcastersLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = RoyalGold,
                            fontWeight = FontWeight.Bold,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            event.broadcastNetworks.take(8).forEach { network ->
                                Surface(
                                    color = ElevatedSlate,
                                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = network,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = strings.sportsServerChannelsReadyLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricSky,
                    fontWeight = FontWeight.Bold,
                )

                if (matchedChannels.isEmpty()) {
                    Text(
                        text = strings.sportsNoMatchedChannelsMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Button(
                        onClick = onOpenAllSportsChannels,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LiveEmerald,
                            contentColor = ObsidianBlack,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .focusRequester(firstActionFocusRequester)
                            .tvFocusHighlight(RoundedCornerShape(12.dp), borderColor = RoyalGold)
                            .testTag("broadcast_open_all_sports_btn"),
                    ) {
                        Text(strings.sportsOpenAllSportsChannels, fontWeight = FontWeight.ExtraBold)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .testTag("broadcast_matched_channels_list"),
                    ) {
                        itemsIndexed(matchedChannels, key = { idx, ch -> "bc_${ch.id}_$idx" }) { idx, ch ->
                            Surface(
                                onClick = { onWatchChannel(ch) },
                                color = ElevatedSlate,
                                border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .let { mod -> if (idx == 0) mod.focusRequester(firstActionFocusRequester) else mod }
                                    .tvFocusHighlight(RoundedCornerShape(14.dp), borderColor = RoyalGold)
                                    .testTag("broadcast_channel_item_${ch.id}"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Surface(
                                        color = ObsidianBlack.copy(alpha = 0.7f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            if (ch.posterUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = ch.posterUrl,
                                                    contentDescription = ch.title,
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(4.dp),
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.LiveTv,
                                                    contentDescription = ch.title,
                                                    tint = LiveEmerald,
                                                    modifier = Modifier.size(22.dp),
                                                )
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ch.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val chSub = listOfNotNull(
                                            ch.categoryName.takeIf { it.isNotBlank() },
                                            ch.qualityLabel.takeIf { it.isNotBlank() },
                                        ).joinToString(" • ")
                                        if (chSub.isNotBlank()) {
                                            Text(
                                                text = chSub,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Surface(
                                        color = LiveEmerald,
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Text(
                                            text = strings.sportsWatchChannelNow,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ObsidianBlack,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenAllSportsChannels,
                        border = BorderStroke(1.dp, ElectricSky.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                            .testTag("broadcast_open_all_sports_secondary_btn"),
                    ) {
                        Text(strings.sportsOpenAllSportsChannels, color = ElectricSky, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamLogoBadge(
    logoUrl: String,
    size: androidx.compose.ui.unit.Dp,
    teamName: String = "",
    lookupName: String = "",
    sportSlug: String = "soccer",
    teamId: String = "",
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val effectiveLookup = lookupName.ifBlank { teamName }
    val staticFallback = remember(effectiveLookup, teamName, sportSlug, teamId) {
        com.example.data.network.WorldSportsService.resolveTeamCrest(effectiveLookup, sportSlug, teamId)
            .ifBlank { com.example.data.network.WorldSportsService.resolveTeamCrest(teamName, sportSlug, teamId) }
    }
    var asyncFallback by remember(effectiveLookup, sportSlug, teamId) { mutableStateOf("") }
    var candidateIdx by remember(logoUrl, staticFallback, asyncFallback) { mutableIntStateOf(0) }

    val candidates = remember(logoUrl, staticFallback, asyncFallback) {
        listOf(logoUrl, staticFallback, asyncFallback)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }
    val activeUrl = candidates.getOrNull(candidateIdx).orEmpty()

    LaunchedEffect(logoUrl, staticFallback, candidateIdx, candidates.size, effectiveLookup, sportSlug, teamId) {
        val exhaustedStatic = activeUrl.isBlank() || candidateIdx >= candidates.size
        if (exhaustedStatic && asyncFallback.isBlank() && effectiveLookup.isNotBlank()) {
            val fetched = com.example.data.network.WorldSportsService.resolveOrFetchTeamCrest(effectiveLookup, sportSlug, teamId)
            if (fetched.isNotBlank()) {
                asyncFallback = fetched
            }
        }
    }

    Surface(
        color = Color.White.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
        shape = CircleShape,
        modifier = modifier.size(size),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (activeUrl.isNotBlank()) {
                val request = remember(activeUrl, context) {
                    ImageRequest.Builder(context)
                        .data(activeUrl)
                        .addHeader("User-Agent", "Plexo-Android/1.4")
                        .size(128, 128)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = teamName.ifBlank { null },
                    contentScale = ContentScale.Fit,
                    onError = {
                        if (candidateIdx < candidates.size) {
                            candidateIdx += 1
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp),
                )
            } else if (teamName.isNotBlank()) {
                val initial = teamName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "⚽"
                Text(
                    text = initial,
                    style = MaterialTheme.typography.labelLarge,
                    color = ObsidianBlack,
                    fontWeight = FontWeight.ExtraBold,
                )
            } else {
                Icon(
                    imageVector = Icons.Default.SportsSoccer,
                    contentDescription = null,
                    tint = ObsidianBlack,
                    modifier = Modifier.size(size * 0.62f),
                )
            }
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
    val followFocusRequester = remember { FocusRequester() }
    LaunchedEffect(details.team.teamId) {
        delay(60L)
        runCatching { followFocusRequester.requestFocus() }
    }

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
                    TeamLogoBadge(
                        logoUrl = details.team.logoUrl,
                        teamName = details.team.displayName(strings.isArabic),
                        lookupName = details.team.teamName,
                        size = 54.dp,
                        sportSlug = details.team.sportSlug,
                        teamId = details.team.teamId,
                    )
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
                            .tvFocusHighlight(CircleShape)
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
                        .focusRequester(followFocusRequester)
                        .tvFocusHighlight(RoundedCornerShape(12.dp))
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
                                .tvFocusHighlight(RoundedCornerShape(12.dp))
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
                                        TeamScheduleRow(item = item, sportSlug = details.team.sportSlug)
                                    }
                                }
                            }

                            else -> {
                                if (details.recentResults.isEmpty()) {
                                    Text(strings.teamNoResults, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                } else {
                                    details.recentResults.forEach { item ->
                                        TeamScheduleRow(item = item, sportSlug = details.team.sportSlug)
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
private fun TeamScheduleRow(
    item: TeamScheduleItem,
    sportSlug: String = "",
) {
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
                    TeamLogoBadge(
                        logoUrl = item.homeTeamLogo,
                        teamName = item.homeTeamName.ifBlank { item.title },
                        size = 26.dp,
                        sportSlug = sportSlug,
                    )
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
                    TeamLogoBadge(
                        logoUrl = item.awayTeamLogo,
                        teamName = item.awayTeamName,
                        size = 26.dp,
                        sportSlug = sportSlug,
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
