package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.localization.PlexoStrings
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlexoCrimson
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun SmartSearchScreen(
    strings: PlexoStrings,
    catalog: List<MediaItem>,
    favoriteIds: Set<String>,
    onSelectMedia: (String) -> Unit,
    onPlayLiveChannel: (MediaItem) -> Unit = {},
    onSelectPerson: (String, Boolean) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRecordInterest: (String) -> Unit = {},
) {
    var query by remember { mutableStateOf("") }
    var voiceStatusMessage by remember { mutableStateOf<String?>(null) }
    var searchByPeople by remember { mutableStateOf(false) }
    var selectedMediaTypeFilter by remember { mutableStateOf<MediaType?>(null) }
    var selectedGenre by remember { mutableStateOf("ALL") }
    var selectedYearFilter by remember { mutableStateOf("ALL") }
    var minRating by remember { mutableDoubleStateOf(0.0) }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                query = spoken
                voiceStatusMessage = null
            }
        }
    }

    LaunchedEffect(query) {
        val clean = query.trim()
        if (clean.length >= 2) {
            kotlinx.coroutines.delay(500)
            onRecordInterest(clean)
        }
    }

    val genreOptions = listOf(
        "ALL" to strings.allLabel,
        "Drama" to (if (strings.isArabic) "دراما" else "Drama"),
        "Horror" to (if (strings.isArabic) "رعب" else "Horror"),
        "Action" to (if (strings.isArabic) "أكشن" else "Action"),
        "Sci-Fi" to (if (strings.isArabic) "خيال علمي" else "Sci-Fi"),
        "Comedy" to (if (strings.isArabic) "كوميديا" else "Comedy"),
        "Adventure" to (if (strings.isArabic) "مغامرة" else "Adventure"),
        "Crime" to (if (strings.isArabic) "جريمة" else "Crime"),
        "Documentary" to (if (strings.isArabic) "وثائقي" else "Documentary"),
        "Kids" to (if (strings.isArabic) "أطفال" else "Kids"),
        "Anime" to (if (strings.isArabic) "أنيمي" else "Anime"),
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

    val filteredItems = remember(catalog, query, selectedMediaTypeFilter, selectedGenre, selectedYearFilter, minRating) {
        val q = query.trim().lowercase(Locale.ROOT)
        catalog
            .filter { item ->
                val matchesType = selectedMediaTypeFilter == null || item.type == selectedMediaTypeFilter
                val matchesQuery = if (q.isBlank()) true else {
                    item.title.lowercase(Locale.ROOT).contains(q) ||
                        item.originalTitle.lowercase(Locale.ROOT).contains(q) ||
                        item.categoryName.lowercase(Locale.ROOT).contains(q) ||
                        item.director.lowercase(Locale.ROOT).contains(q) ||
                        item.cast.any { it.lowercase(Locale.ROOT).contains(q) } ||
                        item.genres.any { it.lowercase(Locale.ROOT).contains(q) }
                }
                val matchesGenre = selectedGenre == "ALL" ||
                    item.genres.any { it.equals(selectedGenre, ignoreCase = true) } ||
                    item.categoryName.contains(selectedGenre, ignoreCase = true)

                val matchesYear = when (selectedYearFilter) {
                    "2024+" -> item.year >= 2024
                    "2020-2023" -> item.year in 2020..2023
                    "CLASSIC" -> item.year < 2020
                    else -> true
                }
                val matchesRating = item.rating >= minRating

                matchesType && matchesQuery && matchesGenre && matchesYear && matchesRating
            }
            .distinctBy { it.groupKey }
    }

    val peopleList = remember(catalog, query) {
        val q = query.trim().lowercase(Locale.ROOT)
        val directors = catalog.mapNotNull { item ->
            item.director.takeIf { it.isNotBlank() }?.let { Triple(it, true, item) }
        }
        val actors = catalog.flatMap { item ->
            item.cast.map { Triple(it, false, item) }
        }
        (directors + actors)
            .groupBy { it.first.trim() }
            .map { (name, entries) ->
                Triple(name, entries.any { it.second }, entries.map { it.third }.distinctBy { it.groupKey }.size)
            }
            .filter { (name, _, _) -> q.isBlank() || name.lowercase(Locale.ROOT).contains(q) }
            .sortedByDescending { it.third }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(strings.smartSearchHint) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = RoyalGold) },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextSecondary)
                        }
                    }
                    IconButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (strings.isArabic) "ar-SA" else "en-US")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, strings.voiceSearchLabel)
                            }
                            try {
                                voiceSearchLauncher.launch(intent)
                            } catch (_: Exception) {
                                voiceStatusMessage = if (strings.isArabic) {
                                    "البحث الصوتي غير متوفر على هذا الجهاز"
                                } else {
                                    "Voice search service is unavailable on this device"
                                }
                            }
                        },
                        modifier = Modifier
                            .tvFocusHighlight(CircleShape)
                            .testTag("voice_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = strings.voiceSearchLabel,
                            tint = PlexoCrimson,
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("smart_search_input"),
        )

        if (!voiceStatusMessage.isNullOrBlank()) {
            Text(
                text = voiceStatusMessage.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = ErrorRose,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
            )
        }

        // Unified Scope Row: All / Channels / Movies / Series + Titles vs People
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        ) {
            item {
                FilterChip(
                    selected = !searchByPeople && selectedMediaTypeFilter == null,
                    onClick = {
                        searchByPeople = false
                        selectedMediaTypeFilter = null
                    },
                    label = { Text(strings.allLabel) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PlexoCrimson,
                        selectedLabelColor = Color.White,
                        containerColor = ElevatedSlate,
                        labelColor = TextSecondary,
                    ),
                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                )
            }
            item {
                FilterChip(
                    selected = !searchByPeople && selectedMediaTypeFilter == MediaType.LIVE,
                    onClick = {
                        searchByPeople = false
                        selectedMediaTypeFilter = MediaType.LIVE
                    },
                    label = { Text(strings.navLive) },
                    leadingIcon = { Icon(Icons.Default.LiveTv, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = LiveEmerald,
                        selectedLabelColor = ObsidianBlack,
                        containerColor = ElevatedSlate,
                        labelColor = TextSecondary,
                    ),
                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                )
            }
            item {
                FilterChip(
                    selected = !searchByPeople && selectedMediaTypeFilter == MediaType.MOVIE,
                    onClick = {
                        searchByPeople = false
                        selectedMediaTypeFilter = MediaType.MOVIE
                    },
                    label = { Text(strings.navMovies) },
                    leadingIcon = { Icon(Icons.Default.Movie, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PlexoCrimson,
                        selectedLabelColor = Color.White,
                        containerColor = ElevatedSlate,
                        labelColor = TextSecondary,
                    ),
                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                )
            }
            item {
                FilterChip(
                    selected = !searchByPeople && selectedMediaTypeFilter == MediaType.SERIES,
                    onClick = {
                        searchByPeople = false
                        selectedMediaTypeFilter = MediaType.SERIES
                    },
                    label = { Text(strings.navSeries) },
                    leadingIcon = { Icon(Icons.Default.Tv, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PlexoCrimson,
                        selectedLabelColor = Color.White,
                        containerColor = ElevatedSlate,
                        labelColor = TextSecondary,
                    ),
                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                )
            }
            item {
                FilterChip(
                    selected = searchByPeople,
                    onClick = { searchByPeople = true },
                    label = { Text(strings.searchByPeople) },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalGold,
                        selectedLabelColor = ObsidianBlack,
                        containerColor = ElevatedSlate,
                        labelColor = TextSecondary,
                    ),
                    modifier = Modifier
                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                        .testTag("search_people_tab"),
                )
            }
        }

        if (!searchByPeople) {
            // Genre Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            ) {
                items(genreOptions) { (key, label) ->
                    FilterChip(
                        selected = selectedGenre == key,
                        onClick = {
                            selectedGenre = key
                            if (key != "ALL") onRecordInterest(key)
                        },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PlexoCrimson,
                            selectedLabelColor = Color.White,
                            containerColor = MidnightSurface,
                            labelColor = TextSecondary,
                        ),
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                    )
                }
            }

            // Year + Rating Row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            ) {
                items(yearOptions) { (key, label) ->
                    FilterChip(
                        selected = selectedYearFilter == key,
                        onClick = { selectedYearFilter = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalGold.copy(alpha = 0.25f),
                            selectedLabelColor = RoyalGold,
                            containerColor = MidnightSurface,
                            labelColor = TextSecondary,
                        ),
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                    )
                }
                items(ratingOptions) { (valRating, label) ->
                    FilterChip(
                        selected = minRating == valRating,
                        onClick = { minRating = valRating },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalGold.copy(alpha = 0.25f),
                            selectedLabelColor = RoyalGold,
                            containerColor = MidnightSurface,
                            labelColor = TextSecondary,
                        ),
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 140.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filteredItems, key = { it.id }) { item ->
                    MediaPosterCard(
                        item = item,
                        isFavorite = item.id in favoriteIds,
                        onClick = {
                            if (item.type == MediaType.LIVE) onPlayLiveChannel(item)
                            else onSelectMedia(item.id)
                        },
                        onToggleFavorite = { onToggleFavorite(item.id) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(peopleList, key = { it.first }) { (name, isDirector, count) ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusHighlight(RoundedCornerShape(14.dp))
                            .clickable { onSelectPerson(name, isDirector) }
                            .testTag("person_row_$name"),
                        colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                        border = BorderStroke(1.dp, BorderSubtle),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (isDirector) RoyalGold.copy(alpha = 0.2f) else PlexoCrimson.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = if (isDirector) RoyalGold else PlexoCrimson,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = if (isDirector) {
                                        if (strings.isArabic) "مخرج • $count أعمال في السيرفر" else "Director • $count titles on server"
                                    } else {
                                        if (strings.isArabic) "ممثل • $count أعمال في السيرفر" else "Actor • $count titles on server"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
