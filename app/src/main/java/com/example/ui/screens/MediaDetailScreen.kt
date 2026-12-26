package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.StrokeCap
import com.example.ui.theme.LocalPlexoPalette
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.util.DeviceMemoryProfile
import com.example.data.local.OfflineDownloadEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.local.WatchlistEntity
import com.example.data.translation.LocalMetadataTranslator
import com.example.model.DownloadStatus
import com.example.data.translation.LocalizedMediaMetadata
import com.example.localization.PlexoStrings
import com.example.model.CategoryOrderHelper
import com.example.model.EpisodeItem
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.ServerVersion
import com.example.ui.components.AquaActionPill
import com.example.ui.components.AquaButton
import com.example.ui.components.AquaIconButton
import com.example.ui.components.AquaPalette
import com.example.ui.components.AquaStyle
import com.example.ui.components.LocalMeasuredResolutions
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.aquaLiquidSurface
import com.example.ui.components.tvFocusHighlight
import com.example.ui.state.MediaDetailCursorEntry
import com.example.ui.state.rememberOneShotFocusRestorer
import com.example.ui.state.rememberPageFocus
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlexoCrimson
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private sealed interface PendingPlayPrompt {
    data class Movie(
        val item: MediaItem,
        val overrideUrl: String?,
        val subtitle: String,
        val history: WatchHistoryEntity,
    ) : PendingPlayPrompt

    data class Episode(
        val item: MediaItem,
        val episode: EpisodeItem,
        val nextEpisode: EpisodeItem?,
        val history: WatchHistoryEntity,
    ) : PendingPlayPrompt
}

private data class PendingDownloadRequest(
    val mediaId: String,
    val title: String,
    val posterUrl: String,
    val streamUrl: String,
    val qualityLabel: String,
    val freeBytes: Long,
)

private fun pickCompactDownloadSource(
    item: MediaItem,
    versions: List<ServerVersion>,
): Pair<String, String> {
    val validVersions = versions.filter { it.streamUrl.isNotBlank() }
    val compactMatch = validVersions.firstOrNull { v ->
        val q = v.qualityBadge.lowercase(java.util.Locale.ROOT)
        q.contains("720") || q.contains("hd") || q.contains("480")
    }?.takeUnless { v ->
        val q = v.qualityBadge.lowercase(java.util.Locale.ROOT)
        q.contains("4k") || q.contains("2160") || q.contains("uhd")
    }
    return if (compactMatch != null) {
        compactMatch.streamUrl to compactMatch.qualityBadge
    } else {
        item.streamUrl to item.qualityLabel
    }
}

private fun hasResumableProgress(history: WatchHistoryEntity?): Boolean {
    if (history == null || history.positionMs < 5_000L) return false
    return history.durationMs <= 0L || history.positionMs < (history.durationMs * 0.96f).toLong().coerceAtLeast(history.durationMs - 10_000L)
}

