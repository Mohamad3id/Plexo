package com.example.player

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import com.example.data.network.MediaGroupingUtils
import com.example.data.network.XtreamClient
import com.example.model.PlayerEngineMode
import java.util.Locale
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultAllocator
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import okhttp3.ConnectionPool
import okhttp3.Credentials
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

data class TrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String,
    val isSelected: Boolean,
)

data class VideoTrackInfo(
    val groupIndex: Int,
    val trackIndex: Int,
    val width: Int,
    val height: Int,
    val bitrateBps: Int,
    val codec: String,
    val fps: Float,
    val label: String,
    val isSelected: Boolean,
)

data class PlayerTelemetry(
    val resolutionLabel: String = "",
    val bitrateMbps: String = "",
    val codecLabel: String = "",
    val width: Int = 0,
    val height: Int = 0,
    val fps: Float = 0f,
)

data class PlayerTuningSpec(
    val ultra4kMode: Boolean,
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val playbackBufferMs: Int,
    val rebufferBufferMs: Int,
    val backBufferMs: Int,
    val targetBufferBytes: Int,
    val maxRetryCount: Int,
    val liveTargetOffsetMs: Long,
    val connectTimeoutSec: Long,
    val readTimeoutSec: Long,
    val maxRequests: Int,
    val maxRequestsPerHost: Int,
    val preferredVideoMimeTypes: List<String>,
)

enum class QualityCap(val label: String, val maxWidth: Int, val maxHeight: Int) {
    AUTO("Auto", Int.MAX_VALUE, Int.MAX_VALUE),
    UHD_8K("8K UHD", 7680, 4320),
    UHD_4K("4K UHD", 3840, 2160),
    FHD_1080("1080p FHD", 1920, 1080),
    HD_720("720p HD", 1280, 720),
    SD_480("480p SD", 854, 480),
}

data class StreamPlaybackAttempt(
    val streamUrl: String,
    val userAgent: String,
)

class PlexoPlayerController(
    val player: ExoPlayer,
    private val userAgentRef: AtomicReference<String>,
    private val dispatcher: Dispatcher? = null,
    private val connectionPool: ConnectionPool? = null,
    private val ownsHttpResources: Boolean = false,
) {
    fun setUserAgent(userAgent: String) {
        userAgentRef.set(userAgent)
    }

    fun release() {
        runCatching {
            player.playWhenReady = false
            player.stop()
            player.clearMediaItems()
            player.release()
        }
        if (ownsHttpResources) {
            val d = dispatcher
            val p = connectionPool
            if (d != null || p != null) {
                Thread({
                    runCatching { d?.cancelAll() }
                    runCatching { d?.executorService?.shutdown() }
                    runCatching { p?.evictAll() }
                }, "plexo-player-cleanup").apply {
                    isDaemon = true
                    start()
                }
            }
        }
    }
}

data class PlaybackRecoveryDecision(
    val nextAttemptIndex: Int?,
    val reconnectLoop: Boolean,
    val delayMs: Long,
)

@OptIn(UnstableApi::class)
object PlexoPlayerFactory {
    const val UA_IPTV_SMARTERS = "IPTVSmartersPlayer"
    const val UA_VLC = "VLC/3.0.20 LibVLC/3.0.20"
    const val UA_TIVIMATE = "TiviMate/4.7.0"
    const val UA_LAVF = "Lavf/60.3.100"
    const val UA_ANDROID_DALVIK = "Dalvik/2.1.0 (Linux; U; Android 14)"

    val NON_RETRYABLE_HTTP_CODES: Set<Int> = setOf(401, 403, 404, 405, 410, 451)
    val TRANSIENT_SERVER_HTTP_CODES: Set<Int> = setOf(429, 500, 502, 503, 504)

    fun buildTuningSpec(ultra4kMode: Boolean): PlayerTuningSpec =
        buildTuningSpecForRamTier(
            ultra4kMode = ultra4kMode,
            isLowRam = false,
            memoryClassMb = 384,
        )

    fun buildTuningSpec(context: Context, ultra4kMode: Boolean): PlayerTuningSpec {
        val am = runCatching {
            context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        }.getOrNull()
        val isLowRam = am?.isLowRamDevice == true
        val memoryClassMb = am?.memoryClass ?: 256
        return buildTuningSpecForRamTier(
            ultra4kMode = ultra4kMode,
            isLowRam = isLowRam,
            memoryClassMb = memoryClassMb,
        )
    }

