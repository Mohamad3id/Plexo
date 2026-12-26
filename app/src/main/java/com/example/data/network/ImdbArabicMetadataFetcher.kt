package com.example.data.network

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
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class ImdbSuggestionCandidate(
    val ttId: String,
    val title: String,
    val year: Int,
    val qid: String,
    val actors: List<String>,
    val posterUrl: String,
)

data class ImdbParsedTitle(
    val title: String,
    val alternateName: String,
    val description: String,
    val genres: List<String>,
    val actors: List<String>,
    val director: String,
    val rating: Double,
    val year: Int,
    val imageUrl: String,
)

data class ImdbMetadataResult(
    val ttId: String,
    val titleAr: String = "",
    val overviewEn: String = "",
    val overviewAr: String = "",
    val genres: List<String> = emptyList(),
    val cast: List<String> = emptyList(),
    val director: String = "",
    val rating: Double = 0.0,
    val year: Int = 0,
    val backdropUrl: String = "",
)

data class PersonProfileMeta(
    val photoUrl: String = "",
    val bio: String = "",
    val imdbId: String = "",
    val knownWorkTitles: Set<String> = emptySet(),
)

object ImdbArabicMetadataFetcher {

    private val client = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(9, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val fastSearchClient = OkHttpClient.Builder()
        .connectTimeout(2, TimeUnit.SECONDS)
        .readTimeout(2, TimeUnit.SECONDS)
        .callTimeout(2500, TimeUnit.MILLISECONDS)
        .followRedirects(true)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    private val cache = ConcurrentHashMap<String, ImdbMetadataResult>()
    private val plotTranslationCache = ConcurrentHashMap<String, String>()
    private val smartSearchCache = ConcurrentHashMap<String, List<ImdbSuggestionCandidate>>()
    private val personProfileCache = ConcurrentHashMap<String, PersonProfileMeta>()
    private val NO_MATCH = ImdbMetadataResult(ttId = "")

    private val YEAR_REGEX = Regex("\\b(19[5-9]\\d|20[0-3]\\d)\\b")
    private val BRACKET_TAG_REGEX = Regex("\\[[^\\]]*\\]|\\([^)]*(4k|uhd|fhd|hd|1080p|720p|web|bluray|sub|dub|ar|en|tr|cam|ts|hevc|x265|x264)[^)]*\\)", RegexOption.IGNORE_CASE)
    private val PREFIX_PIPE_REGEX = Regex("^(?:[A-Za-z]{2,4}\\s*[-:|]\\s*|\\|[^|]+\\|\\s*)+")
    private val QUALITY_TOKENS_REGEX = Regex("\\b(?:4k|8k|uhd|fhd|hd|sd|1080p|720p|2160p|web[- ]?dl|webrip|bluray|bdrip|dvdrip|hdrip|camrip|h264|h265|x264|x265|hevc|multi|dual|subbed|dubbed|مترجم|مدبلج|اون لاين|جودة عالية)\\b", RegexOption.IGNORE_CASE)
    private val SEASON_EP_REGEX = Regex("\\b(?:s\\d{1,2}(?:e\\d{1,2})?|season\\s*\\d+|ep\\s*\\d+)\\b", RegexOption.IGNORE_CASE)
    private val JSON_LD_REGEX = Regex("""<script[^>]+type=["']application/ld\+json["'][^>]*>(.*?)</script>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val META_DESC_REGEX = Regex("""<meta[^>]+(?:property=["']og:description["']|name=["']description["'])[^>]+content=["']([^"']+)["']""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

    fun extractYearHint(rawTitle: String): Int? {
        val m = YEAR_REGEX.findAll(rawTitle).lastOrNull() ?: return null
        return m.value.toIntOrNull()
    }

    fun cleanMediaQueryTitle(rawTitle: String): String {
        var s = rawTitle.trim()
        if (s.isEmpty()) return ""
        s = PREFIX_PIPE_REGEX.replace(s, " ")
        s = BRACKET_TAG_REGEX.replace(s, " ")
        s = SEASON_EP_REGEX.replace(s, " ")
        s = QUALITY_TOKENS_REGEX.replace(s, " ")
        s = s.replace(Regex("\\(\\s*(19[5-9]\\d|20[0-3]\\d)\\s*\\)"), " ")
        s = s.replace(Regex("[|_•·]+"), " ")
        s = s.replace(Regex("\\s{2,}"), " ").trim().trim('-', ':', '/', '\\')
        return s
    }

    suspend fun searchSmartCinemaTitles(
        query: String,
        targetType: MediaType? = null,
    ): List<ImdbSuggestionCandidate> = withContext(Dispatchers.IO) {
        val clean = cleanMediaQueryTitle(query).ifBlank { query.trim() }
        if (clean.length < 2) return@withContext emptyList()
        val cacheKey = "${targetType?.name ?: "ALL"}_${clean.lowercase(Locale.ROOT)}"
        smartSearchCache[cacheKey]?.let { return@withContext it }

        val resolved = withTimeoutOrNull(2_300L) {
            coroutineScope {
                val queriesToTry = LinkedHashSet<String>()
                queriesToTry += clean
                val hasAr = containsArabic(clean)
                val dictGuess = if (hasAr) {
                    LocalMetadataTranslator.translateBilingualName(clean, targetArabic = false)
                        .substringBefore(" (")
                        .trim()
                        .takeIf { it.isNotBlank() && !containsArabic(it) }
                } else null
                if (dictGuess != null) {
                    queriesToTry += dictGuess
                }

                // Launch Wikipedia Arabic->English lookup in parallel with initial IMDb suggestion lookups
                val wikiDeferred = if (hasAr) {
                    async { resolveArabicCinemaTermViaWikipedia(clean) }
                } else null

                val initialResults = queriesToTry.map { q ->
                    async { searchImdbSuggestionList(q, targetYear = null, isSeries = targetType == MediaType.SERIES, useFast = true) }
                }.awaitAll()

                val wikiEn = wikiDeferred?.await()?.takeIf { it.isNotBlank() && it !in queriesToTry }
                val allBundles = if (wikiEn != null && initialResults.sumOf { it.titles.size } < 8) {
                    initialResults + searchImdbSuggestionList(wikiEn, targetYear = null, isSeries = targetType == MediaType.SERIES, useFast = true)
                } else {
                    initialResults
                }

                val collected = LinkedHashMap<String, ImdbSuggestionCandidate>()
                var matchedPersonId: String? = null
                for (parsed in allBundles) {
                    for (cand in parsed.titles) {
                        if (targetType == MediaType.MOVIE && cand.qid.contains("series", ignoreCase = true)) continue
                        if (targetType == MediaType.SERIES && (cand.qid.equals("movie", ignoreCase = true) || cand.qid.equals("feature", ignoreCase = true))) continue
                        collected.putIfAbsent(cand.title.lowercase(Locale.ROOT), cand)
                    }
                    if (matchedPersonId == null && parsed.personId != null) {
                        matchedPersonId = parsed.personId
                    }
                }

                if (matchedPersonId != null && collected.size < 8) {
                    val filmography = withTimeoutOrNull(1_400L) {
                        fetchWikidataPersonWorks(matchedPersonId, targetType)
                    }.orEmpty()
                    for (work in filmography) {
                        collected.putIfAbsent(work.title.lowercase(Locale.ROOT), work)
                    }
                }
                collected.values.take(18)
            }
        }

        if (resolved != null) {
            smartSearchCache[cacheKey] = resolved
            resolved
        } else {
            emptyList()
        }
    }

    private data class ImdbSuggestionBundle(
        val titles: List<ImdbSuggestionCandidate> = emptyList(),
        val personId: String? = null,
    )

    private fun resolveArabicCinemaTermViaWikipedia(arabicQuery: String): String? {
        return runCatching {
            val encoded = URLEncoder.encode(arabicQuery, "UTF-8")
            val searchUrl = "https://ar.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encoded&srlimit=1&format=json"
            val searchBody = executeGet(searchUrl, arabicHeaders = true, useFast = true) ?: return@runCatching null
            val root = json.parseToJsonElement(searchBody).jsonObject
            val searchArr = (root["query"] as? JsonObject)?.get("search") as? JsonArray ?: return@runCatching null
            val pageTitle = (searchArr.firstOrNull() as? JsonObject)?.str("title").orEmpty()
            if (pageTitle.isBlank()) return@runCatching null

            val titleEnc = URLEncoder.encode(pageTitle, "UTF-8")
            val langUrl = "https://ar.wikipedia.org/w/api.php?action=query&titles=$titleEnc&prop=langlinks&lllang=en&redirects=1&format=json"
            val langBody = executeGet(langUrl, arabicHeaders = true, useFast = true) ?: return@runCatching null
            val pages = ((json.parseToJsonElement(langBody).jsonObject["query"] as? JsonObject)
                ?.get("pages") as? JsonObject) ?: return@runCatching null
            for ((_, pageEl) in pages) {
                val llArr = (pageEl as? JsonObject)?.get("langlinks") as? JsonArray ?: continue
                val enTitle = (llArr.firstOrNull() as? JsonObject)?.str("*").orEmpty()
                    .ifBlank { (llArr.firstOrNull() as? JsonObject)?.str("title").orEmpty() }
                    .replace(Regex("\\s*\\([^)]*\\)$"), "")
                    .trim()
                if (enTitle.isNotBlank()) return@runCatching enTitle
            }
            null
        }.getOrNull()
    }

    private fun fetchWikidataPersonWorks(
        nmId: String,
        targetType: MediaType?,
    ): List<ImdbSuggestionCandidate> {
        if (!nmId.startsWith("nm")) return emptyList()
        return runCatching {
            val sparql = """
                SELECT DISTINCT ?titleEn ?imdbId ?date WHERE {
                  ?person wdt:P345 "$nmId" .
                  { ?work wdt:P161 ?person } UNION { ?work wdt:P57 ?person }
                  ?work wdt:P345 ?imdbId .
                  OPTIONAL { ?work rdfs:label ?titleEn FILTER(LANG(?titleEn)="en") }
                  OPTIONAL { ?work wdt:P577 ?date }
                } LIMIT 25
            """.trimIndent()
            val encoded = URLEncoder.encode(sparql, "UTF-8")
            val req = Request.Builder()
                .url("https://query.wikidata.org/sparql?format=json&query=$encoded")
                .header("Accept", "application/sparql-results+json")
                .header("User-Agent", "Plexo-Android/1.4 (IPTV Metadata Client)")
                .get()
                .build()
            val body = fastSearchClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
            }
            if (body.isBlank()) return@runCatching emptyList()
            val bindings = ((json.parseToJsonElement(body).jsonObject["results"] as? JsonObject)
                ?.get("bindings") as? JsonArray) ?: return@runCatching emptyList()
            val out = ArrayList<ImdbSuggestionCandidate>(bindings.size)
            for (el in bindings) {
                val obj = el as? JsonObject ?: continue
                val tt = obj.sparqlValue("imdbId")
                val title = obj.sparqlValue("titleEn")
                if (!tt.startsWith("tt") || title.isBlank()) continue
                val yr = YEAR_REGEX.find(obj.sparqlValue("date"))?.value?.toIntOrNull() ?: 0
                out += ImdbSuggestionCandidate(
                    ttId = tt,
                    title = title,
                    year = yr,
                    qid = if (targetType == MediaType.SERIES) "tvSeries" else "movie",
                    actors = emptyList(),
                    posterUrl = "",
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    suspend fun fetchPersonProfileMeta(
        personName: String,
        preferArabic: Boolean,
    ): PersonProfileMeta = withContext(Dispatchers.IO) {
        val cleanName = personName.trim()
        if (cleanName.length < 2) return@withContext PersonProfileMeta()
        val cacheKey = "${cleanName.lowercase(Locale.ROOT)}_${if (preferArabic) "ar" else "en"}"
        personProfileCache[cacheKey]?.let { return@withContext it }

        val result = withTimeoutOrNull(7500L) {
            coroutineScope {
                val queryIsArabic = containsArabic(cleanName)
                val wikiPrimaryLang = if (queryIsArabic || preferArabic) "ar" else "en"
                val wikiFallbackLang = if (wikiPrimaryLang == "ar") "en" else "ar"

                val imdbDeferred = async { fetchImdbPersonSuggestion(cleanName) }
                val wikiDeferred = async {
                    val primary = fetchWikipediaPersonSummary(cleanName, wikiPrimaryLang)
                    if (primary.photoUrl.isNotBlank() && primary.bio.isNotBlank()) primary
                    else {
                        val fallback = fetchWikipediaPersonSummary(cleanName, wikiFallbackLang)
                        primary.copy(
                            photoUrl = primary.photoUrl.ifBlank { fallback.photoUrl },
                            bio = primary.bio.ifBlank { fallback.bio },
                            englishTitle = primary.englishTitle.ifBlank { fallback.englishTitle },
                        )
                    }
                }

                var imdbMeta = imdbDeferred.await()
                val wikiMeta = wikiDeferred.await()

                // If Arabic query missed IMDb, retry IMDb with English Wikipedia title
                if (imdbMeta.photoUrl.isBlank() && imdbMeta.imdbId.isBlank() && wikiMeta.englishTitle.isNotBlank()) {
                    imdbMeta = fetchImdbPersonSuggestion(wikiMeta.englishTitle)
                }

                val resolvedImdbId = imdbMeta.imdbId
                val knownTitles = if (resolvedImdbId.startsWith("nm")) {
                    fetchWikidataPersonWorkTitles(resolvedImdbId)
                } else {
                    emptySet()
                }

                val resolvedPhoto = imdbMeta.photoUrl.ifBlank { wikiMeta.photoUrl }
                val resolvedBio = wikiMeta.bio.trim().let {
                    if (it.length > 300) it.take(297).trimEnd() + "..." else it
                }

                PersonProfileMeta(
                    photoUrl = resolvedPhoto,
                    bio = resolvedBio,
                    imdbId = resolvedImdbId,
                    knownWorkTitles = knownTitles,
                )
            }
        } ?: PersonProfileMeta()

        if (result.photoUrl.isNotBlank() || result.bio.isNotBlank() || result.knownWorkTitles.isNotEmpty()) {
            personProfileCache[cacheKey] = result
        }
        result
    }

    private data class ImdbPersonHit(
        val imdbId: String = "",
        val photoUrl: String = "",
    )

    private fun fetchImdbPersonSuggestion(query: String): ImdbPersonHit {
        return runCatching {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://v3.sg.media-imdb.com/suggestion/x/$encoded.json"
            val body = executeGet(url, arabicHeaders = false, useFast = false) ?: return@runCatching ImdbPersonHit()
            val root = json.parseToJsonElement(body).jsonObject
            val arr = root["d"] as? JsonArray ?: return@runCatching ImdbPersonHit()
            val qLower = query.trim().lowercase(Locale.ROOT)
            var bestHit: ImdbPersonHit? = null
            var bestScore = -1
            for (el in arr) {
                val obj = el as? JsonObject ?: continue
                val id = obj.str("id")
                if (!id.startsWith("nm")) continue
                val name = obj.str("l").lowercase(Locale.ROOT)
                val imgObj = obj["i"] as? JsonObject
                val rawImg = imgObj?.str("imageUrl").orEmpty()
                val score = when {
                    name == qLower -> 100
                    name.startsWith(qLower) -> 80
                    name.contains(qLower) -> 60
                    else -> 20
                } + (if (rawImg.startsWith("http")) 15 else 0)
                if (score > bestScore) {
                    bestScore = score
                    bestHit = ImdbPersonHit(
                        imdbId = id,
                        photoUrl = upgradeImdbPortraitUrl(rawImg),
                    )
                }
            }
            bestHit ?: ImdbPersonHit()
        }.getOrDefault(ImdbPersonHit())
    }

    private fun upgradeImdbPortraitUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("http")) return ""
        return if (trimmed.contains("._V1_")) {
            trimmed.substringBefore("._V1_") + "._V1_QL80_UX500_.jpg"
        } else {
            trimmed
        }
    }

    private data class WikiPersonSummary(
        val photoUrl: String = "",
        val bio: String = "",
        val englishTitle: String = "",
    )

    private fun fetchWikipediaPersonSummary(name: String, lang: String): WikiPersonSummary {
        return runCatching {
            val encoded = URLEncoder.encode(name.trim(), "UTF-8")
            val searchUrl = "https://$lang.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encoded&srlimit=1&format=json"
            val searchBody = executeGet(searchUrl, arabicHeaders = (lang == "ar"), useFast = false)
                ?: return@runCatching WikiPersonSummary()
            val searchRoot = json.parseToJsonElement(searchBody).jsonObject
            val searchArr = (searchRoot["query"] as? JsonObject)?.get("search") as? JsonArray
                ?: return@runCatching WikiPersonSummary()
            val pageTitle = (searchArr.firstOrNull() as? JsonObject)?.str("title").orEmpty()
            if (pageTitle.isBlank()) return@runCatching WikiPersonSummary()

            val slug = URLEncoder.encode(pageTitle.replace(' ', '_'), "UTF-8").replace("+", "%20")
            val summaryUrl = "https://$lang.wikipedia.org/api/rest_v1/page/summary/$slug"
            val summaryBody = executeGet(summaryUrl, arabicHeaders = (lang == "ar"), useFast = false)
                ?: return@runCatching WikiPersonSummary()
            val summaryRoot = json.parseToJsonElement(summaryBody).jsonObject
            val thumb = (summaryRoot["thumbnail"] as? JsonObject)?.str("source").orEmpty()
                .ifBlank { (summaryRoot["originalimage"] as? JsonObject)?.str("source").orEmpty() }
            val extract = summaryRoot.str("extract")

            var englishTitle = if (lang == "en") pageTitle.replace(Regex("\\s*\\([^)]*\\)$"), "").trim() else ""
            if (lang == "ar") {
                val titleEnc = URLEncoder.encode(pageTitle, "UTF-8")
                val langUrl = "https://ar.wikipedia.org/w/api.php?action=query&titles=$titleEnc&prop=langlinks&lllang=en&redirects=1&format=json"
                val langBody = executeGet(langUrl, arabicHeaders = true, useFast = true)
                if (!langBody.isNullOrBlank()) {
                    val pages = ((json.parseToJsonElement(langBody).jsonObject["query"] as? JsonObject)
                        ?.get("pages") as? JsonObject)
                    pages?.values?.forEach { pageEl ->
                        val llArr = (pageEl as? JsonObject)?.get("langlinks") as? JsonArray ?: return@forEach
                        val en = (llArr.firstOrNull() as? JsonObject)?.str("*").orEmpty()
                            .ifBlank { (llArr.firstOrNull() as? JsonObject)?.str("title").orEmpty() }
                            .replace(Regex("\\s*\\([^)]*\\)$"), "")
                            .trim()
                        if (en.isNotBlank()) englishTitle = en
                    }
                }
            }

            WikiPersonSummary(
                photoUrl = if (thumb.startsWith("http")) thumb else "",
                bio = extract,
                englishTitle = englishTitle,
            )
        }.getOrDefault(WikiPersonSummary())
    }

    private fun fetchWikidataPersonWorkTitles(nmId: String): Set<String> {
        if (!nmId.startsWith("nm")) return emptySet()
        return runCatching {
            val sparql = """
                SELECT DISTINCT ?titleEn ?titleAr WHERE {
                  ?person wdt:P345 "$nmId" .
                  { ?work wdt:P161 ?person } UNION { ?work wdt:P57 ?person }
                  OPTIONAL { ?work rdfs:label ?titleEn FILTER(LANG(?titleEn)="en") }
                  OPTIONAL { ?work rdfs:label ?titleAr FILTER(LANG(?titleAr)="ar") }
                } LIMIT 90
            """.trimIndent()
            val encoded = URLEncoder.encode(sparql, "UTF-8")
            val req = Request.Builder()
                .url("https://query.wikidata.org/sparql?format=json&query=$encoded")
                .header("Accept", "application/sparql-results+json")
                .header("User-Agent", "Plexo-Android/1.4 (IPTV Metadata Client)")
                .get()
                .build()
            val body = client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
            }
            if (body.isBlank()) return@runCatching emptySet()
            val bindings = ((json.parseToJsonElement(body).jsonObject["results"] as? JsonObject)
                ?.get("bindings") as? JsonArray) ?: return@runCatching emptySet()
            val titles = LinkedHashSet<String>(bindings.size * 2)
            for (el in bindings) {
                val obj = el as? JsonObject ?: continue
                val en = obj.sparqlValue("titleEn").trim()
                val ar = obj.sparqlValue("titleAr").trim()
                if (en.length >= 2) titles.add(en)
                if (ar.length >= 2) titles.add(ar)
            }
            titles
        }.getOrDefault(emptySet())
    }

    suspend fun fetchArabicMetadata(item: MediaItem): ImdbMetadataResult? = withContext(Dispatchers.IO) {
        if (item.type == MediaType.LIVE) return@withContext null
        val rawTitle = item.originalTitle.ifBlank { item.title }
        val cleanTitle = cleanMediaQueryTitle(rawTitle).ifBlank { item.title.trim() }
        if (cleanTitle.length < 2) return@withContext null
        val yearHint = item.year.takeIf { it in 1950..2035 } ?: extractYearHint(rawTitle)
        val cacheKey = "${item.type.name}_${cleanTitle.lowercase(Locale.ROOT)}_${yearHint ?: 0}"
        cache[cacheKey]?.let { cached ->
            return@withContext if (cached.ttId.isBlank()) null else cached
        }

        val resolved = runCatching {
            val candidate = searchImdbSuggestion(
                query = cleanTitle,
                targetYear = yearHint,
                isSeries = item.type == MediaType.SERIES,
            ) ?: run {
                // Retry without trailing year or localized suffixes if Arabic didn't hit
                val fallbackClean = LocalMetadataTranslator.translateBilingualName(cleanTitle, targetArabic = false)
                    .substringBefore(" (")
                    .trim()
                if (fallbackClean.isNotBlank() && !fallbackClean.equals(cleanTitle, ignoreCase = true)) {
                    searchImdbSuggestion(fallbackClean, yearHint, item.type == MediaType.SERIES)
                } else null
            } ?: return@runCatching null

            val titleParsed = fetchImdbTitlePage(candidate.ttId)
            val wikiInfo = fetchWikidataArabicInfo(candidate.ttId)

            val resolvedActors = (titleParsed?.actors?.takeIf { it.isNotEmpty() } ?: candidate.actors)
                .ifEmpty { item.cast }
            val resolvedDirector = titleParsed?.director?.takeIf { it.isNotBlank() } ?: item.director
            val resolvedGenres = titleParsed?.genres?.takeIf { it.isNotEmpty() } ?: item.genres
            val resolvedRating = titleParsed?.rating?.takeIf { it > 0.0 } ?: item.rating
            val resolvedYear = titleParsed?.year?.takeIf { it > 1900 }
                ?: candidate.year.takeIf { it > 1900 }
                ?: item.year
            val rawServerRealOverview = item.overview.trim()
                .takeUnless { LocalMetadataTranslator.isSyntheticOverview(it, item.categoryName) }
                .orEmpty()
            val resolvedEnOverview = titleParsed?.description?.trim()
                ?.takeIf { it.isNotBlank() && !LocalMetadataTranslator.isSyntheticOverview(it, item.categoryName) }
                ?: rawServerRealOverview
            val resolvedPoster = titleParsed?.imageUrl?.takeIf { it.startsWith("http") }
                ?: candidate.posterUrl.takeIf { it.startsWith("http") }
                ?: item.backdropUrl

            val titleAr = wikiInfo?.titleAr?.takeIf { it.isNotBlank() }
                ?: titleParsed?.alternateName?.takeIf { containsArabic(it) }
                ?: ""

            val arabicOverview = composeArabicOverview(
                item = item,
                titleAr = titleAr,
                wikiSummaryAr = wikiInfo?.summaryAr.orEmpty(),
                wikiDescAr = wikiInfo?.descAr.orEmpty(),
                imdbDesc = resolvedEnOverview,
                genres = resolvedGenres,
                cast = resolvedActors,
                director = resolvedDirector,
                rating = resolvedRating,
                year = resolvedYear,
            )

            ImdbMetadataResult(
                ttId = candidate.ttId,
                titleAr = titleAr,
                overviewEn = resolvedEnOverview,
                overviewAr = arabicOverview,
                genres = resolvedGenres,
                cast = resolvedActors,
                director = resolvedDirector,
                rating = resolvedRating,
                year = resolvedYear,
                backdropUrl = resolvedPoster,
            )
        }.getOrNull()

        if (resolved == null) {
            cache[cacheKey] = NO_MATCH
            null
        } else {
            cache[cacheKey] = resolved
            resolved
        }
    }

    private fun searchImdbSuggestion(
        query: String,
        targetYear: Int?,
        isSeries: Boolean,
    ): ImdbSuggestionCandidate? {
        val normalized = query.trim().replace(Regex("\\s+"), "_")
        if (normalized.isEmpty()) return null
        val firstCh = normalized.first().lowercaseChar().let { ch ->
            if (ch in 'a'..'z' || ch in '0'..'9') ch.toString() else "x"
        }
        val encoded = URLEncoder.encode(normalized.lowercase(Locale.ROOT), "UTF-8").replace("+", "%20")
        val url = "https://v3.sg.media-imdb.com/suggestion/$firstCh/$encoded.json"
        val body = executeGet(url, arabicHeaders = true) ?: return null
        return parseImdbSuggestionJson(body, targetYear = targetYear, isSeries = isSeries)
    }

    private fun searchImdbSuggestionList(
        query: String,
        targetYear: Int?,
        isSeries: Boolean,
        useFast: Boolean = false,
    ): ImdbSuggestionBundle {
        val normalized = query.trim().replace(Regex("\\s+"), "_")
        if (normalized.isEmpty()) return ImdbSuggestionBundle()
        val firstCh = normalized.first().lowercaseChar().let { ch ->
            if (ch in 'a'..'z' || ch in '0'..'9') ch.toString() else "x"
        }
        val encoded = URLEncoder.encode(normalized.lowercase(Locale.ROOT), "UTF-8").replace("+", "%20")
        val url = "https://v3.sg.media-imdb.com/suggestion/$firstCh/$encoded.json"
        val body = executeGet(url, arabicHeaders = true, useFast = useFast) ?: return ImdbSuggestionBundle()
        return parseImdbSuggestionBundle(body, targetYear = targetYear, isSeries = isSeries)
    }

    fun parseImdbSuggestionJson(
        rawJson: String,
        targetYear: Int?,
        isSeries: Boolean,
    ): ImdbSuggestionCandidate? {
        return parseImdbSuggestionBundle(rawJson, targetYear, isSeries).titles.firstOrNull()
    }

    private fun parseImdbSuggestionBundle(
        rawJson: String,
        targetYear: Int?,
        isSeries: Boolean,
    ): ImdbSuggestionBundle {
        if (rawJson.isBlank()) return ImdbSuggestionBundle()
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val arr = root["d"] as? JsonArray ?: return ImdbSuggestionBundle()
            val candidates = ArrayList<Pair<ImdbSuggestionCandidate, Int>>(arr.size)
            var personId: String? = null
            for (i in 0 until arr.size) {
                val obj = arr[i] as? JsonObject ?: continue
                val id = obj.str("id")
                if (id.startsWith("nm") && personId == null) {
                    personId = id
                    val knownFor = obj.str("s")
                    val yearMatch = YEAR_REGEX.find(knownFor)
                    val titlePart = knownFor.substringAfter(',', "").substringBefore('(').trim()
                    if (titlePart.length >= 2) {
                        candidates.add(
                            ImdbSuggestionCandidate(
                                ttId = id,
                                title = titlePart,
                                year = yearMatch?.value?.toIntOrNull() ?: 0,
                                qid = "feature",
                                actors = listOf(obj.str("l")),
                                posterUrl = (obj["i"] as? JsonObject)?.str("imageUrl").orEmpty(),
                            ) to (70 - i)
                        )
                    }
                    continue
                }
                if (!id.startsWith("tt")) continue
                val title = obj.str("l")
                if (title.isBlank()) continue
                val qid = obj.str("qid").ifBlank { obj.str("q") }
                val year = obj.intOrZero("y")
                val actorsRaw = obj.str("s")
                val actors = actorsRaw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.take(6)
                val poster = (obj["i"] as? JsonObject)?.str("imageUrl").orEmpty()

                var score = 100 - (i * 5)
                val qLower = qid.lowercase(Locale.ROOT)
                val looksSeries = qLower.contains("series") || qLower.contains("tv")
                val looksMovie = qLower.contains("movie") || qLower.contains("feature")
                if (isSeries && looksSeries) score += 30
                if (!isSeries && looksMovie) score += 30
                if (targetYear != null && year > 1900) {
                    val diff = kotlin.math.abs(targetYear - year)
                    score += when {
                        diff == 0 -> 45
                        diff == 1 -> 20
                        diff <= 3 -> 5
                        else -> -25
                    }
                }
                candidates.add(
                    ImdbSuggestionCandidate(
                        ttId = id,
                        title = title,
                        year = year,
                        qid = qid,
                        actors = actors,
                        posterUrl = poster,
                    ) to score
                )
            }
            ImdbSuggestionBundle(
                titles = candidates.sortedByDescending { it.second }.map { it.first },
                personId = personId,
            )
        }.getOrDefault(ImdbSuggestionBundle())
    }

    private fun fetchImdbTitlePage(ttId: String): ImdbParsedTitle? {
        val html = executeGet("https://www.imdb.com/title/$ttId/", arabicHeaders = true) ?: return null
        return parseImdbTitleHtml(html)
    }

    fun parseImdbTitleHtml(html: String): ImdbParsedTitle? {
        if (html.isBlank()) return null
        val jsonLdMatch = JSON_LD_REGEX.find(html)?.groupValues?.getOrNull(1)
        val parsedFromLd = jsonLdMatch?.let { ldRaw ->
            runCatching {
                val obj = json.parseToJsonElement(ldRaw.trim()).jsonObject
                val name = unescapeHtml(obj.str("name"))
                val altName = unescapeHtml(obj.str("alternateName"))
                val desc = unescapeHtml(obj.str("description"))
                val genres = when (val gEl = obj["genre"]) {
                    is JsonArray -> gEl.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim() }.filter { it.isNotEmpty() }
                    is JsonPrimitive -> gEl.contentOrNull?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
                    else -> emptyList()
                }
                val actors = extractPersonNames(obj["actor"]).take(8)
                val director = extractPersonNames(obj["director"]).firstOrNull().orEmpty()
                val rating = (obj["aggregateRating"] as? JsonObject)
                    ?.str("ratingValue")
                    ?.toDoubleOrNull()
                    ?: 0.0
                val datePub = obj.str("datePublished")
                val year = YEAR_REGEX.find(datePub)?.value?.toIntOrNull() ?: 0
                val imageUrl = obj.str("image")
                ImdbParsedTitle(
                    title = name,
                    alternateName = altName,
                    description = desc,
                    genres = genres,
                    actors = actors,
                    director = director,
                    rating = rating,
                    year = year,
                    imageUrl = imageUrl,
                )
            }.getOrNull()
        }

        if (parsedFromLd != null && parsedFromLd.description.isNotBlank()) {
            return parsedFromLd
        }

        val metaDesc = META_DESC_REGEX.find(html)?.groupValues?.getOrNull(1)?.let(::unescapeHtml).orEmpty()
        return parsedFromLd?.copy(description = parsedFromLd.description.ifBlank { metaDesc })
            ?: if (metaDesc.isNotBlank()) {
                ImdbParsedTitle(
                    title = "",
                    alternateName = "",
                    description = metaDesc,
                    genres = emptyList(),
                    actors = emptyList(),
                    director = "",
                    rating = 0.0,
                    year = 0,
                    imageUrl = "",
                )
            } else null
    }

    private data class WikidataArabicInfo(
        val titleAr: String = "",
        val descAr: String = "",
        val summaryAr: String = "",
    )

    private fun fetchWikidataArabicInfo(ttId: String): WikidataArabicInfo? {
        return runCatching {
            val sparql = """
                SELECT ?arLabel ?arDesc ?arWiki WHERE {
                  ?item wdt:P345 "$ttId" .
                  OPTIONAL { ?item rdfs:label ?arLabel FILTER(LANG(?arLabel)="ar") }
                  OPTIONAL { ?item schema:description ?arDesc FILTER(LANG(?arDesc)="ar") }
                  OPTIONAL { ?s schema:about ?item ; schema:isPartOf <https://ar.wikipedia.org/> ; schema:name ?arWiki }
                } LIMIT 1
            """.trimIndent()
            val encodedQuery = URLEncoder.encode(sparql, "UTF-8")
            val sparqlUrl = "https://query.wikidata.org/sparql?format=json&query=$encodedQuery"
            val req = Request.Builder()
                .url(sparqlUrl)
                .header("Accept", "application/sparql-results+json")
                .header("User-Agent", "Plexo-Android/1.4 (IPTV Metadata Client)")
                .get()
                .build()
            val sparqlBody = client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
            }
            if (sparqlBody.isBlank()) return@runCatching null

            val root = json.parseToJsonElement(sparqlBody).jsonObject
            val binding = (root["results"] as? JsonObject)
                ?.let { it["bindings"] as? JsonArray }
                ?.firstOrNull() as? JsonObject
                ?: return@runCatching null

            val arLabel = binding.sparqlValue("arLabel")
            val arDesc = binding.sparqlValue("arDesc")
            val arWikiTitle = binding.sparqlValue("arWiki")

            var arSummary = ""
            if (arWikiTitle.isNotBlank()) {
                val slug = URLEncoder.encode(arWikiTitle.replace(' ', '_'), "UTF-8").replace("+", "%20")
                val wikiUrl = "https://ar.wikipedia.org/api/rest_v1/page/summary/$slug"
                val wikiBody = executeGet(wikiUrl, arabicHeaders = true)
                if (!wikiBody.isNullOrBlank()) {
                    val wikiObj = json.parseToJsonElement(wikiBody).jsonObject
                    arSummary = wikiObj.str("extract").trim()
                }
            }

            if (arLabel.isBlank() && arDesc.isBlank() && arSummary.isBlank()) {
                null
            } else {
                WikidataArabicInfo(
                    titleAr = arLabel,
                    descAr = arDesc,
                    summaryAr = arSummary,
                )
            }
        }.getOrNull()
    }

