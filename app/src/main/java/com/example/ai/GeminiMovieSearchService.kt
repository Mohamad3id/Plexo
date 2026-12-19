package com.example.ai

import com.example.data.network.ImdbArabicMetadataFetcher
import com.example.data.translation.LocalMetadataTranslator
import com.example.model.CategoryOrderHelper
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.OriginRegion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

enum class SmartAudioPreference {
    ANY,
    SUBTITLED,
    DUBBED,
    MULTI_LANG,
    ORIGINAL,
}

enum class SmartEraPreference {
    ANY,
    RECENT_2024_PLUS,
    YEARS_2020_2023,
    CLASSIC_PRE_2020,
    HIGH_RATED,
}

data class SmartSearchPreferences(
    val mediaType: MediaType? = null,
    val origin: OriginRegion = OriginRegion.ALL,
    val genre: String = "ALL",
    val audio: SmartAudioPreference = SmartAudioPreference.ANY,
    val era: SmartEraPreference = SmartEraPreference.ANY,
    val minRating: Double? = null,
    val keywords: String = "",
) {
    fun hasAnyStructuredFilter(): Boolean =
        mediaType != null ||
            origin != OriginRegion.ALL ||
            !genre.equals("ALL", ignoreCase = true) ||
            audio != SmartAudioPreference.ANY ||
            era != SmartEraPreference.ANY ||
            minRating != null

    fun toReadableSummary(isArabic: Boolean): String {
        val parts = mutableListOf<String>()
        if (mediaType != null) {
            parts += when (mediaType) {
                MediaType.MOVIE -> if (isArabic) "فيلم" else "Movie"
                MediaType.SERIES -> if (isArabic) "مسلسل" else "Series"
                MediaType.LIVE -> if (isArabic) "قناة" else "Channel"
            }
        }
        if (origin != OriginRegion.ALL) {
            parts += when (origin) {
                OriginRegion.ARABIC -> if (isArabic) "عربي" else "Arabic"
                OriginRegion.FOREIGN -> if (isArabic) "أجنبي" else "Foreign"
                OriginRegion.ASIAN -> if (isArabic) "آسيوي" else "Asian"
                OriginRegion.TURKISH -> if (isArabic) "تركي" else "Turkish"
                OriginRegion.INDIAN -> if (isArabic) "هندي" else "Indian"
                OriginRegion.ALL -> ""
            }
        }
        if (!genre.equals("ALL", ignoreCase = true) && genre.isNotBlank()) {
            parts += LocalMetadataTranslator.translateLabel(genre, isArabic)
        }
        if (audio != SmartAudioPreference.ANY) {
            parts += when (audio) {
                SmartAudioPreference.SUBTITLED -> if (isArabic) "مترجم" else "Subtitled"
                SmartAudioPreference.DUBBED -> if (isArabic) "مدبلج" else "Dubbed"
                SmartAudioPreference.MULTI_LANG -> if (isArabic) "متعدد اللغات" else "Multi-language"
                SmartAudioPreference.ORIGINAL -> if (isArabic) "أصلي" else "Original"
                SmartAudioPreference.ANY -> ""
            }
        }
        if (era != SmartEraPreference.ANY) {
            parts += when (era) {
                SmartEraPreference.RECENT_2024_PLUS -> if (isArabic) "حديث (2024+)" else "Recent (2024+)"
                SmartEraPreference.YEARS_2020_2023 -> "2020–2023"
                SmartEraPreference.CLASSIC_PRE_2020 -> if (isArabic) "كلاسيك" else "Classic"
                SmartEraPreference.HIGH_RATED -> if (isArabic) "تقييم عالي (+7.5)" else "High Rated (7.5+)"
                SmartEraPreference.ANY -> ""
            }
        }
        if (minRating != null && era != SmartEraPreference.HIGH_RATED) {
            parts += if (isArabic) "تقييم +$minRating" else "Rated $minRating+"
        }
        if (keywords.isNotBlank()) {
            parts += keywords.trim()
        }
        return if (parts.isEmpty()) {
            if (isArabic) "لا يهم (أفضل المقترحات من السيرفر)" else "Any (Top Server Picks)"
        } else {
            parts.filter { it.isNotBlank() }.joinToString(" • ")
        }
    }
}

data class AiConversationTurn(
    val role: String,
    val text: String,
)

data class GeminiTitleRecommendation(
    val title: String,
    val alternateTitle: String = "",
    val year: Int = 0,
    val mediaType: String = "MOVIE",
    val reason: String = "",
    val actors: String = "",
    val genres: String = "",
    val ratingHint: String = "",
)

data class GeminiRecommendationResult(
    val reply: String,
    val recommendations: List<GeminiTitleRecommendation>,
    val rawJson: String,
    val isPlaceholder: Boolean = true,
    val directMatches: List<GeminiMatchedRecommendation> = emptyList(),
)

data class GeminiMatchedRecommendation(
    val recommendation: GeminiTitleRecommendation,
    val matchedCatalogItem: MediaItem? = null,
)

/**
 * Single abstraction for conversational cinema recommendations backed by the connected server catalog.
 */
interface AiRepository {
    suspend fun askMovieAssistant(
        userPrompt: String,
        history: List<AiConversationTurn>,
        catalog: List<MediaItem>,
        isArabic: Boolean,
    ): GeminiRecommendationResult
}

/**
 * Real server-backed Smart Search engine combining bilingual NLP intent parsing,
 * cached multi-token catalog scoring, synopsis/genre matching, and bounded parallel
 * IMDb/Wikipedia cross-resolution against playable items on the user's connected IPTV server.
 */
class ServerSmartAiRepository : AiRepository {

    private data class CachedSearchDocsKey(
        val size: Int,
        val firstId: String?,
        val midId: String?,
        val lastId: String?,
    )

    @Volatile
    private var cachedDocsPair: Pair<CachedSearchDocsKey, List<LocalMetadataTranslator.Companion.PreparedSearchDoc>>? = null

    private fun catalogSignature(catalog: List<MediaItem>): CachedSearchDocsKey = CachedSearchDocsKey(
        size = catalog.size,
        firstId = catalog.firstOrNull()?.id,
        midId = catalog.getOrNull(catalog.size / 2)?.id,
        lastId = catalog.lastOrNull()?.id,
    )

