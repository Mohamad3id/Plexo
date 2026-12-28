package com.example.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.TimeUnit

@Serializable
data class ControlPanelServerEntry(
    val id: String = "",
    val name: String = "",
    val authMethod: String = "USERNAME_PASSWORD",
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val activationCode: String = "",
    val m3uUrl: String = "",
    val isDefault: Boolean = false,
    val isConnected: Boolean = false,
    val updatedAtMs: Long = 0L,
) {
    fun hasProvisionedCredentials(): Boolean {
        val normMethod = resolvedAuthMethodName()
        return when (normMethod) {
            "M3U_PLAYLIST" -> m3uUrl.isNotBlank() || serverUrl.contains("get.php", ignoreCase = true) ||
                serverUrl.contains(".m3u", ignoreCase = true)
            "ACTIVATION_CODE_12" -> activationCode.filter { it.isDigit() }.length == 12
            "XTREAM_SERVER" -> serverUrl.isNotBlank() && username.isNotBlank() && password.isNotBlank()
            else -> username.isNotBlank() && password.isNotBlank()
        }
    }

    fun resolvedAuthMethodName(): String {
        val raw = authMethod.trim().uppercase(Locale.ROOT)
        return when {
            raw == "M3U_PLAYLIST" || raw == "M3U" || raw == "PLAYLIST" -> "M3U_PLAYLIST"
            raw == "ACTIVATION_CODE_12" || raw == "ACTIVATION_CODE" || raw == "CODE" -> "ACTIVATION_CODE_12"
            raw == "XTREAM_SERVER" || raw == "XTREAM" || raw == "SERVER_URL" -> "XTREAM_SERVER"
            raw == "USERNAME_PASSWORD" || raw == "USER_PASS" ->
                if (serverUrl.isNotBlank() && !serverUrl.contains("get.php", ignoreCase = true)) "XTREAM_SERVER" else "USERNAME_PASSWORD"
            m3uUrl.isNotBlank() -> "M3U_PLAYLIST"
            activationCode.filter { it.isDigit() }.length == 12 -> "ACTIVATION_CODE_12"
            serverUrl.isNotBlank() && username.isNotBlank() && password.isNotBlank() -> "XTREAM_SERVER"
            else -> "USERNAME_PASSWORD"
        }
    }
}

@Serializable
data class ControlPanelDeviceBinding(
    val id: String = "",
    val macAddress: String,
    val activationKey: String,
    val subscriberName: String = "",
    val activated: Boolean = true,
    val allowManualUserPass: Boolean = true,
    val allowMacInput: Boolean = true,
    val allowServerUrlInput: Boolean = true,
    val authMethod: String = "USERNAME_PASSWORD",
    val serverName: String = "",
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val activationCode: String = "",
    val m3uUrl: String = "",
    val servers: List<ControlPanelServerEntry> = emptyList(),
    val notes: String = "",
    val updatedAtMs: Long = 0L,
) {
    private fun primaryServerEntryOrNull(): ControlPanelServerEntry? {
        val entry = ControlPanelServerEntry(
            id = "${id.ifBlank { "${macAddress}_$activationKey" }}_primary",
            name = serverName,
            authMethod = authMethod,
            serverUrl = serverUrl,
            username = username,
            password = password,
            activationCode = activationCode,
            m3uUrl = m3uUrl,
            isDefault = true,
            updatedAtMs = updatedAtMs,
        )
        return entry.takeIf { it.hasProvisionedCredentials() }
    }

    fun allProvisionedServers(extraServers: List<ControlPanelServerEntry> = emptyList()): List<ControlPanelServerEntry> {
        val combined = ArrayList<ControlPanelServerEntry>(servers.size + extraServers.size + 1)
        combined.addAll(servers)
        primaryServerEntryOrNull()?.let { combined.add(it) }
        combined.addAll(extraServers)
        return ControlPanelService.dedupeProvisionedServers(combined)
    }

    fun hasProvisionedCredentials(): Boolean = allProvisionedServers().isNotEmpty()

    fun isAnyInputMethodEnabled(): Boolean =
        allowMacInput || allowManualUserPass || allowServerUrlInput
}

