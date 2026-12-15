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
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object WorldSportsService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(9, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }
    private val dynamicArabicCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    private data class SportFeedSpec(
        val category: SportCategory,
        val url: String,
        val sportSlug: String,
        val leagueSlug: String,
        val isArabEvent: Boolean = false,
        val maxItems: Int = 10,
    )

    private data class GoogleSportsTournamentQuery(
        val leagueSlug: String,
        val leagueNameEn: String,
        val leagueNameAr: String,
        val category: SportCategory,
        val queryAr: String,
        val queryEn: String,
        val isArabEvent: Boolean = false,
    )

    private val googleSportsTournamentQueries = listOf(
        GoogleSportsTournamentQuery("ksa.1", "Saudi Pro League", "دوري روشن السعودي", SportCategory.FOOTBALL, "جدول مباريات دوري روشن السعودي اليوم", "Saudi Pro League fixtures scores", isArabEvent = true),
        GoogleSportsTournamentQuery("egy.1", "Egyptian Premier League", "الدوري المصري الممتاز", SportCategory.FOOTBALL, "جدول مباريات الدوري المصري الممتاز اليوم", "Egyptian Premier League fixtures scores", isArabEvent = true),
        GoogleSportsTournamentQuery("afc.cl", "AFC Champions League Elite", "دوري أبطال آسيا للنخبة", SportCategory.FOOTBALL, "مباريات دوري أبطال آسيا للنخبة اليوم", "AFC Champions League Elite fixtures", isArabEvent = true),
        GoogleSportsTournamentQuery("caf.cl", "CAF Champions League", "دوري أبطال أفريقيا", SportCategory.FOOTBALL, "مباريات دوري أبطال أفريقيا اليوم", "CAF Champions League fixtures", isArabEvent = true),
        GoogleSportsTournamentQuery("uefa.champions", "UEFA Champions League", "دوري أبطال أوروبا", SportCategory.FOOTBALL, "مباريات دوري أبطال أوروبا اليوم", "UEFA Champions League fixtures scores"),
        GoogleSportsTournamentQuery("eng.1", "English Premier League", "الدوري الإنجليزي الممتاز", SportCategory.FOOTBALL, "مباريات الدوري الإنجليزي الممتاز اليوم", "Premier League fixtures scores"),
        GoogleSportsTournamentQuery("esp.1", "Spanish LaLiga", "الدوري الإسباني", SportCategory.FOOTBALL, "مباريات الدوري الإسباني اليوم", "LaLiga fixtures scores"),
        GoogleSportsTournamentQuery("ita.1", "Italian Serie A", "الدوري الإيطالي", SportCategory.FOOTBALL, "مباريات الدوري الإيطالي اليوم", "Serie A fixtures scores"),
        GoogleSportsTournamentQuery("ger.1", "German Bundesliga", "الدوري الألماني", SportCategory.FOOTBALL, "مباريات الدوري الألماني اليوم", "Bundesliga fixtures scores"),
        GoogleSportsTournamentQuery("fra.1", "French Ligue 1", "الدوري الفرنسي", SportCategory.FOOTBALL, "مباريات الدوري الفرنسي اليوم", "Ligue 1 fixtures scores"),
    )

    private val feedSpecs: List<SportFeedSpec> = listOf(
        // Arab & Regional Football Tournaments
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/ksa.1/scoreboard", "soccer", "ksa.1", isArabEvent = true, maxItems = 10),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/egy.1/scoreboard", "soccer", "egy.1", isArabEvent = true, maxItems = 10),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/afc.cl/scoreboard", "soccer", "afc.cl", isArabEvent = true, maxItems = 8),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/caf.cl/scoreboard", "soccer", "caf.cl", isArabEvent = true, maxItems = 8),
        // Major European & Global Football Tournaments
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/scoreboard", "soccer", "uefa.champions", maxItems = 10),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/scoreboard", "soccer", "uefa.europa", maxItems = 8),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/scoreboard", "soccer", "eng.1", maxItems = 10),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/esp.1/scoreboard", "soccer", "esp.1", maxItems = 10),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/ita.1/scoreboard", "soccer", "ita.1", maxItems = 8),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/ger.1/scoreboard", "soccer", "ger.1", maxItems = 8),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/fra.1/scoreboard", "soccer", "fra.1", maxItems = 8),
        SportFeedSpec(SportCategory.FOOTBALL, "https://site.api.espn.com/apis/site/v2/sports/soccer/all/scoreboard", "soccer", "all", maxItems = 10),
        // Other Global Sports Tournaments
        SportFeedSpec(SportCategory.BASKETBALL, "https://site.api.espn.com/apis/site/v2/sports/basketball/nba/scoreboard", "basketball", "nba", maxItems = 10),
        SportFeedSpec(SportCategory.MOTORSPORT, "https://site.api.espn.com/apis/site/v2/sports/racing/f1/scoreboard", "racing", "f1", maxItems = 6),
        SportFeedSpec(SportCategory.TENNIS, "https://site.api.espn.com/apis/site/v2/sports/tennis/atp/scoreboard", "tennis", "atp", maxItems = 8),
        SportFeedSpec(SportCategory.COMBAT, "https://site.api.espn.com/apis/site/v2/sports/mma/ufc/scoreboard", "mma", "ufc", maxItems = 6),
    )

    private val leagueArabicMap: Map<String, String> = WorldSportsDictionary.leagueArabicMap
    private val teamArabicMap: Map<String, String> = WorldSportsDictionary.teamArabicMap

    private val arabLeagueSlugs = setOf("ksa.1", "egy.1", "afc.cl", "caf.cl")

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

    private fun buildDateRangeParam(daysAhead: Int = 7): String {
        val cal = java.util.Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        val fmt = SimpleDateFormat("yyyyMMdd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val start = fmt.format(cal.time)
        cal.add(java.util.Calendar.DAY_OF_YEAR, daysAhead.coerceAtLeast(1))
        val end = fmt.format(cal.time)
        return "$start-$end"
    }

    private fun isTimestampSameLocalDay(
        timeMs: Long,
        nowMs: Long = System.currentTimeMillis(),
        timezoneId: String = "",
    ): Boolean {
        if (timeMs <= 0L) return false
        val tz = resolveEffectiveTimeZone(timezoneId)
        val c1 = java.util.Calendar.getInstance(tz).apply { timeInMillis = timeMs }
        val c2 = java.util.Calendar.getInstance(tz).apply { timeInMillis = nowMs }
        return c1.get(java.util.Calendar.YEAR) == c2.get(java.util.Calendar.YEAR) &&
            c1.get(java.util.Calendar.DAY_OF_YEAR) == c2.get(java.util.Calendar.DAY_OF_YEAR)
    }

    fun deduplicateAndSortEvents(events: List<WorldSportsEvent>): List<WorldSportsEvent> {
        val dayFormatter = SimpleDateFormat("yyyyMMdd", Locale.US)
        val seenCanonical = HashSet<String>()
        val seenMatchups = HashSet<String>()
        val deduped = ArrayList<WorldSportsEvent>(events.size)
        for (ev in events) {
            val rawEvId = ev.id.substringAfterLast('_')
            val canonicalKey = "${ev.category.name}_$rawEvId"
            val dayKey = if (ev.startTimeMs > 0L) dayFormatter.format(Date(ev.startTimeMs)) else "nodate"
            val matchupKey = if (ev.homeTeamName.isNotBlank() && ev.awayTeamName.isNotBlank()) {
                val t1 = ev.homeTeamName.trim().lowercase(Locale.ROOT)
                val t2 = ev.awayTeamName.trim().lowercase(Locale.ROOT)
                val ordered = if (t1 <= t2) "${t1}_$t2" else "${t2}_$t1"
                "${ev.category.name}_${dayKey}_$ordered"
            } else null
            val alreadySeen = !seenCanonical.add(canonicalKey) ||
                (matchupKey != null && !seenMatchups.add(matchupKey))
            if (!alreadySeen) {
                deduped.add(ev)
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
            val updatedHome = if (isArabic) localizeTeamName(ev.homeTeamName, true) else ev.homeTeamName
            val updatedAway = if (isArabic) localizeTeamName(ev.awayTeamName, true) else ev.awayTeamName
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
    ): Result<List<WorldSportsEvent>> = withContext(Dispatchers.IO) {
        try {
            val dateWindow = buildDateRangeParam(daysAhead = 7)
            var anyNetworkSuccess = false
            val (espnLists, googleLists) = coroutineScope {
                val espnDeferred = feedSpecs.map { spec ->
                    async {
                        val urlsToTry = listOf("${spec.url}?dates=$dateWindow", spec.url)
                        var parsedEvents = emptyList<WorldSportsEvent>()
                        for (candidateUrl in urlsToTry) {
                            val attempt = runCatching {
                                val req = Request.Builder()
                                    .url(candidateUrl)
                                    .header("User-Agent", "Plexo-Android/1.0")
                                    .get()
                                    .build()
                                client.newCall(req).execute().use { resp ->
                                    if (!resp.isSuccessful) {
                                        throw IllegalStateException("HTTP ${resp.code}")
                                    }
                                    val body = resp.body?.string().orEmpty()
                                    anyNetworkSuccess = true
                                    parseEspnScoreboardJson(
                                        rawJson = body,
                                        category = spec.category,
                                        isArabic = isArabic,
                                        sportSlugOverride = spec.sportSlug,
                                        leagueSlugOverride = spec.leagueSlug,
                                        isArabDefault = spec.isArabEvent,
                                        timezoneId = timezoneId,
                                        locationCity = locationCity,
                                    )
                                }
                            }.getOrNull()
                            if (!attempt.isNullOrEmpty()) {
                                parsedEvents = attempt.take(spec.maxItems)
                                break
                            }
                        }
                        parsedEvents
                    }
                }

                // Query Google Sports tournament endpoints in parallel
                val googleDeferred = googleSportsTournamentQueries.map { gQuery ->
                    async {
                        fetchGoogleSportsTournament(
                            spec = gQuery,
                            isArabic = isArabic,
                            timezoneId = timezoneId,
                            locationCity = locationCity,
                        )?.also {
                            if (it.isNotEmpty()) anyNetworkSuccess = true
                        }.orEmpty()
                    }
                }

                espnDeferred.awaitAll() to googleDeferred.awaitAll()
            }

            val merged = mergeGoogleSportsMatches(
                primaryEvents = espnLists.flatten(),
                googleEvents = googleLists.flatten(),
            )
            val translated = if (isArabic) {
                translateUnknownTeamNamesToArabic(merged)
            } else {
                merged
            }
            val sorted = deduplicateAndSortEvents(translated)
            if (!anyNetworkSuccess && sorted.isEmpty()) {
                Result.failure(IllegalStateException("Unable to reach Google Sports or global sports feeds"))
            } else {
                Result.success(sorted)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun fetchGoogleSportsTournament(
        spec: GoogleSportsTournamentQuery,
        isArabic: Boolean,
        timezoneId: String,
        locationCity: String,
    ): List<WorldSportsEvent>? {
        val q = if (isArabic) spec.queryAr else spec.queryEn
        val encodedQ = java.net.URLEncoder.encode(q, "UTF-8")
        val searchUrl = "https://www.google.com/search?q=$encodedQ&hl=${if (isArabic) "ar" else "en"}&gl=SA"
        val searchHtml = runCatching {
            val req = Request.Builder()
                .url(searchUrl)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                )
                .header("Accept-Language", if (isArabic) "ar,en-US;q=0.9" else "en-US,en;q=0.9")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
            }
        }.getOrDefault("")

        val parsedFromGoogle = parseGoogleSportsSearchHtml(
            html = searchHtml,
            leagueSlug = spec.leagueSlug,
            leagueName = if (isArabic) spec.leagueNameAr else spec.leagueNameEn,
            category = spec.category,
            isArabEvent = spec.isArabEvent,
            isArabic = isArabic,
            timezoneId = timezoneId,
            locationCity = locationCity,
        )
        if (parsedFromGoogle.isNotEmpty()) return parsedFromGoogle

        // Fallback to Google News Sports RSS for live headlines if Search blocked mobile HTML widget
        val rssUrl = "https://news.google.com/rss/search?q=$encodedQ&hl=${if (isArabic) "ar" else "en"}&gl=SA&ceid=SA:${if (isArabic) "ar" else "en"}"
        val rssXml = runCatching {
            val req = Request.Builder()
                .url(rssUrl)
                .header("User-Agent", "Plexo-Android/1.0")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
            }
        }.getOrDefault("")

        return parseGoogleSportsRssHeadlines(
            xml = rssXml,
            leagueSlug = spec.leagueSlug,
            leagueName = if (isArabic) spec.leagueNameAr else spec.leagueNameEn,
            category = spec.category,
            isArabEvent = spec.isArabEvent,
            isArabic = isArabic,
            timezoneId = timezoneId,
            locationCity = locationCity,
        )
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

        // Look for patterns like: Team A \n 2 \n - \n 1 \n Team B OR "Team A vs Team B" OR "Team A ضد Team B"
        val vsRegex = Regex("^(.{2,36})\\s+(?:vs\\.?|VS|ضد|-)\\s+(.{2,36})$")
        val timeRegex = Regex("\\b(\\d{1,2}:\\d{2})\\b")
        val scoreRegex = Regex("^(\\d{1,2})\\s*[-:]\\s*(\\d{1,2})$")

        var i = 0
        while (i < cleanText.size && results.size < 6) {
            val line = cleanText[i]
            val vsMatch = vsRegex.find(line)
            if (vsMatch != null) {
                val rawHome = vsMatch.groupValues[1].trim()
                val rawAway = vsMatch.groupValues[2].trim()
                if (rawHome.length in 2..32 && rawAway.length in 2..32 &&
                    !rawHome.contains("Google", true) && !rawAway.contains("Google", true)
                ) {
                    val nearby = cleanText.subList((i - 1).coerceAtLeast(0), (i + 4).coerceAtMost(cleanText.size)).joinToString(" ")
                    val scoreMatch = scoreRegex.find(cleanText.getOrNull(i + 1).orEmpty())
                    val homeScore = scoreMatch?.groupValues?.getOrNull(1).orEmpty()
                    val awayScore = scoreMatch?.groupValues?.getOrNull(2).orEmpty()
                    val isLive = nearby.contains("مباشر", true) || nearby.contains("Live", true) || nearby.contains("'")
                    val timeMatch = timeRegex.find(nearby)?.groupValues?.getOrNull(1).orEmpty()
                    val locHome = localizeTeamName(rawHome, isArabic)
                    val locAway = localizeTeamName(rawAway, isArabic)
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
                            homeScore = homeScore,
                            awayScore = awayScore,
                            sportSlug = "soccer",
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
        val matchupRegex = Regex("([\\p{L}A-Za-z0-9\\s]{2,28})\\s+(?:vs\\.?|ضد|أمام|و)\\s+([\\p{L}A-Za-z0-9\\s]{2,28})")
        val out = mutableListOf<WorldSportsEvent>()
        for (m in itemRegex.findAll(xml)) {
            if (out.size >= 4) break
            val rawTitle = m.groupValues[1].replace(Regex("<[^>]+>"), "").trim()
            val pubDate = m.groupValues[2].trim()
            val cleanHeadline = rawTitle.substringBefore(" - ").trim()
            val matchup = matchupRegex.find(cleanHeadline) ?: continue
            val t1 = localizeTeamName(matchup.groupValues[1].trim(), isArabic)
            val t2 = localizeTeamName(matchup.groupValues[2].trim(), isArabic)
            if (t1.length < 2 || t2.length < 2) continue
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
                    sportSlug = "soccer",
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
            normalizeMatchPairKey(ev.homeTeamName, ev.awayTeamName)
        }.toSet()

        val extras = googleEvents.filter { gev ->
            val key = normalizeMatchPairKey(gev.homeTeamName, gev.awayTeamName)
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
    ): List<WorldSportsEvent> {
        if (events.isEmpty()) return events
        val unknownTerms = LinkedHashSet<String>()
        for (ev in events) {
            if (ev.homeTeamName.isNotBlank() && WorldSportsDictionary.containsLatinLetters(ev.homeTeamName)) {
                unknownTerms.add(ev.homeTeamName.trim())
            }
            if (ev.awayTeamName.isNotBlank() && WorldSportsDictionary.containsLatinLetters(ev.awayTeamName)) {
                unknownTerms.add(ev.awayTeamName.trim())
            }
            if (ev.leagueName.isNotBlank() && WorldSportsDictionary.containsLatinLetters(ev.leagueName)) {
                unknownTerms.add(ev.leagueName.trim())
            }
        }
        if (unknownTerms.isEmpty()) return events

        val pending = unknownTerms.filter { !dynamicArabicCache.containsKey(it.lowercase(Locale.ROOT)) }
        if (pending.isNotEmpty()) {
            coroutineScope {
                pending.take(24).map { term ->
                    async {
                        val online = fetchArabicTranslation(term)
                        val resolved = online?.takeIf { !WorldSportsDictionary.containsLatinLetters(it) }
                            ?: WorldSportsDictionary.phoneticTransliterateToArabic(term)
                        dynamicArabicCache[term.lowercase(Locale.ROOT)] = resolved
                    }
                }.awaitAll()
            }
        }

        return events.map { ev ->
            val homeAr = if (WorldSportsDictionary.containsLatinLetters(ev.homeTeamName)) {
                localizeTeamName(ev.homeTeamName, isArabic = true)
            } else ev.homeTeamName
            val awayAr = if (WorldSportsDictionary.containsLatinLetters(ev.awayTeamName)) {
                localizeTeamName(ev.awayTeamName, isArabic = true)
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

    private fun fetchArabicTranslation(text: String): String? {
        if (text.isBlank()) return null
        return runCatching {
            val encoded = java.net.URLEncoder.encode(text, "UTF-8")
            val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=ar&dt=t&q=$encoded"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Plexo-Android/1.0")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val raw = resp.body?.string().orEmpty()
                val match = Regex("^\\[\\[\\[\"([^\"]+)\"").find(raw)
                match?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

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
                val n0 = localizeTeamName(c0?.extractTeamName().orEmpty(), isArabic)
                val n1 = localizeTeamName(c1?.extractTeamName().orEmpty(), isArabic)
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
                        homeTeamLogo = c0?.extractLogoUrl(sportSlug).orEmpty(),
                        awayTeamLogo = c1?.extractLogoUrl(sportSlug).orEmpty(),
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

        val preferredNonSvg = candidates
            .sortedBy { (href, isDark) ->
                val svgPenalty = if (href.endsWith(".svg", ignoreCase = true)) 10 else 0
                val darkPenalty = if (isDark) 2 else 0
                svgPenalty + darkPenalty
            }
            .firstOrNull { !it.first.endsWith(".svg", ignoreCase = true) }
            ?.first
        if (!preferredNonSvg.isNullOrBlank()) return preferredNonSvg

        val teamId = t?.str("id").orEmpty()
        val cdnSport = when (sportSlug.lowercase(Locale.ROOT)) {
            "basketball" -> "nba"
            "soccer", "" -> "soccer"
            else -> ""
        }
        if (cdnSport.isNotBlank() && teamId.isNotBlank() && teamId.all { it.isDigit() }) {
            return "https://a.espncdn.com/i/teamlogos/$cdnSport/500/$teamId.png"
        }

        return candidates.firstOrNull()?.first.orEmpty()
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
                val homeId = c0?.obj("team")?.str("id").orEmpty()
                val awayId = c1?.obj("team")?.str("id").orEmpty()
                val homeLogo = c0?.extractLogoUrl(detectedSportSlug).orEmpty()
                val awayLogo = c1?.extractLogoUrl(detectedSportSlug).orEmpty()
                val s0 = c0?.extractScore().orEmpty()
                val s1 = c1?.extractScore().orEmpty()
                val homeRec = c0?.extractRecord().orEmpty()
                val awayRec = c1?.extractRecord().orEmpty()

                val localizedHome = localizeTeamName(rawHomeName, isArabic)
                val localizedAway = localizeTeamName(rawAwayName, isArabic)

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
        val clean = rawName.trim()
        if (!isArabic || clean.isEmpty()) return clean
        val lower = clean.lowercase(Locale.ROOT)
        teamArabicMap[lower]?.let { return it }
        dynamicArabicCache[lower]?.let { return it }
        teamArabicMap.entries.firstOrNull { (k, _) ->
            k.length >= 4 && lower.contains(k)
        }?.let { return it.value }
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
        val tz = resolveEffectiveTimeZone(timezoneId)
        val formattedTime = runCatching {
            SimpleDateFormat("EEE d MMM • HH:mm", locale).apply {
                timeZone = tz
            }.format(Date(startTimeMs))
        }.getOrDefault("")
        if (formattedTime.isBlank()) return ""
        val suffix = buildLocationTimezoneSuffix(timezoneId, locationCity, isArabic)
        return "🕒 $formattedTime $suffix"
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
            lSlug == "afc.cl" -> listOf("beIN Sports AFC", "beIN Sports", "SSC", "Abu Dhabi Sports", "Alkass")
            lSlug == "caf.cl" -> listOf("beIN Sports", "beIN Sports Max", "OnTime Sports")
            lSlug == "uefa.champions" || lSlug == "eng.1" || lSlug == "esp.1" -> listOf(
                "beIN Sports",
                "beIN Sports Premium",
                "beIN Sports English",
                "Sky Sports",
                "DAZN",
            )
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
}