    suspend fun translatePlotToArabic(englishPlot: String): String = withContext(Dispatchers.IO) {
        translatePlotToArabicBlocking(englishPlot)
    }

    internal fun translatePlotToArabicBlocking(englishPlot: String): String {
        val clean = englishPlot.trim()
        if (clean.length < 8) return ""
        if (containsArabic(clean)) return clean
        plotTranslationCache[clean]?.let { return it }
        val snippet = if (clean.length > 700) clean.take(697).trimEnd() + "..." else clean
        val translated = runCatching {
            val encoded = URLEncoder.encode(snippet, "UTF-8")
            val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=ar&dt=t&q=$encoded"
            val body = executeGet(url, arabicHeaders = true).orEmpty()
            if (body.isBlank()) return@runCatching ""
            val root = json.parseToJsonElement(body) as? JsonArray ?: return@runCatching ""
            val segments = root.getOrNull(0) as? JsonArray ?: return@runCatching ""
            buildString {
                for (seg in segments) {
                    val segArr = seg as? JsonArray ?: continue
                    val piece = (segArr.getOrNull(0) as? JsonPrimitive)?.contentOrNull.orEmpty()
                    append(piece)
                }
            }.trim()
        }.getOrNull().orEmpty()
        if (translated.isNotBlank() && containsArabic(translated)) {
            plotTranslationCache[clean] = translated
            return translated
        }
        return ""
    }

