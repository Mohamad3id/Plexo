package com.example.data.sync

import android.net.Uri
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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.TimeUnit

@Serializable
data class ControlPanelDeviceBinding(
    val id: String = "",
    val macAddress: String,
    val activationKey: String,
    val authMethod: String = "USERNAME_PASSWORD",
    val serverName: String = "",
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val activationCode: String = "",
    val m3uUrl: String = "",
    val notes: String = "",
    val updatedAtMs: Long = 0L,
)

object ControlPanelService {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val secureRandom = SecureRandom()
    private val macRegex = Regex("^([0-9A-F]{2}:){5}[0-9A-F]{2}$")

    private var webServerSocket: ServerSocket? = null
    private var webServerJob: Job? = null
    private val serverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun normalizeMacAddress(raw: String): String {
        val hexOnly = raw.uppercase(Locale.ROOT).filter { it in '0'..'9' || it in 'A'..'F' }
        if (hexOnly.length != 12) return raw.trim().uppercase(Locale.ROOT)
        return hexOnly.chunked(2).joinToString(":")
    }

    fun isValidMacAddress(raw: String): Boolean {
        val norm = normalizeMacAddress(raw)
        return macRegex.matches(norm)
    }

    fun normalizeActivationKey(raw: String): String =
        raw.trim().uppercase(Locale.ROOT).replace(" ", "")

    fun isValidActivationKey(raw: String): Boolean {
        val clean = normalizeActivationKey(raw)
        return clean.length >= 4 && clean.all { it.isLetterOrDigit() }
    }

    fun generateDeterministicMac(seed: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest((seed.ifBlank { "plexo_default_device" }).toByteArray(Charsets.UTF_8))
        // Locally administered + unicast bit (x2:xx:xx:xx:xx:xx)
        val b0 = (bytes[0].toInt() and 0xFC) or 0x02
        val octets = intArrayOf(
            b0 and 0xFF,
            bytes[1].toInt() and 0xFF,
            bytes[2].toInt() and 0xFF,
            bytes[3].toInt() and 0xFF,
            bytes[4].toInt() and 0xFF,
            bytes[5].toInt() and 0xFF,
        )
        return octets.joinToString(":") { String.format(Locale.US, "%02X", it) }
    }

    fun generateRandomActivationKey(length: Int = 6): String {
        val digits = StringBuilder(length)
        repeat(length.coerceIn(4, 10)) {
            digits.append(secureRandom.nextInt(10))
        }
        return digits.toString()
    }

    fun encodeBindingsList(list: List<ControlPanelDeviceBinding>): String =
        json.encodeToString(list)

