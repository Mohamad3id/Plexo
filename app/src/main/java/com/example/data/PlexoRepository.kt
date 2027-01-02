package com.example.data

import android.content.Context
import android.net.Uri
import com.example.data.download.OfflineDownloadManager
import com.example.data.local.EpisodeEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.MediaItemEntity
import com.example.data.local.OfflineDownloadEntity
import com.example.data.local.PlexoDatabase
import com.example.data.local.PreferencesManager
import com.example.data.local.ProfileCategoryConfigEntity
import com.example.data.local.ReleaseNotificationEntity
import com.example.data.local.ServerConnectionEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.local.WatchlistEntity
import com.example.data.local.WatchlistItemEntity
import com.example.data.sync.PlexoPairingBundle
import com.example.data.sync.QrSyncManager
import com.example.data.sync.SyncedCategoryConfigDto
import com.example.data.sync.SyncedProfileDto
import com.example.data.sync.SyncedWatchlistDto
import com.example.data.network.ImdbArabicMetadataFetcher
import com.example.data.network.M3uParser
import com.example.data.network.MediaGroupingUtils
import com.example.data.network.OpenDemoCatalog
import com.example.data.network.XtreamClient
import com.example.data.translation.LocalMetadataTranslator
import com.example.data.translation.MetadataTranslationRepository
import com.example.model.AppLanguage
import com.example.model.AuthMethod
import com.example.model.CategoryOrderHelper
import com.example.model.EpisodeItem
import com.example.model.FollowedTeam
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.OriginRegion
import com.example.model.PersonCredits
import com.example.model.PicturePreset
import com.example.model.PlexoAppTheme
import com.example.model.PlexoProfileMode
import com.example.model.ServerUpdateInterval
import com.example.model.ServerVersion
import com.example.notifications.PlexoNotificationHelper
import com.example.player.PlexoPlayerFactory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

data class ServerSyncProgress(
    val isSyncing: Boolean = false,
    val syncedCount: Int = 0,
    val liveCount: Int = 0,
    val moviesCount: Int = 0,
    val seriesCount: Int = 0,
    val stageLabelAr: String = "",
    val stageLabelEn: String = "",
    val percent: Int = 0,
) {
    fun stageLabel(isArabic: Boolean): String = if (isArabic) stageLabelAr else stageLabelEn
}

class PlexoRepository(private val context: Context) {
    private val db = PlexoDatabase.getInstance(context)
    private val dao = db.plexoDao()
    val prefs = PreferencesManager(context)
    val xtreamClient = XtreamClient()
    val downloadManager = OfflineDownloadManager(context, dao)
    val translator: MetadataTranslationRepository = LocalMetadataTranslator()
    val notificationHelper = PlexoNotificationHelper(context)
    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeSyncCount = AtomicInteger(0)
    private val _isBackgroundSyncing = MutableStateFlow(false)
    val isBackgroundSyncing: StateFlow<Boolean> = _isBackgroundSyncing.asStateFlow()
    private val _serverSyncProgress = MutableStateFlow(ServerSyncProgress())
    val serverSyncProgress: StateFlow<ServerSyncProgress> = _serverSyncProgress.asStateFlow()
    private val lastSeriesEpisodesFetchMs = ConcurrentHashMap<String, Long>()
    private val inFlightSeriesFetches = ConcurrentHashMap<String, kotlinx.coroutines.CompletableDeferred<com.example.data.network.XtreamSeriesRichResult>>()
    private val lastMeasuredQualityById = ConcurrentHashMap<String, String>()
    private val measuredPrefs = context.getSharedPreferences("plexo_measured_res", Context.MODE_PRIVATE)
    private val _measuredResolutions = MutableStateFlow<Map<String, String>>(emptyMap())
    val measuredResolutions: StateFlow<Map<String, String>> = _measuredResolutions.asStateFlow()

    init {
        repositoryScope.launch {
            val loaded = runCatching {
                measuredPrefs.all.entries
                    .mapNotNull { (k, v) -> (v as? String)?.takeIf { it.isNotBlank() }?.let { k to it } }
                    .toMap()
            }.getOrDefault(emptyMap())
            if (loaded.isNotEmpty() && _measuredResolutions.value.isEmpty()) {
                _measuredResolutions.value = loaded
            }
        }
    }

    fun observeServers(): Flow<List<ServerConnectionEntity>> = dao.observeServers()

    fun observeProfiles(serverId: Long): Flow<List<UserProfileEntity>> = dao.observeProfiles(serverId)

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeCatalog(serverId: Long): Flow<List<MediaItem>> = flow {
        val invalidationSeq = AtomicLong(0L)
        var lastLoadedSeq = -1L
        var lastMappedCount = 0
        var lastMappedAtMs = 0L
        var hasEmittedOnce = false
        combine(
            db.invalidationTracker.createFlow("media_items", emitInitialState = true)
                .conflate()
                .map { invalidationSeq.incrementAndGet() },
            _isBackgroundSyncing,
        ) { seq, syncing -> seq to syncing }
            .transformLatest { (seq, syncing) ->
                if (!syncing && hasEmittedOnce && seq == lastLoadedSeq) {
                    return@transformLatest
                }
                if (syncing && hasEmittedOnce) {
                    val count = runCatching {
                        withContext(Dispatchers.IO) { dao.getMediaCountForServer(serverId) }
                    }.getOrDefault(lastMappedCount)
                    if (count > 0) {
                        val nowMs = System.currentTimeMillis()
                        val delta = kotlin.math.abs(count - lastMappedCount)
                        val shouldEmitDuringSync = shouldEmitProgressiveCatalogUpdate(
                            previousCount = lastMappedCount,
                            newCount = count,
                            elapsedMs = nowMs - lastMappedAtMs,
                            delta = delta,
                        )
                        if (!shouldEmitDuringSync) {
                            return@transformLatest
                        }
                    }
                }
                val entities = try {
                    withContext(Dispatchers.IO) {
                        loadMediaForServerSafely(serverId)
                    }
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    return@transformLatest
                }
                val mapped = entities.map { it.toDomain() }
                lastLoadedSeq = seq
                lastMappedCount = entities.size
                lastMappedAtMs = System.currentTimeMillis()
                hasEmittedOnce = true
                emit(mapped)
            }
            .flowOn(Dispatchers.Default)
            .collect { emit(it) }
    }

