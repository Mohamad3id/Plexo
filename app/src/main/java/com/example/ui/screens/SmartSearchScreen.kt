package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.translation.LocalMetadataTranslator
import com.example.data.translation.LocalMetadataTranslator.Companion.PreparedSearchDoc
import com.example.localization.PlexoStrings
import com.example.model.CatalogQuickFilter
import com.example.model.CatalogSortMode
import com.example.model.CategoryOrderHelper
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.OriginRegion
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.OpenVirtualKeyboardPanel
import com.example.ui.components.TvOkTextField
import com.example.ui.components.UnifiedFilterModal
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlexoCrimson
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun SmartSearchScreen(
    strings: PlexoStrings,
    catalog: List<MediaItem>,
    favoriteIds: Set<String>,
    watchedIds: Set<String> = emptySet(),
    initialTypeFilter: MediaType? = null,
    voiceSearchTriggerNonce: Int = 0,
    onBack: () -> Unit = {},
    onSelectMedia: (String) -> Unit,
    onPlayLiveChannel: (MediaItem) -> Unit = {},
    onSelectPerson: (String, Boolean) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRecordInterest: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val searchFocusRequester = remember { FocusRequester() }

    var query by remember { mutableStateOf("") }
    var voiceStatusMessage by remember { mutableStateOf<String?>(null) }
    var isListeningVoice by remember { mutableStateOf(false) }
    var searchByPeople by remember { mutableStateOf(false) }
    var selectedMediaTypeFilter by remember(initialTypeFilter) { mutableStateOf<MediaType?>(initialTypeFilter) }
    var selectedOrigin by remember { mutableStateOf(OriginRegion.ALL) }
    var selectedGenre by remember { mutableStateOf("ALL") }
    var selectedYearFilter by remember { mutableStateOf("ALL") }
    var minRating by remember { mutableDoubleStateOf(0.0) }
    var showUnifiedFilterModal by remember { mutableStateOf(false) }
    var showOpenKeyboard by remember { mutableStateOf(false) }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isListeningVoice = false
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

    val speechRecognizer = remember(context) {
        if (runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)) {
            runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        } else null
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListeningVoice = true
                voiceStatusMessage = strings.listeningVoiceHint
            }

            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() {
                isListeningVoice = false
            }

            override fun onError(error: Int) {
                isListeningVoice = false
                if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                    voiceStatusMessage = if (strings.isArabic) {
                        "لم يتم التقاط صوت واضح؛ حاول التحدث مجدداً أو استخدم لوحة المفاتيح."
                    } else {
                        "No speech detected; please try again or use the keyboard."
                    }
                } else {
                    voiceStatusMessage = null
                    showOpenKeyboard = true
                }
            }

            override fun onResults(results: Bundle?) {
                isListeningVoice = false
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (spoken.isNotEmpty()) {
                    query = spoken
                    voiceStatusMessage = null
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    query = partial
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        onDispose {
            runCatching { speechRecognizer?.destroy() }
        }
    }

    val launchSpeechIntentFallback: () -> Unit = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (strings.isArabic) "ar-SA" else "en-US")
            putExtra(RecognizerIntent.EXTRA_PROMPT, strings.voiceSearchLabel)
        }
        val canResolve = runCatching {
            intent.resolveActivity(context.packageManager) != null
        }.getOrDefault(false)

        if (!canResolve) {
            showOpenKeyboard = true
            voiceStatusMessage = if (strings.isArabic) {
                "جهاز التلفاز لا يحتوي على خدمة البحث الصوتي؛ تم فتح لوحة المفاتيح للبحث السريع."
            } else {
                "Voice search service not installed on this device; keyboard opened instead."
            }
        } else {
            try {
                voiceStatusMessage = null
                voiceSearchLauncher.launch(intent)
            } catch (_: Exception) {
                showOpenKeyboard = true
                voiceStatusMessage = if (strings.isArabic) {
                    "تعذر تشغيل البحث الصوتي؛ استخدم لوحة المفاتيح بالأسفل."
                } else {
                    "Voice search could not launch; please use the on-screen keyboard."
                }
            }
        }
    }

    val startVoiceCapture: () -> Unit = {
        if (isListeningVoice) {
            isListeningVoice = false
            voiceStatusMessage = null
            runCatching { speechRecognizer?.stopListening() }
        } else if (speechRecognizer != null) {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (strings.isArabic) "ar-SA" else "en-US")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            }
            runCatching {
                isListeningVoice = true
                voiceStatusMessage = strings.listeningVoiceHint
                speechRecognizer.startListening(intent)
            }.onFailure {
                isListeningVoice = false
                launchSpeechIntentFallback()
            }
        } else {
            launchSpeechIntentFallback()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceCapture()
        } else {
            launchSpeechIntentFallback()
        }
    }

    val launchVoiceSearch: () -> Unit = {
        val hasMicPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMicPerm) {
            startVoiceCapture()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(voiceSearchTriggerNonce) {
        if (voiceSearchTriggerNonce > 0) {
            launchVoiceSearch()
        }
    }

    LaunchedEffect(query) {
        val clean = query.trim()
        if (clean.length >= 2) {
            delay(450)
            onRecordInterest(clean)
        }
    }

    var searchIndex by remember { mutableStateOf<List<PreparedSearchDoc>>(emptyList()) }
    LaunchedEffect(catalog) {
        searchIndex = withContext(Dispatchers.Default) {
            LocalMetadataTranslator.prepareSearchIndex(catalog)
        }
    }

    var filteredItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var peopleList by remember { mutableStateOf<List<Triple<String, Boolean, Int>>>(emptyList()) }

    // Offload pre-indexed bilingual search & relevance-scored ranking to Default dispatcher
    LaunchedEffect(
        searchIndex,
        catalog,
        query,
        selectedMediaTypeFilter,
        selectedOrigin,
        selectedGenre,
        selectedYearFilter,
        minRating,
        searchByPeople,
    ) {
        if (query.isNotBlank()) delay(25)
        val cleanQuery = query.trim()
        val compiledQuery = LocalMetadataTranslator.compileSearchQuery(cleanQuery)
        if (!searchByPeople) {
            val result = withContext(Dispatchers.Default) {
                if (searchIndex.size == catalog.size) {
                    val scored = ArrayList<Pair<MediaItem, Int>>(320)
                    val seenGroups = HashSet<String>(320)
                    for (doc in searchIndex) {
                        val item = doc.item
                        if (selectedMediaTypeFilter != null && item.type != selectedMediaTypeFilter) continue
                        val score = compiledQuery.scorePrepared(doc)
                        if (score <= 0) continue
                        if (!CategoryOrderHelper.matchesOrigin(item, selectedOrigin)) continue
                        if (!CategoryOrderHelper.matchesGenre(item, selectedGenre)) continue
                        val matchesYear = when (selectedYearFilter) {
                            "2024+" -> item.year >= 2024
                            "2020-2023" -> item.year in 2020..2023
                            "CLASSIC" -> item.year < 2020
                            else -> true
                        }
                        if (!matchesYear || item.rating < minRating) continue
                        if (seenGroups.add(item.groupKey)) {
                            scored.add(item to score)
                            if (cleanQuery.isEmpty() && scored.size >= 150) break
                        }
                    }
                    if (cleanQuery.isEmpty()) {
                        scored.map { it.first }
                    } else {
                        scored.sortByDescending { it.second }
                        scored.take(150).map { it.first }
                    }
                } else {
                    catalog
                        .asSequence()
                        .filter { item ->
                            val matchesType = selectedMediaTypeFilter == null || item.type == selectedMediaTypeFilter
                            val matchesQuery = compiledQuery.matchesItem(item)
                            val matchesOrigin = CategoryOrderHelper.matchesOrigin(item, selectedOrigin)
                            val matchesGenre = CategoryOrderHelper.matchesGenre(item, selectedGenre)
                            val matchesYear = when (selectedYearFilter) {
                                "2024+" -> item.year >= 2024
                                "2020-2023" -> item.year in 2020..2023
                                "CLASSIC" -> item.year < 2020
                                else -> true
                            }
                            matchesType && matchesQuery && matchesOrigin && matchesGenre && matchesYear && item.rating >= minRating
                        }
                        .distinctBy { it.groupKey }
                        .take(150)
                        .toList()
                }
            }
            filteredItems = result
        } else {
            val resultPeople = withContext(Dispatchers.Default) {
                val map = HashMap<String, Pair<Boolean, HashSet<String>>>()
                for (item in catalog) {
                    if (selectedMediaTypeFilter != null && item.type != selectedMediaTypeFilter) continue
                    val dir = item.director.trim()
                    if (dir.isNotEmpty() && LocalMetadataTranslator.matchesBilingualPerson(dir, cleanQuery)) {
                        val existing = map.getOrPut(dir) { true to HashSet() }
                        map[dir] = true to existing.second.apply { add(item.groupKey) }
                    }
                    for (actorRaw in item.cast) {
                        val actor = actorRaw.trim()
                        if (actor.isNotEmpty() && LocalMetadataTranslator.matchesBilingualPerson(actor, cleanQuery)) {
                            val existing = map.getOrPut(actor) { false to HashSet() }
                            map[actor] = existing.first to existing.second.apply { add(item.groupKey) }
                        }
                    }
                }
                map.entries
                    .map { (name, data) -> Triple(name, data.first, data.second.size) }
                    .sortedByDescending { it.third }
                    .take(100)
            }
            peopleList = resultPeople
        }
    }

    val activeFilterCount = remember(selectedMediaTypeFilter, selectedOrigin, selectedGenre, selectedYearFilter, minRating) {
        var c = 0
        if (selectedMediaTypeFilter != null) c++
        if (selectedOrigin != OriginRegion.ALL) c++
        if (selectedGenre != "ALL") c++
        if (selectedYearFilter != "ALL") c++
        if (minRating > 0.0) c++
        c
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
    ) {
        // Dedicated Full-Screen Smart Search Header with Back Return
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ElevatedSlate)
                    .tvFocusHighlight(CircleShape)
                    .testTag("smart_search_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = strings.backLabel,
                    tint = TextPrimary,
                )
            }
            Text(
                text = strings.smartSearchActionLabel,
                style = MaterialTheme.typography.titleLarge,
                color = RoyalGold,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f),
            )
        }

        // Search Input Row: OK-first Input + Clear + Voice Search (Remote Integrated)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TvOkTextField(
                value = query,
                onValueChange = { query = it },
                label = strings.smartSearchHint,
                strings = strings,
                leadingIcon = Icons.Default.Search,
                isTargetActive = showOpenKeyboard,
                useOpenVirtualKeyboard = showOpenKeyboard,
                focusRequester = searchFocusRequester,
                testTag = "smart_search_input",
                modifier = Modifier.weight(1f),
            )

            if (query.isNotEmpty()) {
                IconButton(
                    onClick = {
                        query = ""
                        runCatching { searchFocusRequester.requestFocus() }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ElevatedSlate)
                        .tvFocusHighlight(CircleShape)
                        .testTag("smart_search_clear"),
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextSecondary)
                }
            }

            IconButton(
                onClick = { showOpenKeyboard = !showOpenKeyboard },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (showOpenKeyboard) PlexoCrimson else ElevatedSlate)
                    .tvFocusHighlight(CircleShape)
                    .testTag("search_keyboard_toggle"),
            ) {
                Icon(
                    imageVector = if (showOpenKeyboard) Icons.Default.KeyboardHide else Icons.Default.Keyboard,
                    contentDescription = strings.openKeyboardLabel,
                    tint = if (showOpenKeyboard) Color.White else RoyalGold,
                )
            }

            IconButton(
                onClick = launchVoiceSearch,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (isListeningVoice) PlexoCrimson else ElevatedSlate)
                    .tvFocusHighlight(CircleShape)
                    .testTag("voice_search_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = strings.voiceSearchLabel,
                    tint = if (isListeningVoice) Color.White else PlexoCrimson,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = strings.bilingualSearchHint,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = strings.voiceSearchRemoteHint,
                style = MaterialTheme.typography.labelSmall,
                color = RoyalGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (!voiceStatusMessage.isNullOrBlank()) {
            Text(
                text = voiceStatusMessage.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = RoyalGold,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
            )
        }

        // Instant 1-tap scope pills: All / Movies / Series / Live Channels
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("smart_search_type_chips"),
        ) {
            val scopes = listOf(
                null to strings.allLabel,
                MediaType.MOVIE to strings.moviesSection,
                MediaType.SERIES to strings.seriesSection,
                MediaType.LIVE to strings.liveChannelsNow,
            )
            items(scopes) { (scopeType, scopeLabel) ->
                val selected = selectedMediaTypeFilter == scopeType
                FilterChip(
                    selected = selected,
                    onClick = { selectedMediaTypeFilter = scopeType },
                    label = {
                        Text(
                            text = scopeLabel,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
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

        // Compact Control Bar: Titles vs Actors/Directors + ONE Unified Filter Button + Quick Suggestion Tags
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = !searchByPeople,
                onClick = { searchByPeople = false },
                label = { Text(strings.searchByTitles) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = PlexoCrimson,
                    selectedLabelColor = Color.White,
                    containerColor = ElevatedSlate,
                    labelColor = TextSecondary,
                ),
                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
            )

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

            Spacer(modifier = Modifier.weight(1f))

            if (!searchByPeople) {
                Button(
                    onClick = { showUnifiedFilterModal = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (activeFilterCount > 0) PlexoCrimson else ElevatedSlate,
                        contentColor = Color.White,
                    ),
                    border = BorderStroke(1.dp, if (activeFilterCount > 0) RoyalGold else BorderSubtle),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .tvFocusHighlight(RoundedCornerShape(12.dp))
                        .testTag("search_unified_filter_button"),
                ) {
                    Icon(Icons.Default.FilterList, contentDescription = strings.filterButtonLabel, tint = RoyalGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (activeFilterCount > 0) "${strings.filterButtonLabel} ($activeFilterCount)" else strings.filterButtonLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Open Virtual Keyboard Panel (for TV Remotes & non-voice search fallback)
        AnimatedVisibility(visible = showOpenKeyboard) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val quickTags = if (strings.isArabic) {
                    listOf("أكشن", "دراما", "رعب", "عربي", "هندي", "تركي", "4K")
                } else {
                    listOf("Action", "Drama", "Horror", "Arabic", "4K", "2024")
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(quickTags) { tag ->
                        Surface(
                            onClick = { query = tag },
                            color = ElevatedSlate,
                            border = BorderStroke(1.dp, BorderSubtle),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(8.dp)),
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                OpenVirtualKeyboardPanel(
                    strings = strings,
                    numericOnly = false,
                    onCharInput = { query += it },
                    onBackspace = { if (query.isNotEmpty()) query = query.dropLast(1) },
                    onClear = { query = "" },
                    onSubmitDone = { showOpenKeyboard = false },
                    onHideKeyboard = { showOpenKeyboard = false },
                )
            }
        }

        if (!searchByPeople) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 140.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                gridItemsIndexed(filteredItems, key = { idx, item -> "search_res_${item.id}_$idx" }) { _, item ->
                    MediaPosterCard(
                        item = item,
                        isFavorite = item.id in favoriteIds,
                        isWatched = item.id in watchedIds,
                        onClick = {
                            if (item.type == MediaType.LIVE) onPlayLiveChannel(item)
                            else onSelectMedia(item.id)
                        },
                        onToggleFavorite = { onToggleFavorite(item.id) },
                        cardWidth = null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                itemsIndexed(peopleList, key = { idx, p -> "person_${p.first}_$idx" }) { _, (name, isDirector, count) ->
                    val displayName = LocalMetadataTranslator.translateBilingualName(name, strings.isArabic)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusHighlight(MaterialTheme.shapes.medium)
                            .clickable { onSelectPerson(name, isDirector) }
                            .testTag("person_row_$name"),
                        colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                        border = BorderStroke(1.dp, BorderSubtle),
                        shape = MaterialTheme.shapes.medium,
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
                                Text(displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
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

    if (showUnifiedFilterModal) {
        UnifiedFilterModal(
            strings = strings,
            showMediaTypeFilter = true,
            selectedMediaType = selectedMediaTypeFilter,
            onSelectMediaType = { selectedMediaTypeFilter = it },
            selectedOrigin = selectedOrigin,
            onSelectOrigin = { selectedOrigin = it },
            selectedGenre = selectedGenre,
            onSelectGenre = {
                selectedGenre = it
                if (it != "ALL") onRecordInterest(it)
            },
            selectedYear = selectedYearFilter,
            onSelectYear = { selectedYearFilter = it },
            minRating = minRating,
            onSelectMinRating = { minRating = it },
            showSortAndQuick = false,
            quickFilter = CatalogQuickFilter.ALL,
            onSelectQuickFilter = {},
            sortMode = CatalogSortMode.SERVER_ORDER,
            onSelectSortMode = {},
            onResetAll = {
                selectedMediaTypeFilter = null
                selectedOrigin = OriginRegion.ALL
                selectedGenre = "ALL"
                selectedYearFilter = "ALL"
                minRating = 0.0
            },
            onDismiss = { showUnifiedFilterModal = false },
        )
    }
}
