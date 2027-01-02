package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.ai.AiConversationTurn
import com.example.ai.GeminiMatchedRecommendation
import com.example.ai.GeminiMovieSearchService
import com.example.ai.SmartSearchPreferences
import com.example.data.PlexoRepository
import com.example.data.local.EpisodeEntity
import com.example.data.local.OfflineDownloadEntity
import com.example.data.local.ProfileCategoryConfigEntity
import com.example.data.local.ReleaseNotificationEntity
import com.example.data.local.ServerConnectionEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.local.WatchlistEntity
import com.example.data.local.WatchlistItemEntity
import com.example.data.network.AppUpdateChecker
import com.example.data.network.MediaGroupingUtils
import com.example.data.network.WeatherLocationService
import com.example.data.network.WorldSportsService
import com.example.data.sync.AdminPanelMessage
import com.example.data.sync.ControlPanelDeviceBinding
import com.example.data.sync.ControlPanelService
import com.example.data.sync.DeviceHeartbeatRequest
import com.example.data.sync.QrMatrixData
import com.example.data.sync.QrSyncManager
import com.example.notifications.PlexoNotificationHelper
import com.example.data.translation.LocalMetadataTranslator
import com.example.data.translation.LocalMetadataTranslator.Companion.PreparedCatalogSearchIndex
import com.example.data.translation.LocalizedMediaMetadata
import com.example.localization.PlexoStrings
import com.example.localization.resolveStrings
import com.example.model.AppLanguage
import com.example.model.AppUpdateInfo
import com.example.model.AuthMethod
import com.example.model.CategoryOrderHelper
import com.example.model.ChannelEpgSummary
import com.example.model.EpgProgram
import com.example.model.EpisodeItem
import com.example.model.FollowedTeam
import com.example.model.HomeSectionVisibility
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.NetworkProtectionConfig
import com.example.model.NetworkProtectionStatus
import com.example.model.PersonCredits
import com.example.model.PicturePreset
import com.example.screensaver.DreamSlideEntry
import com.example.screensaver.PlexoDreamCache
import com.example.model.PlaybackConfig
import com.example.model.PlayerEngineMode
import com.example.model.PlexoAppTheme
import com.example.model.PlexoProfileMode
import com.example.model.RemoteColorAction
import com.example.model.RemoteColorButton
import com.example.model.RemoteColorShortcutsConfig
import com.example.model.ServerSpeedReport
import com.example.model.ServerUpdateInterval
import com.example.model.ServerVersion
import com.example.model.SubtitleColorOption
import com.example.model.SubtitleStyleConfig
import com.example.model.TeamDetailsUiState
import com.example.model.WeatherInfo
import com.example.model.WorldSportsEvent
import com.example.player.PlexoPlayerFactory
import com.example.ui.theme.SeasonalOccasion
import com.example.ui.theme.SeasonalThemeManager
import com.example.update.InAppUpdateManager
import com.example.update.InAppUpdateState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

data class QrPairingUiState(
    val qrMatrix: QrMatrixData? = null,
    val deepLink: String = "",
    val lanEndpoint: String? = null,
    val pairingCode: String = "",
    val profileCount: Int = 0,
    val isGuestReceiveMode: Boolean = false,
    val loginCompletedNonce: Long = 0L,
    val shareOfficialUrl: String = QrSyncManager.OFFICIAL_APP_DOWNLOAD_URL,
    val shareOfficialQr: QrMatrixData? = null,
    val shareWifiUrl: String? = null,
    val shareWifiQr: QrMatrixData? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val isBusy: Boolean = false,
)

data class AiChatMessageUi(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val recommendations: List<GeminiMatchedRecommendation> = emptyList(),
    val isPlaceholder: Boolean = false,
)