@Serializable
data class AdminPanelMessage(
    val id: String,
    val title: String,
    val body: String,
    val priority: String = "INFO",
    val targetMac: String = "",
    val targetDeviceId: String = "",
    val createdAtMs: Long = 0L,
)

@Serializable
data class DeviceHeartbeatRequest(
    val macAddress: String,
    val activationKey: String,
    val deviceName: String,
    val deviceType: String,
    val appVersion: String,
    val networkType: String,
    val isAppSignedIn: Boolean,
    val activeServerName: String = "",
    val activeServerUrl: String = "",
    val activeServerAuthMethod: String = "",
    val activeUsername: String = "",
    val publicIp: String = "",
    val country: String = "",
    val countryCode: String = "",
    val city: String = "",
    val isp: String = "",
    val timezone: String = "",
    val localeCountry: String = "",
)

data class ControlPanelPollOutcome(
    val registeredOnPanel: Boolean = false,
    val binding: ControlPanelDeviceBinding? = null,
    val adminMessages: List<AdminPanelMessage> = emptyList(),
    val panelServers: List<ControlPanelServerEntry> = emptyList(),
)

object ControlPanelService {

    const val DEFAULT_CONTROL_PANEL_URL = "https://plexo-control-panel.onrender.com"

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

    fun detectNetworkType(context: Context): String {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return "Unknown"
            val network = cm.activeNetwork ?: return "Offline"
            val caps = cm.getNetworkCapabilities(network) ?: return "Offline"
            val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            if (!hasInternet) return "Offline"
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
                else -> "Online"
            }
        }.getOrDefault("Unknown")
    }

    fun encodeBindingsList(list: List<ControlPanelDeviceBinding>): String =
        json.encodeToString(list)

    fun decodeBindingsList(rawJson: String): List<ControlPanelDeviceBinding> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<ControlPanelDeviceBinding>>(rawJson) }
            .getOrDefault(emptyList())
    }

    fun encodeMessagesList(list: List<AdminPanelMessage>): String =
        json.encodeToString(list)

    fun decodeMessagesList(rawJson: String): List<AdminPanelMessage> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<AdminPanelMessage>>(rawJson) }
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

    fun dedupeProvisionedServers(entries: List<ControlPanelServerEntry>): List<ControlPanelServerEntry> {
        val seen = LinkedHashMap<String, ControlPanelServerEntry>()
        for (entry in entries) {
            if (!entry.hasProvisionedCredentials()) continue
            val normMethod = entry.resolvedAuthMethodName()
            val normUrl = entry.serverUrl.trim().trimEnd('/').lowercase(Locale.ROOT)
            val normM3u = entry.m3uUrl.trim().lowercase(Locale.ROOT)
            val normUser = entry.username.trim().lowercase(Locale.ROOT)
            val normCode = entry.activationCode.filter { it.isDigit() }
            val key = when (normMethod) {
                "M3U_PLAYLIST" -> "M3U|${normM3u.ifBlank { normUrl }}"
                "ACTIVATION_CODE_12" -> "CODE|$normCode"
                "XTREAM_SERVER" -> "XTREAM|$normUrl|$normUser"
                else -> "USER|$normUser"
            }
            val existing = seen[key]
            if (existing == null) {
                seen[key] = entry.copy(authMethod = normMethod)
            } else {
                // Keep richer metadata / default flag when merging duplicate server entries
                seen[key] = existing.copy(
                    name = existing.name.ifBlank { entry.name },
                    serverUrl = existing.serverUrl.ifBlank { entry.serverUrl },
                    password = existing.password.ifBlank { entry.password },
                    m3uUrl = existing.m3uUrl.ifBlank { entry.m3uUrl },
                    isDefault = existing.isDefault || entry.isDefault,
                    isConnected = existing.isConnected || entry.isConnected,
                    updatedAtMs = maxOf(existing.updatedAtMs, entry.updatedAtMs),
                )
            }
        }
        return seen.values.toList()
    }

    fun resolveDefaultServer(entries: List<ControlPanelServerEntry>): ControlPanelServerEntry? {
        val valid = dedupeProvisionedServers(entries)
        return valid.firstOrNull { it.isDefault }
            ?: valid.firstOrNull { it.isConnected }
            ?: valid.firstOrNull()
    }

    fun buildServersSignature(entries: List<ControlPanelServerEntry>): String {
        val valid = dedupeProvisionedServers(entries)
        if (valid.isEmpty()) return ""
        return valid.joinToString("||") { s ->
            "${s.resolvedAuthMethodName()}|${s.name.trim()}|${s.serverUrl.trim().trimEnd('/')}|${s.username.trim()}|${s.password.hashCode()}|${s.m3uUrl.trim()}|${s.activationCode.filter { it.isDigit() }}|${s.isDefault}"
        }
    }

    fun parseHeartbeatResponseJson(rawJson: String): ControlPanelPollOutcome {
        val trimmed = rawJson.trim()
        if (trimmed.isBlank()) return ControlPanelPollOutcome()
        return runCatching {
            val root = json.parseToJsonElement(trimmed) as? JsonObject ?: return ControlPanelPollOutcome()
            val registered = root.bool("registered", defaultValue = root.obj("device") != null)
            val binding = (root.obj("device") ?: root.takeIf { it["macAddress"] != null || it["mac"] != null })
                ?.toBindingOrNull()
            val messagesArr = root.arr("adminMessages") ?: root.arr("messages")
            val messages = messagesArr?.mapNotNull { (it as? JsonObject)?.toAdminMessageOrNull() }.orEmpty()
            val rootServersArr = root.arr("servers") ?: root.arr("playlists") ?: root.arr("accounts")
            val rootServers = rootServersArr?.mapNotNull { (it as? JsonObject)?.toServerEntryOrNull() }.orEmpty()
            ControlPanelPollOutcome(
                registeredOnPanel = registered,
                binding = binding,
                adminMessages = messages,
                panelServers = dedupeProvisionedServers(rootServers),
            )
        }.getOrDefault(ControlPanelPollOutcome())
    }

    fun parseServersListJson(rawJson: String): List<ControlPanelServerEntry> {
        val trimmed = rawJson.trim()
        if (trimmed.isBlank() || trimmed.startsWith("<")) return emptyList()
        return runCatching {
            val element = json.parseToJsonElement(trimmed)
            val arr = when (element) {
                is JsonArray -> element
                is JsonObject -> element.arr("servers") ?: element.arr("data") ?: element.arr("items") ?: element.arr("playlists")
                else -> null
            } ?: return emptyList()
            dedupeProvisionedServers(arr.mapNotNull { (it as? JsonObject)?.toServerEntryOrNull() })
        }.getOrDefault(emptyList())
    }

    fun parseActivationDeepLink(rawLink: String): ControlPanelDeviceBinding? {
        val trimmed = rawLink.trim()
        if (trimmed.isBlank()) return null
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        if (!uri.scheme.equals("plexo", ignoreCase = true)) return null
        val host = (uri.host ?: uri.authority).orEmpty().lowercase(Locale.ROOT)
        if (host != "activate" && host != "sync") return null

        val queryMap = parseQueryString(uri.rawQuery.orEmpty())
        val rawMac = queryMap["mac"] ?: queryMap["macAddress"] ?: ""
        val rawKey = queryMap["id"]
            ?: queryMap["key"]
            ?: queryMap["deviceId"]
            ?: queryMap["activationKey"]
            ?: ""

        val mac = normalizeMacAddress(rawMac)
        val key = normalizeActivationKey(rawKey)
        if (!isValidMacAddress(mac) || !isValidActivationKey(key)) return null

        val method = (queryMap["method"] ?: "USERNAME_PASSWORD")
            .trim()
            .ifBlank { "USERNAME_PASSWORD" }
        val activated = queryMap["activated"]?.let { it != "0" && !it.equals("false", ignoreCase = true) } ?: true
        val allowManual = queryMap["manual"]?.let { it != "0" && !it.equals("false", ignoreCase = true) } ?: true
        val allowMac = (queryMap["allowMac"] ?: queryMap["macEnabled"])
            ?.let { it != "0" && !it.equals("false", ignoreCase = true) } ?: true
        val allowServer = (queryMap["allowServer"] ?: queryMap["serverUrlEnabled"])
            ?.let { it != "0" && !it.equals("false", ignoreCase = true) } ?: true
        val srvName = (queryMap["name"] ?: queryMap["serverName"]).orEmpty().trim()
        val srvUrl = (queryMap["url"] ?: queryMap["serverUrl"]).orEmpty().trim()
        val user = (queryMap["user"] ?: queryMap["username"]).orEmpty().trim()
        val pass = (queryMap["pass"] ?: queryMap["password"]).orEmpty().trim()
        val actCode = (queryMap["code"] ?: queryMap["activationCode"]).orEmpty().trim()
        val m3u = (queryMap["m3u"] ?: queryMap["m3uUrl"]).orEmpty().trim()
        val notes = queryMap["notes"].orEmpty().trim()

        return ControlPanelDeviceBinding(
            id = "${mac}_$key",
            macAddress = mac,
            activationKey = key,
            activated = activated,
            allowManualUserPass = allowManual,
            allowMacInput = allowMac,
            allowServerUrlInput = allowServer,
            authMethod = method,
            serverName = srvName,
            serverUrl = srvUrl,
            username = user,
            password = pass,
            activationCode = actCode,
            m3uUrl = m3u,
            notes = notes,
            updatedAtMs = System.currentTimeMillis(),
        )
    }

    private fun JsonObject.toBindingOrNull(): ControlPanelDeviceBinding? {
        val mac = normalizeMacAddress(str("macAddress").ifBlank { str("mac") })
        val key = normalizeActivationKey(
            str("activationKey")
                .ifBlank { str("deviceId") }
                .ifBlank { str("device_id") }
                .ifBlank { str("key") }
                .ifBlank { str("activation_key") }
                .ifBlank { str("id").takeIf { !it.contains(":") }.orEmpty() }
        )
        if (mac.isBlank() || key.isBlank()) return null
        val auth = str("authMethod").ifBlank { str("method").ifBlank { "USERNAME_PASSWORD" } }
        val subscriberName = str("subscriberName").ifBlank { str("customerName") }
        val activated = bool("activated", defaultValue = true)
        val explicitModes = parseAllowedInputModes(this)
        val allowManual = boolAny(
            "allowManualUserPass", "allowUserPass", "enableUserPass", "userPassEnabled",
            defaultValue = explicitModes?.let { "USER_PASS" in it } ?: true,
        )
        val allowMac = boolAny(
            "allowMacInput", "allowMac", "enableMac", "macEnabled",
            defaultValue = explicitModes?.let { "MAC" in it } ?: true,
        )
        val allowServer = boolAny(
            "allowServerUrlInput", "allowServerUrl", "allowServerDetails", "enableServerUrl", "serverUrlEnabled",
            defaultValue = explicitModes?.let { "SERVER_URL" in it } ?: true,
        )
        val srvName = str("serverName").ifBlank { str("name") }
        val srvUrl = str("serverUrl").ifBlank { str("url") }
        val user = str("username").ifBlank { str("user") }
        val pass = str("password").ifBlank { str("pass") }
        val actCode = str("activationCode").ifBlank { str("code") }
        val m3u = str("m3uUrl").ifBlank { str("m3u") }
        val parsedServers = (arr("servers") ?: arr("playlists") ?: arr("accounts"))
            ?.mapNotNull { (it as? JsonObject)?.toServerEntryOrNull() }
            .orEmpty()
        val notes = str("notes").ifBlank { str("note") }
        val updated = longVal("updatedAtMs") ?: System.currentTimeMillis()
        return ControlPanelDeviceBinding(
            id = str("id").ifBlank { "${mac}_$key" },
            macAddress = mac,
            activationKey = key,
            subscriberName = subscriberName,
            activated = activated,
            allowManualUserPass = allowManual,
            allowMacInput = allowMac,
            allowServerUrlInput = allowServer,
            authMethod = auth,
            serverName = srvName,
            serverUrl = srvUrl,
            username = user,
            password = pass,
            activationCode = actCode,
            m3uUrl = m3u,
            servers = parsedServers,
            notes = notes,
            updatedAtMs = updated,
        )
    }

    private fun parseAllowedInputModes(obj: JsonObject): Set<String>? {
        val rawTokens = mutableListOf<String>()
        val arrEl = obj.arr("allowedInputModes") ?: obj.arr("inputMethods") ?: obj.arr("allowedLoginModes")
        if (arrEl != null) {
            for (el in arrEl) {
                val token = (el as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
                if (token.isNotEmpty()) rawTokens.add(token)
            }
        } else {
            val single = obj.str("allowedInputModes")
                .ifBlank { obj.str("inputMethod") }
                .ifBlank { obj.str("loginMode") }
                .ifBlank { obj.str("activationInputMode") }
            if (single.isNotBlank()) {
                rawTokens.addAll(single.split(',', '|', ';', ' ').map { it.trim() }.filter { it.isNotEmpty() })
            }
        }
        if (rawTokens.isEmpty()) return null

        val out = LinkedHashSet<String>()
        for (raw in rawTokens) {
            val norm = raw.uppercase(Locale.ROOT)
            when {
                norm == "ALL" -> return setOf("MAC", "USER_PASS", "SERVER_URL")
                norm.contains("MAC") -> out.add("MAC")
                norm.contains("SERVER") || norm.contains("URL") || norm.contains("XTREAM") || norm.contains("HOST") -> out.add("SERVER_URL")
                norm.contains("USER") || norm.contains("PASS") || norm.contains("CRED") -> out.add("USER_PASS")
            }
        }
        return if (out.isEmpty()) null else out
    }

    private fun JsonObject.toServerEntryOrNull(): ControlPanelServerEntry? {
        val name = str("name").ifBlank { str("serverName") }.ifBlank { str("title") }.ifBlank { str("label") }
        val url = str("serverUrl").ifBlank { str("url") }.ifBlank { str("host") }.ifBlank { str("portalUrl") }
        val user = str("username").ifBlank { str("user") }
        val pass = str("password").ifBlank { str("pass") }
        val code = str("activationCode").ifBlank { str("code") }
        val m3u = str("m3uUrl").ifBlank { str("m3u") }.ifBlank { str("playlistUrl") }
        if (name.isBlank() && url.isBlank() && user.isBlank() && code.isBlank() && m3u.isBlank()) return null
        val rawMethod = str("authMethod").ifBlank { str("method") }.ifBlank { str("type") }
        val inferredMethod = when {
            rawMethod.isNotBlank() -> rawMethod
            m3u.isNotBlank() || url.contains("get.php", ignoreCase = true) || url.contains(".m3u", ignoreCase = true) -> "M3U_PLAYLIST"
            code.filter { it.isDigit() }.length == 12 -> "ACTIVATION_CODE_12"
            url.isNotBlank() && user.isNotBlank() -> "XTREAM_SERVER"
            else -> "USERNAME_PASSWORD"
        }
        return ControlPanelServerEntry(
            id = str("id"),
            name = name,
            authMethod = inferredMethod,
            serverUrl = url,
            username = user,
            password = pass,
            activationCode = code,
            m3uUrl = m3u,
            isDefault = boolAny("isDefault", "default", "primary", defaultValue = false),
            isConnected = boolAny("isConnected", "connected", "active", defaultValue = false),
            updatedAtMs = longVal("updatedAtMs") ?: 0L,
        )
    }

    private fun JsonObject.toAdminMessageOrNull(): AdminPanelMessage? {
        val id = str("id")
        val title = str("title")
        val body = str("body").ifBlank { str("message") }
        if (id.isBlank() || title.isBlank() || body.isBlank()) return null
        return AdminPanelMessage(
            id = id,
            title = title,
            body = body,
            priority = str("priority").ifBlank { "INFO" },
            targetMac = str("targetMac"),
            targetDeviceId = str("targetDeviceId"),
            createdAtMs = longVal("createdAtMs") ?: System.currentTimeMillis(),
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
            else -> "$cleanBase/api/device?mac=${URLEncoder.encode(normMac, "UTF-8")}&id=${URLEncoder.encode(normKey, "UTF-8")}&key=${URLEncoder.encode(normKey, "UTF-8")}"
        }
        runCatching {
            val req = Request.Builder()
                .url(endpoint)
                .header("User-Agent", "Plexo-ControlPanel/2.1")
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

    suspend fun fetchGlobalServersFromRemotePanel(
        baseUrl: String,
        macAddress: String,
        activationKey: String,
    ): Result<List<ControlPanelServerEntry>> = withContext(Dispatchers.IO) {
        val cleanBase = baseUrl.trim().trimEnd('/')
        if (!cleanBase.startsWith("http://", ignoreCase = true) &&
            !cleanBase.startsWith("https://", ignoreCase = true)
        ) {
            return@withContext Result.failure(IllegalArgumentException("Invalid panel URL"))
        }
        val normMac = normalizeMacAddress(macAddress)
        val normKey = normalizeActivationKey(activationKey)
        val endpoint = "$cleanBase/api/servers?mac=${URLEncoder.encode(normMac, "UTF-8")}&id=${URLEncoder.encode(normKey, "UTF-8")}&key=${URLEncoder.encode(normKey, "UTF-8")}"
        runCatching {
            val req = Request.Builder()
                .url(endpoint)
                .header("User-Agent", "Plexo-ControlPanel/2.1")
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val body = resp.body?.string().orEmpty()
                parseServersListJson(body)
            }
        }
    }

    suspend fun sendHeartbeatAndPoll(
        baseUrl: String,
        heartbeat: DeviceHeartbeatRequest,
    ): Result<ControlPanelPollOutcome> = withContext(Dispatchers.IO) {
        val cleanBase = baseUrl.trim().trimEnd('/')
        if (!cleanBase.startsWith("http://", ignoreCase = true) &&
            !cleanBase.startsWith("https://", ignoreCase = true)
        ) {
            return@withContext Result.failure(IllegalArgumentException("Invalid panel URL"))
        }
        val endpoint = "$cleanBase/api/heartbeat"
        runCatching {
            val payload = json.encodeToString(heartbeat)
            val req = Request.Builder()
                .url(endpoint)
                .header("User-Agent", "Plexo-ControlPanel/2.1")
                .header("Accept", "application/json")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = resp.body?.string().orEmpty()
                parseHeartbeatResponseJson(body)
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
                .header("User-Agent", "Plexo-ControlPanel/2.1")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                true
            }
        }
    }

    private fun parseQueryString(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        val map = LinkedHashMap<String, String>()
        for (pair in query.split('&')) {
            val rawKey = pair.substringBefore('=')
            val rawVal = pair.substringAfter('=', "")
            val k = runCatching { URLDecoder.decode(rawKey, "UTF-8") }.getOrDefault(rawKey)
            val v = runCatching { URLDecoder.decode(rawVal, "UTF-8") }.getOrDefault(rawVal)
            if (k.isNotBlank()) map[k] = v
        }
        return map
    }

    private fun JsonObject.str(key: String): String =
        (this[key] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()

    private fun JsonObject.bool(key: String, defaultValue: Boolean): Boolean =
        (this[key] as? JsonPrimitive)?.booleanOrNull ?: defaultValue

    private fun JsonObject.boolAny(vararg keys: String, defaultValue: Boolean): Boolean {
        for (k in keys) {
            val prim = this[k] as? JsonPrimitive ?: continue
            prim.booleanOrNull?.let { return it }
            val text = prim.contentOrNull?.trim()?.lowercase(Locale.ROOT)
            if (text == "true" || text == "1" || text == "yes") return true
            if (text == "false" || text == "0" || text == "no") return false
        }
        return defaultValue
    }

    private fun JsonObject.longVal(key: String): Long? =
        (this[key] as? JsonPrimitive)?.longOrNull ?: str(key).toLongOrNull()

    private fun JsonObject.obj(key: String): JsonObject? =
        this[key] as? JsonObject

    private fun JsonObject.arr(key: String): JsonArray? =
        this[key] as? JsonArray
}
