package com.example.ui.state

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import com.example.model.CatalogQuickFilter
import com.example.model.CatalogSortMode
import com.example.model.MediaType
import com.example.model.OriginRegion
import com.example.model.SportCategory
import kotlinx.coroutines.delay

/**
 * Captures the saved focus key ONCE per screen entry ([sessionKey]) so restoring focus
 * never fights subsequent D-pad navigation while active on the screen.
 */
@Composable
fun rememberOneShotFocusRestorer(
    sessionKey: Any?,
    savedFocusKey: String?,
    defaultFocusKey: String? = null,
    isReady: Boolean = true,
): Pair<String?, FocusRequester> {
    val entryRestoreKey = remember(sessionKey) { savedFocusKey ?: defaultFocusKey }
    val restoreFocusRequester = remember(sessionKey, entryRestoreKey) { FocusRequester() }
    var restored by remember(sessionKey, entryRestoreKey) { mutableStateOf(false) }

    LaunchedEffect(sessionKey, entryRestoreKey, isReady) {
        if (!restored && isReady && entryRestoreKey != null) {
            val retryDelays = longArrayOf(55L, 80L, 100L, 120L, 140L)
            for (waitMs in retryDelays) {
                delay(waitMs)
                val focused = runCatching { restoreFocusRequester.requestFocus() }.isSuccess
                if (focused) {
                    restored = true
                    break
                }
            }
            restored = true
        }
    }
    return entryRestoreKey to restoreFocusRequester
}

fun Modifier.rememberPageFocus(
    key: String,
    restoreTargetKey: String?,
    restoreFocusRequester: FocusRequester,
    onFocused: (String) -> Unit,
): Modifier = this
    .let { if (restoreTargetKey == key) it.focusRequester(restoreFocusRequester) else it }
    .onFocusChanged { if (it.isFocused || it.hasFocus) onFocused(key) }

@Stable
class HomeCursorState {
    val listState = LazyListState()
    val continueRowState = LazyListState()
    val pickedMoviesRowState = LazyListState()
    val pickedSeriesRowState = LazyListState()
    val favRowState = LazyListState()
    var heroIndex by mutableIntStateOf(0)
    var selectedSportCategory by mutableStateOf<SportCategory?>(null)
    var selectedSportsWindow by mutableStateOf<Int?>(null)
    var selectedTournamentLeague by mutableStateOf("ALL")
    var lastFocusedKey by mutableStateOf<String?>(null)

    fun reset() {
        heroIndex = 0
        selectedSportCategory = null
        selectedSportsWindow = null
        selectedTournamentLeague = "ALL"
        lastFocusedKey = null
    }
}

@Stable
class CatalogCursorState(defaultShowSideCategories: Boolean = true) {
    val gridState = LazyGridState()
    val bouquetsListState = LazyListState()
    val favRowState = LazyListState()
    val latestRowState = LazyListState()
    var showSideCategories by mutableStateOf(defaultShowSideCategories)
    var sortMode by mutableStateOf(CatalogSortMode.LATEST_ADDED)
    var quickFilter by mutableStateOf(CatalogQuickFilter.ALL)
    var originFilter by mutableStateOf(OriginRegion.ALL)
    var genreFilter by mutableStateOf("ALL")
    var yearFilter by mutableStateOf("ALL")
    var minRating by mutableDoubleStateOf(0.0)
    var lastFocusedKey by mutableStateOf<String?>(null)

    fun reset(defaultShowSideCategories: Boolean = true) {
        showSideCategories = defaultShowSideCategories
        sortMode = CatalogSortMode.LATEST_ADDED
        quickFilter = CatalogQuickFilter.ALL
        originFilter = OriginRegion.ALL
        genreFilter = "ALL"
        yearFilter = "ALL"
        minRating = 0.0
        lastFocusedKey = null
    }
}

@Stable
class LiveTvCursorState {
    val bouquetListState = LazyListState()
    val channelListState = LazyListState()
    var showListsOverlay by mutableStateOf(true)
    var hasInitializedScroll by mutableStateOf(false)
    var lastFocusedKey by mutableStateOf<String?>(null)

    fun reset() {
        showListsOverlay = true
        hasInitializedScroll = false
        lastFocusedKey = null
    }
}

@Stable
class FavoritesCursorState {
    var selectedFilterName by mutableStateOf("ALL")
    val allListState = LazyListState()
    val liveListState = LazyListState()
    val moviesRowState = LazyListState()
    val seriesRowState = LazyListState()
    val gridState = LazyGridState()
    var lastFocusedKey by mutableStateOf<String?>(null)

    fun reset() {
        selectedFilterName = "ALL"
        lastFocusedKey = null
    }
}

@Stable
class SmartSearchCursorState {
    var useAiChatMode by mutableStateOf(true)
    var query by mutableStateOf("")
    var aiInputDraft by mutableStateOf("")
    var searchByPeople by mutableStateOf(false)
    var selectedMediaTypeFilter by mutableStateOf<MediaType?>(null)
    var selectedOrigin by mutableStateOf(OriginRegion.ALL)
    var selectedGenre by mutableStateOf("ALL")
    var selectedYearFilter by mutableStateOf("ALL")
    var minRating by mutableDoubleStateOf(0.0)
    val resultsGridState = LazyGridState()
    val peopleListState = LazyListState()
    val actorsRowState = LazyListState()
    val chatListState = LazyListState()
    var lastFocusedKey by mutableStateOf<String?>(null)

    fun reset(initialType: MediaType? = null) {
        useAiChatMode = initialType != MediaType.LIVE
        query = ""
        aiInputDraft = ""
        searchByPeople = false
        selectedMediaTypeFilter = initialType
        selectedOrigin = OriginRegion.ALL
        selectedGenre = "ALL"
        selectedYearFilter = "ALL"
        minRating = 0.0
        lastFocusedKey = null
    }
}

@Stable
class SettingsCursorState {
    var activeSectionName by mutableStateOf<String?>(null)
    val dashboardListState = LazyListState()
    val sectionListState = LazyListState()
    var lastDashboardFocusedKey by mutableStateOf<String?>(null)
    val sectionFocusedKeys = mutableStateMapOf<String, String>()

    fun reset() {
        activeSectionName = null
        lastDashboardFocusedKey = null
        sectionFocusedKeys.clear()
    }
}

@Stable
class MediaDetailCursorEntry {
    val listState = LazyListState()
    var lastFocusedKey by mutableStateOf<String?>(null)
    var selectedSeason by mutableStateOf<Int?>(null)
    var selectedEpisodeId by mutableStateOf<String?>(null)
    var selectedVersionId by mutableStateOf<String?>(null)
}

@Stable
class SimpleListCursorState {
    val listState = LazyListState()
    var lastFocusedKey by mutableStateOf<String?>(null)

    fun reset() {
        lastFocusedKey = null
    }
}
