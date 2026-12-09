package com.example.model

import com.example.data.local.ProfileCategoryConfigEntity
import com.example.data.local.WatchHistoryEntity
import java.util.Locale

data class CategoryDisplayConfig(
    val categoryName: String,
    val sortOrder: Int,
    val isHidden: Boolean,
    val itemCount: Int,
)

enum class CatalogSortMode {
    SERVER_ORDER,
    LATEST_ADDED,
    ALPHABETICAL,
    TOP_RATED,
}

enum class CatalogQuickFilter {
    ALL,
    FAVORITES,
    LATEST,
}

object CategoryOrderHelper {

    private val kidsAnimeStrongKeywords = listOf(
        "أطفال", "اطفال", "طفل", "انيمي", "أنيمي", "انمي", "أنمي",
        "كرتون", "رسوم متحركة", "رسوم", "ديزني", "بيكسار", "سبيستون",
        "براعم", "توم وجيري", "نيكلوديون", "ماجد", "كراميش", "طيور الجنة", "سمسم",
        "mbc3", "mbc 3", "cn arabic", "jeem", "baraem", "nick jr", "baby tv",
        "kids", "kid", "children", "child", "anime", "animation", "animated",
        "cartoon", "toon", "disney", "pixar", "spacetoon", "nickelodeon",
        "cartoon network", "junior", "baby",
    )

    private val kidsBlockedKeywords = listOf(
        "رعب", "horror", "جريمة", "crime", "إثارة", "اثارة", "thriller",
        "18+", "+18", "adults", "adult", "للكبار", "سياس", "أخبار", "اخبار",
        "news", "حرب", "war", "مصارع", "wwe", "ufc", "كازينو", "casino",
    )

    fun isKidsAndAnimeItem(item: MediaItem): Boolean {
        val catLower = item.categoryName.lowercase(Locale.ROOT)
        val genresLower = item.genres.joinToString(" ").lowercase(Locale.ROOT)
        val titleLower = "${item.title} ${item.originalTitle}".lowercase(Locale.ROOT)
        val overviewLower = "${item.overview} ${item.overviewAr}".lowercase(Locale.ROOT)
        val combinedStrict = "$catLower | $genresLower | $titleLower"

        if (kidsBlockedKeywords.any { combinedStrict.contains(it) }) {
            return false
        }

        return when (item.type) {
            MediaType.LIVE -> kidsAnimeStrongKeywords.any { kw ->
                catLower.contains(kw) || titleLower.contains(kw) || genresLower.contains(kw)
            }
            MediaType.MOVIE, MediaType.SERIES -> kidsAnimeStrongKeywords.any { kw ->
                catLower.contains(kw) || genresLower.contains(kw) || titleLower.contains(kw) || overviewLower.contains(kw)
            }
        }
    }

    fun filterForKidsProfile(
        catalog: List<MediaItem>,
        isKidsMode: Boolean,
    ): List<MediaItem> {
        if (!isKidsMode) return catalog
        return catalog.filter { isKidsAndAnimeItem(it) }
    }

    private val arabicKeywords = listOf("عرب", "عربي", "مصري", "خليجي", "سوري", "لبناني", "شامي", "مغربي", "arabic", "arab", "egypt", "khaleeji", "rotana", "mbc", "shahid")
    private val asianKeywords = listOf("آسي", "اسيوي", "كوري", "ياباني", "صيني", "تايلندي", "asian", "korea", "korean", "kdrama", "japan", "japanese", "china", "chinese", "anime")
    private val indianKeywords = listOf("هند", "هندي", "بوليود", "بوليوود", "indian", "india", "hindi", "bollywood", "tamil", "telugu")
    private val turkishKeywords = listOf("ترك", "تركي", "مدبلج", "turkish", "turkey", "turk")

