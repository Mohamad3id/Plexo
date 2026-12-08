package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.PlexoStrings
import com.example.model.CatalogQuickFilter
import com.example.model.CatalogSortMode
import com.example.model.MediaType
import com.example.model.OriginRegion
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

/**
 * Unified single-button filter modal shared by CatalogGridScreen & SmartSearchScreen.
 * Consolidates Section, Origin (Arabic/Foreign/Asian/Indian/Turkish), Genre, Year, Rating, and Sort Order.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UnifiedFilterModal(
    strings: PlexoStrings,
    showMediaTypeFilter: Boolean,
    selectedMediaType: MediaType?,
    onSelectMediaType: (MediaType?) -> Unit,
    selectedOrigin: OriginRegion,
    onSelectOrigin: (OriginRegion) -> Unit,
    selectedGenre: String,
    onSelectGenre: (String) -> Unit,
    selectedYear: String,
    onSelectYear: (String) -> Unit,
    minRating: Double,
    onSelectMinRating: (Double) -> Unit,
    showSortAndQuick: Boolean,
    quickFilter: CatalogQuickFilter,
    onSelectQuickFilter: (CatalogQuickFilter) -> Unit,
    sortMode: CatalogSortMode,
    onSelectSortMode: (CatalogSortMode) -> Unit,
    onResetAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val originOptions = listOf(
        OriginRegion.ALL to strings.originAll,
        OriginRegion.ARABIC to strings.originArabic,
        OriginRegion.FOREIGN to strings.originForeign,
        OriginRegion.ASIAN to strings.originAsian,
        OriginRegion.INDIAN to strings.originIndian,
        OriginRegion.TURKISH to strings.originTurkish,
    )

    val genreOptions = listOf(
        "ALL" to strings.allLabel,
        "Drama" to (if (strings.isArabic) "دراما" else "Drama"),
        "Horror" to (if (strings.isArabic) "رعب" else "Horror"),
        "Action" to (if (strings.isArabic) "أكشن" else "Action"),
        "Sci-Fi" to (if (strings.isArabic) "خيال علمي" else "Sci-Fi"),
        "Comedy" to (if (strings.isArabic) "كوميديا" else "Comedy"),
        "Adventure" to (if (strings.isArabic) "مغامرة" else "Adventure"),
        "Crime" to (if (strings.isArabic) "جريمة" else "Crime"),
        "Romance" to (if (strings.isArabic) "رومانسي" else "Romance"),
        "Family" to (if (strings.isArabic) "عائلي" else "Family"),
        "Documentary" to (if (strings.isArabic) "وثائقي" else "Documentary"),
        "Kids" to (if (strings.isArabic) "أطفال" else "Kids"),
        "Anime" to (if (strings.isArabic) "أنيمي" else "Anime"),
        "Thriller" to (if (strings.isArabic) "إثارة وتشويق" else "Thriller"),
    )

    val yearOptions = listOf(
        "ALL" to strings.allLabel,
        "2024+" to "2024+",
        "2020-2023" to "2020–2023",
        "CLASSIC" to (if (strings.isArabic) "قبل 2020" else "Before 2020"),
    )

    val ratingOptions = listOf(
        0.0 to strings.allLabel,
        7.0 to "7.0+ ★",
        8.0 to "8.0+ ★",
        9.0 to "9.0+ ★",
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.FilterList, contentDescription = null, tint = RoyalGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.filterButtonLabel,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                }
            }

            if (showMediaTypeFilter) {
                Text(strings.filterSectionLabel, style = MaterialTheme.typography.titleSmall, color = RoyalGold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        null to strings.allLabel,
                        MediaType.LIVE to strings.navLive,
                        MediaType.MOVIE to strings.navMovies,
                        MediaType.SERIES to strings.navSeries,
                    ).forEach { (type, label) ->
                        FilterChip(
                            selected = selectedMediaType == type,
                            onClick = { onSelectMediaType(type) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PlexoCrimson,
                                selectedLabelColor = Color.White,
                                containerColor = ElevatedSlate,
                                labelColor = TextSecondary,
                            ),
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                        )
                    }
                }
                HorizontalDivider(color = BorderSubtle)
            }

            // Origin / Language (Arabic, Foreign, Asian, Indian, Turkish)
            Text(strings.filterOriginLabel, style = MaterialTheme.typography.titleSmall, color = RoyalGold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                originOptions.forEach { (origin, label) ->
                    FilterChip(
                        selected = selectedOrigin == origin,
                        onClick = { onSelectOrigin(origin) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricSky.copy(alpha = 0.25f),
                            selectedLabelColor = ElectricSky,
                            containerColor = ElevatedSlate,
                            labelColor = TextSecondary,
                        ),
                        modifier = Modifier
                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                            .testTag("filter_origin_${origin.name}"),
                    )
                }
            }

            HorizontalDivider(color = BorderSubtle)

            // Genre (Drama, Horror, Action, Sci-Fi, etc.)
            Text(strings.filterGenre, style = MaterialTheme.typography.titleSmall, color = RoyalGold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                genreOptions.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedGenre == key,
                        onClick = { onSelectGenre(key) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PlexoCrimson,
                            selectedLabelColor = Color.White,
                            containerColor = ElevatedSlate,
                            labelColor = TextSecondary,
                        ),
                        modifier = Modifier
                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                            .testTag("filter_genre_$key"),
                    )
                }
            }

            HorizontalDivider(color = BorderSubtle)

            // Year
            Text(strings.filterYear, style = MaterialTheme.typography.titleSmall, color = RoyalGold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                yearOptions.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedYear == key,
                        onClick = { onSelectYear(key) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalGold,
                            selectedLabelColor = ObsidianBlack,
                            containerColor = ElevatedSlate,
                            labelColor = TextSecondary,
                        ),
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                    )
                }
            }

            HorizontalDivider(color = BorderSubtle)

            // Rating
            Text(strings.filterRating, style = MaterialTheme.typography.titleSmall, color = RoyalGold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ratingOptions.forEach { (score, label) ->
                    FilterChip(
                        selected = minRating == score,
                        onClick = { onSelectMinRating(score) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LiveEmerald,
                            selectedLabelColor = ObsidianBlack,
                            containerColor = ElevatedSlate,
                            labelColor = TextSecondary,
                        ),
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                    )
                }
            }

            if (showSortAndQuick) {
                HorizontalDivider(color = BorderSubtle)
                Text(
                    text = if (strings.isArabic) "عرض سريع والترتيب" else "Quick Scope & Sort",
                    style = MaterialTheme.typography.titleSmall,
                    color = RoyalGold,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        CatalogQuickFilter.ALL to strings.allLabel,
                        CatalogQuickFilter.FAVORITES to strings.navFavorites,
                        CatalogQuickFilter.LATEST to strings.latestAdded,
                    ).forEach { (qf, label) ->
                        FilterChip(
                            selected = quickFilter == qf,
                            onClick = { onSelectQuickFilter(qf) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PlexoCrimson,
                                selectedLabelColor = Color.White,
                                containerColor = ElevatedSlate,
                                labelColor = TextSecondary,
                            ),
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        CatalogSortMode.SERVER_ORDER to strings.sortModeServer,
                        CatalogSortMode.LATEST_ADDED to strings.sortModeLatest,
                        CatalogSortMode.ALPHABETICAL to strings.sortModeAlpha,
                        CatalogSortMode.TOP_RATED to strings.sortModeRating,
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = sortMode == mode,
                            onClick = { onSelectSortMode(mode) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGold.copy(alpha = 0.25f),
                                selectedLabelColor = RoyalGold,
                                containerColor = ElevatedSlate,
                                labelColor = TextSecondary,
                            ),
                            modifier = Modifier
                                .tvFocusHighlight(RoundedCornerShape(10.dp))
                                .testTag("sort_mode_${mode.name}"),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onResetAll,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .tvFocusHighlight(RoundedCornerShape(12.dp))
                        .testTag("filter_reset_button"),
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.clearFiltersLabel, color = TextSecondary)
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .tvFocusHighlight(RoundedCornerShape(12.dp))
                        .testTag("filter_apply_button"),
                ) {
                    Text(if (strings.isArabic) "تطبيق" else "Apply", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
