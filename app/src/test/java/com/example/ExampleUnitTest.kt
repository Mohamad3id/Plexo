package com.example

import com.example.data.local.ServerConnectionEntity
import com.example.data.local.ServerExpiryState
import com.example.data.local.UserProfileEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.network.AppUpdateChecker
import com.example.data.network.ImdbArabicMetadataFetcher
import com.example.data.network.M3uParser
import com.example.data.network.MediaGroupingUtils
import com.example.data.network.OpenDemoCatalog
import com.example.data.network.WeatherLocationService
import com.example.data.network.WorldSportsService
import com.example.data.network.XtreamClient
import com.example.data.sync.PlexoPairingBundle
import com.example.data.sync.QrSyncManager
import com.example.data.translation.LocalMetadataTranslator
import com.example.localization.resolveStrings
import com.example.model.AppLanguage
import com.example.model.CatalogQuickFilter
import com.example.model.CatalogSortMode
import com.example.model.CategoryOrderHelper
import com.example.model.EpgProgram
import com.example.model.EpisodeItem
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.OriginRegion
import com.example.model.PicturePreset
import com.example.model.PlayerEngineMode
import com.example.model.PlexoAppTheme
import com.example.model.PlexoProfileMode
import com.example.model.RemoteColorAction
import com.example.model.RemoteColorButton
import com.example.model.RemoteColorShortcutsConfig
import com.example.model.SportCategory
import com.example.model.SubtitleColorOption
import com.example.model.SubtitleStyleConfig
import com.example.model.WeatherCondition
import com.example.data.PlexoRepository
import com.example.data.local.MediaItemEntity
import com.example.model.ServerUpdateInterval
import com.example.player.PlaybackEndedAction
import com.example.player.PlayerBackAction
import com.example.player.PlexoPlayerFactory
import com.example.player.QualityCap
import com.example.player.computeSeekTargetMs
import com.example.player.formatSeekDeltaBadge
import com.example.player.resolvePlaybackEndedAction
import com.example.player.resolvePlayerBackAction
import com.example.player.resolveProgressiveSeekDeltaMs
import com.example.player.resolveVodResumePositionMs
import com.example.player.shouldAcceptPolledPositionMs
import com.example.ui.state.CatalogCursorState
import com.example.ui.state.FavoritesCursorState
import com.example.ui.state.HomeCursorState
import com.example.ui.state.LiveTvCursorState
import com.example.ui.state.SettingsCursorState
import com.example.ui.state.SmartSearchCursorState
import com.example.ui.theme.PlexoThemeCatalog
import com.example.ui.theme.ThemeHomeLayout
import com.example.ui.theme.ThemeIconStyle
import com.example.ui.theme.ThemeNavPlacement
import com.example.update.InAppUpdateManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    private fun sampleItem(
        id: String,
        title: String,
        category: String,
        type: MediaType,
        genres: List<String>,
        year: Int = 2025,
        rating: Double = 8.0,
        addedTs: Long = 100L,
        serverOrder: Int = 0,
        overview: String = "English overview",
        overviewAr: String = "",
    ) = MediaItem(
        id = id,
        serverId = 1L,
        title = title,
        originalTitle = title,
        groupKey = title.lowercase(),
        categoryName = category,
        type = type,
        streamUrl = "https://example.com/$id.mp4",
        posterUrl = "",
        backdropUrl = "",
        overview = overview,
        overviewAr = overviewAr,
        genres = genres,
        year = year,
        rating = rating,
        durationMinutes = 95,
        qualityLabel = "4K UHD",
        audioLanguages = listOf("ar", "en"),
        subtitleLanguages = listOf("ar"),
        cast = listOf("Actor One"),
        director = "Director One",
        addedTimestamp = addedTs,
        seriesId = if (type == MediaType.SERIES) "s_$id" else "",
        containerExtension = "mp4",
        serverOrder = serverOrder,
    )

    @Test
    fun kidsProfileFilter_selectsOnlyKidsAndAnimeChannelsMoviesAndSeries() {
        val catalog = listOf(
            sampleItem("ch_kids", "Spacetoon Live", "قنوات الأطفال والأنيمي", MediaType.LIVE, listOf("Kids", "Anime")),
            sampleItem("ch_sport", "Sports HD", "قنوات الرياضة", MediaType.LIVE, listOf("Sports")),
            sampleItem("mov_anime", "Sky Heroes", "أفلام الأنيمي والكرتون", MediaType.MOVIE, listOf("Anime", "Cartoon")),
            sampleItem("mov_horror", "Dark Terror", "أفلام رعب", MediaType.MOVIE, listOf("Horror")),
            sampleItem("ser_kids", "أبطال الغابة", "مسلسلات الأطفال", MediaType.SERIES, listOf("Kids", "Animation")),
        )

        val kidsOnly = CategoryOrderHelper.filterForKidsProfile(catalog, isKidsMode = true)
        assertEquals(listOf("ch_kids", "mov_anime", "ser_kids"), kidsOnly.map { it.id })
    }

    @Test
    fun catalogSortAndFavoritesFilter_ordersCorrectly() {
        val items = listOf(
            sampleItem("m1", "Zebra Movie", "Action", MediaType.MOVIE, listOf("Action"), year = 2021, rating = 7.2, addedTs = 100L, serverOrder = 0),
            sampleItem("m2", "Alpha Movie", "Action", MediaType.MOVIE, listOf("Action"), year = 2026, rating = 9.4, addedTs = 500L, serverOrder = 1),
            sampleItem("m3", "Middle Movie", "Action", MediaType.MOVIE, listOf("Action"), year = 2024, rating = 8.1, addedTs = 300L, serverOrder = 2),
        )

        val latest = CategoryOrderHelper.applyCatalogSortAndFilter(
            items, CatalogSortMode.LATEST_ADDED, CatalogQuickFilter.ALL, emptySet(), "الكل", "الكل"
        )
        assertEquals(listOf("m2", "m3", "m1"), latest.map { it.id })

        val alpha = CategoryOrderHelper.applyCatalogSortAndFilter(
            items, CatalogSortMode.ALPHABETICAL, CatalogQuickFilter.ALL, emptySet(), "الكل", "الكل"
        )
        assertEquals(listOf("m2", "m3", "m1"), alpha.map { it.id })

        val favOnly = CategoryOrderHelper.applyCatalogSortAndFilter(
            items, CatalogSortMode.SERVER_ORDER, CatalogQuickFilter.FAVORITES, setOf("m1", "m3"), "الكل", "الكل"
        )
        assertEquals(listOf("m1", "m3"), favOnly.map { it.id })
    }

    @Test
    fun personalizedRecommendations_reactToWatchHistoryAndSearchInterests() {
        val sciFiHit = sampleItem("s1", "Galaxy Mission", "Sci-Fi", MediaType.MOVIE, listOf("Sci-Fi", "Action"), rating = 8.4)
        val horrorPick = sampleItem("h1", "Midnight Haunt", "Horror", MediaType.MOVIE, listOf("Horror"), rating = 8.9)
        val watched = listOf(
            WatchHistoryEntity(
                profileId = 1L,
                mediaId = "prev_scifi",
                title = "Other",
                posterUrl = "",
                streamUrl = "",
                mediaType = MediaType.MOVIE.name,
                positionMs = 1000L,
                durationMs = 5000L,
                lastWatchedAt = 100L,
            )
        )
        val picks = CategoryOrderHelper.buildPersonalizedRecommendations(
            visibleCatalog = listOf(horrorPick, sciFiHit),
            watchHistory = watched,
            favoriteIds = emptySet(),
            searchInterests = listOf("Sci-Fi", "Galaxy"),
        )
        assertEquals("s1", picks.first().id)
    }

    @Test
    fun arabicTranslator_synthesizesCleanArabicMetadataWithoutNotice() = runBlocking {
        val translator = LocalMetadataTranslator()
        val englishMovie = sampleItem(
            id = "en_1",
            title = "Space Odyssey",
            category = "Sci-Fi",
            type = MediaType.MOVIE,
            genres = listOf("Sci-Fi", "Adventure"),
            overview = "A deep space voyage to Jupiter.",
            overviewAr = "",
        )
        val localized = translator.localizeMetadata(englishMovie, targetArabic = true)
        assertTrue(localized.genres.contains("خيال علمي"))
        assertTrue(localized.overview.contains("فيلم"))
        assertFalse(localized.overview.contains("Firebase"))
        assertNull(localized.noticeMessage)
    }

    @Test
    fun netflixShowcaseHelpers_translateGenresAndBuildArabicMovieSynopsis() {
        val movie = sampleItem(
            id = "m_netflix",
            title = "Desert Storm",
            category = "Action",
            type = MediaType.MOVIE,
            genres = listOf("Action", "Thriller"),
            year = 2026,
            overview = "A high stakes desert chase.",
            overviewAr = "",
        )
        val genres = LocalMetadataTranslator.translateGenres(movie.genres, targetArabic = true)
        val synopsis = LocalMetadataTranslator.buildDisplaySynopsis(movie, targetArabic = true)

        assertEquals(listOf("أكشن", "إثارة"), genres)
        assertTrue(synopsis.contains("Desert Storm"))
        assertTrue(synopsis.contains("2026"))
        assertTrue(synopsis.contains("95"))
    }

    @Test
    fun playbackAttempts_generatesXtreamTsAndUserAgentFallbacks() {
        val attempts = PlexoPlayerFactory.buildPlaybackAttempts(
            streamUrl = "http://panel.example:8080/live/user1/pass1/4501.m3u8",
            isLive = true,
            isOffline = false,
        )
        assertTrue(attempts.any { it.userAgent == PlexoPlayerFactory.UA_IPTV_SMARTERS })
        assertTrue(attempts.any { it.userAgent == PlexoPlayerFactory.UA_VLC })
        assertTrue(attempts.any { it.streamUrl == "http://panel.example:8080/live/user1/pass1/4501.ts" })
        assertTrue(attempts.any { it.streamUrl == "http://panel.example:8080/user1/pass1/4501" })
    }

    @Test
    fun epgProgram_calculatesProgressAndDemoSchedule() {
        val now = 1_700_000_000_000L
        val prog = EpgProgram(
            id = "epg_1",
            channelId = "ch_demo_1",
            title = "Live Match",
            description = "Championship",
            startTimeMs = now - 30 * 60_000L,
            endTimeMs = now + 30 * 60_000L,
        )
        assertTrue(prog.isCurrentAt(now))
        assertEquals(0.5f, prog.progressAt(now), 0.01f)

        val demoSchedule = OpenDemoCatalog.buildDemoEpgForChannel("ch_demo_1", "Sports")
        assertTrue(demoSchedule.size >= 2)
        val style = SubtitleStyleConfig(fontSizeSp = 22f, colorOption = SubtitleColorOption.GOLD)
        assertEquals(22f, style.fontSizeSp, 0.01f)
    }

    @Test
    fun unifiedOriginAndGenreFilter_matchesArabicAsianIndianForeignCorrectly() {
        val items = listOf(
            sampleItem("ar_1", "الحفرة المصرية", "أفلام عربي", MediaType.MOVIE, listOf("Drama")),
            sampleItem("in_1", "Pathaan", "Bollywood Hindi", MediaType.MOVIE, listOf("Action")),
            sampleItem("as_1", "Squid Game", "مسلسلات كورية وآسيوية", MediaType.SERIES, listOf("Thriller")),
            sampleItem("en_1", "Dune", "English Movies", MediaType.MOVIE, listOf("Sci-Fi")),
        )

        val arabicOnly = CategoryOrderHelper.applyCatalogSortAndFilter(
            items = items,
            sortMode = CatalogSortMode.SERVER_ORDER,
            quickFilter = CatalogQuickFilter.ALL,
            favoriteIds = emptySet(),
            selectedCategory = "الكل",
            allLabel = "الكل",
            originFilter = OriginRegion.ARABIC,
        )
        assertEquals(listOf("ar_1"), arabicOnly.map { it.id })

        val indianOnly = CategoryOrderHelper.applyCatalogSortAndFilter(
            items = items,
            sortMode = CatalogSortMode.SERVER_ORDER,
            quickFilter = CatalogQuickFilter.ALL,
            favoriteIds = emptySet(),
            selectedCategory = "الكل",
            allLabel = "الكل",
            originFilter = OriginRegion.INDIAN,
        )
        assertEquals(listOf("in_1"), indianOnly.map { it.id })

        val asianOnly = CategoryOrderHelper.applyCatalogSortAndFilter(
            items = items,
            sortMode = CatalogSortMode.SERVER_ORDER,
            quickFilter = CatalogQuickFilter.ALL,
            favoriteIds = emptySet(),
            selectedCategory = "الكل",
            allLabel = "الكل",
            originFilter = OriginRegion.ASIAN,
        )
        assertEquals(listOf("as_1"), asianOnly.map { it.id })

        val foreignOnly = CategoryOrderHelper.applyCatalogSortAndFilter(
            items = items,
            sortMode = CatalogSortMode.SERVER_ORDER,
            quickFilter = CatalogQuickFilter.ALL,
            favoriteIds = emptySet(),
            selectedCategory = "الكل",
            allLabel = "الكل",
            originFilter = OriginRegion.FOREIGN,
        )
        assertEquals(listOf("en_1"), foreignOnly.map { it.id })
    }

    @Test
    fun serverExpiryState_classifiesActiveExpiringSoonAndExpiredAndBindsCodeServer() {
        assertEquals("http://amlive.cc:80", XtreamClient.ACTIVATION_CODE_SERVER)
        val now = 1_750_000_000_000L
        val active = ServerConnectionEntity(
            name = "Active",
            authMethod = "XTREAM",
            serverUrl = "http://amlive.cc:80",
            username = "u",
            password = "p",
            activationCode = "",
            m3uUrl = "",
            expDateMs = now + 30L * 24L * 3600L * 1000L,
            accountStatus = "Active",
        )
        val soon = active.copy(expDateMs = now + 3L * 24L * 3600L * 1000L)
        val expiredByDate = active.copy(expDateMs = now - 10_000L)
        val expiredByStatus = active.copy(expDateMs = now + 30L * 24L * 3600L * 1000L, accountStatus = "Expired")

        assertEquals(ServerExpiryState.ACTIVE, active.expiryState(now))
        assertEquals(ServerExpiryState.EXPIRING_SOON, soon.expiryState(now))
        assertEquals(ServerExpiryState.EXPIRED, expiredByDate.expiryState(now))
        assertEquals(ServerExpiryState.EXPIRED, expiredByStatus.expiryState(now))
    }

    @Test
    fun qrSyncManager_generatesCompactCrispQrMatrixAndDetectsTvReceiveEndpoint() {
        val url = "http://192.168.1.45:41234${QrSyncManager.TV_LOGIN_PATH}"
        assertTrue(QrSyncManager.isTvReceiveEndpoint(url))
        assertFalse(QrSyncManager.isTvReceiveEndpoint("plexo://sync?data=abc"))

        val matrix = QrSyncManager.generateQrMatrix(url)
        assertTrue(matrix != null && matrix.size in 21..60)
        assertEquals(matrix!!.size * matrix.size, matrix.modules.size)
        assertTrue(matrix.modules.any { it })
        assertTrue(matrix.modules.any { !it })
    }

    @Test
    fun weatherWmoMapping_andPlayerEngineDefaults_areAccurate() {
        assertEquals(WeatherCondition.CLEAR, WeatherLocationService.mapWmoCode(0))
        assertEquals(WeatherCondition.CLOUDY, WeatherLocationService.mapWmoCode(3))
        assertEquals(WeatherCondition.FOG, WeatherLocationService.mapWmoCode(45))
        assertEquals(WeatherCondition.RAIN, WeatherLocationService.mapWmoCode(61))
        assertEquals(WeatherCondition.SNOW, WeatherLocationService.mapWmoCode(73))
        assertEquals(WeatherCondition.STORM, WeatherLocationService.mapWmoCode(95))
        assertEquals(PlayerEngineMode.AUTO, PlayerEngineMode.entries.first())
        assertTrue(PlayerEngineMode.ULTRA_4K in PlayerEngineMode.entries)
        assertTrue(PlayerEngineMode.EXOPLAYER in PlayerEngineMode.entries)
        assertTrue(PlayerEngineMode.SYSTEM in PlayerEngineMode.entries)
        assertTrue(PlayerEngineMode.VLC in PlayerEngineMode.entries)
    }

    @Test
    fun bilingualGenreFilter_andPickedSplit_workCorrectly() {
        val mDramaAr = sampleItem("m_drama_ar", "فيلم درامي", "أفلام دراما عربية", MediaType.MOVIE, listOf("دراما"), rating = 8.9)
        val mActionEn = sampleItem("m_action_en", "Strike Force", "Action Movies", MediaType.MOVIE, listOf("Action"), rating = 8.4)
        val mHorrorAr = sampleItem("m_horror_ar", "المنزل المسكون", "أفلام رعب", MediaType.MOVIE, listOf("رعب"), rating = 7.9)
        val sDrama = sampleItem("s_drama", "حكاية حب", "مسلسلات دراما", MediaType.SERIES, listOf("دراما"), rating = 9.1)
        val chLive = sampleItem("c_live", "News HD", "أخبار", MediaType.LIVE, listOf("News"))

        assertTrue(CategoryOrderHelper.matchesGenre(mDramaAr, "Drama"))
        assertFalse(CategoryOrderHelper.matchesGenre(mDramaAr, "Horror"))
        assertTrue(CategoryOrderHelper.matchesGenre(mActionEn, "Action"))
        assertTrue(CategoryOrderHelper.matchesGenre(mHorrorAr, "Horror"))

        val moviesOnlyDrama = CategoryOrderHelper.applyCatalogSortAndFilter(
            items = listOf(mDramaAr, mActionEn, mHorrorAr),
            sortMode = CatalogSortMode.SERVER_ORDER,
            quickFilter = CatalogQuickFilter.ALL,
            favoriteIds = emptySet(),
            selectedCategory = "الكل",
            allLabel = "الكل",
            genreFilter = "Drama",
        )
        assertEquals(listOf("m_drama_ar"), moviesOnlyDrama.map { it.id })

        val fullCatalog = listOf(mDramaAr, mActionEn, mHorrorAr, sDrama, chLive)
        val pickedMov = CategoryOrderHelper.buildPickedMovies(fullCatalog, emptyList(), emptySet(), emptyList())
        val pickedSer = CategoryOrderHelper.buildPickedSeries(fullCatalog, emptyList(), emptySet(), emptyList())
        assertTrue(pickedMov.isNotEmpty() && pickedMov.all { it.type == MediaType.MOVIE })
        assertTrue(pickedSer.isNotEmpty() && pickedSer.all { it.type == MediaType.SERIES })
    }

    @Test
    fun appUpdateChecker_detectsVersionCodeSemVerAndRollingLatestTimestamps() {
        assertEquals("1.2.4", AppUpdateChecker.extractSemVerString("v1.2.4-hotfix"))
        assertTrue(AppUpdateChecker.compareSemanticVersions("1.2.0", "1.1.9") > 0)
        assertEquals(0, AppUpdateChecker.compareSemanticVersions("1.1.0", "1.1"))
        assertTrue(AppUpdateChecker.parseIsoUtcMillis("2026-12-08T10:15:30Z") > 0L)

        // Higher versionCode should always trigger update
        val byCode = AppUpdateChecker.evaluateUpdate(
            currentVersionName = "1.1.0",
            currentVersionCode = 2,
            localBuildEpochMs = 1_796_764_353_000L,
            remoteVersionName = "1.1.5",
            remoteVersionCode = 105,
            releaseTag = "latest",
            downloadUrl = "https://github.com/Mohamad3id/Plexo/releases/latest/download/Plexo-latest.apk",
            releaseNotes = "Bug fixes",
            assetUpdatedAtMs = 1_796_764_353_000L,
        )
        assertTrue(byCode.isUpdateAvailable)
        assertEquals("1.1.5", byCode.latestVersionName)

        // Higher semver with null remoteVersionCode should trigger update
        val bySemVer = AppUpdateChecker.evaluateUpdate(
            currentVersionName = "1.1.0",
            currentVersionCode = 2,
            localBuildEpochMs = 1_796_764_353_000L,
            remoteVersionName = "v1.2.0",
            remoteVersionCode = null,
            releaseTag = "v1.2.0",
            downloadUrl = "https://github.com/Mohamad3id/Plexo/releases/latest/download/Plexo-latest.apk",
            releaseNotes = "",
            assetUpdatedAtMs = 0L,
        )
        assertTrue(bySemVer.isUpdateAvailable)

        // Same versionCode + old asset timestamp should NOT trigger update
        val sameBuild = AppUpdateChecker.evaluateUpdate(
            currentVersionName = "1.1.5",
            currentVersionCode = 105,
            localBuildEpochMs = 1_796_764_353_000L,
            remoteVersionName = "1.1.5",
            remoteVersionCode = 105,
            releaseTag = "latest",
            downloadUrl = "https://github.com/Mohamad3id/Plexo/releases/latest/download/Plexo-latest.apk",
            releaseNotes = "",
            assetUpdatedAtMs = 1_796_764_353_000L,
        )
        assertFalse(sameBuild.isUpdateAvailable)

        // Legacy rolling release without semver/code should detect when asset is >12 min newer
        val rollingNewer = AppUpdateChecker.evaluateUpdate(
            currentVersionName = "1.1.0",
            currentVersionCode = 2,
            localBuildEpochMs = 1_796_764_353_000L,
            remoteVersionName = "latest",
            remoteVersionCode = null,
            releaseTag = "latest",
            downloadUrl = "https://github.com/Mohamad3id/Plexo/releases/latest/download/Plexo-latest.apk",
            releaseNotes = "",
            assetUpdatedAtMs = 1_796_764_353_000L + 20 * 60_000L,
        )
        assertTrue(rollingNewer.isUpdateAvailable)

        // Unified build 300 (1.4.0) must NOT falsely offer downgrade to legacy CI build 105
        val noFalseDowngrade = AppUpdateChecker.evaluateUpdate(
            currentVersionName = "1.4.0",
            currentVersionCode = 300,
            localBuildEpochMs = 1_797_157_914_000L,
            remoteVersionName = "1.2.5",
            remoteVersionCode = 105,
            releaseTag = "latest",
            downloadUrl = "https://github.com/Mohamad3id/Plexo/releases/latest/download/Plexo-latest.apk",
            releaseNotes = "",
            assetUpdatedAtMs = 1_797_157_914_000L + 99_999_999L,
        )
        assertFalse(noFalseDowngrade.isUpdateAvailable)

        // Unified build 300 upgrades cleanly to CI build 305 (1.4.5)
        val unifiedUpgrade = AppUpdateChecker.evaluateUpdate(
            currentVersionName = "1.4.0",
            currentVersionCode = 300,
            localBuildEpochMs = 1_797_157_914_000L,
            remoteVersionName = "1.4.5",
            remoteVersionCode = 305,
            releaseTag = "latest",
            downloadUrl = "https://github.com/Mohamad3id/Plexo/releases/latest/download/Plexo-latest.apk",
            releaseNotes = "",
            assetUpdatedAtMs = 1_797_157_914_000L,
        )
        assertTrue(unifiedUpgrade.isUpdateAvailable)

        // Device ABI selection picks smallest matching ABI APK and falls back to Plexo-latest.apk
        val assets = listOf(
            "Plexo-latest.apk" to "https://example.com/Plexo-latest.apk",
            "Plexo-arm64-v8a.apk" to "https://example.com/Plexo-arm64-v8a.apk",
            "Plexo-armeabi-v7a.apk" to "https://example.com/Plexo-armeabi-v7a.apk",
        )
        assertEquals(
            "https://example.com/Plexo-arm64-v8a.apk",
            AppUpdateChecker.selectBestApkAsset(assets, listOf("arm64-v8a", "armeabi-v7a"))?.second,
        )
        assertEquals(
            "https://example.com/Plexo-armeabi-v7a.apk",
            AppUpdateChecker.selectBestApkAsset(assets, listOf("armeabi-v7a"))?.second,
        )
        assertEquals(
            "https://example.com/Plexo-latest.apk",
            AppUpdateChecker.selectBestApkAsset(assets, listOf("x86_64"))?.second,
        )
    }

    @Test
    fun remoteColorShortcuts_defaultsAndUpdates_workAcrossAllButtons() {
        val defaults = RemoteColorShortcutsConfig()
        assertEquals(RemoteColorAction.OPEN_LIVE_TV, defaults.actionFor(RemoteColorButton.RED))
        assertEquals(RemoteColorAction.TOGGLE_FAVORITE, defaults.actionFor(RemoteColorButton.GREEN))
        assertEquals(RemoteColorAction.OPEN_SEARCH, defaults.actionFor(RemoteColorButton.YELLOW))
        assertEquals(RemoteColorAction.OPEN_SETTINGS, defaults.actionFor(RemoteColorButton.BLUE))

        val updated = defaults
            .withAction(RemoteColorButton.RED, RemoteColorAction.SWITCH_PLAYER_ENGINE)
            .withAction(RemoteColorButton.GREEN, RemoteColorAction.OPEN_MOVIES)
            .withAction(RemoteColorButton.YELLOW, RemoteColorAction.TOGGLE_LANGUAGE)
            .withAction(RemoteColorButton.BLUE, RemoteColorAction.NONE)

        assertEquals(RemoteColorAction.SWITCH_PLAYER_ENGINE, updated.actionFor(RemoteColorButton.RED))
        assertEquals(RemoteColorAction.OPEN_MOVIES, updated.actionFor(RemoteColorButton.GREEN))
        assertEquals(RemoteColorAction.TOGGLE_LANGUAGE, updated.actionFor(RemoteColorButton.YELLOW))
        assertEquals(RemoteColorAction.NONE, updated.actionFor(RemoteColorButton.BLUE))
        assertEquals(13, RemoteColorAction.entries.size)
    }

    @Test
    fun appThemesCatalog_providesTwelveDistinctStreamingPalettesAndShapes() {
        assertEquals(14, PlexoAppTheme.entries.size)
        assertEquals(PlexoAppTheme.entries.toSet(), PlexoThemeCatalog.allThemes.map { it.id }.toSet())
        val primaries = PlexoThemeCatalog.allThemes.map { it.primary }.toSet()
        val shapesSet = PlexoThemeCatalog.allThemes.map { it.shapes.medium }.toSet()
        assertTrue(primaries.size >= 9)
        assertTrue(shapesSet.size >= 4)
        assertEquals("AQUA 4K", PlexoThemeCatalog.modernCinema.badgeLabel)
        assertEquals("AQUA 4K", PlexoThemeCatalog.netflixCinema.badgeLabel)
        assertEquals("PRIME", PlexoThemeCatalog.primeVideo.badgeLabel)
        assertEquals("VIP", PlexoThemeCatalog.shahidVip.badgeLabel)
        assertEquals("D+ 4K", PlexoThemeCatalog.disneyPlus.badgeLabel)
        assertEquals(ThemeNavPlacement.SIDE_RAIL, PlexoThemeCatalog.symbolVertical.navPlacement)
        assertTrue(PlexoThemeCatalog.symbolVertical.iconOnlyNavButtons)
    }

    @Test
    fun strictKidsMode_blocksHorrorAndGenericFamilyLeaks_whilePreservingServerOrderAndCategoryLatest() {
        val catalog = listOf(
            sampleItem("leak_fam", "Family Drama", "أفلام عائلي", MediaType.MOVIE, listOf("Drama"), addedTs = 900L, serverOrder = 100),
            sampleItem("leak_horror", "Cartoon Scary", "أفلام كرتون ورعب", MediaType.MOVIE, listOf("Kids", "Horror"), addedTs = 950L, serverOrder = 200),
            sampleItem("kids_mov_1", "Toy Adventure", "أفلام أطفال", MediaType.MOVIE, listOf("Kids", "Animation"), addedTs = 300L, serverOrder = 20_005),
            sampleItem("kids_mov_2", "Toy Sequel", "أفلام أطفال", MediaType.MOVIE, listOf("Kids", "Animation"), addedTs = 800L, serverOrder = 20_006),
            sampleItem("anime_1", "Sky Ninja", "أنيمي", MediaType.MOVIE, listOf("Anime"), addedTs = 400L, serverOrder = 5_001),
            sampleItem("kids_tv", "MBC3", "قنوات أطفال", MediaType.LIVE, listOf("Kids"), addedTs = 200L, serverOrder = 1_001),
        )

        val kidsOnly = CategoryOrderHelper.filterForKidsProfile(catalog, isKidsMode = true)
        assertEquals(listOf("kids_mov_1", "kids_mov_2", "anime_1", "kids_tv"), kidsOnly.map { it.id })

        // Server category order follows lowest serverOrder even if alphabetical or timestamp differs
        val cats = CategoryOrderHelper.extractServerCategories(kidsOnly, MediaType.MOVIE)
        assertEquals(listOf("أنيمي", "أفلام أطفال"), cats)

        val latestKidsMovies = CategoryOrderHelper.latestAddedInCategory(kidsOnly, "أفلام أطفال", "الكل", limit = 10)
        assertEquals(listOf("kids_mov_2", "kids_mov_1"), latestKidsMovies.map { it.id })
    }

    @Test
    fun bilingualSearchAndNameTranslation_matchesArabicQueriesToEnglishTitlesAndActors() {
        val matrix = sampleItem(
            id = "m_matrix",
            title = "The Matrix",
            category = "Action Movies",
            type = MediaType.MOVIE,
            genres = listOf("Sci-Fi", "Action"),
        ).copy(
            cast = listOf("Keanu Reeves", "Laurence Fishburne"),
            director = "Christopher Nolan",
        )
        val batman = sampleItem(
            id = "m_batman",
            title = "The Batman",
            category = "Action",
            type = MediaType.MOVIE,
            genres = listOf("Action"),
        )
        val arabicFilm = sampleItem(
            id = "m_ar",
            title = "الفيل الأزرق",
            category = "أفلام عربية",
            type = MediaType.MOVIE,
            genres = listOf("دراما"),
        ).copy(cast = listOf("كريم عبد العزيز"))

        assertTrue(LocalMetadataTranslator.matchesBilingualSearch(matrix, "ماتريكس"))
        assertTrue(LocalMetadataTranslator.matchesBilingualSearch(matrix, "كيانو ريفز"))
        assertTrue(LocalMetadataTranslator.matchesBilingualSearch(batman, "باتمان"))
        assertTrue(LocalMetadataTranslator.matchesBilingualSearch(arabicFilm, "Karim Abdel Aziz"))
        assertTrue(LocalMetadataTranslator.matchesBilingualPerson("Tom Cruise", "توم كروز"))
        assertTrue(LocalMetadataTranslator.matchesBilingualPerson("عادل إمام", "Adel Imam"))
        assertFalse(LocalMetadataTranslator.matchesBilingualSearch(batman, "كوميدي"))

        val translatedEnActor = LocalMetadataTranslator.translateBilingualName("Tom Cruise", targetArabic = true)
        assertTrue(translatedEnActor.contains("توم كروز") && translatedEnActor.contains("Tom Cruise"))

        // Pre-indexed Smart Search people + title matching
        val index = LocalMetadataTranslator.prepareCatalogSearchIndex(listOf(matrix, batman, arabicFilm))
        assertEquals(3, index.docs.size)
        assertTrue(index.people.any { it.rawName == "Keanu Reeves" })
        assertTrue(index.people.any { it.rawName == "كريم عبد العزيز" })
        val keanuCompiled = LocalMetadataTranslator.compileSearchQuery("كيانو ريفز")
        val matchedPeople = index.people.filter { keanuCompiled.scorePerson(it) > 0 }.map { it.rawName }
        assertTrue(matchedPeople.contains("Keanu Reeves"))
        val karimCompiled = LocalMetadataTranslator.compileSearchQuery("Karim Abdel Aziz")
        assertTrue(index.people.any { it.rawName == "كريم عبد العزيز" && karimCompiled.scorePerson(it) > 0 })
    }

    @Test
    fun ultraHdrAnd8kSupport_qualityRanksAndOriginSimilarityWorkCorrectly() {
        assertEquals(7680, QualityCap.UHD_8K.maxWidth)
        assertEquals(4320, QualityCap.UHD_8K.maxHeight)
        assertEquals(5, MediaGroupingUtils.qualityRank("8K UHD"))
        assertEquals(4, MediaGroupingUtils.qualityRank("4K UHD"))
        assertTrue(PicturePreset.ULTRA_HDR.contrast > PicturePreset.STANDARD.contrast)
        assertTrue(PicturePreset.ULTRA_HDR.saturation > PicturePreset.STANDARD.saturation)

        val foreignAction = sampleItem("f1", "John Wick", "English Movies", MediaType.MOVIE, listOf("Action"), year = 2024, rating = 8.5)
            .copy(cast = listOf("Jackie Chan", "Keanu Reeves"))
        val arabicDrama = sampleItem("a1", "أحمد", "أفلام عربية", MediaType.MOVIE, listOf("Drama"), year = 2024, rating = 7.9)
        assertEquals(OriginRegion.FOREIGN, CategoryOrderHelper.detectOrigin(foreignAction))
        assertEquals(OriginRegion.ARABIC, CategoryOrderHelper.detectOrigin(arabicDrama))

        assertTrue(LocalMetadataTranslator.matchesBilingualSearch(foreignAction, "جاكي شان"))
        assertTrue(LocalMetadataTranslator.matchesBilingualSearch(foreignAction, "2024"))
        assertTrue(LocalMetadataTranslator.matchesBilingualSearch(foreignAction, "8.5"))
    }

    @Test
    fun resolutionLabelFormatting_mapsActualDimensionsAccurately() {
        assertEquals("8K UHD", MediaGroupingUtils.formatResolutionLabel(7680, 4320))
        assertEquals("4K UHD", MediaGroupingUtils.formatResolutionLabel(3840, 2160))
        assertEquals("2K QHD", MediaGroupingUtils.formatResolutionLabel(2560, 1440))
        assertEquals("1080p FHD", MediaGroupingUtils.formatResolutionLabel(1920, 1080))
        assertEquals("720p HD", MediaGroupingUtils.formatResolutionLabel(1280, 720))
        assertEquals("480p SD", MediaGroupingUtils.formatResolutionLabel(854, 480))
        assertEquals("HD 720p", MediaGroupingUtils.formatResolutionLabel(0, 0))
    }

    @Test
    fun preparedSearchIndex_andStrictKidsBouquetFilter_workQuicklyAndAccurately() {
        val items = listOf(
            sampleItem("m_wick", "John Wick", "English Movies", MediaType.MOVIE, listOf("Action"))
                .copy(cast = listOf("Keanu Reeves"), director = "Chad Stahelski"),
            sampleItem("m_cartoon_in_action", "Dark Knight", "أفلام أكشن", MediaType.MOVIE, listOf("Action", "Cartoon")),
            sampleItem("m_kids_cat", "Toy Story", "باقة كرتون وانميشن", MediaType.MOVIE, listOf("Family")),
            sampleItem("c_anime", "Anime Live", "Anime & Animation Channels", MediaType.LIVE, listOf("Entertainment")),
        )

        val index = LocalMetadataTranslator.prepareSearchIndex(items)
        val compiledKeanu = LocalMetadataTranslator.compileSearchQuery("كيانو ريفز")
        val compiledMatched = index.filter { compiledKeanu.matchesPrepared(it) }.map { it.item.id }
        assertEquals(listOf("m_wick"), compiledMatched)

        val kidsFiltered = CategoryOrderHelper.filterForKidsProfile(items, isKidsMode = true)
        assertEquals(listOf("m_kids_cat", "c_anime"), kidsFiltered.map { it.id })
    }

    @Test
    fun themesCatalog_differentiatesNavPlacementsIconStylesAndHomeLayouts() {
        val navPlacements = PlexoThemeCatalog.allThemes.map { it.navPlacement }.toSet()
        val iconStyles = PlexoThemeCatalog.allThemes.map { it.iconStyle }.toSet()
        val homeLayouts = PlexoThemeCatalog.allThemes.map { it.homeLayout }.toSet()

        assertEquals(ThemeNavPlacement.entries.toSet(), navPlacements)
        assertTrue(iconStyles.size >= 3)
        assertEquals(ThemeHomeLayout.entries.toSet(), homeLayouts)
    }

    @Test
    fun inAppUpdateVerification_checksZipMagicAbiVersionAndSignatures() {
        assertTrue(InAppUpdateManager.isZipMagicValid(byteArrayOf(0x50, 0x4B, 0x03, 0x04)))
        assertFalse(InAppUpdateManager.isZipMagicValid("<html".toByteArray()))

        val valid = InAppUpdateManager.evaluateArchiveMetadata(
            expectedPackageName = "com.aistudio.plexo.m3d9kx",
            archivePackageName = "com.aistudio.plexo.m3d9kx",
            currentVersionCode = 108L,
            archiveVersionCode = 300L,
            archiveVersionName = "1.4.0",
            installedCertDigests = setOf("562514ea650982993f043ba81d620e6bb9651511a59a41692f3fbf027569dc1e"),
            archiveCertDigests = setOf("562514ea650982993f043ba81d620e6bb9651511a59a41692f3fbf027569dc1e"),
            archiveAbis = setOf("arm64-v8a"),
            deviceAbis = listOf("arm64-v8a", "armeabi-v7a"),
        )
        assertTrue(valid.isValid)
        assertFalse(valid.isDowngrade)

        val mismatchSig = InAppUpdateManager.evaluateArchiveMetadata(
            expectedPackageName = "com.aistudio.plexo.m3d9kx",
            archivePackageName = "com.aistudio.plexo.m3d9kx",
            currentVersionCode = 108L,
            archiveVersionCode = 300L,
            archiveVersionName = "1.4.0",
            installedCertDigests = setOf("abc1230000111122223333444455556666"),
            archiveCertDigests = setOf("562514ea650982993f043ba81d620e6bb9651511a59a41692f3fbf027569dc1e"),
            archiveAbis = setOf("arm64-v8a"),
            deviceAbis = listOf("arm64-v8a"),
        )
        assertFalse(mismatchSig.isValid)
        assertTrue(mismatchSig.isSignatureMismatch)
        assertFalse(mismatchSig.isDowngrade)
        assertTrue(mismatchSig.errorReasonEn.contains("562514EA"))

        val downgrade = InAppUpdateManager.evaluateArchiveMetadata(
            expectedPackageName = "com.aistudio.plexo.m3d9kx",
            archivePackageName = "com.aistudio.plexo.m3d9kx",
            currentVersionCode = 300L,
            archiveVersionCode = 108L,
            archiveVersionName = "1.2.8",
            installedCertDigests = setOf("abc123"),
            archiveCertDigests = setOf("abc123"),
            archiveAbis = setOf("arm64-v8a"),
            deviceAbis = listOf("arm64-v8a"),
        )
        assertFalse(downgrade.isValid)
        assertFalse(downgrade.isSignatureMismatch)
        assertTrue(downgrade.isDowngrade)

        val wrongAbi = InAppUpdateManager.evaluateArchiveMetadata(
            expectedPackageName = "com.aistudio.plexo.m3d9kx",
            archivePackageName = "com.aistudio.plexo.m3d9kx",
            currentVersionCode = 300L,
            archiveVersionCode = 305L,
            archiveVersionName = "1.4.5",
            installedCertDigests = setOf("abc123"),
            archiveCertDigests = setOf("abc123"),
            archiveAbis = setOf("arm64-v8a"),
            deviceAbis = listOf("x86_64"),
        )
        assertFalse(wrongAbi.isValid)
    }

    @Test
    fun scoredSmartSearch_ranksTitleAndBilingualMatchesHigherThanWeakMatches() {
        val exactMatch = sampleItem("m_exact", "Jackie Chan Stunt Master", "Action", MediaType.MOVIE, listOf("Action"))
        val actorMatch = sampleItem("m_actor", "Rush Hour", "Comedy Action", MediaType.MOVIE, listOf("Action"))
            .copy(cast = listOf("Jackie Chan", "Chris Tucker"))
        val categoryOnly = sampleItem(
            "m_category",
            "City Warriors",
            "Jackie Chan Classics",
            MediaType.MOVIE,
            listOf("Action"),
        )

        val index = LocalMetadataTranslator.prepareSearchIndex(listOf(categoryOnly, actorMatch, exactMatch))
        val compiled = LocalMetadataTranslator.compileSearchQuery("جاكي شان")
        val ranked = index
            .mapNotNull { doc ->
                val s = compiled.scorePrepared(doc)
                if (s > 0) doc.item.id to s else null
            }
            .sortedByDescending { it.second }
            .map { it.first }

        assertEquals(listOf("m_exact", "m_actor", "m_category"), ranked)
    }

    @Test
    fun largeCatalogSearchAndRecommendations_completeRapidlyWithoutOomOrOverlap() {
        val largeCatalog = (1..12_000).map { idx ->
            sampleItem(
                id = "large_$idx",
                title = if (idx == 9500) "Desert Hawk Special" else "Cinema Title $idx",
                category = if (idx % 2 == 0) "Action" else "Drama",
                type = if (idx % 3 == 0) MediaType.SERIES else MediaType.MOVIE,
                genres = listOf(if (idx % 2 == 0) "Action" else "Drama"),
                year = 2015 + (idx % 12),
                rating = 6.0 + (idx % 40) / 10.0,
                addedTs = idx.toLong(),
                serverOrder = idx,
            )
        }

        val index = LocalMetadataTranslator.prepareSearchIndex(largeCatalog)
        val compiled = LocalMetadataTranslator.compileSearchQuery("Desert Hawk")
        val hits = index.filter { compiled.matchesPrepared(it) }.map { it.item.id }
        assertEquals(listOf("large_9500"), hits)

        val picks = CategoryOrderHelper.buildPersonalizedRecommendations(
            visibleCatalog = largeCatalog,
            watchHistory = emptyList(),
            favoriteIds = setOf("large_9500"),
            searchInterests = listOf("Action"),
            limit = 20,
        )
        assertEquals(20, picks.size)
        assertTrue(picks.none { it.id == "large_9500" })
    }

    @Test
    fun episodeIsolation_separatesSeriesSeasonsAndOrdersDeterministically() {
        val epS2E1 = EpisodeItem(
            id = "xtream_ep_1_seriesA_s2_e1_101",
            seriesId = "seriesA",
            seasonNumber = 2,
            episodeNumber = 1,
            title = "S02E01 Return",
            overview = "",
            stillUrl = "",
            streamUrl = "https://example.com/101.mp4",
            durationMinutes = 48,
        )
        val epS1E2 = EpisodeItem(
            id = "xtream_ep_1_seriesA_s1_e2_102",
            seriesId = "seriesA",
            seasonNumber = 1,
            episodeNumber = 2,
            title = "S01E02 Second",
            overview = "",
            stillUrl = "",
            streamUrl = "https://example.com/102.mp4",
            durationMinutes = 45,
        )
        val epOtherSeries = EpisodeItem(
            id = "xtream_ep_1_seriesB_s1_e1_103",
            seriesId = "seriesB",
            seasonNumber = 1,
            episodeNumber = 1,
            title = "Other Series Pilot",
            overview = "",
            stillUrl = "",
            streamUrl = "https://example.com/103.mp4",
            durationMinutes = 42,
        )

        val scopedForA = listOf(epS2E1, epS1E2, epOtherSeries)
            .filter { it.seriesId == "seriesA" }
            .sortedWith(compareBy<EpisodeItem> { it.seasonNumber }.thenBy { it.episodeNumber })

        assertEquals(listOf("xtream_ep_1_seriesA_s1_e2_102", "xtream_ep_1_seriesA_s2_e1_101"), scopedForA.map { it.id })
    }

    @Test
    fun ultra4kEngineSpec_increasesBufferRetriesAndThroughputVsStandardExoPlayer() {
        val ultra = PlexoPlayerFactory.buildTuningSpec(ultra4kMode = true)
        val standard = PlexoPlayerFactory.buildTuningSpec(ultra4kMode = false)

        assertTrue(ultra.ultra4kMode)
        assertFalse(standard.ultra4kMode)
        assertTrue(ultra.maxBufferMs > standard.maxBufferMs)
        assertTrue(ultra.backBufferMs > standard.backBufferMs)
        assertTrue(ultra.targetBufferBytes > standard.targetBufferBytes)
        assertTrue(ultra.maxRetryCount > standard.maxRetryCount)
        assertTrue(ultra.playbackBufferMs <= standard.playbackBufferMs)
        assertTrue(ultra.liveTargetOffsetMs <= standard.liveTargetOffsetMs)
        assertEquals(8, ultra.maxRetryCount)
    }

    @Test
    fun watchedResolution_marksMoviesSeriesAndEpisodesAndIgnoresBriefOpens() {
        val movieWatched = sampleItem("mov_1", "Desert Falcon", "Action", MediaType.MOVIE, listOf("Action"))
        val movieUnwatchedBrief = sampleItem("mov_2", "Brief Glance", "Action", MediaType.MOVIE, listOf("Action"))
        val seriesByDbId = sampleItem("ser_db", "Breaking Saga", "Drama", MediaType.SERIES, listOf("Drama"))
        val seriesByTitlePrefix = sampleItem("ser_title", "Sand Storm", "Drama", MediaType.SERIES, listOf("Drama"))
        val seriesUnwatched = sampleItem("ser_new", "Untouched Show", "Drama", MediaType.SERIES, listOf("Drama"))

        val history = listOf(
            // Watched movie (> 5s)
            WatchHistoryEntity(
                profileId = 1L,
                mediaId = "mov_1",
                title = "Desert Falcon",
                posterUrl = "",
                streamUrl = "https://example.com/mov_1.mp4",
                mediaType = MediaType.MOVIE.name,
                positionMs = 120_000L,
                durationMs = 5_400_000L,
                lastWatchedAt = 1_000L,
            ),
            // Accidental brief open (< 5s and < duration)
            WatchHistoryEntity(
                profileId = 1L,
                mediaId = "mov_2",
                title = "Brief Glance",
                posterUrl = "",
                streamUrl = "https://example.com/mov_2.mp4",
                mediaType = MediaType.MOVIE.name,
                positionMs = 1_500L,
                durationMs = 5_400_000L,
                lastWatchedAt = 2_000L,
            ),
            // Completed episode (linked via dbWatchedSeriesIds)
            WatchHistoryEntity(
                profileId = 1L,
                mediaId = "ep_db_1",
                title = "S01E01 Pilot",
                posterUrl = "",
                streamUrl = "https://example.com/ep_db_1.mp4",
                mediaType = MediaType.SERIES.name,
                positionMs = 2_700_000L,
                durationMs = 2_700_000L,
                lastWatchedAt = 3_000L,
            ),
            // Watched episode (linked via "Series Title • Episode" prefix)
            WatchHistoryEntity(
                profileId = 1L,
                mediaId = "ep_prefix_1",
                title = "Sand Storm • S01E02",
                posterUrl = "",
                streamUrl = "https://example.com/ep_prefix_1.mp4",
                mediaType = MediaType.SERIES.name,
                positionMs = 45_000L,
                durationMs = 2_400_000L,
                lastWatchedAt = 4_000L,
            ),
        )

        assertTrue(CategoryOrderHelper.isHistoryEntryWatched(history[0]))
        assertFalse(CategoryOrderHelper.isHistoryEntryWatched(history[1]))
        assertTrue(CategoryOrderHelper.isHistoryEntryWatched(history[2]))
        assertTrue(CategoryOrderHelper.isHistoryEntryWatched(history[3]))

        val resolved = CategoryOrderHelper.resolveWatchedMediaIds(
            catalog = listOf(movieWatched, movieUnwatchedBrief, seriesByDbId, seriesByTitlePrefix, seriesUnwatched),
            watchHistory = history,
            dbWatchedSeriesIds = setOf("s_ser_db"),
        )

        assertTrue("mov_1" in resolved)
        assertFalse("mov_2" in resolved)
        assertTrue("ep_db_1" in resolved)
        assertTrue("ser_db" in resolved)
        assertTrue("ep_prefix_1" in resolved)
        assertTrue("ser_title" in resolved)
        assertFalse("ser_new" in resolved)
    }

    @Test
    fun appStrings_providesPreviousPageExitAndWatchedBadgeInArabicAndEnglish() {
        val ar = resolveStrings(AppLanguage.ARABIC)
        val en = resolveStrings(AppLanguage.ENGLISH)

        assertTrue(ar.isArabic)
        assertTrue(ar.watchedBadgeLabel.contains("✓"))
        assertTrue(ar.confirmExitPlaybackMessage.contains("الصفحة السابقة"))
        assertTrue(ar.confirmExitAction.contains("للصفحة السابقة"))
        assertTrue(ar.updateSignatureConflictGuide.contains("التوقيع"))

        assertFalse(en.isArabic)
        assertTrue(en.watchedBadgeLabel.contains("✓"))
        assertTrue(en.confirmExitPlaybackMessage.lowercase().contains("previous page"))
        assertTrue(en.confirmExitAction.lowercase().contains("previous page"))
        assertTrue(en.updateSignatureConflictGuide.lowercase().contains("signature"))
    }

    @Test
    fun playerBackAction_hidesControlsFirstThenRequestsExitOnSecondPress() {
        // Exit dialog has highest priority
        assertEquals(
            PlayerBackAction.DISMISS_EXIT_DIALOG,
            resolvePlayerBackAction(
                showExitConfirmDialog = true,
                hasActiveSheet = true,
                showControls = true,
            ),
        )
        // Active sheet closes next
        assertEquals(
            PlayerBackAction.CLOSE_SHEET,
            resolvePlayerBackAction(
                showExitConfirmDialog = false,
                hasActiveSheet = true,
                showControls = true,
            ),
        )
        // First Back when controls are shown hides controls without asking to exit
        assertEquals(
            PlayerBackAction.HIDE_CONTROLS,
            resolvePlayerBackAction(
                showExitConfirmDialog = false,
                hasActiveSheet = false,
                showControls = true,
            ),
        )
        // Second Back when controls are hidden requests exit confirmation
        assertEquals(
            PlayerBackAction.REQUEST_EXIT,
            resolvePlayerBackAction(
                showExitConfirmDialog = false,
                hasActiveSheet = false,
                showControls = false,
            ),
        )
    }

    @Test
    fun playerMinuteSeek_clampsBoundsAndProgressivelyStepsByMinutes() {
        // 1-minute seek forward and backward, clamped to [0, durationMs]
        assertEquals(180_000L, computeSeekTargetMs(currentPosMs = 120_000L, deltaMs = 60_000L, durationMs = 3_600_000L))
        assertEquals(0L, computeSeekTargetMs(currentPosMs = 25_000L, deltaMs = -60_000L, durationMs = 3_600_000L))
        assertEquals(3_600_000L, computeSeekTargetMs(currentPosMs = 3_450_000L, deltaMs = 300_000L, durationMs = 3_600_000L))

        // Timeline cursor slider progressive stepping (1m -> 2m -> 5m -> 10m)
        assertEquals(60_000L, resolveProgressiveSeekDeltaMs(direction = +1, repeatCount = 0, baseStepMs = 60_000L))
        assertEquals(120_000L, resolveProgressiveSeekDeltaMs(direction = +1, repeatCount = 4, baseStepMs = 60_000L))
        assertEquals(300_000L, resolveProgressiveSeekDeltaMs(direction = +1, repeatCount = 8, baseStepMs = 60_000L))
        assertEquals(-600_000L, resolveProgressiveSeekDeltaMs(direction = -1, repeatCount = 15, baseStepMs = 60_000L))

        // Hidden D-pad hold ramp (10s -> 30s -> 1m -> 3m)
        assertEquals(10_000L, resolveProgressiveSeekDeltaMs(direction = +1, repeatCount = 0, baseStepMs = 10_000L))
        assertEquals(30_000L, resolveProgressiveSeekDeltaMs(direction = +1, repeatCount = 5, baseStepMs = 10_000L))
        assertEquals(-60_000L, resolveProgressiveSeekDeltaMs(direction = -1, repeatCount = 10, baseStepMs = 10_000L))
        assertEquals(180_000L, resolveProgressiveSeekDeltaMs(direction = +1, repeatCount = 16, baseStepMs = 10_000L))

        // Bilingual badge labels
        assertTrue(formatSeekDeltaBadge(60_000L, isArabic = true).contains("دقيقة"))
        assertTrue(formatSeekDeltaBadge(-300_000L, isArabic = true).contains("5 دقائق"))
        assertEquals("⟳ +1m", formatSeekDeltaBadge(60_000L, isArabic = false))
        assertEquals("⟲ -5m", formatSeekDeltaBadge(-300_000L, isArabic = false))
    }

    @Test
    fun cursorStates_retainAndResetPageCursorAcrossNavigation() {
        val searchState = SmartSearchCursorState().apply {
            query = "Inception"
            searchByPeople = true
            selectedMediaTypeFilter = MediaType.MOVIE
            lastFocusedKey = "search_res_101"
        }
        assertEquals("search_res_101", searchState.lastFocusedKey)
        searchState.reset(MediaType.SERIES)
        assertEquals("", searchState.query)
        assertFalse(searchState.searchByPeople)
        assertEquals(MediaType.SERIES, searchState.selectedMediaTypeFilter)
        assertNull(searchState.lastFocusedKey)

        val settingsState = SettingsCursorState().apply {
            activeSectionName = "THEMES"
            lastDashboardFocusedKey = "settings_group_THEMES"
            sectionFocusedKeys["THEMES"] = "theme_option_NETFLIX_CINEMA"
        }
        assertEquals("theme_option_NETFLIX_CINEMA", settingsState.sectionFocusedKeys["THEMES"])
        settingsState.reset()
        assertNull(settingsState.activeSectionName)
        assertTrue(settingsState.sectionFocusedKeys.isEmpty())

        val catalogState = CatalogCursorState(defaultShowSideCategories = true).apply {
            lastFocusedKey = "mov_55"
            showSideCategories = false
        }
        assertEquals("mov_55", catalogState.lastFocusedKey)
        catalogState.reset()
        assertNull(catalogState.lastFocusedKey)
        assertTrue(catalogState.showSideCategories)

        val favState = FavoritesCursorState().apply {
            selectedFilterName = "MOVIE"
            lastFocusedKey = "fav_mov_12"
        }
        favState.reset()
        assertEquals("ALL", favState.selectedFilterName)
        assertNull(favState.lastFocusedKey)

        val homeState = HomeCursorState().apply {
            heroIndex = 2
            lastFocusedKey = "hero_watch"
        }
        homeState.reset()
        assertEquals(0, homeState.heroIndex)
        assertNull(homeState.lastFocusedKey)

        val liveState = LiveTvCursorState().apply {
            hasInitializedScroll = true
            lastFocusedKey = "live_ch_9"
        }
        liveState.reset()
        assertFalse(liveState.hasInitializedScroll)
        assertNull(liveState.lastFocusedKey)
    }

    @Test
    fun sportsModeAndCustomMode_filterLiveMoviesAndSeriesCleanly() {
        val catalog = listOf(
            sampleItem("sp_live_ar", "beIN Sports Premium 1", "رياضة عربية", MediaType.LIVE, listOf("Sports")),
            sampleItem("sp_live_en", "Sky Sports F1", "Foreign Sports", MediaType.LIVE, listOf("Motorsport")),
            sampleItem("sp_mov", "Rush Championship", "أفلام رياضية", MediaType.MOVIE, listOf("Sport", "Drama")),
            sampleItem("sp_ser", "The Champions Club", "Sports Documentaries", MediaType.SERIES, listOf("Football")),
            sampleItem("kids_ch", "Spacetoon", "قنوات أطفال", MediaType.LIVE, listOf("Kids")),
            sampleItem("kids_gen", "Naruto Shippuden", "عام", MediaType.SERIES, listOf("Anime")),
            sampleItem("action_mov", "Desert Storm", "أكشن", MediaType.MOVIE, listOf("Action")),
        )

        val sportsOnly = CategoryOrderHelper.filterForSportsProfile(catalog, isSportsMode = true)
        assertEquals(listOf("sp_live_ar", "sp_live_en", "sp_mov", "sp_ser"), sportsOnly.map { it.id })

        val kidsExpanded = CategoryOrderHelper.filterForKidsProfile(catalog, isKidsMode = true)
        assertEquals(listOf("kids_ch", "kids_gen"), kidsExpanded.map { it.id })

        val customProfile = UserProfileEntity(
            id = 42L,
            serverId = 1L,
            name = "عائلتي",
            avatarEmoji = "🎯",
            avatarColorHex = 0xFFA855F7L,
            isKidsMode = false,
            profileMode = PlexoProfileMode.CUSTOM.name,
            customLiveCategoriesCsv = CategoryOrderHelper.encodeCustomCategoriesCsv(listOf("قنوات أطفال")),
            customMovieCategoriesCsv = CategoryOrderHelper.encodeCustomCategoriesCsv(listOf("أكشن")),
            customSeriesCategoriesCsv = CategoryOrderHelper.encodeCustomCategoriesCsv(listOf("Sports Documentaries")),
        )
        val customFiltered = CategoryOrderHelper.filterForProfile(catalog, customProfile)
        assertEquals(listOf("sp_ser", "kids_ch", "action_mov"), customFiltered.map { it.id })
    }

    @Test
    fun modeThemes_andWorldSportsServiceParsing_andBilingualModeStringsWork() {
        assertEquals(PlexoThemeCatalog.kidsWonderland, PlexoThemeCatalog.resolve(PlexoAppTheme.KIDS_WONDERLAND))
        assertEquals(PlexoThemeCatalog.sportsArena, PlexoThemeCatalog.resolve(PlexoAppTheme.SPORTS_ARENA))

        val sampleEspnJson = """
            {
              "leagues": [{"shortName": "UEFA Champions League"}],
              "events": [
                {
                  "id": "99881",
                  "name": "Real Madrid at Barcelona",
                  "shortName": "RMA vs BAR",
                  "date": "2026-04-12T19:00Z",
                  "competitions": [{
                    "venue": {"fullName": "Santiago Bernabeu"},
                    "status": {"type": {"state": "in", "shortDetail": "78'"}},
                    "competitors": [
                      {"team": {"shortDisplayName": "Real Madrid"}, "score": "2"},
                      {"team": {"shortDisplayName": "Barcelona"}, "score": "1"}
                    ]
                  }]
                }
              ]
            }
        """.trimIndent()
        val parsed = WorldSportsService.parseEspnScoreboardJson(sampleEspnJson, SportCategory.FOOTBALL, isArabic = true)
        assertEquals(1, parsed.size)
        assertTrue(parsed.first().isLiveNow)
        assertEquals(SportCategory.FOOTBALL, parsed.first().category)
        assertTrue(parsed.first().scoreSummary.contains("Real Madrid"))

        val arStrings = resolveStrings(AppLanguage.ARABIC)
        val enStrings = resolveStrings(AppLanguage.ENGLISH)
        assertTrue(arStrings.sportsModeTitle.contains("الرياضة"))
        assertTrue(arStrings.customModeExplainMessage.contains("باقات القنوات"))
        assertTrue(arStrings.worldSportsHubTitle.contains("الأحداث الرياضية"))
        assertTrue(enStrings.sportsModeTitle.contains("Sports"))
        assertTrue(enStrings.customModeExplainMessage.contains("Live TV"))
    }

    @Test
    fun m3uUrlNormalization_xtreamExtraction_streamingParsing_andBareTsPlayback() {
        val rawPasted = "\uFEFF \u200F HTTP://panel.example.invalid/get.php?username=demo_user&password=demo_pass&type=m3u_plus&output=ts \n "
        val normalized = XtreamClient.normalizeM3uUrl(rawPasted)
        assertEquals(
            "http://panel.example.invalid/get.php?username=demo_user&password=demo_pass&type=m3u_plus&output=ts",
            normalized,
        )

        val extracted = XtreamClient.parseXtreamFromM3uUrl(normalized)
        assertEquals(Triple("http://panel.example.invalid", "demo_user", "demo_pass"), extracted)
        assertNull(XtreamClient.parseXtreamFromM3uUrl("https://cdn.example.invalid/playlist.m3u8"))

        val m3uBody = buildString {
            append("\uFEFF#EXTM3U\r\n")
            append("#EXTINF:-1 tvg-name=\"Sport, Live HD\" group-title='Sports, 4K' tvg-logo=\"http://img.example.invalid/sp.png\",Sport, Live HD\r\n")
            append("http://panel.example.invalid/demo_user/demo_pass/4501\r\n")
            append("#EXTINF:-1 tvg-logo=\"http://img.example.invalid/mov.jpg\"\r\n")
            append("#EXTGRP:Movies 4K\r\n")
            append("http://panel.example.invalid/movie/demo_user/demo_pass/8812.mp4\r\n")
            append("#EXTINF:-1 group-title=\"Arabic Series\",Desert Falcon S01E02\r\n")
            append("http://panel.example.invalid/series/demo_user/demo_pass/9102.mkv\r\n")
            append("#EXTINF:-1 group-title=\"Arabic Series\",Desert Falcon S01E01\r\n")
            append("http://panel.example.invalid/series/demo_user/demo_pass/9101.mkv\r\n")
            append("<!DOCTYPE html><html><body>Blocked</body></html>\r\n")
        }

        val chunkedBatches = mutableListOf<List<com.example.data.local.MediaItemEntity>>()
        val parsed = M3uParser.parseStream(m3uBody.reader().buffered(), serverId = 9L) { batch ->
            chunkedBatches.add(batch)
        }
        val allItems = chunkedBatches.flatten()
        assertEquals(3, parsed.totalCount)
        assertEquals(3, allItems.size)
        assertFalse(allItems.any { it.streamUrl.contains("<html") })

        val live = allItems.first { it.type == MediaType.LIVE.name }
        assertEquals("Sport, Live HD", live.title)
        assertEquals("Sports, 4K", live.categoryName)
        assertEquals("ts", live.containerExtension)

        val movie = allItems.first { it.type == MediaType.MOVIE.name }
        assertEquals("Movies 4K", movie.categoryName)
        assertEquals("mp4", movie.containerExtension)

        val series = allItems.first { it.type == MediaType.SERIES.name }
        assertEquals("Desert Falcon", series.title)
        assertEquals(2, parsed.episodes.size)
        assertEquals(1, parsed.episodes[0].episodeNumber)
        assertEquals(2, parsed.episodes[1].episodeNumber)

        val bareAttempts = PlexoPlayerFactory.buildPlaybackAttempts(
            streamUrl = "http://panel.example.invalid/demo_user/demo_pass/4501",
            isLive = true,
            isOffline = false,
        )
        assertTrue(bareAttempts.any { it.streamUrl == "http://panel.example.invalid/live/demo_user/demo_pass/4501.m3u8" })
        assertTrue(bareAttempts.any { it.streamUrl == "http://panel.example.invalid/live/demo_user/demo_pass/4501.ts" })
    }

    @Test
    fun m3uParser_keepsLiveMovieChannelsOutOfVodAndClassifiesRealMoviesAndSeries() {
        val m3uBody = buildString {
            append("#EXTM3U\r\n")
            append("#EXTINF:-1 group-title=\"AR: Movies Channels\",MBC Movies HD\r\n")
            append("http://panel.example.invalid/demo/pass/1001.ts\r\n")
            append("#EXTINF:-1 group-title=\"قنوات أفلام\",OSN Movies Action\r\n")
            append("http://panel.example.invalid/demo/pass/1002.m3u8\r\n")
            append("#EXTINF:-1 group-title=\"Series Channels\",MBC Drama Live\r\n")
            append("http://panel.example.invalid/live/demo/pass/1003.ts\r\n")
            append("#EXTINF:-1 group-title=\"Arabic Movies\",The Blue Elephant\r\n")
            append("http://panel.example.invalid/movie/demo/pass/2001.mp4\r\n")
            append("#EXTINF:-1 group-title=\"New Releases\",Desert Storm 2024\r\n")
            append("http://panel.example.invalid/vod/2002.mkv\r\n")
            append("#EXTINF:-1 group-title=\"Drama\",Al Hayba S01E03\r\n")
            append("http://panel.example.invalid/series/demo/pass/3001.mkv\r\n")
            append("#EXTINF:-1 group-title=\"VIP Channels\",beIN Sports 1\r\n")
            append("http://panel.example.invalid/stream/999\r\n")
        }

        val items = mutableListOf<com.example.data.local.MediaItemEntity>()
        val result = M3uParser.parseStream(m3uBody.reader().buffered(), serverId = 11L) { batch ->
            items.addAll(batch)
        }

        val byTitle = items.associateBy { it.title }
        assertEquals(MediaType.LIVE.name, byTitle["MBC Movies HD"]?.type)
        assertEquals(MediaType.LIVE.name, byTitle["OSN Movies Action"]?.type)
        assertEquals(MediaType.LIVE.name, byTitle["MBC Drama Live"]?.type)
        assertEquals(MediaType.LIVE.name, byTitle["beIN Sports 1"]?.type)
        assertEquals(MediaType.MOVIE.name, byTitle["The Blue Elephant"]?.type)
        assertEquals(MediaType.MOVIE.name, byTitle["Desert Storm 2024"]?.type)
        assertEquals(MediaType.SERIES.name, byTitle["Al Hayba"]?.type)
        assertEquals(1, result.episodes.size)
        assertEquals(3, result.episodes.first().episodeNumber)
    }

    @Test
    fun largeCatalogOptimization_andRamAwarePlayerTuning_behaveAccurately() {
        val highRamUltra = PlexoPlayerFactory.buildTuningSpecForRamTier(ultra4kMode = true, isLowRam = false, memoryClassMb = 512)
        val lowRamUltra = PlexoPlayerFactory.buildTuningSpecForRamTier(ultra4kMode = true, isLowRam = true, memoryClassMb = 128)
        assertTrue(highRamUltra.targetBufferBytes > lowRamUltra.targetBufferBytes)
        assertTrue(highRamUltra.maxBufferMs > lowRamUltra.maxBufferMs)
        assertTrue(lowRamUltra.targetBufferBytes <= 16 * 1024 * 1024)

        val largeWithActors = (1..3_500).map { idx ->
            sampleItem("p_$idx", "Film $idx", if (idx % 2 == 0) "Action" else "Kids", MediaType.MOVIE, listOf("Action"), rating = 7.5 + (idx % 10) * 0.1, serverOrder = idx)
                .copy(cast = listOf("Actor $idx", "Star $idx"))
        }
        val searchIndex = LocalMetadataTranslator.prepareCatalogSearchIndex(largeWithActors)
        assertTrue(searchIndex.people.size >= 3_500)
        val tailPerson = searchIndex.people.last()
        assertTrue(tailPerson.displayName(isArabic = true).isNotBlank())
        assertTrue(tailPerson.displayName(isArabic = false).isNotBlank())

        val mergedCats = CategoryOrderHelper.mergeCategoryConfigs(largeWithActors, emptyList(), MediaType.MOVIE)
        assertEquals(listOf("Kids", "Action"), mergedCats.map { it.categoryName })
        assertEquals(3500, mergedCats.sumOf { it.itemCount })

        val seeds = listOf(CategoryOrderHelper.HistoryWatchSeed("p_1", "Film 1"))
        val recFromSeeds = CategoryOrderHelper.buildPersonalizedRecommendationsFromSeeds(
            visibleCatalog = largeWithActors,
            historySeeds = seeds,
            favoriteIds = setOf("p_2"),
            searchInterests = listOf("Film 5"),
            limit = 10,
        )
        assertEquals(10, recFromSeeds.size)
        assertTrue(recFromSeeds.none { it.id == "p_1" })
    }

    @Test
    fun streamUrlSanitizer_repairsTrailingNullExtensionsAndSpaces() {
        val vodFixed = PlexoPlayerFactory.sanitizePlayableUrl(
            "http://panel.example.invalid/movie/demo/pass/1234.null?token=abc",
            isLive = false,
        )
        assertEquals("http://panel.example.invalid/movie/demo/pass/1234.mp4?token=abc", vodFixed)

        val liveFixed = PlexoPlayerFactory.sanitizePlayableUrl(
            "http://panel.example.invalid/live/demo/pass/5678.null",
            isLive = true,
        )
        assertEquals("http://panel.example.invalid/live/demo/pass/5678.m3u8", liveFixed)

        val spacedFixed = PlexoPlayerFactory.sanitizePlayableUrl(
            "http://cdn.example.invalid/vod/Action Film 4K.mkv",
            isLive = false,
        )
        assertEquals("http://cdn.example.invalid/vod/Action%20Film%204K.mkv", spacedFixed)

        val vodAttempts = PlexoPlayerFactory.buildPlaybackAttempts(
            streamUrl = "http://panel.example.invalid/movie/demo/pass/1234.null",
            isLive = false,
            isOffline = false,
        )
        assertTrue(vodAttempts.none { it.streamUrl.contains(".null") })
        assertTrue(vodAttempts.any { it.streamUrl.endsWith("/1234.mp4") })
        assertTrue(vodAttempts.any { it.streamUrl.endsWith("/1234.mkv") })

        val liveAttempts = PlexoPlayerFactory.buildPlaybackAttempts(
            streamUrl = "http://panel.example.invalid/live/demo/pass/5678.null",
            isLive = true,
            isOffline = false,
        )
        assertTrue(liveAttempts.none { it.streamUrl.contains(".null") })
        assertTrue(liveAttempts.any { it.streamUrl.endsWith("/5678.m3u8") })
        assertTrue(liveAttempts.any { it.streamUrl.endsWith("/5678.ts") })
    }

    @Test
    fun xtreamSeriesParser_handlesAllEpisodeJsonShapesAndNullFields() {
        val objectMapJson = """
            {
              "episodes": {
                "1": [
                  {
                    "id": "9001",
                    "episode_num": 1,
                    "title": "Pilot",
                    "container_extension": null,
                    "direct_source": null,
                    "info": {"plot": null, "movie_image": null, "duration_secs": 2400}
                  }
                ],
                "2": {
                  "10": {
                    "id": "9002",
                    "episode_num": 1,
                    "season": 2,
                    "title": "Season Two Premiere",
                    "container_extension": "mkv"
                  }
                }
              }
            }
            """.trimIndent()
        val xtream = XtreamClient()
        val parsedObj = xtream.parseSeriesEpisodesRaw(
            rawJson = objectMapJson,
            serverId = 7L,
            baseUrl = "http://panel.example.invalid",
            pathUser = "u",
            pathPass = "p",
            seriesId = "500",
        )
        assertEquals(2, parsedObj.size)
        assertEquals("http://panel.example.invalid/series/u/p/9001.mp4", parsedObj[0].streamUrl)
        assertEquals("", parsedObj[0].overview)
        assertEquals("", parsedObj[0].stillUrl)
        assertEquals(2, parsedObj[1].seasonNumber)
        assertEquals("http://panel.example.invalid/series/u/p/9002.mkv", parsedObj[1].streamUrl)

        val nestedArrayJson = """
            {
              "episodes": [
                [
                  {"id": "9101", "episode_num": 1, "season": 1, "title": "Ep 1", "container_extension": null}
                ],
                {"id": "9102", "episode_num": 2, "season": 1, "title": "Ep 2", "container_extension": "mp4"}
              ]
            }
            """.trimIndent()
        val parsedArr = xtream.parseSeriesEpisodesRaw(
            rawJson = nestedArrayJson,
            serverId = 7L,
            baseUrl = "http://panel.example.invalid",
            pathUser = "u",
            pathPass = "p",
            seriesId = "501",
        )
        assertEquals(2, parsedArr.size)
        assertEquals("http://panel.example.invalid/series/u/p/9101.mp4", parsedArr[0].streamUrl)
        assertEquals("http://panel.example.invalid/series/u/p/9102.mp4", parsedArr[1].streamUrl)
    }

    @Test
    fun imdbArabicFetcherParsers_cleanTitlesAndExtractSuggestionAndJsonLdMetadata() {
        val raw = "|AR| [4K] Oppenheimer (2023) WEB-DL"
        assertEquals("Oppenheimer", ImdbArabicMetadataFetcher.cleanMediaQueryTitle(raw))
        assertEquals(2023, ImdbArabicMetadataFetcher.extractYearHint(raw))

        val suggestionJson = """
            {
              "d": [
                {
                  "id": "tt15398776",
                  "l": "Oppenheimer",
                  "qid": "movie",
                  "y": 2023,
                  "s": "Cillian Murphy, Emily Blunt, Matt Damon",
                  "i": {"imageUrl": "https://img.example.invalid/opp.jpg"}
                },
                {
                  "id": "tt0099999",
                  "l": "Oppenheimer",
                  "qid": "tvSeries",
                  "y": 1980,
                  "s": "Sam Waterston"
                }
              ]
            }
        """.trimIndent()
        val candidate = ImdbArabicMetadataFetcher.parseImdbSuggestionJson(
            rawJson = suggestionJson,
            targetYear = 2023,
            isSeries = false,
        )
        assertNotNull(candidate)
        assertEquals("tt15398776", candidate?.ttId)
        assertEquals(2023, candidate?.year)
        assertTrue(candidate?.actors?.contains("Cillian Murphy") == true)

        val imdbHtml = """
            <html><head>
            <script type="application/ld+json">
            {
              "@type": "Movie",
              "name": "Oppenheimer",
              "description": "The story of American scientist J. Robert Oppenheimer.",
              "genre": ["Biography", "Drama", "History"],
              "actor": [{"@type": "Person", "name": "Cillian Murphy"}, {"@type": "Person", "name": "Robert Downey Jr."}],
              "director": [{"@type": "Person", "name": "Christopher Nolan"}],
              "aggregateRating": {"ratingValue": "8.4"},
              "datePublished": "2023-07-21",
              "image": "https://img.example.invalid/poster.jpg"
            }
            </script>
            </head><body></body></html>
        """.trimIndent()
        val parsedHtml = ImdbArabicMetadataFetcher.parseImdbTitleHtml(imdbHtml)
        assertNotNull(parsedHtml)
        assertEquals("Oppenheimer", parsedHtml?.title)
        assertEquals("Christopher Nolan", parsedHtml?.director)
        assertEquals(8.4, parsedHtml?.rating ?: 0.0, 0.01)
        assertEquals(2023, parsedHtml?.year)
        assertEquals(listOf("Biography", "Drama", "History"), parsedHtml?.genres)
    }

    @Test
    fun arabWorldSportsEvents_localizeClubsAndLeaguesByAppLanguage_andExtractLogos() {
        val arabJson = """
            {
              "leagues": [{"name": "Saudi Pro League", "shortName": "Saudi Pro League"}],
              "events": [
                {
                  "id": "8801",
                  "name": "Al Hilal at Al Nassr",
                  "date": "2026-05-01T18:00Z",
                  "competitions": [{
                    "venue": {"fullName": "Kingdom Arena"},
                    "status": {"type": {"state": "in", "shortDetail": "64'"}},
                    "competitors": [
                      {
                        "homeAway": "home",
                        "score": "2",
                        "team": {
                          "id": "901",
                          "shortDisplayName": "Al Hilal",
                          "logo": "https://cdn.example.invalid/hilal.png"
                        }
                      },
                      {
                        "homeAway": "away",
                        "score": "1",
                        "team": {
                          "id": "902",
                          "shortDisplayName": "Al Nassr",
                          "logo": "https://cdn.example.invalid/nassr.png"
                        }
                      }
                    ]
                  }]
                }
              ]
            }
        """.trimIndent()

        val arEvents = WorldSportsService.parseEspnScoreboardJson(arabJson, SportCategory.FOOTBALL, isArabic = true)
        assertEquals(1, arEvents.size)
        val arEvent = arEvents.first()
        assertEquals("دوري روشن السعودي", arEvent.leagueName)
        assertEquals("الهلال السعودي", arEvent.homeTeamName)
        assertEquals("النصر السعودي", arEvent.awayTeamName)
        assertEquals("https://cdn.example.invalid/hilal.png", arEvent.homeTeamLogo)
        assertEquals("https://cdn.example.invalid/nassr.png", arEvent.awayTeamLogo)

        val enEvents = WorldSportsService.parseEspnScoreboardJson(arabJson, SportCategory.FOOTBALL, isArabic = false)
        assertEquals("Saudi Pro League", enEvents.first().leagueName)
        assertEquals("Al Hilal", enEvents.first().homeTeamName)
        assertEquals("Al Nassr", enEvents.first().awayTeamName)

        val arStrings = resolveStrings(AppLanguage.ARABIC)
        val enStrings = resolveStrings(AppLanguage.ENGLISH)
        assertTrue(arStrings.searchingServerTitle.contains("جاري البحث في السيرفر"))
        assertTrue(arStrings.latestAdditionsShowcaseTitle.contains("أحدث الإضافات"))
        assertTrue(enStrings.searchingServerTitle.contains("Searching server"))
        assertTrue(arStrings.homeRefreshServerAction.contains("تحديث"))
        assertTrue(arStrings.showPasswordDesc.isNotBlank())
    }

    @Test
    fun kidsAndSportsModes_areStrictlyMutuallyExclusive() {
        val sampleCatalog = listOf(
            sampleItem("k1", "beIN Junior HD", "beIN Kids", MediaType.LIVE, listOf("Kids")),
            sampleItem("k2", "beIN Jeem TV", "قناة جيم للأطفال", MediaType.LIVE, listOf("Kids")),
            sampleItem("k3", "SF12 Anime Adventure", "أفلام أنيمي و كارتون", MediaType.MOVIE, listOf("Anime")),
            sampleItem("s1", "beIN Sports Premium 1", "beIN Sports 4K", MediaType.LIVE, listOf("Sports")),
            sampleItem("s2", "SSC Sports 1", "الدوري السعودي", MediaType.LIVE, listOf("Football")),
            sampleItem("s3", "Formula 1 Racing Doc", "Sports & Matches", MediaType.MOVIE, listOf("Sport")),
        )

        val kidsProfile = UserProfileEntity(
            id = 2L,
            serverId = 1L,
            name = "Kids",
            avatarEmoji = "🧸",
            avatarColorHex = 0xFF00C853L,
            isKidsMode = true,
            profileMode = PlexoProfileMode.KIDS.name,
        )
        val sportsProfile = UserProfileEntity(
            id = 3L,
            serverId = 1L,
            name = "Sports",
            avatarEmoji = "⚽",
            avatarColorHex = 0xFF2196F3L,
            isKidsMode = false,
            profileMode = PlexoProfileMode.SPORTS.name,
        )

        val kidsFiltered = CategoryOrderHelper.filterForProfile(sampleCatalog, kidsProfile).map { it.id }
        val sportsFiltered = CategoryOrderHelper.filterForProfile(sampleCatalog, sportsProfile).map { it.id }

        assertEquals(listOf("k1", "k2", "k3"), kidsFiltered)
        assertEquals(listOf("s1", "s2", "s3"), sportsFiltered)
        assertTrue(kidsFiltered.intersect(sportsFiltered.toSet()).isEmpty())
    }

    @Test
    fun worldSports_deduplicatesFeeds_prefersPngOrCdnLogos_andMarksTodayVsUpcoming() {
        val nowMs = 1777658400000L // 2026-05-01T18:00:00Z
        val feedEng = """
            {
              "leagues": [{"name": "English Premier League", "slug": "eng.1"}],
              "events": [{
                "id": "704123",
                "name": "Arsenal at Liverpool",
                "date": "2026-05-01T19:30Z",
                "competitions": [{
                  "status": {"type": {"state": "pre", "shortDetail": "19:30"}},
                  "competitors": [
                    {
                      "homeAway": "home",
                      "team": {
                        "id": "364",
                        "shortDisplayName": "Liverpool",
                        "logos": [
                          {"href": "http://cdn.example.invalid/lfc.svg", "rel": ["default"]},
                          {"href": "http://cdn.example.invalid/lfc.png", "rel": ["full", "default"]}
                        ]
                      }
                    },
                    {
                      "homeAway": "away",
                      "team": {
                        "id": "359",
                        "shortDisplayName": "Arsenal"
                      }
                    }
                  ]
                }]
              }]
            }
        """.trimIndent()

        val feedAllDuplicateAndFuture = """
            {
              "leagues": [{"name": "All Soccer", "slug": "all"}],
              "events": [
                {
                  "id": "704123",
                  "name": "Arsenal at Liverpool",
                  "date": "2026-05-01T19:30Z",
                  "competitions": [{
                    "status": {"type": {"state": "pre", "shortDetail": "19:30"}},
                    "competitors": [
                      {"homeAway": "home", "team": {"id": "364", "shortDisplayName": "Liverpool"}},
                      {"homeAway": "away", "team": {"id": "359", "shortDisplayName": "Arsenal"}}
                    ]
                  }]
                },
                {
                  "id": "704999",
                  "name": "Real Madrid at Barcelona",
                  "date": "2026-05-04T20:00Z",
                  "competitions": [{
                    "status": {"type": {"state": "pre", "shortDetail": "20:00"}},
                    "competitors": [
                      {"homeAway": "home", "team": {"id": "83", "shortDisplayName": "Barcelona"}},
                      {"homeAway": "away", "team": {"id": "86", "shortDisplayName": "Real Madrid"}}
                    ]
                  }]
                }
              ]
            }
        """.trimIndent()

        val parsedEng = WorldSportsService.parseEspnScoreboardJson(
            rawJson = feedEng,
            category = SportCategory.FOOTBALL,
            isArabic = true,
            sportSlugOverride = "soccer",
            leagueSlugOverride = "eng.1",
            nowMs = nowMs,
        )
        val parsedAll = WorldSportsService.parseEspnScoreboardJson(
            rawJson = feedAllDuplicateAndFuture,
            category = SportCategory.FOOTBALL,
            isArabic = true,
            sportSlugOverride = "soccer",
            leagueSlugOverride = "all",
            nowMs = nowMs,
        )

        val deduped = WorldSportsService.deduplicateAndSortEvents(parsedEng + parsedAll)
        assertEquals(2, deduped.size)

        val todayMatch = deduped.first()
        assertTrue(todayMatch.isTodayEvent)
        assertTrue(todayMatch.statusBadge.contains("اليوم"))
        assertEquals("https://cdn.example.invalid/lfc.png", todayMatch.homeTeamLogo)
        assertEquals("https://a.espncdn.com/i/teamlogos/soccer/500/359.png", todayMatch.awayTeamLogo)

        val futureMatch = deduped.last()
        assertFalse(futureMatch.isTodayEvent)
        assertTrue(futureMatch.statusBadge.contains("قادمة"))
    }

    @Test
    fun autoPlayerEngine_picksBestAndFastestEngineByResolutionAndFormat() {
        assertEquals(
            PlayerEngineMode.ULTRA_4K,
            PlexoPlayerFactory.resolveOptimalEngine(
                preferredEngine = PlayerEngineMode.AUTO,
                qualityLabel = "4K UHD",
                title = "Dune Part Two",
                categoryName = "4K Movies",
                streamUrl = "http://panel.example/movie/123.mkv",
                isLive = false,
            ),
        )
        assertEquals(
            PlayerEngineMode.ULTRA_4K,
            PlexoPlayerFactory.resolveOptimalEngine(
                preferredEngine = PlayerEngineMode.AUTO,
                qualityLabel = "",
                title = "beIN Sports 4K HEVC",
                categoryName = "Sports",
                streamUrl = "http://panel.example/live/99.ts",
                isLive = true,
            ),
        )
        assertEquals(
            PlayerEngineMode.EXOPLAYER,
            PlexoPlayerFactory.resolveOptimalEngine(
                preferredEngine = PlayerEngineMode.AUTO,
                qualityLabel = "FHD 1080p",
                title = "SSC Sports 1 HD",
                categoryName = "Saudi Sports",
                streamUrl = "http://panel.example/live/101.m3u8",
                isLive = true,
            ),
        )
        assertEquals(
            PlayerEngineMode.VLC,
            PlexoPlayerFactory.resolveOptimalEngine(
                preferredEngine = PlayerEngineMode.AUTO,
                qualityLabel = "HD 720p",
                title = "Classic Stream",
                categoryName = "Archive",
                streamUrl = "rtmp://stream.example/live/ch5",
                isLive = true,
            ),
        )
        assertEquals(
            PlayerEngineMode.SYSTEM,
            PlexoPlayerFactory.resolveOptimalEngine(
                preferredEngine = PlayerEngineMode.SYSTEM,
                qualityLabel = "4K UHD",
                title = "Movie",
                categoryName = "Movies",
                streamUrl = "http://panel.example/movie/123.mp4",
                isLive = false,
            ),
        )

        val fastSpec = PlexoPlayerFactory.buildTuningSpec(ultra4kMode = false)
        val ultraSpec = PlexoPlayerFactory.buildTuningSpec(ultra4kMode = true)
        assertTrue(fastSpec.targetBufferBytes < ultraSpec.targetBufferBytes)
        assertTrue(ultraSpec.playbackBufferMs <= fastSpec.playbackBufferMs)
    }

    @Test
    fun worldSports_parsesBroadcastNetworksAndRanksDirectPlayableChannels() {
        val sampleJson = """
            {
              "leagues": [{"name": "UEFA Champions League", "slug": "uefa.champions"}],
              "events": [{
                "id": "901234",
                "name": "Real Madrid vs Barcelona",
                "date": "2026-05-05T19:00Z",
                "competitions": [{
                  "status": {"type": {"state": "in", "shortDetail": "64'"}},
                  "broadcasts": [{"names": ["beIN Sports Premium", "ESPN"]}],
                  "geoBroadcasts": [{"media": {"shortName": "TNT Sports"}}],
                  "competitors": [
                    {"homeAway": "home", "score": "2", "team": {"id": "86", "shortDisplayName": "Real Madrid"}},
                    {"homeAway": "away", "score": "1", "team": {"id": "83", "shortDisplayName": "Barcelona"}}
                  ]
                }]
              }]
            }
        """.trimIndent()

        val events = WorldSportsService.parseEspnScoreboardJson(
            rawJson = sampleJson,
            category = SportCategory.FOOTBALL,
            isArabic = true,
            sportSlugOverride = "soccer",
            leagueSlugOverride = "uefa.champions",
        )
        assertEquals(1, events.size)
        val match = events.first()
        assertTrue("beIN Sports Premium" in match.broadcastNetworks)
        assertTrue("ESPN" in match.broadcastNetworks)
        assertTrue("TNT Sports" in match.broadcastNetworks)

        val catalog = listOf(
            sampleItem("ch_kids", "Spacetoon HD", "Kids", MediaType.LIVE, listOf("Kids")),
            sampleItem("ch_news", "Al Jazeera HD", "News", MediaType.LIVE, listOf("News")),
            sampleItem("ch_espn", "ESPN USA HD", "USA Sports", MediaType.LIVE, listOf("Sports")),
            sampleItem("ch_bein_ar", "beIN Sports Premium 1 4K العربية", "باقة بي ان سبورت الرياضية", MediaType.LIVE, listOf("Sports")),
            sampleItem("ch_vod", "Football Documentary", "Sports Movies", MediaType.MOVIE, listOf("Sport")),
        )

        val matched = WorldSportsService.findBroadcastChannelsForEvent(
            event = match,
            catalog = catalog,
            isArabic = true,
        )
        assertTrue(matched.isNotEmpty())
        assertEquals("ch_bein_ar", matched.first().id)
        assertTrue(matched.any { it.id == "ch_espn" })
        assertFalse(matched.any { it.id == "ch_kids" })
        assertFalse(matched.any { it.id == "ch_vod" })
    }

    @Test
    fun sportsMode_detectsMissedArabAndInternationalChannels_whileBlockingEntertainmentAndKids() {
        val catalog = listOf(
            sampleItem("sp_tod", "TOD 1 UHD", "باقة تود", MediaType.LIVE, emptyList()),
            sampleItem("sp_thamanyah", "Thmanyah 1 HD", "قنوات ثمانية", MediaType.LIVE, emptyList()),
            sampleItem("sp_bein_compact", "AR: beIN1 HEVC", "VIP", MediaType.LIVE, emptyList()),
            sampleItem("sp_ar_typo", "القناة الرياضية الاولى", "الباقة العامة", MediaType.LIVE, emptyList()),
            sampleItem("sp_ar_taa", "السعوديه الرياضيه 1", "باقة محلية", MediaType.LIVE, emptyList()),
            sampleItem("sp_maghrib", "Arryadia المغربية الرياضية", "باقة المغرب", MediaType.LIVE, emptyList()),
            sampleItem("sp_kass", "الكأس 2 HD", "قطر", MediaType.LIVE, emptyList()),
            sampleItem("sp_arena", "Arena Sport 1 Premium", "EX-YU VIP", MediaType.LIVE, emptyList()),
            sampleItem("sp_super", "SuperSport Premier League", "Africa VIP", MediaType.LIVE, emptyList()),
            sampleItem("sp_setanta", "Setanta Sports 1", "Baltic", MediaType.LIVE, emptyList()),
            sampleItem("sp_viaplay", "Viaplay Fotboll FHD", "Nordic", MediaType.LIVE, emptyList()),
            sampleItem("sp_match", "Match! Football 1", "RU Channels", MediaType.LIVE, emptyList()),
            sampleItem("ex_bein_mov", "beIN Movies Premiere 1", "beIN Entertainment", MediaType.LIVE, emptyList()),
            sampleItem("ex_bein_drama", "beIN Drama HD", "beIN Series", MediaType.LIVE, emptyList()),
            sampleItem("ex_kids", "Spacetoon", "Kids", MediaType.LIVE, listOf("Kids")),
            sampleItem("ex_today", "Today News HD", "News", MediaType.LIVE, listOf("News")),
        )

        val sportsOnly = CategoryOrderHelper.filterForSportsProfile(catalog, isSportsMode = true).map { it.id }.toSet()
        assertTrue("sp_tod" in sportsOnly)
        assertTrue("sp_thamanyah" in sportsOnly)
        assertTrue("sp_bein_compact" in sportsOnly)
        assertTrue("sp_ar_typo" in sportsOnly)
        assertTrue("sp_ar_taa" in sportsOnly)
        assertTrue("sp_maghrib" in sportsOnly)
        assertTrue("sp_kass" in sportsOnly)
        assertTrue("sp_arena" in sportsOnly)
        assertTrue("sp_super" in sportsOnly)
        assertTrue("sp_setanta" in sportsOnly)
        assertTrue("sp_viaplay" in sportsOnly)
        assertTrue("sp_match" in sportsOnly)

        assertFalse("ex_bein_mov" in sportsOnly)
        assertFalse("ex_bein_drama" in sportsOnly)
        assertFalse("ex_kids" in sportsOnly)
        assertFalse("ex_today" in sportsOnly)
    }

    @Test
    fun profileListEditing_supportsBouquetsAndIndividualChannels_acrossAllModes() {
        val catalog = listOf(
            sampleItem("c_sport", "SSC 1", "Saudi Sports", MediaType.LIVE, emptyList()),
            sampleItem("c_news", "Al Arabiya", "News Bouquet", MediaType.LIVE, emptyList()),
            sampleItem("c_doc_1", "Nat Geo Wild", "Documentary", MediaType.LIVE, emptyList()),
            sampleItem("c_doc_2", "Discovery", "Documentary", MediaType.LIVE, emptyList()),
            sampleItem("m_action", "Inception", "Action Movies", MediaType.MOVIE, emptyList()),
            sampleItem("s_kids", "Gumball", "Cartoon", MediaType.SERIES, listOf("Kids")),
        )

        val sportsWithExtras = com.example.data.local.UserProfileEntity(
            id = 1L,
            serverId = 1L,
            name = "Sports",
            avatarColorHex = 0xFF00E676,
            avatarEmoji = "⚽",
            profileMode = PlexoProfileMode.SPORTS.name,
            customLiveCategoriesCsv = "News Bouquet",
            customChannelIdsCsv = "c_doc_1",
        )
        val sportsFiltered = CategoryOrderHelper.filterForProfile(catalog, sportsWithExtras).map { it.id }.toSet()
        assertEquals(setOf("c_sport", "c_news", "c_doc_1"), sportsFiltered)

        val kidsWithExtraChannel = com.example.data.local.UserProfileEntity(
            id = 2L,
            serverId = 1L,
            name = "Kids",
            avatarColorHex = 0xFF10B981,
            avatarEmoji = "🧸",
            isKidsMode = true,
            profileMode = PlexoProfileMode.KIDS.name,
            customMovieCategoriesCsv = "Action Movies",
            customChannelIdsCsv = "c_doc_2",
        )
        val kidsFiltered = CategoryOrderHelper.filterForProfile(catalog, kidsWithExtraChannel).map { it.id }.toSet()
        assertEquals(setOf("s_kids", "m_action", "c_doc_2"), kidsFiltered)

        val originalCustomized = com.example.data.local.UserProfileEntity(
            id = 3L,
            serverId = 1L,
            name = "Original",
            avatarColorHex = 0xFFE50914,
            avatarEmoji = "✨",
            profileMode = PlexoProfileMode.ORIGINAL.name,
            customLiveCategoriesCsv = "Saudi Sports",
            customChannelIdsCsv = "c_news",
        )
        val originalFiltered = CategoryOrderHelper.filterForProfile(catalog, originalCustomized).map { it.id }.toSet()
        assertEquals(setOf("c_sport", "c_news"), originalFiltered)
    }

    @Test
    fun allThirteenThemes_haveDistinctCardStylesHeroStylesAndBackgroundWorlds() {
        val themes = com.example.ui.theme.PlexoThemeCatalog.allThemes
        assertEquals(14, themes.size)
        assertEquals(
            com.example.ui.theme.ThemeCardStyle.entries.toSet(),
            themes.map { it.cardStyle }.toSet(),
        )
        assertEquals(
            com.example.ui.theme.ThemeHeroStyle.entries.toSet(),
            themes.map { it.heroStyle }.toSet(),
        )
        assertTrue(themes.map { it.obsidianBlack }.toSet().size >= 12)
        assertTrue(themes.map { Triple(it.navPlacement, it.cardStyle, it.heroStyle) }.toSet().size >= 10)
        val cursor = CatalogCursorState()
        assertEquals(CatalogSortMode.LATEST_ADDED, cursor.sortMode)
        cursor.sortMode = CatalogSortMode.ALPHABETICAL
        cursor.reset()
        assertEquals(CatalogSortMode.LATEST_ADDED, cursor.sortMode)
    }

    @Test
    fun largeCatalogModeFiltering_filtersAccuratelyAndMatchesExpectedSetsQuickly() {
        val sampleCats = listOf(
            "أفلام أطفال",
            "قنوات رياضية",
            "أفلام رعب",
            "مسلسلات عربية",
            "وثائقيات",
            "أنيمي",
            "beIN Sports 4K",
            "قنوات إخبارية",
        )
        val largeCatalog = (1..30_000).map { i ->
            val cat = sampleCats[i % sampleCats.size]
            val type = when {
                cat.contains("قنوات") || cat.contains("Sports") -> MediaType.LIVE
                cat.contains("مسلسلات") -> MediaType.SERIES
                else -> MediaType.MOVIE
            }
            sampleItem(
                id = "item_$i",
                title = "Title $i",
                category = cat,
                type = type,
                genres = emptyList(),
                addedTs = i.toLong(),
                serverOrder = i,
            )
        }

        val kidsProfile = com.example.data.local.UserProfileEntity(
            id = 10L,
            serverId = 1L,
            name = "Kids",
            avatarColorHex = 0xFF10B981,
            avatarEmoji = "🧸",
            isKidsMode = true,
            profileMode = PlexoProfileMode.KIDS.name,
        )
        val sportsProfile = com.example.data.local.UserProfileEntity(
            id = 11L,
            serverId = 1L,
            name = "Sports",
            avatarColorHex = 0xFF00E676,
            avatarEmoji = "⚽",
            profileMode = PlexoProfileMode.SPORTS.name,
        )

        val t0 = System.nanoTime()
        val kidsItems = CategoryOrderHelper.filterForProfile(largeCatalog, kidsProfile)
        val sportsItems = CategoryOrderHelper.filterForProfile(largeCatalog, sportsProfile)
        val elapsedMs = (System.nanoTime() - t0) / 1_000_000L

        assertEquals(7_500, kidsItems.size)
        assertEquals(7_500, sportsItems.size)
        assertTrue(kidsItems.all { it.categoryName in setOf("أفلام أطفال", "أنيمي") })
        assertTrue(sportsItems.all { it.categoryName in setOf("قنوات رياضية", "beIN Sports 4K") })
        assertTrue("Expected fast filtering of 30k items, took ${elapsedMs}ms", elapsedMs < 4_000L)
    }

    @Test
    fun worldSports_localizesTeamsInArabic_formatsLocationTime_andParsesGoogleSports() {
        assertEquals("الهلال السعودي", WorldSportsService.localizeTeamName("Al-Hilal Saudi", isArabic = true))
        assertEquals("ريال مدريد", WorldSportsService.localizeTeamName("Real Madrid", isArabic = true))
        val unknownAr = WorldSportsService.localizeTeamName("Albacete", isArabic = true)
        assertFalse(com.example.data.network.WorldSportsDictionary.containsLatinLetters(unknownAr))

        val riyadhLabel = WorldSportsService.formatMatchDate(
            startTimeMs = 1_760_000_000_000L,
            isArabic = true,
            timezoneId = "Asia/Riyadh",
            locationCity = "Riyadh",
        )
        assertTrue(riyadhLabel.contains("Riyadh"))
        val cairoLabel = WorldSportsService.formatMatchDate(
            startTimeMs = 1_760_000_000_000L,
            isArabic = true,
            timezoneId = "Africa/Cairo",
            locationCity = "Cairo",
        )
        assertTrue(cairoLabel.contains("Cairo"))
        assertTrue(riyadhLabel != cairoLabel)

        val rssXml = """
            <rss><channel>
              <item><title>Al Nassr vs Al Ittihad - Saudi Pro League</title><pubDate>Mon, 15 Dec 2026 17:00:00 GMT</pubDate></item>
            </channel></rss>
        """.trimIndent()
        val googleMatches = WorldSportsService.parseGoogleSportsRssHeadlines(
            xml = rssXml,
            category = SportCategory.FOOTBALL,
            leagueName = "Saudi Pro League",
            leagueSlug = "ksa.1",
            isArabEvent = true,
            isArabic = true,
            timezoneId = "Asia/Riyadh",
            locationCity = "Riyadh",
        )
        assertEquals(1, googleMatches.size)
        assertEquals("النصر السعودي", googleMatches.first().homeTeamName)
        assertEquals("الاتحاد السعودي", googleMatches.first().awayTeamName)
        assertEquals("دوري روشن السعودي", googleMatches.first().leagueName)
        assertTrue(googleMatches.first().subtitle.contains("Riyadh"))
    }

    @Test
    fun controlPanelService_normalizesMac_validatesKey_andParsesDeviceJson() {
        val mac = com.example.data.sync.ControlPanelService.normalizeMacAddress("a2-1b-2c-3d-4e-5f")
        assertEquals("A2:1B:2C:3D:4E:5F", mac)
        assertTrue(com.example.data.sync.ControlPanelService.isValidMacAddress(mac))
        assertFalse(com.example.data.sync.ControlPanelService.isValidMacAddress("12345"))

        val detMac = com.example.data.sync.ControlPanelService.generateDeterministicMac("sample_android_id")
        assertTrue(com.example.data.sync.ControlPanelService.isValidMacAddress(detMac))
        assertEquals(detMac, com.example.data.sync.ControlPanelService.generateDeterministicMac("sample_android_id"))

        val key = com.example.data.sync.ControlPanelService.generateRandomActivationKey()
        assertTrue(com.example.data.sync.ControlPanelService.isValidActivationKey(key))

        val payload = """
            {"device":{"mac":"a21b2c3d4e5f","key":"984512","method":"XTREAM_SERVER","name":"Plexo Gold","url":"http://demo.tv:8080","user":"ali","pass":"secret123"}}
        """.trimIndent()
        val parsed = com.example.data.sync.ControlPanelService.parseControlPanelBindingJson(payload)
        assertNotNull(parsed)
        assertEquals("A2:1B:2C:3D:4E:5F", parsed!!.macAddress)
        assertEquals("984512", parsed.activationKey)
        assertEquals("XTREAM_SERVER", parsed.authMethod)
        assertEquals("Plexo Gold", parsed.serverName)
        assertEquals("http://demo.tv:8080", parsed.serverUrl)
        assertEquals("ali", parsed.username)

        val arStrings = com.example.localization.resolveStrings(com.example.model.AppLanguage.ARABIC)
        val enStrings = com.example.localization.resolveStrings(com.example.model.AppLanguage.ENGLISH)
        assertTrue(arStrings.allTournamentsLabel.isNotBlank() && enStrings.allTournamentsLabel.isNotBlank())
        assertTrue(arStrings.macAddressLabel.isNotBlank() && enStrings.activationKeyLabel.isNotBlank())
        assertTrue(arStrings.screensaverTitle.isNotBlank() && enStrings.screensaverTitle.isNotBlank())
        assertTrue(arStrings.aiSearchModeTab.contains("البحث الذكي") && enStrings.aiSearchModeTab.contains("Smart"))
    }

    @Test
    fun syntheticOverviewDetection_andCardGenreBadges_andSeriesInfoParsingWork() {
        assertTrue(LocalMetadataTranslator.isSyntheticOverview("أفلام أكشن • الجودة: 4K UHD", "أفلام أكشن"))
        assertTrue(LocalMetadataTranslator.isSyntheticOverview("Drama • FHD 1080p", "Drama"))
        assertFalse(
            LocalMetadataTranslator.isSyntheticOverview(
                "A thief who steals corporate secrets through dream-sharing technology is given the inverse task.",
                "Action",
            ),
        )

        val movie = sampleItem(
            id = "mov_real_plot",
            title = "Inception",
            category = "Action",
            type = MediaType.MOVIE,
            genres = listOf("Action", "Sci-Fi"),
            overview = "A thief enters the subconscious of his targets.",
            overviewAr = "لص يدخل إلى أحلام أهدافه لسرقة الأسرار.",
        )
        val arBadges = LocalMetadataTranslator.resolveCardGenreBadges(movie, targetArabic = true)
        assertTrue(arBadges.any { it.contains("أكشن") })
        val enBadges = LocalMetadataTranslator.resolveCardGenreBadges(movie, targetArabic = false)
        assertTrue(enBadges.any { it.equals("Action", ignoreCase = true) })

        val synopsis = LocalMetadataTranslator.buildDisplaySynopsis(movie, targetArabic = true)
        assertEquals("لص يدخل إلى أحلام أهدافه لسرقة الأسرار.", synopsis)

        val seriesJson = """
            {
              "info": {
                "name": "Breaking Bad",
                "plot": "A high school chemistry teacher turned methamphetamine manufacturer partners with a former student.",
                "cast": "Bryan Cranston, Aaron Paul",
                "director": "Vince Gilligan",
                "genre": "Crime / Drama / Thriller",
                "rating": "9.5",
                "releaseDate": "2008-01-20",
                "episode_run_time": "47"
              },
              "episodes": {}
            }
        """.trimIndent()
        val parsedSeries = XtreamClient().parseSeriesDetailsRaw(seriesJson)
        assertNotNull(parsedSeries)
        assertTrue(parsedSeries!!.overview.contains("chemistry teacher"))
        assertTrue(parsedSeries.genres.contains("Crime"))
        assertEquals(2008, parsedSeries.year)
        assertEquals(9.5, parsedSeries.rating, 0.05)
    }

    @Test
    fun geminiMovieSearch_parsesStructuredJson_andMatchesCatalogItems() {
        val rawAiJson = """
            {
              "reply": "إليك ترشيحاتي لأفضل أفلام الأكشن والخيال العلمي:",
              "recommendations": [
                {
                  "title": "Inception",
                  "alternateTitle": "بداية",
                  "year": 2010,
                  "mediaType": "MOVIE",
                  "reason": "فيلم خيال علمي وأكشن عبقري لكريستوفر نولان",
                  "actors": "Leonardo DiCaprio, Tom Hardy",
                  "genres": "Action, Sci-Fi, Thriller",
                  "ratingHint": "8.8/10"
                },
                {
                  "title": "Dark",
                  "alternateTitle": "دارك",
                  "year": 2017,
                  "mediaType": "SERIES",
                  "reason": "مسلسل غموض وسفر عبر الزمن بتقييم مرتفع",
                  "actors": "Louis Hofmann",
                  "genres": "Mystery, Drama",
                  "ratingHint": "8.7/10"
                }
              ]
            }
        """.trimIndent()

        val parsed = com.example.ai.GeminiMovieSearchService.parseRecommendationJson(rawAiJson)
        assertEquals(2, parsed.recommendations.size)
        assertEquals("Inception", parsed.recommendations[0].title)
        assertEquals("MOVIE", parsed.recommendations[0].mediaType)
        assertEquals("SERIES", parsed.recommendations[1].mediaType)

        val catalog = listOf(
            sampleItem("m_inc", "Inception (2010) 4K", "Foreign Movies", MediaType.MOVIE, listOf("Action", "Sci-Fi"), year = 2010),
            sampleItem("live_1", "Inception News", "News", MediaType.LIVE, emptyList()),
        )
        val matched = com.example.ai.GeminiMovieSearchService.matchRecommendationsToCatalog(parsed.recommendations, catalog)
        assertEquals(2, matched.size)
        assertEquals("m_inc", matched[0].matchedCatalogItem?.id)
        assertNull(matched[1].matchedCatalogItem)
    }

    @Test
    fun playbackCursorHelper_preservesSeekTarget_andResolvesNextEpisodeOnEnd() {
        assertEquals(0L, resolveVodResumePositionMs(isLive = true, configResumeMs = 120_000L, currentPosMs = 95_000L, pendingSeekTargetMs = 180_000L))
        assertEquals(185_000L, resolveVodResumePositionMs(isLive = false, configResumeMs = 60_000L, currentPosMs = 90_000L, pendingSeekTargetMs = 185_000L))
        assertEquals(90_000L, resolveVodResumePositionMs(isLive = false, configResumeMs = 60_000L, currentPosMs = 90_000L, pendingSeekTargetMs = null))

        // During grace window right after seeking, reject stale 0ms reset while accepting nearby target
        assertFalse(shouldAcceptPolledPositionMs(reportedPosMs = 0L, pendingSeekTargetMs = 240_000L, msSinceSeekRequested = 500L))
        assertTrue(shouldAcceptPolledPositionMs(reportedPosMs = 241_000L, pendingSeekTargetMs = 240_000L, msSinceSeekRequested = 500L))
        assertTrue(shouldAcceptPolledPositionMs(reportedPosMs = 15_000L, pendingSeekTargetMs = 240_000L, msSinceSeekRequested = 3_500L))

        assertEquals(
            PlaybackEndedAction.PLAY_NEXT_EPISODE,
            resolvePlaybackEndedAction(
                isLive = false,
                liveReconnectCount = 0,
                hasNextEpisodeUrl = true,
                nextEpisodeDismissed = false,
                hasNextEpisodeHandler = true,
            ),
        )
        assertEquals(
            PlaybackEndedAction.CLOSE_PLAYER,
            resolvePlaybackEndedAction(
                isLive = false,
                liveReconnectCount = 0,
                hasNextEpisodeUrl = true,
                nextEpisodeDismissed = true,
                hasNextEpisodeHandler = true,
            ),
        )
        assertEquals(
            PlaybackEndedAction.AUTO_RECONNECT_LIVE,
            resolvePlaybackEndedAction(
                isLive = true,
                liveReconnectCount = 2,
                hasNextEpisodeUrl = false,
                nextEpisodeDismissed = false,
                hasNextEpisodeHandler = true,
            ),
        )
    }

    @Test
    fun controlPanelService_parsesDeviceIdAlias_andRepositoryEnforcesSyncAndNotifications() {
        val deviceIdJson = """
            {"device":{"mac":"11:22:33:44:55:66","deviceId":"998877","method":"M3U_PLAYLIST","name":"Living Room TV","m3u":"http://tv.example.com/list.m3u"}}
        """.trimIndent()
        val parsed = com.example.data.sync.ControlPanelService.parseControlPanelBindingJson(deviceIdJson)
        assertNotNull(parsed)
        assertEquals("11:22:33:44:55:66", parsed!!.macAddress)
        assertEquals("998877", parsed.activationKey)
        assertEquals("M3U_PLAYLIST", parsed.authMethod)
        assertEquals("http://tv.example.com/list.m3u", parsed.m3uUrl)

        val link = "plexo://activate?mac=a2:1b:2c:3d:4e:5f&id=654321&method=XTREAM_SERVER&name=VIP%20Server&url=http%3A%2F%2Fvip.example.tv%3A8080&user=ali&pass=pass99"
        val deepBinding = com.example.data.sync.ControlPanelService.parseActivationDeepLink(link)
        assertNotNull(deepBinding)
        assertEquals("A2:1B:2C:3D:4E:5F", deepBinding!!.macAddress)
        assertEquals("654321", deepBinding.activationKey)
        assertEquals("XTREAM_SERVER", deepBinding.authMethod)
        assertEquals("VIP Server", deepBinding.serverName)
        assertEquals("http://vip.example.tv:8080", deepBinding.serverUrl)
        assertEquals("ali", deepBinding.username)
        assertEquals("pass99", deepBinding.password)

        val now = 1_760_000_000_000L
        val sixHoursMs = 6L * 3_600_000L
        assertFalse(PlexoRepository.shouldRunScheduledAutoSync(ServerUpdateInterval.EVERY_6_HOURS, lastSyncMs = now - sixHoursMs - 10_000L, nowMs = now, isAppActivelyInUse = true))
        assertFalse(PlexoRepository.shouldRunScheduledAutoSync(ServerUpdateInterval.MANUAL_ONLY, lastSyncMs = 0L, nowMs = now, isAppActivelyInUse = false))
        assertFalse(PlexoRepository.shouldRunScheduledAutoSync(ServerUpdateInterval.EVERY_12_HOURS, lastSyncMs = now - sixHoursMs, nowMs = now, isAppActivelyInUse = false))
        assertTrue(PlexoRepository.shouldRunScheduledAutoSync(ServerUpdateInterval.EVERY_6_HOURS, lastSyncMs = now - sixHoursMs - 1_000L, nowMs = now, isAppActivelyInUse = false))

        fun sampleEntity(id: String, title: String, type: MediaType) = MediaItemEntity(
            id = id,
            serverId = 1L,
            title = title,
            originalTitle = title,
            groupKey = id,
            categoryName = "General",
            type = type.name,
            streamUrl = "http://stream.example.com/$id",
            posterUrl = "",
            backdropUrl = "",
            overview = "",
            overviewAr = "",
            genresCsv = "",
            year = 2026,
            rating = 8.0,
            durationMinutes = 90,
            qualityLabel = "FHD",
            audioLanguagesCsv = "en",
            subtitleLanguagesCsv = "ar",
            castCsv = "",
            director = "",
            addedTimestamp = 1_760_000_000_000L,
            seriesId = if (type == MediaType.SERIES) id else "",
            containerExtension = "mp4",
        )
        val candidates = listOf(
            sampleEntity("mov_1", "Dune", MediaType.MOVIE),
            sampleEntity("ser_1", "Severance", MediaType.SERIES),
            sampleEntity("live_1", "Sports 1", MediaType.LIVE),
        )
        assertTrue(PlexoRepository.filterNotificationMediaItems(candidates, masterEnabled = false, moviesEnabled = true, seriesEnabled = true, newMoviesEnabled = true, newEpisodesEnabled = true).isEmpty())
        val onlyMovies = PlexoRepository.filterNotificationMediaItems(candidates, masterEnabled = true, moviesEnabled = true, seriesEnabled = false, newMoviesEnabled = true, newEpisodesEnabled = true)
        assertEquals(listOf("mov_1"), onlyMovies.map { it.id })
        val onlyEpisodes = PlexoRepository.filterNotificationMediaItems(candidates, masterEnabled = true, moviesEnabled = true, seriesEnabled = true, newMoviesEnabled = false, newEpisodesEnabled = true)
        assertEquals(listOf("ser_1"), onlyEpisodes.map { it.id })
    }

    @Test
    fun serverSmartAiRepository_returnsRealCatalogMatchesWithoutPlaceholder() = runBlocking {
        val highRatedAction = sampleItem(
            id = "m_ai_1",
            title = "Top Gun Maverick",
            category = "Action",
            type = MediaType.MOVIE,
            genres = listOf("Action", "Thriller"),
            rating = 8.4,
        ).copy(cast = listOf("Tom Cruise", "Miles Teller"))
        val lowRatedAction = sampleItem(
            id = "m_ai_low",
            title = "Generic Action B",
            category = "Action",
            type = MediaType.MOVIE,
            genres = listOf("Action", "Thriller"),
            rating = 5.2,
        )
        val resultAr = com.example.ai.GeminiMovieSearchService.askMovieAssistant(
            userPrompt = "اقترح لي فيلم أكشن وإثارة تقييمه فوق 8",
            history = emptyList(),
            catalog = listOf(lowRatedAction, highRatedAction),
            isArabic = true,
        )
        assertFalse(resultAr.isPlaceholder)
        assertFalse(resultAr.reply.contains("Firebase"))
        assertTrue(resultAr.recommendations.isNotEmpty())
        assertEquals("Top Gun Maverick", resultAr.recommendations.first().title)
        val matched = com.example.ai.GeminiMovieSearchService.matchRecommendationsToCatalog(
            resultAr.recommendations,
            listOf(lowRatedAction, highRatedAction),
        )
        assertEquals("m_ai_1", matched.first().matchedCatalogItem?.id)
    }

    @Test
    fun controlPanelHeartbeat_parsesActivationManualLoginGateAndAdminMessages() {
        val activationOnlyPayload = """
            {
              "registered": true,
              "device": {
                "macAddress": "A2:1B:2C:3D:4E:5F",
                "activationKey": "112233",
                "activated": true,
                "allowManualUserPass": true,
                "authMethod": "USERNAME_PASSWORD",
                "updatedAtMs": 1765000000000
              },
              "adminMessages": [
                {
                  "id": "msg_1",
                  "title": "Maintenance Notice",
                  "body": "Server upgrade completed tonight.",
                  "priority": "URGENT",
                  "targetMac": "A2:1B:2C:3D:4E:5F",
                  "targetDeviceId": "112233",
                  "createdAtMs": 1765000005000
                }
              ]
            }
        """.trimIndent()

        val outcome = com.example.data.sync.ControlPanelService.parseHeartbeatResponseJson(activationOnlyPayload)
        assertTrue(outcome.registeredOnPanel)
        assertNotNull(outcome.binding)
        assertTrue(outcome.binding!!.activated)
        assertTrue(outcome.binding!!.allowManualUserPass)
        assertFalse(outcome.binding!!.hasProvisionedCredentials())
        assertEquals(1, outcome.adminMessages.size)
        assertEquals("msg_1", outcome.adminMessages.first().id)
        assertEquals("URGENT", outcome.adminMessages.first().priority)

        val pushedPayload = """
            {
              "registered": true,
              "device": {
                "macAddress": "A2:1B:2C:3D:4E:5F",
                "activationKey": "112233",
                "activated": true,
                "allowManualUserPass": false,
                "authMethod": "XTREAM_SERVER",
                "serverName": "VIP Stream",
                "serverUrl": "http://vip.example:8080",
                "username": "user99",
                "password": "secret"
              },
              "adminMessages": []
            }
        """.trimIndent()

        val pushedOutcome = com.example.data.sync.ControlPanelService.parseHeartbeatResponseJson(pushedPayload)
        assertNotNull(pushedOutcome.binding)
        assertTrue(pushedOutcome.binding!!.activated)
        assertFalse(pushedOutcome.binding!!.allowManualUserPass)
        assertTrue(pushedOutcome.binding!!.hasProvisionedCredentials())

        val linkOnlyActivate = "plexo://activate?mac=a2:1b:2c:3d:4e:5f&id=112233&activated=1&manual=1"
        val parsedLink = com.example.data.sync.ControlPanelService.parseActivationDeepLink(linkOnlyActivate)
        assertNotNull(parsedLink)
        assertTrue(parsedLink!!.activated)
        assertTrue(parsedLink.allowManualUserPass)
        assertFalse(parsedLink.hasProvisionedCredentials())

        assertEquals("https://plexo-control-panel.onrender.com", com.example.data.sync.ControlPanelService.DEFAULT_CONTROL_PANEL_URL)
        assertEquals(
            PicturePreset.STANDARD.name,
            UserProfileEntity(serverId = 1L, name = "Viewer", avatarColorHex = 0L, avatarEmoji = "🎬").picturePreset,
        )
        val ar = resolveStrings(AppLanguage.ARABIC)
        val en = resolveStrings(AppLanguage.ENGLISH)
        assertTrue(ar.panelActivatedUnlockBadge.isNotBlank() && en.panelActivatedUnlockBadge.isNotBlank())
        assertTrue(ar.manualLoginCardTitle.isNotBlank() && en.manualLoginCardTitle.isNotBlank())
        assertTrue(ar.adminAlertBannerTitle.isNotBlank() && en.adminAlertBannerTitle.isNotBlank())
    }

    @Test
    fun controlPanelServers_parsesMultipleEntriesDeduplicatesAndResolvesDefault() {
        val multiServerPayload = """
            {
              "registered": true,
              "device": {
                "macAddress": "A2:1B:2C:3D:4E:5F",
                "activationKey": "112233",
                "activated": true,
                "servers": [
                  {
                    "id": "s1",
                    "name": "Server One",
                    "authMethod": "XTREAM_SERVER",
                    "serverUrl": "http://s1.example:8080/",
                    "username": "u1",
                    "password": "p1",
                    "isDefault": false
                  },
                  {
                    "id": "s2",
                    "title": "Backup M3U",
                    "playlistUrl": "http://s2.example/get.php?username=u2&password=p2&type=m3u_plus&output=ts",
                    "default": true
                  },
                  {
                    "id": "s3",
                    "name": "Duplicate Server One",
                    "url": "http://s1.example:8080",
                    "user": "u1",
                    "pass": "p1"
                  }
                ]
              },
              "servers": [
                {
                  "id": "g1",
                  "name": "Global Code",
                  "authMethod": "ACTIVATION_CODE_12",
                  "code": "123456789012"
                }
              ]
            }
        """.trimIndent()

        val outcome = com.example.data.sync.ControlPanelService.parseHeartbeatResponseJson(multiServerPayload)
        val binding = outcome.binding
        assertNotNull(binding)
        assertTrue(binding!!.hasProvisionedCredentials())
        val all = binding.allProvisionedServers(outcome.panelServers)
        assertEquals(3, all.size)
        val defaultServer = com.example.data.sync.ControlPanelService.resolveDefaultServer(all)
        assertEquals("Backup M3U", defaultServer?.name)
        assertEquals("M3U_PLAYLIST", defaultServer?.resolvedAuthMethodName())
        assertTrue(all.any { it.name == "Server One" && it.resolvedAuthMethodName() == "XTREAM_SERVER" })
        assertTrue(all.any { it.name == "Global Code" && it.resolvedAuthMethodName() == "ACTIVATION_CODE_12" })
    }

    @Test
    fun worldSportsService_parsesTheSportsDb_espnHeader_utcDates_andSaudiCrests() {
        val bareUtcMs = WorldSportsService.parseIsoDateMs("2026-12-17T17:30:00")
        val explicitUtcMs = WorldSportsService.parseIsoDateMs("2026-12-17T17:30:00Z")
        assertTrue(bareUtcMs > 0L)
        assertEquals(explicitUtcMs, bareUtcMs)
        assertEquals("20:30", WorldSportsService.formatKickOffClock(bareUtcMs, "Asia/Riyadh"))
        assertEquals("19:30", WorldSportsService.formatKickOffClock(bareUtcMs, "Africa/Cairo"))

        assertEquals("https://a.espncdn.com/i/teamlogos/soccer/500/929.png", WorldSportsService.resolveTeamCrest("Al Hilal", "soccer"))
        assertEquals("https://a.espncdn.com/i/teamlogos/soccer/500/817.png", WorldSportsService.resolveTeamCrest("Al Nassr", "soccer"))
        assertEquals("https://a.espncdn.com/i/teamlogos/soccer/500/2276.png", WorldSportsService.resolveTeamCrest("Al Ittihad", "soccer"))
        assertEquals("https://a.espncdn.com/i/teamlogos/soccer/500/8346.png", WorldSportsService.resolveTeamCrest("Al Ahli", "soccer"))

        val tsdbJson = """
            {
              "events": [
                {
                  "idEvent": "9001",
                  "strLeague": "Saudi Pro League",
                  "strHomeTeam": "Al Hilal",
                  "strAwayTeam": "Al Nassr",
                  "strTimestamp": "2026-12-17T17:30:00",
                  "strStatus": "NS",
                  "idHomeTeam": "134001",
                  "idAwayTeam": "134002",
                  "strHomeTeamBadge": "https://r2.thesportsdb.com/images/media/team/badge/hilal.png",
                  "strAwayTeamBadge": "https://r2.thesportsdb.com/images/media/team/badge/nassr.png",
                  "strVenue": "Kingdom Arena"
                }
              ]
            }
        """.trimIndent()
        val tsdbEvents = WorldSportsService.parseTheSportsDbEventsJson(
            rawJson = tsdbJson,
            isArabic = true,
            timezoneId = "Asia/Riyadh",
            locationCity = "Riyadh",
        )
        assertEquals(1, tsdbEvents.size)
        assertEquals("الهلال السعودي", tsdbEvents.first().homeTeamName)
        assertEquals("النصر السعودي", tsdbEvents.first().awayTeamName)
        assertEquals("Al Hilal", tsdbEvents.first().homeTeamNameEn)
        assertEquals("Al Nassr", tsdbEvents.first().awayTeamNameEn)
        assertEquals("دوري روشن السعودي", tsdbEvents.first().leagueName)
        assertEquals(explicitUtcMs, tsdbEvents.first().startTimeMs)
        assertTrue(tsdbEvents.first().subtitle.contains("20:30"))

        val headerJson = """
            {
              "sports": [
                {
                  "leagues": [
                    {
                      "slug": "uefa.champions",
                      "name": "UEFA Champions League",
                      "events": [
                        {
                          "id": "7701",
                          "date": "2026-12-17T20:00:00Z",
                          "location": "Santiago Bernabeu",
                          "fullStatus": { "type": { "state": "pre", "shortDetail": "20:00" } },
                          "broadcasts": [{ "shortName": "beIN Sports" }],
                          "competitors": [
                            { "id": "86", "homeAway": "home", "displayName": "Real Madrid", "logo": "https://a.espncdn.com/i/teamlogos/soccer/500/86.png" },
                            { "id": "83", "homeAway": "away", "displayName": "Barcelona", "logo": "https://a.espncdn.com/i/teamlogos/soccer/500/83.png" }
                          ]
                        }
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()
        val hdrEvents = WorldSportsService.parseEspnSoccerHeaderJson(
            rawJson = headerJson,
            isArabic = true,
            timezoneId = "Asia/Riyadh",
            locationCity = "Riyadh",
        )
        assertEquals(1, hdrEvents.size)
        assertEquals("ريال مدريد", hdrEvents.first().homeTeamName)
        assertEquals("برشلونة", hdrEvents.first().awayTeamName)
        assertEquals("Real Madrid", hdrEvents.first().homeTeamNameEn)
        assertTrue(hdrEvents.first().broadcastNetworks.contains("beIN Sports"))
    }

    @Test
    fun precomputedSmartSearch_returnsRealMatchesRapidlyOnLargeCatalog() = runBlocking {
        val largeCatalog = (1..10_000).map { i ->
            sampleItem(
                id = "ai_cat_$i",
                title = when (i) {
                    7001 -> "The Matrix"
                    7002 -> "John Wick"
                    7003 -> "Interstellar"
                    else -> "Sample Cinema $i"
                },
                category = "Action Sci-Fi",
                type = MediaType.MOVIE,
                genres = listOf("Action", "Sci-Fi"),
                year = 2014 + (i % 10),
                rating = if (i in 7001..7003) 8.9 else 6.0,
            ).copy(cast = if (i in 7001..7002) listOf("Keanu Reeves") else listOf("Actor $i"))
        }

        val preIndex = LocalMetadataTranslator.prepareCatalogSearchIndex(largeCatalog)
        val t0 = System.nanoTime()
        val result = com.example.ai.GeminiMovieSearchService.askMovieAssistant(
            userPrompt = "أفلام كيانو ريفز أكشن",
            history = emptyList(),
            catalog = largeCatalog,
            isArabic = true,
            precomputedIndex = preIndex,
        )
        val matched = com.example.ai.GeminiMovieSearchService.matchRecommendationsToCatalog(
            result.recommendations,
            largeCatalog,
        )
        val elapsedMs = (System.nanoTime() - t0) / 1_000_000L

        assertFalse(result.isPlaceholder)
        assertTrue(result.recommendations.any { it.title == "The Matrix" || it.title == "John Wick" })
        assertTrue(matched.any { it.matchedCatalogItem?.id in setOf("ai_cat_7001", "ai_cat_7002") })
        assertTrue("Expected fast pre-indexed smart search (<2000ms), took ${elapsedMs}ms", elapsedMs < 2_000L)
    }

    @Test
    fun worldSports_omittedEspnLogo_doesNotFabricate404Url_andHidesGoogleLabel() {
        val sampleMissingLogoJson = """
            {
              "leagues": [{ "slug": "caf.champions", "name": "CAF Champions League" }],
              "events": [
                {
                  "id": "99001",
                  "date": "2026-12-18T18:00:00Z",
                  "status": { "type": { "state": "pre", "shortDetail": "18:00" } },
                  "competitions": [
                    {
                      "competitors": [
                        { "id": "99991", "team": { "id": "99991", "displayName": "Al Test Unknown FC" } },
                        { "id": "99992", "team": { "id": "99992", "displayName": "Second Mystery Club" } }
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()
        val parsed = WorldSportsService.parseEspnScoreboardJson(
            rawJson = sampleMissingLogoJson,
            category = SportCategory.FOOTBALL,
            isArabic = true,
            sportSlugOverride = "soccer",
            leagueSlugOverride = "caf.champions",
            isArabDefault = true,
        )
        assertEquals(1, parsed.size)
        assertEquals("", parsed.first().homeTeamLogo)
        assertEquals("", parsed.first().awayTeamLogo)
        assertTrue(parsed.first().isArabEvent)

        val headerMissingLogoJson = """
            {
              "sports": [
                {
                  "leagues": [
                    {
                      "slug": "caf.confed",
                      "name": "CAF Confederation Cup",
                      "events": [
                        {
                          "id": "99002",
                          "date": "2026-12-18T19:00:00Z",
                          "fullStatus": { "type": { "state": "pre", "shortDetail": "19:00" } },
                          "competitors": [
                            { "id": "99993", "homeAway": "home", "displayName": "Al Test Unknown FC" },
                            { "id": "99994", "homeAway": "away", "displayName": "Second Mystery Club" }
                          ]
                        }
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()
        val hdrParsed = WorldSportsService.parseEspnSoccerHeaderJson(
            rawJson = headerMissingLogoJson,
            isArabic = true,
        )
        assertEquals(1, hdrParsed.size)
        assertEquals("", hdrParsed.first().homeTeamLogo)
        assertEquals("", hdrParsed.first().awayTeamLogo)

        assertFalse(com.example.localization.PlexoStrings(isArabic = true).googleSportsSourceBadge.contains("Google", ignoreCase = true))
        assertFalse(com.example.localization.PlexoStrings(isArabic = false).googleSportsSourceBadge.contains("Google", ignoreCase = true))
    }

    @Test
    fun sportsMode_requiresSportAndDay_andMatchesTomorrowByTimezone() {
        val cursor = com.example.ui.state.HomeCursorState()
        assertNull(cursor.selectedSportCategory)
        assertNull(cursor.selectedSportsWindow)

        cursor.selectedSportCategory = SportCategory.FOOTBALL
        cursor.selectedSportsWindow = 1
        cursor.reset()
        assertNull(cursor.selectedSportCategory)
        assertNull(cursor.selectedSportsWindow)

        val todayMs = WorldSportsService.parseIsoDateMs("2026-12-18T18:00:00Z")
        val tomorrowMs = WorldSportsService.parseIsoDateMs("2026-12-19T18:00:00Z")
        assertTrue(WorldSportsService.isEventOnLocalDayOffset(todayMs, 0, nowMs = todayMs, timezoneId = "Asia/Riyadh"))
        assertFalse(WorldSportsService.isEventOnLocalDayOffset(tomorrowMs, 0, nowMs = todayMs, timezoneId = "Asia/Riyadh"))
        assertTrue(WorldSportsService.isEventOnLocalDayOffset(tomorrowMs, 1, nowMs = todayMs, timezoneId = "Asia/Riyadh"))
        assertFalse(WorldSportsService.isEventOnLocalDayOffset(todayMs, 1, nowMs = todayMs, timezoneId = "Asia/Riyadh"))
    }

    @Test
    fun liveChannelSearch_locksToChannelsAndDisablesAiMode() {
        val state = com.example.ui.state.SmartSearchCursorState()
        assertTrue(state.useAiChatMode)

        state.searchByPeople = true
        state.reset(MediaType.LIVE)
        assertFalse(state.useAiChatMode)
        assertFalse(state.searchByPeople)
        assertEquals(MediaType.LIVE, state.selectedMediaTypeFilter)

        state.reset(null)
        assertTrue(state.useAiChatMode)
        assertNull(state.selectedMediaTypeFilter)
    }

    @Test
    fun guidedSmartSearch_parsesPreferencesAndFiltersInstantly() = runBlocking {
        val parsed = com.example.ai.ServerSmartAiRepository.parseSmartPreferences(
            "اريد مشاهدة فيلم تركي رعب مترجم لا يهم السنة",
        )
        assertEquals(MediaType.MOVIE, parsed.mediaType)
        assertEquals(OriginRegion.TURKISH, parsed.origin)
        assertEquals("horror", parsed.genre)
        assertEquals(com.example.ai.SmartAudioPreference.SUBTITLED, parsed.audio)
        assertEquals(com.example.ai.SmartEraPreference.ANY, parsed.era)

        val multi = com.example.ai.ServerSmartAiRepository.parseSmartPreferences(
            "مسلسل اسيوي اكشن متعدد اللغات",
        )
        assertEquals(MediaType.SERIES, multi.mediaType)
        assertEquals(OriginRegion.ASIAN, multi.origin)
        assertEquals("action", multi.genre)
        assertEquals(com.example.ai.SmartAudioPreference.MULTI_LANG, multi.audio)

        val catalog = listOf(
            sampleItem(
                id = "m_tr_hor",
                title = "Dabbe Horror Subtitled",
                category = "افلام تركية رعب مترجمة",
                type = MediaType.MOVIE,
                genres = listOf("Horror"),
                year = 2024,
                rating = 7.9,
            ).copy(subtitleLanguages = listOf("ar")),
            sampleItem(
                id = "m_ar_com",
                title = "فيلم كوميدي مصري",
                category = "افلام عربية",
                type = MediaType.MOVIE,
                genres = listOf("Comedy"),
                year = 2025,
                rating = 8.1,
            ),
            sampleItem(
                id = "s_kr_act",
                title = "Korean Action Multi",
                category = "مسلسلات كورية اكشن",
                type = MediaType.SERIES,
                genres = listOf("Action"),
                year = 2023,
                rating = 8.6,
            ).copy(audioLanguages = listOf("ko", "ar")),
        )

        val result = com.example.ai.GeminiMovieSearchService.searchWithPreferences(
            prefs = com.example.ai.SmartSearchPreferences(
                mediaType = MediaType.MOVIE,
                origin = OriginRegion.TURKISH,
                genre = "horror",
                audio = com.example.ai.SmartAudioPreference.SUBTITLED,
                era = com.example.ai.SmartEraPreference.ANY,
            ),
            catalog = catalog,
            isArabic = true,
        )
        assertEquals(1, result.directMatches.size)
        assertEquals("m_tr_hor", result.directMatches.first().matchedCatalogItem?.id)
        assertEquals(1, result.recommendations.size)
    }

    @Test
    fun homeSectionVisibility_defaultsAndSerializationRoundTrip() {
        val defaults = com.example.model.HomeSectionVisibility()
        assertEquals(8, com.example.model.HomeSectionVisibility.TOTAL_SECTIONS)
        assertEquals(com.example.model.HomeSectionVisibility.TOTAL_SECTIONS, defaults.enabledCount())

        val customized = defaults.copy(
            showWeatherClock = false,
            showSeasonalDecor = false,
            showHeroPoster = false,
        )
        assertEquals(com.example.model.HomeSectionVisibility.TOTAL_SECTIONS - 3, customized.enabledCount())

        val parser = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val encoded = parser.encodeToString(
            com.example.model.HomeSectionVisibility.serializer(),
            customized,
        )
        val decoded = parser.decodeFromString(
            com.example.model.HomeSectionVisibility.serializer(),
            encoded,
        )
        assertEquals(customized, decoded)

        // Legacy JSON containing removed row toggles must deserialize cleanly with new toggles defaulting to true
        val legacyJson = """{"showWeatherClock":false,"showContinueWatching":false,"showPickedMovies":false,"showFavorites":false,"showSportsQuickNav":false}"""
        val migrated = parser.decodeFromString(
            com.example.model.HomeSectionVisibility.serializer(),
            legacyJson,
        )
        assertFalse(migrated.showWeatherClock)
        assertTrue(migrated.showSubscriptionInfo)
        assertTrue(migrated.showSeasonalDecor)
        assertTrue(migrated.showAmbientBackdrop)
        assertTrue(migrated.showHeroPoster)
        assertTrue(migrated.showSportsHub)
    }

    @Test
    fun xtreamM3uPlusLink_parsesCredentialsAndStreamsEpisodesInChunks() {
        val parsed = XtreamClient.parseXtreamFromM3uUrl(
            "http://example.invalid/get.php?username=demo_user&password=demo_pass&type=m3u_plus&output=ts"
        )
        assertNotNull(parsed)
        assertEquals("http://example.invalid", parsed?.first)
        assertEquals("demo_user", parsed?.second)
        assertEquals("demo_pass", parsed?.third)

        val sb = StringBuilder("#EXTM3U\n")
        for (i in 1..1005) {
            val season = if (i <= 999) 1 else 2
            val ep = if (i <= 999) i else i - 999
            sb.append("#EXTINF:-1 group-title=\"Series\",Sample Show S")
                .append(season.toString().padStart(2, '0'))
                .append('E')
                .append(ep.toString().padStart(2, '0'))
                .append('\n')
                .append("http://example.invalid/series/demo_user/demo_pass/")
                .append(i)
                .append(".mp4\n")
        }
        val flushedEpisodes = mutableListOf<Int>()
        val flushedMedia = mutableListOf<Int>()
        val result = M3uParser.parseStream(
            reader = sb.toString().reader().buffered(),
            serverId = 77L,
            onEpisodeBatchReady = { batch -> flushedEpisodes.add(batch.size) },
            onBatchReady = { batch -> flushedMedia.add(batch.size) },
        )
        assertTrue(result.episodes.isEmpty())
        assertEquals(2, flushedEpisodes.size)
        assertEquals(1000, flushedEpisodes[0])
        assertEquals(5, flushedEpisodes[1])
        assertEquals(1, flushedMedia.sum())
    }

    @Test
    fun hlsPlaylistParser_selectsCompactBalancedVariantAndParsesAes128Segments() {
        val master = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=350000,RESOLUTION=426x240
            low/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=1350000,RESOLUTION=1280x720
            hd720/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=8500000,RESOLUTION=3840x2160
            uhd4k/index.m3u8
        """.trimIndent()
        val chosen = com.example.data.download.HlsPlaylistParser.selectOptimalHlsVariant(
            masterContent = master,
            baseUrl = "https://cdn.example.com/movie/master.m3u8",
        )
        assertNotNull(chosen)
        assertEquals("https://cdn.example.com/movie/hd720/index.m3u8", chosen!!.url)
        assertEquals(720, chosen.height)

        val mediaPlaylist = """
            #EXTM3U
            #EXT-X-VERSION:7
            #EXT-X-MEDIA-SEQUENCE:10
            #EXT-X-KEY:METHOD=AES-128,URI="keys/enc.key",IV=0x0000000000000000000000000000000A
            #EXT-X-MAP:URI="init.mp4"
            #EXTINF:4.0,
            seg1.m4s
            #EXTINF:4.0,
            seg2.m4s
        """.trimIndent()
        val parsed = com.example.data.download.HlsPlaylistParser.parseHlsMediaPlaylist(
            content = mediaPlaylist,
            baseUrl = "https://cdn.example.com/movie/hd720/index.m3u8",
        )
        assertEquals("https://cdn.example.com/movie/hd720/init.mp4", parsed.initSegmentUrl)
        assertEquals(2, parsed.segments.size)
        assertEquals("https://cdn.example.com/movie/hd720/seg1.m4s", parsed.segments[0].url)
        assertEquals(10L, parsed.segments[0].sequenceNumber)
        assertEquals(11L, parsed.segments[1].sequenceNumber)
        assertEquals("AES-128", parsed.segments[0].key?.method)
        assertEquals("https://cdn.example.com/movie/hd720/keys/enc.key", parsed.segments[0].key?.uri)
    }

    @Test
    fun screensaverHighResUpgrade_andStorageFormatting() {
        assertEquals(
            "https://image.tmdb.org/t/p/original/abc123.jpg",
            com.example.screensaver.upgradeImageUrlToHighRes("https://image.tmdb.org/t/p/w500/abc123.jpg"),
        )
        assertEquals(
            "https://image.tmdb.org/t/p/original/backdrop.jpg",
            com.example.screensaver.upgradeImageUrlToHighRes("https://image.tmdb.org/t/p/w780/backdrop.jpg"),
        )
        assertEquals(
            "http://iptv.local:8080/posters/movie1.jpg",
            com.example.screensaver.upgradeImageUrlToHighRes("http://iptv.local:8080/posters/movie1.jpg"),
        )
        assertEquals("500 B", com.example.data.download.StorageSpaceHelper.formatBytes(500L))
        assertEquals("2 KB", com.example.data.download.StorageSpaceHelper.formatBytes(2048L))
        assertEquals("420.0 MB", com.example.data.download.StorageSpaceHelper.formatBytes(420L * 1024L * 1024L))
        assertEquals("1.50 GB", com.example.data.download.StorageSpaceHelper.formatBytes((1.5 * 1024.0 * 1024.0 * 1024.0).toLong()))
    }

    @Test
    fun controlPanel_parsesSubscriberNameAndMultipleServers() {
        val jsonPayload = """
            {
              "registered": true,
              "device": {
                "macAddress": "A2:1B:2C:3D:4E:5F",
                "activationKey": "482910",
                "subscriberName": "أحمد محمد",
                "activated": true,
                "serverName": "Server 1",
                "serverUrl": "http://s1.example.com:8080",
                "username": "user1",
                "password": "p1",
                "servers": [
                  {
                    "id": "srv_1",
                    "name": "Server 1",
                    "authMethod": "XTREAM_SERVER",
                    "serverUrl": "http://s1.example.com:8080",
                    "username": "user1",
                    "password": "p1",
                    "isDefault": true,
                    "isConnected": false
                  },
                  {
                    "id": "srv_2",
                    "name": "Server 2 Backup",
                    "authMethod": "M3U_PLAYLIST",
                    "m3uUrl": "https://cdn.example.com/list.m3u8",
                    "isDefault": false,
                    "isConnected": true
                  }
                ]
              }
            }
        """.trimIndent()
        val outcome = com.example.data.sync.ControlPanelService.parseHeartbeatResponseJson(jsonPayload)
        val binding = outcome.binding
        assertNotNull(binding)
        assertEquals("أحمد محمد", binding!!.subscriberName)
        assertEquals(2, binding.servers.size)
        assertEquals("srv_1", binding.servers[0].id)
        assertTrue(binding.servers[0].isDefault)
        assertFalse(binding.servers[0].isConnected)
        assertEquals("srv_2", binding.servers[1].id)
        assertTrue(binding.servers[1].isConnected)
        assertEquals("M3U_PLAYLIST", binding.servers[1].authMethod)
    }

    @Test
    fun mediaGroupingUtils_extractQualityDoesNotGuessAndFormatsVerifiedResolution() {
        assertEquals("", MediaGroupingUtils.extractQuality("فيلم تجريبي", "أفلام عربية"))
        assertEquals("", MediaGroupingUtils.extractQuality("Mystery Drama 2024", "Movies"))
        assertEquals("4K UHD", MediaGroupingUtils.extractQuality("Dune 4K", "Movies"))
        assertEquals("FHD 1080p", MediaGroupingUtils.extractQuality("Inception 1080p", "Movies"))
        assertEquals("4K • 2160p", MediaGroupingUtils.formatVerifiedPosterResolution(3840, 2160))
        assertEquals("1080p FHD", MediaGroupingUtils.formatVerifiedPosterResolution(1920, 1080))
        assertEquals("720p HD", MediaGroupingUtils.formatVerifiedPosterResolution(1280, 720))
        assertEquals("480p SD", MediaGroupingUtils.formatVerifiedPosterResolution(854, 480))
        assertEquals("", MediaGroupingUtils.formatVerifiedPosterResolution(0, 0))
    }

    @Test
    fun deviceMemoryProfile_andLowRamPlayerTuning_scaleMemoryFootprintDown() {
        val low = com.example.util.DeviceMemoryProfile.configFor(isLowRamDevice = true, memoryClassMb = 128)
        val mid = com.example.util.DeviceMemoryProfile.configFor(isLowRamDevice = false, memoryClassMb = 256)
        val high = com.example.util.DeviceMemoryProfile.configFor(isLowRamDevice = false, memoryClassMb = 512)

        assertEquals(com.example.util.MemoryTier.LOW, low.tier)
        assertEquals(com.example.util.MemoryTier.MID, mid.tier)
        assertEquals(com.example.util.MemoryTier.HIGH, high.tier)
        assertTrue(low.coilMemoryPercent < mid.coilMemoryPercent)
        assertTrue(low.coilDiskCacheBytes < high.coilDiskCacheBytes)
        assertTrue(low.posterDecodeWidthPx < high.posterDecodeWidthPx)
        assertEquals(1, low.maxModeCatalogCacheEntries)

        val lowUltra = PlexoPlayerFactory.buildTuningSpecForRamTier(ultra4kMode = true, isLowRam = true, memoryClassMb = 128)
        val lowStd = PlexoPlayerFactory.buildTuningSpecForRamTier(ultra4kMode = false, isLowRam = true, memoryClassMb = 128)
        val highUltra = PlexoPlayerFactory.buildTuningSpecForRamTier(ultra4kMode = true, isLowRam = false, memoryClassMb = 512)

        assertTrue(lowUltra.targetBufferBytes < highUltra.targetBufferBytes)
        assertTrue(lowStd.targetBufferBytes < lowUltra.targetBufferBytes)
        assertTrue(lowStd.maxBufferMs < highUltra.maxBufferMs)
        assertTrue(lowStd.maxRequests < highUltra.maxRequests)
    }

    @Test
    fun tvChannelPublisher_buildsDeepLinksAndSelectsLatestUniqueMoviesAndSeries() {
        val rawId = "mov_123/special 4k"
        val deepLink = com.example.tv.PlexoTvChannelPublisher.buildMediaDeepLinkUri(rawId)
        assertTrue(deepLink.startsWith("plexo://media?id="))
        assertEquals(rawId, com.example.tv.PlexoTvChannelPublisher.parseMediaDeepLinkId(deepLink))
        assertNull(com.example.tv.PlexoTvChannelPublisher.parseMediaDeepLinkId("plexo://sync?token=abc"))

        val live = sampleItem("ch_1", "Live Sport", "Sports", MediaType.LIVE, listOf("Sports"), serverOrder = 1)
            .copy(posterUrl = "https://img/live.jpg", addedTimestamp = 9_999L)
        val movieOld = sampleItem("m_old", "Old Film", "Action", MediaType.MOVIE, listOf("Action"), serverOrder = 2)
            .copy(posterUrl = "https://img/old.jpg", addedTimestamp = 1_000L, groupKey = "old film")
        val movieDupA = sampleItem("m_new_a", "Hero 4K", "Action", MediaType.MOVIE, listOf("Action"), serverOrder = 3)
            .copy(posterUrl = "https://img/hero.jpg", addedTimestamp = 5_000L, groupKey = "hero", qualityLabel = "4K UHD", rating = 8.6, year = 2025)
        val movieDupB = sampleItem("m_new_b", "Hero HD", "Action", MediaType.MOVIE, listOf("Action"), serverOrder = 4)
            .copy(posterUrl = "https://img/hero2.jpg", addedTimestamp = 4_900L, groupKey = "hero")
        val seriesNew = sampleItem("s_new", "Desert Drama", "Drama", MediaType.SERIES, listOf("Drama"), serverOrder = 5)
            .copy(posterUrl = "https://img/ser.jpg", addedTimestamp = 6_000L, groupKey = "desert drama", year = 2025)

        val picked = com.example.tv.PlexoTvChannelPublisher.selectTopLatestAdditions(
            listOf(live, movieOld, movieDupA, movieDupB, seriesNew),
            limit = 10,
        )
        assertEquals(listOf("s_new", "m_new_a", "m_old"), picked.map { it.id })

        val descAr = com.example.tv.PlexoTvChannelPublisher.buildProgramDescription(movieDupA, isArabic = true)
        assertTrue(descAr.contains("فيلم"))
        assertTrue(descAr.contains("4K UHD"))
        assertTrue(descAr.contains("8.6"))
        assertTrue(descAr.contains("2025"))

        val descEn = com.example.tv.PlexoTvChannelPublisher.buildProgramDescription(seriesNew, isArabic = false)
        assertTrue(descEn.contains("Series"))
    }

    @Test
    fun tvPosterCardFraming_keepsPortraitUncroppedAndFillsLandscape16By9() {
        val portrait = com.example.tv.PlexoTvChannelPublisher.computeCardFramingLayout(
            srcWidth = 600,
            srcHeight = 900,
            dstWidth = 640,
            dstHeight = 360,
        )
        assertFalse(portrait.isLandscapeFill)
        assertTrue(portrait.destLeft > 0f)
        assertTrue(portrait.destRight < 640f)
        val portraitOutAspect = (portrait.destRight - portrait.destLeft) / (portrait.destBottom - portrait.destTop)
        assertEquals(600f / 900f, portraitOutAspect, 0.01f)

        val landscape = com.example.tv.PlexoTvChannelPublisher.computeCardFramingLayout(
            srcWidth = 1280,
            srcHeight = 720,
            dstWidth = 640,
            dstHeight = 360,
        )
        assertTrue(landscape.isLandscapeFill)
        assertEquals(0f, landscape.destLeft, 0.01f)
        assertEquals(640f, landscape.destRight, 0.01f)

        val progress = com.example.data.ServerSyncProgress(
            isSyncing = true,
            syncedCount = 1250,
            stageLabelAr = "جاري تحديث الأفلام...",
            stageLabelEn = "Syncing Movies...",
            percent = 54,
        )
        assertEquals("جاري تحديث الأفلام...", progress.stageLabel(isArabic = true))
        assertEquals("Syncing Movies...", progress.stageLabel(isArabic = false))
    }

    @Test
    fun tvAndMobileFullPosterFitLayout_neverCropsAnyAspectRatio() {
        val targets = listOf(
            Triple(400, 600, 0.96f to 0.96f), // Google TV compact 2:3 poster row card
            Triple(640, 360, 0.90f to 0.92f), // Legacy 16:9 card
            Triple(900, 450, 0.86f to 0.90f), // Mobile BigPictureStyle (2:1)
            Triple(256, 256, 0.92f to 0.92f), // Mobile collapsed large icon (1:1)
        )
        val sources = listOf(
            600 to 900,   // Portrait 2:3
            800 to 800,   // Square 1:1
            1280 to 720,  // Landscape 16:9
            2100 to 900,  // Ultrawide 21:9
        )
        for ((dstW, dstH, ratios) in targets) {
            for ((srcW, srcH) in sources) {
                val layout = com.example.tv.PlexoTvChannelPublisher.computeFullPosterFitLayout(
                    srcWidth = srcW,
                    srcHeight = srcH,
                    dstWidth = dstW,
                    dstHeight = dstH,
                    heightFillRatio = ratios.first,
                    widthFillRatio = ratios.second,
                )
                assertFalse(layout.isLandscapeFill)
                assertTrue(layout.destLeft >= 0f)
                assertTrue(layout.destTop >= 0f)
                assertTrue(layout.destRight <= dstW.toFloat() + 0.01f)
                assertTrue(layout.destBottom <= dstH.toFloat() + 0.01f)
                val outAspect = (layout.destRight - layout.destLeft) / (layout.destBottom - layout.destTop)
                val srcAspect = srcW.toFloat() / srcH.toFloat()
                assertEquals(srcAspect, outAspect, 0.01f)
            }
        }
    }

    @Test
    fun updateAppWillCloseWarning_isPresentInArabicAndEnglish() {
        val ar = resolveStrings(AppLanguage.ARABIC)
        val en = resolveStrings(AppLanguage.ENGLISH)

        assertTrue(ar.updateAppWillCloseTitle.contains("إغلاق التطبيق"))
        assertTrue(ar.updateAppWillCloseWarning.contains("إغلاق"))
        assertTrue(ar.updateClosingNowMessage.contains("إغلاق التطبيق"))

        assertTrue(en.updateAppWillCloseTitle.lowercase().contains("close"))
        assertTrue(en.updateAppWillCloseWarning.lowercase().contains("close"))
        assertTrue(en.updateClosingNowMessage.lowercase().contains("close"))
    }

    @Test
    fun bilingualSearch_scriptDetectionAndLanguageFirstPriority() {
        val arScript = com.example.data.translation.LocalMetadataTranslator.Companion.QueryScript.ARABIC
        val latinScript = com.example.data.translation.LocalMetadataTranslator.Companion.QueryScript.LATIN
        val neutralScript = com.example.data.translation.LocalMetadataTranslator.Companion.QueryScript.NEUTRAL

        assertEquals(arScript, com.example.data.translation.LocalMetadataTranslator.detectQueryScript("اب"))
        assertEquals(arScript, com.example.data.translation.LocalMetadataTranslator.detectQueryScript("  فيلم 2024"))
        assertEquals(latinScript, com.example.data.translation.LocalMetadataTranslator.detectQueryScript("ab"))
        assertEquals(latinScript, com.example.data.translation.LocalMetadataTranslator.detectQueryScript("The Matrix"))
        assertEquals(neutralScript, com.example.data.translation.LocalMetadataTranslator.detectQueryScript("2024"))

        val arabicMovie = sampleItem(
            id = "ar_1",
            title = "الأرض المفقودة",
            category = "Arabic Movies",
            type = MediaType.MOVIE,
            genres = listOf("Drama"),
        )
        val englishMovie = sampleItem(
            id = "en_1",
            title = "Lost Land",
            category = "English Movies",
            type = MediaType.MOVIE,
            genres = listOf("Drama"),
        )

        assertEquals(0, com.example.data.translation.LocalMetadataTranslator.itemScriptPriority(arabicMovie, arScript))
        assertEquals(1, com.example.data.translation.LocalMetadataTranslator.itemScriptPriority(englishMovie, arScript))
        assertEquals(0, com.example.data.translation.LocalMetadataTranslator.itemScriptPriority(englishMovie, latinScript))
        assertEquals(1, com.example.data.translation.LocalMetadataTranslator.itemScriptPriority(arabicMovie, latinScript))

        assertEquals(0, com.example.data.translation.LocalMetadataTranslator.personScriptPriority("عادل إمام", arScript))
        assertEquals(1, com.example.data.translation.LocalMetadataTranslator.personScriptPriority("Tom Hanks", arScript))
        assertEquals(0, com.example.data.translation.LocalMetadataTranslator.personScriptPriority("Tom Hanks", latinScript))
        assertEquals(1, com.example.data.translation.LocalMetadataTranslator.personScriptPriority("عادل إمام", latinScript))
    }

    @Test
    fun mediaGroupingUtils_fastNonRegexHelpersMatchExpectedResults() {
        assertEquals("dune", MediaGroupingUtils.normalizeGroupKey("Dune [4K] (2021) BluRay x265"))
        assertEquals("فيلم الارض", MediaGroupingUtils.normalizeGroupKey("فيلم الارض (مترجم) FHD 1080p"))
        assertEquals(2024, MediaGroupingUtils.extractYear("Kingdom (2024) 4K"))
        assertEquals(1999, MediaGroupingUtils.extractYear("The Matrix 1999 Remastered"))
        assertEquals(2024, MediaGroupingUtils.extractYear("No Year Movie"))
        assertEquals("8K UHD", MediaGroupingUtils.extractQuality("Demo Channel 8K"))
        assertEquals("FHD 1080p", MediaGroupingUtils.extractQuality("Movie Full HD"))
        assertEquals("HD 720p", MediaGroupingUtils.extractQuality("News HD"))
        assertEquals("SD 480p", MediaGroupingUtils.extractQuality("Channel 480p"))
        assertEquals("FHD HEVC", MediaGroupingUtils.extractQuality("Channel H265"))
    }

    @Test
    fun networkProtectionManager_parsesDohAndTraceAndBuildsVlcProxyOptions() {
        val mgr = com.example.data.network.NetworkProtectionManager
        assertTrue(mgr.shouldBypassHost("127.0.0.1"))
        assertTrue(mgr.shouldBypassHost("192.168.1.50"))
        assertTrue(mgr.shouldBypassHost("localhost"))
        assertFalse(mgr.shouldBypassHost("iptv.example.com"))
        assertTrue(mgr.isLocalOrPrivateHost("10.0.0.5"))
        assertTrue(mgr.isLocalOrPrivateHost("172.16.4.2"))
        assertFalse(mgr.isLocalOrPrivateHost("8.8.8.8"))

        val sampleDoh = """{"Status":0,"Answer":[{"name":"test.com","type":1,"TTL":120,"data":"104.21.1.2"}]}"""
        val ips = mgr.parseDohJsonIps(sampleDoh)
        assertEquals(1, ips.size)
        assertEquals("104.21.1.2", ips[0].hostAddress)

        val trace = "fl=123\nip=203.0.113.42\nloc=DE\n"
        val (ip, loc) = mgr.parseCloudflareTrace(trace)
        assertEquals("203.0.113.42", ip)
        assertEquals("DE", loc)

        val socksOpts = mgr.getVlcProxyOptions(
            com.example.model.NetworkProtectionConfig(
                mode = com.example.model.AntiBlockMode.CUSTOM_PROXY,
                proxyProtocol = com.example.model.ProxyProtocol.SOCKS5,
                proxyHost = "127.0.0.1",
                proxyPort = 10808,
                proxyUsername = "u1",
                proxyPassword = "p1",
            )
        )
        assertEquals(listOf("--socks=127.0.0.1:10808", "--socks-user=u1", "--socks-pwd=p1"), socksOpts)

        val httpOpts = mgr.getVlcProxyOptions(
            com.example.model.NetworkProtectionConfig(
                mode = com.example.model.AntiBlockMode.CUSTOM_PROXY,
                proxyProtocol = com.example.model.ProxyProtocol.HTTP,
                proxyHost = "proxy.example.com",
                proxyPort = 8080,
            )
        )
        assertEquals(listOf("--http-proxy=http://proxy.example.com:8080"), httpOpts)
        assertTrue(
            mgr.getVlcProxyOptions(
                com.example.model.NetworkProtectionConfig(mode = com.example.model.AntiBlockMode.DOH_ANTI_BLOCK)
            ).isEmpty()
        )
        val defaultCfg = com.example.model.NetworkProtectionConfig()
        assertEquals(com.example.model.AntiBlockMode.OFF, defaultCfg.mode)
        assertTrue(mgr.getVlcProxyOptions(defaultCfg).isEmpty())
    }

    @Test
    fun seasonalThemeManager_detectsSeasonsHolidaysAndHijriOccasions() {
        val mgr = com.example.ui.theme.SeasonalThemeManager
        // Fixed holiday & New Year windows
        assertEquals(com.example.ui.theme.SeasonalOccasion.CHRISTMAS, mgr.detectOccasion(2026, 12, 26))
        assertEquals(com.example.ui.theme.SeasonalOccasion.NEW_YEAR, mgr.detectOccasion(2026, 12, 31))
        assertEquals(com.example.ui.theme.SeasonalOccasion.NEW_YEAR, mgr.detectOccasion(2027, 1, 1))
        // Astronomical / meteorological seasons
        assertEquals(com.example.ui.theme.SeasonalOccasion.WINTER, mgr.detectOccasion(2026, 1, 15))
        assertEquals(com.example.ui.theme.SeasonalOccasion.SPRING, mgr.detectOccasion(2026, 4, 15))
        assertEquals(com.example.ui.theme.SeasonalOccasion.SUMMER, mgr.detectOccasion(2026, 7, 15))
        assertEquals(com.example.ui.theme.SeasonalOccasion.AUTUMN, mgr.detectOccasion(2026, 10, 15))

        // Verify Hijri religious occasions for 2026 using Kuwaiti tabular conversion
        val ramadanDate = (1..28).firstOrNull { d -> mgr.gregorianToHijri(2026, 2, d).month == 9 }
            ?: (1..31).first { d -> mgr.gregorianToHijri(2026, 3, d).month == 9 }
        val ramadanMonth = if (mgr.gregorianToHijri(2026, 2, ramadanDate).month == 9) 2 else 3
        assertEquals(
            com.example.ui.theme.SeasonalOccasion.RAMADAN,
            mgr.detectOccasion(2026, ramadanMonth, ramadanDate),
        )
        val eidFitrDay = (1..31).first { d ->
            val h = mgr.gregorianToHijri(2026, 3, d)
            h.month == 10 && h.day == 1
        }
        assertEquals(
            com.example.ui.theme.SeasonalOccasion.EID_AL_FITR,
            mgr.detectOccasion(2026, 3, eidFitrDay),
        )
        val eidAdhaDay = (1..31).first { d ->
            val h = mgr.gregorianToHijri(2026, 5, d)
            h.month == 12 && h.day == 10
        }
        assertEquals(
            com.example.ui.theme.SeasonalOccasion.EID_AL_ADHA,
            mgr.detectOccasion(2026, 5, eidAdhaDay),
        )
        val hijriNewYearDay = (1..30).first { d ->
            val h = mgr.gregorianToHijri(2026, 6, d)
            h.month == 1 && h.day == 1
        }
        assertEquals(
            com.example.ui.theme.SeasonalOccasion.ISLAMIC_NEW_YEAR,
            mgr.detectOccasion(2026, 6, hijriNewYearDay),
        )
        val mawlidDay = (1..31).first { d ->
            val h = mgr.gregorianToHijri(2026, 8, d)
            h.month == 3 && h.day == 12
        }
        assertEquals(
            com.example.ui.theme.SeasonalOccasion.PROPHET_BIRTHDAY,
            mgr.detectOccasion(2026, 8, mawlidDay),
        )
    }

    @Test
    fun seasonalThemeManager_resolvesModesAndAppliesThemeSafely() {
        val mgr = com.example.ui.theme.SeasonalThemeManager
        val dec26Ms = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 26, 12, 0, 0)
        }.timeInMillis
        assertEquals(
            com.example.ui.theme.SeasonalOccasion.CHRISTMAS,
            mgr.resolveActiveOccasion("AUTO", dec26Ms),
        )
        assertEquals(
            com.example.ui.theme.SeasonalOccasion.NONE,
            mgr.resolveActiveOccasion("OFF", dec26Ms),
        )
        assertEquals(
            com.example.ui.theme.SeasonalOccasion.RAMADAN,
            mgr.resolveActiveOccasion("ramadan", dec26Ms),
        )
        assertEquals(
            com.example.ui.theme.SeasonalOccasion.CHRISTMAS,
            mgr.resolveActiveOccasion("UNKNOWN_VALUE", dec26Ms),
        )

        val base = PlexoThemeCatalog.resolve(PlexoAppTheme.OCEAN_SAPPHIRE)
        assertEquals(base, mgr.applyOccasionToTheme(base, com.example.ui.theme.SeasonalOccasion.NONE))

        val ramadanTheme = mgr.applyOccasionToTheme(base, com.example.ui.theme.SeasonalOccasion.RAMADAN, PlexoProfileMode.ORIGINAL)
        assertEquals(com.example.ui.theme.SeasonalOccasion.RAMADAN.primaryAccent, ramadanTheme.primary)
        assertEquals("RAMADAN", ramadanTheme.badgeLabel)

        val kidsTheme = mgr.applyOccasionToTheme(base, com.example.ui.theme.SeasonalOccasion.RAMADAN, PlexoProfileMode.KIDS)
        assertEquals(base.primary, kidsTheme.primary)
        assertEquals(com.example.ui.theme.SeasonalOccasion.RAMADAN.glowTop, kidsTheme.brandGlowTop)
        assertEquals("RAMADAN", kidsTheme.badgeLabel)
    }

    @Test
    fun playbackErrorRecovery_handles401And503WithoutSpammingAndSharesCookies() {
        // 1. LoadErrorHandlingPolicy stops immediately on 401/403/404 for both Live and VOD
        assertEquals(
            androidx.media3.common.C.TIME_UNSET,
            PlexoPlayerFactory.computeLoadErrorRetryDelayMs(httpCode = 401, errorCount = 1, isLiveOrPreview = true),
        )
        assertEquals(
            androidx.media3.common.C.TIME_UNSET,
            PlexoPlayerFactory.computeLoadErrorRetryDelayMs(httpCode = 401, errorCount = 1, isLiveOrPreview = false),
        )
        assertEquals(
            androidx.media3.common.C.TIME_UNSET,
            PlexoPlayerFactory.computeLoadErrorRetryDelayMs(httpCode = 404, errorCount = 1, isLiveOrPreview = false),
        )

        // 2. HTTP 503 applies gentle backoff and caps retries to protect overloaded/single-connection servers
        assertEquals(
            1_200L,
            PlexoPlayerFactory.computeLoadErrorRetryDelayMs(httpCode = 503, errorCount = 1, isLiveOrPreview = true),
        )
        assertEquals(
            androidx.media3.common.C.TIME_UNSET,
            PlexoPlayerFactory.computeLoadErrorRetryDelayMs(httpCode = 503, errorCount = 2, isLiveOrPreview = true),
        )
        assertEquals(
            2_400L,
            PlexoPlayerFactory.computeLoadErrorRetryDelayMs(httpCode = 503, errorCount = 2, isLiveOrPreview = false),
        )
        assertEquals(
            androidx.media3.common.C.TIME_UNSET,
            PlexoPlayerFactory.computeLoadErrorRetryDelayMs(httpCode = 503, errorCount = 3, isLiveOrPreview = false),
        )

        // 3. Recovery planner tries one alternate UA on 401, then jumps to alternate URL, and NEVER loops back on 401
        val attempts = PlexoPlayerFactory.buildPlaybackAttempts(
            streamUrl = "http://stream.example.invalid/live/demo/pass/101.m3u8",
            isLive = true,
            isOffline = false,
            preferredAuthUserAgent = PlexoPlayerFactory.UA_TIVIMATE,
        )
        assertEquals(PlexoPlayerFactory.UA_TIVIMATE, attempts.first().userAgent)

        val first401 = PlexoPlayerFactory.resolveNextPlaybackRecovery(
            attempts = attempts,
            currentAttemptIndex = 0,
            httpCode = 401,
            isLive = true,
            liveReconnectCount = 0,
            failedUaCountForCurrentUrl = 1,
        )
        assertEquals(1, first401.nextAttemptIndex)
        assertFalse(first401.reconnectLoop)
        assertEquals(450L, first401.delayMs)

        val second401 = PlexoPlayerFactory.resolveNextPlaybackRecovery(
            attempts = attempts,
            currentAttemptIndex = 1,
            httpCode = 401,
            isLive = true,
            liveReconnectCount = 0,
            failedUaCountForCurrentUrl = 2,
        )
        assertNotNull(second401.nextAttemptIndex)
        assertTrue(attempts[second401.nextAttemptIndex!!].streamUrl != attempts[0].streamUrl)
        assertFalse(second401.reconnectLoop)

        val final401 = PlexoPlayerFactory.resolveNextPlaybackRecovery(
            attempts = attempts,
            currentAttemptIndex = attempts.lastIndex,
            httpCode = 401,
            isLive = true,
            liveReconnectCount = 0,
            failedUaCountForCurrentUrl = 2,
        )
        assertNull(final401.nextAttemptIndex)
        assertFalse(final401.reconnectLoop)

        // 4. Transient 503 allows bounded reconnect loop with backoff
        val final503 = PlexoPlayerFactory.resolveNextPlaybackRecovery(
            attempts = attempts,
            currentAttemptIndex = attempts.lastIndex,
            httpCode = 503,
            isLive = true,
            liveReconnectCount = 0,
            failedUaCountForCurrentUrl = 1,
        )
        assertTrue(final503.reconnectLoop)
        assertEquals(0, final503.nextAttemptIndex)
        assertEquals(1_500L, final503.delayMs)

        // 5. Shared CookieJar preserves domain cookies across redirect subdomains
        val loginUrl = okhttp3.HttpUrl.Builder()
            .scheme("http")
            .host("panel.example.invalid")
            .addPathSegment("player_api.php")
            .build()
        val redirectUrl = okhttp3.HttpUrl.Builder()
            .scheme("http")
            .host("lb1.panel.example.invalid")
            .addPathSegments("live/demo/pass/101.ts")
            .build()
        val cookie = okhttp3.Cookie.Builder()
            .name("cf_session")
            .value("tok123")
            .domain("example.invalid")
            .path("/")
            .expiresAt(System.currentTimeMillis() + 60_000L)
            .build()
        XtreamClient.sharedCookieJar.saveFromResponse(loginUrl, listOf(cookie))
        val loaded = XtreamClient.sharedCookieJar.loadForRequest(redirectUrl)
        assertTrue(loaded.any { it.name == "cf_session" && it.value == "tok123" })
    }

    @Test
    fun explicitExitPolicy_alwaysFinishesAndRemovesTaskOnTvAndMobile() {
        assertEquals(
            MainActivity.ExitAction.FINISH_AFFINITY,
            MainActivity.resolveExitAction(isTvDevice = true, sdkInt = 28, isTaskRoot = true),
        )
        assertEquals(
            MainActivity.ExitAction.FINISH_AFFINITY,
            MainActivity.resolveExitAction(isTvDevice = true, sdkInt = 34, isTaskRoot = true),
        )
        assertEquals(
            MainActivity.ExitAction.FINISH_AND_REMOVE_TASK,
            MainActivity.resolveExitAction(isTvDevice = false, sdkInt = 31, isTaskRoot = true),
        )
        assertEquals(
            MainActivity.ExitAction.FINISH_AND_REMOVE_TASK,
            MainActivity.resolveExitAction(isTvDevice = false, sdkInt = 30, isTaskRoot = true),
        )
        assertEquals(
            MainActivity.ExitAction.FINISH_AFFINITY,
            MainActivity.resolveExitAction(isTvDevice = true, sdkInt = 34, isTaskRoot = false),
        )
        assertEquals(
            MainActivity.ExitAction.FINISH_AFFINITY,
            MainActivity.resolveExitAction(isTvDevice = false, sdkInt = 34, isTaskRoot = false),
        )
    }

    @Test
    fun cleanProcessExitGuard_onlyTerminatesWhenExplicitlyRequestedAndNoActivityStarted() {
        assertTrue(
            PlexoApplication.shouldTerminateProcessAfterExit(
                exitRequested = true,
                expectedGeneration = 3L,
                currentGeneration = 3L,
                startedActivities = 0,
            )
        )
        assertFalse(
            PlexoApplication.shouldTerminateProcessAfterExit(
                exitRequested = false,
                expectedGeneration = 3L,
                currentGeneration = 3L,
                startedActivities = 0,
            )
        )
        assertFalse(
            PlexoApplication.shouldTerminateProcessAfterExit(
                exitRequested = true,
                expectedGeneration = 3L,
                currentGeneration = 4L,
                startedActivities = 0,
            )
        )
        assertFalse(
            PlexoApplication.shouldTerminateProcessAfterExit(
                exitRequested = true,
                expectedGeneration = 3L,
                currentGeneration = 3L,
                startedActivities = 1,
            )
        )
    }

    @Test
    fun tvLauncherWake_handlesMainCategoryAndTaskFlags() {
        assertTrue(
            MainActivity.shouldWakeForegroundOnNewIntent(
                action = android.content.Intent.ACTION_MAIN,
                flags = 0,
                hasLauncherCategory = false,
            )
        )
        assertTrue(
            MainActivity.shouldWakeForegroundOnNewIntent(
                action = null,
                flags = 0,
                hasLauncherCategory = true,
            )
        )
        assertTrue(
            MainActivity.shouldWakeForegroundOnNewIntent(
                action = null,
                flags = android.content.Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED,
                hasLauncherCategory = false,
            )
        )
        assertFalse(
            MainActivity.shouldWakeForegroundOnNewIntent(
                action = android.content.Intent.ACTION_VIEW,
                flags = 0,
                hasLauncherCategory = false,
            )
        )
    }

    @Test
    fun progressiveCatalogSync_emitsRapidlyThenThrottles() {
        // Initial ramp from 120 items -> 1620 items emits immediately so Live/Movies/Series populate fast
        assertTrue(
            PlexoRepository.shouldEmitProgressiveCatalogUpdate(
                previousCount = 120,
                newCount = 1_620,
                elapsedMs = 150L,
                delta = 1_500,
            )
        )
        // Small early jump emits immediately too
        assertTrue(
            PlexoRepository.shouldEmitProgressiveCatalogUpdate(
                previousCount = 120,
                newCount = 600,
                elapsedMs = 100L,
                delta = 480,
            )
        )
        // Tiny change or empty does not churn UI
        assertFalse(
            PlexoRepository.shouldEmitProgressiveCatalogUpdate(
                previousCount = 120,
                newCount = 120,
                elapsedMs = 5_000L,
                delta = 0,
            )
        )
        // Large catalog throttles rapid emissions to avoid stalling CPU
        assertFalse(
            PlexoRepository.shouldEmitProgressiveCatalogUpdate(
                previousCount = 12_000,
                newCount = 14_000,
                elapsedMs = 600L,
                delta = 2_000,
            )
        )
        // Large catalog emits smoothly after throttle window with meaningful growth
        assertTrue(
            PlexoRepository.shouldEmitProgressiveCatalogUpdate(
                previousCount = 12_000,
                newCount = 20_000,
                elapsedMs = 3_600L,
                delta = 8_000,
            )
        )
    }

    @Test
    fun cursorWindowRecovery_detectsErrorAndShrinksPageSize() {
        val exactCrash = IllegalStateException(
            "Couldn't read row 874, col 0 from CursorWindow. Make sure the Cursor is initialized correctly before accessing data from it."
        )
        assertTrue(PlexoRepository.isCursorWindowException(exactCrash))
        assertTrue(PlexoRepository.isCursorWindowException(RuntimeException("wrapped", exactCrash)))
        assertFalse(PlexoRepository.isCursorWindowException(IllegalArgumentException("other error")))

        assertEquals(250, PlexoRepository.nextSmallerCursorPageSize(900))
        assertEquals(75, PlexoRepository.nextSmallerCursorPageSize(250))
        assertEquals(1, PlexoRepository.nextSmallerCursorPageSize(75))
        assertEquals(1, PlexoRepository.nextSmallerCursorPageSize(1))
    }

    @Test
    fun franchiseBaseTitleExtraction_handlesSequelsYearsAndArabic() {
        assertEquals("john wick", PlexoRepository.extractFranchiseBaseTitle("John Wick"))
        assertEquals("john wick", PlexoRepository.extractFranchiseBaseTitle("John Wick: Chapter 4 (2023) 4K"))
        assertEquals("john wick", PlexoRepository.extractFranchiseBaseTitle("John Wick 2"))
        assertEquals("avatar", PlexoRepository.extractFranchiseBaseTitle("Avatar: The Way of Water (2022)"))
        assertEquals("godfather", PlexoRepository.extractFranchiseBaseTitle("The Godfather Part II"))
        assertEquals("ولاد رزق", PlexoRepository.extractFranchiseBaseTitle("فيلم ولاد رزق 3: القاضية 2024"))
        assertEquals("ولاد رزق", PlexoRepository.extractFranchiseBaseTitle("ولاد رزق الجزء الثاني"))
        assertEquals("الفيل الازرق", PlexoRepository.extractFranchiseBaseTitle("الفيل الأزرق 2"))
    }

    @Test
    fun internetSpeedMath_computesTrimmedPingAndSustainedThroughput() {
        val ping = com.example.data.network.InternetSpeedService.computePingStats(listOf(28L, 30L, 32L, 30L, 250L))
        assertEquals(30L, ping.avgMs)
        assertEquals(28L, ping.minMs)
        assertTrue(ping.jitterMs > 0L)

        // 10 MB in 1 second = 80 Mbps (decimal)
        val mbps = com.example.data.network.InternetSpeedService.computeThroughputMbps(
            bytes = 10_000_000L,
            elapsedNs = 1_000_000_000L,
        )
        assertEquals(80.0, mbps, 0.01)

        // Drops the 2 initial slow-start samples and produces a realistic sustained speed
        val sustained = com.example.data.network.InternetSpeedService.computeSustainedMbps(
            samplesMbps = listOf(8.0, 18.0, 62.0, 66.0, 68.0, 70.0, 72.0, 95.0),
            fallbackBytes = 1L,
            fallbackElapsedNs = 1_000_000_000L,
        )
        assertTrue(sustained in 65.0..75.0)
    }
}