    fun decodeBindingsList(rawJson: String): List<ControlPanelDeviceBinding> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<ControlPanelDeviceBinding>>(rawJson) }
            .getOrDefault(emptyList())
    }

    fun parseControlPanelBindingJson(rawJson: String): ControlPanelDeviceBinding? {
        val trimmed = rawJson.trim()
        if (trimmed.isBlank()) return null
        return runCatching {
            val element = json.parseToJsonElement(trimmed)
            val obj = when (element) {
                is JsonObject -> element.obj("device") ?: element.obj("data") ?: element.obj("result") ?: element
                is JsonArray -> (element.firstOrNull() as? JsonObject) ?: return null
                else -> return null
            }
            obj.toBindingOrNull()
        }.getOrNull()
    }

    fun parseControlPanelBindingsListJson(rawJson: String): List<ControlPanelDeviceBinding> {
        val trimmed = rawJson.trim()
        if (trimmed.isBlank()) return emptyList()
        return runCatching {
            val element = json.parseToJsonElement(trimmed)
            val arr = when (element) {
                is JsonArray -> element
                is JsonObject -> element.arr("devices") ?: element.arr("data") ?: element.arr("items")
                else -> null
            } ?: return emptyList()
            arr.mapNotNull { (it as? JsonObject)?.toBindingOrNull() }
        }.getOrDefault(emptyList())
    }

    private fun JsonObject.toBindingOrNull(): ControlPanelDeviceBinding? {
        val mac = normalizeMacAddress(str("macAddress").ifBlank { str("mac") })
        val key = normalizeActivationKey(str("activationKey").ifBlank { str("key").ifBlank { str("activation_key") } })
        if (mac.isBlank() || key.isBlank()) return null
        val auth = str("authMethod").ifBlank { str("method").ifBlank { "USERNAME_PASSWORD" } }
        val srvName = str("serverName").ifBlank { str("name") }
        val srvUrl = str("serverUrl").ifBlank { str("url") }
        val user = str("username").ifBlank { str("user") }
        val pass = str("password").ifBlank { str("pass") }
        val actCode = str("activationCode").ifBlank { str("code") }
        val m3u = str("m3uUrl").ifBlank { str("m3u") }
        val notes = str("notes").ifBlank { str("note") }
        val updated = str("updatedAtMs").toLongOrNull() ?: System.currentTimeMillis()
        return ControlPanelDeviceBinding(
            id = str("id").ifBlank { "${mac}_$key" },
            macAddress = mac,
            activationKey = key,
            authMethod = auth,
            serverName = srvName,
            serverUrl = srvUrl,
            username = user,
            password = pass,
            activationCode = actCode,
            m3uUrl = m3u,
            notes = notes,
            updatedAtMs = updated,
        )
    }

    suspend fun fetchBindingFromRemotePanel(
        baseUrl: String,
        macAddress: String,
        activationKey: String,
    ): Result<ControlPanelDeviceBinding?> = withContext(Dispatchers.IO) {
        val cleanBase = baseUrl.trim().trimEnd('/')
        if (!cleanBase.startsWith("http://", ignoreCase = true) &&
            !cleanBase.startsWith("https://", ignoreCase = true)
        ) {
            return@withContext Result.failure(IllegalArgumentException("Invalid panel URL"))
        }
        val normMac = normalizeMacAddress(macAddress)
        val normKey = normalizeActivationKey(activationKey)
        val endpoint = when {
            cleanBase.endsWith(".json", ignoreCase = true) || cleanBase.contains("/api/device") -> cleanBase
            else -> "$cleanBase/api/device?mac=${Uri.encode(normMac)}&key=${Uri.encode(normKey)}"
        }
        runCatching {
            val req = Request.Builder()
                .url(endpoint)
                .header("User-Agent", "Plexo-ControlPanel/1.0")
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) return@use null
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = resp.body?.string().orEmpty()
                if (body.isBlank() || body.trimStart().startsWith("<")) return@use null
                val list = parseControlPanelBindingsListJson(body)
                if (list.isNotEmpty()) {
                    return@use list.firstOrNull {
                        normalizeMacAddress(it.macAddress) == normMac &&
                            normalizeActivationKey(it.activationKey) == normKey
                    }
                }
                parseControlPanelBindingJson(body)?.takeIf {
                    normalizeMacAddress(it.macAddress) == normMac &&
                        normalizeActivationKey(it.activationKey) == normKey
                }
            }
        }
    }

    suspend fun pushBindingToRemotePanel(
        baseUrl: String,
        binding: ControlPanelDeviceBinding,
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val cleanBase = baseUrl.trim().trimEnd('/')
        if (!cleanBase.startsWith("http://", ignoreCase = true) &&
            !cleanBase.startsWith("https://", ignoreCase = true)
        ) {
            return@withContext Result.failure(IllegalArgumentException("Invalid panel URL"))
        }
        val endpoint = if (cleanBase.endsWith("/api/devices")) cleanBase else "$cleanBase/api/devices"
        runCatching {
            val payload = json.encodeToString(binding)
            val req = Request.Builder()
                .url(endpoint)
                .header("User-Agent", "Plexo-ControlPanel/1.0")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                true
            }
        }
    }

    fun startWebControlPanelServer(
        deviceMac: String,
        deviceKey: String,
        isArabic: Boolean,
        bindingsProvider: () -> List<ControlPanelDeviceBinding>,
        onUpsertBinding: (ControlPanelDeviceBinding) -> Unit,
        onDeleteBinding: (macAddress: String) -> Unit,
    ): String? {
        stopWebControlPanelServer()
        val localIp = findLocalIpv4Address() ?: return null
        return try {
            val server = ServerSocket(0)
            webServerSocket = server
            val port = server.localPort
            webServerJob = serverScope.launch {
                while (isActive && !server.isClosed) {
                    try {
                        val socket = server.accept()
                        launch {
                            handleWebClient(
                                socket = socket,
                                deviceMac = deviceMac,
                                deviceKey = deviceKey,
                                isArabic = isArabic,
                                bindingsProvider = bindingsProvider,
                                onUpsertBinding = onUpsertBinding,
                                onDeleteBinding = onDeleteBinding,
                            )
                        }
                    } catch (_: Exception) {
                        if (server.isClosed) break
                    }
                }
            }
            "http://$localIp:$port/panel"
        } catch (_: Exception) {
            null
        }
    }

    fun stopWebControlPanelServer() {
        webServerJob?.cancel()
        webServerJob = null
        try {
            webServerSocket?.close()
        } catch (_: Exception) {
        }
        webServerSocket = null
    }

    private fun handleWebClient(
        socket: Socket,
        deviceMac: String,
        deviceKey: String,
        isArabic: Boolean,
        bindingsProvider: () -> List<ControlPanelDeviceBinding>,
        onUpsertBinding: (ControlPanelDeviceBinding) -> Unit,
        onDeleteBinding: (String) -> Unit,
    ) {
        socket.use { sock ->
            val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
            val requestLine = reader.readLine() ?: return
            val parts = requestLine.split(" ")
            val method = parts.getOrNull(0)?.uppercase(Locale.ROOT).orEmpty()
            val fullPath = parts.getOrNull(1).orEmpty()
            val pathOnly = fullPath.substringBefore('?')
            val queryStr = fullPath.substringAfter('?', "")
            val queryParams = parseQueryString(queryStr)

            var contentLength = 0
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isBlank()) break
                if (line.startsWith("Content-Length:", ignoreCase = true)) {
                    contentLength = line.substringAfter(':').trim().toIntOrNull() ?: 0
                }
            }
            val output = sock.getOutputStream()

            when {
                method == "OPTIONS" -> {
                    writeHttpResponse(output, 200, "OK", "text/plain", ByteArray(0))
                }

                method == "GET" && pathOnly == "/api/devices" -> {
                    val body = encodeBindingsList(bindingsProvider()).toByteArray(Charsets.UTF_8)
                    writeHttpResponse(output, 200, "OK", "application/json; charset=utf-8", body)
                }

                method == "GET" && pathOnly == "/api/device" -> {
                    val mac = normalizeMacAddress(queryParams["mac"].orEmpty())
                    val key = normalizeActivationKey(queryParams["key"].orEmpty())
                    val match = bindingsProvider().firstOrNull {
                        normalizeMacAddress(it.macAddress) == mac &&
                            normalizeActivationKey(it.activationKey) == key
                    }
                    if (match != null) {
                        val body = json.encodeToString(match).toByteArray(Charsets.UTF_8)
                        writeHttpResponse(output, 200, "OK", "application/json; charset=utf-8", body)
                    } else {
                        val body = "{\"error\":\"not_found\"}".toByteArray(Charsets.UTF_8)
                        writeHttpResponse(output, 404, "Not Found", "application/json; charset=utf-8", body)
                    }
                }

                method == "DELETE" && pathOnly == "/api/devices" -> {
                    val mac = normalizeMacAddress(queryParams["mac"].orEmpty())
                    if (mac.isNotBlank()) onDeleteBinding(mac)
                    val body = "{\"status\":\"deleted\"}".toByteArray(Charsets.UTF_8)
                    writeHttpResponse(output, 200, "OK", "application/json; charset=utf-8", body)
                }

                method == "POST" && pathOnly == "/api/devices" -> {
                    val rawBody = readHttpBody(reader, contentLength)
                    val parsed = parseControlPanelBindingJson(rawBody)
                        ?: parseFormBinding(rawBody)
                    if (parsed != null && isValidMacAddress(parsed.macAddress) && isValidActivationKey(parsed.activationKey)) {
                        onUpsertBinding(parsed.copy(updatedAtMs = System.currentTimeMillis()))
                        val matchedThisApp = normalizeMacAddress(parsed.macAddress) == normalizeMacAddress(deviceMac) &&
                            normalizeActivationKey(parsed.activationKey) == normalizeActivationKey(deviceKey)
                        val resp = "{\"status\":\"saved\",\"activated\":$matchedThisApp}".toByteArray(Charsets.UTF_8)
                        writeHttpResponse(output, 200, "OK", "application/json; charset=utf-8", resp)
                    } else {
                        val resp = "{\"status\":\"invalid\"}".toByteArray(Charsets.UTF_8)
                        writeHttpResponse(output, 400, "Bad Request", "application/json; charset=utf-8", resp)
                    }
                }

                else -> {
                    val html = buildWebPanelHtml(deviceMac, deviceKey, isArabic)
                    writeHttpResponse(output, 200, "OK", "text/html; charset=utf-8", html.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    private fun parseFormBinding(rawBody: String): ControlPanelDeviceBinding? {
        val params = parseQueryString(rawBody)
        val mac = normalizeMacAddress(params["macAddress"].orEmpty())
        val key = normalizeActivationKey(params["activationKey"].orEmpty())
        if (mac.isBlank() || key.isBlank()) return null
        return ControlPanelDeviceBinding(
            id = "${mac}_$key",
            macAddress = mac,
            activationKey = key,
            authMethod = params["authMethod"].orEmpty().ifBlank { "USERNAME_PASSWORD" },
            serverName = params["serverName"].orEmpty(),
            serverUrl = params["serverUrl"].orEmpty(),
            username = params["username"].orEmpty(),
            password = params["password"].orEmpty(),
            activationCode = params["activationCode"].orEmpty(),
            m3uUrl = params["m3uUrl"].orEmpty(),
            notes = params["notes"].orEmpty(),
            updatedAtMs = System.currentTimeMillis(),
        )
    }

    private fun parseQueryString(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        val map = LinkedHashMap<String, String>()
        for (pair in query.split('&')) {
            val k = URLDecoder.decode(pair.substringBefore('='), "UTF-8")
            val v = URLDecoder.decode(pair.substringAfter('=', ""), "UTF-8")
            if (k.isNotBlank()) map[k] = v
        }
        return map
    }

    private fun readHttpBody(reader: BufferedReader, contentLength: Int): String {
        if (contentLength <= 0) return ""
        val buf = CharArray(contentLength.coerceAtMost(65_536))
        var read = 0
        while (read < buf.size) {
            val n = reader.read(buf, read, buf.size - read)
            if (n <= 0) break
            read += n
        }
        return String(buf, 0, read)
    }

    private fun writeHttpResponse(
        output: java.io.OutputStream,
        statusCode: Int,
        reason: String,
        contentType: String,
        body: ByteArray,
    ) {
        val headers = buildString {
            append("HTTP/1.1 $statusCode $reason\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${body.size}\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Access-Control-Allow-Methods: GET, POST, DELETE, OPTIONS\r\n")
            append("Access-Control-Allow-Headers: Content-Type\r\n")
            append("Connection: close\r\n\r\n")
        }.toByteArray(Charsets.UTF_8)
        output.write(headers)
        output.write(body)
        output.flush()
    }

    private fun findLocalIpv4Address(): String? {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        return addr.hostAddress
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun buildWebPanelHtml(deviceMac: String, deviceKey: String, isArabic: Boolean): String {
        val dir = if (isArabic) "rtl" else "ltr"
        val title = if (isArabic) "لوحة تحكم Plexo الموحدة • التفعيل عبر MAC" else "Plexo Unified Control Panel • MAC Activation"
        val heading = if (isArabic) "🖥️ لوحة تحكم Plexo الموحدة بـ MAC" else "🖥️ Plexo Unified MAC Control Panel"
        val sub = if (isArabic) "استلم رقم الماك ومفتاح التفعيل وأدخل أو عدّل اشتراك المشترك فوراً" else "Receive subscriber MAC + Activation Key and provision or edit subscriptions"
        val macLbl = if (isArabic) "رقم الماك (MAC Address)" else "MAC Address"
        val keyLbl = if (isArabic) "مفتاح التفعيل" else "Activation Key"
        val methodLbl = if (isArabic) "نوع الاشتراك" else "Subscription Type"
        val saveLbl = if (isArabic) "حفظ وتفعيل المشترك" else "Save & Activate Subscriber"
        val fillLbl = if (isArabic) "تعبئة هذا الجهاز تلقائياً" else "Use This Screen MAC & Key"
        val devicesLbl = if (isArabic) "الأجهزة والمشتركون المسجّلون" else "Registered Subscribers"
        val editLbl = if (isArabic) "تعديل" else "Edit"
        val delLbl = if (isArabic) "حذف" else "Delete"
        return """
<!doctype html>
<html dir="$dir">
<head>
<meta charset="utf-8"/>
<meta name="viewport" content="width=device-width,initial-scale=1"/>
<title>$title</title>
<style>
body{margin:0;background:#0a0b10;color:#f5f6fa;font-family:system-ui,-apple-system,sans-serif;padding:20px}
.wrap{max-width:740px;margin:0 auto;display:grid;gap:16px}
.card{background:#151822;border:1px solid #2b3145;border-radius:16px;padding:18px}
h1{margin:0 0 6px;color:#ffd166;font-size:22px}
.sub{margin:0;color:#9aa3b8;font-size:13px}
.badge{display:inline-block;background:#1f2536;border:1px solid #38bdf8;color:#38bdf8;padding:6px 10px;border-radius:10px;font-weight:700;font-size:13px;margin:6px 6px 0 0}
label{display:block;font-size:12px;color:#b8c1d9;margin:10px 0 4px}
input,select{width:100%;box-sizing:border-box;padding:11px;border-radius:10px;border:1px solid #313952;background:#0e1118;color:#fff;font-size:14px}
button{cursor:pointer;border:0;border-radius:10px;padding:10px 14px;font-weight:700;font-size:13px}
.btn-primary{background:#e50914;color:#fff;width:100%;margin-top:14px;padding:12px 16px;font-size:14px}
.btn-sec{background:#1e2638;color:#ffd166;border:1px solid #ffd166;margin-top:8px}
.item{display:flex;justify-content:space-between;align-items:center;gap:10px;padding:10px;border-radius:10px;background:#0e1118;border:1px solid #252b3d;margin-top:8px}
.actions{display:flex;gap:6px}
.edit{background:#1e3a5f;color:#7dd3fc;padding:6px 10px;font-size:12px}
.del{background:#7f1d1d;color:#fecaca;padding:6px 10px;font-size:12px}
#status{margin-top:10px;font-size:13px;color:#34d399;font-weight:700}
</style>
</head>
<body>
<div class="wrap">
  <div class="card">
    <h1>$heading</h1>
    <p class="sub">$sub</p>
    <div>
      <span class="badge">$macLbl: $deviceMac</span>
      <span class="badge">$keyLbl: $deviceKey</span>
    </div>
    <button type="button" class="btn-sec" onclick="fillThisDevice()">$fillLbl</button>
  </div>
  <div class="card">
    <form id="panelForm" onsubmit="submitForm(event)">
      <label>$macLbl</label>
      <input id="mac" required placeholder="A2:1B:2C:3D:4E:5F" value="$deviceMac"/>
      <label>$keyLbl</label>
      <input id="key" required placeholder="123456" value="$deviceKey"/>
      <label>$methodLbl</label>
      <select id="method" onchange="toggleFields()">
        <option value="USERNAME_PASSWORD">User & Password</option>
        <option value="XTREAM_SERVER">Xtream URL + User + Pass</option>
        <option value="ACTIVATION_CODE_12">12-Digit Activation Code</option>
        <option value="M3U_PLAYLIST">M3U / M3U8 URL</option>
      </select>
      <label>Server Name</label>
      <input id="srvName" placeholder="Plexo VIP"/>
      <div id="urlWrap"><label>Server URL</label><input id="srvUrl" placeholder="http://host:8080"/></div>
      <div id="userWrap"><label>Username</label><input id="user"/><label>Password</label><input id="pass" type="password"/></div>
      <div id="codeWrap" style="display:none"><label>12-Digit Code</label><input id="actCode" placeholder="123456789012"/></div>
      <div id="m3uWrap" style="display:none"><label>M3U URL</label><input id="m3u" placeholder="https://.../playlist.m3u"/></div>
      <label>Notes</label>
      <input id="notes"/>
      <button type="submit" class="btn-primary">$saveLbl</button>
      <div id="status"></div>
    </form>
  </div>
  <div class="card">
    <h3 style="margin:0 0 8px">$devicesLbl</h3>
    <div id="list"></div>
  </div>
</div>
<script>
let cachedDevices=[];
function fillThisDevice(){document.getElementById('mac').value='$deviceMac';document.getElementById('key').value='$deviceKey';}
function toggleFields(){
  var m=document.getElementById('method').value;
  document.getElementById('m3uWrap').style.display=(m==='M3U_PLAYLIST')?'block':'none';
  document.getElementById('codeWrap').style.display=(m==='ACTIVATION_CODE_12')?'block':'none';
  document.getElementById('userWrap').style.display=(m==='USERNAME_PASSWORD'||m==='XTREAM_SERVER')?'block':'none';
  document.getElementById('urlWrap').style.display=(m==='XTREAM_SERVER')?'block':'none';
}
function editDev(idx){
  var d=cachedDevices[idx]; if(!d) return;
  document.getElementById('mac').value=d.macAddress||'';
  document.getElementById('key').value=d.activationKey||'';
  document.getElementById('method').value=d.authMethod||'USERNAME_PASSWORD';
  document.getElementById('srvName').value=d.serverName||'';
  document.getElementById('srvUrl').value=d.serverUrl||'';
  document.getElementById('user').value=d.username||'';
  document.getElementById('pass').value=d.password||'';
  document.getElementById('actCode').value=d.activationCode||'';
  document.getElementById('m3u').value=d.m3uUrl||'';
  document.getElementById('notes').value=d.notes||'';
  toggleFields();
  window.scrollTo({top:0,behavior:'smooth'});
}
async function loadDevices(){
  const r=await fetch('/api/devices'); const arr=await r.json();
  cachedDevices=arr||[];
  const el=document.getElementById('list'); el.innerHTML='';
  cachedDevices.forEach((d,idx)=>{
    const div=document.createElement('div'); div.className='item';
    div.innerHTML='<div><b>'+d.macAddress+'</b> ('+d.activationKey+')<br><small>'+(d.serverName||d.authMethod)+(d.notes?' • '+d.notes:'')+'</small></div>'
      +'<div class="actions"><button type="button" class="edit" onclick="editDev('+idx+')">$editLbl</button>'
      +'<button type="button" class="del" onclick="delDev(\''+encodeURIComponent(d.macAddress)+'\')">$delLbl</button></div>';
    el.appendChild(div);
  });
}
async function delDev(mac){await fetch('/api/devices?mac='+mac,{method:'DELETE'}); loadDevices();}
async function submitForm(e){
  e.preventDefault();
  const payload={
    macAddress:document.getElementById('mac').value,
    activationKey:document.getElementById('key').value,
    authMethod:document.getElementById('method').value,
    serverName:document.getElementById('srvName').value,
    serverUrl:document.getElementById('srvUrl').value,
    username:document.getElementById('user').value,
    password:document.getElementById('pass').value,
    activationCode:document.getElementById('actCode').value,
    m3uUrl:document.getElementById('m3u').value,
    notes:document.getElementById('notes').value
  };
  const r=await fetch('/api/devices',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(payload)});
  const res=await r.json();
  document.getElementById('status').innerText=res.activated?'Saved & Activated on App!':'Saved to Panel!';
  loadDevices();
}
toggleFields(); loadDevices();
</script>
</body>
</html>
""".trimIndent()
    }

    private fun JsonObject.str(key: String): String =
        (this[key] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()

    private fun JsonObject.obj(key: String): JsonObject? =
        this[key] as? JsonObject

    private fun JsonObject.arr(key: String): JsonArray? =
        this[key] as? JsonArray
}
