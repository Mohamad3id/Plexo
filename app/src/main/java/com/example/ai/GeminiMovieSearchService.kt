package com.example.ai

import com.example.data.network.ImdbArabicMetadataFetcher
import com.example.data.translation.LocalMetadataTranslator
import com.example.model.MediaItem
import com.example.model.MediaType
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
            )
        }

        val promptNorm = LocalMetadataTranslator.normalizeArabic(cleanPrompt)
        val promptLower = cleanPrompt.lowercase()
        val wantsSeries = "مسلسل" in promptNorm || "حلقات" in promptNorm || "series" in promptLower || "show" in promptLower
        val wantsMovie = "فيلم" in promptNorm || "افلام" in promptNorm || "movie" in promptLower || "film" in promptLower
        val wantsLive = "قناه" in promptNorm || "قنوات" in promptNorm || "بث مباشر" in promptNorm || "channel" in promptLower || "live" in promptLower

        val targetType: MediaType? = when {
            wantsLive && !wantsMovie && !wantsSeries -> MediaType.LIVE
            wantsSeries && !wantsMovie -> MediaType.SERIES
            wantsMovie && !wantsSeries -> MediaType.MOVIE
            else -> null
        }

        val compiled = LocalMetadataTranslator.compileSearchQuery(cleanPrompt)
        val coreKeywords = LocalMetadataTranslator.extractCoreKeywords(cleanPrompt)
        val inferredGenres = LocalMetadataTranslator.inferGenresFromText(cleanPrompt, targetArabic = false)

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

        // 1. Direct bilingual + multi-token scoring against server items
        val scoredMap = LinkedHashMap<String, Pair<MediaItem, Double>>()
        val translatedInferredGenres = inferredGenres.map { g ->
            g to LocalMetadataTranslator.normalizeArabic(LocalMetadataTranslator.translateLabel(g, true))
        }
        withContext(Dispatchers.Default) {
            for (doc in docs) {
                val item = doc.item
                var s = compiled.scorePrepared(doc).toDouble()
                if (translatedInferredGenres.isNotEmpty()) {
                    val catLower = item.categoryName.lowercase()
                    val genreHits = translatedInferredGenres.count { (g, gAr) ->
                        val gLow = g.lowercase()
                        item.genres.any { it.equals(g, ignoreCase = true) } ||
                            catLower.contains(gLow) ||
                            doc.normText.contains(gAr)
                    }
                    if (genreHits > 0) {
                        s += genreHits * 130.0
                    }
                }
                if (compiled.ratingQuery != null && item.rating > 0.0 && item.rating < compiled.ratingQuery) {
                    s = 0.0
                } else if (s > 0.0) {
                    s += item.rating * 6.0 + (item.year / 400.0)
                }
                if (s > 0.0) {
                    val existing = scoredMap[item.groupKey]
                    if (existing == null || s > existing.second) {
                        scoredMap[item.groupKey] = item to s
                    }
                }
            }
        }

        // 2. Only invoke fast parallel IMDb/Wikipedia resolution when local server results are scarce (< 3 hits)
        if (scoredMap.size < 3 && coreKeywords.isNotEmpty() && targetType != MediaType.LIVE) {
            val subjectQueries = buildList {
                add(coreKeywords.joinToString(" "))
                if (coreKeywords.size >= 2) {
                    coreKeywords.firstOrNull { it.length >= 3 }?.let { add(it) }
                }
            }.distinct().take(2)

            val onlineCandidates = withTimeoutOrNull(2_300L) {
                coroutineScope {
                    subjectQueries.map { q ->
                        async {
                            runCatching {
                                ImdbArabicMetadataFetcher.searchSmartCinemaTitles(q, targetType)
                            }.getOrDefault(emptyList())
                        }
                    }.awaitAll().flatten()
                }
            }.orEmpty().take(16)

            if (onlineCandidates.isNotEmpty()) {
                withContext(Dispatchers.Default) {
                    val candNormalized = onlineCandidates.map { cand ->
                        val normTitle = normalizeTitleForMatch(cand.title)
                        val normActors = cand.actors.map { LocalMetadataTranslator.normalizeArabic(it) }
                        Triple(cand, normTitle, normActors)
                    }
                    for (doc in docs) {
                        val item = doc.item
                        if (compiled.ratingQuery != null && item.rating > 0.0 && item.rating < compiled.ratingQuery) continue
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

        // 3. Sort top real server matches
        val topMatches = scoredMap.values
            .sortedByDescending { it.second }
            .map { it.first }
            .take(8)

        val recommendations = topMatches.map { item ->
            val displayGenres = LocalMetadataTranslator.resolveCardGenreBadges(item, isArabic)
                .ifEmpty { listOfNotNull(item.categoryName.takeIf { it.isNotBlank() }) }
                .joinToString(if (isArabic) "، " else ", ")
            val reasonText = buildServerMatchReason(item, inferredGenres, compiled.ratingQuery, isArabic)
            val displayActors = if (item.cast.isNotEmpty()) {
                item.cast.take(3).joinToString(if (isArabic) "، " else ", ") {
                    LocalMetadataTranslator.translateBilingualName(it, isArabic).substringBefore(" (")
                }
            } else ""
            val titleMain = item.originalTitle.ifBlank { item.title }
            val titleAlt = if (item.title != titleMain) item.title else ""
            GeminiTitleRecommendation(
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
        }

        val reply = if (recommendations.isNotEmpty()) {
            if (isArabic) {
                "تم العثور على ${recommendations.size} نتائج حقيقية متوفرة الآن في السيرفر لطلبك «$cleanPrompt»:"
            } else {
                "Found ${recommendations.size} live playable matches on your server for \"$cleanPrompt\":"
            }
        } else {
            if (isArabic) {
                "لم أجد عملاً مطابقاً تماماً لـ «$cleanPrompt» داخل مكتبة السيرفر الحالية (${docs.size} عنصر). جرّب اسم فيلم أو ممثل أو تصنيفاً آخر."
            } else {
                "No exact match found for \"$cleanPrompt\" inside your current server library (${docs.size} items). Try another title, actor, or genre."
            }
        }

        return GeminiRecommendationResult(
            reply = reply,
            recommendations = recommendations,
            rawJson = "",
            isPlaceholder = false,
        )
    }

    private fun buildServerMatchReason(
        item: MediaItem,
        inferredGenres: List<String>,
        ratingThreshold: Double?,
        isArabic: Boolean,
    ): String {
        val parts = mutableListOf<String>()
        if (item.categoryName.isNotBlank()) {
            parts += if (isArabic) "القسم: ${item.categoryName}" else "Category: ${item.categoryName}"
        }
        if (ratingThreshold != null && item.rating >= ratingThreshold) {
            parts += if (isArabic) "بتقييم مرتفع ★ ${String.format(java.util.Locale.US, "%.1f", item.rating)}" else "Rated ★ ${String.format(java.util.Locale.US, "%.1f", item.rating)}"
        } else if (inferredGenres.isNotEmpty()) {
            val gText = LocalMetadataTranslator.translateGenres(inferredGenres, isArabic).joinToString(if (isArabic) "، " else ", ")
            parts += if (isArabic) "يطابق تصنيف $gText" else "Matches $gText"
        }
        if (item.qualityLabel.isNotBlank()) {
            parts += item.qualityLabel
        }
        return parts.joinToString(" • ").ifBlank {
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
        return if (repo is ServerSmartAiRepository && precomputedIndex != null) {
            repo.askMovieAssistant(userPrompt, history, catalog, isArabic, precomputedIndex)
        } else {
            repo.askMovieAssistant(userPrompt, history, catalog, isArabic)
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
