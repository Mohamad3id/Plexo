package com.example.data.sync

import android.net.Uri
import android.util.Base64
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

@Serializable
data class SyncedCategoryConfigDto(
    val mediaType: String,
    val categoryName: String,
    val sortOrder: Int,
    val isHidden: Boolean,
)

@Serializable
data class SyncedWatchlistDto(
    val name: String,
    val mediaKeys: List<String> = emptyList(),
)

@Serializable
data class SyncedProfileDto(
    val name: String,
    val emoji: String,
    val colorHex: Long,
    val isKidsMode: Boolean,
    val defaultQuality: String = "AUTO",
    val defaultSubtitleLang: String = "ar",
    val defaultAudioLang: String = "ar",
    val picturePreset: String = "ULTRA_SHARP_LIVE",
    val defaultPlaybackSpeed: Float = 1.0f,
    val favoriteMediaIds: List<String> = emptyList(),
    val watchlists: List<SyncedWatchlistDto> = emptyList(),
    val categoryConfigs: List<SyncedCategoryConfigDto> = emptyList(),
)

@Serializable
data class PlexoPairingBundle(
    val version: Int = 1,
    val pairingCode: String = "",
    val authMethod: String,
    val serverName: String,
    val serverToken: String,
    val username: String,
    val password: String,
    val activationCode: String,
    val m3uUrl: String,
    val isDemo: Boolean = false,
    val profiles: List<SyncedProfileDto> = emptyList(),
)

data class QrMatrixData(
    val size: Int,
    val modules: BooleanArray,
)

data class AppShareInfo(
    val officialDownloadUrl: String,
    val wifiShareUrl: String?,
)

