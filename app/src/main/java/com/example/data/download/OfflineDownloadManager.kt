package com.example.data.download

import android.content.Context
import com.example.data.local.OfflineDownloadEntity
import com.example.data.local.PlexoDao
import com.example.model.DownloadStatus
import com.example.player.PlexoPlayerFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class OfflineDownloadManager(
    private val context: Context,
    private val dao: PlexoDao,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private fun downloadsDir(): File {
        val dir = File(context.filesDir, "plexo_downloads")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun extractExtension(url: String, contentType: String?): String {
        val urlExt = url.substringBefore('?').substringBefore('#')
            .substringAfterLast('/', "")
            .substringAfterLast('.', "")
            .lowercase(Locale.ROOT)
        if (urlExt in setOf("mp4", "mkv", "avi", "mov", "webm", "ts", "flv", "m4v")) {
            return urlExt
        }
        val ct = contentType?.lowercase(Locale.ROOT).orEmpty()
        return when {
            ct.contains("matroska") -> "mkv"
            ct.contains("webm") -> "webm"
            ct.contains("mp2t") -> "ts"
            ct.contains("quicktime") -> "mov"
            else -> "mp4"
        }
    }

    private fun isRejectedContentType(url: String, contentType: String?): Boolean {
        val ct = contentType?.lowercase(Locale.ROOT).orEmpty()
        val lowerPath = url.substringBefore('?').lowercase(Locale.ROOT)
        if (lowerPath.endsWith(".m3u8") || lowerPath.endsWith(".mpd")) return true
        if (ct.contains("mpegurl") || ct.contains("dash+xml")) return true
        if (ct.contains("text/html") || ct.contains("application/json")) return true
        return false
    }

    fun startDownload(
        profileId: Long,
        mediaId: String,
        title: String,
        posterUrl: String,
        sourceUrl: String,
        qualityLabel: String,
    ) {
        val downloadId = "${profileId}_${mediaId.replace(Regex("[^a-zA-Z0-9_]"), "_")}"
        if (activeJobs[downloadId]?.isActive == true) return

        val cleanUrl = PlexoPlayerFactory.sanitizePlayableUrl(sourceUrl, isLive = false)
        val initialExt = extractExtension(cleanUrl, null)
        val initialDest = File(downloadsDir(), "$downloadId.$initialExt")

        val job = scope.launch {
            if (cleanUrl.isBlank() || (!cleanUrl.startsWith("http://", true) && !cleanUrl.startsWith("https://", true))) {
                dao.upsertDownload(
                    OfflineDownloadEntity(
                        id = downloadId,
                        profileId = profileId,
                        mediaId = mediaId,
                        title = title,
                        posterUrl = posterUrl,
                        sourceUrl = sourceUrl,
                        localFilePath = initialDest.absolutePath,
                        totalBytes = 0L,
                        downloadedBytes = 0L,
                        status = DownloadStatus.FAILED.name,
                        qualityLabel = qualityLabel,
                    )
                )
                return@launch
            }

            dao.upsertDownload(
                OfflineDownloadEntity(
                    id = downloadId,
                    profileId = profileId,
                    mediaId = mediaId,
                    title = title,
                    posterUrl = posterUrl,
                    sourceUrl = cleanUrl,
                    localFilePath = initialDest.absolutePath,
                    totalBytes = 0L,
                    downloadedBytes = 0L,
                    status = DownloadStatus.DOWNLOADING.name,
                    qualityLabel = qualityLabel,
                )
            )

            val attempts = PlexoPlayerFactory.buildPlaybackAttempts(
                streamUrl = cleanUrl,
                isLive = false,
                isOffline = false,
            ).filter { it.streamUrl.startsWith("http://", true) || it.streamUrl.startsWith("https://", true) }
                .ifEmpty { listOf(com.example.player.StreamPlaybackAttempt(cleanUrl, "VLC/3.0.20 LibVLC/3.0.20")) }

            var finalFile = initialDest
            var succeeded = false
            var lastError: Exception? = null
            var tempPartFile: File? = null

            try {
                for (attempt in attempts) {
                    val req = Request.Builder()
                        .url(attempt.streamUrl)
                        .header("User-Agent", attempt.userAgent)
                        .header("Accept", "*/*")
                        .header("Connection", "keep-alive")
                        .build()

                    val attemptWorked = try {
                        httpClient.newCall(req).execute().use { response ->
                            if (!response.isSuccessful) {
                                lastError = IllegalStateException("HTTP ${response.code}")
                                return@use false
                            }
                            val body = response.body ?: run {
                                lastError = IllegalStateException("Empty body")
                                return@use false
                            }
                            val contentType = body.contentType()?.toString()
                            if (isRejectedContentType(attempt.streamUrl, contentType)) {
                                lastError = IllegalStateException("Unsupported stream type: $contentType")
                                return@use false
                            }

                            val ext = extractExtension(attempt.streamUrl, contentType)
                            finalFile = File(downloadsDir(), "$downloadId.$ext")
                            val partFile = File(downloadsDir(), "$downloadId.$ext.part")
                            tempPartFile = partFile

                            val total = body.contentLength().coerceAtLeast(0L)
                            var downloaded = 0L
                            var lastReport = 0L

                            body.byteStream().use { input ->
                                FileOutputStream(partFile).use { output ->
                                    val buffer = ByteArray(32 * 1024)
                                    val firstChunkCheck = ByteArray(64)
                                    var checkedHeader = false
                                    while (true) {
                                        val read = input.read(buffer)
                                        if (read == -1) break
                                        if (!checkedHeader) {
                                            val sampleLen = minOf(read, firstChunkCheck.size)
                                            System.arraycopy(buffer, 0, firstChunkCheck, 0, sampleLen)
                                            val sample = String(firstChunkCheck, 0, sampleLen, Charsets.UTF_8)
                                                .trimStart()
                                                .lowercase(Locale.ROOT)
                                            if (sample.startsWith("#extm3u") ||
                                                sample.startsWith("<!doctype html") ||
                                                sample.startsWith("<html")
                                            ) {
                                                lastError = IllegalStateException("Received playlist or HTML page instead of video")
                                                return@use false
                                            }
                                            checkedHeader = true
                                        }
                                        output.write(buffer, 0, read)
                                        downloaded += read
                                        val now = System.currentTimeMillis()
                                        if (now - lastReport > 350L) {
                                            lastReport = now
                                            dao.upsertDownload(
                                                OfflineDownloadEntity(
                                                    id = downloadId,
                                                    profileId = profileId,
                                                    mediaId = mediaId,
                                                    title = title,
                                                    posterUrl = posterUrl,
                                                    sourceUrl = attempt.streamUrl,
                                                    localFilePath = finalFile.absolutePath,
                                                    totalBytes = total,
                                                    downloadedBytes = downloaded,
                                                    status = DownloadStatus.DOWNLOADING.name,
                                                    qualityLabel = qualityLabel,
                                                )
                                            )
                                        }
                                    }
                                    output.flush()
                                }
                            }

                            if (downloaded <= 0L) {
                                runCatching { partFile.delete() }
                                lastError = IllegalStateException("Downloaded 0 bytes")
                                return@use false
                            }

                            if (finalFile.exists()) runCatching { finalFile.delete() }
                            if (!partFile.renameTo(finalFile)) {
                                partFile.copyTo(finalFile, overwrite = true)
                                runCatching { partFile.delete() }
                            }
                            tempPartFile = null

                            dao.upsertDownload(
                                OfflineDownloadEntity(
                                    id = downloadId,
                                    profileId = profileId,
                                    mediaId = mediaId,
                                    title = title,
                                    posterUrl = posterUrl,
                                    sourceUrl = attempt.streamUrl,
                                    localFilePath = finalFile.absolutePath,
                                    totalBytes = if (total > 0L) total else downloaded,
                                    downloadedBytes = downloaded,
                                    status = DownloadStatus.COMPLETED.name,
                                    qualityLabel = qualityLabel,
                                )
                            )
                            true
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (e: Exception) {
                        tempPartFile?.let { runCatching { it.delete() } }
                        tempPartFile = null
                        lastError = e
                        false
                    }

                    if (attemptWorked) {
                        succeeded = true
                        break
                    }
                }

                if (!succeeded) {
                    throw lastError ?: IllegalStateException("All download attempts failed")
                }
            } catch (e: CancellationException) {
                tempPartFile?.let { runCatching { it.delete() } }
                dao.upsertDownload(
                    OfflineDownloadEntity(
                        id = downloadId,
                        profileId = profileId,
                        mediaId = mediaId,
                        title = title,
                        posterUrl = posterUrl,
                        sourceUrl = cleanUrl,
                        localFilePath = finalFile.absolutePath,
                        totalBytes = 0L,
                        downloadedBytes = 0L,
                        status = DownloadStatus.PAUSED.name,
                        qualityLabel = qualityLabel,
                    )
                )
                throw e
            } catch (_: Exception) {
                tempPartFile?.let { runCatching { it.delete() } }
                dao.upsertDownload(
                    OfflineDownloadEntity(
                        id = downloadId,
                        profileId = profileId,
                        mediaId = mediaId,
                        title = title,
                        posterUrl = posterUrl,
                        sourceUrl = cleanUrl,
                        localFilePath = finalFile.absolutePath,
                        totalBytes = 0L,
                        downloadedBytes = 0L,
                        status = DownloadStatus.FAILED.name,
                        qualityLabel = qualityLabel,
                    )
                )
            } finally {
                activeJobs.remove(downloadId)
            }
        }
        activeJobs[downloadId] = job
    }

    fun retryDownload(download: OfflineDownloadEntity) {
        startDownload(
            profileId = download.profileId,
            mediaId = download.mediaId,
            title = download.title,
            posterUrl = download.posterUrl,
            sourceUrl = download.sourceUrl,
            qualityLabel = download.qualityLabel,
        )
    }

    suspend fun removeDownload(download: OfflineDownloadEntity) {
        activeJobs[download.id]?.cancel()
        activeJobs.remove(download.id)
        runCatching { File(download.localFilePath).delete() }
        runCatching { File(download.localFilePath + ".part").delete() }
        dao.deleteDownload(download.id)
    }
}
