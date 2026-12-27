package com.example.data.sync

import android.net.Uri
import android.util.Base64
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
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
import java.net.URLDecoder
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
    val picturePreset: String = "STANDARD",
    val defaultPlaybackSpeed: Float = 1.0f,
    val favoriteMediaIds: List<String> = emptyList(),
    val watchlists: List<SyncedWatchlistDto> = emptyList(),
    val categoryConfigs: List<SyncedCategoryConfigDto> = emptyList(),
    val profileMode: String = "ORIGINAL",
    val customLiveCategoriesCsv: String = "",
    val customMovieCategoriesCsv: String = "",
    val customSeriesCategoriesCsv: String = "",
    val customChannelIdsCsv: String = "",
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

@Serializable
data class GuestLoginSubmission(
    val mode: String = "USERNAME_PASSWORD",
    val serverName: String = "",
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val activationCode: String = "",
    val m3uUrl: String = "",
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
    const val TV_LOGIN_PATH = "/plexo-tv-login"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val lanClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var activeServerSocket: ServerSocket? = null
    @Volatile
    private var serverJob: Job? = null
    private val lanServerGen = java.util.concurrent.atomic.AtomicLong(0L)
    @Volatile
    private var shareServerSocket: ServerSocket? = null
    @Volatile
    private var shareServerJob: Job? = null
    private val shareServerGen = java.util.concurrent.atomic.AtomicLong(0L)
    private val serverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun currentLanServerGen(): Long = lanServerGen.get()
    fun currentShareServerGen(): Long = shareServerGen.get()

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

    /**
     * Produces a compact QR payload when a LAN endpoint is present and the full gzipped bundle
     * is large, keeping QR modules sparse and instant to scan on TV & mobile cameras.
     */
    fun buildOptimalQrPayload(bundle: PlexoPairingBundle, lanEndpoint: String?): String {
        val fullLink = encodeBundleToDeepLink(bundle, lanEndpoint)
        return if (!lanEndpoint.isNullOrBlank() && fullLink.length > 480) {
            "plexo://sync?lan=${Uri.encode(lanEndpoint)}"
        } else {
            fullLink
        }
    }

    fun isTvReceiveEndpoint(rawInput: String): Boolean {
        val trimmed = rawInput.trim()
        return trimmed.contains(TV_LOGIN_PATH, ignoreCase = true)
    }

    suspend fun resolvePayloadInput(rawInput: String): Result<PlexoPairingBundle> = withContext(Dispatchers.IO) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Empty pairing code"))
        }

        try {
            if (isTvReceiveEndpoint(trimmed)) {
                return@withContext Result.failure(
                    IllegalStateException("TV_RECEIVE_ENDPOINT")
                )
            }

            if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                return@withContext fetchFromLanEndpoint(trimmed)
            }

            if (trimmed.startsWith("plexo://sync")) {
                val uri = Uri.parse(trimmed)
                val lan = uri.getQueryParameter("lan")
                val data = uri.getQueryParameter("data")
                if (!lan.isNullOrBlank()) {
                    val lanRes = fetchFromLanEndpoint(lan)
                    if (lanRes.isSuccess) return@withContext lanRes
                }
                if (!data.isNullOrBlank()) {
                    return@withContext decodeCompressedBundle(data)
                }
                return@withContext Result.failure(IllegalArgumentException("Unable to reach sync endpoint"))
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
                if (body.trimStart().startsWith("<")) {
                    return Result.failure(IllegalStateException("Received HTML instead of pairing JSON"))
                }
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

    /**
     * Generates a native 1:1 QR module matrix (no bloated 240x240 pixel grid),
     * making rendering instant and edges razor-sharp across all displays.
     */
    fun generateQrMatrix(content: String, @Suppress("UNUSED_PARAMETER") targetSizePx: Int = 0): QrMatrixData? {
        if (content.isBlank()) return null
        return try {
            val hints = mapOf(
                EncodeHintType.MARGIN to 2,
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            )
            val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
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
            lanServerGen.incrementAndGet()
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

    /**
     * Starts an HTTP login & pairing receiver for a signed-out TV/device.
     * Supports BOTH:
     * 1) Scanning with a regular phone Camera -> opens mobile Arabic/English login page in browser
     * 2) Scanning with another signed-in Plexo app -> pushes account & profiles via JSON POST
     */
    fun startGuestLoginReceiverServer(
        isArabic: Boolean,
        pairingPin: String,
        onBundleReceived: (PlexoPairingBundle) -> Unit,
        onGuestCredentialsReceived: (GuestLoginSubmission) -> Unit,
    ): String? {
        stopLanPairingServer()
        val localIp = findLocalIpv4Address() ?: return null
        return try {
            val server = ServerSocket(0)
            lanServerGen.incrementAndGet()
            activeServerSocket = server
            val port = server.localPort
            serverJob = serverScope.launch {
                while (isActive && !server.isClosed) {
                    try {
                        val client = server.accept()
                        launch {
                            handleGuestClientSocket(
                                socket = client,
                                isArabic = isArabic,
                                pairingPin = pairingPin,
                                onBundleReceived = onBundleReceived,
                                onGuestCredentialsReceived = onGuestCredentialsReceived,
                            )
                        }
                    } catch (_: Exception) {
                        if (server.isClosed) break
                    }
                }
            }
            "http://$localIp:$port$TV_LOGIN_PATH"
        } catch (_: Exception) {
            null
        }
    }

    @Synchronized
    fun stopLanPairingServer(ifGenerationAtMost: Long = Long.MAX_VALUE) {
        if (lanServerGen.get() > ifGenerationAtMost) return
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
            shareServerGen.incrementAndGet()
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

    @Synchronized
    fun stopAppShareServer(ifGenerationAtMost: Long = Long.MAX_VALUE) {
        if (shareServerGen.get() > ifGenerationAtMost) return
        shareServerJob?.cancel()
        shareServerJob = null
        try {
            shareServerSocket?.close()
        } catch (_: Exception) {
        }
        shareServerSocket = null
    }

    private fun handleGuestClientSocket(
        socket: Socket,
        isArabic: Boolean,
        pairingPin: String,
        onBundleReceived: (PlexoPairingBundle) -> Unit,
        onGuestCredentialsReceived: (GuestLoginSubmission) -> Unit,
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
                val body = readHttpBody(reader, contentLength)
                var handled = false
                // 1) Try full PlexoPairingBundle from another Plexo app
                if (body.contains("\"authMethod\"") && (body.contains("\"serverToken\"") || body.contains("\"profiles\""))) {
                    runCatching {
                        val bundle = json.decodeFromString<PlexoPairingBundle>(body)
                        onBundleReceived(bundle)
                        handled = true
                    }
                }
                // 2) Try GuestLoginSubmission JSON or URL-encoded form from mobile phone browser
                if (!handled) {
                    val submission = parseGuestSubmission(body)
                    if (submission != null) {
                        onGuestCredentialsReceived(submission)
                        handled = true
                    }
                }
                val resp = if (handled) {
                    "{\"status\":\"accepted\"}".toByteArray(Charsets.UTF_8)
                } else {
                    "{\"status\":\"invalid\"}".toByteArray(Charsets.UTF_8)
                }
                val statusLine = if (handled) "HTTP/1.1 200 OK" else "HTTP/1.1 400 Bad Request"
                val headers = "$statusLine\r\nContent-Type: application/json; charset=utf-8\r\nContent-Length: ${resp.size}\r\nConnection: close\r\n\r\n"
                output.write(headers.toByteArray(Charsets.UTF_8))
                output.write(resp)
            } else {
                val html = buildGuestLoginHtml(isArabic = isArabic, pairingPin = pairingPin).toByteArray(Charsets.UTF_8)
                val headers = "HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${html.size}\r\nConnection: close\r\n\r\n"
                output.write(headers.toByteArray(Charsets.UTF_8))
                output.write(html)
            }
            output.flush()
        }
    }

    private fun parseGuestSubmission(rawBody: String): GuestLoginSubmission? {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("{")) {
            return runCatching { json.decodeFromString<GuestLoginSubmission>(trimmed) }.getOrNull()
        }
        val params = mutableMapOf<String, String>()
        trimmed.split("&").forEach { pair ->
            val eq = pair.indexOf('=')
            if (eq > 0) {
                val k = URLDecoder.decode(pair.substring(0, eq), "UTF-8")
                val v = URLDecoder.decode(pair.substring(eq + 1), "UTF-8")
                params[k] = v
            }
        }
        return if (params.isEmpty()) null else {
            GuestLoginSubmission(
                mode = params["mode"].orEmpty().ifBlank { "USERNAME_PASSWORD" },
                serverName = params["serverName"].orEmpty(),
                serverUrl = params["serverUrl"].orEmpty(),
                username = params["username"].orEmpty(),
                password = params["password"].orEmpty(),
                activationCode = params["activationCode"].orEmpty(),
                m3uUrl = params["m3uUrl"].orEmpty(),
            )
        }
    }

    private fun readHttpBody(reader: BufferedReader, contentLength: Int): String {
        val safeLen = contentLength.coerceIn(0, 262_144)
        if (safeLen == 0) return ""
        val chars = CharArray(safeLen)
        var readCount = 0
        while (readCount < chars.size) {
            val r = reader.read(chars, readCount, chars.size - readCount)
            if (r == -1) break
            readCount += r
        }
        return String(chars, 0, readCount)
    }

    private fun buildGuestLoginHtml(isArabic: Boolean, pairingPin: String): String {
        val dir = if (isArabic) "rtl" else "ltr"
        val title = if (isArabic) "ربط وتسجيل الدخول في Plexo" else "Plexo TV Quick Sign-In"
        val subtitle = if (isArabic) {
            "أدخل بيانات اشتراكك من هاتفك ليتم تسجيل الدخول على الشاشة فوراً (الرمز: $pairingPin)"
        } else {
            "Enter your credentials on your phone to sign in on your TV screen immediately (PIN: $pairingPin)"
        }
        return """
            <!DOCTYPE html>
            <html dir="$dir" lang="${if (isArabic) "ar" else "en"}">
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width,initial-scale=1" />
              <title>$title</title>
              <style>
                * { box-sizing: border-box; }
                body { font-family: -apple-system, BlinkMacSystemFont, sans-serif; background: #0B0D14; color: #F8FAFC; margin: 0; padding: 20px; }
                .card { max-width: 440px; margin: 12px auto; background: #161B26; border: 1.5px solid #F5B841; border-radius: 18px; padding: 22px; }
                h1 { color: #E50914; margin: 0 0 6px; font-size: 24px; }
                p.sub { color: #94A3B8; font-size: 13px; margin: 0 0 16px; }
                label { display: block; font-size: 13px; color: #F5B841; margin: 10px 0 6px; font-weight: bold; }
                select, input { width: 100%; padding: 12px; border-radius: 10px; border: 1px solid #334155; background: #0F172A; color: #fff; font-size: 15px; }
                button { width: 100%; margin-top: 18px; padding: 14px; border: 0; border-radius: 12px; background: #E50914; color: #fff; font-size: 16px; font-weight: bold; cursor: pointer; }
                .msg { margin-top: 14px; padding: 12px; border-radius: 10px; font-size: 14px; display: none; }
                .ok { background: rgba(16,185,129,0.2); color: #34D399; border: 1px solid #10B981; }
                .err { background: rgba(244,63,94,0.2); color: #FB7185; border: 1px solid #F43F5E; }
              </style>
            </head>
            <body>
              <div class="card">
                <h1>PLEXO 4K</h1>
                <p class="sub">$subtitle</p>
                <label>${if (isArabic) "طريقة الدخول" else "Sign-In Method"}</label>
                <select id="mode" onchange="toggleFields()">
                  <option value="USERNAME_PASSWORD">${if (isArabic) "اسم المستخدم وكلمة المرور" else "Username & Password"}</option>
                  <option value="ACTIVATION_CODE_12">${if (isArabic) "كود التفعيل (12 رقم)" else "12-Digit Activation Code"}</option>
                  <option value="M3U_PLAYLIST">${if (isArabic) "رابط قائمة M3U" else "M3U Playlist URL"}</option>
                  <option value="XTREAM_SERVER">${if (isArabic) "إعدادات Xtream مخصصة" else "Custom Xtream Server"}</option>
                </select>
                <div id="userPassGroup">
                  <label>${if (isArabic) "اسم المستخدم" else "Username"}</label>
                  <input id="username" autocomplete="off" />
                  <label>${if (isArabic) "كلمة المرور" else "Password"}</label>
                  <input id="password" type="password" />
                </div>
                <div id="codeGroup" style="display:none;">
                  <label>${if (isArabic) "كود التفعيل (12 رقم)" else "12-Digit Code"}</label>
                  <input id="activationCode" inputmode="numeric" maxlength="15" placeholder="000-000-000-000" />
                </div>
                <div id="m3uGroup" style="display:none;">
                  <label>${if (isArabic) "رابط M3U / M3U8" else "M3U / M3U8 URL"}</label>
                  <input id="m3uUrl" type="url" placeholder="http://..." />
                </div>
                <div id="xtreamGroup" style="display:none;">
                  <label>${if (isArabic) "اسم السيرفر" else "Server Name"}</label>
                  <input id="serverName" />
                  <label>${if (isArabic) "رابط السيرفر" else "Server URL"}</label>
                  <input id="serverUrl" type="url" placeholder="http://domain:port" />
                </div>
                <button onclick="sendLogin()">${if (isArabic) "إرسال والدخول على الشاشة" else "Send & Sign In on TV"}</button>
                <div id="msgBox" class="msg"></div>
              </div>
              <script>
                function toggleFields() {
                  var m = document.getElementById('mode').value;
                  document.getElementById('userPassGroup').style.display = (m === 'USERNAME_PASSWORD' || m === 'XTREAM_SERVER') ? 'block' : 'none';
                  document.getElementById('codeGroup').style.display = (m === 'ACTIVATION_CODE_12') ? 'block' : 'none';
                  document.getElementById('m3uGroup').style.display = (m === 'M3U_PLAYLIST') ? 'block' : 'none';
                  document.getElementById('xtreamGroup').style.display = (m === 'XTREAM_SERVER') ? 'block' : 'none';
                }
                async function sendLogin() {
                  var payload = {
                    mode: document.getElementById('mode').value,
                    serverName: document.getElementById('serverName').value.trim(),
                    serverUrl: document.getElementById('serverUrl').value.trim(),
                    username: document.getElementById('username').value.trim(),
                    password: document.getElementById('password').value,
                    activationCode: document.getElementById('activationCode').value.replace(/\\D/g, ''),
                    m3uUrl: document.getElementById('m3uUrl').value.trim()
                  };
                  var box = document.getElementById('msgBox');
                  try {
                    var res = await fetch('${TV_LOGIN_PATH}', {
                      method: 'POST',
                      headers: {'Content-Type': 'application/json'},
                      body: JSON.stringify(payload)
                    });
                    box.style.display = 'block';
                    if (res.ok) {
                      box.className = 'msg ok';
                      box.textContent = '${if (isArabic) "تم إرسال بيانات الدخول إلى الشاشة بنجاح! جاري الاتصال..." else "Credentials sent to screen! Connecting..."}';
                    } else {
                      box.className = 'msg err';
                      box.textContent = '${if (isArabic) "تعذر الإرسال، تأكد من الحقول" else "Failed to send, check fields"}';
                    }
                  } catch (e) {
                    box.style.display = 'block';
                    box.className = 'msg err';
                    box.textContent = '${if (isArabic) "تعذر الاتصال بالشاشة" else "Connection error"}';
                  }
                }
              </script>
            </body>
            </html>
        """.trimIndent()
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
                val body = readHttpBody(reader, contentLength)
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
            val candidates = mutableListOf<Pair<Int, String>>()
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val name = iface.name.lowercase()
                if (name.startsWith("tun") || name.startsWith("tap") || name.startsWith("ppp") || name.startsWith("dummy")) {
                    continue
                }
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val host = addr.hostAddress ?: continue
                        val priority = when {
                            (name.startsWith("wlan") || name.startsWith("eth")) && addr.isSiteLocalAddress -> 0
                            addr.isSiteLocalAddress -> 1
                            else -> 2
                        }
                        candidates += priority to host
                    }
                }
            }
            candidates.minByOrNull { it.first }?.second
        } catch (_: Exception) {
            null
        }
    }
}