private fun formatDurationCompact(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0L) String.format(java.util.Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    else String.format(java.util.Locale.US, "%d:%02d", mins, secs)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaDetailScreen(
    strings: PlexoStrings,
    item: MediaItem,
    localized: LocalizedMediaMetadata?,
    versions: List<ServerVersion>,
    episodes: List<EpisodeItem>,
    isLoadingEpisodes: Boolean = false,
    similarItems: List<MediaItem>,
    watchlists: List<WatchlistEntity>,
    watchHistory: List<WatchHistoryEntity> = emptyList(),
    downloads: List<OfflineDownloadEntity> = emptyList(),
    downloadFailureReasons: Map<String, String> = emptyMap(),
    activePersonName: String? = null,
    isFavorite: Boolean,
    favoriteIds: Set<String>,
    watchedIds: Set<String> = emptySet(),
    cursorEntry: MediaDetailCursorEntry? = null,
    listState: LazyListState = cursorEntry?.listState ?: rememberLazyListState(),
    lastFocusedKey: String? = cursorEntry?.lastFocusedKey,
    onRememberFocusedKey: (String) -> Unit = { cursorEntry?.lastFocusedKey = it },
    onBack: () -> Unit,
    onPlayMedia: (MediaItem, String?, String, Boolean) -> Unit,
    onWatchTrailer: (MediaItem) -> Unit = {},
    onPlayEpisode: (MediaItem, EpisodeItem, EpisodeItem?, Boolean) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDownload: (String, String, String, String, String) -> Unit,
    onOpenDownloads: () -> Unit = {},
    onAddToWatchlist: (Long, String) -> Unit,
    onCreateWatchlistAndAdd: (String, String) -> Unit,
    onSelectPerson: (String, Boolean) -> Unit,
    onSelectSimilar: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val downloadsByMediaId = remember(downloads) { downloads.associateBy { it.mediaId } }
    val palette = LocalPlexoPalette.current
    val actorHighlightColor = palette.emerald
    var showWatchlistDialog by remember(item.id) { mutableStateOf(false) }
    var pendingResumePrompt by remember(item.id) { mutableStateOf<PendingPlayPrompt?>(null) }
    var pendingLowStorageDownload by remember(item.id) { mutableStateOf<PendingDownloadRequest?>(null) }
    var localSelectedPerson by remember(item.id) { mutableStateOf<String?>(null) }

    val requestDownloadWithStorageCheck: (String, String, String, String, String) -> Unit = { mediaId, title, posterUrl, streamUrl, qualityLabel ->
        val freeBytes = com.example.data.download.StorageSpaceHelper.availableBytes(context)
        if (freeBytes < com.example.data.download.StorageSpaceHelper.LOW_STORAGE_WARNING_BYTES) {
            pendingLowStorageDownload = PendingDownloadRequest(
                mediaId = mediaId,
                title = title,
                posterUrl = posterUrl,
                streamUrl = streamUrl,
                qualityLabel = qualityLabel,
                freeBytes = freeBytes,
            )
        } else {
            onDownload(mediaId, title, posterUrl, streamUrl, qualityLabel)
            Toast.makeText(context, strings.downloadStartedMsg, Toast.LENGTH_SHORT).show()
        }
    }

    val rememberDetailFocus: (String) -> Unit = { key ->
        cursorEntry?.lastFocusedKey = key
        onRememberFocusedKey(key)
    }
    val (restoreFocusKey, targetFocusRequester) = rememberOneShotFocusRestorer(
        sessionKey = item.id,
        savedFocusKey = cursorEntry?.lastFocusedKey ?: lastFocusedKey,
        defaultFocusKey = "detail_play",
    )

    val watchHistoryMap = remember(watchHistory) {
        watchHistory.associateBy { it.mediaId }
    }
    val seriesScopedEpisodes = remember(episodes, item.seriesId) {
        val base = if (item.seriesId.isNotBlank()) episodes.filter { it.seriesId == item.seriesId } else episodes
        base.sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber }, { it.id }))
    }
    val resumeEpisodeIndex = remember(item.id, seriesScopedEpisodes, watchHistoryMap) {
        if (seriesScopedEpisodes.isEmpty()) {
            -1
        } else {
            val latestWatched = seriesScopedEpisodes
                .mapNotNull { ep -> watchHistoryMap[ep.id]?.let { ep to it } }
                .maxByOrNull { it.second.lastWatchedAt }
            if (latestWatched != null) {
                seriesScopedEpisodes.indexOfFirst { it.id == latestWatched.first.id }.coerceAtLeast(0)
            } else {
                0
            }
        }
    }
    val seasons = remember(item.id, seriesScopedEpisodes) {
        seriesScopedEpisodes.map { it.seasonNumber }.distinct().sorted()
    }
    var selectedSeason by remember(item.id, seasons, resumeEpisodeIndex) {
        val savedSeason = cursorEntry?.selectedSeason?.takeIf { it in seasons }
        mutableIntStateOf(
            savedSeason ?: seriesScopedEpisodes.getOrNull(resumeEpisodeIndex)?.seasonNumber ?: seasons.firstOrNull() ?: 1
        )
    }
    var selectedEpisodeId by remember(item.id, seriesScopedEpisodes, resumeEpisodeIndex) {
        val savedEp = cursorEntry?.selectedEpisodeId?.takeIf { id -> seriesScopedEpisodes.any { it.id == id } }
        mutableStateOf(savedEp ?: seriesScopedEpisodes.getOrNull(resumeEpisodeIndex)?.id)
    }
    var selectedVersionId by remember(item.id) {
        mutableStateOf(cursorEntry?.selectedVersionId ?: item.id)
    }
    var selectedVersionLangCode by remember(item.id) {
        mutableStateOf<String?>(null)
    }
    val versionLanguageTabs = remember(versions) {
        versions
            .groupBy { it.languageCode.ifBlank { "ORIG" } }
            .map { (code, group) ->
                val sample = group.first()
                Triple(code, sample.languageFlag.ifBlank { "🎬" }, sample.languageLabel.ifBlank { if (strings.isArabic) "أصلي" else "Original" } to group.size)
            }
            .sortedByDescending { it.third.second }
    }
    val displayedVersions = remember(versions, selectedVersionLangCode) {
        val activeCode = selectedVersionLangCode
        if (activeCode == null) {
            versions
        } else {
            versions.filter { it.languageCode.ifBlank { "ORIG" } == activeCode }
        }
    }
    val seasonEpisodes = remember(seriesScopedEpisodes, selectedSeason) {
        seriesScopedEpisodes.filter { it.seasonNumber == selectedSeason }
    }

    val launchMovieWithPromptCheck: (MediaItem, String?, String, String) -> Unit = { media, urlOverride, sub, historyKey ->
        val hist = watchHistoryMap[historyKey] ?: watchHistoryMap[media.id]
        if (hist != null && hasResumableProgress(hist)) {
            pendingResumePrompt = PendingPlayPrompt.Movie(media, urlOverride, sub, hist)
        } else {
            onPlayMedia(media, urlOverride, sub, false)
        }
    }
    val launchEpisodeWithPromptCheck: (MediaItem, EpisodeItem, EpisodeItem?) -> Unit = { media, ep, nextEp ->
        val hist = watchHistoryMap[ep.id]
        if (hist != null && hasResumableProgress(hist)) {
            pendingResumePrompt = PendingPlayPrompt.Episode(media, ep, nextEp, hist)
        } else {
            onPlayEpisode(media, ep, nextEp, false)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(bottom = 36.dp),
    ) {
        // Backdrop & Header
        item(key = "detail_header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp),
            ) {
                val detailContext = LocalContext.current
                val memCfg = remember(detailContext) { DeviceMemoryProfile.of(detailContext) }
                val heroBackdropUrl = item.backdropUrl.ifBlank { item.posterUrl }
                val heroBackdropRequest = remember(heroBackdropUrl, memCfg) {
                    ImageRequest.Builder(detailContext)
                        .data(heroBackdropUrl)
                        .size(memCfg.heroDecodeWidthPx, memCfg.heroDecodeHeightPx)
                        .precision(if (memCfg.preferInexactPrecision) Precision.INEXACT else Precision.AUTOMATIC)
                        .allowRgb565(memCfg.preferRgb565)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = heroBackdropRequest,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ObsidianBlack.copy(alpha = 0.3f),
                                    ObsidianBlack.copy(alpha = 0.85f),
                                    ObsidianBlack,
                                )
                            )
                        )
                )

                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                        .clip(CircleShape)
                        .background(ObsidianBlack.copy(alpha = 0.6f))
                        .rememberPageFocus("detail_back", restoreFocusKey, targetFocusRequester, rememberDetailFocus)
                        .tvFocusHighlight(CircleShape, borderColor = LiveEmerald)
                        .testTag("detail_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.8.dp, Color(0xFF5CE1E6).copy(alpha = 0.85f)),
                        shadowElevation = 10.dp,
                        color = ObsidianBlack,
                    ) {
                        val heroPosterUrl = item.posterUrl.ifBlank { item.backdropUrl }
                        val heroPosterRequest = remember(heroPosterUrl, memCfg) {
                            ImageRequest.Builder(detailContext)
                                .data(heroPosterUrl)
                                .size(memCfg.posterDecodeWidthPx, memCfg.posterDecodeHeightPx)
                                .precision(if (memCfg.preferInexactPrecision) Precision.INEXACT else Precision.AUTOMATIC)
                                .allowRgb565(memCfg.preferRgb565)
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = heroPosterRequest,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(110.dp)
                                .height(158.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = localized?.title ?: item.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val measuredMap = LocalMeasuredResolutions.current
                        val verifiedQuality = remember(measuredMap, item.id, item.seriesId) {
                            measuredMap[item.id]
                                ?: item.seriesId.takeIf { it.isNotBlank() }?.let { measuredMap[it] }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!verifiedQuality.isNullOrBlank()) {
                                val qColors = if (verifiedQuality.contains("4K", true) || verifiedQuality.contains("8K", true)) {
                                    AquaPalette.amber
                                } else {
                                    AquaPalette.lagoon
                                }
                                Box(
                                    modifier = Modifier.aquaLiquidSurface(
                                        colors = qColors,
                                        shape = RoundedCornerShape(999.dp),
                                        borderWidth = 1.dp,
                                        shadowElevation = 3.dp,
                                        focusedScale = 1f,
                                    ),
                                ) {
                                    Text(
                                        text = verifiedQuality,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = qColors.contentColor,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = String.format(java.util.Locale.US, "%.1f", item.rating.takeIf { it.isFinite() } ?: 0.0),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                )
                            }
                            Text("${item.year}", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            if (item.durationMinutes > 0) {
                                Text(
                                    text = if (strings.isArabic) "${item.durationMinutes} دقيقة" else "${item.durationMinutes}m",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val displayGenres = remember(localized?.genres, item.genres, strings.isArabic) {
                            (localized?.genres ?: LocalMetadataTranslator.translateGenres(item.genres, strings.isArabic))
                        }
                        val isItemWatched = item.id in watchedIds ||
                            (watchHistoryMap[item.id]?.let { CategoryOrderHelper.isHistoryEntryWatched(it) } == true)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (isItemWatched) {
                                Surface(
                                    color = LiveEmerald,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("detail_watched_badge"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = ObsidianBlack,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = strings.watchedBadgeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ObsidianBlack,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    }
                                }
                            }
                            if (item.categoryName.isNotBlank()) {
                                Surface(
                                    color = PlexoCrimson.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = LocalMetadataTranslator.translateLabel(item.categoryName, strings.isArabic),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoyalGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            displayGenres.forEach { g ->
                                Surface(
                                    color = ElevatedSlate,
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = g,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Actions Row
        item(key = "detail_actions") {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AquaButton(
                        onClick = {
                            onRememberFocusedKey("detail_play")
                            if (item.type == MediaType.SERIES && seriesScopedEpisodes.isNotEmpty()) {
                                val startIdx = resumeEpisodeIndex.coerceIn(0, seriesScopedEpisodes.lastIndex)
                                launchEpisodeWithPromptCheck(
                                    item,
                                    seriesScopedEpisodes[startIdx],
                                    seriesScopedEpisodes.getOrNull(startIdx + 1),
                                )
                            } else {
                                launchMovieWithPromptCheck(item, null, item.qualityLabel, item.id)
                            }
                        },
                        style = AquaStyle.CORAL,
                        modifier = Modifier
                            .let { if (restoreFocusKey == "detail_play") it.focusRequester(targetFocusRequester) else it }
                            .onFocusChanged { if (it.isFocused || it.hasFocus) onRememberFocusedKey("detail_play") }
                            .testTag("detail_play_button"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        val resumedEp = if (item.type == MediaType.SERIES && resumeEpisodeIndex >= 0) {
                            seriesScopedEpisodes.getOrNull(resumeEpisodeIndex)
                        } else null
                        val hasEpResumable = resumedEp != null && hasResumableProgress(watchHistoryMap[resumedEp.id])
                        val hasMovieResumable = item.type == MediaType.MOVIE && hasResumableProgress(watchHistoryMap[item.id])
                        Text(
                            text = when {
                                resumedEp != null && hasEpResumable ->
                                    if (strings.isArabic) "استكمال S${resumedEp.seasonNumber}•E${resumedEp.episodeNumber}" else "Resume S${resumedEp.seasonNumber}•E${resumedEp.episodeNumber}"
                                hasMovieResumable ->
                                    if (strings.isArabic) "استكمال المشاهدة" else "Resume Movie"
                                else -> strings.watchNow
                            },
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                        )
                    }
                    AquaIconButton(
                        onClick = {
                            rememberDetailFocus("detail_fav")
                            onToggleFavorite(item.id)
                        },
                        icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = strings.addToFavorites,
                        style = if (isFavorite) AquaStyle.CORAL else AquaStyle.FROST,
                        visualSize = 48.dp,
                        iconSize = 22.dp,
                        modifier = Modifier.rememberPageFocus("detail_fav", restoreFocusKey, targetFocusRequester, rememberDetailFocus),
                    )
                    AquaIconButton(
                        onClick = {
                            rememberDetailFocus("detail_watchlist")
                            showWatchlistDialog = true
                        },
                        icon = Icons.Default.BookmarkAdd,
                        contentDescription = strings.addToWatchlist,
                        style = AquaStyle.AMBER,
                        visualSize = 48.dp,
                        iconSize = 22.dp,
                        modifier = Modifier.rememberPageFocus("detail_watchlist", restoreFocusKey, targetFocusRequester, rememberDetailFocus),
                    )
                    if (item.type == MediaType.MOVIE && (item.streamUrl.isNotBlank() || versions.any { it.streamUrl.isNotBlank() })) {
                        val movieDl = downloadsByMediaId[item.id]
                        val movieDlStatus = movieDl?.let { dl ->
                            DownloadStatus.entries.firstOrNull { it.name == dl.status }
                        }
                        val (targetUrl, targetQuality) = remember(item.id, item.streamUrl, item.qualityLabel, versions) {
                            pickCompactDownloadSource(item, versions)
                        }
                        AquaButton(
                            onClick = {
                                rememberDetailFocus("detail_download")
                                when (movieDlStatus) {
                                    DownloadStatus.COMPLETED -> {
                                        Toast.makeText(context, strings.downloadCompletedMsg, Toast.LENGTH_SHORT).show()
                                    }
                                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                                        Toast.makeText(context, strings.downloadInProgressMsg, Toast.LENGTH_SHORT).show()
                                    }
                                    else -> {
                                        requestDownloadWithStorageCheck(item.id, item.title, item.posterUrl, targetUrl, targetQuality)
                                    }
                                }
                            },
                            style = if (movieDlStatus == DownloadStatus.FAILED) AquaStyle.AMBER else AquaStyle.LAGOON,
                            modifier = Modifier
                                .rememberPageFocus("detail_download", restoreFocusKey, targetFocusRequester, rememberDetailFocus)
                                .testTag("detail_download_button"),
                        ) {
                            when (movieDlStatus) {
                                DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp),
                                )
                                DownloadStatus.COMPLETED -> Icon(Icons.Default.OfflinePin, contentDescription = strings.downloadStatusCompleted)
                                DownloadStatus.FAILED -> Icon(Icons.Default.Refresh, contentDescription = strings.downloadRetryAction)
                                else -> Icon(Icons.Default.Download, contentDescription = strings.downloadOffline)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                val resolvedOverview = remember(localized?.overview, item.id, strings.isArabic) {
                    localized?.overview?.takeIf { it.isNotBlank() }
                        ?: LocalMetadataTranslator.buildDisplaySynopsis(item, strings.isArabic)
                }
                Text(
                    text = resolvedOverview,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                )
            }
        }

        // Server Versions ("نسخ مشابهة في السيرفر") — shows ALL duplicate/similar copies & posters for Movies and Series
        if (versions.isNotEmpty()) {
            item(key = "versions_header") {
                Spacer(modifier = Modifier.height(14.dp))
                SectionHeader(title = "${strings.serverVersionsTitle} (${versions.size})")
                if (versionLanguageTabs.size >= 2) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item(key = "ver_lang_all") {
                            val selected = selectedVersionLangCode == null
                            FilterChip(
                                selected = selected,
                                onClick = { selectedVersionLangCode = null },
                                label = {
                                    Text(
                                        text = if (strings.isArabic) "الكل (${versions.size})" else "All (${versions.size})",
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF00B8D4).copy(alpha = 0.28f),
                                    selectedLabelColor = Color(0xFF67E8F9),
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    selectedBorderColor = Color(0xFF3DF5FF),
                                    borderColor = BorderSubtle,
                                ),
                                modifier = Modifier
                                    .tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = Color(0xFF3DF5FF))
                                    .testTag("version_lang_filter_all"),
                            )
                        }
                        items(versionLanguageTabs, key = { "ver_lang_${it.first}" }) { (code, flag, labelAndCount) ->
                            val (label, count) = labelAndCount
                            val selected = selectedVersionLangCode == code
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedVersionLangCode = if (selected) null else code
                                },
                                label = {
                                    Text(
                                        text = "$flag $label ($count)",
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF00B8D4).copy(alpha = 0.28f),
                                    selectedLabelColor = Color(0xFF67E8F9),
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    selectedBorderColor = Color(0xFF3DF5FF),
                                    borderColor = BorderSubtle,
                                ),
                                modifier = Modifier
                                    .tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = Color(0xFF3DF5FF))
                                    .testTag("version_lang_filter_$code"),
                            )
                        }
                    }
                }
            }
            itemsIndexed(displayedVersions, key = { idx, ver -> "ver_${ver.mediaId}_$idx" }) { _, ver ->
                var isVerFocused by remember { mutableStateOf(false) }
                val isCurrentCopy = ver.mediaId == item.id
                val isVerActive = isVerFocused || ver.mediaId == selectedVersionId || isCurrentCopy
                val verKey = "ver_${ver.mediaId}"
                val verPoster = ver.posterUrl.ifBlank { item.posterUrl }
                val matchBadgeText = when (ver.matchReason) {
                    "both" -> if (strings.isArabic) "نفس الاسم والبوستر" else "Name + Poster"
                    "poster" -> if (strings.isArabic) "نفس البوستر" else "Same Poster"
                    else -> ""
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                        .let { if (restoreFocusKey == verKey) it.focusRequester(targetFocusRequester) else it }
                        .onFocusChanged { focusState ->
                            isVerFocused = focusState.isFocused || focusState.hasFocus
                            if (isVerFocused) {
                                selectedVersionId = ver.mediaId
                                cursorEntry?.selectedVersionId = ver.mediaId
                                rememberDetailFocus(verKey)
                            }
                        }
                        .tvFocusHighlight(RoundedCornerShape(16.dp), borderColor = Color(0xFF3DF5FF))
                        .clickable {
                            selectedVersionId = ver.mediaId
                            cursorEntry?.selectedVersionId = ver.mediaId
                            rememberDetailFocus(verKey)
                            if (item.type == MediaType.SERIES) {
                                if (!isCurrentCopy) {
                                    onSelectSimilar(ver.mediaId)
                                }
                            } else {
                                launchMovieWithPromptCheck(
                                    item,
                                    ver.streamUrl,
                                    "${ver.categoryName} • ${ver.qualityBadge}",
                                    ver.mediaId,
                                )
                            }
                        }
                        .testTag("server_version_${ver.mediaId}"),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isVerActive) Color(0xFF0099CC).copy(alpha = 0.24f) else ElevatedSlate,
                    ),
                    border = BorderStroke(
                        width = if (isVerActive) 2.2.dp else 1.dp,
                        color = if (isVerActive) Color(0xFF3DF5FF) else BorderSubtle,
                    ),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, Color(0xFF5CE1E6).copy(alpha = 0.65f)),
                            color = ObsidianBlack,
                            modifier = Modifier
                                .width(56.dp)
                                .height(80.dp),
                        ) {
                            if (verPoster.isNotBlank()) {
                                AsyncImage(
                                    model = verPoster,
                                    contentDescription = ver.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(Icons.Default.Movie, contentDescription = null, tint = TextSecondary)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = ver.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (isCurrentCopy) {
                                    Surface(
                                        color = Color(0xFF00C99A),
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Text(
                                            text = if (strings.isArabic) "الحالية" else "Current",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF031914),
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (ver.languageLabel.isNotBlank() || ver.languageFlag.isNotBlank()) {
                                    Surface(
                                        color = Color(0xFF1A3A5C),
                                        border = BorderStroke(1.dp, Color(0xFF60A5FA).copy(alpha = 0.55f)),
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Text(
                                            text = "${ver.languageFlag} ${ver.languageLabel}".trim(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFE0F2FE),
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                if (matchBadgeText.isNotEmpty()) {
                                    Surface(
                                        color = Color(0xFF0F3D34),
                                        border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.5f)),
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Text(
                                            text = matchBadgeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF6EE7B7),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = LocalMetadataTranslator.translateLabel(ver.categoryName, strings.isArabic),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF67E8F9),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${ver.qualityBadge} • ${LocalMetadataTranslator.translateLabel(ver.audioLabel, strings.isArabic)} • ${ver.containerFormat}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (item.type == MediaType.SERIES) {
                            AquaActionPill(
                                text = if (isCurrentCopy) {
                                    if (strings.isArabic) "مفتوحة" else "Open"
                                } else {
                                    if (strings.isArabic) "عرض" else "Switch"
                                },
                                onClick = {
                                    if (!isCurrentCopy) onSelectSimilar(ver.mediaId)
                                },
                                style = if (isCurrentCopy) AquaStyle.LAGOON else AquaStyle.AMETHYST,
                            )
                        } else if (ver.streamUrl.isNotBlank()) {
                            AquaIconButton(
                                onClick = {
                                    requestDownloadWithStorageCheck(ver.mediaId, ver.title, verPoster, ver.streamUrl, ver.qualityBadge)
                                },
                                icon = Icons.Default.Download,
                                contentDescription = strings.downloadOffline,
                                style = AquaStyle.LAGOON,
                                visualSize = 40.dp,
                                iconSize = 18.dp,
                                modifier = Modifier.testTag("version_download_${ver.mediaId}"),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            AquaIconButton(
                                onClick = {
                                    launchMovieWithPromptCheck(
                                        item,
                                        ver.streamUrl,
                                        "${ver.categoryName} • ${ver.qualityBadge}",
                                        ver.mediaId,
                                    )
                                },
                                icon = Icons.Default.PlayArrow,
                                contentDescription = strings.watchNow,
                                style = AquaStyle.CORAL,
                                visualSize = 40.dp,
                                iconSize = 20.dp,
                            )
                        }
                    }
                }
            }
        }

        // Cast & Director (Clickable to open full filmography)
        if (item.director.isNotBlank() || item.cast.isNotEmpty()) {
            item(key = "cast_director") {
                Spacer(modifier = Modifier.height(14.dp))
                SectionHeader(title = strings.castAndDirector)
                FlowRow(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (item.director.isNotBlank()) {
                        var isDirFocused by remember { mutableStateOf(false) }
                        val isDirSelected = isDirFocused || activePersonName == item.director || localSelectedPerson == item.director
                        val dirKey = "director_${item.director}"
                        AssistChip(
                            onClick = {
                                localSelectedPerson = item.director
                                rememberDetailFocus(dirKey)
                                onSelectPerson(item.director, true)
                            },
                            label = {
                                Text(
                                    text = "${strings.directorLabel}: ${item.director}",
                                    color = if (isDirSelected) actorHighlightColor else RoyalGold,
                                    fontWeight = if (isDirSelected) FontWeight.Bold else FontWeight.Normal,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = item.director,
                                    tint = if (isDirSelected) actorHighlightColor else RoyalGold,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            border = BorderStroke(
                                width = if (isDirSelected) 2.dp else 1.dp,
                                color = if (isDirSelected) actorHighlightColor else BorderSubtle,
                            ),
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = if (isDirSelected) actorHighlightColor.copy(alpha = 0.22f) else MidnightSurface,
                                labelColor = if (isDirSelected) actorHighlightColor else RoyalGold,
                            ),
                            modifier = Modifier
                                .let { if (restoreFocusKey == dirKey) it.focusRequester(targetFocusRequester) else it }
                                .onFocusChanged {
                                    isDirFocused = it.isFocused || it.hasFocus
                                    if (isDirFocused) rememberDetailFocus(dirKey)
                                }
                                .tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = actorHighlightColor)
                                .testTag("director_chip_${item.director}"),
                        )
                    }
                    item.cast.forEach { actor ->
                        var isActorFocused by remember { mutableStateOf(false) }
                        val isActorSelected = isActorFocused || activePersonName == actor || localSelectedPerson == actor
                        val actorKey = "actor_$actor"
                        AssistChip(
                            onClick = {
                                localSelectedPerson = actor
                                rememberDetailFocus(actorKey)
                                onSelectPerson(actor, false)
                            },
                            label = {
                                Text(
                                    text = actor,
                                    color = if (isActorSelected) actorHighlightColor else TextPrimary,
                                    fontWeight = if (isActorSelected) FontWeight.Bold else FontWeight.Normal,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = actor,
                                    tint = if (isActorSelected) actorHighlightColor else PlexoCrimson,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            border = BorderStroke(
                                width = if (isActorSelected) 2.dp else 1.dp,
                                color = if (isActorSelected) actorHighlightColor else BorderSubtle,
                            ),
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = if (isActorSelected) actorHighlightColor.copy(alpha = 0.22f) else ElevatedSlate,
                                labelColor = if (isActorSelected) actorHighlightColor else TextPrimary,
                            ),
                            modifier = Modifier
                                .let { if (restoreFocusKey == actorKey) it.focusRequester(targetFocusRequester) else it }
                                .onFocusChanged {
                                    isActorFocused = it.isFocused || it.hasFocus
                                    if (isActorFocused) rememberDetailFocus(actorKey)
                                }
                                .tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = actorHighlightColor)
                                .testTag("actor_chip_$actor"),
                        )
                    }
                }
            }
        }

        // Episodes (for Series)
        if (item.type == MediaType.SERIES && seriesScopedEpisodes.isEmpty() && isLoadingEpisodes) {
            item(key = "episodes_loading_${item.id}") {
                Spacer(modifier = Modifier.height(14.dp))
                SectionHeader(title = strings.episodesTitle)
                Surface(
                    color = ElevatedSlate.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("series_episodes_loading_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        androidx.compose.material3.CircularProgressIndicator(
                            color = RoyalGold,
                            strokeWidth = 2.6.dp,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = if (strings.isArabic) "جاري جلب الحلقات بسرعة..." else "Loading episodes...",
                            style = MaterialTheme.typography.titleSmall,
                            color = RoyalGold,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        } else if (item.type == MediaType.SERIES && seriesScopedEpisodes.isNotEmpty()) {
            item(key = "episodes_header_${item.id}") {
                Spacer(modifier = Modifier.height(14.dp))
                SectionHeader(title = "${strings.episodesTitle} (${seriesScopedEpisodes.size})")
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    itemsIndexed(seasons, key = { idx, s -> "season_${item.id}_${s}_$idx" }) { _, s ->
                        val seasonKey = "season_$s"
                        AquaActionPill(
                            text = "${strings.seasonLabel} $s",
                            onClick = {
                                selectedSeason = s
                                cursorEntry?.selectedSeason = s
                                rememberDetailFocus(seasonKey)
                            },
                            style = if (selectedSeason == s) AquaStyle.LAGOON else AquaStyle.FROST,
                            modifier = Modifier.rememberPageFocus(seasonKey, restoreFocusKey, targetFocusRequester, rememberDetailFocus),
                        )
                    }
                }
            }
            itemsIndexed(seasonEpisodes, key = { idx, ep -> "ep_${item.id}_${ep.id}_$idx" }) { idx, ep ->
                val nextEp = seasonEpisodes.getOrNull(idx + 1)
                var isEpFocused by remember { mutableStateOf(false) }
                var isDlFocused by remember { mutableStateOf(false) }
                val isEpHighlighted = isEpFocused || isDlFocused || selectedEpisodeId == ep.id
                val epHistory = watchHistoryMap[ep.id]
                val epTotalMs = (epHistory?.durationMs ?: 0L).takeIf { it > 0L }
                    ?: (ep.durationMinutes.coerceAtLeast(1) * 60_000L)
                val epWatchedMs = (epHistory?.positionMs ?: 0L).coerceAtLeast(0L)
                val epProgress = (epWatchedMs.toFloat() / epTotalMs.toFloat()).coerceIn(0f, 1f)
                val epPercent = (epProgress * 100f).toInt().coerceIn(0, 100)
                val isEpWatched = ep.id in watchedIds || (epHistory != null && CategoryOrderHelper.isHistoryEntryWatched(epHistory))
                val epFocusKey = "ep_${ep.id}"
                val epDlFocusKey = "ep_dl_${ep.id}"

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 5.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isEpHighlighted) LiveEmerald.copy(alpha = 0.20f) else ElevatedSlate,
                    ),
                    border = BorderStroke(
                        width = if (isEpHighlighted) 2.5.dp else 1.dp,
                        color = if (isEpHighlighted) LiveEmerald else BorderSubtle,
                    ),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .let { if (restoreFocusKey == epFocusKey) it.focusRequester(targetFocusRequester) else it }
                                    .onFocusChanged { focusState ->
                                        val focused = focusState.isFocused || focusState.hasFocus
                                        isEpFocused = focused
                                        if (focused) {
                                            selectedEpisodeId = ep.id
                                            cursorEntry?.selectedSeason = selectedSeason
                                            cursorEntry?.selectedEpisodeId = ep.id
                                            rememberDetailFocus(epFocusKey)
                                        }
                                    }
                                    .tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = LiveEmerald)
                                    .clickable {
                                        selectedEpisodeId = ep.id
                                        cursorEntry?.selectedSeason = selectedSeason
                                        cursorEntry?.selectedEpisodeId = ep.id
                                        rememberDetailFocus(epFocusKey)
                                        launchEpisodeWithPromptCheck(item, ep, nextEp)
                                    }
                                    .padding(end = 6.dp)
                                    .testTag("episode_card_${ep.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(108.dp)
                                        .height(64.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                ) {
                                    AsyncImage(
                                        model = ep.stillUrl.ifBlank { item.posterUrl },
                                        contentDescription = ep.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    if (isEpWatched) {
                                        Surface(
                                            color = LiveEmerald,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(4.dp)
                                                .testTag("episode_watched_badge_${ep.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = strings.watchedBadgeLabel,
                                                tint = ObsidianBlack,
                                                modifier = Modifier
                                                    .padding(2.dp)
                                                    .size(14.dp),
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = ep.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isEpHighlighted) LiveEmerald else TextPrimary,
                                            fontWeight = if (isEpHighlighted) FontWeight.Bold else FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (isEpWatched) {
                                            Surface(
                                                color = LiveEmerald.copy(alpha = 0.2f),
                                                border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.7f)),
                                                shape = RoundedCornerShape(6.dp),
                                            ) {
                                                Text(
                                                    text = strings.watchedBadgeLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = LiveEmerald,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                        if (isEpHighlighted) {
                                            Surface(
                                                color = LiveEmerald,
                                                shape = RoundedCornerShape(6.dp),
                                            ) {
                                                Text(
                                                    text = strings.selectedEpisodeBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ObsidianBlack,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                    val epSummary = ep.overview.ifBlank {
                                        if (strings.isArabic) "الحلقة ${ep.episodeNumber} • ${ep.durationMinutes} دقيقة"
                                        else "Episode ${ep.episodeNumber} • ${ep.durationMinutes}m"
                                    }
                                    Text(epSummary, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            val epDl = downloadsByMediaId[ep.id]
                            val epDlStatus = epDl?.let { dl ->
                                DownloadStatus.entries.firstOrNull { it.name == dl.status }
                            }
                            IconButton(
                                onClick = {
                                    selectedEpisodeId = ep.id
                                    cursorEntry?.selectedSeason = selectedSeason
                                    cursorEntry?.selectedEpisodeId = ep.id
                                    rememberDetailFocus(epDlFocusKey)
                                    when {
                                        ep.streamUrl.isBlank() -> {
                                            Toast.makeText(context, strings.downloadMissingUrlMsg, Toast.LENGTH_SHORT).show()
                                        }
                                        epDlStatus == DownloadStatus.COMPLETED -> {
                                            Toast.makeText(context, strings.downloadCompletedMsg, Toast.LENGTH_SHORT).show()
                                        }
                                        epDlStatus == DownloadStatus.DOWNLOADING || epDlStatus == DownloadStatus.QUEUED -> {
                                            Toast.makeText(context, strings.downloadInProgressMsg, Toast.LENGTH_SHORT).show()
                                        }
                                        else -> {
                                            requestDownloadWithStorageCheck(ep.id, "${item.title} - ${ep.title}", ep.stillUrl.ifBlank { item.posterUrl }, ep.streamUrl, ep.qualityLabel)
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .let { if (restoreFocusKey == epDlFocusKey) it.focusRequester(targetFocusRequester) else it }
                                    .onFocusChanged { focusState ->
                                        val focused = focusState.isFocused || focusState.hasFocus
                                        isDlFocused = focused
                                        if (focused) {
                                            selectedEpisodeId = ep.id
                                            cursorEntry?.selectedSeason = selectedSeason
                                            cursorEntry?.selectedEpisodeId = ep.id
                                            rememberDetailFocus(epDlFocusKey)
                                        }
                                    }
                                    .tvFocusHighlight(CircleShape, borderColor = LiveEmerald)
                                    .testTag("episode_download_${ep.id}"),
                            ) {
                                when (epDlStatus) {
                                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                                        if (epDl.totalBytes > 0L) {
                                            CircularProgressIndicator(
                                                progress = { (epDl.downloadedBytes.toFloat() / epDl.totalBytes).coerceIn(0f, 1f) },
                                                color = LiveEmerald,
                                                trackColor = BorderSubtle,
                                                strokeWidth = 2.5.dp,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        } else {
                                            CircularProgressIndicator(
                                                color = LiveEmerald,
                                                strokeWidth = 2.5.dp,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                    DownloadStatus.COMPLETED -> Icon(Icons.Default.OfflinePin, contentDescription = strings.downloadStatusCompleted, tint = LiveEmerald)
                                    DownloadStatus.FAILED -> Icon(Icons.Default.Refresh, contentDescription = strings.downloadRetryAction, tint = RoyalGold)
                                    else -> Icon(Icons.Default.Download, contentDescription = strings.downloadOffline, tint = if (isDlFocused) RoyalGold else LiveEmerald)
                                }
                            }
                        }

                        val epActiveDl = downloadsByMediaId[ep.id]
                        if (epActiveDl != null && epActiveDl.status == DownloadStatus.DOWNLOADING.name) {
                            val dlMb = String.format("%.1f MB", epActiveDl.downloadedBytes / (1024f * 1024f))
                            val dlLabel = if (epActiveDl.totalBytes > 0L) {
                                val totMb = String.format("%.1f MB", epActiveDl.totalBytes / (1024f * 1024f))
                                "${strings.downloadStatusDownloading}: $dlMb / $totMb"
                            } else {
                                "${strings.downloadStatusDownloading}: $dlMb"
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(dlLabel, style = MaterialTheme.typography.labelSmall, color = RoyalGold)
                            Spacer(modifier = Modifier.height(3.dp))
                            if (epActiveDl.totalBytes > 0L) {
                                LinearProgressIndicator(
                                    progress = { (epActiveDl.downloadedBytes.toFloat() / epActiveDl.totalBytes).coerceIn(0f, 1f) },
                                    color = RoyalGold,
                                    trackColor = ObsidianBlack.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth().height(4.dp),
                                )
                            } else {
                                LinearProgressIndicator(
                                    color = RoyalGold,
                                    trackColor = ObsidianBlack.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth().height(4.dp),
                                )
                            }
                        } else if (epActiveDl != null && epActiveDl.status == DownloadStatus.FAILED.name) {
                            val failReason = downloadFailureReasons[epActiveDl.id]
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (!failReason.isNullOrBlank()) {
                                    "${strings.downloadStatusFailed}: $failReason • ${strings.downloadRetryAction}"
                                } else {
                                    "${strings.downloadStatusFailed} • ${strings.downloadRetryAction}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFF6B81),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        // Episode watch progress bar underneath every episode
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (epWatchedMs >= 5_000L) {
                                    "⏱️ ${formatDurationCompact(epWatchedMs)} / ${formatDurationCompact(epTotalMs)}"
                                } else {
                                    "⏱️ 0:00 / ${ep.durationMinutes} ${if (strings.isArabic) "د" else "m"}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (epWatchedMs >= 5_000L) LiveEmerald else TextSecondary,
                            )
                            Text(
                                text = if (epWatchedMs >= 5_000L) "$epPercent%" else "0%",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (epWatchedMs >= 5_000L) RoyalGold else TextSecondary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { epProgress },
                            color = if (epWatchedMs >= 5_000L) LiveEmerald else BorderSubtle.copy(alpha = 0.7f),
                            trackColor = ObsidianBlack.copy(alpha = 0.65f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .testTag("episode_progress_${ep.id}"),
                        )
                    }
                }
            }
        }

        // Similar Items
        if (similarItems.isNotEmpty()) {
            item(key = "similar_header") {
                Spacer(modifier = Modifier.height(14.dp))
                SectionHeader(title = strings.similarTitles)
            }
            item(key = "similar_row") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                ) {
                    itemsIndexed(similarItems, key = { idx, sim -> "sim_${sim.id}_$idx" }) { _, sim ->
                        val simKey = "sim_${sim.id}"
                        MediaPosterCard(
                            item = sim,
                            isFavorite = sim.id in favoriteIds,
                            isWatched = sim.id in watchedIds,
                            focusRequester = if (restoreFocusKey == simKey) targetFocusRequester else null,
                            onFocused = { onRememberFocusedKey(simKey) },
                            onClick = {
                                onRememberFocusedKey(simKey)
                                onSelectSimilar(sim.id)
                            },
                            onToggleFavorite = { onToggleFavorite(sim.id) },
                        )
                    }
                }
            }
        }
    }

    if (showWatchlistDialog) {
        var newListName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showWatchlistDialog = false },
            containerColor = MidnightSurface,
            title = { Text(strings.addToWatchlist, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    watchlists.forEach { wl ->
                        Surface(
                            color = ElevatedSlate,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAddToWatchlist(wl.id, item.id)
                                    showWatchlistDialog = false
                                },
                        ) {
                            Text(wl.name, color = TextPrimary, modifier = Modifier.padding(12.dp))
                        }
                    }
                    OutlinedTextField(
                        value = newListName,
                        onValueChange = { newListName = it },
                        label = { Text(strings.createWatchlist) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newListName.isNotBlank()) {
                            onCreateWatchlistAndAdd(newListName, item.id)
                            showWatchlistDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson),
                ) {
                    Text(strings.createWatchlist)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWatchlistDialog = false }) {
                    Text(if (strings.isArabic) "إغلاق" else "Close")
                }
            },
        )
    }

    val activePrompt = pendingResumePrompt
    if (activePrompt != null) {
        val historyEntry = when (activePrompt) {
            is PendingPlayPrompt.Movie -> activePrompt.history
            is PendingPlayPrompt.Episode -> activePrompt.history
        }
        val posLabel = formatDurationCompact(historyEntry.positionMs)
        val totalLabel = if (historyEntry.durationMs > 0L) " / ${formatDurationCompact(historyEntry.durationMs)}" else ""
        AlertDialog(
            onDismissRequest = { pendingResumePrompt = null },
            containerColor = MidnightSurface,
            title = {
                Text(
                    text = strings.resumeOrRestartTitle,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.resumeOrRestartMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    Surface(
                        color = ElevatedSlate,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            text = "⏱️ $posLabel$totalLabel",
                            style = MaterialTheme.typography.labelLarge,
                            color = LiveEmerald,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when (activePrompt) {
                            is PendingPlayPrompt.Movie ->
                                onPlayMedia(activePrompt.item, activePrompt.overrideUrl, activePrompt.subtitle, false)
                            is PendingPlayPrompt.Episode ->
                                onPlayEpisode(activePrompt.item, activePrompt.episode, activePrompt.nextEpisode, false)
                        }
                        pendingResumePrompt = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LiveEmerald),
                    modifier = Modifier
                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                        .testTag("resume_watching_button"),
                ) {
                    Text(strings.resumeWatchingAction, color = ObsidianBlack, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        when (activePrompt) {
                            is PendingPlayPrompt.Movie ->
                                onPlayMedia(activePrompt.item, activePrompt.overrideUrl, activePrompt.subtitle, true)
                            is PendingPlayPrompt.Episode ->
                                onPlayEpisode(activePrompt.item, activePrompt.episode, activePrompt.nextEpisode, true)
                        }
                        pendingResumePrompt = null
                    },
                    border = BorderStroke(1.dp, RoyalGold),
                    modifier = Modifier
                        .tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = RoyalGold)
                        .testTag("restart_watching_button"),
                ) {
                    Text(strings.startFromBeginningAction, color = RoyalGold, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }

    pendingLowStorageDownload?.let { pendingReq ->
        val freeLabel = remember(pendingReq.freeBytes) {
            com.example.data.download.StorageSpaceHelper.formatBytes(pendingReq.freeBytes)
        }
        AlertDialog(
            onDismissRequest = { pendingLowStorageDownload = null },
            containerColor = MidnightSurface,
            title = {
                Text(
                    text = strings.lowStorageDialogTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = RoyalGold,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.lowStorageDialogMessage.replace("{0}", freeLabel),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                    )
                    TextButton(
                        onClick = {
                            pendingLowStorageDownload = null
                            onOpenDownloads()
                        },
                        modifier = Modifier
                            .tvFocusHighlight(RoundedCornerShape(8.dp), borderColor = LiveEmerald)
                            .testTag("low_storage_manage_downloads_btn"),
                    ) {
                        Text(strings.lowStorageManageAction, color = LiveEmerald, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDownload(
                            pendingReq.mediaId,
                            pendingReq.title,
                            pendingReq.posterUrl,
                            pendingReq.streamUrl,
                            pendingReq.qualityLabel,
                        )
                        Toast.makeText(context, strings.downloadStartedMsg, Toast.LENGTH_SHORT).show()
                        pendingLowStorageDownload = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold),
                    modifier = Modifier
                        .tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = RoyalGold)
                        .testTag("low_storage_proceed_btn"),
                ) {
                    Text(strings.lowStorageProceedAction, color = ObsidianBlack, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { pendingLowStorageDownload = null },
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier
                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                        .testTag("low_storage_cancel_btn"),
                ) {
                    Text(strings.cancelLabel, color = TextPrimary)
                }
            },
        )
    }
}
