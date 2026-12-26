package com.example.ui.components

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import com.example.data.sync.AdminPanelMessage
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.util.DeviceMemoryProfile
import com.example.data.local.ReleaseNotificationEntity
import com.example.data.local.UserProfileEntity
import com.example.localization.PlexoStrings
import com.example.model.MediaItem
import com.example.model.PersonCredits
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.LocalPlexoPalette
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlexoCrimson
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThemeCardStyle
import com.example.ui.theme.ThemeIconStyle

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.translation.LocalMetadataTranslator
import com.example.model.MediaType

@Immutable
data class TopNavTabItem(
    val label: String,
    val icon: ImageVector,
    val selected: Boolean,
    val testTag: String,
    val onClick: () -> Unit,
)

@Composable
fun rememberIsTvDevice(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
    }
}

fun Modifier.tvFocusHighlight(
    shape: Shape? = null,
    borderColor: Color? = null,
    focusedScale: Float = 1.05f,
    fillOnFocus: Boolean = true,
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val resolvedShape = shape ?: MaterialTheme.shapes.medium
    val neon = AquaPalette.neonFocus
    val scale by animateFloatAsState(
        targetValue = if (isFocused) focusedScale else 1.0f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "tv_focus_scale",
    )
    val resolvedBorderColor = borderColor ?: neon.midFill
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
        .then(
            if (isFocused) {
                val glowModifier = Modifier.shadow(
                    elevation = 8.dp,
                    shape = resolvedShape,
                    ambientColor = resolvedBorderColor.copy(alpha = 0.75f),
                    spotColor = resolvedBorderColor.copy(alpha = 0.85f),
                )
                val fillModifier = if (fillOnFocus) {
                    Modifier.background(
                        brush = Brush.verticalGradient(
                            listOf(
                                resolvedBorderColor.copy(alpha = 0.28f),
                                resolvedBorderColor.copy(alpha = 0.18f),
                                resolvedBorderColor.copy(alpha = 0.12f),
                            )
                        ),
                        shape = resolvedShape,
                    )
                } else {
                    Modifier
                }
                glowModifier
                    .then(fillModifier)
                    .border(
                        width = 2.8.dp,
                        color = resolvedBorderColor,
                        shape = resolvedShape,
                    )
            } else {
                Modifier
            }
        )
}

