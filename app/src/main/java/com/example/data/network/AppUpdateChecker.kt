package com.example.data.network

import android.os.Build
import com.example.data.sync.QrSyncManager
import com.example.model.AppUpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object AppUpdateChecker {
    private const val GITHUB_RELEASES_API = "https://api.github.com/repos/Mohamad3id/Plexo/releases?per_page=5"
    private const val GITHUB_VERSION_JSON_URL = "https://github.com/Mohamad3id/Plexo/releases/latest/download/version.json"

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkLatestRelease(
        currentVersionName: String,
        currentVersionCode: Int,
        localBuildEpochMs: Long,
    ): AppUpdateInfo? = withContext(Dispatchers.IO) {
        // 1) Try direct version.json from latest GitHub release asset (never subject to GitHub REST rate limits)
        val directCandidate = fetchFromVersionJson(currentVersionName, currentVersionCode, localBuildEpochMs)

        // 2) Also query GitHub Releases API to detect any manual tagged releases (e.g. v1.2.0) or rolling latest APK timestamps
        val apiCandidate = fetchFromGithubReleasesApi(currentVersionName, currentVersionCode, localBuildEpochMs)

        when {
            directCandidate != null && apiCandidate != null -> {
                val directCode = directCandidate.latestVersionCode
                val apiCode = apiCandidate.latestVersionCode
                when {
                    directCode != null && apiCode == null && apiCandidate.releaseTag.equals("latest", ignoreCase = true) -> directCandidate
                    apiCandidate.isUpdateAvailable && !directCandidate.isUpdateAvailable -> apiCandidate
                    directCandidate.isUpdateAvailable && !apiCandidate.isUpdateAvailable -> directCandidate
                    (apiCode ?: 0) > (directCode ?: 0) -> apiCandidate
                    else -> directCandidate
                }
            }
            else -> directCandidate ?: apiCandidate
        }
    }

    private fun fetchFromVersionJson(
        currentVersionName: String,
        currentVersionCode: Int,
        localBuildEpochMs: Long,
    ): AppUpdateInfo? = runCatching {
        val req = Request.Builder()
            .url("$GITHUB_VERSION_JSON_URL?t=${System.currentTimeMillis() / 60_000L}")
            .header("User-Agent", "Plexo-Android-App")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val bodyStr = resp.body?.string().orEmpty()
            if (bodyStr.isBlank()) return@runCatching null
            val obj = json.parseToJsonElement(bodyStr).jsonObject
            val remoteCode = obj["versionCode"]?.jsonPrimitive?.intOrNull
            val remoteName = obj["versionName"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val buildEpoch = obj["buildEpochMs"]?.jsonPrimitive?.longOrNull ?: 0L
            val abiMap = runCatching { obj["abiDownloads"]?.jsonObject }.getOrNull()
            val supportedAbis = runCatching { Build.SUPPORTED_ABIS?.toList() }.getOrNull().orEmpty()
            val matchedAbiUrl = supportedAbis.firstNotNullOfOrNull { abi ->
                abiMap?.get(abi)?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }
            }
            val downloadUrl = matchedAbiUrl
                ?: obj["downloadUrl"]?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }
                ?: QrSyncManager.OFFICIAL_APP_DOWNLOAD_URL
            val notes = obj["notes"]?.jsonPrimitive?.contentOrNull.orEmpty()

            evaluateUpdate(
                currentVersionName = currentVersionName,
                currentVersionCode = currentVersionCode,
                localBuildEpochMs = localBuildEpochMs,
                remoteVersionName = remoteName,
                remoteVersionCode = remoteCode,
                releaseTag = "latest",
                downloadUrl = downloadUrl,
                releaseNotes = notes,
                assetUpdatedAtMs = buildEpoch,
            )
        }
    }.getOrNull()

    private fun fetchFromGithubReleasesApi(
        currentVersionName: String,
        currentVersionCode: Int,
        localBuildEpochMs: Long,
    ): AppUpdateInfo? = runCatching {
        val req = Request.Builder()
            .url(GITHUB_RELEASES_API)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Plexo-Android-App")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val bodyStr = resp.body?.string().orEmpty()
            if (bodyStr.isBlank()) return@runCatching null
            val releases = json.parseToJsonElement(bodyStr).jsonArray
            val candidates = releases.mapNotNull { elem ->
                parseReleaseObject(
                    obj = elem.jsonObject,
                    currentVersionName = currentVersionName,
                    currentVersionCode = currentVersionCode,
                    localBuildEpochMs = localBuildEpochMs,
                )
            }
            candidates.firstOrNull { it.isUpdateAvailable } ?: candidates.firstOrNull()
        }
    }.getOrNull()

    private fun parseReleaseObject(
        obj: JsonObject,
        currentVersionName: String,
        currentVersionCode: Int,
        localBuildEpochMs: Long,
    ): AppUpdateInfo? {
        val isDraft = obj["draft"]?.jsonPrimitive?.booleanOrNull ?: false
        if (isDraft) return null

        val tag = obj["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val title = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val body = obj["body"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val htmlUrl = obj["html_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val publishedMs = parseIsoUtcMillis(obj["published_at"]?.jsonPrimitive?.contentOrNull)

        val assets = obj["assets"]?.jsonArray.orEmpty()
        val apkPairs = assets.mapNotNull { assetEl ->
            val aObj = assetEl.jsonObject
            val name = aObj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val url = aObj["browser_download_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("http")) {
                (name to url) to parseIsoUtcMillis(aObj["updated_at"]?.jsonPrimitive?.contentOrNull)
            } else null
        }
        val supportedAbis = runCatching { Build.SUPPORTED_ABIS?.toList() }.getOrNull().orEmpty()
        val selectedPair = selectBestApkAsset(apkPairs.map { it.first }, supportedAbis)
        val downloadUrl = selectedPair?.second?.takeIf {
            it.endsWith(".apk", ignoreCase = true) || it.contains(".apk?", ignoreCase = true)
        } ?: QrSyncManager.OFFICIAL_APP_DOWNLOAD_URL
        val selectedAssetUpdatedMs = apkPairs.firstOrNull { it.first == selectedPair }?.second ?: 0L

        val assetUpdatedAtMs = maxOf(
            selectedAssetUpdatedMs,
            publishedMs,
        )

        val bodyCodeMatch = Regex("""Plexo-Version-Code:\s*(\d+)""", RegexOption.IGNORE_CASE).find(body)
        val remoteCode = bodyCodeMatch?.groupValues?.getOrNull(1)?.toIntOrNull()

        val bodyVerMatch = Regex("""Plexo-Version:\s*([0-9]+(?:\.[0-9]+)*)""", RegexOption.IGNORE_CASE).find(body)
        val rawVersion = bodyVerMatch?.groupValues?.getOrNull(1)
            ?: extractSemVerString(tag)
            ?: extractSemVerString(title)
            ?: tag.ifBlank { title }.ifBlank { "latest" }

        return evaluateUpdate(
            currentVersionName = currentVersionName,
            currentVersionCode = currentVersionCode,
            localBuildEpochMs = localBuildEpochMs,
            remoteVersionName = rawVersion,
            remoteVersionCode = remoteCode,
            releaseTag = tag,
            downloadUrl = downloadUrl,
            releaseNotes = body.ifBlank { title },
            assetUpdatedAtMs = assetUpdatedAtMs,
        )
    }

    fun evaluateUpdate(
        currentVersionName: String,
        currentVersionCode: Int,
        localBuildEpochMs: Long,
        remoteVersionName: String,
        remoteVersionCode: Int?,
        releaseTag: String,
        downloadUrl: String,
        releaseNotes: String,
        assetUpdatedAtMs: Long,
    ): AppUpdateInfo {
        val cleanRemoteSemVer = extractSemVerString(remoteVersionName)
        val cleanCurrentSemVer = extractSemVerString(currentVersionName) ?: "1.0.0"

        val isUpdateAvailable = when {
            remoteVersionCode != null && currentVersionCode > 0 -> {
                remoteVersionCode > currentVersionCode
            }
            cleanRemoteSemVer != null -> {
                compareSemanticVersions(cleanRemoteSemVer, cleanCurrentSemVer) > 0
            }
            assetUpdatedAtMs > 0L && localBuildEpochMs > 0L -> {
                // Rolling tag without explicit semver (e.g. legacy "latest"): require > 12 min newer than build time
                assetUpdatedAtMs > (localBuildEpochMs + 12 * 60_000L)
            }
            else -> false
        }

        val displayLatest = cleanRemoteSemVer ?: remoteVersionName.ifBlank { releaseTag.ifBlank { "latest" } }
        val fingerprint = "${displayLatest}_${remoteVersionCode ?: 0}_$assetUpdatedAtMs"

        return AppUpdateInfo(
            currentVersionName = currentVersionName,
            currentVersionCode = currentVersionCode,
            latestVersionName = displayLatest,
            latestVersionCode = remoteVersionCode,
            releaseTag = releaseTag,
            downloadUrl = downloadUrl,
            releaseNotes = releaseNotes,
            assetUpdatedAtMs = assetUpdatedAtMs,
            releaseFingerprint = fingerprint,
            isUpdateAvailable = isUpdateAvailable,
        )
    }

    fun extractSemVerString(raw: String): String? {
        return Regex("""(\d+(?:\.\d+)+)""").find(raw)?.groupValues?.getOrNull(1)
    }

    fun compareSemanticVersions(remote: String, current: String): Int {
        val rParts = remote.split(".").map { it.toIntOrNull() ?: 0 }
        val cParts = current.split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r != c) return r.compareTo(c)
        }
        return 0
    }

    fun selectBestApkAsset(
        apkAssets: List<Pair<String, String>>,
        supportedAbis: List<String>,
    ): Pair<String, String>? {
        if (apkAssets.isEmpty()) return null
        for (abi in supportedAbis) {
            val match = apkAssets.firstOrNull { (name, _) ->
                name.contains(abi, ignoreCase = true)
            }
            if (match != null) return match
        }
        return apkAssets.firstOrNull { (name, _) ->
            name.equals("Plexo-latest.apk", ignoreCase = true) || name.contains("latest", ignoreCase = true)
        } ?: apkAssets.first()
    }

    fun parseIsoUtcMillis(raw: String?): Long {
        val clean = raw?.trim().orEmpty()
        if (clean.isEmpty()) return 0L
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            fmt.parse(clean)?.time ?: 0L
        }.getOrDefault(0L)
    }
}
