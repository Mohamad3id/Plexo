package com.example.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import org.json.JSONObject
import java.util.Collections
import java.util.Locale
import java.util.Random
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.roundToLong

enum class SpeedTestStage {
    IDLE,
    PING,
    DOWNLOAD,
    UPLOAD,
    INFO,
    DONE,
}

data class SpeedTestLiveUpdate(
    val stage: SpeedTestStage = SpeedTestStage.IDLE,
    val progress: Float = 0f,
    val currentMbps: Double = 0.0,
    val downloadMbps: Double = 0.0,
    val uploadMbps: Double = 0.0,
    val pingMs: Long = 0L,
    val jitterMs: Long = 0L,
    val downloadSamples: List<Double> = emptyList(),
    val uploadSamples: List<Double> = emptyList(),
)

data class PingStats(
    val avgMs: Long,
    val minMs: Long,
    val jitterMs: Long,
)

data class InternetSpeedReport(
    val downloadMbps: Double = 0.0,
    val peakDownloadMbps: Double = 0.0,
    val uploadMbps: Double = 0.0,
    val peakUploadMbps: Double = 0.0,
    val isUploadMeasured: Boolean = false,
    val pingMs: Long = 0L,
    val minPingMs: Long = 0L,
    val jitterMs: Long = 0L,
    val bytesDownloaded: Long = 0L,
    val bytesUploaded: Long = 0L,
    val testDurationSec: Double = 0.0,
    val testServerLabel: String = "Cloudflare Edge",
    val transportType: String = "-",
    val linkDownstreamMbps: Int = 0,
    val linkUpstreamMbps: Int = 0,
    val publicIp: String = "-",
    val ispName: String = "-",
    val cityCountry: String = "-",
    val readinessLabelAr: String = "",
    val readinessLabelEn: String = "",
    val supports4kUhd: Boolean = false,
    val testedAtMs: Long = 0L,
    val errorMessage: String? = null,
)

object InternetSpeedService {

    private const val DOWNLOAD_STREAMS = 4
    private const val DOWNLOAD_DURATION_NS = 6_500_000_000L
    private const val DOWNLOAD_WARMUP_NS = 700_000_000L

    private const val UPLOAD_STREAMS = 3
    private const val UPLOAD_DURATION_NS = 5_500_000_000L
    private const val UPLOAD_WARMUP_NS = 600_000_000L
    private const val UPLOAD_CHUNK_SIZE = 32 * 1024
    private const val UPLOAD_PAYLOAD_BYTES = 4 * 1024 * 1024L

    private val STREAM_OCTET = "application/octet-stream".toMediaType()

    private val uploadNoiseChunk: ByteArray by lazy {
        ByteArray(UPLOAD_CHUNK_SIZE).also { Random(42_027L).nextBytes(it) }
    }

    private val client: OkHttpClient by lazy {
        val dispatcher = Dispatcher().apply {
            maxRequests = 16
            maxRequestsPerHost = 12
        }
        OkHttpClient.Builder()
            .dispatcher(dispatcher)
            .connectionPool(ConnectionPool(8, 2, TimeUnit.MINUTES))
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .build()
    }

    private val downloadEndpoints = listOf(
        "https://speed.cloudflare.com/__down?bytes=25000000",
        "https://proof.ovh.net/files/10Mb.dat",
        "https://cachefly.cachefly.net/10mb.test",
    )

    private const val CLOUDFLARE_PING_URL = "https://speed.cloudflare.com/__down?bytes=0"
    private const val GOOGLE_PING_URL = "https://www.google.com/generate_204"
    private const val CLOUDFLARE_UPLOAD_URL = "https://speed.cloudflare.com/__up"
    private const val CLOUDFLARE_TRACE_URL = "https://cloudflare.com/cdn-cgi/trace"

    /**
     * Computes trimmed average RTT, minimum RTT, and mean consecutive jitter from ping samples.
     */
    internal fun computePingStats(samplesMs: List<Long>): PingStats {
        val valid = samplesMs.filter { it > 0L }
        if (valid.isEmpty()) return PingStats(avgMs = 0L, minMs = 0L, jitterMs = 0L)
        val trimmed = if (valid.size >= 4) valid.sorted().dropLast(1) else valid
        val avg = trimmed.average().roundToLong().coerceAtLeast(1L)
        val minVal = valid.minOrNull() ?: 0L
        val jitter = if (valid.size >= 2) {
            valid.zipWithNext { a, b -> abs(a - b) }.average().roundToLong().coerceAtLeast(0L)
        } else {
            0L
        }
        return PingStats(avgMs = avg, minMs = minVal, jitterMs = jitter)
    }

