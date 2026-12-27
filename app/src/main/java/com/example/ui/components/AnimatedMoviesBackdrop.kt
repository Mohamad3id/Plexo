package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlexoCrimson
import com.example.ui.theme.RoyalGold
import com.example.util.DeviceMemoryProfile
import kotlin.math.ceil

private sealed interface BackdropPosterSource {
    data class Drawable(@DrawableRes val resId: Int) : BackdropPosterSource
    data class Remote(val url: String, @DrawableRes val fallbackResId: Int) : BackdropPosterSource
}

private val BUNDLED_MOVIE_POSTERS = listOf(
    R.drawable.img_splash_scifi,
    R.drawable.img_splash_action,
    R.drawable.img_splash_epic,
    R.drawable.img_splash_mystery,
)

/**
 * Lightweight, GPU-accelerated animated movie poster wall for launch and brand headers.
 * Uses subtle alternating horizontal scrolling rows tilted like a cinema reel, blending
 * bundled atmospheric WebP posters with optional live catalog posters from the server.
 */
@Composable
fun AnimatedMoviesBackdrop(
    modifier: Modifier = Modifier,
    posterUrls: List<String> = emptyList(),
    scrimAlpha: Float = 0.62f,
    posterAlpha: Float = 0.88f,
    showAmbientSpotlight: Boolean = true,
) {
    val context = LocalContext.current
    val lowRam = remember(context) { DeviceMemoryProfile.isLowRam(context) }
    val isTv = rememberIsTvDevice()
    val liteMode = lowRam || isTv

    val basePosters = remember(posterUrls, liteMode) {
        val cleanedUrls = posterUrls
            .asSequence()
            .map { it.trim() }
            .filter { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
            .distinct()
            .take(if (liteMode) 6 else 12)
            .toList()

        if (cleanedUrls.isEmpty()) {
            BUNDLED_MOVIE_POSTERS.map { BackdropPosterSource.Drawable(it) }
        } else {
            val mixed = ArrayList<BackdropPosterSource>(cleanedUrls.size + BUNDLED_MOVIE_POSTERS.size)
            cleanedUrls.forEachIndexed { idx, url ->
                mixed.add(
                    BackdropPosterSource.Remote(
                        url = url,
                        fallbackResId = BUNDLED_MOVIE_POSTERS[idx % BUNDLED_MOVIE_POSTERS.size],
                    )
                )
            }
            BUNDLED_MOVIE_POSTERS.forEach { resId ->
                mixed.add(BackdropPosterSource.Drawable(resId))
            }
            mixed
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "movies_backdrop_motion")
    val scrollAState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (lowRam) 36_000 else 28_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "movies_row_a",
    )
    val scrollBState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (lowRam) 42_000 else 34_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "movies_row_b",
    )
    val scrollCState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 31_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "movies_row_c",
    )
    val spotlightPulseState = infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4_200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "movies_spotlight_pulse",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .clip(RoundedCornerShape(0.dp)),
    ) {
        val rowCount = if (liteMode) 2 else 3
        val verticalGap = if (liteMode) 14.dp else 12.dp
        val posterGap = 12.dp
        val desiredHeight = (maxHeight / rowCount) * 1.18f
        val tileHeight = desiredHeight.coerceIn(165.dp, 310.dp)
        val tileWidth = (tileHeight * 0.72f).coerceIn(120.dp, 224.dp)

        // Ensure each row loop is wider than the screen diagonal so tiles never gap out
        val minCycleWidthDp = maxOf(maxWidth.value * 1.45f, 920f)
        val unitWidthDp = tileWidth.value + posterGap.value
        val maxTiles = if (liteMode) 8 else 14
        val itemsPerCycle = maxOf(
            basePosters.size.coerceAtMost(maxTiles),
            ceil(minCycleWidthDp / unitWidthDp).toInt().coerceAtMost(maxTiles),
        )
        val density = LocalDensity.current
        val cyclePx = with(density) { (itemsPerCycle * unitWidthDp).dp.toPx() }
        val rowRequiredWidth = (itemsPerCycle * unitWidthDp * 2f).dp

        val rowConfigs = remember(basePosters, itemsPerCycle, rowCount) {
            List(rowCount) { rowIndex ->
                val offset = (rowIndex * 2) % basePosters.size
                List(itemsPerCycle) { idx ->
                    basePosters[(idx + offset) % basePosters.size]
                }
            }
        }

        // Angled cinematic filmstrip wall (GPU transform only)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = -5.5f
                    scaleX = 1.24f
                    scaleY = 1.24f
                }
                .alpha(posterAlpha),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(verticalGap),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                rowConfigs.forEachIndexed { rowIndex, cycle ->
                    val progressState = when (rowIndex) {
                        0 -> scrollAState
                        1 -> scrollBState
                        else -> scrollCState
                    }
                    val moveRight = rowIndex % 2 == 1

                    ScrollingMoviePosterRow(
                        cycle = cycle,
                        tileWidth = tileWidth,
                        tileHeight = tileHeight,
                        posterGap = posterGap,
                        rowRequiredWidth = rowRequiredWidth,
                        lowRam = liteMode,
                        translationXProvider = {
                            val progress = progressState.value
                            if (moveRight) -cyclePx + (progress * cyclePx) else -(progress * cyclePx)
                        },
                    )
                }
            }
        }

        // Cinematic dark gradient scrim + subtle edge vignette for crisp foreground contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ObsidianBlack.copy(alpha = (scrimAlpha + 0.24f).coerceAtMost(0.96f)),
                        0.34f to ObsidianBlack.copy(alpha = scrimAlpha * 0.72f),
                        0.50f to ObsidianBlack.copy(alpha = scrimAlpha * 0.56f),
                        0.72f to ObsidianBlack.copy(alpha = (scrimAlpha + 0.14f).coerceAtMost(0.94f)),
                        1.0f to ObsidianBlack.copy(alpha = (scrimAlpha + 0.34f).coerceAtMost(0.99f)),
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to ObsidianBlack.copy(alpha = 0.78f),
                        0.22f to Color.Transparent,
                        0.78f to Color.Transparent,
                        1.0f to ObsidianBlack.copy(alpha = 0.78f),
                    )
                )
        )

        if (showAmbientSpotlight) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.42f * spotlightPulseState.value }
                    .background(
                        Brush.radialGradient(
                            0.0f to PlexoCrimson.copy(alpha = 0.34f),
                            0.32f to ElectricSky.copy(alpha = 0.18f),
                            0.60f to RoyalGold.copy(alpha = 0.08f),
                            1.0f to Color.Transparent,
                        )
                    )
            )
        }
    }
}

