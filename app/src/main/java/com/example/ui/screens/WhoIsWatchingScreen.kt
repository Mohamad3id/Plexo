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
    onSelectProfile: (UserProfileEntity) -> Unit,
    onCreateCustomMode: (
        name: String,
        emoji: String,
        colorHex: Long,
        liveCategories: Set<String>,
        movieCategories: Set<String>,
        seriesCategories: Set<String>,
    ) -> Unit,
    onUpdateCustomMode: (
        profileId: Long,
        name: String,
        emoji: String,
        colorHex: Long,
        liveCategories: Set<String>,
        movieCategories: Set<String>,
        seriesCategories: Set<String>,
    ) -> Unit,
    onDeleteProfile: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var showExplainDialog by remember { mutableStateOf(false) }
    var showBuilderDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<UserProfileEntity?>(null) }
    var pendingDeleteProfile by remember { mutableStateOf<UserProfileEntity?>(null) }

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
    LaunchedEffect(profiles.size) {
        if (profiles.isNotEmpty() && !showBuilderDialog && !showExplainDialog) {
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
                            onClick = { onSelectProfile(profile) },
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
                                .heightIn(min = 196.dp)
                                .then(if (idx == 0) Modifier.focusRequester(firstFocusRequester) else Modifier)
                                .tvFocusHighlight(RoundedCornerShape(20.dp), borderColor = RoyalGold)
                                .testTag("mode_card_${mode.name.lowercase()}_${profile.id}"),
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

                                if (isActive) {
                                    Surface(
                                        color = RoyalGold.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = RoyalGold,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = if (strings.isArabic) "نشط حالياً" else "Active",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = RoyalGold,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }

                                if (mode == PlexoProfileMode.CUSTOM) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        IconButton(
                                            onClick = {
                                                editingProfile = profile
                                                showBuilderDialog = true
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(ElevatedSlate)
                                                .tvFocusHighlight(CircleShape)
                                                .testTag("edit_custom_mode_${profile.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = strings.editCustomModeAction,
                                                tint = ElectricSky,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        if (profiles.size > 1) {
                                            IconButton(
                                                onClick = { pendingDeleteProfile = profile },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .background(ElevatedSlate)
                                                    .tvFocusHighlight(CircleShape)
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
        CustomModeBuilderDialog(
            strings = strings,
            editingProfile = editingProfile,
            liveCategoriesAll = liveCategoriesAll,
            movieCategoriesAll = movieCategoriesAll,
            seriesCategoriesAll = seriesCategoriesAll,
            onDismiss = {
                showBuilderDialog = false
                editingProfile = null
            },
            onSave = { name, emoji, colorHex, liveSel, movieSel, seriesSel ->
                val editTarget = editingProfile
                if (editTarget != null) {
                    onUpdateCustomMode(editTarget.id, name, emoji, colorHex, liveSel, movieSel, seriesSel)
                } else {
                    onCreateCustomMode(name, emoji, colorHex, liveSel, movieSel, seriesSel)
                }
                showBuilderDialog = false
                editingProfile = null
            },
        )
    }
}

@Composable
private fun CustomModeBuilderDialog(
    strings: PlexoStrings,
    editingProfile: UserProfileEntity?,
    liveCategoriesAll: List<String>,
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
    ) -> Unit,
) {
    var modeName by remember(editingProfile) { mutableStateOf(editingProfile?.name ?: "") }
    val emojis = remember { listOf("🎯", "🔥", "🎭", "🌍", "⚽", "🧸", "📺", "🎬") }
    var selectedEmoji by remember(editingProfile) { mutableStateOf(editingProfile?.avatarEmoji?.ifBlank { "🎯" } ?: "🎯") }
    val colors = remember { listOf(0xFFE50914L, 0xFF10B981L, 0xFF2563EBL, 0xFFF5B841L, 0xFFA855F7L, 0xFF06B6D4L) }
    var selectedColor by remember(editingProfile) { mutableLongStateOf(editingProfile?.avatarColorHex ?: 0xFFA855F7L) }

    var selectedLive by remember(editingProfile) {
        mutableStateOf(
            editingProfile?.let { CategoryOrderHelper.parseCustomCategoriesCsv(it.customLiveCategoriesCsv) } ?: emptySet()
        )
    }
    var selectedMovies by remember(editingProfile) {
        mutableStateOf(
            editingProfile?.let { CategoryOrderHelper.parseCustomCategoriesCsv(it.customMovieCategoriesCsv) } ?: emptySet()
        )
    }
    var selectedSeries by remember(editingProfile) {
        mutableStateOf(
            editingProfile?.let { CategoryOrderHelper.parseCustomCategoriesCsv(it.customSeriesCategoriesCsv) } ?: emptySet()
        )
    }
    var activeTab by remember { mutableStateOf(MediaType.LIVE) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val currentCategories = when (activeTab) {
        MediaType.LIVE -> liveCategoriesAll
        MediaType.MOVIE -> movieCategoriesAll
        MediaType.SERIES -> seriesCategoriesAll
    }
    val currentSelection = when (activeTab) {
        MediaType.LIVE -> selectedLive
        MediaType.MOVIE -> selectedMovies
        MediaType.SERIES -> selectedSeries
    }
    val updateCurrentSelection: (Set<String>) -> Unit = { updated ->
        when (activeTab) {
            MediaType.LIVE -> selectedLive = updated
            MediaType.MOVIE -> selectedMovies = updated
            MediaType.SERIES -> selectedSeries = updated
        }
    }
    val totalSelected = selectedLive.size + selectedMovies.size + selectedSeries.size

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
                        text = if (editingProfile != null) strings.editCustomModeAction else strings.customModeTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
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

                // 3 Tabs: Live, Movies, Series bouquets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        Triple(MediaType.LIVE, "${strings.customModePickLiveTab} (${selectedLive.size})", "custom_mode_tab_live"),
                        Triple(MediaType.MOVIE, "${strings.customModePickMoviesTab} (${selectedMovies.size})", "custom_mode_tab_movies"),
                        Triple(MediaType.SERIES, "${strings.customModePickSeriesTab} (${selectedSeries.size})", "custom_mode_tab_series"),
                    ).forEach { (type, label, tag) ->
                        val sel = activeTab == type
                        Surface(
                            onClick = { activeTab = type },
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
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (sel) Color.White else TextPrimary,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Quick Select All / Clear All bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.customModeSelectedCount.replace("{0}", totalSelected.toString()),
                        style = MaterialTheme.typography.labelLarge,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                updateCurrentSelection(currentCategories.toSet())
                                validationError = null
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(strings.customModeSelectAll, style = MaterialTheme.typography.labelMedium, color = LiveEmerald)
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
                        val displayName = LocalMetadataTranslator.translateLabel(cat, strings.isArabic)
                        Surface(
                            onClick = {
                                val next = currentSelection.toMutableSet()
                                if (isChecked) next.remove(cat) else next.add(cat)
                                updateCurrentSelection(next)
                                validationError = null
                            },
                            color = if (isChecked) Color(selectedColor).copy(alpha = 0.18f) else ElevatedSlate,
                            border = BorderStroke(1.dp, if (isChecked) RoyalGold.copy(alpha = 0.75f) else BorderSubtle.copy(alpha = 0.5f)),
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
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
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
                        Text(strings.cancelLabel, color = TextPrimary)
                    }
                    Button(
                        onClick = {
                            if (modeName.isBlank() || totalSelected == 0) {
                                validationError = strings.customModeNoSelectionError
                            } else {
                                onSave(
                                    modeName.trim(),
                                    selectedEmoji,
                                    selectedColor,
                                    selectedLive,
                                    selectedMovies,
                                    selectedSeries,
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
                        )
                    }
                }
            }
        }
    }
}
