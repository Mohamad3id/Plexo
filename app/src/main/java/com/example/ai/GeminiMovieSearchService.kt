package com.example.ai

import com.example.data.network.ImdbArabicMetadataFetcher
import com.example.data.translation.LocalMetadataTranslator
import com.example.model.MediaItem
import com.example.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
 * Single abstraction for conversational cinema recommendations.
 * Backed by [PlaceholderAiRepository] while Firebase AI Logic is disabled.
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
 * Placeholder implementation returning clearly labeled sample movie & series
 * suggestions filtered from the user's loaded catalog and curated samples.
 */
class PlaceholderAiRepository : AiRepository {
    override suspend fun askMovieAssistant(
        userPrompt: String,
        history: List<AiConversationTurn>,
        catalog: List<MediaItem>,
        isArabic: Boolean,
    ): GeminiRecommendationResult = withContext(Dispatchers.Default) {
        val cleanPrompt = userPrompt.trim()
        val compiled = LocalMetadataTranslator.compileSearchQuery(cleanPrompt)
        val vodCatalog = catalog.filter { it.type == MediaType.MOVIE || it.type == MediaType.SERIES }

        val promptLower = cleanPrompt.lowercase()
        val wantsSeries = "مسلسل" in promptLower || "series" in promptLower || "show" in promptLower
        val wantsMovie = "فيلم" in promptLower || "movie" in promptLower || "film" in promptLower

        val catalogMatches = vodCatalog
            .asSequence()
            .filter { item ->
                val matchesType = when {
                    wantsSeries && !wantsMovie -> item.type == MediaType.SERIES
                    wantsMovie && !wantsSeries -> item.type == MediaType.MOVIE
                    else -> true
                }
                matchesType && compiled.matchesItem(item)
            }
            .sortedByDescending { it.rating * 10.0 + (it.year / 100.0) }
            .distinctBy { it.groupKey }
            .take(4)
            .toList()

        val recommendations: List<GeminiTitleRecommendation> = if (catalogMatches.isNotEmpty()) {
            catalogMatches.map { item ->
                val displayGenres = LocalMetadataTranslator.translateGenres(item.genres, isArabic)
                    .ifEmpty { listOfNotNull(item.categoryName.takeIf { it.isNotBlank() }) }
                    .joinToString(", ")
                GeminiTitleRecommendation(
                    title = item.originalTitle.ifBlank { item.title },
                    alternateTitle = if (isArabic) item.title else "",
                    year = item.year,
                    mediaType = if (item.type == MediaType.SERIES) "SERIES" else "MOVIE",
                    reason = if (isArabic) {
                        "اقتراح تجريبي مطابق لطلبك من مكتبة السيرفر المتوفرة."
                    } else {
                        "Sample suggestion matched locally from your server catalog."
                    },
                    actors = item.cast.joinToString(", "),
                    genres = displayGenres,
                    ratingHint = item.rating.takeIf { it > 0.0 }?.let { "$it/10" }.orEmpty(),
                )
            }
        } else {
            buildSampleCinemaRecommendations(cleanPrompt, wantsSeries && !wantsMovie, isArabic)
        }

        val reply = if (isArabic) {
            if (catalogMatches.isNotEmpty()) {
                "[استجابة نموذجية تجريبية — تتطلب ميزة Gemini تفعيل Firebase]\nإليك ${recommendations.size} اقتراحات تجريبية من مكتبتك لطلبك «$cleanPrompt»:"
            } else {
                "[استجابة نموذجية تجريبية — تتطلب ميزة Gemini تفعيل Firebase]\nإليك أمثلة سينمائية تجريبية قريبة من طلبك «$cleanPrompt»:"
            }
        } else {
            if (catalogMatches.isNotEmpty()) {
                "[Sample Placeholder Response — Firebase Required for Gemini AI]\nHere are ${recommendations.size} sample picks from your library for \"$cleanPrompt\":"
            } else {
                "[Sample Placeholder Response — Firebase Required for Gemini AI]\nHere are curated sample suggestions related to \"$cleanPrompt\":"
            }
        }

        GeminiRecommendationResult(
            reply = reply,
            recommendations = recommendations,
            rawJson = "",
            isPlaceholder = true,
        )
    }

