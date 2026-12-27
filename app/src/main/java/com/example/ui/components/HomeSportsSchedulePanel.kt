@file:kotlin.OptIn(ExperimentalLayoutApi::class)

package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.network.WorldSportsService
import com.example.localization.PlexoStrings
import com.example.model.FollowedTeam
import com.example.model.MediaItem
import com.example.model.SportCategory
import com.example.model.TeamDetailsUiState
import com.example.model.WorldSportsEvent
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private const val DAY_FILTER_YESTERDAY = -1
private const val DAY_FILTER_TODAY = 0
private const val DAY_FILTER_TOMORROW = 1
private const val DAY_FILTER_ALL = 99

@Composable
fun HomeSportsSchedulePanel(
    strings: PlexoStrings,
    events: List<WorldSportsEvent>,
    catalog: List<MediaItem>,
    isLoading: Boolean,
    hasError: Boolean,
    timezoneId: String,
    locationCity: String,
    followedTeams: List<FollowedTeam>,
    selectedTeamDetails: TeamDetailsUiState?,
    scheduleHeight: Dp,
    isCompact: Boolean,
    isShort: Boolean,
    onRefresh: () -> Unit,
    onPlayChannel: (MediaItem) -> Unit,
    onOpenAllSportsChannels: () -> Unit,
    onToggleFollowTeam: (FollowedTeam) -> Unit,
    onOpenTeamDetails: (FollowedTeam) -> Unit,
    onCloseTeamDetails: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isArabic = strings.isArabic
    var selectedDay by remember { mutableIntStateOf(DAY_FILTER_TODAY) }
    var selectedSport by remember { mutableStateOf(SportCategory.ALL) }
    var followedOnly by remember { mutableStateOf(false) }
    var activeEventForBroadcast by remember { mutableStateOf<WorldSportsEvent?>(null) }

    val followedIds = remember(followedTeams) {
        followedTeams.map { it.teamId.lowercase() }.toSet()
    }
    val followedNames = remember(followedTeams) {
        followedTeams.flatMap { listOf(it.teamName, it.teamNameAr) }
            .map { it.trim().lowercase() }
            .filter { it.length >= 3 }
            .toSet()
    }

    val dayCounts = remember(events, timezoneId) {
        mapOf(
            DAY_FILTER_YESTERDAY to events.count { WorldSportsService.isEventOnLocalDayOffset(it.startTimeMs, -1, timezoneId = timezoneId) },
            DAY_FILTER_TODAY to events.count { it.isTodayEvent || WorldSportsService.isEventOnLocalDayOffset(it.startTimeMs, 0, timezoneId = timezoneId) },
            DAY_FILTER_TOMORROW to events.count { WorldSportsService.isEventOnLocalDayOffset(it.startTimeMs, 1, timezoneId = timezoneId) },
            DAY_FILTER_ALL to events.size,
        )
    }

    val liveCount = remember(events) { events.count { it.isLiveNow } }

    val filteredEvents = remember(events, selectedDay, selectedSport, followedOnly, followedIds, followedNames, timezoneId) {
        events.filter { ev ->
            val dayOk = when (selectedDay) {
                DAY_FILTER_ALL -> true
                DAY_FILTER_TODAY -> ev.isTodayEvent || WorldSportsService.isEventOnLocalDayOffset(ev.startTimeMs, 0, timezoneId = timezoneId)
                else -> WorldSportsService.isEventOnLocalDayOffset(ev.startTimeMs, selectedDay, timezoneId = timezoneId)
            }
            val sportOk = selectedSport == SportCategory.ALL || ev.category == selectedSport
            val followOk = !followedOnly || isEventFollowed(ev, followedIds, followedNames)
            dayOk && sportOk && followOk
        }.sortedWith(
            compareByDescending<WorldSportsEvent> { it.isLiveNow }
                .thenBy { it.isCompleted }
                .thenByDescending { it.isArabEvent }
                .thenBy { if (it.startTimeMs > 0L) it.startTimeMs else Long.MAX_VALUE }
        )
    }

    val dayOptions = remember(isArabic, dayCounts) {
        listOf(
            Triple(DAY_FILTER_YESTERDAY, if (isArabic) "أمس" else "Yesterday", dayCounts[DAY_FILTER_YESTERDAY] ?: 0),
            Triple(DAY_FILTER_TODAY, if (isArabic) "اليوم" else "Today", dayCounts[DAY_FILTER_TODAY] ?: 0),
            Triple(DAY_FILTER_TOMORROW, if (isArabic) "غداً" else "Tomorrow", dayCounts[DAY_FILTER_TOMORROW] ?: 0),
            Triple(DAY_FILTER_ALL, if (isArabic) "الكل" else "All", dayCounts[DAY_FILTER_ALL] ?: 0),
        )
    }

    val sportOptions = remember(isArabic) {
        listOf(
            SportCategory.ALL to (if (isArabic) "الكل" else "All"),
            SportCategory.FOOTBALL to (if (isArabic) "كرة القدم" else "Football"),
            SportCategory.BASKETBALL to (if (isArabic) "كرة السلة" else "Basketball"),
            SportCategory.MOTORSPORT to (if (isArabic) "سباقات" else "Racing"),
            SportCategory.TENNIS to (if (isArabic) "تنس" else "Tennis"),
            SportCategory.COMBAT to (if (isArabic) "قتال" else "Combat"),
        )
    }

    val livePulseTransition = rememberInfiniteTransition(label = "sports_live_pulse")
    val livePulseAlpha by livePulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "sports_live_dot_alpha",
    )

    Surface(
        color = ObsidianBlack.copy(alpha = 0.80f),
        border = BorderStroke(1.2.dp, LiveEmerald.copy(alpha = 0.48f)),
        shape = RoundedCornerShape(if (isShort) 16.dp else 20.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_sports_schedule_panel"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0A221B).copy(alpha = 0.55f),
                            MidnightSurface.copy(alpha = 0.40f),
                            ObsidianBlack.copy(alpha = 0.65f),
                        )
                    )
                )
                .padding(horizontal = if (isCompact) 10.dp else 16.dp, vertical = if (isShort) 8.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (isShort) 6.dp else 8.dp),
        ) {
            // Header row: Title + Live Badge + Day Picker + Refresh
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = LiveEmerald.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(if (isShort) 34.dp else 40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = RoyalGold,
                                modifier = Modifier.size(if (isShort) 19.dp else 22.dp),
                            )
                        }
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = strings.worldSportsHubTitle,
                                style = if (isCompact || isShort) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (liveCount > 0) {
                                Surface(
                                    color = ErrorRose.copy(alpha = 0.90f),
                                    shape = RoundedCornerShape(999.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .alpha(livePulseAlpha)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                        )
                                        Text(
                                            text = if (isArabic) "مباشر $liveCount" else "LIVE $liveCount",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                        if (!isShort) {
                            Text(
                                text = if (isArabic) "اضغط على أي مباراة لعرض القنوات الناقلة على السيرفر" else "Select any match to view live channels on your server",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    dayOptions.forEach { (offset, label, count) ->
                        val active = selectedDay == offset
                        Surface(
                            onClick = { selectedDay = offset },
                            color = if (active) LiveEmerald else ElevatedSlate.copy(alpha = 0.78f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (active) Color.White.copy(alpha = 0.65f) else BorderSubtle,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(RoundedCornerShape(12.dp), borderColor = RoyalGold)
                                .testTag("sports_day_chip_$offset"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = if (isCompact) 9.dp else 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = if (count > 0) "$label ($count)" else label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) ObsidianBlack else TextPrimary,
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onRefresh,
                        color = ElevatedSlate.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f)),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .tvFocusHighlight(CircleShape, borderColor = RoyalGold)
                            .testTag("home_sports_refresh_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = LiveEmerald,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = if (isArabic) "تحديث جدول المباريات" else "Refresh sports schedule",
                                    tint = RoyalGold,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Sport category chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(sportOptions, key = { it.first.name }) { (cat, label) ->
                    val active = !followedOnly && selectedSport == cat
                    Surface(
                        onClick = {
                            followedOnly = false
                            selectedSport = cat
                        },
                        color = if (active) RoyalGold else MidnightSurface.copy(alpha = 0.82f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (active) Color.White.copy(alpha = 0.7f) else BorderSubtle,
                        ),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(RoundedCornerShape(999.dp), borderColor = LiveEmerald)
                            .testTag("sports_cat_chip_${cat.name}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) ObsidianBlack else TextPrimary,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }

                if (followedTeams.isNotEmpty()) {
                    item(key = "followed_only") {
                        Surface(
                            onClick = { followedOnly = !followedOnly },
                            color = if (followedOnly) ElectricSky else MidnightSurface.copy(alpha = 0.82f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (followedOnly) Color.White.copy(alpha = 0.75f) else ElectricSky.copy(alpha = 0.55f),
                            ),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(RoundedCornerShape(999.dp), borderColor = ElectricSky)
                                .testTag("sports_followed_filter_chip"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = if (followedOnly) ObsidianBlack else RoyalGold,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (isArabic) "أنديتي (${followedTeams.size})" else "My Teams (${followedTeams.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (followedOnly) ObsidianBlack else TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Table column header on wide screens
            if (!isCompact && filteredEvents.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(ElevatedSlate.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isArabic) "الوقت / الحالة" else "Time / Status",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(106.dp),
                    )
                    Text(
                        text = if (isArabic) "المواجهة والنتيجة" else "Matchup & Score",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = if (isArabic) "البطولة / القناة" else "League / Channel",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(170.dp),
                    )
                    Spacer(modifier = Modifier.width(52.dp))
                }
            }

            // Schedule Body
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(scheduleHeight),
            ) {
                when {
                    isLoading && events.isEmpty() -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            CircularProgressIndicator(color = LiveEmerald, strokeWidth = 3.dp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (isArabic) "جاري تحميل جدول الأحداث الرياضية..." else "Loading live sports schedule...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        }
                    }

                    filteredEvents.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsSoccer,
                                contentDescription = null,
                                tint = LiveEmerald.copy(alpha = 0.7f),
                                modifier = Modifier.size(36.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = when {
                                    hasError && events.isEmpty() ->
                                        if (isArabic) "تعذر جلب جدول المباريات حالياً" else "Unable to load sports events right now"
                                    events.isEmpty() ->
                                        if (isArabic) "لا توجد أحداث رياضية متاحة حالياً" else "No sports events available right now"
                                    else ->
                                        if (isArabic) "لا توجد مباريات مطابقة للفلتر المختار" else "No matches for the selected filter"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (events.isNotEmpty() && (selectedDay != DAY_FILTER_ALL || selectedSport != SportCategory.ALL || followedOnly)) {
                                    OutlinedButton(
                                        onClick = {
                                            selectedDay = DAY_FILTER_ALL
                                            selectedSport = SportCategory.ALL
                                            followedOnly = false
                                        },
                                        border = BorderStroke(1.dp, LiveEmerald),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .tvFocusHighlight(RoundedCornerShape(24.dp))
                                            .testTag("sports_show_all_button"),
                                    ) {
                                        Text(if (isArabic) "عرض كل الأيام" else "Show All Days", color = LiveEmerald)
                                    }
                                }
                                Button(
                                    onClick = onRefresh,
                                    colors = ButtonDefaults.buttonColors(containerColor = LiveEmerald, contentColor = ObsidianBlack),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .tvFocusHighlight(RoundedCornerShape(24.dp))
                                        .testTag("sports_retry_button"),
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isArabic) "تحديث الآن" else "Refresh", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("home_sports_events_list"),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(bottom = 4.dp),
                        ) {
                            itemsIndexed(
                                items = filteredEvents,
                                key = { index, ev -> "${ev.id}_$index" },
                            ) { idx, event ->
                                val homeFollowed = isTeamFollowed(event.homeTeamId, event.homeTeamName, followedIds, followedNames)
                                val awayFollowed = isTeamFollowed(event.awayTeamId, event.awayTeamName, followedIds, followedNames)
                                SportsEventTableRow(
                                    event = event,
                                    isArabic = isArabic,
                                    timezoneId = timezoneId,
                                    locationCity = locationCity,
                                    showDate = selectedDay == DAY_FILTER_ALL,
                                    isCompact = isCompact,
                                    isFollowed = homeFollowed || awayFollowed,
                                    livePulseAlpha = livePulseAlpha,
                                    testTag = "home_sports_event_row_$idx",
                                    onClick = { activeEventForBroadcast = event },
                                    onToggleFollow = {
                                        val team = buildPrimaryFollowedTeam(event)
                                        if (team != null) onToggleFollowTeam(team)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Match Broadcast Channels & Team Actions Dialog
    val broadcastEvent = activeEventForBroadcast
    if (broadcastEvent != null) {
        val matchedChannels = remember(broadcastEvent.id, catalog, isArabic) {
            WorldSportsService.findBroadcastChannelsForEvent(
                event = broadcastEvent,
                catalog = catalog,
                isArabic = isArabic,
                maxResults = 12,
            )
        }
        val homeTeam = remember(broadcastEvent) { buildHomeTeam(broadcastEvent) }
        val awayTeam = remember(broadcastEvent) { buildAwayTeam(broadcastEvent) }

        AlertDialog(
            onDismissRequest = { activeEventForBroadcast = null },
            containerColor = MidnightSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = broadcastEvent.leagueName,
                        style = MaterialTheme.typography.labelMedium,
                        color = LiveEmerald,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (broadcastEvent.homeTeamName.isNotBlank() && broadcastEvent.awayTeamName.isNotBlank()) {
                            "${broadcastEvent.homeTeamName}  vs  ${broadcastEvent.awayTeamName}"
                        } else {
                            broadcastEvent.title
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val kickOffLabel = WorldSportsService.formatMatchDate(
                        startTimeMs = broadcastEvent.startTimeMs,
                        isArabic = isArabic,
                        timezoneId = timezoneId,
                        locationCity = locationCity,
                    )
                    if (kickOffLabel.isNotBlank() || broadcastEvent.statusBadge.isNotBlank()) {
                        Text(
                            text = listOf(broadcastEvent.statusBadge, kickOffLabel)
                                .filter { it.isNotBlank() }
                                .joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = RoyalGold,
                        )
                    }

                    // Team quick follow & details buttons
                    if (homeTeam != null || awayTeam != null) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOfNotNull(homeTeam, awayTeam).forEach { team ->
                                val isFollowed = isTeamFollowed(team.teamId, team.teamName, followedIds, followedNames)
                                Surface(
                                    onClick = {
                                        activeEventForBroadcast = null
                                        onOpenTeamDetails(team)
                                    },
                                    color = ElevatedSlate,
                                    border = BorderStroke(1.dp, BorderSubtle),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = ElectricSky),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        TeamCrest(logoUrl = team.logoUrl, name = team.displayName(isArabic), size = 20.dp)
                                        Text(
                                            text = team.displayName(isArabic),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        IconButton(
                                            onClick = { onToggleFollowTeam(team) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .tvFocusHighlight(CircleShape, borderColor = RoyalGold),
                                        ) {
                                            Icon(
                                                imageVector = if (isFollowed) Icons.Default.Star else Icons.Outlined.StarBorder,
                                                contentDescription = if (isArabic) "متابعة الفريق" else "Follow team",
                                                tint = if (isFollowed) RoyalGold else TextSecondary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = BorderSubtle)

                    Text(
                        text = if (isArabic) "القنوات الناقلة من السيرفر" else "Matching Channels on Your Server",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )

                    if (matchedChannels.isEmpty()) {
                        Text(
                            text = strings.sportsNoMatchedChannelsMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    } else {
                        matchedChannels.forEach { channel ->
                            Surface(
                                onClick = {
                                    activeEventForBroadcast = null
                                    onPlayChannel(channel)
                                },
                                color = ElevatedSlate,
                                border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .tvFocusHighlight(RoundedCornerShape(12.dp), borderColor = LiveEmerald),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Default.LiveTv, contentDescription = null, tint = LiveEmerald, modifier = Modifier.size(20.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = channel.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (channel.categoryName.isNotBlank()) {
                                            Text(
                                                text = channel.categoryName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Icon(Icons.Default.PlayArrow, contentDescription = if (isArabic) "تشغيل" else "Play", tint = LiveEmerald)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        activeEventForBroadcast = null
                        onOpenAllSportsChannels()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LiveEmerald, contentColor = ObsidianBlack),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .tvFocusHighlight(RoundedCornerShape(24.dp)),
                ) {
                    Text(
                        text = if (isArabic) "كل القنوات الرياضية" else "All Sports TV",
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { activeEventForBroadcast = null },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .tvFocusHighlight(RoundedCornerShape(24.dp)),
                ) {
                    Text(if (isArabic) "إغلاق" else "Close", color = TextSecondary)
                }
            },
        )
    }

    // Team Details Dialog
    if (selectedTeamDetails != null) {
        HomeTeamDetailsDialog(
            state = selectedTeamDetails,
            isArabic = isArabic,
            isFollowed = isTeamFollowed(selectedTeamDetails.team.teamId, selectedTeamDetails.team.teamName, followedIds, followedNames),
            onToggleFollow = { onToggleFollowTeam(selectedTeamDetails.team) },
            onDismiss = onCloseTeamDetails,
        )
    }
}

@Composable
private fun SportsEventTableRow(
    event: WorldSportsEvent,
    isArabic: Boolean,
    timezoneId: String,
    locationCity: String,
    showDate: Boolean,
    isCompact: Boolean,
    isFollowed: Boolean,
    livePulseAlpha: Float,
    testTag: String,
    onClick: () -> Unit,
    onToggleFollow: () -> Unit,
) {
    val hasTeams = event.homeTeamName.isNotBlank() && event.awayTeamName.isNotBlank()
    val kickOff = remember(event.startTimeMs, timezoneId) {
        WorldSportsService.formatKickOffClock(event.startTimeMs, timezoneId)
    }
    val dateShort = remember(event.startTimeMs, showDate, isArabic, timezoneId, locationCity) {
        if (!showDate) "" else WorldSportsService.formatMatchDate(event.startTimeMs, isArabic, timezoneId, locationCity)
    }
    val statusColor = when {
        event.isLiveNow -> ErrorRose
        event.isCompleted -> TextSecondary
        else -> LiveEmerald
    }
    val primaryBroadcaster = remember(event.broadcastNetworks) {
        event.broadcastNetworks.firstOrNull().orEmpty()
    }
    val hasScore = event.homeScore.isNotBlank() && event.awayScore.isNotBlank()

    Surface(
        onClick = onClick,
        color = if (event.isLiveNow) Color(0xFF2B131A).copy(alpha = 0.88f) else MidnightSurface.copy(alpha = 0.82f),
        border = BorderStroke(
            width = if (event.isLiveNow) 1.2.dp else 0.8.dp,
            color = if (event.isLiveNow) ErrorRose.copy(alpha = 0.65f) else BorderSubtle,
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .tvFocusHighlight(RoundedCornerShape(12.dp), borderColor = RoyalGold)
            .testTag(testTag),
    ) {
        if (isCompact) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = event.leagueName,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (event.isArabEvent) RoyalGold else ElectricSky,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    StatusTimeBadge(
                        event = event,
                        isArabic = isArabic,
                        kickOff = kickOff,
                        statusColor = statusColor,
                        livePulseAlpha = livePulseAlpha,
                    )
                }
                if (hasTeams) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            TeamCrest(logoUrl = event.homeTeamLogo, name = event.homeTeamName, size = 22.dp)
                            Text(
                                text = event.homeTeamName,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        ScoreOrVsPill(event = event, hasScore = hasScore, statusColor = statusColor)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = event.awayTeamName,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.End,
                            )
                            TeamCrest(logoUrl = event.awayTeamLogo, name = event.awayTeamName, size = 22.dp)
                        }
                    }
                } else {
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (primaryBroadcaster.isNotBlank() || dateShort.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (dateShort.isNotBlank()) dateShort else event.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (primaryBroadcaster.isNotBlank()) {
                            Text(
                                text = "📺 $primaryBroadcaster",
                                style = MaterialTheme.typography.labelSmall,
                                color = LiveEmerald,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        } else {
            // Wide / Google TV table row layout
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.width(106.dp)) {
                    StatusTimeBadge(
                        event = event,
                        isArabic = isArabic,
                        kickOff = kickOff,
                        statusColor = statusColor,
                        livePulseAlpha = livePulseAlpha,
                    )
                    if (dateShort.isNotBlank()) {
                        Text(
                            text = dateShort,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Matchup center column
                if (hasTeams) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = event.homeTeamName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.End,
                            )
                            TeamCrest(logoUrl = event.homeTeamLogo, name = event.homeTeamName, size = 26.dp)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        ScoreOrVsPill(event = event, hasScore = hasScore, statusColor = statusColor)
                        Spacer(modifier = Modifier.width(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
                            modifier = Modifier.weight(1f),
                        ) {
                            TeamCrest(logoUrl = event.awayTeamLogo, name = event.awayTeamName, size = 26.dp)
                            Text(
                                text = event.awayTeamName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                } else {
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (event.subtitle.isNotBlank()) {
                            Text(
                                text = event.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // League & Broadcaster column
                Column(
                    modifier = Modifier.width(170.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = event.leagueName,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (event.isArabEvent) RoyalGold else ElectricSky,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                    )
                    if (primaryBroadcaster.isNotBlank()) {
                        Text(
                            text = "📺 $primaryBroadcaster",
                            style = MaterialTheme.typography.labelSmall,
                            color = LiveEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                        )
                    }
                }

                // Follow button
                IconButton(
                    onClick = onToggleFollow,
                    modifier = Modifier
                        .size(48.dp)
                        .tvFocusHighlight(CircleShape, borderColor = RoyalGold),
                ) {
                    Icon(
                        imageVector = if (isFollowed) Icons.Default.Star else Icons.Outlined.StarBorder,
                        contentDescription = if (isArabic) "متابعة الفريق" else "Follow team",
                        tint = if (isFollowed) RoyalGold else TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusTimeBadge(
    event: WorldSportsEvent,
    isArabic: Boolean,
    kickOff: String,
    statusColor: Color,
    livePulseAlpha: Float,
) {
    Surface(
        color = statusColor.copy(alpha = if (event.isLiveNow) 0.24f else 0.16f),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(8.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (event.isLiveNow) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .alpha(livePulseAlpha)
                        .clip(CircleShape)
                        .background(ErrorRose)
                )
            }
            Text(
                text = when {
                    event.isLiveNow -> if (isArabic) "مباشر" else "LIVE"
                    event.isCompleted -> if (isArabic) "انتهت" else "FT"
                    kickOff.isNotBlank() -> kickOff
                    else -> event.statusBadge.ifBlank { if (isArabic) "قريباً" else "Soon" }
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (event.isLiveNow) Color.White else statusColor,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ScoreOrVsPill(
    event: WorldSportsEvent,
    hasScore: Boolean,
    statusColor: Color,
) {
    Surface(
        color = ObsidianBlack.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, if (event.isLiveNow) ErrorRose.copy(alpha = 0.65f) else BorderSubtle),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.padding(horizontal = 4.dp),
    ) {
        Text(
            text = when {
                hasScore -> "${event.homeScore} - ${event.awayScore}"
                event.scoreSummary.isNotBlank() -> event.scoreSummary
                else -> "VS"
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (event.isLiveNow || hasScore) RoyalGold else statusColor,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun TeamCrest(
    logoUrl: String,
    name: String,
    size: Dp,
) {
    val context = LocalContext.current
    if (logoUrl.isNotBlank()) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(logoUrl)
                .size(64)
                .crossfade(false)
                .build(),
            contentDescription = name,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(size)
                .clip(CircleShape),
        )
    } else {
        Surface(
            color = ElevatedSlate,
            shape = CircleShape,
            modifier = Modifier.size(size),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = name.trim().take(1).uppercase().ifBlank { "?" },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun HomeTeamDetailsDialog(
    state: TeamDetailsUiState,
    isArabic: Boolean,
    isFollowed: Boolean,
    onToggleFollow: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TeamCrest(logoUrl = state.team.logoUrl, name = state.team.displayName(isArabic), size = 34.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.team.displayName(isArabic),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (state.team.leagueName.isNotBlank()) {
                        Text(
                            text = state.team.leagueName,
                            style = MaterialTheme.typography.labelSmall,
                            color = LiveEmerald,
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.Default.Close, contentDescription = if (isArabic) "إغلاق" else "Close", tint = TextSecondary)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = LiveEmerald)
                    }
                } else {
                    if (state.recordSummary.isNotBlank() || state.standingSummary.isNotBlank()) {
                        Surface(
                            color = ElevatedSlate,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = listOf(state.standingSummary, state.recordSummary)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = RoyalGold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                    if (state.stats.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            state.stats.take(6).forEach { metric ->
                                Surface(
                                    color = ObsidianBlack.copy(alpha = 0.6f),
                                    border = BorderStroke(1.dp, BorderSubtle),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(metric.value, style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                                        Text(metric.label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                    if (state.upcomingMatches.isNotEmpty()) {
                        Text(
                            text = if (isArabic) "المباريات القادمة" else "Upcoming Matches",
                            style = MaterialTheme.typography.labelLarge,
                            color = LiveEmerald,
                            fontWeight = FontWeight.Bold,
                        )
                        state.upcomingMatches.take(5).forEach { item ->
                            Text(
                                text = "• ${item.title} (${item.dateLabel})",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                            )
                        }
                    }
                    if (state.recentResults.isNotEmpty()) {
                        Text(
                            text = if (isArabic) "آخر النتائج" else "Recent Results",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricSky,
                            fontWeight = FontWeight.Bold,
                        )
                        state.recentResults.take(5).forEach { item ->
                            Text(
                                text = "• ${item.title} ${item.scoreLine}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onToggleFollow,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFollowed) ElevatedSlate else RoyalGold,
                    contentColor = if (isFollowed) TextPrimary else ObsidianBlack,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .tvFocusHighlight(RoundedCornerShape(24.dp)),
            ) {
                Icon(
                    imageVector = if (isFollowed) Icons.Default.Star else Icons.Outlined.StarBorder,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isFollowed) {
                        if (isArabic) "إلغاء المتابعة" else "Unfollow"
                    } else {
                        if (isArabic) "متابعة الفريق" else "Follow Team"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(if (isArabic) "إغلاق" else "Close", color = TextSecondary)
            }
        },
    )
}

private fun isTeamFollowed(
    teamId: String,
    teamName: String,
    followedIds: Set<String>,
    followedNames: Set<String>,
): Boolean {
    if (teamId.isNotBlank() && teamId.lowercase() in followedIds) return true
    val norm = teamName.trim().lowercase()
    return norm.length >= 3 && norm in followedNames
}

private fun isEventFollowed(
    ev: WorldSportsEvent,
    followedIds: Set<String>,
    followedNames: Set<String>,
): Boolean = isTeamFollowed(ev.homeTeamId, ev.homeTeamName, followedIds, followedNames) ||
    isTeamFollowed(ev.awayTeamId, ev.awayTeamName, followedIds, followedNames)

private fun buildHomeTeam(ev: WorldSportsEvent): FollowedTeam? {
    val name = ev.homeTeamName.trim()
    if (name.isBlank()) return null
    val id = ev.homeTeamId.ifBlank { "${ev.sportSlug}_${name.lowercase()}" }
    return FollowedTeam(
        teamId = id,
        teamName = ev.homeTeamNameEn.ifBlank { name },
        teamNameAr = name,
        logoUrl = ev.homeTeamLogo,
        sportSlug = ev.sportSlug.ifBlank { "soccer" },
        leagueSlug = ev.leagueSlug.ifBlank { "all" },
        leagueName = ev.leagueName,
    )
}

private fun buildAwayTeam(ev: WorldSportsEvent): FollowedTeam? {
    val name = ev.awayTeamName.trim()
    if (name.isBlank()) return null
    val id = ev.awayTeamId.ifBlank { "${ev.sportSlug}_${name.lowercase()}" }
    return FollowedTeam(
        teamId = id,
        teamName = ev.awayTeamNameEn.ifBlank { name },
        teamNameAr = name,
        logoUrl = ev.awayTeamLogo,
        sportSlug = ev.sportSlug.ifBlank { "soccer" },
        leagueSlug = ev.leagueSlug.ifBlank { "all" },
        leagueName = ev.leagueName,
    )
}

private fun buildPrimaryFollowedTeam(ev: WorldSportsEvent): FollowedTeam? =
    buildHomeTeam(ev) ?: buildAwayTeam(ev)