    /**
     * Computes real throughput in Mbps from transferred bytes and elapsed nanoseconds.
     */
    internal fun computeThroughputMbps(bytes: Long, elapsedNs: Long): Double {
        if (bytes <= 0L || elapsedNs <= 0L) return 0.0
        val seconds = (elapsedNs / 1_000_000_000.0).coerceAtLeast(0.05)
        return (bytes * 8.0) / (seconds * 1_000_000.0)
    }

    /**
     * Summarizes steady-state throughput from live interval samples, ignoring the initial
     * warm-up ramp if enough sustained samples exist.
     */
    internal fun computeSustainedMbps(
        samplesMbps: List<Double>,
        fallbackBytes: Long,
        fallbackElapsedNs: Long,
    ): Double {
        val positive = samplesMbps.filter { it > 0.01 }
        if (positive.size >= 6) {
            val steady = positive.drop(2).sorted()
            val trimmed = if (steady.size >= 5) steady.drop(1).dropLast(1) else steady
            if (trimmed.isNotEmpty()) {
                // Blend median-trimmed mean with 75th percentile so real bursts aren't artificially depressed
                val mean = trimmed.average()
                val p75 = trimmed[((trimmed.size - 1) * 3) / 4]
                return (mean * 0.65) + (p75 * 0.35)
            }
        }
        if (positive.isNotEmpty()) return positive.average()
        return computeThroughputMbps(fallbackBytes, fallbackElapsedNs)
    }

    suspend fun runSpeedTest(
        context: Context,
        onLiveUpdate: (SpeedTestLiveUpdate) -> Unit = {},
    ): InternetSpeedReport = withContext(Dispatchers.IO) {
        val testStartNs = System.nanoTime()
        val activeCalls = Collections.synchronizedList(ArrayList<Call>(12))

        fun registerCall(call: Call): Call {
            activeCalls.add(call)
            return call
        }

        fun cancelAllCalls() {
            synchronized(activeCalls) {
                activeCalls.forEach { runCatching { it.cancel() } }
                activeCalls.clear()
            }
        }

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val transport = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "5G / 4G Cellular"
            else -> "Network"
        }
        val linkDownMbps = ((caps?.linkDownstreamBandwidthKbps ?: 0) / 1000).coerceAtLeast(0)
        val linkUpMbps = ((caps?.linkUpstreamBandwidthKbps ?: 0) / 1000).coerceAtLeast(0)

        val downloadSamples = Collections.synchronizedList(ArrayList<Double>(48))
        val uploadSamples = Collections.synchronizedList(ArrayList<Double>(40))

