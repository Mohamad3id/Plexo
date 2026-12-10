package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.localization.PlexoStrings
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.ui.components.MediaPosterCard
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
import com.example.ui.theme.VibrantViolet

private enum class FavoriteFilter {
    ALL, LIVE, MOVIE, SERIES
}

@Composable
fun FavoritesScreen(
    strings: PlexoStrings,
    catalog: List<MediaItem>,
    favoriteIds: Set<String>,
    watchedIds: Set<String> = emptySet(),
    onSelectMedia: (String) -> Unit,
    onPlayLiveChannel: (MediaItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    val favoriteItems = remember(catalog, favoriteIds) {
        catalog.filter { it.id in favoriteIds }
    }
    var selectedFilter by remember { mutableStateOf(FavoriteFilter.ALL) }

    val liveFavs = remember(favoriteItems) { favoriteItems.filter { it.type == MediaType.LIVE } }
    val movieFavs = remember(favoriteItems) { favoriteItems.filter { it.type == MediaType.MOVIE } }
    val seriesFavs = remember(favoriteItems) { favoriteItems.filter { it.type == MediaType.SERIES } }

    val visibleItems = remember(favoriteItems, liveFavs, movieFavs, seriesFavs, selectedFilter) {
        when (selectedFilter) {
            FavoriteFilter.ALL -> favoriteItems
            FavoriteFilter.LIVE -> liveFavs
            FavoriteFilter.MOVIE -> movieFavs
            FavoriteFilter.SERIES -> seriesFavs
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
    ) {
        // Header Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MidnightSurface),
            border = BorderStroke(1.dp, PlexoCrimson.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(18.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                PlexoCrimson.copy(alpha = 0.2f),
                                RoyalGold.copy(alpha = 0.08f),
                                Color.Transparent,
                            )
                        )
                    )
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = PlexoCrimson.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(42.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Favorite, contentDescription = null, tint = PlexoCrimson)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = strings.favoritesTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (strings.isArabic) {
                                "${liveFavs.size} قناة • ${movieFavs.size} فيلم • ${seriesFavs.size} مسلسل"
                            } else {
                                "${liveFavs.size} Channels • ${movieFavs.size} Movies • ${seriesFavs.size} Series"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalGold,
                        )
                    }
                }
                Surface(
                    color = ElevatedSlate,
                    border = BorderStroke(1.dp, BorderSubtle),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = "${favoriteItems.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

        // Filter Chips (All / Channels / Movies / Series)
        val favFilters = listOf(
            Triple(FavoriteFilter.ALL, "${strings.allLabel} (${favoriteItems.size})", PlexoCrimson),
            Triple(FavoriteFilter.LIVE, "${strings.navLive} (${liveFavs.size})", LiveEmerald),
            Triple(FavoriteFilter.MOVIE, "${strings.navMovies} (${movieFavs.size})", PlexoCrimson),
            Triple(FavoriteFilter.SERIES, "${strings.navSeries} (${seriesFavs.size})", VibrantViolet),
        )
        val emeraldColor = LiveEmerald
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        ) {
            items(favFilters) { (filter, label, accent) ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent,
                        selectedLabelColor = if (accent == emeraldColor) ObsidianBlack else Color.White,
                        containerColor = ElevatedSlate,
                        labelColor = TextSecondary,
                    ),
                    modifier = Modifier
                        .tvFocusHighlight(MaterialTheme.shapes.small)
                        .testTag("fav_filter_${filter.name}"),
                )
            }
        }

        if (visibleItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = PlexoCrimson.copy(alpha = 0.45f),
                        modifier = Modifier.size(56.dp),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = strings.favoritesEmpty,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                    )
                }
            }
        } else if (selectedFilter == FavoriteFilter.LIVE) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.testTag("favorites_live_list"),
            ) {
                itemsIndexed(liveFavs, key = { idx, it -> "fav_live_only_${it.id}_$idx" }) { _, ch ->
                    FavoriteLiveRow(
                        channel = ch,
                        onPlay = { onPlayLiveChannel(ch) },
                        onToggleFavorite = { onToggleFavorite(ch.id) },
                    )
                }
            }
        } else if (selectedFilter == FavoriteFilter.ALL && liveFavs.isNotEmpty() && (movieFavs.isNotEmpty() || seriesFavs.isNotEmpty())) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.testTag("favorites_all_list"),
            ) {
                item(key = "fav_live_header") {
                    Text(
                        text = "${strings.navLive} (${liveFavs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = LiveEmerald,
                        fontWeight = FontWeight.Bold,
                    )
                }
                itemsIndexed(liveFavs, key = { idx, it -> "fav_all_live_${it.id}_$idx" }) { _, ch ->
                    FavoriteLiveRow(
                        channel = ch,
                        onPlay = { onPlayLiveChannel(ch) },
                        onToggleFavorite = { onToggleFavorite(ch.id) },
                    )
                }
                if (movieFavs.isNotEmpty()) {
                    item(key = "fav_movies_header") {
                        Text(
                            text = "${strings.navMovies} (${movieFavs.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = PlexoCrimson,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    item(key = "fav_movies_row") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            itemsIndexed(movieFavs, key = { idx, it -> "fav_mov_${it.id}_$idx" }) { _, item ->
                                MediaPosterCard(
                                    item = item,
                                    isFavorite = true,
                                    isWatched = item.id in watchedIds,
                                    onClick = { onSelectMedia(item.id) },
                                    onToggleFavorite = { onToggleFavorite(item.id) },
                                )
                            }
                        }
                    }
                }
                if (seriesFavs.isNotEmpty()) {
                    item(key = "fav_series_header") {
                        Text(
                            text = "${strings.navSeries} (${seriesFavs.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = VibrantViolet,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    item(key = "fav_series_row") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            itemsIndexed(seriesFavs, key = { idx, it -> "fav_ser_${it.id}_$idx" }) { _, item ->
                                MediaPosterCard(
                                    item = item,
                                    isFavorite = true,
                                    isWatched = item.id in watchedIds,
                                    onClick = { onSelectMedia(item.id) },
                                    onToggleFavorite = { onToggleFavorite(item.id) },
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 148.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("favorites_grid"),
            ) {
                gridItemsIndexed(visibleItems, key = { idx, it -> "fav_grid_${it.id}_$idx" }) { _, item ->
                    if (item.type == MediaType.LIVE) {
                        MediaPosterCard(
                            item = item,
                            isFavorite = true,
                            isWatched = item.id in watchedIds,
                            onClick = { onPlayLiveChannel(item) },
                            onToggleFavorite = { onToggleFavorite(item.id) },
                            cardWidth = null,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        MediaPosterCard(
                            item = item,
                            isFavorite = true,
                            isWatched = item.id in watchedIds,
                            onClick = { onSelectMedia(item.id) },
                            onToggleFavorite = { onToggleFavorite(item.id) },
                            cardWidth = null,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteLiveRow(
    channel: MediaItem,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusHighlight(RoundedCornerShape(16.dp))
            .clickable(onClick = onPlay)
            .testTag("fav_live_card_${channel.id}"),
        colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
        border = BorderStroke(1.dp, BorderSubtle),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianBlack),
                contentAlignment = Alignment.Center,
            ) {
                if (channel.posterUrl.isNotBlank()) {
                    AsyncImage(
                        model = channel.posterUrl,
                        contentDescription = channel.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(Icons.Default.LiveTv, contentDescription = null, tint = PlexoCrimson)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${channel.categoryName} • ${channel.qualityLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.tvFocusHighlight(CircleShape),
            ) {
                Icon(Icons.Default.Favorite, contentDescription = "Remove Favorite", tint = PlexoCrimson)
            }
            Surface(
                color = PlexoCrimson,
                shape = CircleShape,
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = Color.White)
                }
            }
        }
    }
}