    fun detectOrigin(item: MediaItem): OriginRegion {
        val hay = "${item.categoryName} ${item.title} ${item.originalTitle} ${item.genres.joinToString(" ")} ${item.audioLanguages.joinToString(" ")}".lowercase(Locale.ROOT)
        return when {
            arabicKeywords.any { hay.contains(it) } || item.title.any { it in '\u0600'..'\u06FF' } -> OriginRegion.ARABIC
            indianKeywords.any { hay.contains(it) } -> OriginRegion.INDIAN
            asianKeywords.any { hay.contains(it) } -> OriginRegion.ASIAN
            turkishKeywords.any { hay.contains(it) } -> OriginRegion.TURKISH
            else -> OriginRegion.FOREIGN
        }
    }

    fun matchesOrigin(item: MediaItem, origin: OriginRegion): Boolean {
        if (origin == OriginRegion.ALL) return true
        val hay = "${item.categoryName} ${item.title} ${item.originalTitle} ${item.genres.joinToString(" ")} ${item.audioLanguages.joinToString(" ")}".lowercase(Locale.ROOT)
        return when (origin) {
            OriginRegion.ALL -> true
            OriginRegion.ARABIC -> arabicKeywords.any { hay.contains(it) } || item.title.any { it in '\u0600'..'\u06FF' }
            OriginRegion.ASIAN -> asianKeywords.any { hay.contains(it) }
            OriginRegion.INDIAN -> indianKeywords.any { hay.contains(it) }
            OriginRegion.TURKISH -> turkishKeywords.any { hay.contains(it) }
            OriginRegion.FOREIGN -> !arabicKeywords.any { hay.contains(it) } &&
                !asianKeywords.any { hay.contains(it) } &&
                !indianKeywords.any { hay.contains(it) } &&
                !turkishKeywords.any { hay.contains(it) } ||
                hay.contains("english") || hay.contains("foreign") || hay.contains("أجنبي") || hay.contains("اجنبي") || hay.contains("hollywood") || hay.contains("usa")
        }
    }

    private val genreKeywordMap: Map<String, List<String>> = mapOf(
        "drama" to listOf("drama", "dramatic", "دراما", "درامي", "تراجيد", "اجتماعي", "tragedy"),
        "horror" to listOf("horror", "scary", "slasher", "رعب", "مرعب", "مخيف"),
        "action" to listOf("action", "أكشن", "اكشن", "أكشين", "حركة", "قتال", "معارك", "إثارة وقتال"),
        "sci-fi" to listOf("sci-fi", "scifi", "sci fi", "science fiction", "خيال علمي", "الخيال العلمي", "فضاء"),
        "comedy" to listOf("comedy", "comic", "funny", "كوميديا", "كوميدي", "كوميد", "ساخر"),
        "adventure" to listOf("adventure", "مغامرة", "مغامرات", "مغامر"),
        "crime" to listOf("crime", "criminal", "detective", "gangster", "جريمة", "جرائم", "مافيا", "عصابات", "بوليسي"),
        "romance" to listOf("romance", "romantic", "love", "رومانسي", "رومانسية", "رومانس", "حب"),
        "family" to listOf("family", "عائلي", "عائلة", "اسري", "أسري"),
        "documentary" to listOf("documentary", "docu", "وثائقي", "وثائقية", "وثائقيات"),
        "kids" to listOf("kids", "kid", "children", "child", "أطفال", "اطفال", "طفل", "كرتون", "cartoon"),
        "anime" to listOf("anime", "animation", "animated", "أنيمي", "انيمي", "أنمي", "انمي", "رسوم متحركة"),
        "thriller" to listOf("thriller", "suspense", "mystery", "إثارة", "اثارة", "تشويق", "غموض"),
    )

    fun matchesGenre(item: MediaItem, genreFilter: String): Boolean {
        val clean = genreFilter.trim()
        if (clean.isEmpty() || clean.equals("ALL", ignoreCase = true)) return true
        val normalizedKey = clean.lowercase(Locale.ROOT)
        val synonyms = genreKeywordMap[normalizedKey] ?: listOf(normalizedKey)
        val hay = (
            item.genres +
                item.categoryName +
                item.genres.flatMap { g ->
                    val gl = g.trim().lowercase(Locale.ROOT)
                    genreKeywordMap.entries.firstOrNull { (_, kws) -> kws.any { gl.contains(it) } }?.value ?: emptyList()
                }
            ).joinToString(" | ").lowercase(Locale.ROOT)
        return synonyms.any { kw -> hay.contains(kw) }
    }