data class AiSearchChatUiState(
    val messages: List<AiChatMessageUi> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val lastFailedPrompt: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class PlexoViewModel @JvmOverloads constructor(
    application: Application,
) : AndroidViewModel(application) {

    val repository = PlexoRepository(application)

    val measuredResolutions: StateFlow<Map<String, String>> = repository.measuredResolutions

    val appLanguage: StateFlow<AppLanguage> = repository.prefs.appLanguage
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppLanguage.SYSTEM)

    private val _pendingAppTheme = MutableStateFlow<PlexoAppTheme?>(null)
    private val _manualThemeOverrideInSpecialMode = MutableStateFlow<PlexoAppTheme?>(null)
    private val _showModeSelector = MutableStateFlow(false)
    val showModeSelector: StateFlow<Boolean> = _showModeSelector.asStateFlow()
    private val _modeEditorTargetProfileId = MutableStateFlow<Long?>(null)
    val modeEditorTargetProfileId: StateFlow<Long?> = _modeEditorTargetProfileId.asStateFlow()
    private val _optimisticProfileId = MutableStateFlow<Long?>(null)
    private val _aiSearchChatState = MutableStateFlow(AiSearchChatUiState())
    val aiSearchChatState: StateFlow<AiSearchChatUiState> = _aiSearchChatState.asStateFlow()
    private val aiConversationHistory = mutableListOf<AiConversationTurn>()

    val strings: StateFlow<PlexoStrings> = appLanguage
        .map { resolveStrings(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, resolveStrings(AppLanguage.SYSTEM))

    val notificationsEnabled: StateFlow<Boolean> = repository.prefs.notificationsEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val notifMoviesEnabled: StateFlow<Boolean> = repository.prefs.notifMoviesEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val notifSeriesEnabled: StateFlow<Boolean> = repository.prefs.notifSeriesEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val notifNewMoviesEnabled: StateFlow<Boolean> = repository.prefs.notifNewMoviesEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val notifNewEpisodesEnabled: StateFlow<Boolean> = repository.prefs.notifNewEpisodesEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val serverUpdateInterval: StateFlow<ServerUpdateInterval> = repository.prefs.serverUpdateInterval
        .stateIn(viewModelScope, SharingStarted.Eagerly, ServerUpdateInterval.EVERY_12_HOURS)

    val activeServerId: StateFlow<Long?> = repository.prefs.activeServerId
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val activeProfileId: StateFlow<Long?> = combine(
        repository.prefs.activeProfileId,
        _optimisticProfileId,
    ) { stored, optimistic ->
        optimistic ?: stored
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val savedServers: StateFlow<List<ServerConnectionEntity>> = repository.observeServers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeServer: StateFlow<ServerConnectionEntity?> = combine(savedServers, activeServerId) { servers, sid ->
        sid?.let { id -> servers.firstOrNull { it.id == id } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val playerEngine: StateFlow<PlayerEngineMode> = repository.prefs.playerEngine
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlayerEngineMode.AUTO)

    val remoteShortcuts: StateFlow<RemoteColorShortcutsConfig> = repository.prefs.remoteShortcuts
        .stateIn(viewModelScope, SharingStarted.Eagerly, RemoteColorShortcutsConfig())

    val screensaverEnabled: StateFlow<Boolean> = repository.prefs.screensaverEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val screensaverIdleSeconds: StateFlow<Int> = repository.prefs.screensaverIdleSeconds
        .stateIn(viewModelScope, SharingStarted.Eagerly, 120)

    val screensaverSlideSeconds: StateFlow<Int> = repository.prefs.screensaverSlideSeconds
        .stateIn(viewModelScope, SharingStarted.Eagerly, 8)

    val homeVisibility: StateFlow<HomeSectionVisibility> = repository.prefs.homeVisibility
        .stateIn(viewModelScope, SharingStarted.Eagerly, HomeSectionVisibility())

    val networkProtectionConfig: StateFlow<NetworkProtectionConfig> = repository.prefs.networkProtectionConfig
        .stateIn(viewModelScope, SharingStarted.Eagerly, NetworkProtectionConfig())

    private val _networkProtectionStatus = MutableStateFlow(NetworkProtectionStatus())
    val networkProtectionStatus: StateFlow<NetworkProtectionStatus> = _networkProtectionStatus.asStateFlow()

    val lastLiveChannelId: StateFlow<String?> = repository.prefs.lastLiveChannelId
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val lastLiveCategory: StateFlow<String?> = repository.prefs.lastLiveCategory
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val lastMovieCategory: StateFlow<String?> = repository.prefs.lastMovieCategory
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val lastSeriesCategory: StateFlow<String?> = repository.prefs.lastSeriesCategory
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val profiles: StateFlow<List<UserProfileEntity>> = activeServerId
        .flatMapLatest { sid -> if (sid == null) flowOf(emptyList()) else repository.observeProfiles(sid) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeProfile: StateFlow<UserProfileEntity?> = combine(profiles, activeProfileId) { list, pid ->
        list.firstOrNull { it.id == pid } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val activeProfileMode: StateFlow<PlexoProfileMode> = activeProfile
        .map { CategoryOrderHelper.resolveProfileMode(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlexoProfileMode.ORIGINAL)

    val appTheme: StateFlow<PlexoAppTheme> = combine(
        repository.prefs.appTheme,
        _pendingAppTheme,
        activeProfileMode,
        _manualThemeOverrideInSpecialMode,
    ) { stored, pending, mode, specialOverride ->
        specialOverride ?: when (mode) {
            PlexoProfileMode.KIDS -> PlexoAppTheme.KIDS_WONDERLAND
            PlexoProfileMode.SPORTS -> PlexoAppTheme.SPORTS_ARENA
            PlexoProfileMode.ORIGINAL, PlexoProfileMode.CUSTOM -> pending ?: stored
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, PlexoAppTheme.CRIMSON_CINEMA)

    val seasonalThemeMode: StateFlow<String> = repository.prefs.seasonalThemeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, SeasonalThemeManager.MODE_AUTO)

    val activeSeasonalOccasion: StateFlow<SeasonalOccasion> = seasonalThemeMode
        .map { mode -> SeasonalThemeManager.resolveActiveOccasion(mode) }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            SeasonalThemeManager.resolveActiveOccasion(SeasonalThemeManager.MODE_AUTO),
        )

    val catalog: StateFlow<List<MediaItem>> = activeServerId
        .flatMapLatest { sid -> if (sid == null) flowOf(emptyList()) else repository.observeCatalog(sid) }
        .conflate()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val categoryConfigs: StateFlow<List<ProfileCategoryConfigEntity>> = activeProfileId
        .flatMapLatest { pid -> if (pid == null) flowOf(emptyList()) else repository.observeCategoryConfigs(pid) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    data class CatalogPartitions(
        val live: List<MediaItem> = emptyList(),
        val movies: List<MediaItem> = emptyList(),
        val series: List<MediaItem> = emptyList(),
    )

    private data class CachedModeSnapshot(
        val visible: List<MediaItem>,
        val partitions: CatalogPartitions,
    )

    private val modeCatalogCache = java.util.concurrent.ConcurrentHashMap<String, CachedModeSnapshot>()

    private fun buildPartitions(items: List<MediaItem>): CatalogPartitions {
        if (items.isEmpty()) return CatalogPartitions()
        val liveList = ArrayList<MediaItem>(items.size / 3 + 16)
        val movieList = ArrayList<MediaItem>(items.size / 2 + 16)
        val seriesList = ArrayList<MediaItem>(items.size / 6 + 16)
        for (item in items) {
            when (item.type) {
                MediaType.LIVE -> liveList.add(item)
                MediaType.MOVIE -> movieList.add(item)
                MediaType.SERIES -> seriesList.add(item)
            }
        }
        return CatalogPartitions(live = liveList, movies = movieList, series = seriesList)
    }

    private fun buildModeCacheKey(
        items: List<MediaItem>,
        configs: List<ProfileCategoryConfigEntity>,
        profile: UserProfileEntity?,
    ): String {
        val cfgSig = if (configs.isEmpty()) 0 else configs.hashCode()
        val pSig = if (profile == null) {
            "null"
        } else {
            "${profile.id}:${profile.profileMode}:${profile.isKidsMode}:" +
                "${profile.customLiveCategoriesCsv.hashCode()}:" +
                "${profile.customMovieCategoriesCsv.hashCode()}:" +
                "${profile.customSeriesCategoriesCsv.hashCode()}:" +
                "${profile.customChannelIdsCsv.hashCode()}"
        }
        return "${System.identityHashCode(items)}:${items.size}:$cfgSig:$pSig"
    }

    private fun getOrComputeModeSnapshot(
        items: List<MediaItem>,
        configs: List<ProfileCategoryConfigEntity>,
        profile: UserProfileEntity?,
    ): CachedModeSnapshot {
        if (items.isEmpty()) return CachedModeSnapshot(emptyList(), CatalogPartitions())
        val key = buildModeCacheKey(items, configs, profile)
        modeCatalogCache[key]?.let { return it }
        val modeFiltered = CategoryOrderHelper.filterForProfile(items, profile)
        val ordered = CategoryOrderHelper.applyCategoryFilterAndOrder(modeFiltered, configs)
        val snapshot = CachedModeSnapshot(
            visible = ordered,
            partitions = buildPartitions(ordered),
        )
        val maxCache = com.example.util.DeviceMemoryProfile.of(getApplication()).maxModeCatalogCacheEntries
        if (modeCatalogCache.size >= maxCache) {
            modeCatalogCache.clear()
        }
        modeCatalogCache[key] = snapshot
        return snapshot
    }

    private val currentModeSnapshot: StateFlow<CachedModeSnapshot> = combine(
        catalog,
        categoryConfigs,
        activeProfile,
    ) { items, configs, profile ->
        getOrComputeModeSnapshot(items, configs, profile)
    }
        .conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, CachedModeSnapshot(emptyList(), CatalogPartitions()))

    val visibleCatalog: StateFlow<List<MediaItem>> = currentModeSnapshot
        .map { it.visible }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val partitionedCatalog: StateFlow<CatalogPartitions> = currentModeSnapshot
        .map { it.partitions }
        .stateIn(viewModelScope, SharingStarted.Eagerly, CatalogPartitions())

    val liveCatalog: StateFlow<List<MediaItem>> = partitionedCatalog
        .map { it.live }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val moviesCatalog: StateFlow<List<MediaItem>> = partitionedCatalog
        .map { it.movies }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val seriesCatalog: StateFlow<List<MediaItem>> = partitionedCatalog
        .map { it.series }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val catalogSearchIndex: StateFlow<PreparedCatalogSearchIndex> = visibleCatalog
        .map { items -> LocalMetadataTranslator.prepareCatalogSearchIndex(items) }
        .conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(15_000L), PreparedCatalogSearchIndex())

    val searchInterests: StateFlow<List<String>> = repository.prefs.searchInterests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val parentalPin: StateFlow<String> = repository.prefs.parentalPin
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val lockedCategories: StateFlow<Set<String>> = repository.prefs.lockedCategories
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    private val _unlockedCategoriesSession = MutableStateFlow<Set<String>>(emptySet())
    val unlockedCategoriesSession: StateFlow<Set<String>> = _unlockedCategoriesSession.asStateFlow()

    val subtitleStyle: StateFlow<SubtitleStyleConfig> = repository.prefs.subtitleStyle
        .stateIn(viewModelScope, SharingStarted.Eagerly, SubtitleStyleConfig())

    val epgReminderIds: StateFlow<Set<String>> = repository.prefs.epgReminderIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val favoriteIds: StateFlow<Set<String>> = activeProfileId
        .flatMapLatest { pid -> if (pid == null) flowOf(emptySet()) else repository.observeFavoriteIds(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val watchlists: StateFlow<List<WatchlistEntity>> = activeProfileId
        .flatMapLatest { pid -> if (pid == null) flowOf(emptyList()) else repository.observeWatchlists(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchlistItems: StateFlow<List<WatchlistItemEntity>> = activeProfileId
        .flatMapLatest { pid -> if (pid == null) flowOf(emptyList()) else repository.observeWatchlistItems(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchHistory: StateFlow<List<WatchHistoryEntity>> = activeProfileId
        .flatMapLatest { pid -> if (pid == null) flowOf(emptyList()) else repository.observeWatchHistory(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val historyRecommendationSeeds = watchHistory
        .map { list ->
            list.map { CategoryOrderHelper.HistoryWatchSeed(it.mediaId, it.title) }
        }
        .distinctUntilChanged()

    private val watchedHistorySeeds = watchHistory
        .map { list ->
            list.asSequence()
                .filter { CategoryOrderHelper.isHistoryEntryWatched(it) }
                .map { CategoryOrderHelper.HistoryWatchSeed(it.mediaId, it.title) }
                .toList()
        }
        .distinctUntilChanged()

    val watchedMediaIds: StateFlow<Set<String>> = combine(
        watchedHistorySeeds,
        catalog,
    ) { watchedSeeds, items ->
        if (watchedSeeds.isEmpty()) {
            emptySet()
        } else {
            val watchedEpisodeIds = watchedSeeds.map { it.mediaId }
            val dbSeriesIds = repository.getWatchedSeriesIds(watchedEpisodeIds)
            CategoryOrderHelper.resolveWatchedMediaIdsFromSeeds(
                catalog = items,
                watchedSeeds = watchedSeeds,
                dbWatchedSeriesIds = dbSeriesIds,
            )
        }
    }
        .conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val downloads: StateFlow<List<OfflineDownloadEntity>> = activeProfileId
        .flatMapLatest { pid -> if (pid == null) flowOf(emptyList()) else repository.observeDownloads(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadFailureReasons: StateFlow<Map<String, String>> =
        repository.downloadManager.failureReasons

    val notifications: StateFlow<List<ReleaseNotificationEntity>> = activeServerId
        .flatMapLatest { sid -> if (sid == null) flowOf(emptyList()) else repository.observeNotifications(sid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pickedForYou: StateFlow<List<MediaItem>> = combine(
        visibleCatalog,
        historyRecommendationSeeds,
        favoriteIds,
        searchInterests,
    ) { visible, historySeeds, favs, searches ->
        CategoryOrderHelper.buildPersonalizedRecommendationsFromSeeds(
            visibleCatalog = visible,
            historySeeds = historySeeds,
            favoriteIds = favs,
            searchInterests = searches,
        )
    }
        .conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pickedMovies: StateFlow<List<MediaItem>> = combine(
        moviesCatalog,
        historyRecommendationSeeds,
        favoriteIds,
        searchInterests,
    ) { movies, historySeeds, favs, searches ->
        CategoryOrderHelper.buildPersonalizedRecommendationsFromSeeds(
            visibleCatalog = movies,
            historySeeds = historySeeds,
            favoriteIds = favs,
            searchInterests = searches,
        )
    }
        .conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pickedSeries: StateFlow<List<MediaItem>> = combine(
        seriesCatalog,
        historyRecommendationSeeds,
        favoriteIds,
        searchInterests,
    ) { series, historySeeds, favs, searches ->
        CategoryOrderHelper.buildPersonalizedRecommendationsFromSeeds(
            visibleCatalog = series,
            historySeeds = historySeeds,
            favoriteIds = favs,
            searchInterests = searches,
        )
    }
        .conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val latestCatalogShowcase: StateFlow<List<MediaItem>> = combine(
        moviesCatalog,
        seriesCatalog,
    ) { movies, series ->
        val topPool = ArrayList<MediaItem>(64)
        fun consider(item: MediaItem) {
            if (topPool.size < 64) {
                topPool.add(item)
                return
            }
            var worstIdx = 0
            var worst = topPool[0]
            for (j in 1 until topPool.size) {
                val cur = topPool[j]
                if (cur.addedTimestamp < worst.addedTimestamp ||
                    (cur.addedTimestamp == worst.addedTimestamp && cur.serverOrder < worst.serverOrder)
                ) {
                    worst = cur
                    worstIdx = j
                }
            }
            if (item.addedTimestamp > worst.addedTimestamp ||
                (item.addedTimestamp == worst.addedTimestamp && item.serverOrder > worst.serverOrder)
            ) {
                topPool[worstIdx] = item
            }
        }
        for (i in movies.indices) consider(movies[i])
        for (i in series.indices) consider(series[i])
        val sorted = topPool
            .sortedWith(
                compareByDescending<MediaItem> { it.addedTimestamp }
                    .thenByDescending { it.serverOrder }
            )
            .distinctBy { it.groupKey }
        val withArtwork = sorted.filter { it.backdropUrl.isNotBlank() || it.posterUrl.isNotBlank() }
        (if (withArtwork.isNotEmpty()) withArtwork else sorted).take(14)
    }
        .conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isConnecting = MutableStateFlow(false)
    val isConnecting: StateFlow<Boolean> = _isConnecting.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _activePlayback = MutableStateFlow<PlaybackConfig?>(null)
    val activePlayback: StateFlow<PlaybackConfig?> = _activePlayback.asStateFlow()

    // Detail screen state
    private val _selectedDetailItem = MutableStateFlow<MediaItem?>(null)
    val selectedDetailItem: StateFlow<MediaItem?> = _selectedDetailItem.asStateFlow()

    private val _localizedDetail = MutableStateFlow<LocalizedMediaMetadata?>(null)
    val localizedDetail: StateFlow<LocalizedMediaMetadata?> = _localizedDetail.asStateFlow()

    private val _serverVersions = MutableStateFlow<List<ServerVersion>>(emptyList())
    val serverVersions: StateFlow<List<ServerVersion>> = _serverVersions.asStateFlow()

    private val _episodes = MutableStateFlow<List<EpisodeItem>>(emptyList())
    val episodes: StateFlow<List<EpisodeItem>> = _episodes.asStateFlow()
    private val _isLoadingEpisodes = MutableStateFlow(false)
    val isLoadingEpisodes: StateFlow<Boolean> = _isLoadingEpisodes.asStateFlow()

    private val _similarItems = MutableStateFlow<List<MediaItem>>(emptyList())
    val similarItems: StateFlow<List<MediaItem>> = _similarItems.asStateFlow()

    private val _selectedPerson = MutableStateFlow<PersonCredits?>(null)
    val selectedPerson: StateFlow<PersonCredits?> = _selectedPerson.asStateFlow()

    private val personCreditsCacheLock = Any()
    private val personCreditsCache = object : LinkedHashMap<String, PersonCredits>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, PersonCredits>?): Boolean = size > 60
    }
    private val personKnownTitlesCache = object : LinkedHashMap<String, MutableSet<String>>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, MutableSet<String>>?): Boolean = size > 60
    }

    private var detailLoadJob: Job? = null

    private val _isManualRefreshing = MutableStateFlow(false)
    val serverSyncProgress: StateFlow<com.example.data.ServerSyncProgress> = repository.serverSyncProgress
    val isRefreshingCatalog: StateFlow<Boolean> = combine(_isManualRefreshing, repository.isBackgroundSyncing) { manual, bg ->
        manual || bg
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _isAppStartupReady = MutableStateFlow(false)
    val isAppStartupReady: StateFlow<Boolean> = _isAppStartupReady.asStateFlow()

    private val _startupProgress = MutableStateFlow(0.15f)
    val startupProgress: StateFlow<Float> = _startupProgress.asStateFlow()

    private val _startupStage = MutableStateFlow(0)
    val startupStage: StateFlow<Int> = _startupStage.asStateFlow()

    private val _refreshMessage = MutableStateFlow<String?>(null)
    val refreshMessage: StateFlow<String?> = _refreshMessage.asStateFlow()

    private val _qrPairingState = MutableStateFlow(QrPairingUiState())
    val qrPairingState: StateFlow<QrPairingUiState> = _qrPairingState.asStateFlow()

    private val _channelEpgMap = MutableStateFlow<Map<String, ChannelEpgSummary>>(emptyMap())
    val channelEpgMap: StateFlow<Map<String, ChannelEpgSummary>> = _channelEpgMap.asStateFlow()

    private val epgCacheTimestamps = ConcurrentHashMap<String, Long>()
    private val epgSemaphore = Semaphore(4)

    private val _serverSpeedReport = MutableStateFlow(ServerSpeedReport())
    val serverSpeedReport: StateFlow<ServerSpeedReport> = _serverSpeedReport.asStateFlow()

    private val _weatherInfo = MutableStateFlow<WeatherInfo?>(null)
    val weatherInfo: StateFlow<WeatherInfo?> = _weatherInfo.asStateFlow()

    private val _worldSportsEvents = MutableStateFlow<List<WorldSportsEvent>>(emptyList())
    val worldSportsEvents: StateFlow<List<WorldSportsEvent>> = _worldSportsEvents.asStateFlow()

    private val _isLoadingSportsEvents = MutableStateFlow(false)
    val isLoadingSportsEvents: StateFlow<Boolean> = _isLoadingSportsEvents.asStateFlow()

    private val _sportsEventsError = MutableStateFlow(false)
    val sportsEventsError: StateFlow<Boolean> = _sportsEventsError.asStateFlow()

    val followedTeams: StateFlow<List<FollowedTeam>> = repository.followedTeams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedTeamDetails = MutableStateFlow<TeamDetailsUiState?>(null)
    val selectedTeamDetails: StateFlow<TeamDetailsUiState?> = _selectedTeamDetails.asStateFlow()

    private var teamDetailsJob: Job? = null

    private val _appUpdateInfo = MutableStateFlow<AppUpdateInfo?>(null)
    val appUpdateInfo: StateFlow<AppUpdateInfo?> = _appUpdateInfo.asStateFlow()

    private val _appUpdateDialogVisible = MutableStateFlow(false)
    val appUpdateDialogVisible: StateFlow<Boolean> = _appUpdateDialogVisible.asStateFlow()

    private val _isCheckingAppUpdate = MutableStateFlow(false)
    val isCheckingAppUpdate: StateFlow<Boolean> = _isCheckingAppUpdate.asStateFlow()

    private val _appUpdateStatusMessage = MutableStateFlow<String?>(null)
    val appUpdateStatusMessage: StateFlow<String?> = _appUpdateStatusMessage.asStateFlow()

    private val _playbackStatusMessage = MutableStateFlow<String?>(null)
    val playbackStatusMessage: StateFlow<String?> = _playbackStatusMessage.asStateFlow()

    fun clearPlaybackStatusMessage() {
        _playbackStatusMessage.value = null
    }

    val inAppUpdateState: StateFlow<InAppUpdateState> = InAppUpdateManager.state
    val isPreparingToCloseForUpdate: StateFlow<Boolean> = InAppUpdateManager.isPreparingToCloseForUpdate
    val pendingUpdateConfirmIntent: StateFlow<Intent?> = InAppUpdateManager.pendingConfirmIntent

    val deviceMacAddress: StateFlow<String> = repository.prefs.deviceMacAddress
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val deviceActivationKey: StateFlow<String> = repository.prefs.deviceActivationKey
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val controlPanelRemoteUrl: StateFlow<String> = repository.prefs.controlPanelRemoteUrl
        .stateIn(viewModelScope, SharingStarted.Eagerly, ControlPanelService.DEFAULT_CONTROL_PANEL_URL)

    val isPanelActivated: StateFlow<Boolean> = repository.prefs.isPanelActivated
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val allowManualUserPass: StateFlow<Boolean> = repository.prefs.allowManualUserPass
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val allowMacInput: StateFlow<Boolean> = repository.prefs.allowMacInput
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val allowServerUrlInput: StateFlow<Boolean> = repository.prefs.allowServerUrlInput
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val adminMessages: StateFlow<List<AdminPanelMessage>> = repository.prefs.adminMessagesHistory
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _activeAdminBannerMessage = MutableStateFlow<AdminPanelMessage?>(null)
    val activeAdminBannerMessage: StateFlow<AdminPanelMessage?> = _activeAdminBannerMessage.asStateFlow()

    @Volatile
    private var lastAutoActivatedUpdatedAtMs: Long = 0L

    @Volatile
    private var lastSyncedPanelServersSignature: String = ""

    fun dismissActiveAdminBanner() {
        _activeAdminBannerMessage.value = null
    }

    private val _isAppInForeground = MutableStateFlow(true)
    private val exitCleanupDone = java.util.concurrent.atomic.AtomicBoolean(false)

    fun setAppInForeground(inForeground: Boolean) {
        if (inForeground) {
            exitCleanupDone.set(false)
        }
        _isAppInForeground.value = inForeground
    }

    init {
        viewModelScope.launch {
            runCatching { repository.prefs.ensureDeviceIdentity() }
            delay(2_500L)
            while (true) {
                if (!_isAppInForeground.value) {
                    _isAppInForeground.first { it }
                }
                runCatching { performControlPanelHeartbeatAndPoll() }
                delay(15_000L)
            }
        }
        viewModelScope.launch {
            _startupProgress.value = 0.28f
            _startupStage.value = 0
            try {
                val sid = kotlinx.coroutines.withTimeoutOrNull(1_200L) {
                    try {
                        repository.prefs.appTheme.first()
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                    }
                    try {
                        appLanguage.first()
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                    }
                    try {
                        activeServerId.first()
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                        null
                    }
                }
                delay(if (sid != null) 90L else 160L)
                _startupProgress.value = 0.78f
                _startupStage.value = 1
                delay(if (sid != null) 90L else 160L)
                _startupProgress.value = 1f
                delay(70L)
            } finally {
                _startupProgress.value = 1f
                _isAppStartupReady.value = true
            }
        }
        viewModelScope.launch {
            delay(3_000L)
            refreshWeatherInfo()
        }
        viewModelScope.launch {
            delay(4_500L)
            checkForAppUpdate(manual = false)
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { refreshSystemVpnStatus() }
        }
        viewModelScope.launch {
            runCatching { repository.prefs.ensureNetworkProtectionDefaultOffOnce() }
            repository.prefs.networkProtectionConfig.collect { cfg ->
                com.example.data.network.NetworkProtectionManager.updateConfig(cfg)
            }
        }
        viewModelScope.launch {
            activeServerId.collectLatest { sid ->
                _optimisticProfileId.value = null
                modeCatalogCache.clear()
                if (sid != null) {
                    val srv = savedServers.value.firstOrNull { it.id == sid }
                    runCatching {
                        repository.ensureServerPresetProfiles(sid, srv?.username.orEmpty(), strings.value.isArabic)
                    }
                    // Wait until any active catalog sync finishes so the latency probe never steals
                    // connection slots on single-connection IPTV panels or slows down initial loading.
                    delay(1_800L)
                    if (repository.isBackgroundSyncing.value) {
                        repository.isBackgroundSyncing.first { !it }
                        delay(800L)
                    }
                    testActiveServerSpeed()
                } else {
                    _serverSpeedReport.value = ServerSpeedReport()
                    _showModeSelector.value = false
                    _modeEditorTargetProfileId.value = null
                }
            }
        }
        // Background pre-warm of secondary profile modes only when memory allows and after startup settles
        viewModelScope.launch(Dispatchers.Default) {
            val maxCache = com.example.util.DeviceMemoryProfile.of(getApplication()).maxModeCatalogCacheEntries
            if (maxCache <= 1) return@launch
            combine(catalog, profiles) { items, profs -> items to profs }
                .collectLatest { (items, profs) ->
                    if (items.isNotEmpty() && profs.size > 1) {
                        delay(if (items.size > 15_000) 4_000L else 2_500L)
                        val activeProfId = activeProfile.value?.id
                        val limit = (maxCache - 1).coerceAtLeast(1)
                        var warmed = 0
                        for (prof in profs) {
                            if (prof.id == activeProfId) continue
                            if (warmed >= limit) break
                            val cfgs = repository.observeCategoryConfigs(prof.id).first()
                            getOrComputeModeSnapshot(items, cfgs, prof)
                            warmed++
                        }
                    }
                }
        }
        viewModelScope.launch {
            activeProfileMode.collectLatest { mode ->
                if (mode == PlexoProfileMode.SPORTS && _worldSportsEvents.value.isEmpty()) {
                    refreshWorldSportsEvents()
                }
            }
        }
        viewModelScope.launch {
            strings.map { it.isArabic }.distinctUntilChanged().collectLatest {
                if (activeProfileMode.value == PlexoProfileMode.SPORTS || _worldSportsEvents.value.isNotEmpty()) {
                    refreshWorldSportsEvents(force = true)
                }
            }
        }
    }

    fun checkForAppUpdate(manual: Boolean = true) {
        viewModelScope.launch {
            _isCheckingAppUpdate.value = true
            if (manual) {
                _appUpdateStatusMessage.value = null
            }
            val result = AppUpdateChecker.checkLatestRelease(
                currentVersionName = BuildConfig.VERSION_NAME,
                currentVersionCode = BuildConfig.VERSION_CODE,
                localBuildEpochMs = BuildConfig.BUILD_EPOCH_MS,
            )
            _isCheckingAppUpdate.value = false
            _appUpdateInfo.value = result
            if (result != null && result.isUpdateAvailable) {
                val skipped = repository.prefs.skippedUpdateFingerprint.first()
                if (manual || result.releaseFingerprint != skipped) {
                    _appUpdateDialogVisible.value = true
                }
            } else if (manual) {
                _appUpdateStatusMessage.value = "${strings.value.upToDateMessage} (v${BuildConfig.VERSION_NAME})"
            }
        }
    }

    fun openAppUpdateDialog() {
        if (_appUpdateInfo.value?.isUpdateAvailable == true) {
            _appUpdateDialogVisible.value = true
        } else {
            checkForAppUpdate(manual = true)
        }
    }

    fun dismissAppUpdateDialog() {
        _appUpdateDialogVisible.value = false
        val st = InAppUpdateManager.state.value
        if (st is InAppUpdateState.Success || st is InAppUpdateState.Error || st is InAppUpdateState.SignatureConflict) {
            InAppUpdateManager.reset()
        }
    }

    fun startInAppUpdate(updateInfo: AppUpdateInfo) {
        viewModelScope.launch {
            InAppUpdateManager.downloadAndInstall(
                context = getApplication(),
                updateInfo = updateInfo,
                isArabic = strings.value.isArabic,
            )
        }
    }

    fun consumePendingUpdateConfirmIntent() {
        InAppUpdateManager.consumePendingConfirmIntent()
    }

    fun onResumeCheckInstallPermission(context: Context = getApplication()) {
        InAppUpdateManager.onResumeCheckPermission(context)
    }

    fun openInstallPermissionSettings(context: Context = getApplication()) {
        InAppUpdateManager.openInstallPermissionSettings(context)
    }

    fun setPreparingToCloseForUpdate(preparing: Boolean) {
        InAppUpdateManager.setPreparingToCloseForUpdate(preparing)
    }

    fun launchFileProviderFallbackInstall(context: Context = getApplication()) {
        InAppUpdateManager.launchFileProviderInstall(context)
    }

    fun uninstallConflictingBuild(context: Context = getApplication()) {
        InAppUpdateManager.requestUninstallConflictingApp(context)
    }

    fun skipCurrentAppUpdate() {
        val fp = _appUpdateInfo.value?.releaseFingerprint.orEmpty()
        _appUpdateDialogVisible.value = false
        InAppUpdateManager.reset()
        if (fp.isNotBlank()) {
            viewModelScope.launch {
                repository.prefs.setSkippedUpdateFingerprint(fp)
            }
        }
    }

    fun setPlayerEngine(engine: PlayerEngineMode) {
        viewModelScope.launch {
            repository.prefs.setPlayerEngine(engine)
        }
    }

    fun refreshWeatherInfo() {
        viewModelScope.launch {
            val latest = WeatherLocationService.fetchLiveWeatherAndLocation(getApplication())
            if (latest != null) {
                _weatherInfo.value = latest
                val currentSports = _worldSportsEvents.value
                if (currentSports.isNotEmpty()) {
                    _worldSportsEvents.value = WorldSportsService.relocalizeEventsForLocation(
                        events = currentSports,
                        isArabic = strings.value.isArabic,
                        timezoneId = latest.timezoneId,
                        locationCity = latest.city,
                    )
                }
            }
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun refreshWorldSportsEvents(force: Boolean = false) {
        if (_isLoadingSportsEvents.value && !force) return
        viewModelScope.launch {
            _isLoadingSportsEvents.value = _worldSportsEvents.value.isEmpty() || force
            _sportsEventsError.value = false
            val w = _weatherInfo.value
            if (w == null) {
                refreshWeatherInfo()
            }
            val tzId = w?.timezoneId?.takeIf { it.isNotBlank() }
                ?: WeatherLocationService.cachedTimezoneId().takeIf { it.isNotBlank() }
                ?: java.util.TimeZone.getDefault().id
            val city = w?.city?.takeIf { it.isNotBlank() }.orEmpty()
            val res = WorldSportsService.fetchWorldSportsEvents(
                isArabic = strings.value.isArabic,
                timezoneId = tzId,
                locationCity = city,
                forceRefresh = force,
                onPartialResults = { partial ->
                    if (partial.isNotEmpty()) {
                        _worldSportsEvents.value = partial
                        _isLoadingSportsEvents.value = false
                        _sportsEventsError.value = false
                    }
                },
            )
            _isLoadingSportsEvents.value = false
            res.onSuccess { list ->
                _worldSportsEvents.value = list
                _sportsEventsError.value = false
            }.onFailure {
                if (_worldSportsEvents.value.isEmpty()) {
                    _sportsEventsError.value = true
                }
            }
        }
    }

    fun toggleFollowTeam(team: FollowedTeam) {
        viewModelScope.launch {
            repository.toggleFollowTeam(team)
        }
    }

    fun openTeamDetails(team: FollowedTeam) {
        teamDetailsJob?.cancel()
        val isAr = strings.value.isArabic
        val w = _weatherInfo.value
        _selectedTeamDetails.value = TeamDetailsUiState(team = team, isLoading = true)
        teamDetailsJob = viewModelScope.launch {
            val details = runCatching {
                WorldSportsService.fetchTeamDetails(
                    team = team,
                    cachedEvents = _worldSportsEvents.value,
                    isArabic = isAr,
                    timezoneId = w?.timezoneId.orEmpty(),
                    locationCity = w?.city.orEmpty(),
                )
            }.getOrElse { err ->
                TeamDetailsUiState(
                    team = team,
                    isLoading = false,
                    errorMessage = err.localizedMessage,
                )
            }
            _selectedTeamDetails.value = details
        }
    }

    fun closeTeamDetails() {
        teamDetailsJob?.cancel()
        _selectedTeamDetails.value = null
    }

    fun openModeSelector() {
        _modeEditorTargetProfileId.value = null
        _showModeSelector.value = true
    }

    fun openModeEditorForActiveProfile() {
        _modeEditorTargetProfileId.value = activeProfile.value?.id
        _showModeSelector.value = true
    }

    fun clearModeEditorTarget() {
        _modeEditorTargetProfileId.value = null
    }

    fun dismissModeSelector() {
        _modeEditorTargetProfileId.value = null
        _showModeSelector.value = false
    }

    private fun panelPermissionRequiredMessage(isAr: Boolean): String = if (isAr) {
        "يجب الحصول على إذن من لوحة التفعيل أولاً قبل تسجيل الدخول"
    } else {
        "Approval from the activation panel is required before signing in"
    }

    fun connectServer(
        method: AuthMethod,
        serverName: String,
        serverUrl: String,
        username: String,
        password: String,
        activationCode: String,
        m3uUrl: String,
        localM3uUri: Uri?,
        onConnected: () -> Unit,
    ) {
        viewModelScope.launch {
            val isAr = strings.value.isArabic
            if (!isPanelActivated.value) {
                _authError.value = panelPermissionRequiredMessage(isAr)
                return@launch
            }
            if (method == AuthMethod.USERNAME_PASSWORD && !allowManualUserPass.value) {
                _authError.value = if (isAr) {
                    "تم تعطيل الدخول باسم المستخدم وكلمة المرور من لوحة التفعيل"
                } else {
                    "Username & password login is disabled by the activation panel"
                }
                return@launch
            }
            if (method == AuthMethod.XTREAM_SERVER && !allowServerUrlInput.value) {
                _authError.value = if (isAr) {
                    "تم تعطيل الدخول برابط السيرفر من لوحة التفعيل"
                } else {
                    "Server URL login is disabled by the activation panel"
                }
                return@launch
            }
            _isConnecting.value = true
            _authError.value = null
            val res = repository.connectWithCredentials(
                method = method,
                serverName = serverName,
                serverUrl = serverUrl,
                username = username,
                password = password,
                activationCode = activationCode,
                m3uUrl = m3uUrl,
                localM3uUri = localM3uUri,
                isArabic = isAr,
            )
            _isConnecting.value = false
            res.onSuccess {
                _manualThemeOverrideInSpecialMode.value = null
                _showModeSelector.value = true
                onConnected()
            }.onFailure { err ->
                _authError.value = err.localizedMessage ?: "Connection failed"
            }
        }
    }

    fun connectDemo(onConnected: () -> Unit) {
        viewModelScope.launch {
            _isConnecting.value = true
            _authError.value = null
            val res = repository.connectOpenDemo(strings.value.isArabic)
            _isConnecting.value = false
            res.onSuccess {
                _manualThemeOverrideInSpecialMode.value = null
                _showModeSelector.value = true
                onConnected()
            }.onFailure { _authError.value = it.localizedMessage }
        }
    }

    fun useSavedServer(serverId: Long, onConnected: () -> Unit) {
        viewModelScope.launch {
            val isAr = strings.value.isArabic
            _isConnecting.value = true
            _authError.value = null
            _refreshMessage.value = null
            _unlockedCategoriesSession.value = emptySet()
            _manualThemeOverrideInSpecialMode.value = null
            val res = repository.activateSavedServer(serverId, isAr, reloadFromServer = true)
            _isConnecting.value = false
            res.onSuccess {
                _showModeSelector.value = true
                onConnected()
            }.onFailure { err ->
                _authError.value = err.localizedMessage ?: if (isAr) "تعذر تحميل محتوى السيرفر" else "Failed to load selected server"
            }
        }
    }

    fun editSavedServer(serverId: Long, newName: String, newUsername: String, newPassword: String) {
        viewModelScope.launch {
            repository.updateSavedServerCredentials(serverId, newName, newUsername, newPassword)
        }
    }

    fun deleteSavedServer(serverId: Long) {
        viewModelScope.launch {
            if (activeServerId.value == serverId) {
                repository.logoutServer()
            }
            repository.deleteSavedServer(serverId)
        }
    }

    fun refreshSavedServersExpiry() {
        val current = savedServers.value
        if (current.isEmpty()) return
        viewModelScope.launch {
            repository.refreshSavedServersStatus(current)
        }
    }

    fun selectProfile(profileId: Long) {
        _unlockedCategoriesSession.value = emptySet()
        _manualThemeOverrideInSpecialMode.value = null
        _optimisticProfileId.value = profileId
        viewModelScope.launch {
            repository.selectProfile(profileId)
        }
    }

    fun selectProfileAndEnter(profileId: Long) {
        selectProfile(profileId)
        _modeEditorTargetProfileId.value = null
        _showModeSelector.value = false
    }

    fun addProfile(name: String, emoji: String, colorHex: Long, isKids: Boolean) {
        val sid = activeServerId.value ?: return
        if (name.isBlank()) return
        _manualThemeOverrideInSpecialMode.value = null
        viewModelScope.launch {
            repository.createProfile(sid, name, emoji, colorHex, isKids)
        }
    }

    fun createCustomMode(
        name: String,
        emoji: String,
        colorHex: Long,
        liveCategories: Set<String>,
        movieCategories: Set<String>,
        seriesCategories: Set<String>,
        channelIds: Set<String> = emptySet(),
        enterImmediately: Boolean = true,
    ) {
        val sid = activeServerId.value ?: return
        if (name.isBlank()) return
        _manualThemeOverrideInSpecialMode.value = null
        _unlockedCategoriesSession.value = emptySet()
        viewModelScope.launch {
            repository.createProfile(
                serverId = sid,
                name = name,
                emoji = emoji,
                colorHex = colorHex,
                isKids = false,
                mode = PlexoProfileMode.CUSTOM,
                liveCategories = liveCategories,
                movieCategories = movieCategories,
                seriesCategories = seriesCategories,
                channelIds = channelIds,
            )
            if (enterImmediately) {
                _showModeSelector.value = false
            }
        }
    }

    fun updateCustomMode(
        profileId: Long,
        name: String,
        emoji: String,
        colorHex: Long,
        liveCategories: Set<String>,
        movieCategories: Set<String>,
        seriesCategories: Set<String>,
        channelIds: Set<String> = emptySet(),
        resetToDefault: Boolean = false,
    ) {
        viewModelScope.launch {
            repository.updateProfileLists(
                profileId = profileId,
                name = name,
                emoji = emoji,
                colorHex = colorHex,
                liveCategories = liveCategories,
                movieCategories = movieCategories,
                seriesCategories = seriesCategories,
                channelIds = channelIds,
                resetToDefault = resetToDefault,
            )
        }
    }

    fun deleteProfile(profileId: Long) {
        viewModelScope.launch {
            repository.deleteProfile(profileId)
        }
    }

    fun recordUserInterest(term: String) {
        viewModelScope.launch {
            repository.prefs.recordSearchInterest(term)
        }
    }

    private fun findMediaInMemory(mediaId: String): MediaItem? {
        return moviesCatalog.value.firstOrNull { it.id == mediaId }
            ?: seriesCatalog.value.firstOrNull { it.id == mediaId }
            ?: visibleCatalog.value.firstOrNull { it.id == mediaId }
            ?: catalog.value.firstOrNull { it.id == mediaId }
    }

    fun openMediaDetail(mediaId: String) {
        detailLoadJob?.cancel()
        val syncItem = findMediaInMemory(mediaId)
        if (syncItem != null) {
            _selectedDetailItem.value = syncItem
        } else {
            _selectedDetailItem.value = null
        }
        val syncCachedEpisodes = if (syncItem != null && syncItem.type == MediaType.SERIES && syncItem.seriesId.isNotBlank()) {
            repository.getCachedSeriesEpisodesFast(syncItem.serverId, syncItem.seriesId)
                .filter { it.seriesId == syncItem.seriesId }
                .distinctBy { it.id }
                .sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber }, { it.id }))
        } else {
            emptyList()
        }
        _localizedDetail.value = null
        _episodes.value = syncCachedEpisodes
        _isLoadingEpisodes.value = syncItem != null &&
            syncItem.type == MediaType.SERIES &&
            syncItem.seriesId.isNotBlank() &&
            syncCachedEpisodes.isEmpty()
        _serverVersions.value = emptyList()
        _similarItems.value = emptyList()

        detailLoadJob = viewModelScope.launch {
            try {
                val baseItem = syncItem ?: repository.getMediaById(mediaId) ?: run {
                    _isLoadingEpisodes.value = false
                    return@launch
                }
                if (syncItem == null) {
                    _selectedDetailItem.value = baseItem
                }
                baseItem.genres.firstOrNull()?.let { genre ->
                    launch(Dispatchers.IO) {
                        runCatching { repository.prefs.recordSearchInterest(genre) }
                    }
                }

                val isAr = strings.value.isArabic
                val isSeriesWithId = baseItem.type == MediaType.SERIES && baseItem.seriesId.isNotBlank()

                val fastSeriesDeferred = if (isSeriesWithId) {
                    val targetSeriesId = baseItem.seriesId
                    if (_episodes.value.isEmpty()) {
                        val memEps = repository.getCachedSeriesEpisodesFast(baseItem.serverId, targetSeriesId)
                            .filter { it.seriesId == targetSeriesId }
                            .distinctBy { it.id }
                            .sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber }, { it.id }))
                        if (memEps.isNotEmpty()) {
                            _episodes.value = memEps
                            _isLoadingEpisodes.value = false
                        }
                    }
                    // Fast one-shot Room read so cached episodes show immediately before network completes
                    launch(Dispatchers.IO) {
                        val dbEps = runCatching {
                            repository.getEpisodesOnce(baseItem.serverId, targetSeriesId)
                        }.getOrDefault(emptyList())
                            .filter { it.seriesId == targetSeriesId }
                            .distinctBy { it.id }
                            .sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber }, { it.id }))
                        if (dbEps.isNotEmpty() && _selectedDetailItem.value?.id == baseItem.id && _episodes.value.isEmpty()) {
                            _episodes.value = dbEps
                            _isLoadingEpisodes.value = false
                        }
                    }
                    launch {
                        repository.observeEpisodes(baseItem.serverId, targetSeriesId).collect { eps ->
                            val clean = eps
                                .filter { it.seriesId == targetSeriesId }
                                .distinctBy { it.id }
                                .sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber }, { it.id }))
                            if (clean.isNotEmpty() && _selectedDetailItem.value?.id == baseItem.id) {
                                _episodes.value = clean
                                _isLoadingEpisodes.value = false
                            }
                        }
                    }
                    if (_episodes.value.isEmpty()) {
                        _isLoadingEpisodes.value = true
                    }
                    async(Dispatchers.IO) {
                        val updated = try {
                            repository.refreshSeriesEpisodesFast(
                                item = baseItem,
                                onEpisodesReady = { liveEps ->
                                    val clean = liveEps
                                        .filter { it.seriesId == targetSeriesId }
                                        .distinctBy { it.id }
                                        .sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber }, { it.id }))
                                    if (clean.isNotEmpty() && _selectedDetailItem.value?.id == baseItem.id) {
                                        _episodes.value = clean
                                        _isLoadingEpisodes.value = false
                                    }
                                },
                            )
                        } catch (_: Exception) {
                            baseItem
                        } finally {
                            if (_selectedDetailItem.value?.id == baseItem.id) {
                                _isLoadingEpisodes.value = false
                            }
                        }
                        if (updated != baseItem && _selectedDetailItem.value?.id == baseItem.id) {
                            _selectedDetailItem.value = updated
                            _localizedDetail.value = withContext(Dispatchers.Default) {
                                repository.translator.localizeMetadata(updated, isAr)
                            }
                        }
                        updated
                    }
                } else {
                    _episodes.value = emptyList()
                    _isLoadingEpisodes.value = false
                    null
                }

                launch(Dispatchers.Default) {
                    val localizedBase = repository.translator.localizeMetadata(baseItem, isAr)
                    if (_selectedDetailItem.value?.id == baseItem.id && _localizedDetail.value == null) {
                        _localizedDetail.value = localizedBase
                    }
                }

                launch(Dispatchers.IO) {
                    val versions = runCatching { repository.getServerVersionsFor(baseItem, isAr) }.getOrDefault(emptyList())
                    if (_selectedDetailItem.value?.id == baseItem.id) {
                        _serverVersions.value = versions
                    }
                }

                launch(Dispatchers.Default) {
                    val similarSource = when (baseItem.type) {
                        MediaType.MOVIE -> moviesCatalog.value
                        MediaType.SERIES -> seriesCatalog.value
                        MediaType.LIVE -> liveCatalog.value
                    }.ifEmpty { visibleCatalog.value.ifEmpty { catalog.value } }
                    val similar = runCatching { repository.findSimilarItems(baseItem, similarSource) }.getOrDefault(emptyList())
                    if (_selectedDetailItem.value?.id == baseItem.id) {
                        _similarItems.value = similar
                    }
                }

                launch(Dispatchers.IO) {
                    val latestBase = fastSeriesDeferred?.await() ?: baseItem
                    val enriched = runCatching {
                        repository.enrichMediaDetailsIfNeeded(
                            item = latestBase,
                            fetchImdbArabic = true,
                            skipEpisodesFetch = isSeriesWithId,
                        )
                    }.getOrDefault(latestBase)
                    if (_selectedDetailItem.value?.id == baseItem.id) {
                        if (enriched != latestBase) {
                            _selectedDetailItem.value = enriched
                            _localizedDetail.value = withContext(Dispatchers.Default) {
                                repository.translator.localizeMetadata(enriched, isAr)
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep currently loaded base detail item rendered even if optional enrichment fails
            }
        }
    }

    private val promoEnrichedIds = ConcurrentHashMap<String, Boolean>()

    fun enrichMoviePromoMetadata(item: MediaItem) {
        if (item.type == MediaType.LIVE) return
        val hasRealAr = item.overviewAr.isNotBlank() &&
            !LocalMetadataTranslator.isSyntheticOverview(item.overviewAr, item.categoryName)
        val needsEnrichment = !hasRealAr || (item.director.isBlank() && item.cast.isEmpty())
        if (!needsEnrichment) return
        if (promoEnrichedIds.putIfAbsent(item.id, true) != null) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.enrichMediaDetailsIfNeeded(
                    item = item,
                    fetchImdbArabic = true,
                    skipEpisodesFetch = true,
                )
            }
        }
    }

    private val searchActorsSemaphore = Semaphore(4)

    fun warmUpVodActorsForSearch(candidates: List<MediaItem> = moviesCatalog.value, limit: Int = 10) {
        if (activeServer.value?.isDemo == true) return
        val pending = candidates
            .asSequence()
            .filter { it.type == MediaType.MOVIE && it.id.startsWith("xtream_vod_") && it.cast.isEmpty() }
            .take(limit)
            .filter { promoEnrichedIds.putIfAbsent(it.id, true) == null }
            .toList()
        if (pending.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            pending.forEach { movie ->
                launch {
                    searchActorsSemaphore.withPermit {
                        runCatching { repository.enrichMediaDetailsIfNeeded(movie) }
                    }
                }
            }
        }
    }

    private var personProfileJob: Job? = null

    private fun personCacheKey(personName: String): String {
        val sid = activeServerId.value ?: 0L
        val mode = activeProfileMode.value.name
        val norm = com.example.data.translation.LocalMetadataTranslator.normalizeArabic(personName.trim())
            .ifBlank { personName.trim().lowercase(java.util.Locale.ROOT) }
        return "$sid|$mode|$norm"
    }

    private fun mergePersonCredits(
        existing: PersonCredits?,
        incoming: PersonCredits,
        isLoadingProfile: Boolean,
    ): PersonCredits {
        val baseWorks = existing?.works.orEmpty()
        val seenGroupKeys = HashSet<String>(baseWorks.size + incoming.works.size)
        val seenIds = HashSet<String>(baseWorks.size + incoming.works.size)
        val merged = ArrayList<MediaItem>(baseWorks.size + incoming.works.size)
        val groupIndexMap = HashMap<String, Int>(baseWorks.size + incoming.works.size)

        // 1. Retain every previously shown result in order
        for (item in baseWorks) {
            val gKey = "${item.type.name}_${item.groupKey.ifBlank { item.id }}"
            if (seenIds.add(item.id) && seenGroupKeys.add(gKey)) {
                groupIndexMap[gKey] = merged.size
                merged.add(item)
            }
        }

        // 2. Append newly discovered works (enriching existing entries if incoming has fuller metadata)
        var addedCount = 0
        for (item in incoming.works) {
            val gKey = "${item.type.name}_${item.groupKey.ifBlank { item.id }}"
            val existingIdx = groupIndexMap[gKey]
            if (existingIdx != null) {
                val cur = merged[existingIdx]
                if ((cur.posterUrl.isBlank() && item.posterUrl.isNotBlank()) ||
                    (cur.rating <= 0.0 && item.rating > 0.0) ||
                    (cur.cast.isEmpty() && item.cast.isNotEmpty())
                ) {
                    merged[existingIdx] = item
                }
                continue
            }
            if (seenIds.add(item.id) && seenGroupKeys.add(gKey)) {
                groupIndexMap[gKey] = merged.size
                merged.add(item)
                addedCount++
            }
        }

        return PersonCredits(
            personName = incoming.personName,
            isDirector = existing?.isDirector ?: incoming.isDirector,
            works = merged,
            photoUrl = incoming.photoUrl.ifBlank { existing?.photoUrl.orEmpty() },
            bio = incoming.bio.ifBlank { existing?.bio.orEmpty() },
            isLoadingProfile = isLoadingProfile,
            newlyAddedCount = addedCount,
        )
    }

    fun openPersonCredits(name: String, isDirector: Boolean) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        recordUserInterest(cleanName)
        personProfileJob?.cancel()

        val cacheKey = personCacheKey(cleanName)
        val (cachedCredits, cachedKnownTitles) = synchronized(personCreditsCacheLock) {
            personCreditsCache[cacheKey] to personKnownTitlesCache[cacheKey]?.toSet().orEmpty()
        }

        // Always scan the full server movie/series catalog (never limited to a single category)
        val scopeCatalog = (visibleCatalog.value.ifEmpty { catalog.value })
            .filter { it.type == MediaType.MOVIE || it.type == MediaType.SERIES }
        val localScan = repository.getPersonCredits(
            personName = cleanName,
            isDirector = isDirector,
            allItems = scopeCatalog,
            extraKnownTitles = cachedKnownTitles,
            photoUrl = cachedCredits?.photoUrl.orEmpty(),
            bio = cachedCredits?.bio.orEmpty(),
            isLoadingProfile = true,
        )
        val initialMerged = mergePersonCredits(
            existing = cachedCredits,
            incoming = localScan,
            isLoadingProfile = true,
        )
        synchronized(personCreditsCacheLock) {
            personCreditsCache[cacheKey] = initialMerged
        }
        _selectedPerson.value = initialMerged

        val preferArabic = appLanguage.value == AppLanguage.ARABIC
        personProfileJob = viewModelScope.launch(Dispatchers.IO) {
            val meta = runCatching {
                com.example.data.network.ImdbArabicMetadataFetcher.fetchPersonProfileMeta(
                    personName = cleanName,
                    preferArabic = preferArabic,
                )
            }.getOrNull()

            val mergedKnownTitles = synchronized(personCreditsCacheLock) {
                val bucket = personKnownTitlesCache.getOrPut(cacheKey) { LinkedHashSet() }
                if (meta != null && meta.knownWorkTitles.isNotEmpty()) {
                    bucket.addAll(meta.knownWorkTitles)
                }
                bucket.toSet()
            }

            val updatedCredits = withContext(Dispatchers.Default) {
                val latestScope = (visibleCatalog.value.ifEmpty { catalog.value })
                    .filter { it.type == MediaType.MOVIE || it.type == MediaType.SERIES }
                val scanned = repository.getPersonCredits(
                    personName = cleanName,
                    isDirector = isDirector,
                    allItems = latestScope,
                    extraKnownTitles = mergedKnownTitles,
                    photoUrl = meta?.photoUrl.orEmpty(),
                    bio = meta?.bio.orEmpty(),
                    isLoadingProfile = false,
                )
                val base = synchronized(personCreditsCacheLock) {
                    personCreditsCache[cacheKey] ?: initialMerged
                }
                mergePersonCredits(
                    existing = base,
                    incoming = scanned,
                    isLoadingProfile = false,
                )
            }
            synchronized(personCreditsCacheLock) {
                personCreditsCache[cacheKey] = updatedCredits
            }
            if (_selectedPerson.value?.personName == cleanName) {
                _selectedPerson.value = updatedCredits
            }
        }
    }

    fun closePersonCredits() {
        personProfileJob?.cancel()
        personProfileJob = null
        _selectedPerson.value = null
    }

    fun startPlayback(
        mediaItem: MediaItem,
        overrideStreamUrl: String? = null,
        overrideSubtitle: String = "",
        episodeItem: EpisodeItem? = null,
        nextEpisode: EpisodeItem? = null,
        forceStartFromBeginning: Boolean = false,
    ) {
        val isLive = mediaItem.type == MediaType.LIVE
        val rawUrl = episodeItem?.streamUrl ?: overrideStreamUrl ?: mediaItem.streamUrl
        val url = PlexoPlayerFactory.sanitizePlayableUrl(rawUrl, isLive = isLive)

        if (url.isBlank()) {
            if (mediaItem.type == MediaType.SERIES && mediaItem.seriesId.isNotBlank() && episodeItem == null) {
                viewModelScope.launch {
                    var episodesList = repository.getEpisodesOnce(mediaItem.serverId, mediaItem.seriesId)
                    if (episodesList.isEmpty()) {
                        runCatching { repository.enrichMediaDetailsIfNeeded(mediaItem) }
                        episodesList = repository.getEpisodesOnce(mediaItem.serverId, mediaItem.seriesId)
                    }
                    val playableList = episodesList
                        .map { ep -> ep.copy(streamUrl = PlexoPlayerFactory.sanitizePlayableUrl(ep.streamUrl, isLive = false)) }
                        .filter { it.streamUrl.isNotBlank() }

                    val historyIds = watchHistory.value
                        .filter { historyEntry -> playableList.any { ep -> ep.id == historyEntry.mediaId } }
                        .map { it.mediaId }
                    val targetEp = historyIds.firstNotNullOfOrNull { hid -> playableList.firstOrNull { it.id == hid } }
                        ?: playableList.firstOrNull()

                    if (targetEp != null) {
                        val idx = playableList.indexOfFirst { it.id == targetEp.id }
                        val followingEp = if (idx >= 0) playableList.getOrNull(idx + 1) else null
                        launchPlaybackInternal(
                            mediaItem = mediaItem,
                            url = targetEp.streamUrl,
                            overrideSubtitle = overrideSubtitle,
                            episodeItem = targetEp,
                            nextEpisode = followingEp,
                            forceStartFromBeginning = forceStartFromBeginning,
                        )
                    } else {
                        _playbackStatusMessage.value = if (strings.value.isArabic) {
                            "تعذر العثور على حلقات أو روابط صالحة لهذا المسلسل"
                        } else {
                            "No playable episodes or stream URLs found for this series."
                        }
                    }
                }
            } else {
                _playbackStatusMessage.value = if (strings.value.isArabic) {
                    "رابط التشغيل غير متوفر أو غير صالح من السيرفر"
                } else {
                    "Stream URL is missing or invalid from the server."
                }
            }
            return
        }

        launchPlaybackInternal(
            mediaItem = mediaItem,
            url = url,
            overrideSubtitle = overrideSubtitle,
            episodeItem = episodeItem,
            nextEpisode = nextEpisode,
            forceStartFromBeginning = forceStartFromBeginning,
        )
    }

    private fun launchPlaybackInternal(
        mediaItem: MediaItem,
        url: String,
        overrideSubtitle: String,
        episodeItem: EpisodeItem?,
        nextEpisode: EpisodeItem?,
        forceStartFromBeginning: Boolean,
    ) {
        mediaItem.genres.firstOrNull()?.let { recordUserInterest(it) }

        val targetMediaId = episodeItem?.id ?: mediaItem.id
        val historyMatch = watchHistory.value.firstOrNull {
            it.mediaId == targetMediaId
        }
        val resumeMs = if (!forceStartFromBeginning && mediaItem.type != MediaType.LIVE && historyMatch != null &&
            historyMatch.positionMs >= 5_000L &&
            (historyMatch.durationMs <= 0L || historyMatch.positionMs < historyMatch.durationMs - 10_000L)
        ) {
            historyMatch.positionMs
        } else {
            0L
        }

        if (mediaItem.type == MediaType.LIVE) {
            viewModelScope.launch {
                repository.prefs.setLastLiveChannel(mediaItem.id, mediaItem.categoryName)
            }
        }

        activeProfile.value?.id?.let { pid ->
            viewModelScope.launch {
                repository.recordRecentlyWatched(
                    profileId = pid,
                    mediaId = mediaItem.id,
                    title = mediaItem.title,
                    posterUrl = mediaItem.posterUrl,
                    streamUrl = if (mediaItem.type == MediaType.SERIES && episodeItem != null) {
                        mediaItem.streamUrl.ifBlank { url }
                    } else {
                        url
                    },
                    mediaType = mediaItem.type,
                    subtitle = episodeItem?.title?.takeIf { it.isNotBlank() }
                        ?: overrideSubtitle.ifBlank { mediaItem.categoryName },
                    initialPositionMs = if (episodeItem == null) resumeMs else 0L,
                )
                if (episodeItem != null && episodeItem.id != mediaItem.id) {
                    repository.recordRecentlyWatched(
                        profileId = pid,
                        mediaId = episodeItem.id,
                        title = "${mediaItem.title} • ${episodeItem.title}",
                        posterUrl = episodeItem.stillUrl.ifBlank { mediaItem.posterUrl },
                        streamUrl = url,
                        mediaType = mediaItem.type,
                        subtitle = overrideSubtitle.ifBlank { mediaItem.categoryName },
                        initialPositionMs = resumeMs,
                    )
                }
            }
        }

        val sanitizedNextUrl = nextEpisode?.streamUrl?.let {
            PlexoPlayerFactory.sanitizePlayableUrl(it, isLive = false)
        }?.takeIf { it.isNotBlank() }

        val resolvedQualityLabel = listOfNotNull(
            episodeItem?.qualityLabel?.takeIf { it.isNotBlank() },
            mediaItem.qualityLabel.takeIf { it.isNotBlank() },
            overrideSubtitle.takeIf { it.isNotBlank() },
        ).joinToString(" • ")

        _activePlayback.value = PlaybackConfig(
            mediaId = targetMediaId,
            title = episodeItem?.let { "${mediaItem.title} • ${it.title}" } ?: mediaItem.title,
            subtitle = overrideSubtitle.ifBlank { mediaItem.categoryName },
            streamUrl = url,
            isLive = mediaItem.type == MediaType.LIVE,
            posterUrl = episodeItem?.stillUrl?.ifBlank { mediaItem.posterUrl } ?: mediaItem.posterUrl,
            resumePositionMs = resumeMs,
            mediaType = mediaItem.type,
            isOffline = false,
            seriesId = episodeItem?.seriesId?.ifBlank { mediaItem.seriesId } ?: mediaItem.seriesId,
            nextEpisodeTitle = nextEpisode?.title,
            nextEpisodeUrl = sanitizedNextUrl,
            nextEpisodeId = nextEpisode?.id,
            qualityLabel = resolvedQualityLabel,
        )
    }

    fun playNextEpisodeFromPlayer(currentConfig: PlaybackConfig) {
        val nextUrl = currentConfig.nextEpisodeUrl ?: return
        val nextId = currentConfig.nextEpisodeId
        viewModelScope.launch {
            val sid = activeServerId.value
            val seriesId = currentConfig.seriesId
            var followingEp: EpisodeItem? = null
            var resolvedTargetEp: EpisodeItem? = null
            if (sid != null && seriesId.isNotBlank()) {
                val allEps = repository.getEpisodesOnce(sid, seriesId)
                val nextIdx = allEps.indexOfFirst {
                    (nextId != null && it.id == nextId) ||
                        PlexoPlayerFactory.sanitizePlayableUrl(it.streamUrl, isLive = false) == nextUrl
                }
                if (nextIdx >= 0) {
                    val targetEp = allEps[nextIdx]
                    resolvedTargetEp = targetEp
                    followingEp = allEps.getOrNull(nextIdx + 1)
                    val seriesMedia = catalog.value.firstOrNull { it.seriesId == seriesId }
                    if (seriesMedia != null) {
                        startPlayback(seriesMedia, episodeItem = targetEp, nextEpisode = followingEp)
                        return@launch
                    }
                }
            }
            val cleanTargetUrl = PlexoPlayerFactory.sanitizePlayableUrl(
                resolvedTargetEp?.streamUrl ?: nextUrl,
                isLive = false,
            )
            val cleanFollowingUrl = followingEp?.let {
                PlexoPlayerFactory.sanitizePlayableUrl(it.streamUrl, isLive = false).ifBlank { null }
            }
            _activePlayback.value = currentConfig.copy(
                mediaId = resolvedTargetEp?.id ?: nextId ?: currentConfig.mediaId,
                title = resolvedTargetEp?.title ?: currentConfig.nextEpisodeTitle ?: currentConfig.title,
                streamUrl = cleanTargetUrl.ifBlank { nextUrl },
                posterUrl = resolvedTargetEp?.stillUrl?.ifBlank { currentConfig.posterUrl } ?: currentConfig.posterUrl,
                resumePositionMs = 0L,
                nextEpisodeTitle = followingEp?.title,
                nextEpisodeUrl = cleanFollowingUrl,
                nextEpisodeId = followingEp?.id,
                qualityLabel = resolvedTargetEp?.qualityLabel?.ifBlank { currentConfig.qualityLabel } ?: currentConfig.qualityLabel,
            )
        }
    }

    fun playOfflineDownload(download: OfflineDownloadEntity) {
        _activePlayback.value = PlaybackConfig(
            mediaId = download.mediaId,
            title = download.title,
            subtitle = download.qualityLabel,
            streamUrl = download.localFilePath,
            isLive = false,
            posterUrl = download.posterUrl,
            resumePositionMs = 0L,
            mediaType = MediaType.MOVIE,
            isOffline = true,
            qualityLabel = download.qualityLabel,
        )
    }

    fun playFromHistory(entry: WatchHistoryEntity) {
        val isLive = entry.mediaType == MediaType.LIVE.name
        val cleanUrl = PlexoPlayerFactory.sanitizePlayableUrl(entry.streamUrl, isLive = isLive)
        if (cleanUrl.isBlank()) {
            _playbackStatusMessage.value = if (strings.value.isArabic) {
                "رابط التشغيل غير متوفر أو غير صالح من السيرفر"
            } else {
                "Stream URL is missing or invalid from the server."
            }
            return
        }
        val mediaType = MediaType.entries.firstOrNull { it.name == entry.mediaType } ?: MediaType.MOVIE
        val catalogItem = catalog.value.firstOrNull { it.id == entry.mediaId }
        if (mediaType == MediaType.SERIES || entry.mediaId.startsWith("xtream_ep_")) {
            viewModelScope.launch {
                val sid = activeServerId.value
                val ep = repository.getEpisodeById(entry.mediaId)
                val resolvedSeriesId = ep?.seriesId ?: catalogItem?.seriesId.orEmpty()
                val allEps = if (sid != null && resolvedSeriesId.isNotBlank()) {
                    repository.getEpisodesOnce(sid, resolvedSeriesId)
                } else emptyList()
                val currentIdx = allEps.indexOfFirst { it.id == entry.mediaId }
                val nextEp = if (currentIdx >= 0) allEps.getOrNull(currentIdx + 1) else null
                val nextUrl = nextEp?.let {
                    PlexoPlayerFactory.sanitizePlayableUrl(it.streamUrl, isLive = false).ifBlank { null }
                }
                _activePlayback.value = PlaybackConfig(
                    mediaId = entry.mediaId,
                    title = entry.title,
                    subtitle = entry.subtitle,
                    streamUrl = cleanUrl,
                    isLive = false,
                    posterUrl = entry.posterUrl,
                    resumePositionMs = entry.positionMs,
                    mediaType = mediaType,
                    isOffline = false,
                    seriesId = resolvedSeriesId,
                    nextEpisodeTitle = nextEp?.title,
                    nextEpisodeUrl = nextUrl,
                    nextEpisodeId = nextEp?.id,
                    qualityLabel = ep?.qualityLabel?.ifBlank { catalogItem?.qualityLabel.orEmpty() }
                        ?: catalogItem?.qualityLabel.orEmpty(),
                )
            }
        } else {
            _activePlayback.value = PlaybackConfig(
                mediaId = entry.mediaId,
                title = entry.title,
                subtitle = entry.subtitle,
                streamUrl = cleanUrl,
                isLive = isLive,
                posterUrl = entry.posterUrl,
                resumePositionMs = entry.positionMs,
                mediaType = mediaType,
                isOffline = false,
                qualityLabel = catalogItem?.qualityLabel.orEmpty(),
            )
        }
    }

    fun updateMeasuredMediaResolution(mediaId: String, width: Int, height: Int) {
        if (mediaId.isBlank() || width <= 0 || height <= 0) return
        val label = MediaGroupingUtils.formatResolutionLabel(width, height)
        val posterLabel = MediaGroupingUtils.formatVerifiedPosterResolution(width, height)
        if (label.isBlank() || posterLabel.isBlank()) return
        val currentSeriesId = _activePlayback.value
            ?.takeIf { it.mediaId == mediaId && it.seriesId.isNotBlank() }
            ?.seriesId
            .orEmpty()
        viewModelScope.launch {
            repository.updateMeasuredQuality(
                mediaId = mediaId,
                qualityLabel = label,
                verifiedPosterLabel = posterLabel,
                seriesId = currentSeriesId,
            )
        }
    }

    fun watchTrailer(item: MediaItem, context: Context) {
        viewModelScope.launch {
            val latest = if (item.trailerUrl.isNotBlank()) item else repository.enrichMediaDetailsIfNeeded(item)
            val raw = latest.trailerUrl.trim()
            val ar = strings.value.isArabic
            val directExtensions = listOf(".mp4", ".m3u8", ".mkv", ".webm", ".ts")
            val isDirectMedia = directExtensions.any { raw.lowercase().contains(it) }
            if (isDirectMedia && raw.startsWith("http", ignoreCase = true)) {
                _activePlayback.value = PlaybackConfig(
                    mediaId = latest.id,
                    title = "${latest.title} • ${strings.value.watchTrailerLabel}",
                    subtitle = strings.value.moviePromoBadge,
                    streamUrl = raw,
                    isLive = false,
                    posterUrl = latest.posterUrl,
                    resumePositionMs = 0L,
                    mediaType = latest.type,
                    isOffline = false,
                    isTrailerPreview = true,
                )
                return@launch
            }
            if (raw.isNotBlank()) {
                val url = when {
                    raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true) -> raw
                    else -> "https://www.youtube.com/watch?v=${Uri.encode(raw)}"
                }
                val opened = runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }.isSuccess
                if (opened) return@launch
            }
            if (latest.streamUrl.isNotBlank()) {
                _activePlayback.value = PlaybackConfig(
                    mediaId = latest.id,
                    title = "${latest.title} • ${strings.value.watchTrailerLabel}",
                    subtitle = if (ar) "معاينة البرومو" else "Trailer Preview",
                    streamUrl = latest.streamUrl,
                    isLive = false,
                    posterUrl = latest.posterUrl,
                    resumePositionMs = 0L,
                    mediaType = latest.type,
                    isOffline = false,
                    isTrailerPreview = true,
                )
            } else {
                val queryUrl = "https://www.youtube.com/results?search_query=${Uri.encode("${latest.title} official trailer")}"
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(queryUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }
            }
        }
    }

    fun closePlayer() {
        _activePlayback.value = null
    }

    fun savePlaybackProgress(config: PlaybackConfig, positionMs: Long, durationMs: Long) {
        val pid = activeProfile.value?.id ?: return
        if (config.isLive || config.isTrailerPreview || (durationMs <= 0L && positionMs <= 0L)) return
        val safeDuration = durationMs.coerceAtLeast(positionMs).coerceAtLeast(1_000L)
        viewModelScope.launch {
            repository.saveWatchProgress(
                profileId = pid,
                mediaId = config.mediaId,
                title = config.title,
                posterUrl = config.posterUrl,
                streamUrl = config.streamUrl,
                mediaType = config.mediaType,
                positionMs = positionMs.coerceAtLeast(0L),
                durationMs = safeDuration,
                subtitle = config.subtitle,
            )
        }
    }

    fun toggleFavorite(mediaId: String) {
        val pid = activeProfile.value?.id ?: return
        val currentlyFav = mediaId in favoriteIds.value
        viewModelScope.launch {
            repository.toggleFavorite(pid, mediaId, currentlyFav)
        }
    }

    fun createWatchlistAndAdd(name: String, mediaId: String? = null) {
        val pid = activeProfile.value?.id ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            val wid = repository.createWatchlist(pid, name)
            if (mediaId != null) repository.addToWatchlist(wid, mediaId)
        }
    }

    fun addToWatchlist(watchlistId: Long, mediaId: String) {
        viewModelScope.launch {
            repository.addToWatchlist(watchlistId, mediaId)
        }
    }

    fun startOfflineDownload(
        mediaId: String,
        title: String,
        posterUrl: String,
        streamUrl: String,
        qualityLabel: String,
    ) {
        val pid = activeProfile.value?.id ?: return
        if (streamUrl.isBlank()) return
        repository.downloadManager.startDownload(pid, mediaId, title, posterUrl, streamUrl, qualityLabel)
    }

    fun retryOfflineDownload(download: OfflineDownloadEntity) {
        repository.downloadManager.retryDownload(download)
    }

    fun deleteDownload(download: OfflineDownloadEntity) {
        viewModelScope.launch {
            repository.downloadManager.removeDownload(download)
        }
    }

    fun clearWatchHistory() {
        val pid = activeProfile.value?.id ?: return
        viewModelScope.launch { repository.clearWatchHistory(pid) }
    }

    fun updateProfilePlayerPrefs(
        preset: PicturePreset? = null,
        speed: Float? = null,
        quality: String? = null,
        subtitleLang: String? = null,
        audioLang: String? = null,
    ) {
        val pid = activeProfile.value?.id ?: return
        viewModelScope.launch {
            repository.updateProfilePreferences(
                profileId = pid,
                defaultQuality = quality,
                defaultSubtitleLang = subtitleLang,
                defaultAudioLang = audioLang,
                picturePreset = preset,
                playbackSpeed = speed,
            )
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.setAppLanguage(language)
        }
    }

    fun setAppTheme(theme: PlexoAppTheme) {
        val mode = activeProfileMode.value
        if (mode == PlexoProfileMode.KIDS || mode == PlexoProfileMode.SPORTS) {
            _manualThemeOverrideInSpecialMode.value = theme
            return
        }
        _pendingAppTheme.value = theme
        viewModelScope.launch(Dispatchers.IO) {
            repository.setAppTheme(theme)
            _pendingAppTheme.value = null
        }
    }

    fun setSeasonalThemeMode(mode: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.prefs.setSeasonalThemeMode(mode)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNotificationsEnabled(enabled)
        }
    }

    fun setNotifMoviesEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNotifMoviesEnabled(enabled) }
    }

    fun setNotifSeriesEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNotifSeriesEnabled(enabled) }
    }

    fun setNotifNewMoviesEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNotifNewMoviesEnabled(enabled) }
    }

    fun setNotifNewEpisodesEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNotifNewEpisodesEnabled(enabled) }
    }

    fun setServerUpdateInterval(interval: ServerUpdateInterval) {
        viewModelScope.launch { repository.setServerUpdateInterval(interval) }
    }

    fun checkScheduledAutoSync(isUserActivelyInteracting: Boolean) {
        val sid = activeServerId.value ?: return
        if (_activePlayback.value != null || isUserActivelyInteracting || isRefreshingCatalog.value) {
            return
        }
        viewModelScope.launch {
            val interval = repository.prefs.serverUpdateInterval.first()
            val lastSyncMs = repository.prefs.lastAutoSyncMs.first()
            val shouldRun = PlexoRepository.shouldRunScheduledAutoSync(
                interval = interval,
                lastSyncMs = lastSyncMs,
                nowMs = System.currentTimeMillis(),
                isAppActivelyInUse = _activePlayback.value != null || isUserActivelyInteracting,
            )
            if (shouldRun && _activePlayback.value == null && !isRefreshingCatalog.value) {
                repository.refreshActiveServer(sid, strings.value.isArabic)
            }
        }
    }

    fun refreshServerCatalog() {
        val sid = activeServerId.value ?: return
        viewModelScope.launch {
            _isManualRefreshing.value = true
            _refreshMessage.value = null
            val isAr = strings.value.isArabic
            val res = repository.refreshActiveServer(sid, isAr)
            _isManualRefreshing.value = false
            res.onSuccess { count ->
                _refreshMessage.value = if (isAr) {
                    "تم تحديث $count عنصر من السيرفر بنجاح"
                } else {
                    "Synced $count items from server"
                }
            }.onFailure {
                _refreshMessage.value = if (isAr) {
                    "تعذر تحديث المحتوى من السيرفر"
                } else {
                    "Failed to refresh server content"
                }
            }
        }
    }

    fun triggerReleaseCheckNotification() {
        val sid = activeServerId.value ?: return
        viewModelScope.launch {
            repository.checkAndNotifyNewReleases(sid, strings.value.isArabic)
        }
    }

    fun markNotificationsRead() {
        val sid = activeServerId.value ?: return
        viewModelScope.launch { repository.markNotificationsRead(sid) }
    }

    fun switchServerLogout() {
        _refreshMessage.value = null
        stopQrPairing()
        viewModelScope.launch { repository.logoutServer() }
    }

    fun saveCategoryConfigs(mediaType: MediaType, orderedCategories: List<Pair<String, Boolean>>) {
        val pid = activeProfile.value?.id ?: return
        viewModelScope.launch {
            repository.saveCategoryConfigs(pid, mediaType, orderedCategories)
        }
    }

    fun resetCategoryConfigs(mediaType: MediaType) {
        val pid = activeProfile.value?.id ?: return
        viewModelScope.launch {
            repository.resetCategoryConfigs(pid, mediaType)
        }
    }

    fun startQrPairing() {
        val sid = activeServerId.value
        if (sid == null) {
            startGuestQrPairing()
            return
        }
        viewModelScope.launch {
            _qrPairingState.value = _qrPairingState.value.copy(
                isBusy = true,
                isGuestReceiveMode = false,
                errorMessage = null,
                statusMessage = null,
            )
            val initialBundle = repository.buildPairingBundle(sid)
            if (initialBundle == null) {
                _qrPairingState.value = _qrPairingState.value.copy(
                    isBusy = false,
                    errorMessage = if (strings.value.isArabic) "لا يوجد حساب نشط للمزامنة" else "No active server connection",
                )
                return@launch
            }
            val cachedBundleRef = java.util.concurrent.atomic.AtomicReference(initialBundle)
            val lanUrl = QrSyncManager.startLanPairingServer(
                bundleProvider = { cachedBundleRef.get() },
                onBundleReceivedFromPhone = { incoming ->
                    viewModelScope.launch {
                        val isAr = strings.value.isArabic
                        repository.importPairingBundle(incoming, isAr).onSuccess {
                            cachedBundleRef.set(incoming)
                            _qrPairingState.value = _qrPairingState.value.copy(
                                statusMessage = if (isAr) {
                                    "تمت مزامنة القوائم وملفات المستخدم (${incoming.profiles.size}) من الهاتف بنجاح!"
                                } else {
                                    "Synced ${incoming.profiles.size} profiles & lists from phone!"
                                },
                                errorMessage = null,
                            )
                        }.onFailure { err ->
                            _qrPairingState.value = _qrPairingState.value.copy(errorMessage = err.localizedMessage)
                        }
                    }
                },
            )
            val deepLink = QrSyncManager.encodeBundleToDeepLink(initialBundle, lanUrl)
            val qrContent = QrSyncManager.buildOptimalQrPayload(initialBundle, lanUrl)
            val matrix = QrSyncManager.generateQrMatrix(qrContent)
            _qrPairingState.value = _qrPairingState.value.copy(
                qrMatrix = matrix,
                deepLink = deepLink,
                lanEndpoint = lanUrl,
                pairingCode = initialBundle.pairingCode,
                profileCount = initialBundle.profiles.size,
                isGuestReceiveMode = false,
                statusMessage = null,
                errorMessage = null,
                isBusy = false,
            )
        }
    }

    fun startGuestQrPairing() {
        viewModelScope.launch {
            val isAr = strings.value.isArabic
            val pin = (100000..999999).random().toString()
            _qrPairingState.value = _qrPairingState.value.copy(
                isBusy = true,
                isGuestReceiveMode = true,
                errorMessage = null,
                statusMessage = null,
                qrMatrix = null,
                lanEndpoint = null,
                deepLink = "",
                pairingCode = pin,
            )
            val guestUrl = QrSyncManager.startGuestLoginReceiverServer(
                isArabic = isAr,
                pairingPin = pin,
                onBundleReceived = { incoming ->
                    viewModelScope.launch {
                        val ar = strings.value.isArabic
                        _qrPairingState.value = _qrPairingState.value.copy(isBusy = true, errorMessage = null)
                        repository.importPairingBundle(incoming, ar).onSuccess {
                            _manualThemeOverrideInSpecialMode.value = null
                            _showModeSelector.value = true
                            _qrPairingState.value = _qrPairingState.value.copy(
                                isBusy = false,
                                loginCompletedNonce = System.currentTimeMillis(),
                                statusMessage = if (ar) {
                                    "تم استلام الحساب والقوائم (${incoming.profiles.size}) بنجاح!"
                                } else {
                                    "Account & ${incoming.profiles.size} profiles received!"
                                },
                                errorMessage = null,
                            )
                        }.onFailure { err ->
                            _qrPairingState.value = _qrPairingState.value.copy(
                                isBusy = false,
                                errorMessage = err.localizedMessage ?: "Import failed",
                            )
                        }
                    }
                },
                onGuestCredentialsReceived = { submission ->
                    viewModelScope.launch {
                        val ar = strings.value.isArabic
                        val method = AuthMethod.entries.firstOrNull {
                            it.name.equals(submission.mode.trim(), ignoreCase = true)
                        } ?: AuthMethod.USERNAME_PASSWORD
                        _qrPairingState.value = _qrPairingState.value.copy(isBusy = true, errorMessage = null)
                        repository.connectWithCredentials(
                            method = method,
                            serverName = submission.serverName,
                            serverUrl = submission.serverUrl,
                            username = submission.username,
                            password = submission.password,
                            activationCode = submission.activationCode,
                            m3uUrl = submission.m3uUrl,
                            localM3uUri = null,
                            isArabic = ar,
                        ).onSuccess {
                            _manualThemeOverrideInSpecialMode.value = null
                            _showModeSelector.value = true
                            _qrPairingState.value = _qrPairingState.value.copy(
                                isBusy = false,
                                loginCompletedNonce = System.currentTimeMillis(),
                                statusMessage = if (ar) {
                                    "تم تسجيل الدخول من الهاتف بنجاح!"
                                } else {
                                    "Signed in from phone successfully!"
                                },
                                errorMessage = null,
                            )
                        }.onFailure { err ->
                            _qrPairingState.value = _qrPairingState.value.copy(
                                isBusy = false,
                                errorMessage = err.localizedMessage ?: if (ar) "فشل الاتصال بالحساب المرسل" else "Failed to connect submitted credentials",
                            )
                        }
                    }
                },
            )
            val matrix = guestUrl?.let { QrSyncManager.generateQrMatrix(it) }
            _qrPairingState.value = _qrPairingState.value.copy(
                qrMatrix = matrix,
                deepLink = guestUrl.orEmpty(),
                lanEndpoint = guestUrl,
                pairingCode = pin,
                profileCount = 0,
                isGuestReceiveMode = true,
                isBusy = false,
                errorMessage = if (guestUrl == null) {
                    if (isAr) {
                        "تعذر العثور على شبكة Wi-Fi محلية لإنشاء رمز الاستقبال. اتصل بنفس شبكة Wi-Fi أو استخدم الكاميرا لمسح رمز الجهاز الآخر."
                    } else {
                        "No local Wi-Fi network found to host receive QR. Connect to Wi-Fi or scan another device's QR."
                    }
                } else null,
            )
        }
    }

    fun startAppShareQr() {
        viewModelScope.launch {
            val apkPath = getApplication<Application>().applicationInfo.sourceDir
            val info = QrSyncManager.startAppShareServer(apkPath)
            val officialQr = QrSyncManager.generateQrMatrix(info.officialDownloadUrl, 240)
            val wifiQr = info.wifiShareUrl?.let { QrSyncManager.generateQrMatrix(it, 240) }
            _qrPairingState.value = _qrPairingState.value.copy(
                shareOfficialUrl = info.officialDownloadUrl,
                shareOfficialQr = officialQr,
                shareWifiUrl = info.wifiShareUrl,
                shareWifiQr = wifiQr,
            )
        }
    }

    fun switchLiveChannel(delta: Int) {
        val current = _activePlayback.value ?: return
        if (!current.isLive) return
        val locked = lockedCategories.value
        val unlocked = _unlockedCategoriesSession.value
        val allLive = liveCatalog.value
        val liveChannels = if (locked.isEmpty()) {
            allLive
        } else {
            allLive.filter { ch ->
                val cat = ch.categoryName.trim()
                cat !in locked || cat in unlocked
            }
        }
        if (liveChannels.isEmpty()) return
        val idx = liveChannels.indexOfFirst { it.id == current.mediaId }
        val nextIndex = if (idx == -1) 0 else (idx + delta + liveChannels.size) % liveChannels.size
        startPlayback(liveChannels[nextIndex])
    }

    fun stopQrPairing() {
        val lanGen = QrSyncManager.currentLanServerGen()
        val shareGen = QrSyncManager.currentShareServerGen()
        runCatching {
            Thread({
                runCatching { QrSyncManager.stopLanPairingServer(ifGenerationAtMost = lanGen) }
                runCatching { QrSyncManager.stopAppShareServer(ifGenerationAtMost = shareGen) }
            }, "plexo-qr-stop").apply {
                isDaemon = true
                start()
            }
        }
    }

    fun loadEpgForChannels(channels: List<MediaItem>) {
        val now = System.currentTimeMillis()
        val ttlMs = 5 * 60_000L
        val toFetch = channels
            .filter { ch ->
                val lastFetched = epgCacheTimestamps[ch.id] ?: 0L
                now - lastFetched > ttlMs
            }
            .take(16)
        if (toFetch.isEmpty()) return

        toFetch.forEach { ch ->
            epgCacheTimestamps[ch.id] = now
            viewModelScope.launch {
                epgSemaphore.withPermit {
                    val list = repository.fetchChannelEpg(ch)
                    if (list.isNotEmpty()) {
                        val currentTime = System.currentTimeMillis()
                        val cur = list.firstOrNull { it.isCurrentAt(currentTime) } ?: list.firstOrNull()
                        val next = if (cur != null) {
                            list.firstOrNull { it.startTimeMs >= cur.endTimeMs }
                                ?: list.getOrNull(1)
                        } else null
                        val summary = ChannelEpgSummary(
                            current = cur,
                            next = next,
                            upcoming = list,
                        )
                        _channelEpgMap.value = _channelEpgMap.value + (ch.id to summary)
                    }
                }
            }
        }
    }

    fun toggleEpgReminder(channel: MediaItem, program: EpgProgram) {
        val active = program.id in epgReminderIds.value
        val isAr = strings.value.isArabic
        viewModelScope.launch {
            repository.prefs.setEpgReminderActive(program.id, !active)
            if (!active) {
                repository.notificationHelper.scheduleProgramReminder(
                    programId = program.id,
                    channelTitle = channel.title,
                    programTitle = program.title,
                    startTimeMs = program.startTimeMs,
                    isArabic = isAr,
                )
            } else {
                repository.notificationHelper.cancelProgramReminder(program.id)
            }
        }
    }

    fun setParentalPin(pin: String) {
        viewModelScope.launch {
            repository.prefs.setParentalPin(pin)
        }
    }

    fun clearParentalPin() {
        viewModelScope.launch {
            repository.prefs.setParentalPin("")
            repository.prefs.setLockedCategories(emptySet())
            _unlockedCategoriesSession.value = emptySet()
        }
    }

    fun toggleCategoryLock(categoryName: String) {
        val clean = categoryName.trim()
        if (clean.isEmpty()) return
        val current = lockedCategories.value.toMutableSet()
        if (!current.add(clean)) {
            current.remove(clean)
        }
        viewModelScope.launch {
            repository.prefs.setLockedCategories(current)
        }
    }

    fun verifyParentalPin(enteredPin: String): Boolean {
        val stored = parentalPin.value
        return stored.length != 4 || enteredPin == stored
    }

    fun unlockCategoryWithPin(categoryName: String, enteredPin: String): Boolean {
        if (!verifyParentalPin(enteredPin)) return false
        _unlockedCategoriesSession.value = _unlockedCategoriesSession.value + categoryName.trim()
        return true
    }

    fun updateSubtitleStyle(fontSizeSp: Float? = null, colorOption: SubtitleColorOption? = null) {
        viewModelScope.launch {
            repository.prefs.updateSubtitleStyle(fontSizeSp, colorOption)
        }
    }

    fun setRemoteShortcut(button: RemoteColorButton, action: RemoteColorAction) {
        viewModelScope.launch {
            repository.prefs.setRemoteShortcut(button, action)
        }
    }

    fun setLastLiveChannel(channelId: String, categoryName: String) {
        viewModelScope.launch {
            repository.prefs.setLastLiveChannel(channelId, categoryName)
        }
    }

    fun setLastMovieCategory(categoryName: String) {
        viewModelScope.launch {
            repository.prefs.setLastMovieCategory(categoryName)
        }
    }

    fun setLastSeriesCategory(categoryName: String) {
        viewModelScope.launch {
            repository.prefs.setLastSeriesCategory(categoryName)
        }
    }

    fun resetRemoteShortcuts() {
        viewModelScope.launch {
            repository.prefs.resetRemoteShortcuts()
        }
    }

    fun setScreensaverEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.prefs.setScreensaverEnabled(enabled)
        }
    }

    fun setScreensaverIdleSeconds(seconds: Int) {
        viewModelScope.launch {
            repository.prefs.setScreensaverIdleSeconds(seconds)
        }
    }

    fun setScreensaverSlideSeconds(seconds: Int) {
        PlexoDreamCache.saveSlideSeconds(getApplication(), seconds)
        viewModelScope.launch {
            repository.prefs.setScreensaverSlideSeconds(seconds)
        }
    }

    fun setHomeVisibility(config: HomeSectionVisibility) {
        viewModelScope.launch {
            repository.prefs.setHomeVisibility(config)
        }
    }

    fun syncDreamScreensaverCache(items: List<MediaItem>, isArabic: Boolean, slideSeconds: Int) {
        viewModelScope.launch(Dispatchers.Default) {
            runCatching {
                PlexoDreamCache.saveSlideSeconds(getApplication(), slideSeconds)
                if (items.isNotEmpty()) {
                    val entries = items
                        .filter { it.backdropUrl.isNotBlank() || it.posterUrl.isNotBlank() }
                        .take(16)
                        .map { item ->
                            val metaParts = buildList {
                                if (item.year > 1900) add(item.year.toString())
                                val safeRating = item.rating.takeIf { it.isFinite() && it > 0.0 }
                                if (safeRating != null) add("★ ${String.format(java.util.Locale.US, "%.1f", safeRating)}")
                                if (item.categoryName.isNotBlank()) add(item.categoryName)
                            }
                            DreamSlideEntry(
                                title = item.title.ifBlank { item.originalTitle },
                                subtitle = metaParts.joinToString(" • "),
                                imageUrl = com.example.screensaver.upgradeImageUrlToHighRes(
                                    item.backdropUrl.ifBlank { item.posterUrl }
                                ),
                            )
                        }
                    PlexoDreamCache.saveSlides(getApplication(), entries, isArabic)
                }
            }
        }
    }

    fun testActiveServerSpeed() {
        val sid = activeServerId.value ?: return
        viewModelScope.launch {
            _serverSpeedReport.value = _serverSpeedReport.value.copy(isTesting = true)
            val latency = repository.measureActiveServerLatency(sid, strings.value.isArabic)
            _serverSpeedReport.value = ServerSpeedReport(
                latencyMs = latency,
                isTesting = false,
                isReachable = latency != null,
                checkedAtMs = System.currentTimeMillis(),
            )
        }
    }

    fun importQrPayload(rawInput: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val isAr = strings.value.isArabic
            if (QrSyncManager.isTvReceiveEndpoint(rawInput)) {
                if (activeServerId.value != null) {
                    pushCurrentListsToLan(rawInput)
                    return@launch
                }
                _qrPairingState.value = _qrPairingState.value.copy(
                    isBusy = false,
                    errorMessage = if (isAr) {
                        "هذا رمز شاشة تنتظر تسجيل الدخول. افتحه من هاتف مسجّل الدخول أو بكاميرا الهاتف العادية."
                    } else {
                        "This QR belongs to a screen waiting to sign in. Scan it from a signed-in phone or normal camera."
                    },
                )
                return@launch
            }
            _qrPairingState.value = _qrPairingState.value.copy(isBusy = true, errorMessage = null, statusMessage = null)
            val parsed = QrSyncManager.resolvePayloadInput(rawInput)
            if (parsed.isFailure) {
                _qrPairingState.value = _qrPairingState.value.copy(
                    isBusy = false,
                    errorMessage = if (isAr) "رمز أو رابط QR غير صالح أو تعذر الاتصال بالشبكة المحلية" else "Invalid QR code or unable to reach local network endpoint",
                )
                return@launch
            }
            val bundle = parsed.getOrThrow()
            repository.importPairingBundle(bundle, isAr).onSuccess {
                _manualThemeOverrideInSpecialMode.value = null
                _showModeSelector.value = true
                _qrPairingState.value = _qrPairingState.value.copy(
                    isBusy = false,
                    loginCompletedNonce = System.currentTimeMillis(),
                    statusMessage = if (isAr) {
                        "تم ربط الحساب واستيراد ${bundle.profiles.size} ملفات وقوائم المفضلة بنجاح!"
                    } else {
                        "Linked account & imported ${bundle.profiles.size} profiles and lists!"
                    },
                    errorMessage = null,
                )
                onSuccess()
            }.onFailure { err ->
                _qrPairingState.value = _qrPairingState.value.copy(
                    isBusy = false,
                    errorMessage = err.localizedMessage ?: "Import failed",
                )
            }
        }
    }

    fun pushCurrentListsToLan(rawInput: String) {
        val sid = activeServerId.value ?: return
        viewModelScope.launch {
            val isAr = strings.value.isArabic
            val trimmed = rawInput.trim()
            val lanTarget = when {
                trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
                trimmed.startsWith("plexo://sync") -> Uri.parse(trimmed).getQueryParameter("lan").orEmpty()
                else -> ""
            }
            if (lanTarget.isBlank()) {
                _qrPairingState.value = _qrPairingState.value.copy(
                    errorMessage = if (isAr) "لا يوجد عنوان Wi-Fi محلي داخل الرمز الممسوح" else "No Wi-Fi sync endpoint found in scanned QR",
                )
                return@launch
            }
            _qrPairingState.value = _qrPairingState.value.copy(isBusy = true, errorMessage = null)
            val bundle = repository.buildPairingBundle(sid)
            if (bundle == null) {
                _qrPairingState.value = _qrPairingState.value.copy(isBusy = false)
                return@launch
            }
            QrSyncManager.pushBundleToLanEndpoint(lanTarget, bundle).onSuccess {
                _qrPairingState.value = _qrPairingState.value.copy(
                    isBusy = false,
                    statusMessage = if (isAr) "تم إرسال الحساب والقوائم وملفات المستخدمين إلى الشاشة بنجاح!" else "Pushed account, profiles & lists to TV screen!",
                    errorMessage = null,
                )
            }.onFailure { err ->
                _qrPairingState.value = _qrPairingState.value.copy(
                    isBusy = false,
                    errorMessage = err.localizedMessage ?: "Push failed",
                )
            }
        }
    }

    fun regenerateActivationKey() {
        viewModelScope.launch {
            repository.prefs.regenerateDeviceActivationKey()
        }
    }

    fun saveRemoteControlPanelUrl(url: String) {
        viewModelScope.launch {
            repository.prefs.setControlPanelRemoteUrl(url)
            performControlPanelHeartbeatAndPoll()
        }
    }

    private fun isTelevisionDevice(): Boolean {
        val ctx = getApplication<Application>()
        val uiModeMgr = ctx.getSystemService(Context.UI_MODE_SERVICE) as? android.app.UiModeManager
        if (uiModeMgr?.currentModeType == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION) {
            return true
        }
        return ctx.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK)
    }

    private suspend fun processIncomingAdminMessages(messages: List<AdminPanelMessage>) {
        if (messages.isEmpty()) return
        val newOnes = repository.prefs.recordAdminMessages(messages)
        if (newOnes.isEmpty()) return
        val isAr = strings.value.isArabic
        val notifier = PlexoNotificationHelper(getApplication())
        for (msg in newOnes) {
            notifier.postAdminMessageNotification(
                title = msg.title,
                body = msg.body,
                isArabic = isAr,
                notificationId = 2000 + (msg.id.hashCode() and 0x7FFF),
            )
        }
        _activeAdminBannerMessage.value = newOnes.last()
    }

    suspend fun performControlPanelHeartbeatAndPoll(): Boolean {
        val remoteBase = controlPanelRemoteUrl.value.trim()
        if (remoteBase.isBlank()) return false
        val ctx = getApplication<Application>()
        val (mac, key) = repository.prefs.ensureDeviceIdentity()
        val normMac = ControlPanelService.normalizeMacAddress(mac)
        val normKey = ControlPanelService.normalizeActivationKey(key)
        val geo = WeatherLocationService.fetchDeviceGeoSnapshot(forceRefresh = false)
        val srv = activeServer.value
        val modelName = listOf(android.os.Build.MANUFACTURER, android.os.Build.MODEL)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" ")
        val req = DeviceHeartbeatRequest(
            macAddress = normMac,
            activationKey = normKey,
            deviceName = modelName.ifBlank { "Android Device" },
            deviceType = if (isTelevisionDevice()) "Android TV" else "Mobile",
            appVersion = BuildConfig.VERSION_NAME,
            networkType = ControlPanelService.detectNetworkType(ctx),
            isAppSignedIn = activeServerId.value != null,
            activeServerName = srv?.name.orEmpty(),
            activeServerUrl = srv?.serverUrl.orEmpty().ifBlank { srv?.m3uUrl.orEmpty() },
            activeServerAuthMethod = srv?.authMethod.orEmpty(),
            activeUsername = srv?.username.orEmpty(),
            publicIp = geo?.publicIp.orEmpty(),
            country = geo?.country.orEmpty(),
            countryCode = geo?.countryCode.orEmpty(),
            city = geo?.city.orEmpty(),
            isp = geo?.isp.orEmpty(),
            timezone = geo?.timezone.orEmpty(),
            localeCountry = java.util.Locale.getDefault().displayCountry.orEmpty(),
        )
        val outcome = ControlPanelService.sendHeartbeatAndPoll(remoteBase, req).getOrNull() ?: return false
        processIncomingAdminMessages(outcome.adminMessages)

        val binding = outcome.binding
        val combinedServers = if (binding != null) {
            binding.allProvisionedServers(outcome.panelServers)
        } else {
            ControlPanelService.dedupeProvisionedServers(outcome.panelServers)
        }

        if (binding == null) {
            if (combinedServers.isNotEmpty()) {
                val sig = ControlPanelService.buildServersSignature(combinedServers)
                if (sig.isNotBlank() && sig != lastSyncedPanelServersSignature) {
                    repository.upsertControlPanelServers(combinedServers, strings.value.isArabic)
                    lastSyncedPanelServersSignature = sig
                }
            }
            return false
        }

        repository.prefs.setPanelActivationState(
            activated = binding.activated,
            allowManualUserPass = binding.allowManualUserPass,
            allowMacInput = binding.allowMacInput,
            allowServerUrlInput = binding.allowServerUrlInput,
        )
        if (!binding.activated) {
            return false
        }
        repository.prefs.upsertControlPanelBinding(binding)

        if (combinedServers.isNotEmpty()) {
            val sig = ControlPanelService.buildServersSignature(combinedServers)
            if (sig.isNotBlank() && sig != lastSyncedPanelServersSignature) {
                repository.upsertControlPanelServers(combinedServers, strings.value.isArabic)
                lastSyncedPanelServersSignature = sig
            }
        }

        if (activeServerId.value == null &&
            !_isConnecting.value &&
            combinedServers.isNotEmpty() &&
            binding.updatedAtMs > lastAutoActivatedUpdatedAtMs
        ) {
            lastAutoActivatedUpdatedAtMs = binding.updatedAtMs
            connectControlPanelBindingInternal(binding, extraServers = outcome.panelServers)
            return activeServerId.value != null
        }
        return false
    }

    suspend fun trySilentControlPanelActivation(): Boolean {
        if (activeServerId.value != null || _isConnecting.value) return false
        return performControlPanelHeartbeatAndPoll()
    }

    fun activateFromDeepLink(binding: ControlPanelDeviceBinding, onConnected: () -> Unit = {}) {
        viewModelScope.launch {
            repository.prefs.setPanelActivationState(
                activated = binding.activated,
                allowManualUserPass = binding.allowManualUserPass,
                allowMacInput = binding.allowMacInput,
                allowServerUrlInput = binding.allowServerUrlInput,
            )
            repository.prefs.upsertControlPanelBinding(binding)
            val allServers = binding.allProvisionedServers()
            if (binding.activated && allServers.isNotEmpty()) {
                repository.upsertControlPanelServers(allServers, strings.value.isArabic)
                lastSyncedPanelServersSignature = ControlPanelService.buildServersSignature(allServers)
                connectControlPanelBindingInternal(binding, onConnected = onConnected)
            }
        }
    }

    fun connectDirectUserPass(
        username: String,
        password: String,
        onConnected: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val isAr = strings.value.isArabic
            if (!isPanelActivated.value) {
                _authError.value = panelPermissionRequiredMessage(isAr)
                return@launch
            }
            if (!allowManualUserPass.value) {
                _authError.value = if (isAr) {
                    "تم تعطيل الدخول باسم المستخدم وكلمة المرور من لوحة التفعيل"
                } else {
                    "Username & password login is disabled by the activation panel"
                }
                return@launch
            }
            val cleanUser = username.trim()
            val cleanPass = password.trim()
            if (cleanUser.isBlank() || cleanPass.isBlank()) {
                _authError.value = if (isAr) "يرجى إدخال اسم المستخدم وكلمة المرور" else "Please enter username and password"
                return@launch
            }
            _isConnecting.value = true
            _authError.value = null
            val res = repository.connectWithCredentials(
                method = AuthMethod.USERNAME_PASSWORD,
                serverName = "",
                serverUrl = "",
                username = cleanUser,
                password = cleanPass,
                activationCode = "",
                m3uUrl = "",
                localM3uUri = null,
                isArabic = isAr,
            )
            _isConnecting.value = false
            res.onSuccess {
                _manualThemeOverrideInSpecialMode.value = null
                _showModeSelector.value = true
                performControlPanelHeartbeatAndPoll()
                onConnected()
            }.onFailure { err ->
                _authError.value = err.localizedMessage
                    ?: if (isAr) "تعذر تسجيل الدخول بهذه البيانات" else "Login failed with these credentials"
            }
        }
    }

    fun connectDirectServerDetails(
        serverName: String,
        serverUrl: String,
        username: String,
        password: String,
        onConnected: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val isAr = strings.value.isArabic
            if (!isPanelActivated.value) {
                _authError.value = panelPermissionRequiredMessage(isAr)
                return@launch
            }
            if (!allowServerUrlInput.value) {
                _authError.value = if (isAr) {
                    "تم تعطيل الدخول برابط السيرفر من لوحة التفعيل"
                } else {
                    "Server URL login is disabled by the activation panel"
                }
                return@launch
            }
            val parsedFromUrl = com.example.data.network.XtreamClient.parseXtreamFromM3uUrl(serverUrl)
            val cleanUrl = parsedFromUrl?.first ?: serverUrl.trim()
            val cleanUser = username.trim().ifBlank { parsedFromUrl?.second.orEmpty() }
            val cleanPass = password.trim().ifBlank { parsedFromUrl?.third.orEmpty() }
            if (cleanUrl.isBlank() || cleanUser.isBlank() || cleanPass.isBlank()) {
                _authError.value = if (isAr) {
                    "يرجى إدخال رابط السيرفر واسم المستخدم وكلمة المرور"
                } else {
                    "Please enter server URL, username, and password"
                }
                return@launch
            }
            _isConnecting.value = true
            _authError.value = null
            val res = repository.connectWithCredentials(
                method = AuthMethod.XTREAM_SERVER,
                serverName = serverName.trim(),
                serverUrl = cleanUrl,
                username = cleanUser,
                password = cleanPass,
                activationCode = "",
                m3uUrl = "",
                localM3uUri = null,
                isArabic = isAr,
            )
            _isConnecting.value = false
            res.onSuccess {
                _manualThemeOverrideInSpecialMode.value = null
                _showModeSelector.value = true
                performControlPanelHeartbeatAndPoll()
                onConnected()
            }.onFailure { err ->
                _authError.value = err.localizedMessage
                    ?: if (isAr) "تعذر الاتصال ببيانات السيرفر" else "Failed to connect with these server details"
            }
        }
    }

    fun connectManualUserPassAfterActivation(
        serverName: String,
        serverUrl: String,
        username: String,
        password: String,
        onConnected: () -> Unit = {},
    ) {
        if (serverUrl.isNotBlank()) {
            connectDirectServerDetails(serverName, serverUrl, username, password, onConnected)
        } else {
            connectDirectUserPass(username, password, onConnected)
        }
    }

    fun syncDeviceFromControlPanel(onConnected: () -> Unit = {}) {
        viewModelScope.launch {
            val isAr = strings.value.isArabic
            val (mac, key) = repository.prefs.ensureDeviceIdentity()
            val normMac = ControlPanelService.normalizeMacAddress(mac)
            val normKey = ControlPanelService.normalizeActivationKey(key)

            _isConnecting.value = true
            _authError.value = null

            val remoteBase = controlPanelRemoteUrl.value.trim()
            if (remoteBase.isNotBlank()) {
                val outcome = runCatching {
                    val srv = activeServer.value
                    val req = DeviceHeartbeatRequest(
                        macAddress = normMac,
                        activationKey = normKey,
                        deviceName = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}".trim(),
                        deviceType = if (isTelevisionDevice()) "Android TV" else "Mobile",
                        appVersion = BuildConfig.VERSION_NAME,
                        networkType = ControlPanelService.detectNetworkType(getApplication()),
                        isAppSignedIn = activeServerId.value != null,
                        activeServerName = srv?.name.orEmpty(),
                        activeServerUrl = srv?.serverUrl.orEmpty().ifBlank { srv?.m3uUrl.orEmpty() },
                        activeServerAuthMethod = srv?.authMethod.orEmpty(),
                        activeUsername = srv?.username.orEmpty(),
                    )
                    ControlPanelService.sendHeartbeatAndPoll(remoteBase, req).getOrNull()
                }.getOrNull()
                if (outcome != null) {
                    processIncomingAdminMessages(outcome.adminMessages)
                }
                val remoteMatch = outcome?.binding
                    ?: ControlPanelService.fetchBindingFromRemotePanel(remoteBase, normMac, normKey).getOrNull()
                val fallbackGlobalServers = if (outcome?.panelServers.isNullOrEmpty() && remoteMatch?.servers.isNullOrEmpty()) {
                    ControlPanelService.fetchGlobalServersFromRemotePanel(remoteBase, normMac, normKey)
                        .getOrDefault(emptyList())
                } else {
                    emptyList()
                }
                val panelExtras = ControlPanelService.dedupeProvisionedServers(
                    outcome?.panelServers.orEmpty() + fallbackGlobalServers
                )
                if (remoteMatch != null) {
                    repository.prefs.setPanelActivationState(
                        activated = remoteMatch.activated,
                        allowManualUserPass = remoteMatch.allowManualUserPass,
                        allowMacInput = remoteMatch.allowMacInput,
                        allowServerUrlInput = remoteMatch.allowServerUrlInput,
                    )
                    if (!remoteMatch.activated) {
                        _isConnecting.value = false
                        _authError.value = strings.value.panelNotFoundMsg
                        return@launch
                    }
                    repository.prefs.upsertControlPanelBinding(remoteMatch)
                    val allServers = remoteMatch.allProvisionedServers(panelExtras)
                    if (allServers.isNotEmpty()) {
                        repository.upsertControlPanelServers(allServers, isAr)
                        lastSyncedPanelServersSignature = ControlPanelService.buildServersSignature(allServers)
                        connectControlPanelBindingInternal(remoteMatch, extraServers = panelExtras, onConnected = onConnected)
                        return@launch
                    } else {
                        _isConnecting.value = false
                        return@launch
                    }
                } else if (panelExtras.isNotEmpty()) {
                    repository.upsertControlPanelServers(panelExtras, isAr)
                    lastSyncedPanelServersSignature = ControlPanelService.buildServersSignature(panelExtras)
                    _isConnecting.value = false
                    return@launch
                }
            }

            val localMatch = repository.prefs.controlPanelBindings.first().firstOrNull {
                ControlPanelService.normalizeMacAddress(it.macAddress) == normMac &&
                    ControlPanelService.normalizeActivationKey(it.activationKey) == normKey
            }
            if (localMatch != null && localMatch.activated) {
                repository.prefs.setPanelActivationState(
                    activated = localMatch.activated,
                    allowManualUserPass = localMatch.allowManualUserPass,
                    allowMacInput = localMatch.allowMacInput,
                    allowServerUrlInput = localMatch.allowServerUrlInput,
                )
                val allLocalServers = localMatch.allProvisionedServers()
                if (allLocalServers.isNotEmpty()) {
                    repository.upsertControlPanelServers(allLocalServers, isAr)
                    lastSyncedPanelServersSignature = ControlPanelService.buildServersSignature(allLocalServers)
                    connectControlPanelBindingInternal(localMatch, onConnected = onConnected)
                    return@launch
                } else {
                    _isConnecting.value = false
                    return@launch
                }
            }

            _isConnecting.value = false
            _authError.value = if (remoteBase.isBlank()) {
                if (isAr) {
                    "أدخل رابط لوحة التحكم الخارجية أولاً أو فعّل الجهاز عبر رابط plexo://activate من لوحة التحكم (MAC: $normMac • ID: $normKey)"
                } else {
                    "Configure your External Control Panel URL first or open a plexo://activate link (MAC: $normMac • ID: $normKey)"
                }
            } else {
                "${strings.value.panelNotFoundMsg} (MAC: $normMac • ID: $normKey)"
            }
        }
    }

    private suspend fun connectControlPanelBindingInternal(
        binding: ControlPanelDeviceBinding,
        extraServers: List<com.example.data.sync.ControlPanelServerEntry> = emptyList(),
        onConnected: () -> Unit = {},
    ) {
        val isAr = strings.value.isArabic
        val allServers = binding.allProvisionedServers(extraServers)
        if (allServers.isNotEmpty()) {
            repository.upsertControlPanelServers(allServers, isAr)
            lastSyncedPanelServersSignature = ControlPanelService.buildServersSignature(allServers)
        }
        val primary = ControlPanelService.resolveDefaultServer(allServers)
        val rawMethod = primary?.resolvedAuthMethodName() ?: binding.authMethod.trim()
        val method = AuthMethod.entries.firstOrNull {
            it.name.equals(rawMethod, ignoreCase = true)
        } ?: AuthMethod.USERNAME_PASSWORD

        val connectName = primary?.name ?: binding.serverName
        val connectUrl = primary?.serverUrl ?: binding.serverUrl
        val connectUser = primary?.username ?: binding.username
        val connectPass = primary?.password ?: binding.password
        val connectCode = primary?.activationCode ?: binding.activationCode
        val connectM3u = primary?.m3uUrl ?: binding.m3uUrl

        _isConnecting.value = true
        _authError.value = null
        val res = repository.connectWithCredentials(
            method = method,
            serverName = connectName,
            serverUrl = connectUrl,
            username = connectUser,
            password = connectPass,
            activationCode = connectCode,
            m3uUrl = connectM3u,
            localM3uUri = null,
            isArabic = isAr,
        )
        _isConnecting.value = false
        res.onSuccess {
            _manualThemeOverrideInSpecialMode.value = null
            _showModeSelector.value = true
            onConnected()
        }.onFailure { err ->
            val msg = err.localizedMessage ?: if (isAr) "تعذر الاتصال ببيانات التفعيل" else "Failed to connect activation credentials"
            _authError.value = msg
        }
    }

    fun sendAiSearchMessage(rawPrompt: String, forcedMediaType: MediaType? = null) {
        val cleanPrompt = rawPrompt.trim()
        if (cleanPrompt.isEmpty() || _aiSearchChatState.value.isLoading) return
        val isAr = strings.value.isArabic
        val userMessage = AiChatMessageUi(
            id = "u_${System.currentTimeMillis()}_${_aiSearchChatState.value.messages.size}",
            isUser = true,
            text = cleanPrompt,
        )
        _aiSearchChatState.value = _aiSearchChatState.value.copy(
            messages = _aiSearchChatState.value.messages + userMessage,
            isLoading = true,
            errorMessage = null,
            lastFailedPrompt = null,
        )

        viewModelScope.launch {
            try {
                val historySnapshot = aiConversationHistory.toList()
                var fullSnapshot = visibleCatalog.value.ifEmpty { catalog.value }
                if (fullSnapshot.isEmpty()) {
                    val sid = activeServerId.value
                    if (sid != null) {
                        runCatching { repository.refreshActiveServer(sid, isAr) }
                        fullSnapshot = visibleCatalog.value.ifEmpty { catalog.value }
                    }
                }
                val catalogSnapshot = if (forcedMediaType != null) {
                    fullSnapshot.filter { it.type == forcedMediaType }
                } else {
                    fullSnapshot
                }
                val precomputed = catalogSearchIndex.value.takeIf {
                    forcedMediaType == null && it.sourceCount == catalogSnapshot.size
                }
                val result = GeminiMovieSearchService.askMovieAssistant(
                    userPrompt = cleanPrompt,
                    history = historySnapshot,
                    catalog = catalogSnapshot,
                    isArabic = isAr,
                    precomputedIndex = precomputed,
                )
                val matched = if (result.directMatches.isNotEmpty()) {
                    result.directMatches
                } else {
                    withContext(Dispatchers.Default) {
                        GeminiMovieSearchService.matchRecommendationsToCatalog(result.recommendations, catalogSnapshot)
                    }
                }
                val compactSummary = buildString {
                    append(result.reply.take(220))
                    if (result.recommendations.isNotEmpty()) {
                        append(" [")
                        append(result.recommendations.joinToString(", ") { it.title })
                        append(']')
                    }
                }
                aiConversationHistory.add(AiConversationTurn(role = "user", text = cleanPrompt))
                aiConversationHistory.add(AiConversationTurn(role = "model", text = compactSummary))

                val replyText = result.reply.ifBlank {
                    if (isAr) "إليك أفضل النتائج المتوفرة على سيرفرك:" else "Here are the best matches available on your server:"
                }
                val assistantMessage = AiChatMessageUi(
                    id = "m_${System.currentTimeMillis()}_${_aiSearchChatState.value.messages.size}",
                    isUser = false,
                    text = replyText,
                    recommendations = matched,
                    isPlaceholder = result.isPlaceholder,
                )
                _aiSearchChatState.value = _aiSearchChatState.value.copy(
                    messages = _aiSearchChatState.value.messages + assistantMessage,
                    isLoading = false,
                    errorMessage = null,
                    lastFailedPrompt = null,
                )
            } catch (e: TimeoutCancellationException) {
                Log.e("PlexoAiSearch", "Smart server search timed out", e)
                _aiSearchChatState.value = _aiSearchChatState.value.copy(
                    isLoading = false,
                    errorMessage = if (isAr) {
                        "انتهت مهلة البحث الذكي. يرجى المحاولة مرة أخرى."
                    } else {
                        "Smart search request timed out. Please try again."
                    },
                    lastFailedPrompt = cleanPrompt,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("PlexoAiSearch", "Smart server search failed", e)
                _aiSearchChatState.value = _aiSearchChatState.value.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage?.takeIf { it.isNotBlank() } ?: if (isAr) {
                        "تعذر إتمام البحث الذكي حالياً. حاول مرة أخرى."
                    } else {
                        "Unable to complete smart search right now."
                    },
                    lastFailedPrompt = cleanPrompt,
                )
            }
        }
    }

    fun runGuidedSmartSearch(prefs: SmartSearchPreferences, forcedMediaType: MediaType? = null) {
        if (_aiSearchChatState.value.isLoading) return
        val effectivePrefs = if (forcedMediaType != null) prefs.copy(mediaType = forcedMediaType) else prefs
        val isAr = strings.value.isArabic
        val summaryLabel = effectivePrefs.toReadableSummary(isAr)
        val userMessage = AiChatMessageUi(
            id = "u_${System.currentTimeMillis()}_${_aiSearchChatState.value.messages.size}",
            isUser = true,
            text = summaryLabel,
        )
        _aiSearchChatState.value = _aiSearchChatState.value.copy(
            messages = _aiSearchChatState.value.messages + userMessage,
            isLoading = true,
            errorMessage = null,
            lastFailedPrompt = null,
        )

        viewModelScope.launch {
            try {
                val fullSnapshot = visibleCatalog.value.ifEmpty { catalog.value }
                val catalogSnapshot = if (forcedMediaType != null) {
                    fullSnapshot.filter { it.type == forcedMediaType }
                } else {
                    fullSnapshot
                }
                val precomputed = catalogSearchIndex.value.takeIf {
                    forcedMediaType == null && it.sourceCount == catalogSnapshot.size
                }
                val result = GeminiMovieSearchService.searchWithPreferences(
                    prefs = effectivePrefs,
                    catalog = catalogSnapshot,
                    isArabic = isAr,
                    precomputedIndex = precomputed,
                )
                val matched = result.directMatches.ifEmpty {
                    withContext(Dispatchers.Default) {
                        GeminiMovieSearchService.matchRecommendationsToCatalog(result.recommendations, catalogSnapshot)
                    }
                }
                val assistantMessage = AiChatMessageUi(
                    id = "m_${System.currentTimeMillis()}_${_aiSearchChatState.value.messages.size}",
                    isUser = false,
                    text = result.reply,
                    recommendations = matched,
                    isPlaceholder = false,
                )
                _aiSearchChatState.value = _aiSearchChatState.value.copy(
                    messages = _aiSearchChatState.value.messages + assistantMessage,
                    isLoading = false,
                    errorMessage = null,
                    lastFailedPrompt = null,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("PlexoAiSearch", "Guided smart search failed", e)
                _aiSearchChatState.value = _aiSearchChatState.value.copy(
                    isLoading = false,
                    errorMessage = if (isAr) {
                        "تعذر تنفيذ البحث الذكي حالياً. حاول مرة أخرى."
                    } else {
                        "Unable to run smart search right now."
                    },
                    lastFailedPrompt = summaryLabel,
                )
            }
        }
    }

    fun resetAiSearchChat() {
        aiConversationHistory.clear()
        _aiSearchChatState.value = AiSearchChatUiState()
    }

    fun updateNetworkProtectionConfig(config: NetworkProtectionConfig) {
        com.example.data.network.NetworkProtectionManager.updateConfig(config)
        viewModelScope.launch {
            repository.prefs.setNetworkProtectionConfig(config)
            _networkProtectionStatus.value = _networkProtectionStatus.value.copy(
                isSystemVpnActive = com.example.data.network.NetworkProtectionManager.isSystemVpnActive(getApplication()),
                lastTestOk = null,
                lastMessageAr = "",
                lastMessageEn = "",
            )
        }
    }

    fun refreshSystemVpnStatus() {
        val active = com.example.data.network.NetworkProtectionManager.isSystemVpnActive(getApplication())
        _networkProtectionStatus.value = _networkProtectionStatus.value.copy(isSystemVpnActive = active)
    }

    fun testNetworkProtection() {
        if (_networkProtectionStatus.value.isTesting) return
        val activeUrl = activeServer.value?.serverUrl
        viewModelScope.launch {
            _networkProtectionStatus.value = _networkProtectionStatus.value.copy(
                isTesting = true,
                isSystemVpnActive = com.example.data.network.NetworkProtectionManager.isSystemVpnActive(getApplication()),
            )
            val result = com.example.data.network.NetworkProtectionManager.testConnection(
                context = getApplication(),
                targetServerUrl = activeUrl,
            )
            _networkProtectionStatus.value = result
        }
    }

    fun trimMemoryCaches(aggressive: Boolean) {
        modeCatalogCache.clear()
        if (aggressive) {
            epgCacheTimestamps.clear()
            promoEnrichedIds.clear()
            if (_aiSearchChatState.value.messages.size > 6) {
                _aiSearchChatState.value = _aiSearchChatState.value.copy(
                    messages = _aiSearchChatState.value.messages.takeLast(6),
                )
            }
        }
        repository.trimMemoryCaches(aggressive)
    }

    fun prepareForAppExit() {
        _isAppInForeground.value = false
        _activePlayback.value = null
        if (!exitCleanupDone.compareAndSet(false, true)) return
        stopQrPairing()
        modeCatalogCache.clear()
        epgCacheTimestamps.clear()
        promoEnrichedIds.clear()
        repository.prepareForExit()
    }

    override fun onCleared() {
        super.onCleared()
        _isAppInForeground.value = false
        _activePlayback.value = null
        if (!exitCleanupDone.compareAndSet(false, true)) return
        modeCatalogCache.clear()
        epgCacheTimestamps.clear()
        promoEnrichedIds.clear()
        repository.prepareForExit()
        val lanGen = QrSyncManager.currentLanServerGen()
        val shareGen = QrSyncManager.currentShareServerGen()
        runCatching {
            Thread({
                runCatching { QrSyncManager.stopLanPairingServer(ifGenerationAtMost = lanGen) }
                runCatching { QrSyncManager.stopAppShareServer(ifGenerationAtMost = shareGen) }
            }, "plexo-vm-cleanup").apply {
                isDaemon = true
                start()
            }
        }
    }
}