    fun buildTuningSpecForRamTier(
        ultra4kMode: Boolean,
        isLowRam: Boolean,
        memoryClassMb: Int,
    ): PlayerTuningSpec {
        val isHighRam = !isLowRam && memoryClassMb >= 384
        val isMidRam = !isLowRam && memoryClassMb >= 192
        return if (ultra4kMode) {
            PlayerTuningSpec(
                ultra4kMode = true,
                minBufferMs = when {
                    isHighRam -> 12_000
                    isMidRam -> 10_000
                    else -> 6_000
                },
                maxBufferMs = when {
                    isHighRam -> 36_000
                    isMidRam -> 26_000
                    else -> 16_000
                },
                playbackBufferMs = 650,
                rebufferBufferMs = 2_200,
                backBufferMs = if (isLowRam) 2_000 else 6_000,
                targetBufferBytes = when {
                    isHighRam -> 28 * 1024 * 1024
                    isMidRam -> 18 * 1024 * 1024
                    else -> 9 * 1024 * 1024
                },
                maxRetryCount = 8,
                liveTargetOffsetMs = 3_000L,
                connectTimeoutSec = 5L,
                readTimeoutSec = 24L,
                maxRequests = if (isHighRam) 28 else if (isMidRam) 16 else 8,
                maxRequestsPerHost = if (isHighRam) 12 else if (isMidRam) 6 else 4,
                preferredVideoMimeTypes = listOf(
                    MimeTypes.VIDEO_H265,
                    MimeTypes.VIDEO_AV1,
                    MimeTypes.VIDEO_VP9,
                    MimeTypes.VIDEO_H264,
                ),
            )
        } else {
            PlayerTuningSpec(
                ultra4kMode = false,
                minBufferMs = when {
                    isHighRam -> 10_000
                    isMidRam -> 9_000
                    else -> 5_500
                },
                maxBufferMs = when {
                    isHighRam -> 32_000
                    isMidRam -> 24_000
                    else -> 14_000
                },
                playbackBufferMs = 750,
                rebufferBufferMs = 2_400,
                backBufferMs = if (isLowRam) 1_500 else 3_000,
                targetBufferBytes = when {
                    isHighRam -> 22 * 1024 * 1024
                    isMidRam -> 16 * 1024 * 1024
                    else -> 7 * 1024 * 1024
                },
                maxRetryCount = 4,
                liveTargetOffsetMs = 3_500L,
                connectTimeoutSec = 5L,
                readTimeoutSec = 20L,
                maxRequests = if (isLowRam) 8 else 28,
                maxRequestsPerHost = if (isLowRam) 4 else 12,
                preferredVideoMimeTypes = listOf(
                    MimeTypes.VIDEO_H264,
                    MimeTypes.VIDEO_H265,
                    MimeTypes.VIDEO_AV1,
                    MimeTypes.VIDEO_VP9,
                ),
            )
        }
    }

    fun resolveOptimalEngine(
        preferredEngine: PlayerEngineMode,
        qualityLabel: String,
        title: String,
        categoryName: String,
        streamUrl: String,
        isLive: Boolean,
        isOffline: Boolean = false,
    ): PlayerEngineMode {
        if (preferredEngine != PlayerEngineMode.AUTO) return preferredEngine

        val lowerUrl = streamUrl.trim().lowercase(java.util.Locale.ROOT)
        val combinedMeta = "$qualityLabel $title $categoryName $lowerUrl".lowercase(java.util.Locale.ROOT)

        // Legacy/exotic protocols & containers where LibVLC demuxing/codecs outperform Media3
        val legacyVlcSchemes = listOf("rtmp://", "rtmps://", "rtsp://", "mms://", "udp://", "rtp://")
        val legacyVlcExts = listOf(".avi", ".flv", ".wmv", ".rmvb", ".divx", ".vob", ".mpg", ".mpeg", ".m2ts", ".asf")
        if (legacyVlcSchemes.any { lowerUrl.startsWith(it) } ||
            legacyVlcExts.any { lowerUrl.substringBefore('?').endsWith(it) }
        ) {
            return PlayerEngineMode.VLC
        }

        // Ultra-high resolution / HDR / HEVC / AV1 streams -> Ultra 4K Hardware Pipeline
        val ultraTokens = listOf(
            "8k", "4320", "4k", "2160", "uhd", "ultra hd", "ultrahd",
            "hdr10", "hdr+", "dolby vision", "dovi", "hevc", "h265", "h.265", "x265", "av1"
        )
        val isUltraResolution = ultraTokens.any { token ->
            when (token) {
                "4k", "8k", "av1" -> Regex("(^|[^a-z0-9])$token([^a-z0-9]|$)").containsMatchIn(combinedMeta)
                else -> combinedMeta.contains(token)
            }
        }
        if (isUltraResolution) {
            return PlayerEngineMode.ULTRA_4K
        }

        // Standard FHD 1080p, HD 720p, SD, and Live IPTV HLS/TS -> Fast-Start ExoPlayer
        return PlayerEngineMode.EXOPLAYER
    }

