package com.example

import android.Manifest
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.ComponentCallbacks2
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import coil.Coil
import coil.size.Precision
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ui.components.AnimatedMoviesBackdrop
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.sync.ControlPanelService
import com.example.update.InAppUpdateState
import com.example.model.AppLanguage
import com.example.model.CatalogQuickFilter
import com.example.model.CatalogSortMode
import com.example.model.CategoryOrderHelper
import com.example.model.MediaType
import com.example.model.PicturePreset
import com.example.model.PlayerEngineMode
import com.example.model.PlexoProfileMode
import com.example.model.RemoteColorAction
import com.example.model.RemoteColorButton
import com.example.ui.components.AquaPalette
import com.example.ui.components.LocalMeasuredResolutions
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.ParentalPinDialog
import com.example.ui.components.PersonFilmographySheet
import com.example.ui.components.PlexoScreensaverOverlay
import com.example.ui.components.PlexoTopBar
import com.example.ui.components.ProfileManagerSheet
import com.example.ui.components.QrPairingSheet
import com.example.ui.components.QrSheetTab
import com.example.ui.components.ScreenCastSheet
import com.example.ui.components.ThemeArtworkBadge
import com.example.ui.components.TopNavTabItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.example.ui.components.rememberIsTvDevice
import com.example.ui.components.tvFocusHighlight
import com.example.ui.screens.AppSettingsScreen
import com.example.ui.screens.CatalogGridScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InternetSpeedScreen
import com.example.ui.screens.LiveTvScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MediaDetailScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SmartSearchScreen
import com.example.ui.screens.WhoIsWatchingScreen
import com.example.ui.state.CatalogCursorState
import com.example.ui.state.FavoritesCursorState
import com.example.ui.state.HomeCursorState
import com.example.ui.state.LiveTvCursorState
import com.example.ui.state.MediaDetailCursorEntry
import com.example.ui.state.SettingsCursorState
import com.example.ui.state.SimpleListCursorState
import com.example.ui.state.SmartSearchCursorState
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.LocalPlexoPalette
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlexoCrimson
import com.example.ui.theme.PlexoTheme
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThemeNavPlacement
import com.example.tv.PlexoTvChannelPublisher
import com.example.viewmodel.PlexoViewModel

enum class PlexoTab(val icon: ImageVector, val testTag: String) {
    HOME(Icons.Default.Home, "nav_home"),
    LIVE(Icons.Default.LiveTv, "nav_live"),
    MOVIES(Icons.Default.Movie, "nav_movies"),
    SERIES(Icons.Default.Tv, "nav_series"),
    FAVORITES(Icons.Default.Favorite, "nav_favorites"),
}

class MainActivity : ComponentActivity() {
    internal enum class ExitAction {
        FINISH_AND_REMOVE_TASK,
        FINISH_AFFINITY,
        FINISH,
    }

    companion object {
        private val coilInitLock = Any()
        @Volatile
        private var isCoilInitialized = false

        internal fun ensureCoilImageLoader(appContext: android.content.Context) {
            if (isCoilInitialized) return
            synchronized(coilInitLock) {
                if (isCoilInitialized) return
                val ctx = appContext.applicationContext ?: appContext
                if (ctx is coil.ImageLoaderFactory) {
                    // PlexoApplication owns the single process-wide ImageLoader & DiskCache.
                    runCatching { Coil.imageLoader(ctx) }
                    isCoilInitialized = true
                    return
                }
                val loader = PlexoApplication.buildSafeImageLoader(ctx)
                runCatching { Coil.setImageLoader(loader) }
                isCoilInitialized = true
            }
        }

        internal fun resolveExitAction(
            isTvDevice: Boolean,
            sdkInt: Int,
            isTaskRoot: Boolean,
        ): ExitAction = if (isTvDevice) {
            // Google TV (launcherx) can fail to reopen an app whose singleTask/root task was
            // wiped via finishAndRemoveTask(); finishAffinity() closes cleanly without desyncing.
            ExitAction.FINISH_AFFINITY
        } else if (isTaskRoot) {
            ExitAction.FINISH_AND_REMOVE_TASK
        } else {
            ExitAction.FINISH_AFFINITY
        }

        internal fun shouldWakeForegroundOnNewIntent(
            action: String?,
            flags: Int,
            hasLauncherCategory: Boolean,
        ): Boolean {
            if (action == Intent.ACTION_MAIN || hasLauncherCategory) return true
            val wakeFlags = Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT or
                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            return (flags and wakeFlags) != 0
        }
    }

    private var incomingSyncLink by mutableStateOf<String?>(null)
    private var incomingMediaDeepLinkId by mutableStateOf<String?>(null)
    private var isInPipMode by mutableStateOf(false)
    private var isPlayerActiveFlag by mutableStateOf(false)
    private var isExplicitlyExiting by mutableStateOf(false)
    private var activeViewModelRef: java.lang.ref.WeakReference<PlexoViewModel>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { enableEdgeToEdge() }
        isExplicitlyExiting = false
        isPlayerActiveFlag = false
        isInPipMode = false
        try {
            ensureCoilImageLoader(applicationContext)
            if (shouldHandleDeepLink(intent)) {
                extractSyncUri(intent)?.let { incomingSyncLink = it }
                extractMediaDeepLinkId(intent)?.let { incomingMediaDeepLinkId = it }
            }
            setContent {
                PlexoRootApp(
                    incomingSyncUri = incomingSyncLink,
                    onConsumeSyncUri = { incomingSyncLink = null },
                    incomingMediaDeepLinkId = incomingMediaDeepLinkId,
                    onConsumeMediaDeepLink = { incomingMediaDeepLinkId = null },
                    isInPipMode = isInPipMode,
                    onPlayerActiveChanged = { active -> isPlayerActiveFlag = active },
                    onExitAppFlag = {
                        isExplicitlyExiting = true
                        isPlayerActiveFlag = false
                        isInPipMode = false
                    },
                    onViewModelReady = { vm -> activeViewModelRef = java.lang.ref.WeakReference(vm) },
                    onEnterPipRequest = { enterPipSafely() },
                )
            }
        } catch (t: Throwable) {
            PlexoApplication.recordCrashReport(this, Thread.currentThread().name, t)
            throw t
        }
    }

    override fun onRestart() {
        super.onRestart()
        isExplicitlyExiting = false
        activeViewModelRef?.get()?.setAppInForeground(true)
    }

    override fun onStart() {
        super.onStart()
        isExplicitlyExiting = false
        activeViewModelRef?.get()?.setAppInForeground(true)
    }

    override fun onResume() {
        super.onResume()
        isExplicitlyExiting = false
        activeViewModelRef?.get()?.setAppInForeground(true)
    }

    override fun onStop() {
        val actuallyInPip = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching { isInPictureInPictureMode }.getOrDefault(false)
        } else {
            false
        }
        if (!actuallyInPip) {
            isInPipMode = false
        }
        runCatching { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
        activeViewModelRef?.get()?.setAppInForeground(false)
        super.onStop()
    }

    override fun onDestroy() {
        val finishing = isFinishing
        isPlayerActiveFlag = false
        isInPipMode = false
        isExplicitlyExiting = false
        if (finishing) {
            runCatching { activeViewModelRef?.get()?.prepareForAppExit() }
        }
        activeViewModelRef = null
        super.onDestroy()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        val aggressive = level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
            level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE
        runCatching {
            val cache = Coil.imageLoader(applicationContext).memoryCache
            if (aggressive) cache?.clear() else cache?.trimMemory(level)
        }
        activeViewModelRef?.get()?.trimMemoryCaches(aggressive = aggressive)
    }

    @Deprecated("Deprecated in Java")
    override fun onLowMemory() {
        super.onLowMemory()
        runCatching { Coil.imageLoader(applicationContext).memoryCache?.clear() }
        activeViewModelRef?.get()?.trimMemoryCaches(aggressive = true)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        isExplicitlyExiting = false
        PlexoApplication.cancelPendingExplicitExit()
        val hasLauncherCategory = intent.hasCategory(Intent.CATEGORY_LAUNCHER) ||
            intent.hasCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        if (shouldWakeForegroundOnNewIntent(intent.action, intent.flags, hasLauncherCategory)) {
            isInPipMode = false
            activeViewModelRef?.get()?.setAppInForeground(true)
        }
        if (shouldHandleDeepLink(intent)) {
            extractSyncUri(intent)?.let { incomingSyncLink = it }
            extractMediaDeepLinkId(intent)?.let { incomingMediaDeepLinkId = it }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isPlayerActiveFlag && !isInPipMode && !isExplicitlyExiting && !isFinishing && !isDestroyed && canUsePip()) {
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

    private fun canUsePip(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return runCatching {
            val uiModeMgr = getSystemService(android.app.UiModeManager::class.java)
            val isTv = uiModeMgr?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
                packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
            if (isTv) return false
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        }.getOrDefault(false)
    }

    private fun enterPipSafely() {
        if (canUsePip() && !isFinishing && !isDestroyed) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            }
        }
    }

    private fun isLaunchedFromHistory(intent: Intent?): Boolean {
        val flags = intent?.flags ?: return false
        return (flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0
    }

    private fun shouldHandleDeepLink(intent: Intent?): Boolean {
        if (intent == null || isLaunchedFromHistory(intent)) return false
        return intent.action == Intent.ACTION_VIEW && intent.data != null
    }

    private fun extractSyncUri(intent: Intent?): String? {
        val data = intent?.data ?: return null
        return if (data.scheme == "plexo" && (data.host == "sync" || data.host == "activate")) data.toString() else null
    }

    private fun extractMediaDeepLinkId(intent: Intent?): String? {
        val data = intent?.data ?: return null
        return PlexoTvChannelPublisher.parseMediaDeepLinkId(data.toString())
    }
}

private tailrec fun android.content.Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is android.content.ContextWrapper -> baseContext?.findHostActivity()
    else -> null
}

