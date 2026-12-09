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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.WatchHistoryEntity
import com.example.data.local.WatchlistEntity
import com.example.data.translation.LocalMetadataTranslator
import com.example.data.translation.LocalizedMediaMetadata
import com.example.localization.PlexoStrings
import com.example.model.EpisodeItem
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.ServerVersion
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlexoCrimson
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaDetailScreen(
    strings: PlexoStrings,
    item: MediaItem,
    localized: LocalizedMediaMetadata?,
    versions: List<ServerVersion>,
    episodes: List<EpisodeItem>,
    similarItems: List<MediaItem>,
    watchlists: List<WatchlistEntity>,
    watchHistory: List<WatchHistoryEntity> = emptyList(),
    isFavorite: Boolean,
    favoriteIds: Set<String>,
    onBack: () -> Unit,
    onPlayMedia: (MediaItem, String?, String) -> Unit,
    onWatchTrailer: (MediaItem) -> Unit = {},
    onPlayEpisode: (MediaItem, EpisodeItem, EpisodeItem?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDownload: (String, String, String, String, String) -> Unit,
    onAddToWatchlist: (Long, String) -> Unit,
    onCreateWatchlistAndAdd: (String, String) -> Unit,
    onSelectPerson: (String, Boolean) -> Unit,
    onSelectSimilar: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    var showWatchlistDialog by remember { mutableStateOf(false) }
    val resumeEpisodeIndex = remember(episodes, watchHistory) {
        if (episodes.isEmpty()) {
            -1
        } else {
            val episodeIds = episodes.map { it.id }.toSet()
            val latestWatched = watchHistory
                .filter { it.mediaId in episodeIds }
                .maxByOrNull { it.lastWatchedAt }
            if (latestWatched != null) {
                episodes.indexOfFirst { it.id == latestWatched.mediaId }.coerceAtLeast(0)
            } else {
                0
            }
        }
    }
    val seasons = remember(episodes) { episodes.map { it.seasonNumber }.distinct().sorted() }
    var selectedSeason by remember(seasons, resumeEpisodeIndex) {
        mutableIntStateOf(
            episodes.getOrNull(resumeEpisodeIndex)?.seasonNumber ?: seasons.firstOrNull() ?: 1
        )
    }
    var selectedEpisodeId by remember(episodes, resumeEpisodeIndex) {
        mutableStateOf(episodes.getOrNull(resumeEpisodeIndex)?.id)
    }
    var selectedVersionId by remember(item.id) {
        mutableStateOf(item.id)
    }
    val seasonEpisodes = remember(episodes, selectedSeason) {
        episodes.filter { it.seasonNumber == selectedSeason }
    }

    LazyColumn(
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
                AsyncImage(
                    model = item.backdropUrl.ifBlank { item.posterUrl },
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
                    AsyncImage(
                        model = item.posterUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(105.dp)
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = localized?.title ?: item.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(color = RoyalGold, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    item.qualityLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ObsidianBlack,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(String.format("%.1f", item.rating), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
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
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                    Button(
                        onClick = {
                            if (item.type == MediaType.SERIES && episodes.isNotEmpty()) {
                                val startIdx = resumeEpisodeIndex.coerceIn(0, episodes.lastIndex)
                                onPlayEpisode(item, episodes[startIdx], episodes.getOrNull(startIdx + 1))
                            } else {
                                onPlayMedia(item, null, item.qualityLabel)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson),
                        modifier = Modifier
                            .height(48.dp)
                            .tvFocusHighlight(RoundedCornerShape(12.dp), borderColor = LiveEmerald)
                            .testTag("detail_play_button"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        val resumedEp = if (item.type == MediaType.SERIES && resumeEpisodeIndex > 0) {
                            episodes.getOrNull(resumeEpisodeIndex)
                        } else null
                        Text(
                            text = if (resumedEp != null) {
                                if (strings.isArabic) "استكمال S${resumedEp.seasonNumber}•E${resumedEp.episodeNumber}" else "Resume S${resumedEp.seasonNumber}•E${resumedEp.episodeNumber}"
                            } else {
                                strings.watchNow
                            },
                            maxLines = 1,
                        )
                    }
                    if (item.type != MediaType.LIVE) {
                        OutlinedButton(
                            onClick = { onWatchTrailer(item) },
                            border = BorderStroke(1.2.dp, LiveEmerald.copy(alpha = 0.8f)),
                            modifier = Modifier
                                .height(48.dp)
                                .tvFocusHighlight(RoundedCornerShape(12.dp), borderColor = LiveEmerald)
                                .testTag("detail_watch_trailer_button"),
                        ) {
                            Icon(Icons.Default.Movie, contentDescription = strings.watchTrailerLabel, tint = LiveEmerald, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.watchTrailerLabel, color = LiveEmerald, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = { onToggleFavorite(item.id) },
                        border = BorderStroke(1.dp, if (isFavorite) PlexoCrimson else BorderSubtle),
                        modifier = Modifier
                            .height(48.dp)
                            .tvFocusHighlight(RoundedCornerShape(12.dp)),
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = strings.addToFavorites,
                            tint = if (isFavorite) PlexoCrimson else TextPrimary,
                        )
                    }
                    OutlinedButton(
                        onClick = { showWatchlistDialog = true },
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier
                            .height(48.dp)
                            .tvFocusHighlight(RoundedCornerShape(12.dp)),
                    ) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = strings.addToWatchlist, tint = RoyalGold)
                    }
                    if (item.type == MediaType.MOVIE && item.streamUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                onDownload(item.id, item.title, item.posterUrl, item.streamUrl, item.qualityLabel)
                            },
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier
                                .height(48.dp)
                                .tvFocusHighlight(RoundedCornerShape(12.dp)),
                        ) {
                            Icon(Icons.Default.Download, contentDescription = strings.downloadOffline, tint = LiveEmerald)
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

        // Server Versions ("نسخ مشابهة في السيرفر")
        if (versions.isNotEmpty()) {
            item(key = "versions_header") {
                Spacer(modifier = Modifier.height(14.dp))
                SectionHeader(title = "${strings.serverVersionsTitle} (${versions.size})")
            }
            itemsIndexed(versions, key = { idx, ver -> "ver_${ver.mediaId}_$idx" }) { _, ver ->
                var isVerFocused by remember { mutableStateOf(false) }
                val isVerActive = isVerFocused || ver.mediaId == selectedVersionId
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .onFocusChanged { focusState ->
                            isVerFocused = focusState.isFocused || focusState.hasFocus
                            if (isVerFocused) selectedVersionId = ver.mediaId
                        }
                        .tvFocusHighlight(RoundedCornerShape(14.dp), borderColor = LiveEmerald)
                        .clickable {
                            selectedVersionId = ver.mediaId
                            onPlayMedia(item, ver.streamUrl, "${ver.categoryName} • ${ver.qualityBadge}")
                        }
                        .testTag("server_version_${ver.mediaId}"),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isVerActive) LiveEmerald.copy(alpha = 0.18f) else ElevatedSlate,
                    ),
                    border = BorderStroke(
                        width = if (isVerActive) 2.5.dp else 1.dp,
                        color = if (isVerActive) LiveEmerald else BorderSubtle,
                    ),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.HighQuality, contentDescription = null, tint = RoyalGold)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = LocalMetadataTranslator.translateLabel(ver.categoryName, strings.isArabic),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            Text(
                                text = "${ver.qualityBadge} • ${LocalMetadataTranslator.translateLabel(ver.audioLabel, strings.isArabic)} • ${ver.containerFormat}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        if (ver.streamUrl.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    onDownload(ver.mediaId, ver.title, item.posterUrl, ver.streamUrl, ver.qualityBadge)
                                }
                            ) {
                                Icon(Icons.Default.Download, contentDescription = strings.downloadOffline, tint = LiveEmerald)
                            }
                            Surface(
                                color = PlexoCrimson,
                                shape = CircleShape,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = strings.watchNow, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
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
                        AssistChip(
                            onClick = { onSelectPerson(item.director, true) },
                            label = { Text("${strings.directorLabel}: ${item.director}") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(16.dp)) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MidnightSurface,
                                labelColor = RoyalGold,
                            ),
                            modifier = Modifier.testTag("director_chip_${item.director}"),
                        )
                    }
                    item.cast.forEach { actor ->
                        AssistChip(
                            onClick = { onSelectPerson(actor, false) },
                            label = { Text(actor) },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = PlexoCrimson, modifier = Modifier.size(16.dp)) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = ElevatedSlate,
                                labelColor = TextPrimary,
                            ),
                            modifier = Modifier.testTag("actor_chip_$actor"),
                        )
                    }
                }
            }
        }

        // Episodes (for Series)
        if (item.type == MediaType.SERIES && episodes.isNotEmpty()) {
            item(key = "episodes_header") {
                Spacer(modifier = Modifier.height(14.dp))
                SectionHeader(title = strings.episodesTitle)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    itemsIndexed(seasons, key = { idx, s -> "season_${s}_$idx" }) { _, s ->
                        FilterChip(
                            selected = selectedSeason == s,
                            onClick = { selectedSeason = s },
                            label = { Text("${strings.seasonLabel} $s", fontWeight = if (selectedSeason == s) FontWeight.Bold else FontWeight.Medium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LiveEmerald,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = ElevatedSlate,
                                labelColor = TextSecondary,
                            ),
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = LiveEmerald),
                        )
                    }
                }
            }
            itemsIndexed(seasonEpisodes, key = { idx, ep -> "ep_${ep.id}_$idx" }) { idx, ep ->
                val nextEp = seasonEpisodes.getOrNull(idx + 1)
                var isEpFocused by remember { mutableStateOf(false) }
                val isEpHighlighted = isEpFocused || selectedEpisodeId == ep.id
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                        .onFocusChanged { focusState ->
                            val focused = focusState.isFocused || focusState.hasFocus
                            isEpFocused = focused
                            if (focused) selectedEpisodeId = ep.id
                        }
                        .tvFocusHighlight(RoundedCornerShape(14.dp), borderColor = LiveEmerald)
                        .clickable {
                            selectedEpisodeId = ep.id
                            onPlayEpisode(item, ep, nextEp)
                        }
                        .testTag("episode_card_${ep.id}"),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isEpHighlighted) LiveEmerald.copy(alpha = 0.20f) else ElevatedSlate,
                    ),
                    border = BorderStroke(
                        width = if (isEpHighlighted) 2.5.dp else 1.dp,
                        color = if (isEpHighlighted) LiveEmerald else BorderSubtle,
                    ),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = ep.stillUrl.ifBlank { item.posterUrl },
                            contentDescription = ep.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(108.dp)
                                .height(64.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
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
                        IconButton(
                            onClick = {
                                onDownload(ep.id, "${item.title} - ${ep.title}", ep.stillUrl.ifBlank { item.posterUrl }, ep.streamUrl, ep.qualityLabel)
                            },
                            modifier = Modifier.tvFocusHighlight(CircleShape, borderColor = LiveEmerald),
                        ) {
                            Icon(Icons.Default.Download, contentDescription = strings.downloadOffline, tint = LiveEmerald)
                        }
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
                        MediaPosterCard(
                            item = sim,
                            isFavorite = sim.id in favoriteIds,
                            onClick = { onSelectSimilar(sim.id) },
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
}
