package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.ProfileCategoryConfigEntity
import com.example.data.local.UserProfileEntity
import com.example.localization.PlexoStrings
import com.example.model.AppLanguage
import com.example.model.AppUpdateInfo
import com.example.model.CategoryOrderHelper
import com.example.model.HomeSectionVisibility
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.PicturePreset
import com.example.model.PlayerEngineMode
import com.example.model.PlexoAppTheme
import com.example.model.RemoteColorAction
import com.example.model.RemoteColorButton
import com.example.model.RemoteColorShortcutsConfig
import com.example.model.ServerSpeedReport
import com.example.model.ServerUpdateInterval
import com.example.ui.components.AquaButton
import com.example.ui.components.AquaStyle
import com.example.ui.components.aquaGlassBorder
import com.example.ui.components.ParentalPinDialog
import com.example.ui.components.ThemeArtworkBadge
import com.example.ui.components.tvFocusHighlight
import com.example.ui.state.SettingsCursorState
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
import com.example.ui.theme.PlexoThemeCatalog
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThemeCardStyle
import com.example.ui.theme.ThemeHeroStyle
import com.example.ui.theme.ThemeNavPlacement
import com.example.ui.theme.VibrantViolet

private enum class SettingsSection {
    ACCOUNT,
    HOME,
    AUDIO,
    PLAYER,
    THEMES,
    REMOTE,
    CHANNELS,
    NETWORK,
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AppSettingsScreen(
    strings: PlexoStrings,
    appLanguage: AppLanguage,
    selectedTheme: PlexoAppTheme = PlexoAppTheme.CRIMSON_CINEMA,
    seasonalThemeMode: String = com.example.ui.theme.SeasonalThemeManager.MODE_AUTO,
    activeSeasonalOccasion: com.example.ui.theme.SeasonalOccasion = com.example.ui.theme.SeasonalOccasion.NONE,
    activeProfile: UserProfileEntity?,
    profiles: List<UserProfileEntity>,
    fullCatalog: List<MediaItem>,
    categoryConfigs: List<ProfileCategoryConfigEntity>,
    notificationsEnabled: Boolean,
    notifMoviesEnabled: Boolean = true,
    notifSeriesEnabled: Boolean = true,
    notifNewMoviesEnabled: Boolean = true,
    notifNewEpisodesEnabled: Boolean = true,
    serverUpdateInterval: ServerUpdateInterval = ServerUpdateInterval.EVERY_12_HOURS,
    isRefreshingCatalog: Boolean,
    serverSyncProgress: com.example.data.ServerSyncProgress = com.example.data.ServerSyncProgress(),
    refreshMessage: String?,
    serverSpeedReport: ServerSpeedReport = ServerSpeedReport(),
    parentalPin: String = "",
    lockedCategories: Set<String> = emptySet(),
    playerEngine: PlayerEngineMode = PlayerEngineMode.EXOPLAYER,
    remoteShortcuts: RemoteColorShortcutsConfig = RemoteColorShortcutsConfig(),
    appUpdateInfo: AppUpdateInfo? = null,
    isCheckingAppUpdate: Boolean = false,
    appUpdateStatusMessage: String? = null,
    deviceMacAddress: String = "",
    deviceActivationKey: String = "",
    controlPanelRemoteUrl: String = "",
    screensaverEnabled: Boolean = true,
    screensaverIdleSeconds: Int = 120,
    screensaverSlideSeconds: Int = 8,
    homeVisibility: HomeSectionVisibility = HomeSectionVisibility(),
    networkProtectionConfig: com.example.model.NetworkProtectionConfig = com.example.model.NetworkProtectionConfig(),
    networkProtectionStatus: com.example.model.NetworkProtectionStatus = com.example.model.NetworkProtectionStatus(),
    cursorState: SettingsCursorState = remember { SettingsCursorState() },
    onUpdateNetworkProtectionConfig: (com.example.model.NetworkProtectionConfig) -> Unit = {},
    onTestNetworkProtection: () -> Unit = {},
    onRefreshSystemVpnStatus: () -> Unit = {},
    onOpenSystemVpnSettings: () -> Unit = {},
    onCheckForAppUpdate: () -> Unit = {},
    onOpenAppUpdateDialog: () -> Unit = {},
    onSetScreensaverEnabled: (Boolean) -> Unit = {},
    onSetScreensaverIdleSeconds: (Int) -> Unit = {},
    onSetScreensaverSlideSeconds: (Int) -> Unit = {},
    onPreviewScreensaver: () -> Unit = {},
    onUpdateHomeVisibility: (HomeSectionVisibility) -> Unit = {},
    onBack: () -> Unit,
    onOpenProfileSwitcher: () -> Unit,
    onOpenProfileDetails: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenQrPairing: () -> Unit,
    onSaveControlPanelRemoteUrl: (String) -> Unit = {},
    onOpenShareAppQr: () -> Unit = {},
    onSaveCategoryConfigs: (MediaType, List<Pair<String, Boolean>>) -> Unit,
    onResetCategoryConfigs: (MediaType) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetAppTheme: (PlexoAppTheme) -> Unit = {},
    onSetSeasonalThemeMode: (String) -> Unit = {},
    onSetPlayerEngine: (PlayerEngineMode) -> Unit = {},
    onSetRemoteShortcut: (RemoteColorButton, RemoteColorAction) -> Unit = { _, _ -> },
    onResetRemoteShortcuts: () -> Unit = {},
    onToggleNotifications: (Boolean) -> Unit,
    onSetNotifMoviesEnabled: (Boolean) -> Unit = {},
    onSetNotifSeriesEnabled: (Boolean) -> Unit = {},
    onSetNotifNewMoviesEnabled: (Boolean) -> Unit = {},
    onSetNotifNewEpisodesEnabled: (Boolean) -> Unit = {},
    onSetServerUpdateInterval: (ServerUpdateInterval) -> Unit = {},
    onCheckNewReleases: () -> Unit,
    onRefreshServerCatalog: () -> Unit,
    onTestServerSpeed: () -> Unit = {},
    onSetParentalPin: (String) -> Unit = {},
    onClearParentalPin: () -> Unit = {},
    onToggleCategoryLock: (String) -> Unit = {},
    onUpdatePlayerDefaults: (quality: String?, preset: PicturePreset?, speed: Float?, subtitleLang: String?, audioLang: String?) -> Unit,
    onClearHistory: () -> Unit,
    onLogout: () -> Unit,
    onExitApp: () -> Unit,
) {
    val activeSection = SettingsSection.entries.firstOrNull { it.name == cursorState.activeSectionName }
    val setActiveSection: (SettingsSection?) -> Unit = { next ->
        cursorState.activeSectionName = next?.name
    }
    val (restoreDashKey, dashFocusRequester) = rememberOneShotFocusRestorer(
        sessionKey = "settings_dash_${activeSection == null}",
        savedFocusKey = cursorState.lastDashboardFocusedKey,
        defaultFocusKey = "settings_group_${SettingsSection.ACCOUNT.name}",
        isReady = activeSection == null,
    )
    val rememberDashFocus: (String) -> Unit = { key ->
        cursorState.lastDashboardFocusedKey = key
    }
    val activeSecName = activeSection?.name
    val (restoreSecKey, secFocusRequester) = rememberOneShotFocusRestorer(
        sessionKey = "settings_sec_${activeSecName ?: "NONE"}",
        savedFocusKey = activeSecName?.let { cursorState.sectionFocusedKeys[it] },
        defaultFocusKey = "settings_back_button",
        isReady = activeSection != null,
    )
    val rememberSecFocus: (String) -> Unit = { key ->
        activeSecName?.let { cursorState.sectionFocusedKeys[it] = key }
    }

    BackHandler {
        if (activeSection != null) setActiveSection(null) else onBack()
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onCheckNewReleases()
    }

    var showChannelEditorSheet by remember { mutableStateOf(false) }
    var selectedCategoryMediaType by remember { mutableStateOf(MediaType.LIVE) }
    var showParentalSheet by remember { mutableStateOf(false) }
    var showPinVerifyForParental by remember { mutableStateOf(false) }
    var showSetPinDialog by remember { mutableStateOf(false) }
    var pinVerifyError by remember { mutableStateOf<String?>(null) }
    var parentalMediaType by remember { mutableStateOf(MediaType.LIVE) }
    var expandedShortcutButton by remember { mutableStateOf<RemoteColorButton?>(null) }

    val managedCategories = remember(fullCatalog, categoryConfigs, selectedCategoryMediaType) {
        CategoryOrderHelper.mergeCategoryConfigs(fullCatalog, categoryConfigs, selectedCategoryMediaType)
    }
    val allTypeCategories = remember(fullCatalog, parentalMediaType) {
        fullCatalog
            .filter { it.type == parentalMediaType }
            .map { it.categoryName.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }

    val context = LocalContext.current
    val sectionTitle: (SettingsSection?) -> String = { sec ->
        when (sec) {
            null -> strings.appSettingsTitle
            SettingsSection.ACCOUNT -> strings.settingsCategoryAccount
            SettingsSection.HOME -> strings.settingsCategoryHome
            SettingsSection.AUDIO -> strings.settingsCategoryAudio
            SettingsSection.PLAYER -> strings.settingsCategoryPlayer
            SettingsSection.THEMES -> strings.settingsCategoryThemes
            SettingsSection.REMOTE -> strings.settingsCategoryRemote
            SettingsSection.CHANNELS -> strings.settingsCategoryChannels
            SettingsSection.NETWORK -> strings.settingsCategoryNetwork
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            PlexoCrimson.copy(alpha = 0.2f),
                            VibrantViolet.copy(alpha = 0.14f),
                            MidnightSurface,
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    if (activeSection != null) setActiveSection(null) else onBack()
                },
                modifier = Modifier
                    .let {
                        if (activeSection != null) {
                            it.rememberPageFocus("settings_back_button", restoreSecKey, secFocusRequester, rememberSecFocus)
                        } else {
                            it.rememberPageFocus("settings_back_button", restoreDashKey, dashFocusRequester, rememberDashFocus)
                        }
                    }
                    .tvFocusHighlight(CircleShape)
                    .testTag("settings_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary,
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = sectionTitle(activeSection),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = { showChannelEditorSheet = true },
                modifier = Modifier
                    .size(48.dp)
                    .tvFocusHighlight(CircleShape)
                    .testTag("settings_edit_channels_header_icon"),
            ) {
                Icon(
                    imageVector = Icons.Default.LiveTv,
                    contentDescription = strings.editChannelsTitle,
                    tint = RoyalGold,
                )
            }
        }

        if (activeSection == null) {
            val activeThemeSpec = remember(selectedTheme) { PlexoThemeCatalog.resolve(selectedTheme) }
            val crimsonAccent = PlexoCrimson
            val goldAccent = RoyalGold
            val emeraldAccent = LiveEmerald
            val skyAccent = ElectricSky
            val violetAccent = VibrantViolet
            val sectionGroups = remember(
                strings,
                activeProfile,
                playerEngine,
                activeThemeSpec,
                lockedCategories,
                appUpdateInfo,
                homeVisibility,
                crimsonAccent,
                goldAccent,
                emeraldAccent,
                skyAccent,
                violetAccent,
            ) {
                listOf(
                    Triple(
                        SettingsSection.ACCOUNT,
                        Icons.Default.Person,
                        Triple(
                            strings.settingsCategoryAccount,
                            activeProfile?.name ?: "Plexo Viewer",
                            crimsonAccent,
                        ),
                    ),
                    Triple(
                        SettingsSection.HOME,
                        Icons.Default.Home,
                        Triple(
                            strings.settingsCategoryHome,
                            "${homeVisibility.enabledCount()} / ${HomeSectionVisibility.TOTAL_SECTIONS}",
                            emeraldAccent,
                        ),
                    ),
                    Triple(
                        SettingsSection.AUDIO,
                        Icons.Default.Audiotrack,
                        Triple(
                            strings.settingsCategoryAudio,
                            "${activeProfile?.defaultAudioLang ?: "ar"} • ${activeProfile?.defaultSubtitleLang ?: "ar"}",
                            emeraldAccent,
                        ),
                    ),
                    Triple(
                        SettingsSection.PLAYER,
                        Icons.Default.PlayArrow,
                        Triple(
                            strings.settingsCategoryPlayer,
                            "${playerEngine.name} • ${activeProfile?.defaultQuality ?: "Auto"} • ${activeProfile?.picturePreset ?: PicturePreset.STANDARD.name}",
                            skyAccent,
                        ),
                    ),
                    Triple(
                        SettingsSection.THEMES,
                        Icons.Default.Palette,
                        Triple(
                            strings.settingsCategoryThemes,
                            if (strings.isArabic) activeThemeSpec.titleAr else activeThemeSpec.titleEn,
                            violetAccent,
                        ),
                    ),
                    Triple(
                        SettingsSection.REMOTE,
                        Icons.Default.SettingsRemote,
                        Triple(
                            strings.settingsCategoryRemote,
                            if (strings.isArabic) "أزرار الألوان 4" else "4 Color Keys",
                            emeraldAccent,
                        ),
                    ),
                    Triple(
                        SettingsSection.CHANNELS,
                        Icons.Default.LiveTv,
                        Triple(
                            strings.settingsCategoryChannels,
                            if (lockedCategories.isNotEmpty()) "${lockedCategories.size} PIN" else strings.editChannelsTitle,
                            goldAccent,
                        ),
                    ),
                    Triple(
                        SettingsSection.NETWORK,
                        Icons.Default.Shield,
                        Triple(
                            strings.settingsCategoryNetwork,
                            when {
                                networkProtectionStatus.isSystemVpnActive -> if (strings.isArabic) "VPN متصل" else "VPN ON"
                                networkProtectionConfig.mode == com.example.model.AntiBlockMode.DOH_ANTI_BLOCK -> "DoH • ON"
                                networkProtectionConfig.isProxyConfigured -> networkProtectionConfig.proxyProtocol.name
                                appUpdateInfo?.isUpdateAvailable == true -> "v${appUpdateInfo.latestVersionName}"
                                else -> "v${BuildConfig.VERSION_NAME}"
                            },
                            if (networkProtectionStatus.isSystemVpnActive ||
                                networkProtectionConfig.mode == com.example.model.AntiBlockMode.DOH_ANTI_BLOCK ||
                                networkProtectionConfig.isProxyConfigured
                            ) emeraldAccent else skyAccent,
                        ),
                    ),
                )
            }

            LazyColumn(
                state = cursorState.dashboardListState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("settings_icon_dashboard"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "settings_category_grid") {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val cols = when {
                            maxWidth >= 780.dp -> 4
                            maxWidth >= 480.dp -> 3
                            else -> 2
                        }
                        val chunkedRows = sectionGroups.chunked(cols)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            chunkedRows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    rowItems.forEach { (sec, icon, meta) ->
                                        val (title, subtitle, accent) = meta
                                        val groupKey = "settings_group_${sec.name}"
                                        Surface(
                                            onClick = {
                                                cursorState.lastDashboardFocusedKey = groupKey
                                                setActiveSection(sec)
                                            },
                                            color = MidnightSurface,
                                            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                                            shape = MaterialTheme.shapes.large,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(128.dp)
                                                .rememberPageFocus(groupKey, restoreDashKey, dashFocusRequester, rememberDashFocus)
                                                .tvFocusHighlight(MaterialTheme.shapes.large, borderColor = accent)
                                                .testTag(groupKey),
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(14.dp),
                                                verticalArrangement = Arrangement.SpaceBetween,
                                                horizontalAlignment = Alignment.Start,
                                            ) {
                                                ThemeArtworkBadge(
                                                    icon = icon,
                                                    contentDescription = title,
                                                    tint = accent,
                                                    iconStyle = LocalPlexoPalette.current.iconStyle,
                                                    secondaryTint = LocalPlexoPalette.current.secondary,
                                                    badgeSize = 46.dp,
                                                    iconSize = 24.dp,
                                                )
                                                Column {
                                                    Text(
                                                        text = title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = TextPrimary,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = subtitle,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = accent,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    repeat(cols - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Logout & Exit Actions right on Dashboard
                item(key = "settings_dashboard_session_actions") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xDD072034)),
                        border = aquaGlassBorder(ErrorRose, width = 1.3.dp, alpha = 0.65f),
                        shape = RoundedCornerShape(22.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AquaButton(
                                onClick = onLogout,
                                style = AquaStyle.AMBER,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .rememberPageFocus("logout_button", restoreDashKey, dashFocusRequester, rememberDashFocus)
                                    .testTag("logout_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = Color(0xFF1A1002))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.logoutButton, color = Color(0xFF1A1002), fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            AquaButton(
                                onClick = onExitApp,
                                style = AquaStyle.CORAL,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .rememberPageFocus("exit_app_button", restoreDashKey, dashFocusRequester, rememberDashFocus)
                                    .testTag("exit_app_button"),
                            ) {
                                Icon(Icons.Default.PowerSettingsNew, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.exitAppButton, color = Color.White, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        } else {
        LazyColumn(
            state = cursorState.sectionListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 0. Home Page Visibility Customization
            if (activeSection == SettingsSection.HOME) {
            item(key = "settings_home_visibility") {
                @Composable
                fun HomeVisibilityRow(
                    title: String,
                    subtitle: String,
                    checked: Boolean,
                    tag: String,
                    onToggle: (Boolean) -> Unit,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElevatedSlate.copy(alpha = 0.7f))
                            .clickable { onToggle(!checked) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = checked,
                            onCheckedChange = onToggle,
                            colors = SwitchDefaults.colors(checkedTrackColor = LiveEmerald),
                            modifier = Modifier
                                .tvFocusHighlight(RoundedCornerShape(16.dp))
                                .testTag(tag),
                        )
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("settings_home_visibility_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Home, contentDescription = null, tint = LiveEmerald)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = strings.settingsCategoryHome,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = strings.settingsHomeSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }

                        HorizontalDivider(color = BorderSubtle)

                        HomeVisibilityRow(
                            title = strings.homeToggleWeatherClock,
                            subtitle = strings.homeToggleWeatherClockDesc,
                            checked = homeVisibility.showWeatherClock,
                            tag = "home_toggle_weather_clock",
                        ) { onUpdateHomeVisibility(homeVisibility.copy(showWeatherClock = it)) }

                        HomeVisibilityRow(
                            title = strings.homeToggleSubscriptionInfo,
                            subtitle = strings.homeToggleSubscriptionInfoDesc,
                            checked = homeVisibility.showSubscriptionInfo,
                            tag = "home_toggle_subscription_info",
                        ) { onUpdateHomeVisibility(homeVisibility.copy(showSubscriptionInfo = it)) }

                        HomeVisibilityRow(
                            title = strings.homeToggleSeasonalDecor,
                            subtitle = strings.homeToggleSeasonalDecorDesc,
                            checked = homeVisibility.showSeasonalDecor,
                            tag = "home_toggle_seasonal_decor",
                        ) { onUpdateHomeVisibility(homeVisibility.copy(showSeasonalDecor = it)) }

                        HomeVisibilityRow(
                            title = strings.homeToggleAmbientBackdrop,
                            subtitle = strings.homeToggleAmbientBackdropDesc,
                            checked = homeVisibility.showAmbientBackdrop,
                            tag = "home_toggle_ambient_backdrop",
                        ) { onUpdateHomeVisibility(homeVisibility.copy(showAmbientBackdrop = it)) }

                        HomeVisibilityRow(
                            title = strings.homeToggleHeroSpotlight,
                            subtitle = strings.homeToggleHeroSpotlightDesc,
                            checked = homeVisibility.showHeroSpotlight,
                            tag = "home_toggle_hero_spotlight",
                        ) { onUpdateHomeVisibility(homeVisibility.copy(showHeroSpotlight = it)) }

                        HomeVisibilityRow(
                            title = strings.homeToggleHeroPoster,
                            subtitle = strings.homeToggleHeroPosterDesc,
                            checked = homeVisibility.showHeroPoster,
                            tag = "home_toggle_hero_poster",
                        ) { onUpdateHomeVisibility(homeVisibility.copy(showHeroPoster = it)) }

                        HomeVisibilityRow(
                            title = strings.homeToggleSportsHub,
                            subtitle = strings.homeToggleSportsHubDesc,
                            checked = homeVisibility.showSportsHub,
                            tag = "home_toggle_sports_hub",
                        ) { onUpdateHomeVisibility(homeVisibility.copy(showSportsHub = it)) }

                        HomeVisibilityRow(
                            title = strings.homeToggleQuickAccess,
                            subtitle = strings.homeToggleQuickAccessDesc,
                            checked = homeVisibility.showQuickAccess,
                            tag = "home_toggle_quick_access",
                        ) { onUpdateHomeVisibility(homeVisibility.copy(showQuickAccess = it)) }

                        Surface(
                            color = LiveEmerald.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (strings.isArabic) {
                                    "ملاحظة: عند تفعيل وضع الرياضة، يظهر جدول الأحداث الرياضية المباشر تلقائياً مكان قسم أحدث الإضافات."
                                } else {
                                    "Note: In Sports Mode, the live Sports Events Schedule automatically replaces Latest Additions."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary.copy(alpha = 0.9f),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        OutlinedButton(
                            onClick = { onUpdateHomeVisibility(HomeSectionVisibility()) },
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(RoundedCornerShape(24.dp))
                                .testTag("home_visibility_reset_btn"),
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, tint = RoyalGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.homeVisibilityResetAction, color = RoyalGold, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            }

            // 1. Account & Profiles + Phone QR Pairing
            if (activeSection == SettingsSection.ACCOUNT) {
            item(key = "settings_profiles") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    border = BorderStroke(1.dp, BorderSubtle),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color(activeProfile?.avatarColorHex ?: 0xFFFF2E55)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(activeProfile?.avatarEmoji ?: "🎬", style = MaterialTheme.typography.titleLarge)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(activeProfile?.name ?: "Plexo Viewer", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${strings.profilesSectionTitle}: ${profiles.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenProfileSwitcher,
                                modifier = Modifier
                                    .rememberPageFocus("settings_profile_switch", restoreSecKey, secFocusRequester, rememberSecFocus)
                                    .tvFocusHighlight(RoundedCornerShape(24.dp)),
                            ) {
                                Text(if (strings.isArabic) "تبديل / إضافة" else "Switch / Add")
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onOpenProfileDetails,
                                modifier = Modifier
                                    .weight(1f)
                                    .rememberPageFocus("settings_profile_lists", restoreSecKey, secFocusRequester, rememberSecFocus)
                                    .tvFocusHighlight(RoundedCornerShape(24.dp)),
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (strings.isArabic) "القوائم والسجل" else "Lists & History")
                            }
                            OutlinedButton(
                                onClick = onOpenDownloads,
                                modifier = Modifier
                                    .weight(1f)
                                    .rememberPageFocus("settings_downloads_btn", restoreSecKey, secFocusRequester, rememberSecFocus)
                                    .tvFocusHighlight(RoundedCornerShape(24.dp)),
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.navDownloads)
                            }
                        }

                        Button(
                            onClick = onOpenQrPairing,
                            colors = ButtonDefaults.buttonColors(containerColor = ElevatedSlate),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .rememberPageFocus("settings_qr_pairing_button", restoreSecKey, secFocusRequester, rememberSecFocus)
                                .tvFocusHighlight(RoundedCornerShape(24.dp))
                                .testTag("settings_qr_pairing_button"),
                        ) {
                            Icon(Icons.Default.QrCode2, contentDescription = null, tint = RoyalGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.qrPairingTitle, color = RoyalGold, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onOpenShareAppQr,
                            colors = ButtonDefaults.buttonColors(containerColor = LiveEmerald.copy(alpha = 0.16f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .rememberPageFocus("settings_share_app_qr_button", restoreSecKey, secFocusRequester, rememberSecFocus)
                                .tvFocusHighlight(RoundedCornerShape(24.dp))
                                .testTag("settings_share_app_qr_button"),
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = LiveEmerald)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.qrShareAppTitle, color = LiveEmerald, fontWeight = FontWeight.Bold)
                        }

                        Surface(
                            color = ElevatedSlate.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, ElectricSky.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_device_identity_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Tune, contentDescription = null, tint = ElectricSky, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${strings.macAddressLabel}: $deviceMacAddress  •  ID: $deviceActivationKey",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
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

            // 1A. App Themes & Shapes Selector Card
            if (activeSection == SettingsSection.THEMES) {
            item(key = "settings_app_themes") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.testTag("settings_app_themes_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Palette, contentDescription = strings.appThemesTitle, tint = RoyalGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.appThemesTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = strings.appThemesSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            PlexoThemeCatalog.allThemes.forEach { spec ->
                                val isSelected = selectedTheme == spec.id
                                val themeEmoji = when (spec.id) {
                                    PlexoAppTheme.NETFLIX_CINEMA -> "🟥"
                                    PlexoAppTheme.PRIME_VIDEO -> "💠"
                                    PlexoAppTheme.SHAHID_VIP -> "🌟"
                                    PlexoAppTheme.DISNEY_PLUS -> "🏰"
                                    PlexoAppTheme.CRIMSON_CINEMA -> "🎬"
                                    PlexoAppTheme.EMERALD_MATRIX -> "⚡"
                                    PlexoAppTheme.ROYAL_GOLD_LUXE -> "👑"
                                    PlexoAppTheme.OCEAN_SAPPHIRE -> "💎"
                                    PlexoAppTheme.AMETHYST_NEON -> "🔮"
                                    PlexoAppTheme.SLATE_MONO -> "🛡️"
                                    PlexoAppTheme.KIDS_WONDERLAND -> "🧸"
                                    PlexoAppTheme.SPORTS_ARENA -> "🏆"
                                    PlexoAppTheme.SYMBOL_VERTICAL -> "◈"
                                    PlexoAppTheme.MODERN_CINEMA -> "🎞️"
                                }
                                val navBadge = when (spec.navPlacement) {
                                    ThemeNavPlacement.TOP_PILL -> if (strings.isArabic) "⬆️ علوي" else "⬆️ Top"
                                    ThemeNavPlacement.BOTTOM_FLOAT_BAR -> if (strings.isArabic) "⬇️ سفلي" else "⬇️ Bottom"
                                    ThemeNavPlacement.SIDE_RAIL -> if (strings.isArabic) "⬅️ جانبي" else "⬅️ Side"
                                }
                                val themeKey = "theme_option_${spec.id.name}"
                                Surface(
                                    onClick = { onSetAppTheme(spec.id) },
                                    color = spec.elevatedSlate,
                                    border = BorderStroke(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) spec.emerald else spec.borderSubtle,
                                    ),
                                    shape = spec.shapes.medium,
                                    modifier = Modifier
                                        .width(184.dp)
                                        .rememberPageFocus(themeKey, restoreSecKey, secFocusRequester, rememberSecFocus)
                                        .tvFocusHighlight(spec.shapes.medium, borderColor = spec.emerald)
                                        .testTag(themeKey),
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(spec.brandGlowTop, spec.primary, spec.emerald),
                                                    ),
                                                ),
                                        )
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(themeEmoji, style = MaterialTheme.typography.titleMedium)
                                                    Box(
                                                        modifier = Modifier
                                                            .size(12.dp)
                                                            .clip(spec.shapes.small)
                                                            .background(spec.primary),
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .size(12.dp)
                                                            .clip(spec.shapes.small)
                                                            .background(spec.secondary),
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .size(12.dp)
                                                            .clip(spec.shapes.small)
                                                            .background(spec.emerald),
                                                    )
                                                }
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Surface(
                                                        color = spec.primary.copy(alpha = 0.22f),
                                                        shape = spec.shapes.small,
                                                    ) {
                                                        Text(
                                                            text = spec.badgeLabel,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = spec.textPrimary,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                                        )
                                                    }
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Default.Verified,
                                                            contentDescription = "Selected",
                                                            tint = spec.emerald,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    } else {
                                                        Text(
                                                            text = navBadge,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = spec.textSecondary,
                                                        )
                                                    }
                                                }
                                            }
                                            // Mini Theme Layout Wireframe Preview (nav bar + hero + card silhouette)
                                            Surface(
                                                color = spec.obsidianBlack,
                                                border = BorderStroke(1.dp, spec.borderSubtle.copy(alpha = 0.7f)),
                                                shape = spec.shapes.small,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(64.dp),
                                            ) {
                                                val cardPreviewW = if (spec.cardStyle == ThemeCardStyle.WIDESCREEN_CINEMA) 30.dp else 18.dp
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(5.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                ) {
                                                    if (spec.navPlacement == ThemeNavPlacement.SIDE_RAIL) {
                                                        Column(
                                                            modifier = Modifier
                                                                .width(12.dp)
                                                                .fillMaxHeight()
                                                                .clip(spec.shapes.small)
                                                                .background(spec.midnightSurface)
                                                                .padding(2.dp),
                                                            verticalArrangement = Arrangement.SpaceEvenly,
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                        ) {
                                                            Box(Modifier.size(6.dp).clip(CircleShape).background(spec.primary))
                                                            Box(Modifier.size(5.dp).clip(CircleShape).background(spec.secondary.copy(alpha = 0.7f)))
                                                            Box(Modifier.size(5.dp).clip(CircleShape).background(spec.emerald.copy(alpha = 0.7f)))
                                                        }
                                                    }
                                                    Column(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight(),
                                                        verticalArrangement = Arrangement.SpaceBetween,
                                                    ) {
                                                        if (spec.navPlacement == ThemeNavPlacement.TOP_PILL) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.Center,
                                                                verticalAlignment = Alignment.CenterVertically,
                                                            ) {
                                                                Box(Modifier.width(16.dp).height(5.dp).clip(spec.shapes.small).background(spec.primary))
                                                                Spacer(Modifier.width(3.dp))
                                                                Box(Modifier.width(12.dp).height(5.dp).clip(spec.shapes.small).background(spec.elevatedSlate))
                                                                Spacer(Modifier.width(3.dp))
                                                                Box(Modifier.width(12.dp).height(5.dp).clip(spec.shapes.small).background(spec.elevatedSlate))
                                                            }
                                                        }
                                                        // Hero preview silhouette
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(if (spec.heroStyle == ThemeHeroStyle.COMPACT_GRID_HEADER) 13.dp else 20.dp)
                                                                .clip(spec.shapes.small)
                                                                .background(
                                                                    Brush.horizontalGradient(
                                                                        listOf(
                                                                            spec.primary.copy(alpha = 0.48f),
                                                                            spec.midnightSurface,
                                                                            spec.secondary.copy(alpha = 0.28f),
                                                                        )
                                                                    )
                                                                ),
                                                        )
                                                        // Mini card row silhouette
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        ) {
                                                            repeat(3) { cIdx ->
                                                                Box(
                                                                    modifier = Modifier
                                                                        .width(cardPreviewW)
                                                                        .height(16.dp)
                                                                        .clip(spec.shapes.small)
                                                                        .background(
                                                                            if (cIdx == 0) spec.primary.copy(alpha = 0.55f)
                                                                            else spec.elevatedSlate
                                                                        ),
                                                                )
                                                            }
                                                        }
                                                        if (spec.navPlacement == ThemeNavPlacement.BOTTOM_FLOAT_BAR) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(6.dp)
                                                                    .clip(spec.shapes.large)
                                                                    .background(spec.primary.copy(alpha = 0.72f)),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            // Custom Theme Icon Artwork Showcase Row
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(spec.shapes.small)
                                                    .background(spec.midnightSurface.copy(alpha = 0.88f))
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceEvenly,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                ThemeArtworkBadge(
                                                    icon = Icons.Default.LiveTv,
                                                    contentDescription = null,
                                                    tint = spec.emerald,
                                                    iconStyle = spec.iconStyle,
                                                    secondaryTint = spec.secondary,
                                                    badgeSize = 30.dp,
                                                    iconSize = 16.dp,
                                                )
                                                ThemeArtworkBadge(
                                                    icon = Icons.Default.Movie,
                                                    contentDescription = null,
                                                    tint = spec.primary,
                                                    iconStyle = spec.iconStyle,
                                                    secondaryTint = spec.secondary,
                                                    badgeSize = 30.dp,
                                                    iconSize = 16.dp,
                                                )
                                                ThemeArtworkBadge(
                                                    icon = Icons.Default.Search,
                                                    contentDescription = null,
                                                    tint = spec.sky,
                                                    iconStyle = spec.iconStyle,
                                                    secondaryTint = spec.secondary,
                                                    badgeSize = 30.dp,
                                                    iconSize = 16.dp,
                                                )
                                            }
                                            Text(
                                                text = if (strings.isArabic) spec.titleAr else spec.titleEn,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = spec.textPrimary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = if (strings.isArabic) spec.shapeStyleAr else spec.shapeStyleEn,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = spec.secondary,
                                                maxLines = 2,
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
            item(key = "settings_seasonal_themes") {
                val normalizedSeasonalMode = seasonalThemeMode.trim().uppercase().ifBlank {
                    com.example.ui.theme.SeasonalThemeManager.MODE_AUTO
                }
                val autoDetected = remember { com.example.ui.theme.SeasonalThemeManager.detectCurrentOccasion() }
                val activeBorderColor = if (activeSeasonalOccasion != com.example.ui.theme.SeasonalOccasion.NONE) {
                    activeSeasonalOccasion.primaryAccent
                } else {
                    RoyalGold
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    border = BorderStroke(1.2.dp, activeBorderColor.copy(alpha = 0.55f)),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.testTag("settings_seasonal_themes_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            com.example.ui.components.SeasonalPlexoLogo(
                                size = 46.dp,
                                occasion = activeSeasonalOccasion,
                                cornerRadius = 13.dp,
                                showShadow = false,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (strings.isArabic) "المواسم والمناسبات والأعياد" else "Seasons, Holidays & Occasions",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (strings.isArabic) {
                                        "يتغيّر اللوغو وألوان التطبيق تلقائياً حسب الموسم، الأعياد الدينية ورأس السنة • الحالي: ${activeSeasonalOccasion.emoji} ${activeSeasonalOccasion.title(true)}"
                                    } else {
                                        "Automatically adapts logo & colors for seasons, religious holidays & New Year • Active: ${activeSeasonalOccasion.emoji} ${activeSeasonalOccasion.title(false)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }

                        // Quick Mode Row: AUTO / OFF
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            val isAuto = normalizedSeasonalMode == com.example.ui.theme.SeasonalThemeManager.MODE_AUTO
                            val isOff = normalizedSeasonalMode == com.example.ui.theme.SeasonalThemeManager.MODE_OFF ||
                                normalizedSeasonalMode == "NONE"

                            Surface(
                                onClick = { onSetSeasonalThemeMode(com.example.ui.theme.SeasonalThemeManager.MODE_AUTO) },
                                color = if (isAuto) autoDetected.elevatedTint else ElevatedSlate,
                                border = BorderStroke(
                                    width = if (isAuto) 2.2.dp else 1.dp,
                                    color = if (isAuto) autoDetected.primaryAccent else BorderSubtle,
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .rememberPageFocus("seasonal_mode_AUTO", restoreSecKey, secFocusRequester, rememberSecFocus)
                                    .tvFocusHighlight(MaterialTheme.shapes.medium, borderColor = autoDetected.primaryAccent)
                                    .testTag("seasonal_mode_AUTO"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text("🔄", style = MaterialTheme.typography.titleMedium)
                                    Column {
                                        Text(
                                            text = if (strings.isArabic) "تلقائي حسب التاريخ" else "Auto by Date",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "${autoDetected.emoji} ${autoDetected.title(strings.isArabic)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isAuto) autoDetected.glowTop else TextSecondary,
                                        )
                                    }
                                    if (isAuto) {
                                        Icon(
                                            imageVector = Icons.Default.Verified,
                                            contentDescription = if (strings.isArabic) "مفعّل" else "Selected",
                                            tint = autoDetected.glowTop,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }

                            Surface(
                                onClick = { onSetSeasonalThemeMode(com.example.ui.theme.SeasonalThemeManager.MODE_OFF) },
                                color = if (isOff) com.example.ui.theme.SurfaceHighlight else ElevatedSlate,
                                border = BorderStroke(
                                    width = if (isOff) 2.2.dp else 1.dp,
                                    color = if (isOff) RoyalGold else BorderSubtle,
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .rememberPageFocus("seasonal_mode_OFF", restoreSecKey, secFocusRequester, rememberSecFocus)
                                    .tvFocusHighlight(MaterialTheme.shapes.medium, borderColor = RoyalGold)
                                    .testTag("seasonal_mode_OFF"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text("🎨", style = MaterialTheme.typography.titleMedium)
                                    Column {
                                        Text(
                                            text = if (strings.isArabic) "إيقاف (الثيم الأساسي)" else "Off (Base Theme)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = if (strings.isArabic) "دون إضافات موسمية" else "No seasonal styling",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                        )
                                    }
                                    if (isOff) {
                                        Icon(
                                            imageVector = Icons.Default.Verified,
                                            contentDescription = if (strings.isArabic) "مفعّل" else "Selected",
                                            tint = RoyalGold,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.45f))

                        Text(
                            text = if (strings.isArabic) "معاينة وتثبيت أي مناسبة أو موسم:" else "Preview or pin any occasion or season:",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            fontWeight = FontWeight.SemiBold,
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            com.example.ui.theme.SeasonalOccasion.entries
                                .filter { it != com.example.ui.theme.SeasonalOccasion.NONE }
                                .forEach { occasion ->
                                    val isPinned = normalizedSeasonalMode == occasion.name
                                    val tagKey = "seasonal_mode_${occasion.name}"
                                    val categoryLabel = when {
                                        occasion.isReligious -> if (strings.isArabic) "مناسبة دينية" else "Religious"
                                        occasion == com.example.ui.theme.SeasonalOccasion.NEW_YEAR ||
                                            occasion == com.example.ui.theme.SeasonalOccasion.CHRISTMAS ->
                                            if (strings.isArabic) "عيد / احتفال" else "Holiday"
                                        else -> if (strings.isArabic) "موسم" else "Season"
                                    }
                                    Surface(
                                        onClick = { onSetSeasonalThemeMode(occasion.name) },
                                        color = occasion.elevatedTint,
                                        border = BorderStroke(
                                            width = if (isPinned) 2.4.dp else 1.dp,
                                            color = if (isPinned) occasion.glowTop else occasion.borderAccent.copy(alpha = 0.55f),
                                        ),
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier
                                            .width(172.dp)
                                            .heightIn(min = 48.dp)
                                            .rememberPageFocus(tagKey, restoreSecKey, secFocusRequester, rememberSecFocus)
                                            .tvFocusHighlight(MaterialTheme.shapes.medium, borderColor = occasion.glowTop)
                                            .testTag(tagKey),
                                    ) {
                                        Column {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(5.dp)
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            listOf(occasion.glowTop, occasion.primaryAccent, occasion.secondaryAccent),
                                                        ),
                                                    ),
                                            )
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                com.example.ui.components.SeasonalPlexoLogo(
                                                    size = 34.dp,
                                                    occasion = occasion,
                                                    cornerRadius = 9.dp,
                                                    showShadow = false,
                                                    animate = isPinned,
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = occasion.title(strings.isArabic),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = "${occasion.emoji} $categoryLabel",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = occasion.glowTop,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                if (isPinned) {
                                                    Icon(
                                                        imageVector = Icons.Default.Verified,
                                                        contentDescription = if (strings.isArabic) "مثبّت" else "Pinned",
                                                        tint = occasion.glowTop,
                                                        modifier = Modifier.size(16.dp),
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

            // 1B. Edit Channels & Lists Icon Card (opens ModalBottomSheet on tap)
            if (activeSection == SettingsSection.CHANNELS) {
            item(key = "settings_category_manager") {
                Surface(
                    onClick = { showChannelEditorSheet = true },
                    color = MidnightSurface,
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .rememberPageFocus("settings_edit_channels_icon_card", restoreSecKey, secFocusRequester, rememberSecFocus)
                        .tvFocusHighlight(RoundedCornerShape(18.dp))
                        .testTag("settings_edit_channels_icon_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(RoyalGold.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.LiveTv,
                                contentDescription = strings.editChannelsTitle,
                                tint = RoyalGold,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.editChannelsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = strings.categoryManagerSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = PlexoCrimson.copy(alpha = 0.2f),
                            shape = CircleShape,
                            modifier = Modifier.size(42.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = strings.editChannelsTitle,
                                    tint = RoyalGold,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 1C. Parental Control & Bouquet Lock (PIN) Card
            item(key = "settings_parental_control") {
                val hasPin = parentalPin.length == 4
                Surface(
                    onClick = {
                        if (hasPin) {
                            pinVerifyError = null
                            showPinVerifyForParental = true
                        } else {
                            showParentalSheet = true
                        }
                    },
                    color = MidnightSurface,
                    border = BorderStroke(
                        1.dp,
                        if (hasPin) LiveEmerald.copy(alpha = 0.45f) else BorderSubtle,
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .rememberPageFocus("settings_parental_control_card", restoreSecKey, secFocusRequester, rememberSecFocus)
                        .tvFocusHighlight(RoundedCornerShape(18.dp))
                        .testTag("settings_parental_control_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (hasPin) LiveEmerald.copy(alpha = 0.18f) else PlexoCrimson.copy(alpha = 0.16f)
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (hasPin) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = strings.parentalControlTitle,
                                tint = if (hasPin) LiveEmerald else RoyalGold,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.parentalControlTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (hasPin) {
                                    if (strings.isArabic) "مفعّل • ${lockedCategories.size} باقة مقفلة" else "Active • ${lockedCategories.size} locked packages"
                                } else {
                                    strings.parentalControlSubtitle
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hasPin) LiveEmerald else TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            }

            // 2. Language Settings
            if (activeSection == SettingsSection.THEMES) {
            item(key = "settings_language") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    border = BorderStroke(1.dp, BorderSubtle),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = RoyalGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.languageTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                AppLanguage.SYSTEM to (if (strings.isArabic) "تلقائي" else "System"),
                                AppLanguage.ARABIC to "العربية",
                                AppLanguage.ENGLISH to "English",
                            ).forEach { (lang, label) ->
                                FilterChip(
                                    selected = appLanguage == lang,
                                    onClick = { onSetLanguage(lang) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PlexoCrimson,
                                        selectedLabelColor = Color.White,
                                        containerColor = ElevatedSlate,
                                        labelColor = TextSecondary,
                                    ),
                                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                                )
                            }
                        }
                    }
                }
            }

            // 2B. Cinematic Screensaver Configuration
            item(key = "settings_screensaver") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    border = BorderStroke(1.dp, ElectricSky.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("settings_screensaver_card"),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Default.Tv, contentDescription = null, tint = ElectricSky)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = strings.screensaverTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = strings.screensaverSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = screensaverEnabled,
                                onCheckedChange = onSetScreensaverEnabled,
                                colors = SwitchDefaults.colors(checkedTrackColor = LiveEmerald),
                                modifier = Modifier
                                    .tvFocusHighlight(RoundedCornerShape(16.dp))
                                    .testTag("screensaver_enable_switch"),
                            )
                        }

                        HorizontalDivider(color = BorderSubtle)

                        Text(
                            text = strings.screensaverIdleTimeoutLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = RoyalGold,
                            fontWeight = FontWeight.Bold,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                30 to (if (strings.isArabic) "30 ثانية" else "30 sec"),
                                60 to (if (strings.isArabic) "دقيقة واحدة" else "1 min"),
                                120 to (if (strings.isArabic) "دقيقتان" else "2 min"),
                                300 to (if (strings.isArabic) "5 دقائق" else "5 min"),
                                600 to (if (strings.isArabic) "10 دقائق" else "10 min"),
                            ).forEach { (secs, label) ->
                                FilterChip(
                                    selected = screensaverIdleSeconds == secs,
                                    onClick = { onSetScreensaverIdleSeconds(secs) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricSky,
                                        selectedLabelColor = ObsidianBlack,
                                        containerColor = ElevatedSlate,
                                        labelColor = TextSecondary,
                                    ),
                                    modifier = Modifier
                                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                                        .testTag("screensaver_idle_$secs"),
                                )
                            }
                        }

                        Text(
                            text = strings.screensaverSlideDurationLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = RoyalGold,
                            fontWeight = FontWeight.Bold,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(5, 8, 12, 15, 20).forEach { secs ->
                                val label = if (strings.isArabic) "$secs ثوانٍ" else "${secs}s"
                                FilterChip(
                                    selected = screensaverSlideSeconds == secs,
                                    onClick = { onSetScreensaverSlideSeconds(secs) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = LiveEmerald,
                                        selectedLabelColor = ObsidianBlack,
                                        containerColor = ElevatedSlate,
                                        labelColor = TextSecondary,
                                    ),
                                    modifier = Modifier
                                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                                        .testTag("screensaver_slide_$secs"),
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onPreviewScreensaver,
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .tvFocusHighlight(RoundedCornerShape(24.dp))
                                .testTag("screensaver_preview_button"),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = RoyalGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.screensaverPreviewAction, color = RoyalGold, fontWeight = FontWeight.Bold)
                        }

                        HorizontalDivider(color = BorderSubtle)

                        Text(
                            text = strings.screensaverGoogleTvHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Button(
                            onClick = {
                                val openedDream = runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_DREAM_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                    )
                                }.isSuccess
                                if (!openedDream) {
                                    val openedDisplay = runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    }.isSuccess
                                    if (!openedDisplay) {
                                        Toast.makeText(context, strings.screensaverGoogleTvUnavailable, Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricSky,
                                contentColor = ObsidianBlack,
                            ),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .tvFocusHighlight(RoundedCornerShape(24.dp), borderColor = RoyalGold)
                                .testTag("screensaver_google_tv_settings_btn"),
                        ) {
                            Icon(Icons.Default.Tv, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.screensaverGoogleTvBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            }

            // 3A. Player Engine, Default Quality & Playback Speed
            if (activeSection == SettingsSection.PLAYER) {
            item(key = "settings_player_engine_quality") {
                val currentQuality = activeProfile?.defaultQuality ?: "Auto"
                val currentSpeed = activeProfile?.defaultPlaybackSpeed ?: 1.0f

                Card(
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    border = BorderStroke(1.dp, BorderSubtle),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = LiveEmerald)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.playerEngineLabel, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                PlayerEngineMode.AUTO to strings.autoPlayerLabel,
                                PlayerEngineMode.ULTRA_4K to strings.ultra4kPlayerLabel,
                                PlayerEngineMode.EXOPLAYER to strings.exoPlayerLabel,
                                PlayerEngineMode.SYSTEM to strings.systemPlayerLabel,
                                PlayerEngineMode.VLC to strings.vlcPlayerLabel,
                            ).forEach { (engine, label) ->
                                FilterChip(
                                    selected = playerEngine == engine,
                                    onClick = { onSetPlayerEngine(engine) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = LiveEmerald,
                                        selectedLabelColor = ObsidianBlack,
                                        containerColor = ElevatedSlate,
                                        labelColor = TextSecondary,
                                    ),
                                    modifier = Modifier
                                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                                        .testTag("settings_engine_${engine.name}"),
                                )
                            }
                        }

                        HorizontalDivider(color = BorderSubtle)

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Tune, contentDescription = null, tint = ElectricSky)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.defaultQualityLabel, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Auto", "8K UHD", "4K UHD", "FHD 1080p", "HD 720p").forEach { q ->
                                FilterChip(
                                    selected = currentQuality == q,
                                    onClick = { onUpdatePlayerDefaults(q, null, null, null, null) },
                                    label = { Text(q) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricSky,
                                        selectedLabelColor = ObsidianBlack,
                                        containerColor = ElevatedSlate,
                                        labelColor = TextSecondary,
                                    ),
                                )
                            }
                        }

                        HorizontalDivider(color = BorderSubtle)

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Speed, contentDescription = null, tint = VibrantViolet)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.playbackSpeedLabel, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { sp ->
                                FilterChip(
                                    selected = currentSpeed == sp,
                                    onClick = { onUpdatePlayerDefaults(null, null, sp, null, null) },
                                    label = { Text("${sp}x") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VibrantViolet,
                                        selectedLabelColor = Color.White,
                                        containerColor = ElevatedSlate,
                                        labelColor = TextSecondary,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
            // 3B. Picture & HDR Enhancement Section (merged inside Player & Picture)
            item(key = "settings_picture_hdr") {
                val currentPreset = PicturePreset.entries.firstOrNull { it.name == activeProfile?.picturePreset } ?: PicturePreset.STANDARD
                Card(
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RoyalGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.pictureEnhanceLabel, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PicturePreset.entries.forEach { preset ->
                                val label = when (preset) {
                                    PicturePreset.ULTRA_HDR -> strings.ultraHdrPresetLabel
                                    PicturePreset.ULTRA_SHARP_LIVE -> if (strings.isArabic) "فائق الوضوح" else "Ultra Crisp"
                                    PicturePreset.VIVID_CINEMA -> if (strings.isArabic) "سينمائي HDR" else "Vivid Cinema"
                                    PicturePreset.SPORT_MOTION -> if (strings.isArabic) "رياضي حيوي" else "Sport Motion"
                                    PicturePreset.STANDARD -> if (strings.isArabic) "قياسي" else "Standard"
                                }
                                FilterChip(
                                    selected = currentPreset == preset,
                                    onClick = { onUpdatePlayerDefaults(null, preset, null, null, null) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalGold,
                                        selectedLabelColor = ObsidianBlack,
                                        containerColor = ElevatedSlate,
                                        labelColor = TextSecondary,
                                    ),
                                    modifier = Modifier
                                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                                        .testTag("settings_picture_${preset.name}"),
                                )
                            }
                        }
                    }
                }
            }
            }

            // 3C. Audio & Subtitles Defaults Section
            if (activeSection == SettingsSection.AUDIO) {
            item(key = "settings_audio_subtitles") {
                val currentSub = activeProfile?.defaultSubtitleLang ?: "ar"
                val currentAudio = activeProfile?.defaultAudioLang ?: "ar"
                Card(
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Subtitles, contentDescription = null, tint = LiveEmerald)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.defaultSubtitlesLabel, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "ar" to (if (strings.isArabic) "العربية" else "Arabic"),
                                "en" to "English",
                                "off" to (if (strings.isArabic) "إيقاف" else "Off"),
                            ).forEach { (code, label) ->
                                FilterChip(
                                    selected = currentSub == code,
                                    onClick = { onUpdatePlayerDefaults(null, null, null, code, null) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = LiveEmerald,
                                        selectedLabelColor = ObsidianBlack,
                                        containerColor = ElevatedSlate,
                                        labelColor = TextSecondary,
                                    ),
                                )
                            }
                        }

                        HorizontalDivider(color = BorderSubtle)

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Audiotrack, contentDescription = null, tint = PlexoCrimson)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.defaultAudioLabel, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "ar" to (if (strings.isArabic) "العربية" else "Arabic"),
                                "en" to "English",
                                "orig" to (if (strings.isArabic) "الأصلية" else "Original"),
                            ).forEach { (code, label) ->
                                FilterChip(
                                    selected = currentAudio == code,
                                    onClick = { onUpdatePlayerDefaults(null, null, null, null, code) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PlexoCrimson,
                                        selectedLabelColor = Color.White,
                                        containerColor = ElevatedSlate,
                                        labelColor = TextSecondary,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
            }

            // 3.9 VPN & Anti-Blocking Protection Card (Encrypted DoH / Custom Proxy / System VPN)
            if (activeSection == SettingsSection.NETWORK) {
                item(key = "settings_vpn_protection") {
                    var proxyHostDraft by remember(networkProtectionConfig.proxyHost) {
                        mutableStateOf(networkProtectionConfig.proxyHost)
                    }
                    var proxyPortDraft by remember(networkProtectionConfig.proxyPort) {
                        mutableStateOf(networkProtectionConfig.proxyPort.toString())
                    }
                    var proxyUserDraft by remember(networkProtectionConfig.proxyUsername) {
                        mutableStateOf(networkProtectionConfig.proxyUsername)
                    }
                    var proxyPassDraft by remember(networkProtectionConfig.proxyPassword) {
                        mutableStateOf(networkProtectionConfig.proxyPassword)
                    }
                    var proxyProtocolDraft by remember(networkProtectionConfig.proxyProtocol) {
                        mutableStateOf(networkProtectionConfig.proxyProtocol)
                    }

                    val isProtected = networkProtectionStatus.isSystemVpnActive ||
                        networkProtectionConfig.mode == com.example.model.AntiBlockMode.DOH_ANTI_BLOCK ||
                        networkProtectionConfig.isProxyConfigured

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                        border = BorderStroke(
                            width = 1.4.dp,
                            color = if (isProtected) LiveEmerald.copy(alpha = 0.65f) else BorderSubtle,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.testTag("settings_vpn_protection_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Shield,
                                        contentDescription = strings.vpnCardTitle,
                                        tint = if (isProtected) LiveEmerald else ElectricSky,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = strings.vpnCardTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = strings.vpnCardSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                        )
                                    }
                                }
                            }

                            // Live System VPN Status + Quick Open System VPN Settings
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Surface(
                                    color = if (networkProtectionStatus.isSystemVpnActive) {
                                        LiveEmerald.copy(alpha = 0.16f)
                                    } else {
                                        ElevatedSlate
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (networkProtectionStatus.isSystemVpnActive) LiveEmerald else BorderSubtle,
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable { onRefreshSystemVpnStatus() }
                                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                                        .testTag("vpn_system_status_chip"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.VpnKey,
                                            contentDescription = null,
                                            tint = if (networkProtectionStatus.isSystemVpnActive) LiveEmerald else TextSecondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = if (networkProtectionStatus.isSystemVpnActive) {
                                                strings.vpnSystemActiveBadge
                                            } else {
                                                strings.vpnSystemInactiveBadge
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (networkProtectionStatus.isSystemVpnActive) LiveEmerald else TextSecondary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        onOpenSystemVpnSettings()
                                        onRefreshSystemVpnStatus()
                                    },
                                    border = BorderStroke(1.dp, ElectricSky.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .tvFocusHighlight(RoundedCornerShape(12.dp))
                                        .testTag("vpn_open_system_settings_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LockOpen,
                                        contentDescription = null,
                                        tint = ElectricSky,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.vpnOpenSystemSettingsAction,
                                        color = ElectricSky,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            HorizontalDivider(color = BorderSubtle.copy(alpha = 0.55f))

                            // Anti-Block Mode Chips
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val modes = listOf(
                                    com.example.model.AntiBlockMode.OFF to strings.vpnModeOffLabel,
                                    com.example.model.AntiBlockMode.DOH_ANTI_BLOCK to strings.vpnModeDohLabel,
                                    com.example.model.AntiBlockMode.CUSTOM_PROXY to strings.vpnModeProxyLabel,
                                )
                                modes.forEach { (mode, label) ->
                                    val selected = networkProtectionConfig.mode == mode
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            onUpdateNetworkProtectionConfig(
                                                networkProtectionConfig.copy(mode = mode)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = if (mode == com.example.model.AntiBlockMode.OFF) RoyalGold else LiveEmerald,
                                            selectedLabelColor = ObsidianBlack,
                                            containerColor = ElevatedSlate,
                                            labelColor = TextPrimary,
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                                            .testTag("vpn_mode_${mode.name}"),
                                    )
                                }
                            }

                            // DoH Provider Selector
                            if (networkProtectionConfig.mode == com.example.model.AntiBlockMode.DOH_ANTI_BLOCK) {
                                Text(
                                    text = strings.vpnDohProviderTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    com.example.model.DohProvider.entries.forEach { provider ->
                                        val selected = networkProtectionConfig.dohProvider == provider
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                onUpdateNetworkProtectionConfig(
                                                    networkProtectionConfig.copy(dohProvider = provider)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = if (strings.isArabic) provider.labelAr else provider.labelEn,
                                                    style = MaterialTheme.typography.labelMedium,
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ElectricSky,
                                                selectedLabelColor = ObsidianBlack,
                                                containerColor = ElevatedSlate,
                                                labelColor = TextSecondary,
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .tvFocusHighlight(RoundedCornerShape(10.dp))
                                                .testTag("vpn_doh_${provider.name}"),
                                        )
                                    }
                                }
                            }

                            // Custom SOCKS5 / HTTP Proxy Configuration Form
                            if (networkProtectionConfig.mode == com.example.model.AntiBlockMode.CUSTOM_PROXY) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    com.example.model.ProxyProtocol.entries.forEach { proto ->
                                        val selected = proxyProtocolDraft == proto
                                        FilterChip(
                                            selected = selected,
                                            onClick = { proxyProtocolDraft = proto },
                                            label = { Text(proto.name, fontWeight = FontWeight.Bold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ElectricSky,
                                                selectedLabelColor = ObsidianBlack,
                                                containerColor = ElevatedSlate,
                                                labelColor = TextSecondary,
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .tvFocusHighlight(RoundedCornerShape(10.dp))
                                                .testTag("vpn_proxy_proto_${proto.name}"),
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedTextField(
                                        value = proxyHostDraft,
                                        onValueChange = { proxyHostDraft = it },
                                        label = { Text(strings.vpnProxyHostLabel) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = LiveEmerald,
                                            unfocusedBorderColor = BorderSubtle,
                                            focusedTextColor = TextPrimary,
                                            unfocusedTextColor = TextPrimary,
                                        ),
                                        modifier = Modifier
                                            .weight(0.7f)
                                            .testTag("vpn_proxy_host_input"),
                                    )
                                    OutlinedTextField(
                                        value = proxyPortDraft,
                                        onValueChange = { input ->
                                            proxyPortDraft = input.filter { it.isDigit() }.take(5)
                                        },
                                        label = { Text(strings.vpnProxyPortLabel) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = LiveEmerald,
                                            unfocusedBorderColor = BorderSubtle,
                                            focusedTextColor = TextPrimary,
                                            unfocusedTextColor = TextPrimary,
                                        ),
                                        modifier = Modifier
                                            .weight(0.3f)
                                            .testTag("vpn_proxy_port_input"),
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedTextField(
                                        value = proxyUserDraft,
                                        onValueChange = { proxyUserDraft = it },
                                        label = { Text(strings.vpnProxyUserLabel) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = LiveEmerald,
                                            unfocusedBorderColor = BorderSubtle,
                                            focusedTextColor = TextPrimary,
                                            unfocusedTextColor = TextPrimary,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("vpn_proxy_user_input"),
                                    )
                                    OutlinedTextField(
                                        value = proxyPassDraft,
                                        onValueChange = { proxyPassDraft = it },
                                        label = { Text(strings.vpnProxyPassLabel) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = LiveEmerald,
                                            unfocusedBorderColor = BorderSubtle,
                                            focusedTextColor = TextPrimary,
                                            unfocusedTextColor = TextPrimary,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("vpn_proxy_pass_input"),
                                    )
                                }

                                Button(
                                    onClick = {
                                        val parsedPort = proxyPortDraft.toIntOrNull()?.coerceIn(1, 65535) ?: 1080
                                        onUpdateNetworkProtectionConfig(
                                            networkProtectionConfig.copy(
                                                mode = com.example.model.AntiBlockMode.CUSTOM_PROXY,
                                                proxyProtocol = proxyProtocolDraft,
                                                proxyHost = proxyHostDraft.trim(),
                                                proxyPort = parsedPort,
                                                proxyUsername = proxyUserDraft.trim(),
                                                proxyPassword = proxyPassDraft,
                                            )
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = LiveEmerald),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .tvFocusHighlight(RoundedCornerShape(12.dp))
                                        .testTag("vpn_save_proxy_button"),
                                ) {
                                    Text(
                                        text = strings.vpnSaveProxyAction,
                                        color = ObsidianBlack,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                            }

                            // Real Connection Test Button
                            Button(
                                onClick = onTestNetworkProtection,
                                enabled = !networkProtectionStatus.isTesting,
                                colors = ButtonDefaults.buttonColors(containerColor = ElevatedSlate),
                                border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .tvFocusHighlight(RoundedCornerShape(12.dp))
                                    .testTag("vpn_test_connection_button"),
                            ) {
                                if (networkProtectionStatus.isTesting) {
                                    CircularProgressIndicator(
                                        color = LiveEmerald,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Speed,
                                        contentDescription = null,
                                        tint = LiveEmerald,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (networkProtectionStatus.isTesting) {
                                        strings.vpnTestingLabel
                                    } else {
                                        strings.vpnTestConnectionAction
                                    },
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            val statusMsg = if (strings.isArabic) {
                                networkProtectionStatus.lastMessageAr
                            } else {
                                networkProtectionStatus.lastMessageEn
                            }
                            if (statusMsg.isNotBlank()) {
                                val ok = networkProtectionStatus.lastTestOk == true
                                Surface(
                                    color = if (ok) LiveEmerald.copy(alpha = 0.14f) else ErrorRose.copy(alpha = 0.14f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (ok) LiveEmerald.copy(alpha = 0.55f) else ErrorRose.copy(alpha = 0.55f),
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            text = statusMsg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (ok) LiveEmerald else ErrorRose,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        if (networkProtectionStatus.lastExitIp.isNotBlank()) {
                                            val cc = networkProtectionStatus.lastCountryCode.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                                            Text(
                                                text = "IP: ${networkProtectionStatus.lastExitIp}$cc",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary,
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = strings.vpnHonestNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }

            // 4. Server Sync, Notifications & History Cleanup
            if (activeSection == SettingsSection.NETWORK || activeSection == SettingsSection.CHANNELS) {
            item(key = "settings_sync_notifs") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    border = BorderStroke(1.dp, BorderSubtle),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(strings.notificationsToggleLabel, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                            Switch(
                                checked = notificationsEnabled,
                                onCheckedChange = onToggleNotifications,
                                colors = SwitchDefaults.colors(checkedTrackColor = PlexoCrimson),
                                modifier = Modifier.testTag("notif_master_switch"),
                            )
                        }

                        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.55f))

                        val granularNotifs = listOf(
                            Triple(strings.notifMoviesLabel, notifMoviesEnabled, onSetNotifMoviesEnabled) to "notif_movies_switch",
                            Triple(strings.notifSeriesLabel, notifSeriesEnabled, onSetNotifSeriesEnabled) to "notif_series_switch",
                            Triple(strings.notifNewMoviesLabel, notifNewMoviesEnabled, onSetNotifNewMoviesEnabled) to "notif_new_movies_switch",
                            Triple(strings.notifNewEpisodesLabel, notifNewEpisodesEnabled, onSetNotifNewEpisodesEnabled) to "notif_new_episodes_switch",
                        )
                        granularNotifs.forEach { (item, tag) ->
                            val (label, checked, onChange) = item
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (notificationsEnabled) TextPrimary else TextSecondary.copy(alpha = 0.55f),
                                )
                                Switch(
                                    checked = checked && notificationsEnabled,
                                    enabled = notificationsEnabled,
                                    onCheckedChange = onChange,
                                    colors = SwitchDefaults.colors(checkedTrackColor = LiveEmerald),
                                    modifier = Modifier.testTag(tag),
                                )
                            }
                        }

                        HorizontalDivider(color = BorderSubtle)

                        // Server Update Schedule
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.serverUpdateScheduleTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    ServerUpdateInterval.MANUAL_ONLY to strings.serverIntervalManual,
                                    ServerUpdateInterval.EVERY_6_HOURS to strings.serverInterval6h,
                                    ServerUpdateInterval.EVERY_12_HOURS to strings.serverInterval12h,
                                    ServerUpdateInterval.EVERY_24_HOURS to strings.serverInterval24h,
                                ).forEach { (intervalOption, intervalLabel) ->
                                    FilterChip(
                                        selected = serverUpdateInterval == intervalOption,
                                        onClick = { onSetServerUpdateInterval(intervalOption) },
                                        label = { Text(intervalLabel, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ElectricSky,
                                            selectedLabelColor = ObsidianBlack,
                                            containerColor = ElevatedSlate,
                                            labelColor = TextSecondary,
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                                            .testTag("server_interval_${intervalOption.name}"),
                                    )
                                }
                            }
                            Text(
                                text = strings.serverUpdatePauseNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }

                        HorizontalDivider(color = BorderSubtle)

                        // Server Speed Check Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.serverSpeedTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                val latencyText = when {
                                    serverSpeedReport.isTesting -> if (strings.isArabic) "جاري فحص سرعة السيرفر..." else "Measuring server latency..."
                                    serverSpeedReport.latencyMs != null -> if (strings.isArabic) {
                                        "الاستجابة: ${serverSpeedReport.latencyMs} مللي ثانية (${if (serverSpeedReport.latencyMs < 250) "ممتاز" else "جيد"})"
                                    } else {
                                        "Latency: ${serverSpeedReport.latencyMs} ms (${if (serverSpeedReport.latencyMs < 250) "Fast" else "Good"})"
                                    }
                                    !serverSpeedReport.isReachable -> if (strings.isArabic) "السيرفر غير مستجيب حالياً" else "Server currently unreachable"
                                    else -> if (strings.isArabic) "جاهز للفحص" else "Ready to check"
                                }
                                Text(
                                    text = latencyText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = when {
                                        serverSpeedReport.isTesting -> RoyalGold
                                        serverSpeedReport.latencyMs != null -> LiveEmerald
                                        !serverSpeedReport.isReachable -> ErrorRose
                                        else -> TextSecondary
                                    },
                                )
                            }
                            AquaButton(
                                onClick = onTestServerSpeed,
                                enabled = !serverSpeedReport.isTesting,
                                style = AquaStyle.SKY,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("test_server_speed_button"),
                            ) {
                                if (serverSpeedReport.isTesting) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.Speed, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.testSpeedAction, color = Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        AquaButton(
                            onClick = onRefreshServerCatalog,
                            enabled = !isRefreshingCatalog,
                            style = AquaStyle.OCEAN,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("refresh_server_button"),
                        ) {
                            if (isRefreshingCatalog) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isRefreshingCatalog && serverSyncProgress.percent > 0) {
                                    "${strings.updateServerNowAction} • ${serverSyncProgress.percent}%"
                                } else {
                                    strings.updateServerNowAction
                                },
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }

                        if (isRefreshingCatalog) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ElevatedSlate)
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("settings_refresh_counter_card"),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = serverSyncProgress.stageLabel(strings.isArabic)
                                            .ifBlank { strings.homeRefreshingServerSubtitle },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = if (strings.isArabic) {
                                            "${serverSyncProgress.syncedCount} عنصر • ${serverSyncProgress.percent}%"
                                        } else {
                                            "${serverSyncProgress.syncedCount} items • ${serverSyncProgress.percent}%"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = LiveEmerald,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (serverSyncProgress.percent / 100f).coerceIn(0.05f, 1f) },
                                    color = LiveEmerald,
                                    trackColor = ObsidianBlack,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                )
                            }
                        }

                        Text(
                            text = strings.refreshPreserveNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )

                        if (!refreshMessage.isNullOrBlank()) {
                            Text(
                                text = refreshMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = LiveEmerald,
                            )
                        }

                        AquaButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onCheckNewReleases()
                                }
                            },
                            style = AquaStyle.LAGOON,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("check_notifications_button"),
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.checkNewReleases, color = Color.White, fontWeight = FontWeight.ExtraBold)
                        }

                        AquaButton(
                            onClick = onClearHistory,
                            style = AquaStyle.FROST,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.clearHistory, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            }

            // 5. Technical Digital Signature Card
            if (activeSection == SettingsSection.NETWORK) {
            item(key = "settings_signature") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = RoyalGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.technicalSignatureTitle, style = MaterialTheme.typography.titleSmall, color = RoyalGold, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Plexo Media Platform • Lead Engineering & Architecture",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Repository: https://github.com/Mohamad3id/Plexo.git\nMaintainer: Mohamad Eid (mohamd3id@gmail.com)\nEngine: Android Media3 ExoPlayer & LibVLC • Jetpack Compose • API 24–36\n${strings.currentVersionLabel}: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = {
                                if (appUpdateInfo?.isUpdateAvailable == true) {
                                    onOpenAppUpdateDialog()
                                } else {
                                    onCheckForAppUpdate()
                                }
                            },
                            enabled = !isCheckingAppUpdate,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (appUpdateInfo?.isUpdateAvailable == true) LiveEmerald else MidnightSurface,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .tvFocusHighlight(RoundedCornerShape(12.dp))
                                .testTag("settings_check_app_update_button"),
                        ) {
                            if (isCheckingAppUpdate) {
                                CircularProgressIndicator(color = RoyalGold, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = if (appUpdateInfo?.isUpdateAvailable == true) Icons.Default.Download else Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = if (appUpdateInfo?.isUpdateAvailable == true) ObsidianBlack else RoyalGold,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when {
                                    isCheckingAppUpdate -> strings.checkingUpdatesMessage
                                    appUpdateInfo?.isUpdateAvailable == true -> "${strings.downloadUpdateAction} (v${appUpdateInfo.latestVersionName})"
                                    else -> strings.checkAppUpdatesAction
                                },
                                color = if (appUpdateInfo?.isUpdateAvailable == true) ObsidianBlack else TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (!appUpdateStatusMessage.isNullOrBlank()) {
                            Text(
                                text = appUpdateStatusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (appUpdateInfo?.isUpdateAvailable == true) LiveEmerald else RoyalGold,
                            )
                        }
                    }
                }
            }
            }

            // 5B. TV Remote Color Button Shortcuts (Red, Green, Yellow, Blue)
            if (activeSection == SettingsSection.REMOTE) {
            item(key = "settings_remote_shortcuts") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("settings_remote_shortcuts_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SettingsRemote,
                                    contentDescription = strings.remoteShortcutsTitle,
                                    tint = LiveEmerald,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = strings.remoteShortcutsTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = strings.remoteShortcutsSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = onResetRemoteShortcuts,
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier
                                    .tvFocusHighlight(RoundedCornerShape(18.dp))
                                    .testTag("settings_remote_shortcuts_reset"),
                            ) {
                                Text(
                                    text = if (strings.isArabic) "افتراضي" else "Reset",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RoyalGold,
                                )
                            }
                        }

                        val buttonMeta = listOf(
                            Triple(
                                RemoteColorButton.RED,
                                Color(0xFFFF2E55),
                                if (strings.isArabic) "الزر الأحمر" else "Red Button",
                            ),
                            Triple(
                                RemoteColorButton.GREEN,
                                LiveEmerald,
                                if (strings.isArabic) "الزر الأخضر" else "Green Button",
                            ),
                            Triple(
                                RemoteColorButton.YELLOW,
                                RoyalGold,
                                if (strings.isArabic) "الزر الأصفر" else "Yellow Button",
                            ),
                            Triple(
                                RemoteColorButton.BLUE,
                                ElectricSky,
                                if (strings.isArabic) "الزر الأزرق" else "Blue Button",
                            ),
                        )

                        buttonMeta.forEach { (btn, btnColor, btnLabel) ->
                            val currentAction = remoteShortcuts.actionFor(btn)
                            val isExpanded = expandedShortcutButton == btn

                            Surface(
                                color = ElevatedSlate,
                                border = BorderStroke(
                                    width = if (isExpanded) 1.8.dp else 1.dp,
                                    color = if (isExpanded) LiveEmerald else btnColor.copy(alpha = 0.45f),
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                expandedShortcutButton = if (isExpanded) null else btn
                                            }
                                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                                            .padding(horizontal = 6.dp)
                                            .testTag("remote_shortcut_row_${btn.name}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(btnColor),
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = btnLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Surface(
                                            color = btnColor.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(8.dp),
                                        ) {
                                            Text(
                                                text = remoteActionLabel(currentAction, strings.isArabic),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = btnColor,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                            contentDescription = btnLabel,
                                            tint = TextSecondary,
                                        )
                                    }

                                    if (isExpanded) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            RemoteColorAction.entries.forEach { action ->
                                                val selected = currentAction == action
                                                FilterChip(
                                                    selected = selected,
                                                    onClick = { onSetRemoteShortcut(btn, action) },
                                                    label = {
                                                        Text(
                                                            text = remoteActionLabel(action, strings.isArabic),
                                                            style = MaterialTheme.typography.labelMedium,
                                                        )
                                                    },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = LiveEmerald,
                                                        selectedLabelColor = ObsidianBlack,
                                                        containerColor = MidnightSurface,
                                                        labelColor = TextSecondary,
                                                    ),
                                                    modifier = Modifier
                                                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                                                        .testTag("remote_action_${btn.name}_${action.name}"),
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

            // 6. Logout & Exit App Actions
            if (activeSection == SettingsSection.ACCOUNT) {
            item(key = "settings_session_actions") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    border = BorderStroke(1.dp, ErrorRose.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onLogout,
                            border = BorderStroke(1.dp, RoyalGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("logout_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = RoyalGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.logoutButton, color = RoyalGold, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onExitApp,
                            colors = ButtonDefaults.buttonColors(containerColor = ErrorRose),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("exit_app_button"),
                        ) {
                            Icon(Icons.Default.PowerSettingsNew, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.exitAppButton, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            }
        }
        }
    }

    if (showChannelEditorSheet) {
        ModalBottomSheet(
            onDismissRequest = { showChannelEditorSheet = false },
            containerColor = MidnightSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.LiveTv, contentDescription = null, tint = RoyalGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(strings.editChannelsTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                            Text(strings.categoryManagerSubtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    IconButton(
                        onClick = { showChannelEditorSheet = false },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        MediaType.LIVE to strings.navLive,
                        MediaType.MOVIE to strings.navMovies,
                        MediaType.SERIES to strings.navSeries,
                    ).forEach { (mType, label) ->
                        FilterChip(
                            selected = selectedCategoryMediaType == mType,
                            onClick = { selectedCategoryMediaType = mType },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PlexoCrimson,
                                selectedLabelColor = Color.White,
                                containerColor = ElevatedSlate,
                                labelColor = TextSecondary,
                            ),
                            modifier = Modifier
                                .tvFocusHighlight(RoundedCornerShape(10.dp))
                                .testTag("cat_mgr_tab_${mType.name}"),
                        )
                    }
                }

                if (managedCategories.isEmpty()) {
                    Text(
                        text = if (strings.isArabic) "لا توجد قوائم متوفرة في هذا القسم بعد." else "No categories loaded for this section yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                } else {
                    managedCategories.forEachIndexed { idx, cat ->
                        Surface(
                            color = ElevatedSlate,
                            border = BorderStroke(
                                1.dp,
                                if (cat.isHidden) ErrorRose.copy(alpha = 0.45f) else BorderSubtle,
                            ),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cat.categoryName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (cat.isHidden) TextSecondary else TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (cat.isHidden) "${cat.itemCount} • ${strings.hiddenBadge}" else "${cat.itemCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (cat.isHidden) ErrorRose else RoyalGold,
                                    )
                                }

                                IconButton(
                                    enabled = idx > 0,
                                    onClick = {
                                        val mutable = managedCategories.map { it.categoryName to it.isHidden }.toMutableList()
                                        val swapped = mutable[idx - 1]
                                        mutable[idx - 1] = mutable[idx]
                                        mutable[idx] = swapped
                                        onSaveCategoryConfigs(selectedCategoryMediaType, mutable)
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .tvFocusHighlight(CircleShape)
                                        .testTag("cat_up_${selectedCategoryMediaType.name}_$idx"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowUp,
                                        contentDescription = "Move Up",
                                        tint = if (idx > 0) RoyalGold else TextSecondary.copy(alpha = 0.3f),
                                    )
                                }

                                IconButton(
                                    enabled = idx < managedCategories.lastIndex,
                                    onClick = {
                                        val mutable = managedCategories.map { it.categoryName to it.isHidden }.toMutableList()
                                        val swapped = mutable[idx + 1]
                                        mutable[idx + 1] = mutable[idx]
                                        mutable[idx] = swapped
                                        onSaveCategoryConfigs(selectedCategoryMediaType, mutable)
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .tvFocusHighlight(CircleShape)
                                        .testTag("cat_down_${selectedCategoryMediaType.name}_$idx"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Move Down",
                                        tint = if (idx < managedCategories.lastIndex) RoyalGold else TextSecondary.copy(alpha = 0.3f),
                                    )
                                }

                                Switch(
                                    checked = !cat.isHidden,
                                    onCheckedChange = { visible ->
                                        val mutable = managedCategories.mapIndexed { i, entry ->
                                            entry.categoryName to (if (i == idx) !visible else entry.isHidden)
                                        }
                                        onSaveCategoryConfigs(selectedCategoryMediaType, mutable)
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedTrackColor = LiveEmerald,
                                        uncheckedTrackColor = ErrorRose.copy(alpha = 0.45f),
                                    ),
                                    modifier = Modifier
                                        .tvFocusHighlight(RoundedCornerShape(16.dp))
                                        .testTag("cat_vis_${selectedCategoryMediaType.name}_$idx"),
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { onResetCategoryConfigs(selectedCategoryMediaType) },
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .tvFocusHighlight(RoundedCornerShape(24.dp))
                            .testTag("cat_reset_button"),
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, tint = ElectricSky)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.resetServerOrder, color = ElectricSky)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 18.dp),
                ) {
                    Icon(Icons.Default.Tv, contentDescription = null, tint = LiveEmerald, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.tvRemoteReadyBadge, style = MaterialTheme.typography.labelSmall, color = LiveEmerald)
                }
            }
        }
    }

    if (showPinVerifyForParental) {
        ParentalPinDialog(
            strings = strings,
            title = strings.enterPinTitle,
            subtitle = strings.parentalControlSubtitle,
            errorMessage = pinVerifyError,
            onSubmitPin = { entered ->
                if (entered == parentalPin) {
                    showPinVerifyForParental = false
                    pinVerifyError = null
                    showParentalSheet = true
                } else {
                    pinVerifyError = strings.pinMismatchError
                }
            },
            onDismiss = { showPinVerifyForParental = false },
        )
    }

    if (showSetPinDialog) {
        ParentalPinDialog(
            strings = strings,
            title = strings.setPinTitle,
            subtitle = strings.parentalControlSubtitle,
            onSubmitPin = { newPin ->
                onSetParentalPin(newPin)
                showSetPinDialog = false
            },
            onDismiss = { showSetPinDialog = false },
        )
    }

    if (showParentalSheet) {
        ModalBottomSheet(
            onDismissRequest = { showParentalSheet = false },
            containerColor = MidnightSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = RoyalGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.parentalControlTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                    IconButton(
                        onClick = { showParentalSheet = false },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { showSetPinDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tvFocusHighlight(RoundedCornerShape(24.dp))
                            .testTag("set_parental_pin_button"),
                    ) {
                        Text(
                            text = if (parentalPin.length == 4) {
                                if (strings.isArabic) "تغيير الرمز" else "Change PIN"
                            } else {
                                strings.setPinTitle
                            },
                            color = Color.White,
                        )
                    }
                    if (parentalPin.length == 4) {
                        OutlinedButton(
                            onClick = {
                                onClearParentalPin()
                                showParentalSheet = false
                            },
                            border = BorderStroke(1.dp, ErrorRose),
                            modifier = Modifier
                                .height(48.dp)
                                .tvFocusHighlight(RoundedCornerShape(24.dp))
                                .testTag("clear_parental_pin_button"),
                        ) {
                            Text(if (strings.isArabic) "إلغاء القفل" else "Disable PIN", color = ErrorRose)
                        }
                    }
                }

                if (parentalPin.length == 4) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            MediaType.LIVE to strings.navLive,
                            MediaType.MOVIE to strings.navMovies,
                            MediaType.SERIES to strings.navSeries,
                        ).forEach { (mType, label) ->
                            FilterChip(
                                selected = parentalMediaType == mType,
                                onClick = { parentalMediaType = mType },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PlexoCrimson,
                                    selectedLabelColor = Color.White,
                                    containerColor = ElevatedSlate,
                                    labelColor = TextSecondary,
                                ),
                            )
                        }
                    }

                    allTypeCategories.forEach { catName ->
                        val isLocked = catName in lockedCategories
                        Surface(
                            color = ElevatedSlate,
                            border = BorderStroke(1.dp, if (isLocked) ErrorRose.copy(alpha = 0.55f) else BorderSubtle),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                    contentDescription = null,
                                    tint = if (isLocked) ErrorRose else LiveEmerald,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = catName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Switch(
                                    checked = isLocked,
                                    onCheckedChange = { onToggleCategoryLock(catName) },
                                    colors = SwitchDefaults.colors(
                                        checkedTrackColor = ErrorRose,
                                        uncheckedTrackColor = ElevatedSlate,
                                    ),
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = if (strings.isArabic) "قم بتعيين رمز سري أولاً لقفل باقات القنوات والأفلام والمسلسلات." else "Set a 4-digit PIN first to lock specific bouquets across Live, Movies, or Series.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 18.dp),
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

private fun remoteActionLabel(action: RemoteColorAction, isArabic: Boolean): String = when (action) {
    RemoteColorAction.OPEN_LIVE_TV -> if (isArabic) "فتح القنوات المباشرة" else "Open Live TV"
    RemoteColorAction.OPEN_MOVIES -> if (isArabic) "فتح مكتبة الأفلام" else "Open Movies"
    RemoteColorAction.OPEN_SERIES -> if (isArabic) "فتح مكتبة المسلسلات" else "Open Series"
    RemoteColorAction.OPEN_FAVORITES -> if (isArabic) "فتح المفضلة" else "Open Favorites"
    RemoteColorAction.TOGGLE_FAVORITE -> if (isArabic) "إضافة/إزالة من المفضلة" else "Toggle Favorite"
    RemoteColorAction.OPEN_SEARCH -> if (isArabic) "فتح البحث الذكي" else "Open Search"
    RemoteColorAction.OPEN_SETTINGS -> if (isArabic) "فتح إعدادات التطبيق" else "Open Settings"
    RemoteColorAction.SWITCH_PLAYER_ENGINE -> if (isArabic) "تبديل مشغل الفيديو" else "Switch Player Engine"
    RemoteColorAction.TOGGLE_LANGUAGE -> if (isArabic) "تبديل اللغة عربي/إنجليزي" else "Switch Language"
    RemoteColorAction.REFRESH_SERVER -> if (isArabic) "تحديث بيانات السيرفر" else "Refresh Server"
    RemoteColorAction.SWITCH_SERVER -> if (isArabic) "تبديل السيرفر" else "Switch Server"
    RemoteColorAction.OPEN_QR_PAIRING -> if (isArabic) "الربط عبر رمز QR" else "Open QR Pairing"
    RemoteColorAction.NONE -> if (isArabic) "معطّل" else "Disabled"
}