    fun create(context: Context, ultra4kMode: Boolean = false): ExoPlayer =
        createController(context, ultra4kMode).player

    // Shared HTTP pool keeps DNS/TCP/TLS connections warm across preview -> fullscreen and channel zapping
    private val sharedDispatcher: Dispatcher by lazy {
        Dispatcher().apply {
            maxRequests = 40
            maxRequestsPerHost = 16
        }
    }
    private val sharedConnectionPool: ConnectionPool by lazy {
        ConnectionPool(16, 5, TimeUnit.MINUTES)
    }
    private val baseOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .cookieJar(XtreamClient.sharedCookieJar)
            .dispatcher(sharedDispatcher)
            .connectionPool(sharedConnectionPool)
            .writeTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    // Remembers the last proven-working live stream format (.m3u8 vs .ts vs raw) and User-Agent per server host
    // so subsequent channel zaps connect immediately on the winning endpoint without wasting seconds on dead fallbacks.
    private data class PreferredLiveProfile(val ext: String, val userAgent: String)
    private val preferredLiveProfileByHost = ConcurrentHashMap<String, PreferredLiveProfile>()

    private fun extractHostKey(url: String): String {
        val afterScheme = url.substringAfter("://", "")
        if (afterScheme.isEmpty()) return ""
        return afterScheme.substringBefore('/').substringBefore('?').lowercase(Locale.ROOT)
    }

    private fun extractLiveExtKey(url: String): String {
        val path = url.substringBefore('?').substringBefore('#').lowercase(Locale.ROOT)
        return when {
            path.endsWith(".m3u8") -> "m3u8"
            path.endsWith(".ts") -> "ts"
            else -> "raw"
        }
    }

    fun rememberLivePlaybackSuccess(attempt: StreamPlaybackAttempt) {
        val host = extractHostKey(attempt.streamUrl)
        if (host.isEmpty()) return
        preferredLiveProfileByHost[host] = PreferredLiveProfile(
            ext = extractLiveExtKey(attempt.streamUrl),
            userAgent = attempt.userAgent,
        )
    }

    fun createController(
        context: Context,
        ultra4kMode: Boolean = false,
        isPreview: Boolean = false,
        isLive: Boolean = isPreview,
    ): PlexoPlayerController {
        val activeUserAgent = AtomicReference(UA_IPTV_SMARTERS)
        val rawSpec = buildTuningSpec(context, ultra4kMode && !isPreview)
        val amPreview = runCatching {
            context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        }.getOrNull()
        val isLowRamPreview = amPreview?.isLowRamDevice == true || (amPreview?.memoryClass ?: 256) <= 192
        val spec = when {
            isPreview -> rawSpec.copy(
                ultra4kMode = false,
                minBufferMs = if (isLowRamPreview) 4_000 else 6_000,
                maxBufferMs = if (isLowRamPreview) 12_000 else 18_000,
                playbackBufferMs = 350,
                rebufferBufferMs = 1_400,
                backBufferMs = if (isLowRamPreview) 1_000 else 1_500,
                targetBufferBytes = if (isLowRamPreview) 6 * 1024 * 1024 else 10 * 1024 * 1024,
                maxRetryCount = 2,
                connectTimeoutSec = 5L,
                readTimeoutSec = 14L,
                maxRequests = if (isLowRamPreview) 6 else 12,
                maxRequestsPerHost = if (isLowRamPreview) 2 else 4,
            )
            isLive -> rawSpec.copy(
                playbackBufferMs = 400,
                rebufferBufferMs = 1_500,
                backBufferMs = if (isLowRamPreview) 1_000 else 2_000,
            )
            else -> rawSpec
        }

        val okHttpClient = com.example.data.network.NetworkProtectionManager.applyTo(
            baseOkHttpClient.newBuilder()
                .connectTimeout(spec.connectTimeoutSec, TimeUnit.SECONDS)
                .readTimeout(spec.readTimeoutSec, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val original = chain.request()
                    val builder = original.newBuilder()
                        .header("User-Agent", activeUserAgent.get())
                        .header("Accept", "*/*")
                    if (original.header("Authorization") == null && original.url.username.isNotEmpty()) {
                        builder.header(
                            "Authorization",
                            Credentials.basic(original.url.username, original.url.password),
                        )
                    }
                    chain.proceed(builder.build())
                }
        ).build()

        val httpFactory = OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent(UA_IPTV_SMARTERS)

        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)

