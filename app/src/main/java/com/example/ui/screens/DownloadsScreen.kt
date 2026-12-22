package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.OfflineDownloadEntity
import com.example.localization.PlexoStrings
import com.example.model.DownloadStatus
import com.example.ui.components.AquaIconButton
import com.example.ui.components.AquaStyle
import com.example.ui.components.tvFocusHighlight
import com.example.ui.state.SimpleListCursorState
import com.example.ui.state.rememberOneShotFocusRestorer
import com.example.ui.state.rememberPageFocus
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlexoCrimson
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DownloadsScreen(
    strings: PlexoStrings,
    downloads: List<OfflineDownloadEntity>,
    failureReasons: Map<String, String> = emptyMap(),
    cursorState: SimpleListCursorState = remember { SimpleListCursorState() },
    onPlayOffline: (OfflineDownloadEntity) -> Unit,
    onDeleteDownload: (OfflineDownloadEntity) -> Unit,
    onRetryDownload: (OfflineDownloadEntity) -> Unit = {},
    onBack: (() -> Unit)? = null,
) {
    if (onBack != null) {
        BackHandler { onBack() }
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val freeStorageBytes = remember(downloads.size, downloads.count { it.status == DownloadStatus.COMPLETED.name }) {
        com.example.data.download.StorageSpaceHelper.availableBytes(context)
    }
    val isLowStorage = freeStorageBytes < com.example.data.download.StorageSpaceHelper.LOW_STORAGE_WARNING_BYTES
    val freeStorageFormatted = remember(freeStorageBytes) {
        com.example.data.download.StorageSpaceHelper.formatBytes(freeStorageBytes)
    }
    val (restoreFocusKey, targetFocusRequester) = rememberOneShotFocusRestorer(
        sessionKey = "downloads_screen",
        savedFocusKey = cursorState.lastFocusedKey,
        defaultFocusKey = if (downloads.isNotEmpty()) "download_card_${downloads.first().id}" else "downloads_back_button",
    )
    val rememberDlFocus: (String) -> Unit = { key ->
        cursorState.lastFocusedKey = key
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                AquaIconButton(
                    onClick = onBack,
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    style = AquaStyle.OCEAN,
                    visualSize = 40.dp,
                    iconSize = 20.dp,
                    modifier = Modifier
                        .rememberPageFocus("downloads_back_button", restoreFocusKey, targetFocusRequester, rememberDlFocus)
                        .testTag("downloads_back_button"),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = strings.downloadsTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            Surface(
                color = if (isLowStorage) ErrorRose.copy(alpha = 0.2f) else LiveEmerald.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, if (isLowStorage) ErrorRose.copy(alpha = 0.6f) else LiveEmerald.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("downloads_free_storage_badge"),
            ) {
                Text(
                    text = "${strings.storageAvailableLabel}: $freeStorageFormatted",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isLowStorage) ErrorRose else LiveEmerald,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }

        if (downloads.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(id = R.drawable.img_offline_cinema),
                        contentDescription = strings.downloadsTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(220.dp)
                            .clip(RoundedCornerShape(20.dp)),
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = strings.downloadsEmpty,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            LazyColumn(
                state = cursorState.listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(downloads, key = { it.id }) { dl ->
                    val status = DownloadStatus.entries.firstOrNull { it.name == dl.status } ?: DownloadStatus.DOWNLOADING
                    val progress = if (dl.totalBytes > 0L) (dl.downloadedBytes.toFloat() / dl.totalBytes).coerceIn(0f, 1f) else 0f
                    val downloadedMb = String.format("%.1f MB", dl.downloadedBytes / (1024f * 1024f))
                    val cardKey = "download_card_${dl.id}"

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .rememberPageFocus(cardKey, restoreFocusKey, targetFocusRequester, rememberDlFocus)
                            .tvFocusHighlight(RoundedCornerShape(16.dp))
                            .clickable(enabled = status == DownloadStatus.COMPLETED) { onPlayOffline(dl) }
                            .testTag(cardKey),
                        colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                        border = BorderStroke(1.dp, BorderSubtle),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(
                                    model = dl.posterUrl,
                                    contentDescription = dl.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(72.dp)
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = dl.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        val statusLabel = when (status) {
                                            DownloadStatus.COMPLETED -> strings.downloadStatusCompleted
                                            DownloadStatus.FAILED -> strings.downloadStatusFailed
                                            DownloadStatus.PAUSED -> strings.downloadStatusPaused
                                            DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> strings.downloadStatusDownloading
                                        }
                                        Surface(
                                            color = when (status) {
                                                DownloadStatus.COMPLETED -> LiveEmerald.copy(alpha = 0.2f)
                                                DownloadStatus.FAILED -> ErrorRose.copy(alpha = 0.2f)
                                                else -> RoyalGold.copy(alpha = 0.2f)
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                        ) {
                                            Text(
                                                text = statusLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = when (status) {
                                                    DownloadStatus.COMPLETED -> LiveEmerald
                                                    DownloadStatus.FAILED -> ErrorRose
                                                    else -> RoyalGold
                                                },
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                        Text("${dl.qualityLabel} • $downloadedMb", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                                if (status == DownloadStatus.COMPLETED) {
                                    IconButton(
                                        onClick = { onPlayOffline(dl) },
                                        modifier = Modifier.size(48.dp).testTag("download_play_${dl.id}"),
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = strings.watchNow, tint = PlexoCrimson)
                                    }
                                } else if (status == DownloadStatus.FAILED || status == DownloadStatus.PAUSED) {
                                    IconButton(
                                        onClick = { onRetryDownload(dl) },
                                        modifier = Modifier.size(48.dp).testTag("download_retry_${dl.id}"),
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = strings.downloadRetryAction, tint = RoyalGold)
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteDownload(dl) },
                                    modifier = Modifier.size(48.dp).testTag("download_delete_${dl.id}"),
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = TextSecondary)
                                }
                            }
                            if (status == DownloadStatus.DOWNLOADING) {
                                Spacer(modifier = Modifier.height(8.dp))
                                if (dl.totalBytes > 0L) {
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = PlexoCrimson,
                                        trackColor = BorderSubtle,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        color = PlexoCrimson,
                                        trackColor = BorderSubtle,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            } else if (status == DownloadStatus.FAILED) {
                                val reason = failureReasons[dl.id]
                                if (!reason.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = reason,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ErrorRose,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