        try {
            // 1. Warm-up keep-alive TLS socket + 6 real unloaded RTT samples
            onLiveUpdate(SpeedTestLiveUpdate(stage = SpeedTestStage.PING, progress = 0.05f))
            val pingTarget = warmUpPingTarget(::registerCall) ?: GOOGLE_PING_URL
            val pingSamples = ArrayList<Long>(6)
            for (i in 0 until 6) {
                if (!currentCoroutineContext().isActive) throw CancellationException()
                val t0 = System.nanoTime()
                val ok = runCatching {
                    val req = Request.Builder()
                        .url("$pingTarget${if (pingTarget.contains('?')) "&" else "?"}t=$t0")
                        .header("Cache-Control", "no-store")
                        .get()
                        .build()
                    val call = registerCall(client.newCall(req))
                    call.execute().use { resp ->
                        resp.body?.bytes()
                        resp.isSuccessful || resp.code == 204
                    }
                }.getOrDefault(false)
                if (ok) {
                    val elapsedMs = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
                    pingSamples.add(elapsedMs)
                }
                val partialStats = computePingStats(pingSamples)
                onLiveUpdate(
                    SpeedTestLiveUpdate(
                        stage = SpeedTestStage.PING,
                        progress = 0.08f + ((i + 1) / 6f) * 0.14f,
                        pingMs = partialStats.avgMs,
                        jitterMs = partialStats.jitterMs,
                    )
                )
            }
            val pingStats = computePingStats(pingSamples)

            // 2. Real multi-stream sustained HTTPS Download test
            val downResult = runMultiStreamDownload(
                registerCall = ::registerCall,
                downloadSamples = downloadSamples,
                pingStats = pingStats,
                onLiveUpdate = onLiveUpdate,
            )

            // 3. Real multi-stream sustained HTTPS POST Upload test
            val upResult = if (downResult.totalBytes > 0L) {
                runMultiStreamUpload(
                    registerCall = ::registerCall,
                    uploadSamples = uploadSamples,
                    downloadMbps = downResult.sustainedMbps,
                    downloadSamples = downloadSamples,
                    pingStats = pingStats,
                    onLiveUpdate = onLiveUpdate,
                )
            } else {
                TransferResult(0.0, 0.0, 0L, 0L, succeeded = false)
            }

            // 4. Real server edge POP + Public IP + ISP info
            onLiveUpdate(
                SpeedTestLiveUpdate(
                    stage = SpeedTestStage.INFO,
                    progress = 0.94f,
                    downloadMbps = downResult.sustainedMbps,
                    uploadMbps = upResult.sustainedMbps,
                    pingMs = pingStats.avgMs,
                    jitterMs = pingStats.jitterMs,
                    downloadSamples = downloadSamples.toList(),
                    uploadSamples = uploadSamples.toList(),
                )
            )

            var ip = "-"
            var isp = "-"
            var cityCountry = "-"
            var serverLabel = "Cloudflare Edge"

            runCatching {
                val traceCall = registerCall(client.newCall(Request.Builder().url(CLOUDFLARE_TRACE_URL).build()))
                traceCall.execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    var colo = ""
                    text.lineSequence().forEach { line ->
                        when {
                            line.startsWith("ip=") -> ip = line.removePrefix("ip=").trim().ifBlank { ip }
                            line.startsWith("colo=") -> colo = line.removePrefix("colo=").trim()
                        }
                    }
                    if (colo.isNotBlank()) {
                        serverLabel = "Cloudflare Edge • $colo"
                    }
                }
            }

