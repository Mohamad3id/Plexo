package com.example

import com.example.data.local.WatchHistoryEntity
import com.example.data.network.OpenDemoCatalog
import com.example.data.translation.LocalMetadataTranslator
import com.example.model.CatalogQuickFilter
import com.example.model.CatalogSortMode
import com.example.model.CategoryOrderHelper
import com.example.model.EpgProgram
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.SubtitleColorOption
import com.example.model.SubtitleStyleConfig
import com.example.player.PlexoPlayerFactory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