    fun applyCatalogSortAndFilter(
        items: List<MediaItem>,
        sortMode: CatalogSortMode,
        quickFilter: CatalogQuickFilter,
        favoriteIds: Set<String>,
        selectedCategory: String,
        allLabel: String,
        yearFilter: String = "ALL",
        minRating: Double = 0.0,
        originFilter: OriginRegion = OriginRegion.ALL,
        genreFilter: String = "ALL",
    ): List<MediaItem> {
        val filtered = items.filter { item ->
            val matchesCat = selectedCategory == allLabel || item.categoryName.trim() == selectedCategory
            val matchesQuick = when (quickFilter) {
                CatalogQuickFilter.ALL -> true
                CatalogQuickFilter.FAVORITES -> item.id in favoriteIds
                CatalogQuickFilter.LATEST -> true
            }
            val matchesYear = when (yearFilter) {
                "2024+" -> item.year >= 2024
                "2020-2023" -> item.year in 2020..2023
                "CLASSIC" -> item.year < 2020
                else -> true
            }
            val matchesRating = item.rating >= minRating
            val matchesOriginRegion = matchesOrigin(item, originFilter)
            val matchesGenreFilter = matchesGenre(item, genreFilter)
            matchesCat && matchesQuick && matchesYear && matchesRating && matchesOriginRegion && matchesGenreFilter
        }

        val effectiveSort = if (quickFilter == CatalogQuickFilter.LATEST && sortMode == CatalogSortMode.SERVER_ORDER) {
            CatalogSortMode.LATEST_ADDED
        } else {
            sortMode
        }

        val sorted = when (effectiveSort) {
            CatalogSortMode.SERVER_ORDER -> filtered.sortedBy { it.serverOrder }
            CatalogSortMode.LATEST_ADDED -> filtered.sortedWith(
                compareByDescending<MediaItem> { it.addedTimestamp }.thenBy { it.serverOrder }
            )
            CatalogSortMode.ALPHABETICAL -> filtered.sortedWith(
                compareBy<MediaItem> { it.title.lowercase(Locale.ROOT) }.thenBy { it.serverOrder }
            )
            CatalogSortMode.TOP_RATED -> filtered.sortedWith(
                compareByDescending<MediaItem> { it.rating }.thenByDescending { it.year }
            )
        }

        return if (quickFilter == CatalogQuickFilter.LATEST) sorted.take(40) else sorted
    }

    fun buildPersonalizedRecommendations(
        visibleCatalog: List<MediaItem>,
        watchHistory: List<WatchHistoryEntity>,
        favoriteIds: Set<String>,
        searchInterests: List<String>,
        limit: Int = 18,
    ): List<MediaItem> {
        val vodCatalog = visibleCatalog.filter { it.type != MediaType.LIVE }
        val pool = vodCatalog.ifEmpty { visibleCatalog }
        if (pool.isEmpty()) return emptyList()

        val watchedIds = watchHistory.map { it.mediaId }.toSet()
        val historyTitles = watchHistory.map { it.title.lowercase(Locale.ROOT) }
        val seedItems = visibleCatalog.filter { it.id in favoriteIds || it.id in watchedIds }

        val seedGenres = seedItems.flatMap { it.genres }.map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }.toSet()
        val seedCategories = seedItems.map { it.categoryName.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }.toSet()
        val seedPeople = (seedItems.map { it.director } + seedItems.flatMap { it.cast })
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
            .toSet()
        val normalizedSearches = searchInterests.map { it.trim().lowercase(Locale.ROOT) }.filter { it.length >= 2 }

        val hasSignals = seedItems.isNotEmpty() || normalizedSearches.isNotEmpty()
        if (!hasSignals) {
            return pool.sortedWith(
                compareByDescending<MediaItem> { it.rating }.thenByDescending { it.addedTimestamp }
            ).distinctBy { it.groupKey }.take(limit)
        }