@Composable
fun ThemeArtworkBadge(
    icon: ImageVector,
    contentDescription: String?,
    tint: Color,
    iconStyle: ThemeIconStyle,
    secondaryTint: Color = RoyalGold,
    badgeSize: Dp = 36.dp,
    iconSize: Dp = 19.dp,
    modifier: Modifier = Modifier,
) {
    val containerShape = when (iconStyle) {
        ThemeIconStyle.FILLED_CIRCLE -> CircleShape
        ThemeIconStyle.OUTLINED_FRAME -> RoundedCornerShape(11.dp)
        ThemeIconStyle.PILL_BADGE -> RoundedCornerShape(14.dp)
        ThemeIconStyle.SHARP_TILE -> RoundedCornerShape(5.dp)
    }
    val elevatedSlate = ElevatedSlate
    val obsidianBlack = ObsidianBlack
    val diamondPath = remember { Path() }

    Box(
        modifier = modifier
            .size(badgeSize)
            .clip(containerShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (iconStyle) {
                ThemeIconStyle.FILLED_CIRCLE -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(tint.copy(alpha = 0.28f), elevatedSlate.copy(alpha = 0.92f)),
                        ),
                    )
                    drawCircle(
                        color = tint.copy(alpha = 0.48f),
                        style = Stroke(width = 1.6f),
                    )
                    drawCircle(
                        color = secondaryTint.copy(alpha = 0.85f),
                        radius = w * 0.085f,
                        center = Offset(w * 0.78f, h * 0.22f),
                    )
                }

                ThemeIconStyle.OUTLINED_FRAME -> {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(obsidianBlack.copy(alpha = 0.82f), elevatedSlate.copy(alpha = 0.65f)),
                        ),
                    )
                    drawRoundRect(
                        color = tint.copy(alpha = 0.65f),
                        style = Stroke(width = 2.0f),
                    )
                    val cornerLen = w * 0.24f
                    drawLine(secondaryTint, Offset(3f, 3f), Offset(3f + cornerLen, 3f), strokeWidth = 2.6f, cap = StrokeCap.Round)
                    drawLine(secondaryTint, Offset(3f, 3f), Offset(3f, 3f + cornerLen), strokeWidth = 2.6f, cap = StrokeCap.Round)
                    drawLine(secondaryTint, Offset(w - 3f, h - 3f), Offset(w - 3f - cornerLen, h - 3f), strokeWidth = 2.6f, cap = StrokeCap.Round)
                    drawLine(secondaryTint, Offset(w - 3f, h - 3f), Offset(w - 3f, h - 3f - cornerLen), strokeWidth = 2.6f, cap = StrokeCap.Round)
                }

                ThemeIconStyle.PILL_BADGE -> {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(tint.copy(alpha = 0.26f), secondaryTint.copy(alpha = 0.14f)),
                        ),
                    )
                    diamondPath.reset()
                    diamondPath.moveTo(w * 0.5f, h * 0.08f)
                    diamondPath.lineTo(w * 0.92f, h * 0.5f)
                    diamondPath.lineTo(w * 0.5f, h * 0.92f)
                    diamondPath.lineTo(w * 0.08f, h * 0.5f)
                    diamondPath.close()
                    drawPath(
                        path = diamondPath,
                        color = tint.copy(alpha = 0.22f),
                    )
                    drawPath(
                        path = diamondPath,
                        color = secondaryTint.copy(alpha = 0.45f),
                        style = Stroke(width = 1.4f),
                    )
                }

                ThemeIconStyle.SHARP_TILE -> {
                    drawRect(color = elevatedSlate.copy(alpha = 0.96f))
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(tint.copy(alpha = 0.22f), Color.Transparent),
                            start = Offset.Zero,
                            end = Offset(w, h),
                        ),
                        size = Size(w, h),
                    )
                    val arm = w * 0.28f
                    drawLine(tint, Offset(2f, 2f), Offset(2f + arm, 2f), strokeWidth = 2.6f)
                    drawLine(tint, Offset(2f, 2f), Offset(2f, 2f + arm), strokeWidth = 2.6f)
                    drawLine(secondaryTint, Offset(w - 2f, h - 2f), Offset(w - 2f - arm, h - 2f), strokeWidth = 2.6f)
                    drawLine(secondaryTint, Offset(w - 2f, h - 2f), Offset(w - 2f, h - 2f - arm), strokeWidth = 2.6f)
                }
            }
        }
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun TopBarMenuActionPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    iconStyle: ThemeIconStyle,
    badgeCount: Int = 0,
    testTag: String,
    onClick: () -> Unit,
) {
    val pillShape = RoundedCornerShape(999.dp)
    val aquaColors = remember(tint) { AquaPalette.fromAccent(tint, vibrant = true) }
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .aquaLiquidSurface(
                colors = aquaColors,
                shape = pillShape,
                borderWidth = 1.2.dp,
                shadowElevation = 5.dp,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (badgeCount > 0) {
            BadgedBox(
                badge = {
                    Badge(containerColor = Color(0xFFFF246E)) {
                        Text(badgeCount.toString(), color = Color.White)
                    }
                },
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = aquaColors.contentColor,
                    modifier = Modifier.size(19.dp),
                )
            }
        } else {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = aquaColors.contentColor,
                modifier = Modifier.size(19.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = aquaColors.contentColor,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CenteredTopNavTabStrip(
    navTabs: List<TopNavTabItem>,
    modifier: Modifier = Modifier,
) {
    val themeSpec = LocalPlexoPalette.current
    val navScrollState = rememberScrollState()
    val currentDir = LocalLayoutDirection.current
    LaunchedEffect(currentDir, navTabs.size) {
        navScrollState.scrollTo(0)
    }
    val containerShape = when (themeSpec.iconStyle) {
        ThemeIconStyle.FILLED_CIRCLE -> RoundedCornerShape(999.dp)
        ThemeIconStyle.PILL_BADGE -> RoundedCornerShape(20.dp)
        else -> MaterialTheme.shapes.large
    }
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val isCompactStrip = maxWidth < 460.dp
        val isWideStrip = maxWidth >= 720.dp
        val tabHorizontalPad = when {
            isCompactStrip -> 9.dp
            isWideStrip -> 15.dp
            else -> 12.dp
        }
        val tabGap = when {
            isCompactStrip -> 4.dp
            isWideStrip -> 8.dp
            else -> 6.dp
        }
        val iconDim = if (isCompactStrip) 15.dp else 17.dp
        val labelStyle = if (isCompactStrip) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium

        Surface(
            color = Color(0xBB061D30),
            border = aquaGlassBorder(AquaPalette.ocean.topGloss, width = 1.3.dp, alpha = 0.70f),
            shape = RoundedCornerShape(999.dp),
            shadowElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(navScrollState)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(tabGap, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                navTabs.forEach { tab ->
                    val tabShape = RoundedCornerShape(999.dp)
                    val tabAqua = if (tab.selected) {
                        AquaPalette.spec(AquaStyle.OCEAN)
                    } else {
                        AquaPalette.spec(AquaStyle.FROST)
                    }
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .aquaLiquidSurface(
                                colors = tabAqua,
                                shape = tabShape,
                                borderWidth = if (tab.selected) 1.5.dp else 0.9.dp,
                                shadowElevation = if (tab.selected) 6.dp else 2.dp,
                            )
                            .clickable(onClick = tab.onClick)
                            .padding(horizontal = tabHorizontalPad, vertical = 10.dp)
                            .testTag(tab.testTag),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = tabAqua.contentColor,
                            modifier = Modifier.size(iconDim),
                        )
                        Spacer(modifier = Modifier.width(if (isCompactStrip) 4.dp else 6.dp))
                        Text(
                            text = tab.label,
                            style = labelStyle,
                            color = tabAqua.contentColor,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlexoTopBar(
    strings: PlexoStrings,
    activeProfile: UserProfileEntity?,
    unreadNotifications: Int,
    navTabs: List<TopNavTabItem> = emptyList(),
    showNavTabs: Boolean = false,
    onOpenSearch: () -> Unit,
    onVoiceSearch: (() -> Unit)? = null,
    onOpenQrPairing: () -> Unit,
    onOpenShareAppQr: () -> Unit = {},
    onOpenScreenCast: (() -> Unit)? = null,
    onOpenNotifications: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenModeSelector: () -> Unit = {},
    onOpenProfileSwitcher: () -> Unit,
    onOpenSettings: () -> Unit,
    onSwitchServer: () -> Unit = {},
    onExitApp: () -> Unit = {},
) {
    val themeSpec = LocalPlexoPalette.current
    val iconStyle = themeSpec.iconStyle
    val avatarShape = when (iconStyle) {
        ThemeIconStyle.SHARP_TILE -> RoundedCornerShape(6.dp)
        ThemeIconStyle.OUTLINED_FRAME -> RoundedCornerShape(12.dp)
        else -> CircleShape
    }
    var actionsExpanded by remember { mutableStateOf(false) }

    BackHandler(enabled = actionsExpanded) {
        actionsExpanded = false
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xF0051A2C),
                        Color(0xF508253D),
                        Color(0xF0051A2C),
                    )
                )
            ),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val hasNavTabs = showNavTabs && navTabs.isNotEmpty()
            val canCenterInlineNav = hasNavTabs && maxWidth >= 740.dp
            val showStackedCenteredNav = hasNavTabs && !canCenterInlineNav
            val barHorizontalPadding = if (maxWidth < 540.dp) 8.dp else 12.dp
            val inlineNavReserve = when {
                maxWidth >= 1080.dp -> 196.dp
                maxWidth >= 880.dp -> 180.dp
                else -> 164.dp
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = barHorizontalPadding, vertical = 4.dp),
                ) {
                    // Brand badge on Start
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.align(Alignment.CenterStart),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianBlack,
                            border = aquaGlassBorder(AquaPalette.ocean.topGloss, width = 1.4.dp, alpha = 0.92f),
                            modifier = Modifier.size(32.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.plexo_app_icon_fg),
                                contentDescription = "Plexo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PLEXO",
                            style = MaterialTheme.typography.titleMedium,
                            color = AquaPalette.ocean.topGloss,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Surface(
                            color = AquaPalette.ocean.midFill.copy(alpha = 0.25f),
                            border = aquaGlassBorder(AquaPalette.lagoon.topGloss, width = 1.dp, alpha = 0.85f),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = themeSpec.badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = AquaPalette.ocean.rimLight,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    // Centered Home / Live / Movies / Series / Favorites tabs on wide screens & TVs
                    if (canCenterInlineNav) {
                        CenteredTopNavTabStrip(
                            navTabs = navTabs,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = inlineNavReserve)
                                .align(Alignment.Center),
                        )
                    }

                    // Actions toggle on End (Smart Search removed)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.align(Alignment.CenterEnd),
                    ) {
                        val toggleShape = RoundedCornerShape(999.dp)
                        val toggleAqua = if (actionsExpanded) {
                            AquaPalette.spec(AquaStyle.CORAL)
                        } else {
                            AquaPalette.spec(AquaStyle.OCEAN)
                        }
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .aquaLiquidSurface(
                                    colors = toggleAqua,
                                    shape = toggleShape,
                                    borderWidth = 1.4.dp,
                                    shadowElevation = 6.dp,
                                )
                                .clickable { actionsExpanded = !actionsExpanded }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .testTag("topbar_actions_toggle_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (unreadNotifications > 0 && !actionsExpanded) {
                                BadgedBox(
                                    badge = {
                                        Badge(containerColor = Color(0xFFFF246E)) {
                                            Text(unreadNotifications.toString(), color = Color.White)
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Apps,
                                        contentDescription = strings.topBarMenuOpenDesc,
                                        tint = toggleAqua.contentColor,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = if (actionsExpanded) Icons.Default.Close else Icons.Default.Apps,
                                    contentDescription = if (actionsExpanded) strings.topBarMenuCloseDesc else strings.topBarMenuOpenDesc,
                                    tint = toggleAqua.contentColor,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Icon(
                                imageVector = if (actionsExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = toggleAqua.contentColor,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                // Centered top navigation strip on narrower portrait screens (< 740dp)
                if (showStackedCenteredNav) {
                    CenteredTopNavTabStrip(
                        navTabs = navTabs,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = barHorizontalPadding, vertical = 4.dp),
                    )
                }
            }
        }

        // Collapsible drawer containing all top-bar buttons when opened
        AnimatedVisibility(
            visible = actionsExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Surface(
                color = Color(0xF5061F33),
                border = aquaGlassBorder(AquaPalette.ocean.topGloss, width = 1.3.dp, alpha = 0.72f),
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("topbar_actions_panel"),
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TopBarMenuActionPill(
                        icon = Icons.Default.Tune,
                        label = strings.watchModesQuickLabel,
                        tint = themeSpec.primary,
                        iconStyle = iconStyle,
                        testTag = "topbar_modes_button",
                        onClick = {
                            actionsExpanded = false
                            onOpenModeSelector()
                        },
                    )

                    Surface(
                        onClick = {
                            actionsExpanded = false
                            onOpenProfileSwitcher()
                        },
                        color = ElevatedSlate.copy(alpha = 0.92f),
                        border = BorderStroke(1.2.dp, themeSpec.secondary.copy(alpha = 0.65f)),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(MaterialTheme.shapes.medium, borderColor = themeSpec.secondary)
                            .testTag("profile_switcher_pill"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(avatarShape)
                                    .background(Color(activeProfile?.avatarColorHex ?: 0xFFFF2E55)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(activeProfile?.avatarEmoji ?: "🎬", style = MaterialTheme.typography.labelMedium)
                            }
                            Text(
                                text = activeProfile?.name?.takeIf { it.isNotBlank() } ?: strings.navProfile,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(0.dp))

                    TopBarMenuActionPill(
                        icon = Icons.Default.QrCode2,
                        label = strings.qrShowTab,
                        tint = TextPrimary,
                        iconStyle = iconStyle,
                        testTag = "topbar_qr_button",
                        onClick = {
                            actionsExpanded = false
                            onOpenQrPairing()
                        },
                    )

                    TopBarMenuActionPill(
                        icon = Icons.Default.Share,
                        label = strings.shareLinkAction,
                        tint = LiveEmerald,
                        iconStyle = iconStyle,
                        testTag = "topbar_share_qr_button",
                        onClick = {
                            actionsExpanded = false
                            onOpenShareAppQr()
                        },
                    )

                    if (onOpenScreenCast != null) {
                        TopBarMenuActionPill(
                            icon = Icons.Default.Cast,
                            label = if (strings.isArabic) "بث للشاشة" else "Cast TV",
                            tint = ElectricSky,
                            iconStyle = iconStyle,
                            testTag = "topbar_cast_tv_button",
                            onClick = {
                                actionsExpanded = false
                                onOpenScreenCast()
                            },
                        )
                    }

                    TopBarMenuActionPill(
                        icon = Icons.Default.Download,
                        label = strings.navDownloads,
                        tint = ElectricSky,
                        iconStyle = iconStyle,
                        testTag = "topbar_downloads_button",
                        onClick = {
                            actionsExpanded = false
                            onOpenDownloads()
                        },
                    )

                    TopBarMenuActionPill(
                        icon = Icons.Default.Notifications,
                        label = if (strings.isArabic) "الإشعارات" else "Alerts",
                        tint = TextPrimary,
                        iconStyle = iconStyle,
                        badgeCount = unreadNotifications,
                        testTag = "notifications_button",
                        onClick = {
                            actionsExpanded = false
                            onOpenNotifications()
                        },
                    )

                    TopBarMenuActionPill(
                        icon = Icons.Default.SwapHoriz,
                        label = strings.switchServerQuickLabel,
                        tint = RoyalGold,
                        iconStyle = iconStyle,
                        testTag = "topbar_switch_server_button",
                        onClick = {
                            actionsExpanded = false
                            onSwitchServer()
                        },
                    )

                    TopBarMenuActionPill(
                        icon = Icons.Default.Settings,
                        label = strings.appSettingsTitle,
                        tint = RoyalGold,
                        iconStyle = iconStyle,
                        testTag = "app_settings_button",
                        onClick = {
                            actionsExpanded = false
                            onOpenSettings()
                        },
                    )

                    TopBarMenuActionPill(
                        icon = Icons.Default.PowerSettingsNew,
                        label = strings.exitAppButton,
                        tint = ErrorRose,
                        iconStyle = iconStyle,
                        testTag = "topbar_exit_app_button",
                        onClick = {
                            actionsExpanded = false
                            onExitApp()
                        },
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            themeSpec.primary.copy(alpha = 0.7f),
                            themeSpec.secondary.copy(alpha = 0.4f),
                            Color.Transparent,
                        )
                    )
                )
        )
    }
}

val LocalMeasuredResolutions = compositionLocalOf<Map<String, String>> { emptyMap() }

@Composable
fun MediaPosterCard(
    item: MediaItem,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    cardWidth: Dp? = 142.dp,
    isWatched: Boolean = false,
    creditsLine: String? = null,
    focusRequester: FocusRequester? = null,
    onFocused: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val themeSpec = LocalPlexoPalette.current
    val cardStyle = themeSpec.cardStyle
    val effectiveWidth = when {
        cardWidth == null -> null
        cardStyle == ThemeCardStyle.WIDESCREEN_CINEMA -> cardWidth * 1.28f
        else -> cardWidth
    }
    val sizedModifier = if (effectiveWidth != null) modifier.width(effectiveWidth) else modifier
    var isCardFocused by remember { mutableStateOf(false) }
    val cardShape = when (cardStyle) {
        ThemeCardStyle.GLASS_CAPSULE -> MaterialTheme.shapes.large
        ThemeCardStyle.WIDESCREEN_CINEMA -> MaterialTheme.shapes.small
        else -> MaterialTheme.shapes.medium
    }
    val hasDistinctLandscapeBackdrop = cardStyle == ThemeCardStyle.WIDESCREEN_CINEMA &&
        item.backdropUrl.isNotBlank() &&
        item.backdropUrl != item.posterUrl
    val posterAspect = when {
        hasDistinctLandscapeBackdrop -> 1.18f
        cardStyle == ThemeCardStyle.GLASS_CAPSULE -> 0.72f
        cardStyle == ThemeCardStyle.CUT_CRYSTAL -> 0.70f
        cardStyle == ThemeCardStyle.FRAMED_ARTBOOK -> 0.70f
        cardStyle == ThemeCardStyle.WIDESCREEN_CINEMA -> 0.70f
        else -> 0.68f
    }
    val imageUrl = if (hasDistinctLandscapeBackdrop) {
        item.backdropUrl
    } else {
        item.posterUrl.ifBlank { item.backdropUrl }
    }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val localizedCategory = remember(item.categoryName, isRtl) {
        LocalMetadataTranslator.translateLabel(item.categoryName, isRtl)
    }
    val cardGenres = remember(item.id, item.genres, item.categoryName, item.title, item.type, isRtl) {
        if (item.type == MediaType.MOVIE || item.type == MediaType.SERIES) {
            LocalMetadataTranslator.resolveCardGenreBadges(item, isRtl)
        } else {
            emptyList()
        }
    }
    val ratingFormatted = remember(item.rating) {
        String.format(java.util.Locale.US, "%.1f", item.rating.takeIf { it.isFinite() } ?: 0.0)
    }
    val badgeShape = when (cardStyle) {
        ThemeCardStyle.GLASS_CAPSULE -> CircleShape
        ThemeCardStyle.WIDESCREEN_CINEMA -> MaterialTheme.shapes.small
        else -> MaterialTheme.shapes.small
    }

    Card(
        modifier = sizedModifier
            .let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
            .onFocusChanged { focusState ->
                val focusedNow = focusState.isFocused || focusState.hasFocus
                isCardFocused = focusedNow
                if (focusedNow) {
                    onFocused?.invoke()
                }
            }
            .tvFocusHighlight(cardShape, borderColor = themeSpec.emerald, focusedScale = 1.04f, fillOnFocus = false)
            .clickable(onClick = onClick)
            .testTag("media_card_${item.id}"),
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (isCardFocused) Color(0xE6103C5C) else Color(0xE0071E31),
        ),
        border = BorderStroke(
            width = if (isCardFocused) 2.5.dp else 1.3.dp,
            brush = Brush.linearGradient(
                if (isCardFocused) {
                    listOf(Color.White, AquaPalette.ocean.topGloss, AquaPalette.lagoon.topGloss)
                } else {
                    listOf(
                        AquaPalette.ocean.topGloss.copy(alpha = 0.62f),
                        themeSpec.borderSubtle.copy(alpha = 0.45f),
                        AquaPalette.amethyst.topGloss.copy(alpha = 0.42f),
                    )
                }
            ),
        ),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                AquaPalette.ocean.topGloss,
                                AquaPalette.lagoon.topGloss,
                                AquaPalette.amethyst.topGloss,
                            )
                        )
                    )
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (cardStyle == ThemeCardStyle.FRAMED_ARTBOOK) Modifier.padding(6.dp) else Modifier)
                    .aspectRatio(posterAspect)
                    .clip(
                        if (cardStyle == ThemeCardStyle.FRAMED_ARTBOOK) MaterialTheme.shapes.medium
                        else RoundedCornerShape(0.dp)
                    )
                    .background(ObsidianBlack),
            ) {
                val cardContext = LocalContext.current
                val memCfg = remember(cardContext) { DeviceMemoryProfile.of(cardContext) }
                val posterRequest = remember(imageUrl, memCfg) {
                    ImageRequest.Builder(cardContext)
                        .data(imageUrl)
                        .size(memCfg.posterDecodeWidthPx, memCfg.posterDecodeHeightPx)
                        .precision(if (memCfg.preferInexactPrecision) Precision.INEXACT else Precision.AUTOMATIC)
                        .allowRgb565(memCfg.preferRgb565)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = posterRequest,
                    contentDescription = item.title,
                    contentScale = if (hasDistinctLandscapeBackdrop) ContentScale.Crop else ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                if (cardStyle != ThemeCardStyle.FRAMED_ARTBOOK) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.Transparent,
                                        ObsidianBlack.copy(alpha = 0.88f),
                                    )
                                )
                            )
                    )
                }

                // Quality badge top-start: ONLY show verified real measured resolution (never fake/guessed server labels)
                val measuredMap = LocalMeasuredResolutions.current
                val verifiedQuality = remember(measuredMap, item.id, item.seriesId) {
                    measuredMap[item.id]
                        ?: item.seriesId.takeIf { it.isNotBlank() }?.let { measuredMap[it] }
                }
                if (!verifiedQuality.isNullOrBlank()) {
                    val qColors = when {
                        verifiedQuality.contains("8K", ignoreCase = true) ||
                            verifiedQuality.contains("4K", ignoreCase = true) -> AquaPalette.amber
                        verifiedQuality.contains("2K", ignoreCase = true) ||
                            verifiedQuality.contains("1080", ignoreCase = true) -> AquaPalette.lagoon
                        else -> AquaPalette.ocean
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .aquaLiquidSurface(
                                colors = qColors,
                                shape = RoundedCornerShape(999.dp),
                                borderWidth = 1.dp,
                                shadowElevation = 3.dp,
                                focusedScale = 1f,
                            ),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = qColors.contentColor,
                                modifier = Modifier.size(11.dp),
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = verifiedQuality,
                                style = MaterialTheme.typography.labelSmall,
                                color = qColors.contentColor,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }

                // Favorite toggle top-end (Aqua droplet button)
                AquaIconButton(
                    onClick = onToggleFavorite,
                    icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favorite",
                    style = if (isFavorite) AquaStyle.CORAL else AquaStyle.FROST,
                    visualSize = 34.dp,
                    iconSize = 17.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp),
                )

                if (cardStyle != ThemeCardStyle.FRAMED_ARTBOOK) {
                    Surface(
                        color = if (cardStyle == ThemeCardStyle.GLASS_CAPSULE) ObsidianBlack.copy(alpha = 0.72f) else Color.Transparent,
                        shape = badgeShape,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(if (cardStyle == ThemeCardStyle.GLASS_CAPSULE) 6.dp else 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (cardStyle == ThemeCardStyle.GLASS_CAPSULE) 7.dp else 0.dp,
                                vertical = if (cardStyle == ThemeCardStyle.GLASS_CAPSULE) 3.dp else 0.dp,
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = themeSpec.secondary,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = ratingFormatted,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = item.year.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }

                if (isWatched) {
                    Surface(
                        color = themeSpec.emerald,
                        shape = badgeShape,
                        border = BorderStroke(1.dp, ObsidianBlack.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .testTag("watched_badge_${item.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = ObsidianBlack,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "✓",
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianBlack,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (cardStyle == ThemeCardStyle.FRAMED_ARTBOOK) {
                            themeSpec.midnightSurface.copy(alpha = 0.94f)
                        } else {
                            Color.Transparent
                        }
                    )
                    .padding(horizontal = 9.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = localizedCategory,
                        style = MaterialTheme.typography.bodySmall,
                        color = themeSpec.emerald,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (cardStyle == ThemeCardStyle.FRAMED_ARTBOOK) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "★ $ratingFormatted",
                            style = MaterialTheme.typography.labelSmall,
                            color = themeSpec.secondary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (cardGenres.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("media_genres_${item.id}"),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        cardGenres.forEach { genreLabel ->
                            Surface(
                                color = themeSpec.primary.copy(alpha = 0.18f),
                                border = BorderStroke(0.6.dp, themeSpec.secondary.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = genreLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = themeSpec.secondary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                }
                if (!creditsLine.isNullOrBlank()) {
                    Text(
                        text = creditsLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    val themeSpec = LocalPlexoPalette.current
    val indicatorShape = when (themeSpec.iconStyle) {
        ThemeIconStyle.FILLED_CIRCLE -> CircleShape
        ThemeIconStyle.SHARP_TILE -> RoundedCornerShape(1.dp)
        else -> RoundedCornerShape(4.dp)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .width(if (themeSpec.iconStyle == ThemeIconStyle.SHARP_TILE) 6.dp else 4.dp)
                    .height(22.dp)
                    .clip(indicatorShape)
                    .background(
                        Brush.verticalGradient(listOf(themeSpec.primary, themeSpec.secondary))
                    )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (actionLabel != null && onAction != null) {
            AquaActionPill(
                text = actionLabel,
                onClick = onAction,
                style = AquaStyle.OCEAN,
            )
        }
    }
}

@Composable
fun PersonFilmographySheet(
    personCredits: PersonCredits,
    strings: PlexoStrings,
    favoriteIds: Set<String>,
    watchedIds: Set<String> = emptySet(),
    onDismiss: () -> Unit,
    onSelectMedia: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    BackHandler(onBack = onDismiss)

    var typeFilter by remember(personCredits.personName) { mutableStateOf<MediaType?>(null) }
    val movieCount = remember(personCredits.works) { personCredits.works.count { it.type == MediaType.MOVIE } }
    val seriesCount = remember(personCredits.works) { personCredits.works.count { it.type == MediaType.SERIES } }
    val displayedWorks = remember(personCredits.works, typeFilter) {
        if (typeFilter == null) personCredits.works
        else personCredits.works.filter { it.type == typeFilter }
    }
    val closeFocusRequester = remember { FocusRequester() }
    LaunchedEffect(personCredits.personName) {
        runCatching { closeFocusRequester.requestFocus() }
    }

    Surface(
        color = ObsidianBlack,
        modifier = Modifier
            .fillMaxSize()
            .testTag("person_filmography_fullscreen"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MidnightSurface,
                            ObsidianBlack,
                            ObsidianBlack,
                        )
                    )
                )
                .systemBarsPadding(),
        ) {
            // Full-Screen Actor / Director Profile Header with Real Portrait Photo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MidnightSurface.copy(alpha = 0.96f),
                                PlexoCrimson.copy(alpha = 0.16f),
                                MidnightSurface.copy(alpha = 0.92f),
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AquaIconButton(
                    onClick = onDismiss,
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (strings.isArabic) "رجوع" else "Back",
                    style = AquaStyle.OCEAN,
                    visualSize = 44.dp,
                    iconSize = 22.dp,
                    modifier = Modifier
                        .focusRequester(closeFocusRequester)
                        .testTag("person_filmography_back_button"),
                )

                // Large Actor Portrait Card (with photo, loading indicator, and clean fallback)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ElevatedSlate,
                    border = BorderStroke(2.dp, RoyalGold.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .size(width = 86.dp, height = 104.dp)
                        .testTag("person_profile_photo"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = personCredits.personName,
                            tint = RoyalGold.copy(alpha = 0.72f),
                            modifier = Modifier.size(44.dp),
                        )
                        if (personCredits.photoUrl.isNotBlank()) {
                            AsyncImage(
                                model = personCredits.photoUrl,
                                contentDescription = personCredits.personName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        if (personCredits.isLoadingProfile && personCredits.photoUrl.isBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(ObsidianBlack.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    color = RoyalGold,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = personCredits.personName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Surface(
                            color = if (personCredits.isDirector) RoyalGold.copy(alpha = 0.2f) else PlexoCrimson.copy(alpha = 0.22f),
                            border = BorderStroke(
                                1.dp,
                                if (personCredits.isDirector) RoyalGold.copy(alpha = 0.65f) else PlexoCrimson.copy(alpha = 0.65f),
                            ),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = if (personCredits.isDirector) {
                                    if (strings.isArabic) "مخرج" else "Director"
                                } else {
                                    if (strings.isArabic) "ممثل" else "Actor"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (personCredits.isDirector) RoyalGold else Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (strings.isArabic) {
                                "أعماله في السيرفر: $movieCount فيلم • $seriesCount مسلسل"
                            } else {
                                "On server: $movieCount movies • $seriesCount series"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = LiveEmerald,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (!personCredits.isLoadingProfile && personCredits.newlyAddedCount > 0) {
                            Surface(
                                color = LiveEmerald.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    text = if (strings.isArabic) {
                                        "+${personCredits.newlyAddedCount} جديد"
                                    } else {
                                        "+${personCredits.newlyAddedCount} new"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LiveEmerald,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    if (personCredits.bio.isNotBlank()) {
                        Text(
                            text = personCredits.bio,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (personCredits.isLoadingProfile) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CircularProgressIndicator(
                                color = ElectricSky,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (personCredits.works.isNotEmpty()) {
                                    if (strings.isArabic) {
                                        "تم الاحتفاظ بـ ${personCredits.works.size} عمل • جاري إضافة الأعمال الجديدة..."
                                    } else {
                                        "Keeping ${personCredits.works.size} titles • adding new results..."
                                    }
                                } else {
                                    if (strings.isArabic) {
                                        "جاري جلب الصورة والبحث عن كل أعماله في السيرفر..."
                                    } else {
                                        "Loading photo & matching all server titles..."
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricSky,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                AquaIconButton(
                    onClick = onDismiss,
                    icon = Icons.Default.Close,
                    contentDescription = if (strings.isArabic) "إغلاق" else "Close",
                    style = AquaStyle.CORAL,
                    visualSize = 44.dp,
                    iconSize = 22.dp,
                    modifier = Modifier.testTag("person_filmography_close_button"),
                )
            }

            // Quick Filter Chips (All / Movies / Series)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    null to "${strings.allLabel} (${personCredits.works.size})",
                    MediaType.MOVIE to "${strings.navMovies} ($movieCount)",
                    MediaType.SERIES to "${strings.navSeries} ($seriesCount)",
                ).forEach { (filterVal, label) ->
                    val selected = typeFilter == filterVal
                    FilterChip(
                        selected = selected,
                        onClick = { typeFilter = filterVal },
                        label = {
                            Text(
                                text = label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LiveEmerald,
                            selectedLabelColor = ObsidianBlack,
                            containerColor = ElevatedSlate,
                            labelColor = TextPrimary,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = LiveEmerald),
                    )
                }
            }

            HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f))

            if (displayedWorks.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (personCredits.isLoadingProfile) {
                            if (strings.isArabic) "جاري البحث عن أفلام ومسلسلات الممثل في السيرفر..." else "Searching server for actor's movies & series..."
                        } else {
                            if (strings.isArabic) "لا توجد أعمال متوفرة حالياً في السيرفر." else "No titles available on the server."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 148.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("person_filmography_grid"),
                ) {
                    gridItems(displayedWorks, key = { "person_work_${it.id}" }) { work ->
                        MediaPosterCard(
                            item = work,
                            isFavorite = work.id in favoriteIds,
                            isWatched = work.id in watchedIds,
                            cardWidth = null,
                            onClick = {
                                onDismiss()
                                onSelectMedia(work.id)
                            },
                            onToggleFavorite = { onToggleFavorite(work.id) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileManagerSheet(
    strings: PlexoStrings,
    profiles: List<UserProfileEntity>,
    activeProfile: UserProfileEntity?,
    onSelectProfile: (Long) -> Unit,
    onAddProfile: (String, String, Long, Boolean) -> Unit,
    onOpenModeSelector: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    var showCreateForm by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var isKids by remember { mutableStateOf(false) }
    val emojis = listOf("🎬", "🍿", "🦁", "🚀", "🎭", "👑")
    var selectedEmoji by remember { mutableStateOf(emojis.first()) }
    val colors = listOf(0xFFE50914L, 0xFFF5B841L, 0xFF10B981L, 0xFF38BDF8L, 0xFFA855F7L)
    var selectedColor by remember { mutableLongStateOf(colors.first()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = strings.whoIsWatching,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                )
                FilledTonalButton(
                    onClick = {
                        onDismiss()
                        onOpenModeSelector()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_full_mode_selector_button"),
                ) {
                    Text(
                        text = strings.switchModeActionLabel,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(profiles, key = { it.id }) { profile ->
                    val selected = profile.id == activeProfile?.id
                    val mode = com.example.model.CategoryOrderHelper.resolveProfileMode(profile)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onSelectProfile(profile.id)
                                onDismiss()
                            }
                            .padding(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color(profile.avatarColorHex))
                                .then(
                                    if (selected) Modifier.border(3.dp, Color.White, CircleShape)
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(profile.avatarEmoji, style = MaterialTheme.typography.headlineMedium)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) RoyalGold else TextPrimary,
                        )
                        val modeLabel = when (mode) {
                            com.example.model.PlexoProfileMode.KIDS -> if (strings.isArabic) "أطفال" else "Kids"
                            com.example.model.PlexoProfileMode.SPORTS -> if (strings.isArabic) "رياضة" else "Sports"
                            com.example.model.PlexoProfileMode.CUSTOM -> if (strings.isArabic) "خاص" else "Custom"
                            com.example.model.PlexoProfileMode.ORIGINAL -> null
                        }
                        val modeColor = when (mode) {
                            com.example.model.PlexoProfileMode.KIDS -> LiveEmerald
                            com.example.model.PlexoProfileMode.SPORTS -> ElectricSky
                            com.example.model.PlexoProfileMode.CUSTOM -> RoyalGold
                            com.example.model.PlexoProfileMode.ORIGINAL -> TextSecondary
                        }
                        if (modeLabel != null) {
                            Text(
                                text = modeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = modeColor,
                            )
                        }
                    }
                }
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onDismiss()
                                onOpenModeSelector()
                            }
                            .padding(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(ElevatedSlate)
                                .border(1.dp, BorderSubtle, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.Add, contentDescription = strings.addCustomModeButton, tint = RoyalGold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(strings.addCustomModeButton, style = MaterialTheme.typography.labelMedium, color = RoyalGold)
                    }
                }
            }

            if (showCreateForm) {
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(if (strings.isArabic) "اسم المستخدم الجديد" else "New Profile Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    emojis.forEach { emoji ->
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable { selectedEmoji = emoji },
                            shape = CircleShape,
                            color = if (selectedEmoji == emoji) PlexoCrimson else ElevatedSlate,
                        ) {
                            Box(contentAlignment = Alignment.Center) { Text(emoji) }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    colors.forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .then(
                                    if (selectedColor == c) Modifier.border(2.dp, Color.White, CircleShape)
                                    else Modifier
                                )
                                .clickable { selectedColor = c }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (strings.isArabic) "وضع الأطفال والأنيمي (قنوات وأفلام الأطفال فقط)" else "Kids & Anime Mode (Kids channels & titles only)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    Switch(checked = isKids, onCheckedChange = { isKids = it })
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onAddProfile(newName, selectedEmoji, selectedColor, isKids)
                            newName = ""
                            showCreateForm = false
                            onDismiss()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson),
                ) {
                    Text(strings.addProfile)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    strings: PlexoStrings,
    notifications: List<ReleaseNotificationEntity>,
    adminMessages: List<AdminPanelMessage> = emptyList(),
    posterByMediaId: Map<String, String> = emptyMap(),
    onCheckNewReleases: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(strings.notificationsTitle, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                FilledTonalButton(
                    onClick = onCheckNewReleases,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(if (strings.isArabic) "تحديث الآن" else "Check Now")
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (notifications.isEmpty() && adminMessages.isEmpty()) {
                Text(
                    text = if (strings.isArabic) "لا توجد إشعارات جديدة حالياً." else "No new release notifications yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                ) {
                    if (adminMessages.isNotEmpty()) {
                        item(key = "admin_alerts_header") {
                            Text(
                                text = strings.adminAlertsSectionTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = ElectricSky,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        items(adminMessages, key = { "admin_${it.id}" }) { msg ->
                            val isUrgent = msg.priority.equals("URGENT", ignoreCase = true)
                            val accent = if (isUrgent) PlexoCrimson else ElectricSky
                            Card(
                                colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.14f)),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "📣 ${msg.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isUrgent) PlexoCrimson else RoyalGold,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(msg.body, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                }
                            }
                        }
                    }
                    items(notifications, key = { it.id }) { n ->
                        val posterUrl = posterByMediaId[n.mediaId].orEmpty()
                        Card(
                            colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (posterUrl.isNotBlank()) {
                                    Surface(
                                        color = ObsidianBlack,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .width(64.dp)
                                            .height(92.dp),
                                    ) {
                                        AsyncImage(
                                            model = posterUrl,
                                            contentDescription = n.title,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(2.dp),
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(n.title, style = MaterialTheme.typography.titleSmall, color = RoyalGold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(n.body, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
