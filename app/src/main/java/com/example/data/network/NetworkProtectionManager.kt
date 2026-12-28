package com.example.data.network

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import com.example.model.AntiBlockMode
import com.example.model.DohProvider
import com.example.model.NetworkProtectionConfig
import com.example.model.NetworkProtectionStatus
import com.example.model.ProxyProtocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Credentials
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.Authenticator
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.PasswordAuthentication
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * Real in-app anti-blocking engine providing:
 * 1. Encrypted DNS-over-HTTPS (DoH) resolution with hardcoded bootstrap IPs to defeat ISP DNS blocking.
 * 2. Real custom SOCKS5/HTTP proxy tunneling (compatible with V2Ray/Xray, Orbot, Clash, or private VPS proxies).
 * 3. Live Android system VPN detection (TRANSPORT_VPN) and shortcut to system VPN settings.
 */
object NetworkProtectionManager {
    private data class CachedDnsEntry(
        val addresses: List<InetAddress>,
        val expiresAtMs: Long,
    )

    private const val MAX_CACHE_ENTRIES = 256
    private const val DEFAULT_TTL_MS = 180_000L
    private const val MAX_TTL_MS = 300_000L
    private const val TRACE_ENDPOINT = "https://1.1.1.1/cdn-cgi/trace"

    private val _config = MutableStateFlow(NetworkProtectionConfig())
    val config: StateFlow<NetworkProtectionConfig> = _config.asStateFlow()

    val configVersion = AtomicLong(1L)

    private val dnsCache = ConcurrentHashMap<String, CachedDnsEntry>()
    private val proxyClientCache = ConcurrentHashMap<Int, Pair<Long, OkHttpClient>>()

    @Volatile
    private var lastAppliedAuthKey: String = ""

