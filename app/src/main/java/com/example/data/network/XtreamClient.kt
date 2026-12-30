package com.example.data.network

import android.util.Base64
import android.util.JsonReader
import android.util.JsonToken
import com.example.data.local.EpisodeEntity
import com.example.data.local.MediaItemEntity
import com.example.model.EpgProgram
import com.example.model.MediaType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class XtreamCatalogResult(
    val serverTitle: String,
    val mediaItems: List<MediaItemEntity>,
    val episodes: List<EpisodeEntity>,
    val expDateMs: Long = 0L,
    val accountStatus: String = "Active",
    val totalSyncedCount: Int = mediaItems.size,
    val resolvedBaseUrl: String = "",
)

data class XtreamVodRichDetails(
    val overview: String,
    val cast: List<String>,
    val director: String,
    val genres: List<String>,
    val year: Int,
    val rating: Double,
    val durationMinutes: Int,
    val backdropUrl: String,
    val trailerUrl: String = "",
)

data class XtreamSeriesRichResult(
    val details: XtreamVodRichDetails?,
    val episodes: List<EpisodeEntity>,
)

class XtreamClient {
    companion object {
        private val relaxedJson = Json { ignoreUnknownKeys = true }
        private const val IPTV_USER_AGENT = "IPTVSmartersPlayer"
        const val ACTIVATION_CODE_SERVER = "http://amlive.cc:80"

        private val CATEGORY_KEYS = setOf("category_id", "category_name")
        private val LIVE_STREAM_KEYS = setOf(
            "stream_id", "name", "category_id", "stream_icon", "direct_source", "added",
        )
        private val VOD_STREAM_KEYS = setOf(
            "stream_id", "name", "category_id", "genre", "stream_icon", "container_extension",
            "rating", "rating_5based", "direct_source", "plot", "description",
            "cast", "actors", "stars", "director", "added",
        )
        private val SERIES_STREAM_KEYS = setOf(
            "series_id", "name", "category_id", "cover", "plot", "cast", "director",
            "genre", "releaseDate", "rating", "rating_5based", "last_modified", "added",
        )

        private val M3U_USER_AGENTS = listOf(
            "IPTVSmartersPlayer",
            "VLC/3.0.20 LibVLC/3.0.20",
            "TiviMate/4.7.0",
            "Dalvik/2.1.0 (Linux; U; Android 14)",
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
        )

        private val preferredUserAgentByHost = ConcurrentHashMap<String, String>()

        /**
         * Shared thread-safe CookieJar across Xtream API sync, M3U downloads, and ExoPlayer playback
         * so session, WAF, and load-balancer cookies survive redirects across subdomains.
         */
        val sharedCookieJar: okhttp3.CookieJar = object : okhttp3.CookieJar {
            private val lock = Any()
            private val store = ArrayList<okhttp3.Cookie>()

            override fun saveFromResponse(url: okhttp3.HttpUrl, cookies: List<okhttp3.Cookie>) {
                if (cookies.isEmpty()) return
                val now = System.currentTimeMillis()
                synchronized(lock) {
                    store.removeAll { existing ->
                        existing.expiresAt < now || cookies.any { incoming ->
                            existing.name == incoming.name &&
                                existing.domain == incoming.domain &&
                                existing.path == incoming.path
                        }
                    }
                    cookies.forEach { cookie ->
                        if (cookie.expiresAt >= now) {
                            store.add(cookie)
                        }
                    }
                    if (store.size > 256) {
                        val dropCount = store.size - 256
                        repeat(dropCount) { store.removeAt(0) }
                    }
                }
            }

            override fun loadForRequest(url: okhttp3.HttpUrl): List<okhttp3.Cookie> {
                val now = System.currentTimeMillis()
                synchronized(lock) {
                    store.removeAll { it.expiresAt < now }
                    return store.filter { it.matches(url) }
                }
            }
        }

        private fun hostKeyForUrl(rawUrl: String): String {
            val afterScheme = rawUrl.trim().substringAfter("://", "")
            if (afterScheme.isEmpty()) return ""
            return afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
                .lowercase(Locale.ROOT)
        }

        fun recordPreferredUserAgentForUrl(rawUrl: String, userAgent: String) {
            val key = hostKeyForUrl(rawUrl)
            val cleanUa = userAgent.trim()
            if (key.isNotEmpty() && cleanUa.isNotEmpty()) {
                preferredUserAgentByHost[key] = cleanUa
            }
        }

        fun getPreferredUserAgentForUrl(rawUrl: String): String? {
            val key = hostKeyForUrl(rawUrl)
            if (key.isEmpty()) return null
            return preferredUserAgentByHost[key]
        }

        fun normalizeM3uUrl(rawUrl: String): String {
            val cleaned = rawUrl
                .replace("\uFEFF", "")
                .replace("\u200E", "")
                .replace("\u200F", "")
                .replace("\u00A0", "")
                .replace("\r", "")
                .replace("\n", "")
                .trim()
                .trim('"', '\'', ' ')
            if (cleaned.isEmpty()) return ""
            return when {
                cleaned.startsWith("http://", ignoreCase = true) -> "http://" + cleaned.substring(7)
                cleaned.startsWith("https://", ignoreCase = true) -> "https://" + cleaned.substring(8)
                else -> "http://$cleaned"
            }
        }

        /**
         * Detects Xtream-style M3U links such as:
         * http://host:port/get.php?username=USER&password=PASS&type=m3u_plus&output=ts
         * and returns Triple(baseUrl, username, password).
         */
        fun parseXtreamFromM3uUrl(rawUrl: String): Triple<String, String, String>? {
            val normalized = normalizeM3uUrl(rawUrl)
            if (normalized.isEmpty()) return null
            val uri = try {
                java.net.URI(normalized)
            } catch (_: Exception) {
                return null
            }
            val host = uri.host ?: return null
            val scheme = (uri.scheme ?: "http").lowercase(Locale.ROOT)
            val portPart = if (uri.port > 0) ":${uri.port}" else ""
            val query = uri.rawQuery ?: return null
            val params = HashMap<String, String>()
            for (pair in query.split('&')) {
                val eqIdx = pair.indexOf('=')
                if (eqIdx <= 0) continue
                val key = try {
                    java.net.URLDecoder.decode(pair.substring(0, eqIdx), "UTF-8").lowercase(Locale.ROOT)
                } catch (_: Exception) {
                    pair.substring(0, eqIdx).lowercase(Locale.ROOT)
                }
                val value = try {
                    java.net.URLDecoder.decode(pair.substring(eqIdx + 1), "UTF-8")
                } catch (_: Exception) {
                    pair.substring(eqIdx + 1)
                }
                params[key] = value.trim()
            }
            val user = params["username"].orEmpty().ifBlank { params["user"].orEmpty() }
            val pass = params["password"].orEmpty().ifBlank { params["pass"].orEmpty() }
            if (user.isBlank() || pass.isBlank()) return null
            return Triple("$scheme://$host$portPart", user, pass)
        }

        private val HIDDEN_SERVERS = listOf(
            "http://amlive.cc:80",
            "http://tprohd.com:8080",
            "http://tprohd.net:8080",
            "http://tgdns4k.com:8080",
            "http://dksipi.com:80",
            "http://dlta4k.com:80",
            "http://dtamadeus.com:80",
            "http://4ksmart.me",
            "http://jokivip.com:80",
            "http://h9h.link:2082",
            "http://r9r.link:2082",
        )
    }

    private val sharedDispatcher = Dispatcher().apply {
        maxRequests = 48
        maxRequestsPerHost = 20
    }

    private val sharedConnectionPool = okhttp3.ConnectionPool(16, 4, TimeUnit.MINUTES)

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(sharedCookieJar)
        .dispatcher(sharedDispatcher)
        .connectionPool(sharedConnectionPool)
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val m3uHttpClient: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(sharedCookieJar)
        .dispatcher(sharedDispatcher)
        .connectionPool(sharedConnectionPool)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(85, TimeUnit.SECONDS)
        .callTimeout(180, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val probeClient: OkHttpClient = OkHttpClient.Builder()
        .dispatcher(Dispatcher().apply {
            maxRequests = 32
            maxRequestsPerHost = 12
        })
        .connectTimeout(2000, TimeUnit.MILLISECONDS)
        .readTimeout(2800, TimeUnit.MILLISECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val seriesInfoClient: OkHttpClient = OkHttpClient.Builder()
        .dispatcher(Dispatcher().apply {
            maxRequests = 16
            maxRequestsPerHost = 8
        })
        .connectionPool(sharedConnectionPool)
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(16, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    // Short-lived auth, VOD detail & series episodes caches avoid repeating redundant server calls
    private val recentAuthCache = ConcurrentHashMap<String, Pair<Long, JSONObject>>()
    private val recentAuthUserAgent = ConcurrentHashMap<String, String>()
    private val recentVodDetailsCache = ConcurrentHashMap<String, Pair<Long, XtreamVodRichDetails>>()
    private val recentSeriesResultCache = Collections.synchronizedMap(
        object : LinkedHashMap<String, Pair<Long, XtreamSeriesRichResult>>(24, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<Long, XtreamSeriesRichResult>>?): Boolean =
                size > 24
        }
    )

    fun getCachedSeriesResult(serverId: Long, seriesId: String, maxAgeMs: Long = 600_000L): XtreamSeriesRichResult? {
        val key = "$serverId:$seriesId"
        val entry = recentSeriesResultCache[key] ?: return null
        if (System.currentTimeMillis() - entry.first > maxAgeMs) {
            recentSeriesResultCache.remove(key)
            return null
        }
        return entry.second
    }

    private fun authCacheKey(baseUrl: String, username: String, password: String): String =
        "${normalizeBaseUrl(baseUrl)}|${username.trim()}|${password.trim()}"

    private fun normalizeBaseUrl(rawUrl: String): String {
        val trimmed = normalizeM3uUrl(rawUrl).trimEnd('/')
        if (trimmed.isEmpty()) return ""
        val parsedXtream = parseXtreamFromM3uUrl(trimmed)
        if (parsedXtream != null) return parsedXtream.first.trimEnd('/')
        val lower = trimmed.lowercase(Locale.ROOT)
        for (suffix in listOf("/get.php", "/player_api.php", "/panel_api.php", "/xmltv.php")) {
            val idx = lower.indexOf(suffix)
            if (idx > 0) return trimmed.substring(0, idx).trimEnd('/')
        }
        return trimmed
    }

    private fun encodeParam(value: String): String = URLEncoder.encode(value.trim(), "UTF-8")

    private fun encodePathSegment(value: String): String =
        URLEncoder.encode(value.trim(), "UTF-8").replace("+", "%20")

    private fun JSONObject.optCleanString(key: String, fallback: String = ""): String {
        if (!has(key) || isNull(key)) return fallback
        val raw = opt(key)?.toString()?.trim().orEmpty()
        if (raw.isEmpty() || raw.equals("null", ignoreCase = true)) return fallback
        return raw
    }

    private val dateTimeFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    }
    private val dateOnlyFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }

