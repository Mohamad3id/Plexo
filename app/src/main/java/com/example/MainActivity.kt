package com.example

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.MediaType
import com.example.model.PicturePreset
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.ParentalPinDialog
import com.example.ui.components.PersonFilmographySheet
import com.example.ui.components.PlexoTopBar
import com.example.ui.components.ProfileManagerSheet
import com.example.ui.components.QrPairingSheet
import com.example.ui.components.QrSheetTab
import com.example.ui.components.rememberIsTvDevice
import com.example.ui.components.tvFocusHighlight
import com.example.ui.screens.AppSettingsScreen
import com.example.ui.screens.CatalogGridScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveTvScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MediaDetailScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SmartSearchScreen
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlexoCrimson
import com.example.ui.theme.PlexoTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.PlexoViewModel

enum class PlexoTab(val icon: ImageVector, val testTag: String) {
    HOME(Icons.Default.Home, "nav_home"),
    LIVE(Icons.Default.LiveTv, "nav_live"),
    MOVIES(Icons.Default.Movie, "nav_movies"),
    SERIES(Icons.Default.Tv, "nav_series"),
    FAVORITES(Icons.Default.Favorite, "nav_favorites"),
}

class MainActivity : ComponentActivity() {
    private var incomingSyncLink by mutableStateOf<String?>(null)
    private var isInPipMode by mutableStateOf(false)
    private var isPlayerActiveFlag by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        extractSyncUri(intent)?.let { incomingSyncLink = it }
        setContent {
            PlexoTheme {
                PlexoRootApp(
                    incomingSyncUri = incomingSyncLink,
                    onConsumeSyncUri = { incomingSyncLink = null },
                    isInPipMode = isInPipMode,
                    onPlayerActiveChanged = { active -> isPlayerActiveFlag = active },
                    onEnterPipRequest = { enterPipSafely() },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSyncUri(intent)?.let { incomingSyncLink = it }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isPlayerActiveFlag && !isInPipMode) {
            enterPipSafely()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
    }

    private fun enterPipSafely() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            }
        }
    }

    private fun extractSyncUri(intent: Intent?): String? {
        val data = intent?.data ?: return null
        return if (data.scheme == "plexo" && data.host == "sync") data.toString() else null
    }
}