    private fun composeArabicOverview(
        item: MediaItem,
        titleAr: String,
        wikiSummaryAr: String,
        wikiDescAr: String,
        imdbDesc: String,
        genres: List<String>,
        cast: List<String>,
        director: String,
        rating: Double,
        year: Int,
    ): String {
        val sb = StringBuilder()
        val realImdbDesc = imdbDesc.trim().takeUnless {
            LocalMetadataTranslator.isSyntheticOverview(it, item.categoryName)
        }.orEmpty()
        val translatedImdbPlot = if (wikiSummaryAr.isBlank() && realImdbDesc.isNotBlank() && !containsArabic(realImdbDesc)) {
            translatePlotToArabicBlocking(realImdbDesc)
        } else ""

        if (wikiSummaryAr.isNotBlank()) {
            val cleaned = wikiSummaryAr.trim().let { if (it.length > 420) it.take(417).trimEnd() + "..." else it }
            sb.append(cleaned)
        } else if (containsArabic(realImdbDesc)) {
            sb.append(realImdbDesc)
        } else if (translatedImdbPlot.isNotBlank()) {
            sb.append(translatedImdbPlot)
        } else if (realImdbDesc.isNotBlank()) {
            sb.append(realImdbDesc)
        } else {
            val typeWord = if (item.type == MediaType.SERIES) "مسلسل" else "فيلم"
            val displayName = if (titleAr.isNotBlank()) "$titleAr (${item.title})" else item.title
            val arGenres = LocalMetadataTranslator.translateGenres(genres, targetArabic = true)
                .take(3)
                .joinToString(" و")
                .ifBlank { LocalMetadataTranslator.translateLabel(item.categoryName, true) }
            sb.append("$typeWord $displayName")
            if (wikiDescAr.isNotBlank()) {
                sb.append(" — ").append(wikiDescAr.trim())
            }
            if (arGenres.isNotBlank()) {
                sb.append(" • التصنيف: $arGenres")
            }
            if (year > 1900) {
                sb.append(" • إنتاج $year")
            }
        }

        val extras = mutableListOf<String>()
        if (rating > 0.0) {
            extras += "تقييم IMDb: ★ ${String.format(Locale.US, "%.1f", rating)}"
        }
        if (director.isNotBlank()) {
            val arDir = LocalMetadataTranslator.translateBilingualName(director, targetArabic = true).substringBefore(" (")
            extras += "إخراج: $arDir"
        }
        if (cast.isNotEmpty()) {
            val arStars = cast.take(3).joinToString("، ") {
                LocalMetadataTranslator.translateBilingualName(it, targetArabic = true).substringBefore(" (")
            }
            extras += "بطولة: $arStars"
        }
        if (extras.isNotEmpty()) {
            if (sb.isNotEmpty()) sb.append("\n")
            sb.append(extras.joinToString(" • "))
        }
        return sb.toString().trim()
    }