    private fun buildSampleCinemaRecommendations(
        prompt: String,
        preferSeries: Boolean,
        isArabic: Boolean,
    ): List<GeminiTitleRecommendation> {
        val samplePool = listOf(
            GeminiTitleRecommendation(
                title = "Top Gun: Maverick",
                alternateTitle = "توب غن: مافريك",
                year = 2022,
                mediaType = "MOVIE",
                reason = if (isArabic) "مثال تجريبي لفيلم أكشن وتشويق بتقييم مرتفع." else "Sample pick for high-rated action and suspense.",
                actors = "Tom Cruise, Miles Teller, Jennifer Connelly",
                genres = if (isArabic) "أكشن، دراما" else "Action, Drama",
                ratingHint = "8.2/10",
            ),
            GeminiTitleRecommendation(
                title = "Inception",
                alternateTitle = "استهلال",
                year = 2010,
                mediaType = "MOVIE",
                reason = if (isArabic) "مثال تجريبي لفيلم خيال علمي وغموض." else "Sample pick for sci-fi mystery and thriller.",
                actors = "Leonardo DiCaprio, Joseph Gordon-Levitt, Tom Hardy",
                genres = if (isArabic) "خيال علمي، أكشن، غموض" else "Sci-Fi, Action, Mystery",
                ratingHint = "8.8/10",
            ),
            GeminiTitleRecommendation(
                title = "Shutter Island",
                alternateTitle = "جزيرة شاتر",
                year = 2010,
                mediaType = "MOVIE",
                reason = if (isArabic) "مثال تجريبي لإثارة نفسية وغموض." else "Sample pick for psychological thriller and mystery.",
                actors = "Leonardo DiCaprio, Mark Ruffalo, Ben Kingsley",
                genres = if (isArabic) "غموض، إثارة، رعب نفسي" else "Mystery, Thriller",
                ratingHint = "8.2/10",
            ),
            GeminiTitleRecommendation(
                title = "Severance",
                alternateTitle = "الفصل",
                year = 2022,
                mediaType = "SERIES",
                reason = if (isArabic) "مثال تجريبي لمسلسل غموض ودراما مشوق." else "Sample pick for a gripping mystery drama series.",
                actors = "Adam Scott, Britt Lower, John Turturro",
                genres = if (isArabic) "دراما، غموض، خيال علمي" else "Drama, Mystery, Sci-Fi",
                ratingHint = "8.7/10",
            ),
            GeminiTitleRecommendation(
                title = "Dark",
                alternateTitle = "دارك",
                year = 2017,
                mediaType = "SERIES",
                reason = if (isArabic) "مثال تجريبي لمسلسل غموض وخيال علمي مترابط." else "Sample pick for intricate mystery sci-fi series.",
                actors = "Louis Hofmann, Lisa Vicari",
                genres = if (isArabic) "غموض، دراما، خيال علمي" else "Mystery, Drama, Sci-Fi",
                ratingHint = "8.7/10",
            ),
        )
        val filtered = if (preferSeries) {
            samplePool.filter { it.mediaType == "SERIES" }
        } else {
            val lower = prompt.lowercase()
            val prioritized = samplePool.filter { rec ->
                lower.contains("cruise") && rec.actors.contains("Cruise", ignoreCase = true) ||
                    lower.contains("كروز") && rec.actors.contains("Cruise", ignoreCase = true) ||
                    lower.contains("dicaprio") && rec.actors.contains("DiCaprio", ignoreCase = true) ||
                    lower.contains("كابريو") && rec.actors.contains("DiCaprio", ignoreCase = true)
            }
            prioritized.ifEmpty { samplePool.take(3) }
        }
        return filtered.take(3)
    }
}

object GeminiMovieSearchService {
    var activeRepository: AiRepository = PlaceholderAiRepository()

    suspend fun askMovieAssistant(
        userPrompt: String,
        history: List<AiConversationTurn>,
        catalog: List<MediaItem>,
        isArabic: Boolean,
    ): GeminiRecommendationResult = activeRepository.askMovieAssistant(
        userPrompt = userPrompt,
        history = history,
        catalog = catalog,
        isArabic = isArabic,
    )

    fun matchRecommendationsToCatalog(
        recommendations: List<GeminiTitleRecommendation>,
        catalog: List<MediaItem>,
    ): List<GeminiMatchedRecommendation> {
        if (recommendations.isEmpty()) return emptyList()
        val vodCatalog = catalog.filter { it.type == MediaType.MOVIE || it.type == MediaType.SERIES }
        if (vodCatalog.isEmpty()) {
            return recommendations.map { GeminiMatchedRecommendation(it, null) }
        }
        return recommendations.map { rec ->
            val targetType = if (rec.mediaType == "SERIES") MediaType.SERIES else MediaType.MOVIE
            val normPrimary = normalizeTitleForMatch(rec.title)
            val normAlt = normalizeTitleForMatch(rec.alternateTitle)

            var bestItem: MediaItem? = null
            var bestScore = 0
            for (item in vodCatalog) {
                val itemNormTitle = normalizeTitleForMatch(item.title)
                val itemNormOriginal = normalizeTitleForMatch(item.originalTitle)
                var score = 0

                if (normPrimary.isNotBlank() && (itemNormTitle == normPrimary || itemNormOriginal == normPrimary)) {
                    score += 120
                } else if (normAlt.isNotBlank() && (itemNormTitle == normAlt || itemNormOriginal == normAlt)) {
                    score += 110
                } else if (normPrimary.length >= 4 && (itemNormTitle.contains(normPrimary) || itemNormOriginal.contains(normPrimary))) {
                    score += 70
                } else if (normAlt.length >= 4 && (itemNormTitle.contains(normAlt) || itemNormOriginal.contains(normAlt))) {
                    score += 65
                }

                if (score > 0) {
                    if (item.type == targetType) score += 20
                    if (rec.year > 1900 && item.year == rec.year) score += 15
                    if (item.rating >= 7.0) score += 5
                    if (score > bestScore) {
                        bestScore = score
                        bestItem = item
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
