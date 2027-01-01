package com.example.tv

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.tvprovider.media.tv.ChannelLogoUtils
import androidx.tvprovider.media.tv.PreviewChannel
import androidx.tvprovider.media.tv.PreviewChannelHelper
import androidx.tvprovider.media.tv.PreviewProgram
import androidx.tvprovider.media.tv.TvContractCompat
import com.example.R
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.notifications.PlexoNotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure framing calculation for composing source artwork into a 16:9 Google TV card.
 * Keeps portrait posters uncropped on top of a blurred backdrop and cleanly center-crops
 * landscape sources.
 */
data class CardFramingLayout(
    val isLandscapeFill: Boolean,
    val destLeft: Float,
    val destTop: Float,
    val destRight: Float,
    val destBottom: Float,
)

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
    private const val KEY_LOGO_VER = "latest_logo_ver"
    private const val LOGO_VERSION = 6
    private const val INTERNAL_PROVIDER_ID = "plexo_latest_additions_channel"
    private const val MAX_HOME_CARDS = 14
    private const val TV_CARD_WIDTH = 960
    private const val TV_CARD_HEIGHT = 540
    private const val TV_POSTER_WIDTH = 600
    private const val TV_POSTER_HEIGHT = 900
    private const val NOTIF_WIDE_WIDTH = 1280
    private const val NOTIF_WIDE_HEIGHT = 720
    private const val NOTIF_ICON_SIZE = 512
    private const val ART_CACHE_DIR = "tv_channel_art"
    private const val CARD_FILE_PREFIX = "card_v6_"
    private const val LANDSCAPE_RATIO_THRESHOLD = 1.35f

    private val TV_LAUNCHER_PACKAGES = listOf(
        "com.google.android.apps.tv.launcherx",
        "com.google.android.tvlauncher",
        "com.google.android.leanbacklauncher",
    )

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

    fun computeCardFramingLayout(
        srcWidth: Int,
        srcHeight: Int,
        dstWidth: Int = TV_CARD_WIDTH,
        dstHeight: Int = TV_CARD_HEIGHT,
    ): CardFramingLayout {
        if (srcWidth <= 0 || srcHeight <= 0 || dstWidth <= 0 || dstHeight <= 0) {
            return CardFramingLayout(true, 0f, 0f, dstWidth.toFloat(), dstHeight.toFloat())
        }
        val ratio = srcWidth.toFloat() / srcHeight.toFloat()
        if (ratio >= LANDSCAPE_RATIO_THRESHOLD) {
            return CardFramingLayout(
                isLandscapeFill = true,
                destLeft = 0f,
                destTop = 0f,
                destRight = dstWidth.toFloat(),
                destBottom = dstHeight.toFloat(),
            )
        }
        // Keep portrait or square poster uncropped, with subtle vertical padding for crisp framing
        val maxFgHeight = dstHeight * 0.94f
        val scale = min(dstWidth.toFloat() / srcWidth.toFloat(), maxFgHeight / srcHeight.toFloat())
        val drawW = srcWidth * scale
        val drawH = srcHeight * scale
        val left = (dstWidth - drawW) / 2f
        val top = (dstHeight - drawH) / 2f
        return CardFramingLayout(
            isLandscapeFill = false,
            destLeft = left,
            destTop = top,
            destRight = left + drawW,
            destBottom = top + drawH,
        )
    }

    /**
     * Always fits the entire source poster completely inside the destination rectangle
     * (never cropping top, bottom, or sides) regardless of portrait, square, or landscape aspect ratio.
     */
    fun computeFullPosterFitLayout(
        srcWidth: Int,
        srcHeight: Int,
        dstWidth: Int,
        dstHeight: Int,
        heightFillRatio: Float = 0.88f,
        widthFillRatio: Float = 0.90f,
    ): CardFramingLayout {
        if (srcWidth <= 0 || srcHeight <= 0 || dstWidth <= 0 || dstHeight <= 0) {
            return CardFramingLayout(false, 0f, 0f, dstWidth.toFloat(), dstHeight.toFloat())
        }
        val safeW = dstWidth * widthFillRatio.coerceIn(0.5f, 1f)
        val safeH = dstHeight * heightFillRatio.coerceIn(0.5f, 1f)
        val scale = min(safeW / srcWidth.toFloat(), safeH / srcHeight.toFloat())
        val drawW = srcWidth * scale
        val drawH = srcHeight * scale
        val left = (dstWidth - drawW) / 2f
        val top = (dstHeight - drawH) / 2f
        return CardFramingLayout(
            isLandscapeFill = false,
            destLeft = left,
            destTop = top,
            destRight = left + drawW,
            destBottom = top + drawH,
        )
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
                val prevLogoVer = prefs.getInt(KEY_LOGO_VER, 0)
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
                if (prevLogoVer < LOGO_VERSION) {
                    val logoBitmap = loadChannelLogoBitmap(context)
                    if (logoBitmap != null) {
                        runCatching { ChannelLogoUtils.storeChannelLogo(context, existingId, logoBitmap) }
                        logoBitmap.recycle()
                        prefs.edit().putInt(KEY_LOGO_VER, LOGO_VERSION).apply()
                    }
                }
                existingId
            } else {
                val logoBitmap = loadChannelLogoBitmap(context)
                val newId = try {
                    val builder = PreviewChannel.Builder()
                        .setDisplayName(channelTitle)
                        .setDescription(channelDesc)
                        .setAppLinkIntentUri(appLink)
                        .setInternalProviderId(INTERNAL_PROVIDER_ID)
                    if (logoBitmap != null) {
                        builder.setLogo(logoBitmap)
                    }
                    val createdId = helper.publishDefaultChannel(builder.build())
                    if (logoBitmap != null && createdId > 0L) {
                        runCatching { ChannelLogoUtils.storeChannelLogo(context, createdId, logoBitmap) }
                    }
                    createdId
                } finally {
                    if (logoBitmap != null && !logoBitmap.isRecycled) {
                        logoBitmap.recycle()
                    }
                }
                prefs.edit()
                    .putLong(KEY_CHANNEL_ID, newId)
                    .putBoolean(KEY_LANG_AR, isArabic)
                    .putInt(KEY_LOGO_VER, LOGO_VERSION)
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
            append(if (isArabic) "ar_v6|" else "en_v6|")
            selected.forEach { item ->
                append(item.id).append(':').append(item.qualityLabel).append(':').append(item.posterUrl).append(':').append(item.backdropUrl).append('|')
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

        val composedCards = HashMap<String, Uri>(selected.size)
        val activeFileNames = HashSet<String>(selected.size)
        var featuredNotifWideBitmap: Bitmap? = null
        var featuredNotifIconBitmap: Bitmap? = null
        val featuredId = newlyArrived.firstOrNull()?.id

        // 1. Update the Google TV / Android TV Home Screen Preview Channel row with crisp 16:9 cards
        //    (landscape backdrops fill edge-to-edge; portrait posters stay completely uncropped over ambient blur)
        val canPublishChannel = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && isTvProviderAvailable(context)
        if (canPublishChannel) {
            val channelId = ensureDefaultChannelExists(context, isArabic)
            if (channelId != null && channelId > 0L) {
                selected.forEach { item ->
                    val backdropCandidate = item.backdropUrl.trim()
                    val posterCandidate = item.posterUrl.trim()
                    val backdropBitmap = if (backdropCandidate.isNotBlank() && backdropCandidate != posterCandidate) {
                        downloadCompactBitmap(backdropCandidate)
                    } else {
                        null
                    }
                    val backdropIsLandscape = backdropBitmap != null &&
                        backdropBitmap.height > 0 &&
                        (backdropBitmap.width.toFloat() / backdropBitmap.height.toFloat()) >= LANDSCAPE_RATIO_THRESHOLD
                    val posterBitmap = if (!backdropIsLandscape && posterCandidate.isNotBlank()) {
                        downloadCompactBitmap(posterCandidate)
                    } else {
                        null
                    }
                    val sourceBitmap = when {
                        backdropIsLandscape && backdropBitmap != null -> backdropBitmap
                        posterBitmap != null -> posterBitmap
                        backdropBitmap != null -> backdropBitmap
                        else -> null
                    }
                    if (sourceBitmap != null) {
                        val composed = composeTvHomeCardBitmap(
                            source = sourceBitmap,
                            dstWidth = TV_CARD_WIDTH,
                            dstHeight = TV_CARD_HEIGHT,
                        )
                        if (composed != null) {
                            val saved = saveAndGrantCardUri(context, item.id, composed)
                            if (saved != null) {
                                composedCards[item.id] = saved.first
                                activeFileNames.add(saved.second)
                            }
                            if (composed !== sourceBitmap) {
                                composed.recycle()
                            }
                        }
                        if (item.id == featuredId && notifyNewAdditions && newlyArrived.isNotEmpty()) {
                            // Build dedicated 2:1 full-poster wide bitmap for mobile BigPictureStyle
                            // and 1:1 full-poster square bitmap for collapsed mobile large icon
                            featuredNotifWideBitmap = composeFullPosterCardBitmap(
                                source = sourceBitmap,
                                dstWidth = NOTIF_WIDE_WIDTH,
                                dstHeight = NOTIF_WIDE_HEIGHT,
                                heightFillRatio = 0.86f,
                                widthFillRatio = 0.90f,
                            )
                            featuredNotifIconBitmap = composeFullPosterCardBitmap(
                                source = sourceBitmap,
                                dstWidth = NOTIF_ICON_SIZE,
                                dstHeight = NOTIF_ICON_SIZE,
                                heightFillRatio = 0.92f,
                                widthFillRatio = 0.92f,
                            )
                        }
                        if (backdropBitmap != null && !backdropBitmap.isRecycled) {
                            backdropBitmap.recycle()
                        }
                        if (posterBitmap != null && !posterBitmap.isRecycled) {
                            posterBitmap.recycle()
                        }
                    } else {
                        if (backdropBitmap != null && !backdropBitmap.isRecycled) {
                            backdropBitmap.recycle()
                        }
                        if (posterBitmap != null && !posterBitmap.isRecycled) {
                            posterBitmap.recycle()
                        }
                    }
                }
                publishProgramsToChannel(context, channelId, selected, isArabic, composedCards)
                pruneArtCache(context, activeFileNames)
            }
        }

        // 2. Post a rich uncropped poster notification when genuinely new additions arrive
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
                var widePoster = featuredNotifWideBitmap
                var squareIcon = featuredNotifIconBitmap
                if (widePoster == null || squareIcon == null) {
                    val primaryPosterUrl = featured.posterUrl.ifBlank { featured.backdropUrl }
                    val raw = downloadCompactBitmap(primaryPosterUrl)
                        ?: if (primaryPosterUrl != featured.backdropUrl) downloadCompactBitmap(featured.backdropUrl) else null
                    if (raw != null) {
                        if (widePoster == null) {
                            widePoster = composeFullPosterCardBitmap(
                                source = raw,
                                dstWidth = NOTIF_WIDE_WIDTH,
                                dstHeight = NOTIF_WIDE_HEIGHT,
                                heightFillRatio = 0.86f,
                                widthFillRatio = 0.90f,
                            )
                        }
                        if (squareIcon == null) {
                            squareIcon = composeFullPosterCardBitmap(
                                source = raw,
                                dstWidth = NOTIF_ICON_SIZE,
                                dstHeight = NOTIF_ICON_SIZE,
                                heightFillRatio = 0.92f,
                                widthFillRatio = 0.92f,
                            )
                        }
                        raw.recycle()
                    }
                }
                notifHelper.postLatestAdditionNotification(
                    mediaId = featured.id,
                    title = notifTitle,
                    body = notifBody,
                    isArabic = isArabic,
                    posterBitmap = widePoster,
                    largeIconBitmap = squareIcon,
                    notificationId = 3001 + (featured.id.hashCode() and 0x0FFF),
                )
                widePoster?.recycle()
                squareIcon?.recycle()
            } else {
                featuredNotifWideBitmap?.recycle()
                featuredNotifIconBitmap?.recycle()
            }
        } else {
            featuredNotifWideBitmap?.recycle()
            featuredNotifIconBitmap?.recycle()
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
        composedCards: Map<String, Uri>,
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
                val cardUri = composedCards[item.id]
                val builder = PreviewProgram.Builder()
                    .setChannelId(channelId)
                    .setType(programType)
                    .setTitle(item.title)
                    .setDescription(buildProgramDescription(item, isArabic))
                    .setWeight(MAX_HOME_CARDS - index)
                    .setInternalProviderId(item.id)
                    .setIntentUri(Uri.parse(buildMediaDeepLinkUri(item.id)))
                    .setSearchable(true)

                if (cardUri != null) {
                    builder
                        .setPosterArtAspectRatio(TvContractCompat.PreviewPrograms.ASPECT_RATIO_16_9)
                        .setThumbnailAspectRatio(TvContractCompat.PreviewPrograms.ASPECT_RATIO_16_9)
                        .setPosterArtUri(cardUri)
                        .setThumbnailUri(cardUri)
                } else {
                    val wideUriStr = item.backdropUrl.ifBlank { item.posterUrl }
                    builder
                        .setPosterArtAspectRatio(TvContractCompat.PreviewPrograms.ASPECT_RATIO_16_9)
                        .setThumbnailAspectRatio(TvContractCompat.PreviewPrograms.ASPECT_RATIO_16_9)
                    if (wideUriStr.startsWith("http", ignoreCase = true)) {
                        val parsed = Uri.parse(wideUriStr)
                        builder.setPosterArtUri(parsed)
                        builder.setThumbnailUri(parsed)
                    }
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

    /**
     * Composes a crisp 16:9 ARGB_8888 card matching Google TV launcherx preview rows:
     * - Landscape artwork (ratio >= 1.35) fills edge-to-edge cleanly without cropping faces or text.
     * - Portrait or square posters stay 100% uncropped in the center over a smooth dark ambient backdrop
     *   with subtle elevation border so nothing is sliced off horizontally on TV screens.
     */
    private fun composeTvHomeCardBitmap(
        source: Bitmap,
        dstWidth: Int,
        dstHeight: Int,
    ): Bitmap? {
        return runCatching {
            val framing = computeCardFramingLayout(
                srcWidth = source.width,
                srcHeight = source.height,
                dstWidth = dstWidth,
                dstHeight = dstHeight,
            )
            if (framing.isLandscapeFill) {
                val out = Bitmap.createBitmap(dstWidth, dstHeight, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
                val srcRect = centerCropSrcRect(
                    srcW = source.width,
                    srcH = source.height,
                    targetAspect = dstWidth.toFloat() / max(1, dstHeight).toFloat(),
                )
                canvas.drawBitmap(source, srcRect, Rect(0, 0, dstWidth, dstHeight), paint)
                out
            } else {
                composeFullPosterCardBitmap(
                    source = source,
                    dstWidth = dstWidth,
                    dstHeight = dstHeight,
                    heightFillRatio = 0.92f,
                    widthFillRatio = 0.94f,
                )
            }
        }.getOrNull()
    }

    private fun composeFullPosterCardBitmap(
        source: Bitmap,
        dstWidth: Int,
        dstHeight: Int,
        heightFillRatio: Float = 0.88f,
        widthFillRatio: Float = 0.90f,
    ): Bitmap? {
        return runCatching {
            val out = Bitmap.createBitmap(dstWidth, dstHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawColor(Color.rgb(8, 12, 20))
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)

            // Smooth ambient backdrop across the frame using higher-resolution scaling to avoid blockiness
            val bgW = max(32, (dstWidth / 12).coerceAtMost(96))
            val bgH = max(24, (dstHeight / 12).coerceAtMost(64))
            val ambient = Bitmap.createScaledBitmap(source, bgW, bgH, true)
            val bgSrcRect = centerCropSrcRect(ambient.width, ambient.height, dstWidth.toFloat() / max(1, dstHeight).toFloat())
            canvas.drawBitmap(ambient, bgSrcRect, Rect(0, 0, dstWidth, dstHeight), paint)
            ambient.recycle()

            // Balanced cinema scrim so the crisp uncropped poster pops cleanly
            val scrimPaint = Paint().apply {
                color = Color.argb(155, 6, 10, 18)
            }
            canvas.drawRect(0f, 0f, dstWidth.toFloat(), dstHeight.toFloat(), scrimPaint)

            val framing = computeFullPosterFitLayout(
                srcWidth = source.width,
                srcHeight = source.height,
                dstWidth = dstWidth,
                dstHeight = dstHeight,
                heightFillRatio = heightFillRatio,
                widthFillRatio = widthFillRatio,
            )
            // Soft ambient shadow behind centered poster for crisp cinema depth
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(120, 0, 0, 0)
            }
            val shadowRect = RectF(
                framing.destLeft - 6f,
                framing.destTop - 2f,
                framing.destRight + 6f,
                framing.destBottom + 8f,
            )
            canvas.drawRoundRect(shadowRect, 14f, 14f, shadowPaint)

            val destRect = RectF(
                framing.destLeft,
                framing.destTop,
                framing.destRight,
                framing.destBottom,
            )
            canvas.drawBitmap(source, null, destRect, paint)
            out
        }.getOrNull()
    }

    private fun centerCropSrcRect(srcW: Int, srcH: Int, targetAspect: Float): Rect {
        val srcAspect = srcW.toFloat() / max(1, srcH).toFloat()
        return if (srcAspect > targetAspect) {
            val cropW = (srcH * targetAspect).roundToInt().coerceIn(1, srcW)
            val left = (srcW - cropW) / 2
            Rect(left, 0, left + cropW, srcH)
        } else {
            val cropH = (srcW / targetAspect).roundToInt().coerceIn(1, srcH)
            val top = (srcH - cropH) / 2
            Rect(0, top, srcW, top + cropH)
        }
    }

    private fun saveAndGrantCardUri(
        context: Context,
        itemId: String,
        bitmap: Bitmap,
    ): Pair<Uri, String>? {
        return runCatching {
            val dir = File(context.filesDir, ART_CACHE_DIR).apply { mkdirs() }
            val safeName = "$CARD_FILE_PREFIX${itemId.hashCode().toUInt().toString(16)}.jpg"
            val file = File(dir, safeName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            TV_LAUNCHER_PACKAGES.forEach { pkg ->
                runCatching {
                    context.grantUriPermission(pkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            uri to safeName
        }.getOrNull()
    }

    private fun pruneArtCache(context: Context, keepFileNames: Set<String>) {
        runCatching {
            val dir = File(context.filesDir, ART_CACHE_DIR)
            if (dir.exists()) {
                dir.listFiles()?.forEach { file ->
                    if (file.isFile && file.name !in keepFileNames) {
                        file.delete()
                    }
                }
            }
            // Also clean up any legacy low-res posters left in cacheDir
            val legacyDir = File(context.cacheDir, ART_CACHE_DIR)
            if (legacyDir.exists()) {
                legacyDir.deleteRecursively()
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

    @Volatile
    private var cachedTvProviderAvailable: Boolean? = null

    internal fun resetProviderAvailabilityCacheForTest() {
        cachedTvProviderAvailable = null
    }

    internal fun isTvProviderAvailable(context: Context): Boolean {
        cachedTvProviderAvailable?.let { return it }
        val available = runCatching {
            val pm = context.packageManager
            val providerInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.resolveContentProvider(
                    TvContractCompat.AUTHORITY,
                    PackageManager.ComponentInfoFlags.of(0L),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.resolveContentProvider(TvContractCompat.AUTHORITY, 0)
            }
            providerInfo != null
        }.getOrDefault(false)
        cachedTvProviderAvailable = available
        return available
    }

    private fun loadChannelLogoBitmap(context: Context): Bitmap? {
        return runCatching {
            val drawable = ContextCompat.getDrawable(context, R.drawable.plexo_app_icon_fg)
                ?: ContextCompat.getDrawable(context, R.mipmap.ic_launcher)
                ?: return null
            val size = 256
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
                connectTimeout = 5_000
                readTimeout = 5_000
                instanceFollowRedirects = true
            }
            try {
                val bytes = conn.inputStream.use { it.readBytes() }
                if (bytes.isEmpty() || bytes.size > 10 * 1024 * 1024) return null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                val maxDim = max(bounds.outWidth, bounds.outHeight)
                while (maxDim / sample > 1440) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                    inSampleSize = sample
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
}
