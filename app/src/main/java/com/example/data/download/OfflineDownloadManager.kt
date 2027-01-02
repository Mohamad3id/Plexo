package com.example.data.download

import android.content.Context
import android.os.StatFs
import com.example.data.local.OfflineDownloadEntity
import com.example.data.local.PlexoDao
import com.example.model.DownloadStatus
import com.example.player.PlexoPlayerFactory
import com.example.player.StreamPlaybackAttempt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.ConnectionPool
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.Credentials
import okhttp3.Dispatcher
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URI
import java.nio.ByteBuffer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object StorageSpaceHelper {
    const val LOW_STORAGE_WARNING_BYTES: Long = 750L * 1024L * 1024L
    const val MIN_RUNTIME_FREE_BYTES: Long = 64L * 1024L * 1024L

    fun availableBytes(context: Context): Long = runCatching {
        val stat = StatFs(context.filesDir.absolutePath)
        stat.availableBytes.coerceAtLeast(0L)
    }.getOrDefault(Long.MAX_VALUE)

    fun isLowStorage(
        context: Context,
        thresholdBytes: Long = LOW_STORAGE_WARNING_BYTES,
    ): Boolean = availableBytes(context) < thresholdBytes

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe >= 1024L * 1024L * 1024L ->
                String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
            safe >= 1024L * 1024L ->
                String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
            safe >= 1024L ->
                String.format(Locale.US, "%.0f KB", safe / 1024.0)
            else -> "$safe B"
        }
    }
}

data class HlsVariant(
    val url: String,
    val bandwidth: Long,
    val width: Int,
    val height: Int,
)

data class HlsEncryptionKey(
    val method: String,
    val uri: String,
    val ivHex: String?,
)

data class HlsSegment(
    val url: String,
    val sequenceNumber: Long,
    val key: HlsEncryptionKey?,
)

data class ParsedHlsMediaPlaylist(
    val initSegmentUrl: String?,
    val initKey: HlsEncryptionKey?,
    val segments: List<HlsSegment>,
)

object HlsPlaylistParser {
    private val attrRegex = Regex("""([A-Z0-9-]+)=("([^"]*)"|([^,]*))""")

    fun resolveRelativeUrl(baseUrl: String, ref: String): String {
        val trimmed = ref.trim()
        if (trimmed.isBlank()) return trimmed
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }
        return runCatching {
            URI(baseUrl).resolve(trimmed).toString()
        }.getOrElse { trimmed }
    }

    private fun parseAttributes(line: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        attrRegex.findAll(line).forEach { match ->
            val key = match.groupValues[1].uppercase(Locale.ROOT)
            val value = match.groupValues[3].ifEmpty { match.groupValues[4] }.trim()
            result[key] = value
        }
        return result
    }

    /**
     * Picks the best balanced compact HLS variant targeting 480p-720p (~650kbps-2.2Mbps)
     * so offline downloads stay fast and low-size while preserving crisp video and audio.
     */
    fun selectOptimalHlsVariant(masterContent: String, baseUrl: String): HlsVariant? {
        val lines = masterContent.lineSequence().map { it.trim() }.toList()
        val variants = mutableListOf<HlsVariant>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            if (line.startsWith("#EXT-X-STREAM-INF:", ignoreCase = true)) {
                val attrs = parseAttributes(line.substringAfter(':'))
                val bandwidth = attrs["AVERAGE-BANDWIDTH"]?.toLongOrNull()
                    ?: attrs["BANDWIDTH"]?.toLongOrNull()
                    ?: 0L
                val resolution = attrs["RESOLUTION"].orEmpty()
                val resParts = resolution.split('x', 'X')
                val width = resParts.getOrNull(0)?.toIntOrNull() ?: 0
                val height = resParts.getOrNull(1)?.toIntOrNull() ?: 0
                var urlIdx = i + 1
                while (urlIdx < lines.size && (lines[urlIdx].isBlank() || lines[urlIdx].startsWith("#"))) {
                    urlIdx++
                }
                if (urlIdx < lines.size) {
                    val resolved = resolveRelativeUrl(baseUrl, lines[urlIdx])
                    variants.add(
                        HlsVariant(
                            url = resolved,
                            bandwidth = bandwidth,
                            width = width,
                            height = height,
                        )
                    )
                }
                i = urlIdx + 1
            } else {
                i++
            }
        }
        if (variants.isEmpty()) return null

        // Target balanced compact HD (720p / ~1.35 Mbps) for speed + small size + good quality
        val balancedPool = variants.filter { v ->
            val okHeight = v.height == 0 || v.height in 420..760
            val okBw = v.bandwidth == 0L || v.bandwidth in 450_000L..2_600_000L
            okHeight && okBw
        }
        if (balancedPool.isNotEmpty()) {
            return balancedPool.minByOrNull { v ->
                val heightPenalty = if (v.height > 0) kotlin.math.abs(v.height - 720) * 1_500L else 0L
                val bwPenalty = if (v.bandwidth > 0L) kotlin.math.abs(v.bandwidth - 1_400_000L) else 0L
                heightPenalty + bwPenalty
            }
        }

        // Fallback: prefer smallest variant >= 420p, otherwise lowest bitrate available
        val watchable = variants.filter { it.height >= 420 || it.bandwidth >= 450_000L }
        return if (watchable.isNotEmpty()) {
            watchable.minWithOrNull(compareBy({ if (it.height > 0) it.height else Int.MAX_VALUE }, { if (it.bandwidth > 0L) it.bandwidth else Long.MAX_VALUE }))
        } else {
            variants.minByOrNull { if (it.bandwidth > 0L) it.bandwidth else Long.MAX_VALUE }
        }
    }

    fun parseHlsMediaPlaylist(content: String, baseUrl: String): ParsedHlsMediaPlaylist {
        val lines = content.lineSequence().map { it.trim() }.toList()
        var currentKey: HlsEncryptionKey? = null
        var initUrl: String? = null
        var initKey: HlsEncryptionKey? = null
        var mediaSequence = 0L
        var nextSegmentIndex = 0L
        val segments = mutableListOf<HlsSegment>()

        for (line in lines) {
            when {
                line.isBlank() -> continue
                line.startsWith("#EXT-X-MEDIA-SEQUENCE:", ignoreCase = true) -> {
                    mediaSequence = line.substringAfter(':').trim().toLongOrNull() ?: 0L
                }
                line.startsWith("#EXT-X-KEY:", ignoreCase = true) -> {
                    val attrs = parseAttributes(line.substringAfter(':'))
                    val method = attrs["METHOD"]?.uppercase(Locale.ROOT).orEmpty()
                    currentKey = if (method == "AES-128" && !attrs["URI"].isNullOrBlank()) {
                        HlsEncryptionKey(
                            method = method,
                            uri = resolveRelativeUrl(baseUrl, attrs["URI"]!!),
                            ivHex = attrs["IV"],
                        )
                    } else if (method == "NONE") {
                        null
                    } else if (method.isNotBlank()) {
                        HlsEncryptionKey(
                            method = method,
                            uri = attrs["URI"].orEmpty(),
                            ivHex = attrs["IV"],
                        )
                    } else {
                        currentKey
                    }
                }
                line.startsWith("#EXT-X-MAP:", ignoreCase = true) -> {
                    val attrs = parseAttributes(line.substringAfter(':'))
                    val mapUri = attrs["URI"]
                    if (!mapUri.isNullOrBlank()) {
                        initUrl = resolveRelativeUrl(baseUrl, mapUri)
                        initKey = currentKey
                    }
                }
                line.startsWith("#") -> continue
                else -> {
                    segments.add(
                        HlsSegment(
                            url = resolveRelativeUrl(baseUrl, line),
                            sequenceNumber = mediaSequence + nextSegmentIndex,
                            key = currentKey,
                        )
                    )
                    nextSegmentIndex++
                }
            }
        }

        return ParsedHlsMediaPlaylist(
            initSegmentUrl = initUrl,
            initKey = initKey,
            segments = segments,
        )
    }

    fun isMasterPlaylist(content: String): Boolean =
        content.contains("#EXT-X-STREAM-INF:", ignoreCase = true)

    fun isHlsPlaylistContent(content: String): Boolean =
        content.trimStart().startsWith("#EXTM3U", ignoreCase = true)

    fun formatCompactQualityLabel(baseQuality: String, variant: HlsVariant?): String {
        val label = when {
            variant != null && variant.height in 650..780 -> "HD 720p • اقتصادي"
            variant != null && variant.height in 420..649 -> "SD ${variant.height}p • اقتصادي"
            variant != null && variant.height > 780 -> "${variant.height}p"
            variant != null && variant.height in 1..419 -> "${variant.height}p • خفيف"
            baseQuality.isNotBlank() -> baseQuality
            else -> "HD"
        }
        return label
    }
}

