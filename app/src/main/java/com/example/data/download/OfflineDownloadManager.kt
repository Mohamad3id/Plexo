package com.example.data.download

import android.content.Context
import com.example.data.local.OfflineDownloadEntity
import com.example.data.local.PlexoDao
import com.example.model.DownloadStatus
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
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private fun downloadsDir(): File {
        val dir = File(context.filesDir, "plexo_downloads")
        if (!dir.exists()) dir.mkdirs()
        return dir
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

        val ext = sourceUrl.substringAfterLast('.', "mp4").substringBefore('?').let {
            if (it.equals("m3u8", ignoreCase = true) || it.length > 5) "mp4" else it
        }
        val destFile = File(downloadsDir(), "$downloadId.$ext")

        val job = scope.launch {
            dao.upsertDownload(
                OfflineDownloadEntity(
                    id = downloadId,
                    profileId = profileId,
                    mediaId = mediaId,
                    title = title,
                    posterUrl = posterUrl,
                    sourceUrl = sourceUrl,
                    localFilePath = destFile.absolutePath,
                    totalBytes = 0L,
                    downloadedBytes = 0L,
                    status = DownloadStatus.DOWNLOADING.name,
                    qualityLabel = qualityLabel,
                )
            )
            try {
                val request = Request.Builder()
                    .url(sourceUrl)
                    .header("User-Agent", "PlexoPlayer/1.0 (Android)")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code}")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty body")
                    val total = body.contentLength().coerceAtLeast(0L)
                    var downloaded = 0L
                    var lastReport = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(destFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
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
                                            sourceUrl = sourceUrl,
                                            localFilePath = destFile.absolutePath,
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

                    dao.upsertDownload(
                        OfflineDownloadEntity(
                            id = downloadId,
                            profileId = profileId,
                            mediaId = mediaId,
                            title = title,
                            posterUrl = posterUrl,
                            sourceUrl = sourceUrl,
                            localFilePath = destFile.absolutePath,
                            totalBytes = if (total > 0L) total else downloaded,
                            downloadedBytes = downloaded,
                            status = DownloadStatus.COMPLETED.name,
                            qualityLabel = qualityLabel,
                        )
                    )
                }
            } catch (e: CancellationException) {
                dao.upsertDownload(
                    OfflineDownloadEntity(
                        id = downloadId,
                        profileId = profileId,
                        mediaId = mediaId,
                        title = title,
                        posterUrl = posterUrl,
                        sourceUrl = sourceUrl,
                        localFilePath = destFile.absolutePath,
                        totalBytes = 0L,
                        downloadedBytes = 0L,
                        status = DownloadStatus.PAUSED.name,
                        qualityLabel = qualityLabel,
                    )
                )
                throw e
            } catch (_: Exception) {
                dao.upsertDownload(
                    OfflineDownloadEntity(
                        id = downloadId,
                        profileId = profileId,
                        mediaId = mediaId,
                        title = title,
                        posterUrl = posterUrl,
                        sourceUrl = sourceUrl,
                        localFilePath = destFile.absolutePath,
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

    suspend fun removeDownload(download: OfflineDownloadEntity) {
        activeJobs[download.id]?.cancel()
        activeJobs.remove(download.id)
        runCatching { File(download.localFilePath).delete() }
        dao.deleteDownload(download.id)
    }
}
