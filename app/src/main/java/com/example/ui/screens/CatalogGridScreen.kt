package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ProfileCategoryConfigEntity
import com.example.data.translation.LocalMetadataTranslator
import com.example.localization.PlexoStrings
import com.example.model.CatalogQuickFilter
import com.example.model.CatalogSortMode
import com.example.model.CategoryOrderHelper
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.OriginRegion
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.UnifiedFilterModal
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlexoCrimson
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VibrantViolet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun CatalogGridScreen(
    mediaType: MediaType,
    strings: PlexoStrings,
    catalog: List<MediaItem>,
    categoryConfigs: List<ProfileCategoryConfigEntity>,
    favoriteIds: Set<String>,
    watchedIds: Set<String> = emptySet(),
    isKidsMode: Boolean = false,
    lockedCategories: Set<String> = emptySet(),
    unlockedCategories: Set<String> = emptySet(),
    initialCategory: String? = null,
    gridState: LazyGridState = rememberLazyGridState(),
    lastFocusedItemKey: String? = null,
    onRememberFocusedItem: (String) -> Unit = {},
    onCategoryChanged: (String) -> Unit = {},
    onBack: () -> Unit = {},
    onOpenSmartSearch: (MediaType) -> Unit = {},
    onRequestUnlockCategory: (String) -> Unit = {},
    onSelectMedia: (String) -> Unit,
    onPlayNow: (MediaItem) -> Unit = {},
    onWatchTrailer: (MediaItem) -> Unit = {},
    onEnrichFocusedMovie: (MediaItem) -> Unit = {},
    onToggleFavorite: (String) -> Unit,
) {
    val isMovies = mediaType == MediaType.MOVIE
    val isSeries = mediaType == MediaType.SERIES
    var showSideCategories by remember(mediaType) { mutableStateOf(true) }

    val preparedData by produceState(
        initialValue = Triple(
            emptyList<MediaItem>(),
            emptyMap<String, Int>(),
            listOf(strings.allLabel),
        ),
        catalog,
        mediaType,
        lockedCategories,
        unlockedCategories,
        categoryConfigs,
        strings.allLabel,
    ) {
        value = withContext(Dispatchers.Default) {
            val ofType = catalog.filter { it.type == mediaType }
            val unlocked = if (lockedCategories.isEmpty()) {
                ofType
            } else {
                ofType.filter {
                    val cat = it.categoryName.trim()
                    cat !in lockedCategories || cat in unlockedCategories
                }
            }
            val counts = ofType.groupingBy { it.categoryName.trim() }.eachCount()
            val visibleCats = CategoryOrderHelper.orderedVisibleCategories(ofType, categoryConfigs, mediaType)
            Triple(unlocked, counts, listOf(strings.allLabel) + visibleCats)
        }
    }
    val orderedItems = preparedData.first
    val categoryCounts = preparedData.second
    val categories = preparedData.third
    var selectedCategory by remember(mediaType, strings.allLabel) {
        val validInitial = initialCategory?.takeIf { it.isNotBlank() && it in categories }
        mutableStateOf(validInitial ?: strings.allLabel)
    }
    var sortMode by remember(mediaType) { mutableStateOf(CatalogSortMode.SERVER_ORDER) }
    var quickFilter by remember(mediaType) { mutableStateOf(CatalogQuickFilter.ALL) }
    var originFilter by remember(mediaType) { mutableStateOf(OriginRegion.ALL) }
    var genreFilter by remember(mediaType) { mutableStateOf("ALL") }
    var yearFilter by remember(mediaType) { mutableStateOf("ALL") }
    var minRating by remember(mediaType) { mutableDoubleStateOf(0.0) }
    var showUnifiedFilterModal by remember(mediaType) { mutableStateOf(false) }
    var focusedPromoMovieId by remember(mediaType) { mutableStateOf<String?>(null) }

    val effectiveRestoreKey = remember(mediaType, lastFocusedItemKey, strings.isArabic, selectedCategory, showSideCategories) {
        lastFocusedItemKey ?: when {
            strings.isArabic && showSideCategories -> "cat_${selectedCategory}"
            strings.isArabic -> "top_back"
            else -> null
        }
    }
    val restoreFocusRequester = remember(mediaType, effectiveRestoreKey) { FocusRequester() }
    LaunchedEffect(mediaType, effectiveRestoreKey, orderedItems.size) {
        if (effectiveRestoreKey != null) {
            kotlinx.coroutines.delay(90L)
            runCatching { restoreFocusRequester.requestFocus() }
        }
    }

    val focusedPromoMovie = remember(isMovies, catalog, focusedPromoMovieId) {
        if (!isMovies) null
        else focusedPromoMovieId?.let { id -> catalog.firstOrNull { it.id == id && it.type == MediaType.MOVIE } }
    }

    LaunchedEffect(focusedPromoMovie?.id) {
        val m = focusedPromoMovie ?: return@LaunchedEffect
        kotlinx.coroutines.delay(250L)
        onEnrichFocusedMovie(m)
    }

    val sectionFavorites by produceState(
        initialValue = emptyList<MediaItem>(),
        orderedItems,
        favoriteIds,
    ) {
        value = withContext(Dispatchers.Default) {
            if (favoriteIds.isEmpty()) emptyList() else orderedItems.filter { it.id in favoriteIds }
        }
    }
    val latestAddedStrip by produceState(
        initialValue = emptyList<MediaItem>(),
        orderedItems,
        selectedCategory,
        strings.allLabel,
    ) {
        value = withContext(Dispatchers.Default) {
            CategoryOrderHelper.latestAddedInCategory(
                items = orderedItems,
                selectedCategory = selectedCategory,
                allLabel = strings.allLabel,
                limit = 15,
            )
        }
    }

    val filtered by produceState(
        initialValue = orderedItems,
        orderedItems,
        sortMode,
        quickFilter,
        favoriteIds,
        selectedCategory,
        strings.allLabel,
        originFilter,
        genreFilter,
        yearFilter,
        minRating,
    ) {
        value = withContext(Dispatchers.Default) {
            CategoryOrderHelper.applyCatalogSortAndFilter(
                items = orderedItems,
                sortMode = sortMode,
                quickFilter = quickFilter,
                favoriteIds = favoriteIds,
                selectedCategory = selectedCategory,
                allLabel = strings.allLabel,
                yearFilter = yearFilter,
                minRating = minRating,
                originFilter = originFilter,
                genreFilter = genreFilter,
            )
        }
    }

    val activeFilterCount = remember(quickFilter, originFilter, genreFilter, yearFilter, minRating, sortMode) {
        var count = 0
        if (quickFilter != CatalogQuickFilter.ALL) count++
        if (originFilter != OriginRegion.ALL) count++
        if (genreFilter != "ALL") count++
        if (yearFilter != "ALL") count++
        if (minRating > 0.0) count++
        if (sortMode != CatalogSortMode.SERVER_ORDER) count++
        count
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
    ) {
        if (isKidsMode) {
            Surface(
                color = LiveEmerald.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.55f)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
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

        // Streamlined Full-Screen Header Bar with Compact Small Search Icon Only
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MidnightSurface,
                            accentColor.copy(alpha = 0.20f),
                            MidnightSurface,
                        )
                    )
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = {
                        onRememberFocusedItem("top_back")
                        onBack()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .let { if (effectiveRestoreKey == "top_back") it.focusRequester(restoreFocusRequester) else it }
                        .onFocusChanged { if (it.isFocused || it.hasFocus) onRememberFocusedItem("top_back") }
                        .tvFocusHighlight(CircleShape, borderColor = LiveEmerald)
                        .testTag("catalog_back_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(ElevatedSlate),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backLabel,
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = if (isMovies) Icons.Default.Movie else Icons.Default.Tv,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = if (isMovies) strings.navMovies else strings.navSeries,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Text(
                        text = "$sortLabel • ${filtered.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryAccent,
                        maxLines = 1,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val activeCatDisplay = if (selectedCategory == strings.allLabel) {
                    strings.allBouquetsToggleLabel
                } else {
                    LocalMetadataTranslator.translateLabel(selectedCategory, strings.isArabic)
                }
                Button(
                    onClick = {
                        onRememberFocusedItem("top_bouquets")
                        showSideCategories = !showSideCategories
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (showSideCategories || selectedCategory != strings.allLabel) accentColor.copy(alpha = 0.85f) else ElevatedSlate,
                        contentColor = Color.White,
                    ),
                    border = BorderStroke(1.dp, if (showSideCategories || selectedCategory != strings.allLabel) RoyalGold else BorderSubtle),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .let { if (effectiveRestoreKey == "top_bouquets") it.focusRequester(restoreFocusRequester) else it }
                        .onFocusChanged { if (it.isFocused || it.hasFocus) onRememberFocusedItem("top_bouquets") }
                        .tvFocusHighlight(MaterialTheme.shapes.medium)
                        .testTag(if (isSeries) "series_bouquets_toggle_button" else "movies_bouquets_toggle_button"),
                ) {
                    Icon(Icons.Default.List, contentDescription = strings.allBouquetsToggleLabel, tint = RoyalGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = activeCatDisplay,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Compact small circular Search icon only (reclaiming full-screen space)
                IconButton(
                    onClick = {
                        onRememberFocusedItem("top_search")
                        onOpenSmartSearch(mediaType)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .let { if (effectiveRestoreKey == "top_search") it.focusRequester(restoreFocusRequester) else it }
                        .onFocusChanged { if (it.isFocused || it.hasFocus) onRememberFocusedItem("top_search") }
                        .tvFocusHighlight(CircleShape, borderColor = LiveEmerald)
                        .testTag(if (isMovies) "movies_smart_search_button" else "series_smart_search_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(ElevatedSlate)
                            .border(1.dp, ElectricSky.copy(alpha = 0.72f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = strings.smartSearchActionLabel,
                            tint = ElectricSky,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                // SINGLE UNIFIED FILTER & SORT BUTTON
                Button(
                    onClick = {
                        onRememberFocusedItem("top_filter")
                        showUnifiedFilterModal = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (activeFilterCount > 0) PlexoCrimson else ElevatedSlate,
                        contentColor = Color.White,
                    ),
                    border = BorderStroke(1.dp, if (activeFilterCount > 0) RoyalGold else BorderSubtle),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .let { if (effectiveRestoreKey == "top_filter") it.focusRequester(restoreFocusRequester) else it }
                        .onFocusChanged { if (it.isFocused || it.hasFocus) onRememberFocusedItem("top_filter") }
                        .tvFocusHighlight(MaterialTheme.shapes.medium)
                        .testTag("catalog_unified_filter_button"),
                ) {
                    Icon(Icons.Default.FilterList, contentDescription = strings.filterButtonLabel, tint = RoyalGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (activeFilterCount > 0) "${strings.filterButtonLabel} ($activeFilterCount)" else strings.filterButtonLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.65f))

        // Movies keep persistent side vertical bouquets; Series uses 100% full-screen grid + toggleable vertical drawer
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val isWide = maxWidth >= 600.dp
            val sideCategoryWidth = if (isWide) 210.dp else 132.dp

            val categoryDrawerContent: @Composable (Modifier) -> Unit = { panelModifier ->
                Column(
                    modifier = panelModifier
                        .fillMaxHeight()
                        .background(MidnightSurface.copy(alpha = 0.96f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.List, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "${strings.bouquetsTitle} (${categories.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = RoyalGold,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = { showSideCategories = false },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .tvFocusHighlight(CircleShape),
                        ) {
                            Icon(Icons.Default.Close, contentDescription = strings.cancelLabel, tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                    HorizontalDivider(color = BorderSubtle)

                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("catalog_side_categories"),
                    ) {
                        itemsIndexed(categories, key = { idx, cat -> "cat_${cat}_$idx" }) { _, category ->
                            val isAll = category == strings.allLabel
                            val isCatLocked = !isAll &&
                                category in lockedCategories &&
                                category !in unlockedCategories
                            val selected = selectedCategory == category
                            val count = if (isAll) orderedItems.size else (categoryCounts[category.trim()] ?: 0)
                            val displayCat = remember(category, strings.isArabic) {
                                if (isAll) category
                                else LocalMetadataTranslator.translateLabel(category, strings.isArabic)
                            }

                            val catFocusKey = "cat_${category}"
                            Surface(
                                onClick = {
                                    onRememberFocusedItem(catFocusKey)
                                    if (isCatLocked) {
                                        onRequestUnlockCategory(category)
                                    } else {
                                        selectedCategory = category
                                        onCategoryChanged(category)
                                    }
                                },
                                color = if (selected) accentColor else ElevatedSlate,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = when {
                                        isCatLocked -> ErrorRose.copy(alpha = 0.65f)
                                        selected -> RoyalGold
                                        else -> BorderSubtle.copy(alpha = 0.6f)
                                    },
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .let { if (effectiveRestoreKey == catFocusKey) it.focusRequester(restoreFocusRequester) else it }
                                    .onFocusChanged { if (it.isFocused || it.hasFocus) onRememberFocusedItem(catFocusKey) }
                                    .tvFocusHighlight(MaterialTheme.shapes.medium),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isCatLocked) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = strings.lockedBadge,
                                                tint = RoyalGold,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = displayCat,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) Color.White else TextPrimary,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = if (isCatLocked) "$count • ${strings.lockedBadge}" else "$count",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isCatLocked) ErrorRose else if (selected) RoyalGold else TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxSize()) {
                if (showSideCategories) {
                    categoryDrawerContent(Modifier.width(sideCategoryWidth))
                    VerticalDivider(color = BorderSubtle, thickness = 1.dp)
                }

                // End Pane / Full-Screen Movies & Series Grid
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = if (isWide) 152.dp else 116.dp),
                    contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag(if (isMovies) "movies_grid" else "series_grid"),
                ) {
                    if (focusedPromoMovie != null) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "catalog_movie_promo_spotlight") {
                            MoviePromoSpotlightBanner(
                                strings = strings,
                                movie = focusedPromoMovie,
                                isFavorite = focusedPromoMovie.id in favoriteIds,
                                onWatchNow = { onPlayNow(focusedPromoMovie) },
                                onWatchTrailer = { onWatchTrailer(focusedPromoMovie) },
                                onMoreInfo = { onSelectMedia(focusedPromoMovie.id) },
                                onToggleFavorite = { onToggleFavorite(focusedPromoMovie.id) },
                                onDismiss = { focusedPromoMovieId = null },
                            )
                        }
                    }

                    if (sectionFavorites.isNotEmpty() && activeFilterCount == 0 && selectedCategory == strings.allLabel) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "inline_section_favorites") {
                            Column {
                                SectionHeader(
                                    title = "$sectionFavTitle (${sectionFavorites.size})",
                                    actionLabel = strings.allLabel,
                                    onAction = { quickFilter = CatalogQuickFilter.FAVORITES },
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                ) {
                                    itemsIndexed(sectionFavorites.take(12), key = { idx, fav -> "sec_fav_${fav.id}_$idx" }) { _, fav ->
                                        val favKey = "fav_${fav.id}"
                                        MediaPosterCard(
                                            item = fav,
                                            isFavorite = true,
                                            isWatched = fav.id in watchedIds,
                                            focusRequester = if (effectiveRestoreKey == favKey) restoreFocusRequester else null,
                                            onClick = {
                                                onRememberFocusedItem(favKey)
                                                onSelectMedia(fav.id)
                                            },
                                            onToggleFavorite = { onToggleFavorite(fav.id) },
                                            onFocused = {
                                                onRememberFocusedItem(favKey)
                                                if (isMovies) focusedPromoMovieId = fav.id
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (latestAddedStrip.isNotEmpty() && activeFilterCount == 0) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "inline_section_latest") {
                            val displayCatHeader = remember(selectedCategory, strings.isArabic) {
                                if (selectedCategory == strings.allLabel) sectionLatestTitle
                                else "${strings.latestInCategoryLabel}: ${LocalMetadataTranslator.translateLabel(selectedCategory, strings.isArabic)}"
                            }
                            Column {
                                SectionHeader(
                                    title = displayCatHeader,
                                    actionLabel = strings.sortModeLatest,
                                    onAction = { sortMode = CatalogSortMode.LATEST_ADDED },
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                ) {
                                    itemsIndexed(latestAddedStrip, key = { idx, latest -> "sec_latest_${latest.id}_$idx" }) { _, latest ->
                                        val latestKey = "latest_${latest.id}"
                                        MediaPosterCard(
                                            item = latest,
                                            isFavorite = latest.id in favoriteIds,
                                            isWatched = latest.id in watchedIds,
                                            focusRequester = if (effectiveRestoreKey == latestKey) restoreFocusRequester else null,
                                            onClick = {
                                                onRememberFocusedItem(latestKey)
                                                onSelectMedia(latest.id)
                                            },
                                            onToggleFavorite = { onToggleFavorite(latest.id) },
                                            onFocused = {
                                                onRememberFocusedItem(latestKey)
                                                if (isMovies) focusedPromoMovieId = latest.id
                                            },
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
                        gridItemsIndexed(filtered, key = { idx, item -> "grid_${item.id}_$idx" }) { _, item ->
                            val gridKey = "grid_${item.id}"
                            MediaPosterCard(
                                item = item,
                                isFavorite = item.id in favoriteIds,
                                isWatched = item.id in watchedIds,
                                focusRequester = if (effectiveRestoreKey == gridKey) restoreFocusRequester else null,
                                onClick = {
                                    onRememberFocusedItem(gridKey)
                                    onSelectMedia(item.id)
                                },
                                onToggleFavorite = { onToggleFavorite(item.id) },
                                onFocused = {
                                    onRememberFocusedItem(gridKey)
                                    if (isMovies) focusedPromoMovieId = item.id
                                },
                                cardWidth = null,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

        }
    }

    if (showUnifiedFilterModal) {
        UnifiedFilterModal(
            strings = strings,
            showMediaTypeFilter = false,
            selectedMediaType = mediaType,
            onSelectMediaType = {},
            selectedOrigin = originFilter,
            onSelectOrigin = { originFilter = it },
            selectedGenre = genreFilter,
            onSelectGenre = { genreFilter = it },
            selectedYear = yearFilter,
            onSelectYear = { yearFilter = it },
            minRating = minRating,
            onSelectMinRating = { minRating = it },
            showSortAndQuick = true,
            quickFilter = quickFilter,
            onSelectQuickFilter = { quickFilter = it },
            sortMode = sortMode,
            onSelectSortMode = { sortMode = it },
            onResetAll = {
                quickFilter = CatalogQuickFilter.ALL
                originFilter = OriginRegion.ALL
                genreFilter = "ALL"
                yearFilter = "ALL"
                minRating = 0.0
                sortMode = CatalogSortMode.SERVER_ORDER
            },
            onDismiss = { showUnifiedFilterModal = false },
        )
    }
}