        val scored = pool
            .filter { candidate ->
                candidate.id !in watchedIds &&
                    historyTitles.none { ht -> ht.startsWith(candidate.title.lowercase(Locale.ROOT)) }
            }
            .ifEmpty { pool }
            .map { candidate ->
                var score = 0.0
                val genres = candidate.genres.map { it.trim().lowercase(Locale.ROOT) }
                val cat = candidate.categoryName.trim().lowercase(Locale.ROOT)
                val title = "${candidate.title} ${candidate.originalTitle}".lowercase(Locale.ROOT)
                val director = candidate.director.trim().lowercase(Locale.ROOT)
                val cast = candidate.cast.map { it.trim().lowercase(Locale.ROOT) }
                val overview = "${candidate.overview} ${candidate.overviewAr}".lowercase(Locale.ROOT)

                score += genres.count { it in seedGenres } * 4.5
                if (cat in seedCategories) score += 2.5
                if (director.isNotBlank() && director in seedPeople) score += 3.5
                score += cast.count { it in seedPeople } * 3.0

                normalizedSearches.forEachIndexed { idx, term ->
                    val recencyWeight = ((normalizedSearches.size - idx).toDouble() / normalizedSearches.size.coerceAtLeast(1)) + 0.5
                    if (title.contains(term) || cat.contains(term) || genres.any { it.contains(term) } ||
                        director.contains(term) || cast.any { it.contains(term) } || overview.contains(term)
                    ) {
                        score += 5.5 * recencyWeight
                    }
                }

                if (candidate.id in favoriteIds) score += 1.5
                score += (candidate.rating / 10.0)
                candidate to score
            }
            .sortedByDescending { it.second }
            .map { it.first }
            .distinctBy { it.groupKey }