@Composable
private fun ScrollingMoviePosterRow(
    cycle: List<BackdropPosterSource>,
    tileWidth: Dp,
    tileHeight: Dp,
    posterGap: Dp,
    rowRequiredWidth: Dp,
    lowRam: Boolean,
    translationXProvider: () -> Float,
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .requiredWidth(rowRequiredWidth)
            .graphicsLayer {
                translationX = translationXProvider()
            },
        horizontalArrangement = Arrangement.spacedBy(posterGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(2) {
            cycle.forEach { source ->
                Surface(
                    shape = shape,
                    color = Color(0xFF0E1624),
                    border = BorderStroke(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.16f),
                    ),
                    shadowElevation = if (lowRam) 0.dp else 6.dp,
                    modifier = Modifier
                        .width(tileWidth)
                        .height(tileHeight),
                ) {
                    when (source) {
                        is BackdropPosterSource.Drawable -> {
                            Image(
                                painter = painterResource(id = source.resId),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        is BackdropPosterSource.Remote -> {
                            val req = remember(source.url, source.fallbackResId, lowRam) {
                                ImageRequest.Builder(context)
                                    .data(source.url)
                                    .size(if (lowRam) 160 else 240, if (lowRam) 220 else 320)
                                    .allowRgb565(lowRam)
                                    .crossfade(false)
                                    .placeholder(source.fallbackResId)
                                    .error(source.fallbackResId)
                                    .build()
                            }
                            AsyncImage(
                                model = req,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }
    }
}
