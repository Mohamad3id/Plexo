package com.example.tv

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.tvprovider.media.tv.ChannelLogoUtils
import androidx.tvprovider.media.tv.PreviewChannel
import androidx.tvprovider.media.tv.PreviewChannelHelper
import androidx.tvprovider.media.tv.PreviewProgram
import androidx.tvprovider.media.tv.TvContractCompat
import com.example.MainActivity
import com.example.R
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.notifications.PlexoNotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale

/**
 * Publishes a Prime Video–style "Latest Additions" showcase row directly onto the
 * Google TV / Android TV Home Screen launcher using androidx.tvprovider Preview Channels,
 * and posts rich poster notifications when genuinely new movies or series arrive.
 */
object PlexoTvChannelPublisher {
    private const val PREFS_NAME = "plexo_tv_home_channels"
    private const val KEY_CHANNEL_ID = "latest_channel_id"
    private const val KEY_FINGERPRINT = "latest_fingerprint"
    private const val KEY_SEEN_IDS = "latest_seen_ids"
    private const val KEY_LANG_AR = "latest_lang_ar"
    private const val INTERNAL_PROVIDER_ID = "plexo_latest_additions_channel"
    private const val MAX_HOME_CARDS = 14

    const val DEEP_LINK_SCHEME = "plexo"
    const val DEEP_LINK_HOST_MEDIA = "media"
    const val DEEP_LINK_PARAM_ID = "id"

    fun buildMediaDeepLinkUri(mediaId: String): String {
        val encoded = URLEncoder.encode(mediaId.trim(), StandardCharsets.UTF_8.name())
        return "$DEEP_LINK_SCHEME://$DEEP_LINK_HOST_MEDIA?$DEEP_LINK_PARAM_ID=$encoded"
    }

    fun parseMediaDeepLinkId(uriString: String?): String? {
        if (uriString.isNullOrBlank()) return null
        val trimmed = uriString.trim()
        val prefix = "$DEEP_LINK_SCHEME://$DEEP_LINK_HOST_MEDIA"
        if (!trimmed.startsWith(prefix, ignoreCase = true)) return null
        val query = trimmed.substringAfter('?', "")
        if (query.isEmpty()) return null
        for (pair in query.split('&')) {
            val key = pair.substringBefore('=')
            if (key.equals(DEEP_LINK_PARAM_ID, ignoreCase = true)) {
                val rawVal = pair.substringAfter('=', "")
                if (rawVal.isNotBlank()) {
                    return runCatching {
                        URLDecoder.decode(rawVal, StandardCharsets.UTF_8.name())
                    }.getOrDefault(rawVal).takeIf { it.isNotBlank() }
                }
            }
        }
        return null
    }

    fun selectTopLatestAdditions(items: List<MediaItem>, limit: Int = MAX_HOME_CARDS): List<MediaItem> {
        if (items.isEmpty() || limit <= 0) return emptyList()
        val seenGroups = HashSet<String>(limit * 2)
        return items
            .asSequence()
            .filter { it.type == MediaType.MOVIE || it.type == MediaType.SERIES }
            .sortedWith(
                compareByDescending<MediaItem> { it.posterUrl.isNotBlank() }
                    .thenByDescending { it.addedTimestamp }
                    .thenByDescending { it.year }
                    .thenByDescending { it.rating }
            )
            .filter { item ->
                val dedupKey = item.groupKey.ifBlank { item.id }.lowercase(Locale.ROOT)
                seenGroups.add(dedupKey)
            }
            .take(limit)
            .toList()
    }

    fun buildProgramDescription(item: MediaItem, isArabic: Boolean): String {
        val parts = mutableListOf<String>()
        val kind = when (item.type) {
            MediaType.SERIES -> if (isArabic) "مسلسل" else "Series"
            MediaType.LIVE -> if (isArabic) "بث مباشر" else "Live"
            else -> if (isArabic) "فيلم" else "Movie"
        }
        parts.add(kind)
        if (item.qualityLabel.isNotBlank()) {
            parts.add(item.qualityLabel.trim())
        }
        if (item.rating > 0.0) {
            parts.add(String.format(Locale.US, "★ %.1f", item.rating))
        }
        if (item.year > 1900) {
            parts.add(item.year.toString())
        }
        val primaryGenre = item.genres.firstOrNull { it.isNotBlank() }
            ?: item.categoryName.takeIf { it.isNotBlank() }
        if (!primaryGenre.isNullOrBlank()) {
            parts.add(primaryGenre.trim())
        }
        val header = parts.joinToString(" • ")
        val summary = if (isArabic) {
            item.overviewAr.ifBlank { item.overview }
        } else {
            item.overview.ifBlank { item.overviewAr }
        }.trim().replace('\n', ' ')
        return if (summary.isNotEmpty()) {
            "$header — ${summary.take(120)}"
        } else {
            header
        }
    }

