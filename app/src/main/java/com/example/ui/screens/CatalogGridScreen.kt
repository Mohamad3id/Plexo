package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FiberNew
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ProfileCategoryConfigEntity
import com.example.localization.PlexoStrings
import com.example.model.CatalogQuickFilter
import com.example.model.CatalogSortMode
import com.example.model.CategoryOrderHelper
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlexoCrimson
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VibrantViolet

@Composable
fun CatalogGridScreen(
    mediaType: MediaType,
    strings: PlexoStrings,
    catalog: List<MediaItem>,
    categoryConfigs: List<ProfileCategoryConfigEntity>,
    favoriteIds: Set<String>,
    isKidsMode: Boolean = false,
    lockedCategories: Set<String> = emptySet(),
    unlockedCategories: Set<String> = emptySet(),
    onRequestUnlockCategory: (String) -> Unit = {},
    onSelectMedia: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    val isMovies = mediaType == MediaType.MOVIE
    val orderedItems = remember(catalog, mediaType, lockedCategories, unlockedCategories) {
        catalog.filter {
            it.type == mediaType && (it.categoryName.trim() !in lockedCategories || it.categoryName.trim() in unlockedCategories)
        }
    }
    val allCatalogOfType = remember(catalog, mediaType) { catalog.filter { it.type == mediaType } }
    val categories = remember(allCatalogOfType, categoryConfigs, mediaType, strings.allLabel) {
        val visibleCats = CategoryOrderHelper.orderedVisibleCategories(allCatalogOfType, categoryConfigs, mediaType)
        listOf(strings.allLabel) + visibleCats
    }
    var selectedCategory by remember(mediaType, categories) {
        mutableStateOf(
            if (categories.contains(strings.allLabel)) strings.allLabel else categories.firstOrNull() ?: strings.allLabel
        )
    }
    var sortMode by remember(mediaType) { mutableStateOf(CatalogSortMode.SERVER_ORDER) }
    var quickFilter by remember(mediaType) { mutableStateOf(CatalogQuickFilter.ALL) }
    var yearFilter by remember(mediaType) { mutableStateOf("ALL") }
    var minRating by remember(mediaType) { mutableDoubleStateOf(0.0) }
    var showAdvancedFilters by remember(mediaType) { mutableStateOf(false) }

    val sectionFavorites = remember(orderedItems, favoriteIds) {
        orderedItems.filter { it.id in favoriteIds }
    }
    val latestAddedStrip = remember(orderedItems) {
        orderedItems
            .sortedByDescending { it.addedTimestamp }
            .distinctBy { it.groupKey }
            .take(15)
    }

    val filtered = remember(
        orderedItems,
        sortMode,
        quickFilter,
        favoriteIds,
        selectedCategory,
        strings.allLabel,
        yearFilter,
        minRating,
    ) {
        CategoryOrderHelper.applyCatalogSortAndFilter(
            items = orderedItems,
            sortMode = sortMode,
            quickFilter = quickFilter,
            favoriteIds = favoriteIds,
            selectedCategory = selectedCategory,
            allLabel = strings.allLabel,
            yearFilter = yearFilter,
            minRating = minRating,
        )
    }

    val accentColor = if (isMovies) PlexoCrimson else VibrantViolet
    val secondaryAccent = if (isMovies) RoyalGold else ElectricSky
    val sectionFavTitle = if (isMovies) strings.movieFavoritesTitle else strings.seriesFavoritesTitle
    val sectionLatestTitle = if (isMovies) strings.latestMoviesTitle else strings.latestSeriesTitle

    val sortLabel = when (sortMode) {
        CatalogSortMode.SERVER_ORDER -> strings.sortModeServer
        CatalogSortMode.LATEST_ADDED -> strings.sortModeLatest
        CatalogSortMode.ALPHABETICAL -> strings.sortModeAlpha
        CatalogSortMode.TOP_RATED -> strings.sortModeRating
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 148.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag(if (isMovies) "movies_grid" else "series_grid"),
    ) {
        // Section Header Banner
        item(span = { GridItemSpan(maxLineSpan) }, key = "catalog_header_card") {
            Column {
                if (isKidsMode) {
                    Surface(
                        color = LiveEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.ChildCare, contentDescription = null, tint = LiveEmerald)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${strings.kidsModeBannerTitle} • ${strings.kidsModeBannerSubtitle}",
                                style = MaterialTheme.typography.labelMedium,
                                color = LiveEmerald,
                            )
                        }
                    }
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        accentColor.copy(alpha = 0.18f),
                                        secondaryAccent.copy(alpha = 0.08f),
                                        Color.Transparent,
                                    )
                                )
                            )
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Surface(
                                color = accentColor.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(42.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isMovies) Icons.Default.Movie else Icons.Default.Tv,
                                        contentDescription = null,
                                        tint = accentColor,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (isMovies) strings.navMovies else strings.navSeries,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = sortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = secondaryAccent,
                                )
                            }
                        }
                        Surface(
                            color = ElevatedSlate,
                            border = BorderStroke(1.dp, BorderSubtle),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = "${filtered.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = RoyalGold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        // Quick Filter + Sort Controls
        item(span = { GridItemSpan(maxLineSpan) }, key = "catalog_filters") {
            Column {
                // Quick Mode Chips: All | Section Favorites | Latest Added | Filter toggle
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    item {
                        FilterChip(
                            selected = quickFilter == CatalogQuickFilter.ALL,
                            onClick = { quickFilter = CatalogQuickFilter.ALL },
                            label = { Text(strings.allLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor,
                                selectedLabelColor = Color.White,
                                containerColor = ElevatedSlate,
                                labelColor = TextSecondary,
                            ),
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                        )
                    }
                    item {
                        FilterChip(
                            selected = quickFilter == CatalogQuickFilter.FAVORITES,
                            onClick = { quickFilter = CatalogQuickFilter.FAVORITES },
                            label = { Text("$sectionFavTitle (${sectionFavorites.size})") },
                            leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PlexoCrimson,
                                selectedLabelColor = Color.White,
                                containerColor = ElevatedSlate,
                                labelColor = TextSecondary,
                            ),
                            modifier = Modifier
                                .tvFocusHighlight(RoundedCornerShape(10.dp))
                                .testTag("section_favorites_chip"),
                        )
                    }
                    item {
                        FilterChip(
                            selected = quickFilter == CatalogQuickFilter.LATEST,
                            onClick = { quickFilter = CatalogQuickFilter.LATEST },
                            label = { Text(strings.latestAdded) },
                            leadingIcon = { Icon(Icons.Default.FiberNew, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGold,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = ElevatedSlate,
                                labelColor = TextSecondary,
                            ),
                            modifier = Modifier
                                .tvFocusHighlight(RoundedCornerShape(10.dp))
                                .testTag("section_latest_chip"),
                        )
                    }
                    item {
                        FilterChip(
                            selected = showAdvancedFilters || yearFilter != "ALL" || minRating > 0.0,
                            onClick = { showAdvancedFilters = !showAdvancedFilters },
                            label = { Text(if (strings.isArabic) "فلترة" else "Filter") },
                            leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricSky.copy(alpha = 0.25f),
                                selectedLabelColor = ElectricSky,
                                containerColor = ElevatedSlate,
                                labelColor = TextSecondary,
                            ),
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                        )
                    }
                }

                // Sorting Modes Row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    val sortChoices = listOf(
                        CatalogSortMode.SERVER_ORDER to strings.sortModeServer,
                        CatalogSortMode.LATEST_ADDED to strings.sortModeLatest,
                        CatalogSortMode.ALPHABETICAL to strings.sortModeAlpha,
                        CatalogSortMode.TOP_RATED to strings.sortModeRating,
                    )
                    items(sortChoices) { (mode, label) ->
                        FilterChip(
                            selected = sortMode == mode,
                            onClick = { sortMode = mode },
                            label = { Text(label) },
                            leadingIcon = { Icon(Icons.Default.Sort, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGold.copy(alpha = 0.24f),
                                selectedLabelColor = RoyalGold,
                                containerColor = MidnightSurface,
                                labelColor = TextSecondary,
                            ),
                            modifier = Modifier
                                .tvFocusHighlight(RoundedCornerShape(10.dp))
                                .testTag("sort_mode_${mode.name}"),
                        )
                    }
                }

                // Expandable Year + Rating Filters
                if (showAdvancedFilters) {
                    val yearChoices = listOf(
                        "ALL" to strings.allLabel,
                        "2024+" to "2024+",
                        "2020-2023" to "2020–2023",
                        "CLASSIC" to (if (strings.isArabic) "قبل 2020" else "Classic"),
                    )
                    val ratingChoices = listOf(
                        0.0 to strings.allLabel,
                        7.0 to "7.0+ ★",
                        8.0 to "8.0+ ★",
                        9.0 to "9.0+ ★",
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        items(yearChoices) { (key, label) ->
                            FilterChip(
                                selected = yearFilter == key,
                                onClick = { yearFilter = key },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accentColor,
                                    selectedLabelColor = Color.White,
                                    containerColor = MidnightSurface,
                                    labelColor = TextSecondary,
                                ),
                                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                            )
                        }
                        items(ratingChoices) { (score, label) ->
                            FilterChip(
                                selected = minRating == score,
                                onClick = { minRating = score },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGold,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = MidnightSurface,
                                    labelColor = TextSecondary,
                                ),
                                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                            )
                        }
                    }
                }

                // Server Categories Strip
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    items(categories) { category ->
                        val isCatLocked = category != strings.allLabel &&
                            category in lockedCategories &&
                            category !in unlockedCategories
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = {
                                if (isCatLocked) onRequestUnlockCategory(category)
                                else selectedCategory = category
                            },
                            label = { Text(category) },
                            leadingIcon = if (isCatLocked) {
                                { Icon(Icons.Default.Lock, contentDescription = strings.lockedBadge, modifier = Modifier.size(15.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor,
                                selectedLabelColor = Color.White,
                                containerColor = ElevatedSlate,
                                labelColor = if (isCatLocked) RoyalGold else TextSecondary,
                            ),
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                        )
                    }
                }
            }
        }

        // Inline Section Favorites Strip
        if (sectionFavorites.isNotEmpty() && quickFilter == CatalogQuickFilter.ALL && selectedCategory == strings.allLabel) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "inline_section_favorites") {
                Column {
                    SectionHeader(
                        title = "$sectionFavTitle (${sectionFavorites.size})",
                        actionLabel = strings.allLabel,
                        onAction = { quickFilter = CatalogQuickFilter.FAVORITES },
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        items(sectionFavorites.take(12), key = { "sec_fav_${it.id}" }) { fav ->
                            MediaPosterCard(
                                item = fav,
                                isFavorite = true,
                                onClick = { onSelectMedia(fav.id) },
                                onToggleFavorite = { onToggleFavorite(fav.id) },
                            )
                        }
                    }
                }
            }
        }

        // Inline Latest Added Strip inside Movies or Series
        if (latestAddedStrip.isNotEmpty() && quickFilter == CatalogQuickFilter.ALL && selectedCategory == strings.allLabel) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "inline_section_latest") {
                Column {
                    SectionHeader(
                        title = sectionLatestTitle,
                        actionLabel = strings.sortModeLatest,
                        onAction = { sortMode = CatalogSortMode.LATEST_ADDED },
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        items(latestAddedStrip, key = { "sec_latest_${it.id}" }) { latest ->
                            MediaPosterCard(
                                item = latest,
                                isFavorite = latest.id in favoriteIds,
                                onClick = { onSelectMedia(latest.id) },
                                onToggleFavorite = { onToggleFavorite(latest.id) },
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "empty_grid_state") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (quickFilter == CatalogQuickFilter.FAVORITES) {
                            if (strings.isArabic) "لا توجد عناصر مضافة إلى $sectionFavTitle بعد"
                            else "No saved favorites in this section yet."
                        } else {
                            if (strings.isArabic) "لا توجد عناصر مطابقة للفلتر حالياً"
                            else "No items match your active filters."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                Box(modifier = Modifier.padding(horizontal = 6.dp)) {
                    MediaPosterCard(
                        item = item,
                        isFavorite = item.id in favoriteIds,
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
