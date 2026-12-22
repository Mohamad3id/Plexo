package com.example.data.network

import com.example.model.CategoryOrderHelper
import com.example.model.FollowedTeam
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.SportCategory
import com.example.model.TeamDetailsUiState
import com.example.model.TeamScheduleItem
import com.example.model.TeamStatMetric
import com.example.model.WorldSportsEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object WorldSportsService {

    private val sportsDispatcher = Dispatcher().apply {
        maxRequests = 48
        maxRequestsPerHost = 20
    }

    private val client = OkHttpClient.Builder()
        .dispatcher(sportsDispatcher)
        .connectionPool(ConnectionPool(20, 5, TimeUnit.MINUTES))
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .callTimeout(7, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }
    private val dynamicArabicCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val dynamicLogoCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val fetchedLeagueTeamsDirs = java.util.concurrent.ConcurrentHashMap<String, Boolean>()
    private val tsdbSemaphore = Semaphore(2)

    private const val EVENTS_CACHE_TTL_MS = 120_000L

    private data class CachedSportsEvents(
        val key: String,
        val timestampMs: Long,
        val events: List<WorldSportsEvent>,
    )

    @Volatile
    private var cachedSportsEvents: CachedSportsEvents? = null

    private data class SportFeedSpec(
        val category: SportCategory,
        val url: String,
        val sportSlug: String,
        val leagueSlug: String,
        val isArabEvent: Boolean = false,
        val maxItems: Int = 10,
    )

    private val feedSpecs: List<SportFeedSpec> = listOf(
        // Arab & Regional Football Tournaments
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/ksa.1/scoreboard", "soccer", "ksa.1", isArabEvent = true, maxItems = 12),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/afc.champions/scoreboard", "soccer", "afc.champions", isArabEvent = true, maxItems = 10),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/afc.cup/scoreboard", "soccer", "afc.cup", isArabEvent = true, maxItems = 8),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/caf.champions/scoreboard", "soccer", "caf.champions", isArabEvent = true, maxItems = 10),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/caf.confed/scoreboard", "soccer", "caf.confed", isArabEvent = true, maxItems = 8),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/caf.nations/scoreboard", "soccer", "caf.nations", isArabEvent = true, maxItems = 8),
        // Major European & Global Football Tournaments
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/scoreboard", "soccer", "uefa.champions", maxItems = 12),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/scoreboard", "soccer", "uefa.europa", maxItems = 10),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/scoreboard", "soccer", "uefa.europa.conf", maxItems = 8),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.nations/scoreboard", "soccer", "uefa.nations", maxItems = 8),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/scoreboard", "soccer", "eng.1", maxItems = 12),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/eng.fa/scoreboard", "soccer", "eng.fa", maxItems = 8),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/eng.league_cup/scoreboard", "soccer", "eng.league_cup", maxItems = 8),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/esp.1/scoreboard", "soccer", "esp.1", maxItems = 12),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/esp.copa_del_rey/scoreboard", "soccer", "esp.copa_del_rey", maxItems = 8),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/ita.1/scoreboard", "soccer", "ita.1", maxItems = 10),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/ita.coppa_italia/scoreboard", "soccer", "ita.coppa_italia", maxItems = 8),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/ger.1/scoreboard", "soccer", "ger.1", maxItems = 10),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/fra.1/scoreboard", "soccer", "fra.1", maxItems = 10),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/tur.1/scoreboard", "soccer", "tur.1", maxItems = 8),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/por.1/scoreboard", "soccer", "por.1", maxItems = 8),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/ned.1/scoreboard", "soccer", "ned.1", maxItems = 8),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/fifa.cwc/scoreboard", "soccer", "fifa.cwc", maxItems = 8),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/fifa.world/scoreboard", "soccer", "fifa.world", maxItems = 8),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/all/scoreboard", "soccer", "all", maxItems = 16),
        // Other Global Sports Tournaments
        SportFeedSpec(SportCategory.BASKETBALL, "https://site.api.espn.com/apis/site/v2/sports/basketball/nba/scoreboard", "basketball", "nba", maxItems = 12),
        SportFeedSpec(SportCategory.MOTORSPORT, "https://site.api.espn.com/apis/site/v2/sports/racing/f1/scoreboard", "racing", "f1", maxItems = 6),
        SportFeedSpec(SportCategory.TENNIS, "https://site.api.espn.com/apis/site/v2/sports/tennis/atp/scoreboard", "tennis", "atp", maxItems = 8),
        SportFeedSpec(SportCategory.COMBAT, "https://site.api.espn.com/apis/site/v2/sports/mma/ufc/scoreboard", "mma", "ufc", maxItems = 6),
    )

    private val tsdbArabLeagueIds: List<Pair<String, String>> = listOf(
        "4668" to "Saudi Pro League",
        "4829" to "Egyptian Premier League",
        "4520" to "Moroccan Championship",
    )

    private val leagueArabicMap: Map<String, String> = WorldSportsDictionary.leagueArabicMap
    private val teamArabicMap: Map<String, String> = WorldSportsDictionary.teamArabicMap

    private val arabLeagueSlugs = setOf(
        "ksa.1", "egy.1", "afc.cl", "afc.champions", "afc.cup",
        "caf.cl", "caf.champions", "caf.confed", "caf.nations", "uae.1", "qat.1", "mar.1",
    )

    fun resolveEffectiveTimeZone(timezoneId: String): TimeZone {
        val clean = timezoneId.trim()
        if (clean.isNotBlank()) {
            val resolved = TimeZone.getTimeZone(clean)
            if (!resolved.id.equals("GMT", ignoreCase = true) ||
                clean.equals("GMT", ignoreCase = true) ||
                clean.equals("UTC", ignoreCase = true)
            ) {
                return resolved
            }
        }
        return TimeZone.getDefault()
    }

    private fun formatUtcDayParam(offsetDays: Int, pattern: String = "yyyyMMdd"): String {
        val cal = java.util.Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        if (offsetDays != 0) cal.add(java.util.Calendar.DAY_OF_YEAR, offsetDays)
        return SimpleDateFormat(pattern, Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(cal.time)
    }

    private fun isTimestampSameLocalDay(
        timeMs: Long,
        nowMs: Long = System.currentTimeMillis(),
        timezoneId: String = "",
    ): Boolean = isEventOnLocalDayOffset(timeMs, offsetDays = 0, nowMs = nowMs, timezoneId = timezoneId)

    fun isEventOnLocalDayOffset(
        timeMs: Long,
        offsetDays: Int,
        nowMs: Long = System.currentTimeMillis(),
        timezoneId: String = "",
    ): Boolean {
        if (timeMs <= 0L) return false
        val tz = resolveEffectiveTimeZone(timezoneId)
        val cEvent = java.util.Calendar.getInstance(tz).apply { timeInMillis = timeMs }
        val cTarget = java.util.Calendar.getInstance(tz).apply {
            timeInMillis = nowMs
            if (offsetDays != 0) add(java.util.Calendar.DAY_OF_YEAR, offsetDays)
        }
        return cEvent.get(java.util.Calendar.YEAR) == cTarget.get(java.util.Calendar.YEAR) &&
            cEvent.get(java.util.Calendar.DAY_OF_YEAR) == cTarget.get(java.util.Calendar.DAY_OF_YEAR)
    }

    private fun eventRichnessScore(ev: WorldSportsEvent): Int {
        var score = 0
        if (ev.startTimeMs > 0L) score += 10
        if (ev.homeTeamLogo.isNotBlank()) score += 4
        if (ev.awayTeamLogo.isNotBlank()) score += 4
        if (ev.homeTeamId.isNotBlank() && ev.homeTeamId.all { it.isDigit() }) score += 2
        if (ev.isLiveNow) score += 3
        if (ev.homeScore.isNotBlank() && ev.awayScore.isNotBlank()) score += 2
        if (ev.venue.isNotBlank()) score += 1
        return score
    }

    fun deduplicateAndSortEvents(events: List<WorldSportsEvent>): List<WorldSportsEvent> {
        val dayFormatter = SimpleDateFormat("yyyyMMdd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val byCanonical = LinkedHashMap<String, Int>()
        val byMatchup = LinkedHashMap<String, Int>()
        val deduped = ArrayList<WorldSportsEvent>(events.size)

        for (ev in events) {
            val rawEvId = ev.id.substringAfterLast('_')
            val canonicalKey = "${ev.category.name}_$rawEvId"
            val dayKey = if (ev.startTimeMs > 0L) dayFormatter.format(Date(ev.startTimeMs)) else "nodate"
            val homeNorm = WorldSportsDictionary.canonicalizeEnglishLookup(ev.homeTeamNameEn.ifBlank { ev.homeTeamName })
                .ifBlank { ev.homeTeamName.trim().lowercase(Locale.ROOT) }
            val awayNorm = WorldSportsDictionary.canonicalizeEnglishLookup(ev.awayTeamNameEn.ifBlank { ev.awayTeamName })
                .ifBlank { ev.awayTeamName.trim().lowercase(Locale.ROOT) }
            val matchupKey = if (homeNorm.isNotBlank() && awayNorm.isNotBlank()) {
                val ordered = if (homeNorm <= awayNorm) "${homeNorm}_$awayNorm" else "${awayNorm}_$homeNorm"
                "${ev.category.name}_${dayKey}_$ordered"
            } else null

            val existingIdx = byCanonical[canonicalKey] ?: matchupKey?.let { byMatchup[it] }
            if (existingIdx == null) {
                val idx = deduped.size
                deduped.add(ev)
                byCanonical[canonicalKey] = idx
                if (matchupKey != null) byMatchup[matchupKey] = idx
            } else {
                val prev = deduped[existingIdx]
                if (eventRichnessScore(ev) > eventRichnessScore(prev)) {
                    deduped[existingIdx] = ev.copy(
                        homeTeamLogo = ev.homeTeamLogo.ifBlank { prev.homeTeamLogo },
                        awayTeamLogo = ev.awayTeamLogo.ifBlank { prev.awayTeamLogo },
                        homeTeamNameEn = ev.homeTeamNameEn.ifBlank { prev.homeTeamNameEn },
                        awayTeamNameEn = ev.awayTeamNameEn.ifBlank { prev.awayTeamNameEn },
                    )
                }
            }
        }
        return deduped.sortedWith(
            compareByDescending<WorldSportsEvent> { it.isLiveNow }
                .thenByDescending { it.isTodayEvent && !it.isCompleted }
                .thenByDescending { !it.isCompleted }
                .thenByDescending { it.isArabEvent }
                .thenBy { it.startTimeMs }
        )
    }

    fun relocalizeEventsForLocation(
        events: List<WorldSportsEvent>,
        isArabic: Boolean,
        timezoneId: String,
        locationCity: String = "",
        nowMs: Long = System.currentTimeMillis(),
    ): List<WorldSportsEvent> {
        if (events.isEmpty()) return events
        return events.map { ev ->
            val today = isTimestampSameLocalDay(ev.startTimeMs, nowMs, timezoneId)
            val dateFormatted = formatMatchDate(ev.startTimeMs, isArabic, timezoneId, locationCity)
            val updatedSubtitle = listOfNotNull(
                dateFormatted.takeIf { it.isNotBlank() },
                ev.venue.takeIf { it.isNotBlank() },
            ).joinToString(" • ")
            val updatedLeague = if (isArabic) {
                localizeLeagueName(ev.leagueName, ev.leagueSlug, isArabic = true)
            } else ev.leagueName
            val homeSrc = ev.homeTeamNameEn.ifBlank { ev.homeTeamName }
            val awaySrc = ev.awayTeamNameEn.ifBlank { ev.awayTeamName }
            val updatedHome = if (isArabic) localizeTeamName(homeSrc, true) else homeSrc
            val updatedAway = if (isArabic) localizeTeamName(awaySrc, true) else awaySrc
            val updatedHomeLogo = ev.homeTeamLogo.ifBlank {
                resolveTeamCrest(homeSrc, ev.sportSlug, ev.homeTeamId)
                    .ifBlank { resolveTeamCrest(updatedHome, ev.sportSlug, ev.homeTeamId) }
            }
            val updatedAwayLogo = ev.awayTeamLogo.ifBlank {
                resolveTeamCrest(awaySrc, ev.sportSlug, ev.awayTeamId)
                    .ifBlank { resolveTeamCrest(updatedAway, ev.sportSlug, ev.awayTeamId) }
            }
            val updatedTitle = if (updatedHome.isNotBlank() && updatedAway.isNotBlank()) {
                if ((ev.isLiveNow || ev.isCompleted) && ev.homeScore.isNotBlank() && ev.awayScore.isNotBlank()) {
                    "$updatedHome  ${ev.homeScore} - ${ev.awayScore}  $updatedAway"
                } else {
                    "$updatedHome  vs  $updatedAway"
                }
            } else ev.title
            ev.copy(
                leagueName = updatedLeague,
                homeTeamName = updatedHome,
                awayTeamName = updatedAway,
                homeTeamLogo = updatedHomeLogo,
                awayTeamLogo = updatedAwayLogo,
                title = updatedTitle,
                subtitle = updatedSubtitle.ifBlank { ev.subtitle },
                isTodayEvent = today,
            )
        }
    }

    suspend fun fetchWorldSportsEvents(
        isArabic: Boolean,
        timezoneId: String = "",
        locationCity: String = "",
        forceRefresh: Boolean = false,
        onPartialResults: ((List<WorldSportsEvent>) -> Unit)? = null,
    ): Result<List<WorldSportsEvent>> = withContext(Dispatchers.IO) {
        try {
            val effectiveTz = timezoneId.ifBlank { WeatherLocationService.cachedTimezoneId() }
            val cacheKey = "${isArabic}_${effectiveTz}_${locationCity.trim().lowercase(Locale.ROOT)}"
            if (!forceRefresh) {
                val cached = cachedSportsEvents
                if (cached != null && cached.key == cacheKey && (System.currentTimeMillis() - cached.timestampMs) <= EVENTS_CACHE_TTL_MS) {
                    onPartialResults?.invoke(cached.events)
                    return@withContext Result.success(cached.events)
                }
            }

            val tomorrowYmdCompact = formatUtcDayParam(offsetDays = 1, pattern = "yyyyMMdd")
            val todayIso = formatUtcDayParam(offsetDays = 0, pattern = "yyyy-MM-dd")
            val tomorrowIso = formatUtcDayParam(offsetDays = 1, pattern = "yyyy-MM-dd")
            val tomorrowCapableLeagues = setOf("ksa.1", "eng.1", "esp.1", "ita.1", "ger.1", "fra.1", "uefa.champions", "afc.champions", "caf.champions")

            // Flatten every ESPN today + tomorrow request into one parallel wave with per-feed timeouts
            // so a single slow or failing league never cancels or wipes out succeeded feeds.
            val espnRequests = buildList {
                for (spec in feedSpecs) {
                    add(spec to spec.url)
                    if (spec.leagueSlug in tomorrowCapableLeagues) {
                        add(spec to "${spec.url}?dates=$tomorrowYmdCompact")
                    }
                }
            }

            val anyNetworkSuccess = java.util.concurrent.atomic.AtomicBoolean(false)
            val (espnLists, headerList) = coroutineScope {
                val espnDeferred = espnRequests.map { (spec, candidateUrl) ->
                    async {
                        withTimeoutOrNull(4_800L) {
                            runCatching {
                                val req = Request.Builder()
                                    .url(candidateUrl)
                                    .header("User-Agent", "Plexo-Android/1.4")
                                    .get()
                                    .build()
                                client.newCall(req).execute().use { resp ->
                                    if (!resp.isSuccessful) {
                                        throw IllegalStateException("HTTP ${resp.code}")
                                    }
                                    val body = resp.body?.string().orEmpty()
                                    anyNetworkSuccess.set(true)
                                    parseEspnScoreboardJson(
                                        rawJson = body,
                                        category = spec.category,
                                        isArabic = isArabic,
                                        sportSlugOverride = spec.sportSlug,
                                        leagueSlugOverride = spec.leagueSlug,
                                        isArabDefault = spec.isArabEvent,
                                        timezoneId = effectiveTz,
                                        locationCity = locationCity,
                                    ).take(spec.maxItems)
                                }
                            }.getOrDefault(emptyList())
                        }.orEmpty()
                    }
                }

                val headerDeferred = async {
                    withTimeoutOrNull(4_800L) {
                        fetchEspnSoccerHeaderEvents(
                            isArabic = isArabic,
                            timezoneId = effectiveTz,
                            locationCity = locationCity,
                        ).also {
                            if (it.isNotEmpty()) anyNetworkSuccess.set(true)
                        }
                    }.orEmpty()
                }

                espnDeferred.awaitAll() to headerDeferred.await()
            }

            val primaryEvents = espnLists.flatten() + headerList
            val fastCoreSorted = deduplicateAndSortEvents(primaryEvents)
            if (fastCoreSorted.isNotEmpty()) {
                onPartialResults?.invoke(fastCoreSorted)
            }

            // Phase 2: Bring in TheSportsDB Arab + international matches + official Arabic Wikipedia names in parallel
            // (zero Google sports/translation calls at runtime).
            val (tsdbDayLists, tsdbArabLists, wikiResolved) = coroutineScope {
                val tsdbDayDeferred = listOf(todayIso, tomorrowIso).map { dayStr ->
                    async {
                        withTimeoutOrNull(4_500L) {
                            fetchTheSportsDbDayEvents(
                                dateIso = dayStr,
                                isArabic = isArabic,
                                timezoneId = effectiveTz,
                                locationCity = locationCity,
                            ).also {
                                if (it.isNotEmpty()) anyNetworkSuccess.set(true)
                            }
                        }.orEmpty()
                    }
                }
                val tsdbArabDeferred = tsdbArabLeagueIds.map { (leagueId, _) ->
                    async {
                        withTimeoutOrNull(4_500L) {
                            fetchTheSportsDbLeagueNextEvents(
                                leagueId = leagueId,
                                isArabic = isArabic,
                                timezoneId = effectiveTz,
                                locationCity = locationCity,
                            ).also {
                                if (it.isNotEmpty()) anyNetworkSuccess.set(true)
                            }
                        }.orEmpty()
                    }
                }
                val wikiDeferred = async {
                    if (isArabic && fastCoreSorted.isNotEmpty()) {
                        withTimeoutOrNull(3_000L) {
                            translateUnknownTeamNamesToArabic(fastCoreSorted, allowGoogleFallback = false)
                        }
                    } else null
                }
                Triple(tsdbDayDeferred.awaitAll(), tsdbArabDeferred.awaitAll(), wikiDeferred.await())
            }

            val baseEvents = wikiResolved ?: primaryEvents
            val merged = mergeGoogleSportsMatches(
                primaryEvents = baseEvents,
                googleEvents = tsdbDayLists.flatten() + tsdbArabLists.flatten(),
            )
            val withCrests = withTimeoutOrNull(4_500L) {
                enrichMissingTeamLogos(merged)
            } ?: merged
            val translated = if (isArabic) {
                withTimeoutOrNull(3_000L) {
                    translateUnknownTeamNamesToArabic(withCrests, allowGoogleFallback = false)
                } ?: withCrests
            } else {
                withCrests
            }
            val sorted = deduplicateAndSortEvents(translated.ifEmpty { baseEvents })
            if (!anyNetworkSuccess.get() && sorted.isEmpty()) {
                Result.failure(IllegalStateException("Unable to reach global sports feeds"))
            } else {
                if (sorted.isNotEmpty()) {
                    cachedSportsEvents = CachedSportsEvents(
                        key = cacheKey,
                        timestampMs = System.currentTimeMillis(),
                        events = sorted,
                    )
                }
                Result.success(sorted)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun fetchEspnSoccerHeaderEvents(
        isArabic: Boolean,
        timezoneId: String,
        locationCity: String,
    ): List<WorldSportsEvent> = runCatching {
        val req = Request.Builder()
            .url("https://site.web.api.espn.com/apis/v2/scoreboard/header?sport=soccer")
            .header("User-Agent", "Plexo-Android/1.4")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val body = resp.body?.string().orEmpty()
            parseEspnSoccerHeaderJson(body, isArabic, timezoneId, locationCity)
        }
    }.getOrDefault(emptyList())

    fun parseEspnSoccerHeaderJson(
        rawJson: String,
        isArabic: Boolean,
        timezoneId: String = "",
        locationCity: String = "",
        nowMs: Long = System.currentTimeMillis(),
    ): List<WorldSportsEvent> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val sport0 = root.arr("sports")?.firstOrNull() as? JsonObject ?: return emptyList()
            val leagues = sport0.arr("leagues") ?: return emptyList()
            val out = mutableListOf<WorldSportsEvent>()
            for (li in 0 until leagues.size) {
                val lObj = leagues[li] as? JsonObject ?: continue
                val leagueSlug = lObj.str("slug").ifBlank { "all" }
                val rawLeague = lObj.str("shortName").ifBlank { lObj.str("name") }
                val isArabEvent = leagueSlug.lowercase(Locale.ROOT) in arabLeagueSlugs ||
                    rawLeague.contains("saudi", true) ||
                    rawLeague.contains("egypt", true) ||
                    rawLeague.contains("afc", true) ||
                    rawLeague.contains("caf", true)
                val leagueTitle = localizeLeagueName(rawLeague, leagueSlug, isArabic)
                val events = lObj.arr("events") ?: continue
                for (ei in 0 until events.size) {
                    val ev = events[ei] as? JsonObject ?: continue
                    val evId = ev.str("id").ifBlank { "hdr_${li}_$ei" }
                    val startMs = parseIsoDateMs(ev.str("date"))
                    val isTodayEv = isTimestampSameLocalDay(startMs, nowMs, timezoneId)
                    val fullStatusType = ev.obj("fullStatus")?.obj("type")
                    val stateStr = fullStatusType?.str("state")?.lowercase(Locale.ROOT)
                        ?: ev.str("status").lowercase(Locale.ROOT)
                    val isLive = stateStr == "in"
                    val isCompleted = stateStr == "post"
                    val detailStr = fullStatusType?.let { it.str("shortDetail").ifBlank { it.str("detail") } }
                        ?: ev.str("summary")
                    val statusBadge = localizeStatusBadge(stateStr, detailStr, isArabic, isTodayEv)
                    val venueName = ev.str("location")

                    val competitors = ev.arr("competitors") ?: continue
                    val cHome = (0 until competitors.size)
                        .mapNotNull { competitors[it] as? JsonObject }
                        .firstOrNull { it.str("homeAway").equals("home", true) }
                        ?: (competitors.getOrNull(0) as? JsonObject)
                    val cAway = (0 until competitors.size)
                        .mapNotNull { competitors[it] as? JsonObject }
                        .firstOrNull { it.str("homeAway").equals("away", true) }
                        ?: (competitors.getOrNull(1) as? JsonObject)
                    if (cHome == null || cAway == null) continue

                    val rawHome = cHome.str("displayName").ifBlank { cHome.str("name") }
                    val rawAway = cAway.str("displayName").ifBlank { cAway.str("name") }
                    if (rawHome.isBlank() || rawAway.isBlank()) continue
                    val homeId = cHome.str("id")
                    val awayId = cAway.str("id")
                    val rawHomeLogo = normalizeImageUrl(cHome.str("logo"))
                        .takeIf { it.isNotBlank() && !it.endsWith(".svg", true) }
                        .orEmpty()
                    val rawAwayLogo = normalizeImageUrl(cAway.str("logo"))
                        .takeIf { it.isNotBlank() && !it.endsWith(".svg", true) }
                        .orEmpty()

                    if (rawHomeLogo.isNotBlank()) registerTeamCrest(rawHome, rawHomeLogo, homeId)
                    if (rawAwayLogo.isNotBlank()) registerTeamCrest(rawAway, rawAwayLogo, awayId)
                    val homeLogo = rawHomeLogo.ifBlank { resolveTeamCrest(rawHome, "soccer", homeId) }
                    val awayLogo = rawAwayLogo.ifBlank { resolveTeamCrest(rawAway, "soccer", awayId) }

                    val s0 = cHome.str("score")
                    val s1 = cAway.str("score")
                    val localizedHome = localizeTeamName(rawHome, isArabic)
                    val localizedAway = localizeTeamName(rawAway, isArabic)
                    val localizedTitle = if ((isLive || isCompleted) && s0.isNotBlank() && s1.isNotBlank()) {
                        "$localizedHome  $s0 - $s1  $localizedAway"
                    } else {
                        "$localizedHome  vs  $localizedAway"
                    }
                    val subtitle = listOfNotNull(
                        formatMatchDate(startMs, isArabic, timezoneId, locationCity).takeIf { it.isNotBlank() },
                        venueName.takeIf { it.isNotBlank() },
                    ).joinToString(" • ")

                    val headerBroadcasts = buildList {
                        ev.arr("broadcasts")?.let { bArr ->
                            for (bi in 0 until bArr.size) {
                                val bObj = bArr[bi] as? JsonObject ?: continue
                                val bName = bObj.str("shortName").ifBlank { bObj.str("name") }
                                if (bName.isNotBlank()) add(bName)
                            }
                        }
                        ev.str("broadcast").takeIf { it.isNotBlank() }?.let { add(it) }
                    }

                    out.add(
                        WorldSportsEvent(
                            id = "FOOTBALL_${leagueSlug}_$evId",
                            category = SportCategory.FOOTBALL,
                            leagueName = leagueTitle,
                            title = localizedTitle,
                            subtitle = subtitle,
                            statusBadge = statusBadge,
                            isLiveNow = isLive,
                            startTimeMs = startMs,
                            scoreSummary = "$rawHome vs $rawAway",
                            venue = venueName,
                            homeTeamId = homeId,
                            awayTeamId = awayId,
                            homeTeamName = localizedHome,
                            awayTeamName = localizedAway,
                            homeTeamNameEn = rawHome,
                            awayTeamNameEn = rawAway,
                            homeTeamLogo = homeLogo,
                            awayTeamLogo = awayLogo,
                            homeScore = s0,
                            awayScore = s1,
                            homeRecord = cHome.str("record"),
                            awayRecord = cAway.str("record"),
                            sportSlug = "soccer",
                            leagueSlug = leagueSlug,
                            isArabEvent = isArabEvent,
                            isCompleted = isCompleted,
                            isTodayEvent = isTodayEv,
                            broadcastNetworks = (headerBroadcasts + extractBroadcastNetworks(null, "soccer", leagueSlug, isArabEvent)).distinct(),
                        )
                    )
                }
            }
            out
        }.getOrDefault(emptyList())
    }

    private suspend fun fetchTheSportsDbDayEvents(
        dateIso: String,
        isArabic: Boolean,
        timezoneId: String,
        locationCity: String,
    ): List<WorldSportsEvent> = tsdbSemaphore.withPermit {
        runCatching {
            val url = "https://www.thesportsdb.com/api/v1/json/123/eventsday.php?d=$dateIso&s=Soccer"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Plexo-Android/1.4")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val body = resp.body?.string().orEmpty()
                parseTheSportsDbEventsJson(body, isArabic, timezoneId, locationCity)
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun fetchTheSportsDbLeagueNextEvents(
        leagueId: String,
        isArabic: Boolean,
        timezoneId: String,
        locationCity: String,
    ): List<WorldSportsEvent> = tsdbSemaphore.withPermit {
        runCatching {
            val url = "https://www.thesportsdb.com/api/v1/json/123/eventsnextleague.php?id=$leagueId"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Plexo-Android/1.4")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val body = resp.body?.string().orEmpty()
                parseTheSportsDbEventsJson(body, isArabic, timezoneId, locationCity).take(8)
            }
        }.getOrDefault(emptyList())
    }

    fun parseTheSportsDbEventsJson(
        rawJson: String,
        isArabic: Boolean,
        timezoneId: String = "",
        locationCity: String = "",
        nowMs: Long = System.currentTimeMillis(),
    ): List<WorldSportsEvent> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val arr = root.arr("events") ?: return emptyList()
            val out = ArrayList<WorldSportsEvent>(arr.size)
            for (i in 0 until arr.size) {
                val ev = arr[i] as? JsonObject ?: continue
                val evId = ev.str("idEvent").ifBlank { "tsdb_$i" }
                val rawHome = ev.str("strHomeTeam")
                val rawAway = ev.str("strAwayTeam")
                if (rawHome.isBlank() || rawAway.isBlank()) continue

                val rawLeague = ev.str("strLeague").ifBlank { categoryDefaultLeague(SportCategory.FOOTBALL, isArabic) }
                val leagueSlug = inferLeagueSlugFromName(rawLeague)
                val isArabEvent = leagueSlug in arabLeagueSlugs ||
                    rawLeague.contains("saudi", true) ||
                    rawLeague.contains("egypt", true) ||
                    rawLeague.contains("afc", true) ||
                    rawLeague.contains("caf", true) ||
                    rawLeague.contains("arab", true) ||
                    rawLeague.contains("qatar", true) ||
                    rawLeague.contains("uae", true) ||
                    rawLeague.contains("morocco", true)

                val tsRaw = ev.str("strTimestamp").ifBlank {
                    val d = ev.str("dateEvent")
                    val t = ev.str("strTime").ifBlank { "00:00:00" }
                    if (d.isNotBlank()) "${d}T$t" else ""
                }
                val startMs = parseIsoDateMs(tsRaw)
                val isTodayEv = isTimestampSameLocalDay(startMs, nowMs, timezoneId)

                val rawStatus = ev.str("strStatus").trim()
                val stLow = rawStatus.lowercase(Locale.ROOT)
                val isCompleted = stLow == "ft" || stLow == "aet" || stLow == "pen" ||
                    stLow.contains("finished") || stLow.contains("ended")
                val isLive = stLow == "live" || stLow == "ht" || stLow == "1h" || stLow == "2h" ||
                    stLow.contains("in play") || stLow.contains("halftime")
                val stateStr = when {
                    isLive -> "in"
                    isCompleted -> "post"
                    else -> "pre"
                }
                val detailClean = if (stLow in setOf("not started", "ns", "time to be defined", "tbd")) "" else rawStatus
                val statusBadge = localizeStatusBadge(stateStr, detailClean, isArabic, isTodayEv)

                val homeBadge = normalizeImageUrl(ev.str("strHomeTeamBadge"))
                    .takeIf { it.isNotBlank() && !it.endsWith(".svg", true) }
                    .orEmpty()
                val awayBadge = normalizeImageUrl(ev.str("strAwayTeamBadge"))
                    .takeIf { it.isNotBlank() && !it.endsWith(".svg", true) }
                    .orEmpty()
                if (homeBadge.isNotBlank()) registerTeamCrest(rawHome, homeBadge)
                if (awayBadge.isNotBlank()) registerTeamCrest(rawAway, awayBadge)
                val finalHomeLogo = homeBadge.ifBlank { resolveTeamCrest(rawHome, "soccer") }
                val finalAwayLogo = awayBadge.ifBlank { resolveTeamCrest(rawAway, "soccer") }

                val s0 = ev.str("intHomeScore").takeIf { it != "null" }.orEmpty()
                val s1 = ev.str("intAwayScore").takeIf { it != "null" }.orEmpty()
                val localizedHome = localizeTeamName(rawHome, isArabic)
                val localizedAway = localizeTeamName(rawAway, isArabic)
                val leagueTitle = localizeLeagueName(rawLeague, leagueSlug, isArabic)
                val venueName = ev.str("strVenue")

                val localizedTitle = if ((isLive || isCompleted) && s0.isNotBlank() && s1.isNotBlank()) {
                    "$localizedHome  $s0 - $s1  $localizedAway"
                } else {
                    "$localizedHome  vs  $localizedAway"
                }
                val subtitle = listOfNotNull(
                    formatMatchDate(startMs, isArabic, timezoneId, locationCity).takeIf { it.isNotBlank() },
                    venueName.takeIf { it.isNotBlank() },
                ).joinToString(" • ")

                out.add(
                    WorldSportsEvent(
                        id = "TSDB_${leagueSlug}_$evId",
                        category = SportCategory.FOOTBALL,
                        leagueName = leagueTitle,
                        title = localizedTitle,
                        subtitle = subtitle,
                        statusBadge = statusBadge,
                        isLiveNow = isLive,
                        startTimeMs = startMs,
                        scoreSummary = "$rawHome vs $rawAway",
                        venue = venueName,
                        homeTeamId = ev.str("idHomeTeam").takeIf { it.isNotBlank() }?.let { "tsdb_$it" }.orEmpty(),
                        awayTeamId = ev.str("idAwayTeam").takeIf { it.isNotBlank() }?.let { "tsdb_$it" }.orEmpty(),
                        homeTeamName = localizedHome,
                        awayTeamName = localizedAway,
                        homeTeamNameEn = rawHome,
                        awayTeamNameEn = rawAway,
                        homeTeamLogo = finalHomeLogo,
                        awayTeamLogo = finalAwayLogo,
                        homeScore = s0,
                        awayScore = s1,
                        sportSlug = "soccer",
                        leagueSlug = leagueSlug,
                        isArabEvent = isArabEvent,
                        isCompleted = isCompleted,
                        isTodayEvent = isTodayEv,
                        broadcastNetworks = extractBroadcastNetworks(null, "soccer", leagueSlug, isArabEvent),
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun inferLeagueSlugFromName(rawLeague: String): String {
        val low = rawLeague.trim().lowercase(Locale.ROOT)
        return when {
            low.contains("saudi") || low.contains("roshn") -> "ksa.1"
            low.contains("egypt") -> "egy.1"
            low.contains("morocc") || low.contains("botola") -> "mar.1"
            low.contains("afc champions") -> "afc.champions"
            low.contains("caf champions") -> "caf.champions"
            low.contains("uefa champions") -> "uefa.champions"
            low.contains("europa league") -> "uefa.europa"
            low.contains("conference league") -> "uefa.europa.conf"
            low.contains("premier league") && !low.contains("egypt") -> "eng.1"
            low.contains("laliga") || low.contains("la liga") -> "esp.1"
            low.contains("serie a") && !low.contains("brazil") -> "ita.1"
            low.contains("bundesliga") -> "ger.1"
            low.contains("ligue 1") -> "fra.1"
            low.contains("super lig") || low.contains("süper lig") || low.contains("turkish") -> "tur.1"
            low.contains("primeira") || low.contains("portugal") -> "por.1"
            low.contains("eredivisie") -> "ned.1"
            else -> "all"
        }
    }

    /**
     * Parses Google Sports widget/match cards embedded inside Google Search HTML responses.
     */
    fun parseGoogleSportsSearchHtml(
        html: String,
        leagueSlug: String,
        leagueName: String,
        category: SportCategory,
        isArabEvent: Boolean,
        isArabic: Boolean,
        timezoneId: String = "",
        locationCity: String = "",
        nowMs: Long = System.currentTimeMillis(),
    ): List<WorldSportsEvent> {
        if (html.isBlank()) return emptyList()
        val results = mutableListOf<WorldSportsEvent>()
        val cleanText = html
            .replace(Regex("<script[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<style[^>]*>[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace(Regex("<[^>]+>"), "\n")
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        // Match explicit fixture separators ("Team A vs Team B" or "Team A ضد Team B") — avoid plain '-' noise in headlines
        val vsRegex = Regex("^(.{2,34})\\s+(?:vs\\.?|VS|ضد|أمام)\\s+(.{2,34})$")
        val timeRegex = Regex("\\b(\\d{1,2}:\\d{2})\\b")
        val scoreRegex = Regex("^(\\d{1,2})\\s*[-:]\\s*(\\d{1,2})$")

        var i = 0
        while (i < cleanText.size && results.size < 6) {
            val line = cleanText[i]
            val vsMatch = vsRegex.find(line)
            if (vsMatch != null) {
                val rawHome = WorldSportsDictionary.sanitizeParsedTeamName(vsMatch.groupValues[1])
                val rawAway = WorldSportsDictionary.sanitizeParsedTeamName(vsMatch.groupValues[2])
                if (WorldSportsDictionary.isPlausibleTeamName(rawHome) &&
                    WorldSportsDictionary.isPlausibleTeamName(rawAway) &&
                    !rawHome.equals(rawAway, ignoreCase = true)
                ) {
                    val nearby = cleanText.subList((i - 1).coerceAtLeast(0), (i + 4).coerceAtMost(cleanText.size)).joinToString(" ")
                    val scoreMatch = scoreRegex.find(cleanText.getOrNull(i + 1).orEmpty())
                    val homeScore = scoreMatch?.groupValues?.getOrNull(1).orEmpty()
                    val awayScore = scoreMatch?.groupValues?.getOrNull(2).orEmpty()
                    val isLive = nearby.contains("مباشر", true) || nearby.contains("Live", true) || nearby.contains("'")
                    val timeMatch = timeRegex.find(nearby)?.groupValues?.getOrNull(1).orEmpty()
                    val locHome = localizeTeamName(rawHome, isArabic)
                    val locAway = localizeTeamName(rawAway, isArabic)
                    val sportSlug = if (category == SportCategory.BASKETBALL) "basketball" else "soccer"
                    val homeLogo = resolveTeamCrest(rawHome, sportSlug).ifBlank { resolveTeamCrest(locHome, sportSlug) }
                    val awayLogo = resolveTeamCrest(rawAway, sportSlug).ifBlank { resolveTeamCrest(locAway, sportSlug) }
                    val locLeague = localizeLeagueName(leagueName, leagueSlug, isArabic)
                    val title = if (homeScore.isNotBlank() && awayScore.isNotBlank()) {
                        "$locHome  $homeScore - $awayScore  $locAway"
                    } else {
                        "$locHome  vs  $locAway"
                    }
                    val tzLabel = buildLocationTimezoneSuffix(timezoneId, locationCity, isArabic)
                    val subtitle = buildString {
                        if (timeMatch.isNotBlank()) append("🕒 $timeMatch $tzLabel • ")
                        append("Google Sports")
                    }
                    results.add(
                        WorldSportsEvent(
                            id = "gs_${category.name}_${leagueSlug}_${results.size}_${locHome.hashCode()}",
                            category = category,
                            leagueName = locLeague,
                            title = title,
                            subtitle = subtitle,
                            statusBadge = when {
                                isLive -> if (isArabic) "مباشر الآن • Google" else "LIVE • Google"
                                homeScore.isNotBlank() -> if (isArabic) "نتيجة • Google" else "Result • Google"
                                else -> if (isArabic) "اليوم • Google" else "Today • Google"
                            },
                            isLiveNow = isLive,
                            startTimeMs = nowMs,
                            scoreSummary = title,
                            venue = "Google Sports",
                            homeTeamName = locHome,
                            awayTeamName = locAway,
                            homeTeamLogo = homeLogo,
                            awayTeamLogo = awayLogo,
                            homeScore = homeScore,
                            awayScore = awayScore,
                            sportSlug = sportSlug,
                            leagueSlug = leagueSlug,
                            isArabEvent = isArabEvent,
                            isCompleted = false,
                            isTodayEvent = true,
                            broadcastNetworks = listOf("beIN Sports", "SSC", "OnTime Sports"),
                        )
                    )
                }
            }
            i++
        }
        return results
    }

    /**
     * Parses Google News Sports RSS `<item>` entries when scoreboards match fixtures like "Team A vs Team B".
     */
    fun parseGoogleSportsRssHeadlines(
        xml: String,
        leagueSlug: String,
        leagueName: String,
        category: SportCategory,
        isArabEvent: Boolean,
        isArabic: Boolean,
        timezoneId: String = "",
        locationCity: String = "",
    ): List<WorldSportsEvent> {
        if (xml.isBlank()) return emptyList()
        val itemRegex = Regex("<item>[\\s\\S]*?<title>(?:<!\\[CDATA\\[)?([\\s\\S]*?)(?:\\]\\]>)?</title>[\\s\\S]*?<pubDate>([\\s\\S]*?)</pubDate>[\\s\\S]*?</item>")
        // Use only explicit fixture separators (never bare 'و' which breaks inside ordinary Arabic sentences)
        val matchupRegex = Regex("([\\p{L}A-Za-z0-9.\\s'-]{2,28})\\s+(?:vs\\.?|VS|ضد|أمام)\\s+([\\p{L}A-Za-z0-9.\\s'-]{2,28})")
        val out = mutableListOf<WorldSportsEvent>()
        val sportSlug = if (category == SportCategory.BASKETBALL) "basketball" else "soccer"
        for (m in itemRegex.findAll(xml)) {
            if (out.size >= 4) break
            val rawTitle = m.groupValues[1].replace(Regex("<[^>]+>"), "").trim()
            val pubDate = m.groupValues[2].trim()
            val cleanHeadline = rawTitle.substringBefore(" - ").substringBefore("|").trim()
            val matchup = matchupRegex.find(cleanHeadline) ?: continue
            val cleanRaw1 = WorldSportsDictionary.sanitizeParsedTeamName(matchup.groupValues[1])
            val cleanRaw2 = WorldSportsDictionary.sanitizeParsedTeamName(matchup.groupValues[2])
            if (!WorldSportsDictionary.isPlausibleTeamName(cleanRaw1) ||
                !WorldSportsDictionary.isPlausibleTeamName(cleanRaw2) ||
                cleanRaw1.equals(cleanRaw2, ignoreCase = true)
            ) continue
            val t1 = localizeTeamName(cleanRaw1, isArabic)
            val t2 = localizeTeamName(cleanRaw2, isArabic)
            if (t1.length < 2 || t2.length < 2) continue
            val homeLogo = resolveTeamCrest(cleanRaw1, sportSlug).ifBlank { resolveTeamCrest(t1, sportSlug) }
            val awayLogo = resolveTeamCrest(cleanRaw2, sportSlug).ifBlank { resolveTeamCrest(t2, sportSlug) }
            val ts = parseRfc822Ms(pubDate)
            val dateLabel = formatMatchDate(ts, isArabic, timezoneId, locationCity)
            out.add(
                WorldSportsEvent(
                    id = "grss_${category.name}_${leagueSlug}_${cleanHeadline.hashCode()}",
                    category = category,
                    leagueName = localizeLeagueName(leagueName, leagueSlug, isArabic),
                    title = "$t1  vs  $t2",
                    subtitle = listOfNotNull(dateLabel.takeIf { it.isNotBlank() }, "Google Sports").joinToString(" • "),
                    statusBadge = if (isArabic) "Google رياضة" else "Google Sports",
                    isLiveNow = false,
                    startTimeMs = ts,
                    scoreSummary = "$t1 vs $t2",
                    venue = "Google Sports",
                    homeTeamName = t1,
                    awayTeamName = t2,
                    homeTeamLogo = homeLogo,
                    awayTeamLogo = awayLogo,
                    sportSlug = sportSlug,
                    leagueSlug = leagueSlug,
                    isArabEvent = isArabEvent,
                    isTodayEvent = isTimestampSameLocalDay(ts, timezoneId = timezoneId),
                    broadcastNetworks = if (isArabEvent) listOf("SSC", "beIN Sports", "OnTime Sports") else listOf("beIN Sports", "Sky Sports", "DAZN"),
                )
            )
        }
        return out
    }

    fun mergeGoogleSportsMatches(
        primaryEvents: List<WorldSportsEvent>,
        googleEvents: List<WorldSportsEvent>,
    ): List<WorldSportsEvent> {
        if (googleEvents.isEmpty()) return primaryEvents
        if (primaryEvents.isEmpty()) return googleEvents

        val knownPairs = primaryEvents.map { ev ->
            val h = WorldSportsDictionary.canonicalizeEnglishLookup(ev.homeTeamNameEn.ifBlank { ev.homeTeamName })
                .ifBlank { ev.homeTeamName }
            val a = WorldSportsDictionary.canonicalizeEnglishLookup(ev.awayTeamNameEn.ifBlank { ev.awayTeamName })
                .ifBlank { ev.awayTeamName }
            normalizeMatchPairKey(h, a)
        }.toSet()

        val extras = googleEvents.filter { gev ->
            val h = WorldSportsDictionary.canonicalizeEnglishLookup(gev.homeTeamNameEn.ifBlank { gev.homeTeamName })
                .ifBlank { gev.homeTeamName }
            val a = WorldSportsDictionary.canonicalizeEnglishLookup(gev.awayTeamNameEn.ifBlank { gev.awayTeamName })
                .ifBlank { gev.awayTeamName }
            val key = normalizeMatchPairKey(h, a)
            key.isNotBlank() && key !in knownPairs
        }
        return primaryEvents + extras
    }

    private fun normalizeMatchPairKey(teamA: String, teamB: String): String {
        val a = teamA.trim().lowercase(Locale.ROOT)
        val b = teamB.trim().lowercase(Locale.ROOT)
        if (a.isBlank() || b.isBlank()) return ""
        return if (a <= b) "${a}|$b" else "$b|$a"
    }

    private suspend fun translateUnknownTeamNamesToArabic(
        events: List<WorldSportsEvent>,
        allowGoogleFallback: Boolean = true,
    ): List<WorldSportsEvent> {
        if (events.isEmpty()) return events
        val unknownTerms = LinkedHashSet<String>()
        for (ev in events) {
            val hEn = ev.homeTeamNameEn.ifBlank { ev.homeTeamName }.trim()
            val aEn = ev.awayTeamNameEn.ifBlank { ev.awayTeamName }.trim()
            if (hEn.isNotBlank() && WorldSportsDictionary.containsLatinLetters(hEn) &&
                WorldSportsDictionary.findArabicTeamName(hEn) == null
            ) {
                unknownTerms.add(hEn)
            }
            if (aEn.isNotBlank() && WorldSportsDictionary.containsLatinLetters(aEn) &&
                WorldSportsDictionary.findArabicTeamName(aEn) == null
            ) {
                unknownTerms.add(aEn)
            }
            if (ev.leagueName.isNotBlank() && WorldSportsDictionary.containsLatinLetters(ev.leagueName)) {
                unknownTerms.add(ev.leagueName.trim())
            }
        }
        if (unknownTerms.isEmpty()) return events

        val pending = unknownTerms.filter { !dynamicArabicCache.containsKey(it.lowercase(Locale.ROOT)) }
        if (pending.isNotEmpty()) {
            // 1. Parallel batch resolve official Arabic club/league names via Wikipedia langlinks (ar)
            val wikiMatches = fetchWikipediaArabicTitlesBatch(pending.take(40))
            for ((enTerm, arTitle) in wikiMatches) {
                dynamicArabicCache[enTerm.lowercase(Locale.ROOT)] = arTitle
                val normAscii = WorldSportsDictionary.normalizeAsciiKey(enTerm, stripAffixes = true)
                if (normAscii.isNotBlank()) dynamicArabicCache[normAscii] = arTitle
            }

            // 2. Phonetic Arabic transliteration fallback for remaining entries (zero Google network calls)
            val remaining = pending.filter { !dynamicArabicCache.containsKey(it.lowercase(Locale.ROOT)) }
            for (term in remaining) {
                val resolved = WorldSportsDictionary.phoneticTransliterateToArabic(term)
                dynamicArabicCache[term.lowercase(Locale.ROOT)] = resolved
                val normAscii = WorldSportsDictionary.normalizeAsciiKey(term, stripAffixes = true)
                if (normAscii.isNotBlank()) dynamicArabicCache[normAscii] = resolved
            }
        }

        return events.map { ev ->
            val hSrc = ev.homeTeamNameEn.ifBlank { ev.homeTeamName }
            val aSrc = ev.awayTeamNameEn.ifBlank { ev.awayTeamName }
            val homeAr = if (hSrc.isNotBlank() && (WorldSportsDictionary.containsLatinLetters(hSrc) || WorldSportsDictionary.containsLatinLetters(ev.homeTeamName))) {
                localizeTeamName(hSrc, isArabic = true)
            } else ev.homeTeamName
            val awayAr = if (aSrc.isNotBlank() && (WorldSportsDictionary.containsLatinLetters(aSrc) || WorldSportsDictionary.containsLatinLetters(ev.awayTeamName))) {
                localizeTeamName(aSrc, isArabic = true)
            } else ev.awayTeamName
            val leagueAr = if (WorldSportsDictionary.containsLatinLetters(ev.leagueName)) {
                localizeLeagueName(ev.leagueName, ev.leagueSlug, isArabic = true)
            } else ev.leagueName

            val titleAr = if (homeAr.isNotBlank() && awayAr.isNotBlank()) {
                if ((ev.isLiveNow || ev.isCompleted) && ev.homeScore.isNotBlank() && ev.awayScore.isNotBlank()) {
                    "$homeAr  ${ev.homeScore} - ${ev.awayScore}  $awayAr"
                } else {
                    "$homeAr  vs  $awayAr"
                }
            } else ev.title

            ev.copy(
                leagueName = leagueAr,
                homeTeamName = homeAr,
                awayTeamName = awayAr,
                title = titleAr,
            )
        }
    }

    private fun cleanWikipediaArabicClubTitle(rawTitle: String): String {
        return rawTitle
            .replace(Regex("\\s*\\([^)]*\\)"), "")
            .replace(Regex("^(?:نادي|فريق|منتخب\\s+كرة\\s+القدم)\\s+"), "")
            .replace(Regex("\\s+لكرة القدم$"), "")
            .trim()
    }

    private suspend fun fetchWikipediaArabicTitlesBatch(terms: List<String>): Map<String, String> {
        if (terms.isEmpty()) return emptyMap()
        val out = LinkedHashMap<String, String>()
        val chunks = terms.chunked(20)
        val batchResults = coroutineScope {
            chunks.map { batch ->
                async {
                    val localMap = LinkedHashMap<String, String>()
                    runCatching {
                        val titlesParam = batch.joinToString("|")
                        val encoded = java.net.URLEncoder.encode(titlesParam, "UTF-8")
                        val url = "https://en.wikipedia.org/w/api.php?action=query&titles=$encoded&prop=langlinks&lllang=ar&lllimit=500&redirects=1&format=json"
                        val req = Request.Builder()
                            .url(url)
                            .header("User-Agent", "Plexo-Android/1.4")
                            .get()
                            .build()
                        client.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) return@use
                            val body = resp.body?.string().orEmpty()
                            val queryObj = json.parseToJsonElement(body).jsonObject.obj("query") ?: return@use

                            val normalizedMap = HashMap<String, String>()
                            queryObj.arr("normalized")?.let { arr ->
                                for (i in 0 until arr.size) {
                                    val item = arr[i] as? JsonObject ?: continue
                                    val from = item.str("from")
                                    val to = item.str("to")
                                    if (from.isNotBlank() && to.isNotBlank()) normalizedMap[to] = from
                                }
                            }
                            val redirectMap = HashMap<String, String>()
                            queryObj.arr("redirects")?.let { arr ->
                                for (i in 0 until arr.size) {
                                    val item = arr[i] as? JsonObject ?: continue
                                    val from = item.str("from")
                                    val to = item.str("to")
                                    if (from.isNotBlank() && to.isNotBlank()) {
                                        redirectMap[to] = normalizedMap[from] ?: from
                                    }
                                }
                            }

                            val pagesObj = queryObj.obj("pages") ?: return@use
                            for ((_, pageElem) in pagesObj) {
                                val pObj = pageElem as? JsonObject ?: continue
                                val pageTitle = pObj.str("title")
                                val arLink = (pObj.arr("langlinks")?.firstOrNull() as? JsonObject)?.str("*").orEmpty()
                                if (arLink.isNotBlank()) {
                                    val cleanAr = cleanWikipediaArabicClubTitle(arLink)
                                    if (cleanAr.isNotBlank() && !WorldSportsDictionary.containsLatinLetters(cleanAr)) {
                                        val redir = redirectMap[pageTitle]
                                        val origTerm = redir ?: normalizedMap[pageTitle] ?: pageTitle
                                        localMap[origTerm] = cleanAr
                                        localMap[pageTitle] = cleanAr
                                        if (redir != null) normalizedMap[redir]?.let { localMap[it] = cleanAr }
                                    }
                                }
                            }
                        }
                    }
                    localMap
                }
            }.awaitAll()
        }
        for (m in batchResults) out.putAll(m)
        return out
    }

    // Google Translate intentionally disabled: sports names are localized strictly via
    // WorldSportsDictionary, Wikipedia Arabic langlinks, and phonetic Arabic transliteration.

    suspend fun fetchTeamDetails(
        team: FollowedTeam,
        cachedEvents: List<WorldSportsEvent>,
        isArabic: Boolean,
        timezoneId: String = "",
        locationCity: String = "",
    ): TeamDetailsUiState = withContext(Dispatchers.IO) {
        val cleanId = team.teamId.trim()
        val sportSlug = team.sportSlug.ifBlank { "soccer" }
        val leagueSlug = team.leagueSlug.ifBlank { "eng.1" }

        var recordSummary = ""
        var standingSummary = ""
        val statsOut = mutableListOf<TeamStatMetric>()
        var upcomingOut = emptyList<TeamScheduleItem>()
        var recentOut = emptyList<TeamScheduleItem>()

        if (cleanId.isNotBlank() && cleanId.all { it.isDigit() } && leagueSlug != "all") {
            val teamUrl = "https://site.api.espn.com/apis/site/v2/sports/$sportSlug/$leagueSlug/teams/$cleanId"
            val schedUrl = "$teamUrl/schedule"

            coroutineScope {
                val infoDeferred = async {
                    runCatching {
                        val req = Request.Builder().url(teamUrl).header("User-Agent", "Plexo-Android/1.0").get().build()
                        client.newCall(req).execute().use { resp ->
                            if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
                        }
                    }.getOrDefault("")
                }
                val schedDeferred = async {
                    runCatching {
                        val req = Request.Builder().url(schedUrl).header("User-Agent", "Plexo-Android/1.0").get().build()
                        client.newCall(req).execute().use { resp ->
                            if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
                        }
                    }.getOrDefault("")
                }

                val infoBody = infoDeferred.await()
                val schedBody = schedDeferred.await()

                if (infoBody.isNotBlank()) {
                    runCatching {
                        val root = json.parseToJsonElement(infoBody).jsonObject
                        val teamObj = root.obj("team")
                        standingSummary = teamObj?.str("standingSummary").orEmpty()
                        val recItem = teamObj?.obj("record")?.arr("items")?.firstOrNull() as? JsonObject
                        recordSummary = recItem?.str("summary").orEmpty()
                        val statArr = recItem?.arr("stats")
                        if (statArr != null) {
                            for (i in 0 until statArr.size) {
                                val st = statArr[i] as? JsonObject ?: continue
                                val rawStatName = st.str("name").ifBlank { st.str("displayName") }
                                val statVal = st.str("displayValue").ifBlank { st.str("value") }
                                if (rawStatName.isNotBlank() && statVal.isNotBlank()) {
                                    val label = localizeStatLabel(rawStatName, isArabic)
                                    if (label != null && statsOut.none { it.label == label }) {
                                        statsOut.add(TeamStatMetric(label, statVal))
                                    }
                                }
                            }
                        }
                    }
                }

                if (schedBody.isNotBlank()) {
                    val parsedSchedule = parseTeamScheduleJson(schedBody, sportSlug, isArabic, timezoneId, locationCity)
                    recentOut = parsedSchedule.filter { it.isCompleted }.takeLast(8).reversed()
                    upcomingOut = parsedSchedule.filter { !it.isCompleted }.take(8)
                }
            }
        }

        // Graceful fallback from live scoreboard events if direct schedule endpoint returned empty
        if (upcomingOut.isEmpty() && recentOut.isEmpty()) {
            val matching = cachedEvents.filter { ev ->
                (cleanId.isNotBlank() && (ev.homeTeamId == cleanId || ev.awayTeamId == cleanId)) ||
                    ev.homeTeamName.equals(team.displayName(isArabic), ignoreCase = true) ||
                    ev.awayTeamName.equals(team.displayName(isArabic), ignoreCase = true) ||
                    ev.homeTeamName.equals(team.teamName, ignoreCase = true) ||
                    ev.awayTeamName.equals(team.teamName, ignoreCase = true)
            }
            recentOut = matching.filter { it.isCompleted }.map { it.toScheduleItem(isArabic, timezoneId, locationCity) }
            upcomingOut = matching.filter { !it.isCompleted }.map { it.toScheduleItem(isArabic, timezoneId, locationCity) }
        }

        if (statsOut.isEmpty() && recordSummary.isNotBlank()) {
            val parts = recordSummary.split("-")
            if (parts.size >= 3) {
                statsOut.add(TeamStatMetric(if (isArabic) "الفوز" else "Wins", parts[0]))
                statsOut.add(TeamStatMetric(if (isArabic) "التعادل" else "Draws", parts[1]))
                statsOut.add(TeamStatMetric(if (isArabic) "الخسارة" else "Losses", parts[2]))
            } else {
                statsOut.add(TeamStatMetric(if (isArabic) "السجل" else "Record", recordSummary))
            }
        }

        TeamDetailsUiState(
            team = team,
            isLoading = false,
            recordSummary = recordSummary,
            standingSummary = localizeStandingSummary(standingSummary, isArabic),
            stats = statsOut.take(6),
            upcomingMatches = upcomingOut,
            recentResults = recentOut,
            errorMessage = null,
        )
    }

    private fun WorldSportsEvent.toScheduleItem(
        isArabic: Boolean,
        timezoneId: String = "",
        locationCity: String = "",
    ): TeamScheduleItem = TeamScheduleItem(
        eventId = id,
        title = title,
        leagueName = leagueName,
        dateLabel = formatMatchDate(startTimeMs, isArabic, timezoneId, locationCity),
        statusBadge = statusBadge,
        scoreLine = if (homeScore.isNotBlank() && awayScore.isNotBlank()) "$homeScore - $awayScore" else "vs",
        homeTeamName = homeTeamName,
        awayTeamName = awayTeamName,
        homeTeamLogo = homeTeamLogo,
        awayTeamLogo = awayTeamLogo,
        isCompleted = isCompleted,
        isLiveNow = isLiveNow,
    )

    private fun parseTeamScheduleJson(
        rawJson: String,
        sportSlug: String,
        isArabic: Boolean,
        timezoneId: String = "",
        locationCity: String = "",
    ): List<TeamScheduleItem> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val leagueDefault = root.obj("team")?.obj("league")?.let {
                localizeLeagueName(it.str("name").ifBlank { it.str("shortName") }, "", isArabic)
            }.orEmpty()
            val events = root.arr("events") ?: return emptyList()
            val out = ArrayList<TeamScheduleItem>(events.size)
            for (i in 0 until events.size) {
                val ev = events[i] as? JsonObject ?: continue
                val evId = ev.str("id").ifBlank { "sched_$i" }
                val startMs = parseIsoDateMs(ev.str("date"))
                val isTodayEv = isTimestampSameLocalDay(startMs, timezoneId = timezoneId)
                val comp0 = ev.arr("competitions")?.firstOrNull() as? JsonObject
                val statusType = (comp0?.obj("status") ?: ev.obj("status"))?.obj("type")
                val stateStr = statusType?.str("state")?.lowercase(Locale.ROOT).orEmpty()
                val isCompleted = stateStr == "post" || statusType?.str("completed")?.equals("true", true) == true
                val isLive = stateStr == "in"
                val detailStr = statusType?.let { it.str("shortDetail").ifBlank { it.str("detail") } }.orEmpty()
                val statusBadge = localizeStatusBadge(stateStr, detailStr, isArabic, isTodayEv)
                val competitors = comp0?.arr("competitors")
                val c0 = competitors?.getOrNull(0) as? JsonObject
                val c1 = competitors?.getOrNull(1) as? JsonObject
                val raw0 = c0?.extractTeamName().orEmpty()
                val raw1 = c1?.extractTeamName().orEmpty()
                val id0 = c0?.obj("team")?.str("id").orEmpty()
                val id1 = c1?.obj("team")?.str("id").orEmpty()
                val n0 = localizeTeamName(raw0, isArabic)
                val n1 = localizeTeamName(raw1, isArabic)
                val logo0 = c0?.extractLogoUrl(sportSlug).orEmpty().ifBlank { resolveTeamCrest(raw0, sportSlug, id0) }
                val logo1 = c1?.extractLogoUrl(sportSlug).orEmpty().ifBlank { resolveTeamCrest(raw1, sportSlug, id1) }
                if (raw0.isNotBlank() && logo0.isNotBlank()) registerTeamCrest(raw0, logo0, id0)
                if (raw1.isNotBlank() && logo1.isNotBlank()) registerTeamCrest(raw1, logo1, id1)
                val s0 = c0?.extractScore().orEmpty()
                val s1 = c1?.extractScore().orEmpty()
                val scoreLine = if (s0.isNotBlank() && s1.isNotBlank()) "$s0 - $s1" else "vs"
                val title = if (n0.isNotBlank() && n1.isNotBlank()) {
                    if ((isCompleted || isLive) && s0.isNotBlank() && s1.isNotBlank()) "$n0 $s0 - $s1 $n1"
                    else "$n0  vs  $n1"
                } else ev.str("shortName").ifBlank { ev.str("name") }
                out.add(
                    TeamScheduleItem(
                        eventId = evId,
                        title = title,
                        leagueName = leagueDefault,
                        dateLabel = formatMatchDate(startMs, isArabic, timezoneId, locationCity),
                        statusBadge = statusBadge,
                        scoreLine = scoreLine,
                        homeTeamName = n0,
                        awayTeamName = n1,
                        homeTeamLogo = logo0,
                        awayTeamLogo = logo1,
                        isCompleted = isCompleted,
                        isLiveNow = isLive,
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun JsonObject.str(key: String): String =
        (this[key] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()

    private fun JsonObject.obj(key: String): JsonObject? =
        this[key] as? JsonObject

    private fun JsonObject.arr(key: String): JsonArray? =
        this[key] as? JsonArray

    private fun JsonObject.extractTeamName(): String {
        val t = obj("team")
        return t?.let { it.str("shortDisplayName").ifBlank { it.str("displayName").ifBlank { it.str("name") } } }
            ?.ifBlank { obj("athlete")?.str("displayName").orEmpty() }
            .orEmpty()
    }

    private fun normalizeImageUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        return if (trimmed.startsWith("http://", ignoreCase = true)) {
            "https://" + trimmed.removePrefix("http://").removePrefix("HTTP://")
        } else {
            trimmed
        }
    }

    private fun JsonObject.extractLogoUrl(sportSlug: String = "soccer"): String {
        val t = obj("team")
        val candidates = buildList {
            t?.arr("logos")?.let { arr ->
                for (i in 0 until arr.size) {
                    val objItem = arr[i] as? JsonObject ?: continue
                    val href = normalizeImageUrl(objItem.str("href"))
                    if (href.isNotBlank()) {
                        val isDark = objItem.arr("rel")?.toString()?.contains("dark", ignoreCase = true) == true
                        add(href to isDark)
                    }
                }
            }
            val direct = normalizeImageUrl(t?.str("logo").orEmpty())
            if (direct.isNotBlank()) add(direct to false)
            val athleteFlag = normalizeImageUrl(obj("athlete")?.obj("flag")?.str("href").orEmpty())
            if (athleteFlag.isNotBlank()) add(athleteFlag to false)
        }

        val preferredPng = candidates
            .sortedBy { (href, isDark) ->
                val svgPenalty = if (href.endsWith(".svg", ignoreCase = true)) 100 else 0
                val darkPenalty = if (isDark) 2 else 0
                svgPenalty + darkPenalty
            }
            .firstOrNull { !it.first.endsWith(".svg", ignoreCase = true) }
            ?.first
        if (!preferredPng.isNullOrBlank()) return preferredPng

        val fallbackSvg = candidates.firstOrNull()?.first.orEmpty()
        if (fallbackSvg.endsWith(".svg", ignoreCase = true)) {
            val espnPathIdx = fallbackSvg.indexOf("/i/teamlogos/")
            if (espnPathIdx >= 0) {
                val relPath = fallbackSvg.substring(espnPathIdx)
                return "https://a.espncdn.com/combiner/i?img=$relPath&w=128&h=128"
            }
            val teamName = extractTeamName()
            return WorldSportsDictionary.resolveStaticFallbackLogoUrl(teamName, sportSlug)
        }
        return ""
    }

    private fun registerTeamCrest(rawTeamName: String, logoUrl: String, teamId: String = "") {
        val cleanLogo = normalizeImageUrl(logoUrl)
        if (cleanLogo.isBlank() || cleanLogo.endsWith(".svg", ignoreCase = true)) return
        val keys = buildSet {
            add(rawTeamName.trim().lowercase(Locale.ROOT))
            WorldSportsDictionary.normalizeAsciiKey(rawTeamName, stripAffixes = true).takeIf { it.isNotBlank() }?.let { add(it) }
            WorldSportsDictionary.normalizeAsciiKey(rawTeamName, stripAffixes = false).takeIf { it.isNotBlank() }?.let { add(it) }
            WorldSportsDictionary.findArabicTeamName(rawTeamName)?.let { ar ->
                add(ar.lowercase(Locale.ROOT))
                add(WorldSportsDictionary.normalizeArabicKey(ar))
            }
            WorldSportsDictionary.canonicalizeEnglishLookup(rawTeamName).takeIf { it.isNotBlank() }?.let { add(it) }
        }
        for (k in keys) {
            if (k.length >= 2) dynamicLogoCache[k] = cleanLogo
        }
    }

    fun resolveTeamCrest(teamName: String, sportSlug: String = "soccer", teamId: String = ""): String {
        val clean = WorldSportsDictionary.sanitizeParsedTeamName(teamName).ifBlank { teamName.trim() }
        if (clean.isNotBlank()) {
            val candidates = listOfNotNull(
                clean.lowercase(Locale.ROOT),
                WorldSportsDictionary.normalizeAsciiKey(clean, stripAffixes = true).takeIf { it.isNotBlank() },
                WorldSportsDictionary.normalizeAsciiKey(clean, stripAffixes = false).takeIf { it.isNotBlank() },
                WorldSportsDictionary.normalizeArabicKey(clean).takeIf { it.isNotBlank() },
                WorldSportsDictionary.canonicalizeEnglishLookup(clean).takeIf { it.isNotBlank() },
                WorldSportsDictionary.findArabicTeamName(clean)?.let { WorldSportsDictionary.normalizeArabicKey(it) },
            )
            for (k in candidates) {
                dynamicLogoCache[k]?.let { return it }
            }
            val staticFallback = WorldSportsDictionary.resolveStaticFallbackLogoUrl(clean, sportSlug)
            if (staticFallback.isNotBlank()) return staticFallback
        }
        return ""
    }

    suspend fun resolveOrFetchTeamCrest(
        teamName: String,
        sportSlug: String = "soccer",
        teamId: String = "",
    ): String {
        val local = resolveTeamCrest(teamName, sportSlug, teamId)
        if (local.isNotBlank()) return local
        val clean = WorldSportsDictionary.sanitizeParsedTeamName(teamName).ifBlank { teamName.trim() }
        if (clean.length < 2) return ""
        return withContext(Dispatchers.IO) {
            val badge = fetchTheSportsDbTeamBadge(clean)
            if (!badge.isNullOrBlank()) {
                registerTeamCrest(clean, badge, teamId)
                return@withContext badge
            }
            val wikiCrests = fetchWikipediaTeamCrestsBatch(listOf(clean))
            val wikiUrl = wikiCrests.values.firstOrNull().orEmpty()
            if (wikiUrl.isNotBlank()) {
                registerTeamCrest(clean, wikiUrl, teamId)
                wikiUrl
            } else {
                ""
            }
        }
    }

    private suspend fun fetchLeagueTeamsDirectoryIntoCache(sportSlug: String, leagueSlug: String) {
        if (leagueSlug.isBlank() || leagueSlug == "all") return
        val cacheKey = "${sportSlug}_$leagueSlug"
        if (fetchedLeagueTeamsDirs.putIfAbsent(cacheKey, true) != null) return
        runCatching {
            val url = "https://site.api.espn.com/apis/site/v2/sports/$sportSlug/$leagueSlug/teams"
            val req = Request.Builder().url(url).header("User-Agent", "Plexo-Android/1.0").get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@use
                val root = json.parseToJsonElement(body).jsonObject
                val sports = root.arr("sports") ?: return@use
                for (si in 0 until sports.size) {
                    val leagues = (sports[si] as? JsonObject)?.arr("leagues") ?: continue
                    for (li in 0 until leagues.size) {
                        val teams = (leagues[li] as? JsonObject)?.arr("teams") ?: continue
                        for (ti in 0 until teams.size) {
                            val tObj = (teams[ti] as? JsonObject)?.obj("team") ?: continue
                            val tId = tObj.str("id")
                            val tName = tObj.str("shortDisplayName").ifBlank { tObj.str("displayName").ifBlank { tObj.str("name") } }
                            val tFullName = tObj.str("displayName")
                            val firstLogo = (tObj.arr("logos")?.firstOrNull() as? JsonObject)?.str("href").orEmpty()
                            val pngLogo = if (firstLogo.isNotBlank() && !firstLogo.endsWith(".svg", true)) {
                                normalizeImageUrl(firstLogo)
                            } else {
                                ""
                            }
                            if (pngLogo.isNotBlank()) {
                                if (tName.isNotBlank()) registerTeamCrest(tName, pngLogo, tId)
                                if (tFullName.isNotBlank() && tFullName != tName) registerTeamCrest(tFullName, pngLogo, tId)
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun fetchTheSportsDbTeamBadge(teamQuery: String): String? = tsdbSemaphore.withPermit {
        val canonical = WorldSportsDictionary.canonicalizeEnglishLookup(teamQuery).ifBlank { teamQuery.trim() }
        if (canonical.length < 3 || !WorldSportsDictionary.containsLatinLetters(canonical)) return null
        runCatching {
            val encoded = java.net.URLEncoder.encode(canonical, "UTF-8")
            val url = "https://www.thesportsdb.com/api/v1/json/123/searchteams.php?t=$encoded"
            val req = Request.Builder().url(url).header("User-Agent", "Plexo-Android/1.4").get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@use null
                val root = json.parseToJsonElement(body).jsonObject
                val teamsArr = root.arr("teams") ?: return@use null
                val bestTeam = (0 until teamsArr.size)
                    .mapNotNull { teamsArr[it] as? JsonObject }
                    .firstOrNull { obj ->
                        val sport = obj.str("strSport")
                        val tName = obj.str("strTeam").lowercase(Locale.ROOT)
                        (sport.equals("Soccer", true) || sport.equals("Football", true)) &&
                            (tName == canonical || tName.contains(canonical) || canonical.contains(tName))
                    }
                    ?: (0 until teamsArr.size)
                        .mapNotNull { teamsArr[it] as? JsonObject }
                        .firstOrNull { obj ->
                            val sport = obj.str("strSport")
                            sport.equals("Soccer", true) || sport.equals("Football", true)
                        }
                    ?: (teamsArr.firstOrNull() as? JsonObject)
                    ?: return@use null
                val badge = normalizeImageUrl(
                    bestTeam.str("strBadge").ifBlank { bestTeam.str("strTeamBadge").ifBlank { bestTeam.str("strLogo") } }
                )
                badge.takeIf { it.isNotBlank() && !it.endsWith(".svg", ignoreCase = true) }
            }
        }.getOrNull()
    }

    private suspend fun enrichMissingTeamLogos(events: List<WorldSportsEvent>): List<WorldSportsEvent> {
        if (events.isEmpty()) return events
        val missingLeagueDirs = buildList {
            for (ev in events) {
                if ((ev.homeTeamLogo.isBlank() || ev.awayTeamLogo.isBlank()) &&
                    ev.leagueSlug.isNotBlank() &&
                    ev.leagueSlug != "all"
                ) {
                    add((ev.sportSlug.ifBlank { "soccer" }) to ev.leagueSlug)
                }
            }
        }.distinct().take(8)

        if (missingLeagueDirs.isNotEmpty()) {
            withTimeoutOrNull(2_000L) {
                coroutineScope {
                    missingLeagueDirs.map { (sSlug, lSlug) ->
                        async { fetchLeagueTeamsDirectoryIntoCache(sSlug, lSlug) }
                    }.awaitAll()
                }
            }
        }

        // First pass resolve from cached ESPN/league/static maps using English name first
        val firstPass = events.map { ev ->
            val hKey = ev.homeTeamNameEn.ifBlank { ev.homeTeamName }
            val aKey = ev.awayTeamNameEn.ifBlank { ev.awayTeamName }
            val hLogo = ev.homeTeamLogo.ifBlank {
                resolveTeamCrest(hKey, ev.sportSlug, ev.homeTeamId)
                    .ifBlank { resolveTeamCrest(ev.homeTeamName, ev.sportSlug, ev.homeTeamId) }
            }
            val aLogo = ev.awayTeamLogo.ifBlank {
                resolveTeamCrest(aKey, ev.sportSlug, ev.awayTeamId)
                    .ifBlank { resolveTeamCrest(ev.awayTeamName, ev.sportSlug, ev.awayTeamId) }
            }
            if (hLogo != ev.homeTeamLogo || aLogo != ev.awayTeamLogo) {
                ev.copy(homeTeamLogo = hLogo, awayTeamLogo = aLogo)
            } else ev
        }

        // Second pass: resolve remaining team names via Wikipedia PNG thumbnails (batch, fast, no 429)
        // and bounded TheSportsDB PNG badges in parallel (respecting tsdbSemaphore = 2).
        val stillMissingTeams = LinkedHashSet<String>()
        for (ev in firstPass) {
            if (ev.homeTeamLogo.isBlank()) {
                val hKey = ev.homeTeamNameEn.ifBlank { ev.homeTeamName }
                if (hKey.isNotBlank()) stillMissingTeams.add(hKey)
            }
            if (ev.awayTeamLogo.isBlank()) {
                val aKey = ev.awayTeamNameEn.ifBlank { ev.awayTeamName }
                if (aKey.isNotBlank()) stillMissingTeams.add(aKey)
            }
        }
        if (stillMissingTeams.isEmpty()) return firstPass

        val missingBatch = stillMissingTeams.take(24)
        coroutineScope {
            val wikiJob = async {
                withTimeoutOrNull(3_200L) {
                    val wikiCrests = fetchWikipediaTeamCrestsBatch(missingBatch)
                    for ((tName, url) in wikiCrests) {
                        registerTeamCrest(tName, url)
                    }
                }
            }
            val tsdbJobs = missingBatch.take(8).map { tName ->
                async {
                    withTimeoutOrNull(2_600L) {
                        val badge = fetchTheSportsDbTeamBadge(tName)
                        if (!badge.isNullOrBlank()) {
                            registerTeamCrest(tName, badge)
                        }
                    }
                }
            }
            wikiJob.await()
            tsdbJobs.awaitAll()
        }

        return firstPass.map { ev ->
            val hKey = ev.homeTeamNameEn.ifBlank { ev.homeTeamName }
            val aKey = ev.awayTeamNameEn.ifBlank { ev.awayTeamName }
            val hLogo = ev.homeTeamLogo.ifBlank {
                resolveTeamCrest(hKey, ev.sportSlug, ev.homeTeamId)
                    .ifBlank { resolveTeamCrest(ev.homeTeamName, ev.sportSlug, ev.homeTeamId) }
            }
            val aLogo = ev.awayTeamLogo.ifBlank {
                resolveTeamCrest(aKey, ev.sportSlug, ev.awayTeamId)
                    .ifBlank { resolveTeamCrest(ev.awayTeamName, ev.sportSlug, ev.awayTeamId) }
            }
            if (hLogo != ev.homeTeamLogo || aLogo != ev.awayTeamLogo) {
                ev.copy(homeTeamLogo = hLogo, awayTeamLogo = aLogo)
            } else ev
        }
    }

    private suspend fun fetchWikipediaTeamCrestsBatch(terms: List<String>): Map<String, String> {
        val cleanTerms = terms.map { it.trim() }
            .filter { it.length >= 2 && WorldSportsDictionary.containsLatinLetters(it) }
            .distinct()
        if (cleanTerms.isEmpty()) return emptyMap()
        val out = LinkedHashMap<String, String>()
        val results = coroutineScope {
            cleanTerms.chunked(20).map { batch ->
                async {
                    val localMap = LinkedHashMap<String, String>()
                    runCatching {
                        val titlesParam = batch.joinToString("|")
                        val encoded = java.net.URLEncoder.encode(titlesParam, "UTF-8")
                        val url = "https://en.wikipedia.org/w/api.php?action=query&titles=$encoded&prop=pageimages&piprop=thumbnail&pithumbsize=200&redirects=1&format=json"
                        val req = Request.Builder()
                            .url(url)
                            .header("User-Agent", "Plexo-Android/1.4")
                            .get()
                            .build()
                        client.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) return@use
                            val body = resp.body?.string().orEmpty()
                            val queryObj = json.parseToJsonElement(body).jsonObject.obj("query") ?: return@use

                            val normalizedMap = HashMap<String, String>()
                            queryObj.arr("normalized")?.let { arr ->
                                for (i in 0 until arr.size) {
                                    val item = arr[i] as? JsonObject ?: continue
                                    val from = item.str("from")
                                    val to = item.str("to")
                                    if (from.isNotBlank() && to.isNotBlank()) normalizedMap[to] = from
                                }
                            }
                            val redirectMap = HashMap<String, String>()
                            queryObj.arr("redirects")?.let { arr ->
                                for (i in 0 until arr.size) {
                                    val item = arr[i] as? JsonObject ?: continue
                                    val from = item.str("from")
                                    val to = item.str("to")
                                    if (from.isNotBlank() && to.isNotBlank()) {
                                        redirectMap[to] = normalizedMap[from] ?: from
                                    }
                                }
                            }

                            val pagesObj = queryObj.obj("pages") ?: return@use
                            for ((_, pageElem) in pagesObj) {
                                val pObj = pageElem as? JsonObject ?: continue
                                val pageTitle = pObj.str("title")
                                val thumbUrl = normalizeImageUrl(pObj.obj("thumbnail")?.str("source").orEmpty())
                                if (thumbUrl.isNotBlank() && !thumbUrl.endsWith(".svg", ignoreCase = true)) {
                                    val redir = redirectMap[pageTitle]
                                    val origTerm = redir ?: normalizedMap[pageTitle] ?: pageTitle
                                    localMap[origTerm] = thumbUrl
                                    localMap[pageTitle] = thumbUrl
                                    if (redir != null) normalizedMap[redir]?.let { localMap[it] = thumbUrl }
                                }
                            }
                        }
                    }
                    localMap
                }
            }.awaitAll()
        }
        for (m in results) out.putAll(m)
        return out
    }

    private fun JsonObject.extractScore(): String {
        val direct = str("score")
        if (direct.isNotBlank()) return direct
        return obj("score")?.let { it.str("displayValue").ifBlank { it.str("value") } }.orEmpty()
    }

    private fun JsonObject.extractRecord(): String =
        (arr("records")?.firstOrNull() as? JsonObject)?.str("summary").orEmpty()

    fun parseEspnScoreboardJson(
        rawJson: String,
        category: SportCategory,
        isArabic: Boolean,
        sportSlugOverride: String = "",
        leagueSlugOverride: String = "",
        isArabDefault: Boolean = false,
        nowMs: Long = System.currentTimeMillis(),
        timezoneId: String = "",
        locationCity: String = "",
    ): List<WorldSportsEvent> {
        if (rawJson.isBlank()) return emptyList()
        return try {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val league0 = root.arr("leagues")?.firstOrNull() as? JsonObject
            val detectedLeagueSlug = leagueSlugOverride.ifBlank { league0?.str("slug").orEmpty() }
            val detectedSportSlug = sportSlugOverride.ifBlank {
                when (category) {
                    SportCategory.FOOTBALL, SportCategory.ALL -> "soccer"
                    SportCategory.BASKETBALL -> "basketball"
                    SportCategory.MOTORSPORT -> "racing"
                    SportCategory.TENNIS -> "tennis"
                    SportCategory.COMBAT -> "mma"
                }
            }
            val rawLeague = league0?.let { it.str("shortName").ifBlank { it.str("name") } }
                .orEmpty()
                .ifBlank { categoryDefaultLeague(category, isArabic) }

            val eventsArr = root.arr("events") ?: return emptyList()
            val out = ArrayList<WorldSportsEvent>(eventsArr.size)
            for (i in 0 until eventsArr.size) {
                val ev = eventsArr[i] as? JsonObject ?: continue
                val evId = ev.str("id").ifBlank { "${category.name}_$i" }
                val rawName = ev.str("name")
                val shortName = ev.str("shortName")
                val startMs = parseIsoDateMs(ev.str("date"))
                val isTodayEv = isTimestampSameLocalDay(startMs, nowMs, timezoneId)

                val comp0 = ev.arr("competitions")?.firstOrNull() as? JsonObject
                val statusType = (comp0?.obj("status") ?: ev.obj("status"))?.obj("type")
                val stateStr = statusType?.str("state")?.lowercase(Locale.ROOT).orEmpty()
                val isLive = stateStr == "in"
                val isCompleted = stateStr == "post"
                val detailStr = statusType?.let { it.str("shortDetail").ifBlank { it.str("detail") } }.orEmpty()
                val statusBadge = localizeStatusBadge(stateStr, detailStr, isArabic, isTodayEv)

                val venueName = comp0?.obj("venue")?.str("fullName").orEmpty()
                val seasonSlug = ev.obj("season")?.str("slug").orEmpty()
                val effectiveLeagueSlug = detectedLeagueSlug.ifBlank { seasonSlug }
                val isArabEvent = isArabDefault ||
                    effectiveLeagueSlug.lowercase(Locale.ROOT) in arabLeagueSlugs ||
                    rawLeague.contains("saudi", true) ||
                    rawLeague.contains("egypt", true) ||
                    rawLeague.contains("afc", true) ||
                    rawLeague.contains("caf", true)

                val rawLeagueForDisplay = ev.obj("season")
                    ?.str("slug")
                    ?.takeIf { it.isNotBlank() && category == SportCategory.FOOTBALL && isArabic.not() }
                    ?.replace('-', ' ')
                    ?.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
                    ?: rawLeague
                val leagueTitle = localizeLeagueName(rawLeagueForDisplay, effectiveLeagueSlug, isArabic)

                val competitors = comp0?.arr("competitors")
                val c0 = competitors?.getOrNull(0) as? JsonObject
                val c1 = competitors?.getOrNull(1) as? JsonObject
                val rawHomeName = c0?.extractTeamName().orEmpty()
                val rawAwayName = c1?.extractTeamName().orEmpty()
                val fullHomeName = c0?.obj("team")?.str("displayName").orEmpty().ifBlank { rawHomeName }
                val fullAwayName = c1?.obj("team")?.str("displayName").orEmpty().ifBlank { rawAwayName }
                val homeId = c0?.obj("team")?.str("id").orEmpty()
                val awayId = c1?.obj("team")?.str("id").orEmpty()
                val extractedHomeLogo = c0?.extractLogoUrl(detectedSportSlug).orEmpty()
                val extractedAwayLogo = c1?.extractLogoUrl(detectedSportSlug).orEmpty()
                if (rawHomeName.isNotBlank() && extractedHomeLogo.isNotBlank()) {
                    registerTeamCrest(rawHomeName, extractedHomeLogo, homeId)
                }
                if (fullHomeName.isNotBlank() && fullHomeName != rawHomeName && extractedHomeLogo.isNotBlank()) {
                    registerTeamCrest(fullHomeName, extractedHomeLogo, homeId)
                }
                if (rawAwayName.isNotBlank() && extractedAwayLogo.isNotBlank()) {
                    registerTeamCrest(rawAwayName, extractedAwayLogo, awayId)
                }
                if (fullAwayName.isNotBlank() && fullAwayName != rawAwayName && extractedAwayLogo.isNotBlank()) {
                    registerTeamCrest(fullAwayName, extractedAwayLogo, awayId)
                }
                val homeLogo = extractedHomeLogo.ifBlank {
                    resolveTeamCrest(fullHomeName, detectedSportSlug, homeId)
                        .ifBlank { resolveTeamCrest(rawHomeName, detectedSportSlug, homeId) }
                }
                val awayLogo = extractedAwayLogo.ifBlank {
                    resolveTeamCrest(fullAwayName, detectedSportSlug, awayId)
                        .ifBlank { resolveTeamCrest(rawAwayName, detectedSportSlug, awayId) }
                }
                val s0 = c0?.extractScore().orEmpty()
                val s1 = c1?.extractScore().orEmpty()
                val homeRec = c0?.extractRecord().orEmpty()
                val awayRec = c1?.extractRecord().orEmpty()

                val localizedHome = if (isArabic) {
                    WorldSportsDictionary.findArabicTeamName(fullHomeName)
                        ?: WorldSportsDictionary.findArabicTeamName(rawHomeName)
                        ?: localizeTeamName(rawHomeName, true)
                } else {
                    rawHomeName.ifBlank { fullHomeName }
                }
                val localizedAway = if (isArabic) {
                    WorldSportsDictionary.findArabicTeamName(fullAwayName)
                        ?: WorldSportsDictionary.findArabicTeamName(rawAwayName)
                        ?: localizeTeamName(rawAwayName, true)
                } else {
                    rawAwayName.ifBlank { fullAwayName }
                }

                val rawScoreSummary = if (rawHomeName.isNotBlank() && rawAwayName.isNotBlank()) {
                    if ((isLive || isCompleted) && s0.isNotBlank() && s1.isNotBlank()) {
                        "$rawHomeName  $s0 - $s1  $rawAwayName"
                    } else {
                        "$rawHomeName  vs  $rawAwayName"
                    }
                } else {
                    shortName.ifBlank { rawName }
                }

                val localizedTitle = if (localizedHome.isNotBlank() && localizedAway.isNotBlank()) {
                    if ((isLive || isCompleted) && s0.isNotBlank() && s1.isNotBlank()) {
                        "$localizedHome  $s0 - $s1  $localizedAway"
                    } else {
                        "$localizedHome  vs  $localizedAway"
                    }
                } else {
                    shortName.ifBlank { rawName.ifBlank { leagueTitle } }
                }

                val broadcastNetworks = extractBroadcastNetworks(
                    comp0 = comp0,
                    sportSlug = detectedSportSlug,
                    leagueSlug = effectiveLeagueSlug,
                    isArabEvent = isArabEvent,
                )

                val subtitle = listOfNotNull(
                    formatMatchDate(startMs, isArabic, timezoneId, locationCity).takeIf { it.isNotBlank() },
                    venueName.takeIf { it.isNotBlank() },
                ).joinToString(" • ")

                out.add(
                    WorldSportsEvent(
                        id = "${category.name}_${effectiveLeagueSlug}_$evId",
                        category = category,
                        leagueName = leagueTitle,
                        title = localizedTitle,
                        subtitle = subtitle,
                        statusBadge = statusBadge,
                        isLiveNow = isLive,
                        startTimeMs = startMs,
                        scoreSummary = rawScoreSummary,
                        venue = venueName,
                        homeTeamId = homeId,
                        awayTeamId = awayId,
                        homeTeamName = localizedHome,
                        awayTeamName = localizedAway,
                        homeTeamNameEn = rawHomeName,
                        awayTeamNameEn = rawAwayName,
                        homeTeamLogo = homeLogo,
                        awayTeamLogo = awayLogo,
                        homeScore = s0,
                        awayScore = s1,
                        homeRecord = homeRec,
                        awayRecord = awayRec,
                        sportSlug = detectedSportSlug,
                        leagueSlug = effectiveLeagueSlug,
                        isArabEvent = isArabEvent,
                        isCompleted = isCompleted,
                        isTodayEvent = isTodayEv,
                        broadcastNetworks = broadcastNetworks,
                    )
                )
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun localizeLeagueName(rawLeague: String, slug: String, isArabic: Boolean): String {
        if (!isArabic) return rawLeague
        val slugKey = slug.trim().lowercase(Locale.ROOT)
        leagueArabicMap[slugKey]?.let { return it }
        val cleanKey = rawLeague.trim().lowercase(Locale.ROOT)
        leagueArabicMap[cleanKey]?.let { return it }
        dynamicArabicCache[cleanKey]?.let { return it }
        leagueArabicMap.entries.firstOrNull { (k, _) ->
            k.length > 3 && (cleanKey.contains(k) || slugKey.contains(k))
        }?.let { return it.value }
        return rawLeague
    }

    fun localizeTeamName(rawName: String, isArabic: Boolean): String {
        val clean = WorldSportsDictionary.sanitizeParsedTeamName(rawName)
        if (!isArabic || clean.isEmpty()) return clean
        WorldSportsDictionary.findArabicTeamName(clean)?.let { return it }
        val lower = clean.lowercase(Locale.ROOT)
        dynamicArabicCache[lower]?.let { return it }
        val normAscii = WorldSportsDictionary.normalizeAsciiKey(clean, stripAffixes = true)
        if (normAscii.isNotBlank()) {
            dynamicArabicCache[normAscii]?.let { return it }
        }
        return if (WorldSportsDictionary.containsLatinLetters(clean)) {
            WorldSportsDictionary.phoneticTransliterateToArabic(clean)
        } else {
            clean
        }
    }

    private fun localizeStatusBadge(
        stateStr: String,
        detailStr: String,
        isArabic: Boolean,
        isTodayEvent: Boolean = false,
    ): String {
        if (!isArabic) {
            return when (stateStr) {
                "in" -> detailStr.ifBlank { "LIVE NOW" }
                "post" -> detailStr.ifBlank { "FINAL" }
                else -> when {
                    isTodayEvent && detailStr.isNotBlank() -> "TODAY • $detailStr"
                    isTodayEvent -> "TODAY"
                    detailStr.isNotBlank() -> detailStr
                    else -> "UPCOMING"
                }
            }
        }
        val d = detailStr.trim()
        return when (stateStr) {
            "in" -> when {
                d.equals("HT", true) || d.contains("Halftime", true) -> "استراحة بين الشوطين"
                d.contains("'") -> "مباشر $d"
                d.isBlank() -> "مباشر الآن"
                else -> "مباشر • $d"
            }
            "post" -> when {
                d.equals("FT", true) || d.contains("Final", true) || d.isBlank() -> "انتهت"
                d.contains("AET", true) -> "انتهت (وقت إضافي)"
                d.contains("PEN", true) -> "انتهت (بركلات الترجيح)"
                else -> "انتهت • $d"
            }
            else -> when {
                isTodayEvent && d.isNotBlank() -> "اليوم • $d"
                isTodayEvent -> "مباراة اليوم"
                d.isBlank() -> "قادمة"
                else -> "قادمة • $d"
            }
        }
    }

    private fun localizeStatLabel(rawName: String, isArabic: Boolean): String? {
        val key = rawName.trim().lowercase(Locale.ROOT)
        return when (key) {
            "gamesplayed", "gp" -> if (isArabic) "المباريات" else "Played"
            "wins", "w" -> if (isArabic) "الفوز" else "Wins"
            "ties", "draws", "d", "t" -> if (isArabic) "التعادل" else "Draws"
            "losses", "l" -> if (isArabic) "الخسائر" else "Losses"
            "points", "pts" -> if (isArabic) "النقاط" else "Points"
            "pointsfor", "goalsfor", "gf" -> if (isArabic) "الأهداف المسجلة" else "Goals For"
            "pointsagainst", "goalsagainst", "ga" -> if (isArabic) "الأهداف المستقبلة" else "Goals Against"
            "pointdifferential", "gd" -> if (isArabic) "فارق الأهداف" else "Goal Diff"
            "rank" -> if (isArabic) "الترتيب" else "Rank"
            else -> null
        }
    }

    private fun localizeStandingSummary(raw: String, isArabic: Boolean): String {
        if (!isArabic || raw.isBlank()) return raw
        return raw
            .replace("st in", "المركز 1 في")
            .replace("nd in", "المركز 2 في")
            .replace("rd in", "المركز 3 في")
            .replace("th in", "في")
    }

    private fun buildLocationTimezoneSuffix(
        timezoneId: String,
        locationCity: String,
        isArabic: Boolean,
    ): String {
        val tz = resolveEffectiveTimeZone(timezoneId)
        val offsetHours = tz.getOffset(System.currentTimeMillis()) / 3_600_000
        val offsetStr = if (offsetHours >= 0) "GMT+$offsetHours" else "GMT$offsetHours"
        val cleanCity = locationCity.trim()
        return if (isArabic) {
            if (cleanCity.isNotBlank()) "(بتوقيت $cleanCity)" else "(بتوقيت موقعك $offsetStr)"
        } else {
            if (cleanCity.isNotBlank()) "($cleanCity time)" else "(Local $offsetStr)"
        }
    }

    fun formatMatchDate(
        startTimeMs: Long,
        isArabic: Boolean,
        timezoneId: String = "",
        locationCity: String = "",
    ): String {
        if (startTimeMs <= 0L) return ""
        val locale = if (isArabic) Locale("ar") else Locale.ENGLISH
        val effectiveTzId = timezoneId.ifBlank { WeatherLocationService.cachedTimezoneId() }
        val tz = resolveEffectiveTimeZone(effectiveTzId)
        val formattedDate = runCatching {
            SimpleDateFormat("EEE d MMM", locale).apply {
                timeZone = tz
            }.format(Date(startTimeMs))
        }.getOrDefault("")
        val formattedClock = runCatching {
            SimpleDateFormat("HH:mm", Locale.US).apply {
                timeZone = tz
            }.format(Date(startTimeMs))
        }.getOrDefault("")
        val formattedTime = listOfNotNull(
            formattedDate.takeIf { it.isNotBlank() },
            formattedClock.takeIf { it.isNotBlank() },
        ).joinToString(" • ")
        if (formattedTime.isBlank()) return ""
        val suffix = buildLocationTimezoneSuffix(effectiveTzId, locationCity, isArabic)
        return "🕒 $formattedTime $suffix"
    }

    fun formatKickOffClock(
        startTimeMs: Long,
        timezoneId: String = "",
    ): String {
        if (startTimeMs <= 0L) return ""
        val tz = resolveEffectiveTimeZone(timezoneId.ifBlank { WeatherLocationService.cachedTimezoneId() })
        return runCatching {
            SimpleDateFormat("HH:mm", Locale.US).apply {
                timeZone = tz
            }.format(Date(startTimeMs))
        }.getOrDefault("")
    }

    private fun categoryDefaultLeague(category: SportCategory, isArabic: Boolean): String = when (category) {
        SportCategory.ALL -> if (isArabic) "بطولة عالمية" else "World Championship"
        SportCategory.FOOTBALL -> if (isArabic) "كرة القدم العربية والعالمية" else "Global & Arab Football"
        SportCategory.BASKETBALL -> if (isArabic) "دوري كرة السلة NBA" else "NBA"
        SportCategory.MOTORSPORT -> if (isArabic) "بطولة فورمولا 1" else "Formula 1"
        SportCategory.TENNIS -> if (isArabic) "التنس العالمي ATP" else "ATP Tour"
        SportCategory.COMBAT -> if (isArabic) "بطولة الفنون القتالية UFC" else "UFC / Combat"
    }

    private fun parseRfc822Ms(raw: String): Long {
        if (raw.isBlank()) return System.currentTimeMillis()
        val formats = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, d MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
        )
        for (p in formats) {
            runCatching {
                val sdf = SimpleDateFormat(p, Locale.US)
                sdf.parse(raw.trim())?.time
            }.getOrNull()?.let { return it }
        }
        return System.currentTimeMillis()
    }

    fun parseIsoDateMs(raw: String): Long {
        val clean = raw.trim()
        if (clean.isBlank()) return 0L
        val normalized = if (clean.length > 19 && clean[10] == 'T' && clean.contains('+').not() && clean.endsWith("Z").not()) {
            // e.g. 2026-12-17T12:00:00.000
            clean.substringBefore('.')
        } else clean
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss",
        )
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(normalized)?.time
                if (parsed != null) return parsed
            } catch (_: Exception) {
            }
        }
        return 0L
    }

    private fun extractBroadcastNetworks(
        comp0: JsonObject?,
        sportSlug: String,
        leagueSlug: String,
        isArabEvent: Boolean,
    ): List<String> {
        val raw = mutableListOf<String>()
        comp0?.arr("broadcasts")?.let { arr ->
            for (i in 0 until arr.size) {
                val item = arr[i] as? JsonObject ?: continue
                item.arr("names")?.let { namesArr ->
                    for (j in 0 until namesArr.size) {
                        val name = (namesArr[j] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
                        if (name.isNotBlank()) raw.add(name)
                    }
                }
                val direct = item.str("shortName").ifBlank { item.str("name") }
                if (direct.isNotBlank()) raw.add(direct)
            }
        }
        comp0?.arr("geoBroadcasts")?.let { arr ->
            for (i in 0 until arr.size) {
                val item = arr[i] as? JsonObject ?: continue
                val media = item.obj("media")
                val name = media?.str("shortName")
                    ?.ifBlank { media.str("name") }
                    ?.ifBlank { item.str("shortName") }
                    ?.ifBlank { item.str("name") }
                    .orEmpty()
                if (name.isNotBlank()) raw.add(name)
            }
        }

        val lSlug = leagueSlug.trim().lowercase(Locale.ROOT)
        val sSlug = sportSlug.trim().lowercase(Locale.ROOT)
        val regionalDefaults = when {
            lSlug == "ksa.1" -> listOf("SSC Sports", "SSC", "Shahid VIP", "KSA Sports")
            lSlug == "egy.1" -> listOf("OnTime Sports", "ON Sport", "Nile Sport")
            lSlug == "afc.cl" || lSlug == "afc.champions" || lSlug == "afc.cup" ->
                listOf("beIN Sports AFC", "beIN Sports", "SSC", "Abu Dhabi Sports", "Alkass")
            lSlug == "caf.cl" || lSlug == "caf.champions" || lSlug == "caf.confed" ->
                listOf("beIN Sports", "beIN Sports Max", "OnTime Sports")
            lSlug == "uefa.champions" || lSlug == "eng.1" || lSlug == "esp.1" -> listOf(
                "beIN Sports",
                "beIN Sports Premium",
                "beIN Sports English",
                "Sky Sports",
                "DAZN",
            )
            lSlug == "tur.1" || lSlug == "por.1" || lSlug == "ned.1" -> listOf("beIN Sports", "SSC", "DAZN", "ESPN")
            lSlug == "nba" || sSlug == "basketball" -> listOf("beIN Sports", "NBA TV", "ESPN", "TNT")
            lSlug == "f1" || sSlug == "racing" -> listOf("SSC", "beIN Sports", "Sky Sports F1", "MBC Action")
            lSlug == "atp" || sSlug == "tennis" -> listOf("beIN Sports", "Tennis Channel", "Eurosport")
            lSlug == "ufc" || sSlug == "mma" -> listOf("Abu Dhabi Sports", "AD Sports", "UFC", "StarzPlay", "TNT Sports")
            isArabEvent -> listOf("SSC", "beIN Sports", "Alkass", "Abu Dhabi Sports", "OnTime Sports")
            else -> listOf("beIN Sports", "SSC", "Sky Sports", "DAZN", "ESPN")
        }
        raw.addAll(regionalDefaults)

        val seen = HashSet<String>()
        val deduped = mutableListOf<String>()
        for (entry in raw) {
            val clean = entry.trim()
            val key = clean.lowercase(Locale.ROOT)
            if (clean.isNotEmpty() && seen.add(key)) {
                deduped.add(clean)
            }
        }
        return deduped
    }

    private fun broadcasterAliasesForToken(token: String): List<String> {
        val low = token.lowercase(Locale.ROOT)
        return when {
            low.contains("bein") -> listOf("bein", "be in", "بي ان", "بي إن", "بين سبورت", "beinsport")
            low.contains("ssc") -> listOf("ssc", "اس اس سي", "السعودية الرياضية", "الرياضية السعودية")
            low.contains("ontime") || low.contains("on sport") -> listOf("ontime", "on time", "اون تايم", "أون تايم", "اون سبورت")
            low.contains("abu dhabi") || low.contains("ad sport") -> listOf("abu dhabi", "ad sport", "adsport", "ابوظبي الرياضية", "أبوظبي الرياضية")
            low.contains("alkass") -> listOf("alkass", "al kass", "الكاس", "الكأس")
            low.contains("dubai") -> listOf("dubai sport", "دبي الرياضية")
            low.contains("ksa sport") -> listOf("ksa sport", "saudi sport", "الرياضية السعودية")
            low.contains("sky") -> listOf("sky sport", "sky sports", "sky f1")
            low.contains("dazn") -> listOf("dazn")
            low.contains("espn") -> listOf("espn")
            low.contains("tnt") -> listOf("tnt sport", "tnt sports", "bt sport")
            low.contains("nba") -> listOf("nba", "nba tv")
            low.contains("ufc") -> listOf("ufc", "mma", "fight")
            low.contains("eurosport") -> listOf("eurosport")
            low.contains("mbc") -> listOf("mbc action", "mbc")
            else -> listOf(low).filter { it.length >= 3 }
        }
    }

    private fun qualitySortWeight(qualityLabel: String, title: String): Int {
        val text = "$qualityLabel $title".uppercase(Locale.ROOT)
        return when {
            text.contains("8K") || text.contains("4320") -> 30
            text.contains("4K") || text.contains("UHD") || text.contains("2160") -> 25
            text.contains("FHD") || text.contains("1080") -> 18
            text.contains("HD") || text.contains("720") -> 10
            else -> 4
        }
    }

    fun findBroadcastChannelsForEvent(
        event: WorldSportsEvent,
        catalog: List<MediaItem>,
        isArabic: Boolean,
        maxResults: Int = 18,
    ): List<MediaItem> {
        val liveChannels = catalog.filter { it.type == MediaType.LIVE && it.streamUrl.isNotBlank() }
        if (liveChannels.isEmpty()) return emptyList()

        val networkAliasGroups = event.broadcastNetworks
            .map { net -> net to broadcasterAliasesForToken(net) }
            .filter { it.second.isNotEmpty() }

        val eventTerms = listOf(event.homeTeamName, event.awayTeamName, event.leagueName)
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.length >= 3 && it != "vs" }

        val sportKeywords = when (event.category) {
            SportCategory.FOOTBALL, SportCategory.ALL -> listOf("football", "soccer", "bein", "ssc", "alkass", "sport", "رياض")
            SportCategory.BASKETBALL -> listOf("nba", "basket", "bein", "espn", "tnt")
            SportCategory.MOTORSPORT -> listOf("f1", "formula", "motor", "racing", "ssc", "sky f1", "mbc action")
            SportCategory.TENNIS -> listOf("tennis", "atp", "eurosport", "bein")
            SportCategory.COMBAT -> listOf("ufc", "mma", "fight", "boxing", "ad sport", "abu dhabi")
        }

        val scored = ArrayList<Pair<MediaItem, Int>>()
        for (channel in liveChannels) {
            val haystack = "${channel.title} ${channel.originalTitle} ${channel.categoryName} ${channel.genres.joinToString(" ")}".lowercase(Locale.ROOT)
            val isStrictSports = CategoryOrderHelper.isSportsItem(channel)
            var score = 0

            // 1. Direct network matches against ESPN broadcasts/geoBroadcasts + league networks
            for ((idx, pair) in networkAliasGroups.withIndex()) {
                val aliases = pair.second
                if (aliases.any { haystack.contains(it) }) {
                    // Higher priority for earlier (ESPN direct or primary rights holder) broadcasters
                    score += (600 - (idx * 35)).coerceAtLeast(240)
                }
            }

            // 2. Direct team / league name match in channel title or category
            for (term in eventTerms) {
                if (haystack.contains(term)) {
                    score += 360
                }
            }

            // 3. Sport-specific channel keyword bonus
            if (sportKeywords.any { haystack.contains(it) }) {
                score += 180
            }

            // 4. Recognized sports channel baseline
            if (isStrictSports) {
                score += 140
            }

            if (score < 140) continue

            // 5. Language/region preference & stream quality rank
            val isArabicChannel = haystack.contains("عرب") ||
                haystack.contains("arabic") ||
                haystack.contains("ar:") ||
                haystack.contains("|ar|") ||
                haystack.contains("بي ان") ||
                haystack.contains("الرياضية") ||
                haystack.contains("الكاس") ||
                haystack.contains("اون تايم")
            if ((isArabic || event.isArabEvent) && (isArabicChannel || haystack.contains("bein") || haystack.contains("ssc"))) {
                score += 110
            }
            score += qualitySortWeight(channel.qualityLabel, channel.title)

            scored.add(channel to score)
        }

        return scored
            .sortedWith(
                compareByDescending<Pair<MediaItem, Int>> { it.second }
                    .thenBy { it.first.title.lowercase(Locale.ROOT) }
            )
            .map { it.first }
            .distinctBy { it.id }
            .take(maxResults)
    }

    fun trimCaches(aggressive: Boolean) {
        if (aggressive) {
            dynamicArabicCache.clear()
            dynamicLogoCache.clear()
            fetchedLeagueTeamsDirs.clear()
            cachedSportsEvents = null
        } else if (dynamicLogoCache.size > 120 || dynamicArabicCache.size > 120) {
            dynamicLogoCache.clear()
            dynamicArabicCache.clear()
        }
    }
}