    private fun parseAddedTimestamp(rawValue: String?, fallbackId: String): Long {
        val clean = rawValue?.trim().orEmpty()
        if (clean.isNotEmpty() && clean != "null") {
            clean.toLongOrNull()?.let { num ->
                if (num > 1_000_000_000_000L) return num
                if (num > 0L) return num * 1000L
            }
            if (clean.indexOf('.') >= 0) {
                clean.toDoubleOrNull()?.toLong()?.let { num ->
                    if (num > 1_000_000_000_000L) return num
                    if (num > 0L) return num * 1000L
                }
            }
            if (clean.length >= 10 && clean[4] == '-' && clean[7] == '-') {
                val fmt = if (clean.length >= 19) dateTimeFormatter.get() else dateOnlyFormatter.get()
                try {
                    val parsed = fmt?.parse(clean)
                    if (parsed != null) return parsed.time
                } catch (_: Exception) {
                }
            }
        }
        return fallbackId.toLongOrNull() ?: 0L
    }

    suspend fun resolveHiddenServerUrl(
        username: String,
        password: String,
        isArabic: Boolean,
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanUser = username.trim()
        val cleanPass = password.trim()
        val firstSuccess = CompletableDeferred<Unit>()
        val candidates = Collections.synchronizedList(mutableListOf<Pair<String, Long>>())
        val supervisor = SupervisorJob(coroutineContext[Job])
        val probeScope = CoroutineScope(Dispatchers.IO + supervisor)

        val jobs = HIDDEN_SERVERS.map { rawUrl ->
            probeScope.launch {
                val normalized = normalizeBaseUrl(rawUrl)
                val latency = probeXtreamAccountLatency(normalized, cleanUser, cleanPass)
                if (latency != null) {
                    candidates.add(normalized to latency)
                    firstSuccess.complete(Unit)
                }
            }
        }

        val watcher = probeScope.launch {
            jobs.forEach { it.join() }
            if (!firstSuccess.isCompleted) {
                firstSuccess.cancel()
            }
        }

        try {
            firstSuccess.await()
            // Brief grace period to let even faster mirror nodes register before picking lowest latency
            delay(120L)
            val best = synchronized(candidates) {
                candidates.minByOrNull { it.second }?.first
            }
            supervisor.cancel()
            if (best != null) {
                Result.success(best)
            } else {
                Result.failure(
                    IllegalStateException(
                        if (isArabic) "تعذر تسجيل الدخول. تحقق من اسم المستخدم وكلمة المرور أو اتصال الإنترنت."
                        else "Sign in failed. Please check your username, password, or internet connection."
                    )
                )
            }
        } catch (_: Exception) {
            supervisor.cancel()
            watcher.cancel()
            val fallbackBest = synchronized(candidates) {
                candidates.minByOrNull { it.second }?.first
            }
            if (fallbackBest != null) {
                Result.success(fallbackBest)
            } else {
                Result.failure(
                    IllegalStateException(
                        if (isArabic) "تعذر تسجيل الدخول. تحقق من اسم المستخدم وكلمة المرور أو اتصال الإنترنت."
                        else "Sign in failed. Please check your username, password, or internet connection."
                    )
                )
            }
        }
    }

    suspend fun measureServerPingMs(
        rawServerUrl: String,
        username: String,
        password: String,
    ): Long? = withContext(Dispatchers.IO) {
        if (rawServerUrl.isBlank()) return@withContext null
        probeXtreamAccountLatency(normalizeBaseUrl(rawServerUrl), username.trim(), password.trim())
    }

    suspend fun resolveActivationCodeAccount(
        codeDigits: String,
        isArabic: Boolean,
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        val cleanCode = codeDigits.filter { it.isDigit() }
        val baseUrl = normalizeBaseUrl(ACTIVATION_CODE_SERVER)

        val directCandidates = listOf(
            cleanCode to cleanCode,
            "code_$cleanCode" to cleanCode,
            cleanCode to "",
        )
        val panelEndpoints = listOf(
            "$baseUrl/api.php?action=login&code=$cleanCode",
            "$baseUrl/panel_api.php?code=$cleanCode",
            "$baseUrl/player_api.php?code=$cleanCode",
        )

        val winner = CompletableDeferred<Pair<String, String>>()
        val supervisor = SupervisorJob(coroutineContext[Job])
        val probeScope = CoroutineScope(Dispatchers.IO + supervisor)

        val jobs = buildList {
            directCandidates.forEach { (candUser, candPass) ->
                add(probeScope.launch {
                    val latency = probeXtreamAccountLatency(baseUrl, candUser, candPass)
                    if (latency != null) {
                        winner.complete(candUser to candPass)
                    }
                })
            }
            panelEndpoints.forEach { epUrl ->
                add(probeScope.launch {
                    try {
                        val obj = getJsonObject(epUrl)
                        val info = obj?.optJSONObject("user_info") ?: obj
                        val resolvedUser = info?.optString("username").orEmpty().trim()
                        val resolvedPass = info?.optString("password").orEmpty().trim()
                        if (resolvedUser.isNotBlank() && resolvedPass.isNotBlank()) {
                            winner.complete(resolvedUser to resolvedPass)
                        }
                    } catch (_: Exception) {
                    }
                })
            }
        }

        val watcher = probeScope.launch {
            jobs.forEach { it.join() }
            if (!winner.isCompleted) {
                winner.cancel()
            }
        }

        try {
            val resolved = winner.await()
            supervisor.cancel()
            Result.success(resolved)
        } catch (_: Exception) {
            supervisor.cancel()
            watcher.cancel()
            Result.failure(
                IllegalStateException(
                    if (isArabic) "تعذر التفعيل بهذا الكود. تحقق من الكود (12 رقماً) أو اتصال الإنترنت، أو جرب الكود التجريبي 123456789012."
                    else "Activation failed for this code. Please verify your 12-digit code or connection (Demo: 123456789012)."
                )
            )
        }
    }

