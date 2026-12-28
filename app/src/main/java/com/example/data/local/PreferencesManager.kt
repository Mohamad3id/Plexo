package com.example.data.local

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.sync.AdminPanelMessage
import com.example.data.sync.ControlPanelDeviceBinding
import com.example.data.sync.ControlPanelService
import com.example.model.AntiBlockMode
import com.example.model.AppLanguage
import com.example.model.FollowedTeam
import com.example.model.HomeSectionVisibility
import com.example.model.NetworkProtectionConfig
import com.example.model.PlayerEngineMode
import com.example.model.PlexoAppTheme
import com.example.model.RemoteColorAction
import com.example.model.RemoteColorButton
import com.example.model.RemoteColorShortcutsConfig
import com.example.model.ServerUpdateInterval
import com.example.model.SubtitleColorOption
import com.example.model.SubtitleStyleConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "plexo_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val ACTIVE_SERVER_ID = longPreferencesKey("active_server_id")
        val ACTIVE_PROFILE_ID = longPreferencesKey("active_profile_id")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val SEARCH_INTERESTS_CSV = stringPreferencesKey("search_interests_csv")
        val PARENTAL_PIN = stringPreferencesKey("parental_pin")
        val LOCKED_CATEGORIES_CSV = stringPreferencesKey("locked_categories_csv")
        val SUBTITLE_SIZE_SP = floatPreferencesKey("subtitle_size_sp")
        val SUBTITLE_COLOR = stringPreferencesKey("subtitle_color")
        val EPG_REMINDERS_CSV = stringPreferencesKey("epg_reminders_csv")
        val PLAYER_ENGINE = stringPreferencesKey("player_engine")
        val SKIPPED_UPDATE_FINGERPRINT = stringPreferencesKey("skipped_update_fingerprint")
        val REMOTE_RED_ACTION = stringPreferencesKey("remote_red_action")
        val REMOTE_GREEN_ACTION = stringPreferencesKey("remote_green_action")
        val REMOTE_YELLOW_ACTION = stringPreferencesKey("remote_yellow_action")
        val REMOTE_BLUE_ACTION = stringPreferencesKey("remote_blue_action")
        val APP_THEME = stringPreferencesKey("app_theme")
        val SEASONAL_THEME_MODE = stringPreferencesKey("seasonal_theme_mode")
        val LAST_LIVE_CHANNEL_ID = stringPreferencesKey("last_live_channel_id")
        val LAST_LIVE_CATEGORY = stringPreferencesKey("last_live_category")
        val LAST_MOVIE_CATEGORY = stringPreferencesKey("last_movie_category")
        val LAST_SERIES_CATEGORY = stringPreferencesKey("last_series_category")
        val FOLLOWED_TEAMS_JSON = stringPreferencesKey("followed_teams_json")
        val DEVICE_MAC_ADDRESS = stringPreferencesKey("device_mac_address")
        val DEVICE_ACTIVATION_KEY = stringPreferencesKey("device_activation_key")
        val CONTROL_PANEL_REMOTE_URL = stringPreferencesKey("control_panel_remote_url")
        val CONTROL_PANEL_BINDINGS_JSON = stringPreferencesKey("control_panel_bindings_json")
        val SCREENSAVER_ENABLED = booleanPreferencesKey("screensaver_enabled")
        val SCREENSAVER_IDLE_SECONDS = intPreferencesKey("screensaver_idle_seconds")
        val SCREENSAVER_SLIDE_SECONDS = intPreferencesKey("screensaver_slide_seconds")
        val SERVER_UPDATE_INTERVAL = stringPreferencesKey("server_update_interval")
        val LAST_AUTO_SYNC_MS = longPreferencesKey("last_auto_sync_ms")
        val NOTIF_MOVIES_ENABLED = booleanPreferencesKey("notif_movies_enabled")
        val NOTIF_SERIES_ENABLED = booleanPreferencesKey("notif_series_enabled")
        val NOTIF_NEW_MOVIES_ENABLED = booleanPreferencesKey("notif_new_movies_enabled")
        val NOTIF_NEW_EPISODES_ENABLED = booleanPreferencesKey("notif_new_episodes_enabled")
        val IS_PANEL_ACTIVATED = booleanPreferencesKey("is_panel_activated")
        val ALLOW_MANUAL_USER_PASS = booleanPreferencesKey("allow_manual_user_pass")
        val ALLOW_MAC_INPUT = booleanPreferencesKey("allow_mac_input")
        val ALLOW_SERVER_URL_INPUT = booleanPreferencesKey("allow_server_url_input")
        val DELIVERED_ADMIN_MSG_IDS_CSV = stringPreferencesKey("delivered_admin_msg_ids_csv")
        val ADMIN_MESSAGES_HISTORY_JSON = stringPreferencesKey("admin_messages_history_json")
        val STANDARD_PICTURE_PRESET_DEFAULT_V1 = booleanPreferencesKey("standard_picture_preset_default_v1")
        val HOME_VISIBILITY_JSON = stringPreferencesKey("home_visibility_json")
        val NETWORK_PROTECTION_JSON = stringPreferencesKey("network_protection_json")
        val NETWORK_PROTECTION_DEFAULT_OFF_V1 = booleanPreferencesKey("network_protection_default_off_v1")
    }

    private val json = Json { ignoreUnknownKeys = true }

    val activeServerId: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_SERVER_ID]?.takeIf { it > 0L }
    }

    val activeProfileId: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_PROFILE_ID]?.takeIf { it > 0L }
    }

    val appLanguage: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.APP_LANGUAGE] ?: AppLanguage.SYSTEM.name
        AppLanguage.entries.firstOrNull { it.name == raw } ?: AppLanguage.SYSTEM
    }

    val notificationsEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
    }

    val searchInterests: Flow<List<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.SEARCH_INTERESTS_CSV]
            .orEmpty()
            .split("|")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    val parentalPin: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.PARENTAL_PIN].orEmpty()
    }

    val lockedCategories: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.LOCKED_CATEGORIES_CSV]
            .orEmpty()
            .split("|")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    val subtitleStyle: Flow<SubtitleStyleConfig> = context.dataStore.data.map { prefs ->
        val size = (prefs[Keys.SUBTITLE_SIZE_SP] ?: 18f).coerceIn(12f, 34f)
        val colorName = prefs[Keys.SUBTITLE_COLOR] ?: SubtitleColorOption.WHITE.name
        val color = SubtitleColorOption.entries.firstOrNull { it.name == colorName } ?: SubtitleColorOption.WHITE
        SubtitleStyleConfig(fontSizeSp = size, colorOption = color)
    }

    val epgReminderIds: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.EPG_REMINDERS_CSV]
            .orEmpty()
            .split("|")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    val playerEngine: Flow<PlayerEngineMode> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.PLAYER_ENGINE] ?: PlayerEngineMode.AUTO.name
        PlayerEngineMode.entries.firstOrNull { it.name == raw } ?: PlayerEngineMode.AUTO
    }

    val skippedUpdateFingerprint: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.SKIPPED_UPDATE_FINGERPRINT].orEmpty()
    }

    val remoteShortcuts: Flow<RemoteColorShortcutsConfig> = context.dataStore.data.map { prefs ->
        val defaults = RemoteColorShortcutsConfig()
        fun parse(raw: String?, fallback: RemoteColorAction): RemoteColorAction =
            RemoteColorAction.entries.firstOrNull { it.name == raw } ?: fallback
        RemoteColorShortcutsConfig(
            red = parse(prefs[Keys.REMOTE_RED_ACTION], defaults.red),
            green = parse(prefs[Keys.REMOTE_GREEN_ACTION], defaults.green),
            yellow = parse(prefs[Keys.REMOTE_YELLOW_ACTION], defaults.yellow),
            blue = parse(prefs[Keys.REMOTE_BLUE_ACTION], defaults.blue),
        )
    }

    val appTheme: Flow<PlexoAppTheme> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.APP_THEME] ?: PlexoAppTheme.OCEAN_SAPPHIRE.name
        PlexoAppTheme.entries.firstOrNull { it.name == raw } ?: PlexoAppTheme.OCEAN_SAPPHIRE
    }

    val seasonalThemeMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.SEASONAL_THEME_MODE]?.takeIf { it.isNotBlank() }
            ?: com.example.ui.theme.SeasonalThemeManager.MODE_AUTO
    }

    val lastLiveChannelId: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_LIVE_CHANNEL_ID].orEmpty()
    }

    val lastLiveCategory: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_LIVE_CATEGORY].orEmpty()
    }

    val lastMovieCategory: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_MOVIE_CATEGORY].orEmpty()
    }

    val lastSeriesCategory: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_SERIES_CATEGORY].orEmpty()
    }

    val followedTeams: Flow<List<FollowedTeam>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.FOLLOWED_TEAMS_JSON].orEmpty()
        if (raw.isBlank()) emptyList()
        else runCatching { json.decodeFromString<List<FollowedTeam>>(raw) }.getOrDefault(emptyList())
    }

    val deviceMacAddress: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.DEVICE_MAC_ADDRESS].orEmpty()
    }

    val deviceActivationKey: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.DEVICE_ACTIVATION_KEY].orEmpty()
    }

    val controlPanelRemoteUrl: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.CONTROL_PANEL_REMOTE_URL]?.takeIf { it.isNotBlank() }
            ?: ControlPanelService.DEFAULT_CONTROL_PANEL_URL
    }

    val controlPanelBindings: Flow<List<ControlPanelDeviceBinding>> = context.dataStore.data.map { prefs ->
        ControlPanelService.decodeBindingsList(prefs[Keys.CONTROL_PANEL_BINDINGS_JSON].orEmpty())
    }

    val screensaverEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.SCREENSAVER_ENABLED] ?: true
    }

    val screensaverIdleSeconds: Flow<Int> = context.dataStore.data.map { prefs ->
        (prefs[Keys.SCREENSAVER_IDLE_SECONDS] ?: 120).coerceIn(30, 1800)
    }

    val screensaverSlideSeconds: Flow<Int> = context.dataStore.data.map { prefs ->
        (prefs[Keys.SCREENSAVER_SLIDE_SECONDS] ?: 8).coerceIn(4, 60)
    }

    val homeVisibility: Flow<HomeSectionVisibility> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.HOME_VISIBILITY_JSON].orEmpty()
        if (raw.isBlank()) HomeSectionVisibility()
        else runCatching { json.decodeFromString<HomeSectionVisibility>(raw) }.getOrDefault(HomeSectionVisibility())
    }

    val networkProtectionConfig: Flow<NetworkProtectionConfig> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.NETWORK_PROTECTION_JSON].orEmpty()
        if (raw.isBlank()) NetworkProtectionConfig()
        else runCatching { json.decodeFromString<NetworkProtectionConfig>(raw) }.getOrDefault(NetworkProtectionConfig())
    }

    val serverUpdateInterval: Flow<ServerUpdateInterval> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.SERVER_UPDATE_INTERVAL] ?: ServerUpdateInterval.EVERY_12_HOURS.name
        ServerUpdateInterval.entries.firstOrNull { it.name == raw } ?: ServerUpdateInterval.EVERY_12_HOURS
    }

    val lastAutoSyncMs: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_AUTO_SYNC_MS] ?: 0L
    }

    val notifMoviesEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.NOTIF_MOVIES_ENABLED] ?: true
    }

    val notifSeriesEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.NOTIF_SERIES_ENABLED] ?: true
    }

    val notifNewMoviesEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.NOTIF_NEW_MOVIES_ENABLED] ?: true
    }

    val notifNewEpisodesEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.NOTIF_NEW_EPISODES_ENABLED] ?: true
    }

    val isPanelActivated: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.IS_PANEL_ACTIVATED] ?: false
    }

    val allowManualUserPass: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.ALLOW_MANUAL_USER_PASS] ?: false
    }

    val allowMacInput: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.ALLOW_MAC_INPUT] ?: false
    }

    val allowServerUrlInput: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.ALLOW_SERVER_URL_INPUT] ?: false
    }

    val adminMessagesHistory: Flow<List<AdminPanelMessage>> = context.dataStore.data.map { prefs ->
        ControlPanelService.decodeMessagesList(prefs[Keys.ADMIN_MESSAGES_HISTORY_JSON].orEmpty())
    }

    suspend fun setActiveServer(serverId: Long?) {
        context.dataStore.edit { prefs ->
            if (serverId == null) prefs.remove(Keys.ACTIVE_SERVER_ID)
            else prefs[Keys.ACTIVE_SERVER_ID] = serverId
        }
    }

    suspend fun setActiveProfile(profileId: Long?) {
        context.dataStore.edit { prefs ->
            if (profileId == null) prefs.remove(Keys.ACTIVE_PROFILE_ID)
            else prefs[Keys.ACTIVE_PROFILE_ID] = profileId
        }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.name
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setParentalPin(pin: String) {
        context.dataStore.edit { prefs ->
            val clean = pin.filter { it.isDigit() }.take(4)
            if (clean.length == 4) prefs[Keys.PARENTAL_PIN] = clean
            else prefs.remove(Keys.PARENTAL_PIN)
        }
    }

    suspend fun setLockedCategories(categories: Set<String>) {
        context.dataStore.edit { prefs ->
            val clean = categories.map { it.trim().replace("|", " ") }.filter { it.isNotEmpty() }
            if (clean.isEmpty()) prefs.remove(Keys.LOCKED_CATEGORIES_CSV)
            else prefs[Keys.LOCKED_CATEGORIES_CSV] = clean.joinToString("|")
        }
    }

    suspend fun updateSubtitleStyle(fontSizeSp: Float? = null, colorOption: SubtitleColorOption? = null) {
        context.dataStore.edit { prefs ->
            if (fontSizeSp != null) prefs[Keys.SUBTITLE_SIZE_SP] = fontSizeSp.coerceIn(12f, 34f)
            if (colorOption != null) prefs[Keys.SUBTITLE_COLOR] = colorOption.name
        }
    }

    suspend fun setEpgReminderActive(programId: String, active: Boolean) {
        val clean = programId.trim().replace("|", "_")
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.EPG_REMINDERS_CSV]
                .orEmpty()
                .split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            if (active) current.add(clean) else current.remove(clean)
            if (current.isEmpty()) prefs.remove(Keys.EPG_REMINDERS_CSV)
            else prefs[Keys.EPG_REMINDERS_CSV] = current.take(50).joinToString("|")
        }
    }

    suspend fun recordSearchInterest(term: String) {
        val clean = term.trim().replace("|", " ")
        if (clean.length < 2) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.SEARCH_INTERESTS_CSV]
                .orEmpty()
                .split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals(clean, ignoreCase = true) }
            val updated = (listOf(clean) + current).take(15)
            prefs[Keys.SEARCH_INTERESTS_CSV] = updated.joinToString("|")
        }
    }

    suspend fun setPlayerEngine(engine: PlayerEngineMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PLAYER_ENGINE] = engine.name
        }
    }

    suspend fun setSkippedUpdateFingerprint(fingerprint: String) {
        context.dataStore.edit { prefs ->
            if (fingerprint.isBlank()) prefs.remove(Keys.SKIPPED_UPDATE_FINGERPRINT)
            else prefs[Keys.SKIPPED_UPDATE_FINGERPRINT] = fingerprint
        }
    }

    suspend fun setRemoteShortcut(button: RemoteColorButton, action: RemoteColorAction) {
        context.dataStore.edit { prefs ->
            val key = when (button) {
                RemoteColorButton.RED -> Keys.REMOTE_RED_ACTION
                RemoteColorButton.GREEN -> Keys.REMOTE_GREEN_ACTION
                RemoteColorButton.YELLOW -> Keys.REMOTE_YELLOW_ACTION
                RemoteColorButton.BLUE -> Keys.REMOTE_BLUE_ACTION
            }
            prefs[key] = action.name
        }
    }

    suspend fun resetRemoteShortcuts() {
        val defaults = RemoteColorShortcutsConfig()
        context.dataStore.edit { prefs ->
            prefs[Keys.REMOTE_RED_ACTION] = defaults.red.name
            prefs[Keys.REMOTE_GREEN_ACTION] = defaults.green.name
            prefs[Keys.REMOTE_YELLOW_ACTION] = defaults.yellow.name
            prefs[Keys.REMOTE_BLUE_ACTION] = defaults.blue.name
        }
    }

    suspend fun setAppTheme(theme: PlexoAppTheme) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_THEME] = theme.name
        }
    }

    suspend fun setSeasonalThemeMode(mode: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SEASONAL_THEME_MODE] = mode.trim().uppercase().ifBlank {
                com.example.ui.theme.SeasonalThemeManager.MODE_AUTO
            }
        }
    }

    suspend fun setLastLiveChannel(channelId: String, categoryName: String) {
        context.dataStore.edit { prefs ->
            if (channelId.isNotBlank()) prefs[Keys.LAST_LIVE_CHANNEL_ID] = channelId
            if (categoryName.isNotBlank()) prefs[Keys.LAST_LIVE_CATEGORY] = categoryName
        }
    }

    suspend fun setLastMovieCategory(category: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_MOVIE_CATEGORY] = category
        }
    }

    suspend fun setLastSeriesCategory(category: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_SERIES_CATEGORY] = category
        }
    }

    suspend fun toggleFollowTeam(team: FollowedTeam) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FOLLOWED_TEAMS_JSON]
                ?.takeIf { it.isNotBlank() }
                ?.let { runCatching { json.decodeFromString<List<FollowedTeam>>(it) }.getOrNull() }
                .orEmpty()
                .toMutableList()
            val existingIdx = current.indexOfFirst { it.teamId == team.teamId }
            if (existingIdx >= 0) {
                current.removeAt(existingIdx)
            } else {
                current.add(0, team)
            }
            if (current.isEmpty()) {
                prefs.remove(Keys.FOLLOWED_TEAMS_JSON)
            } else {
                prefs[Keys.FOLLOWED_TEAMS_JSON] = json.encodeToString(current.take(24))
            }
        }
    }

    @SuppressLint("HardwareIds")
    suspend fun ensureDeviceIdentity(): Pair<String, String> {
        val currentPrefs = context.dataStore.data.first()
        var mac = currentPrefs[Keys.DEVICE_MAC_ADDRESS].orEmpty()
        var key = currentPrefs[Keys.DEVICE_ACTIVATION_KEY].orEmpty()
        if (!ControlPanelService.isValidMacAddress(mac)) {
            val androidId = runCatching {
                Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            }.getOrNull().orEmpty()
            val seed = if (androidId.isNotBlank()) "${context.packageName}:$androidId" else UUID.randomUUID().toString()
            mac = ControlPanelService.generateDeterministicMac(seed)
        }
        if (!ControlPanelService.isValidActivationKey(key)) {
            key = ControlPanelService.generateRandomActivationKey()
        }
        context.dataStore.edit { prefs ->
            prefs[Keys.DEVICE_MAC_ADDRESS] = mac
            prefs[Keys.DEVICE_ACTIVATION_KEY] = key
        }
        return mac to key
    }

    suspend fun regenerateDeviceActivationKey(): String {
        val next = ControlPanelService.generateRandomActivationKey()
        context.dataStore.edit { prefs ->
            prefs[Keys.DEVICE_ACTIVATION_KEY] = next
        }
        return next
    }

    suspend fun setControlPanelRemoteUrl(url: String) {
        val clean = url.trim().trimEnd('/')
        context.dataStore.edit { prefs ->
            if (clean.isBlank()) prefs.remove(Keys.CONTROL_PANEL_REMOTE_URL)
            else prefs[Keys.CONTROL_PANEL_REMOTE_URL] = clean
        }
    }

    suspend fun upsertControlPanelBinding(binding: ControlPanelDeviceBinding) {
        val normalized = binding.copy(
            id = binding.id.ifBlank {
                "${ControlPanelService.normalizeMacAddress(binding.macAddress)}_${ControlPanelService.normalizeActivationKey(binding.activationKey)}"
            },
            macAddress = ControlPanelService.normalizeMacAddress(binding.macAddress),
            activationKey = ControlPanelService.normalizeActivationKey(binding.activationKey),
            updatedAtMs = if (binding.updatedAtMs > 0L) binding.updatedAtMs else System.currentTimeMillis(),
        )
        context.dataStore.edit { prefs ->
            val current = ControlPanelService.decodeBindingsList(prefs[Keys.CONTROL_PANEL_BINDINGS_JSON].orEmpty())
                .filterNot {
                    ControlPanelService.normalizeMacAddress(it.macAddress) == normalized.macAddress &&
                        ControlPanelService.normalizeActivationKey(it.activationKey) == normalized.activationKey
                }
                .toMutableList()
            current.add(0, normalized)
            prefs[Keys.CONTROL_PANEL_BINDINGS_JSON] = ControlPanelService.encodeBindingsList(current.take(64))
        }
    }

    suspend fun removeControlPanelBinding(macAddress: String) {
        val normMac = ControlPanelService.normalizeMacAddress(macAddress)
        context.dataStore.edit { prefs ->
            val updated = ControlPanelService.decodeBindingsList(prefs[Keys.CONTROL_PANEL_BINDINGS_JSON].orEmpty())
                .filterNot { ControlPanelService.normalizeMacAddress(it.macAddress) == normMac }
            if (updated.isEmpty()) prefs.remove(Keys.CONTROL_PANEL_BINDINGS_JSON)
            else prefs[Keys.CONTROL_PANEL_BINDINGS_JSON] = ControlPanelService.encodeBindingsList(updated)
        }
    }

    suspend fun setScreensaverEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SCREENSAVER_ENABLED] = enabled
        }
    }

    suspend fun setScreensaverIdleSeconds(seconds: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SCREENSAVER_IDLE_SECONDS] = seconds.coerceIn(30, 1800)
        }
    }

    suspend fun setScreensaverSlideSeconds(seconds: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SCREENSAVER_SLIDE_SECONDS] = seconds.coerceIn(4, 60)
        }
    }

    suspend fun setHomeVisibility(config: HomeSectionVisibility) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HOME_VISIBILITY_JSON] = json.encodeToString(config)
        }
    }

    suspend fun setNetworkProtectionConfig(config: NetworkProtectionConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NETWORK_PROTECTION_JSON] = json.encodeToString(config)
            prefs[Keys.NETWORK_PROTECTION_DEFAULT_OFF_V1] = true
        }
    }

    suspend fun ensureNetworkProtectionDefaultOffOnce() {
        context.dataStore.edit { prefs ->
            if (prefs[Keys.NETWORK_PROTECTION_DEFAULT_OFF_V1] == true) return@edit
            val existing = prefs[Keys.NETWORK_PROTECTION_JSON].orEmpty()
            val updated = if (existing.isBlank()) {
                NetworkProtectionConfig(mode = AntiBlockMode.OFF)
            } else {
                runCatching { json.decodeFromString<NetworkProtectionConfig>(existing) }
                    .getOrDefault(NetworkProtectionConfig(mode = AntiBlockMode.OFF))
                    .copy(mode = AntiBlockMode.OFF)
            }
            prefs[Keys.NETWORK_PROTECTION_JSON] = json.encodeToString(updated)
            prefs[Keys.NETWORK_PROTECTION_DEFAULT_OFF_V1] = true
        }
    }

    suspend fun setServerUpdateInterval(interval: ServerUpdateInterval) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SERVER_UPDATE_INTERVAL] = interval.name
        }
    }

    suspend fun setLastAutoSyncMs(timestampMs: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_AUTO_SYNC_MS] = timestampMs
        }
    }

    suspend fun setNotifMoviesEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIF_MOVIES_ENABLED] = enabled
        }
    }

    suspend fun setNotifSeriesEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIF_SERIES_ENABLED] = enabled
        }
    }

    suspend fun setNotifNewMoviesEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIF_NEW_MOVIES_ENABLED] = enabled
        }
    }

    suspend fun setNotifNewEpisodesEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIF_NEW_EPISODES_ENABLED] = enabled
        }
    }

    suspend fun setPanelActivationState(
        activated: Boolean,
        allowManualUserPass: Boolean,
        allowMacInput: Boolean = false,
        allowServerUrlInput: Boolean = false,
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_PANEL_ACTIVATED] = activated
            prefs[Keys.ALLOW_MANUAL_USER_PASS] = activated && allowManualUserPass
            prefs[Keys.ALLOW_MAC_INPUT] = activated && allowMacInput
            prefs[Keys.ALLOW_SERVER_URL_INPUT] = activated && allowServerUrlInput
        }
    }

    suspend fun recordAdminMessages(incoming: List<AdminPanelMessage>): List<AdminPanelMessage> {
        if (incoming.isEmpty()) return emptyList()
        val newlyArrived = mutableListOf<AdminPanelMessage>()
        context.dataStore.edit { prefs ->
            val deliveredSet = prefs[Keys.DELIVERED_ADMIN_MSG_IDS_CSV]
                .orEmpty()
                .split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            val existingHistory = ControlPanelService.decodeMessagesList(
                prefs[Keys.ADMIN_MESSAGES_HISTORY_JSON].orEmpty()
            ).toMutableList()
            val existingIds = existingHistory.map { it.id }.toMutableSet()

            for (msg in incoming.sortedBy { it.createdAtMs }) {
                if (msg.id !in deliveredSet) {
                    newlyArrived.add(msg)
                    deliveredSet.add(msg.id)
                }
                if (msg.id !in existingIds) {
                    existingHistory.add(0, msg)
                    existingIds.add(msg.id)
                }
            }
            val trimmedHistory = existingHistory
                .sortedByDescending { it.createdAtMs }
                .take(40)
            prefs[Keys.ADMIN_MESSAGES_HISTORY_JSON] = ControlPanelService.encodeMessagesList(trimmedHistory)
            prefs[Keys.DELIVERED_ADMIN_MSG_IDS_CSV] = deliveredSet.toList().takeLast(120).joinToString("|")
        }
        return newlyArrived
    }

    suspend fun consumeStandardPicturePresetMigration(): Boolean {
        var shouldMigrate = false
        context.dataStore.edit { prefs ->
            if (prefs[Keys.STANDARD_PICTURE_PRESET_DEFAULT_V1] != true) {
                prefs[Keys.STANDARD_PICTURE_PRESET_DEFAULT_V1] = true
                shouldMigrate = true
            }
        }
        return shouldMigrate
    }
}