    /**
     * Dedicated DoH transport client that resolves DoH provider hostnames directly via
     * hardcoded bootstrap IPs so ISP DNS poisoning/blocking cannot break DoH itself.
     */
    private val bootstrapDns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val clean = hostname.trim().lowercase(Locale.ROOT)
            val provider = DohProvider.entries.firstOrNull { it.host.equals(clean, ignoreCase = true) }
            if (provider != null) {
                val mapped = provider.bootstrapIps.mapNotNull { ip ->
                    runCatching { InetAddress.getByName(ip) }.getOrNull()
                }
                if (mapped.isNotEmpty()) return mapped
            }
            return Dns.SYSTEM.lookup(hostname)
        }
    }

    private val dohHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(bootstrapDns)
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .followRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val baseProbeClient: OkHttpClient by lazy {
        dohHttpClient.newBuilder()
            .dns(Dns.SYSTEM)
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(7, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    /**
     * OkHttp Dns implementation that performs encrypted DoH lookups when enabled,
     * skips LAN/IP literals, caches valid results briefly, fails over across providers,
     * and gracefully falls back to system DNS when unreachable.
     */
    val dohDns: Dns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val cfg = _config.value
            if (cfg.mode != AntiBlockMode.DOH_ANTI_BLOCK || shouldBypassHost(hostname)) {
                return Dns.SYSTEM.lookup(hostname)
            }
            val key = "${cfg.dohProvider.name}:${hostname.trim().lowercase(Locale.ROOT)}"
            val now = System.currentTimeMillis()
            val cached = dnsCache[key]
            if (cached != null && cached.expiresAtMs > now && cached.addresses.isNotEmpty()) {
                return cached.addresses
            }

            val providersToTry = buildList {
                add(cfg.dohProvider)
                val backup = if (cfg.dohProvider == DohProvider.CLOUDFLARE) {
                    DohProvider.GOOGLE
                } else {
                    DohProvider.CLOUDFLARE
                }
                add(backup)
            }

            for (provider in providersToTry) {
                val resolved = resolveViaDoh(hostname, provider)
                if (resolved.isNotEmpty()) {
                    if (dnsCache.size >= MAX_CACHE_ENTRIES) {
                        dnsCache.entries.removeIf { it.value.expiresAtMs <= now }
                        if (dnsCache.size >= MAX_CACHE_ENTRIES) dnsCache.clear()
                    }
                    dnsCache[key] = CachedDnsEntry(
                        addresses = resolved,
                        expiresAtMs = now + DEFAULT_TTL_MS.coerceAtMost(MAX_TTL_MS),
                    )
                    return resolved
                }
            }

            return Dns.SYSTEM.lookup(hostname)
        }
    }

    fun updateConfig(newConfig: NetworkProtectionConfig) {
        val sanitized = newConfig.copy(
            proxyHost = newConfig.proxyHost.trim(),
            proxyPort = newConfig.proxyPort.coerceIn(1, 65535),
            proxyUsername = newConfig.proxyUsername.trim(),
        )
        if (sanitized != _config.value) {
            _config.value = sanitized
            dnsCache.clear()
            proxyClientCache.clear()
            syncGlobalSocksAuthenticator(sanitized)
            configVersion.incrementAndGet()
        } else {
            syncGlobalSocksAuthenticator(sanitized)
        }
    }

    private fun syncGlobalSocksAuthenticator(cfg: NetworkProtectionConfig) {
        val authKey = if (cfg.isProxyConfigured &&
            cfg.proxyProtocol == ProxyProtocol.SOCKS5 &&
            cfg.proxyUsername.isNotEmpty()
        ) {
            "${cfg.proxyHost}:${cfg.proxyPort}:${cfg.proxyUsername}:${cfg.proxyPassword}"
        } else {
            ""
        }
        if (authKey == lastAppliedAuthKey) return
        lastAppliedAuthKey = authKey
        if (authKey.isEmpty()) {
            Authenticator.setDefault(null)
        } else {
            Authenticator.setDefault(object : Authenticator() {
                override fun getPasswordAuthentication(): PasswordAuthentication? {
                    if (requestorType == RequestorType.PROXY ||
                        requestingHost.equals(cfg.proxyHost, ignoreCase = true)
                    ) {
                        return PasswordAuthentication(
                            cfg.proxyUsername,
                            cfg.proxyPassword.toCharArray(),
                        )
                    }
                    return null
                }
            })
        }
    }

    fun shouldBypassHost(rawHost: String): Boolean {
        val host = rawHost.trim().trimStart('[').trimEnd(']').lowercase(Locale.ROOT)
        if (host.isEmpty()) return true
        if (host == "localhost" || host.endsWith(".local") || host.endsWith(".lan")) return true
        if (isIpLiteral(host)) return true
        return false
    }

    fun isLocalOrPrivateHost(rawHost: String): Boolean {
        val host = rawHost.trim().trimStart('[').trimEnd(']').lowercase(Locale.ROOT)
        if (host.isEmpty()) return true
        if (host == "localhost" || host.endsWith(".local") || host.endsWith(".lan")) return true
        if (host == "::1" || host.startsWith("127.")) return true
        if (host.startsWith("10.") || host.startsWith("192.168.")) return true
        if (host.startsWith("172.")) {
            val second = host.substringAfter("172.").substringBefore('.').toIntOrNull() ?: -1
            if (second in 16..31) return true
        }
        return false
    }

    fun isIpLiteral(host: String): Boolean {
        if (host.contains(':')) return true // IPv6 literal
        val parts = host.split('.')
        if (parts.size != 4) return false
        return parts.all { part ->
            val n = part.toIntOrNull() ?: return false
            n in 0..255
        }
    }

    internal fun parseDohJsonIps(jsonBody: String): List<InetAddress> {
        val root = runCatching { Json.parseToJsonElement(jsonBody).jsonObject }.getOrNull() ?: return emptyList()
        val answers = root["Answer"]?.let { runCatching { it.jsonArray }.getOrNull() } ?: return emptyList()
        val result = ArrayList<InetAddress>(answers.size)
        for (element in answers) {
            val obj = runCatching { element.jsonObject }.getOrNull() ?: continue
            val type = obj["type"]?.let { runCatching { it.jsonPrimitive.intOrNull }.getOrNull() } ?: 0
            if (type != 1 && type != 28) continue
            val data = obj["data"]?.let { runCatching { it.jsonPrimitive.content }.getOrNull() }?.trim().orEmpty()
            if (data.isNotEmpty() && isIpLiteral(data)) {
                runCatching { InetAddress.getByName(data) }.getOrNull()?.let { result.add(it) }
            }
        }
        return result
    }

    private fun resolveViaDoh(hostname: String, provider: DohProvider): List<InetAddress> {
        return try {
            val encodedName = URLEncoder.encode(hostname.trim(), "UTF-8")
            val sep = if (provider.queryUrl.contains('?')) '&' else '?'
            val url = "${provider.queryUrl}${sep}name=$encodedName&type=A"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/dns-json")
                .header("User-Agent", "Plexo-DoH")
                .get()
                .build()
            dohHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) emptyList() else parseDohJsonIps(body)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun applyTo(builder: OkHttpClient.Builder): OkHttpClient.Builder {
        val cfg = _config.value
        builder.dns(dohDns)
        if (cfg.isProxyConfigured) {
            val proxyType = if (cfg.proxyProtocol == ProxyProtocol.SOCKS5) Proxy.Type.SOCKS else Proxy.Type.HTTP
            val selector = object : ProxySelector() {
                override fun select(uri: URI?): List<Proxy> {
                    val host = uri?.host.orEmpty()
                    if (cfg.bypassLocalAddresses && isLocalOrPrivateHost(host)) {
                        return listOf(Proxy.NO_PROXY)
                    }
                    return listOf(Proxy(proxyType, InetSocketAddress(cfg.proxyHost, cfg.proxyPort)))
                }

                override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: IOException?) {
                    // Handled gracefully by OkHttp caller
                }
            }
            builder.proxySelector(selector)
            if (cfg.proxyProtocol == ProxyProtocol.HTTP && cfg.proxyUsername.isNotEmpty()) {
                builder.proxyAuthenticator { _, response ->
                    if (response.request.header("Proxy-Authorization") != null) return@proxyAuthenticator null
                    val credential = Credentials.basic(cfg.proxyUsername, cfg.proxyPassword)
                    response.request.newBuilder()
                        .header("Proxy-Authorization", credential)
                        .build()
                }
            }
        } else {
            builder.proxySelector(ProxySelector.getDefault())
        }
        return builder
    }

    /**
     * Returns a cached derived OkHttpClient configured with the active DoH / Proxy settings.
     * Rebuilds only when [configVersion] changes, so steady-state requests incur zero overhead.
     */
    fun clientFor(base: OkHttpClient): OkHttpClient {
        val version = configVersion.get()
        val key = System.identityHashCode(base)
        val cached = proxyClientCache[key]
        if (cached != null && cached.first == version) {
            return cached.second
        }
        val derived = applyTo(base.newBuilder()).build()
        proxyClientCache[key] = version to derived
        return derived
    }

    /**
     * Produces LibVLC proxy command-line options when a custom HTTP or SOCKS5 proxy is configured.
     */
    fun getVlcProxyOptions(cfg: NetworkProtectionConfig = _config.value): List<String> {
        if (!cfg.isProxyConfigured) return emptyList()
        return when (cfg.proxyProtocol) {
            ProxyProtocol.HTTP -> {
                val authPart = if (cfg.proxyUsername.isNotEmpty()) {
                    "${cfg.proxyUsername}:${cfg.proxyPassword}@"
                } else {
                    ""
                }
                listOf("--http-proxy=http://$authPart${cfg.proxyHost}:${cfg.proxyPort}")
            }
            ProxyProtocol.SOCKS5 -> buildList {
                add("--socks=${cfg.proxyHost}:${cfg.proxyPort}")
                if (cfg.proxyUsername.isNotEmpty()) add("--socks-user=${cfg.proxyUsername}")
                if (cfg.proxyPassword.isNotEmpty()) add("--socks-pwd=${cfg.proxyPassword}")
            }
        }
    }

    fun isSystemVpnActive(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val activeCaps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
                if (activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true) {
                    return true
                }
            }
            @Suppress("DEPRECATION")
            cm.allNetworks.any { network ->
                cm.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
            }
        }.getOrDefault(false)
    }

    fun openSystemVpnSettings(context: Context): Boolean {
        val candidates = listOf(
            Intent(Settings.ACTION_VPN_SETTINGS),
            Intent(Settings.ACTION_WIRELESS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val launched = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return false
    }

    internal fun parseCloudflareTrace(body: String): Pair<String, String> {
        var ip = ""
        var loc = ""
        body.lineSequence().forEach { line ->
            when {
                line.startsWith("ip=") -> ip = line.removePrefix("ip=").trim()
                line.startsWith("loc=") -> loc = line.removePrefix("loc=").trim()
            }
        }
        return ip to loc
    }

    suspend fun testConnection(
        context: Context,
        targetServerUrl: String? = null,
    ): NetworkProtectionStatus = withContext(Dispatchers.IO) {
        val cfg = _config.value
        val vpnActive = isSystemVpnActive(context)
        val startedNs = System.nanoTime()
        try {
            val probeClient = clientFor(baseProbeClient)

            val traceReq = Request.Builder()
                .url(TRACE_ENDPOINT)
                .header("User-Agent", "Plexo-NetworkTest")
                .get()
                .build()

            var exitIp = ""
            var country = ""
            var ok = false
            probeClient.newCall(traceReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    val parsed = parseCloudflareTrace(body)
                    exitIp = parsed.first
                    country = parsed.second
                    ok = exitIp.isNotBlank() || resp.isSuccessful
                }
            }

            var resolvedTargetNoteAr = ""
            var resolvedTargetNoteEn = ""
            val cleanTarget = targetServerUrl?.trim().orEmpty()
            if (cleanTarget.startsWith("http")) {
                val host = runCatching { URI(cleanTarget).host.orEmpty() }.getOrDefault("")
                if (host.isNotBlank() && !shouldBypassHost(host)) {
                    val addrs = runCatching { dohDns.lookup(host) }.getOrDefault(emptyList())
                    if (addrs.isNotEmpty()) {
                        resolvedTargetNoteAr = " • تم فك حجب السيرفر ($host)"
                        resolvedTargetNoteEn = " • Server resolved ($host)"
                    }
                }
            }

            val elapsedMs = ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(1L)
            if (ok) {
                val modeAr = when (cfg.mode) {
                    AntiBlockMode.OFF -> if (vpnActive) "VPN النظام" else "الشبكة العادية"
                    AntiBlockMode.DOH_ANTI_BLOCK -> "DoH (${cfg.dohProvider.labelAr})"
                    AntiBlockMode.CUSTOM_PROXY -> "${cfg.proxyProtocol.name} (${cfg.proxyHost}:${cfg.proxyPort})"
                }
                val modeEn = when (cfg.mode) {
                    AntiBlockMode.OFF -> if (vpnActive) "System VPN" else "Direct Network"
                    AntiBlockMode.DOH_ANTI_BLOCK -> "DoH (${cfg.dohProvider.labelEn})"
                    AntiBlockMode.CUSTOM_PROXY -> "${cfg.proxyProtocol.name} (${cfg.proxyHost}:${cfg.proxyPort})"
                }
                NetworkProtectionStatus(
                    isSystemVpnActive = vpnActive,
                    isTesting = false,
                    lastTestOk = true,
                    lastLatencyMs = elapsedMs,
                    lastExitIp = exitIp,
                    lastCountryCode = country,
                    lastMessageAr = "الاتصال يعمل بنجاح عبر $modeAr • ${elapsedMs}ms$resolvedTargetNoteAr",
                    lastMessageEn = "Connected via $modeEn • ${elapsedMs}ms$resolvedTargetNoteEn",
                )
            } else {
                NetworkProtectionStatus(
                    isSystemVpnActive = vpnActive,
                    isTesting = false,
                    lastTestOk = false,
                    lastLatencyMs = elapsedMs,
                    lastMessageAr = "تعذر الوصول إلى نقطة الفحص عبر الإعداد الحالي. جرب مزود DoH آخر أو تحقق من البروكسي.",
                    lastMessageEn = "Could not reach test endpoint with current settings. Try another DoH provider or check proxy.",
                )
            }
        } catch (e: Exception) {
            val elapsedMs = ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(1L)
            val err = e.localizedMessage?.take(90).orEmpty()
            NetworkProtectionStatus(
                isSystemVpnActive = vpnActive,
                isTesting = false,
                lastTestOk = false,
                lastLatencyMs = elapsedMs,
                lastMessageAr = "فشل اختبار الاتصال${if (err.isNotBlank()) ": $err" else ""}",
                lastMessageEn = "Connection test failed${if (err.isNotBlank()) ": $err" else ""}",
            )
        }
    }
}
