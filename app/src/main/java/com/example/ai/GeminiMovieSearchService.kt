package com.example.ai

import android.util.Log
import com.example.data.network.ImdbArabicMetadataFetcher
import com.example.data.translation.LocalMetadataTranslator
import com.example.model.MediaItem
import com.example.model.MediaType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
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
)

data class GeminiMatchedRecommendation(
    val recommendation: GeminiTitleRecommendation,
    val matchedCatalogItem: MediaItem? = null,
)

object GeminiMovieSearchService {
    private const val TAG = "GeminiMovieSearch"
    private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
    private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L

    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
        "unavailable",
        "overloaded",
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "quota",
        "rate limit",
        "too many requests",
        "deadline exceeded",
    )

    private val recommendationItemSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Primary title of the movie or TV series (usually official English or Arabic title)."),
            "alternateTitle" to Schema.string(description = "Arabic title if primary is English, or English title if primary is Arabic."),
            "year" to Schema.integer(description = "Release year, e.g. 2024."),
            "mediaType" to Schema.enumeration(
                values = listOf("MOVIE", "SERIES"),
                description = "Whether this title is a MOVIE or SERIES.",
            ),
            "reason" to Schema.string(description = "Short explanation why it fits the user's actor, genre, rating, or mood request."),
            "actors" to Schema.string(description = "Main cast members separated by commas."),
            "genres" to Schema.string(description = "Genres separated by commas, e.g. Action, Thriller, Drama."),
            "ratingHint" to Schema.string(description = "Approximate IMDb rating, e.g. 8.3/10."),
        ),
        optionalProperties = listOf("alternateTitle", "year", "actors", "genres", "ratingHint"),
    )

    private val responseSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(description = "Conversational assistant reply introducing the picks or answering the user's follow-up."),
            "recommendations" to Schema.array(
                items = recommendationItemSchema,
                description = "Between 0 and 6 curated movie or TV series recommendations matching the user request.",
            ),
        ),
    )

    private fun buildSystemInstruction(isArabic: Boolean): Content = content {
        text(
            if (isArabic) {
                """
                أنت مساعد Plexo الذكي المتخصص في اختيار واقتراح الأفلام والمسلسلات فقط.
                تخصصك مساعدة المستخدم على إيجاد أو اختيار فيلم أو مسلسل حسب الممثل أو المخرج أو النوع (دراما، أكشن، رعب، خيال علمي، كوميديا، جريمة، غموض، عائلي) أو التقييم أو المزاج.
                أجب دائماً باللغة العربية بأسلوب ودي وواضح ومختصر داخل حقل reply.
                عند اقتراح عناوين، ضع الاسم الرسمي الدقيق في title والترجمة أو الاسم الإنجليزي المقابل في alternateTitle لتسهيل مطابقتها مع سيرفر المستخدم.
                التزم بالبنية JSON المحددة فقط.
                """.trimIndent()
            } else {
                """
                You are Plexo Cinema AI, a specialized conversational assistant for choosing and discovering movies and TV series.
                Help the user find movies or series by actor, director, genre (Drama, Action, Horror, Thriller, Comedy, Sci-Fi, Mystery), rating, or mood.
                Respond concisely and warmly in English inside the 'reply' field.
                For every recommendation, provide the official English title in 'title' and any widely used Arabic title in 'alternateTitle' so it can be matched against the user's server library.
                Follow the structured JSON schema strictly.
                """.trimIndent()
            },
        )
    }

    private fun buildGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = this@GeminiMovieSearchService.responseSchema
        maxOutputTokens = 6144
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        isArabic: Boolean,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = buildGenerationConfig(level),
        systemInstruction = buildSystemInstruction(isArabic),
    )

    private val primaryModelAr by lazy { createModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW, isArabic = true) }
    private val fallbackModelAr by lazy { createModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL, isArabic = true) }
    private val primaryModelEn by lazy { createModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW, isArabic = false) }
    private val fallbackModelEn by lazy { createModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL, isArabic = false) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        isArabic: Boolean,
        block: suspend (GenerativeModel) -> T,
    ): T {
        val primary = if (isArabic) primaryModelAr else primaryModelEn
        val fallback = if (isArabic) fallbackModelAr else fallbackModelEn
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun askMovieAssistant(
        userPrompt: String,
        history: List<AiConversationTurn>,
        catalog: List<MediaItem>,
        isArabic: Boolean,
    ): GeminiRecommendationResult {
        val cleanPrompt = userPrompt.trim()
        val libraryHint = withContext(Dispatchers.Default) {
            buildRelevantLibrarySnippet(cleanPrompt, catalog)
        }
        val augmentedPrompt = if (libraryHint.isNotBlank()) {
            "$cleanPrompt\n\n[User Server Catalog Hints (prefer matching from these if fitting, or also include best cinema matches):\n$libraryHint]"
        } else {
            cleanPrompt
        }

        val chatHistory = history.takeLast(6).map { turn ->
            content(turn.role) { text(turn.text) }
        }

        val rawJson = runWithFallback(isArabic) { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(augmentedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                }
            }
            if (accumulated.isBlank()) {
                val unaryReply = model.generateContent(
                    content {
                        for (turn in chatHistory) {
                            turn.parts.forEach { part ->
                                if (part is com.google.firebase.ai.type.TextPart) {
                                    text("${turn.role}: ${part.text}")
                                }
                            }
                        }
                        text(augmentedPrompt)
                    },
                ).text.orEmpty()
                if (unaryReply.isNotBlank()) {
                    accumulated.append(unaryReply)
                }
            }
            accumulated.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException(
                if (isArabic) "أعاد Gemini استجابة فارغة. حاول صياغة الطلب مجدداً."
                else "Gemini returned an empty response. Please try again.",
            )
        }

        return parseRecommendationJson(rawJson)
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
        )
    }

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

    private fun buildRelevantLibrarySnippet(prompt: String, catalog: List<MediaItem>): String {
        val vod = catalog.filter { it.type == MediaType.MOVIE || it.type == MediaType.SERIES }
        if (vod.isEmpty()) return ""
        val compiled = LocalMetadataTranslator.compileSearchQuery(prompt)
        val tokenMatches = vod
            .asSequence()
            .filter { item -> compiled.matchesItem(item) }
            .distinctBy { it.groupKey }
            .take(18)
            .toList()
        val chosen = if (tokenMatches.isNotEmpty()) {
            tokenMatches
        } else {
            vod.asSequence()
                .sortedByDescending { it.rating * 10.0 + (it.year / 100.0) }
                .distinctBy { it.groupKey }
                .take(15)
                .toList()
        }
        return chosen.joinToString("\n") { item ->
            val kind = if (item.type == MediaType.SERIES) "SERIES" else "MOVIE"
            val meta = listOfNotNull(
                item.year.takeIf { it > 1900 }?.toString(),
                item.genres.takeIf { it.isNotEmpty() }?.joinToString(", "),
                item.rating.takeIf { it > 0.0 }?.let { "★$it" },
            ).joinToString(" | ")
            "- ${item.title} [$kind] ($meta)"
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