    private fun executeGet(url: String, arabicHeaders: Boolean, useFast: Boolean = false): String? {
        return runCatching {
            val builder = Request.Builder()
                .url(url)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36",
                )
            if (arabicHeaders) {
                builder.header("Accept-Language", "ar-SA,ar;q=0.95,en;q=0.5")
            }
            val activeClient = if (useFast) fastSearchClient else client
            activeClient.newCall(builder.get().build()).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        }.getOrNull()
    }

    private fun extractPersonNames(el: JsonElement?): List<String> {
        return when (el) {
            is JsonArray -> el.mapNotNull { entry ->
                (entry as? JsonObject)?.str("name")?.trim()?.takeIf { it.isNotEmpty() }
            }
            is JsonObject -> listOfNotNull(el.str("name").trim().takeIf { it.isNotEmpty() })
            else -> emptyList()
        }
    }

    private fun JsonObject.str(key: String): String =
        (this[key] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()

    private fun JsonObject.intOrZero(key: String): Int =
        (this[key] as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: 0

    private fun JsonObject.sparqlValue(key: String): String =
        (this[key] as? JsonObject)?.str("value").orEmpty()

    private fun containsArabic(text: String): Boolean =
        text.any { ch -> ch in '\u0600'..'\u06FF' }

    private fun unescapeHtml(raw: String): String = raw
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&#x27;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .trim()

    fun trimCaches(aggressive: Boolean) {
        if (aggressive) {
            cache.clear()
            plotTranslationCache.clear()
            smartSearchCache.clear()
            personProfileCache.clear()
        } else {
            if (cache.size > 120) cache.clear()
            if (plotTranslationCache.size > 120) plotTranslationCache.clear()
            if (smartSearchCache.size > 60) smartSearchCache.clear()
            if (personProfileCache.size > 100) personProfileCache.clear()
        }
    }
}