private class DownloaderCookieJar : CookieJar {
    private val store = ConcurrentHashMap<String, List<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val existing = store[url.host].orEmpty().associateBy { it.name }.toMutableMap()
        cookies.forEach { existing[it.name] = it }
        store[url.host] = existing.values.toList()
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        return store[url.host].orEmpty().filter { it.expiresAt >= now }
    }
}

private class LowStorageException(val availableBytes: Long) :
    IllegalStateException("Low storage (${StorageSpaceHelper.formatBytes(availableBytes)})")

class OfflineDownloadManager(
    private val context: Context,
    private val dao: PlexoDao,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val reasonPrefs by lazy {
        context.applicationContext.getSharedPreferences(PREFS_REASONS, Context.MODE_PRIVATE)
    }
    private val _failureReasons = MutableStateFlow<Map<String, String>>(loadPersistedReasons())
    val failureReasons: StateFlow<Map<String, String>> = _failureReasons.asStateFlow()

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(DownloaderCookieJar())
        .dispatcher(
            Dispatcher().apply {
                maxRequests = 16
                maxRequestsPerHost = 8
            }
        )
        .connectionPool(ConnectionPool(6, 3, TimeUnit.MINUTES))
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .addInterceptor { chain ->
            val original = chain.request()
            val builder = original.newBuilder()
                .header("Accept", "*/*")
                .header("Accept-Encoding", "identity")
            if (original.header("Authorization") == null && original.url.username.isNotEmpty()) {
                builder.header(
                    "Authorization",
                    Credentials.basic(original.url.username, original.url.password),
                )
            }
            if (original.header("Referer") == null) {
                val origin = buildOrigin(original.url)
                if (origin.isNotBlank()) {
                    builder.header("Referer", "$origin/")
                    builder.header("Origin", origin)
                }
            }
            chain.proceed(builder.build())
        }
        .build()

    private fun buildOrigin(url: HttpUrl): String {
        val defaultPort = if (url.isHttps) 443 else 80
        return if (url.port == defaultPort) {
            "${url.scheme}://${url.host}"
        } else {
            "${url.scheme}://${url.host}:${url.port}"
        }
    }

    private fun loadPersistedReasons(): Map<String, String> = runCatching {
        reasonPrefs.all.entries
            .mapNotNull { (k, v) -> (v as? String)?.takeIf { it.isNotBlank() }?.let { k to it } }
            .toMap()
    }.getOrDefault(emptyMap())

    private fun setFailureReason(downloadId: String, reason: String?) {
        val updated = _failureReasons.value.toMutableMap()
        if (reason.isNullOrBlank()) {
            updated.remove(downloadId)
            reasonPrefs.edit().remove(downloadId).apply()
        } else {
            updated[downloadId] = reason
            reasonPrefs.edit().putString(downloadId, reason).apply()
        }
        _failureReasons.value = updated
    }

    private fun downloadsDir(): File {
        val dir = File(context.filesDir, "plexo_downloads")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun extractExtension(url: String, contentType: String?): String {
        val urlExt = url.substringBefore('?').substringBefore('#')
            .substringAfterLast('/', "")
            .substringAfterLast('.', "")
            .lowercase(Locale.ROOT)
        if (urlExt in setOf("mp4", "mkv", "avi", "mov", "webm", "ts", "flv", "m4v")) {
            return urlExt
        }
        val ct = contentType?.lowercase(Locale.ROOT).orEmpty()
        return when {
            ct.contains("matroska") -> "mkv"
            ct.contains("webm") -> "webm"
            ct.contains("mp2t") -> "ts"
            ct.contains("quicktime") -> "mov"
            else -> "mp4"
        }
    }

    private fun isHtmlOrJson(contentType: String?): Boolean {
        val ct = contentType?.lowercase(Locale.ROOT).orEmpty()
        return ct.contains("text/html") || ct.contains("application/json")
    }

    private fun isHlsHint(url: String, contentType: String?): Boolean {
        val lowerPath = url.substringBefore('?').lowercase(Locale.ROOT)
        val ct = contentType?.lowercase(Locale.ROOT).orEmpty()
        return lowerPath.endsWith(".m3u8") ||
            ct.contains("mpegurl") ||
            ct.contains("application/x-mpegurl")
    }

    private fun buildDownloadAttempts(rawUrl: String, cleanUrl: String): List<StreamPlaybackAttempt> {
        val list = mutableListOf<StreamPlaybackAttempt>()
        val seen = HashSet<String>()

        fun addCandidate(url: String, ua: String) {
            val trimmed = url.trim()
            if (!trimmed.startsWith("http://", true) && !trimmed.startsWith("https://", true)) return
            val key = "$trimmed|$ua"
            if (seen.add(key)) {
                list.add(StreamPlaybackAttempt(trimmed, ua))
            }
        }

        // Start with standard playback attempts generated by PlexoPlayerFactory
        PlexoPlayerFactory.buildPlaybackAttempts(
            streamUrl = cleanUrl,
            isLive = false,
            isOffline = false,
        ).forEach { addCandidate(it.streamUrl, it.userAgent) }

        // Always try the raw unmodified URL as well in case server expects exact query/path
        if (rawUrl.isNotBlank() && rawUrl != cleanUrl) {
            addCandidate(rawUrl, PlexoPlayerFactory.UA_IPTV_SMARTERS)
            addCandidate(rawUrl, PlexoPlayerFactory.UA_VLC)
        }

        // Browser User-Agent fallback for panels/CDNs blocking IPTV UAs
        addCandidate(cleanUrl, UA_CHROME_ANDROID)
        if (rawUrl.isNotBlank() && rawUrl != cleanUrl) {
            addCandidate(rawUrl, UA_CHROME_ANDROID)
        }

        // Alternate container extension fallbacks for VOD streams
        val noQuery = cleanUrl.substringBefore('?')
        val query = if (cleanUrl.contains('?')) "?" + cleanUrl.substringAfter('?') else ""
        val currentExt = noQuery.substringAfterLast('/', "").substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (currentExt in setOf("mp4", "mkv", "avi", "ts", "m3u8")) {
            val stem = noQuery.dropLast(currentExt.length)
            listOf("mp4", "mkv", "ts", "m3u8")
                .filter { it != currentExt }
                .forEach { altExt ->
                    addCandidate("$stem$altExt$query", PlexoPlayerFactory.UA_IPTV_SMARTERS)
                }
        }

        return list
    }

    private fun ensureEnoughSpace(minBytes: Long = StorageSpaceHelper.MIN_RUNTIME_FREE_BYTES) {
        val free = StorageSpaceHelper.availableBytes(context)
        if (free < minBytes) {
            throw LowStorageException(free)
        }
    }

    private fun formatReadableError(error: Exception): String {
        val msg = error.message.orEmpty()
        return when {
            error is LowStorageException ->
                "مساحة التخزين غير كافية (${StorageSpaceHelper.formatBytes(error.availableBytes)})"
            msg.contains("ENOSPC", true) || msg.contains("No space left", true) ->
                "مساحة التخزين ممتلئة على الجهاز"
            msg.contains("HTTP 401", true) -> "غير مصرح بالتحميل من السيرفر (HTTP 401)"
            msg.contains("HTTP 403", true) -> "السيرفر منع التحميل (HTTP 403)"
            msg.contains("HTTP 404", true) -> "الملف غير موجود على السيرفر (HTTP 404)"
            msg.contains("HTTP 429", true) -> "السيرفر مزدحم مؤقتاً (HTTP 429)"
            msg.contains("HTTP 5", true) -> "خطأ مؤقت في السيرفر ($msg)"
            msg.contains("AES", true) || msg.contains("SAMPLE-AES", true) -> "نوع التشفير غير مدعوم للتحميل"
            msg.contains("DASH", true) -> "بث DASH غير مدعوم للتحميل"
            msg.contains("HTML", true) || msg.contains("JSON", true) -> "الرابط يعيد صفحة ويب وليس فيديو"
            msg.contains("timeout", true) || msg.contains("timed out", true) -> "انتهت مهلة الاتصال بالسيرفر"
            msg.isNotBlank() -> msg.take(90)
            else -> "تعذر الاتصال بالسيرفر"
        }
    }

    fun startDownload(
        profileId: Long,
        mediaId: String,
        title: String,
        posterUrl: String,
        sourceUrl: String,
        qualityLabel: String,
    ) {
        val downloadId = "${profileId}_${mediaId.replace(Regex("[^a-zA-Z0-9_]"), "_")}"
        if (activeJobs[downloadId]?.isActive == true) return

        val cleanUrl = PlexoPlayerFactory.sanitizePlayableUrl(sourceUrl, isLive = false)
        val initialExt = extractExtension(cleanUrl, null)
        val initialDest = File(downloadsDir(), "$downloadId.$initialExt")

        val job = scope.launch {
            setFailureReason(downloadId, null)

            if (cleanUrl.isBlank() || (!cleanUrl.startsWith("http://", true) && !cleanUrl.startsWith("https://", true))) {
                setFailureReason(downloadId, "رابط التحميل غير صالح أو فارغ")
                dao.upsertDownload(
                    OfflineDownloadEntity(
                        id = downloadId,
                        profileId = profileId,
                        mediaId = mediaId,
                        title = title,
                        posterUrl = posterUrl,
                        sourceUrl = sourceUrl,
                        localFilePath = initialDest.absolutePath,
                        totalBytes = 0L,
                        downloadedBytes = 0L,
                        status = DownloadStatus.FAILED.name,
                        qualityLabel = qualityLabel,
                    )
                )
                return@launch
            }

            if (StorageSpaceHelper.availableBytes(context) < StorageSpaceHelper.MIN_RUNTIME_FREE_BYTES) {
                val free = StorageSpaceHelper.availableBytes(context)
                setFailureReason(downloadId, "مساحة التخزين غير كافية (${StorageSpaceHelper.formatBytes(free)})")
                dao.upsertDownload(
                    OfflineDownloadEntity(
                        id = downloadId,
                        profileId = profileId,
                        mediaId = mediaId,
                        title = title,
                        posterUrl = posterUrl,
                        sourceUrl = cleanUrl,
                        localFilePath = initialDest.absolutePath,
                        totalBytes = 0L,
                        downloadedBytes = 0L,
                        status = DownloadStatus.FAILED.name,
                        qualityLabel = qualityLabel,
                    )
                )
                return@launch
            }

            dao.upsertDownload(
                OfflineDownloadEntity(
                    id = downloadId,
                    profileId = profileId,
                    mediaId = mediaId,
                    title = title,
                    posterUrl = posterUrl,
                    sourceUrl = cleanUrl,
                    localFilePath = initialDest.absolutePath,
                    totalBytes = 0L,
                    downloadedBytes = 0L,
                    status = DownloadStatus.DOWNLOADING.name,
                    qualityLabel = qualityLabel,
                )
            )

            val attempts = buildDownloadAttempts(sourceUrl, cleanUrl)
                .ifEmpty { listOf(StreamPlaybackAttempt(cleanUrl, PlexoPlayerFactory.UA_IPTV_SMARTERS)) }

            var finalFile = initialDest
            var activeQualityLabel = qualityLabel
            var succeeded = false
            var lastError: Exception? = null
            val hlsTempDir = File(downloadsDir(), "${downloadId}_hls_tmp")
            var tempPartFile: File? = null

            try {
                for (attempt in attempts) {
                    val req = Request.Builder()
                        .url(attempt.streamUrl)
                        .header("User-Agent", attempt.userAgent)
                        .header("Connection", "keep-alive")
                        .build()

                    val attemptWorked = try {
                        com.example.data.network.NetworkProtectionManager.clientFor(httpClient).newCall(req).execute().use { response ->
                            if (!response.isSuccessful) {
                                lastError = IllegalStateException("HTTP ${response.code}")
                                return@use false
                            }
                            val effectiveUrl = response.request.url.toString()
                            val body = response.body ?: run {
                                lastError = IllegalStateException("Empty body")
                                return@use false
                            }
                            val contentType = body.contentType()?.toString()
                            if (contentType?.contains("dash+xml", ignoreCase = true) == true ||
                                effectiveUrl.substringBefore('?').endsWith(".mpd", ignoreCase = true)
                            ) {
                                lastError = IllegalStateException("DASH stream unsupported")
                                return@use false
                            }
                            if (isHtmlOrJson(contentType)) {
                                lastError = IllegalStateException("Received HTML/JSON instead of video")
                                return@use false
                            }

                            // Handle HLS playlist directly if URL or Content-Type signals m3u8
                            if (isHlsHint(effectiveUrl, contentType)) {
                                val playlistText = body.string()
                                val result = downloadHlsVod(
                                    downloadId = downloadId,
                                    profileId = profileId,
                                    mediaId = mediaId,
                                    title = title,
                                    posterUrl = posterUrl,
                                    playlistUrl = effectiveUrl,
                                    playlistText = playlistText,
                                    userAgent = attempt.userAgent,
                                    baseQualityLabel = qualityLabel,
                                    tempDir = hlsTempDir,
                                )
                                finalFile = result.first
                                activeQualityLabel = result.second
                                return@use true
                            }

                            val ext = extractExtension(effectiveUrl, contentType)
                            finalFile = File(downloadsDir(), "$downloadId.$ext")
                            val partFile = File(downloadsDir(), "$downloadId.$ext.part")
                            tempPartFile = partFile

                            val acceptRanges = response.header("Accept-Ranges")
                                ?.contains("bytes", ignoreCase = true) == true
                            val totalLength = body.contentLength().coerceAtLeast(0L)

                            // Peek first bytes to catch masquerading HLS playlists or HTML error pages
                            val rawInput = body.byteStream()
                            val peekBuffer = ByteArray(256)
                            val peekRead = rawInput.read(peekBuffer)
                            if (peekRead <= 0) {
                                lastError = IllegalStateException("Downloaded 0 bytes")
                                return@use false
                            }
                            val peekSample = String(peekBuffer, 0, peekRead, Charsets.UTF_8)
                                .trimStart()
                                .lowercase(Locale.ROOT)
                            if (peekSample.startsWith("<!doctype html") || peekSample.startsWith("<html")) {
                                lastError = IllegalStateException("Received HTML page instead of video")
                                return@use false
                            }
                            if (peekSample.startsWith("#extm3u")) {
                                val rest = rawInput.bufferedReader(Charsets.UTF_8).use { it.readText() }
                                val fullPlaylist = String(peekBuffer, 0, peekRead, Charsets.UTF_8) + rest
                                val result = downloadHlsVod(
                                    downloadId = downloadId,
                                    profileId = profileId,
                                    mediaId = mediaId,
                                    title = title,
                                    posterUrl = posterUrl,
                                    playlistUrl = effectiveUrl,
                                    playlistText = fullPlaylist,
                                    userAgent = attempt.userAgent,
                                    baseQualityLabel = qualityLabel,
                                    tempDir = hlsTempDir,
                                )
                                finalFile = result.first
                                activeQualityLabel = result.second
                                return@use true
                            }

                            // Fast path: 4-way parallel Range download for files >= 4 MB when server supports ranges
                            if (acceptRanges && totalLength >= PARALLEL_MIN_BYTES) {
                                runCatching { response.close() }
                                val parallelOk = downloadParallelRanges(
                                    downloadId = downloadId,
                                    profileId = profileId,
                                    mediaId = mediaId,
                                    title = title,
                                    posterUrl = posterUrl,
                                    url = effectiveUrl,
                                    userAgent = attempt.userAgent,
                                    totalBytes = totalLength,
                                    finalFile = finalFile,
                                    qualityLabel = qualityLabel,
                                    chunkDir = File(downloadsDir(), "${downloadId}_chunks_tmp"),
                                )
                                if (parallelOk) {
                                    tempPartFile = null
                                    return@use true
                                }
                                // Fall back to single-stream download with fresh request + resume
                                val fallbackOk = downloadSingleStreamWithResume(
                                    downloadId = downloadId,
                                    profileId = profileId,
                                    mediaId = mediaId,
                                    title = title,
                                    posterUrl = posterUrl,
                                    url = effectiveUrl,
                                    userAgent = attempt.userAgent,
                                    knownTotal = totalLength,
                                    partFile = partFile,
                                    finalFile = finalFile,
                                    qualityLabel = qualityLabel,
                                )
                                if (fallbackOk) {
                                    tempPartFile = null
                                    return@use true
                                }
                                return@use false
                            }

                            // Standard fast buffered stream (256 KB buffer)
                            val saved = writeStreamWithProgress(
                                downloadId = downloadId,
                                profileId = profileId,
                                mediaId = mediaId,
                                title = title,
                                posterUrl = posterUrl,
                                sourceUrl = effectiveUrl,
                                qualityLabel = qualityLabel,
                                initialBytes = peekBuffer,
                                initialLen = peekRead,
                                inputStream = rawInput,
                                totalLength = totalLength,
                                partFile = partFile,
                                finalFile = finalFile,
                            )
                            if (saved) {
                                tempPartFile = null
                                true
                            } else {
                                // Try resume if server closed early mid-stream
                                val existingBytes = if (partFile.exists()) partFile.length() else 0L
                                if (existingBytes > 0L && (totalLength == 0L || existingBytes < totalLength)) {
                                    val resumed = downloadSingleStreamWithResume(
                                        downloadId = downloadId,
                                        profileId = profileId,
                                        mediaId = mediaId,
                                        title = title,
                                        posterUrl = posterUrl,
                                        url = effectiveUrl,
                                        userAgent = attempt.userAgent,
                                        knownTotal = totalLength,
                                        partFile = partFile,
                                        finalFile = finalFile,
                                        qualityLabel = qualityLabel,
                                    )
                                    if (resumed) {
                                        tempPartFile = null
                                        return@use true
                                    }
                                }
                                lastError = IllegalStateException("Incomplete download")
                                false
                            }
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (lse: LowStorageException) {
                        throw lse
                    } catch (e: Exception) {
                        lastError = e
                        false
                    }

                    if (attemptWorked) {
                        succeeded = true
                        break
                    }
                }

                if (!succeeded) {
                    throw lastError ?: IllegalStateException("All download attempts failed")
                }

                // Clear any old failure reason once complete
                setFailureReason(downloadId, null)
                if (activeQualityLabel != qualityLabel) {
                    // Already persisted inside downloadHlsVod
                }
            } catch (e: CancellationException) {
                runCatching { hlsTempDir.deleteRecursively() }
                dao.upsertDownload(
                    OfflineDownloadEntity(
                        id = downloadId,
                        profileId = profileId,
                        mediaId = mediaId,
                        title = title,
                        posterUrl = posterUrl,
                        sourceUrl = cleanUrl,
                        localFilePath = finalFile.absolutePath,
                        totalBytes = 0L,
                        downloadedBytes = tempPartFile?.takeIf { it.exists() }?.length() ?: 0L,
                        status = DownloadStatus.PAUSED.name,
                        qualityLabel = activeQualityLabel,
                    )
                )
                throw e
            } catch (e: Exception) {
                runCatching { hlsTempDir.deleteRecursively() }
                val reason = formatReadableError(e)
                setFailureReason(downloadId, reason)
                dao.upsertDownload(
                    OfflineDownloadEntity(
                        id = downloadId,
                        profileId = profileId,
                        mediaId = mediaId,
                        title = title,
                        posterUrl = posterUrl,
                        sourceUrl = cleanUrl,
                        localFilePath = finalFile.absolutePath,
                        totalBytes = 0L,
                        downloadedBytes = tempPartFile?.takeIf { it.exists() }?.length() ?: 0L,
                        status = DownloadStatus.FAILED.name,
                        qualityLabel = activeQualityLabel,
                    )
                )
            } finally {
                activeJobs.remove(downloadId)
            }
        }
        activeJobs[downloadId] = job
    }

    private suspend fun writeStreamWithProgress(
        downloadId: String,
        profileId: Long,
        mediaId: String,
        title: String,
        posterUrl: String,
        sourceUrl: String,
        qualityLabel: String,
        initialBytes: ByteArray,
        initialLen: Int,
        inputStream: java.io.InputStream,
        totalLength: Long,
        partFile: File,
        finalFile: File,
    ): Boolean {
        var downloaded = 0L
        var lastReport = 0L
        var lastSpaceCheck = System.currentTimeMillis()

        try {
            inputStream.use { input ->
                BufferedOutputStream(FileOutputStream(partFile), IO_BUFFER_SIZE).use { output ->
                    output.write(initialBytes, 0, initialLen)
                    downloaded += initialLen
                    val buffer = ByteArray(IO_BUFFER_SIZE)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastSpaceCheck > 3_000L) {
                            lastSpaceCheck = now
                            ensureEnoughSpace()
                        }
                        if (now - lastReport > 350L) {
                            lastReport = now
                            dao.upsertDownload(
                                OfflineDownloadEntity(
                                    id = downloadId,
                                    profileId = profileId,
                                    mediaId = mediaId,
                                    title = title,
                                    posterUrl = posterUrl,
                                    sourceUrl = sourceUrl,
                                    localFilePath = finalFile.absolutePath,
                                    totalBytes = totalLength,
                                    downloadedBytes = downloaded,
                                    status = DownloadStatus.DOWNLOADING.name,
                                    qualityLabel = qualityLabel,
                                )
                            )
                        }
                    }
                    output.flush()
                }
            }
        } catch (lse: LowStorageException) {
            throw lse
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            return false
        }

        if (downloaded <= 0L) {
            runCatching { partFile.delete() }
            return false
        }
        if (totalLength > 0L && downloaded < totalLength) {
            return false
        }

        commitPartFile(partFile, finalFile)
        dao.upsertDownload(
            OfflineDownloadEntity(
                id = downloadId,
                profileId = profileId,
                mediaId = mediaId,
                title = title,
                posterUrl = posterUrl,
                sourceUrl = sourceUrl,
                localFilePath = finalFile.absolutePath,
                totalBytes = if (totalLength > 0L) totalLength else downloaded,
                downloadedBytes = downloaded,
                status = DownloadStatus.COMPLETED.name,
                qualityLabel = qualityLabel,
            )
        )
        return true
    }

    private suspend fun downloadParallelRanges(
        downloadId: String,
        profileId: Long,
        mediaId: String,
        title: String,
        posterUrl: String,
        url: String,
        userAgent: String,
        totalBytes: Long,
        finalFile: File,
        qualityLabel: String,
        chunkDir: File,
    ): Boolean {
        runCatching { chunkDir.deleteRecursively() }
        if (!chunkDir.mkdirs() && !chunkDir.exists()) return false

        val partCount = when {
            totalBytes >= 24L * 1024L * 1024L -> 4
            totalBytes >= 10L * 1024L * 1024L -> 3
            else -> 2
        }
        val chunkSize = (totalBytes + partCount - 1) / partCount
        val totalDownloaded = AtomicLong(0L)
        val lastReport = AtomicLong(0L)
        val lastSpaceCheck = AtomicLong(System.currentTimeMillis())

        return try {
            val chunkFiles = coroutineScope {
                (0 until partCount).map { idx ->
                    val start = idx * chunkSize
                    val end = minOf(totalBytes - 1, (idx + 1) * chunkSize - 1)
                    val chunkFile = File(chunkDir, "chunk_$idx.bin")
                    async(Dispatchers.IO) {
                        var attempt = 0
                        var chunkDone = false
                        while (attempt < 3 && !chunkDone) {
                            attempt++
                            val existing = if (chunkFile.exists()) chunkFile.length() else 0L
                            val expected = end - start + 1
                            if (existing == expected) {
                                chunkDone = true
                                break
                            }
                            val rangeStart = start + existing
                            val req = Request.Builder()
                                .url(url)
                                .header("User-Agent", userAgent)
                                .header("Range", "bytes=$rangeStart-$end")
                                .build()
                            try {
                                com.example.data.network.NetworkProtectionManager.clientFor(httpClient).newCall(req).execute().use { resp ->
                                    if (resp.code != 206) {
                                        if (attempt >= 3) throw IllegalStateException("Range rejected HTTP ${resp.code}")
                                        delay(400L * attempt)
                                        return@use
                                    }
                                    val body = resp.body ?: throw IllegalStateException("Empty range body")
                                    body.byteStream().use { input ->
                                        BufferedOutputStream(
                                            FileOutputStream(chunkFile, existing > 0L),
                                            IO_BUFFER_SIZE,
                                        ).use { output ->
                                            val buffer = ByteArray(IO_BUFFER_SIZE)
                                            while (true) {
                                                val read = input.read(buffer)
                                                if (read == -1) break
                                                output.write(buffer, 0, read)
                                                val currentTotal = totalDownloaded.addAndGet(read.toLong())
                                                val now = System.currentTimeMillis()
                                                if (now - lastSpaceCheck.get() > 3_500L) {
                                                    lastSpaceCheck.set(now)
                                                    ensureEnoughSpace()
                                                }
                                                val prev = lastReport.get()
                                                if (now - prev > 350L && lastReport.compareAndSet(prev, now)) {
                                                    dao.upsertDownload(
                                                        OfflineDownloadEntity(
                                                            id = downloadId,
                                                            profileId = profileId,
                                                            mediaId = mediaId,
                                                            title = title,
                                                            posterUrl = posterUrl,
                                                            sourceUrl = url,
                                                            localFilePath = finalFile.absolutePath,
                                                            totalBytes = totalBytes,
                                                            downloadedBytes = currentTotal.coerceAtMost(totalBytes),
                                                            status = DownloadStatus.DOWNLOADING.name,
                                                            qualityLabel = qualityLabel,
                                                        )
                                                    )
                                                }
                                            }
                                            output.flush()
                                        }
                                    }
                                    if (chunkFile.length() >= expected) {
                                        chunkDone = true
                                    }
                                }
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (lse: LowStorageException) {
                                throw lse
                            } catch (_: Exception) {
                                if (attempt < 3) delay(450L * attempt)
                            }
                        }
                        if (!chunkDone) throw IllegalStateException("Chunk $idx incomplete")
                        chunkFile
                    }
                }.awaitAll()
            }

            ensureEnoughSpace()
            val tempMerged = File(downloadsDir(), "${downloadId}.merge.part")
            BufferedOutputStream(FileOutputStream(tempMerged), IO_BUFFER_SIZE).use { output ->
                val buffer = ByteArray(IO_BUFFER_SIZE)
                for (cf in chunkFiles) {
                    FileInputStream(cf).use { input ->
                        while (true) {
                            val r = input.read(buffer)
                            if (r == -1) break
                            output.write(buffer, 0, r)
                        }
                    }
                }
                output.flush()
            }
            val mergedSize = tempMerged.length()
            if (mergedSize <= 0L) {
                runCatching { tempMerged.delete() }
                return false
            }
            commitPartFile(tempMerged, finalFile)
            runCatching { chunkDir.deleteRecursively() }

            dao.upsertDownload(
                OfflineDownloadEntity(
                    id = downloadId,
                    profileId = profileId,
                    mediaId = mediaId,
                    title = title,
                    posterUrl = posterUrl,
                    sourceUrl = url,
                    localFilePath = finalFile.absolutePath,
                    totalBytes = mergedSize,
                    downloadedBytes = mergedSize,
                    status = DownloadStatus.COMPLETED.name,
                    qualityLabel = qualityLabel,
                )
            )
            true
        } catch (ce: CancellationException) {
            runCatching { chunkDir.deleteRecursively() }
            throw ce
        } catch (lse: LowStorageException) {
            runCatching { chunkDir.deleteRecursively() }
            throw lse
        } catch (_: Exception) {
            runCatching { chunkDir.deleteRecursively() }
            false
        }
    }

    private suspend fun downloadSingleStreamWithResume(
        downloadId: String,
        profileId: Long,
        mediaId: String,
        title: String,
        posterUrl: String,
        url: String,
        userAgent: String,
        knownTotal: Long,
        partFile: File,
        finalFile: File,
        qualityLabel: String,
    ): Boolean {
        var totalLength = knownTotal
        var lastReport = 0L
        var lastSpaceCheck = System.currentTimeMillis()

        repeat(3) { retryIdx ->
            val existing = if (partFile.exists()) partFile.length() else 0L
            val reqBuilder = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Connection", "keep-alive")
            if (existing > 0L) {
                reqBuilder.header("Range", "bytes=$existing-")
            }
            try {
                com.example.data.network.NetworkProtectionManager.clientFor(httpClient).newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 206) {
                        if (resp.code == 416 && existing > 0L && (totalLength == 0L || existing >= totalLength)) {
                            commitPartFile(partFile, finalFile)
                            dao.upsertDownload(
                                OfflineDownloadEntity(
                                    id = downloadId,
                                    profileId = profileId,
                                    mediaId = mediaId,
                                    title = title,
                                    posterUrl = posterUrl,
                                    sourceUrl = url,
                                    localFilePath = finalFile.absolutePath,
                                    totalBytes = existing,
                                    downloadedBytes = existing,
                                    status = DownloadStatus.COMPLETED.name,
                                    qualityLabel = qualityLabel,
                                )
                            )
                            return true
                        }
                        if (retryIdx == 2) return false
                        delay(500L * (retryIdx + 1))
                        return@use
                    }
                    val body = resp.body ?: return@use
                    val append = resp.code == 206 && existing > 0L
                    val bodyLen = body.contentLength().coerceAtLeast(0L)
                    if (bodyLen > 0L) {
                        totalLength = if (append) existing + bodyLen else bodyLen
                    }
                    var downloaded = if (append) existing else 0L
                    body.byteStream().use { input ->
                        BufferedOutputStream(FileOutputStream(partFile, append), IO_BUFFER_SIZE).use { output ->
                            val buffer = ByteArray(IO_BUFFER_SIZE)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastSpaceCheck > 3_000L) {
                                    lastSpaceCheck = now
                                    ensureEnoughSpace()
                                }
                                if (now - lastReport > 350L) {
                                    lastReport = now
                                    dao.upsertDownload(
                                        OfflineDownloadEntity(
                                            id = downloadId,
                                            profileId = profileId,
                                            mediaId = mediaId,
                                            title = title,
                                            posterUrl = posterUrl,
                                            sourceUrl = url,
                                            localFilePath = finalFile.absolutePath,
                                            totalBytes = totalLength,
                                            downloadedBytes = downloaded,
                                            status = DownloadStatus.DOWNLOADING.name,
                                            qualityLabel = qualityLabel,
                                        )
                                    )
                                }
                            }
                            output.flush()
                        }
                    }
                    if (downloaded > 0L && (totalLength == 0L || downloaded >= totalLength)) {
                        commitPartFile(partFile, finalFile)
                        dao.upsertDownload(
                            OfflineDownloadEntity(
                                id = downloadId,
                                profileId = profileId,
                                mediaId = mediaId,
                                title = title,
                                posterUrl = posterUrl,
                                sourceUrl = url,
                                localFilePath = finalFile.absolutePath,
                                totalBytes = if (totalLength > 0L) totalLength else downloaded,
                                downloadedBytes = downloaded,
                                status = DownloadStatus.COMPLETED.name,
                                qualityLabel = qualityLabel,
                            )
                        )
                        return true
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (lse: LowStorageException) {
                throw lse
            } catch (_: Exception) {
                if (retryIdx < 2) delay(600L * (retryIdx + 1))
            }
        }
        return false
    }

    private suspend fun downloadHlsVod(
        downloadId: String,
        profileId: Long,
        mediaId: String,
        title: String,
        posterUrl: String,
        playlistUrl: String,
        playlistText: String,
        userAgent: String,
        baseQualityLabel: String,
        tempDir: File,
    ): Pair<File, String> {
        if (!HlsPlaylistParser.isHlsPlaylistContent(playlistText)) {
            throw IllegalStateException("Invalid HLS playlist")
        }

        var mediaPlaylistUrl = playlistUrl
        var mediaPlaylistText = playlistText
        var chosenVariant: HlsVariant? = null

        if (HlsPlaylistParser.isMasterPlaylist(playlistText)) {
            val variant = HlsPlaylistParser.selectOptimalHlsVariant(playlistText, playlistUrl)
                ?: throw IllegalStateException("No playable HLS variant found")
            chosenVariant = variant
            mediaPlaylistUrl = variant.url
            val varReq = Request.Builder()
                .url(mediaPlaylistUrl)
                .header("User-Agent", userAgent)
                .build()
            mediaPlaylistText = com.example.data.network.NetworkProtectionManager.clientFor(httpClient).newCall(varReq).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                resp.body?.string().orEmpty()
            }
        }

        val parsed = HlsPlaylistParser.parseHlsMediaPlaylist(mediaPlaylistText, mediaPlaylistUrl)
        if (parsed.segments.isEmpty()) {
            throw IllegalStateException("HLS playlist contains 0 segments")
        }

        // Verify encryption keys are supported
        val unsupportedKey = parsed.segments.firstOrNull { it.key != null && it.key.method != "AES-128" }
        if (unsupportedKey != null) {
            throw IllegalStateException("Unsupported encryption: ${unsupportedKey.key?.method}")
        }

        val compactQuality = HlsPlaylistParser.formatCompactQualityLabel(baseQualityLabel, chosenVariant)
        val outExt = if (parsed.initSegmentUrl != null) "mp4" else "ts"
        val finalFile = File(downloadsDir(), "$downloadId.$outExt")

        runCatching { tempDir.deleteRecursively() }
        tempDir.mkdirs()

        // Cache AES-128 keys once per unique URI
        val keyCache = ConcurrentHashMap<String, ByteArray>()
        suspend fun getKeyBytes(key: HlsEncryptionKey): ByteArray {
            keyCache[key.uri]?.let { return it }
            val keyReq = Request.Builder()
                .url(key.uri)
                .header("User-Agent", userAgent)
                .build()
            val bytes = com.example.data.network.NetworkProtectionManager.clientFor(httpClient).newCall(keyReq).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("Key HTTP ${resp.code}")
                resp.body?.bytes() ?: throw IllegalStateException("Empty AES key")
            }
            if (bytes.size != 16) throw IllegalStateException("Invalid AES-128 key length")
            keyCache[key.uri] = bytes
            return bytes
        }

        // Optional fMP4 init segment
        var initFile: File? = null
        if (!parsed.initSegmentUrl.isNullOrBlank()) {
            val initBytes = fetchAndDecryptSegment(
                url = parsed.initSegmentUrl,
                userAgent = userAgent,
                key = parsed.initKey,
                sequenceNumber = 0L,
                getKeyBytes = ::getKeyBytes,
            )
            initFile = File(tempDir, "init.mp4")
            initFile.writeBytes(initBytes)
        }

        val totalSegments = parsed.segments.size
        val completedSegments = AtomicLong(0L)
        val totalBytesDownloaded = AtomicLong(initFile?.length() ?: 0L)
        val lastReport = AtomicLong(0L)
        val lastSpaceCheck = AtomicLong(System.currentTimeMillis())
        val semaphore = Semaphore(4)

        val segmentFiles = coroutineScope {
            parsed.segments.mapIndexed { idx, segment ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val segFile = File(tempDir, String.format(Locale.US, "seg_%06d.bin", idx))
                        var saved = false
                        var lastSegErr: Exception? = null
                        repeat(3) { retryIdx ->
                            if (saved) return@repeat
                            try {
                                val bytes = fetchAndDecryptSegment(
                                    url = segment.url,
                                    userAgent = userAgent,
                                    key = segment.key,
                                    sequenceNumber = segment.sequenceNumber,
                                    getKeyBytes = ::getKeyBytes,
                                )
                                segFile.writeBytes(bytes)
                                val bytesNow = totalBytesDownloaded.addAndGet(bytes.size.toLong())
                                val segsDone = completedSegments.incrementAndGet()
                                val now = System.currentTimeMillis()
                                if (now - lastSpaceCheck.get() > 3_000L) {
                                    lastSpaceCheck.set(now)
                                    ensureEnoughSpace()
                                }
                                val prev = lastReport.get()
                                if (now - prev > 350L && lastReport.compareAndSet(prev, now)) {
                                    val estimatedTotal = if (segsDone > 0L) {
                                        (bytesNow.toDouble() / segsDone.toDouble() * totalSegments.toDouble()).toLong()
                                    } else {
                                        0L
                                    }
                                    dao.upsertDownload(
                                        OfflineDownloadEntity(
                                            id = downloadId,
                                            profileId = profileId,
                                            mediaId = mediaId,
                                            title = title,
                                            posterUrl = posterUrl,
                                            sourceUrl = playlistUrl,
                                            localFilePath = finalFile.absolutePath,
                                            totalBytes = estimatedTotal.coerceAtLeast(bytesNow),
                                            downloadedBytes = bytesNow,
                                            status = DownloadStatus.DOWNLOADING.name,
                                            qualityLabel = compactQuality,
                                        )
                                    )
                                }
                                saved = true
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (lse: LowStorageException) {
                                throw lse
                            } catch (e: Exception) {
                                lastSegErr = e
                                if (retryIdx < 2) delay(350L * (retryIdx + 1))
                            }
                        }
                        if (!saved) {
                            throw lastSegErr ?: IllegalStateException("Segment $idx failed")
                        }
                        segFile
                    }
                }
            }.awaitAll()
        }

        ensureEnoughSpace()
        val tempMerged = File(downloadsDir(), "$downloadId.$outExt.part")
        BufferedOutputStream(FileOutputStream(tempMerged), IO_BUFFER_SIZE).use { output ->
            val buffer = ByteArray(IO_BUFFER_SIZE)
            if (initFile != null && initFile.exists()) {
                FileInputStream(initFile).use { input ->
                    while (true) {
                        val r = input.read(buffer)
                        if (r == -1) break
                        output.write(buffer, 0, r)
                    }
                }
            }
            for (sf in segmentFiles) {
                FileInputStream(sf).use { input ->
                    while (true) {
                        val r = input.read(buffer)
                        if (r == -1) break
                        output.write(buffer, 0, r)
                    }
                }
            }
            output.flush()
        }

        val finalSize = tempMerged.length()
        if (finalSize <= 0L) {
            runCatching { tempMerged.delete() }
            runCatching { tempDir.deleteRecursively() }
            throw IllegalStateException("Merged HLS output is empty")
        }

        commitPartFile(tempMerged, finalFile)
        runCatching { tempDir.deleteRecursively() }

        dao.upsertDownload(
            OfflineDownloadEntity(
                id = downloadId,
                profileId = profileId,
                mediaId = mediaId,
                title = title,
                posterUrl = posterUrl,
                sourceUrl = playlistUrl,
                localFilePath = finalFile.absolutePath,
                totalBytes = finalSize,
                downloadedBytes = finalSize,
                status = DownloadStatus.COMPLETED.name,
                qualityLabel = compactQuality,
            )
        )
        return finalFile to compactQuality
    }

    private suspend fun fetchAndDecryptSegment(
        url: String,
        userAgent: String,
        key: HlsEncryptionKey?,
        sequenceNumber: Long,
        getKeyBytes: suspend (HlsEncryptionKey) -> ByteArray,
    ): ByteArray {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .build()
        val raw = com.example.data.network.NetworkProtectionManager.clientFor(httpClient).newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("Segment HTTP ${resp.code}")
            resp.body?.bytes() ?: throw IllegalStateException("Empty segment body")
        }
        if (key == null) return raw
        val keyBytes = getKeyBytes(key)
        val ivBytes = buildAesIv(key.ivHex, sequenceNumber)
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(ivBytes))
        return cipher.doFinal(raw)
    }

    private fun buildAesIv(ivHex: String?, sequenceNumber: Long): ByteArray {
        if (!ivHex.isNullOrBlank()) {
            val clean = ivHex.trim().removePrefix("0x").removePrefix("0X").padStart(32, '0')
            if (clean.length >= 32) {
                val out = ByteArray(16)
                for (i in 0 until 16) {
                    val hi = clean[i * 2].digitToIntOrNull(16) ?: 0
                    val lo = clean[i * 2 + 1].digitToIntOrNull(16) ?: 0
                    out[i] = ((hi shl 4) or lo).toByte()
                }
                return out
            }
        }
        return ByteBuffer.allocate(16).putLong(8, sequenceNumber).array()
    }

    private fun commitPartFile(partFile: File, finalFile: File) {
        if (finalFile.exists()) runCatching { finalFile.delete() }
        if (!partFile.renameTo(finalFile)) {
            partFile.copyTo(finalFile, overwrite = true)
            runCatching { partFile.delete() }
        }
    }

    fun retryDownload(download: OfflineDownloadEntity) {
        startDownload(
            profileId = download.profileId,
            mediaId = download.mediaId,
            title = download.title,
            posterUrl = download.posterUrl,
            sourceUrl = download.sourceUrl,
            qualityLabel = download.qualityLabel,
        )
    }

    suspend fun removeDownload(download: OfflineDownloadEntity) {
        activeJobs[download.id]?.cancel()
        activeJobs.remove(download.id)
        setFailureReason(download.id, null)
        runCatching { File(download.localFilePath).delete() }
        runCatching { File(download.localFilePath + ".part").delete() }
        runCatching { File(downloadsDir(), "${download.id}_hls_tmp").deleteRecursively() }
        runCatching { File(downloadsDir(), "${download.id}_chunks_tmp").deleteRecursively() }
        dao.deleteDownload(download.id)
    }

    fun cancelAllForExit() {
        val jobs = activeJobs.values.toList()
        activeJobs.clear()
        jobs.forEach { runCatching { it.cancel() } }
        runCatching { httpClient.dispatcher.cancelAll() }
    }

    companion object {
        private const val PREFS_REASONS = "plexo_download_reasons"
        private const val IO_BUFFER_SIZE = 256 * 1024
        private const val PARALLEL_MIN_BYTES = 4L * 1024L * 1024L
        private const val UA_CHROME_ANDROID =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
    }
}
