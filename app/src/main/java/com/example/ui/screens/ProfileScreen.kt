package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.UserProfileEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.local.WatchlistEntity
import com.example.data.local.WatchlistItemEntity
import com.example.localization.PlexoStrings
import com.example.model.AppLanguage
import com.example.model.MediaItem
import com.example.ui.components.AquaButton
import com.example.ui.components.AquaStyle
import com.example.ui.components.aquaGlassBorder
import com.example.ui.components.tvFocusHighlight
import com.example.ui.state.SimpleListCursorState
import com.example.ui.state.rememberOneShotFocusRestorer
import com.example.ui.state.rememberPageFocus
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlexoCrimson
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ProfileScreen(
    strings: PlexoStrings,
    appLanguage: AppLanguage,
    activeProfile: UserProfileEntity?,
    profiles: List<UserProfileEntity>,
    watchlists: List<WatchlistEntity>,
    watchlistItems: List<WatchlistItemEntity>,
    watchHistory: List<WatchHistoryEntity>,
    catalog: List<MediaItem>,
    onOpenProfileSwitcher: () -> Unit,
    onSelectMedia: (String) -> Unit,
    onResumeHistory: (WatchHistoryEntity) -> Unit,
    onClearHistory: () -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onCheckNewReleases: () -> Unit,
    onSwitchServer: () -> Unit,
    onOpenSettings: () -> Unit,
    onExitApp: () -> Unit,
    cursorState: SimpleListCursorState = remember { SimpleListCursorState() },
    onBack: (() -> Unit)? = null,
) {
    if (onBack != null) {
        BackHandler { onBack() }
    }
    val (restoreFocusKey, targetFocusRequester) = rememberOneShotFocusRestorer(
        sessionKey = "profile_screen_${activeProfile?.id}",
        savedFocusKey = cursorState.lastFocusedKey,
        defaultFocusKey = if (onBack != null) "profile_back_button" else "profile_switch_button",
    )
    val rememberProfileFocus: (String) -> Unit = { key ->
        cursorState.lastFocusedKey = key
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onCheckNewReleases()
    }

    LazyColumn(
        state = cursorState.listState,
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (onBack != null) {
            item(key = "profile_back_header") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .rememberPageFocus("profile_back_button", restoreFocusKey, targetFocusRequester, rememberProfileFocus)
                            .tvFocusHighlight(CircleShape)
                            .testTag("profile_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.navProfile, style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }
        // Active Profile Banner
        item(key = "active_profile_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                border = BorderStroke(1.dp, BorderSubtle),
                shape = RoundedCornerShape(18.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(Color(activeProfile?.avatarColorHex ?: 0xFFE50914)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(activeProfile?.avatarEmoji ?: "🎬", style = MaterialTheme.typography.headlineMedium)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(activeProfile?.name ?: "Plexo Viewer", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(
                            text = "${strings.profilesSectionTitle}: ${profiles.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenProfileSwitcher,
                        modifier = Modifier
                            .rememberPageFocus("profile_switch_button", restoreFocusKey, targetFocusRequester, rememberProfileFocus)
                            .tvFocusHighlight(RoundedCornerShape(24.dp)),
                    ) {
                        Text(if (strings.isArabic) "تبديل / إضافة" else "Switch / Add")
                    }
                }
            }
        }

        // Saved Watchlists
        item(key = "watchlists_section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.watchlistsSectionTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                if (watchlists.isEmpty()) {
                    Text(
                        text = if (strings.isArabic) "لم تنشئ قوائم مشاهدة بعد. يمكنك حفظ أي فيلم أو مسلسل من صفحته." else "No watchlists yet. Save titles from any movie or series page.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                } else {
                    watchlists.forEach { wl ->
                        val itemsInList = watchlistItems.filter { it.watchlistId == wl.id }
                            .mapNotNull { wli -> catalog.firstOrNull { it.id == wli.mediaId } }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Bookmark, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("${wl.name} (${itemsInList.size})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                }
                                if (itemsInList.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(itemsInList, key = { it.id }) { m ->
                                            val wlKey = "profile_wl_${wl.id}_${m.id}"
                                            Surface(
                                                color = MidnightSurface,
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .rememberPageFocus(wlKey, restoreFocusKey, targetFocusRequester, rememberProfileFocus)
                                                    .tvFocusHighlight(RoundedCornerShape(8.dp))
                                                    .clickable { onSelectMedia(m.id) },
                                            ) {
                                                Text(
                                                    m.title,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = TextPrimary,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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

        // Full Watch History
        item(key = "watch_history_section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.History, contentDescription = null, tint = PlexoCrimson, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.watchHistoryTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    if (watchHistory.isNotEmpty()) {
                        TextButton(onClick = onClearHistory) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.clearHistory, color = TextSecondary)
                        }
                    }
                }

                if (watchHistory.isEmpty()) {
                    Text(
                        text = if (strings.isArabic) "سجل المشاهدة فارغ حالياً." else "Your watch history is empty.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                } else {
                    watchHistory.forEach { h ->
                        val histKey = "profile_hist_${h.mediaId}"
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .rememberPageFocus(histKey, restoreFocusKey, targetFocusRequester, rememberProfileFocus)
                                .tvFocusHighlight(RoundedCornerShape(12.dp))
                                .clickable { onResumeHistory(h) },
                            colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(h.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val minsLeft = ((h.durationMs - h.positionMs) / 60_000L).coerceAtLeast(0L)
                                    Text(
                                        text = if (strings.isArabic) "متبقي $minsLeft دقيقة" else "$minsLeft min remaining",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RoyalGold,
                                    )
                                }
                                IconButton(
                                    onClick = { onResumeHistory(h) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .tvFocusHighlight(CircleShape),
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = strings.watchNow, tint = PlexoCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Notifications & Language Controls
        item(key = "settings_controls") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                border = BorderStroke(1.dp, BorderSubtle),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = RoyalGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.languageTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AppLanguage.SYSTEM to (if (strings.isArabic) "تلقائي" else "System"),
                            AppLanguage.ARABIC to "العربية",
                            AppLanguage.ENGLISH to "English",
                        ).forEach { (lang, label) ->
                            FilterChip(
                                selected = appLanguage == lang,
                                onClick = { onSetLanguage(lang) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PlexoCrimson,
                                    selectedLabelColor = Color.White,
                                ),
                            )
                        }
                    }

                    AquaButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onCheckNewReleases()
                            }
                        },
                        style = AquaStyle.LAGOON,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("check_notifications_button"),
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.checkNewReleases, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }

                    AquaButton(
                        onClick = onOpenSettings,
                        style = AquaStyle.OCEAN,
                        modifier = Modifier
                            .fillMaxWidth()
                            .rememberPageFocus("profile_open_settings", restoreFocusKey, targetFocusRequester, rememberProfileFocus),
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.appSettingsTitle, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }

                    AquaButton(
                        onClick = onSwitchServer,
                        style = AquaStyle.AMBER,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("switch_server_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = Color(0xFF1A1002))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.logoutButton, color = Color(0xFF1A1002), fontWeight = FontWeight.ExtraBold)
                    }

                    AquaButton(
                        onClick = onExitApp,
                        style = AquaStyle.CORAL,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.PowerSettingsNew, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.exitAppButton, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // Technical Digital Signature Card
        item(key = "technical_signature") {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xDD072034)),
                border = aquaGlassBorder(Color(0xFF3DF5FF), width = 1.3.dp, alpha = 0.72f),
                shape = RoundedCornerShape(22.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = RoyalGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.technicalSignatureTitle, style = MaterialTheme.typography.titleSmall, color = RoyalGold, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "Plexo Media Platform • Lead Engineering & Architecture",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Repository: https://github.com/Mohamad3id/Plexo.git\nMaintainer: Mohamad Eid (mohamd3id@gmail.com)\nEngine: Android Media3 ExoPlayer • Jetpack Compose • API 24–36",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
        }
    }
}
