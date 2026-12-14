@file:kotlin.OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.UserProfileEntity
import com.example.data.translation.LocalMetadataTranslator
import com.example.localization.PlexoStrings
import com.example.model.CategoryOrderHelper
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.PlexoProfileMode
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

@Composable
fun WhoIsWatchingScreen(
    strings: PlexoStrings,
    profiles: List<UserProfileEntity>,
    activeProfile: UserProfileEntity?,
    fullCatalog: List<MediaItem>,
    initialEditProfileId: Long? = null,
    onInitialEditConsumed: () -> Unit = {},
    onSelectProfile: (UserProfileEntity) -> Unit,
    onCreateCustomMode: (
        name: String,
        emoji: String,
        colorHex: Long,
        liveCategories: Set<String>,
        movieCategories: Set<String>,
        seriesCategories: Set<String>,
        channelIds: Set<String>,
    ) -> Unit,
    onUpdateCustomMode: (
        profileId: Long,
        name: String,
        emoji: String,
        colorHex: Long,
        liveCategories: Set<String>,
        movieCategories: Set<String>,
        seriesCategories: Set<String>,
        channelIds: Set<String>,
        resetToDefault: Boolean,
    ) -> Unit,
    onDeleteProfile: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var showExplainDialog by remember { mutableStateOf(false) }
    var showBuilderDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<UserProfileEntity?>(null) }
    var pendingDeleteProfile by remember { mutableStateOf<UserProfileEntity?>(null) }

    LaunchedEffect(initialEditProfileId, profiles) {
        val targetId = initialEditProfileId
        if (targetId != null && profiles.isNotEmpty()) {
            val match = profiles.firstOrNull { it.id == targetId }
            if (match != null) {
                editingProfile = match
                showBuilderDialog = true
            }
            onInitialEditConsumed()
        }
    }

    BackHandler {
        when {
            pendingDeleteProfile != null -> pendingDeleteProfile = null
            showBuilderDialog -> {
                showBuilderDialog = false
                editingProfile = null
            }
            showExplainDialog -> showExplainDialog = false
            else -> onDismiss()
        }
    }

    val liveCategoriesAll = remember(fullCatalog) {
        CategoryOrderHelper.extractServerCategories(fullCatalog, MediaType.LIVE)
    }
    val movieCategoriesAll = remember(fullCatalog) {
        CategoryOrderHelper.extractServerCategories(fullCatalog, MediaType.MOVIE)
    }
    val seriesCategoriesAll = remember(fullCatalog) {
        CategoryOrderHelper.extractServerCategories(fullCatalog, MediaType.SERIES)
    }

    val firstFocusRequester = remember { FocusRequester() }
    LaunchedEffect(profiles.size, initialEditProfileId) {
        if (profiles.isNotEmpty() && initialEditProfileId == null && !showBuilderDialog && !showExplainDialog) {
            runCatching { firstFocusRequester.requestFocus() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF141827),
                        ObsidianBlack,
                        ObsidianBlack,
                    )
                )
            )
            .testTag("who_is_watching_screen"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 980.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ElevatedSlate)
                        .tvFocusHighlight(CircleShape)
                        .testTag("who_is_watching_back"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.backLabel,
                        tint = TextPrimary,
                    )
                }

                Spacer(modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = strings.whoIsWatching,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = strings.whoIsWatchingSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 580.dp),
            )

            Spacer(modifier = Modifier.height(24.dp))

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 980.dp),
                contentAlignment = Alignment.Center,
            ) {
                val cardWidth = when {
                    maxWidth >= 820.dp -> 220.dp
                    maxWidth >= 520.dp -> 200.dp
                    else -> maxWidth
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    profiles.forEachIndexed { idx, profile ->
                        val mode = CategoryOrderHelper.resolveProfileMode(profile)
                        val isActive = profile.id == activeProfile?.id
                        val accentColor = when (mode) {
                            PlexoProfileMode.ORIGINAL -> PlexoCrimson
                            PlexoProfileMode.KIDS -> LiveEmerald
                            PlexoProfileMode.SPORTS -> Color(0xFF2563EB)
                            PlexoProfileMode.CUSTOM -> Color(profile.avatarColorHex)
                        }
                        val displayTitle = when (mode) {
                            PlexoProfileMode.ORIGINAL -> strings.originalModeTitle
                            PlexoProfileMode.KIDS -> strings.kidsModeTitle
                            PlexoProfileMode.SPORTS -> strings.sportsModeTitle
                            PlexoProfileMode.CUSTOM -> "${profile.avatarEmoji} ${profile.name}"
                        }
                        val displaySubtitle = when (mode) {
                            PlexoProfileMode.ORIGINAL -> strings.originalModeSubtitle
                            PlexoProfileMode.KIDS -> strings.kidsModeSubtitle
                            PlexoProfileMode.SPORTS -> strings.sportsModeSubtitle
                            PlexoProfileMode.CUSTOM -> {
                                val lc = CategoryOrderHelper.parseCustomCategoriesCsv(profile.customLiveCategoriesCsv).size
                                val mc = CategoryOrderHelper.parseCustomCategoriesCsv(profile.customMovieCategoriesCsv).size
                                val sc = CategoryOrderHelper.parseCustomCategoriesCsv(profile.customSeriesCategoriesCsv).size
                                if (strings.isArabic) {
                                    "قنوات: $lc • أفلام: $mc • مسلسلات: $sc"
                                } else {
                                    "Live: $lc • Movies: $mc • Series: $sc"
                                }
                            }
                        }

                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isActive) accentColor.copy(alpha = 0.16f) else MidnightSurface,
                            ),
                            border = BorderStroke(
                                width = if (isActive) 2.2.dp else 1.2.dp,
                                color = if (isActive) RoyalGold else accentColor.copy(alpha = 0.55f),
                            ),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .width(cardWidth)
                                .heightIn(min = 216.dp)
                                .testTag("mode_card_${mode.name.lowercase()}_${profile.id}"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    onClick = { onSelectProfile(profile) },
                                    color = if (isActive) accentColor.copy(alpha = 0.14f) else ElevatedSlate.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(if (idx == 0) Modifier.focusRequester(firstFocusRequester) else Modifier)
                                        .tvFocusHighlight(RoundedCornerShape(16.dp), borderColor = RoyalGold)
                                        .testTag("enter_mode_button_${profile.id}"),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(62.dp)
                                                .clip(CircleShape)
                                                .background(accentColor.copy(alpha = 0.24f))
                                                .border(2.dp, accentColor, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = when (mode) {
                                                    PlexoProfileMode.ORIGINAL -> "🎬"
                                                    PlexoProfileMode.KIDS -> "🧸"
                                                    PlexoProfileMode.SPORTS -> "🏆"
                                                    PlexoProfileMode.CUSTOM -> profile.avatarEmoji.ifBlank { "🎨" }
                                                },
                                                style = MaterialTheme.typography.headlineMedium,
                                            )
                                        }

                                        Text(
                                            text = displayTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                        )

                                        Text(
                                            text = displaySubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                        )

                                        Surface(
                                            color = if (isActive) RoyalGold.copy(alpha = 0.18f) else accentColor.copy(alpha = 0.22f),
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = if (isActive) RoyalGold.copy(alpha = 0.7f) else accentColor.copy(alpha = 0.7f),
                                            ),
                                            shape = RoundedCornerShape(999.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                if (isActive) {
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = null,
                                                        tint = RoyalGold,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                }
                                                Text(
                                                    text = if (isActive) {
                                                        if (strings.isArabic) "نشط حالياً • دخول" else "Active • Enter"
                                                    } else {
                                                        if (strings.isArabic) "تشغيل الوضع" else "Enter Mode"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isActive) RoyalGold else TextPrimary,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            editingProfile = profile
                                            showBuilderDialog = true
                                        },
                                        border = BorderStroke(1.2.dp, ElectricSky.copy(alpha = 0.75f)),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .tvFocusHighlight(RoundedCornerShape(999.dp), borderColor = ElectricSky)
                                            .testTag("edit_mode_list_${profile.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = strings.editModeListAction,
                                            tint = ElectricSky,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = strings.editModeListAction,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (mode == PlexoProfileMode.CUSTOM && profiles.size > 1) {
                                        IconButton(
                                            onClick = { pendingDeleteProfile = profile },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(ElevatedSlate)
                                                .tvFocusHighlight(CircleShape, borderColor = ErrorRose)
                                                .testTag("delete_custom_mode_${profile.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = if (strings.isArabic) "حذف" else "Delete",
                                                tint = ErrorRose,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // + Add Custom Mode Card
                    Card(
                        onClick = { showExplainDialog = true },
                        colors = CardDefaults.cardColors(containerColor = ElevatedSlate.copy(alpha = 0.7f)),
                        border = BorderStroke(1.5.dp, RoyalGold.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .width(cardWidth)
                            .heightIn(min = 196.dp)
                            .tvFocusHighlight(RoundedCornerShape(20.dp), borderColor = RoyalGold)
                            .testTag("add_custom_mode_card"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(CircleShape)
                                    .background(RoyalGold.copy(alpha = 0.16f))
                                    .border(2.dp, RoyalGold, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = strings.addCustomModeButton,
                                    tint = RoyalGold,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                            Text(
                                text = strings.addCustomModeButton,
                                style = MaterialTheme.typography.titleMedium,
                                color = RoyalGold,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = strings.customModeSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Required Explanatory Dialog before entering the Custom Mode builder
    if (showExplainDialog) {
        AlertDialog(
            onDismissRequest = { showExplainDialog = false },
            containerColor = MidnightSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = strings.customModeExplainTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = RoyalGold,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = strings.customModeExplainMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExplainDialog = false
                        editingProfile = null
                        showBuilderDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson, contentColor = Color.White),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .tvFocusHighlight(RoundedCornerShape(12.dp))
                        .testTag("custom_mode_explain_confirm"),
                ) {
                    Text(strings.customModeExplainConfirm, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showExplainDialog = false },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .tvFocusHighlight(RoundedCornerShape(12.dp)),
                ) {
                    Text(strings.cancelLabel, color = TextSecondary)
                }
            },
        )
    }

    // Delete Custom Mode confirmation
    pendingDeleteProfile?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteProfile = null },
            containerColor = MidnightSurface,
            title = {
                Text(
                    text = if (strings.isArabic) "حذف الوضع الخاص؟" else "Delete Custom Mode?",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = if (strings.isArabic) "سيتم حذف الوضع \"${target.name}\" نهائياً." else "This will permanently remove \"${target.name}\".",
                    color = TextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProfile(target.id)
                        pendingDeleteProfile = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRose, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(if (strings.isArabic) "حذف" else "Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteProfile = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(strings.cancelLabel, color = TextSecondary)
                }
            },
        )
    }

    if (showBuilderDialog) {
        val liveChannelsAll = remember(fullCatalog) {
            fullCatalog.filter { it.type == MediaType.LIVE }
        }
        CustomModeBuilderDialog(
            strings = strings,
            editingProfile = editingProfile,
            liveCategoriesAll = liveCategoriesAll,
            liveChannelsAll = liveChannelsAll,
            movieCategoriesAll = movieCategoriesAll,
            seriesCategoriesAll = seriesCategoriesAll,
            onDismiss = {
                showBuilderDialog = false
                editingProfile = null
            },
            onSave = { name, emoji, colorHex, liveSel, movieSel, seriesSel, channelIdsSel, resetToDefault ->
                val editTarget = editingProfile
                if (editTarget != null) {
                    onUpdateCustomMode(
                        editTarget.id,
                        name,
                        emoji,
                        colorHex,
                        liveSel,
                        movieSel,
                        seriesSel,
                        channelIdsSel,
                        resetToDefault,
                    )
                } else {
                    onCreateCustomMode(name, emoji, colorHex, liveSel, movieSel, seriesSel, channelIdsSel)
                }
                showBuilderDialog = false
                editingProfile = null
            },
        )
    }
}

private enum class ModeListEditorTab {
    LIVE_BOUQUETS,
    INDIVIDUAL_CHANNELS,
    MOVIE_BOUQUETS,
    SERIES_BOUQUETS,
}

@Composable
private fun CustomModeBuilderDialog(
    strings: PlexoStrings,
    editingProfile: UserProfileEntity?,
    liveCategoriesAll: List<String>,
    liveChannelsAll: List<MediaItem>,
    movieCategoriesAll: List<String>,
    seriesCategoriesAll: List<String>,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        emoji: String,
        colorHex: Long,
        liveCategories: Set<String>,
        movieCategories: Set<String>,
        seriesCategories: Set<String>,
        channelIds: Set<String>,
        resetToDefault: Boolean,
    ) -> Unit,
) {
    val editingMode = remember(editingProfile) {
        editingProfile?.let { CategoryOrderHelper.resolveProfileMode(it) } ?: PlexoProfileMode.CUSTOM
    }
    val isCustomMode = editingMode == PlexoProfileMode.CUSTOM
    val modeDisplayTitle = when (editingMode) {
        PlexoProfileMode.ORIGINAL -> strings.originalModeTitle
        PlexoProfileMode.KIDS -> strings.kidsModeTitle
        PlexoProfileMode.SPORTS -> strings.sportsModeTitle
        PlexoProfileMode.CUSTOM -> editingProfile?.name?.ifBlank { strings.customModeTitle } ?: strings.customModeTitle
    }

    var modeName by remember(editingProfile) { mutableStateOf(editingProfile?.name ?: "") }
    val emojis = remember { listOf("🎯", "🔥", "🎭", "🌍", "⚽", "🧸", "📺", "🎬") }
    var selectedEmoji by remember(editingProfile) { mutableStateOf(editingProfile?.avatarEmoji?.ifBlank { "🎯" } ?: "🎯") }
    val colors = remember { listOf(0xFFE50914L, 0xFF10B981L, 0xFF2563EBL, 0xFFF5B841L, 0xFFA855F7L, 0xFF06B6D4L) }
    var selectedColor by remember(editingProfile) { mutableLongStateOf(editingProfile?.avatarColorHex ?: 0xFFA855F7L) }

    val hasExistingOverrides = remember(editingProfile) {
        editingProfile != null && (
            editingProfile.customLiveCategoriesCsv.isNotBlank() ||
                editingProfile.customMovieCategoriesCsv.isNotBlank() ||
                editingProfile.customSeriesCategoriesCsv.isNotBlank() ||
                editingProfile.customChannelIdsCsv.isNotBlank()
            )
    }

    var selectedLive by remember(editingProfile, liveCategoriesAll) {
        mutableStateOf(
            when {
                editingProfile == null -> emptySet()
                editingMode == PlexoProfileMode.ORIGINAL && !hasExistingOverrides -> liveCategoriesAll.toSet()
                else -> CategoryOrderHelper.parseCustomCategoriesCsv(editingProfile.customLiveCategoriesCsv)
            }
        )
    }
    var selectedMovies by remember(editingProfile, movieCategoriesAll) {
        mutableStateOf(
            when {
                editingProfile == null -> emptySet()
                editingMode == PlexoProfileMode.ORIGINAL && !hasExistingOverrides -> movieCategoriesAll.toSet()
                else -> CategoryOrderHelper.parseCustomCategoriesCsv(editingProfile.customMovieCategoriesCsv)
            }
        )
    }
    var selectedSeries by remember(editingProfile, seriesCategoriesAll) {
        mutableStateOf(
            when {
                editingProfile == null -> emptySet()
                editingMode == PlexoProfileMode.ORIGINAL && !hasExistingOverrides -> seriesCategoriesAll.toSet()
                else -> CategoryOrderHelper.parseCustomCategoriesCsv(editingProfile.customSeriesCategoriesCsv)
            }
        )
    }
    var selectedChannels by remember(editingProfile) {
        mutableStateOf(
            editingProfile?.let { CategoryOrderHelper.parseCustomCategoriesCsv(it.customChannelIdsCsv) } ?: emptySet()
        )
    }

    var activeTab by remember { mutableStateOf(ModeListEditorTab.LIVE_BOUQUETS) }
    var channelQuery by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val autoIncludedLiveCategories = remember(editingMode, liveChannelsAll) {
        when (editingMode) {
            PlexoProfileMode.SPORTS -> liveChannelsAll
                .asSequence()
                .filter { CategoryOrderHelper.isSportsItem(it) && it.categoryName.isNotBlank() }
                .map { it.categoryName.trim() }
                .toSet()
            PlexoProfileMode.KIDS -> liveChannelsAll
                .asSequence()
                .filter { CategoryOrderHelper.isKidsAndAnimeItem(it) && it.categoryName.isNotBlank() }
                .map { it.categoryName.trim() }
                .toSet()
            else -> emptySet()
        }
    }

    val filteredIndividualChannels = remember(liveChannelsAll, channelQuery, selectedChannels) {
        val q = channelQuery.trim()
        val matched = if (q.isEmpty()) {
            liveChannelsAll
        } else {
            liveChannelsAll.filter { ch ->
                ch.title.contains(q, ignoreCase = true) ||
                    ch.categoryName.contains(q, ignoreCase = true) ||
                    ch.originalTitle.contains(q, ignoreCase = true)
            }
        }
        val selectedFirst = matched.sortedByDescending { it.id in selectedChannels }
        selectedFirst.take(150)
    }

    val currentCategories = when (activeTab) {
        ModeListEditorTab.LIVE_BOUQUETS -> liveCategoriesAll
        ModeListEditorTab.MOVIE_BOUQUETS -> movieCategoriesAll
        ModeListEditorTab.SERIES_BOUQUETS -> seriesCategoriesAll
        ModeListEditorTab.INDIVIDUAL_CHANNELS -> emptyList()
    }
    val currentSelection = when (activeTab) {
        ModeListEditorTab.LIVE_BOUQUETS -> selectedLive
        ModeListEditorTab.MOVIE_BOUQUETS -> selectedMovies
        ModeListEditorTab.SERIES_BOUQUETS -> selectedSeries
        ModeListEditorTab.INDIVIDUAL_CHANNELS -> selectedChannels
    }
    val updateCurrentSelection: (Set<String>) -> Unit = { updated ->
        when (activeTab) {
            ModeListEditorTab.LIVE_BOUQUETS -> selectedLive = updated
            ModeListEditorTab.MOVIE_BOUQUETS -> selectedMovies = updated
            ModeListEditorTab.SERIES_BOUQUETS -> selectedSeries = updated
            ModeListEditorTab.INDIVIDUAL_CHANNELS -> selectedChannels = updated
        }
    }
    val totalBouquetsSelected = selectedLive.size + selectedMovies.size + selectedSeries.size
    val totalSelected = totalBouquetsSelected + selectedChannels.size

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        BackHandler { onDismiss() }

        Surface(
            color = ObsidianBlack,
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .testTag("custom_mode_builder_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(selectedColor).copy(alpha = 0.14f),
                                MidnightSurface,
                                ObsidianBlack,
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (editingProfile != null) {
                            strings.editModeListDialogTitle.replace("{0}", modeDisplayTitle)
                        } else {
                            strings.customModeTitle
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ElevatedSlate)
                            .tvFocusHighlight(CircleShape),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = strings.cancelLabel, tint = TextPrimary)
                    }
                }

                if (isCustomMode) {
                    OutlinedTextField(
                        value = modeName,
                        onValueChange = {
                            modeName = it
                            validationError = null
                        },
                        label = { Text(strings.customModeNameHint) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalGold,
                            unfocusedBorderColor = BorderSubtle,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_mode_name_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        emojis.forEach { emoji ->
                            val picked = selectedEmoji == emoji
                            Surface(
                                onClick = { selectedEmoji = emoji },
                                shape = CircleShape,
                                color = if (picked) Color(selectedColor).copy(alpha = 0.3f) else ElevatedSlate,
                                border = BorderStroke(if (picked) 2.dp else 1.dp, if (picked) RoyalGold else BorderSubtle),
                                modifier = Modifier
                                    .size(48.dp)
                                    .tvFocusHighlight(CircleShape),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(emoji, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        colors.forEach { hex ->
                            val picked = selectedColor == hex
                            Surface(
                                onClick = { selectedColor = hex },
                                shape = CircleShape,
                                color = Color(hex),
                                border = BorderStroke(if (picked) 3.dp else 1.dp, if (picked) Color.White else BorderSubtle),
                                modifier = Modifier
                                    .size(48.dp)
                                    .tvFocusHighlight(CircleShape),
                            ) {
                                if (picked) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        color = ElevatedSlate.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, ElectricSky.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = when (editingMode) {
                                PlexoProfileMode.SPORTS -> strings.presetModeSportsAddHint
                                PlexoProfileMode.KIDS -> strings.presetModeKidsAddHint
                                else -> strings.presetModeOriginalHint
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }

                // 4 Tabs: Live bouquets, Individual channels, Movies bouquets, Series bouquets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        Triple(ModeListEditorTab.LIVE_BOUQUETS, "${strings.customModePickLiveTab} (${selectedLive.size})", "custom_mode_tab_live"),
                        Triple(ModeListEditorTab.INDIVIDUAL_CHANNELS, "${strings.customModePickChannelsTab} (${selectedChannels.size})", "custom_mode_tab_channels"),
                        Triple(ModeListEditorTab.MOVIE_BOUQUETS, "${strings.customModePickMoviesTab} (${selectedMovies.size})", "custom_mode_tab_movies"),
                        Triple(ModeListEditorTab.SERIES_BOUQUETS, "${strings.customModePickSeriesTab} (${selectedSeries.size})", "custom_mode_tab_series"),
                    ).forEach { (tab, label, tag) ->
                        val sel = activeTab == tab
                        Surface(
                            onClick = { activeTab = tab },
                            color = if (sel) Color(selectedColor) else ElevatedSlate,
                            border = BorderStroke(1.dp, if (sel) RoyalGold else BorderSubtle),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(RoundedCornerShape(12.dp))
                                .testTag(tag),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sel) Color.White else TextPrimary,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                if (activeTab == ModeListEditorTab.INDIVIDUAL_CHANNELS) {
                    OutlinedTextField(
                        value = channelQuery,
                        onValueChange = { channelQuery = it },
                        label = { Text(strings.channelSearchInServerHint) },
                        singleLine = true,
                        trailingIcon = {
                            if (channelQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { channelQuery = "" },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = strings.clearFiltersLabel, tint = TextSecondary)
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalGold,
                            unfocusedBorderColor = BorderSubtle,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mode_channel_search_input"),
                    )
                }

                // Quick Select All / Clear All bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.customModeAddedCount
                            .replace("{0}", totalBouquetsSelected.toString())
                            .replace("{1}", selectedChannels.size.toString()),
                        style = MaterialTheme.typography.labelLarge,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (activeTab != ModeListEditorTab.INDIVIDUAL_CHANNELS) {
                            OutlinedButton(
                                onClick = {
                                    updateCurrentSelection(currentCategories.toSet())
                                    validationError = null
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(strings.customModeSelectAll, style = MaterialTheme.typography.labelMedium, color = LiveEmerald)
                            }
                        }
                        OutlinedButton(
                            onClick = { updateCurrentSelection(emptySet()) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(strings.customModeClearAll, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        }
                    }
                }

                HorizontalDivider(color = BorderSubtle)

                if (activeTab == ModeListEditorTab.INDIVIDUAL_CHANNELS) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 220.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("custom_mode_channel_list"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        gridItems(filteredIndividualChannels, key = { "ch_${it.id}" }) { channel ->
                            val isChecked = channel.id in selectedChannels
                            val autoIncluded = when (editingMode) {
                                PlexoProfileMode.SPORTS -> CategoryOrderHelper.isSportsItem(channel)
                                PlexoProfileMode.KIDS -> CategoryOrderHelper.isKidsAndAnimeItem(channel)
                                else -> false
                            }
                            Surface(
                                onClick = {
                                    val next = selectedChannels.toMutableSet()
                                    if (isChecked) next.remove(channel.id) else next.add(channel.id)
                                    selectedChannels = next
                                    validationError = null
                                },
                                color = if (isChecked || autoIncluded) Color(selectedColor).copy(alpha = 0.16f) else ElevatedSlate,
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isChecked -> RoyalGold.copy(alpha = 0.85f)
                                        autoIncluded -> LiveEmerald.copy(alpha = 0.55f)
                                        else -> BorderSubtle.copy(alpha = 0.5f)
                                    },
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .tvFocusHighlight(RoundedCornerShape(12.dp)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = isChecked || autoIncluded,
                                        enabled = !autoIncluded,
                                        onCheckedChange = null,
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = if (autoIncluded) LiveEmerald else RoyalGold,
                                            checkmarkColor = ObsidianBlack,
                                            disabledCheckedColor = LiveEmerald.copy(alpha = 0.8f),
                                        ),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = channel.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (channel.categoryName.isNotBlank()) {
                                                Text(
                                                    text = LocalMetadataTranslator.translateLabel(channel.categoryName, strings.isArabic),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                )
                                            }
                                            if (autoIncluded) {
                                                Text(
                                                    text = strings.includedAutoBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = LiveEmerald,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 190.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("custom_mode_bouquet_list"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        gridItems(currentCategories, key = { "${activeTab.name}_$it" }) { cat ->
                            val isChecked = cat in currentSelection
                            val autoIncluded = activeTab == ModeListEditorTab.LIVE_BOUQUETS && cat.trim() in autoIncludedLiveCategories
                            val displayName = LocalMetadataTranslator.translateLabel(cat, strings.isArabic)
                            Surface(
                                onClick = {
                                    val next = currentSelection.toMutableSet()
                                    if (isChecked) next.remove(cat) else next.add(cat)
                                    updateCurrentSelection(next)
                                    validationError = null
                                },
                                color = if (isChecked || autoIncluded) Color(selectedColor).copy(alpha = 0.18f) else ElevatedSlate,
                                border = BorderStroke(
                                    1.dp,
                                    if (isChecked) RoyalGold.copy(alpha = 0.75f) else if (autoIncluded) LiveEmerald.copy(alpha = 0.5f) else BorderSubtle.copy(alpha = 0.5f),
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .tvFocusHighlight(RoundedCornerShape(12.dp)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = null,
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = RoyalGold,
                                            checkmarkColor = ObsidianBlack,
                                        ),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (autoIncluded) {
                                            Text(
                                                text = strings.includedAutoBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LiveEmerald,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                validationError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRose,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(RoundedCornerShape(12.dp)),
                    ) {
                        Text(strings.cancelLabel, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (!isCustomMode && editingProfile != null) {
                        OutlinedButton(
                            onClick = {
                                onSave(
                                    editingProfile.name,
                                    editingProfile.avatarEmoji,
                                    editingProfile.avatarColorHex,
                                    emptySet(),
                                    emptySet(),
                                    emptySet(),
                                    emptySet(),
                                    true,
                                )
                            },
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1.2f)
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(RoundedCornerShape(12.dp))
                                .testTag("mode_reset_default_button"),
                        ) {
                            Text(
                                text = strings.resetModeListToDefault,
                                color = RoyalGold,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (isCustomMode && (modeName.isBlank() || totalSelected == 0)) {
                                validationError = strings.customModeNoSelectionError
                            } else {
                                val allOriginalBouquetsIntact = editingMode == PlexoProfileMode.ORIGINAL &&
                                    selectedLive.size >= liveCategoriesAll.size &&
                                    selectedMovies.size >= movieCategoriesAll.size &&
                                    selectedSeries.size >= seriesCategoriesAll.size &&
                                    selectedChannels.isEmpty()
                                onSave(
                                    modeName.trim(),
                                    selectedEmoji,
                                    selectedColor,
                                    selectedLive,
                                    selectedMovies,
                                    selectedSeries,
                                    selectedChannels,
                                    allOriginalBouquetsIntact,
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                            .testTag("custom_mode_save_button"),
                    ) {
                        Text(
                            text = if (editingProfile != null) strings.customModeSaveButton else strings.customModeCreateButton,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