    suspend fun fetchAccountStatus(
        rawServerUrl: String,
        username: String,
        password: String,
    ): Pair<Long, String>? = withContext(Dispatchers.IO) {
        if (rawServerUrl.isBlank() || username.isBlank()) return@withContext null
        try {
            val baseUrl = normalizeBaseUrl(rawServerUrl)
            val url = "$baseUrl/player_api.php?username=${encodeParam(username)}&password=${encodeParam(password)}"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", IPTV_USER_AGENT)
                .header("Accept", "application/json,*/*")
                .build()
            val body = NetworkProtectionManager.clientFor(probeClient).newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()
            } ?: return@withContext null
            val json = JSONObject(body)
            val userInfo = json.optJSONObject("user_info") ?: return@withContext null
            val expMs = parseExpDateMs(userInfo.optString("exp_date"))
            val status = userInfo.optString("status").ifBlank {
                if (userInfo.optInt("auth", 0) == 1) "Active" else "Expired"
            }
            if (userInfo.optInt("auth", 0) == 1 && status.equals("Active", ignoreCase = true)) {
                recentAuthCache[authCacheKey(baseUrl, username, password)] = System.currentTimeMillis() to json
            }
            expMs to status
        } catch (_: Exception) {
            null
        }
    }

    private fun parseExpDateMs(rawExp: String?): Long {
        val clean = rawExp?.trim().orEmpty()
        if (clean.isEmpty() || clean.equals("null", ignoreCase = true) || clean == "0") return 0L
        val numeric = clean.toDoubleOrNull()?.toLong()
        if (numeric != null && numeric > 0L) {
            return if (numeric > 1_000_000_000_000L) numeric else numeric * 1000L
        }
        return 0L
    }

    private fun probeXtreamAccountLatency(
        baseUrl: String,
        username: String,
        password: String,
    ): Long? {
        return try {
            val started = System.currentTimeMillis()
            val url = "$baseUrl/player_api.php?username=${encodeParam(username)}&password=${encodeParam(password)}"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", IPTV_USER_AGENT)
                .build()
            NetworkProtectionManager.clientFor(probeClient).newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return null
                val json = JSONObject(body)
                val userInfo = json.optJSONObject("user_info") ?: return null
                val authInt = userInfo.optInt("auth", 0)
                val authStr = userInfo.optString("auth")
                val isAuthed = authInt == 1 || authStr == "1"
                val status = userInfo.optString("status")
                val statusOk = status.equals("Active", ignoreCase = true) || (isAuthed && status.isBlank())
                if (isAuthed && statusOk) {
                    recentAuthCache[authCacheKey(baseUrl, username, password)] = System.currentTimeMillis() to json
                    (System.currentTimeMillis() - started).coerceAtLeast(1L)
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun streamM3uPlaylist(
        url: String,
        isArabic: Boolean = false,
        onStreamReady: suspend (BufferedReader) -> Unit,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val normalized = normalizeM3uUrl(url)
        if (normalized.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException(if (isArabic) "يرجى إدخال رابط M3U صالح" else "Please enter a valid M3U URL")
            )
        }

        val urlCandidates = buildList {
            add(normalized)
            if (normalized.startsWith("http://") && !normalized.contains(":80/")) {
                add("https://" + normalized.removePrefix("http://"))
            }
        }

        var lastHttpCode: Int? = null
        var sawCloudflareOrHtml = false
        var lastError: Exception? = null

        for (candidateUrl in urlCandidates) {
            for (ua in M3U_USER_AGENTS) {
                try {
                    val req = Request.Builder()
                        .url(candidateUrl)
                        .header("User-Agent", ua)
                        .header("Accept", "*/*")
                        .build()

                    NetworkProtectionManager.clientFor(m3uHttpClient).newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            lastHttpCode = resp.code
                            if (resp.code == 403 || resp.code == 520 || resp.code == 521 || resp.code == 522) {
                                val errSnippet = runCatching { resp.body?.string()?.take(512).orEmpty() }.getOrDefault("")
                                if (errSnippet.contains("cloudflare", ignoreCase = true) ||
                                    errSnippet.contains("<html", ignoreCase = true)
                                ) {
                                    sawCloudflareOrHtml = true
                                }
                            } else if (resp.code == 401 || resp.code == 404) {
                                // Definitive auth/not-found errors won't succeed with other user agents
                                break
                            }
                            return@use
                        }

                        val contentType = resp.header("Content-Type").orEmpty().lowercase(Locale.ROOT)
                        val body = resp.body ?: run {
                            lastError = IllegalStateException("Empty M3U response")
                            return@use
                        }

                        val buffered = BufferedReader(body.charStream(), 256 * 1024)
                        buffered.mark(8192)
                        val previewBuf = CharArray(2048)
                        val readCount = buffered.read(previewBuf)
                        if (readCount <= 0) {
                            lastError = IllegalStateException("Empty M3U response")
                            return@use
                        }
                        val preview = String(previewBuf, 0, readCount).trimStart('\uFEFF', ' ', '\t', '\r', '\n')
                        val looksLikeHtml = contentType.contains("text/html") ||
                            preview.startsWith("<!doctype", ignoreCase = true) ||
                            preview.startsWith("<html", ignoreCase = true) ||
                            preview.contains("Attention Required!", ignoreCase = true)
                        if (looksLikeHtml) {
                            sawCloudflareOrHtml = true
                            lastHttpCode = 403
                            return@use
                        }
                        buffered.reset()
                        recordPreferredUserAgentForUrl(candidateUrl, ua)
                        recordPreferredUserAgentForUrl(resp.request.url.toString(), ua)

                        onStreamReady(buffered)
                        return@withContext Result.success(Unit)
                    }
                } catch (e: Exception) {
                    lastError = e
                    // Abort fallback loop immediately if playlist callback threw a local parsing/validation error
                    if (e is IllegalArgumentException || e.message?.contains("No streams found") == true) {
                        return@withContext Result.failure(e)
                    }
                }
            }
        }

        val friendlyMsg = when {
            lastHttpCode == 401 -> if (isArabic) {
                "رفض السيرفر رابط M3U (HTTP 401): تحقق من صحة اسم المستخدم أو كلمة المرور أو انتهاء الاشتراك."
            } else {
                "M3U URL rejected (HTTP 401): check credentials or subscription status."
            }
            lastHttpCode == 403 || sawCloudflareOrHtml -> if (isArabic) {
                "قام السيرفر أو حماية Cloudflare بحظر جلب رابط M3U (HTTP 403). تأكد من صلاحية الرابط أو استخدم تسجيل الدخول باسم المستخدم/الكود أو ملف M3U محلي."
            } else {
                "Server or Cloudflare blocked this M3U URL (HTTP 403). Verify the link or use account credentials / local M3U file."
            }
            lastHttpCode == 404 -> if (isArabic) {
                "لم يتم العثور على ملف القائمة على السيرفر (HTTP 404). تحقق من الرابط."
            } else {
                "M3U playlist not found on server (HTTP 404). Please verify the URL."
            }
            lastHttpCode != null -> if (isArabic) {
                "تعذر تحميل قائمة M3U (رمز السيرفر HTTP $lastHttpCode)."
            } else {
                "Failed to load M3U playlist (HTTP $lastHttpCode)."
            }
            lastError is java.net.SocketTimeoutException -> if (isArabic) {
                "انتهت مهلة الاتصال بسيرفر M3U لكبر الملف أو بطء الشبكة. حاول مجدداً."
            } else {
                "Connection timed out while downloading M3U playlist. Please retry."
            }
            else -> if (isArabic) {
                "تعذر الاتصال برابط M3U: ${lastError?.localizedMessage ?: "تحقق من الرابط واتصال الإنترنت"}"
            } else {
                lastError?.localizedMessage ?: "Failed to load M3U URL"
            }
        }
        Result.failure(IllegalStateException(friendlyMsg, lastError))
    }

    suspend fun fetchM3uText(url: String, isArabic: Boolean = false): Result<String> {
        var resultText = ""
        val res = streamM3uPlaylist(url, isArabic) { reader ->
            resultText = reader.readText()
        }
        return res.map { resultText }
    }

    suspend fun fetchXtreamCatalog(
        serverId: Long,
        rawServerUrl: String,
        username: String,
        password: String,
        hasExistingCache: Boolean = false,
        isArabic: Boolean = false,
        onProgress: ((MediaType, Int, Int, Int) -> Unit)? = null,
        onBatchReady: (suspend (MediaType, List<MediaItemEntity>) -> Unit)? = null,
    ): Result<XtreamCatalogResult> = withContext(Dispatchers.IO) {
        try {
            val initialBase = normalizeBaseUrl(rawServerUrl)
            var baseUrl = initialBase
            val encUser = encodeParam(username)
            val encPass = encodeParam(password)
            val cacheKey = authCacheKey(baseUrl, username, password)
            val cached = recentAuthCache[cacheKey]
            var workingUa = recentAuthUserAgent[cacheKey] ?: IPTV_USER_AGENT
            val authJson = if (cached != null && System.currentTimeMillis() - cached.first <= 90_000L) {
                cached.second
            } else {
                val (resolved, failureMessage) = getAuthJsonWithFallback(baseUrl, encUser, encPass, isArabic)
                if (resolved != null) {
                    baseUrl = resolved.first
                    workingUa = resolved.second
                    resolved.third
                } else {
                    return@withContext Result.failure(
                        IllegalStateException(
                            failureMessage ?: if (isArabic) "استجابة غير صالحة من السيرفر" else "Invalid server response"
                        )
                    )
                }
            }

            val userInfo = authJson.optJSONObject("user_info")
            val authVal = userInfo?.optInt("auth", 1) ?: 0
            val status = userInfo?.optString("status").orEmpty().ifBlank { if (authVal == 1) "Active" else "Expired" }
            val expDateMs = parseExpDateMs(userInfo?.optString("exp_date"))
            if (authVal == 0 || !status.equals("Active", ignoreCase = true)) {
                return@withContext Result.failure(
                    IllegalStateException(
                        if (isArabic) "بيانات الاشتراك غير صحيحة أو الحساب غير نشط ($status)"
                        else "Invalid credentials or inactive account ($status)"
                    )
                )
            }
            val finalCacheKey = authCacheKey(baseUrl, username, password)
            recentAuthCache[finalCacheKey] = System.currentTimeMillis() to authJson
            recentAuthUserAgent[finalCacheKey] = workingUa
            recordPreferredUserAgentForUrl(baseUrl, workingUa)
            recordPreferredUserAgentForUrl(initialBase, workingUa)

            val pathUser = encodePathSegment(username)
            val pathPass = encodePathSegment(password)
            val allowedFormatsArr = userInfo?.optJSONArray("allowed_output_formats")
            val allowedFormats = buildSet {
                if (allowedFormatsArr != null) {
                    for (idx in 0 until allowedFormatsArr.length()) {
                        add(allowedFormatsArr.optString(idx).trim().lowercase(Locale.ROOT))
                    }
                }
            }
            val preferredLiveExt = when {
                allowedFormats.isEmpty() -> "m3u8"
                "m3u8" in allowedFormats -> "m3u8"
                "ts" in allowedFormats -> "ts"
                else -> "ts"
            }

            val serverInfo = authJson.optJSONObject("server_info")
            val serverTitle = serverInfo?.optString("url")?.takeIf { it.isNotBlank() } ?: baseUrl

            val batchFlushSize = if (hasExistingCache) 10_000 else 8_000
            val liveProgress = java.util.concurrent.atomic.AtomicInteger(0)
            val vodProgress = java.util.concurrent.atomic.AtomicInteger(0)
            val seriesProgress = java.util.concurrent.atomic.AtomicInteger(0)
            val lastProgressMs = java.util.concurrent.atomic.AtomicLong(0L)
            fun reportProgress(type: MediaType, countNow: Int, force: Boolean = false) {
                if (onProgress == null) return
                when (type) {
                    MediaType.LIVE -> liveProgress.set(countNow)
                    MediaType.MOVIE -> vodProgress.set(countNow)
                    MediaType.SERIES -> seriesProgress.set(countNow)
                }
                val nowMs = System.currentTimeMillis()
                val prev = lastProgressMs.get()
                if (force || prev == 0L || nowMs - prev >= 120L) {
                    lastProgressMs.set(nowMs)
                    onProgress(type, liveProgress.get(), vodProgress.get(), seriesProgress.get())
                }
            }

            val pendingFlushChannel = kotlinx.coroutines.channels.Channel<Pair<MediaType, List<MediaItemEntity>>>(capacity = 96)
            val items = coroutineScope {
                val collectorJob = launch(Dispatchers.IO) {
                    for ((batchType, batchItems) in pendingFlushChannel) {
                        if (batchItems.isNotEmpty()) {
                            onBatchReady?.invoke(batchType, batchItems)
                        }
                    }
                }

                // Start all 3 category maps in parallel; each stream starts immediately after
                // its OWN category map finishes (no cross-type waterfall blocking Live/Series/Movies).
                val liveCatsDeferred = async(Dispatchers.IO) {
                    getCategoryMap("$baseUrl/player_api.php?username=$encUser&password=$encPass&action=get_live_categories", workingUa)
                }
                val seriesCatsDeferred = async(Dispatchers.IO) {
                    getCategoryMap("$baseUrl/player_api.php?username=$encUser&password=$encPass&action=get_series_categories", workingUa)
                }
                val vodCatsDeferred = async(Dispatchers.IO) {
                    getCategoryMap("$baseUrl/player_api.php?username=$encUser&password=$encPass&action=get_vod_categories", workingUa)
                }

                val lastStreamHttpError = java.util.concurrent.atomic.AtomicReference<Int?>(null)

                // Fetch Live, Series, and Movies concurrently so large servers sync ~2.5-3x faster
                val liveDeferred = async(Dispatchers.IO) {
                    val liveCats = liveCatsDeferred.await()
                    reportProgress(MediaType.LIVE, 0, force = true)
                    val catRankMap = liveCats.keys.withIndex().associate { it.value to it.index }
                    val chunk = ArrayList<MediaItemEntity>(if (hasExistingCache) 1024 else 300)
                    var flushStage = if (hasExistingCache) 2 else 0
                    var totalCount = 0
                    var rawIndex = 0
                    val code = streamJsonArrayObjects(
                        url = "$baseUrl/player_api.php?username=$encUser&password=$encPass&action=get_live_streams",
                        allowedKeys = LIVE_STREAM_KEYS,
                        preferredUserAgent = workingUa,
                    ) { fields ->
                        val streamId = fields["stream_id"].orEmpty()
                        if (streamId.isBlank()) return@streamJsonArrayObjects
                        val name = fields["name"].orEmpty().take(220).ifBlank { "Channel $streamId" }
                        val catId = fields["category_id"].orEmpty()
                        val catName = (liveCats[catId] ?: "Live TV").take(120)
                        val icon = fields["stream_icon"].orEmpty()
                        val directSource = fields["direct_source"].orEmpty().trim()
                            .takeUnless { it.equals("null", ignoreCase = true) }.orEmpty()
                        val resolvedLiveUrl = if (directSource.startsWith("http://") || directSource.startsWith("https://")) {
                            directSource
                        } else {
                            "$baseUrl/live/$pathUser/$pathPass/$streamId.$preferredLiveExt"
                        }
                        val quality = MediaGroupingUtils.extractQuality(name, catName)
                        val catRank = catRankMap[catId] ?: (liveCats.size + 1)
                        val orderKey = (catRank.toLong() * 100_000L + rawIndex.toLong()).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                        rawIndex++
                        chunk.add(
                            MediaItemEntity(
                                id = "xtream_live_${serverId}_$streamId",
                                serverId = serverId,
                                title = name,
                                originalTitle = name,
                                groupKey = MediaGroupingUtils.normalizeGroupKey(name),
                                categoryName = catName,
                                type = MediaType.LIVE.name,
                                streamUrl = resolvedLiveUrl,
                                posterUrl = icon,
                                backdropUrl = icon,
                                overview = "$catName • Live Broadcast ($quality)",
                                overviewAr = "$catName • بث مباشر ($quality)",
                                genresCsv = catName,
                                year = 2026,
                                rating = 8.0,
                                durationMinutes = 0,
                                qualityLabel = quality,
                                audioLanguagesCsv = "ar,en",
                                subtitleLanguagesCsv = "",
                                castCsv = "",
                                director = "",
                                addedTimestamp = parseAddedTimestamp(fields["added"], streamId),
                                seriesId = "",
                                containerExtension = preferredLiveExt,
                                serverOrder = orderKey,
                            )
                        )
                        totalCount++
                        if ((totalCount and 127) == 0) reportProgress(MediaType.LIVE, totalCount)
                        val threshold = when (flushStage) {
                            0 -> 120
                            1 -> 1_500
                            else -> batchFlushSize
                        }
                        if (chunk.size >= threshold) {
                            if (flushStage < 2) flushStage++
                            val batch = chunk.toList()
                            if (!pendingFlushChannel.trySend(MediaType.LIVE to batch).isSuccess) {
                                kotlinx.coroutines.runBlocking { pendingFlushChannel.send(MediaType.LIVE to batch) }
                            }
                            chunk.clear()
                        }
                    }
                    if (code != null && code !in 200..299) lastStreamHttpError.compareAndSet(null, code)
                    reportProgress(MediaType.LIVE, totalCount, force = true)
                    if (chunk.isNotEmpty()) {
                        pendingFlushChannel.send(MediaType.LIVE to chunk.toList())
                        chunk.clear()
                    }
                    totalCount
                }

                val seriesDeferred = async(Dispatchers.IO) {
                    val seriesCats = seriesCatsDeferred.await()
                    reportProgress(MediaType.SERIES, 0, force = true)
                    val catRankMap = seriesCats.keys.withIndex().associate { it.value to it.index }
                    val chunk = ArrayList<MediaItemEntity>(if (hasExistingCache) 1024 else 300)
                    var flushStage = if (hasExistingCache) 2 else 0
                    var totalCount = 0
                    var rawIndex = 0
                    val code = streamJsonArrayObjects(
                        url = "$baseUrl/player_api.php?username=$encUser&password=$encPass&action=get_series",
                        allowedKeys = SERIES_STREAM_KEYS,
                        preferredUserAgent = workingUa,
                    ) { fields ->
                        val seriesId = fields["series_id"].orEmpty()
                        if (seriesId.isBlank()) return@streamJsonArrayObjects
                        val name = fields["name"].orEmpty().ifBlank { "Series $seriesId" }.take(220)
                        val catId = fields["category_id"].orEmpty()
                        val catName = (seriesCats[catId] ?: "Series").take(120)
                        val cover = fields["cover"].orEmpty()
                        val plot = fields["plot"].orEmpty().trim().take(500)
                        val cast = fastNormalizeTokensCsv(fields["cast"].orEmpty(), maxTokens = 10, maxChars = 280)
                        val director = fields["director"].orEmpty().trim().take(140)
                        val rawGenre = fields["genre"].orEmpty().trim()
                        val genre = if (rawGenre.isBlank()) {
                            catName
                        } else {
                            fastNormalizeTokensCsv(rawGenre, catName, maxTokens = 8, maxChars = 160).ifBlank { catName }
                        }
                        val releaseDate = fields["releaseDate"].orEmpty()
                        val year = MediaGroupingUtils.extractYear("$name $releaseDate")
                        val rating = fields["rating"]?.toDoubleOrNull()
                            ?: ((fields["rating_5based"]?.toDoubleOrNull() ?: 4.0) * 2.0)
                        val quality = MediaGroupingUtils.extractQuality(name, catName)
                        val catRank = catRankMap[catId] ?: (seriesCats.size + 1)
                        val orderKey = (catRank.toLong() * 100_000L + rawIndex.toLong()).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                        rawIndex++
                        chunk.add(
                            MediaItemEntity(
                                id = "xtream_series_${serverId}_$seriesId",
                                serverId = serverId,
                                title = name,
                                originalTitle = name,
                                groupKey = MediaGroupingUtils.normalizeGroupKey(name),
                                categoryName = catName,
                                type = MediaType.SERIES.name,
                                streamUrl = "",
                                posterUrl = cover,
                                backdropUrl = cover,
                                overview = plot,
                                overviewAr = if (plot.any { ch -> ch in '\u0600'..'\u06FF' }) plot else "",
                                genresCsv = genre,
                                year = year,
                                rating = rating.coerceIn(1.0, 10.0),
                                durationMinutes = 45,
                                qualityLabel = quality,
                                audioLanguagesCsv = "ar,en",
                                subtitleLanguagesCsv = "ar,en",
                                castCsv = cast,
                                director = director,
                                addedTimestamp = parseAddedTimestamp(fields["last_modified"].orEmpty().ifBlank { fields["added"] }, seriesId),
                                seriesId = seriesId,
                                containerExtension = "mp4",
                                serverOrder = orderKey,
                            )
                        )
                        totalCount++
                        if ((totalCount and 127) == 0) reportProgress(MediaType.SERIES, totalCount)
                        val threshold = when (flushStage) {
                            0 -> 120
                            1 -> 1_500
                            else -> batchFlushSize
                        }
                        if (chunk.size >= threshold) {
                            if (flushStage < 2) flushStage++
                            val batch = chunk.toList()
                            if (!pendingFlushChannel.trySend(MediaType.SERIES to batch).isSuccess) {
                                kotlinx.coroutines.runBlocking { pendingFlushChannel.send(MediaType.SERIES to batch) }
                            }
                            chunk.clear()
                        }
                    }
                    if (code != null && code !in 200..299) lastStreamHttpError.compareAndSet(null, code)
                    reportProgress(MediaType.SERIES, totalCount, force = true)
                    if (chunk.isNotEmpty()) {
                        pendingFlushChannel.send(MediaType.SERIES to chunk.toList())
                        chunk.clear()
                    }
                    totalCount
                }

                val vodDeferred = async(Dispatchers.IO) {
                    val vodCats = vodCatsDeferred.await()
                    reportProgress(MediaType.MOVIE, 0, force = true)
                    val catRankMap = vodCats.keys.withIndex().associate { it.value to it.index }
                    val chunk = ArrayList<MediaItemEntity>(if (hasExistingCache) 1024 else 300)
                    var flushStage = if (hasExistingCache) 2 else 0
                    var totalCount = 0
                    var rawIndex = 0
                    val code = streamJsonArrayObjects(
                        url = "$baseUrl/player_api.php?username=$encUser&password=$encPass&action=get_vod_streams",
                        allowedKeys = VOD_STREAM_KEYS,
                        preferredUserAgent = workingUa,
                    ) { fields ->
                        val streamId = fields["stream_id"].orEmpty()
                        if (streamId.isBlank()) return@streamJsonArrayObjects
                        val name = fields["name"].orEmpty().ifBlank { "Movie $streamId" }.take(220)
                        val catId = fields["category_id"].orEmpty()
                        val catName = (vodCats[catId] ?: "Movies").take(120)
                        val rawGenre = fields["genre"].orEmpty().trim()
                        val genresCsv = if (rawGenre.isBlank()) {
                            catName
                        } else {
                            fastNormalizeTokensCsv(rawGenre, catName, maxTokens = 8, maxChars = 160).ifBlank { catName }
                        }
                        val poster = fields["stream_icon"].orEmpty()
                        val ext = fields["container_extension"].orEmpty().trim()
                            .takeUnless { it.equals("null", ignoreCase = true) }
                            .orEmpty()
                            .ifBlank { "mp4" }
                        val rating = fields["rating"]?.toDoubleOrNull()
                            ?: ((fields["rating_5based"]?.toDoubleOrNull() ?: 3.8) * 2.0)
                        val quality = MediaGroupingUtils.extractQuality(name, catName)
                        val year = MediaGroupingUtils.extractYear(name)
                        val directSource = fields["direct_source"].orEmpty().trim()
                            .takeUnless { it.equals("null", ignoreCase = true) }.orEmpty()
                        val resolvedVodUrl = if (directSource.startsWith("http://") || directSource.startsWith("https://")) {
                            directSource
                        } else {
                            "$baseUrl/movie/$pathUser/$pathPass/$streamId.$ext"
                        }
                        val vodPlot = fields["plot"].orEmpty().ifBlank { fields["description"].orEmpty() }.trim().take(500)
                        val rawVodCast = fields["cast"].orEmpty()
                            .ifBlank { fields["actors"].orEmpty() }
                            .ifBlank { fields["stars"].orEmpty() }
                        val vodCast = fastNormalizeTokensCsv(rawVodCast, maxTokens = 10, maxChars = 280)
                        val vodDirector = fields["director"].orEmpty().trim().take(140)
                        val catRank = catRankMap[catId] ?: (vodCats.size + 1)
                        val orderKey = (catRank.toLong() * 100_000L + rawIndex.toLong()).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                        rawIndex++
                        chunk.add(
                            MediaItemEntity(
                                id = "xtream_vod_${serverId}_$streamId",
                                serverId = serverId,
                                title = name,
                                originalTitle = name,
                                groupKey = MediaGroupingUtils.normalizeGroupKey(name),
                                categoryName = catName,
                                type = MediaType.MOVIE.name,
                                streamUrl = resolvedVodUrl,
                                posterUrl = poster,
                                backdropUrl = poster,
                                overview = vodPlot,
                                overviewAr = if (vodPlot.any { ch -> ch in '\u0600'..'\u06FF' }) vodPlot else "",
                                genresCsv = genresCsv,
                                year = year,
                                rating = rating.coerceIn(1.0, 10.0),
                                durationMinutes = 115,
                                qualityLabel = quality,
                                audioLanguagesCsv = if (catName.contains("multi", true) || catName.contains("متعددة")) "ar,en" else "en",
                                subtitleLanguagesCsv = "ar,en",
                                castCsv = vodCast,
                                director = vodDirector,
                                addedTimestamp = parseAddedTimestamp(fields["added"], streamId),
                                seriesId = "",
                                containerExtension = ext,
                                serverOrder = orderKey,
                            )
                        )
                        totalCount++
                        if ((totalCount and 127) == 0) reportProgress(MediaType.MOVIE, totalCount)
                        val threshold = when (flushStage) {
                            0 -> 120
                            1 -> 1_500
                            else -> batchFlushSize
                        }
                        if (chunk.size >= threshold) {
                            if (flushStage < 2) flushStage++
                            val batch = chunk.toList()
                            if (!pendingFlushChannel.trySend(MediaType.MOVIE to batch).isSuccess) {
                                kotlinx.coroutines.runBlocking { pendingFlushChannel.send(MediaType.MOVIE to batch) }
                            }
                            chunk.clear()
                        }
                    }
                    if (code != null && code !in 200..299) lastStreamHttpError.compareAndSet(null, code)
                    reportProgress(MediaType.MOVIE, totalCount, force = true)
                    if (chunk.isNotEmpty()) {
                        pendingFlushChannel.send(MediaType.MOVIE to chunk.toList())
                        chunk.clear()
                    }
                    totalCount
                }

                val liveTotal = liveDeferred.await()
                val seriesTotal = seriesDeferred.await()
                val vodTotal = vodDeferred.await()

                pendingFlushChannel.close()
                collectorJob.join()

                val grandTotal = liveTotal + seriesTotal + vodTotal
                if (grandTotal == 0 && lastStreamHttpError.get() != null) {
                    throw IllegalStateException("Server rejected stream list (HTTP ${lastStreamHttpError.get()})")
                }
                emptyList<MediaItemEntity>() to grandTotal
            }

            Result.success(
                XtreamCatalogResult(
                    serverTitle = serverTitle,
                    mediaItems = items.first,
                    episodes = emptyList(),
                    expDateMs = expDateMs,
                    accountStatus = status,
                    totalSyncedCount = items.second,
                    resolvedBaseUrl = baseUrl,
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun streamJsonArrayObjects(
        url: String,
        allowedKeys: Set<String>? = null,
        preferredUserAgent: String = IPTV_USER_AGENT,
        onObject: (Map<String, String>) -> Unit,
    ): Int? {
        val agentsToTry = buildList {
            add(preferredUserAgent)
            M3U_USER_AGENTS.firstOrNull { it != preferredUserAgent }?.let { add(it) }
        }
        var lastHttpCode: Int? = null
        for ((attemptIdx, ua) in agentsToTry.withIndex()) {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", ua)
                .header("Accept", "application/json,*/*")
                .build()
            try {
                NetworkProtectionManager.clientFor(httpClient).newCall(req).execute().use { resp ->
                    lastHttpCode = resp.code
                    if (!resp.isSuccessful) {
                        if (resp.code == 403 || resp.code == 429 || resp.code == 503) {
                            if ((resp.code == 429 || resp.code == 503) && attemptIdx + 1 < agentsToTry.size) {
                                runCatching { Thread.sleep(350L) }
                            }
                            return@use
                        }
                        return lastHttpCode
                    }
                    val body = resp.body ?: return lastHttpCode
                    var parsedAny = false
                    try {
                        JsonReader(BufferedReader(body.charStream(), 256 * 1024)).use { reader ->
                            reader.isLenient = true
                            if (reader.peek() != JsonToken.BEGIN_ARRAY) return lastHttpCode
                            reader.beginArray()
                            val row = HashMap<String, String>(allowedKeys?.size ?: 24)
                            while (reader.hasNext()) {
                                if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                                    reader.skipValue()
                                    continue
                                }
                                row.clear()
                                reader.beginObject()
                                while (reader.hasNext()) {
                                    val key = reader.nextName()
                                    if (allowedKeys != null && key !in allowedKeys) {
                                        reader.skipValue()
                                        continue
                                    }
                                    when (reader.peek()) {
                                        JsonToken.STRING, JsonToken.NUMBER -> row[key] = reader.nextString()
                                        JsonToken.BOOLEAN -> row[key] = reader.nextBoolean().toString()
                                        JsonToken.NULL -> reader.nextNull()
                                        else -> reader.skipValue()
                                    }
                                }
                                reader.endObject()
                                parsedAny = true
                                onObject(row)
                            }
                            reader.endArray()
                        }
                        return lastHttpCode
                    } catch (_: java.io.IOException) {
                        if (parsedAny || attemptIdx + 1 >= agentsToTry.size) return lastHttpCode
                        runCatching { Thread.sleep(250L) }
                    } catch (_: Exception) {
                        return lastHttpCode
                    }
                }
            } catch (_: java.io.IOException) {
                if (attemptIdx + 1 >= agentsToTry.size) return lastHttpCode
                runCatching { Thread.sleep(250L) }
            } catch (_: Exception) {
                return lastHttpCode
            }
        }
        return lastHttpCode
    }

    private fun fastNormalizeTokensCsv(
        raw: String,
        extra: String = "",
        maxTokens: Int = 10,
        maxChars: Int = 280,
    ): String {
        if (raw.isBlank() && extra.isBlank()) return ""
        val seen = LinkedHashSet<String>(minOf(maxTokens, 8))
        fun collectFrom(source: String) {
            if (source.isBlank() || seen.size >= maxTokens) return
            var start = 0
            val len = source.length
            while (start <= len && seen.size < maxTokens) {
                var end = start
                while (end < len) {
                    val c = source[end]
                    if (c == ',' || c == '،' || c == '|' || c == '/') break
                    end++
                }
                val token = source.substring(start, end).trim()
                if (token.isNotEmpty() && !token.equals("null", ignoreCase = true)) {
                    seen.add(token)
                }
                start = end + 1
            }
        }
        collectFrom(raw)
        collectFrom(extra)
        if (seen.isEmpty()) return ""
        return buildString(minOf(maxChars, 96)) {
            var first = true
            for (tok in seen) {
                val addLen = tok.length + if (first) 0 else 1
                if (length + addLen > maxChars && !first) break
                if (!first) append(',')
                append(if (tok.length > maxChars) tok.take(maxChars) else tok)
                first = false
            }
        }
    }

    suspend fun fetchVodDetails(
        rawServerUrl: String,
        username: String,
        password: String,
        vodId: String,
    ): XtreamVodRichDetails? = withContext(Dispatchers.IO) {
        try {
            val baseUrl = normalizeBaseUrl(rawServerUrl)
            val cacheKey = "$baseUrl|$vodId"
            val cachedVod = recentVodDetailsCache[cacheKey]
            if (cachedVod != null && System.currentTimeMillis() - cachedVod.first <= 300_000L) {
                return@withContext cachedVod.second
            }
            val encUser = encodeParam(username)
            val encPass = encodeParam(password)
            val root = getJsonObject("$baseUrl/player_api.php?username=$encUser&password=$encPass&action=get_vod_info&vod_id=$vodId")
                ?: return@withContext null
            val info = root.optJSONObject("info") ?: return@withContext null
            val backdropArr = info.optJSONArray("backdrop_path")
            val backdrop = if (backdropArr != null && backdropArr.length() > 0) {
                backdropArr.optString(0).trim().takeUnless { it.equals("null", ignoreCase = true) }.orEmpty()
            } else {
                info.optCleanString("movie_image")
            }
            val rawCast = info.optCleanString("cast")
                .ifBlank { info.optCleanString("actors") }
                .ifBlank { info.optCleanString("stars") }
            val cast = rawCast.split(Regex("[,،|/]"))
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
            val genres = info.optCleanString("genre").split(",", "/").map { it.trim() }.filter { it.isNotEmpty() }
            val durationSecs = info.optInt("duration_secs", 0)
            val rawTrailer = info.optCleanString("youtube_trailer").ifBlank { info.optCleanString("trailer") }
            val normalizedTrailer = when {
                rawTrailer.isBlank() -> ""
                rawTrailer.startsWith("http://") || rawTrailer.startsWith("https://") -> rawTrailer
                else -> "https://www.youtube.com/watch?v=$rawTrailer"
            }
            val parsed = XtreamVodRichDetails(
                overview = info.optCleanString("plot"),
                cast = cast,
                director = info.optCleanString("director"),
                genres = genres,
                year = MediaGroupingUtils.extractYear(info.optCleanString("releasedate")),
                rating = info.optCleanString("rating").toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 } ?: 7.5,
                durationMinutes = if (durationSecs > 0) durationSecs / 60 else 110,
                backdropUrl = backdrop,
                trailerUrl = normalizedTrailer,
            )
            recentVodDetailsCache[cacheKey] = System.currentTimeMillis() to parsed
            parsed
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchSeriesDetailsAndEpisodes(
        serverId: Long,
        rawServerUrl: String,
        username: String,
        password: String,
        seriesId: String,
        forceRefresh: Boolean = false,
    ): XtreamSeriesRichResult = withContext(Dispatchers.IO) {
        val cacheKey = "$serverId:$seriesId"
        if (!forceRefresh) {
            getCachedSeriesResult(serverId, seriesId)?.let { cached ->
                if (cached.episodes.isNotEmpty()) return@withContext cached
            }
        }
        try {
            val baseUrl = normalizeBaseUrl(rawServerUrl)
            val encUser = encodeParam(username)
            val encPass = encodeParam(password)
            val pathUser = encodePathSegment(username)
            val pathPass = encodePathSegment(password)
            val url = "$baseUrl/player_api.php?username=$encUser&password=$encPass&action=get_series_info&series_id=$seriesId"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", IPTV_USER_AGENT)
                .header("Connection", "keep-alive")
                .build()
            val parsedResult = NetworkProtectionManager.clientFor(seriesInfoClient).newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use XtreamSeriesRichResult(null, emptyList())
                val body = resp.body ?: return@use XtreamSeriesRichResult(null, emptyList())
                val streamParsed = runCatching {
                    val reader = JsonReader(body.charStream().buffered(16 * 1024))
                    reader.isLenient = true
                    reader.use { r ->
                        parseSeriesInfoStream(
                            reader = r,
                            serverId = serverId,
                            baseUrl = baseUrl,
                            pathUser = pathUser,
                            pathPass = pathPass,
                            seriesId = seriesId,
                        )
                    }
                }.getOrNull()
                if (streamParsed != null) {
                    streamParsed
                } else {
                    // Fallback: re-fetch as raw text only when server returns non-standard JSON
                    val fallbackBody = fetchRaw(url) ?: return@use XtreamSeriesRichResult(null, emptyList())
                    val root = runCatching {
                        relaxedJson.parseToJsonElement(fallbackBody) as? JsonObject
                    }.getOrNull() ?: return@use XtreamSeriesRichResult(null, emptyList())
                    val details = parseSeriesDetailsFromObject(root)
                    val eps = parseSeriesEpisodesFromObject(
                        root = root,
                        serverId = serverId,
                        baseUrl = baseUrl,
                        pathUser = pathUser,
                        pathPass = pathPass,
                        seriesId = seriesId,
                    )
                    XtreamSeriesRichResult(details = details, episodes = eps)
                }
            }
            if (parsedResult.episodes.isNotEmpty()) {
                recentSeriesResultCache[cacheKey] = System.currentTimeMillis() to parsedResult
            }
            parsedResult
        } catch (_: Exception) {
            XtreamSeriesRichResult(null, emptyList())
        }
    }

    private fun parseSeriesInfoStream(
        reader: JsonReader,
        serverId: Long,
        baseUrl: String,
        pathUser: String,
        pathPass: String,
        seriesId: String,
    ): XtreamSeriesRichResult {
        var details: XtreamVodRichDetails? = null
        val episodes = ArrayList<EpisodeEntity>(32)
        val seenIds = HashSet<String>(48)

        fun JsonReader.nextCleanString(): String = when (peek()) {
            JsonToken.STRING -> nextString().trim().takeUnless { it.equals("null", ignoreCase = true) }.orEmpty()
            JsonToken.NUMBER -> nextString().trim()
            JsonToken.BOOLEAN -> nextBoolean().toString()
            JsonToken.NULL -> {
                nextNull()
                ""
            }
            else -> {
                skipValue()
                ""
            }
        }

        fun JsonReader.nextCleanInt(fallback: Int): Int {
            val s = nextCleanString()
            return s.toIntOrNull() ?: s.toDoubleOrNull()?.toInt() ?: fallback
        }

        fun readInfoObject(): XtreamVodRichDetails {
            var plot = ""
            var castRaw = ""
            var director = ""
            var genreRaw = ""
            var releaseDate = ""
            var ratingRaw = ""
            var rating5Raw = ""
            var runtimeRaw = ""
            var backdrop = ""
            var cover = ""
            var trailer = ""
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "plot", "description" -> {
                        val v = reader.nextCleanString()
                        if (plot.isBlank() && v.isNotBlank()) plot = v
                    }
                    "cast", "actors", "stars" -> {
                        val v = reader.nextCleanString()
                        if (castRaw.isBlank() && v.isNotBlank()) castRaw = v
                    }
                    "director" -> director = reader.nextCleanString()
                    "genre" -> genreRaw = reader.nextCleanString()
                    "releaseDate", "releasedate" -> {
                        val v = reader.nextCleanString()
                        if (releaseDate.isBlank() && v.isNotBlank()) releaseDate = v
                    }
                    "rating" -> ratingRaw = reader.nextCleanString()
                    "rating_5based" -> rating5Raw = reader.nextCleanString()
                    "episode_run_time" -> runtimeRaw = reader.nextCleanString()
                    "cover" -> cover = reader.nextCleanString()
                    "youtube_trailer", "trailer" -> {
                        val v = reader.nextCleanString()
                        if (trailer.isBlank() && v.isNotBlank()) trailer = v
                    }
                    "backdrop_path" -> {
                        when (reader.peek()) {
                            JsonToken.BEGIN_ARRAY -> {
                                reader.beginArray()
                                while (reader.hasNext()) {
                                    val candidate = reader.nextCleanString()
                                    if (backdrop.isBlank() && candidate.isNotBlank()) backdrop = candidate
                                }
                                reader.endArray()
                            }
                            else -> {
                                val v = reader.nextCleanString()
                                if (backdrop.isBlank() && v.isNotBlank()) backdrop = v
                            }
                        }
                    }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
            val normalizedTrailer = when {
                trailer.isBlank() -> ""
                trailer.startsWith("http://") || trailer.startsWith("https://") -> trailer
                else -> "https://www.youtube.com/watch?v=$trailer"
            }
            val rating = ratingRaw.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
                ?: ((rating5Raw.toDoubleOrNull() ?: 0.0) * 2.0).takeIf { it > 0.0 }
                ?: 0.0
            return XtreamVodRichDetails(
                overview = plot,
                cast = castRaw.split(Regex("[,،|/]")).map { it.trim() }.filter { it.isNotEmpty() && !it.equals("null", ignoreCase = true) },
                director = director,
                genres = genreRaw.split(Regex("[,،|/]")).map { it.trim() }.filter { it.isNotEmpty() && !it.equals("null", ignoreCase = true) },
                year = MediaGroupingUtils.extractYear(releaseDate),
                rating = rating,
                durationMinutes = runtimeRaw.toIntOrNull()?.takeIf { it > 0 } ?: 45,
                backdropUrl = backdrop.ifBlank { cover },
                trailerUrl = normalizedTrailer,
            )
        }

        fun readEpisodeObject(fallbackSeason: Int, fallbackIndex: Int) {
            var rawEpId = ""
            var epNum = fallbackIndex + 1
            var epSeasonJson = 0
            var title = ""
            var ext = "mp4"
            var directSource = ""
            var epPlot = ""
            var epDurationSecs = 2700
            var stillUrl = ""
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "id" -> rawEpId = reader.nextCleanString()
                    "episode_num" -> epNum = reader.nextCleanInt(fallbackIndex + 1).coerceAtLeast(1)
                    "season" -> epSeasonJson = reader.nextCleanInt(0)
                    "title" -> title = reader.nextCleanString()
                    "container_extension" -> ext = reader.nextCleanString().trim('.').lowercase(Locale.ROOT).ifBlank { "mp4" }
                    "direct_source" -> directSource = reader.nextCleanString()
                    "info" -> {
                        if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                            reader.beginObject()
                            while (reader.hasNext()) {
                                when (reader.nextName()) {
                                    "plot" -> epPlot = reader.nextCleanString()
                                    "duration_secs" -> epDurationSecs = reader.nextCleanInt(2700)
                                    "movie_image" -> stillUrl = reader.nextCleanString()
                                    else -> reader.skipValue()
                                }
                            }
                            reader.endObject()
                        } else {
                            reader.skipValue()
                        }
                    }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()

            val resolvedSeason = when {
                epSeasonJson > 0 -> epSeasonJson
                fallbackSeason > 0 -> fallbackSeason
                else -> 1
            }
            val finalTitle = title.ifBlank { "Episode $epNum" }
            val resolvedUrl = if (directSource.startsWith("http://", ignoreCase = true) ||
                directSource.startsWith("https://", ignoreCase = true)
            ) {
                directSource
            } else if (rawEpId.isNotBlank()) {
                "$baseUrl/series/$pathUser/$pathPass/$rawEpId.$ext"
            } else {
                return
            }
            val uniqueId = "xtream_ep_${serverId}_${seriesId}_s${resolvedSeason}_e${epNum}_${rawEpId.ifBlank { fallbackIndex.toString() }}"
            if (!seenIds.add(uniqueId)) return
            episodes.add(
                EpisodeEntity(
                    id = uniqueId,
                    serverId = serverId,
                    seriesId = seriesId,
                    seasonNumber = resolvedSeason,
                    episodeNumber = epNum,
                    title = finalTitle,
                    overview = epPlot,
                    durationMinutes = epDurationSecs.coerceAtLeast(0) / 60,
                    streamUrl = resolvedUrl,
                    stillUrl = stillUrl,
                    qualityLabel = MediaGroupingUtils.extractQuality(finalTitle, ""),
                )
            )
        }

        if (reader.peek() != JsonToken.BEGIN_OBJECT) {
            return XtreamSeriesRichResult(null, emptyList())
        }
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "info" -> {
                    if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                        details = readInfoObject()
                    } else {
                        reader.skipValue()
                    }
                }
                "episodes" -> {
                    when (reader.peek()) {
                        JsonToken.BEGIN_OBJECT -> {
                            reader.beginObject()
                            while (reader.hasNext()) {
                                val seasonKey = reader.nextName()
                                val seasonDigits = seasonKey.filter { it.isDigit() }.toIntOrNull() ?: 1
                                when (reader.peek()) {
                                    JsonToken.BEGIN_ARRAY -> {
                                        reader.beginArray()
                                        var idx = 0
                                        while (reader.hasNext()) {
                                            if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                                                readEpisodeObject(seasonDigits, idx)
                                            } else {
                                                reader.skipValue()
                                            }
                                            idx++
                                        }
                                        reader.endArray()
                                    }
                                    JsonToken.BEGIN_OBJECT -> {
                                        reader.beginObject()
                                        var idx = 0
                                        while (reader.hasNext()) {
                                            reader.nextName()
                                            if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                                                readEpisodeObject(seasonDigits, idx)
                                            } else {
                                                reader.skipValue()
                                            }
                                            idx++
                                        }
                                        reader.endObject()
                                    }
                                    else -> reader.skipValue()
                                }
                            }
                            reader.endObject()
                        }
                        JsonToken.BEGIN_ARRAY -> {
                            reader.beginArray()
                            var idx = 0
                            while (reader.hasNext()) {
                                when (reader.peek()) {
                                    JsonToken.BEGIN_OBJECT -> readEpisodeObject(1, idx)
                                    JsonToken.BEGIN_ARRAY -> {
                                        val fallbackSeason = if (idx == 0) 1 else idx
                                        reader.beginArray()
                                        var innerIdx = 0
                                        while (reader.hasNext()) {
                                            if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                                                readEpisodeObject(fallbackSeason, innerIdx)
                                            } else {
                                                reader.skipValue()
                                            }
                                            innerIdx++
                                        }
                                        reader.endArray()
                                    }
                                    else -> reader.skipValue()
                                }
                                idx++
                            }
                            reader.endArray()
                        }
                        else -> reader.skipValue()
                    }
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        episodes.sortWith(compareBy({ it.seasonNumber }, { it.episodeNumber }, { it.id }))
        return XtreamSeriesRichResult(details = details, episodes = episodes)
    }

    suspend fun fetchSeriesEpisodes(
        serverId: Long,
        rawServerUrl: String,
        username: String,
        password: String,
        seriesId: String,
    ): List<EpisodeEntity> = fetchSeriesDetailsAndEpisodes(
        serverId = serverId,
        rawServerUrl = rawServerUrl,
        username = username,
        password = password,
        seriesId = seriesId,
    ).episodes

    internal fun parseSeriesDetailsRaw(rawJson: String): XtreamVodRichDetails? {
        if (rawJson.isBlank()) return null
        val root = runCatching {
            relaxedJson.parseToJsonElement(rawJson) as? JsonObject
        }.getOrNull() ?: return null
        return parseSeriesDetailsFromObject(root)
    }

    private fun parseSeriesDetailsFromObject(root: JsonObject): XtreamVodRichDetails? {
        return runCatching {
            val info = root["info"] as? JsonObject ?: return null

            fun JsonObject.cleanStr(key: String): String {
                val prim = this[key] as? JsonPrimitive ?: return ""
                val v = prim.contentOrNull?.trim().orEmpty()
                return if (v.isEmpty() || v.equals("null", ignoreCase = true)) "" else v
            }

            val backdrop = when (val bEl = info["backdrop_path"]) {
                is JsonArray -> bEl.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim() }
                    .firstOrNull { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
                    .orEmpty()
                is JsonPrimitive -> bEl.contentOrNull?.trim()
                    ?.takeUnless { it.equals("null", ignoreCase = true) }
                    .orEmpty()
                else -> ""
            }.ifBlank { info.cleanStr("cover") }

            val rawCast = info.cleanStr("cast")
                .ifBlank { info.cleanStr("actors") }
                .ifBlank { info.cleanStr("stars") }
            val cast = rawCast.split(Regex("[,،|/]"))
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
            val genres = info.cleanStr("genre")
                .split(Regex("[,،|/]"))
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
            val rawTrailer = info.cleanStr("youtube_trailer").ifBlank { info.cleanStr("trailer") }
            val normalizedTrailer = when {
                rawTrailer.isBlank() -> ""
                rawTrailer.startsWith("http://") || rawTrailer.startsWith("https://") -> rawTrailer
                else -> "https://www.youtube.com/watch?v=$rawTrailer"
            }
            val plot = info.cleanStr("plot").ifBlank { info.cleanStr("description") }
            val year = MediaGroupingUtils.extractYear(
                info.cleanStr("releaseDate").ifBlank { info.cleanStr("releasedate") }
            )
            val rating = info.cleanStr("rating").toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
                ?: ((info.cleanStr("rating_5based").toDoubleOrNull() ?: 0.0) * 2.0).takeIf { it > 0.0 }
                ?: 0.0
            val epMins = info.cleanStr("episode_run_time").toIntOrNull()?.takeIf { it > 0 } ?: 45

            XtreamVodRichDetails(
                overview = plot,
                cast = cast,
                director = info.cleanStr("director"),
                genres = genres,
                year = year,
                rating = rating,
                durationMinutes = epMins,
                backdropUrl = backdrop,
                trailerUrl = normalizedTrailer,
            )
        }.getOrNull()
    }

    internal fun parseSeriesEpisodesRaw(
        rawJson: String,
        serverId: Long,
        baseUrl: String,
        pathUser: String,
        pathPass: String,
        seriesId: String,
    ): List<EpisodeEntity> {
        if (rawJson.isBlank()) return emptyList()
        val root = runCatching {
            relaxedJson.parseToJsonElement(rawJson) as? JsonObject
        }.getOrNull() ?: return emptyList()
        return parseSeriesEpisodesFromObject(
            root = root,
            serverId = serverId,
            baseUrl = baseUrl,
            pathUser = pathUser,
            pathPass = pathPass,
            seriesId = seriesId,
        )
    }

    private fun parseSeriesEpisodesFromObject(
        root: JsonObject,
        serverId: Long,
        baseUrl: String,
        pathUser: String,
        pathPass: String,
        seriesId: String,
    ): List<EpisodeEntity> {

        fun JsonObject.cleanStr(key: String, fallback: String = ""): String {
            val prim = this[key] as? JsonPrimitive ?: return fallback
            val v = prim.contentOrNull?.trim().orEmpty()
            return if (v.isEmpty() || v.equals("null", ignoreCase = true)) fallback else v
        }

        fun JsonObject.cleanInt(key: String, fallback: Int): Int {
            val prim = this[key] as? JsonPrimitive ?: return fallback
            return prim.intOrNull ?: prim.contentOrNull?.trim()?.toIntOrNull() ?: fallback
        }

        val out = mutableListOf<EpisodeEntity>()
        val seenIds = HashSet<String>()

        fun addEpisodeObject(ep: JsonObject, fallbackSeason: Int, fallbackEpIndex: Int) {
            val rawEpId = ep.cleanStr("id")
            val epNum = ep.cleanInt("episode_num", fallbackEpIndex + 1).coerceAtLeast(1)
            val epSeasonJson = ep.cleanInt("season", 0)
            val resolvedSeason = when {
                epSeasonJson > 0 -> epSeasonJson
                fallbackSeason > 0 -> fallbackSeason
                else -> 1
            }
            val title = ep.cleanStr("title", "Episode $epNum")
            val ext = ep.cleanStr("container_extension", "mp4")
                .trim('.')
                .lowercase(Locale.ROOT)
                .ifBlank { "mp4" }
            val epInfo = ep["info"] as? JsonObject
            val directSource = ep.cleanStr("direct_source")
            val streamEpId = rawEpId.ifBlank { epNum.toString() }
            val resolvedEpUrl = if (directSource.startsWith("http://", ignoreCase = true) ||
                directSource.startsWith("https://", ignoreCase = true)
            ) {
                directSource
            } else if (rawEpId.isNotBlank()) {
                "$baseUrl/series/$pathUser/$pathPass/$streamEpId.$ext"
            } else {
                return
            }
            val uniqueId = "xtream_ep_${serverId}_${seriesId}_s${resolvedSeason}_e${epNum}_${rawEpId.ifBlank { fallbackEpIndex.toString() }}"
            if (!seenIds.add(uniqueId)) return
            out.add(
                EpisodeEntity(
                    id = uniqueId,
                    serverId = serverId,
                    seriesId = seriesId,
                    seasonNumber = resolvedSeason,
                    episodeNumber = epNum,
                    title = title,
                    overview = epInfo?.cleanStr("plot").orEmpty(),
                    durationMinutes = (epInfo?.cleanInt("duration_secs", 2700) ?: 2700) / 60,
                    streamUrl = resolvedEpUrl,
                    stillUrl = epInfo?.cleanStr("movie_image").orEmpty(),
                    qualityLabel = MediaGroupingUtils.extractQuality(title, ""),
                )
            )
        }

        val episodesElement = root["episodes"]
        when (episodesElement) {
            is JsonObject -> {
                for ((seasonKey, seasonValue) in episodesElement) {
                    val parsedKeyDigits = seasonKey.filter { it.isDigit() }.toIntOrNull() ?: 1
                    when (seasonValue) {
                        is JsonArray -> {
                            seasonValue.forEachIndexed { i, el ->
                                val ep = el as? JsonObject ?: return@forEachIndexed
                                addEpisodeObject(ep, parsedKeyDigits, i)
                            }
                        }
                        is JsonObject -> {
                            var idx = 0
                            for ((_, epEl) in seasonValue) {
                                val ep = epEl as? JsonObject
                                if (ep != null) addEpisodeObject(ep, parsedKeyDigits, idx)
                                idx++
                            }
                        }
                        else -> Unit
                    }
                }
            }
            is JsonArray -> {
                episodesElement.forEachIndexed { i, el ->
                    when (el) {
                        is JsonObject -> addEpisodeObject(el, 1, i)
                        is JsonArray -> {
                            val fallbackSeason = if (i == 0) 1 else i
                            el.forEachIndexed { j, nestedEl ->
                                val nestedEp = nestedEl as? JsonObject ?: return@forEachIndexed
                                addEpisodeObject(nestedEp, fallbackSeason, j)
                            }
                        }
                        else -> Unit
                    }
                }
            }
            else -> Unit
        }

        return out.sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber }, { it.id }))
    }

    suspend fun fetchShortEpg(
        rawServerUrl: String,
        username: String,
        password: String,
        channelId: String,
        streamId: String,
        limit: Int = 4,
    ): List<EpgProgram> = withContext(Dispatchers.IO) {
        try {
            val baseUrl = normalizeBaseUrl(rawServerUrl)
            val encUser = encodeParam(username)
            val encPass = encodeParam(password)
            val url = "$baseUrl/player_api.php?username=$encUser&password=$encPass&action=get_short_epg&stream_id=$streamId&limit=$limit"
            val root = getJsonObject(url) ?: return@withContext emptyList()
            val listings = root.optJSONArray("epg_listings") ?: return@withContext emptyList()
            val out = mutableListOf<EpgProgram>()
            for (i in 0 until listings.length()) {
                val obj = listings.optJSONObject(i) ?: continue
                val rawTitle = decodeMaybeBase64(obj.optString("title"))
                if (rawTitle.isBlank()) continue
                val rawDesc = decodeMaybeBase64(obj.optString("description"))
                val startMs = parseEpgTimestampMs(
                    timestampStr = obj.optString("start_timestamp"),
                    dateStr = obj.optString("start"),
                )
                val endMs = parseEpgTimestampMs(
                    timestampStr = obj.optString("stop_timestamp"),
                    dateStr = obj.optString("end"),
                )
                if (startMs > 0L && endMs > startMs) {
                    val progId = obj.optString("id").ifBlank { "${channelId}_$startMs" }
                    out.add(
                        EpgProgram(
                            id = "${channelId}_$progId",
                            channelId = channelId,
                            title = rawTitle,
                            description = rawDesc,
                            startTimeMs = startMs,
                            endTimeMs = endMs,
                        )
                    )
                }
            }
            out.sortedBy { it.startTimeMs }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun decodeMaybeBase64(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == "null") return ""
        if (trimmed.any { it == ' ' || it in '\u0600'..'\u06FF' }) return trimmed
        return try {
            if (trimmed.length >= 8 && trimmed.length % 4 == 0 && trimmed.matches(Regex("^[A-Za-z0-9+/=]+$"))) {
                val decoded = String(Base64.decode(trimmed, Base64.DEFAULT), Charsets.UTF_8).trim()
                if (decoded.isNotEmpty() && decoded.none { it.isISOControl() && it != '\n' }) decoded else trimmed
            } else {
                trimmed
            }
        } catch (_: Exception) {
            trimmed
        }
    }

    private fun parseEpgTimestampMs(timestampStr: String, dateStr: String): Long {
        val tsNum = timestampStr.trim().toLongOrNull()
        if (tsNum != null && tsNum > 0L) {
            return if (tsNum > 1_000_000_000_000L) tsNum else tsNum * 1000L
        }
        val cleanDate = dateStr.trim()
        if (cleanDate.isNotEmpty() && cleanDate != "null") {
            val patterns = arrayOf("yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm")
            for (pattern in patterns) {
                try {
                    val parsed = SimpleDateFormat(pattern, Locale.US).parse(cleanDate)
                    if (parsed != null) return parsed.time
                } catch (_: Exception) {
                }
            }
        }
        return 0L
    }

    private fun getCategoryMap(url: String, preferredUserAgent: String = IPTV_USER_AGENT): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        streamJsonArrayObjects(url, allowedKeys = CATEGORY_KEYS, preferredUserAgent = preferredUserAgent) { fields ->
            val id = fields["category_id"].orEmpty()
            val name = fields["category_name"].orEmpty()
            if (id.isNotBlank() && name.isNotBlank()) map[id] = name
        }
        return map
    }

    private fun getAuthJsonWithFallback(
        initialBaseUrl: String,
        encUser: String,
        encPass: String,
        isArabic: Boolean = false,
    ): Pair<Triple<String, String, JSONObject>?, String?> {
        val baseCandidates = buildList {
            add(initialBaseUrl)
            if (initialBaseUrl.startsWith("http://")) {
                val hostAndPort = initialBaseUrl.removePrefix("http://")
                when {
                    hostAndPort.endsWith(":80") -> add("https://" + hostAndPort.removeSuffix(":80"))
                    !hostAndPort.contains(":") -> add("https://$hostAndPort")
                }
            }
        }
        val userAgents = (listOf(IPTV_USER_AGENT) + M3U_USER_AGENTS).distinct()
        var lastHttpCode: Int? = null
        var sawCloudflare = false
        var lastException: Exception? = null

        for (candidateBase in baseCandidates) {
            val authUrl = "$candidateBase/player_api.php?username=$encUser&password=$encPass"
            uaLoop@ for (ua in userAgents) {
                try {
                    val req = Request.Builder()
                        .url(authUrl)
                        .header("User-Agent", ua)
                        .header("Accept", "application/json,*/*")
                        .build()
                    NetworkProtectionManager.clientFor(httpClient).newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            lastHttpCode = resp.code
                            if (resp.code == 403 || resp.code == 520 || resp.code == 521 || resp.code == 522) {
                                val snippet = runCatching { resp.body?.string()?.take(400).orEmpty() }.getOrDefault("")
                                if (snippet.contains("cloudflare", ignoreCase = true) ||
                                    resp.header("Server").orEmpty().contains("cloudflare", ignoreCase = true)
                                ) {
                                    sawCloudflare = true
                                }
                            } else if (resp.code == 401 || resp.code == 404) {
                                break@uaLoop
                            }
                            return@use
                        }
                        val body = resp.body?.string()?.trim().orEmpty()
                        if (!body.startsWith("{")) {
                            if (body.contains("cloudflare", ignoreCase = true) || body.contains("<html", ignoreCase = true)) {
                                sawCloudflare = true
                                lastHttpCode = 403
                            }
                            return@use
                        }
                        val json = JSONObject(body)
                        val finalUrl = resp.request.url
                        val finalPort = finalUrl.port
                        val defaultPort = if (finalUrl.scheme == "https") 443 else 80
                        val portPart = if (finalPort > 0 && finalPort != defaultPort) ":$finalPort" else ""
                        val effectiveBase = "${finalUrl.scheme}://${finalUrl.host}$portPart"
                        recordPreferredUserAgentForUrl(candidateBase, ua)
                        recordPreferredUserAgentForUrl(effectiveBase, ua)
                        return Triple(effectiveBase, ua, json) to null
                    }
                } catch (e: Exception) {
                    lastException = e
                }
            }
        }

        val detail = when {
            sawCloudflare -> if (isArabic) {
                "حماية Cloudflare في السيرفر حظرت الوصول من عنوان شبكتك (HTTP ${lastHttpCode ?: 403}). جرّب شبكة أخرى أو VPN خارجي أو ملف M3U محلي."
            } else {
                "Server blocked by Cloudflare WAF (HTTP ${lastHttpCode ?: 403}). Try another network, an external VPN, or a local M3U file."
            }
            lastHttpCode != null -> if (isArabic) {
                "رفض السيرفر الاتصال (HTTP $lastHttpCode). تحقق من رابط السيرفر أو بيانات الاشتراك."
            } else {
                "Server returned HTTP $lastHttpCode. Verify server URL and credentials."
            }
            lastException != null -> lastException.localizedMessage ?: lastException.javaClass.simpleName
            else -> if (isArabic) "استجابة غير صالحة من السيرفر" else "Invalid server response"
        }
        return null to detail
    }

    private fun getJsonObject(url: String): JSONObject? {
        val body = fetchRaw(url) ?: return null
        return try {
            JSONObject(body)
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchRaw(url: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", IPTV_USER_AGENT)
            .build()
        return NetworkProtectionManager.clientFor(httpClient).newCall(req).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    }

    fun cancelPendingRequests() {
        runCatching { sharedDispatcher.cancelAll() }
        runCatching { probeClient.dispatcher.cancelAll() }
        runCatching { seriesInfoClient.dispatcher.cancelAll() }
    }

    fun trimCaches(aggressive: Boolean, evictConnections: Boolean = false) {
        val now = System.currentTimeMillis()
        if (aggressive) {
            recentAuthCache.clear()
            recentVodDetailsCache.clear()
            recentSeriesResultCache.clear()
            if (evictConnections) {
                runCatching { httpClient.connectionPool.evictAll() }
                runCatching { m3uHttpClient.connectionPool.evictAll() }
                runCatching { probeClient.connectionPool.evictAll() }
                runCatching { seriesInfoClient.connectionPool.evictAll() }
            }
        } else {
            recentAuthCache.entries.removeIf { now - it.value.first > 120_000L }
            recentVodDetailsCache.entries.removeIf { now - it.value.first > 120_000L }
            synchronized(recentSeriesResultCache) {
                recentSeriesResultCache.entries.removeIf { now - it.value.first > 300_000L }
            }
        }
    }
}
