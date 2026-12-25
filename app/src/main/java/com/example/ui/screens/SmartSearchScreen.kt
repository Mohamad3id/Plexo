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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import coil.compose.AsyncImage
import com.example.ai.GeminiMatchedRecommendation
import com.example.ai.SmartAudioPreference
import com.example.ai.SmartEraPreference
import com.example.ai.SmartSearchPreferences
import com.example.data.network.ImdbArabicMetadataFetcher
import com.example.data.translation.LocalMetadataTranslator
import com.example.data.translation.LocalMetadataTranslator.Companion.PreparedCatalogSearchIndex
import com.example.data.translation.LocalMetadataTranslator.Companion.PreparedPersonDoc
import com.example.localization.PlexoStrings
import com.example.model.CatalogQuickFilter
import com.example.model.CatalogSortMode
import com.example.model.CategoryOrderHelper
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.OriginRegion
import com.example.ui.components.AquaButton
import com.example.ui.components.AquaStyle
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.OpenVirtualKeyboardPanel
import com.example.ui.components.TvOkTextField
import com.example.ui.components.UnifiedFilterModal
import com.example.ui.components.tvFocusHighlight
import com.example.ui.state.SmartSearchCursorState
import com.example.ui.state.rememberOneShotFocusRestorer
import com.example.ui.state.rememberPageFocus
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
import com.example.viewmodel.AiChatMessageUi
import com.example.viewmodel.AiSearchChatUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartSearchScreen(
    strings: PlexoStrings,
    catalog: List<MediaItem>,
    favoriteIds: Set<String>,
    watchedIds: Set<String> = emptySet(),
    precomputedIndex: PreparedCatalogSearchIndex? = null,
    initialTypeFilter: MediaType? = null,
    cursorState: SmartSearchCursorState = remember(initialTypeFilter) {
        SmartSearchCursorState().apply { selectedMediaTypeFilter = initialTypeFilter }
    },
    aiChatState: AiSearchChatUiState = AiSearchChatUiState(),
    onSendAiMessage: (String) -> Unit = {},
    onRunGuidedSmartSearch: (SmartSearchPreferences) -> Unit = { prefs ->
        onSendAiMessage(prefs.toReadableSummary(strings.isArabic))
    },
    onResetAiChat: () -> Unit = {},
    voiceSearchTriggerNonce: Int = 0,
    onWarmUpActors: () -> Unit = {},
    onBack: () -> Unit = {},
    onSelectMedia: (String) -> Unit,
    onPlayLiveChannel: (MediaItem) -> Unit = {},
    onSelectPerson: (String, Boolean) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRecordInterest: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val searchFocusRequester = remember { FocusRequester() }

    val (restoreFocusKey, targetFocusRequester) = rememberOneShotFocusRestorer(
        sessionKey = "smart_search_${cursorState.searchByPeople}",
        savedFocusKey = cursorState.lastFocusedKey,
        defaultFocusKey = "smart_search_input",
    )
    val rememberSearchFocus: (String) -> Unit = { key ->
        cursorState.lastFocusedKey = key
    }

    val isChannelsOnly = initialTypeFilter == MediaType.LIVE
    val isMoviesOnly = initialTypeFilter == MediaType.MOVIE
    val isSeriesOnly = initialTypeFilter == MediaType.SERIES
    val isTypeLocked = initialTypeFilter != null
    val query = cursorState.query
    var voiceStatusMessage by remember { mutableStateOf<String?>(null) }
    var isListeningVoice by remember { mutableStateOf(false) }
    val searchByPeople = if (isChannelsOnly) false else cursorState.searchByPeople
    val selectedMediaTypeFilter = initialTypeFilter ?: cursorState.selectedMediaTypeFilter
    val selectedOrigin = if (isChannelsOnly) OriginRegion.ALL else cursorState.selectedOrigin
    val selectedGenre = if (isChannelsOnly) "ALL" else cursorState.selectedGenre
    val selectedYearFilter = if (isChannelsOnly) "ALL" else cursorState.selectedYearFilter
    val minRating = if (isChannelsOnly) 0.0 else cursorState.minRating
    val isAiModeActive = !isTypeLocked && cursorState.useAiChatMode
    var showUnifiedFilterModal by remember { mutableStateOf(false) }
    var showAiFilterPanel by remember { mutableStateOf(false) }
    var aiActiveFilterCount by remember { mutableStateOf(0) }
    var showOpenKeyboard by remember { mutableStateOf(false) }

    LaunchedEffect(initialTypeFilter) {
        cursorState.selectedMediaTypeFilter = initialTypeFilter
        cursorState.useAiChatMode = initialTypeFilter == null
        if (initialTypeFilter == MediaType.LIVE) {
            cursorState.searchByPeople = false
        }
    }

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
                if (isAiModeActive) {
                    cursorState.aiInputDraft = ""
                    onSendAiMessage(spoken)
                } else {
                    cursorState.query = spoken
                }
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
                    if (cursorState.useAiChatMode) {
                        cursorState.aiInputDraft = ""
                        onSendAiMessage(spoken)
                    } else {
                        cursorState.query = spoken
                    }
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
                    if (cursorState.useAiChatMode) {
                        cursorState.aiInputDraft = partial
                    } else {
                        cursorState.query = partial
                    }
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
                "جهاز التلفاز لا يحتوي على خدمة البحث الصوتي؛ تم فتح لوحة المفاتيح للبحث."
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

    LaunchedEffect(isChannelsOnly) {
        if (!isChannelsOnly) {
            onWarmUpActors()
        }
    }

    var fallbackIndex by remember { mutableStateOf<PreparedCatalogSearchIndex?>(null) }
    val activeSearchIndex = remember(precomputedIndex, fallbackIndex, catalog.size) {
        val currentFallback = fallbackIndex
        when {
            precomputedIndex != null && precomputedIndex.sourceCount == catalog.size -> precomputedIndex
            currentFallback != null && currentFallback.sourceCount == catalog.size -> currentFallback
            else -> null
        }
    }

    // Avoid allocating a second duplicate index for huge catalogs while ViewModel's index is already building
    LaunchedEffect(catalog.size, precomputedIndex) {
        if (catalog.isEmpty()) {
            fallbackIndex = null
            return@LaunchedEffect
        }
        val pre = precomputedIndex
        if (pre != null && pre.sourceCount == catalog.size) {
            fallbackIndex = null
            return@LaunchedEffect
        }
        // Only build a local filtered view when precomputedIndex already exists (small slice),
        // or build fresh index only for modest catalogs (< 10k items) to prevent OOM crashes.
        if (pre != null && pre.sourceCount > catalog.size && catalog.size <= 12_000) {
            val catalogSnapshot = catalog
            val created = runCatching {
                withContext(Dispatchers.Default) {
                    val allowedIds = HashSet<String>(catalogSnapshot.size * 2)
                    catalogSnapshot.forEach { allowedIds.add(it.id) }
                    PreparedCatalogSearchIndex(
                        sourceCount = catalogSnapshot.size,
                        docs = pre.docs.filter { it.item.id in allowedIds },
                        people = pre.people,
                    )
                }
            }.getOrNull()
            if (created != null) {
                fallbackIndex = created
            }
            return@LaunchedEffect
        }
        if (pre == null && catalog.size <= 8_000) {
            val catalogSnapshot = catalog
            val created = runCatching {
                withContext(Dispatchers.Default) {
                    LocalMetadataTranslator.prepareCatalogSearchIndex(catalogSnapshot)
                }
            }.getOrNull()
            if (created != null) {
                fallbackIndex = created
            }
        } else {
            fallbackIndex = null
        }
    }

    var filteredItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var peopleList by remember { mutableStateOf<List<PreparedPersonDoc>>(emptyList()) }
    var isSearchingServer by remember { mutableStateOf(false) }
    var searchTriggerNonce by remember { mutableStateOf(0) }
    val executeStartSearch: () -> Unit = {
        showOpenKeyboard = false
        val trimmed = cursorState.query.trim()
        if (trimmed.isNotEmpty()) {
            onRecordInterest(trimmed)
        }
        searchTriggerNonce++
    }

    // Instant single-pass bilingual search: auto-starts when 2+ characters are typed,
    // ranks Arabic-script results first for Arabic queries and Latin/foreign first for foreign queries.
    var lastManualSearchNonce by remember { mutableStateOf(0) }
    LaunchedEffect(
        activeSearchIndex,
        catalog.size,
        query,
        selectedMediaTypeFilter,
        selectedOrigin,
        selectedGenre,
        selectedYearFilter,
        minRating,
        searchByPeople,
        searchTriggerNonce,
    ) {
        val cleanQuery = query.trim()
        val isManualTrigger = searchTriggerNonce != lastManualSearchNonce
        if (isManualTrigger) {
            lastManualSearchNonce = searchTriggerNonce
        }

        // Wait until at least 2 characters are typed for auto-search (manual Start Search always runs).
        if (cleanQuery.length == 1 && !isManualTrigger) {
            isSearchingServer = false
            return@LaunchedEffect
        }

        if (cleanQuery.length >= 2 && !isManualTrigger) {
            delay(180L)
        }

        val indexSnapshot = activeSearchIndex
        val catalogSnapshot = catalog
        isSearchingServer = cleanQuery.length >= 2 && indexSnapshot == null && catalogSnapshot.isNotEmpty()

        val searchPair = runCatching {
            withContext(Dispatchers.Default) {
                val compiledQuery = LocalMetadataTranslator.compileSearchQuery(cleanQuery)
                val queryScript = compiledQuery.script

                val itemsOut = if (!searchByPeople) {
                    if (indexSnapshot != null) {
                        val scored = ArrayList<Triple<MediaItem, Int, Int>>(180)
                        val seenGroups = HashSet<String>(180)
                        for (doc in indexSnapshot.docs) {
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
                                val scriptPriority = LocalMetadataTranslator.itemScriptPriority(item, queryScript)
                                scored.add(Triple(item, score, scriptPriority))
                                if (cleanQuery.isEmpty() && scored.size >= 120) break
                            }
                        }
                        if (cleanQuery.isEmpty()) {
                            scored.map { it.first }
                        } else {
                            scored.sortWith(compareBy<Triple<MediaItem, Int, Int>> { it.third }.thenByDescending { it.second })
                            scored.take(120).map { it.first }
                        }
                    } else {
                        val scored = ArrayList<Triple<MediaItem, Int, Int>>(180)
                        val seenGroups = HashSet<String>(180)
                        for (item in catalogSnapshot) {
                            if (selectedMediaTypeFilter != null && item.type != selectedMediaTypeFilter) continue
                            if (!CategoryOrderHelper.matchesOrigin(item, selectedOrigin)) continue
                            if (!CategoryOrderHelper.matchesGenre(item, selectedGenre)) continue
                            val matchesYear = when (selectedYearFilter) {
                                "2024+" -> item.year >= 2024
                                "2020-2023" -> item.year in 2020..2023
                                "CLASSIC" -> item.year < 2020
                                else -> true
                            }
                            if (!matchesYear || item.rating < minRating) continue
                            if (!compiledQuery.matchesItem(item)) continue
                            if (seenGroups.add(item.groupKey)) {
                                val scriptPriority = LocalMetadataTranslator.itemScriptPriority(item, queryScript)
                                val quickScore = when {
                                    cleanQuery.isEmpty() -> 1
                                    item.title.startsWith(cleanQuery, ignoreCase = true) -> 600
                                    item.title.contains(cleanQuery, ignoreCase = true) -> 350
                                    else -> 120
                                }
                                scored.add(Triple(item, quickScore, scriptPriority))
                                if (scored.size >= 240 && cleanQuery.isNotEmpty()) break
                                if (cleanQuery.isEmpty() && scored.size >= 120) break
                            }
                        }
                        if (cleanQuery.isEmpty()) {
                            scored.map { it.first }
                        } else {
                            scored.sortWith(compareBy<Triple<MediaItem, Int, Int>> { it.third }.thenByDescending { it.second })
                            scored.take(120).map { it.first }
                        }
                    }
                } else {
                    emptyList()
                }

                val peopleOut = if (!isChannelsOnly && indexSnapshot != null) {
                    val scoredPeople = ArrayList<Triple<PreparedPersonDoc, Int, Int>>(64)
                    for (person in indexSnapshot.people) {
                        if (selectedMediaTypeFilter != null && selectedMediaTypeFilter !in person.mediaTypes) continue
                        val score = compiledQuery.scorePerson(person)
                        if (score > 0) {
                            val scriptPriority = LocalMetadataTranslator.personScriptPriority(person.rawName, queryScript)
                            scoredPeople.add(Triple(person, score, scriptPriority))
                            if (cleanQuery.isEmpty() && scoredPeople.size >= 60) break
                        }
                    }
                    if (cleanQuery.isEmpty()) {
                        scoredPeople.map { it.first }
                    } else {
                        scoredPeople.sortWith(compareBy<Triple<PreparedPersonDoc, Int, Int>> { it.third }.thenByDescending { it.second })
                        scoredPeople.take(60).map { it.first }
                    }
                } else {
                    emptyList()
                }
                itemsOut to peopleOut
            }
        }.getOrElse { emptyList<MediaItem>() to emptyList() }

        val matchedItems = searchPair.first
        val matchedPeople = searchPair.second
        filteredItems = matchedItems
        peopleList = matchedPeople
        isSearchingServer = false

        // Live online IMDb/Wikipedia title & actor cross-resolution when local quick-search hits < 3 items
        if (!searchByPeople && cleanQuery.length >= 3 && matchedItems.size < 3 && catalogSnapshot.isNotEmpty() && selectedMediaTypeFilter != MediaType.LIVE) {
            delay(180)
            isSearchingServer = true
            val onlineCandidates = kotlinx.coroutines.withTimeoutOrNull(2_200L) {
                runCatching {
                    ImdbArabicMetadataFetcher.searchSmartCinemaTitles(cleanQuery, selectedMediaTypeFilter)
                }.getOrDefault(emptyList())
            }.orEmpty()
            if (onlineCandidates.isNotEmpty()) {
                val boosted = runCatching {
                    withContext(Dispatchers.Default) {
                        val queryScript = LocalMetadataTranslator.detectQueryScript(cleanQuery)
                        val existingIds = HashSet<String>(matchedItems.size * 2)
                        val existingGroups = HashSet<String>(matchedItems.size * 2)
                        matchedItems.forEach {
                            existingIds.add(it.id)
                            existingGroups.add(it.groupKey)
                        }
                        val normalizedOnlineTitles = onlineCandidates
                            .map { ImdbArabicMetadataFetcher.cleanMediaQueryTitle(it.title).lowercase() }
                            .filter { it.length >= 3 }
                        val extras = ArrayList<MediaItem>(24)
                        for (item in catalogSnapshot) {
                            if (item.id in existingIds || item.groupKey in existingGroups) continue
                            if (selectedMediaTypeFilter != null && item.type != selectedMediaTypeFilter) continue
                            if (item.type == MediaType.LIVE) continue
                            val cleanT = ImdbArabicMetadataFetcher.cleanMediaQueryTitle(item.originalTitle.ifBlank { item.title }).lowercase()
                            val cleanAlt = ImdbArabicMetadataFetcher.cleanMediaQueryTitle(item.title).lowercase()
                            val hitsOnline = normalizedOnlineTitles.any { cand ->
                                cleanT == cand || cleanAlt == cand ||
                                    (cand.length >= 5 && (cleanT.contains(cand) || cleanAlt.contains(cand)))
                            }
                            if (hitsOnline && existingGroups.add(item.groupKey)) {
                                extras.add(item)
                                if (extras.size >= 24) break
                            }
                        }
                        if (extras.isEmpty()) {
                            matchedItems
                        } else {
                            (matchedItems + extras)
                                .sortedWith(compareBy { LocalMetadataTranslator.itemScriptPriority(it, queryScript) })
                                .take(120)
                        }
                    }
                }.getOrDefault(matchedItems)
                filteredItems = boosted
            }
            isSearchingServer = false
        }
    }

    val activeFilterCount = remember(isTypeLocked, selectedMediaTypeFilter, selectedOrigin, selectedGenre, selectedYearFilter, minRating) {
        var c = 0
        if (!isTypeLocked && selectedMediaTypeFilter != null) c++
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
        // Compact Unified Search Top Bar: Back + Mode Tabs + Contextual Reset / Filter Action
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ElevatedSlate)
                    .rememberPageFocus("smart_search_back", restoreFocusKey, targetFocusRequester, rememberSearchFocus)
                    .tvFocusHighlight(CircleShape)
                    .testTag("smart_search_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = strings.backLabel,
                    tint = TextPrimary,
                )
            }

            val headerLabel: String
            val badgeAccent: Color
            val headerIcon: androidx.compose.ui.graphics.vector.ImageVector
            val headerTag: String
            when {
                isChannelsOnly -> {
                    headerLabel = strings.channelSearchOnlyTitle
                    badgeAccent = ElectricSky
                    headerIcon = Icons.Default.Search
                    headerTag = "channel_search_only_badge"
                }
                isMoviesOnly -> {
                    headerLabel = strings.moviesSearchOnlyTitle
                    badgeAccent = PlexoCrimson
                    headerIcon = Icons.Default.Search
                    headerTag = "movies_search_only_badge"
                }
                isSeriesOnly -> {
                    headerLabel = strings.seriesSearchOnlyTitle
                    badgeAccent = RoyalGold
                    headerIcon = Icons.Default.Search
                    headerTag = "series_search_only_badge"
                }
                else -> {
                    headerLabel = strings.smartSearchShortLabel
                    badgeAccent = RoyalGold
                    headerIcon = Icons.Default.AutoAwesome
                    headerTag = "smart_search_title_badge"
                }
            }
            Surface(
                color = badgeAccent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, badgeAccent.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(headerTag),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = headerIcon,
                        contentDescription = null,
                        tint = badgeAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = headerLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = badgeAccent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (isAiModeActive) {
                if (aiChatState.messages.isNotEmpty()) {
                    AquaButton(
                        onClick = onResetAiChat,
                        style = AquaStyle.AMBER,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ai_search_reset_button"),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = strings.aiSearchResetChat, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.aiSearchResetChat, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                }
                AquaButton(
                    onClick = { showAiFilterPanel = !showAiFilterPanel },
                    style = if (showAiFilterPanel || aiActiveFilterCount > 0) AquaStyle.CORAL else AquaStyle.LAGOON,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .rememberPageFocus("smart_filter_toggle", restoreFocusKey, targetFocusRequester, rememberSearchFocus)
                        .testTag("smart_search_filter_toggle_button"),
                ) {
                    Icon(Icons.Default.FilterList, contentDescription = strings.filterToggleLabel, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (aiActiveFilterCount > 0) "${strings.filterToggleLabel} ($aiActiveFilterCount)" else strings.filterToggleLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                    )
                }
            } else if (!isChannelsOnly && !searchByPeople) {
                AquaButton(
                    onClick = { showUnifiedFilterModal = true },
                    style = if (activeFilterCount > 0) AquaStyle.CORAL else AquaStyle.LAGOON,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .rememberPageFocus("search_filter_btn", restoreFocusKey, targetFocusRequester, rememberSearchFocus)
                        .testTag("search_unified_filter_button"),
                ) {
                    Icon(Icons.Default.FilterList, contentDescription = strings.filterToggleLabel, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (activeFilterCount > 0) "${strings.filterToggleLabel} ($activeFilterCount)" else strings.filterToggleLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                    )
                }
            }
        }

        if (isAiModeActive) {
            GeminiAiSearchConversationPane(
                strings = strings,
                aiChatState = aiChatState,
                inputDraft = cursorState.aiInputDraft,
                onInputDraftChange = { cursorState.aiInputDraft = it },
                showOpenKeyboard = showOpenKeyboard,
                onToggleKeyboard = { showOpenKeyboard = !showOpenKeyboard },
                isListeningVoice = isListeningVoice,
                voiceStatusMessage = voiceStatusMessage,
                onLaunchVoice = launchVoiceSearch,
                chatListState = cursorState.chatListState,
                showGuidedPanel = showAiFilterPanel,
                onCloseGuidedPanel = { showAiFilterPanel = false },
                onActiveFilterCountChanged = { aiActiveFilterCount = it },
                onSendPrompt = { prompt ->
                    cursorState.aiInputDraft = ""
                    showOpenKeyboard = false
                    showAiFilterPanel = false
                    onSendAiMessage(prompt)
                },
                onRunGuidedSearch = { prefs ->
                    cursorState.aiInputDraft = ""
                    showOpenKeyboard = false
                    showAiFilterPanel = false
                    onRunGuidedSmartSearch(prefs)
                },
                onSelectCatalogItem = { item ->
                    if (item.type == MediaType.LIVE) onPlayLiveChannel(item)
                    else onSelectMedia(item.id)
                },
                onFallbackSearchServer = { titleQuery ->
                    onSendAiMessage(titleQuery)
                },
                modifier = Modifier.weight(1f),
            )
        } else {
        // Streamlined Search Bar: Input + Clear + Keyboard + Mic + Start Search button
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
            val isWideBar = maxWidth >= 560.dp
            val searchHint = when {
                isChannelsOnly -> strings.channelSearchOnlyHint
                isMoviesOnly -> strings.moviesSearchOnlyHint
                isSeriesOnly -> strings.seriesSearchOnlyHint
                else -> strings.smartSearchHint
            }
            val startSearchButton: @Composable (Modifier) -> Unit = { btnModifier ->
                AquaButton(
                    onClick = executeStartSearch,
                    style = AquaStyle.OCEAN,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = btnModifier
                        .heightIn(min = 48.dp)
                        .rememberPageFocus("start_search_button", restoreFocusKey, targetFocusRequester, rememberSearchFocus)
                        .testTag("start_search_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = strings.startSearchAction,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.startSearchAction,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TvOkTextField(
                        value = query,
                        onValueChange = { cursorState.query = it },
                        label = searchHint,
                        strings = strings,
                        leadingIcon = Icons.Default.Search,
                        isTargetActive = showOpenKeyboard,
                        useOpenVirtualKeyboard = showOpenKeyboard,
                        focusRequester = if (restoreFocusKey == "smart_search_input") targetFocusRequester else searchFocusRequester,
                        testTag = "smart_search_input",
                        modifier = Modifier
                            .weight(1f)
                            .rememberPageFocus("smart_search_input", restoreFocusKey, targetFocusRequester, rememberSearchFocus),
                    )

                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                cursorState.query = ""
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

                    if (isWideBar) {
                        startSearchButton(Modifier)
                    }
                }
                if (!isWideBar) {
                    startSearchButton(Modifier.fillMaxWidth())
                }
            }
        }

        if (query.trim().length == 1) {
            Text(
                text = if (strings.isArabic) "اكتب حرفين على الأقل ليبدأ البحث تلقائياً..." else "Type at least 2 characters to start searching...",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricSky,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .testTag("search_two_char_hint"),
            )
        }

        if (!voiceStatusMessage.isNullOrBlank()) {
            Text(
                text = voiceStatusMessage.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = RoyalGold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
            )
        }

        // Filters are intentionally tucked inside the top-bar Filter button to keep the search view clean.
        // Open Virtual Keyboard Panel (for TV Remotes & non-voice search fallback)
        AnimatedVisibility(visible = showOpenKeyboard) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val quickTags = if (isChannelsOnly) {
                    if (strings.isArabic) {
                        listOf("رياضة", "أخبار", "أطفال", "MBC", "beIN", "4K", "HD")
                    } else {
                        listOf("Sports", "News", "Kids", "MBC", "beIN", "4K", "HD")
                    }
                } else if (strings.isArabic) {
                    listOf("أكشن", "دراما", "رعب", "عربي", "هندي", "تركي", "4K")
                } else {
                    listOf("Action", "Drama", "Horror", "Arabic", "4K", "2024")
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(quickTags) { tag ->
                        Surface(
                            onClick = { cursorState.query = tag },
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
                    onCharInput = { cursorState.query += it },
                    onBackspace = { if (cursorState.query.isNotEmpty()) cursorState.query = cursorState.query.dropLast(1) },
                    onClear = { cursorState.query = "" },
                    onSubmitDone = executeStartSearch,
                    onHideKeyboard = { showOpenKeyboard = false },
                )
            }
        }

        if (isSearchingServer) {
            Surface(
                color = ElevatedSlate,
                border = BorderStroke(1.2.dp, RoyalGold.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("smart_search_loading_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(
                        color = RoyalGold,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.searchingServerTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = RoyalGold,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = strings.searchingServerSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (!searchByPeople) {
            if (peopleList.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 2.dp),
                ) {
                    Text(
                        text = if (strings.isArabic) "🎭 الممثلون والمخرجون" else "🎭 Actors & Directors",
                        style = MaterialTheme.typography.labelLarge,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                    )
                    LazyRow(
                        state = cursorState.actorsRowState,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("smart_search_actors_strip"),
                    ) {
                        itemsIndexed(peopleList.take(16), key = { idx, p -> "actor_strip_${p.rawName}_$idx" }) { _, person ->
                            val displayName = person.displayName(strings.isArabic)
                            val actorKey = "search_actor_${person.rawName}"
                            Surface(
                                onClick = { onSelectPerson(person.rawName, person.isDirector) },
                                color = ElevatedSlate,
                                border = BorderStroke(1.dp, if (person.isDirector) RoyalGold.copy(alpha = 0.55f) else PlexoCrimson.copy(alpha = 0.55f)),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .rememberPageFocus(actorKey, restoreFocusKey, targetFocusRequester, rememberSearchFocus)
                                    .tvFocusHighlight(MaterialTheme.shapes.medium)
                                    .testTag("search_actor_chip_${person.rawName}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(if (person.isDirector) RoyalGold.copy(alpha = 0.22f) else PlexoCrimson.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = null,
                                            tint = if (person.isDirector) RoyalGold else PlexoCrimson,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (person.isDirector) {
                                                if (strings.isArabic) "مخرج • ${person.workCount}" else "Director • ${person.workCount}"
                                            } else {
                                                if (strings.isArabic) "ممثل • ${person.workCount}" else "Actor • ${person.workCount}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RoyalGold,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (!isSearchingServer && filteredItems.isEmpty() && catalog.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val emptyText = when {
                        isChannelsOnly -> strings.channelSearchEmpty
                        isMoviesOnly -> strings.smartSearchEmptyMovies
                        isSeriesOnly -> strings.smartSearchEmptySeries
                        else -> strings.noSearchResultsFound
                    }
                    Text(
                        text = emptyText,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary,
                    )
                }
            } else {
                LazyVerticalGrid(
                    state = cursorState.resultsGridState,
                    columns = GridCells.Adaptive(minSize = 140.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    gridItemsIndexed(filteredItems, key = { idx, item -> "search_res_${item.id}_$idx" }) { _, item ->
                        val resKey = "search_res_${item.id}"
                        val credits = remember(item.id, item.cast, item.director, strings.isArabic) {
                            when {
                                item.cast.isNotEmpty() -> {
                                    val stars = item.cast.take(2).joinToString(if (strings.isArabic) "، " else ", ") {
                                        LocalMetadataTranslator.translateBilingualName(it, strings.isArabic).substringBefore(" (")
                                    }
                                    "🎭 $stars"
                                }
                                item.director.isNotBlank() -> {
                                    val dir = LocalMetadataTranslator.translateBilingualName(item.director, strings.isArabic).substringBefore(" (")
                                    "🎬 $dir"
                                }
                                else -> null
                            }
                        }
                        MediaPosterCard(
                            item = item,
                            isFavorite = item.id in favoriteIds,
                            isWatched = item.id in watchedIds,
                            creditsLine = credits,
                            onClick = {
                                if (item.type == MediaType.LIVE) onPlayLiveChannel(item)
                                else onSelectMedia(item.id)
                            },
                            onToggleFavorite = { onToggleFavorite(item.id) },
                            cardWidth = null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .rememberPageFocus(resKey, restoreFocusKey, targetFocusRequester, rememberSearchFocus),
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                state = cursorState.peopleListState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                itemsIndexed(peopleList, key = { idx, p -> "person_${p.rawName}_$idx" }) { _, person ->
                    val displayName = person.displayName(strings.isArabic)
                    val personKey = "search_person_${person.rawName}"
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .rememberPageFocus(personKey, restoreFocusKey, targetFocusRequester, rememberSearchFocus)
                            .tvFocusHighlight(MaterialTheme.shapes.medium)
                            .clickable { onSelectPerson(person.rawName, person.isDirector) }
                            .testTag("person_row_${person.rawName}"),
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
                                    .background(if (person.isDirector) RoyalGold.copy(alpha = 0.2f) else PlexoCrimson.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = if (person.isDirector) RoyalGold else PlexoCrimson,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = if (person.isDirector) {
                                        if (strings.isArabic) "مخرج • ${person.workCount} أعمال في السيرفر" else "Director • ${person.workCount} titles on server"
                                    } else {
                                        if (strings.isArabic) "ممثل • ${person.workCount} أعمال في السيرفر" else "Actor • ${person.workCount} titles on server"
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

    if (showUnifiedFilterModal && !isChannelsOnly) {
        UnifiedFilterModal(
            strings = strings,
            showMediaTypeFilter = !isTypeLocked,
            selectedMediaType = selectedMediaTypeFilter,
            onSelectMediaType = { if (!isTypeLocked) cursorState.selectedMediaTypeFilter = it },
            selectedOrigin = selectedOrigin,
            onSelectOrigin = { cursorState.selectedOrigin = it },
            selectedGenre = selectedGenre,
            onSelectGenre = {
                cursorState.selectedGenre = it
                if (it != "ALL") onRecordInterest(it)
            },
            selectedYear = selectedYearFilter,
            onSelectYear = { cursorState.selectedYearFilter = it },
            minRating = minRating,
            onSelectMinRating = { cursorState.minRating = it },
            showSortAndQuick = false,
            quickFilter = CatalogQuickFilter.ALL,
            onSelectQuickFilter = {},
            sortMode = CatalogSortMode.SERVER_ORDER,
            onSelectSortMode = {},
            onResetAll = {
                cursorState.selectedMediaTypeFilter = initialTypeFilter
                cursorState.selectedOrigin = OriginRegion.ALL
                cursorState.selectedGenre = "ALL"
                cursorState.selectedYearFilter = "ALL"
                cursorState.minRating = 0.0
            },
            onDismiss = { showUnifiedFilterModal = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GeminiAiSearchConversationPane(
    strings: PlexoStrings,
    aiChatState: AiSearchChatUiState,
    inputDraft: String,
    onInputDraftChange: (String) -> Unit,
    showOpenKeyboard: Boolean,
    onToggleKeyboard: () -> Unit,
    isListeningVoice: Boolean,
    voiceStatusMessage: String?,
    onLaunchVoice: () -> Unit,
    chatListState: androidx.compose.foundation.lazy.LazyListState,
    showGuidedPanel: Boolean,
    onCloseGuidedPanel: () -> Unit,
    onActiveFilterCountChanged: (Int) -> Unit,
    onSendPrompt: (String) -> Unit,
    onRunGuidedSearch: (SmartSearchPreferences) -> Unit,
    onSelectCatalogItem: (MediaItem) -> Unit,
    onFallbackSearchServer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var guidedType by remember { mutableStateOf<MediaType?>(null) }
    var guidedOrigin by remember { mutableStateOf(OriginRegion.ALL) }
    var guidedGenre by remember { mutableStateOf("ALL") }
    var guidedAudio by remember { mutableStateOf(SmartAudioPreference.ANY) }
    var guidedEra by remember { mutableStateOf(SmartEraPreference.ANY) }

    val activeFilterCount = remember(guidedType, guidedOrigin, guidedGenre, guidedAudio, guidedEra) {
        var c = 0
        if (guidedType != null) c++
        if (guidedOrigin != OriginRegion.ALL) c++
        if (guidedGenre != "ALL") c++
        if (guidedAudio != SmartAudioPreference.ANY) c++
        if (guidedEra != SmartEraPreference.ANY) c++
        c
    }
    LaunchedEffect(activeFilterCount) {
        onActiveFilterCountChanged(activeFilterCount)
    }

    val anyLabel = if (strings.isArabic) "لا يهم" else "Any"
    val currentGuidedPrefs = remember(guidedType, guidedOrigin, guidedGenre, guidedAudio, guidedEra) {
        SmartSearchPreferences(
            mediaType = guidedType,
            origin = guidedOrigin,
            genre = guidedGenre,
            audio = guidedAudio,
            era = guidedEra,
        )
    }

    LaunchedEffect(aiChatState.messages.size, aiChatState.isLoading, aiChatState.errorMessage) {
        val total = (if (showGuidedPanel) 1 else 0) + aiChatState.messages.size +
            (if (aiChatState.isLoading) 1 else 0) +
            (if (!aiChatState.errorMessage.isNullOrBlank()) 1 else 0)
        if (aiChatState.messages.isNotEmpty() && total > 1) {
            chatListState.animateScrollToItem(total - 1)
        }
    }

    val starterPrompts = remember(strings.isArabic) {
        if (strings.isArabic) {
            listOf(
                "فيلم أجنبي رعب مترجم",
                "مسلسل تركي دراما مدبلج",
                "فيلم آسيوي أكشن تقييم عالي",
                "فيلم عربي كوميدي حديث",
            )
        } else {
            listOf(
                "Foreign horror movie subtitled",
                "Turkish drama series dubbed",
                "Asian action movie high rated",
                "Recent Arabic comedy movie",
            )
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            state = chatListState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("ai_chat_messages_list"),
        ) {
            if (showGuidedPanel) {
                item(key = "ai_guided_wizard") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                        border = BorderStroke(1.2.dp, RoyalGold.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("smart_guided_wizard_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(RoyalGold.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = strings.aiSearchWelcomeTitle,
                                        tint = RoyalGold,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (strings.isArabic) "فلتر البحث الذكي" else "Smart Search Filters",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = RoyalGold,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                    Text(
                                        text = currentGuidedPrefs.toReadableSummary(strings.isArabic),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                OutlinedButton(
                                    onClick = onCloseGuidedPanel,
                                    border = BorderStroke(1.dp, BorderSubtle),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                                        .testTag("smart_guided_toggle_btn"),
                                ) {
                                    Text(
                                        text = if (strings.isArabic) "إخفاء" else "Hide",
                                        color = RoyalGold,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                @Composable
                                fun GuidedRow(
                                    title: String,
                                    content: @Composable () -> Unit,
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            content()
                                        }
                                    }
                                }

                                @Composable
                                fun GuidedChip(
                                    label: String,
                                    selected: Boolean,
                                    accent: Color,
                                    tag: String,
                                    onClick: () -> Unit,
                                ) {
                                    FilterChip(
                                        selected = selected,
                                        onClick = onClick,
                                        label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = accent,
                                            selectedLabelColor = if (accent == PlexoCrimson) Color.White else ObsidianBlack,
                                            containerColor = MidnightSurface,
                                            labelColor = TextSecondary,
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = accent)
                                            .testTag(tag),
                                    )
                                }

                                GuidedRow(if (strings.isArabic) "1) ماذا تريد أن تشاهد؟" else "1) What to watch?") {
                                    GuidedChip(anyLabel, guidedType == null, RoyalGold, "smart_type_any") { guidedType = null }
                                    GuidedChip(if (strings.isArabic) "فيلم" else "Movie", guidedType == MediaType.MOVIE, PlexoCrimson, "smart_type_movie") { guidedType = MediaType.MOVIE }
                                    GuidedChip(if (strings.isArabic) "مسلسل" else "Series", guidedType == MediaType.SERIES, ElectricSky, "smart_type_series") { guidedType = MediaType.SERIES }
                                }

                                GuidedRow(if (strings.isArabic) "2) الإنتاج / المنطقة" else "2) Origin / Region") {
                                    val origins = listOf(
                                        OriginRegion.ALL to anyLabel,
                                        OriginRegion.ARABIC to (if (strings.isArabic) "عربي" else "Arabic"),
                                        OriginRegion.FOREIGN to (if (strings.isArabic) "أجنبي" else "Foreign"),
                                        OriginRegion.ASIAN to (if (strings.isArabic) "آسيوي" else "Asian"),
                                        OriginRegion.TURKISH to (if (strings.isArabic) "تركي" else "Turkish"),
                                        OriginRegion.INDIAN to (if (strings.isArabic) "هندي" else "Indian"),
                                    )
                                    origins.forEach { (orig, label) ->
                                        GuidedChip(label, guidedOrigin == orig, LiveEmerald, "smart_origin_${orig.name.lowercase()}") {
                                            guidedOrigin = orig
                                        }
                                    }
                                }

                                GuidedRow(if (strings.isArabic) "3) التصنيف" else "3) Genre") {
                                    val genres = listOf(
                                        "ALL" to anyLabel,
                                        "horror" to (if (strings.isArabic) "رعب" else "Horror"),
                                        "action" to (if (strings.isArabic) "أكشن" else "Action"),
                                        "drama" to (if (strings.isArabic) "دراما" else "Drama"),
                                        "thriller" to (if (strings.isArabic) "إثارة وغموض" else "Thriller"),
                                        "comedy" to (if (strings.isArabic) "كوميدي" else "Comedy"),
                                        "sci-fi" to (if (strings.isArabic) "خيال علمي" else "Sci-Fi"),
                                        "family" to (if (strings.isArabic) "عائلي" else "Family"),
                                        "romance" to (if (strings.isArabic) "رومانسي" else "Romance"),
                                        "crime" to (if (strings.isArabic) "جريمة" else "Crime"),
                                        "documentary" to (if (strings.isArabic) "وثائقي" else "Documentary"),
                                        "anime" to (if (strings.isArabic) "أنمي" else "Anime"),
                                    )
                                    genres.forEach { (gKey, label) ->
                                        GuidedChip(label, guidedGenre == gKey, RoyalGold, "smart_genre_$gKey") {
                                            guidedGenre = gKey
                                        }
                                    }
                                }

                                GuidedRow(if (strings.isArabic) "4) الترجمة واللغة" else "4) Translation & Audio") {
                                    val audios = listOf(
                                        SmartAudioPreference.ANY to anyLabel,
                                        SmartAudioPreference.SUBTITLED to (if (strings.isArabic) "مترجم" else "Subtitled"),
                                        SmartAudioPreference.DUBBED to (if (strings.isArabic) "مدبلج" else "Dubbed"),
                                        SmartAudioPreference.MULTI_LANG to (if (strings.isArabic) "متعدد اللغات" else "Multi-language"),
                                        SmartAudioPreference.ORIGINAL to (if (strings.isArabic) "أصلي" else "Original"),
                                    )
                                    audios.forEach { (aud, label) ->
                                        GuidedChip(label, guidedAudio == aud, ElectricSky, "smart_audio_${aud.name.lowercase()}") {
                                            guidedAudio = aud
                                        }
                                    }
                                }

                                GuidedRow(if (strings.isArabic) "5) السنة والتقييم" else "5) Era & Rating") {
                                    val eras = listOf(
                                        SmartEraPreference.ANY to anyLabel,
                                        SmartEraPreference.RECENT_2024_PLUS to (if (strings.isArabic) "حديث 2024+" else "2024+"),
                                        SmartEraPreference.YEARS_2020_2023 to "2020–2023",
                                        SmartEraPreference.CLASSIC_PRE_2020 to (if (strings.isArabic) "كلاسيك" else "Classic"),
                                        SmartEraPreference.HIGH_RATED to (if (strings.isArabic) "تقييم عالي +7.5" else "Top Rated 7.5+"),
                                    )
                                    eras.forEach { (er, label) ->
                                        GuidedChip(label, guidedEra == er, LiveEmerald, "smart_era_${er.name.lowercase()}") {
                                            guidedEra = er
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Button(
                                        onClick = {
                                            onRunGuidedSearch(currentGuidedPrefs)
                                            onCloseGuidedPanel()
                                        },
                                        enabled = !aiChatState.isLoading,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = PlexoCrimson,
                                            contentColor = Color.White,
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .tvFocusHighlight(RoundedCornerShape(12.dp), borderColor = RoyalGold)
                                            .testTag("smart_guided_search_go_btn"),
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (strings.isArabic) "اعرض النتائج فوراً" else "Show Results Now",
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            guidedType = null
                                            guidedOrigin = OriginRegion.ALL
                                            guidedGenre = "ALL"
                                            guidedAudio = SmartAudioPreference.ANY
                                            guidedEra = SmartEraPreference.ANY
                                        },
                                        border = BorderStroke(1.dp, BorderSubtle),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                                            .testTag("smart_guided_reset_btn"),
                                    ) {
                                        Text(if (strings.isArabic) "تصفير" else "Reset", color = TextSecondary)
                                    }
                                }

                                if (aiChatState.messages.isEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        starterPrompts.forEachIndexed { idx, promptText ->
                                            Surface(
                                                onClick = { onSendPrompt(promptText) },
                                                color = MidnightSurface,
                                                border = BorderStroke(1.dp, BorderSubtle),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .tvFocusHighlight(RoundedCornerShape(12.dp), borderColor = RoyalGold)
                                                    .testTag("ai_starter_prompt_$idx"),
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                    contentAlignment = Alignment.CenterStart,
                                                ) {
                                                    Text(
                                                        text = promptText,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = TextPrimary,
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
            }

            if (!showGuidedPanel && aiChatState.messages.isEmpty()) {
                item(key = "ai_empty_welcome") {
                    Surface(
                        color = ElevatedSlate.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.42f)),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("smart_search_welcome_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = RoyalGold,
                                    modifier = Modifier.size(26.dp),
                                )
                                Text(
                                    text = strings.aiSearchWelcomeTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = RoyalGold,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                            Text(
                                text = strings.aiSearchWelcomeSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                starterPrompts.forEachIndexed { idx, promptText ->
                                    Surface(
                                        onClick = { onSendPrompt(promptText) },
                                        color = MidnightSurface,
                                        border = BorderStroke(1.dp, BorderSubtle),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .tvFocusHighlight(RoundedCornerShape(12.dp), borderColor = RoyalGold)
                                            .testTag("ai_starter_prompt_$idx"),
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.CenterStart,
                                        ) {
                                            Text(
                                                text = promptText,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = TextPrimary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            items(aiChatState.messages, key = { it.id }) { msg ->
                AiChatMessageBubble(
                    strings = strings,
                    message = msg,
                    onSelectCatalogItem = onSelectCatalogItem,
                    onFallbackSearchServer = onFallbackSearchServer,
                )
            }

            if (aiChatState.isLoading) {
                item(key = "ai_loading_indicator") {
                    Surface(
                        color = ElevatedSlate,
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_search_loading"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(
                                color = RoyalGold,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = strings.aiSearchThinkingLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = RoyalGold,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            if (!aiChatState.errorMessage.isNullOrBlank()) {
                item(key = "ai_error_banner") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = PlexoCrimson.copy(alpha = 0.16f)),
                        border = BorderStroke(1.dp, PlexoCrimson),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_search_error"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = PlexoCrimson,
                                )
                                Text(
                                    text = aiChatState.errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (!aiChatState.lastFailedPrompt.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = { onSendPrompt(aiChatState.lastFailedPrompt) },
                                    border = BorderStroke(1.dp, RoyalGold),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                                        .testTag("ai_search_retry_button"),
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (strings.isArabic) "إعادة المحاولة" else "Retry", color = RoyalGold)
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = showOpenKeyboard) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                OpenVirtualKeyboardPanel(
                    strings = strings,
                    numericOnly = false,
                    onCharInput = { onInputDraftChange(inputDraft + it) },
                    onBackspace = { if (inputDraft.isNotEmpty()) onInputDraftChange(inputDraft.dropLast(1)) },
                    onClear = { onInputDraftChange("") },
                    onSubmitDone = {
                        if (inputDraft.isNotBlank() && !aiChatState.isLoading) {
                            onSendPrompt(inputDraft)
                        } else {
                            onToggleKeyboard()
                        }
                    },
                    onHideKeyboard = onToggleKeyboard,
                )
            }
        }

        if (!voiceStatusMessage.isNullOrBlank()) {
            Text(
                text = voiceStatusMessage,
                style = MaterialTheme.typography.labelSmall,
                color = RoyalGold,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
            )
        }

        Surface(
            color = MidnightSurface,
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier.fillMaxWidth(),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                val isWideAiBar = maxWidth >= 560.dp
                val aiStartSearchButton: @Composable (Modifier) -> Unit = { btnModifier ->
                    AquaButton(
                        onClick = { onSendPrompt(inputDraft) },
                        enabled = inputDraft.isNotBlank() && !aiChatState.isLoading,
                        style = AquaStyle.CORAL,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = btnModifier
                            .heightIn(min = 48.dp)
                            .testTag("ai_search_send_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = strings.startSearchAction,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.startSearchAction,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TvOkTextField(
                            value = inputDraft,
                            onValueChange = onInputDraftChange,
                            label = strings.aiSearchInputHint,
                            strings = strings,
                            leadingIcon = Icons.Default.AutoAwesome,
                            isTargetActive = showOpenKeyboard,
                            useOpenVirtualKeyboard = showOpenKeyboard,
                            testTag = "ai_search_input",
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onToggleKeyboard,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (showOpenKeyboard) PlexoCrimson else ElevatedSlate)
                                .tvFocusHighlight(CircleShape)
                                .testTag("ai_search_keyboard_toggle"),
                        ) {
                            Icon(
                                imageVector = if (showOpenKeyboard) Icons.Default.KeyboardHide else Icons.Default.Keyboard,
                                contentDescription = strings.openKeyboardLabel,
                                tint = if (showOpenKeyboard) Color.White else RoyalGold,
                            )
                        }
                        IconButton(
                            onClick = onLaunchVoice,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (isListeningVoice) PlexoCrimson else ElevatedSlate)
                                .tvFocusHighlight(CircleShape)
                                .testTag("ai_search_voice_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = strings.voiceSearchLabel,
                                tint = if (isListeningVoice) Color.White else PlexoCrimson,
                            )
                        }
                        if (isWideAiBar) {
                            aiStartSearchButton(Modifier)
                        }
                    }
                    if (!isWideAiBar) {
                        aiStartSearchButton(Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun AiChatMessageBubble(
    strings: PlexoStrings,
    message: AiChatMessageUi,
    onSelectCatalogItem: (MediaItem) -> Unit,
    onFallbackSearchServer: (String) -> Unit,
) {
    if (message.isUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            Surface(
                color = PlexoCrimson.copy(alpha = 0.90f),
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .testTag("ai_chat_user_${message.id}"),
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_chat_model_${message.id}"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                color = ElevatedSlate,
                border = BorderStroke(1.dp, BorderSubtle),
                shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (message.isPlaceholder) {
                        Surface(
                            color = RoyalGold.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = strings.aiSearchPlaceholderBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = RoyalGold,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(20.dp),
                        )
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            message.recommendations.forEachIndexed { idx, recMatch ->
                AiRecommendationCard(
                    strings = strings,
                    matchedRec = recMatch,
                    onSelectCatalogItem = onSelectCatalogItem,
                    onFallbackSearchServer = onFallbackSearchServer,
                    testTag = "ai_rec_card_${message.id}_$idx",
                )
            }
        }
    }
}

@Composable
private fun AiRecommendationCard(
    strings: PlexoStrings,
    matchedRec: GeminiMatchedRecommendation,
    onSelectCatalogItem: (MediaItem) -> Unit,
    onFallbackSearchServer: (String) -> Unit,
    testTag: String,
) {
    val rec = matchedRec.recommendation
    val catalogItem = matchedRec.matchedCatalogItem

    Card(
        colors = CardDefaults.cardColors(containerColor = MidnightSurface),
        border = BorderStroke(
            width = 1.dp,
            color = if (catalogItem != null) LiveEmerald.copy(alpha = 0.7f) else BorderSubtle,
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (catalogItem != null) {
                    Modifier
                        .tvFocusHighlight(RoundedCornerShape(14.dp), borderColor = LiveEmerald)
                        .clickable { onSelectCatalogItem(catalogItem) }
                } else {
                    Modifier
                },
            )
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            if (catalogItem != null && catalogItem.posterUrl.isNotBlank()) {
                AsyncImage(
                    model = catalogItem.posterUrl,
                    contentDescription = rec.title,
                    modifier = Modifier
                        .width(72.dp)
                        .height(104.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ElevatedSlate),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val displayTitle = if (rec.alternateTitle.isNotBlank() && rec.alternateTitle != rec.title) {
                        if (strings.isArabic) "${rec.alternateTitle} (${rec.title})" else "${rec.title} (${rec.alternateTitle})"
                    } else {
                        rec.title
                    }
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    if (rec.year > 1900) {
                        Surface(color = ElevatedSlate, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = rec.year.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                val metaLine = buildList {
                    add(
                        if (rec.mediaType == "SERIES") {
                            if (strings.isArabic) "مسلسل" else "Series"
                        } else {
                            if (strings.isArabic) "فيلم" else "Movie"
                        },
                    )
                    if (rec.genres.isNotBlank()) add(rec.genres)
                    if (rec.ratingHint.isNotBlank()) add("★ ${rec.ratingHint}")
                }.joinToString(" • ")

                if (metaLine.isNotBlank()) {
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.labelMedium,
                        color = RoyalGold,
                    )
                }
                if (rec.actors.isNotBlank()) {
                    Text(
                        text = "🎭 ${rec.actors}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (rec.reason.isNotBlank()) {
                    Text(
                        text = rec.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary.copy(alpha = 0.9f),
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (catalogItem != null) {
                        Button(
                            onClick = { onSelectCatalogItem(catalogItem) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LiveEmerald,
                                contentColor = ObsidianBlack,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = RoyalGold),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.aiSearchMatchedOnServer, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = { onFallbackSearchServer(rec.title) },
                        border = BorderStroke(1.dp, BorderSubtle),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(RoundedCornerShape(10.dp)),
                    ) {
                        Text(strings.aiSearchSearchServerBtn, color = RoyalGold)
                    }
                }
            }
        }
    }
}