        return scored.take(limit)
    }

    fun buildPickedMovies(
        visibleCatalog: List<MediaItem>,
        watchHistory: List<WatchHistoryEntity>,
        favoriteIds: Set<String>,
        searchInterests: List<String>,
        limit: Int = 18,
    ): List<MediaItem> = buildPersonalizedRecommendations(
        visibleCatalog = visibleCatalog.filter { it.type == MediaType.MOVIE },
        watchHistory = watchHistory,
        favoriteIds = favoriteIds,
        searchInterests = searchInterests,
        limit = limit,
    )

    fun buildPickedSeries(
        visibleCatalog: List<MediaItem>,
        watchHistory: List<WatchHistoryEntity>,
        favoriteIds: Set<String>,
        searchInterests: List<String>,
        limit: Int = 18,
    ): List<MediaItem> = buildPersonalizedRecommendations(
        visibleCatalog = visibleCatalog.filter { it.type == MediaType.SERIES },
        watchHistory = watchHistory,
        favoriteIds = favoriteIds,
        searchInterests = searchInterests,
        limit = limit,
    )

    fun latestAddedInCategory(
        items: List<MediaItem>,
        selectedCategory: String,
        allLabel: String,
        limit: Int = 15,
    ): List<MediaItem> {
        val scoped = if (selectedCategory == allLabel) {
            items
        } else {
            items.filter { it.categoryName.trim() == selectedCategory.trim() }
        }
        return scoped
            .sortedWith(compareByDescending<MediaItem> { it.addedTimestamp }.thenBy { it.serverOrder })
            .distinctBy { it.groupKey }
            .take(limit)
    }

    fun extractServerCategories(
        catalog: List<MediaItem>,
        mediaType: MediaType,
    ): List<String> {
        return catalog
            .asSequence()
            .filter { it.type == mediaType && it.categoryName.isNotBlank() }
            .groupBy { it.categoryName.trim() }
            .entries
            .sortedBy { (_, list) -> list.minOfOrNull { it.serverOrder } ?: Int.MAX_VALUE }
            .map { it.key }
    }

    fun mergeCategoryConfigs(
        catalog: List<MediaItem>,
        configs: List<ProfileCategoryConfigEntity>,
        mediaType: MediaType,
    ): List<CategoryDisplayConfig> {
        val groupedByCat = catalog
            .filter { it.type == mediaType && it.categoryName.isNotBlank() }
            .groupBy { it.categoryName.trim() }
        val countsByCat = groupedByCat.mapValues { it.value.size }
        val serverCategories = groupedByCat.entries
            .sortedBy { (_, list) -> list.minOfOrNull { it.serverOrder } ?: Int.MAX_VALUE }
            .map { it.key }
        val configMap = configs
            .filter { it.mediaType == mediaType.name }
            .associateBy { it.categoryName }

        if (configMap.isEmpty()) {
            return serverCategories.mapIndexed { idx, name ->
                CategoryDisplayConfig(
                    categoryName = name,
                    sortOrder = idx,
                    isHidden = false,
                    itemCount = countsByCat[name] ?: 0,
                )
            }
        }

        val serverIndexMap = serverCategories.withIndex().associate { it.value to it.index }
        return serverCategories
            .map { name ->
                val cfg = configMap[name]
                CategoryDisplayConfig(
                    categoryName = name,
                    sortOrder = cfg?.sortOrder ?: (10_000 + (serverIndexMap[name] ?: 0)),
                    isHidden = cfg?.isHidden ?: false,
                    itemCount = countsByCat[name] ?: 0,
                )
            }
            .sortedBy { it.sortOrder }
            .mapIndexed { index, cfg -> cfg.copy(sortOrder = index) }
    }

    fun orderedVisibleCategories(
        catalog: List<MediaItem>,
        configs: List<ProfileCategoryConfigEntity>,
        mediaType: MediaType,
    ): List<String> {
        return mergeCategoryConfigs(catalog, configs, mediaType)
            .filter { !it.isHidden }
            .map { it.categoryName }
    }

    fun applyCategoryFilterAndOrder(
        catalog: List<MediaItem>,
        configs: List<ProfileCategoryConfigEntity>,
    ): List<MediaItem> {
        if (configs.isEmpty()) return catalog

        val configsByType = configs.groupBy { it.mediaType }
        if (configsByType.isEmpty()) return catalog

        val categoryIndexByType = MediaType.entries.associateWith { type ->
            val typeConfigs = configsByType[type.name].orEmpty()
            val serverCats = extractServerCategories(catalog, type)
            val serverIdx = serverCats.withIndex().associate { it.value to it.index }
            val cfgMap = typeConfigs.associateBy { it.categoryName }
            if (cfgMap.isEmpty()) {
                emptyMap()
            } else {
                serverCats
                    .sortedBy { name -> cfgMap[name]?.sortOrder ?: (10_000 + (serverIdx[name] ?: 0)) }
                    .withIndex()
                    .associate { it.value to it.index }
            }
        }

        val hiddenSetByType = MediaType.entries.associateWith { type ->
            configsByType[type.name].orEmpty()
                .filter { it.isHidden }
                .map { it.categoryName }
                .toSet()
        }

        val filtered = catalog.filter { item ->
            val hidden = hiddenSetByType[item.type].orEmpty()
            item.categoryName.trim() !in hidden
        }

        // Preserve exact serverOrder if no custom category ordering exists for that MediaType;
        // otherwise sort categories by user's sortOrder while strictly preserving serverOrder within each category.
        val hasCustomOrderByType = MediaType.entries.associateWith { type ->
            !configsByType[type.name].isNullOrEmpty()
        }

        val itemsByType = filtered.groupBy { it.type }
        val result = mutableListOf<MediaItem>()
        // Keep items grouped or interleaved cleanly in original catalog type pass while honoring per-type ordering
        val orderedIterators = MediaType.entries.associateWith { type ->
            val list = itemsByType[type].orEmpty()
            if (hasCustomOrderByType[type] == true) {
                val catOrder = categoryIndexByType[type].orEmpty()
                list.sortedWith(
                    compareBy<MediaItem> { catOrder[it.categoryName.trim()] ?: Int.MAX_VALUE }
                        .thenBy { it.serverOrder }
                ).iterator()
            } else {
                list.iterator()
            }
        }

        filtered.forEach { originalSlot ->
            val iter = orderedIterators[originalSlot.type]
            if (iter != null && iter.hasNext()) {
                result.add(iter.next())
            }
        }
        return result
    }
}
