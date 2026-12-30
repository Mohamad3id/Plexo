package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.local.WatchHistoryEntity
import com.example.data.translation.LocalMetadataTranslator
import com.example.localization.PlexoStrings
import com.example.model.CatalogQuickFilter
import com.example.model.CatalogSortMode
import com.example.model.CategoryOrderHelper
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.OriginRegion
import com.example.model.PlexoProfileMode
import com.example.ui.components.AquaButton
import com.example.ui.components.AquaIconButton
import com.example.ui.components.AquaStyle
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SectionSearchBar
import com.example.ui.components.UnifiedFilterModal
import com.example.ui.components.filterAndRankSectionItems
import com.example.ui.components.tvFocusHighlight
import com.example.ui.state.CatalogCursorState
import com.example.ui.state.rememberOneShotFocusRestorer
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
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CatalogGridScreen(
    mediaType: MediaType,
    strings: PlexoStrings,
    catalog: List<MediaItem>,
    categoryConfigs: List<ProfileCategoryConfigEntity>,
    favoriteIds: Set<String>,
    watchedIds: Set<String> = emptySet(),
    watchHistory: List<WatchHistoryEntity> = emptyList(),
    isKidsMode: Boolean = false,
    profileMode: PlexoProfileMode = PlexoProfileMode.ORIGINAL,
    lockedCategories: Set<String> = emptySet(),
    unlockedCategories: Set<String> = emptySet(),
    initialCategory: String? = null,
    cursorState: CatalogCursorState? = null,
    gridState: LazyGridState = cursorState?.gridState ?: rememberLazyGridState(),
    lastFocusedItemKey: String? = cursorState?.lastFocusedKey,
    onRememberFocusedItem: (String) -> Unit = { cursorState?.lastFocusedKey = it },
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
    var localShowSideCategories by remember(mediaType) { mutableStateOf(cursorState?.showSideCategories ?: true) }
    val showSideCategories = cursorState?.showSideCategories ?: localShowSideCategories
    val setShowSideCategories: (Boolean) -> Unit = { next ->
        if (cursorState != null) cursorState.showSideCategories = next else localShowSideCategories = next
    }
    val bouquetsListState = cursorState?.bouquetsListState ?: rememberLazyListState()
    val favRowState = cursorState?.favRowState ?: rememberLazyListState()
    val recentRowState = rememberLazyListState()
    val latestRowState = cursorState?.latestRowState ?: rememberLazyListState()
    val rememberCatalogFocus: (String) -> Unit = { key ->
        cursorState?.lastFocusedKey = key
        onRememberFocusedItem(key)
    }

    fun computeCatalogPreparedSnapshot(
        items: List<MediaItem>,
        targetType: MediaType,
        locked: Set<String>,
        unlocked: Set<String>,
        configs: List<ProfileCategoryConfigEntity>,
        allLabel: String,
    ): Triple<List<MediaItem>, Map<String, Int>, List<String>> {
        val ofType = if (items.all { it.type == targetType }) items else items.filter { it.type == targetType }
        val counts = LinkedHashMap<String, Int>(64)
        val noLocks = locked.isEmpty()
        val resultList = if (noLocks) ofType else ArrayList<MediaItem>(ofType.size)
        for (item in ofType) {
            val cat = item.categoryName.trim()
            counts[cat] = (counts[cat] ?: 0) + 1
            if (!noLocks && (cat !in locked || cat in unlocked)) {
                (resultList as ArrayList<MediaItem>).add(item)
            }
        }
        val visibleCats = CategoryOrderHelper.orderedVisibleCategories(ofType, configs, targetType)
        return Triple(resultList, counts, listOf(allLabel) + visibleCats)
    }

    val initialPreparedData = remember {
        if (catalog.size <= 15_000) {
            computeCatalogPreparedSnapshot(
                items = catalog,
                targetType = mediaType,
                locked = lockedCategories,
                unlocked = unlockedCategories,
                configs = categoryConfigs,
                allLabel = strings.allLabel,
            )
        } else {
            Triple(emptyList(), emptyMap(), listOf(strings.allLabel))
        }
    }
    val preparedData by produceState(
        initialValue = initialPreparedData,
        catalog,
        mediaType,
        lockedCategories,
        unlockedCategories,
        categoryConfigs,
        strings.allLabel,
    ) {
        value = withContext(Dispatchers.Default) {
            computeCatalogPreparedSnapshot(
                items = catalog,
                targetType = mediaType,
                locked = lockedCategories,
                unlocked = unlockedCategories,
                configs = categoryConfigs,
                allLabel = strings.allLabel,
            )
        }
    }
    val orderedItems = preparedData.first
    val categoryCounts = preparedData.second
    val categories = preparedData.third
    var hasUserPickedCategory by remember(mediaType) { mutableStateOf(false) }
    var categorySwitchNonce by remember(mediaType) { mutableIntStateOf(0) }
    val scrollScope = rememberCoroutineScope()
    var selectedCategory by remember(mediaType, strings.allLabel) {
        val validInitial = initialCategory?.takeIf { it.isNotBlank() && it in categories }
        mutableStateOf(validInitial ?: strings.allLabel)
    }
    LaunchedEffect(categories, initialCategory, strings.allLabel) {
        if (selectedCategory !in categories) {
            hasUserPickedCategory = false
            selectedCategory = strings.allLabel
        }
        if (!hasUserPickedCategory && !initialCategory.isNullOrBlank() && initialCategory in categories) {
            selectedCategory = initialCategory
        }
    }
    var localSortMode by remember(mediaType) { mutableStateOf(cursorState?.sortMode ?: CatalogSortMode.LATEST_ADDED) }
    var localQuickFilter by remember(mediaType) { mutableStateOf(cursorState?.quickFilter ?: CatalogQuickFilter.ALL) }
    var localOriginFilter by remember(mediaType) { mutableStateOf(cursorState?.originFilter ?: OriginRegion.ALL) }
    var localGenreFilter by remember(mediaType) { mutableStateOf(cursorState?.genreFilter ?: "ALL") }
    var localYearFilter by remember(mediaType) { mutableStateOf(cursorState?.yearFilter ?: "ALL") }
    var localMinRating by remember(mediaType) { mutableDoubleStateOf(cursorState?.minRating ?: 0.0) }
    val sortMode = cursorState?.sortMode ?: localSortMode
    val quickFilter = cursorState?.quickFilter ?: localQuickFilter
    val originFilter = cursorState?.originFilter ?: localOriginFilter
    val genreFilter = cursorState?.genreFilter ?: localGenreFilter
    val yearFilter = cursorState?.yearFilter ?: localYearFilter
    val minRating = cursorState?.minRating ?: localMinRating
    val setSortMode: (CatalogSortMode) -> Unit = { if (cursorState != null) cursorState.sortMode = it else localSortMode = it }
    val setQuickFilter: (CatalogQuickFilter) -> Unit = { if (cursorState != null) cursorState.quickFilter = it else localQuickFilter = it }
    val setOriginFilter: (OriginRegion) -> Unit = { if (cursorState != null) cursorState.originFilter = it else localOriginFilter = it }
    val setGenreFilter: (String) -> Unit = { if (cursorState != null) cursorState.genreFilter = it else localGenreFilter = it }
    val setYearFilter: (String) -> Unit = { if (cursorState != null) cursorState.yearFilter = it else localYearFilter = it }
    val setMinRating: (Double) -> Unit = { if (cursorState != null) cursorState.minRating = it else localMinRating = it }
    var showRecentlyWatchedOnly by remember(mediaType) { mutableStateOf(false) }
    var showUnifiedFilterModal by remember(mediaType) { mutableStateOf(false) }
    var showSearchBar by remember(mediaType) { mutableStateOf(false) }
    var searchQuery by remember(mediaType) { mutableStateOf("") }
    val isSearchFiltering = searchQuery.trim().length >= 2

    BackHandler(enabled = showSearchBar) {
        searchQuery = ""
        showSearchBar = false
    }

    val savedFocusKey = cursorState?.lastFocusedKey ?: lastFocusedItemKey
    val defaultCatalogFocusKey = if (showSideCategories) "cat_${strings.allLabel}" else "top_back"
    val (effectiveRestoreKey, restoreFocusRequester) = rememberOneShotFocusRestorer(
        sessionKey = mediaType,
        savedFocusKey = savedFocusKey,
        defaultFocusKey = defaultCatalogFocusKey,
        isReady = orderedItems.isNotEmpty() || categories.isNotEmpty(),
    )
    LaunchedEffect(mediaType, savedFocusKey) {
        if (savedFocusKey == null || savedFocusKey == "cat_${strings.allLabel}") {
            runCatching { bouquetsListState.scrollToItem(0) }
            runCatching { gridState.scrollToItem(0) }
        }
    }

    val sectionRecentlyWatched by produceState(
        initialValue = emptyList<MediaItem>(),
        orderedItems,
        watchHistory,
        mediaType,
    ) {
        value = withContext(Dispatchers.Default) {
            if (watchHistory.isEmpty() || orderedItems.isEmpty()) {
                emptyList()
            } else {
                val tsMap = LinkedHashMap<String, Long>()
                for (entry in watchHistory) {
                    if (entry.mediaType == mediaType.name) {
                        val prev = tsMap[entry.mediaId]
                        if (prev == null || entry.lastWatchedAt > prev) {
                            tsMap[entry.mediaId] = entry.lastWatchedAt
                        }
                    }
                }
                if (tsMap.isEmpty()) {
                    emptyList()
                } else {
                    orderedItems
                        .filter { it.id in tsMap }
                        .sortedByDescending { tsMap[it.id] ?: 0L }
                }
            }
        }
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
        sectionRecentlyWatched,
        showRecentlyWatchedOnly,
        sortMode,
        quickFilter,
        favoriteIds,
        selectedCategory,
        strings.allLabel,
        originFilter,
        genreFilter,
        yearFilter,
        minRating,
        searchQuery,
    ) {
        value = withContext(Dispatchers.Default) {
            if (searchQuery.trim().length >= 2) {
                filterAndRankSectionItems(
                    items = orderedItems,
                    rawQuery = searchQuery,
                    maxResults = 300,
                )
            } else if (showRecentlyWatchedOnly) {
                sectionRecentlyWatched
            } else {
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
    }

    LaunchedEffect(categorySwitchNonce, filtered) {
        if (categorySwitchNonce > 0) {
            runCatching { gridState.scrollToItem(0) }
            runCatching { latestRowState.scrollToItem(0) }
            runCatching { favRowState.scrollToItem(0) }
        }
    }

    val activeFilterCount = remember(quickFilter, originFilter, genreFilter, yearFilter, minRating, sortMode) {
        var count = 0
        if (quickFilter != CatalogQuickFilter.ALL) count++
        if (originFilter != OriginRegion.ALL) count++
        if (genreFilter != "ALL") count++
        if (yearFilter != "ALL") count++
        if (minRating > 0.0) count++
        if (sortMode != CatalogSortMode.LATEST_ADDED) count++
        count
    }

    val accentColor = if (isMovies) PlexoCrimson else VibrantViolet
    val secondaryAccent = if (isMovies) RoyalGold else ElectricSky
    val sectionRecentTitle = if (isMovies) strings.recentlyWatchedMoviesTitle else strings.recentlyWatchedSeriesTitle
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
        val showModeBanner = isKidsMode || profileMode != PlexoProfileMode.ORIGINAL
        if (showModeBanner) {
            val (bannerText, bannerColor, bannerIcon) = when {
                isKidsMode || profileMode == PlexoProfileMode.KIDS -> Triple(
                    "${strings.kidsModeBannerTitle} • ${strings.kidsModeBannerSubtitle}",
                    LiveEmerald,
                    Icons.Default.ChildCare,
                )
                profileMode == PlexoProfileMode.SPORTS -> Triple(
                    "${strings.sportsModeBannerTitle} • ${strings.sportsModeBannerSubtitle}",
                    ElectricSky,
                    Icons.Default.SportsSoccer,
                )
                else -> Triple(
                    "${strings.customModeBannerTitle} • ${strings.customModeBannerSubtitle}",
                    RoyalGold,
                    Icons.Default.Tune,
                )
            }
            Surface(
                color = bannerColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.55f)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(bannerIcon, contentDescription = null, tint = bannerColor)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.labelMedium,
                        color = bannerColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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
                        rememberCatalogFocus("top_back")
                        onBack()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .let { if (effectiveRestoreKey == "top_back") it.focusRequester(restoreFocusRequester) else it }
                        .onFocusChanged { if (it.isFocused || it.hasFocus) rememberCatalogFocus("top_back") }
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
                val activeCatDisplay = when {
                    showRecentlyWatchedOnly -> strings.recentlyWatchedLabel
                    selectedCategory == strings.allLabel -> strings.allBouquetsToggleLabel
                    else -> LocalMetadataTranslator.translateLabel(selectedCategory, strings.isArabic)
                }
                AquaButton(
                    onClick = {
                        rememberCatalogFocus("top_bouquets")
                        setShowSideCategories(!showSideCategories)
                    },
                    style = if (showSideCategories || selectedCategory != strings.allLabel) AquaStyle.AMETHYST else AquaStyle.OCEAN,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .let { if (effectiveRestoreKey == "top_bouquets") it.focusRequester(restoreFocusRequester) else it }
                        .onFocusChanged { if (it.isFocused || it.hasFocus) rememberCatalogFocus("top_bouquets") }
                        .testTag(if (isSeries) "series_bouquets_toggle_button" else "movies_bouquets_toggle_button"),
                ) {
                    Icon(Icons.Default.List, contentDescription = strings.allBouquetsToggleLabel, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = activeCatDisplay,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Dedicated Search button for Movies / Series
                AquaButton(
                    onClick = {
                        rememberCatalogFocus("top_search")
                        showSearchBar = !showSearchBar
                        if (!showSearchBar) searchQuery = ""
                    },
                    style = if (showSearchBar || isSearchFiltering) AquaStyle.AMBER else AquaStyle.SKY,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .let { if (effectiveRestoreKey == "top_search") it.focusRequester(restoreFocusRequester) else it }
                        .onFocusChanged { if (it.isFocused || it.hasFocus) rememberCatalogFocus("top_search") }
                        .testTag(if (isSeries) "series_search_button" else "movies_search_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = if (strings.isArabic) {
                            if (isMovies) "بحث في الأفلام" else "بحث في المسلسلات"
                        } else {
                            if (isMovies) "Search movies" else "Search series"
                        },
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (strings.isArabic) "بحث" else "Search",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                    )
                }

                // SINGLE UNIFIED FILTER AQUA BUTTON
                AquaButton(
                    onClick = {
                        rememberCatalogFocus("top_filter")
                        showUnifiedFilterModal = true
                    },
                    style = if (activeFilterCount > 0) AquaStyle.CORAL else AquaStyle.LAGOON,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .let { if (effectiveRestoreKey == "top_filter") it.focusRequester(restoreFocusRequester) else it }
                        .onFocusChanged { if (it.isFocused || it.hasFocus) rememberCatalogFocus("top_filter") }
                        .testTag("catalog_unified_filter_button"),
                ) {
                    Icon(Icons.Default.FilterList, contentDescription = strings.filterToggleLabel, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (activeFilterCount > 0) "${strings.filterToggleLabel} ($activeFilterCount)" else strings.filterToggleLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                    )
                }
            }
        }
        SectionSearchBar(
            visible = showSearchBar,
            query = searchQuery,
            placeholder = if (strings.isArabic) {
                if (isMovies) "ابحث في الأفلام (حرفين أو أكثر)..." else "ابحث في المسلسلات (حرفين أو أكثر)..."
            } else {
                if (isMovies) "Search movies (2+ chars)..." else "Search series (2+ chars)..."
            },
            resultCount = filtered.size,
            isArabic = strings.isArabic,
            fieldTestTag = if (isSeries) "series_search_input" else "movies_search_input",
            clearTestTag = if (isSeries) "series_search_clear" else "movies_search_clear",
            closeTestTag = if (isSeries) "series_search_close" else "movies_search_close",
            accentColor = secondaryAccent,
            onQueryChange = { next -> searchQuery = next },
            onClose = {
                searchQuery = ""
                showSearchBar = false
            },
        )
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
                            onClick = { setShowSideCategories(false) },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .tvFocusHighlight(CircleShape),
                        ) {
                            Icon(Icons.Default.Close, contentDescription = strings.cancelLabel, tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                    HorizontalDivider(color = BorderSubtle)

                    LazyColumn(
                        state = bouquetsListState,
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
                            val selected = selectedCategory == category &&
                                (!isAll || (quickFilter != CatalogQuickFilter.LATEST && !showRecentlyWatchedOnly))
                            val count = if (isAll) orderedItems.size else (categoryCounts[category.trim()] ?: 0)
                            val displayCat = remember(category, strings.isArabic) {
                                if (isAll) category
                                else LocalMetadataTranslator.translateLabel(category, strings.isArabic)
                            }

                            val catFocusKey = "cat_${category}"
                            Surface(
                                onClick = {
                                    rememberCatalogFocus(catFocusKey)
                                    if (isCatLocked) {
                                        onRequestUnlockCategory(category)
                                    } else {
                                        hasUserPickedCategory = true
                                        showRecentlyWatchedOnly = false
                                        selectedCategory = category
                                        if (isAll && quickFilter == CatalogQuickFilter.LATEST) {
                                            setQuickFilter(CatalogQuickFilter.ALL)
                                        }
                                        categorySwitchNonce++
                                        scrollScope.launch {
                                            runCatching { gridState.scrollToItem(0) }
                                            runCatching { latestRowState.scrollToItem(0) }
                                            runCatching { favRowState.scrollToItem(0) }
                                        }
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
                                    .onFocusChanged { if (it.isFocused || it.hasFocus) rememberCatalogFocus(catFocusKey) }
                                    .tvFocusHighlight(MaterialTheme.shapes.medium)
                                    .let { if (isAll) it.testTag("catalog_all_category_button") else it },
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

                            // Latest Added button placed directly underneath "All"
                            if (isAll) {
                                Spacer(modifier = Modifier.height(6.dp))
                                val isLatestSelected = quickFilter == CatalogQuickFilter.LATEST && !showRecentlyWatchedOnly
                                val latestFocusKey = "cat_latest_added"
                                Surface(
                                    onClick = {
                                        rememberCatalogFocus(latestFocusKey)
                                        hasUserPickedCategory = true
                                        showRecentlyWatchedOnly = false
                                        selectedCategory = strings.allLabel
                                        setQuickFilter(CatalogQuickFilter.LATEST)
                                        setSortMode(CatalogSortMode.LATEST_ADDED)
                                        categorySwitchNonce++
                                        scrollScope.launch {
                                            runCatching { gridState.scrollToItem(0) }
                                            runCatching { latestRowState.scrollToItem(0) }
                                            runCatching { favRowState.scrollToItem(0) }
                                        }
                                        onCategoryChanged(strings.allLabel)
                                    },
                                    color = if (isLatestSelected) accentColor else ElevatedSlate,
                                    border = BorderStroke(
                                        width = if (isLatestSelected) 1.5.dp else 1.dp,
                                        color = if (isLatestSelected) RoyalGold else RoyalGold.copy(alpha = 0.45f),
                                    ),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .let { if (effectiveRestoreKey == latestFocusKey) it.focusRequester(restoreFocusRequester) else it }
                                        .onFocusChanged { if (it.isFocused || it.hasFocus) rememberCatalogFocus(latestFocusKey) }
                                        .tvFocusHighlight(MaterialTheme.shapes.medium)
                                        .testTag("catalog_latest_added_button"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.NewReleases,
                                                contentDescription = strings.sortModeLatest,
                                                tint = if (isLatestSelected) Color.White else RoyalGold,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = strings.sortModeLatest,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isLatestSelected) Color.White else TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Text(
                                            text = "${minOf(40, orderedItems.size)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isLatestSelected) RoyalGold else TextSecondary,
                                        )
                                    }
                                }

                                // Recently Watched button directly underneath Latest Added
                                Spacer(modifier = Modifier.height(6.dp))
                                val recentFocusKey = "cat_recently_watched"
                                Surface(
                                    onClick = {
                                        rememberCatalogFocus(recentFocusKey)
                                        hasUserPickedCategory = true
                                        selectedCategory = strings.allLabel
                                        setQuickFilter(CatalogQuickFilter.ALL)
                                        showRecentlyWatchedOnly = true
                                        categorySwitchNonce++
                                        scrollScope.launch {
                                            runCatching { gridState.scrollToItem(0) }
                                            runCatching { recentRowState.scrollToItem(0) }
                                        }
                                    },
                                    color = if (showRecentlyWatchedOnly) accentColor else ElevatedSlate,
                                    border = BorderStroke(
                                        width = if (showRecentlyWatchedOnly) 1.5.dp else 1.dp,
                                        color = if (showRecentlyWatchedOnly) RoyalGold else ElectricSky.copy(alpha = 0.55f),
                                    ),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .let { if (effectiveRestoreKey == recentFocusKey) it.focusRequester(restoreFocusRequester) else it }
                                        .onFocusChanged { if (it.isFocused || it.hasFocus) rememberCatalogFocus(recentFocusKey) }
                                        .tvFocusHighlight(MaterialTheme.shapes.medium)
                                        .testTag("catalog_recently_watched_button"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.History,
                                                contentDescription = strings.recentlyWatchedLabel,
                                                tint = if (showRecentlyWatchedOnly) Color.White else ElectricSky,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = strings.recentlyWatchedLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (showRecentlyWatchedOnly) Color.White else TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Text(
                                            text = "${sectionRecentlyWatched.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (showRecentlyWatchedOnly) RoyalGold else TextSecondary,
                                        )
                                    }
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
                    if (!isSearchFiltering && !showRecentlyWatchedOnly && sectionRecentlyWatched.isNotEmpty() && activeFilterCount == 0 && selectedCategory == strings.allLabel) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "inline_section_recently_watched") {
                            Column {
                                SectionHeader(
                                    title = "$sectionRecentTitle (${sectionRecentlyWatched.size})",
                                    actionLabel = strings.allLabel,
                                    onAction = {
                                        showRecentlyWatchedOnly = true
                                        categorySwitchNonce++
                                        scrollScope.launch {
                                            runCatching { gridState.scrollToItem(0) }
                                        }
                                    },
                                )
                                LazyRow(
                                    state = recentRowState,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                ) {
                                    itemsIndexed(sectionRecentlyWatched.take(12), key = { idx, rec -> "sec_rec_${rec.id}_$idx" }) { _, rec ->
                                        val recKey = "recent_${rec.id}"
                                        MediaPosterCard(
                                            item = rec,
                                            isFavorite = rec.id in favoriteIds,
                                            isWatched = true,
                                            focusRequester = if (effectiveRestoreKey == recKey) restoreFocusRequester else null,
                                            onClick = {
                                                rememberCatalogFocus(recKey)
                                                onSelectMedia(rec.id)
                                            },
                                            onToggleFavorite = { onToggleFavorite(rec.id) },
                                            onFocused = { rememberCatalogFocus(recKey) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!isSearchFiltering && !showRecentlyWatchedOnly && sectionFavorites.isNotEmpty() && activeFilterCount == 0 && selectedCategory == strings.allLabel) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "inline_section_favorites") {
                            Column {
                                SectionHeader(
                                    title = "$sectionFavTitle (${sectionFavorites.size})",
                                    actionLabel = strings.allLabel,
                                    onAction = { setQuickFilter(CatalogQuickFilter.FAVORITES) },
                                )
                                LazyRow(
                                    state = favRowState,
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
                                                rememberCatalogFocus(favKey)
                                                onSelectMedia(fav.id)
                                            },
                                            onToggleFavorite = { onToggleFavorite(fav.id) },
                                            onFocused = { rememberCatalogFocus(favKey) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!isSearchFiltering && !showRecentlyWatchedOnly && latestAddedStrip.isNotEmpty() && activeFilterCount == 0) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "inline_section_latest") {
                            val displayCatHeader = remember(selectedCategory, strings.isArabic) {
                                if (selectedCategory == strings.allLabel) sectionLatestTitle
                                else "${strings.latestInCategoryLabel}: ${LocalMetadataTranslator.translateLabel(selectedCategory, strings.isArabic)}"
                            }
                            Column {
                                SectionHeader(
                                    title = displayCatHeader,
                                )
                                LazyRow(
                                    state = latestRowState,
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
                                                rememberCatalogFocus(latestKey)
                                                onSelectMedia(latest.id)
                                            },
                                            onToggleFavorite = { onToggleFavorite(latest.id) },
                                            onFocused = { rememberCatalogFocus(latestKey) },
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
                                    text = when {
                                        isSearchFiltering -> if (strings.isArabic) "لا توجد نتائج مطابقة لبحثك" else "No items match your search."
                                        showRecentlyWatchedOnly -> strings.noRecentlyWatchedItemsMessage
                                        quickFilter == CatalogQuickFilter.FAVORITES -> if (strings.isArabic) "لا توجد عناصر مضافة إلى $sectionFavTitle بعد" else "No saved favorites in this section yet."
                                        else -> if (strings.isArabic) "لا توجد عناصر مطابقة للفلتر حالياً" else "No items match your active filters."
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
                                    rememberCatalogFocus(gridKey)
                                    onSelectMedia(item.id)
                                },
                                onToggleFavorite = { onToggleFavorite(item.id) },
                                onFocused = { rememberCatalogFocus(gridKey) },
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
            onSelectOrigin = { setOriginFilter(it) },
            selectedGenre = genreFilter,
            onSelectGenre = { setGenreFilter(it) },
            selectedYear = yearFilter,
            onSelectYear = { setYearFilter(it) },
            minRating = minRating,
            onSelectMinRating = { setMinRating(it) },
            showSortAndQuick = true,
            quickFilter = quickFilter,
            onSelectQuickFilter = {
                showRecentlyWatchedOnly = false
                setQuickFilter(it)
            },
            sortMode = sortMode,
            onSelectSortMode = { setSortMode(it) },
            onResetAll = {
                showRecentlyWatchedOnly = false
                setQuickFilter(CatalogQuickFilter.ALL)
                setOriginFilter(OriginRegion.ALL)
                setGenreFilter("ALL")
                setYearFilter("ALL")
                setMinRating(0.0)
                setSortMode(CatalogSortMode.LATEST_ADDED)
            },
            onDismiss = { showUnifiedFilterModal = false },
        )
    }
}