@Composable
fun PlexoRootApp(
    viewModel: PlexoViewModel = viewModel(),
    incomingSyncUri: String? = null,
    onConsumeSyncUri: () -> Unit = {},
    isInPipMode: Boolean = false,
    onPlayerActiveChanged: (Boolean) -> Unit = {},
    onEnterPipRequest: () -> Unit = {},
) {
    val context = LocalContext.current
    val isTvDevice = rememberIsTvDevice()
    val strings by viewModel.strings.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val activeServerId by viewModel.activeServerId.collectAsStateWithLifecycle()
    val savedServers by viewModel.savedServers.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val fullCatalog by viewModel.catalog.collectAsStateWithLifecycle()
    val visibleCatalog by viewModel.visibleCatalog.collectAsStateWithLifecycle()
    val pickedForYou by viewModel.pickedForYou.collectAsStateWithLifecycle()
    val categoryConfigs by viewModel.categoryConfigs.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val watchlists by viewModel.watchlists.collectAsStateWithLifecycle()
    val watchlistItems by viewModel.watchlistItems.collectAsStateWithLifecycle()
    val watchHistory by viewModel.watchHistory.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val isConnecting by viewModel.isConnecting.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val isRefreshingCatalog by viewModel.isRefreshingCatalog.collectAsStateWithLifecycle()
    val refreshMessage by viewModel.refreshMessage.collectAsStateWithLifecycle()
    val qrPairingState by viewModel.qrPairingState.collectAsStateWithLifecycle()

    val parentalPin by viewModel.parentalPin.collectAsStateWithLifecycle()
    val lockedCategories by viewModel.lockedCategories.collectAsStateWithLifecycle()
    val unlockedCategories by viewModel.unlockedCategoriesSession.collectAsStateWithLifecycle()
    val subtitleStyle by viewModel.subtitleStyle.collectAsStateWithLifecycle()
    val epgReminderIds by viewModel.epgReminderIds.collectAsStateWithLifecycle()
    val channelEpgMap by viewModel.channelEpgMap.collectAsStateWithLifecycle()
    val serverSpeedReport by viewModel.serverSpeedReport.collectAsStateWithLifecycle()

    val activePlayback by viewModel.activePlayback.collectAsStateWithLifecycle()
    val detailItem by viewModel.selectedDetailItem.collectAsStateWithLifecycle()
    val localizedDetail by viewModel.localizedDetail.collectAsStateWithLifecycle()
    val serverVersions by viewModel.serverVersions.collectAsStateWithLifecycle()
    val episodes by viewModel.episodes.collectAsStateWithLifecycle()
    val similarItems by viewModel.similarItems.collectAsStateWithLifecycle()
    val selectedPerson by viewModel.selectedPerson.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(PlexoTab.HOME) }
    var showSearchScreen by remember { mutableStateOf(false) }
    var showDetailScreen by remember { mutableStateOf(false) }
    var showSettingsScreen by remember { mutableStateOf(false) }
    var showDownloadsScreen by remember { mutableStateOf(false) }
    var showProfileDetailsScreen by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showQrPairingSheet by remember { mutableStateOf(false) }
    var qrInitialTab by remember { mutableStateOf(QrSheetTab.PAIR_SHOW) }
    var pendingUnlockCategory by remember { mutableStateOf<String?>(null) }
    var pendingSwitchProfileId by remember { mutableStateOf<Long?>(null) }
    var pinDialogError by remember { mutableStateOf<String?>(null) }

    val unlockedVisibleCatalog = remember(visibleCatalog, lockedCategories, unlockedCategories) {
        if (lockedCategories.isEmpty()) {
            visibleCatalog
        } else {
            visibleCatalog.filter { item ->
                val cat = item.categoryName.trim()
                cat !in lockedCategories || cat in unlockedCategories
            }
        }
    }

    LaunchedEffect(activePlayback != null) {
        onPlayerActiveChanged(activePlayback != null)
    }

    LaunchedEffect(activePlayback?.mediaId, activePlayback?.isLive) {
        val current = activePlayback
        if (current != null && current.isLive) {
            val activeChannel = visibleCatalog.firstOrNull { it.id == current.mediaId }
            if (activeChannel != null) {
                viewModel.loadEpgForChannels(listOf(activeChannel))
            }
        }
    }

    LaunchedEffect(incomingSyncUri) {
        if (!incomingSyncUri.isNullOrBlank()) {
            viewModel.importQrPayload(incomingSyncUri) {
                currentTab = PlexoTab.HOME
                showQrPairingSheet = false
            }
            onConsumeSyncUri()
        }
    }

    val openQrModal: (QrSheetTab) -> Unit = { targetTab ->
        qrInitialTab = targetTab
        when (targetTab) {
            QrSheetTab.PAIR_SHOW -> if (activeServerId != null) viewModel.startQrPairing()
            QrSheetTab.SHARE_APP -> viewModel.startAppShareQr()
            QrSheetTab.PAIR_SCAN -> Unit
        }
        showQrPairingSheet = true
    }

    val layoutDirection = if (strings.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    val performLogout: () -> Unit = {
        showSearchScreen = false
        showDetailScreen = false
        showSettingsScreen = false
        showDownloadsScreen = false
        showProfileDetailsScreen = false
        showQrPairingSheet = false
        viewModel.switchServerLogout()
    }

    val performExitApp: () -> Unit = {
        viewModel.closePlayer()
        viewModel.stopQrPairing()
        (context as? Activity)?.finishAndRemoveTask()
    }

    val canEnterPip = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !isTvDevice

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        if (activePlayback != null) {
            val preset = PicturePreset.entries.firstOrNull {
                it.name == activeProfile?.picturePreset
            } ?: PicturePreset.ULTRA_SHARP_LIVE
            val liveChannels = remember(unlockedVisibleCatalog) {
                unlockedVisibleCatalog.filter { it.type == MediaType.LIVE }
            }
            PlayerScreen(
                strings = strings,
                config = activePlayback!!,
                initialPreset = preset,
                initialSpeed = activeProfile?.defaultPlaybackSpeed ?: 1.0f,
                liveChannels = liveChannels,
                epgMap = channelEpgMap,
                subtitleStyle = subtitleStyle,
                isInPipMode = isInPipMode,
                canEnterPip = canEnterPip,
                onEnterPip = onEnterPipRequest,
                onUpdateSubtitleStyle = viewModel::updateSubtitleStyle,
                onSelectLiveChannel = { ch -> viewModel.startPlayback(ch) },
                onPreviousChannel = { viewModel.switchLiveChannel(-1) },
                onNextChannel = { viewModel.switchLiveChannel(+1) },
                onSaveProgress = viewModel::savePlaybackProgress,
                onPlayNextEpisode = viewModel::playNextEpisodeFromPlayer,
                onPersistPreferences = { p, sp, q ->
                    viewModel.updateProfilePlayerPrefs(preset = p, speed = sp, quality = q)
                },
                onRefreshServer = { viewModel.refreshServerCatalog() },
                onClose = { viewModel.closePlayer() },
            )
        } else if (activeServerId == null) {
            Scaffold(containerColor = ObsidianBlack) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    LoginScreen(
                        strings = strings,
                        appLanguage = appLanguage,
                        savedServers = savedServers,
                        isConnecting = isConnecting,
                        authError = authError,
                        onConnect = { method, name, url, user, pass, code, m3u, uri ->
                            viewModel.connectServer(method, name, url, user, pass, code, m3u, uri) {
                                currentTab = PlexoTab.HOME
                            }
                        },
                        onConnectDemo = {
                            viewModel.connectDemo {
                                currentTab = PlexoTab.HOME
                            }
                        },
                        onOpenQrPairing = { openQrModal(QrSheetTab.PAIR_SCAN) },
                        onUseSavedServer = { sid ->
                            viewModel.useSavedServer(sid) {
                                currentTab = PlexoTab.HOME
                            }
                        },
                        onToggleLanguage = viewModel::setAppLanguage,
                        onClearError = viewModel::clearAuthError,
                    )
                }
            }
        } else if (showDetailScreen && detailItem != null) {
            Scaffold(containerColor = ObsidianBlack) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    MediaDetailScreen(
                        strings = strings,
                        item = detailItem!!,
                        localized = localizedDetail,
                        versions = serverVersions,
                        episodes = episodes,
                        similarItems = similarItems,
                        watchlists = watchlists,
                        watchHistory = watchHistory,
                        isFavorite = detailItem!!.id in favoriteIds,
                        favoriteIds = favoriteIds,
                        onBack = { showDetailScreen = false },
                        onPlayMedia = { media, urlOverride, sub ->
                            viewModel.startPlayback(media, overrideStreamUrl = urlOverride, overrideSubtitle = sub)
                        },
                        onPlayEpisode = { media, ep, nextEp ->
                            viewModel.startPlayback(media, episodeItem = ep, nextEpisode = nextEp)
                        },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onDownload = viewModel::startOfflineDownload,
                        onAddToWatchlist = viewModel::addToWatchlist,
                        onCreateWatchlistAndAdd = viewModel::createWatchlistAndAdd,
                        onSelectPerson = viewModel::openPersonCredits,
                        onSelectSimilar = { id ->
                            viewModel.openMediaDetail(id)
                        },
                    )
                }
            }
        } else if (showSettingsScreen) {
            Scaffold(containerColor = ObsidianBlack) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    AppSettingsScreen(
                        strings = strings,
                        appLanguage = appLanguage,
                        activeProfile = activeProfile,
                        profiles = profiles,
                        fullCatalog = fullCatalog,
                        categoryConfigs = categoryConfigs,
                        notificationsEnabled = notificationsEnabled,
                        isRefreshingCatalog = isRefreshingCatalog,
                        refreshMessage = refreshMessage,
                        serverSpeedReport = serverSpeedReport,
                        parentalPin = parentalPin,
                        lockedCategories = lockedCategories,
                        onBack = { showSettingsScreen = false },
                        onOpenProfileSwitcher = { showProfileSheet = true },
                        onOpenProfileDetails = {
                            showSettingsScreen = false
                            showProfileDetailsScreen = true
                        },
                        onOpenDownloads = {
                            showSettingsScreen = false
                            showDownloadsScreen = true
                        },
                        onOpenQrPairing = { openQrModal(QrSheetTab.PAIR_SHOW) },
                        onOpenShareAppQr = { openQrModal(QrSheetTab.SHARE_APP) },
                        onSaveCategoryConfigs = viewModel::saveCategoryConfigs,
                        onResetCategoryConfigs = viewModel::resetCategoryConfigs,
                        onSetLanguage = viewModel::setAppLanguage,
                        onToggleNotifications = viewModel::setNotificationsEnabled,
                        onCheckNewReleases = viewModel::triggerReleaseCheckNotification,
                        onRefreshServerCatalog = viewModel::refreshServerCatalog,
                        onTestServerSpeed = viewModel::testActiveServerSpeed,
                        onSetParentalPin = viewModel::setParentalPin,
                        onClearParentalPin = viewModel::clearParentalPin,
                        onToggleCategoryLock = viewModel::toggleCategoryLock,
                        onUpdatePlayerDefaults = { q, p, sp, sub, aud ->
                            viewModel.updateProfilePlayerPrefs(
                                preset = p,
                                speed = sp,
                                quality = q,
                                subtitleLang = sub,
                                audioLang = aud,
                            )
                        },
                        onClearHistory = viewModel::clearWatchHistory,
                        onLogout = performLogout,
                        onExitApp = performExitApp,
                    )
                }
            }
        } else if (showDownloadsScreen) {
            Scaffold(containerColor = ObsidianBlack) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    DownloadsScreen(
                        strings = strings,
                        downloads = downloads,
                        onPlayOffline = viewModel::playOfflineDownload,
                        onDeleteDownload = viewModel::deleteDownload,
                        onBack = { showDownloadsScreen = false },
                    )
                }
            }
        } else if (showProfileDetailsScreen) {
            Scaffold(containerColor = ObsidianBlack) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    ProfileScreen(
                        strings = strings,
                        appLanguage = appLanguage,
                        activeProfile = activeProfile,
                        profiles = profiles,
                        watchlists = watchlists,
                        watchlistItems = watchlistItems,
                        watchHistory = watchHistory,
                        catalog = unlockedVisibleCatalog,
                        onOpenProfileSwitcher = { showProfileSheet = true },
                        onSelectMedia = { id ->
                            viewModel.openMediaDetail(id)
                            showDetailScreen = true
                        },
                        onResumeHistory = viewModel::playFromHistory,
                        onClearHistory = viewModel::clearWatchHistory,
                        onSetLanguage = viewModel::setAppLanguage,
                        onCheckNewReleases = viewModel::triggerReleaseCheckNotification,
                        onSwitchServer = performLogout,
                        onOpenSettings = {
                            showProfileDetailsScreen = false
                            showSettingsScreen = true
                        },
                        onExitApp = performExitApp,
                        onBack = { showProfileDetailsScreen = false },
                    )
                }
            }
        } else {
            if (showSearchScreen) {
                BackHandler { showSearchScreen = false }
            }

            val unreadCount = notifications.count { !it.isRead }
            val tabLabels = mapOf(
                PlexoTab.HOME to strings.navHome,
                PlexoTab.LIVE to strings.navLive,
                PlexoTab.MOVIES to strings.navMovies,
                PlexoTab.SERIES to strings.navSeries,
                PlexoTab.FAVORITES to strings.navFavorites,
            )

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useSideRail = isTvDevice || maxWidth >= 600.dp

                Scaffold(
                    containerColor = ObsidianBlack,
                    bottomBar = {
                        if (!useSideRail) {
                            NavigationBar(containerColor = MidnightSurface) {
                                PlexoTab.entries.forEach { tab ->
                                    NavigationBarItem(
                                        selected = !showSearchScreen && currentTab == tab,
                                        onClick = {
                                            showSearchScreen = false
                                            currentTab = tab
                                        },
                                        icon = { Icon(tab.icon, contentDescription = tabLabels[tab]) },
                                        label = { Text(tabLabels[tab].orEmpty(), maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = Color.White,
                                            selectedTextColor = TextPrimary,
                                            indicatorColor = PlexoCrimson,
                                            unselectedIconColor = TextSecondary,
                                            unselectedTextColor = TextSecondary,
                                        ),
                                        modifier = Modifier.testTag(tab.testTag),
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .background(ObsidianBlack),
                    ) {
                        if (useSideRail) {
                            NavigationRail(containerColor = MidnightSurface) {
                                PlexoTab.entries.forEach { tab ->
                                    NavigationRailItem(
                                        selected = !showSearchScreen && currentTab == tab,
                                        onClick = {
                                            showSearchScreen = false
                                            currentTab = tab
                                        },
                                        icon = { Icon(tab.icon, contentDescription = tabLabels[tab]) },
                                        label = { Text(tabLabels[tab].orEmpty(), maxLines = 1) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = Color.White,
                                            selectedTextColor = TextPrimary,
                                            indicatorColor = PlexoCrimson,
                                            unselectedIconColor = TextSecondary,
                                            unselectedTextColor = TextSecondary,
                                        ),
                                        modifier = Modifier
                                            .tvFocusHighlight(RoundedCornerShape(14.dp))
                                            .testTag(tab.testTag),
                                    )
                                }
                                NavigationRailItem(
                                    selected = showSearchScreen,
                                    onClick = { showSearchScreen = true },
                                    icon = { Icon(Icons.Default.Search, contentDescription = strings.navSearch) },
                                    label = { Text(strings.navSearch, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = Color.White,
                                        selectedTextColor = TextPrimary,
                                        indicatorColor = PlexoCrimson,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary,
                                    ),
                                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(14.dp)),
                                )
                                NavigationRailItem(
                                    selected = false,
                                    onClick = { openQrModal(QrSheetTab.PAIR_SHOW) },
                                    icon = { Icon(Icons.Default.QrCode2, contentDescription = strings.qrPairingTitle) },
                                    label = { Text("QR", maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary,
                                    ),
                                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(14.dp)),
                                )
                                NavigationRailItem(
                                    selected = false,
                                    onClick = { showSettingsScreen = true },
                                    icon = { Icon(Icons.Default.Settings, contentDescription = strings.appSettingsTitle) },
                                    label = { Text(strings.appSettingsTitle, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary,
                                    ),
                                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(14.dp)),
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            PlexoTopBar(
                                strings = strings,
                                activeProfile = activeProfile,
                                unreadNotifications = unreadCount,
                                onOpenSearch = { showSearchScreen = !showSearchScreen },
                                onOpenQrPairing = { openQrModal(QrSheetTab.PAIR_SHOW) },
                                onOpenNotifications = {
                                    viewModel.markNotificationsRead()
                                    showNotificationsSheet = true
                                },
                                onOpenDownloads = { showDownloadsScreen = true },
                                onOpenProfileSwitcher = { showProfileSheet = true },
                                onOpenSettings = { showSettingsScreen = true },
                            )

                            Box(modifier = Modifier.weight(1f)) {
                                if (showSearchScreen) {
                                    SmartSearchScreen(
                                        strings = strings,
                                        catalog = unlockedVisibleCatalog,
                                        favoriteIds = favoriteIds,
                                        onSelectMedia = { id ->
                                            viewModel.openMediaDetail(id)
                                            showDetailScreen = true
                                        },
                                        onPlayLiveChannel = { ch -> viewModel.startPlayback(ch) },
                                        onSelectPerson = viewModel::openPersonCredits,
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onRecordInterest = viewModel::recordUserInterest,
                                    )
                                } else {
                                    val isKids = activeProfile?.isKidsMode == true
                                    when (currentTab) {
                                        PlexoTab.HOME -> HomeScreen(
                                            strings = strings,
                                            catalog = unlockedVisibleCatalog,
                                            pickedForYou = pickedForYou.filter {
                                                val cat = it.categoryName.trim()
                                                cat !in lockedCategories || cat in unlockedCategories
                                            },
                                            watchHistory = watchHistory,
                                            favoriteIds = favoriteIds,
                                            isKidsMode = isKids,
                                            onSelectMedia = { id ->
                                                viewModel.openMediaDetail(id)
                                                showDetailScreen = true
                                            },
                                            onPlayNow = { media -> viewModel.startPlayback(media) },
                                            onResumeHistory = { entry -> viewModel.playFromHistory(entry) },
                                            onToggleFavorite = viewModel::toggleFavorite,
                                            onSeeAllLive = { currentTab = PlexoTab.LIVE },
                                            onSeeAllMovies = { currentTab = PlexoTab.MOVIES },
                                            onSeeAllSeries = { currentTab = PlexoTab.SERIES },
                                            onOpenFavorites = { currentTab = PlexoTab.FAVORITES },
                                            onOpenQrPairing = { openQrModal(QrSheetTab.PAIR_SHOW) },
                                            onOpenShareAppQr = { openQrModal(QrSheetTab.SHARE_APP) },
                                            onOpenSettings = { showSettingsScreen = true },
                                        )

                                        PlexoTab.LIVE -> LiveTvScreen(
                                            strings = strings,
                                            catalog = visibleCatalog,
                                            categoryConfigs = categoryConfigs,
                                            favoriteIds = favoriteIds,
                                            isKidsMode = isKids,
                                            epgMap = channelEpgMap,
                                            scheduledReminderIds = epgReminderIds,
                                            lockedCategories = lockedCategories,
                                            unlockedCategories = unlockedCategories,
                                            onLoadEpgForChannels = viewModel::loadEpgForChannels,
                                            onToggleReminder = viewModel::toggleEpgReminder,
                                            onRequestUnlockCategory = { cat ->
                                                pinDialogError = null
                                                pendingUnlockCategory = cat
                                            },
                                            onPlayChannel = { ch -> viewModel.startPlayback(ch) },
                                            onToggleFavorite = viewModel::toggleFavorite,
                                        )

                                        PlexoTab.MOVIES -> CatalogGridScreen(
                                            mediaType = MediaType.MOVIE,
                                            strings = strings,
                                            catalog = visibleCatalog,
                                            categoryConfigs = categoryConfigs,
                                            favoriteIds = favoriteIds,
                                            isKidsMode = isKids,
                                            lockedCategories = lockedCategories,
                                            unlockedCategories = unlockedCategories,
                                            onRequestUnlockCategory = { cat ->
                                                pinDialogError = null
                                                pendingUnlockCategory = cat
                                            },
                                            onSelectMedia = { id ->
                                                viewModel.openMediaDetail(id)
                                                showDetailScreen = true
                                            },
                                            onToggleFavorite = viewModel::toggleFavorite,
                                        )

                                        PlexoTab.SERIES -> CatalogGridScreen(
                                            mediaType = MediaType.SERIES,
                                            strings = strings,
                                            catalog = visibleCatalog,
                                            categoryConfigs = categoryConfigs,
                                            favoriteIds = favoriteIds,
                                            isKidsMode = isKids,
                                            lockedCategories = lockedCategories,
                                            unlockedCategories = unlockedCategories,
                                            onRequestUnlockCategory = { cat ->
                                                pinDialogError = null
                                                pendingUnlockCategory = cat
                                            },
                                            onSelectMedia = { id ->
                                                viewModel.openMediaDetail(id)
                                                showDetailScreen = true
                                            },
                                            onToggleFavorite = viewModel::toggleFavorite,
                                        )

                                        PlexoTab.FAVORITES -> FavoritesScreen(
                                            strings = strings,
                                            catalog = unlockedVisibleCatalog,
                                            favoriteIds = favoriteIds,
                                            onSelectMedia = { id ->
                                                viewModel.openMediaDetail(id)
                                                showDetailScreen = true
                                            },
                                            onPlayLiveChannel = { ch -> viewModel.startPlayback(ch) },
                                            onToggleFavorite = viewModel::toggleFavorite,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (selectedPerson != null) {
            PersonFilmographySheet(
                personCredits = selectedPerson!!,
                strings = strings,
                favoriteIds = favoriteIds,
                onDismiss = viewModel::closePersonCredits,
                onSelectMedia = { id ->
                    viewModel.openMediaDetail(id)
                    showDetailScreen = true
                },
                onToggleFavorite = viewModel::toggleFavorite,
            )
        }

        if (showProfileSheet) {
            ProfileManagerSheet(
                strings = strings,
                profiles = profiles,
                activeProfile = activeProfile,
                onSelectProfile = { targetId ->
                    val target = profiles.firstOrNull { it.id == targetId }
                    val leavingKidsWithPin = activeProfile?.isKidsMode == true &&
                        target?.isKidsMode == false &&
                        parentalPin.length == 4
                    if (leavingKidsWithPin) {
                        showProfileSheet = false
                        pinDialogError = null
                        pendingSwitchProfileId = targetId
                    } else {
                        viewModel.selectProfile(targetId)
                    }
                },
                onAddProfile = viewModel::addProfile,
                onDismiss = { showProfileSheet = false },
            )
        }

        if (pendingUnlockCategory != null) {
            val targetCat = pendingUnlockCategory!!
            ParentalPinDialog(
                strings = strings,
                title = strings.enterPinTitle,
                subtitle = targetCat,
                errorMessage = pinDialogError,
                onSubmitPin = { entered ->
                    if (viewModel.unlockCategoryWithPin(targetCat, entered)) {
                        pendingUnlockCategory = null
                        pinDialogError = null
                    } else {
                        pinDialogError = strings.pinMismatchError
                    }
                },
                onDismiss = {
                    pendingUnlockCategory = null
                    pinDialogError = null
                },
            )
        }

        if (pendingSwitchProfileId != null) {
            val targetId = pendingSwitchProfileId!!
            ParentalPinDialog(
                strings = strings,
                title = strings.enterPinTitle,
                subtitle = strings.kidsModeBannerTitle,
                errorMessage = pinDialogError,
                onSubmitPin = { entered ->
                    if (viewModel.verifyParentalPin(entered)) {
                        viewModel.selectProfile(targetId)
                        pendingSwitchProfileId = null
                        pinDialogError = null
                    } else {
                        pinDialogError = strings.pinMismatchError
                    }
                },
                onDismiss = {
                    pendingSwitchProfileId = null
                    pinDialogError = null
                },
            )
        }

        if (showNotificationsSheet) {
            NotificationsSheet(
                strings = strings,
                notifications = notifications,
                onCheckNewReleases = viewModel::triggerReleaseCheckNotification,
                onDismiss = { showNotificationsSheet = false },
            )
        }

        if (showQrPairingSheet) {
            QrPairingSheet(
                strings = strings,
                state = qrPairingState,
                isSignedIn = activeServerId != null,
                initialTab = qrInitialTab,
                onImportPayload = { raw ->
                    viewModel.importQrPayload(raw) {
                        currentTab = PlexoTab.HOME
                        showQrPairingSheet = false
                    }
                },
                onPushToTv = { raw ->
                    viewModel.pushCurrentListsToLan(raw)
                },
                onRefreshQr = { viewModel.startQrPairing() },
                onRefreshShareQr = { viewModel.startAppShareQr() },
                onDismiss = {
                    showQrPairingSheet = false
                    viewModel.stopQrPairing()
                },
            )
        }
    }
}
