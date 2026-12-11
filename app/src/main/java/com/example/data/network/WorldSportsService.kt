package com.example.data.network

import com.example.model.SportCategory
import com.example.model.WorldSportsEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object WorldSportsService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    private val feedUrls: List<Pair<SportCategory, String>> = listOf(
        SportCategory.FOOTBALL to "https://site.api.espn.com/apis/site/v2/sports/soccer/all/scoreboard",
        SportCategory.BASKETBALL to "https://site.api.espn.com/apis/site/v2/sports/basketball/nba/scoreboard",
        SportCategory.MOTORSPORT to "https://site.api.espn.com/apis/site/v2/sports/racing/f1/scoreboard",
        SportCategory.TENNIS to "https://site.api.espn.com/apis/site/v2/sports/tennis/atp/scoreboard",
        SportCategory.COMBAT to "https://site.api.espn.com/apis/site/v2/sports/mma/ufc/scoreboard",
    )

    suspend fun fetchWorldSportsEvents(isArabic: Boolean): Result<List<WorldSportsEvent>> =
        withContext(Dispatchers.IO) {
            try {
                var anyNetworkSuccess = false
                val perCategory = coroutineScope {
                    feedUrls.map { (cat, url) ->
                        async {
                            runCatching {
                                val req = Request.Builder()
                                    .url(url)
                                    .header("User-Agent", "Plexo-Android/1.0")
                                    .get()
                                    .build()
                                client.newCall(req).execute().use { resp ->
                                    if (!resp.isSuccessful) {
                                        throw IllegalStateException("HTTP ${resp.code}")
                                    }
                                    val body = resp.body?.string().orEmpty()
                                    anyNetworkSuccess = true
                                    parseEspnScoreboardJson(body, cat, isArabic).take(12)
                                }
                            }.getOrDefault(emptyList())
                        }
                    }.awaitAll()
                }
                val combined = perCategory
                    .flatten()
                    .distinctBy { it.id }
                    .sortedWith(
                        compareByDescending<WorldSportsEvent> { it.isLiveNow }
                            .thenBy { it.startTimeMs }
                    )
                if (!anyNetworkSuccess && combined.isEmpty()) {
                    Result.failure(IllegalStateException("Unable to reach global sports feed"))
                } else {
                    Result.success(combined)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun JsonObject.str(key: String): String =
        (this[key] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()

    private fun JsonObject.obj(key: String): JsonObject? =
        this[key] as? JsonObject

    private fun JsonObject.arr(key: String): JsonArray? =
        this[key] as? JsonArray

    fun parseEspnScoreboardJson(
        rawJson: String,
        category: SportCategory,
        isArabic: Boolean,
    ): List<WorldSportsEvent> {
        if (rawJson.isBlank()) return emptyList()
        return try {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val leaguesArr = root.arr("leagues")
            val league0 = leaguesArr?.firstOrNull() as? JsonObject
            val defaultLeague = league0?.let {
                it.str("shortName").ifBlank { it.str("name") }
            }.orEmpty().ifBlank {
                categoryDefaultLeague(category, isArabic)
            }
            val eventsArr = root.arr("events") ?: return emptyList()
            val out = ArrayList<WorldSportsEvent>(eventsArr.size)
            for (i in 0 until eventsArr.size) {
                val ev = eventsArr[i] as? JsonObject ?: continue
                val evId = ev.str("id").ifBlank { "${category.name}_$i" }
                val rawName = ev.str("name")
                val shortName = ev.str("shortName")
                val dateIso = ev.str("date")
                val startMs = parseIsoDateMs(dateIso)

                val comp0 = ev.arr("competitions")?.firstOrNull() as? JsonObject
                val statusObj = comp0?.obj("status") ?: ev.obj("status")
                val statusType = statusObj?.obj("type")
                val stateStr = statusType?.str("state")?.lowercase(Locale.ROOT).orEmpty()
                val isLive = stateStr == "in"
                val detailStr = statusType?.let {
                    it.str("shortDetail").ifBlank { it.str("detail") }
                }.orEmpty()

                val statusBadge = when (stateStr) {
                    "in" -> detailStr.ifBlank { if (isArabic) "مباشر الآن" else "LIVE NOW" }
                    "post" -> detailStr.ifBlank { if (isArabic) "انتهت" else "FINAL" }
                    else -> detailStr.ifBlank { if (isArabic) "قادم" else "UPCOMING" }
                }

                val venueName = comp0?.obj("venue")?.str("fullName").orEmpty()

                val competitors = comp0?.arr("competitors")
                val scoreLine = if (competitors != null && competitors.size >= 2) {
                    val c0 = competitors[0] as? JsonObject
                    val c1 = competitors[1] as? JsonObject
                    val n0 = c0?.obj("team")?.let { it.str("shortDisplayName").ifBlank { it.str("displayName") } }
                        ?.ifBlank { c0.obj("athlete")?.str("displayName").orEmpty() }
                        .orEmpty()
                    val n1 = c1?.obj("team")?.let { it.str("shortDisplayName").ifBlank { it.str("displayName") } }
                        ?.ifBlank { c1.obj("athlete")?.str("displayName").orEmpty() }
                        .orEmpty()
                    val s0 = c0?.str("score").orEmpty()
                    val s1 = c1?.str("score").orEmpty()
                    if (n0.isNotBlank() && n1.isNotBlank()) {
                        if ((stateStr == "in" || stateStr == "post") && s0.isNotBlank() && s1.isNotBlank()) {
                            "$n0  $s0 - $s1  $n1"
                        } else {
                            "$n0  vs  $n1"
                        }
                    } else {
                        shortName.ifBlank { rawName }
                    }
                } else {
                    shortName.ifBlank { rawName }
                }

                val leagueTitle = ev.obj("season")
                    ?.str("slug")
                    ?.takeIf { it.isNotBlank() && category == SportCategory.FOOTBALL }
                    ?.replace('-', ' ')
                    ?.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
                    ?: defaultLeague

                val title = scoreLine.ifBlank { rawName.ifBlank { defaultLeague } }
                val subtitle = listOfNotNull(
                    rawName.takeIf { it.isNotBlank() && it != title },
                    venueName.takeIf { it.isNotBlank() },
                ).joinToString(" • ")

                out.add(
                    WorldSportsEvent(
                        id = "${category.name}_$evId",
                        category = category,
                        leagueName = leagueTitle,
                        title = title,
                        subtitle = subtitle,
                        statusBadge = statusBadge,
                        isLiveNow = isLive,
                        startTimeMs = startMs,
                        scoreSummary = scoreLine,
                        venue = venueName,
                    )
                )
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun categoryDefaultLeague(category: SportCategory, isArabic: Boolean): String = when (category) {
        SportCategory.ALL -> if (isArabic) "بطولة عالمية" else "World Championship"
        SportCategory.FOOTBALL -> if (isArabic) "كرة القدم العالمية" else "Global Football"
        SportCategory.BASKETBALL -> "NBA"
        SportCategory.MOTORSPORT -> "Formula 1"
        SportCategory.TENNIS -> "ATP Tour"
        SportCategory.COMBAT -> "UFC / Combat"
    }

    private fun parseIsoDateMs(raw: String): Long {
        if (raw.isBlank()) return 0L
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        )
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(raw)?.time
                if (parsed != null) return parsed
            } catch (_: Exception) {
            }
        }
        return 0L
    }
}