object QrSyncManager {
    const val OFFICIAL_APP_DOWNLOAD_URL = "https://github.com/Mohamad3id/Plexo/releases/latest/download/Plexo-latest.apk"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val lanClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    private var activeServerSocket: ServerSocket? = null
    private var serverJob: Job? = null
    private var shareServerSocket: ServerSocket? = null
    private var shareServerJob: Job? = null
    private val serverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun encodeServerToken(rawUrl: String): String {
        if (rawUrl.isBlank()) return ""
        return Base64.encodeToString(rawUrl.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }

    fun decodeServerToken(token: String): String {
        if (token.isBlank()) return ""
        return try {
            String(Base64.decode(token, Base64.DEFAULT), Charsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }

    fun encodeBundleToDeepLink(bundle: PlexoPairingBundle, lanEndpoint: String? = null): String {
        val rawJson = json.encodeToString(bundle).toByteArray(Charsets.UTF_8)
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { it.write(rawJson) }
        val encoded = Base64.encodeToString(
            bos.toByteArray(),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        return if (!lanEndpoint.isNullOrBlank()) {
            "plexo://sync?lan=${Uri.encode(lanEndpoint)}&data=$encoded"
        } else {
            "plexo://sync?data=$encoded"
        }
    }

    suspend fun resolvePayloadInput(rawInput: String): Result<PlexoPairingBundle> = withContext(Dispatchers.IO) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Empty pairing code"))
        }

        try {
            if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                return@withContext fetchFromLanEndpoint(trimmed)
            }

            if (trimmed.startsWith("plexo://sync")) {
                val uri = Uri.parse(trimmed)
                val lan = uri.getQueryParameter("lan")
                val data = uri.getQueryParameter("data")
                if (!data.isNullOrBlank()) {
                    return@withContext decodeCompressedBundle(data)
                }
                if (!lan.isNullOrBlank()) {
                    return@withContext fetchFromLanEndpoint(lan)
                }
            }

            if (trimmed.startsWith("{")) {
                return@withContext Result.success(json.decodeFromString<PlexoPairingBundle>(trimmed))
            }

            decodeCompressedBundle(trimmed)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pushBundleToLanEndpoint(lanEndpoint: String, bundle: PlexoPairingBundle): Result<Boolean> =
        withContext(Dispatchers.IO) {
            try {
                val payload = json.encodeToString(bundle)
                val req = Request.Builder()
                    .url(lanEndpoint)
                    .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()
                lanClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) Result.success(true)
                    else Result.failure(IllegalStateException("HTTP ${resp.code}"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun fetchFromLanEndpoint(url: String): Result<PlexoPairingBundle> {
        return try {
            val req = Request.Builder().url(url).get().build()
            lanClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return Result.failure(IllegalStateException("HTTP ${resp.code}"))
                }
                val body = resp.body?.string().orEmpty()
                Result.success(json.decodeFromString<PlexoPairingBundle>(body))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun decodeCompressedBundle(base64Token: String): Result<PlexoPairingBundle> {
        return try {
            val compressed = Base64.decode(base64Token, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            val jsonText = GZIPInputStream(ByteArrayInputStream(compressed)).bufferedReader(Charsets.UTF_8).use {
                it.readText()
            }
            Result.success(json.decodeFromString<PlexoPairingBundle>(jsonText))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun generateQrMatrix(content: String, targetSizePx: Int = 256): QrMatrixData? {
        return try {
            val hints = mapOf(
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8",
            )
            val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, targetSizePx, targetSizePx, hints)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val modules = BooleanArray(width * height)
            for (y in 0 until height) {
                for (x in 0 until width) {
                    modules[y * width + x] = bitMatrix.get(x, y)
                }
            }
            QrMatrixData(size = width, modules = modules)
        } catch (_: Exception) {
            null
        }
    }

    fun startLanPairingServer(
        bundleProvider: () -> PlexoPairingBundle,
        onBundleReceivedFromPhone: (PlexoPairingBundle) -> Unit,
    ): String? {
        stopLanPairingServer()
        val localIp = findLocalIpv4Address() ?: return null
        return try {
            val server = ServerSocket(0)
            activeServerSocket = server
            val port = server.localPort
            serverJob = serverScope.launch {
                while (isActive && !server.isClosed) {
                    try {
                        val client = server.accept()
                        launch { handleClientSocket(client, bundleProvider, onBundleReceivedFromPhone) }
                    } catch (_: Exception) {
                        if (server.isClosed) break
                    }
                }
            }
            "http://$localIp:$port/plexo-pair"
        } catch (_: Exception) {
            null
        }
    }

    fun stopLanPairingServer() {
        serverJob?.cancel()
        serverJob = null
        try {
            activeServerSocket?.close()
        } catch (_: Exception) {
        }
        activeServerSocket = null
    }

    fun startAppShareServer(apkPath: String?): AppShareInfo {
        stopAppShareServer()
        val localIp = findLocalIpv4Address() ?: return AppShareInfo(OFFICIAL_APP_DOWNLOAD_URL, null)
        val apkFile = apkPath?.let { File(it) }?.takeIf { it.exists() && it.canRead() }
        if (apkFile == null) {
            return AppShareInfo(OFFICIAL_APP_DOWNLOAD_URL, null)
        }
        return try {
            val server = ServerSocket(0)
            shareServerSocket = server
            val port = server.localPort
            shareServerJob = serverScope.launch {
                while (isActive && !server.isClosed) {
                    try {
                        val client = server.accept()
                        launch { handleAppShareClient(client, apkFile) }
                    } catch (_: Exception) {
                        if (server.isClosed) break
                    }
                }
            }
            AppShareInfo(
                officialDownloadUrl = OFFICIAL_APP_DOWNLOAD_URL,
                wifiShareUrl = "http://$localIp:$port/",
            )
        } catch (_: Exception) {
            AppShareInfo(OFFICIAL_APP_DOWNLOAD_URL, null)
        }
    }

    fun stopAppShareServer() {
        shareServerJob?.cancel()
        shareServerJob = null
        try {
            shareServerSocket?.close()
        } catch (_: Exception) {
        }
        shareServerSocket = null
    }

    private fun handleAppShareClient(socket: Socket, apkFile: File) {
        socket.use { sock ->
            val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
            val requestLine = reader.readLine() ?: return
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isBlank()) break
            }
            val output = sock.getOutputStream()
            if (requestLine.contains("/plexo.apk")) {
                val length = apkFile.length()
                val headers = buildString {
                    append("HTTP/1.1 200 OK\r\n")
                    append("Content-Type: application/vnd.android.package-archive\r\n")
                    append("Content-Disposition: attachment; filename=\"Plexo-app.apk\"\r\n")
                    append("Content-Length: $length\r\n")
                    append("Connection: close\r\n\r\n")
                }
                output.write(headers.toByteArray(Charsets.UTF_8))
                FileInputStream(apkFile).use { fis ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val n = fis.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n)
                    }
                }
            } else {
                val html = """
                    <!DOCTYPE html>
                    <html dir="rtl" lang="ar">
                    <head>
                      <meta charset="utf-8" />
                      <meta name="viewport" content="width=device-width,initial-scale=1" />
                      <title>Plexo 4K - Download App</title>
                      <style>
                        body { font-family: sans-serif; background: #0B0D14; color: #fff; text-align: center; padding: 36px 18px; }
                        .card { max-width: 420px; margin: auto; background: #161B26; border: 1px solid #F5B841; border-radius: 18px; padding: 24px; }
                        h1 { color: #F5B841; margin-top: 0; }
                        a.btn { display: block; padding: 14px 18px; margin: 14px 0; border-radius: 12px; text-decoration: none; font-weight: bold; }
                        .primary { background: #FF2E55; color: #fff; }
                        .secondary { background: #262E3D; color: #38BDF8; }
                      </style>
                    </head>
                    <body>
                      <div class="card">
                        <h1>PLEXO 4K</h1>
                        <p>تحميل وتثبيت تطبيق Plexo على جهازك مباشرة عبر الشبكة المحلية أو من الإصدار الرسمي.</p>
                        <a class="btn primary" href="/plexo.apk">⬇ تحميل التطبيق مباشرة (APK)</a>
                        <a class="btn secondary" href="$OFFICIAL_APP_DOWNLOAD_URL">🌐 رابط الإصدار الرسمي (GitHub)</a>
                      </div>
                    </body>
                    </html>
                """.trimIndent().toByteArray(Charsets.UTF_8)
                val headers = "HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${html.size}\r\nConnection: close\r\n\r\n"
                output.write(headers.toByteArray(Charsets.UTF_8))
                output.write(html)
            }
            output.flush()
        }
    }

    private fun handleClientSocket(
        socket: Socket,
        bundleProvider: () -> PlexoPairingBundle,
        onBundleReceivedFromPhone: (PlexoPairingBundle) -> Unit,
    ) {
        socket.use { sock ->
            val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
            val requestLine = reader.readLine() ?: return
            var contentLength = 0
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isBlank()) break
                if (line.startsWith("Content-Length:", ignoreCase = true)) {
                    contentLength = line.substringAfter(':').trim().toIntOrNull() ?: 0
                }
            }
            val output = sock.getOutputStream()
            if (requestLine.startsWith("POST ")) {
                val chars = CharArray(contentLength.coerceIn(0, 262_144))
                var readCount = 0
                while (readCount < chars.size) {
                    val r = reader.read(chars, readCount, chars.size - readCount)
                    if (r == -1) break
                    readCount += r
                }
                val body = String(chars, 0, readCount)
                try {
                    val received = json.decodeFromString<PlexoPairingBundle>(body)
                    onBundleReceivedFromPhone(received)
                    val resp = "{\"status\":\"synced\"}".toByteArray(Charsets.UTF_8)
                    val headers = "HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${resp.size}\r\nConnection: close\r\n\r\n"
                    output.write(headers.toByteArray(Charsets.UTF_8))
                    output.write(resp)
                } catch (_: Exception) {
                    val headers = "HTTP/1.1 400 Bad Request\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                    output.write(headers.toByteArray(Charsets.UTF_8))
                }
            } else {
                val payload = json.encodeToString(bundleProvider()).toByteArray(Charsets.UTF_8)
                val headers = "HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${payload.size}\r\nConnection: close\r\n\r\n"
                output.write(headers.toByteArray(Charsets.UTF_8))
                output.write(payload)
            }
            output.flush()
        }
    }

    private fun findLocalIpv4Address(): String? {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val host = addr.hostAddress
                        if (!host.isNullOrBlank()) return host
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }
}