    fun ensureDefaultChannelExists(context: Context, isArabic: Boolean): Long? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        if (!isTvProviderAvailable(context)) return null
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val helper = PreviewChannelHelper(context)
        val existingId = resolveExistingChannelId(context, helper, prefs.getLong(KEY_CHANNEL_ID, -1L))
        val channelTitle = if (isArabic) "أحدث الإضافات • Plexo" else "Latest Additions • Plexo"
        val channelDesc = if (isArabic) {
            "أحدث الأفلام والمسلسلات المضافة تلقائياً على سيرفرك"
        } else {
            "Fresh movies and series automatically added from your server"
        }
        val appLink = Uri.parse("$DEEP_LINK_SCHEME://home")

        return runCatching {
            val channelId = if (existingId > 0L) {
                val prevAr = prefs.getBoolean(KEY_LANG_AR, isArabic)
                if (prevAr != isArabic) {
                    val updated = PreviewChannel.Builder()
                        .setDisplayName(channelTitle)
                        .setDescription(channelDesc)
                        .setAppLinkIntentUri(appLink)
                        .setInternalProviderId(INTERNAL_PROVIDER_ID)
                        .build()
                    helper.updatePreviewChannel(existingId, updated)
                    prefs.edit().putBoolean(KEY_LANG_AR, isArabic).apply()
                }
                existingId
            } else {
                val logoBitmap = loadChannelLogoBitmap(context)
                val builder = PreviewChannel.Builder()
                    .setDisplayName(channelTitle)
                    .setDescription(channelDesc)
                    .setAppLinkIntentUri(appLink)
                    .setInternalProviderId(INTERNAL_PROVIDER_ID)
                if (logoBitmap != null) {
                    builder.setLogo(logoBitmap)
                }
                val newId = helper.publishDefaultChannel(builder.build())
                if (logoBitmap != null && newId > 0L) {
                    runCatching { ChannelLogoUtils.storeChannelLogo(context, newId, logoBitmap) }
                }
                prefs.edit()
                    .putLong(KEY_CHANNEL_ID, newId)
                    .putBoolean(KEY_LANG_AR, isArabic)
                    .apply()
                newId
            }
            if (channelId > 0L) {
                runCatching { TvContractCompat.requestChannelBrowsable(context, channelId) }
            }
            channelId.takeIf { it > 0L }
        }.getOrNull()
    }

    suspend fun syncLatestAdditionsChannel(
        context: Context,
        items: List<MediaItem>,
        isArabic: Boolean,
        notifyNewAdditions: Boolean,
    ) = withContext(Dispatchers.IO) {
        val selected = selectTopLatestAdditions(items, MAX_HOME_CARDS)
        if (selected.isEmpty()) return@withContext

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val fingerprint = buildString {
            append(if (isArabic) "ar|" else "en|")
            selected.forEach { item ->
                append(item.id).append(':').append(item.qualityLabel).append(':').append(item.posterUrl).append('|')
            }
        }
        val previousFingerprint = prefs.getString(KEY_FINGERPRINT, null)
        if (fingerprint == previousFingerprint) return@withContext

        val previousSeenIds = prefs.getStringSet(KEY_SEEN_IDS, null).orEmpty()
        val hadPreviousSnapshot = previousSeenIds.isNotEmpty()
        val newlyArrived = if (hadPreviousSnapshot) {
            selected.filter { it.id !in previousSeenIds }
        } else {
            emptyList()
        }

        // 1. Update the Google TV / Android TV Home Screen Preview Channel row
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && isTvProviderAvailable(context)) {
            val channelId = ensureDefaultChannelExists(context, isArabic)
            if (channelId != null && channelId > 0L) {
                publishProgramsToChannel(context, channelId, selected, isArabic)
            }
        }

        // 2. Post a Prime Video–style rich poster notification when genuinely new additions arrive
        if (notifyNewAdditions && newlyArrived.isNotEmpty()) {
            val featured = newlyArrived.first()
            val notifHelper = PlexoNotificationHelper(context)
            if (notifHelper.hasPermission()) {
                val extraCount = newlyArrived.size - 1
                val notifTitle = if (isArabic) {
                    "🎬 جديد على Plexo: ${featured.title}"
                } else {
                    "🎬 New on Plexo: ${featured.title}"
                }
                val baseDesc = buildProgramDescription(featured, isArabic)
                val notifBody = if (extraCount > 0) {
                    if (isArabic) "$baseDesc\nو+$extraCount إضافات جديدة أخرى جاهزة للمشاهدة"
                    else "$baseDesc\nPlus $extraCount more new additions ready to watch"
                } else {
                    baseDesc
                }
                val artworkUrl = featured.backdropUrl.ifBlank { featured.posterUrl }
                val posterBitmap = downloadCompactBitmap(artworkUrl)
                notifHelper.postLatestAdditionNotification(
                    mediaId = featured.id,
                    title = notifTitle,
                    body = notifBody,
                    isArabic = isArabic,
                    posterBitmap = posterBitmap,
                    notificationId = 3001 + (featured.id.hashCode() and 0x0FFF),
                )
            }
        }

        prefs.edit()
            .putString(KEY_FINGERPRINT, fingerprint)
            .putStringSet(KEY_SEEN_IDS, selected.map { it.id }.toSet())
            .apply()
    }

    private fun publishProgramsToChannel(
        context: Context,
        channelId: Long,
        selected: List<MediaItem>,
        isArabic: Boolean,
    ) {
        runCatching {
            val resolver = context.contentResolver
            val existingProgramIds = mutableListOf<Long>()
            resolver.query(
                TvContractCompat.buildPreviewProgramsUriForChannel(channelId),
                arrayOf(TvContractCompat.PreviewPrograms._ID),
                null,
                null,
                null,
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(TvContractCompat.PreviewPrograms._ID)
                if (idIdx >= 0) {
                    while (cursor.moveToNext()) {
                        existingProgramIds.add(cursor.getLong(idIdx))
                    }
                }
            }
            existingProgramIds.forEach { progId ->
                runCatching {
                    resolver.delete(TvContractCompat.buildPreviewProgramUri(progId), null, null)
                }
            }

            val helper = PreviewChannelHelper(context)
            selected.forEachIndexed { index, item ->
                val programType = if (item.type == MediaType.SERIES) {
                    TvContractCompat.PreviewPrograms.TYPE_TV_SERIES
                } else {
                    TvContractCompat.PreviewPrograms.TYPE_MOVIE
                }
                val posterUriStr = item.posterUrl.ifBlank { item.backdropUrl }
                val thumbUriStr = item.backdropUrl.ifBlank { item.posterUrl }
                val builder = PreviewProgram.Builder()
                    .setChannelId(channelId)
                    .setType(programType)
                    .setTitle(item.title)
                    .setDescription(buildProgramDescription(item, isArabic))
                    .setWeight(MAX_HOME_CARDS - index)
                    .setInternalProviderId(item.id)
                    .setPosterArtAspectRatio(TvContractCompat.PreviewPrograms.ASPECT_RATIO_2_3)
                    .setThumbnailAspectRatio(TvContractCompat.PreviewPrograms.ASPECT_RATIO_16_9)
                    .setIntentUri(Uri.parse(buildMediaDeepLinkUri(item.id)))
                    .setSearchable(true)

                if (posterUriStr.startsWith("http", ignoreCase = true)) {
                    builder.setPosterArtUri(Uri.parse(posterUriStr))
                }
                if (thumbUriStr.startsWith("http", ignoreCase = true)) {
                    builder.setThumbnailUri(Uri.parse(thumbUriStr))
                }
                if (item.year > 1900) {
                    builder.setReleaseDate(item.year.toString())
                }
                if (item.rating > 0.0) {
                    val outOfFive = ((item.rating / 2.0).coerceIn(0.5, 5.0))
                    builder.setReviewRating(String.format(Locale.US, "%.1f/5", outOfFive))
                    builder.setReviewRatingStyle(TvContractCompat.PreviewPrograms.REVIEW_RATING_STYLE_STARS)
                }
                if (item.durationMinutes > 0) {
                    builder.setDurationMillis(item.durationMinutes * 60_000)
                }
                val genre = item.genres.firstOrNull { it.isNotBlank() } ?: item.categoryName
                if (genre.isNotBlank()) {
                    builder.setGenre(genre)
                }
                runCatching { helper.publishPreviewProgram(builder.build()) }
            }
        }
    }

    private fun resolveExistingChannelId(
        context: Context,
        helper: PreviewChannelHelper,
        cachedId: Long,
    ): Long {
        if (cachedId > 0L) {
            val found = runCatching {
                context.contentResolver.query(
                    ContentUris.withAppendedId(TvContractCompat.Channels.CONTENT_URI, cachedId),
                    arrayOf(TvContractCompat.Channels._ID),
                    null,
                    null,
                    null,
                )?.use { it.moveToFirst() } == true
            }.getOrDefault(false)
            if (found) return cachedId
        }
        return runCatching {
            helper.allChannels.firstOrNull { it.internalProviderId == INTERNAL_PROVIDER_ID }?.id ?: -1L
        }.getOrDefault(-1L)
    }

    private fun isTvProviderAvailable(context: Context): Boolean {
        return runCatching {
            context.contentResolver.acquireUnstableContentProviderClient(
                TvContractCompat.AUTHORITY
            )?.let { client ->
                client.close()
                true
            } ?: false
        }.getOrDefault(false)
    }

    private fun loadChannelLogoBitmap(context: Context): Bitmap? {
        return runCatching {
            val drawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher) ?: return null
            val size = 128
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            bitmap
        }.getOrNull()
    }

    private fun downloadCompactBitmap(urlString: String): Bitmap? {
        if (!urlString.startsWith("http://", ignoreCase = true) &&
            !urlString.startsWith("https://", ignoreCase = true)
        ) {
            return null
        }
        return runCatching {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4_000
                readTimeout = 4_000
                instanceFollowRedirects = true
            }
            conn.inputStream.use { stream ->
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.RGB_565
                    inSampleSize = 2
                }
                BitmapFactory.decodeStream(stream, null, opts)
            }.also { conn.disconnect() }
        }.getOrNull()
    }
}