    override suspend fun askMovieAssistant(
        userPrompt: String,
        history: List<AiConversationTurn>,
        catalog: List<MediaItem>,
        isArabic: Boolean,
    ): GeminiRecommendationResult = askMovieAssistant(
        userPrompt = userPrompt,
        history = history,
        catalog = catalog,
        isArabic = isArabic,
        precomputedIndex = null,
    )

    suspend fun askMovieAssistant(
        userPrompt: String,
        history: List<AiConversationTurn>,
        catalog: List<MediaItem>,
        isArabic: Boolean,
        precomputedIndex: LocalMetadataTranslator.Companion.PreparedCatalogSearchIndex? = null,
    ): GeminiRecommendationResult {
        val cleanPrompt = userPrompt.trim()
        if (catalog.isEmpty()) {
            val emptyReply = if (isArabic) {
                "لا توجد أفلام أو مسلسلات محملة من السيرفر حالياً. تأكد من الاتصال بالسيرفر أو قم بتحديث القوائم أولاً."
            } else {
                "No movies, series, or channels are currently loaded from your server. Connect or refresh your server catalog first."
            }
            return GeminiRecommendationResult(
                reply = emptyReply,
                recommendations = emptyList(),
                rawJson = "",
                isPlaceholder = false,
                directMatches = emptyList(),
            )
        }

        val parsedPrefs = parseSmartPreferences(cleanPrompt)
        if (parsedPrefs.hasAnyStructuredFilter() && parsedPrefs.keywords.isBlank()) {
            return searchWithPreferences(
                prefs = parsedPrefs,
                catalog = catalog,
                isArabic = isArabic,
                precomputedIndex = precomputedIndex,
                displayLabel = cleanPrompt,
            )
        }

        val targetType = parsedPrefs.mediaType
        val compiled = LocalMetadataTranslator.compileSearchQuery(
            parsedPrefs.keywords.ifBlank { cleanPrompt },
        )
        val coreKeywords = LocalMetadataTranslator.extractCoreKeywords(
            parsedPrefs.keywords.ifBlank { cleanPrompt },
        )
        val inferredGenres = buildList {
            if (!parsedPrefs.genre.equals("ALL", ignoreCase = true) && parsedPrefs.genre.isNotBlank()) {
                add(parsedPrefs.genre)
            }
            LocalMetadataTranslator.inferGenresFromText(cleanPrompt, targetArabic = false).forEach { g ->
                if (none { it.equals(g, ignoreCase = true) }) add(g)
            }
        }

        // Reuse precomputed or cached docs in O(1) instead of re-normalizing thousands of items per search
        val docs = withContext(Dispatchers.Default) {
            val key = catalogSignature(catalog)
            val allDocs = when {
                precomputedIndex != null && precomputedIndex.sourceCount == catalog.size -> {
                    precomputedIndex.docs.also { cachedDocsPair = key to it }
                }
                cachedDocsPair?.first == key -> {
                    cachedDocsPair!!.second
                }
                else -> {
                    LocalMetadataTranslator.prepareSearchIndex(catalog).also {
                        cachedDocsPair = key to it
                    }
                }
            }
            when (targetType) {
                MediaType.LIVE -> allDocs.filter { it.item.type == MediaType.LIVE }
                MediaType.SERIES -> allDocs.filter { it.item.type == MediaType.SERIES }
                MediaType.MOVIE -> allDocs.filter { it.item.type == MediaType.MOVIE }
                null -> allDocs.filter { it.item.type == MediaType.MOVIE || it.item.type == MediaType.SERIES }
                    .ifEmpty { allDocs }
            }
        }

        val minRatingThreshold = parsedPrefs.minRating ?: compiled.ratingQuery
            ?: if (parsedPrefs.era == SmartEraPreference.HIGH_RATED) 7.5 else null

        // 1. Instant local multi-factor scoring against server items
        val scoredMap = LinkedHashMap<String, Pair<MediaItem, Double>>()
        val translatedInferredGenres = inferredGenres.map { g ->
            g to LocalMetadataTranslator.normalizeArabic(LocalMetadataTranslator.translateLabel(g, true))
        }
        withContext(Dispatchers.Default) {
            for (doc in docs) {
                val item = doc.item
                if (parsedPrefs.origin != OriginRegion.ALL && !CategoryOrderHelper.matchesOrigin(item, parsedPrefs.origin)) {
                    continue
                }
                if (parsedPrefs.audio != SmartAudioPreference.ANY && !matchesAudioPreference(item, parsedPrefs.audio)) {
                    continue
                }
                if (!matchesEraPreference(item, parsedPrefs.era)) {
                    continue
                }
                if (minRatingThreshold != null && item.rating > 0.0 && item.rating < minRatingThreshold) {
                    continue
                }

                var s = compiled.scorePrepared(doc).toDouble()
                if (parsedPrefs.origin != OriginRegion.ALL) s += 90.0
                if (parsedPrefs.audio != SmartAudioPreference.ANY) s += 70.0
                if (translatedInferredGenres.isNotEmpty()) {
                    val catLower = item.categoryName.lowercase()
                    val genreHits = translatedInferredGenres.count { (g, gAr) ->
                        val gLow = g.lowercase()
                        CategoryOrderHelper.matchesGenre(item, g) ||
                            catLower.contains(gLow) ||
                            doc.normText.contains(gAr)
                    }
                    if (genreHits > 0) {
                        s += genreHits * 130.0
                    } else if (!parsedPrefs.genre.equals("ALL", ignoreCase = true)) {
                        continue
                    }
                }
                if (s > 0.0) {
                    s += item.rating * 8.0 + (item.year / 350.0)
                    val existing = scoredMap[item.groupKey]
                    if (existing == null || s > existing.second) {
                        scoredMap[item.groupKey] = item to s
                    }
                }
            }
        }

        // If structured filters were present and strict pass returned empty, relax audio/era gracefully in O(N)
        if (scoredMap.isEmpty() && parsedPrefs.hasAnyStructuredFilter()) {
            return searchWithPreferences(
                prefs = parsedPrefs,
                catalog = catalog,
                isArabic = isArabic,
                precomputedIndex = precomputedIndex,
                displayLabel = cleanPrompt,
            )
        }

        // 2. Only invoke fast parallel IMDb/Wikipedia lookup when ZERO local hits exist for a real title/actor query
        if (scoredMap.isEmpty() && coreKeywords.isNotEmpty() && targetType != MediaType.LIVE) {
            val subjectQueries = buildList {
                add(coreKeywords.joinToString(" "))
                if (coreKeywords.size >= 2) {
                    coreKeywords.firstOrNull { it.length >= 3 }?.let { add(it) }
                }
            }.distinct().take(2)

            val onlineCandidates = withTimeoutOrNull(1_500L) {
                coroutineScope {
                    subjectQueries.map { q ->
                        async {
                            runCatching {
                                ImdbArabicMetadataFetcher.searchSmartCinemaTitles(q, targetType)
                            }.getOrDefault(emptyList())
                        }
                    }.awaitAll().flatten()
                }
            }.orEmpty().take(12)

            if (onlineCandidates.isNotEmpty()) {
                withContext(Dispatchers.Default) {
                    val candNormalized = onlineCandidates.map { cand ->
                        val normTitle = normalizeTitleForMatch(cand.title)
                        val normActors = cand.actors.map { LocalMetadataTranslator.normalizeArabic(it) }
                        Triple(cand, normTitle, normActors)
                    }
                    for (doc in docs) {
                        val item = doc.item
                        if (minRatingThreshold != null && item.rating > 0.0 && item.rating < minRatingThreshold) continue
                        val itemTitleNorm = normalizeTitleForMatch(item.originalTitle.ifBlank { item.title })
                        val itemAltNorm = normalizeTitleForMatch(item.title)
                        for ((cand, candNorm, candActors) in candNormalized) {
                            if (candNorm.length < 3) continue
                            val titleMatch = itemTitleNorm == candNorm ||
                                itemAltNorm == candNorm ||
                                (candNorm.length >= 5 && (itemTitleNorm.contains(candNorm) || itemAltNorm.contains(candNorm)))
                            val actorHitInDoc = candActors.any { act -> act.length >= 4 && (doc.lowerText.contains(act) || doc.normText.contains(act)) }
                            if (titleMatch || actorHitInDoc) {
                                val boost = when {
                                    itemTitleNorm == candNorm || itemAltNorm == candNorm -> 420.0
                                    titleMatch -> 260.0
                                    else -> 190.0
                                } + (if (cand.year > 1900 && item.year == cand.year) 40.0 else 0.0) + item.rating * 5.0
                                val cur = scoredMap[item.groupKey]
                                if (cur == null || boost > cur.second) {
                                    scoredMap[item.groupKey] = item to boost
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Sort top real server matches & return directMatches so ViewModel skips duplicate catalog scan
        val topMatches = scoredMap.values
            .sortedByDescending { it.second }
            .map { it.first }
            .take(10)

        val directMatches = topMatches.map { item ->
            buildDirectMatch(item, parsedPrefs, inferredGenres, minRatingThreshold, isArabic)
        }
        val recommendations = directMatches.map { it.recommendation }

        val reply = if (recommendations.isNotEmpty()) {
            if (isArabic) {
                "نتائج فورية من السيرفر (${recommendations.size}) لـ «$cleanPrompt»:"
            } else {
                "Instant server matches (${recommendations.size}) for \"$cleanPrompt\":"
            }
        } else {
            if (isArabic) {
                "لم أجد عملاً مطابقاً تماماً لـ «$cleanPrompt» داخل مكتبة السيرفر الحالية (${docs.size} عنصر). جرّب اختيار «لا يهم» لأحد الشروط أو اكتب اسماً أقصر."
            } else {
                "No exact match found for \"$cleanPrompt\" inside your current server library (${docs.size} items). Try picking \"Any\" for one filter or a shorter title."
            }
        }

        return GeminiRecommendationResult(
            reply = reply,
            recommendations = recommendations,
            rawJson = "",
            isPlaceholder = false,
            directMatches = directMatches,
        )
    }

    suspend fun searchWithPreferences(
        prefs: SmartSearchPreferences,
        catalog: List<MediaItem>,
        isArabic: Boolean,
        precomputedIndex: LocalMetadataTranslator.Companion.PreparedCatalogSearchIndex? = null,
        displayLabel: String? = null,
    ): GeminiRecommendationResult {
        val label = displayLabel?.takeIf { it.isNotBlank() } ?: prefs.toReadableSummary(isArabic)
        if (catalog.isEmpty()) {
            return GeminiRecommendationResult(
                reply = if (isArabic) "لا توجد عناصر محملة من السيرفر حالياً." else "No server items loaded yet.",
                recommendations = emptyList(),
                rawJson = "",
                isPlaceholder = false,
                directMatches = emptyList(),
            )
        }

        val minRatingThreshold = prefs.minRating ?: if (prefs.era == SmartEraPreference.HIGH_RATED) 7.5 else null
        val compiledKeywords = prefs.keywords.trim().takeIf { it.isNotEmpty() }?.let {
            LocalMetadataTranslator.compileSearchQuery(it)
        }
        val docs = withContext(Dispatchers.Default) {
            val key = catalogSignature(catalog)
            val allDocs = when {
                precomputedIndex != null && precomputedIndex.sourceCount == catalog.size -> {
                    precomputedIndex.docs.also { cachedDocsPair = key to it }
                }
                cachedDocsPair?.first == key -> cachedDocsPair!!.second
                else -> LocalMetadataTranslator.prepareSearchIndex(catalog).also { cachedDocsPair = key to it }
            }
            when (prefs.mediaType) {
                MediaType.LIVE -> allDocs.filter { it.item.type == MediaType.LIVE }
                MediaType.SERIES -> allDocs.filter { it.item.type == MediaType.SERIES }
                MediaType.MOVIE -> allDocs.filter { it.item.type == MediaType.MOVIE }
                null -> allDocs.filter { it.item.type == MediaType.MOVIE || it.item.type == MediaType.SERIES }
                    .ifEmpty { allDocs }
            }
        }

        var relaxedAudio = false
        var relaxedEra = false

        val topMatches = withContext(Dispatchers.Default) {
            fun collect(
                checkOrigin: Boolean,
                checkGenre: Boolean,
                checkAudio: Boolean,
                checkEra: Boolean,
                checkRating: Boolean,
            ): List<MediaItem> {
                val best = LinkedHashMap<String, Pair<MediaItem, Double>>()
                for (doc in docs) {
                    val item = doc.item
                    if (checkOrigin && prefs.origin != OriginRegion.ALL && !CategoryOrderHelper.matchesOrigin(item, prefs.origin)) {
                        continue
                    }
                    if (checkGenre && !prefs.genre.equals("ALL", ignoreCase = true) && !CategoryOrderHelper.matchesGenre(item, prefs.genre)) {
                        continue
                    }
                    if (checkAudio && prefs.audio != SmartAudioPreference.ANY && !matchesAudioPreference(item, prefs.audio)) {
                        continue
                    }
                    if (checkEra && !matchesEraPreference(item, prefs.era)) {
                        continue
                    }
                    if (checkRating && minRatingThreshold != null && item.rating < minRatingThreshold) {
                        continue
                    }
                    var score = 100.0 + item.rating * 14.0 + (item.year.coerceAtLeast(1970) - 1970) * 1.4
                    if (item.posterUrl.isNotBlank()) score += 12.0
                    if (item.backdropUrl.isNotBlank()) score += 6.0
                    if (compiledKeywords != null) {
                        val kwScore = compiledKeywords.scorePrepared(doc).toDouble()
                        if (kwScore <= 0.0) continue
                        score += kwScore * 1.5
                    }
                    if (prefs.origin != OriginRegion.ALL && CategoryOrderHelper.matchesOrigin(item, prefs.origin)) score += 60.0
                    if (prefs.audio != SmartAudioPreference.ANY && matchesAudioPreference(item, prefs.audio)) score += 45.0
                    val cur = best[item.groupKey]
                    if (cur == null || score > cur.second) {
                        best[item.groupKey] = item to score
                    }
                }
                return best.values.sortedByDescending { it.second }.map { it.first }.take(12)
            }

            var hits = collect(checkOrigin = true, checkGenre = true, checkAudio = true, checkEra = true, checkRating = true)
            if (hits.isEmpty() && prefs.audio != SmartAudioPreference.ANY) {
                relaxedAudio = true
                hits = collect(checkOrigin = true, checkGenre = true, checkAudio = false, checkEra = true, checkRating = true)
            }
            if (hits.isEmpty() && (prefs.era != SmartEraPreference.ANY || minRatingThreshold != null)) {
                relaxedEra = true
                hits = collect(checkOrigin = true, checkGenre = true, checkAudio = false, checkEra = false, checkRating = false)
            }
            if (hits.isEmpty() && !prefs.genre.equals("ALL", ignoreCase = true) && prefs.origin != OriginRegion.ALL) {
                hits = collect(checkOrigin = false, checkGenre = true, checkAudio = false, checkEra = false, checkRating = false)
            }
            hits
        }

        val inferredGenres = if (!prefs.genre.equals("ALL", ignoreCase = true)) listOf(prefs.genre) else emptyList()
        val directMatches = topMatches.map { item ->
            buildDirectMatch(item, prefs, inferredGenres, minRatingThreshold, isArabic)
        }
        val recommendations = directMatches.map { it.recommendation }

        val reply = when {
            recommendations.isEmpty() -> {
                if (isArabic) {
                    "لم أجد نتائج تطابق «$label» حالياً في السيرفر. جرّب اختيار «لا يهم» لبعض الخيارات."
                } else {
                    "No matches found for \"$label\" on your server right now. Try selecting \"Any\" for some options."
                }
            }
            relaxedAudio || relaxedEra -> {
                val noteAr = buildList {
                    if (relaxedAudio) add("اللغة/الترجمة")
                    if (relaxedEra) add("السنة/التقييم")
                }.joinToString(" و")
                val noteEn = buildList {
                    if (relaxedAudio) add("audio/subtitle")
                    if (relaxedEra) add("era/rating")
                }.joinToString(" & ")
                if (isArabic) {
                    "تم جلب ${recommendations.size} نتائج سريعة قريبة من «$label» (تم توسيع فلتر $noteAr لعرض أقرب المتوفر):"
                } else {
                    "Found ${recommendations.size} fast matches near \"$label\" (widened $noteEn to show closest available titles):"
                }
            }
            else -> {
                if (isArabic) {
                    "تم جلب ${recommendations.size} نتائج فورية من السيرفر حسب اختياراتك ($label):"
                } else {
                    "Found ${recommendations.size} instant server matches for ($label):"
                }
            }
        }

        return GeminiRecommendationResult(
            reply = reply,
            recommendations = recommendations,
            rawJson = "",
            isPlaceholder = false,
            directMatches = directMatches,
        )
    }

    private fun buildDirectMatch(
        item: MediaItem,
        prefs: SmartSearchPreferences,
        inferredGenres: List<String>,
        ratingThreshold: Double?,
        isArabic: Boolean,
    ): GeminiMatchedRecommendation {
        val displayGenres = LocalMetadataTranslator.resolveCardGenreBadges(item, isArabic)
            .ifEmpty { listOfNotNull(item.categoryName.takeIf { it.isNotBlank() }) }
            .joinToString(if (isArabic) "، " else ", ")
        val reasonText = buildServerMatchReason(item, prefs, inferredGenres, ratingThreshold, isArabic)
        val displayActors = if (item.cast.isNotEmpty()) {
            item.cast.take(3).joinToString(if (isArabic) "، " else ", ") {
                LocalMetadataTranslator.translateBilingualName(it, isArabic).substringBefore(" (")
            }
        } else ""
        val titleMain = item.originalTitle.ifBlank { item.title }
        val titleAlt = if (item.title != titleMain) item.title else ""
        val rec = GeminiTitleRecommendation(
            title = titleMain,
            alternateTitle = titleAlt,
            year = item.year,
            mediaType = when (item.type) {
                MediaType.SERIES -> "SERIES"
                MediaType.LIVE -> "LIVE"
                MediaType.MOVIE -> "MOVIE"
            },
            reason = reasonText,
            actors = displayActors,
            genres = displayGenres,
            ratingHint = item.rating.takeIf { it > 0.0 }?.let { String.format(java.util.Locale.US, "%.1f/10", it) }.orEmpty(),
        )
        return GeminiMatchedRecommendation(recommendation = rec, matchedCatalogItem = item)
    }

    private fun buildServerMatchReason(
        item: MediaItem,
        prefs: SmartSearchPreferences,
        inferredGenres: List<String>,
        ratingThreshold: Double?,
        isArabic: Boolean,
    ): String {
        val parts = mutableListOf<String>()
        if (prefs.origin != OriginRegion.ALL && CategoryOrderHelper.matchesOrigin(item, prefs.origin)) {
            val originLabel = when (prefs.origin) {
                OriginRegion.ARABIC -> if (isArabic) "عربي" else "Arabic"
                OriginRegion.FOREIGN -> if (isArabic) "أجنبي" else "Foreign"
                OriginRegion.ASIAN -> if (isArabic) "آسيوي" else "Asian"
                OriginRegion.TURKISH -> if (isArabic) "تركي" else "Turkish"
                OriginRegion.INDIAN -> if (isArabic) "هندي" else "Indian"
                OriginRegion.ALL -> ""
            }
            if (originLabel.isNotBlank()) parts += originLabel
        }
        if (item.categoryName.isNotBlank()) {
            parts += item.categoryName
        }
        if (ratingThreshold != null && item.rating >= ratingThreshold) {
            parts += "★ ${String.format(java.util.Locale.US, "%.1f", item.rating)}"
        } else if (inferredGenres.isNotEmpty()) {
            val gText = LocalMetadataTranslator.translateGenres(inferredGenres, isArabic).joinToString(if (isArabic) "، " else ", ")
            if (gText.isNotBlank()) parts += gText
        }
        if (prefs.audio != SmartAudioPreference.ANY && matchesAudioPreference(item, prefs.audio)) {
            parts += when (prefs.audio) {
                SmartAudioPreference.SUBTITLED -> if (isArabic) "مترجم" else "Subtitled"
                SmartAudioPreference.DUBBED -> if (isArabic) "مدبلج" else "Dubbed"
                SmartAudioPreference.MULTI_LANG -> if (isArabic) "متعدد اللغات" else "Multi-lang"
                SmartAudioPreference.ORIGINAL -> if (isArabic) "أصلي" else "Original"
                SmartAudioPreference.ANY -> ""
            }
        }
        if (item.qualityLabel.isNotBlank()) {
            parts += item.qualityLabel
        }
        return parts.filter { it.isNotBlank() }.distinct().take(4).joinToString(" • ").ifBlank {
            if (isArabic) "متوفر للمشاهدة الآن من السيرفر" else "Available to stream directly from your server"
        }
    }

    private fun normalizeTitleForMatch(raw: String): String {
        if (raw.isBlank()) return ""
        return ImdbArabicMetadataFetcher.cleanMediaQueryTitle(raw)
            .lowercase()
            .replace(Regex("[\\p{Punct}]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    companion object {
        private val dubbedKeywords = listOf("مدبلج", "مدبلجه", "دبلجة", "dubbed", "dub", "ar dub", "arabic dub")
        private val subtitledKeywords = listOf("مترجم", "مترجمه", "ترجمة", "ترجمه", "subtitled", "sub", "subs", "ar sub", "eng sub")
        private val multiLangKeywords = listOf("متعدد اللغات", "متعددة اللغات", "متعدد", "dual audio", "multi audio", "multi lang", "multilang", "multi")

        private val ratingAboveRegex = Regex("(?:فوق|اعلى\\s+من|اكثر\\s+من|تقييمه?|above|over|rated|>=?)\\s*(\\d(?:\\.\\d)?)", RegexOption.IGNORE_CASE)

        fun matchesAudioPreference(item: MediaItem, audio: SmartAudioPreference): Boolean {
            if (audio == SmartAudioPreference.ANY) return true
            val hay = buildString {
                append(item.categoryName).append(' ')
                append(item.title).append(' ')
                append(item.originalTitle).append(' ')
                append(item.qualityLabel).append(' ')
                append(item.audioLanguages.joinToString(" ")).append(' ')
                append(item.subtitleLanguages.joinToString(" "))
            }.lowercase()
            val normHay = LocalMetadataTranslator.normalizeArabic(hay)
            val isDub = dubbedKeywords.any { hay.contains(it) || normHay.contains(it) }
            val isSub = subtitledKeywords.any { hay.contains(it) || normHay.contains(it) } ||
                item.subtitleLanguages.isNotEmpty()
            val isMulti = multiLangKeywords.any { hay.contains(it) || normHay.contains(it) } ||
                item.audioLanguages.size >= 2
            return when (audio) {
                SmartAudioPreference.ANY -> true
                SmartAudioPreference.DUBBED -> isDub
                SmartAudioPreference.SUBTITLED -> isSub
                SmartAudioPreference.MULTI_LANG -> isMulti
                SmartAudioPreference.ORIGINAL -> !isDub && !isSub
            }
        }

        fun matchesEraPreference(item: MediaItem, era: SmartEraPreference): Boolean = when (era) {
            SmartEraPreference.ANY -> true
            SmartEraPreference.RECENT_2024_PLUS -> item.year >= 2024
            SmartEraPreference.YEARS_2020_2023 -> item.year in 2020..2023
            SmartEraPreference.CLASSIC_PRE_2020 -> item.year in 1901..2019
            SmartEraPreference.HIGH_RATED -> item.rating >= 7.5
        }

        fun parseSmartPreferences(rawPrompt: String): SmartSearchPreferences {
            val clean = rawPrompt.trim()
            if (clean.isEmpty()) return SmartSearchPreferences()

            val norm = LocalMetadataTranslator.normalizeArabic(clean)
            val lower = clean.lowercase()

            // Helper checks if a phrase contains "doesn't matter / لا يهم"
            val hasAnyMarker = "لا يهم" in norm || "اي نوع" in norm || "اي شي" in norm ||
                "doesn't matter" in lower || "does not matter" in lower || "any " in lower

            val wantsSeries = "مسلسل" in norm || "حلقات" in norm || "series" in lower || "show" in lower
            val wantsMovie = "فيلم" in norm || "افلام" in norm || "فلم" in norm || "movie" in lower || "film" in lower
            val wantsLive = "قناه" in norm || "قنوات" in norm || "بث مباشر" in norm || "channel" in lower || "live" in lower
            val mediaType: MediaType? = when {
                wantsLive && !wantsMovie && !wantsSeries -> MediaType.LIVE
                wantsSeries && !wantsMovie -> MediaType.SERIES
                wantsMovie && !wantsSeries -> MediaType.MOVIE
                else -> null
            }

            val origin: OriginRegion = when {
                listOf("عربي", "عربيه", "مصري", "خليجي", "سوري", "لبناني", "شامي", "مغربي", "arabic").any { it in norm || it in lower } -> OriginRegion.ARABIC
                listOf("تركي", "تركيه", "turkish", "turkey").any { it in norm || it in lower } -> OriginRegion.TURKISH
                listOf("هندي", "هنديه", "بوليود", "بوليوود", "indian", "bollywood", "hindi").any { it in norm || it in lower } -> OriginRegion.INDIAN
                listOf("اسيوي", "اسيا", "كوري", "ياباني", "صيني", "تايلندي", "asian", "korean", "japanese", "chinese").any { it in norm || it in lower } -> OriginRegion.ASIAN
                listOf("اجنبي", "اجنبيه", "هوليود", "هوليوود", "امريكي", "اوروبي", "انكليزي", "انجليزي", "foreign", "hollywood", "english").any { it in norm || it in lower } -> OriginRegion.FOREIGN
                else -> OriginRegion.ALL
            }

            val genre: String = when {
                listOf("رعب", "مرعب", "مخيف", "horror", "scary").any { it in norm || it in lower } -> "horror"
                listOf("اكشن", "أكشن", "قتال", "حركه", "action").any { it in norm || it in lower } -> "action"
                listOf("خيال علمي", "فضاء", "sci-fi", "scifi", "science fiction").any { it in norm || it in lower } -> "sci-fi"
                listOf("دراما", "درامي", "drama").any { it in norm || it in lower } -> "drama"
                listOf("اثاره", "إثارة", "تشويق", "غموض", "thriller", "mystery", "suspense").any { it in norm || it in lower } -> "thriller"
                listOf("كوميدي", "كوميديا", "مضحك", "comedy", "funny").any { it in norm || it in lower } -> "comedy"
                listOf("رومانسي", "رومانسيه", "حب", "romance", "romantic").any { it in norm || it in lower } -> "romance"
                listOf("عائلي", "اسري", "family").any { it in norm || it in lower } -> "family"
                listOf("جريمه", "جرائم", "مافيا", "بوليسي", "crime", "detective").any { it in norm || it in lower } -> "crime"
                listOf("وثائقي", "وثائقيه", "documentary").any { it in norm || it in lower } -> "documentary"
                listOf("مغامره", "مغامرات", "adventure").any { it in norm || it in lower } -> "adventure"
                listOf("انمي", "أنمي", "انيمي", "كرتون", "رسوم متحركه", "anime", "animation", "cartoon").any { it in norm || it in lower } -> "anime"
                else -> "ALL"
            }

            val audio: SmartAudioPreference = when {
                listOf("متعدد اللغات", "متعدده اللغات", "اكثر من لغه", "multi", "dual audio").any { it in norm || it in lower } -> SmartAudioPreference.MULTI_LANG
                listOf("مدبلج", "مدبلجه", "دبلجه", "dubbed", "dub").any { it in norm || it in lower } -> SmartAudioPreference.DUBBED
                listOf("مترجم", "مترجمه", "ترجمه", "subtitled", "subtitle", "subs").any { it in norm || it in lower } -> SmartAudioPreference.SUBTITLED
                listOf("اصلي", "بدون ترجمه", "original").any { it in norm || it in lower } -> SmartAudioPreference.ORIGINAL
                else -> SmartAudioPreference.ANY
            }

            val ratingFromText = ratingAboveRegex.find(clean)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
            val era: SmartEraPreference = when {
                listOf("تقييم عالي", "ممتاز", "top rated", "high rated").any { it in norm || it in lower } || (ratingFromText != null && ratingFromText >= 7.0) -> SmartEraPreference.HIGH_RATED
                listOf("حديث", "جديد", "2024", "2025", "2026", "recent", "new").any { it in norm || it in lower } -> SmartEraPreference.RECENT_2024_PLUS
                listOf("2020", "2021", "2022", "2023").any { it in lower } -> SmartEraPreference.YEARS_2020_2023
                listOf("كلاسيك", "قديم", "classic", "old").any { it in norm || it in lower } -> SmartEraPreference.CLASSIC_PRE_2020
                else -> SmartEraPreference.ANY
            }

            // Strip recognized preference words & filler phrases so leftover keywords are true title/actor terms
            val fillerWords = setOf(
                "اريد", "أريد", "ابحث", "أبحث", "اعطني", "أعطني", "اقترح", "أقترح", "مشاهده", "مشاهدة", "شاهد",
                "فيلم", "افلام", "أفلام", "فلم", "مسلسل", "مسلسلات", "حلقات", "قناه", "قناة", "قنوات", "مباشر", "بث",
                "لا", "يهم", "اي", "أي", "شي", "نوع", "لغه", "لغة", "اللغات", "متعدد", "متعدده", "متعددة",
                "مترجم", "مترجمه", "مترجمة", "ترجمه", "ترجمة", "مدبلج", "مدبلجه", "مدبلجة", "دبلجه", "دبلجة",
                "اصلي", "أصلي", "بدون", "عربي", "عربيه", "عربية", "مصري", "خليجي", "سوري", "لبناني", "شامي", "مغربي",
                "اجنبي", "أجنبي", "اجنبيه", "أجنبية", "هوليود", "هوليوود", "امريكي", "اوروبي", "انكليزي", "انجليزي",
                "اسيوي", "آسيوي", "اسيا", "كوري", "ياباني", "صيني", "تايلندي", "تركي", "تركيه", "تركية",
                "هندي", "هنديه", "هندية", "بوليود", "بوليوود",
                "رعب", "مرعب", "مخيف", "اكشن", "أكشن", "حركه", "حركة", "قتال", "دراما", "درامي",
                "اثاره", "إثارة", "تشويق", "غموض", "كوميدي", "كوميديا", "مضحك", "خيال", "علمي", "فضاء",
                "رومانسي", "رومانسيه", "رومانسية", "حب", "عائلي", "اسري", "أسري", "جريمه", "جريمة", "جرائم",
                "مافيا", "بوليسي", "وثائقي", "وثائقيه", "وثائقية", "مغامره", "مغامرة", "مغامرات",
                "انمي", "أنمي", "انيمي", "كرتون", "رسوم", "متحركه", "متحركة",
                "حديث", "جديد", "كلاسيك", "قديم", "تقييم", "تقييمه", "عالي", "فوق", "اعلى", "أعلى", "اكثر", "أكثر", "من", "في", "مع", "لي", "عن", "او", "أو", "و", "للسهرة", "ممتع", "مشوق", "قصير", "ممتاز", "افضل", "أفضل",
                "i", "want", "to", "watch", "a", "an", "the", "movie", "film", "series", "show", "suggest", "recommend", "find", "me", "for", "tonight", "best", "top", "rated", "above", "over", "any", "doesn't", "does", "not", "matter",
                "arabic", "foreign", "asian", "korean", "japanese", "chinese", "turkish", "indian", "bollywood", "hindi", "hollywood", "english",
                "horror", "action", "drama", "thriller", "mystery", "suspense", "comedy", "funny", "scifi", "sci-fi", "science", "fiction", "romance", "romantic", "family", "crime", "detective", "documentary", "adventure", "anime", "animation", "cartoon",
                "subtitled", "subtitle", "subs", "sub", "dubbed", "dub", "multi", "dual", "audio", "lang", "language", "original", "recent", "new", "classic", "old", "high", "good",
            )
            val cleanedTokens = clean
                .replace(Regex("[؟?!.,،:;•\"'()\\[\\]/\\\\]+"), " ")
                .split(Regex("\\s+"))
                .map { it.trim() }
                .filter { tok ->
                    if (tok.isEmpty()) return@filter false
                    val tLow = tok.lowercase()
                    val tNorm = LocalMetadataTranslator.normalizeArabic(tok)
                    if (tLow in fillerWords || tNorm in fillerWords) return@filter false
                    if (tok.matches(Regex("^\\d(?:\\.\\d)?$")) && ratingFromText != null) return@filter false
                    if (tok in setOf("2020", "2021", "2022", "2023", "2024", "2025", "2026")) return@filter false
                    true
                }

            val leftover = if (cleanedTokens.isEmpty() && hasAnyMarker) "" else cleanedTokens.joinToString(" ")
            return SmartSearchPreferences(
                mediaType = mediaType,
                origin = origin,
                genre = genre,
                audio = audio,
                era = era,
                minRating = ratingFromText,
                keywords = leftover,
            )
        }
    }
}

class PlaceholderAiRepository : AiRepository {
    private val delegate = ServerSmartAiRepository()

    override suspend fun askMovieAssistant(
        userPrompt: String,
        history: List<AiConversationTurn>,
        catalog: List<MediaItem>,
        isArabic: Boolean,
    ): GeminiRecommendationResult = delegate.askMovieAssistant(
        userPrompt = userPrompt,
        history = history,
        catalog = catalog,
        isArabic = isArabic,
    )
}

object GeminiMovieSearchService {
    var activeRepository: AiRepository = ServerSmartAiRepository()

    suspend fun askMovieAssistant(
        userPrompt: String,
        history: List<AiConversationTurn>,
        catalog: List<MediaItem>,
        isArabic: Boolean,
        precomputedIndex: LocalMetadataTranslator.Companion.PreparedCatalogSearchIndex? = null,
    ): GeminiRecommendationResult {
        val repo = activeRepository
        return if (repo is ServerSmartAiRepository) {
            repo.askMovieAssistant(userPrompt, history, catalog, isArabic, precomputedIndex)
        } else {
            repo.askMovieAssistant(userPrompt, history, catalog, isArabic)
        }
    }

    suspend fun searchWithPreferences(
        prefs: SmartSearchPreferences,
        catalog: List<MediaItem>,
        isArabic: Boolean,
        precomputedIndex: LocalMetadataTranslator.Companion.PreparedCatalogSearchIndex? = null,
    ): GeminiRecommendationResult {
        val repo = activeRepository
        return if (repo is ServerSmartAiRepository) {
            repo.searchWithPreferences(prefs, catalog, isArabic, precomputedIndex)
        } else {
            repo.askMovieAssistant(prefs.toReadableSummary(isArabic), emptyList(), catalog, isArabic)
        }
    }

    fun matchRecommendationsToCatalog(
        recommendations: List<GeminiTitleRecommendation>,
        catalog: List<MediaItem>,
    ): List<GeminiMatchedRecommendation> {
        if (recommendations.isEmpty()) return emptyList()
        if (catalog.isEmpty()) {
            return recommendations.map { GeminiMatchedRecommendation(it, null) }
        }
        data class IndexedCandidate(
            val item: MediaItem,
            val normTitle: String,
            val normOrig: String,
            val arTitle: String,
            val arOrig: String,
        )
        val liveCandidates = ArrayList<IndexedCandidate>()
        val vodCandidates = ArrayList<IndexedCandidate>()
        val exactNormMap = HashMap<String, MutableList<IndexedCandidate>>(catalog.size)
        val exactArMap = HashMap<String, MutableList<IndexedCandidate>>(catalog.size)

        for (item in catalog) {
            val cand = IndexedCandidate(
                item = item,
                normTitle = normalizeTitleForMatch(item.title),
                normOrig = normalizeTitleForMatch(item.originalTitle),
                arTitle = LocalMetadataTranslator.normalizeArabic(item.title),
                arOrig = LocalMetadataTranslator.normalizeArabic(item.originalTitle),
            )
            if (item.type == MediaType.LIVE) liveCandidates.add(cand) else vodCandidates.add(cand)
            if (cand.normTitle.isNotEmpty()) exactNormMap.getOrPut(cand.normTitle) { mutableListOf() }.add(cand)
            if (cand.normOrig.isNotEmpty() && cand.normOrig != cand.normTitle) exactNormMap.getOrPut(cand.normOrig) { mutableListOf() }.add(cand)
            if (cand.arTitle.isNotEmpty()) exactArMap.getOrPut(cand.arTitle) { mutableListOf() }.add(cand)
            if (cand.arOrig.isNotEmpty() && cand.arOrig != cand.arTitle) exactArMap.getOrPut(cand.arOrig) { mutableListOf() }.add(cand)
        }

        return recommendations.map { rec ->
            val targetType = when (rec.mediaType.uppercase()) {
                "SERIES" -> MediaType.SERIES
                "LIVE" -> MediaType.LIVE
                else -> MediaType.MOVIE
            }
            val normPrimary = normalizeTitleForMatch(rec.title)
            val normAlt = normalizeTitleForMatch(rec.alternateTitle)
            val arPrimary = LocalMetadataTranslator.normalizeArabic(rec.title)
            val arAlt = LocalMetadataTranslator.normalizeArabic(rec.alternateTitle)

            // O(1) exact hash-map fast path first
            val exactPool = buildSet {
                exactNormMap[normPrimary]?.forEach { add(it) }
                if (normAlt.isNotBlank()) exactNormMap[normAlt]?.forEach { add(it) }
                if (arPrimary.isNotBlank()) exactArMap[arPrimary]?.forEach { add(it) }
                if (arAlt.isNotBlank()) exactArMap[arAlt]?.forEach { add(it) }
            }.filter { candidate ->
                if (targetType == MediaType.LIVE) candidate.item.type == MediaType.LIVE
                else candidate.item.type == MediaType.MOVIE || candidate.item.type == MediaType.SERIES
            }

            val searchPool = if (exactPool.isNotEmpty()) {
                exactPool
            } else if (targetType == MediaType.LIVE) {
                liveCandidates
            } else {
                vodCandidates
            }

            var bestItem: MediaItem? = null
            var bestScore = 0
            for (cand in searchPool) {
                var score = 0
                if (normPrimary.isNotBlank() && (cand.normTitle == normPrimary || cand.normOrig == normPrimary)) {
                    score += 120
                } else if (normAlt.isNotBlank() && (cand.normTitle == normAlt || cand.normOrig == normAlt)) {
                    score += 110
                } else if (arPrimary.isNotBlank() && (cand.arTitle == arPrimary || cand.arOrig == arPrimary)) {
                    score += 115
                } else if (arAlt.isNotBlank() && (cand.arTitle == arAlt || cand.arOrig == arAlt)) {
                    score += 105
                } else if (normPrimary.length >= 4 && (cand.normTitle.contains(normPrimary) || cand.normOrig.contains(normPrimary))) {
                    score += 70
                } else if (normAlt.length >= 4 && (cand.normTitle.contains(normAlt) || cand.normOrig.contains(normAlt))) {
                    score += 65
                }

                if (score > 0) {
                    if (cand.item.type == targetType) score += 20
                    if (rec.year > 1900 && cand.item.year == rec.year) score += 15
                    if (cand.item.rating >= 7.0) score += 5
                    if (score > bestScore) {
                        bestScore = score
                        bestItem = cand.item
                    }
                }
            }

            GeminiMatchedRecommendation(
                recommendation = rec,
                matchedCatalogItem = if (bestScore >= 65) bestItem else null,
            )
        }
    }

    private val relaxedJson = Json { ignoreUnknownKeys = true }

    fun parseRecommendationJson(rawJson: String): GeminiRecommendationResult {
        val trimmed = rawJson.trim()
        val parsedDirect = runCatching { relaxedJson.parseToJsonElement(trimmed) as? JsonObject }.getOrNull()
        val root = parsedDirect ?: run {
            val startIdx = trimmed.indexOf('{')
            val endIdx = trimmed.lastIndexOf('}')
            if (startIdx >= 0 && endIdx > startIdx) {
                runCatching {
                    relaxedJson.parseToJsonElement(trimmed.substring(startIdx, endIdx + 1)) as? JsonObject
                }.getOrNull()
            } else null
        } ?: return GeminiRecommendationResult(
            reply = trimmed.take(300),
            recommendations = emptyList(),
            rawJson = trimmed,
            isPlaceholder = false,
        )

        fun JsonObject.str(key: String): String =
            (this[key] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()

        val reply = root.str("reply")
        val array = root["recommendations"] as? JsonArray
        val recs = ArrayList<GeminiTitleRecommendation>(array?.size ?: 0)
        if (array != null) {
            for (el in array) {
                val obj = el as? JsonObject ?: continue
                val title = obj.str("title")
                if (title.isBlank()) continue
                val alt = obj.str("alternateTitle")
                val year = (obj["year"] as? JsonPrimitive)?.intOrNull
                    ?: obj.str("year").toIntOrNull()
                    ?: 0
                val typeRaw = obj.str("mediaType").uppercase()
                val mediaType = if (typeRaw == "SERIES") "SERIES" else "MOVIE"
                val reason = obj.str("reason")
                val actors = obj.str("actors")
                val genres = obj.str("genres")
                val ratingHint = obj.str("ratingHint")
                recs.add(
                    GeminiTitleRecommendation(
                        title = title,
                        alternateTitle = alt,
                        year = year,
                        mediaType = mediaType,
                        reason = reason,
                        actors = actors,
                        genres = genres,
                        ratingHint = ratingHint,
                    ),
                )
            }
        }
        return GeminiRecommendationResult(
            reply = reply,
            recommendations = recs,
            rawJson = trimmed,
            isPlaceholder = false,
        )
    }

    private fun normalizeTitleForMatch(raw: String): String {
        if (raw.isBlank()) return ""
        return ImdbArabicMetadataFetcher.cleanMediaQueryTitle(raw)
            .lowercase()
            .replace(Regex("[\\p{Punct}]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
