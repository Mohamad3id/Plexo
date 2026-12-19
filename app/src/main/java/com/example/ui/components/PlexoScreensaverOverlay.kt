package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.translation.LocalMetadataTranslator
import com.example.localization.PlexoStrings
import com.example.model.MediaItem
import com.example.model.WeatherInfo
import com.example.ui.theme.LocalPlexoPalette
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlexoScreensaverOverlay(
    items: List<MediaItem>,
    slideDurationSeconds: Int,
    weatherInfo: WeatherInfo?,
    strings: PlexoStrings,
    onDismiss: () -> Unit,
) {
    BackHandler { onDismiss() }

    val themeSpec = LocalPlexoPalette.current
    val safeItems = remember(items) {
        items.filter { it.backdropUrl.isNotBlank() || it.posterUrl.isNotBlank() }
            .ifEmpty { items }
            .take(18)
    }
    var currentIndex by remember(safeItems.size) { mutableIntStateOf(0) }
    var clockText by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
        val fmt = SimpleDateFormat("HH:mm", Locale.US)
        while (true) {
            clockText = fmt.format(Date())
            delay(15_000L)
        }
    }

    val safeSlideMs = slideDurationSeconds.coerceIn(4, 60) * 1000L
    LaunchedEffect(safeItems.size, safeSlideMs) {
        if (safeItems.size > 1) {
            while (true) {
                delay(safeSlideMs)
                currentIndex = (currentIndex + 1) % safeItems.size
            }
        }
    }

    val kenBurnsTransition = rememberInfiniteTransition(label = "screensaver_ken_burns")
    val zoomScale by kenBurnsTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.13f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "screensaver_scale",
    )
    val panX by kenBurnsTransition.animateFloat(
        initialValue = -18f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "screensaver_pan_x",
    )

    val context = androidx.compose.ui.platform.LocalContext.current
    val activeItem = safeItems.getOrNull(currentIndex)
    val nextItem = if (safeItems.size > 1) safeItems.getOrNull((currentIndex + 1) % safeItems.size) else null

    LaunchedEffect(nextItem?.id, nextItem?.backdropUrl, nextItem?.posterUrl) {
        val nextArt = nextItem?.let {
            com.example.screensaver.upgradeImageUrlToHighRes(it.backdropUrl.ifBlank { it.posterUrl })
        }.orEmpty()
        if (nextArt.isNotBlank()) {
            val preloadReq = coil.request.ImageRequest.Builder(context)
                .data(nextArt)
                .size(coil.size.Size.ORIGINAL)
                .precision(coil.size.Precision.INEXACT)
                .allowRgb565(false)
                .crossfade(false)
                .build()
            coil.Coil.imageLoader(context).enqueue(preloadReq)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    onDismiss()
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .testTag("plexo_screensaver_overlay"),
    ) {
        if (activeItem != null) {
            AnimatedContent(
                targetState = activeItem,
                transitionSpec = {
                    fadeIn(tween(900)) togetherWith fadeOut(tween(900))
                },
                label = "screensaver_slide_crossfade",
                modifier = Modifier.fillMaxSize(),
            ) { item ->
                val rawArtwork = item.backdropUrl.ifBlank { item.posterUrl }
                val highResArtwork = remember(rawArtwork) {
                    com.example.screensaver.upgradeImageUrlToHighRes(rawArtwork)
                }
                val artworkRequest = remember(highResArtwork, context) {
                    coil.request.ImageRequest.Builder(context)
                        .data(highResArtwork)
                        .size(coil.size.Size.ORIGINAL)
                        .precision(coil.size.Precision.INEXACT)
                        .allowRgb565(false)
                        .crossfade(false)
                        .build()
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = artworkRequest,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                                translationX = panX
                            },
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        ObsidianBlack.copy(alpha = 0.38f),
                                        ObsidianBlack.copy(alpha = 0.10f),
                                        ObsidianBlack.copy(alpha = 0.72f),
                                        ObsidianBlack.copy(alpha = 0.94f),
                                    )
                                )
                            )
                    )
                }
            }
        }

        // Top Ambient Header: Branding + Live Clock & Weather
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = themeSpec.primary.copy(alpha = 0.9f),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(
                    text = strings.screensaverLatestBadge,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (weatherInfo != null) {
                    Surface(
                        color = ObsidianBlack.copy(alpha = 0.62f),
                        border = BorderStroke(1.dp, themeSpec.secondary.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Default.WbSunny, contentDescription = null, tint = themeSpec.secondary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${weatherInfo.temperatureC}°C • ${weatherInfo.city}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                if (clockText.isNotBlank()) {
                    Surface(
                        color = ObsidianBlack.copy(alpha = 0.68f),
                        border = BorderStroke(1.dp, themeSpec.emerald.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Default.AccessTime, contentDescription = null, tint = themeSpec.emerald, modifier = Modifier.size(16.dp))
                            Text(
                                text = clockText,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }
        }

        // Bottom Showcase Details
        if (activeItem != null) {
            val genres = remember(activeItem.id, strings.isArabic) {
                LocalMetadataTranslator.resolveCardGenreBadges(activeItem, strings.isArabic)
            }
            val synopsis = remember(activeItem.id, activeItem.overview, activeItem.overviewAr, strings.isArabic) {
                LocalMetadataTranslator.buildDisplaySynopsis(activeItem, strings.isArabic)
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .systemBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (activeItem.posterUrl.isNotBlank()) {
                        AsyncImage(
                            model = activeItem.posterUrl,
                            contentDescription = activeItem.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(78.dp)
                                .height(114.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = activeItem.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(color = themeSpec.secondary, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = activeItem.qualityLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ObsidianBlack,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            Surface(
                                color = ObsidianBlack.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = themeSpec.secondary, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = String.format(Locale.US, "%.1f", activeItem.rating.takeIf { it.isFinite() } ?: 0.0),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            if (activeItem.year > 1900) {
                                Surface(color = ObsidianBlack.copy(alpha = 0.72f), shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        text = activeItem.year.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            genres.forEach { genre ->
                                Surface(
                                    color = themeSpec.primary.copy(alpha = 0.28f),
                                    border = BorderStroke(0.8.dp, themeSpec.secondary.copy(alpha = 0.55f)),
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = genre,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = themeSpec.secondary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                        if (synopsis.isNotBlank()) {
                            Text(
                                text = synopsis,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 680.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        safeItems.indices.forEach { idx ->
                            val active = idx == currentIndex
                            Box(
                                modifier = Modifier
                                    .width(if (active) 22.dp else 7.dp)
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(if (active) themeSpec.emerald else Color.White.copy(alpha = 0.35f)),
                            )
                        }
                    }
                    Text(
                        text = strings.screensaverWakeHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                    )
                }
            }
        }
    }
}