            runCatching {
                val ipCall = registerCall(client.newCall(Request.Builder().url("https://ipwho.is/").build()))
                ipCall.execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (raw.isNotBlank()) {
                        val json = JSONObject(raw)
                        if (json.optBoolean("success", false)) {
                            if (ip == "-") ip = json.optString("ip", "-")
                            val conn = json.optJSONObject("connection")
                            isp = conn?.optString("isp")?.takeIf { it.isNotBlank() }
                                ?: json.optString("org", "-")
                            val city = json.optString("city", "")
                            val country = json.optString("country", "")
                            cityCountry = listOf(city, country).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "-" }
                        }
                    }
                }
            }

            val finalDown = downResult.sustainedMbps
            val finalUp = if (upResult.succeeded) upResult.sustainedMbps else 0.0
            val supports4k = finalDown >= 20.0
            val (labelAr, labelEn) = when {
                finalDown >= 80.0 -> "ممتاز لتشغيل 4K / 8K HDR دون تقطيع" to "Excellent for buffer-free 4K & 8K HDR"
                finalDown >= 25.0 -> "مناسب جداً لتشغيل أفلام وقنوات 4K UHD" to "Great for 4K UHD movies & live channels"
                finalDown >= 10.0 -> "مناسب لجودة FHD 1080p بسلاسة" to "Ready for smooth FHD 1080p streaming"
                finalDown > 0.0 -> "اتصال محدود — يُنصح بجودة HD 720p" to "Limited speed — HD 720p recommended"
                else -> "تعذر الوصول لخوادم الفحص — تحقق من اتصال الإنترنت" to "Unable to reach speed servers — check internet"
            }

            val totalDurationSec = ((System.nanoTime() - testStartNs) / 1_000_000_000.0).coerceAtLeast(0.1)
            onLiveUpdate(
                SpeedTestLiveUpdate(
                    stage = SpeedTestStage.DONE,
                    progress = 1.0f,
                    currentMbps = finalDown,
                    downloadMbps = finalDown,
                    uploadMbps = finalUp,
                    pingMs = pingStats.avgMs,
                    jitterMs = pingStats.jitterMs,
                    downloadSamples = downloadSamples.toList(),
                    uploadSamples = uploadSamples.toList(),
                )
            )

            InternetSpeedReport(
                downloadMbps = finalDown,
                peakDownloadMbps = maxOf(downResult.peakMbps, finalDown),
                uploadMbps = finalUp,
                peakUploadMbps = if (upResult.succeeded) maxOf(upResult.peakMbps, finalUp) else 0.0,
                isUploadMeasured = upResult.succeeded,
                pingMs = pingStats.avgMs,
                minPingMs = pingStats.minMs,
                jitterMs = pingStats.jitterMs,
                bytesDownloaded = downResult.totalBytes,
                bytesUploaded = if (upResult.succeeded) upResult.totalBytes else 0L,
                testDurationSec = totalDurationSec,
                testServerLabel = serverLabel,
                transportType = transport,
                linkDownstreamMbps = linkDownMbps,
                linkUpstreamMbps = linkUpMbps,
                publicIp = ip,
                ispName = isp,
                cityCountry = cityCountry,
                readinessLabelAr = labelAr,
                readinessLabelEn = labelEn,
                supports4kUhd = supports4k,
                testedAtMs = System.currentTimeMillis(),
                errorMessage = if (finalDown <= 0.0) "No reachable speed test server" else null,
            )
        } finally {
            cancelAllCalls()
        }
    }

    private fun warmUpPingTarget(registerCall: (Call) -> Call): String? {
        for (url in listOf(CLOUDFLARE_PING_URL, GOOGLE_PING_URL)) {
            val ok = runCatching {
                val req = Request.Builder().url(url).header("Cache-Control", "no-store").get().build()
                registerCall(client.newCall(req)).execute().use { resp ->
                    resp.body?.bytes()
                    resp.isSuccessful || resp.code == 204
                }
            }.getOrDefault(false)
            if (ok) return url
        }
        return null
    }

    private data class TransferResult(
        val sustainedMbps: Double,
        val peakMbps: Double,
        val totalBytes: Long,
        val elapsedNs: Long,
        val succeeded: Boolean,
    )

    private suspend fun runMultiStreamDownload(
        registerCall: (Call) -> Call,
        downloadSamples: MutableList<Double>,
        pingStats: PingStats,
        onLiveUpdate: (SpeedTestLiveUpdate) -> Unit,
    ): TransferResult {
        for (endpoint in downloadEndpoints) {
            val res = executeDownloadBurst(endpoint, registerCall, downloadSamples, pingStats, onLiveUpdate)
            if (res.totalBytes >= 128 * 1024L && res.sustainedMbps > 0.05) {
                return res
            }
            downloadSamples.clear()
        }
        return TransferResult(0.0, 0.0, 0L, 0L, succeeded = false)
    }

    private suspend fun executeDownloadBurst(
        endpoint: String,
        registerCall: (Call) -> Call,
        downloadSamples: MutableList<Double>,
        pingStats: PingStats,
        onLiveUpdate: (SpeedTestLiveUpdate) -> Unit,
    ): TransferResult = coroutineScope {
        val totalBytes = AtomicLong(0L)
        val stopFlag = AtomicBoolean(false)
        val burstStartNs = System.nanoTime()
        var steadyStartBytes = 0L
        var steadyStartNs = 0L
        var peakMbps = 0.0

        val workerJobs = (0 until DOWNLOAD_STREAMS).map { workerIdx ->
            async(Dispatchers.IO) {
                val buffer = ByteArray(64 * 1024)
                var reqCount = 0
                while (!stopFlag.get() && isActive && (System.nanoTime() - burstStartNs) < DOWNLOAD_DURATION_NS) {
                    val cacheBust = "${if (endpoint.contains('?')) "&" else "?"}r=${workerIdx}_${reqCount++}_${System.nanoTime()}"
                    val call = registerCall(
                        client.newCall(
                            Request.Builder()
                                .url(endpoint + cacheBust)
                                .header("Cache-Control", "no-store")
                                .header("Accept-Encoding", "identity")
                                .get()
                                .build()
                        )
                    )
                    val succeeded = runCatching {
                        call.execute().use { resp ->
                            if (!resp.isSuccessful) return@use false
                            val stream = resp.body?.byteStream() ?: return@use false
                            while (!stopFlag.get() && isActive) {
                                val read = stream.read(buffer)
                                if (read <= 0) break
                                totalBytes.addAndGet(read.toLong())
                                if ((System.nanoTime() - burstStartNs) >= DOWNLOAD_DURATION_NS) {
                                    stopFlag.set(true)
                                    call.cancel()
                                    break
                                }
                            }
                            true
                        }
                    }.getOrDefault(false)
                    if (!succeeded) break
                }
            }
        }

        val samplerJob = launch(Dispatchers.IO) {
            var prevBytes = 0L
            var prevNs = burstStartNs
            while (!stopFlag.get() && isActive) {
                delay(160L)
                val nowNs = System.nanoTime()
                val elapsedNs = nowNs - burstStartNs
                val curBytes = totalBytes.get()
                if (steadyStartNs == 0L && elapsedNs >= DOWNLOAD_WARMUP_NS && curBytes > 0L) {
                    steadyStartNs = nowNs
                    steadyStartBytes = curBytes
                }
                val deltaBytes = (curBytes - prevBytes).coerceAtLeast(0L)
                val deltaNs = (nowNs - prevNs).coerceAtLeast(1L)
                val instantMbps = computeThroughputMbps(deltaBytes, deltaNs)
                if (curBytes > 0L && instantMbps > 0.01) {
                    downloadSamples.add(instantMbps)
                    if (elapsedNs >= DOWNLOAD_WARMUP_NS || peakMbps == 0.0) {
                        peakMbps = maxOf(peakMbps, instantMbps)
                    }
                }
                prevBytes = curBytes
                prevNs = nowNs
                val fraction = (elapsedNs.toFloat() / DOWNLOAD_DURATION_NS.toFloat()).coerceIn(0f, 1f)
                onLiveUpdate(
                    SpeedTestLiveUpdate(
                        stage = SpeedTestStage.DOWNLOAD,
                        progress = 0.22f + fraction * 0.40f,
                        currentMbps = instantMbps,
                        downloadMbps = computeSustainedMbps(downloadSamples.toList(), curBytes, elapsedNs),
                        pingMs = pingStats.avgMs,
                        jitterMs = pingStats.jitterMs,
                        downloadSamples = downloadSamples.toList(),
                    )
                )
                if (elapsedNs >= DOWNLOAD_DURATION_NS) {
                    stopFlag.set(true)
                    break
                }
            }
        }

        workerJobs.awaitAll()
        stopFlag.set(true)
        samplerJob.cancel()

        val endNs = System.nanoTime()
        val bytesNow = totalBytes.get()
        val totalElapsedNs = (endNs - burstStartNs).coerceAtLeast(1L)
        val steadyBytes = if (steadyStartNs > 0L) (bytesNow - steadyStartBytes).coerceAtLeast(0L) else bytesNow
        val steadyElapsedNs = if (steadyStartNs > 0L) (endNs - steadyStartNs).coerceAtLeast(1L) else totalElapsedNs
        val rawSteadyMbps = computeThroughputMbps(steadyBytes, steadyElapsedNs)
        val sustainedMbps = if (downloadSamples.size >= 6) {
            maxOf(rawSteadyMbps * 0.5 + computeSustainedMbps(downloadSamples.toList(), steadyBytes, steadyElapsedNs) * 0.5, rawSteadyMbps)
        } else {
            computeSustainedMbps(downloadSamples.toList(), steadyBytes, steadyElapsedNs)
        }
        TransferResult(
            sustainedMbps = sustainedMbps,
            peakMbps = maxOf(peakMbps, sustainedMbps),
            totalBytes = bytesNow,
            elapsedNs = totalElapsedNs,
            succeeded = bytesNow > 0L,
        )
    }

    private suspend fun runMultiStreamUpload(
        registerCall: (Call) -> Call,
        uploadSamples: MutableList<Double>,
        downloadMbps: Double,
        downloadSamples: List<Double>,
        pingStats: PingStats,
        onLiveUpdate: (SpeedTestLiveUpdate) -> Unit,
    ): TransferResult = coroutineScope {
        val totalBytesSent = AtomicLong(0L)
        val anyHttp2xx = AtomicBoolean(false)
        val stopFlag = AtomicBoolean(false)
        val burstStartNs = System.nanoTime()
        var steadyStartBytes = 0L
        var steadyStartNs = 0L
        var peakMbps = 0.0

        val workerJobs = (0 until UPLOAD_STREAMS).map { workerIdx ->
            async(Dispatchers.IO) {
                var reqCount = 0
                while (!stopFlag.get() && isActive && (System.nanoTime() - burstStartNs) < UPLOAD_DURATION_NS) {
                    val body = object : RequestBody() {
                        override fun contentType() = STREAM_OCTET
                        override fun contentLength(): Long = UPLOAD_PAYLOAD_BYTES
                        override fun writeTo(sink: BufferedSink) {
                            var remaining = UPLOAD_PAYLOAD_BYTES
                            val chunk = uploadNoiseChunk
                            while (remaining > 0L && !stopFlag.get() && (System.nanoTime() - burstStartNs) < UPLOAD_DURATION_NS) {
                                val toWrite = minOf(remaining, chunk.size.toLong()).toInt()
                                sink.write(chunk, 0, toWrite)
                                remaining -= toWrite
                                totalBytesSent.addAndGet(toWrite.toLong())
                            }
                            sink.flush()
                        }
                    }
                    val call = registerCall(
                        client.newCall(
                            Request.Builder()
                                .url("$CLOUDFLARE_UPLOAD_URL?r=${workerIdx}_${reqCount++}_${System.nanoTime()}")
                                .header("Cache-Control", "no-store")
                                .post(body)
                                .build()
                        )
                    )
                    val ok = runCatching {
                        call.execute().use { resp ->
                            resp.body?.close()
                            resp.isSuccessful
                        }
                    }.getOrDefault(false)
                    if (ok) {
                        anyHttp2xx.set(true)
                    } else if (!stopFlag.get()) {
                        break
                    }
                }
            }
        }

        val samplerJob = launch(Dispatchers.IO) {
            var prevBytes = 0L
            var prevNs = burstStartNs
            while (!stopFlag.get() && isActive) {
                delay(180L)
                val nowNs = System.nanoTime()
                val elapsedNs = nowNs - burstStartNs
                val curBytes = totalBytesSent.get()
                if (steadyStartNs == 0L && elapsedNs >= UPLOAD_WARMUP_NS && curBytes > 0L) {
                    steadyStartNs = nowNs
                    steadyStartBytes = curBytes
                }
                val deltaBytes = (curBytes - prevBytes).coerceAtLeast(0L)
                val deltaNs = (nowNs - prevNs).coerceAtLeast(1L)
                val instantMbps = computeThroughputMbps(deltaBytes, deltaNs)
                if (curBytes > 0L && instantMbps > 0.01) {
                    uploadSamples.add(instantMbps)
                    if (elapsedNs >= UPLOAD_WARMUP_NS || peakMbps == 0.0) {
                        peakMbps = maxOf(peakMbps, instantMbps)
                    }
                }
                prevBytes = curBytes
                prevNs = nowNs
                val fraction = (elapsedNs.toFloat() / UPLOAD_DURATION_NS.toFloat()).coerceIn(0f, 1f)
                onLiveUpdate(
                    SpeedTestLiveUpdate(
                        stage = SpeedTestStage.UPLOAD,
                        progress = 0.62f + fraction * 0.30f,
                        currentMbps = instantMbps,
                        downloadMbps = downloadMbps,
                        uploadMbps = computeSustainedMbps(uploadSamples.toList(), curBytes, elapsedNs),
                        pingMs = pingStats.avgMs,
                        jitterMs = pingStats.jitterMs,
                        downloadSamples = downloadSamples.toList(),
                        uploadSamples = uploadSamples.toList(),
                    )
                )
                if (elapsedNs >= UPLOAD_DURATION_NS) {
                    stopFlag.set(true)
                    break
                }
            }
        }

        workerJobs.awaitAll()
        stopFlag.set(true)
        samplerJob.cancel()

        val endNs = System.nanoTime()
        val bytesNow = totalBytesSent.get()
        val totalElapsedNs = (endNs - burstStartNs).coerceAtLeast(1L)
        val ok = anyHttp2xx.get() && bytesNow > 0L
        if (!ok) {
            return@coroutineScope TransferResult(0.0, 0.0, 0L, totalElapsedNs, succeeded = false)
        }
        val steadyBytes = if (steadyStartNs > 0L) (bytesNow - steadyStartBytes).coerceAtLeast(0L) else bytesNow
        val steadyElapsedNs = if (steadyStartNs > 0L) (endNs - steadyStartNs).coerceAtLeast(1L) else totalElapsedNs
        val sustainedMbps = computeSustainedMbps(uploadSamples.toList(), steadyBytes, steadyElapsedNs)
        TransferResult(
            sustainedMbps = sustainedMbps,
            peakMbps = maxOf(peakMbps, sustainedMbps),
            totalBytes = bytesNow,
            elapsedNs = totalElapsedNs,
            succeeded = true,
        )
    }

    internal fun formatMegabytes(bytes: Long): String {
        if (bytes <= 0L) return "0.0 MB"
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }
}
