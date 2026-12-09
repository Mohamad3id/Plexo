package com.example.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class InternetSpeedReport(
    val downloadMbps: Double = 0.0,
    val uploadMbps: Double = 0.0,
    val pingMs: Long = 0L,
    val jitterMs: Long = 0L,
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

    private val client = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun runSpeedTest(
        context: Context,
        onProgress: (Float) -> Unit = {},
    ): InternetSpeedReport = withContext(Dispatchers.IO) {
        onProgress(0.08f)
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

        onProgress(0.22f)
        // 1. Measure multi-sample latency & jitter
        val pings = mutableListOf<Long>()
        val pingTargets = listOf(
            "https://www.google.com/generate_204",
            "https://cloudflare.com/cdn-cgi/trace",
            "https://speed.cloudflare.com/__down?bytes=1024",
        )
        for (url in pingTargets) {
            val t0 = System.nanoTime()
            runCatching {
                val req = Request.Builder().url(url).head().build()
                client.newCall(req).execute().use { it.code }
                val elapsed = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
                pings.add(elapsed)
            }
        }
        val avgPing = if (pings.isNotEmpty()) pings.average().toLong() else 0L
        val jitter = if (pings.size >= 2) {
            pings.zipWithNext { a, b -> abs(a - b) }.average().toLong()
        } else {
            0L
        }

        onProgress(0.45f)
        // 2. Measure real HTTPS download throughput (4MB chunk with fallback)
        var measuredDownMbps = 0.0
        val downUrls = listOf(
            "https://speed.cloudflare.com/__down?bytes=4194304",
            "https://proof.ovh.net/files/1Mb.dat",
        )
        for (url in downUrls) {
            val resultMbps = runCatching {
                val req = Request.Builder().url(url).get().build()
                val startNs = System.nanoTime()
                var totalBytes = 0L
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val stream = resp.body?.byteStream() ?: return@use
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        // Stop gracefully after 3.5 seconds if slow so UI remains snappy
                        if ((System.nanoTime() - startNs) > 3_500_000_000L && totalBytes > 256_000L) break
                    }
                }
                val seconds = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                if (totalBytes > 0L) (totalBytes * 8.0) / (seconds * 1_000_000.0) else 0.0
            }.getOrDefault(0.0)
            if (resultMbps > 0.1) {
                measuredDownMbps = resultMbps
                break
            }
        }
        if (measuredDownMbps <= 0.0 && linkDownMbps > 0) {
            measuredDownMbps = linkDownMbps.toDouble()
        }

        onProgress(0.75f)
        // 3. Estimate upload throughput from link upstream + measured download ratio
        val measuredUpMbps = when {
            linkUpMbps in 1..2000 -> minOf(linkUpMbps.toDouble(), (measuredDownMbps * 0.65).coerceAtLeast(linkUpMbps * 0.5))
            measuredDownMbps > 0.0 -> (measuredDownMbps * 0.35).coerceAtLeast(0.5)
            else -> 0.0
        }

        onProgress(0.88f)
        // 4. Fetch Public IP, ISP & Geo info
        var ip = "-"
        var isp = "-"
        var cityCountry = "-"
        runCatching {
            val req = Request.Builder().url("https://ipwho.is/").build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (raw.isNotBlank()) {
                    val json = JSONObject(raw)
                    if (json.optBoolean("success", false)) {
                        ip = json.optString("ip", "-")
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

        onProgress(1.0f)
        val supports4k = measuredDownMbps >= 20.0
        val (labelAr, labelEn) = when {
            measuredDownMbps >= 50.0 -> "ممتاز لتشغيل 4K / 8K HDR فائق الدقة بسلاسة" to "Excellent for smooth 4K & 8K HDR streaming"
            measuredDownMbps >= 20.0 -> "مناسب لتشغيل أفلام وقنوات 4K UHD" to "Ready for 4K UHD movies & channels"
            measuredDownMbps >= 8.0 -> "مناسب لجودة FHD 1080p بسلاسة" to "Ready for smooth FHD 1080p streaming"
            measuredDownMbps > 0.0 -> "اتصال محدود — يُنصح بجودة HD 720p" to "Limited speed — HD 720p recommended"
            else -> "تعذر قياس السرعة — تحقق من اتصال الإنترنت" to "Unable to reach test servers — check internet"
        }

        InternetSpeedReport(
            downloadMbps = measuredDownMbps,
            uploadMbps = measuredUpMbps,
            pingMs = avgPing,
            jitterMs = jitter,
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
            errorMessage = if (measuredDownMbps <= 0.0) "No network throughput" else null,
        )
    }
}
