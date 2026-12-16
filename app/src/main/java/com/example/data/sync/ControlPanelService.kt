package com.example.data.sync

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URI
import java.net.URLEncoder
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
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
            else -> "$cleanBase/api/device?mac=${URLEncoder.encode(normMac, "UTF-8")}&id=${URLEncoder.encode(normKey, "UTF-8")}&key=${URLEncoder.encode(normKey, "UTF-8")}"
        }
        runCatching {
            val req = Request.Builder()
                .url(endpoint)
                .header("User-Agent", "Plexo-ControlPanel/2.0")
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
                .header("User-Agent", "Plexo-ControlPanel/2.0")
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

    private fun JsonObject.obj(key: String): JsonObject? =
        this[key] as? JsonObject

    private fun JsonObject.arr(key: String): JsonArray? =
        this[key] as? JsonArray
}