        val renderersFactory = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF)
            .setEnableDecoderFallback(true)

        val am = runCatching {
            context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        }.getOrNull()
        val isLowRam = am?.isLowRamDevice == true
        val memoryClassMb = am?.memoryClass ?: 256

        val trackSelector = DefaultTrackSelector(context).apply {
            val paramBuilder = buildUponParameters()
                .setForceHighestSupportedBitrate(false)
                .setAllowVideoMixedMimeTypeAdaptiveness(true)
                .setAllowVideoNonSeamlessAdaptiveness(true)
                .setAllowAudioMixedMimeTypeAdaptiveness(true)
                .setPreferredVideoMimeTypes(*spec.preferredVideoMimeTypes.toTypedArray())
            if (isPreview && (isLowRam || memoryClassMb <= 192)) {
                paramBuilder.setMaxVideoSize(1280, 720)
            } else if (isPreview || isLowRam || memoryClassMb <= 192) {
                paramBuilder.setMaxVideoSize(1920, 1080)
            } else {
                paramBuilder.setMaxVideoBitrate(Int.MAX_VALUE)
                    .setMaxVideoSize(Int.MAX_VALUE, Int.MAX_VALUE)
            }
            parameters = paramBuilder.build()
        }

        val allocator = DefaultAllocator(true, C.DEFAULT_BUFFER_SEGMENT_SIZE)
        val loadControl = DefaultLoadControl.Builder()
            .setAllocator(allocator)
            .setBufferDurationsMs(
                spec.minBufferMs,
                spec.maxBufferMs,
                spec.playbackBufferMs,
                spec.rebufferBufferMs,
            )
            .setBackBuffer(spec.backBufferMs, true)
            .setTargetBufferBytes(spec.targetBufferBytes)
            // Enforce targetBufferBytes ceiling strictly so high-bitrate 4K/8K streams cannot OOM low-RAM boxes
            .setPrioritizeTimeOverSizeThresholds(false)
            .build()

        val isLiveOrPreview = isLive || isPreview
        val minRetryCount = if (isLiveOrPreview) 1 else spec.maxRetryCount
        val loadErrorPolicy = object : DefaultLoadErrorHandlingPolicy(minRetryCount) {
            override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
                val httpCode = extractHttpResponseCode(loadErrorInfo.exception)
                return computeLoadErrorRetryDelayMs(
                    httpCode = httpCode,
                    errorCount = loadErrorInfo.errorCount,
                    isLiveOrPreview = isLiveOrPreview,
                    maxRetryCount = spec.maxRetryCount,
                )
            }
        }

        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)
            .setLoadErrorHandlingPolicy(loadErrorPolicy)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val exoPlayer = ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(trackSelector)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setHandleAudioBecomingNoisy(true)
            .build()

        return PlexoPlayerController(
            player = exoPlayer,
            userAgentRef = activeUserAgent,
            dispatcher = sharedDispatcher,
            connectionPool = sharedConnectionPool,
            ownsHttpResources = false,
        )
    }

    private val trailingNullExtRegex = Regex("""\.null(?=[?#]|$)""", RegexOption.IGNORE_CASE)

    fun sanitizePlayableUrl(streamUrl: String, isLive: Boolean = false): String {
        val trimmed = streamUrl.trim()
        if (trimmed.isEmpty()) return ""
        val hasNullExt = trimmed.contains(".null", ignoreCase = true)
        val hasSpace = ' ' in trimmed
        if (!hasNullExt && !hasSpace) return trimmed
        val replacementExt = if (isLive) ".m3u8" else ".mp4"
        val cleanedExt = if (hasNullExt) trailingNullExtRegex.replace(trimmed, replacementExt) else trimmed
        return if (hasSpace) cleanedExt.replace(" ", "%20") else cleanedExt
    }

    fun buildMediaItem(
        streamUrl: String,
        isOffline: Boolean,
        isLive: Boolean = false,
        ultra4kMode: Boolean = false,
    ): MediaItem {
        val uri = if (isOffline) {
            Uri.fromFile(File(streamUrl))
        } else {
            Uri.parse(sanitizePlayableUrl(streamUrl, isLive))
        }
        val builder = MediaItem.Builder().setUri(uri)
        if (!isOffline) {
            val lowerPath = uri.path?.lowercase().orEmpty()
            when {
                lowerPath.endsWith(".m3u8") -> builder.setMimeType(MimeTypes.APPLICATION_M3U8)
                lowerPath.endsWith(".mpd") -> builder.setMimeType(MimeTypes.APPLICATION_MPD)
            }
            if (isLive) {
                val spec = buildTuningSpec(ultra4kMode)
                builder.setLiveConfiguration(
                    MediaItem.LiveConfiguration.Builder()
                        .setTargetOffsetMs(spec.liveTargetOffsetMs)
                        .setMinOffsetMs(2_000L)
                        .setMaxOffsetMs(18_000L)
                        .setMinPlaybackSpeed(0.98f)
                        .setMaxPlaybackSpeed(1.02f)
                        .build()
                )
            }
        }
        return builder.build()
    }

    fun buildPlaybackAttempts(
        streamUrl: String,
        isLive: Boolean,
        isOffline: Boolean,
        preferredAuthUserAgent: String? = XtreamClient.getPreferredUserAgentForUrl(streamUrl),
    ): List<StreamPlaybackAttempt> {
        val cleanUrl = if (isOffline) streamUrl.trim() else sanitizePlayableUrl(streamUrl, isLive)
        if (cleanUrl.isEmpty() || isOffline) {
            return listOf(StreamPlaybackAttempt(cleanUrl, UA_IPTV_SMARTERS))
        }

        val candidates = linkedSetOf<StreamPlaybackAttempt>()
        val authUa = preferredAuthUserAgent?.trim()?.takeIf { it.isNotEmpty() }
        if (authUa != null) {
            candidates.add(StreamPlaybackAttempt(cleanUrl, authUa))
        }
        candidates.add(StreamPlaybackAttempt(cleanUrl, UA_IPTV_SMARTERS))
        candidates.add(StreamPlaybackAttempt(cleanUrl, UA_VLC))

        val xtreamLiveRegex = Regex("""^(https?://[^/]+)/live/([^/]+)/([^/]+)/([^/?#]+?)(\.(m3u8|ts))?(\?.*)?$""", RegexOption.IGNORE_CASE)
        val xtreamVodRegex = Regex("""^(https?://[^/]+)/(movie|series)/([^/]+)/([^/]+)/([^/?#]+?)(\.([a-z0-9]{2,5}))?(\?.*)?$""", RegexOption.IGNORE_CASE)

        val liveMatch = xtreamLiveRegex.matchEntire(cleanUrl)
        if (liveMatch != null) {
            val base = liveMatch.groupValues[1]
            val user = liveMatch.groupValues[2]
            val pass = liveMatch.groupValues[3]
            val streamId = liveMatch.groupValues[4]
            val ext = liveMatch.groupValues[6].lowercase()
            val query = liveMatch.groupValues[7]

            if (ext == "m3u8") {
                val tsUrl = "$base/live/$user/$pass/$streamId.ts$query"
                val rawUrl = "$base/$user/$pass/$streamId$query"
                candidates.add(StreamPlaybackAttempt(tsUrl, UA_IPTV_SMARTERS))
                candidates.add(StreamPlaybackAttempt(tsUrl, UA_VLC))
                candidates.add(StreamPlaybackAttempt(rawUrl, UA_IPTV_SMARTERS))
                candidates.add(StreamPlaybackAttempt(rawUrl, UA_LAVF))
            } else {
                val m3u8Url = "$base/live/$user/$pass/$streamId.m3u8$query"
                val rawUrl = "$base/$user/$pass/$streamId$query"
                candidates.add(StreamPlaybackAttempt(m3u8Url, UA_IPTV_SMARTERS))
                candidates.add(StreamPlaybackAttempt(rawUrl, UA_VLC))
            }
        } else {
            val vodMatch = xtreamVodRegex.matchEntire(cleanUrl)
            if (vodMatch != null) {
                val base = vodMatch.groupValues[1]
                val kind = vodMatch.groupValues[2]
                val user = vodMatch.groupValues[3]
                val pass = vodMatch.groupValues[4]
                val vodId = vodMatch.groupValues[5]
                val ext = vodMatch.groupValues[7].lowercase()
                val query = vodMatch.groupValues[8]

                candidates.add(StreamPlaybackAttempt(cleanUrl, UA_LAVF))
                candidates.add(StreamPlaybackAttempt(cleanUrl, UA_ANDROID_DALVIK))
                if (ext != "mp4") {
                    candidates.add(StreamPlaybackAttempt("$base/$kind/$user/$pass/$vodId.mp4$query", UA_IPTV_SMARTERS))
                }
                if (ext != "mkv") {
                    candidates.add(StreamPlaybackAttempt("$base/$kind/$user/$pass/$vodId.mkv$query", UA_VLC))
                }
            } else {
                val bareXtreamRegex = Regex("""^(https?://[^/]+)/([^/]+)/([^/]+)/(\d+)(\.(m3u8|ts))?(\?.*)?$""", RegexOption.IGNORE_CASE)
                val bareMatch = bareXtreamRegex.matchEntire(cleanUrl)
                if (bareMatch != null && isLive) {
                    val base = bareMatch.groupValues[1]
                    val user = bareMatch.groupValues[2]
                    val pass = bareMatch.groupValues[3]
                    val streamId = bareMatch.groupValues[4]
                    val ext = bareMatch.groupValues[6].lowercase()
                    val query = bareMatch.groupValues[7]
                    if (ext != "m3u8") {
                        candidates.add(StreamPlaybackAttempt("$base/live/$user/$pass/$streamId.m3u8$query", UA_IPTV_SMARTERS))
                        candidates.add(StreamPlaybackAttempt("$base/live/$user/$pass/$streamId.ts$query", UA_VLC))
                    } else {
                        candidates.add(StreamPlaybackAttempt("$base/live/$user/$pass/$streamId.ts$query", UA_IPTV_SMARTERS))
                        candidates.add(StreamPlaybackAttempt("$base/$user/$pass/$streamId$query", UA_VLC))
                    }
                }
                candidates.add(StreamPlaybackAttempt(cleanUrl, UA_LAVF))
                candidates.add(StreamPlaybackAttempt(cleanUrl, UA_ANDROID_DALVIK))
                if (isLive && cleanUrl.endsWith(".m3u8", ignoreCase = true)) {
                    candidates.add(StreamPlaybackAttempt(cleanUrl.dropLast(5) + ".ts", UA_IPTV_SMARTERS))
                }
            }
        }

        val ordered = candidates.toList()
        if (isLive) {
            val host = extractHostKey(cleanUrl)
            val preferred = if (host.isNotEmpty()) preferredLiveProfileByHost[host] else null
            if (preferred != null) {
                return ordered.sortedByDescending { attempt ->
                    val extMatches = extractLiveExtKey(attempt.streamUrl) == preferred.ext
                    val uaMatches = attempt.userAgent == preferred.userAgent
                    when {
                        extMatches && uaMatches -> 3
                        extMatches -> 2
                        uaMatches -> 1
                        else -> 0
                    }
                }
            }
        }
        return ordered
    }

    fun extractHttpResponseCode(throwable: Throwable?): Int? {
        var current: Throwable? = throwable
        var depth = 0
        while (current != null && depth < 12) {
            if (current is HttpDataSource.InvalidResponseCodeException) {
                return current.responseCode
            }
            current = current.cause
            depth++
        }
        return null
    }

    fun extractHttpResponseCode(error: PlaybackException): Int? =
        extractHttpResponseCode(error as Throwable)

    fun computeLoadErrorRetryDelayMs(
        httpCode: Int?,
        errorCount: Int,
        isLiveOrPreview: Boolean,
        maxRetryCount: Int = 4,
    ): Long {
        if (httpCode != null && httpCode in NON_RETRYABLE_HTTP_CODES) {
            return C.TIME_UNSET
        }
        if (httpCode != null && httpCode in TRANSIENT_SERVER_HTTP_CODES) {
            // Avoid hammering overloaded/single-connection IPTV servers with rapid retries.
            if (isLiveOrPreview) {
                return if (errorCount <= 1) 1_200L else C.TIME_UNSET
            }
            return if (errorCount <= 2) (1_200L * errorCount).coerceAtMost(3_600L) else C.TIME_UNSET
        }
        val cap = if (isLiveOrPreview) 1 else maxRetryCount.coerceAtLeast(1)
        if (errorCount > cap) return C.TIME_UNSET
        return (600L * errorCount).coerceAtMost(if (isLiveOrPreview) 1_800L else 3_000L)
    }

    /**
     * Decides the next fallback attempt and backoff delay after a playback error.
     * Prevents spamming identical rejected URLs on 401/403/404 and prevents looping
     * indefinitely on non-retryable auth failures.
     */
    fun resolveNextPlaybackRecovery(
        attempts: List<StreamPlaybackAttempt>,
        currentAttemptIndex: Int,
        httpCode: Int?,
        isLive: Boolean,
        liveReconnectCount: Int,
        maxLiveReconnects: Int = 2,
        isCodecOrParseFailure: Boolean = false,
        isNetworkOrHttpFailure: Boolean = true,
        failedUaCountForCurrentUrl: Int = 1,
    ): PlaybackRecoveryDecision {
        val canTryFallback = isCodecOrParseFailure || isNetworkOrHttpFailure
        if (canTryFallback && currentAttemptIndex + 1 < attempts.size) {
            val currentUrl = attempts.getOrNull(currentAttemptIndex)?.streamUrl
            val nextIdx = when {
                httpCode == 404 || httpCode == 410 -> {
                    // Missing resource won't recover with another User-Agent on the exact same URL.
                    ((currentAttemptIndex + 1) until attempts.size).firstOrNull {
                        attempts[it].streamUrl != currentUrl
                    }
                }
                httpCode == 401 || httpCode == 403 -> {
                    // Try at most one alternate User-Agent on the same URL, then move to alternate format (.ts/.m3u8/raw).
                    if (failedUaCountForCurrentUrl >= 2) {
                        ((currentAttemptIndex + 1) until attempts.size).firstOrNull {
                            attempts[it].streamUrl != currentUrl
                        }
                    } else {
                        currentAttemptIndex + 1
                    }
                }
                else -> currentAttemptIndex + 1
            }
            if (nextIdx != null) {
                val delayMs = when {
                    httpCode != null && httpCode in TRANSIENT_SERVER_HTTP_CODES -> 1_100L
                    httpCode == 401 || httpCode == 403 -> 450L
                    isNetworkOrHttpFailure -> 250L
                    else -> 0L
                }
                return PlaybackRecoveryDecision(
                    nextAttemptIndex = nextIdx,
                    reconnectLoop = false,
                    delayMs = delayMs,
                )
            }
        }

        val isNonRetryableAuthOrMissing = httpCode != null && httpCode in NON_RETRYABLE_HTTP_CODES
        if (isLive && !isNonRetryableAuthOrMissing && isNetworkOrHttpFailure && liveReconnectCount < maxLiveReconnects) {
            return PlaybackRecoveryDecision(
                nextAttemptIndex = 0,
                reconnectLoop = true,
                delayMs = (1_500L * (liveReconnectCount + 1)).coerceAtMost(4_500L),
            )
        }

        return PlaybackRecoveryDecision(
            nextAttemptIndex = null,
            reconnectLoop = false,
            delayMs = 0L,
        )
    }

    fun formatPlaybackError(error: PlaybackException, httpCode: Int?, isArabic: Boolean): String {
        return when (httpCode) {
            401 -> if (isArabic) {
                "رفض السيرفر التصريح بتشغيل البث (HTTP 401). قد تكون بيانات الاشتراك منتهية أو غير صحيحة أو أن الحساب مقيّد. تحقق من الاشتراك أو حدّث قائمة السيرفر."
            } else {
                "Playback unauthorized (HTTP 401). Credentials may be expired, invalid, or restricted by the server. Verify your subscription or refresh the server catalog."
            }
            403 -> if (isArabic) {
                "تم حظر الوصول للبث من السيرفر (HTTP 403). حاول تحديث السيرفر أو اختيار نسخة أخرى."
            } else {
                "Access forbidden by stream server (HTTP 403). Try refreshing or selecting another version."
            }
            404 -> if (isArabic) {
                "ملف البث غير متوفر حالياً على السيرفر (HTTP 404)."
            } else {
                "Stream source not found on server (HTTP 404)."
            }
            408, 429 -> if (isArabic) {
                "السيرفر مزدحم أو انتهت مهلة الاتصال (HTTP $httpCode). انتظر لحظة ثم أعد المحاولة."
            } else {
                "Server busy or timed out (HTTP $httpCode). Please wait a moment and retry."
            }
            500, 502, 503, 504 -> if (isArabic) {
                "البث غير متاح مؤقتاً من السيرفر (HTTP $httpCode). قد يكون السيرفر مزدحماً أو تم الوصول للحد الأقصى للاتصالات المتزامنة. أعد المحاولة أو جرّب مشغل VLC."
            } else {
                "Stream temporarily unavailable (HTTP $httpCode). The server may be overloaded or at its max simultaneous connections limit. Retry or try VLC."
            }
            else -> if (isArabic) {
                "تعذر تشغيل البث (${error.errorCodeName}). تأكد من الاتصال وحاول مجدداً."
            } else {
                error.localizedMessage ?: "Playback failed (${error.errorCodeName})"
            }
        }
    }

    fun extractAudioTracks(tracks: Tracks): List<TrackOption> {
        val options = mutableListOf<TrackOption>()
        tracks.groups.forEachIndexed { gIdx, group ->
            if (group.type == C.TRACK_TYPE_AUDIO) {
                for (tIdx in 0 until group.length) {
                    val format = group.getTrackFormat(tIdx)
                    val lang = format.language?.uppercase() ?: "UND"
                    val label = format.label?.takeIf { it.isNotBlank() } ?: "Audio ($lang)"
                    options.add(
                        TrackOption(
                            groupIndex = gIdx,
                            trackIndex = tIdx,
                            label = label,
                            language = lang,
                            isSelected = group.isTrackSelected(tIdx),
                        )
                    )
                }
            }
        }
        return options
    }

    fun extractSubtitleTracks(tracks: Tracks): List<TrackOption> {
        val options = mutableListOf<TrackOption>()
        tracks.groups.forEachIndexed { gIdx, group ->
            if (group.type == C.TRACK_TYPE_TEXT) {
                for (tIdx in 0 until group.length) {
                    val format = group.getTrackFormat(tIdx)
                    val lang = format.language?.uppercase() ?: "SUB"
                    val label = format.label?.takeIf { it.isNotBlank() } ?: "Subtitle ($lang)"
                    options.add(
                        TrackOption(
                            groupIndex = gIdx,
                            trackIndex = tIdx,
                            label = label,
                            language = lang,
                            isSelected = group.isTrackSelected(tIdx),
                        )
                    )
                }
            }
        }
        return options
    }

    fun selectTrack(player: ExoPlayer, trackType: Int, option: TrackOption?) {
        val builder = player.trackSelectionParameters.buildUpon()
        if (option == null) {
            builder.setTrackTypeDisabled(trackType, true)
        } else {
            builder.setTrackTypeDisabled(trackType, false)
            val group = player.currentTracks.groups.getOrNull(option.groupIndex)?.mediaTrackGroup
            if (group != null) {
                builder.setOverrideForType(TrackSelectionOverride(group, option.trackIndex))
            }
        }
        player.trackSelectionParameters = builder.build()
    }

    fun extractVideoTracks(tracks: Tracks): List<VideoTrackInfo> {
        val options = mutableListOf<VideoTrackInfo>()
        tracks.groups.forEachIndexed { gIdx, group ->
            if (group.type == C.TRACK_TYPE_VIDEO) {
                for (tIdx in 0 until group.length) {
                    val format = group.getTrackFormat(tIdx)
                    if (format.width > 0 && format.height > 0 && group.isTrackSupported(tIdx)) {
                        val badge = MediaGroupingUtils.formatVerifiedPosterResolution(format.width, format.height)
                        val codec = format.sampleMimeType?.substringAfter('/')?.uppercase(Locale.US).orEmpty()
                        val fps = format.frameRate.takeIf { it > 0f && it.isFinite() } ?: 0f
                        val label = buildString {
                            append(badge.ifBlank { "${format.height}p" })
                            if (fps >= 1f) append(" • ${fps.toInt()}fps")
                            if (codec.isNotBlank()) append(" • $codec")
                        }
                        options.add(
                            VideoTrackInfo(
                                groupIndex = gIdx,
                                trackIndex = tIdx,
                                width = format.width,
                                height = format.height,
                                bitrateBps = format.bitrate.coerceAtLeast(0),
                                codec = codec,
                                fps = fps,
                                label = label,
                                isSelected = group.isTrackSelected(tIdx),
                            )
                        )
                    }
                }
            }
        }
        return options
            .sortedWith(compareByDescending<VideoTrackInfo> { it.height * it.width }.thenByDescending { it.bitrateBps })
            .distinctBy { "${it.width}x${it.height}_${it.fps.toInt()}" }
    }

    fun selectVideoTrack(player: ExoPlayer, option: VideoTrackInfo) {
        val group = player.currentTracks.groups.getOrNull(option.groupIndex)?.mediaTrackGroup ?: return
        val builder = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
            .clearVideoSizeConstraints()
            .setOverrideForType(TrackSelectionOverride(group, option.trackIndex))
        player.trackSelectionParameters = builder.build()
    }

    fun applyQualityCap(player: ExoPlayer, cap: QualityCap) {
        val builder = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
            .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
        if (cap == QualityCap.AUTO) {
            builder.clearVideoSizeConstraints()
                .setForceHighestSupportedBitrate(false)
        } else {
            builder.setMaxVideoSize(cap.maxWidth, cap.maxHeight)
                .setForceHighestSupportedBitrate(false)
        }
        player.trackSelectionParameters = builder.build()
    }

    fun applyPlaybackSpeed(player: ExoPlayer, speed: Float) {
        player.playbackParameters = PlaybackParameters(speed)
    }

    fun readTelemetry(player: Player): PlayerTelemetry {
        val format = (player as? ExoPlayer)?.videoFormat ?: return PlayerTelemetry()
        val width = format.width.coerceAtLeast(0)
        val height = format.height.coerceAtLeast(0)
        val res = if (width > 0 && height > 0) {
            "${width}x${height} • ${MediaGroupingUtils.formatResolutionLabel(width, height)}"
        } else ""
        val bitrate = if (format.bitrate > 0) String.format(Locale.US, "%.1f Mbps", format.bitrate / 1_000_000f) else ""
        val codec = format.sampleMimeType?.substringAfter('/')?.uppercase(Locale.US).orEmpty()
        val fps = format.frameRate.takeIf { it > 0f && it.isFinite() } ?: 0f
        return PlayerTelemetry(
            resolutionLabel = res,
            bitrateMbps = bitrate,
            codecLabel = codec,
            width = width,
            height = height,
            fps = fps,
        )
    }
}