    private suspend fun loadMediaForServerSafely(serverId: Long): List<MediaItemEntity> {
        val result = ArrayList<MediaItemEntity>(1024)
        var hasCursor = false
        var lastOrder = Int.MIN_VALUE
        var lastId = ""
        var currentPageSize = DEFAULT_MEDIA_PAGE_SIZE
        var totalVisited = 0

        while (true) {
            val page = try {
                if (!hasCursor) {
                    dao.getFirstMediaPageForServer(serverId, currentPageSize)
                } else {
                    dao.getMediaPageAfter(serverId, lastOrder, lastId, currentPageSize)
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (!isCursorWindowException(t)) throw t
                if (currentPageSize > 1) {
                    currentPageSize = nextSmallerCursorPageSize(currentPageSize)
                    continue
                }
                // Even a single row overflowed the 2MB CursorWindow: grab its ID and read truncated columns.
                val badId = runCatching {
                    dao.getMediaIdPageForServer(serverId, limit = 1, offset = totalVisited).firstOrNull()
                }.getOrNull() ?: break
                val badOrder = runCatching { dao.getMediaOrderById(badId) }.getOrNull()
                val recovered = runCatching { dao.getMediaByIdTruncated(badId) }.getOrNull()
                if (recovered != null) {
                    result.add(recovered)
                    hasCursor = true
                    lastOrder = recovered.serverOrder
                    lastId = recovered.id
                } else if (badOrder != null) {
                    hasCursor = true
                    lastOrder = badOrder
                    lastId = badId
                } else {
                    break
                }
                totalVisited++
                currentPageSize = DEFAULT_MEDIA_PAGE_SIZE
                continue
            }

            if (page.isEmpty()) break
            result.addAll(page)
            val tail = page.last()
            hasCursor = true
            lastOrder = tail.serverOrder
            lastId = tail.id
            totalVisited += page.size
            if (page.size < currentPageSize) break
        }
        return result
    }

    private suspend fun loadMediaIdsForServerSafely(serverId: Long): HashSet<String> {
        val ids = HashSet<String>()
        var lastId = ""
        val pageSize = 5_000
        while (true) {
            val page = if (lastId.isEmpty()) {
                dao.getMediaIdsPageAfter(serverId, "", pageSize)
            } else {
                dao.getMediaIdsPageAfter(serverId, lastId, pageSize)
            }
            if (page.isEmpty()) break
            ids.addAll(page)
            lastId = page.last()
            if (page.size < pageSize) break
        }
        return ids
    }

    suspend fun getMediaById(mediaId: String): MediaItem? = withContext(Dispatchers.IO) {
        try {
            dao.getMediaById(mediaId)?.toDomain()
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            if (!isCursorWindowException(t)) throw t
            runCatching { dao.getMediaByIdTruncated(mediaId)?.toDomain() }.getOrNull()
        }
    }

    fun observeEpisodes(serverId: Long, seriesId: String): Flow<List<EpisodeItem>> =
        dao.observeEpisodesForSeries(serverId, seriesId)
            .conflate()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    fun observeFavoriteIds(profileId: Long): Flow<Set<String>> =
        dao.observeFavoriteIds(profileId).map { it.toSet() }

    fun observeWatchlists(profileId: Long): Flow<List<WatchlistEntity>> = dao.observeWatchlists(profileId)

    fun observeWatchlistItems(profileId: Long): Flow<List<WatchlistItemEntity>> =
        dao.observeWatchlistItemsForProfile(profileId)

    fun observeWatchHistory(profileId: Long): Flow<List<WatchHistoryEntity>> =
        dao.observeWatchHistory(profileId)

    suspend fun getWatchedSeriesIds(episodeIds: List<String>): Set<String> = withContext(Dispatchers.IO) {
        if (episodeIds.isEmpty()) return@withContext emptySet()
        val result = HashSet<String>()
        episodeIds.chunked(500).forEach { chunk ->
            result.addAll(dao.getSeriesIdsForEpisodes(chunk))
        }
        result
    }

    fun observeDownloads(profileId: Long): Flow<List<OfflineDownloadEntity>> =
        dao.observeDownloads(profileId)

    fun observeNotifications(serverId: Long): Flow<List<ReleaseNotificationEntity>> =
        dao.observeNotifications(serverId)

    fun observeCategoryConfigs(profileId: Long): Flow<List<ProfileCategoryConfigEntity>> =
        dao.observeCategoryConfigs(profileId)

    suspend fun saveCategoryConfigs(
        profileId: Long,
        mediaType: MediaType,
        orderedCategories: List<Pair<String, Boolean>>,
    ) {
        val entities = orderedCategories.mapIndexed { index, (categoryName, isHidden) ->
            ProfileCategoryConfigEntity(
                profileId = profileId,
                mediaType = mediaType.name,
                categoryName = categoryName,
                sortOrder = index,
                isHidden = isHidden,
            )
        }
        dao.clearCategoryConfigs(profileId, mediaType.name)
        if (entities.isNotEmpty()) {
            dao.upsertCategoryConfigs(entities)
        }
    }

    suspend fun resetCategoryConfigs(profileId: Long, mediaType: MediaType) {
        dao.clearCategoryConfigs(profileId, mediaType.name)
    }

    suspend fun buildPairingBundle(serverId: Long): PlexoPairingBundle? = withContext(Dispatchers.IO) {
        val server = dao.getServerById(serverId) ?: return@withContext null
        val profiles = dao.getProfilesOnce(serverId)
        val syncedProfiles = profiles.map { p ->
            val favs = dao.getFavoriteIdsOnce(p.id)
            val watchlists = dao.getWatchlistsOnce(p.id).map { wl ->
                SyncedWatchlistDto(
                    name = wl.name,
                    mediaKeys = dao.getWatchlistMediaIdsOnce(wl.id),
                )
            }
            val catConfigs = dao.getCategoryConfigsOnce(p.id).map { cfg ->
                SyncedCategoryConfigDto(
                    mediaType = cfg.mediaType,
                    categoryName = cfg.categoryName,
                    sortOrder = cfg.sortOrder,
                    isHidden = cfg.isHidden,
                )
            }
            SyncedProfileDto(
                name = p.name,
                emoji = p.avatarEmoji,
                colorHex = p.avatarColorHex,
                isKidsMode = p.isKidsMode,
                defaultQuality = p.defaultQuality,
                defaultSubtitleLang = p.defaultSubtitleLang,
                defaultAudioLang = p.defaultAudioLang,
                picturePreset = p.picturePreset,
                defaultPlaybackSpeed = p.defaultPlaybackSpeed,
                favoriteMediaIds = favs,
                watchlists = watchlists,
                categoryConfigs = catConfigs,
                profileMode = CategoryOrderHelper.resolveProfileMode(p).name,
                customLiveCategoriesCsv = p.customLiveCategoriesCsv,
                customMovieCategoriesCsv = p.customMovieCategoriesCsv,
                customSeriesCategoriesCsv = p.customSeriesCategoriesCsv,
                customChannelIdsCsv = p.customChannelIdsCsv,
            )
        }
        val code = ((100_000..999_999).random()).toString()
        PlexoPairingBundle(
            pairingCode = code,
            authMethod = server.authMethod,
            serverName = server.name,
            serverToken = QrSyncManager.encodeServerToken(server.serverUrl),
            username = server.username,
            password = server.password,
            activationCode = server.activationCode,
            m3uUrl = server.m3uUrl,
            isDemo = server.isDemo,
            profiles = syncedProfiles,
        )
    }

    suspend fun importPairingBundle(bundle: PlexoPairingBundle, isArabic: Boolean): Result<Long> =
        withContext(Dispatchers.IO) {
            try {
                val decodedServerUrl = QrSyncManager.decodeServerToken(bundle.serverToken)
                val entity = ServerConnectionEntity(
                    name = bundle.serverName.ifBlank { "Plexo Linked" },
                    authMethod = bundle.authMethod,
                    serverUrl = decodedServerUrl,
                    username = bundle.username,
                    password = bundle.password,
                    activationCode = bundle.activationCode,
                    m3uUrl = bundle.m3uUrl,
                    isDemo = bundle.isDemo,
                    lastSyncedAt = System.currentTimeMillis(),
                )
                val serverId = dao.insertServer(entity)

                // Sync catalog from server or showcase
                val syncResult = syncServerCatalog(serverId, entity, null, isArabic)
                if (syncResult.isFailure) {
                    dao.deleteServer(serverId)
                    return@withContext Result.failure(syncResult.exceptionOrNull()!!)
                }

                // Import user profiles, favorites, watchlists, and category configs
                var firstProfileId: Long? = null
                bundle.profiles.forEach { sp ->
                    val mode = PlexoProfileMode.resolve(sp.profileMode, sp.isKidsMode)
                    val pid = dao.insertProfile(
                        UserProfileEntity(
                            serverId = serverId,
                            name = sp.name,
                            avatarColorHex = sp.colorHex,
                            avatarEmoji = sp.emoji,
                            isKidsMode = mode == PlexoProfileMode.KIDS || sp.isKidsMode,
                            defaultQuality = sp.defaultQuality,
                            defaultSubtitleLang = sp.defaultSubtitleLang,
                            defaultAudioLang = sp.defaultAudioLang,
                            picturePreset = sp.picturePreset,
                            defaultPlaybackSpeed = sp.defaultPlaybackSpeed,
                            profileMode = mode.name,
                            customLiveCategoriesCsv = sp.customLiveCategoriesCsv,
                            customMovieCategoriesCsv = sp.customMovieCategoriesCsv,
                            customSeriesCategoriesCsv = sp.customSeriesCategoriesCsv,
                            customChannelIdsCsv = sp.customChannelIdsCsv,
                        )
                    )
                    if (firstProfileId == null) firstProfileId = pid

                    sp.favoriteMediaIds.forEach { mediaId ->
                        dao.insertFavorite(FavoriteEntity(pid, mediaId))
                    }
                    sp.watchlists.forEach { wl ->
                        val wid = dao.insertWatchlist(WatchlistEntity(profileId = pid, name = wl.name))
                        wl.mediaKeys.forEach { mId ->
                            dao.insertWatchlistItem(WatchlistItemEntity(wid, mId))
                        }
                    }
                    val cfgs = sp.categoryConfigs.map { cfg ->
                        ProfileCategoryConfigEntity(
                            profileId = pid,
                            mediaType = cfg.mediaType,
                            categoryName = cfg.categoryName,
                            sortOrder = cfg.sortOrder,
                            isHidden = cfg.isHidden,
                        )
                    }
                    if (cfgs.isNotEmpty()) {
                        dao.upsertCategoryConfigs(cfgs)
                    }
                }

                ensureServerPresetProfiles(serverId, bundle.username, isArabic)
                if (firstProfileId == null) {
                    firstProfileId = dao.getProfilesOnce(serverId).firstOrNull()?.id
                }

                prefs.setActiveServer(serverId)
                firstProfileId?.let { prefs.setActiveProfile(it) }
                Result.success(serverId)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun connectWithCredentials(
        method: AuthMethod,
        serverName: String,
        serverUrl: String,
        username: String,
        password: String,
        activationCode: String,
        m3uUrl: String,
        localM3uUri: Uri?,
        isArabic: Boolean,
    ): Result<Long> = withContext(Dispatchers.IO) {
        try {
            val isDemo = (method == AuthMethod.ACTIVATION_CODE_12 &&
                activationCode.filter { it.isDigit() } == OpenDemoCatalog.DEMO_ACTIVATION_CODE)

            if (method == AuthMethod.USERNAME_PASSWORD && (username.isBlank() || password.isBlank())) {
                return@withContext Result.failure(
                    IllegalArgumentException(
                        if (isArabic) "يرجى إدخال اسم المستخدم وكلمة المرور"
                        else "Please enter your username and password"
                    )
                )
            }

            if (method == AuthMethod.ACTIVATION_CODE_12) {
                val digits = activationCode.filter { it.isDigit() }
                if (digits.length != 12) {
                    return@withContext Result.failure(
                        IllegalArgumentException(
                            if (isArabic) "يجب أن يتكون الكود من 12 رقماً بالضبط"
                            else "Activation code must be exactly 12 digits"
                        )
                    )
                }
            }

            val normalizedM3uUrl = XtreamClient.normalizeM3uUrl(m3uUrl)
            if (method == AuthMethod.M3U_PLAYLIST && localM3uUri == null && normalizedM3uUrl.isBlank()) {
                return@withContext Result.failure(
                    IllegalArgumentException(
                        if (isArabic) "يرجى إدخال رابط M3U أو اختيار ملف M3U من جهازك"
                        else "Please enter an M3U URL or choose a local M3U file"
                    )
                )
            }

            val xtreamFromUrl = when {
                method == AuthMethod.M3U_PLAYLIST && normalizedM3uUrl.isNotBlank() ->
                    XtreamClient.parseXtreamFromM3uUrl(normalizedM3uUrl)
                method == AuthMethod.XTREAM_SERVER ->
                    XtreamClient.parseXtreamFromM3uUrl(serverUrl)
                else -> null
            }

            var effectiveUsername = username.trim().ifBlank { xtreamFromUrl?.second.orEmpty() }
            var effectivePassword = password.trim().ifBlank { xtreamFromUrl?.third.orEmpty() }
            val resolvedHiddenUrl = when {
                isDemo -> ""
                method == AuthMethod.USERNAME_PASSWORD -> {
                    xtreamClient.resolveHiddenServerUrl(effectiveUsername, effectivePassword, isArabic).getOrElse { err ->
                        return@withContext Result.failure(err)
                    }
                }
                method == AuthMethod.ACTIVATION_CODE_12 -> {
                    val codeDigits = activationCode.filter { it.isDigit() }
                    val pair = xtreamClient.resolveActivationCodeAccount(codeDigits, isArabic).getOrElse { err ->
                        return@withContext Result.failure(err)
                    }
                    effectiveUsername = pair.first
                    effectivePassword = pair.second
                    XtreamClient.ACTIVATION_CODE_SERVER
                }
                method == AuthMethod.M3U_PLAYLIST -> xtreamFromUrl?.first.orEmpty()
                else -> (xtreamFromUrl?.first ?: serverUrl.trim())
            }

            val resolvedName = serverName.trim().ifBlank {
                when (method) {
                    AuthMethod.ACTIVATION_CODE_12 -> "Plexo Code #${activationCode.filter { it.isDigit() }.takeLast(4)}"
                    AuthMethod.M3U_PLAYLIST -> {
                        val hostLabel = normalizedM3uUrl
                            .removePrefix("http://")
                            .removePrefix("https://")
                            .substringBefore("/")
                            .substringBefore(":")
                            .trim()
                        if (hostLabel.isNotBlank()) "M3U • $hostLabel" else "M3U Playlist"
                    }
                    AuthMethod.USERNAME_PASSWORD -> {
                        if (isArabic) "حساب $effectiveUsername" else "Account ($effectiveUsername)"
                    }
                    AuthMethod.XTREAM_SERVER -> resolvedHiddenUrl.removePrefix("http://").removePrefix("https://").substringBefore("/")
                }
            }

            val digitsOnlyCode = activationCode.filter { it.isDigit() }
            val existingServer = if (!isDemo) {
                findMatchingServer(
                    method = method,
                    serverUrl = resolvedHiddenUrl,
                    username = effectiveUsername,
                    m3uUrl = normalizedM3uUrl,
                    activationCode = digitsOnlyCode,
                )
            } else null

            if (existingServer != null && localM3uUri == null) {
                val cachedCount = dao.getMediaCountForServer(existingServer.id)
                val updatedExisting = existingServer.copy(
                    name = resolvedName.ifBlank { existingServer.name },
                    password = effectivePassword.ifBlank { existingServer.password },
                    serverUrl = resolvedHiddenUrl.ifBlank { existingServer.serverUrl },
                    m3uUrl = normalizedM3uUrl.ifBlank { existingServer.m3uUrl },
                    lastSyncedAt = if (cachedCount > 0) existingServer.lastSyncedAt else System.currentTimeMillis(),
                )
                dao.updateServer(updatedExisting)
                activateSavedServer(
                    serverId = existingServer.id,
                    isArabic = isArabic,
                    reloadFromServer = cachedCount == 0,
                ).getOrThrow()
                return@withContext Result.success(existingServer.id)
            }

            val entity = ServerConnectionEntity(
                name = if (isDemo) "Plexo Open Showcase" else resolvedName,
                authMethod = method.name,
                serverUrl = resolvedHiddenUrl,
                username = effectiveUsername,
                password = effectivePassword,
                activationCode = digitsOnlyCode,
                m3uUrl = normalizedM3uUrl,
                isDemo = isDemo,
                lastSyncedAt = System.currentTimeMillis(),
            )

            val serverId = dao.insertServer(entity)
            ensureServerPresetProfiles(serverId, effectiveUsername, isArabic)
            val savedEntity = entity.copy(id = serverId)

            val shouldProgressiveSync = !isDemo && (method != AuthMethod.M3U_PLAYLIST || localM3uUri == null)
            if (shouldProgressiveSync) {
                val firstBatchDeferred = CompletableDeferred<Unit>()
                val gotAnyBatch = AtomicBoolean(false)
                val syncDeferred = repositoryScope.async {
                    try {
                        syncServerCatalog(
                            serverId = serverId,
                            server = savedEntity,
                            localM3uUri = localM3uUri,
                            isArabic = isArabic,
                            isFreshConnection = true,
                            onFastBatchReady = {
                                gotAnyBatch.set(true)
                                firstBatchDeferred.complete(Unit)
                            },
                        )
                    } finally {
                        if (!firstBatchDeferred.isCompleted) {
                            firstBatchDeferred.complete(Unit)
                        }
                    }
                }

                firstBatchDeferred.await()
                if (!gotAnyBatch.get()) {
                    val finalRes = syncDeferred.await()
                    if (finalRes.isFailure) {
                        deleteSavedServer(serverId)
                        return@withContext Result.failure(finalRes.exceptionOrNull()!!)
                    }
                }
            } else {
                val syncResult = syncServerCatalog(serverId, savedEntity, localM3uUri, isArabic)
                if (syncResult.isFailure) {
                    deleteSavedServer(serverId)
                    return@withContext Result.failure(syncResult.exceptionOrNull()!!)
                }
            }

            prefs.setActiveServer(serverId)
            val profiles = dao.getProfilesOnce(serverId)
            if (profiles.isNotEmpty()) {
                prefs.setActiveProfile(profiles.first().id)
            }
            Result.success(serverId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun connectOpenDemo(isArabic: Boolean): Result<Long> {
        return connectWithCredentials(
            method = AuthMethod.ACTIVATION_CODE_12,
            serverName = "Plexo Open Cinema",
            serverUrl = "",
            username = "Member",
            password = "",
            activationCode = OpenDemoCatalog.DEMO_ACTIVATION_CODE,
            m3uUrl = "",
            localM3uUri = null,
            isArabic = isArabic,
        )
    }

    suspend fun activateSavedServer(
        serverId: Long,
        isArabic: Boolean = true,
        reloadFromServer: Boolean = true,
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val srv = dao.getServerById(serverId)
                ?: return@withContext Result.failure(
                    IllegalStateException(if (isArabic) "السيرفر غير موجود" else "Saved server not found")
                )
            ensureServerPresetProfiles(serverId, srv.username, isArabic)
            prefs.setActiveServer(serverId)
            val profiles = dao.getProfilesOnce(serverId)
            if (profiles.isNotEmpty()) {
                prefs.setActiveProfile(profiles.first().id)
            }

            val cachedCount = dao.getMediaCountForServer(serverId)
            val hasCachedMedia = cachedCount > 0
            if (!reloadFromServer || hasCachedMedia) {
                return@withContext Result.success(cachedCount)
            }

            if (srv.isDemo) {
                return@withContext syncServerCatalog(serverId, srv, null, isArabic)
            }

            val firstBatchDeferred = CompletableDeferred<Unit>()
            val gotAnyBatch = AtomicBoolean(false)
            val syncDeferred = repositoryScope.async {
                try {
                    syncServerCatalog(
                        serverId = serverId,
                        server = srv,
                        localM3uUri = null,
                        isArabic = isArabic,
                        isFreshConnection = false,
                        onFastBatchReady = {
                            gotAnyBatch.set(true)
                            firstBatchDeferred.complete(Unit)
                        },
                    )
                } finally {
                    if (!firstBatchDeferred.isCompleted) {
                        firstBatchDeferred.complete(Unit)
                    }
                }
            }

            firstBatchDeferred.await()
            if (!gotAnyBatch.get()) {
                val finalRes = syncDeferred.await()
                if (finalRes.isFailure) {
                    return@withContext Result.failure(finalRes.exceptionOrNull()!!)
                }
                return@withContext finalRes
            }
            Result.success(dao.getMediaCountForServer(serverId))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun findMatchingServer(
        method: AuthMethod,
        serverUrl: String,
        username: String,
        m3uUrl: String,
        activationCode: String,
    ): ServerConnectionEntity? = withContext(Dispatchers.IO) {
        val cleanUrl = serverUrl.trim().trimEnd('/').lowercase()
        val cleanUser = username.trim().lowercase()
        val cleanM3u = m3uUrl.trim().lowercase()
        val cleanCode = activationCode.filter { it.isDigit() }
        dao.observeServers().first().firstOrNull { srv ->
            srv.authMethod == method.name && when (method) {
                AuthMethod.M3U_PLAYLIST -> cleanM3u.isNotBlank() && srv.m3uUrl.trim().lowercase() == cleanM3u
                AuthMethod.ACTIVATION_CODE_12 -> cleanCode.isNotBlank() && srv.activationCode == cleanCode
                AuthMethod.USERNAME_PASSWORD -> cleanUser.isNotBlank() && srv.username.trim().lowercase() == cleanUser
                AuthMethod.XTREAM_SERVER -> cleanUser.isNotBlank() &&
                    srv.username.trim().lowercase() == cleanUser &&
                    srv.serverUrl.trim().trimEnd('/').lowercase() == cleanUrl
            }
        }
    }

    /**
     * Persists all provisioned servers returned by the Control Panel into `server_connections`
     * without blocking on remote catalog downloads for every server. Existing matching servers
     * are updated in place while preserving cached catalogs, profiles, and favorites.
     */
    suspend fun upsertControlPanelServers(
        servers: List<com.example.data.sync.ControlPanelServerEntry>,
        isArabic: Boolean,
    ): List<Long> = withContext(Dispatchers.IO) {
        val uniqueEntries = com.example.data.sync.ControlPanelService.dedupeProvisionedServers(servers)
        if (uniqueEntries.isEmpty()) return@withContext emptyList()

        val existingList = dao.observeServers().first().toMutableList()
        val nowBase = System.currentTimeMillis()
        val savedIds = ArrayList<Long>(uniqueEntries.size)

        uniqueEntries.forEachIndexed { idx, entry ->
            val rawMethodName = entry.resolvedAuthMethodName()
            val method = AuthMethod.entries.firstOrNull {
                it.name.equals(rawMethodName, ignoreCase = true)
            } ?: AuthMethod.USERNAME_PASSWORD

            val rawM3u = if (method == AuthMethod.M3U_PLAYLIST) {
                entry.m3uUrl.ifBlank { entry.serverUrl }
            } else {
                entry.m3uUrl
            }
            val normalizedM3uUrl = XtreamClient.normalizeM3uUrl(rawM3u)
            val parsedXtream = when {
                method == AuthMethod.M3U_PLAYLIST && normalizedM3uUrl.isNotBlank() ->
                    XtreamClient.parseXtreamFromM3uUrl(normalizedM3uUrl)
                method == AuthMethod.XTREAM_SERVER && entry.serverUrl.isNotBlank() ->
                    XtreamClient.parseXtreamFromM3uUrl(entry.serverUrl)
                else -> null
            }

            val resolvedUrl = when (method) {
                AuthMethod.M3U_PLAYLIST -> parsedXtream?.first.orEmpty()
                AuthMethod.XTREAM_SERVER -> (parsedXtream?.first ?: entry.serverUrl.trim()).trimEnd('/')
                AuthMethod.ACTIVATION_CODE_12 -> XtreamClient.ACTIVATION_CODE_SERVER
                AuthMethod.USERNAME_PASSWORD -> entry.serverUrl.trim().trimEnd('/')
            }
            val effectiveUser = entry.username.trim().ifBlank { parsedXtream?.second.orEmpty() }
            val effectivePass = entry.password.trim().ifBlank { parsedXtream?.third.orEmpty() }
            val digitsCode = entry.activationCode.filter { it.isDigit() }
            val finalMethod = if (method == AuthMethod.USERNAME_PASSWORD && resolvedUrl.isNotBlank()) {
                AuthMethod.XTREAM_SERVER
            } else {
                method
            }

            val resolvedName = entry.name.trim().ifBlank {
                when (finalMethod) {
                    AuthMethod.ACTIVATION_CODE_12 -> "Plexo Code #${digitsCode.takeLast(4)}"
                    AuthMethod.M3U_PLAYLIST -> {
                        val hostLabel = normalizedM3uUrl
                            .removePrefix("http://")
                            .removePrefix("https://")
                            .substringBefore("/")
                            .substringBefore(":")
                            .trim()
                        if (hostLabel.isNotBlank()) "M3U • $hostLabel" else "M3U Playlist"
                    }
                    AuthMethod.USERNAME_PASSWORD -> {
                        if (isArabic) "حساب $effectiveUser" else "Account ($effectiveUser)"
                    }
                    AuthMethod.XTREAM_SERVER -> resolvedUrl
                        .removePrefix("http://")
                        .removePrefix("https://")
                        .substringBefore("/")
                        .ifBlank { if (isArabic) "سيرفر" else "Server" }
                }
            }

            val cleanUrlKey = resolvedUrl.trim().trimEnd('/').lowercase()
            val cleanUserKey = effectiveUser.trim().lowercase()
            val cleanM3uKey = normalizedM3uUrl.trim().lowercase()

            val existing = existingList.firstOrNull { srv ->
                val srvUrl = srv.serverUrl.trim().trimEnd('/').lowercase()
                val srvUser = srv.username.trim().lowercase()
                val srvM3u = srv.m3uUrl.trim().lowercase()
                when (finalMethod) {
                    AuthMethod.M3U_PLAYLIST ->
                        (cleanM3uKey.isNotBlank() && srvM3u == cleanM3uKey) ||
                            (cleanUrlKey.isNotBlank() && cleanUserKey.isNotBlank() && srvUrl == cleanUrlKey && srvUser == cleanUserKey)
                    AuthMethod.ACTIVATION_CODE_12 ->
                        digitsCode.isNotBlank() && srv.activationCode == digitsCode
                    AuthMethod.XTREAM_SERVER ->
                        cleanUserKey.isNotBlank() && srvUser == cleanUserKey &&
                            cleanUrlKey.isNotBlank() && srvUrl == cleanUrlKey
                    AuthMethod.USERNAME_PASSWORD ->
                        cleanUserKey.isNotBlank() && srvUser == cleanUserKey &&
                            (srv.authMethod == AuthMethod.USERNAME_PASSWORD.name || (cleanUrlKey.isNotBlank() && srvUrl == cleanUrlKey))
                }
            }

            val serverId = if (existing != null) {
                val updated = existing.copy(
                    name = resolvedName.ifBlank { existing.name },
                    authMethod = finalMethod.name,
                    serverUrl = resolvedUrl.ifBlank { existing.serverUrl },
                    username = effectiveUser.ifBlank { existing.username },
                    password = effectivePass.ifBlank { existing.password },
                    activationCode = digitsCode.ifBlank { existing.activationCode },
                    m3uUrl = normalizedM3uUrl.ifBlank { existing.m3uUrl },
                )
                if (updated != existing) {
                    dao.updateServer(updated)
                    val pos = existingList.indexOfFirst { it.id == existing.id }
                    if (pos >= 0) existingList[pos] = updated
                }
                existing.id
            } else {
                // Keep default server at the top of ORDER BY lastSyncedAt DESC
                val orderBoost = if (entry.isDefault) 1_000L else (uniqueEntries.size - idx).toLong()
                val entity = ServerConnectionEntity(
                    name = resolvedName,
                    authMethod = finalMethod.name,
                    serverUrl = resolvedUrl,
                    username = effectiveUser,
                    password = effectivePass,
                    activationCode = digitsCode,
                    m3uUrl = normalizedM3uUrl,
                    isDemo = false,
                    lastSyncedAt = nowBase + orderBoost,
                )
                val insertedId = dao.insertServer(entity)
                ensureServerPresetProfiles(insertedId, effectiveUser, isArabic)
                existingList.add(entity.copy(id = insertedId))
                insertedId
            }
            savedIds.add(serverId)
        }
        savedIds
    }

    suspend fun syncServerCatalog(
        serverId: Long,
        server: ServerConnectionEntity,
        localM3uUri: Uri? = null,
        isArabic: Boolean = true,
        isFreshConnection: Boolean = false,
        onFastBatchReady: (() -> Unit)? = null,
    ): Result<Int> = withContext(Dispatchers.IO) {
        activeSyncCount.incrementAndGet()
        _isBackgroundSyncing.value = true
        try {
            if (server.isDemo) {
                val items = OpenDemoCatalog.buildMediaItems(serverId)
                val eps = OpenDemoCatalog.buildEpisodes(serverId)
                dao.clearEpisodesForServer(serverId)
                dao.replaceServerMedia(serverId, items)
                dao.insertEpisodes(eps)
                dao.insertNotifications(
                    listOf(
                        ReleaseNotificationEntity(
                            serverId = serverId,
                            title = if (isArabic) "حلقة جديدة متوفرة الآن" else "New Episode Available",
                            body = if (isArabic) "تمت إضافة الموسم الثاني من عالم الكون المفتوح بدقة 4K" else "Cosmos Chronicles Season 2 added in 4K UHD",
                            mediaId = "demo_series_cosmos_$serverId",
                        ),
                        ReleaseNotificationEntity(
                            serverId = serverId,
                            title = if (isArabic) "نسخة 4K متعددة اللغات" else "New 4K Multi-Audio Release",
                            body = if (isArabic) "فيلم X-Men متاح الآن بثلاث نسخ مختلفة الجودات" else "X-Men: Days of Future Past now available in 3 server qualities",
                            mediaId = "demo_xmen_4k_$serverId",
                        ),
                    )
                )
                onFastBatchReady?.invoke()
                return@withContext Result.success(items.size)
            }

            val previousIds: Set<String> = if (isFreshConnection) {
                emptySet()
            } else {
                loadMediaIdsForServerSafely(serverId)
            }
            val hasExistingCache = previousIds.isNotEmpty()
            val syncedIds = if (hasExistingCache) {
                ConcurrentHashMap.newKeySet<String>(previousIds.size + 128)
            } else {
                ConcurrentHashMap.newKeySet<String>(64)
            }
            val newSampleItems = Collections.synchronizedList(ArrayList<MediaItemEntity>(12))
            val newAddedCounter = AtomicInteger(0)
            val signaledFast = AtomicBoolean(false)
            if (hasExistingCache && signaledFast.compareAndSet(false, true)) {
                onFastBatchReady?.invoke()
            }
            val liveCounter = AtomicInteger(0)
            val moviesCounter = AtomicInteger(0)
            val seriesCounter = AtomicInteger(0)
            val maxLiveProgress = AtomicInteger(0)
            val maxMoviesProgress = AtomicInteger(0)
            val maxSeriesProgress = AtomicInteger(0)
            val lastProgressEmitMs = AtomicLong(0L)
            _serverSyncProgress.value = ServerSyncProgress(
                isSyncing = true,
                syncedCount = 0,
                stageLabelAr = "جاري الاتصال بالسيرفر...",
                stageLabelEn = "Connecting to server...",
                percent = 6,
            )
            val updateMaxAtomic: (AtomicInteger, Int) -> Int = { target, value ->
                var cur = target.get()
                while (value > cur && !target.compareAndSet(cur, value)) {
                    cur = target.get()
                }
                maxOf(cur, value)
            }
            val emitSyncProgress: (MediaType, Int, Int, Int) -> Unit = { _, lRaw, mRaw, sRaw ->
                val l = updateMaxAtomic(maxLiveProgress, lRaw)
                val m = updateMaxAtomic(maxMoviesProgress, mRaw)
                val s = updateMaxAtomic(maxSeriesProgress, sRaw)
                val totalNow = l + m + s
                val livePct = (l / 320f).coerceAtMost(30f)
                val seriesPct = (s / 220f).coerceAtMost(30f)
                val moviesPct = (m / 500f).coerceAtMost(32f)
                val pct = (6f + livePct + seriesPct + moviesPct).toInt().coerceIn(6, 98)
                _serverSyncProgress.value = ServerSyncProgress(
                    isSyncing = true,
                    syncedCount = totalNow,
                    liveCount = l,
                    moviesCount = m,
                    seriesCount = s,
                    stageLabelAr = "جاري جلب القنوات والمسلسلات والأفلام...",
                    stageLabelEn = "Syncing Live TV, Series & Movies...",
                    percent = pct,
                )
            }
            val progressiveBatchHandler: suspend (MediaType, List<MediaItemEntity>) -> Unit = { batchType, batch ->
                if (batch.isNotEmpty()) {
                    if (hasExistingCache) {
                        val batchIds = ArrayList<String>(batch.size)
                        val newOnly = ArrayList<MediaItemEntity>(64)
                        for (item in batch) {
                            batchIds.add(item.id)
                            if (item.id !in previousIds) {
                                newOnly.add(item)
                            }
                        }
                        syncedIds.addAll(batchIds)
                        if (newOnly.isNotEmpty()) {
                            dao.appendNewMediaItemsChunked(newOnly)
                            newAddedCounter.addAndGet(newOnly.size)
                            synchronized(newSampleItems) {
                                for (it in newOnly) {
                                    if (it.type != MediaType.LIVE.name && newSampleItems.size < 8) {
                                        newSampleItems.add(it)
                                    }
                                }
                            }
                        }
                    } else {
                        dao.appendMediaItemsChunked(batch)
                    }
                    if (batch.firstOrNull()?.type != batch.lastOrNull()?.type ||
                        batch.any { it.type != batchType.name }
                    ) {
                        var lAdd = 0
                        var mAdd = 0
                        var sAdd = 0
                        for (item in batch) {
                            when (item.type) {
                                MediaType.MOVIE.name -> mAdd++
                                MediaType.SERIES.name -> sAdd++
                                else -> lAdd++
                            }
                        }
                        val l = if (lAdd > 0) liveCounter.addAndGet(lAdd) else liveCounter.get()
                        val m = if (mAdd > 0) moviesCounter.addAndGet(mAdd) else moviesCounter.get()
                        val s = if (sAdd > 0) seriesCounter.addAndGet(sAdd) else seriesCounter.get()
                        val nowMs = System.currentTimeMillis()
                        val prevEmit = lastProgressEmitMs.get()
                        if (prevEmit == 0L || nowMs - prevEmit >= 120L) {
                            lastProgressEmitMs.set(nowMs)
                            emitSyncProgress(batchType, l, m, s)
                        }
                    } else {
                        val l = if (batchType == MediaType.LIVE) liveCounter.addAndGet(batch.size) else liveCounter.get()
                        val m = if (batchType == MediaType.MOVIE) moviesCounter.addAndGet(batch.size) else moviesCounter.get()
                        val s = if (batchType == MediaType.SERIES) seriesCounter.addAndGet(batch.size) else seriesCounter.get()
                        val nowMs = System.currentTimeMillis()
                        val prevEmit = lastProgressEmitMs.get()
                        if (prevEmit == 0L || nowMs - prevEmit >= 120L) {
                            lastProgressEmitMs.set(nowMs)
                            emitSyncProgress(batchType, l, m, s)
                        }
                    }
                    if (!hasExistingCache && signaledFast.compareAndSet(false, true)) {
                        onFastBatchReady?.invoke()
                    }
                }
            }

            val method = AuthMethod.entries.firstOrNull { it.name == server.authMethod } ?: AuthMethod.XTREAM_SERVER
            if (method == AuthMethod.M3U_PLAYLIST) {
                var parsedTotal = 0
                val clearedOldEpisodes = java.util.concurrent.atomic.AtomicBoolean(false)
                val flushEpisodeBatch: (List<com.example.data.local.EpisodeEntity>) -> Unit = { epChunk ->
                    if (epChunk.isNotEmpty()) {
                        runBlocking(Dispatchers.IO) {
                            if (clearedOldEpisodes.compareAndSet(false, true)) {
                                dao.clearEpisodesForServer(serverId)
                            }
                            epChunk.chunked(500).forEach { part ->
                                dao.insertEpisodes(part)
                            }
                        }
                    }
                }

                if (localM3uUri != null) {
                    val input = context.contentResolver.openInputStream(localM3uUri)
                        ?: throw IllegalStateException(
                            if (isArabic) "تعذر قراءة ملف M3U المحدد" else "Cannot read selected M3U file"
                        )
                    val channel = Channel<List<MediaItemEntity>>(capacity = 16)
                    val res = coroutineScope {
                        val collector = launch(Dispatchers.IO) {
                            for (batch in channel) {
                                progressiveBatchHandler(MediaType.LIVE, batch)
                            }
                        }
                        val parseOut = input.bufferedReader().use { reader ->
                            M3uParser.parseStream(
                                reader = reader,
                                serverId = serverId,
                                onEpisodeBatchReady = flushEpisodeBatch,
                            ) { batch ->
                                if (!channel.trySend(batch).isSuccess) {
                                    runBlocking { channel.send(batch) }
                                }
                            }
                        }
                        channel.close()
                        collector.join()
                        parseOut
                    }
                    parsedTotal = res.totalCount
                } else {
                    val normalizedM3u = XtreamClient.normalizeM3uUrl(server.m3uUrl)
                    if (normalizedM3u.isBlank()) {
                        throw IllegalArgumentException(
                            if (isArabic) "يرجى إدخال رابط M3U صالح" else "M3U URL is required"
                        )
                    }
                    // For Xtream-style get.php?username=...&password=... URLs, prefer the fast,
                    // chunked player_api.php catalog first to avoid downloading massive 100MB+ files.
                    val xtreamPair = XtreamClient.parseXtreamFromM3uUrl(normalizedM3u)
                    if (xtreamPair != null) {
                        val apiCatalog = xtreamClient.fetchXtreamCatalog(
                            serverId = serverId,
                            rawServerUrl = xtreamPair.first,
                            username = xtreamPair.second,
                            password = xtreamPair.third,
                            hasExistingCache = hasExistingCache,
                            isArabic = isArabic,
                            onProgress = emitSyncProgress,
                            onBatchReady = progressiveBatchHandler,
                        )
                        if (apiCatalog.isSuccess && apiCatalog.getOrThrow().totalSyncedCount > 0) {
                            val cat = apiCatalog.getOrThrow()
                            val workingBase = cat.resolvedBaseUrl.ifBlank { xtreamPair.first }
                            val syncTs = System.currentTimeMillis()
                            dao.updateServer(
                                server.copy(
                                    id = serverId,
                                    serverUrl = workingBase,
                                    username = xtreamPair.second,
                                    password = xtreamPair.third,
                                    expDateMs = cat.expDateMs,
                                    accountStatus = cat.accountStatus,
                                    lastSyncedAt = syncTs,
                                )
                            )
                            if (hasExistingCache && syncedIds.size >= (previousIds.size / 2)) {
                                val staleIds = previousIds.filter { it !in syncedIds }
                                if (staleIds.isNotEmpty()) {
                                    dao.deleteMediaItemsByIdsChunked(serverId, staleIds)
                                }
                            }
                            prefs.setLastAutoSyncMs(syncTs)
                            if (hasExistingCache && newSampleItems.isNotEmpty()) {
                                emitNewAdditionNotifications(serverId, previousIds, newSampleItems.toList(), isArabic)
                            }
                            _serverSyncProgress.value = ServerSyncProgress(
                                isSyncing = false,
                                syncedCount = cat.totalSyncedCount,
                                liveCount = maxLiveProgress.get(),
                                moviesCount = maxMoviesProgress.get(),
                                seriesCount = maxSeriesProgress.get(),
                                stageLabelAr = "اكتمل التحديث",
                                stageLabelEn = "Sync complete",
                                percent = 100,
                            )
                            onFastBatchReady?.invoke()
                            return@withContext Result.success(cat.totalSyncedCount)
                        }
                        val apiErrMsg = apiCatalog.exceptionOrNull()?.message.orEmpty()
                        if (apiErrMsg.contains("inactive account", ignoreCase = true) ||
                            apiErrMsg.contains("غير نشط", ignoreCase = true)
                        ) {
                            throw apiCatalog.exceptionOrNull()!!
                        }
                    }

                    val streamResult = xtreamClient.streamM3uPlaylist(normalizedM3u, isArabic) { reader ->
                        val channel = Channel<List<MediaItemEntity>>(capacity = 16)
                        val res = coroutineScope {
                            val collector = launch(Dispatchers.IO) {
                                for (batch in channel) {
                                    progressiveBatchHandler(MediaType.LIVE, batch)
                                }
                            }
                            val parseOut = M3uParser.parseStream(
                                reader = reader,
                                serverId = serverId,
                                onEpisodeBatchReady = flushEpisodeBatch,
                            ) { batch ->
                                if (!channel.trySend(batch).isSuccess) {
                                    runBlocking { channel.send(batch) }
                                }
                            }
                            channel.close()
                            collector.join()
                            parseOut
                        }
                        parsedTotal = res.totalCount
                    }

                    if (streamResult.isFailure || parsedTotal == 0) {
                        streamResult.exceptionOrNull()?.let { throw it }
                    }
                }

                if (parsedTotal == 0) {
                    throw IllegalStateException(
                        if (isArabic) "لم يتم العثور على قنوات أو أفلام صالحة في قائمة M3U."
                        else "No valid streams found in M3U playlist."
                    )
                }

                if (hasExistingCache && syncedIds.size >= (previousIds.size / 2)) {
                    val staleIds = previousIds.filter { it !in syncedIds }
                    if (staleIds.isNotEmpty()) {
                        dao.deleteMediaItemsByIdsChunked(serverId, staleIds)
                    }
                }
                val syncTs = System.currentTimeMillis()
                dao.updateServer(server.copy(id = serverId, lastSyncedAt = syncTs))
                prefs.setLastAutoSyncMs(syncTs)
                _serverSyncProgress.value = ServerSyncProgress(
                    isSyncing = false,
                    syncedCount = parsedTotal,
                    liveCount = maxLiveProgress.get(),
                    moviesCount = maxMoviesProgress.get(),
                    seriesCount = maxSeriesProgress.get(),
                    stageLabelAr = "اكتمل التحديث",
                    stageLabelEn = "Sync complete",
                    percent = 100,
                )
                onFastBatchReady?.invoke()
                return@withContext Result.success(parsedTotal)
            }

            if (method == AuthMethod.USERNAME_PASSWORD) {
                if (server.username.isBlank() || server.password.isBlank()) {
                    throw IllegalArgumentException(
                        if (isArabic) "يرجى إدخال اسم المستخدم وكلمة المرور"
                        else "Username and password are required"
                    )
                }
                var activeUrl = server.serverUrl.trim()
                if (activeUrl.isBlank()) {
                    activeUrl = xtreamClient.resolveHiddenServerUrl(server.username, server.password, isArabic).getOrThrow()
                    dao.updateServer(server.copy(id = serverId, serverUrl = activeUrl, lastSyncedAt = System.currentTimeMillis()))
                }
                var catalogResult = xtreamClient.fetchXtreamCatalog(
                    serverId = serverId,
                    rawServerUrl = activeUrl,
                    username = server.username,
                    password = server.password,
                    hasExistingCache = hasExistingCache,
                    onProgress = emitSyncProgress,
                    onBatchReady = progressiveBatchHandler,
                )
                if (catalogResult.isFailure) {
                    val reResolved = xtreamClient.resolveHiddenServerUrl(server.username, server.password, isArabic)
                    if (reResolved.isSuccess) {
                        val updatedUrl = reResolved.getOrThrow()
                        activeUrl = updatedUrl
                        dao.updateServer(server.copy(id = serverId, serverUrl = updatedUrl, lastSyncedAt = System.currentTimeMillis()))
                        catalogResult = xtreamClient.fetchXtreamCatalog(
                            serverId = serverId,
                            rawServerUrl = updatedUrl,
                            username = server.username,
                            password = server.password,
                            hasExistingCache = hasExistingCache,
                            onProgress = emitSyncProgress,
                            onBatchReady = progressiveBatchHandler,
                        )
                    }
                }
                val catalog = catalogResult.getOrElse {
                    throw IllegalStateException(
                        if (isArabic) "تعذر مزامنة المكتبة. تحقق من بيانات الحساب أو الاتصال."
                        else "Unable to sync catalog. Please verify your credentials or connection."
                    )
                }
                val syncTs = System.currentTimeMillis()
                dao.updateServer(
                    server.copy(
                        id = serverId,
                        serverUrl = activeUrl,
                        expDateMs = catalog.expDateMs,
                        accountStatus = catalog.accountStatus,
                        lastSyncedAt = syncTs,
                    )
                )
                if (hasExistingCache && syncedIds.size >= (previousIds.size / 2)) {
                    val staleIds = previousIds.filter { it !in syncedIds }
                    if (staleIds.isNotEmpty()) {
                        dao.deleteMediaItemsByIdsChunked(serverId, staleIds)
                    }
                }
                prefs.setLastAutoSyncMs(syncTs)
                if (hasExistingCache && newSampleItems.isNotEmpty()) {
                    emitNewAdditionNotifications(serverId, previousIds, newSampleItems.toList(), isArabic)
                }
                _serverSyncProgress.value = ServerSyncProgress(
                    isSyncing = false,
                    syncedCount = catalog.totalSyncedCount,
                    liveCount = maxLiveProgress.get(),
                    moviesCount = maxMoviesProgress.get(),
                    seriesCount = maxSeriesProgress.get(),
                    stageLabelAr = "اكتمل التحديث",
                    stageLabelEn = "Sync complete",
                    percent = 100,
                )
                onFastBatchReady?.invoke()
                return@withContext Result.success(catalog.totalSyncedCount)
            }

            val targetUrl = if (method == AuthMethod.ACTIVATION_CODE_12 && server.serverUrl.isBlank()) {
                XtreamClient.ACTIVATION_CODE_SERVER
            } else {
                server.serverUrl
            }
            if (targetUrl.isBlank() || server.username.isBlank()) {
                throw IllegalArgumentException(
                    if (isArabic) "يرجى إدخال بيانات الاتصال الكاملة"
                    else "Server credentials are required"
                )
            }

            val catalogResult = xtreamClient.fetchXtreamCatalog(
                serverId = serverId,
                rawServerUrl = targetUrl,
                username = server.username,
                password = server.password,
                hasExistingCache = hasExistingCache,
                isArabic = isArabic,
                onProgress = emitSyncProgress,
                onBatchReady = progressiveBatchHandler,
            )
            if (catalogResult.isFailure && method == AuthMethod.XTREAM_SERVER) {
                val errMsg = catalogResult.exceptionOrNull()?.message.orEmpty()
                val hardStop = errMsg.contains("inactive account", ignoreCase = true) ||
                    errMsg.contains("غير نشط", ignoreCase = true)
                if (!hardStop && server.username.isNotBlank() && server.password.isNotBlank()) {
                    val cleanBase = targetUrl.trim().trimEnd('/')
                    val encU = java.net.URLEncoder.encode(server.username.trim(), "UTF-8")
                    val encP = java.net.URLEncoder.encode(server.password.trim(), "UTF-8")
                    val fallbackM3uUrl = "$cleanBase/get.php?username=$encU&password=$encP&type=m3u_plus&output=ts"
                    var m3uCount = 0
                    val clearedFallbackEps = java.util.concurrent.atomic.AtomicBoolean(false)
                    val flushFallbackEps: (List<com.example.data.local.EpisodeEntity>) -> Unit = { epChunk ->
                        if (epChunk.isNotEmpty()) {
                            runBlocking(Dispatchers.IO) {
                                if (clearedFallbackEps.compareAndSet(false, true)) {
                                    dao.clearEpisodesForServer(serverId)
                                }
                                epChunk.chunked(500).forEach { part -> dao.insertEpisodes(part) }
                            }
                        }
                    }
                    val m3uFallback = xtreamClient.streamM3uPlaylist(fallbackM3uUrl, isArabic) { reader ->
                        val ch = Channel<List<MediaItemEntity>>(capacity = 16)
                        val parsed = coroutineScope {
                            val col = launch(Dispatchers.IO) {
                                for (batch in ch) progressiveBatchHandler(MediaType.LIVE, batch)
                            }
                            val out = M3uParser.parseStream(
                                reader = reader,
                                serverId = serverId,
                                onEpisodeBatchReady = flushFallbackEps,
                            ) { batch ->
                                if (!ch.trySend(batch).isSuccess) runBlocking { ch.send(batch) }
                            }
                            ch.close()
                            col.join()
                            out
                        }
                        m3uCount = parsed.totalCount
                    }
                    if (m3uFallback.isSuccess && m3uCount > 0) {
                        val syncTs = System.currentTimeMillis()
                        dao.updateServer(
                            server.copy(
                                id = serverId,
                                serverUrl = cleanBase,
                                m3uUrl = fallbackM3uUrl,
                                lastSyncedAt = syncTs,
                            )
                        )
                        prefs.setLastAutoSyncMs(syncTs)
                        _serverSyncProgress.value = ServerSyncProgress(
                            isSyncing = false,
                            syncedCount = m3uCount,
                            stageLabelAr = "اكتمل التحديث",
                            stageLabelEn = "Sync complete",
                            percent = 100,
                        )
                        onFastBatchReady?.invoke()
                        return@withContext Result.success(m3uCount)
                    }
                }
            }
            val catalog = catalogResult.getOrThrow()

            val syncTs = System.currentTimeMillis()
            val resolvedUrl = catalog.resolvedBaseUrl.ifBlank { targetUrl }
            dao.updateServer(
                server.copy(
                    id = serverId,
                    serverUrl = resolvedUrl,
                    expDateMs = catalog.expDateMs,
                    accountStatus = catalog.accountStatus,
                    lastSyncedAt = syncTs,
                )
            )
            if (hasExistingCache && syncedIds.size >= (previousIds.size / 2)) {
                val staleIds = previousIds.filter { it !in syncedIds }
                if (staleIds.isNotEmpty()) {
                    dao.deleteMediaItemsByIdsChunked(serverId, staleIds)
                }
            }
            prefs.setLastAutoSyncMs(syncTs)
            if (hasExistingCache && newSampleItems.isNotEmpty()) {
                emitNewAdditionNotifications(serverId, previousIds, newSampleItems.toList(), isArabic)
            }
            _serverSyncProgress.value = ServerSyncProgress(
                isSyncing = false,
                syncedCount = catalog.totalSyncedCount,
                liveCount = maxLiveProgress.get(),
                moviesCount = maxMoviesProgress.get(),
                seriesCount = maxSeriesProgress.get(),
                stageLabelAr = "اكتمل التحديث",
                stageLabelEn = "Sync complete",
                percent = 100,
            )
            onFastBatchReady?.invoke()
            Result.success(catalog.totalSyncedCount)
        } catch (e: Exception) {
            _serverSyncProgress.value = ServerSyncProgress(isSyncing = false)
            Result.failure(e)
        } finally {
            if (activeSyncCount.decrementAndGet() <= 0) {
                activeSyncCount.set(0)
                _isBackgroundSyncing.value = false
            }
            if (_serverSyncProgress.value.isSyncing) {
                _serverSyncProgress.value = _serverSyncProgress.value.copy(isSyncing = false)
            }
        }
    }

    suspend fun updateSavedServerCredentials(
        serverId: Long,
        newName: String,
        newUsername: String,
        newPassword: String,
    ) = withContext(Dispatchers.IO) {
        val current = dao.getServerById(serverId) ?: return@withContext
        val updated = current.copy(
            name = newName.trim().ifBlank { current.name },
            username = if (newUsername.isNotBlank()) newUsername.trim() else current.username,
            password = if (newPassword.isNotBlank()) newPassword.trim() else current.password,
        )
        dao.updateServer(updated)
        if (!updated.isDemo && updated.serverUrl.isNotBlank() && updated.username.isNotBlank()) {
            val status = xtreamClient.fetchAccountStatus(updated.serverUrl, updated.username, updated.password)
            if (status != null) {
                dao.updateServer(updated.copy(expDateMs = status.first, accountStatus = status.second))
            }
        }
    }

    suspend fun deleteSavedServer(serverId: Long) = withContext(Dispatchers.IO) {
        dao.clearMediaForServer(serverId)
        dao.clearEpisodesForServer(serverId)
        dao.clearNotificationsForServer(serverId)
        dao.clearProfilesForServer(serverId)
        dao.deleteServer(serverId)
    }

    suspend fun refreshSavedServersStatus(servers: List<ServerConnectionEntity>) = withContext(Dispatchers.IO) {
        coroutineScope {
            servers
                .filter { !it.isDemo && it.serverUrl.isNotBlank() && it.username.isNotBlank() }
                .map { srv ->
                    async {
                        val info = xtreamClient.fetchAccountStatus(srv.serverUrl, srv.username, srv.password)
                        if (info != null) {
                            dao.updateServer(srv.copy(expDateMs = info.first, accountStatus = info.second))
                        }
                    }
                }
                .awaitAll()
        }
        Unit
    }

    suspend fun refreshActiveServer(serverId: Long, isArabic: Boolean): Result<Int> {
        val server = dao.getServerById(serverId)
            ?: return Result.failure(IllegalStateException("No active server"))
        return syncServerCatalog(serverId, server, null, isArabic)
    }

    suspend fun ensureServerPresetProfiles(serverId: Long, username: String, isArabic: Boolean) {
        val existing = dao.getProfilesOnce(serverId)
        val hasOriginal = existing.any {
            CategoryOrderHelper.resolveProfileMode(it) == PlexoProfileMode.ORIGINAL
        }
        val hasKids = existing.any {
            CategoryOrderHelper.resolveProfileMode(it) == PlexoProfileMode.KIDS
        }
        val hasSports = existing.any {
            CategoryOrderHelper.resolveProfileMode(it) == PlexoProfileMode.SPORTS
        }

        if (!hasOriginal) {
            val mainName = if (isArabic) {
                if (username.isNotBlank()) "الوضع الأصلي ($username)" else "الوضع الأصلي"
            } else {
                if (username.isNotBlank()) "Original ($username)" else "Original Mode"
            }
            dao.insertProfile(
                UserProfileEntity(
                    serverId = serverId,
                    name = mainName,
                    avatarColorHex = 0xFFE50914,
                    avatarEmoji = "🎬",
                    isKidsMode = false,
                    profileMode = PlexoProfileMode.ORIGINAL.name,
                )
            )
        }

        if (!hasKids) {
            dao.insertProfile(
                UserProfileEntity(
                    serverId = serverId,
                    name = if (isArabic) "وضع الأطفال والأنيمي" else "Kids & Anime",
                    avatarColorHex = 0xFF00C2FF,
                    avatarEmoji = "🧸",
                    isKidsMode = true,
                    profileMode = PlexoProfileMode.KIDS.name,
                )
            )
        }

        if (!hasSports) {
            dao.insertProfile(
                UserProfileEntity(
                    serverId = serverId,
                    name = if (isArabic) "وضع الرياضة" else "Sports Arena",
                    avatarColorHex = 0xFF00E676,
                    avatarEmoji = "⚽",
                    isKidsMode = false,
                    picturePreset = PicturePreset.STANDARD.name,
                    profileMode = PlexoProfileMode.SPORTS.name,
                )
            )
        }

        if (prefs.consumeStandardPicturePresetMigration()) {
            dao.setAllProfilesPicturePreset(PicturePreset.STANDARD.name)
        }
    }

    suspend fun createProfile(
        serverId: Long,
        name: String,
        emoji: String,
        colorHex: Long,
        isKids: Boolean,
        mode: PlexoProfileMode = if (isKids) PlexoProfileMode.KIDS else PlexoProfileMode.ORIGINAL,
        liveCategories: Set<String> = emptySet(),
        movieCategories: Set<String> = emptySet(),
        seriesCategories: Set<String> = emptySet(),
        channelIds: Set<String> = emptySet(),
    ): Long {
        val id = dao.insertProfile(
            UserProfileEntity(
                serverId = serverId,
                name = name.trim(),
                avatarColorHex = colorHex,
                avatarEmoji = emoji,
                isKidsMode = mode == PlexoProfileMode.KIDS || isKids,
                profileMode = mode.name,
                customLiveCategoriesCsv = CategoryOrderHelper.encodeCustomCategoriesCsv(liveCategories),
                customMovieCategoriesCsv = CategoryOrderHelper.encodeCustomCategoriesCsv(movieCategories),
                customSeriesCategoriesCsv = CategoryOrderHelper.encodeCustomCategoriesCsv(seriesCategories),
                customChannelIdsCsv = CategoryOrderHelper.encodeCustomCategoriesCsv(channelIds),
            )
        )
        prefs.setActiveProfile(id)
        return id
    }

    suspend fun updateProfileLists(
        profileId: Long,
        name: String,
        emoji: String,
        colorHex: Long,
        liveCategories: Set<String>,
        movieCategories: Set<String>,
        seriesCategories: Set<String>,
        channelIds: Set<String>,
        resetToDefault: Boolean = false,
    ) {
        val current = dao.getProfileById(profileId) ?: return
        val existingMode = CategoryOrderHelper.resolveProfileMode(current)
        val isCustom = existingMode == PlexoProfileMode.CUSTOM
        dao.updateProfile(
            current.copy(
                name = if (isCustom) name.trim().ifBlank { current.name } else current.name,
                avatarEmoji = if (isCustom) emoji.ifBlank { current.avatarEmoji } else current.avatarEmoji,
                avatarColorHex = if (isCustom) colorHex else current.avatarColorHex,
                isKidsMode = existingMode == PlexoProfileMode.KIDS,
                profileMode = existingMode.name,
                customLiveCategoriesCsv = if (resetToDefault) "" else CategoryOrderHelper.encodeCustomCategoriesCsv(liveCategories),
                customMovieCategoriesCsv = if (resetToDefault) "" else CategoryOrderHelper.encodeCustomCategoriesCsv(movieCategories),
                customSeriesCategoriesCsv = if (resetToDefault) "" else CategoryOrderHelper.encodeCustomCategoriesCsv(seriesCategories),
                customChannelIdsCsv = if (resetToDefault) "" else CategoryOrderHelper.encodeCustomCategoriesCsv(channelIds),
            )
        )
    }

    suspend fun updateCustomModeProfile(
        profileId: Long,
        name: String,
        emoji: String,
        colorHex: Long,
        liveCategories: Set<String>,
        movieCategories: Set<String>,
        seriesCategories: Set<String>,
        channelIds: Set<String> = emptySet(),
    ) {
        updateProfileLists(
            profileId = profileId,
            name = name,
            emoji = emoji,
            colorHex = colorHex,
            liveCategories = liveCategories,
            movieCategories = movieCategories,
            seriesCategories = seriesCategories,
            channelIds = channelIds,
            resetToDefault = false,
        )
    }

    suspend fun updateProfilePreferences(
        profileId: Long,
        defaultQuality: String? = null,
        defaultSubtitleLang: String? = null,
        defaultAudioLang: String? = null,
        picturePreset: PicturePreset? = null,
        playbackSpeed: Float? = null,
    ) {
        val current = dao.getProfileById(profileId) ?: return
        dao.updateProfile(
            current.copy(
                defaultQuality = defaultQuality ?: current.defaultQuality,
                defaultSubtitleLang = defaultSubtitleLang ?: current.defaultSubtitleLang,
                defaultAudioLang = defaultAudioLang ?: current.defaultAudioLang,
                picturePreset = picturePreset?.name ?: current.picturePreset,
                defaultPlaybackSpeed = playbackSpeed ?: current.defaultPlaybackSpeed,
            )
        )
    }

    suspend fun deleteProfile(profileId: Long) = dao.deleteProfile(profileId)

    suspend fun selectProfile(profileId: Long) = prefs.setActiveProfile(profileId)

    fun getCachedSeriesEpisodesFast(serverId: Long, seriesId: String): List<EpisodeItem> {
        if (seriesId.isBlank() || seriesId.startsWith("m3u_series_")) return emptyList()
        return xtreamClient.getCachedSeriesResult(serverId, seriesId)
            ?.episodes
            ?.map { it.toDomain() }
            .orEmpty()
    }

    suspend fun refreshSeriesEpisodesFast(
        item: MediaItem,
        forceRefresh: Boolean = false,
        onEpisodesReady: ((List<EpisodeItem>) -> Unit)? = null,
    ): MediaItem = withContext(Dispatchers.IO) {
        if (item.type != MediaType.SERIES ||
            item.seriesId.isBlank() ||
            item.seriesId.startsWith("m3u_series_")
        ) {
            return@withContext item
        }
        val server = dao.getServerById(item.serverId) ?: return@withContext item
        if (server.isDemo || server.serverUrl.isBlank()) return@withContext item

        val cacheKey = "${item.serverId}:${item.seriesId}"
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            val memCached = xtreamClient.getCachedSeriesResult(item.serverId, item.seriesId)
            if (memCached != null && memCached.episodes.isNotEmpty()) {
                onEpisodesReady?.invoke(memCached.episodes.map { it.toDomain() })
                val richCached = memCached.details
                if (richCached == null) return@withContext item
                val safeRating = richCached.rating.takeIf { it.isFinite() && it > 0.0 } ?: item.rating
                val safeDuration = richCached.durationMinutes.takeIf { it > 0 } ?: item.durationMinutes
                val cleanRichOverview = richCached.overview.takeUnless { LocalMetadataTranslator.isSyntheticOverview(it, item.categoryName) }.orEmpty()
                return@withContext item.copy(
                    overview = cleanRichOverview.ifBlank { item.overview },
                    cast = richCached.cast.ifEmpty { item.cast },
                    director = richCached.director.ifBlank { item.director },
                    genres = richCached.genres.ifEmpty { item.genres },
                    year = if (richCached.year > 1900) richCached.year else item.year,
                    rating = safeRating,
                    durationMinutes = safeDuration,
                    backdropUrl = richCached.backdropUrl.ifBlank { item.backdropUrl },
                    trailerUrl = richCached.trailerUrl.ifBlank { item.trailerUrl },
                )
            }
            val lastFetched = lastSeriesEpisodesFetchMs[cacheKey] ?: 0L
            if (lastFetched > 0L && (now - lastFetched) < 600_000L) {
                val cached = dao.getEpisodesOnce(item.serverId, item.seriesId)
                if (cached.isNotEmpty()) {
                    onEpisodesReady?.invoke(cached.map { it.toDomain() })
                    return@withContext item
                }
            }
        }

        val existingInFlight = inFlightSeriesFetches[cacheKey]
        val seriesResult = if (existingInFlight != null) {
            existingInFlight.await()
        } else {
            val deferred = kotlinx.coroutines.CompletableDeferred<com.example.data.network.XtreamSeriesRichResult>()
            val racer = inFlightSeriesFetches.putIfAbsent(cacheKey, deferred)
            if (racer != null) {
                racer.await()
            } else {
                try {
                    val fetched = xtreamClient.fetchSeriesDetailsAndEpisodes(
                        serverId = item.serverId,
                        rawServerUrl = server.serverUrl,
                        username = server.username,
                        password = server.password,
                        seriesId = item.seriesId,
                        forceRefresh = forceRefresh,
                    )
                    deferred.complete(fetched)
                    fetched
                } catch (e: Throwable) {
                    deferred.completeExceptionally(e)
                    throw e
                } finally {
                    inFlightSeriesFetches.remove(cacheKey, deferred)
                }
            }
        }

        if (seriesResult.episodes.isNotEmpty()) {
            // Notify UI IMMEDIATELY before waiting on SQLite replace transaction
            onEpisodesReady?.invoke(seriesResult.episodes.map { it.toDomain() })
            lastSeriesEpisodesFetchMs[cacheKey] = System.currentTimeMillis()
            val episodesToPersist = seriesResult.episodes
            repositoryScope.launch {
                runCatching {
                    val existing = dao.getEpisodesOnce(item.serverId, item.seriesId)
                    val unchanged = existing.size == episodesToPersist.size &&
                        existing.indices.all { i ->
                            existing[i].id == episodesToPersist[i].id &&
                                existing[i].streamUrl == episodesToPersist[i].streamUrl
                        }
                    if (!unchanged) {
                        dao.replaceEpisodesForSeries(item.serverId, item.seriesId, episodesToPersist)
                    }
                }
            }
        }
        val rich = seriesResult.details ?: return@withContext item
        val safeRating = rich.rating.takeIf { it.isFinite() && it > 0.0 } ?: item.rating
        val safeDuration = rich.durationMinutes.takeIf { it > 0 } ?: item.durationMinutes
        val cleanRichOverview = rich.overview.takeUnless { LocalMetadataTranslator.isSyntheticOverview(it, item.categoryName) }.orEmpty()
        val updated = item.copy(
            overview = cleanRichOverview.ifBlank { item.overview },
            cast = rich.cast.ifEmpty { item.cast },
            director = rich.director.ifBlank { item.director },
            genres = rich.genres.ifEmpty { item.genres },
            year = if (rich.year > 1900) rich.year else item.year,
            rating = safeRating,
            durationMinutes = safeDuration,
            backdropUrl = rich.backdropUrl.ifBlank { item.backdropUrl },
            trailerUrl = rich.trailerUrl.ifBlank { item.trailerUrl },
        )
        if (updated != item) {
            repositoryScope.launch {
                runCatching { dao.insertMediaItems(listOf(updated.toEntity())) }
            }
        }
        updated
    }

    suspend fun enrichMediaDetailsIfNeeded(
        item: MediaItem,
        fetchImdbArabic: Boolean = true,
        skipEpisodesFetch: Boolean = false,
    ): MediaItem = withContext(Dispatchers.IO) {
        val server = dao.getServerById(item.serverId) ?: return@withContext item
        var working = item.copy(
            overview = item.overview.takeUnless { LocalMetadataTranslator.isSyntheticOverview(it, item.categoryName) }.orEmpty(),
            overviewAr = item.overviewAr.takeUnless { LocalMetadataTranslator.isSyntheticOverview(it, item.categoryName) }.orEmpty(),
        )

        if (!server.isDemo && item.type == MediaType.MOVIE && item.id.startsWith("xtream_vod_")) {
            val vodId = item.id.substringAfterLast('_')
            val rich = xtreamClient.fetchVodDetails(server.serverUrl, server.username, server.password, vodId)
            if (rich != null) {
                val safeRating = rich.rating.takeIf { it.isFinite() && it > 0.0 } ?: working.rating
                val safeDuration = rich.durationMinutes.takeIf { it > 0 } ?: working.durationMinutes
                val cleanRichOverview = rich.overview.takeUnless { LocalMetadataTranslator.isSyntheticOverview(it, item.categoryName) }.orEmpty()
                working = working.copy(
                    overview = cleanRichOverview.ifBlank { working.overview },
                    cast = rich.cast.ifEmpty { working.cast },
                    director = rich.director.ifBlank { working.director },
                    genres = rich.genres.ifEmpty { working.genres },
                    year = if (rich.year > 1900) rich.year else working.year,
                    rating = safeRating,
                    durationMinutes = safeDuration,
                    backdropUrl = rich.backdropUrl.ifBlank { working.backdropUrl },
                    trailerUrl = rich.trailerUrl.ifBlank { working.trailerUrl },
                )
            }
        } else if (!skipEpisodesFetch &&
            !server.isDemo &&
            item.type == MediaType.SERIES &&
            item.seriesId.isNotBlank() &&
            !item.seriesId.startsWith("m3u_series_") &&
            server.serverUrl.isNotBlank()
        ) {
            val seriesResult = xtreamClient.fetchSeriesDetailsAndEpisodes(
                serverId = item.serverId,
                rawServerUrl = server.serverUrl,
                username = server.username,
                password = server.password,
                seriesId = item.seriesId,
            )
            if (seriesResult.episodes.isNotEmpty()) {
                dao.replaceEpisodesForSeries(item.serverId, item.seriesId, seriesResult.episodes)
            }
            seriesResult.details?.let { rich ->
                val safeRating = rich.rating.takeIf { it.isFinite() && it > 0.0 } ?: working.rating
                val safeDuration = rich.durationMinutes.takeIf { it > 0 } ?: working.durationMinutes
                val cleanRichOverview = rich.overview.takeUnless { LocalMetadataTranslator.isSyntheticOverview(it, item.categoryName) }.orEmpty()
                working = working.copy(
                    overview = cleanRichOverview.ifBlank { working.overview },
                    cast = rich.cast.ifEmpty { working.cast },
                    director = rich.director.ifBlank { working.director },
                    genres = rich.genres.ifEmpty { working.genres },
                    year = if (rich.year > 1900) rich.year else working.year,
                    rating = safeRating,
                    durationMinutes = safeDuration,
                    backdropUrl = rich.backdropUrl.ifBlank { working.backdropUrl },
                    trailerUrl = rich.trailerUrl.ifBlank { working.trailerUrl },
                )
            }
        }

        val hasDistinctGenres = working.genres.any { g ->
            g.isNotBlank() && !g.trim().equals(working.categoryName.trim(), ignoreCase = true)
        }
        if (fetchImdbArabic &&
            (working.type == MediaType.MOVIE || working.type == MediaType.SERIES) &&
            (working.overviewAr.isBlank() || working.overview.isBlank() || working.cast.isEmpty() || !hasDistinctGenres)
        ) {
            val imdb = ImdbArabicMetadataFetcher.fetchArabicMetadata(working)
            if (imdb != null) {
                working = working.copy(
                    overview = working.overview.ifBlank { imdb.overviewEn },
                    overviewAr = imdb.overviewAr.ifBlank { working.overviewAr },
                    cast = working.cast.ifEmpty { imdb.cast },
                    director = working.director.ifBlank { imdb.director },
                    genres = if (hasDistinctGenres) working.genres else imdb.genres.ifEmpty { working.genres },
                    rating = if (working.rating <= 0.0 && imdb.rating > 0.0) imdb.rating else working.rating,
                    year = if (working.year <= 1900 && imdb.year > 1900) imdb.year else working.year,
                    backdropUrl = working.backdropUrl.ifBlank { imdb.backdropUrl },
                )
            }
        }

        // If server provided a real English plot (e.g. niche regional movie/series) and Arabic plot is still missing,
        // translate the real plot cleanly into Arabic instead of falling back to generic filler.
        if (fetchImdbArabic &&
            (working.type == MediaType.MOVIE || working.type == MediaType.SERIES) &&
            working.overviewAr.isBlank() &&
            working.overview.isNotBlank()
        ) {
            val translated = ImdbArabicMetadataFetcher.translatePlotToArabic(working.overview)
            if (translated.isNotBlank()) {
                working = working.copy(overviewAr = translated)
            }
        }

        if (working != item) {
            dao.insertMediaItems(listOf(working.toEntity()))
        }
        working
    }

    suspend fun getServerVersionsFor(item: MediaItem, isArabic: Boolean): List<ServerVersion> {
        val targetType = item.type.name
        val targetCleanKey = MediaGroupingUtils.normalizeGroupKey(item.title)
        val targetPosterKey = MediaGroupingUtils.normalizePosterKey(item.posterUrl)
        val targetBackdropKey = MediaGroupingUtils.normalizePosterKey(item.backdropUrl)

        val candidateMap = LinkedHashMap<String, MediaItemEntity>()
        fun addAll(list: List<MediaItemEntity>) {
            for (e in list) {
                if (e.type == targetType) {
                    candidateMap.putIfAbsent(e.id, e)
                }
            }
        }

        // 1. Exact groupKey match (same normalized title at sync time)
        if (item.groupKey.isNotBlank()) {
            addAll(dao.getVersionsByGroupKey(item.serverId, item.groupKey))
        }

        // 2. Poster & backdrop URL matches (catches French/German/Arabic/translated titles sharing the same poster)
        val posterCandidates = buildList {
            if (item.posterUrl.isNotBlank()) {
                val clean = item.posterUrl.trim()
                add(clean)
                when {
                    clean.startsWith("https://") -> add("http://" + clean.removePrefix("https://"))
                    clean.startsWith("http://") -> add("https://" + clean.removePrefix("http://"))
                }
            }
        }.distinct()
        for (url in posterCandidates) {
            addAll(dao.getVersionsByPosterUrl(item.serverId, targetType, url))
            addAll(dao.getVersionsByBackdropUrl(item.serverId, targetType, url))
        }

        if (item.backdropUrl.isNotBlank() && item.backdropUrl.trim() != item.posterUrl.trim()) {
            val cleanBackdrop = item.backdropUrl.trim()
            addAll(dao.getVersionsByBackdropUrl(item.serverId, targetType, cleanBackdrop))
            addAll(dao.getVersionsByPosterUrl(item.serverId, targetType, cleanBackdrop))
        }

        // 3. Normalized title token match (catches older DB rows cached before language noise-word stripping)
        val coreToken = targetCleanKey
            .split(' ')
            .filter { it.length >= 4 }
            .maxByOrNull { it.length }
            ?: targetCleanKey.takeIf { it.length >= 3 }
        if (!coreToken.isNullOrBlank()) {
            val escaped = coreToken
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_")
            val patternRows = dao.getVersionsByTitlePattern(item.serverId, targetType, "%$escaped%")
            for (e in patternRows) {
                if (candidateMap.containsKey(e.id)) continue
                val eCleanKey = MediaGroupingUtils.normalizeGroupKey(e.title)
                val ePosterKey = MediaGroupingUtils.normalizePosterKey(e.posterUrl)
                val eBackdropKey = MediaGroupingUtils.normalizePosterKey(e.backdropUrl)
                val matchesName = e.groupKey == item.groupKey ||
                    (targetCleanKey.isNotBlank() && eCleanKey == targetCleanKey)
                val matchesPoster = (targetPosterKey.isNotEmpty() && (ePosterKey == targetPosterKey || eBackdropKey == targetPosterKey)) ||
                    (targetBackdropKey.isNotEmpty() && (eBackdropKey == targetBackdropKey || ePosterKey == targetBackdropKey))
                if (matchesName || matchesPoster) {
                    candidateMap[e.id] = e
                }
            }
        }

        // Always ensure current item is included
        candidateMap.putIfAbsent(item.id, item.toEntity())

        val sameType = candidateMap.values.toList()
        val deduped = if (item.type == MediaType.SERIES) {
            sameType.distinctBy { it.id }
        } else {
            sameType.distinctBy { it.streamUrl.trim().ifBlank { it.id } }
        }

        val preferredLangCode = if (isArabic) "AR" else "EN"
        return deduped
            .map { e ->
                val audioCodes = fastSplitCsv(e.audioLanguagesCsv)
                val detectedLang = MediaGroupingUtils.detectVersionLanguage(
                    title = e.title,
                    category = e.categoryName,
                    audioLanguages = audioCodes,
                )
                val ePosterKey = MediaGroupingUtils.normalizePosterKey(e.posterUrl)
                val eBackdropKey = MediaGroupingUtils.normalizePosterKey(e.backdropUrl)
                val posterMatched = (targetPosterKey.isNotEmpty() && (ePosterKey == targetPosterKey || eBackdropKey == targetPosterKey)) ||
                    (targetBackdropKey.isNotEmpty() && (eBackdropKey == targetBackdropKey || ePosterKey == targetBackdropKey))
                val nameMatched = e.groupKey == item.groupKey ||
                    (targetCleanKey.isNotBlank() && MediaGroupingUtils.normalizeGroupKey(e.title) == targetCleanKey)
                val matchReason = when {
                    e.id == item.id -> "current"
                    posterMatched && nameMatched -> "both"
                    posterMatched -> "poster"
                    else -> "name"
                }
                ServerVersion(
                    mediaId = e.id,
                    title = e.title,
                    categoryName = e.categoryName,
                    qualityBadge = e.qualityLabel,
                    audioLabel = MediaGroupingUtils.extractAudioLabel(e.title, e.categoryName, isArabic),
                    containerFormat = e.containerExtension.uppercase(java.util.Locale.ROOT),
                    streamUrl = e.streamUrl,
                    resolutionRank = MediaGroupingUtils.qualityRank(e.qualityLabel),
                    posterUrl = e.posterUrl.ifBlank { e.backdropUrl.ifBlank { item.posterUrl } },
                    languageCode = detectedLang.code,
                    languageFlag = detectedLang.flagEmoji,
                    languageLabel = if (isArabic) detectedLang.labelAr else detectedLang.labelEn,
                    matchReason = matchReason,
                )
            }
            .sortedWith(
                compareByDescending<ServerVersion> { it.mediaId == item.id }
                    .thenByDescending { it.matchReason == "both" }
                    .thenByDescending { it.languageCode == preferredLangCode }
                    .thenByDescending { it.resolutionRank }
                    .thenBy { it.languageCode.ifEmpty { "ZZ" } }
                    .thenBy { it.categoryName.lowercase(java.util.Locale.ROOT) }
            )
    }

    fun findSimilarItems(target: MediaItem, allItems: List<MediaItem>): List<MediaItem> {
        if (allItems.isEmpty() || target.type == MediaType.LIVE) return emptyList()

        val targetBaseKeys = buildSet {
            val k1 = extractFranchiseBaseTitle(target.title)
            if (k1.length >= 3) add(k1)
            if (target.originalTitle.isNotBlank()) {
                val k2 = extractFranchiseBaseTitle(target.originalTitle)
                if (k2.length >= 3) add(k2)
            }
        }
        val targetNormTitle = MediaGroupingUtils.normalizeGroupKey(target.title)
        val targetGroupKey = target.groupKey

        // 1. Scan full catalog (lightweight string pass) for same-name / franchise movies & series
        val sameNameMatches = ArrayList<MediaItem>(24)
        for (candidate in allItems) {
            if (candidate.id == target.id || candidate.type != target.type) continue
            // Skip exact duplicate resolution versions of the same release (shown in Server Versions),
            // while keeping remakes / sequels that share a name in a different year.
            val sameGroup = targetGroupKey.isNotBlank() && candidate.groupKey == targetGroupKey
            val differentReleaseYear = target.year > 1900 && candidate.year > 1900 && candidate.year != target.year
            if (sameGroup && !differentReleaseYear) continue

            if (targetBaseKeys.isNotEmpty() && isSameFranchiseMatch(targetBaseKeys, candidate)) {
                val candNorm = MediaGroupingUtils.normalizeGroupKey(candidate.title)
                if (candNorm == targetNormTitle && !differentReleaseYear) continue
                sameNameMatches.add(candidate)
            }
        }

        val sortedSameName = sameNameMatches
            .sortedWith(
                compareByDescending<MediaItem> { it.year }
                    .thenByDescending { it.addedTimestamp }
                    .thenByDescending { it.rating }
                    .thenBy { it.title.lowercase(java.util.Locale.ROOT) }
            )
            .distinctBy {
                val key = it.groupKey.ifBlank { MediaGroupingUtils.normalizeGroupKey(it.title) }
                "$key|${it.year}"
            }
            .take(18)

        val pickedIds = HashSet<String>(sortedSameName.size * 2)
        val pickedGroups = HashSet<String>(sortedSameName.size * 2)
        for (m in sortedSameName) {
            pickedIds.add(m.id)
            if (m.groupKey.isNotBlank()) pickedGroups.add(m.groupKey)
        }

        // 2. Fill remaining slots with genre / category / director similarity
        val targetGenres = target.genres.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        val targetCat = target.categoryName.trim()
        val targetOrigin = CategoryOrderHelper.detectOrigin(target)
        val scored = ArrayList<Pair<MediaItem, Int>>(64)
        var evaluated = 0
        val maxCandidatesToScan = 2500

        for (candidate in allItems) {
            if (candidate.id == target.id ||
                candidate.id in pickedIds ||
                candidate.groupKey == target.groupKey ||
                candidate.groupKey in pickedGroups ||
                candidate.type != target.type
            ) {
                continue
            }
            val sameCategory = targetCat.isNotBlank() && candidate.categoryName.trim().equals(targetCat, ignoreCase = true)
            if (!sameCategory && evaluated >= maxCandidatesToScan) {
                continue
            }
            evaluated++

            val candOrigin = CategoryOrderHelper.detectOrigin(candidate)
            if (targetOrigin != OriginRegion.ALL && candOrigin != OriginRegion.ALL && candOrigin != targetOrigin) {
                continue
            }

            var score = 0
            if (targetOrigin != OriginRegion.ALL && candOrigin == targetOrigin) {
                score += 10
            }
            if (sameCategory) {
                score += 5
            }
            if (targetGenres.isNotEmpty()) {
                var genreOverlap = 0
                for (tg in targetGenres) {
                    if (candidate.genres.any { it.trim().equals(tg, ignoreCase = true) } ||
                        CategoryOrderHelper.matchesGenre(candidate, tg)
                    ) {
                        genreOverlap++
                    }
                }
                score += genreOverlap * 4
            }
            if (target.director.isNotBlank() && candidate.director.equals(target.director, ignoreCase = true)) {
                score += 3
            }
            val yearDiff = kotlin.math.abs(candidate.year - target.year)
            score += when {
                yearDiff <= 2 -> 4
                yearDiff <= 5 -> 2
                yearDiff > 15 -> -2
                else -> 0
            }
            if (score > 0) {
                scored.add(candidate to score)
                if (scored.size >= 160 && sameCategory) break
            }
        }

        val generalLimit = (20 - sortedSameName.size).coerceAtLeast(6)
        val generalSimilar = scored
            .sortedWith(
                compareByDescending<Pair<MediaItem, Int>> { it.second }
                    .thenByDescending { it.first.year }
                    .thenByDescending { it.first.rating }
            )
            .asSequence()
            .map { it.first }
            .distinctBy { it.groupKey }
            .take(generalLimit)
            .toList()

        return sortedSameName + generalSimilar
    }

    fun getPersonCredits(
        personName: String,
        isDirector: Boolean,
        allItems: List<MediaItem>,
        extraKnownTitles: Set<String> = emptySet(),
        photoUrl: String = "",
        bio: String = "",
        isLoadingProfile: Boolean = false,
    ): PersonCredits {
        val normalized = personName.trim()
        val normLower = normalized.lowercase(java.util.Locale.ROOT)
        val normAr = com.example.data.translation.LocalMetadataTranslator.normalizeArabic(normalized)
        val normKnownTitles = if (extraKnownTitles.isEmpty()) {
            emptySet()
        } else {
            extraKnownTitles.mapNotNull { t ->
                val cleaned = com.example.data.translation.LocalMetadataTranslator.normalizeArabic(t)
                    .trim()
                cleaned.takeIf { it.length >= 3 }
            }.toHashSet()
        }
        val canSubstringMatch = normLower.length >= 4

        val works = allItems.asSequence()
            .filter { it.type == MediaType.MOVIE || it.type == MediaType.SERIES }
            .filter { item ->
                val dir = item.director.trim()
                val dirLower = dir.lowercase(java.util.Locale.ROOT)
                val dirAr = if (dir.isNotEmpty()) com.example.data.translation.LocalMetadataTranslator.normalizeArabic(dir) else ""
                val dirHit = dir.isNotEmpty() && (
                    dirLower == normLower ||
                        (normAr.isNotBlank() && dirAr == normAr) ||
                        (canSubstringMatch && (dirLower.contains(normLower) || (normAr.length >= 4 && dirAr.contains(normAr))))
                    )
                if (dirHit) return@filter true

                val castHit = item.cast.any { actor ->
                    val trimmed = actor.trim()
                    if (trimmed.isEmpty()) return@any false
                    val actLower = trimmed.lowercase(java.util.Locale.ROOT)
                    val actAr = com.example.data.translation.LocalMetadataTranslator.normalizeArabic(trimmed)
                    actLower == normLower ||
                        (normAr.isNotBlank() && actAr == normAr) ||
                        (canSubstringMatch && (actLower.contains(normLower) || (normAr.length >= 4 && actAr.contains(normAr))))
                }
                if (castHit) return@filter true

                if (normKnownTitles.isNotEmpty()) {
                    val normTitle = com.example.data.translation.LocalMetadataTranslator.normalizeArabic(
                        item.title.replace(Regex("\\s*\\(\\d{4}\\)\\s*$"), "")
                    ).trim()
                    val normOrig = if (item.originalTitle.isNotBlank()) {
                        com.example.data.translation.LocalMetadataTranslator.normalizeArabic(
                            item.originalTitle.replace(Regex("\\s*\\(\\d{4}\\)\\s*$"), "")
                        ).trim()
                    } else ""
                    val normGroup = item.groupKey.trim()
                    if ((normTitle.length >= 3 && normTitle in normKnownTitles) ||
                        (normOrig.length >= 3 && normOrig in normKnownTitles) ||
                        (normGroup.length >= 3 && normGroup in normKnownTitles)
                    ) {
                        return@filter true
                    }
                }
                false
            }
            .distinctBy { "${it.type.name}_${it.groupKey.ifBlank { it.id }}" }
            .sortedWith(compareByDescending<MediaItem> { it.year }.thenByDescending { it.rating })
            .toList()

        return PersonCredits(
            personName = normalized,
            isDirector = isDirector,
            works = works,
            photoUrl = photoUrl,
            bio = bio,
            isLoadingProfile = isLoadingProfile,
        )
    }

    suspend fun toggleFavorite(profileId: Long, mediaId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) dao.removeFavorite(profileId, mediaId)
        else dao.insertFavorite(FavoriteEntity(profileId, mediaId))
    }

    suspend fun createWatchlist(profileId: Long, name: String): Long =
        dao.insertWatchlist(WatchlistEntity(profileId = profileId, name = name.trim()))

    suspend fun addToWatchlist(watchlistId: Long, mediaId: String) =
        dao.insertWatchlistItem(WatchlistItemEntity(watchlistId, mediaId))

    suspend fun removeFromWatchlist(watchlistId: Long, mediaId: String) =
        dao.removeWatchlistItem(watchlistId, mediaId)

    suspend fun saveWatchProgress(
        profileId: Long,
        mediaId: String,
        title: String,
        posterUrl: String,
        streamUrl: String,
        mediaType: MediaType,
        positionMs: Long,
        durationMs: Long,
        subtitle: String = "",
    ) {
        dao.upsertWatchHistory(
            WatchHistoryEntity(
                profileId = profileId,
                mediaId = mediaId,
                title = title,
                posterUrl = posterUrl,
                streamUrl = streamUrl,
                mediaType = mediaType.name,
                positionMs = positionMs,
                durationMs = durationMs,
                lastWatchedAt = System.currentTimeMillis(),
                subtitle = subtitle,
            )
        )
    }

    suspend fun recordRecentlyWatched(
        profileId: Long,
        mediaId: String,
        title: String,
        posterUrl: String,
        streamUrl: String,
        mediaType: MediaType,
        subtitle: String = "",
        initialPositionMs: Long = 0L,
    ) = withContext(Dispatchers.IO) {
        if (mediaId.isBlank()) return@withContext
        val existing = runCatching { dao.getWatchHistoryEntry(profileId, mediaId) }.getOrNull()
        val preservedPos = if (mediaType == MediaType.LIVE) {
            0L
        } else {
            existing?.positionMs?.takeIf { it > 0L } ?: initialPositionMs.coerceAtLeast(0L)
        }
        val preservedDur = if (mediaType == MediaType.LIVE) {
            0L
        } else {
            existing?.durationMs?.takeIf { it > 0L } ?: 0L
        }
        dao.upsertWatchHistory(
            WatchHistoryEntity(
                profileId = profileId,
                mediaId = mediaId,
                title = title.ifBlank { existing?.title.orEmpty() },
                posterUrl = posterUrl.ifBlank { existing?.posterUrl.orEmpty() },
                streamUrl = streamUrl.ifBlank { existing?.streamUrl.orEmpty() },
                mediaType = mediaType.name,
                positionMs = preservedPos,
                durationMs = preservedDur,
                lastWatchedAt = System.currentTimeMillis(),
                subtitle = subtitle.ifBlank { existing?.subtitle.orEmpty() },
            )
        )
    }

    suspend fun clearWatchHistory(profileId: Long) = dao.clearHistory(profileId)

    suspend fun deleteHistoryItem(profileId: Long, mediaId: String) =
        dao.deleteHistoryItem(profileId, mediaId)

    suspend fun updateMeasuredQuality(
        mediaId: String,
        qualityLabel: String,
        verifiedPosterLabel: String = "",
        seriesId: String = "",
    ) = withContext(Dispatchers.IO) {
        if (mediaId.isBlank() || qualityLabel.isBlank()) return@withContext
        val previous = lastMeasuredQualityById.put(mediaId, qualityLabel)
        val badgeToSave = verifiedPosterLabel.ifBlank { qualityLabel }
        val existingMap = _measuredResolutions.value
        val needsMediaMapUpdate = existingMap[mediaId] != badgeToSave
        val needsSeriesMapUpdate = seriesId.isNotBlank() && existingMap[seriesId] != badgeToSave
        if (needsMediaMapUpdate || needsSeriesMapUpdate) {
            val updated = existingMap.toMutableMap()
            val editor = measuredPrefs.edit()
            if (needsMediaMapUpdate) {
                updated[mediaId] = badgeToSave
                editor.putString(mediaId, badgeToSave)
            }
            if (needsSeriesMapUpdate) {
                updated[seriesId] = badgeToSave
                editor.putString(seriesId, badgeToSave)
            }
            editor.apply()
            _measuredResolutions.value = updated
        }
        if (previous == qualityLabel) return@withContext
        dao.updateMediaQuality(mediaId, qualityLabel)
        dao.updateEpisodeQuality(mediaId, qualityLabel)
    }

    fun prepareForExit() {
        runCatching { repositoryScope.coroutineContext.cancelChildren() }
        runCatching {
            Thread({
                runCatching { downloadManager.cancelAllForExit() }
                runCatching { xtreamClient.cancelPendingRequests() }
                runCatching { trimMemoryCaches(aggressive = true, evictConnections = false) }
            }, "plexo-repo-exit").apply {
                isDaemon = true
                start()
            }
        }
    }

    fun trimMemoryCaches(aggressive: Boolean, evictConnections: Boolean = false) {
        xtreamClient.trimCaches(aggressive, evictConnections = evictConnections)
        com.example.data.network.ImdbArabicMetadataFetcher.trimCaches(aggressive)
        com.example.data.network.WorldSportsService.trimCaches(aggressive)
        if (aggressive) {
            lastSeriesEpisodesFetchMs.clear()
            lastMeasuredQualityById.clear()
        }
    }

    private suspend fun emitNewAdditionNotifications(
        serverId: Long,
        previousIds: Set<String>,
        syncedItems: List<MediaItemEntity>,
        isArabic: Boolean,
    ) {
        val masterEnabled = prefs.notificationsEnabled.first()
        val moviesEnabled = prefs.notifMoviesEnabled.first()
        val seriesEnabled = prefs.notifSeriesEnabled.first()
        val newMoviesEnabled = prefs.notifNewMoviesEnabled.first()
        val newEpisodesEnabled = prefs.notifNewEpisodesEnabled.first()

        val allowedItems = filterNotificationMediaItems(
            items = syncedItems,
            masterEnabled = masterEnabled,
            moviesEnabled = moviesEnabled,
            seriesEnabled = seriesEnabled,
            newMoviesEnabled = newMoviesEnabled,
            newEpisodesEnabled = newEpisodesEnabled,
        )
        if (allowedItems.isEmpty()) return

        val newestSorted = allowedItems.sortedByDescending { it.addedTimestamp }
        val newItems = if (previousIds.isNotEmpty()) {
            newestSorted.filter { it.id !in previousIds }.take(6)
        } else {
            newestSorted.take(2)
        }
        if (newItems.isEmpty()) return

        val sampleTitles = newItems.take(3).joinToString(" • ") { it.title }
        val count = if (previousIds.isNotEmpty()) newestSorted.count { it.id !in previousIds } else newItems.size
        val title = if (isArabic) {
            if (previousIds.isNotEmpty()) "إضافات جديدة على السيرفر ($count)" else "أحدث الإضافات المتوفرة"
        } else {
            if (previousIds.isNotEmpty()) "New Server Additions ($count)" else "Latest Additions Ready"
        }
        val lead = newItems.first()
        val body = if (isArabic) {
            "تمت إضافة: $sampleTitles"
        } else {
            "Newly added: $sampleTitles"
        }
        dao.insertNotifications(
            listOf(
                ReleaseNotificationEntity(
                    serverId = serverId,
                    title = title,
                    body = body,
                    mediaId = lead.id,
                )
            )
        )
        notificationHelper.postNewReleaseNotification(title, body, (serverId.toInt() * 31) + count)
    }

    suspend fun checkAndNotifyNewReleases(serverId: Long, isArabic: Boolean) {
        val masterEnabled = prefs.notificationsEnabled.first()
        if (!masterEnabled) return
        val moviesEnabled = prefs.notifMoviesEnabled.first() && prefs.notifNewMoviesEnabled.first()
        val seriesEnabled = prefs.notifSeriesEnabled.first() && prefs.notifNewEpisodesEnabled.first()
        if (!moviesEnabled && !seriesEnabled) return

        val notifTitle = if (isArabic) "تحديث مكتبة Plexo" else "Plexo Library Update"
        val notifBody = when {
            moviesEnabled && seriesEnabled -> if (isArabic) {
                "تتوفر أفلام وحلقات جديدة بدقة عالية الآن على السيرفر."
            } else {
                "New movies and episodes are ready on your server."
            }
            moviesEnabled -> if (isArabic) {
                "تتوفر أفلام جديدة بدقة عالية الآن على السيرفر."
            } else {
                "New movies are ready on your server."
            }
            else -> if (isArabic) {
                "تتوفر حلقات جديدة بدقة عالية الآن على السيرفر."
            } else {
                "New episodes are ready on your server."
            }
        }
        dao.insertNotifications(
            listOf(
                ReleaseNotificationEntity(
                    serverId = serverId,
                    title = notifTitle,
                    body = notifBody,
                    mediaId = "",
                )
            )
        )
        notificationHelper.postNewReleaseNotification(notifTitle, notifBody, (System.currentTimeMillis() % 10000).toInt())
    }

    suspend fun markNotificationsRead(serverId: Long) = dao.markAllNotificationsRead(serverId)

    val followedTeams: Flow<List<FollowedTeam>> = prefs.followedTeams

    suspend fun toggleFollowTeam(team: FollowedTeam) = prefs.toggleFollowTeam(team)

    suspend fun setAppLanguage(language: AppLanguage) = prefs.setAppLanguage(language)

    suspend fun setAppTheme(theme: PlexoAppTheme) = prefs.setAppTheme(theme)

    suspend fun setNotificationsEnabled(enabled: Boolean) = prefs.setNotificationsEnabled(enabled)

    suspend fun setNotifMoviesEnabled(enabled: Boolean) = prefs.setNotifMoviesEnabled(enabled)

    suspend fun setNotifSeriesEnabled(enabled: Boolean) = prefs.setNotifSeriesEnabled(enabled)

    suspend fun setNotifNewMoviesEnabled(enabled: Boolean) = prefs.setNotifNewMoviesEnabled(enabled)

    suspend fun setNotifNewEpisodesEnabled(enabled: Boolean) = prefs.setNotifNewEpisodesEnabled(enabled)

    suspend fun setServerUpdateInterval(interval: ServerUpdateInterval) = prefs.setServerUpdateInterval(interval)

    suspend fun getEpisodesOnce(serverId: Long, seriesId: String): List<EpisodeItem> =
        dao.getEpisodesOnce(serverId, seriesId).map { it.toDomain() }

    suspend fun getEpisodeById(episodeId: String): EpisodeItem? = withContext(Dispatchers.IO) {
        dao.getEpisodeById(episodeId)?.toDomain()
    }

    suspend fun fetchChannelEpg(channel: MediaItem): List<com.example.model.EpgProgram> =
        withContext(Dispatchers.IO) {
            val server = dao.getServerById(channel.serverId) ?: return@withContext emptyList()
            if (server.isDemo) {
                return@withContext OpenDemoCatalog.buildDemoEpgForChannel(channel.id, channel.title)
            }
            if (!channel.id.startsWith("xtream_live_")) return@withContext emptyList()
            val streamId = channel.id.substringAfterLast('_')
            if (streamId.isBlank()) return@withContext emptyList()
            xtreamClient.fetchShortEpg(
                rawServerUrl = server.serverUrl,
                username = server.username,
                password = server.password,
                channelId = channel.id,
                streamId = streamId,
                limit = 4,
            )
        }

    suspend fun measureActiveServerLatency(serverId: Long, isArabic: Boolean): Long? =
        withContext(Dispatchers.IO) {
            val server = dao.getServerById(serverId) ?: return@withContext null
            if (server.isDemo) return@withContext 18L
            val ping = xtreamClient.measureServerPingMs(server.serverUrl, server.username, server.password)
            if (ping != null && ping <= 1500L) return@withContext ping

            val method = AuthMethod.entries.firstOrNull { it.name == server.authMethod }
            if (method == AuthMethod.USERNAME_PASSWORD && server.username.isNotBlank()) {
                val fasterUrl = xtreamClient.resolveHiddenServerUrl(server.username, server.password, isArabic).getOrNull()
                if (!fasterUrl.isNullOrBlank() && fasterUrl != server.serverUrl) {
                    val fasterPing = xtreamClient.measureServerPingMs(fasterUrl, server.username, server.password)
                    if (fasterPing != null && (ping == null || fasterPing < ping)) {
                        dao.insertServer(server.copy(serverUrl = fasterUrl, lastSyncedAt = System.currentTimeMillis()))
                        return@withContext fasterPing
                    }
                }
            }
            ping
        }

    suspend fun logoutServer() {
        prefs.setActiveServer(null)
        prefs.setActiveProfile(null)
    }

    companion object {
        fun shouldRunScheduledAutoSync(
            interval: ServerUpdateInterval,
            lastSyncMs: Long,
            nowMs: Long,
            isAppActivelyInUse: Boolean,
        ): Boolean {
            if (isAppActivelyInUse) return false
            if (interval == ServerUpdateInterval.MANUAL_ONLY || interval.hours <= 0) return false
            if (lastSyncMs <= 0L) return true
            val intervalMs = interval.hours.toLong() * 3_600_000L
            return (nowMs - lastSyncMs) >= intervalMs
        }

        fun filterNotificationMediaItems(
            items: List<MediaItemEntity>,
            masterEnabled: Boolean,
            moviesEnabled: Boolean,
            seriesEnabled: Boolean,
            newMoviesEnabled: Boolean,
            newEpisodesEnabled: Boolean,
        ): List<MediaItemEntity> {
            if (!masterEnabled) return emptyList()
            return items.filter { item ->
                when (item.type) {
                    MediaType.MOVIE.name -> moviesEnabled && newMoviesEnabled
                    MediaType.SERIES.name -> seriesEnabled && newEpisodesEnabled
                    else -> false
                }
            }
        }

        fun shouldEmitProgressiveCatalogUpdate(
            previousCount: Int,
            newCount: Int,
            elapsedMs: Long,
            delta: Int,
        ): Boolean {
            if (newCount <= 0 || delta <= 0) return false
            // Rapidly ramp from initial small batch (120) to meaningful catalog (~1500+) so sections populate fast
            if (previousCount < 2_000 && (newCount >= 1_500 || delta >= 400)) return true
            // Thereafter, refresh UI smoothly during large syncs without starving SQLite writes with overlapping reads
            return elapsedMs >= 3_500L && delta >= 3_000
        }

        internal const val DEFAULT_MEDIA_PAGE_SIZE = 900

        internal fun nextSmallerCursorPageSize(current: Int): Int = when {
            current > 250 -> 250
            current > 75 -> 75
            current > 1 -> 1
            else -> 1
        }

        internal fun isCursorWindowException(throwable: Throwable): Boolean {
            var cur: Throwable? = throwable
            var depth = 0
            while (cur != null && depth < 10) {
                val cls = cur.javaClass.name
                val msg = cur.message.orEmpty()
                if (cls.contains("SQLiteBlobTooBigException") ||
                    cls.contains("CursorWindowAllocationException") ||
                    (cur is IllegalStateException && msg.contains("CursorWindow", ignoreCase = true)) ||
                    msg.contains("Couldn't read row", ignoreCase = true)
                ) {
                    return true
                }
                cur = cur.cause
                depth++
            }
            return false
        }

        private val FRANCHISE_LEADING_NOISE = Regex("^(فيلم|مسلسل|film|movie|series)\\s+")
        private val FRANCHISE_TRAILING_YEAR = Regex("\\s+(19|20)\\d{2}$")
        private val FRANCHISE_LEADING_YEAR = Regex("^(19|20)\\d{2}\\s+")
        private val FRANCHISE_LEADING_ARTICLE = Regex("^(the|a|an)\\s+")
        private val FRANCHISE_TRAILING_SEQUEL = Regex(
            "\\s+(?:part|pt|chapter|ch|vol|volume|book|episode|ep|season|الجزء|جزء|ج)\\s*(?:\\d+|i{1,3}|iv|vi{0,3}|ix|x|one|two|three|four|five|six|seven|eight|nine|ten|الأول|الاول|الثاني|الثالث|الرابع|الخامس|السادس|السابع|الثامن|التاسع|العاشر)$"
        )
        private val FRANCHISE_TRAILING_ARABIC_ORDINAL = Regex(
            "\\s+(?:الأول|الاول|الثاني|الثالث|الرابع|الخامس|السادس|السابع|الثامن|التاسع|العاشر|ج\\d+)$"
        )
        private val FRANCHISE_TRAILING_NUMERAL = Regex(
            "\\s+(?:\\d{1,2}|ii|iii|iv|vi|vii|viii|ix)$"
        )
        private val FRANCHISE_SUBTITLE_SPLIT = Regex("\\s*[:\\-–—]\\s*")
        private val GENERIC_SINGLE_WORD_STOP = hashSetOf(
            "the", "love", "dark", "black", "white", "red", "blue", "dead", "life", "night",
            "day", "house", "story", "man", "woman", "war", "king", "queen", "last", "lost",
            "new", "old", "big", "bad", "good", "home", "world", "city", "girl", "boy", "blood",
            "fire", "ice", "star", "time", "secret", "game", "killer", "murder", "family", "angel",
            "قصة", "ليلة", "يوم", "حب", "حياة", "بيت", "عالم", "رجل", "امرأة", "امراة", "حرب", "ملك",
            "السر", "اللعبة", "العائلة", "المدينة", "الظلام", "النور", "الدم", "النار", "الوقت",
        )

        internal fun extractFranchiseBaseTitle(rawTitle: String): String {
            if (rawTitle.isBlank()) return ""
            // Split explicit subtitle separators (":", " - ", " – ") only when left side is meaningful
            val trimmed = rawTitle.trim()
            val subtitleParts = trimmed.split(FRANCHISE_SUBTITLE_SPLIT, limit = 2)
            val preClean = if (subtitleParts.size == 2) {
                val leftNorm = MediaGroupingUtils.normalizeGroupKey(subtitleParts[0])
                val hasLetter = leftNorm.any { it.isLetter() }
                val leftWords = leftNorm.split(' ').count { it.isNotBlank() }
                val rightLower = subtitleParts[1].lowercase(java.util.Locale.ROOT)
                val rightLooksLikeSequel = rightLower.startsWith("part") ||
                    rightLower.startsWith("chapter") ||
                    rightLower.startsWith("vol") ||
                    rightLower.startsWith("book") ||
                    rightLower.startsWith("episode") ||
                    rightLower.startsWith("the ") ||
                    rightLower.startsWith("الجزء") ||
                    rightLower.startsWith("القاضية")
                if (hasLetter && (leftWords >= 2 || rightLooksLikeSequel || (leftNorm.length >= 5 && leftNorm !in GENERIC_SINGLE_WORD_STOP))) {
                    subtitleParts[0]
                } else {
                    trimmed
                }
            } else {
                trimmed
            }

            var norm = MediaGroupingUtils.normalizeGroupKey(preClean)
            if (norm.any { it in '\u0600'..'\u06FF' }) {
                norm = com.example.data.translation.LocalMetadataTranslator.normalizeArabic(norm)
            }
            norm = norm.replace(Regex("\\s+"), " ").trim()
            norm = norm.replace(FRANCHISE_LEADING_NOISE, "")
            norm = norm.replace(FRANCHISE_LEADING_YEAR, "")
            repeat(2) {
                val next = norm.replace(FRANCHISE_TRAILING_YEAR, "").trim()
                if (next.length >= 3) norm = next
            }
            repeat(2) {
                val next = norm
                    .replace(FRANCHISE_TRAILING_SEQUEL, "")
                    .replace(FRANCHISE_TRAILING_ARABIC_ORDINAL, "")
                    .trim()
                if (next.length >= 3 && next.any { it.isLetter() }) norm = next
            }
            val withoutNum = norm.replace(FRANCHISE_TRAILING_NUMERAL, "").trim()
            if (withoutNum.length >= 3 && withoutNum.any { it.isLetter() }) {
                norm = withoutNum
            }
            val withoutArticle = norm.replace(FRANCHISE_LEADING_ARTICLE, "").trim()
            if (withoutArticle.length >= 4) {
                norm = withoutArticle
            }
            return norm.trim()
        }

        private fun isSameFranchiseMatch(targetBaseKeys: Set<String>, candidate: MediaItem): Boolean {
            val candKeys = ArrayList<String>(2)
            val c1 = extractFranchiseBaseTitle(candidate.title)
            if (c1.length >= 3) candKeys.add(c1)
            if (candidate.originalTitle.isNotBlank()) {
                val c2 = extractFranchiseBaseTitle(candidate.originalTitle)
                if (c2.length >= 3 && c2 != c1) candKeys.add(c2)
            }
            if (candKeys.isEmpty()) return false

            for (tk in targetBaseKeys) {
                for (ck in candKeys) {
                    if (ck == tk) return true
                    val shorter = if (tk.length <= ck.length) tk else ck
                    val longer = if (tk.length <= ck.length) ck else tk
                    if (shorter.length >= 5 && longer.startsWith("$shorter ")) {
                        val isMultiWord = shorter.contains(' ')
                        if (isMultiWord || shorter !in GENERIC_SINGLE_WORD_STOP) {
                            return true
                        }
                    }
                }
            }
            return false
        }
    }
}

private val COMMON_LANG_AR_EN = listOf("ar", "en")
private val COMMON_LANG_EN = listOf("en")
private val COMMON_LANG_AR = listOf("ar")

private fun fastSplitCsv(csv: String): List<String> {
    if (csv.isEmpty()) return emptyList()
    if (csv == "ar,en") return COMMON_LANG_AR_EN
    if (csv == "en") return COMMON_LANG_EN
    if (csv == "ar") return COMMON_LANG_AR
    if (!csv.contains(',')) {
        val t = csv.trim()
        return if (t.isEmpty()) emptyList() else listOf(t)
    }
    val out = ArrayList<String>(4)
    var start = 0
    val len = csv.length
    while (start <= len) {
        val comma = csv.indexOf(',', start)
        val end = if (comma == -1) len else comma
        val token = csv.substring(start, end).trim()
        if (token.isNotEmpty()) out.add(token)
        if (comma == -1) break
        start = comma + 1
    }
    return out
}

private fun MediaItemEntity.toDomain(): MediaItem = MediaItem(
    id = id,
    serverId = serverId,
    title = title,
    originalTitle = originalTitle,
    groupKey = groupKey,
    categoryName = categoryName,
    type = when (type) {
        "LIVE" -> MediaType.LIVE
        "SERIES" -> MediaType.SERIES
        else -> MediaType.MOVIE
    },
    streamUrl = PlexoPlayerFactory.sanitizePlayableUrl(streamUrl, isLive = type == "LIVE"),
    posterUrl = posterUrl,
    backdropUrl = backdropUrl,
    overview = overview,
    overviewAr = overviewAr,
    genres = fastSplitCsv(genresCsv),
    year = year,
    rating = rating,
    durationMinutes = durationMinutes,
    qualityLabel = qualityLabel,
    audioLanguages = fastSplitCsv(audioLanguagesCsv),
    subtitleLanguages = fastSplitCsv(subtitleLanguagesCsv),
    cast = fastSplitCsv(castCsv),
    director = director,
    addedTimestamp = addedTimestamp,
    seriesId = seriesId,
    containerExtension = containerExtension,
    serverOrder = serverOrder,
    trailerUrl = trailerUrl,
)

private fun MediaItem.toEntity(): MediaItemEntity = MediaItemEntity(
    id = id,
    serverId = serverId,
    title = title.take(500),
    originalTitle = originalTitle.take(500),
    groupKey = groupKey.take(300),
    categoryName = categoryName.take(300),
    type = type.name,
    streamUrl = streamUrl.take(2_048),
    posterUrl = posterUrl.take(2_048),
    backdropUrl = backdropUrl.take(2_048),
    overview = overview.take(2_000),
    overviewAr = overviewAr.take(2_000),
    genresCsv = genres.joinToString(",").take(500),
    year = year,
    rating = rating,
    durationMinutes = durationMinutes,
    qualityLabel = qualityLabel.take(100),
    audioLanguagesCsv = audioLanguages.joinToString(",").take(250),
    subtitleLanguagesCsv = subtitleLanguages.joinToString(",").take(250),
    castCsv = cast.joinToString(",").take(800),
    director = director.take(250),
    addedTimestamp = addedTimestamp,
    seriesId = seriesId,
    containerExtension = containerExtension.take(32),
    serverOrder = serverOrder,
    trailerUrl = trailerUrl.take(1_024),
)

private fun EpisodeEntity.toDomain(): EpisodeItem = EpisodeItem(
    id = id,
    seriesId = seriesId,
    seasonNumber = seasonNumber,
    episodeNumber = episodeNumber,
    title = title,
    overview = overview,
    durationMinutes = durationMinutes,
    streamUrl = PlexoPlayerFactory.sanitizePlayableUrl(streamUrl, isLive = false),
    stillUrl = stillUrl,
    qualityLabel = qualityLabel,
)