@Composable
fun PlexoRootApp(
    viewModel: PlexoViewModel = viewModel(),
    incomingSyncUri: String? = null,
    onConsumeSyncUri: () -> Unit = {},
    incomingMediaDeepLinkId: String? = null,
    onConsumeMediaDeepLink: () -> Unit = {},
    isInPipMode: Boolean = false,
    onPlayerActiveChanged: (Boolean) -> Unit = {},
    onExitAppFlag: () -> Unit = {},
    onViewModelReady: (PlexoViewModel) -> Unit = {},
    onEnterPipRequest: () -> Unit = {},
) {
    LaunchedEffect(viewModel) {
        onViewModelReady(viewModel)
    }
    val context = LocalContext.current
    val isTvDevice = rememberIsTvDevice()
    val strings by viewModel.strings.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val appTheme by viewModel.appTheme.collectAsStateWithLifecycle()
    val seasonalThemeMode by viewModel.seasonalThemeMode.collectAsStateWithLifecycle()
    val activeSeasonalOccasion by viewModel.activeSeasonalOccasion.collectAsStateWithLifecycle()
    val measuredResolutions by viewModel.measuredResolutions.collectAsStateWithLifecycle()
    val isAppStartupReady by viewModel.isAppStartupReady.collectAsStateWithLifecycle()
    val startupProgress by viewModel.startupProgress.collectAsStateWithLifecycle()
    val startupStage by viewModel.startupStage.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val notifMoviesEnabled by viewModel.notifMoviesEnabled.collectAsStateWithLifecycle()
    val notifSeriesEnabled by viewModel.notifSeriesEnabled.collectAsStateWithLifecycle()
    val notifNewMoviesEnabled by viewModel.notifNewMoviesEnabled.collectAsStateWithLifecycle()
    val notifNewEpisodesEnabled by viewModel.notifNewEpisodesEnabled.collectAsStateWithLifecycle()
    val serverUpdateInterval by viewModel.serverUpdateInterval.collectAsStateWithLifecycle()
    val activeServerId by viewModel.activeServerId.collectAsStateWithLifecycle()
    val savedServers by viewModel.savedServers.collectAsStateWithLifecycle()
    val activeServer by viewModel.activeServer.collectAsStateWithLifecycle()
    val playerEngine by viewModel.playerEngine.collectAsStateWithLifecycle()
    val remoteShortcuts by viewModel.remoteShortcuts.collectAsStateWithLifecycle()
    val screensaverEnabled by viewModel.screensaverEnabled.collectAsStateWithLifecycle()
    val screensaverIdleSeconds by viewModel.screensaverIdleSeconds.collectAsStateWithLifecycle()
    val screensaverSlideSeconds by viewModel.screensaverSlideSeconds.collectAsStateWithLifecycle()
    val homeVisibility by viewModel.homeVisibility.collectAsStateWithLifecycle()
    val networkProtectionConfig by viewModel.networkProtectionConfig.collectAsStateWithLifecycle()
    val networkProtectionStatus by viewModel.networkProtectionStatus.collectAsStateWithLifecycle()
    val lastLiveChannelId by viewModel.lastLiveChannelId.collectAsStateWithLifecycle()
    val lastLiveCategory by viewModel.lastLiveCategory.collectAsStateWithLifecycle()
    val lastMovieCategory by viewModel.lastMovieCategory.collectAsStateWithLifecycle()
    val lastSeriesCategory by viewModel.lastSeriesCategory.collectAsStateWithLifecycle()
    val weatherInfo by viewModel.weatherInfo.collectAsStateWithLifecycle()
    val appUpdateInfo by viewModel.appUpdateInfo.collectAsStateWithLifecycle()
    val appUpdateDialogVisible by viewModel.appUpdateDialogVisible.collectAsStateWithLifecycle()
    val isCheckingAppUpdate by viewModel.isCheckingAppUpdate.collectAsStateWithLifecycle()
    val appUpdateStatusMessage by viewModel.appUpdateStatusMessage.collectAsStateWithLifecycle()
    val inAppUpdateState by viewModel.inAppUpdateState.collectAsStateWithLifecycle()
    val isPreparingToCloseForUpdate by viewModel.isPreparingToCloseForUpdate.collectAsStateWithLifecycle()
    val pendingUpdateConfirmIntent by viewModel.pendingUpdateConfirmIntent.collectAsStateWithLifecycle()

    LaunchedEffect(pendingUpdateConfirmIntent) {
        val confirmIntent = pendingUpdateConfirmIntent ?: return@LaunchedEffect
        viewModel.consumePendingUpdateConfirmIntent()
        viewModel.setPreparingToCloseForUpdate(true)
        android.widget.Toast.makeText(context, strings.updateClosingNowMessage, android.widget.Toast.LENGTH_LONG).show()
        kotlinx.coroutines.delay(2_000L)
        val launched = runCatching {
            val activity = context as? Activity
            if (activity != null) {
                activity.startActivity(confirmIntent)
            } else {
                confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(confirmIntent)
            }
        }.isSuccess
        if (!launched) {
            viewModel.setPreparingToCloseForUpdate(false)
            viewModel.launchFileProviderFallbackInstall(context)
        }
    }

    var isActivityInForeground by remember { mutableStateOf(true) }
    var lastCrashReport by remember { mutableStateOf<PlexoApplication.Companion.CrashReport?>(null) }
    LaunchedEffect(Unit) {
        lastCrashReport = withContext(Dispatchers.IO) {
            PlexoApplication.readLastCrashReport(context)
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    isActivityInForeground = true
                    viewModel.setAppInForeground(true)
                }
                Lifecycle.Event.ON_RESUME -> {
                    isActivityInForeground = true
                    viewModel.setAppInForeground(true)
                    viewModel.onResumeCheckInstallPermission(context)
                }
                Lifecycle.Event.ON_STOP -> {
                    isActivityInForeground = false
                    viewModel.setAppInForeground(false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val activeProfileMode by viewModel.activeProfileMode.collectAsStateWithLifecycle()
    val showModeSelector by viewModel.showModeSelector.collectAsStateWithLifecycle()
    val modeEditorTargetProfileId by viewModel.modeEditorTargetProfileId.collectAsStateWithLifecycle()
    val worldSportsEvents by viewModel.worldSportsEvents.collectAsStateWithLifecycle()
    val isLoadingSportsEvents by viewModel.isLoadingSportsEvents.collectAsStateWithLifecycle()
    val sportsEventsError by viewModel.sportsEventsError.collectAsStateWithLifecycle()
    val followedTeams by viewModel.followedTeams.collectAsStateWithLifecycle()
    val selectedTeamDetails by viewModel.selectedTeamDetails.collectAsStateWithLifecycle()
    val fullCatalog by viewModel.catalog.collectAsStateWithLifecycle()
    val visibleCatalog by viewModel.visibleCatalog.collectAsStateWithLifecycle()
    val liveCatalog by viewModel.liveCatalog.collectAsStateWithLifecycle()
    val moviesCatalog by viewModel.moviesCatalog.collectAsStateWithLifecycle()
    val seriesCatalog by viewModel.seriesCatalog.collectAsStateWithLifecycle()
    val pickedForYou by viewModel.pickedForYou.collectAsStateWithLifecycle()
    val pickedMovies by viewModel.pickedMovies.collectAsStateWithLifecycle()
    val pickedSeries by viewModel.pickedSeries.collectAsStateWithLifecycle()
    val latestCatalogShowcase by viewModel.latestCatalogShowcase.collectAsStateWithLifecycle()
    val categoryConfigs by viewModel.categoryConfigs.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val watchedIds by viewModel.watchedMediaIds.collectAsStateWithLifecycle()
    val watchlists by viewModel.watchlists.collectAsStateWithLifecycle()
    val watchlistItems by viewModel.watchlistItems.collectAsStateWithLifecycle()
    val watchHistory by viewModel.watchHistory.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val downloadFailureReasons by viewModel.downloadFailureReasons.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val isConnecting by viewModel.isConnecting.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val isRefreshingCatalog by viewModel.isRefreshingCatalog.collectAsStateWithLifecycle()
    val serverSyncProgress by viewModel.serverSyncProgress.collectAsStateWithLifecycle()
    val refreshMessage by viewModel.refreshMessage.collectAsStateWithLifecycle()
    val qrPairingState by viewModel.qrPairingState.collectAsStateWithLifecycle()
    val deviceMacAddress by viewModel.deviceMacAddress.collectAsStateWithLifecycle()
    val deviceActivationKey by viewModel.deviceActivationKey.collectAsStateWithLifecycle()
    val controlPanelRemoteUrl by viewModel.controlPanelRemoteUrl.collectAsStateWithLifecycle()
    val isPanelActivated by viewModel.isPanelActivated.collectAsStateWithLifecycle()
    val allowManualUserPass by viewModel.allowManualUserPass.collectAsStateWithLifecycle()
    val allowMacInput by viewModel.allowMacInput.collectAsStateWithLifecycle()
    val allowServerUrlInput by viewModel.allowServerUrlInput.collectAsStateWithLifecycle()
    val adminMessages by viewModel.adminMessages.collectAsStateWithLifecycle()
    val activeAdminBannerMessage by viewModel.activeAdminBannerMessage.collectAsStateWithLifecycle()

    val parentalPin by viewModel.parentalPin.collectAsStateWithLifecycle()
    val lockedCategories by viewModel.lockedCategories.collectAsStateWithLifecycle()
    val unlockedCategories by viewModel.unlockedCategoriesSession.collectAsStateWithLifecycle()
    val subtitleStyle by viewModel.subtitleStyle.collectAsStateWithLifecycle()
    val epgReminderIds by viewModel.epgReminderIds.collectAsStateWithLifecycle()
    val channelEpgMap by viewModel.channelEpgMap.collectAsStateWithLifecycle()
    val serverSpeedReport by viewModel.serverSpeedReport.collectAsStateWithLifecycle()

    val activePlayback by viewModel.activePlayback.collectAsStateWithLifecycle()
    val playbackStatusMessage by viewModel.playbackStatusMessage.collectAsStateWithLifecycle()
    val detailItem by viewModel.selectedDetailItem.collectAsStateWithLifecycle()

    LaunchedEffect(playbackStatusMessage) {
        val msg = playbackStatusMessage
        if (!msg.isNullOrBlank()) {
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            viewModel.clearPlaybackStatusMessage()
        }
    }
    val localizedDetail by viewModel.localizedDetail.collectAsStateWithLifecycle()
    val serverVersions by viewModel.serverVersions.collectAsStateWithLifecycle()
    val episodes by viewModel.episodes.collectAsStateWithLifecycle()
    val isLoadingEpisodes by viewModel.isLoadingEpisodes.collectAsStateWithLifecycle()
    val similarItems by viewModel.similarItems.collectAsStateWithLifecycle()
    val selectedPerson by viewModel.selectedPerson.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(PlexoTab.HOME) }
    var showSearchScreen by remember { mutableStateOf(false) }
    var searchInitialType by remember { mutableStateOf<MediaType?>(null) }
    var voiceSearchTriggerNonce by remember { mutableIntStateOf(0) }
    var showDetailScreen by remember { mutableStateOf(false) }
    var showSettingsScreen by remember { mutableStateOf(false) }
    var showDownloadsScreen by remember { mutableStateOf(false) }
    var showProfileDetailsScreen by remember { mutableStateOf(false) }
    var showSpeedTestScreen by remember { mutableStateOf(false) }
    var showScreenCastSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showQrPairingSheet by remember { mutableStateOf(false) }
    var qrInitialTab by remember { mutableStateOf(QrSheetTab.PAIR_SHOW) }
    var pendingUnlockCategory by remember { mutableStateOf<String?>(null) }
    var pendingSwitchProfileId by remember { mutableStateOf<Long?>(null) }
    var pendingEnterFromModeSelector by remember { mutableStateOf(false) }
    var pinDialogError by remember { mutableStateOf<String?>(null) }
    var lastHomeBackPressMs by remember { mutableLongStateOf(0L) }
    var lastInteractionMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isScreensaverActive by remember { mutableStateOf(false) }
    var manualScreensaverPreview by remember { mutableStateOf(false) }

    val homeCursorState = remember { HomeCursorState() }
    val movieCursorState = remember { CatalogCursorState(defaultShowSideCategories = true) }
    val seriesCursorState = remember { CatalogCursorState(defaultShowSideCategories = true) }
    val liveCursorState = remember { LiveTvCursorState() }
    val favoritesCursorState = remember { FavoritesCursorState() }
    val searchCursorState = remember { SmartSearchCursorState() }
    val settingsCursorState = remember { SettingsCursorState() }
    val downloadsCursorState = remember { SimpleListCursorState() }
    val profileCursorState = remember { SimpleListCursorState() }
    val detailCursorMemory = remember { mutableMapOf<String, MediaDetailCursorEntry>() }

    val openSmartSearch: (MediaType?) -> Unit = { targetType ->
        searchCursorState.reset(targetType)
        searchInitialType = targetType
        showSearchScreen = true
    }
    val closeSmartSearch: () -> Unit = {
        showSearchScreen = false
        searchInitialType = null
        searchCursorState.reset()
    }
    val navigateToTab: (PlexoTab) -> Unit = { targetTab ->
        showSearchScreen = false
        searchInitialType = null
        when (targetTab) {
            PlexoTab.MOVIES -> {
                movieCursorState.reset(defaultShowSideCategories = true)
                movieCursorState.sortMode = CatalogSortMode.LATEST_ADDED
                movieCursorState.quickFilter = CatalogQuickFilter.ALL
                movieCursorState.lastFocusedKey = "cat_${strings.allLabel}"
                viewModel.setLastMovieCategory(strings.allLabel)
            }
            PlexoTab.SERIES -> {
                seriesCursorState.reset(defaultShowSideCategories = true)
                seriesCursorState.sortMode = CatalogSortMode.LATEST_ADDED
                seriesCursorState.quickFilter = CatalogQuickFilter.ALL
                seriesCursorState.lastFocusedKey = "cat_${strings.allLabel}"
                viewModel.setLastSeriesCategory(strings.allLabel)
            }
            else -> Unit
        }
        currentTab = targetTab
    }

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
    val unlockedLiveChannels = remember(liveCatalog, lockedCategories, unlockedCategories) {
        if (lockedCategories.isEmpty()) liveCatalog
        else liveCatalog.filter { item ->
            val cat = item.categoryName.trim()
            cat !in lockedCategories || cat in unlockedCategories
        }
    }

    val postNotificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }
    var askedNotificationPerm by remember { mutableStateOf(false) }

    LaunchedEffect(activeServerId, controlPanelRemoteUrl, notificationsEnabled, isAppStartupReady, isTvDevice) {
        if (!isAppStartupReady || isTvDevice) return@LaunchedEffect
        if ((activeServerId != null || controlPanelRemoteUrl.isNotBlank()) &&
            notificationsEnabled &&
            !askedNotificationPerm &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            askedNotificationPerm = true
            val granted = runCatching {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            }.getOrDefault(true)
            if (!granted) {
                runCatching { postNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
    }

    var previousServerId by remember { mutableStateOf(activeServerId) }
    LaunchedEffect(activeServerId) {
        if (activeServerId != null && activeServerId != previousServerId) {
            currentTab = PlexoTab.HOME
            showSearchScreen = false
            showDetailScreen = false
            showSettingsScreen = false
            showDownloadsScreen = false
            showProfileDetailsScreen = false
            showSpeedTestScreen = false
            showScreenCastSheet = false
            showProfileSheet = false
            showNotificationsSheet = false
            showQrPairingSheet = false
            homeCursorState.reset()
            movieCursorState.reset()
            seriesCursorState.reset()
            liveCursorState.reset()
            favoritesCursorState.reset()
            searchCursorState.reset()
            settingsCursorState.reset()
            downloadsCursorState.reset()
            profileCursorState.reset()
            detailCursorMemory.clear()
        }
        previousServerId = activeServerId
    }

    var previousProfileId by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(activeProfile?.id) {
        val currentId = activeProfile?.id
        if (currentId != null && previousProfileId != null && currentId != previousProfileId) {
            homeCursorState.reset()
            movieCursorState.reset()
            seriesCursorState.reset()
            liveCursorState.reset()
            favoritesCursorState.reset()
            searchCursorState.reset()
            detailCursorMemory.clear()
            pendingUnlockCategory = null
            pinDialogError = null
        }
        if (currentId != null) {
            previousProfileId = currentId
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
            val activationBinding = ControlPanelService.parseActivationDeepLink(incomingSyncUri)
            if (activationBinding != null) {
                viewModel.activateFromDeepLink(activationBinding) {
                    currentTab = PlexoTab.HOME
                    showQrPairingSheet = false
                }
            } else {
                viewModel.importQrPayload(incomingSyncUri) {
                    currentTab = PlexoTab.HOME
                    showQrPairingSheet = false
                }
            }
            onConsumeSyncUri()
        }
    }

    LaunchedEffect(incomingMediaDeepLinkId, activeServerId, unlockedVisibleCatalog) {
        val targetId = incomingMediaDeepLinkId ?: return@LaunchedEffect
        if (activeServerId == null || unlockedVisibleCatalog.isEmpty()) return@LaunchedEffect
        val targetItem = unlockedVisibleCatalog.firstOrNull { it.id == targetId }
        if (targetItem != null) {
            if (targetItem.type == MediaType.LIVE) {
                viewModel.startPlayback(targetItem)
            } else {
                viewModel.openMediaDetail(targetItem.id)
                showDetailScreen = true
            }
        }
        onConsumeMediaDeepLink()
    }

    LaunchedEffect(qrPairingState.loginCompletedNonce) {
        if (qrPairingState.loginCompletedNonce > 0L && showQrPairingSheet) {
            currentTab = PlexoTab.HOME
            showQrPairingSheet = false
            viewModel.stopQrPairing()
        }
    }

    val openQrModal: (QrSheetTab) -> Unit = { targetTab ->
        qrInitialTab = targetTab
        when (targetTab) {
            QrSheetTab.PAIR_SHOW -> {
                if (activeServerId != null) viewModel.startQrPairing()
                else viewModel.startGuestQrPairing()
            }
            QrSheetTab.SHARE_APP -> viewModel.startAppShareQr()
            QrSheetTab.PAIR_SCAN -> {
                if (activeServerId != null) viewModel.startQrPairing()
                else viewModel.startGuestQrPairing()
            }
        }
        showQrPairingSheet = true
    }

    val layoutDirection = if (strings.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    val hostView = LocalView.current
    LaunchedEffect(strings.isArabic) {
        val dir = if (strings.isArabic) {
            android.view.View.LAYOUT_DIRECTION_RTL
        } else {
            android.view.View.LAYOUT_DIRECTION_LTR
        }
        hostView.rootView?.layoutDirection = dir
        (context as? Activity)?.window?.decorView?.layoutDirection = dir
    }

    val performLogout: () -> Unit = {
        showSearchScreen = false
        showDetailScreen = false
        showSettingsScreen = false
        showDownloadsScreen = false
        showProfileDetailsScreen = false
        showSpeedTestScreen = false
        showScreenCastSheet = false
        showQrPairingSheet = false
        viewModel.switchServerLogout()
    }

    val performExitApp: () -> Unit = {
        onExitAppFlag()
        PlexoApplication.requestExplicitExit()
        showProfileSheet = false
        showNotificationsSheet = false
        showQrPairingSheet = false
        showScreenCastSheet = false
        isScreensaverActive = false
        manualScreensaverPreview = false
        viewModel.prepareForAppExit()
        runCatching { Coil.imageLoader(context.applicationContext).memoryCache?.clear() }
        val act = context.findHostActivity()
        if (act != null && !act.isFinishing && !act.isDestroyed) {
            runCatching { act.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
            // Use finishAffinity() on Google TV / Android TV so the app closes cleanly without
            // breaking launcherx task state on relaunch; remove root task on mobile.
            when (MainActivity.resolveExitAction(isTvDevice, Build.VERSION.SDK_INT, act.isTaskRoot)) {
                MainActivity.ExitAction.FINISH_AND_REMOVE_TASK -> {
                    val removed = runCatching { act.finishAndRemoveTask() }.isSuccess
                    if (!removed) {
                        val aff = runCatching { act.finishAffinity() }.isSuccess
                        if (!aff) runCatching { act.finish() }
                    }
                }
                MainActivity.ExitAction.FINISH_AFFINITY -> {
                    val aff = runCatching { act.finishAffinity() }.isSuccess
                    if (!aff) runCatching { act.finish() }
                }
                MainActivity.ExitAction.FINISH -> {
                    runCatching { act.finish() }
                }
            }
        }
    }

    val executeRemoteColorAction: (RemoteColorButton, RemoteColorAction) -> Unit = { _, action ->
        when (action) {
            RemoteColorAction.OPEN_LIVE_TV -> {
                if (activeServerId != null) {
                    viewModel.closePlayer()
                    showDetailScreen = false
                    showSettingsScreen = false
                    showDownloadsScreen = false
                    showProfileDetailsScreen = false
                    navigateToTab(PlexoTab.LIVE)
                }
            }
            RemoteColorAction.OPEN_MOVIES -> {
                if (activeServerId != null) {
                    viewModel.closePlayer()
                    showDetailScreen = false
                    showSettingsScreen = false
                    showDownloadsScreen = false
                    showProfileDetailsScreen = false
                    navigateToTab(PlexoTab.MOVIES)
                }
            }
            RemoteColorAction.OPEN_SERIES -> {
                if (activeServerId != null) {
                    viewModel.closePlayer()
                    showDetailScreen = false
                    showSettingsScreen = false
                    showDownloadsScreen = false
                    showProfileDetailsScreen = false
                    navigateToTab(PlexoTab.SERIES)
                }
            }
            RemoteColorAction.OPEN_FAVORITES -> {
                if (activeServerId != null) {
                    viewModel.closePlayer()
                    showDetailScreen = false
                    showSettingsScreen = false
                    showDownloadsScreen = false
                    showProfileDetailsScreen = false
                    navigateToTab(PlexoTab.FAVORITES)
                }
            }
            RemoteColorAction.TOGGLE_FAVORITE -> {
                val targetMediaId = activePlayback?.mediaId ?: if (showDetailScreen) detailItem?.id else null
                if (!targetMediaId.isNullOrBlank()) {
                    viewModel.toggleFavorite(targetMediaId)
                    val isAdding = targetMediaId !in favoriteIds
                    Toast.makeText(
                        context,
                        if (isAdding) strings.addToFavorites else strings.removeFromFavorites,
                        Toast.LENGTH_SHORT,
                    ).show()
                } else if (activeServerId != null) {
                    showSearchScreen = false
                    showSettingsScreen = false
                    showDownloadsScreen = false
                    showProfileDetailsScreen = false
                    currentTab = PlexoTab.FAVORITES
                }
            }
            RemoteColorAction.OPEN_SEARCH -> {
                // Smart Search removed per user request
            }
            RemoteColorAction.OPEN_SETTINGS -> {
                if (activeServerId != null) {
                    viewModel.closePlayer()
                    showDetailScreen = false
                    showDownloadsScreen = false
                    showProfileDetailsScreen = false
                    showSettingsScreen = true
                }
            }
            RemoteColorAction.SWITCH_PLAYER_ENGINE -> {
                val nextEngine = when (playerEngine) {
                    PlayerEngineMode.AUTO -> PlayerEngineMode.ULTRA_4K
                    PlayerEngineMode.ULTRA_4K -> PlayerEngineMode.EXOPLAYER
                    PlayerEngineMode.EXOPLAYER -> PlayerEngineMode.SYSTEM
                    PlayerEngineMode.SYSTEM -> PlayerEngineMode.VLC
                    PlayerEngineMode.VLC -> PlayerEngineMode.AUTO
                }
                viewModel.setPlayerEngine(nextEngine)
                val label = when (nextEngine) {
                    PlayerEngineMode.AUTO -> strings.autoPlayerLabel
                    PlayerEngineMode.ULTRA_4K -> strings.ultra4kPlayerLabel
                    PlayerEngineMode.EXOPLAYER -> strings.exoPlayerLabel
                    PlayerEngineMode.SYSTEM -> strings.systemPlayerLabel
                    PlayerEngineMode.VLC -> strings.vlcPlayerLabel
                }
                Toast.makeText(context, "${strings.playerEngineLabel}: $label", Toast.LENGTH_SHORT).show()
            }
            RemoteColorAction.TOGGLE_LANGUAGE -> {
                val nextLang = if (strings.isArabic) AppLanguage.ENGLISH else AppLanguage.ARABIC
                viewModel.setAppLanguage(nextLang)
                Toast.makeText(
                    context,
                    if (nextLang == AppLanguage.ARABIC) "العربية" else "English",
                    Toast.LENGTH_SHORT,
                ).show()
            }
            RemoteColorAction.REFRESH_SERVER -> {
                if (activeServerId != null) {
                    viewModel.refreshServerCatalog()
                    Toast.makeText(context, strings.refreshServerLabel, Toast.LENGTH_SHORT).show()
                }
            }
            RemoteColorAction.SWITCH_SERVER -> {
                viewModel.closePlayer()
                performLogout()
            }
            RemoteColorAction.OPEN_QR_PAIRING -> {
                viewModel.closePlayer()
                openQrModal(if (activeServerId != null) QrSheetTab.PAIR_SHOW else QrSheetTab.PAIR_SCAN)
            }
            RemoteColorAction.NONE -> Unit
        }
    }

    LaunchedEffect(latestCatalogShowcase, strings.isArabic, screensaverSlideSeconds) {
        viewModel.syncDreamScreensaverCache(
            items = latestCatalogShowcase,
            isArabic = strings.isArabic,
            slideSeconds = screensaverSlideSeconds,
        )
    }

    // Publish Prime Video–style "Latest Additions" row directly to the Google TV / Android TV Home Screen
    // Deferred until startup finishes and Activity is in foreground to avoid cold-reopen memory spikes.
    LaunchedEffect(
        latestCatalogShowcase,
        strings.isArabic,
        notificationsEnabled,
        activeServerId,
        isAppStartupReady,
        isActivityInForeground,
    ) {
        if (!isAppStartupReady || !isActivityInForeground || activeServerId == null || latestCatalogShowcase.isEmpty()) {
            return@LaunchedEffect
        }
        delay(3_000L)
        if (!isActivityInForeground) return@LaunchedEffect
        PlexoTvChannelPublisher.syncLatestAdditionsChannel(
            context = context.applicationContext,
            items = latestCatalogShowcase,
            isArabic = strings.isArabic,
            notifyNewAdditions = notificationsEnabled,
        )
    }

    val screensaverEligible = isAppStartupReady &&
        isActivityInForeground &&
        screensaverEnabled &&
        activeServerId != null &&
        activePlayback == null &&
        !isInPipMode &&
        !isConnecting &&
        !showQrPairingSheet &&
        latestCatalogShowcase.isNotEmpty()

    LaunchedEffect(activeServerId, serverUpdateInterval, activePlayback != null, isActivityInForeground) {
        if (!isActivityInForeground || activeServerId == null || activePlayback != null) return@LaunchedEffect
        while (true) {
            delay(60_000L)
            val isActivelyUsingApp = activePlayback != null ||
                (System.currentTimeMillis() - lastInteractionMs) < 45_000L
            viewModel.checkScheduledAutoSync(isActivelyUsingApp)
        }
    }

    LaunchedEffect(screensaverEligible, screensaverIdleSeconds, isScreensaverActive) {
        if (!screensaverEligible) {
            isScreensaverActive = false
            return@LaunchedEffect
        }
        val idleLimitMs = screensaverIdleSeconds.coerceIn(30, 1800) * 1000L
        while (!isScreensaverActive) {
            val remaining = idleLimitMs - (System.currentTimeMillis() - lastInteractionMs)
            if (remaining <= 0L) {
                isScreensaverActive = true
                break
            }
            delay(minOf(remaining, 2_000L))
        }
    }

    val canEnterPip = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !isTvDevice

    PlexoTheme(
        appTheme = appTheme,
        seasonalOccasion = activeSeasonalOccasion,
        profileMode = activeProfileMode,
    ) {
    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalMeasuredResolutions provides measuredResolutions,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitPointerEvent(PointerEventPass.Initial)
                        lastInteractionMs = System.currentTimeMillis()
                    }
                }
                .onPreviewKeyEvent { keyEvent ->
                    lastInteractionMs = System.currentTimeMillis()
                    if (keyEvent.type == KeyEventType.KeyDown && (isScreensaverActive || manualScreensaverPreview)) {
                        isScreensaverActive = false
                        manualScreensaverPreview = false
                        return@onPreviewKeyEvent true
                    }
                    if (activePlayback == null && keyEvent.type == KeyEventType.KeyDown) {
                        val nativeCode = keyEvent.nativeKeyEvent.keyCode
                        if (activeServerId != null && (
                                nativeCode == android.view.KeyEvent.KEYCODE_SEARCH ||
                                    nativeCode == android.view.KeyEvent.KEYCODE_VOICE_ASSIST ||
                                    nativeCode == android.view.KeyEvent.KEYCODE_ASSIST
                                )
                        ) {
                            // Smart Search removed per user request
                            return@onPreviewKeyEvent true
                        }
                        val colorBtn = when (nativeCode) {
                            android.view.KeyEvent.KEYCODE_PROG_RED -> RemoteColorButton.RED
                            android.view.KeyEvent.KEYCODE_PROG_GREEN -> RemoteColorButton.GREEN
                            android.view.KeyEvent.KEYCODE_PROG_YELLOW -> RemoteColorButton.YELLOW
                            android.view.KeyEvent.KEYCODE_PROG_BLUE -> RemoteColorButton.BLUE
                            else -> null
                        }
                        if (colorBtn != null) {
                            val action = remoteShortcuts.actionFor(colorBtn)
                            if (action != RemoteColorAction.NONE) {
                                executeRemoteColorAction(colorBtn, action)
                                return@onPreviewKeyEvent true
                            }
                        }
                    }
                    false
                },
        ) {
        val currentPlayback = activePlayback
        if (currentPlayback != null) {
            val preset = PicturePreset.entries.firstOrNull {
                it.name == activeProfile?.picturePreset
            } ?: PicturePreset.STANDARD
            key(currentPlayback.isLive, if (currentPlayback.isLive) "live_player" else "${currentPlayback.mediaId}_${currentPlayback.streamUrl}") {
                PlayerScreen(
                    strings = strings,
                    config = currentPlayback,
                    initialPreset = preset,
                    initialSpeed = activeProfile?.defaultPlaybackSpeed ?: 1.0f,
                    playerEngine = playerEngine,
                    liveChannels = unlockedLiveChannels,
                    epgMap = channelEpgMap,
                    subtitleStyle = subtitleStyle,
                    isInPipMode = isInPipMode,
                    canEnterPip = canEnterPip,
                    remoteShortcuts = remoteShortcuts,
                    onRemoteColorAction = executeRemoteColorAction,
                    onEnterPip = onEnterPipRequest,
                    onSwitchPlayerEngine = viewModel::setPlayerEngine,
                    onUpdateSubtitleStyle = viewModel::updateSubtitleStyle,
                    onSelectLiveChannel = { ch -> viewModel.startPlayback(ch) },
                    onPreviousChannel = { viewModel.switchLiveChannel(-1) },
                    onNextChannel = { viewModel.switchLiveChannel(+1) },
                    onSaveProgress = viewModel::savePlaybackProgress,
                    onPlayNextEpisode = viewModel::playNextEpisodeFromPlayer,
                    onPersistPreferences = { p, sp, q ->
                        viewModel.updateProfilePlayerPrefs(preset = p, speed = sp, quality = q)
                    },
                    onResolutionMeasured = viewModel::updateMeasuredMediaResolution,
                    onRefreshServer = { viewModel.refreshServerCatalog() },
                    onClose = { viewModel.closePlayer() },
                    onConfirmExitToHome = {
                        viewModel.closePlayer()
                    },
                )
            }
        } else if (showSpeedTestScreen) {
            Scaffold(containerColor = ObsidianBlack) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    InternetSpeedScreen(
                        strings = strings,
                        onBack = { showSpeedTestScreen = false },
                    )
                }
            }
        } else if (activeServerId == null) {
            Scaffold(containerColor = ObsidianBlack) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    LoginScreen(
                        strings = strings,
                        savedServers = savedServers,
                        deviceMacAddress = deviceMacAddress,
                        deviceActivationKey = deviceActivationKey,
                        controlPanelRemoteUrl = controlPanelRemoteUrl,
                        isPanelActivated = isPanelActivated,
                        allowManualUserPass = allowManualUserPass,
                        allowMacInput = allowMacInput,
                        allowServerUrlInput = allowServerUrlInput,
                        isConnecting = isConnecting,
                        authError = authError,
                        onActivateViaControlPanel = {
                            viewModel.syncDeviceFromControlPanel {
                                currentTab = PlexoTab.HOME
                            }
                        },
                        onPollControlPanelSilent = viewModel::trySilentControlPanelActivation,
                        onSaveControlPanelRemoteUrl = viewModel::saveRemoteControlPanelUrl,
                        onConnectUserPass = { user, pass ->
                            viewModel.connectDirectUserPass(user, pass) {
                                currentTab = PlexoTab.HOME
                            }
                        },
                        onConnectServerDetails = { srvName, srvUrl, user, pass ->
                            viewModel.connectDirectServerDetails(srvName, srvUrl, user, pass) {
                                currentTab = PlexoTab.HOME
                            }
                        },
                        onManualLoginAfterActivation = { srvName, srvUrl, user, pass ->
                            viewModel.connectManualUserPassAfterActivation(srvName, srvUrl, user, pass) {
                                currentTab = PlexoTab.HOME
                            }
                        },
                        onOpenQrPairing = { openQrModal(QrSheetTab.PAIR_SCAN) },
                        onRegenerateActivationKey = viewModel::regenerateActivationKey,
                        onOpenSpeedTest = { showSpeedTestScreen = true },
                        onUseSavedServer = { sid ->
                            viewModel.useSavedServer(sid) {
                                currentTab = PlexoTab.HOME
                            }
                        },
                        onDeleteSavedServer = viewModel::deleteSavedServer,
                        onRefreshSavedServers = viewModel::refreshSavedServersExpiry,
                        onToggleLanguage = viewModel::setAppLanguage,
                        onClearError = viewModel::clearAuthError,
                    )
                }
            }
        } else if (showModeSelector) {
            Scaffold(containerColor = ObsidianBlack) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    WhoIsWatchingScreen(
                        strings = strings,
                        profiles = profiles,
                        activeProfile = activeProfile,
                        fullCatalog = fullCatalog,
                        initialEditProfileId = modeEditorTargetProfileId,
                        onInitialEditConsumed = viewModel::clearModeEditorTarget,
                        onSelectProfile = { target ->
                            val targetMode = CategoryOrderHelper.resolveProfileMode(target)
                            val leavingKidsWithPin = activeProfileMode == PlexoProfileMode.KIDS &&
                                targetMode != PlexoProfileMode.KIDS &&
                                parentalPin.length == 4
                            if (leavingKidsWithPin) {
                                pinDialogError = null
                                pendingEnterFromModeSelector = true
                                pendingSwitchProfileId = target.id
                            } else {
                                currentTab = PlexoTab.HOME
                                viewModel.selectProfileAndEnter(target.id)
                            }
                        },
                        onCreateCustomMode = { name, emoji, colorHex, liveCats, movieCats, seriesCats, channelIds ->
                            currentTab = PlexoTab.HOME
                            viewModel.createCustomMode(
                                name = name,
                                emoji = emoji,
                                colorHex = colorHex,
                                liveCategories = liveCats,
                                movieCategories = movieCats,
                                seriesCategories = seriesCats,
                                channelIds = channelIds,
                                enterImmediately = true,
                            )
                        },
                        onUpdateCustomMode = viewModel::updateCustomMode,
                        onDeleteProfile = viewModel::deleteProfile,
                        onDismiss = viewModel::dismissModeSelector,
                    )
                }
            }
        } else if (showDetailScreen) {
            val activeDetail = detailItem
            if (activeDetail == null) {
                BackHandler { showDetailScreen = false }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBlack),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.CircularProgressIndicator(color = LiveEmerald)
                }
            } else {
                val currentItemId = activeDetail.id
                val detailCursorEntry = remember(currentItemId) {
                    detailCursorMemory.getOrPut(currentItemId) { MediaDetailCursorEntry() }
                }
                Scaffold(containerColor = ObsidianBlack) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        MediaDetailScreen(
                            strings = strings,
                            item = activeDetail,
                            localized = localizedDetail,
                            versions = serverVersions,
                            episodes = episodes,
                            isLoadingEpisodes = isLoadingEpisodes,
                            similarItems = similarItems,
                            watchlists = watchlists,
                            watchHistory = watchHistory,
                            downloads = downloads,
                            downloadFailureReasons = downloadFailureReasons,
                            isFavorite = activeDetail.id in favoriteIds,
                            favoriteIds = favoriteIds,
                            watchedIds = watchedIds,
                            cursorEntry = detailCursorEntry,
                            activePersonName = selectedPerson?.personName,
                            onBack = { showDetailScreen = false },
                            onPlayMedia = { media, urlOverride, sub, forceRestart ->
                                viewModel.startPlayback(
                                    media,
                                    overrideStreamUrl = urlOverride,
                                    overrideSubtitle = sub,
                                    forceStartFromBeginning = forceRestart,
                                )
                            },
                            onPlayEpisode = { media, ep, nextEp, forceRestart ->
                                viewModel.startPlayback(
                                    media,
                                    episodeItem = ep,
                                    nextEpisode = nextEp,
                                    forceStartFromBeginning = forceRestart,
                                )
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onDownload = viewModel::startOfflineDownload,
                            onOpenDownloads = {
                                showDetailScreen = false
                                showDownloadsScreen = true
                            },
                            onAddToWatchlist = viewModel::addToWatchlist,
                            onCreateWatchlistAndAdd = viewModel::createWatchlistAndAdd,
                            onSelectPerson = viewModel::openPersonCredits,
                            onSelectSimilar = { id ->
                                viewModel.openMediaDetail(id)
                            },
                        )
                    }
                }
            }
        } else if (showSettingsScreen) {
            Scaffold(containerColor = ObsidianBlack) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    AppSettingsScreen(
                        strings = strings,
                        appLanguage = appLanguage,
                        selectedTheme = appTheme,
                        seasonalThemeMode = seasonalThemeMode,
                        activeSeasonalOccasion = activeSeasonalOccasion,
                        activeProfile = activeProfile,
                        profiles = profiles,
                        fullCatalog = fullCatalog,
                        categoryConfigs = categoryConfigs,
                        notificationsEnabled = notificationsEnabled,
                        notifMoviesEnabled = notifMoviesEnabled,
                        notifSeriesEnabled = notifSeriesEnabled,
                        notifNewMoviesEnabled = notifNewMoviesEnabled,
                        notifNewEpisodesEnabled = notifNewEpisodesEnabled,
                        serverUpdateInterval = serverUpdateInterval,
                        isRefreshingCatalog = isRefreshingCatalog,
                        serverSyncProgress = serverSyncProgress,
                        refreshMessage = refreshMessage,
                        serverSpeedReport = serverSpeedReport,
                        parentalPin = parentalPin,
                        lockedCategories = lockedCategories,
                        playerEngine = playerEngine,
                        remoteShortcuts = remoteShortcuts,
                        appUpdateInfo = appUpdateInfo,
                        isCheckingAppUpdate = isCheckingAppUpdate,
                        appUpdateStatusMessage = appUpdateStatusMessage,
                        deviceMacAddress = deviceMacAddress,
                        deviceActivationKey = deviceActivationKey,
                        controlPanelRemoteUrl = controlPanelRemoteUrl,
                        screensaverEnabled = screensaverEnabled,
                        screensaverIdleSeconds = screensaverIdleSeconds,
                        screensaverSlideSeconds = screensaverSlideSeconds,
                        homeVisibility = homeVisibility,
                        networkProtectionConfig = networkProtectionConfig,
                        networkProtectionStatus = networkProtectionStatus,
                        cursorState = settingsCursorState,
                        onUpdateNetworkProtectionConfig = viewModel::updateNetworkProtectionConfig,
                        onTestNetworkProtection = viewModel::testNetworkProtection,
                        onRefreshSystemVpnStatus = viewModel::refreshSystemVpnStatus,
                        onOpenSystemVpnSettings = {
                            com.example.data.network.NetworkProtectionManager.openSystemVpnSettings(context)
                        },
                        onCheckForAppUpdate = { viewModel.checkForAppUpdate(manual = true) },
                        onOpenAppUpdateDialog = viewModel::openAppUpdateDialog,
                        onSetScreensaverEnabled = viewModel::setScreensaverEnabled,
                        onSetScreensaverIdleSeconds = viewModel::setScreensaverIdleSeconds,
                        onSetScreensaverSlideSeconds = viewModel::setScreensaverSlideSeconds,
                        onUpdateHomeVisibility = viewModel::setHomeVisibility,
                        onPreviewScreensaver = {
                            val previewPool = latestCatalogShowcase.ifEmpty { unlockedVisibleCatalog }
                            if (previewPool.isNotEmpty()) {
                                manualScreensaverPreview = true
                            } else {
                                Toast.makeText(
                                    context,
                                    if (strings.isArabic) "لا توجد إضافات لعرضها بعد" else "No additions available to preview yet",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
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
                        onSaveControlPanelRemoteUrl = viewModel::saveRemoteControlPanelUrl,
                        onOpenShareAppQr = { openQrModal(QrSheetTab.SHARE_APP) },
                        onSaveCategoryConfigs = viewModel::saveCategoryConfigs,
                        onResetCategoryConfigs = viewModel::resetCategoryConfigs,
                        onSetLanguage = viewModel::setAppLanguage,
                        onSetAppTheme = viewModel::setAppTheme,
                        onSetSeasonalThemeMode = viewModel::setSeasonalThemeMode,
                        onSetPlayerEngine = viewModel::setPlayerEngine,
                        onSetRemoteShortcut = viewModel::setRemoteShortcut,
                        onResetRemoteShortcuts = viewModel::resetRemoteShortcuts,
                        onToggleNotifications = viewModel::setNotificationsEnabled,
                        onSetNotifMoviesEnabled = viewModel::setNotifMoviesEnabled,
                        onSetNotifSeriesEnabled = viewModel::setNotifSeriesEnabled,
                        onSetNotifNewMoviesEnabled = viewModel::setNotifNewMoviesEnabled,
                        onSetNotifNewEpisodesEnabled = viewModel::setNotifNewEpisodesEnabled,
                        onSetServerUpdateInterval = viewModel::setServerUpdateInterval,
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
                        failureReasons = downloadFailureReasons,
                        cursorState = downloadsCursorState,
                        onPlayOffline = viewModel::playOfflineDownload,
                        onDeleteDownload = viewModel::deleteDownload,
                        onRetryDownload = viewModel::retryOfflineDownload,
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
                        cursorState = profileCursorState,
                        onBack = { showProfileDetailsScreen = false },
                    )
                }
            }
        } else if (currentTab == PlexoTab.LIVE) {
            val isKids = activeProfileMode == PlexoProfileMode.KIDS
            BackHandler {
                when {
                    pendingUnlockCategory != null -> {
                        pendingUnlockCategory = null
                        pinDialogError = null
                    }
                    else -> currentTab = PlexoTab.HOME
                }
            }
            Scaffold(containerColor = ObsidianBlack) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(ObsidianBlack),
                ) {
                    LiveTvScreen(
                        strings = strings,
                        catalog = liveCatalog,
                        categoryConfigs = categoryConfigs,
                        favoriteIds = favoriteIds,
                        watchHistory = watchHistory,
                        isKidsMode = isKids,
                        profileMode = activeProfileMode,
                        playerEngine = playerEngine,
                        epgMap = channelEpgMap,
                        scheduledReminderIds = epgReminderIds,
                        lockedCategories = lockedCategories,
                        unlockedCategories = unlockedCategories,
                        initialChannelId = lastLiveChannelId,
                        initialCategory = lastLiveCategory,
                        cursorState = liveCursorState,
                        onBack = { currentTab = PlexoTab.HOME },
                        onOpenSmartSearch = { openSmartSearch(MediaType.LIVE) },
                        onPreviewChannelChanged = { ch ->
                            viewModel.setLastLiveChannel(ch.id, ch.categoryName)
                        },
                        onLoadEpgForChannels = viewModel::loadEpgForChannels,
                        onToggleReminder = viewModel::toggleEpgReminder,
                        onRequestUnlockCategory = { cat ->
                            pinDialogError = null
                            pendingUnlockCategory = cat
                        },
                        onPlayChannel = { ch -> viewModel.startPlayback(ch) },
                        onResolutionMeasured = viewModel::updateMeasuredMediaResolution,
                        onToggleFavorite = viewModel::toggleFavorite,
                    )
                }
            }
        } else if (currentTab == PlexoTab.MOVIES) {
            val isKids = activeProfileMode == PlexoProfileMode.KIDS
            BackHandler {
                when {
                    pendingUnlockCategory != null -> {
                        pendingUnlockCategory = null
                        pinDialogError = null
                    }
                    else -> currentTab = PlexoTab.HOME
                }
            }
            Scaffold(containerColor = ObsidianBlack) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(ObsidianBlack),
                ) {
                    CatalogGridScreen(
                        mediaType = MediaType.MOVIE,
                        strings = strings,
                        catalog = moviesCatalog,
                        categoryConfigs = categoryConfigs,
                        favoriteIds = favoriteIds,
                        watchedIds = watchedIds,
                        watchHistory = watchHistory,
                        isKidsMode = isKids,
                        profileMode = activeProfileMode,
                        lockedCategories = lockedCategories,
                        unlockedCategories = unlockedCategories,
                        initialCategory = lastMovieCategory,
                        cursorState = movieCursorState,
                        onCategoryChanged = viewModel::setLastMovieCategory,
                        onBack = { currentTab = PlexoTab.HOME },
                        onOpenSmartSearch = { targetType -> openSmartSearch(targetType) },
                        onRequestUnlockCategory = { cat ->
                            pinDialogError = null
                            pendingUnlockCategory = cat
                        },
                        onSelectMedia = { id ->
                            viewModel.openMediaDetail(id)
                            showDetailScreen = true
                        },
                        onPlayNow = { media -> viewModel.startPlayback(media) },
                        onToggleFavorite = viewModel::toggleFavorite,
                    )
                }
            }
        } else if (currentTab == PlexoTab.SERIES) {
            val isKids = activeProfileMode == PlexoProfileMode.KIDS
            BackHandler {
                when {
                    pendingUnlockCategory != null -> {
                        pendingUnlockCategory = null
                        pinDialogError = null
                    }
                    else -> currentTab = PlexoTab.HOME
                }
            }
            Scaffold(containerColor = ObsidianBlack) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(ObsidianBlack),
                ) {
                    CatalogGridScreen(
                        mediaType = MediaType.SERIES,
                        strings = strings,
                        catalog = seriesCatalog,
                        categoryConfigs = categoryConfigs,
                        favoriteIds = favoriteIds,
                        watchedIds = watchedIds,
                        watchHistory = watchHistory,
                        isKidsMode = isKids,
                        profileMode = activeProfileMode,
                        lockedCategories = lockedCategories,
                        unlockedCategories = unlockedCategories,
                        initialCategory = lastSeriesCategory,
                        cursorState = seriesCursorState,
                        onCategoryChanged = viewModel::setLastSeriesCategory,
                        onBack = { currentTab = PlexoTab.HOME },
                        onOpenSmartSearch = { targetType -> openSmartSearch(targetType) },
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
                }
            }
        } else {
            // Safe Back button handling: close sheets, return to Home tab, require double-back to exit
            BackHandler {
                when {
                    showNotificationsSheet -> showNotificationsSheet = false
                    showProfileSheet -> showProfileSheet = false
                    showSearchScreen -> closeSmartSearch()
                    currentTab != PlexoTab.HOME -> currentTab = PlexoTab.HOME
                    else -> {
                        val now = System.currentTimeMillis()
                        if (now - lastHomeBackPressMs <= 2000L) {
                            performExitApp()
                        } else {
                            lastHomeBackPressMs = now
                            Toast.makeText(context, strings.pressBackAgainToExit, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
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
                val activeThemeSpec = LocalPlexoPalette.current
                val navPlacement = activeThemeSpec.navPlacement
                val isHomeFullScreen = currentTab == PlexoTab.HOME
                val isShortLandscape = maxHeight < 520.dp && maxWidth >= 600.dp
                val effectiveNavPlacement = if (isShortLandscape && navPlacement == ThemeNavPlacement.BOTTOM_FLOAT_BAR) {
                    ThemeNavPlacement.TOP_PILL
                } else {
                    navPlacement
                }
                val showTopNavTabs = !isHomeFullScreen && effectiveNavPlacement == ThemeNavPlacement.TOP_PILL
                val showBottomFloatNav = !isHomeFullScreen && effectiveNavPlacement == ThemeNavPlacement.BOTTOM_FLOAT_BAR
                val showSideRailNav = !isHomeFullScreen && effectiveNavPlacement == ThemeNavPlacement.SIDE_RAIL

                val topNavItems = PlexoTab.entries.map { tab ->
                    TopNavTabItem(
                        label = tabLabels[tab].orEmpty(),
                        icon = tab.icon,
                        selected = !showSearchScreen && currentTab == tab,
                        testTag = tab.testTag,
                        onClick = { navigateToTab(tab) },
                    )
                }

                Scaffold(
                    containerColor = ObsidianBlack,
                    bottomBar = {
                        if (showBottomFloatNav) {
                            Surface(
                                color = Color(0xEE071F31),
                                border = BorderStroke(
                                    1.4.dp,
                                    Brush.horizontalGradient(
                                        listOf(
                                            AquaPalette.ocean.topGloss.copy(alpha = 0.72f),
                                            AquaPalette.amethyst.topGloss.copy(alpha = 0.62f),
                                            AquaPalette.lagoon.topGloss.copy(alpha = 0.72f),
                                        )
                                    ),
                                ),
                                shape = MaterialTheme.shapes.extraLarge,
                                shadowElevation = 12.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                NavigationBar(
                                    containerColor = Color.Transparent,
                                    tonalElevation = 0.dp,
                                ) {
                                    PlexoTab.entries.forEach { tab ->
                                        NavigationBarItem(
                                            selected = !showSearchScreen && currentTab == tab,
                                            onClick = { navigateToTab(tab) },
                                            icon = { Icon(tab.icon, contentDescription = tabLabels[tab]) },
                                            label = { Text(tabLabels[tab].orEmpty(), maxLines = 1) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = Color.White,
                                                selectedTextColor = AquaPalette.ocean.topGloss,
                                                indicatorColor = AquaPalette.ocean.midFill,
                                                unselectedIconColor = TextSecondary,
                                                unselectedTextColor = TextSecondary,
                                            ),
                                            modifier = Modifier
                                                .tvFocusHighlight(MaterialTheme.shapes.medium, borderColor = AquaPalette.ocean.topGloss)
                                                .testTag(tab.testTag),
                                        )
                                    }
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .background(ObsidianBlack),
                    ) {
                        if (!isHomeFullScreen) {
                            PlexoTopBar(
                                strings = strings,
                                activeProfile = activeProfile,
                                unreadNotifications = unreadCount,
                                navTabs = topNavItems,
                                showNavTabs = showTopNavTabs,
                                onOpenSearch = { /* Smart Search removed */ },
                                onVoiceSearch = null,
                                onOpenQrPairing = { openQrModal(QrSheetTab.PAIR_SHOW) },
                                onOpenShareAppQr = { openQrModal(QrSheetTab.SHARE_APP) },
                                onOpenScreenCast = if (!isTvDevice) ({ showScreenCastSheet = true }) else null,
                                onOpenNotifications = {
                                    viewModel.markNotificationsRead()
                                    showNotificationsSheet = true
                                },
                                onOpenDownloads = { showDownloadsScreen = true },
                                onOpenModeSelector = viewModel::openModeSelector,
                                onOpenProfileSwitcher = { showProfileSheet = true },
                                onOpenSettings = { showSettingsScreen = true },
                                onSwitchServer = performLogout,
                                onExitApp = performExitApp,
                            )
                        }

                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            if (showSideRailNav) {
                                val iconOnlyRail = activeThemeSpec.iconOnlyNavButtons
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(if (iconOnlyRail) 10.dp else 4.dp),
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .width(if (iconOnlyRail) 70.dp else 80.dp)
                                        .background(MidnightSurface.copy(alpha = 0.96f))
                                        .verticalScroll(rememberScrollState())
                                        .selectableGroup()
                                        .padding(vertical = if (iconOnlyRail) 12.dp else 8.dp),
                                ) {
                                    PlexoTab.entries.forEach { tab ->
                                        val isTabSelected = !showSearchScreen && currentTab == tab
                                        NavigationRailItem(
                                            selected = isTabSelected,
                                            onClick = { navigateToTab(tab) },
                                            icon = {
                                                if (iconOnlyRail) {
                                                    ThemeArtworkBadge(
                                                        icon = tab.icon,
                                                        contentDescription = tabLabels[tab],
                                                        tint = if (isTabSelected) Color.White else activeThemeSpec.primary,
                                                        iconStyle = activeThemeSpec.iconStyle,
                                                        secondaryTint = activeThemeSpec.secondary,
                                                        badgeSize = 44.dp,
                                                        iconSize = 22.dp,
                                                    )
                                                } else {
                                                    Icon(tab.icon, contentDescription = tabLabels[tab])
                                                }
                                            },
                                            label = if (iconOnlyRail) null else ({
                                                Text(
                                                    text = tabLabels[tab].orEmpty(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                )
                                            }),
                                            alwaysShowLabel = !iconOnlyRail,
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = Color.White,
                                                selectedTextColor = AquaPalette.ocean.topGloss,
                                                indicatorColor = if (iconOnlyRail) AquaPalette.ocean.midFill.copy(alpha = 0.35f) else AquaPalette.ocean.midFill,
                                                unselectedIconColor = TextSecondary,
                                                unselectedTextColor = TextSecondary,
                                            ),
                                            modifier = Modifier
                                                .tvFocusHighlight(MaterialTheme.shapes.medium, borderColor = AquaPalette.ocean.topGloss)
                                                .testTag(tab.testTag),
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                val isKids = activeProfileMode == PlexoProfileMode.KIDS
                                when (currentTab) {
                                    PlexoTab.FAVORITES -> FavoritesScreen(
                                        strings = strings,
                                        catalog = unlockedVisibleCatalog,
                                        favoriteIds = favoriteIds,
                                        watchedIds = watchedIds,
                                        cursorState = favoritesCursorState,
                                        onSelectMedia = { id ->
                                            viewModel.openMediaDetail(id)
                                            showDetailScreen = true
                                        },
                                        onPlayLiveChannel = { ch -> viewModel.startPlayback(ch) },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                    )
                                    else -> HomeScreen(
                                        strings = strings,
                                        catalog = unlockedVisibleCatalog,
                                        pickedMovies = pickedMovies.filter {
                                            val cat = it.categoryName.trim()
                                            cat !in lockedCategories || cat in unlockedCategories
                                        },
                                        pickedSeries = pickedSeries.filter {
                                            val cat = it.categoryName.trim()
                                            cat !in lockedCategories || cat in unlockedCategories
                                        },
                                        latestAdditions = latestCatalogShowcase.filter {
                                            val cat = it.categoryName.trim()
                                            cat !in lockedCategories || cat in unlockedCategories
                                        },
                                        watchHistory = watchHistory,
                                        favoriteIds = favoriteIds,
                                        watchedIds = watchedIds,
                                        cursorState = homeCursorState,
                                        isKidsMode = isKids,
                                        profileMode = activeProfileMode,
                                        homeVisibility = homeVisibility,
                                        worldSportsEvents = worldSportsEvents,
                                        isLoadingSportsEvents = isLoadingSportsEvents,
                                        sportsEventsError = sportsEventsError,
                                        followedTeams = followedTeams,
                                        selectedTeamDetails = selectedTeamDetails,
                                        onToggleFollowTeam = viewModel::toggleFollowTeam,
                                        onOpenTeamDetails = viewModel::openTeamDetails,
                                        onCloseTeamDetails = viewModel::closeTeamDetails,
                                        onRefreshWorldSports = { viewModel.refreshWorldSportsEvents(force = true) },
                                        onSwitchWatchingMode = viewModel::openModeSelector,
                                        onEditActiveMode = viewModel::openModeEditorForActiveProfile,
                                        activeServer = activeServer,
                                        weatherInfo = weatherInfo,
                                        appUpdateInfo = appUpdateInfo,
                                        onRefreshWeather = viewModel::refreshWeatherInfo,
                                        isRefreshingServer = isRefreshingCatalog,
                                        serverSyncProgress = serverSyncProgress,
                                        refreshServerMessage = refreshMessage,
                                        onRefreshServerCatalog = viewModel::refreshServerCatalog,
                                        onOpenAppUpdateDialog = viewModel::openAppUpdateDialog,
                                        onSelectMedia = { id ->
                                            viewModel.openMediaDetail(id)
                                            showDetailScreen = true
                                        },
                                        onPlayNow = { media -> viewModel.startPlayback(media) },
                                        onEnrichFocusedMovie = viewModel::enrichMoviePromoMetadata,
                                        onResumeHistory = { entry -> viewModel.playFromHistory(entry) },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onOpenSmartSearch = { openSmartSearch(null) },
                                        onSeeAllLive = { navigateToTab(PlexoTab.LIVE) },
                                        onSeeAllMovies = { navigateToTab(PlexoTab.MOVIES) },
                                        onSeeAllSeries = { navigateToTab(PlexoTab.SERIES) },
                                        onOpenFavorites = { navigateToTab(PlexoTab.FAVORITES) },
                                        completedDownloadsCount = downloads.count { it.status == com.example.model.DownloadStatus.COMPLETED.name },
                                        onOpenDownloads = { showDownloadsScreen = true },
                                        onOpenQrPairing = { openQrModal(QrSheetTab.PAIR_SHOW) },
                                        onOpenShareAppQr = { openQrModal(QrSheetTab.SHARE_APP) },
                                        onOpenSpeedTest = { showSpeedTestScreen = true },
                                        onOpenScreenCast = if (!isTvDevice) ({ showScreenCastSheet = true }) else null,
                                        onOpenSettings = { showSettingsScreen = true },
                                        onSwitchServer = performLogout,
                                        onExitApp = performExitApp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        selectedPerson?.let { personCredits ->
            PersonFilmographySheet(
                personCredits = personCredits,
                strings = strings,
                favoriteIds = favoriteIds,
                watchedIds = watchedIds,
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
                    val leavingKidsWithPin = activeProfileMode == PlexoProfileMode.KIDS &&
                        CategoryOrderHelper.resolveProfileMode(target) != PlexoProfileMode.KIDS &&
                        parentalPin.length == 4
                    if (leavingKidsWithPin) {
                        showProfileSheet = false
                        pinDialogError = null
                        pendingEnterFromModeSelector = false
                        pendingSwitchProfileId = targetId
                    } else {
                        viewModel.selectProfile(targetId)
                    }
                },
                onAddProfile = viewModel::addProfile,
                onOpenModeSelector = viewModel::openModeSelector,
                onDismiss = { showProfileSheet = false },
            )
        }

        pendingUnlockCategory?.let { targetCat ->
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

        pendingSwitchProfileId?.let { targetId ->
            ParentalPinDialog(
                strings = strings,
                title = strings.enterPinTitle,
                subtitle = strings.kidsModeBannerTitle,
                errorMessage = pinDialogError,
                onSubmitPin = { entered ->
                    if (viewModel.verifyParentalPin(entered)) {
                        if (pendingEnterFromModeSelector) {
                            currentTab = PlexoTab.HOME
                            viewModel.selectProfileAndEnter(targetId)
                        } else {
                            viewModel.selectProfile(targetId)
                        }
                        pendingEnterFromModeSelector = false
                        pendingSwitchProfileId = null
                        pinDialogError = null
                    } else {
                        pinDialogError = strings.pinMismatchError
                    }
                },
                onDismiss = {
                    pendingEnterFromModeSelector = false
                    pendingSwitchProfileId = null
                    pinDialogError = null
                },
            )
        }

        if (showNotificationsSheet) {
            val posterByMediaId = remember(notifications, fullCatalog) {
                val needed = notifications.mapNotNull { it.mediaId.takeIf(String::isNotBlank) }.toSet()
                if (needed.isEmpty()) emptyMap()
                else fullCatalog.asSequence()
                    .filter { it.id in needed }
                    .mapNotNull { item ->
                        val url = item.posterUrl.ifBlank { item.backdropUrl }
                        if (url.isNotBlank()) item.id to url else null
                    }
                    .toMap()
            }
            NotificationsSheet(
                strings = strings,
                notifications = notifications,
                adminMessages = adminMessages,
                posterByMediaId = posterByMediaId,
                onCheckNewReleases = viewModel::triggerReleaseCheckNotification,
                onDismiss = { showNotificationsSheet = false },
            )
        }

        if (showScreenCastSheet) {
            ScreenCastSheet(
                strings = strings,
                onDismiss = { showScreenCastSheet = false },
            )
        }

        if (showQrPairingSheet) {
            QrPairingSheet(
                strings = strings,
                state = qrPairingState,
                isSignedIn = activeServerId != null,
                initialTab = qrInitialTab,
                onImportPayload = { raw ->
                    val activationBinding = ControlPanelService.parseActivationDeepLink(raw)
                    if (activationBinding != null) {
                        viewModel.activateFromDeepLink(activationBinding) {
                            currentTab = PlexoTab.HOME
                            showQrPairingSheet = false
                        }
                    } else {
                        viewModel.importQrPayload(raw) {
                            currentTab = PlexoTab.HOME
                            showQrPairingSheet = false
                        }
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

        val availableUpdate = appUpdateInfo
        if (appUpdateDialogVisible && availableUpdate != null && availableUpdate.isUpdateAvailable && activePlayback == null) {
            val isUpdateBusy = inAppUpdateState is InAppUpdateState.Downloading ||
                inAppUpdateState is InAppUpdateState.Verifying ||
                inAppUpdateState is InAppUpdateState.Installing
            AlertDialog(
                onDismissRequest = {
                    if (!isUpdateBusy) viewModel.dismissAppUpdateDialog()
                },
                containerColor = ElevatedSlate,
                titleContentColor = TextPrimary,
                textContentColor = TextSecondary,
                shape = MaterialTheme.shapes.large,
                title = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val headerIcon = when (inAppUpdateState) {
                            is InAppUpdateState.Success -> Icons.Default.CheckCircle
                            is InAppUpdateState.Error, is InAppUpdateState.SignatureConflict -> Icons.Default.Warning
                            is InAppUpdateState.NeedsInstallPermission -> Icons.Default.Security
                            else -> Icons.Default.Download
                        }
                        val headerTint = when (inAppUpdateState) {
                            is InAppUpdateState.Error, is InAppUpdateState.SignatureConflict -> Color(0xFFFF6B6B)
                            is InAppUpdateState.NeedsInstallPermission -> RoyalGold
                            else -> LiveEmerald
                        }
                        Icon(headerIcon, contentDescription = null, tint = headerTint)
                        Text(
                            text = strings.appUpdateAvailableTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                        )
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "${strings.currentVersionLabel}: v${availableUpdate.currentVersionName} (${availableUpdate.currentVersionCode})",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Text(
                            text = buildString {
                                append("${strings.newVersionLabel}: v${availableUpdate.latestVersionName}")
                                availableUpdate.latestVersionCode?.let { append(" ($it)") }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = LiveEmerald,
                        )
                        val showAppCloseNotice = isPreparingToCloseForUpdate ||
                            inAppUpdateState is InAppUpdateState.Idle ||
                            inAppUpdateState is InAppUpdateState.Downloading ||
                            inAppUpdateState is InAppUpdateState.Verifying ||
                            inAppUpdateState is InAppUpdateState.Installing ||
                            inAppUpdateState is InAppUpdateState.WaitingUserConfirmation
                        if (showAppCloseNotice) {
                            Surface(
                                color = RoyalGold.copy(alpha = if (isPreparingToCloseForUpdate) 0.24f else 0.12f),
                                border = BorderStroke(
                                    width = if (isPreparingToCloseForUpdate) 1.5.dp else 1.dp,
                                    color = RoyalGold.copy(alpha = if (isPreparingToCloseForUpdate) 0.9f else 0.55f),
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("app_update_close_warning_banner"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = if (isPreparingToCloseForUpdate) {
                                            strings.updateClosingNowMessage
                                        } else {
                                            strings.updateAppWillCloseTitle
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = RoyalGold,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                    Text(
                                        text = strings.updateAppWillCloseWarning,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                    )
                                }
                            }
                        }
                        when (val uState = inAppUpdateState) {
                            InAppUpdateState.Idle -> {
                                if (availableUpdate.releaseNotes.isNotBlank()) {
                                    Text(
                                        text = availableUpdate.releaseNotes.take(260),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                OutlinedButton(
                                    onClick = {
                                        viewModel.dismissAppUpdateDialog()
                                        openQrModal(QrSheetTab.SHARE_APP)
                                    },
                                    border = BorderStroke(1.dp, BorderSubtle),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .tvFocusHighlight(MaterialTheme.shapes.medium)
                                        .testTag("app_update_qr_button"),
                                ) {
                                    Icon(Icons.Default.QrCode2, contentDescription = null, tint = RoyalGold)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.shareLinkAction, color = RoyalGold)
                                }
                                TextButton(
                                    onClick = viewModel::skipCurrentAppUpdate,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .tvFocusHighlight(MaterialTheme.shapes.medium)
                                        .testTag("app_update_skip_button"),
                                ) {
                                    Text(strings.skipVersionAction, color = TextSecondary)
                                }
                            }

                            is InAppUpdateState.Downloading -> {
                                Text(
                                    text = strings.updateDownloadingLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RoyalGold,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (uState.totalBytes > 0L) {
                                    LinearProgressIndicator(
                                        progress = { uState.progress.coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .testTag("app_update_progress_bar"),
                                        color = LiveEmerald,
                                        trackColor = MidnightSurface,
                                        strokeCap = StrokeCap.Round,
                                    )
                                    val dlMb = uState.downloadedBytes / (1024f * 1024f)
                                    val totMb = uState.totalBytes / (1024f * 1024f)
                                    val pct = (uState.progress * 100f).toInt().coerceIn(0, 100)
                                    Text(
                                        text = String.format(java.util.Locale.US, "%d%%  (%.1f / %.1f MB)", pct, dlMb, totMb),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .testTag("app_update_progress_bar"),
                                        color = LiveEmerald,
                                        trackColor = MidnightSurface,
                                        strokeCap = StrokeCap.Round,
                                    )
                                }
                            }

                            InAppUpdateState.Verifying -> {
                                Text(
                                    text = strings.updateVerifyingLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RoyalGold,
                                )
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp),
                                    color = RoyalGold,
                                    trackColor = MidnightSurface,
                                    strokeCap = StrokeCap.Round,
                                )
                            }

                            InAppUpdateState.Installing -> {
                                Text(
                                    text = strings.updateInstallingLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LiveEmerald,
                                )
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp),
                                    color = LiveEmerald,
                                    trackColor = MidnightSurface,
                                    strokeCap = StrokeCap.Round,
                                )
                            }

                            InAppUpdateState.WaitingUserConfirmation -> {
                                Text(
                                    text = strings.updateWaitingConfirmHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LiveEmerald,
                                )
                                OutlinedButton(
                                    onClick = {
                                        android.widget.Toast.makeText(
                                            context,
                                            strings.updateClosingNowMessage,
                                            android.widget.Toast.LENGTH_LONG,
                                        ).show()
                                        viewModel.setPreparingToCloseForUpdate(true)
                                        viewModel.launchFileProviderFallbackInstall(context)
                                    },
                                    border = BorderStroke(1.dp, BorderSubtle),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .tvFocusHighlight(MaterialTheme.shapes.medium)
                                        .testTag("app_update_fallback_installer_button"),
                                ) {
                                    Text(strings.updateTrySystemInstallerAction, color = RoyalGold)
                                }
                            }

                            is InAppUpdateState.NeedsInstallPermission -> {
                                Text(
                                    text = strings.updatePermissionHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RoyalGold,
                                )
                            }

                            is InAppUpdateState.SignatureConflict -> {
                                Text(
                                    text = uState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFFF8A8A),
                                )
                                Text(
                                    text = strings.updateSignatureConflictGuide,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                                if (!uState.exportedFileName.isNullOrBlank()) {
                                    Text(
                                        text = "${strings.updateSavedToDownloadsLabel} ${uState.exportedFileName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = LiveEmerald,
                                    )
                                }
                                OutlinedButton(
                                    onClick = { viewModel.launchFileProviderFallbackInstall(context) },
                                    border = BorderStroke(1.dp, BorderSubtle),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .tvFocusHighlight(MaterialTheme.shapes.medium)
                                        .testTag("app_update_conflict_fallback_button"),
                                ) {
                                    Text(strings.updateTrySystemInstallerAction, color = RoyalGold)
                                }
                            }

                            is InAppUpdateState.Success -> {
                                Text(
                                    text = uState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LiveEmerald,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            is InAppUpdateState.Error -> {
                                Text(
                                    text = uState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFFF8A8A),
                                )
                                if (uState.canTryFileProvider) {
                                    OutlinedButton(
                                        onClick = { viewModel.launchFileProviderFallbackInstall(context) },
                                        border = BorderStroke(1.dp, BorderSubtle),
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .tvFocusHighlight(MaterialTheme.shapes.medium)
                                            .testTag("app_update_fallback_installer_button"),
                                    ) {
                                        Text(strings.updateTrySystemInstallerAction, color = RoyalGold)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    when (inAppUpdateState) {
                        InAppUpdateState.Idle -> {
                            Button(
                                onClick = { viewModel.startInAppUpdate(availableUpdate) },
                                colors = ButtonDefaults.buttonColors(containerColor = LiveEmerald),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .tvFocusHighlight(MaterialTheme.shapes.medium)
                                    .testTag("app_update_download_button"),
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, tint = ObsidianBlack)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.downloadUpdateAction, color = ObsidianBlack, fontWeight = FontWeight.Bold)
                            }
                        }

                        is InAppUpdateState.NeedsInstallPermission -> {
                            Button(
                                onClick = { viewModel.openInstallPermissionSettings(context) },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .tvFocusHighlight(MaterialTheme.shapes.medium)
                                    .testTag("app_update_grant_permission_button"),
                            ) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = ObsidianBlack)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.updateGrantPermissionAction, color = ObsidianBlack, fontWeight = FontWeight.Bold)
                            }
                        }

                        is InAppUpdateState.SignatureConflict -> {
                            Button(
                                onClick = { viewModel.uninstallConflictingBuild(context) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF6B6B)),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .tvFocusHighlight(MaterialTheme.shapes.medium)
                                    .testTag("app_update_uninstall_old_button"),
                            ) {
                                Text(strings.updateUninstallAndReinstallAction, color = ObsidianBlack, fontWeight = FontWeight.Bold)
                            }
                        }

                        is InAppUpdateState.Error -> {
                            Button(
                                onClick = { viewModel.startInAppUpdate(availableUpdate) },
                                colors = ButtonDefaults.buttonColors(containerColor = LiveEmerald),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .tvFocusHighlight(MaterialTheme.shapes.medium)
                                    .testTag("app_update_retry_button"),
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = ObsidianBlack)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.downloadUpdateAction, color = ObsidianBlack, fontWeight = FontWeight.Bold)
                            }
                        }

                        is InAppUpdateState.Success -> {
                            Button(
                                onClick = viewModel::dismissAppUpdateDialog,
                                colors = ButtonDefaults.buttonColors(containerColor = LiveEmerald),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.tvFocusHighlight(MaterialTheme.shapes.medium),
                            ) {
                                Text(if (strings.isArabic) "تم" else "Done", color = ObsidianBlack, fontWeight = FontWeight.Bold)
                            }
                        }

                        else -> Unit
                    }
                },
                dismissButton = {
                    if (!isUpdateBusy && inAppUpdateState !is InAppUpdateState.Success) {
                        TextButton(
                            onClick = viewModel::dismissAppUpdateDialog,
                            modifier = Modifier
                                .tvFocusHighlight(MaterialTheme.shapes.medium)
                                .testTag("app_update_later_button"),
                        ) {
                            Text(strings.remindLaterAction, color = TextPrimary)
                        }
                    }
                },
            )
        }

        val activeAdminAlert = activeAdminBannerMessage
        AnimatedVisibility(
            visible = activeAdminAlert != null && !isInPipMode,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 20.dp),
        ) {
            activeAdminAlert?.let { msg ->
                val isUrgent = msg.priority.equals("URGENT", ignoreCase = true)
                val accent = if (isUrgent) PlexoCrimson else ElectricSky
                Surface(
                    color = MidnightSurface.copy(alpha = 0.97f),
                    border = BorderStroke(1.8.dp, accent),
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 14.dp,
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth()
                        .testTag("admin_message_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            color = accent.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = strings.adminAlertBannerTitle,
                                    tint = accent,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = strings.adminAlertBannerTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = msg.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = RoyalGold,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = msg.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                            )
                        }
                        Button(
                            onClick = viewModel::dismissActiveAdminBanner,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(RoundedCornerShape(12.dp))
                                .testTag("admin_message_dismiss"),
                        ) {
                            Text(
                                text = strings.dismissAlertAction,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        val screensaverPool = latestCatalogShowcase.ifEmpty {
            unlockedVisibleCatalog.filter { it.type != MediaType.LIVE }.take(14)
        }
        if ((isScreensaverActive || manualScreensaverPreview) &&
            activePlayback == null &&
            !isInPipMode &&
            screensaverPool.isNotEmpty()
        ) {
            PlexoScreensaverOverlay(
                items = screensaverPool,
                slideDurationSeconds = screensaverSlideSeconds,
                weatherInfo = weatherInfo,
                strings = strings,
                onDismiss = {
                    lastInteractionMs = System.currentTimeMillis()
                    isScreensaverActive = false
                    manualScreensaverPreview = false
                },
            )
        }

        val startupBackdropPosters = remember(latestCatalogShowcase, unlockedVisibleCatalog) {
            val source = if (latestCatalogShowcase.isNotEmpty()) {
                latestCatalogShowcase
            } else {
                unlockedVisibleCatalog.filter { it.type != MediaType.LIVE }
            }
            source.asSequence()
                .mapNotNull { it.posterUrl.takeIf(String::isNotBlank) }
                .distinct()
                .take(12)
                .toList()
        }

        AnimatedVisibility(
            visible = !isAppStartupReady,
            exit = fadeOut(animationSpec = tween(durationMillis = 420)),
        ) {
            PlexoStartupSplashOverlay(
                strings = strings,
                progress = startupProgress,
                stageIndex = startupStage,
                posterUrls = startupBackdropPosters,
                occasion = activeSeasonalOccasion,
            )
        }

        val pendingCrash = lastCrashReport
        if (isAppStartupReady && pendingCrash != null && activePlayback == null) {
            AlertDialog(
                onDismissRequest = {
                    PlexoApplication.clearLastCrashReport(context)
                    lastCrashReport = null
                },
                containerColor = ElevatedSlate,
                titleContentColor = TextPrimary,
                textContentColor = TextSecondary,
                title = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = RoyalGold,
                        )
                        Text(
                            text = if (strings.isArabic) "تقرير إغلاق سابق" else "Previous Crash Report",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (strings.isArabic) {
                                "تم رصد خطأ تسبب في إغلاق التطبيق سابقاً. يمكنك نسخ التقرير لمشاركته وحله فوراً:"
                            } else {
                                "A previous error caused the app to close. Copy the report below to fix it right away:"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Surface(
                            color = ObsidianBlack,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = pendingCrash.message + "\n" + pendingCrash.stackTrace.take(900),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFB4B4),
                                modifier = Modifier
                                    .padding(10.dp)
                                    .testTag("crash_report_text"),
                            )
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            runCatching {
                                val cm = context.getSystemService(android.content.ClipboardManager::class.java)
                                cm?.setPrimaryClip(
                                    android.content.ClipData.newPlainText(
                                        "plexo_crash",
                                        pendingCrash.toCopyableText(),
                                    )
                                )
                                Toast.makeText(
                                    context,
                                    if (strings.isArabic) "تم نسخ التقرير" else "Report copied",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = Color(0xFF7CE8FF),
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                            .testTag("crash_report_copy_button"),
                    ) {
                        Text(
                            text = if (strings.isArabic) "نسخ التقرير" else "Copy Report",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            PlexoApplication.clearLastCrashReport(context)
                            lastCrashReport = null
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PlexoCrimson,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                            .testTag("crash_report_dismiss_button"),
                    ) {
                        Text(
                            text = if (strings.isArabic) "حسناً" else "Dismiss",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                },
            )
        }
        }
    }
    }
}

@Composable
private fun PlexoStartupSplashOverlay(
    strings: com.example.localization.PlexoStrings,
    progress: Float,
    stageIndex: Int,
    posterUrls: List<String> = emptyList(),
    occasion: com.example.ui.theme.SeasonalOccasion = com.example.ui.theme.LocalSeasonalOccasion.current,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0.05f, 1f),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "startup_splash_progress",
    )
    val logoTransition = rememberInfiniteTransition(label = "startup_logo_pulse")
    val logoPulseState = logoTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "startup_logo_scale",
    )
    val haloAlphaState = logoTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "startup_halo_alpha",
    )
    val stageLabel = when (stageIndex) {
        0 -> strings.startingAppLoadingPrefs
        else -> strings.startingAppLoadingLibrary
    }
    val isSeasonal = occasion != com.example.ui.theme.SeasonalOccasion.NONE
    val haloColorA = if (isSeasonal) occasion.primaryAccent else PlexoCrimson
    val haloColorB = if (isSeasonal) occasion.glowTop else ElectricSky

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag("startup_splash_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedMoviesBackdrop(
            posterUrls = posterUrls,
            scrimAlpha = 0.56f,
            posterAlpha = 0.92f,
            showAmbientSpotlight = true,
            modifier = Modifier.fillMaxSize(),
        )
        com.example.ui.components.SeasonalAmbientOverlay(
            modifier = Modifier.fillMaxSize(),
            occasion = occasion,
        )

        Surface(
            color = ObsidianBlack.copy(alpha = 0.68f),
            border = BorderStroke(
                1.4.dp,
                if (isSeasonal) {
                    occasion.logoBorderBrush()
                } else {
                    Brush.linearGradient(
                        listOf(
                            ElectricSky.copy(alpha = 0.72f),
                            RoyalGold.copy(alpha = 0.65f),
                            PlexoCrimson.copy(alpha = 0.78f),
                        )
                    )
                },
            ),
            shape = MaterialTheme.shapes.extraLarge,
            shadowElevation = 18.dp,
            modifier = Modifier
                .widthIn(max = 420.dp)
                .padding(24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .graphicsLayer {
                                val p = logoPulseState.value
                                scaleX = p * 1.1f
                                scaleY = p * 1.1f
                                alpha = haloAlphaState.value
                            }
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        haloColorA.copy(alpha = 0.62f),
                                        haloColorB.copy(alpha = 0.25f),
                                        Color.Transparent,
                                    )
                                )
                            ),
                    )
                    com.example.ui.components.SeasonalPlexoLogo(
                        size = 86.dp,
                        occasion = occasion,
                        cornerRadius = 23.dp,
                        modifier = Modifier.graphicsLayer {
                            val s = logoPulseState.value
                            scaleX = s
                            scaleY = s
                        },
                    )
                }

                Text(
                    text = "PLEXO 4K",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                )

                com.example.ui.components.SeasonalGreetingPill(
                    isArabic = strings.isArabic,
                    occasion = occasion,
                    useFullGreeting = true,
                )

                Text(
                    text = strings.startingAppTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isSeasonal) occasion.glowTop else RoyalGold,
                )

                Text(
                    text = stageLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = LiveEmerald,
                    trackColor = ElevatedSlate.copy(alpha = 0.72f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .testTag("startup_splash_progress_bar"),
                )

                Text(
                    text = "${(animatedProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalGold,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
