package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalSeasonalOccasion
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SeasonalOccasion
import com.example.util.DeviceMemoryProfile
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Brand logo wrapped in a seasonal/occasion-aware glowing frame with an animated
 * seasonal topper (Santa hat for Christmas, party hat & sparks for New Year, swaying
 * lantern & crescent moon for Ramadan/Eid, spinning snowflake for Winter, blossom for Spring,
 * radiant sun for Summer, fluttering leaf for Autumn).
 */
@Composable
fun SeasonalPlexoLogo(
    size: Dp,
    modifier: Modifier = Modifier,
    occasion: SeasonalOccasion = LocalSeasonalOccasion.current,
    cornerRadius: Dp = (size * 0.27f),
    showShadow: Boolean = true,
    animate: Boolean = true,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val isSeasonal = occasion != SeasonalOccasion.NONE
    val borderWidth = if (size >= 60.dp) 2.5.dp else 1.5.dp
    val ornamentSize = (size * 0.62f).coerceIn(20.dp, 58.dp)
    val sparkleSize = (size * 0.34f).coerceIn(12.dp, 28.dp)

    val borderBrush = if (isSeasonal) {
        occasion.logoBorderBrush()
    } else {
        Brush.linearGradient(
            listOf(
                Color(0xFFFF2E63),
                Color(0xFFFBBF24),
                Color(0xFF3DF5FF),
            )
        )
    }

    val motion = key(isSeasonal, animate) {
        if (isSeasonal && animate) rememberInfiniteTransition(label = "logo_season_motion") else null
    }
    val sway by key(isSeasonal, animate) {
        if (motion != null) {
            motion.animateFloat(
                initialValue = -1f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2_200, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "logo_sway",
            )
        } else {
            remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
        }
    }
    val spin by key(isSeasonal, animate) {
        if (motion != null) {
            motion.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 12_000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "logo_spin",
            )
        } else {
            remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
        }
    }
    val pulse by key(isSeasonal, animate) {
        if (motion != null) {
            motion.animateFloat(
                initialValue = 0.72f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1_300, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "logo_pulse",
            )
        } else {
            remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
        }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = shape,
            color = ObsidianBlack,
            border = BorderStroke(borderWidth, borderBrush),
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (showShadow) {
                        Modifier.shadow(
                            elevation = if (size >= 60.dp) 16.dp else 4.dp,
                            shape = shape,
                            ambientColor = if (isSeasonal) occasion.primaryAccent else Color(0xFFFF2E63),
                            spotColor = if (isSeasonal) occasion.glowTop else Color(0xFFFBBF24),
                        )
                    } else {
                        Modifier
                    }
                ),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.plexo_app_icon_fg),
                    contentDescription = "Plexo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (isSeasonal) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to occasion.glowTop.copy(alpha = 0.22f * pulse),
                                    0.35f to Color.Transparent,
                                    0.72f to Color.Transparent,
                                    1.0f to occasion.primaryAccent.copy(alpha = 0.24f),
                                )
                            )
                    )
                }
            }
        }

        if (isSeasonal && size >= 28.dp) {
            when (occasion) {
                SeasonalOccasion.CHRISTMAS -> {
                    // Animated Santa Hat perched tilted on the top-end corner of the logo
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = ornamentSize * 0.24f, y = -ornamentSize * 0.44f)
                            .size(ornamentSize)
                            .graphicsLayer {
                                rotationZ = 18f + sway * 7f
                                translationY = sway * 1.8f
                            },
                    ) {
                        drawSantaHat(sway = sway)
                    }
                    // Twinkling golden holiday sparkle on the opposite corner
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = -sparkleSize * 0.22f, y = sparkleSize * 0.18f)
                            .size(sparkleSize)
                            .graphicsLayer {
                                val sc = 0.72f + pulse * 0.34f
                                scaleX = sc
                                scaleY = sc
                                alpha = 0.65f + pulse * 0.35f
                            },
                    ) {
                        drawFourPointStar(
                            center = Offset(this.size.width / 2f, this.size.height / 2f),
                            radius = minOf(this.size.width, this.size.height) * 0.48f,
                            color = occasion.secondaryAccent,
                        )
                    }
                }

                SeasonalOccasion.NEW_YEAR -> {
                    // Festive animated party hat perched on the top-end corner
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = ornamentSize * 0.24f, y = -ornamentSize * 0.46f)
                            .size(ornamentSize)
                            .graphicsLayer {
                                rotationZ = 16f + sway * 9f
                                translationY = sway * 2f
                            },
                    ) {
                        drawNewYearPartyHat(occasion = occasion, pulse = pulse)
                    }
                    // Pulsing golden starburst on the opposite corner
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(x = -sparkleSize * 0.28f, y = -sparkleSize * 0.28f)
                            .size(sparkleSize)
                            .graphicsLayer {
                                val sc = 0.76f + pulse * 0.36f
                                scaleX = sc
                                scaleY = sc
                                rotationZ = spin * 0.5f
                            },
                    ) {
                        drawFireworkBurst(
                            center = Offset(this.size.width / 2f, this.size.height / 2f),
                            radius = minOf(this.size.width, this.size.height) * 0.48f,
                            colorA = occasion.particleColorA,
                            colorB = occasion.particleColorB,
                        )
                    }
                }

                SeasonalOccasion.RAMADAN,
                SeasonalOccasion.EID_AL_ADHA,
                SeasonalOccasion.PROPHET_BIRTHDAY -> {
                    // Swaying hanging Ramadan / Eid lantern on top-end corner
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = ornamentSize * 0.32f, y = -ornamentSize * 0.28f)
                            .size(ornamentSize)
                            .graphicsLayer {
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.05f)
                                rotationZ = sway * 11f
                            },
                    ) {
                        drawRamadanLantern(
                            frameColor = occasion.primaryAccent,
                            glowColor = occasion.glowTop,
                            coreAlpha = 0.65f + pulse * 0.35f,
                        )
                    }
                    // Bobbing crescent + twinkling star on top-start corner
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(x = -sparkleSize * 0.34f, y = -sparkleSize * 0.34f)
                            .size(sparkleSize)
                            .graphicsLayer {
                                translationY = -sway * 2.2f
                                rotationZ = sway * 6f
                            },
                    ) {
                        val c = Offset(this.size.width / 2f, this.size.height / 2f)
                        val r = minOf(this.size.width, this.size.height) * 0.44f
                        drawCrescentMoon(
                            center = Offset(c.x - r * 0.08f, c.y),
                            radius = r * 0.90f,
                            color = occasion.glowTop,
                            cutoutColor = occasion.obsidianTint,
                        )
                        drawFourPointStar(
                            center = Offset(c.x + r * 0.46f, c.y - r * 0.36f),
                            radius = r * (0.28f + pulse * 0.14f),
                            color = occasion.particleColorA,
                        )
                    }
                }

                SeasonalOccasion.EID_AL_FITR,
                SeasonalOccasion.ISLAMIC_NEW_YEAR -> {
                    val badgeSz = (size * 0.46f).coerceIn(18.dp, 40.dp)
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = badgeSz * 0.28f, y = -badgeSz * 0.30f)
                            .size(badgeSz)
                            .graphicsLayer {
                                rotationZ = sway * 9f
                                translationY = sway * 2f
                            },
                    ) {
                        val c = Offset(this.size.width / 2f, this.size.height / 2f)
                        val r = minOf(this.size.width, this.size.height) * 0.44f
                        drawCrescentMoon(
                            center = Offset(c.x - r * 0.08f, c.y),
                            radius = r * 0.92f,
                            color = occasion.glowTop,
                            cutoutColor = occasion.obsidianTint,
                        )
                        drawFourPointStar(
                            center = Offset(c.x + r * 0.44f, c.y - r * 0.34f),
                            radius = r * (0.30f + pulse * 0.15f),
                            color = occasion.primaryAccent,
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = -sparkleSize * 0.2f, y = sparkleSize * 0.2f)
                            .size(sparkleSize)
                            .graphicsLayer {
                                val sc = 0.65f + pulse * 0.38f
                                scaleX = sc
                                scaleY = sc
                            },
                    ) {
                        drawFourPointStar(
                            center = Offset(this.size.width / 2f, this.size.height / 2f),
                            radius = minOf(this.size.width, this.size.height) * 0.44f,
                            color = occasion.particleColorB,
                        )
                    }
                }

                SeasonalOccasion.WINTER -> {
                    val badgeSz = (size * 0.44f).coerceIn(16.dp, 36.dp)
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = badgeSz * 0.26f, y = -badgeSz * 0.28f)
                            .size(badgeSz)
                            .graphicsLayer {
                                rotationZ = spin
                                val sc = 0.90f + pulse * 0.14f
                                scaleX = sc
                                scaleY = sc
                            },
                    ) {
                        drawSnowflake(
                            center = Offset(this.size.width / 2f, this.size.height / 2f),
                            radius = minOf(this.size.width, this.size.height) * 0.46f,
                            color = occasion.glowTop,
                        )
                    }
                }

                SeasonalOccasion.SPRING -> {
                    val badgeSz = (size * 0.44f).coerceIn(16.dp, 36.dp)
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = badgeSz * 0.26f, y = -badgeSz * 0.26f)
                            .size(badgeSz)
                            .graphicsLayer {
                                rotationZ = sway * 16f
                                translationY = sway * 2f
                            },
                    ) {
                        drawBlossomFlower(
                            center = Offset(this.size.width / 2f, this.size.height / 2f),
                            radius = minOf(this.size.width, this.size.height) * 0.45f,
                            petalColor = occasion.primaryAccent,
                            centerColor = occasion.tertiaryAccent,
                        )
                    }
                }

                SeasonalOccasion.SUMMER -> {
                    val badgeSz = (size * 0.44f).coerceIn(16.dp, 36.dp)
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = badgeSz * 0.26f, y = -badgeSz * 0.28f)
                            .size(badgeSz)
                            .graphicsLayer {
                                rotationZ = spin * 0.8f
                                val sc = 0.92f + pulse * 0.14f
                                scaleX = sc
                                scaleY = sc
                            },
                    ) {
                        drawSunEmblem(
                            center = Offset(this.size.width / 2f, this.size.height / 2f),
                            radius = minOf(this.size.width, this.size.height) * 0.46f,
                            coreColor = occasion.primaryAccent,
                            rayColor = occasion.glowTop,
                        )
                    }
                }

                SeasonalOccasion.AUTUMN -> {
                    val badgeSz = (size * 0.44f).coerceIn(16.dp, 36.dp)
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = badgeSz * 0.26f, y = -badgeSz * 0.26f)
                            .size(badgeSz)
                            .graphicsLayer {
                                rotationZ = -18f + sway * 18f
                                translationY = sway * 2.2f
                            },
                    ) {
                        drawAutumnLeaf(
                            center = Offset(this.size.width / 2f, this.size.height / 2f),
                            radius = minOf(this.size.width, this.size.height) * 0.45f,
                            leafColor = occasion.primaryAccent,
                            veinColor = occasion.secondaryAccent,
                        )
                    }
                }

                SeasonalOccasion.NONE -> Unit
            }
        }
    }
}

/**
 * Compact pill displaying the current season or religious/holiday greeting with an animated emoji.
 */
@Composable
fun SeasonalGreetingPill(
    isArabic: Boolean,
    modifier: Modifier = Modifier,
    occasion: SeasonalOccasion = LocalSeasonalOccasion.current,
    useFullGreeting: Boolean = false,
) {
    if (occasion == SeasonalOccasion.NONE) return
    val text = if (useFullGreeting) occasion.greeting(isArabic) else occasion.badgeText(isArabic)
    if (text.isBlank()) return

    val motion = rememberInfiniteTransition(label = "pill_emoji_motion")
    val sway by motion.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pill_emoji_sway",
    )

    val displayEmoji = when (occasion) {
        SeasonalOccasion.CHRISTMAS -> "🎅"
        SeasonalOccasion.RAMADAN -> "🏮"
        else -> occasion.emoji
    }

    Surface(
        color = occasion.surfaceTint.copy(alpha = 0.88f),
        border = BorderStroke(1.1.dp, occasion.glowTop.copy(alpha = 0.72f)),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = displayEmoji,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.graphicsLayer {
                    rotationZ = sway * 11f
                    translationY = -sway * 1.4f
                    val sc = 1.0f + kotlin.math.abs(sway) * 0.08f
                    scaleX = sc
                    scaleY = sc
                },
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = occasion.glowTop,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (occasion == SeasonalOccasion.RAMADAN || occasion == SeasonalOccasion.CHRISTMAS || occasion == SeasonalOccasion.NEW_YEAR) {
                Text(
                    text = if (occasion == SeasonalOccasion.RAMADAN) "🌙" else if (occasion == SeasonalOccasion.CHRISTMAS) "❄️" else "✨",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.graphicsLayer {
                        rotationZ = -sway * 9f
                        alpha = 0.72f + (sway + 1f) * 0.14f
                    },
                )
            }
        }
    }
}

/**
 * Lightweight, GPU-friendly animated ambient seasonal backdrop:
 * - Falling snowflakes for Winter & Christmas + festive fairy lights
 * - Fireworks bursts & falling gold sparkles for New Year
 * - Swaying hanging Ramadan lanterns (فوانيس), crescent moon & twinkling stars for Ramadan / Eid
 * - Drifting petals for Spring, rotating sun rays for Summer, fluttering leaves for Autumn
 */
@Composable
fun SeasonalAmbientOverlay(
    modifier: Modifier = Modifier,
    occasion: SeasonalOccasion = LocalSeasonalOccasion.current,
) {
    if (occasion == SeasonalOccasion.NONE) return
    val context = LocalContext.current
    val lowRam = remember(context) { DeviceMemoryProfile.isLowRam(context) }

    val motion = rememberInfiniteTransition(label = "seasonal_ambient_motion")
    val fallPhase by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (lowRam) 14_000 else 10_500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "seasonal_fall_phase",
    )
    val swayPhase by motion.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3_200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "seasonal_sway_phase",
    )

    val particles = remember(occasion, lowRam) {
        val count = when {
            lowRam -> 12
            occasion == SeasonalOccasion.WINTER || occasion == SeasonalOccasion.CHRISTMAS -> 28
            occasion == SeasonalOccasion.RAMADAN || occasion == SeasonalOccasion.NEW_YEAR -> 24
            else -> 18
        }
        val seed = occasion.ordinal * 31 + 17
        List(count) { idx ->
            val fx = (((idx * 37 + seed * 13) % 97) + 1) / 99f
            val fyOffset = (((idx * 29 + seed * 7) % 100)) / 100f
            val r = 2.6f + ((idx * 11 + seed) % 5) * 1.25f
            val speed = 1 + (idx % 2) // integer speed multiplier keeps loop seamless
            val isAlt = idx % 2 == 1
            SeasonalParticle(fx, fyOffset, r, speed, isAlt, phaseShift = (idx * 0.47f))
        }
    }

    Canvas(modifier = modifier.clip(RoundedCornerShape(0.dp))) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val twoPi = (PI * 2.0).toFloat()

        // Soft corner halo wash
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(occasion.primaryAccent.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(w * 0.88f, h * 0.12f),
                radius = maxOf(w, h) * 0.42f,
            ),
            radius = maxOf(w, h) * 0.42f,
            center = Offset(w * 0.88f, h * 0.12f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(occasion.secondaryAccent.copy(alpha = 0.10f), Color.Transparent),
                center = Offset(w * 0.12f, h * 0.18f),
                radius = maxOf(w, h) * 0.34f,
            ),
            radius = maxOf(w, h) * 0.34f,
            center = Offset(w * 0.12f, h * 0.18f),
        )

        // Hero decorative animated motifs per occasion
        when (occasion) {
            SeasonalOccasion.RAMADAN,
            SeasonalOccasion.EID_AL_FITR,
            SeasonalOccasion.EID_AL_ADHA,
            SeasonalOccasion.ISLAMIC_NEW_YEAR,
            SeasonalOccasion.PROPHET_BIRTHDAY -> {
                // Swaying crescent moon in top-end sky
                val moonCenter = Offset(w * 0.88f, h * 0.16f + swayPhase * 6f)
                val moonR = minOf(w, h) * 0.062f
                drawCrescentMoon(
                    center = moonCenter,
                    radius = moonR,
                    color = occasion.glowTop.copy(alpha = 0.28f),
                    cutoutColor = occasion.obsidianTint,
                )

                // Hanging swaying Ramadan lanterns (فوانيس) from top corners
                val lanternSize = (minOf(w, h) * 0.11f).coerceIn(36f, 92f)
                val flicker = 0.55f + 0.35f * (0.5f + 0.5f * sin(fallPhase * twoPi * 3f))
                val leftChainTop = Offset(w * 0.07f, 0f)
                val leftAngle = swayPhase * 9f
                rotate(degrees = leftAngle, pivot = leftChainTop) {
                    val cordLen = (h * 0.09f).coerceIn(28f, 84f)
                    drawLine(
                        color = occasion.glowTop.copy(alpha = 0.42f),
                        start = leftChainTop,
                        end = Offset(leftChainTop.x, cordLen),
                        strokeWidth = 2f,
                    )
                    drawLanternAt(
                        topCenter = Offset(leftChainTop.x, cordLen),
                        lanternSize = lanternSize,
                        frameColor = occasion.primaryAccent.copy(alpha = 0.62f),
                        glowColor = occasion.glowTop.copy(alpha = 0.62f * flicker),
                    )
                }

                if (!lowRam) {
                    val rightChainTop = Offset(w * 0.93f, 0f)
                    val rightAngle = -swayPhase * 7f
                    rotate(degrees = rightAngle, pivot = rightChainTop) {
                        val cordLen = (h * 0.06f).coerceIn(20f, 56f)
                        drawLine(
                            color = occasion.glowTop.copy(alpha = 0.36f),
                            start = rightChainTop,
                            end = Offset(rightChainTop.x, cordLen),
                            strokeWidth = 1.8f,
                        )
                        drawLanternAt(
                            topCenter = Offset(rightChainTop.x, cordLen),
                            lanternSize = lanternSize * 0.78f,
                            frameColor = occasion.secondaryAccent.copy(alpha = 0.55f),
                            glowColor = occasion.glowTop.copy(alpha = 0.52f * flicker),
                        )
                    }
                }
            }

            SeasonalOccasion.NEW_YEAR -> {
                // Two expanding & fading firework bursts
                val burst1 = (fallPhase * 2f) % 1f
                val burst2 = ((fallPhase * 2f) + 0.5f) % 1f
                drawAnimatedFirework(
                    center = Offset(w * 0.85f, h * 0.17f),
                    maxRadius = minOf(w, h) * 0.11f,
                    progress = burst1,
                    colorA = occasion.particleColorA,
                    colorB = occasion.particleColorB,
                )
                drawAnimatedFirework(
                    center = Offset(w * 0.14f, h * 0.21f),
                    maxRadius = minOf(w, h) * 0.085f,
                    progress = burst2,
                    colorA = occasion.tertiaryAccent,
                    colorB = occasion.particleColorA,
                )
            }

            SeasonalOccasion.CHRISTMAS -> {
                // Subtle warm twinkling fairy lights along the very top edge
                val bulbCount = if (lowRam) 8 else 14
                for (i in 0 until bulbCount) {
                    val bx = (i + 0.5f) / bulbCount * w
                    val by = 6f + sin((i + 0.5f) / bulbCount * PI).toFloat() * 14f
                    val tw = 0.32f + 0.48f * (0.5f + 0.5f * sin(fallPhase * twoPi * 2f + i * 1.1f))
                    val c = when (i % 3) {
                        0 -> occasion.primaryAccent
                        1 -> occasion.secondaryAccent
                        else -> occasion.tertiaryAccent
                    }
                    drawCircle(color = c.copy(alpha = tw * 0.45f), radius = 12f, center = Offset(bx, by))
                    drawCircle(color = c.copy(alpha = tw), radius = 4.2f, center = Offset(bx, by))
                }
            }

            SeasonalOccasion.SUMMER -> {
                val sunCenter = Offset(w * 0.89f, h * 0.14f)
                val sunR = minOf(w, h) * 0.068f
                rotate(degrees = fallPhase * 360f, pivot = sunCenter) {
                    drawSunEmblem(
                        center = sunCenter,
                        radius = sunR,
                        coreColor = occasion.primaryAccent.copy(alpha = 0.22f),
                        rayColor = occasion.glowTop.copy(alpha = 0.26f),
                    )
                }
            }

            else -> Unit
        }

        // Animated looping particles
        particles.forEach { p ->
            when (occasion) {
                SeasonalOccasion.CHRISTMAS, SeasonalOccasion.WINTER -> {
                    // Falling snow drifting diagonally with gentle horizontal sway
                    val yFrac = (p.yOffset + fallPhase * p.speed) % 1f
                    val xDrift = sin(fallPhase * twoPi + p.phaseShift) * 18f
                    val pt = Offset(w * p.xFrac + xDrift, yFrac * (h + 24f) - 12f)
                    val alpha = if (yFrac > 0.88f) (1f - yFrac) / 0.12f * 0.58f else 0.52f
                    val tint = (if (p.isAlt) occasion.particleColorB else occasion.particleColorA).copy(alpha = alpha)
                    if (p.radius > 4.6f) {
                        rotate(degrees = fallPhase * 180f * p.speed + p.phaseShift * 50f, pivot = pt) {
                            drawSnowflake(pt, p.radius * 1.95f, tint)
                        }
                    } else {
                        drawCircle(color = tint, radius = p.radius, center = pt)
                    }
                }

                SeasonalOccasion.RAMADAN,
                SeasonalOccasion.EID_AL_FITR,
                SeasonalOccasion.EID_AL_ADHA,
                SeasonalOccasion.ISLAMIC_NEW_YEAR,
                SeasonalOccasion.PROPHET_BIRTHDAY -> {
                    // Softly twinkling stars drifting gently upward/downward
                    val twinkle = 0.25f + 0.75f * (0.5f + 0.5f * sin(fallPhase * twoPi * p.speed + p.phaseShift * 2f))
                    val bob = sin(fallPhase * twoPi + p.phaseShift) * 7f
                    val pt = Offset(w * p.xFrac, h * (0.08f + p.yOffset * 0.62f) + bob)
                    val tint = (if (p.isAlt) occasion.particleColorB else occasion.particleColorA).copy(alpha = 0.50f * twinkle)
                    if (p.radius > 4.2f) {
                        drawFourPointStar(pt, p.radius * (1.35f + 0.55f * twinkle), tint)
                    } else {
                        drawCircle(color = tint, radius = p.radius * (0.75f + 0.45f * twinkle), center = pt)
                    }
                }

                SeasonalOccasion.NEW_YEAR -> {
                    // Falling golden sparkles & twinkling confetti
                    val yFrac = (p.yOffset + fallPhase * p.speed) % 1f
                    val xDrift = sin(fallPhase * twoPi + p.phaseShift) * 20f
                    val pt = Offset(w * p.xFrac + xDrift, yFrac * (h + 20f) - 10f)
                    val tw = 0.40f + 0.60f * (0.5f + 0.5f * sin(fallPhase * twoPi * 2f + p.phaseShift))
                    val tint = (if (p.isAlt) occasion.particleColorB else occasion.particleColorA).copy(alpha = 0.52f * tw)
                    if (p.radius > 4.5f) {
                        drawFourPointStar(pt, p.radius * 1.8f, tint)
                    } else {
                        drawCircle(color = tint, radius = p.radius * 0.9f, center = pt)
                    }
                }

                SeasonalOccasion.SPRING -> {
                    // Gently drifting cherry blossom petals
                    val yFrac = (p.yOffset + fallPhase * p.speed) % 1f
                    val xDrift = sin(fallPhase * twoPi + p.phaseShift) * 26f
                    val pt = Offset(w * p.xFrac + xDrift, yFrac * (h + 20f) - 10f)
                    val tint = (if (p.isAlt) occasion.particleColorB else occasion.particleColorA).copy(alpha = 0.36f)
                    rotate(degrees = fallPhase * 180f + p.phaseShift * 60f, pivot = pt) {
                        drawOval(
                            color = tint,
                            topLeft = Offset(pt.x - p.radius * 1.4f, pt.y - p.radius * 0.8f),
                            size = Size(p.radius * 2.8f, p.radius * 1.6f),
                        )
                    }
                }

                SeasonalOccasion.AUTUMN -> {
                    // Fluttering falling autumn leaves
                    val yFrac = (p.yOffset + fallPhase * p.speed) % 1f
                    val xDrift = sin(fallPhase * twoPi + p.phaseShift) * 32f
                    val pt = Offset(w * p.xFrac + xDrift, yFrac * (h + 26f) - 13f)
                    val tint = (if (p.isAlt) occasion.particleColorB else occasion.particleColorA).copy(alpha = 0.36f)
                    rotate(degrees = swayPhase * 30f + p.phaseShift * 45f, pivot = pt) {
                        drawAutumnLeaf(pt, p.radius * 1.8f, tint, occasion.glowTop.copy(alpha = 0.25f))
                    }
                }

                SeasonalOccasion.SUMMER -> {
                    // Calm rising warm golden sun motes
                    val yFrac = (1f - ((p.yOffset + fallPhase * p.speed) % 1f))
                    val xDrift = sin(fallPhase * twoPi + p.phaseShift) * 14f
                    val pt = Offset(w * p.xFrac + xDrift, h * (0.10f + yFrac * 0.80f))
                    val tint = (if (p.isAlt) occasion.particleColorB else occasion.particleColorA).copy(alpha = 0.28f)
                    drawCircle(color = tint, radius = p.radius * 1.15f, center = pt)
                }

                SeasonalOccasion.NONE -> Unit
            }
        }
    }
}

private data class SeasonalParticle(
    val xFrac: Float,
    val yOffset: Float,
    val radius: Float,
    val speed: Int,
    val isAlt: Boolean,
    val phaseShift: Float,
)

private fun DrawScope.drawSantaHat(sway: Float) {
    val w = size.width
    val h = size.height
    // Red velvet cone
    val hatPath = Path().apply {
        moveTo(w * 0.14f, h * 0.72f)
        quadraticBezierTo(w * 0.26f, h * 0.16f, w * 0.78f, h * 0.26f)
        quadraticBezierTo(w * 0.90f, h * 0.34f, w * (0.90f + sway * 0.03f), h * (0.50f + sway * 0.03f))
        quadraticBezierTo(w * 0.76f, h * 0.42f, w * 0.62f, h * 0.42f)
        quadraticBezierTo(w * 0.72f, h * 0.56f, w * 0.76f, h * 0.72f)
        close()
    }
    drawPath(
        path = hatPath,
        brush = Brush.linearGradient(
            listOf(Color(0xFFFF3B5C), Color(0xFFDC2626), Color(0xFF991B1B)),
            start = Offset(w * 0.2f, h * 0.2f),
            end = Offset(w * 0.8f, h * 0.8f),
        ),
    )
    // Subtle dark rim outline for contrast on any poster/background
    drawPath(path = hatPath, color = Color.Black.copy(alpha = 0.28f), style = Stroke(width = maxOf(1.2f, w * 0.025f)))
    // Fluffy white brim
    drawRoundRect(
        color = Color(0xFFF8FAFC),
        topLeft = Offset(w * 0.06f, h * 0.66f),
        size = Size(w * 0.78f, h * 0.22f),
        cornerRadius = CornerRadius(h * 0.12f, h * 0.12f),
    )
    drawRoundRect(
        color = Color(0xFFE2E8F0),
        topLeft = Offset(w * 0.06f, h * 0.66f),
        size = Size(w * 0.78f, h * 0.22f),
        cornerRadius = CornerRadius(h * 0.12f, h * 0.12f),
        style = Stroke(width = maxOf(1f, w * 0.02f)),
    )
    // Swaying fluffy pom-pom
    val pomCenter = Offset(w * (0.89f + sway * 0.03f), h * (0.52f + sway * 0.03f))
    drawCircle(color = Color(0xFFF8FAFC), radius = w * 0.135f, center = pomCenter)
    drawCircle(color = Color(0xFFCBD5E1), radius = w * 0.135f, center = pomCenter, style = Stroke(width = maxOf(1f, w * 0.02f)))
}

private fun DrawScope.drawNewYearPartyHat(occasion: SeasonalOccasion, pulse: Float) {
    val w = size.width
    val h = size.height
    val cone = Path().apply {
        moveTo(w * 0.52f, h * 0.14f)
        lineTo(w * 0.16f, h * 0.84f)
        lineTo(w * 0.84f, h * 0.84f)
        close()
    }
    drawPath(
        path = cone,
        brush = Brush.verticalGradient(listOf(occasion.glowTop, occasion.primaryAccent, Color(0xFF6366F1))),
    )
    // Decorative diagonal stripes
    drawLine(
        color = occasion.secondaryAccent.copy(alpha = 0.9f),
        start = Offset(w * 0.34f, h * 0.48f),
        end = Offset(w * 0.72f, h * 0.60f),
        strokeWidth = maxOf(2f, w * 0.07f),
        cap = StrokeCap.Round,
    )
    drawLine(
        color = occasion.tertiaryAccent.copy(alpha = 0.9f),
        start = Offset(w * 0.25f, h * 0.68f),
        end = Offset(w * 0.78f, h * 0.79f),
        strokeWidth = maxOf(2f, w * 0.065f),
        cap = StrokeCap.Round,
    )
    // Brim trim
    drawRoundRect(
        color = Color(0xFFFDE68A),
        topLeft = Offset(w * 0.12f, h * 0.78f),
        size = Size(w * 0.76f, h * 0.13f),
        cornerRadius = CornerRadius(h * 0.08f, h * 0.08f),
    )
    // Sparkling star pom-pom on top
    drawFourPointStar(
        center = Offset(w * 0.52f, h * 0.14f),
        radius = w * (0.14f + pulse * 0.05f),
        color = Color(0xFFFFFBEB),
    )
}

private fun DrawScope.drawRamadanLantern(
    frameColor: Color,
    glowColor: Color,
    coreAlpha: Float,
) {
    val w = size.width
    val h = size.height
    // Hanging ring + chain
    drawCircle(
        color = frameColor,
        radius = w * 0.09f,
        center = Offset(w * 0.5f, h * 0.08f),
        style = Stroke(width = maxOf(1.5f, w * 0.04f)),
    )
    drawLanternAt(
        topCenter = Offset(w * 0.5f, h * 0.16f),
        lanternSize = minOf(w, h) * 0.80f,
        frameColor = frameColor,
        glowColor = glowColor.copy(alpha = coreAlpha),
    )
}

private fun DrawScope.drawLanternAt(
    topCenter: Offset,
    lanternSize: Float,
    frameColor: Color,
    glowColor: Color,
) {
    val cx = topCenter.x
    val y0 = topCenter.y
    val domeH = lanternSize * 0.22f
    val bodyH = lanternSize * 0.44f
    val baseH = lanternSize * 0.14f
    val bodyW = lanternSize * 0.50f

    // Warm outer halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glowColor.copy(alpha = glowColor.alpha * 0.58f), Color.Transparent),
            center = Offset(cx, y0 + domeH + bodyH * 0.5f),
            radius = lanternSize * 0.72f,
        ),
        radius = lanternSize * 0.72f,
        center = Offset(cx, y0 + domeH + bodyH * 0.5f),
    )

    // Dome cap
    val dome = Path().apply {
        moveTo(cx, y0)
        quadraticBezierTo(cx + bodyW * 0.55f, y0 + domeH * 0.35f, cx + bodyW * 0.52f, y0 + domeH)
        lineTo(cx - bodyW * 0.52f, y0 + domeH)
        quadraticBezierTo(cx - bodyW * 0.55f, y0 + domeH * 0.35f, cx, y0)
        close()
    }
    drawPath(path = dome, color = frameColor)

    // Glowing glass body
    val bodyPath = Path().apply {
        moveTo(cx - bodyW * 0.46f, y0 + domeH)
        lineTo(cx + bodyW * 0.46f, y0 + domeH)
        lineTo(cx + bodyW * 0.36f, y0 + domeH + bodyH)
        lineTo(cx - bodyW * 0.36f, y0 + domeH + bodyH)
        close()
    }
    drawPath(
        path = bodyPath,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFBEB).copy(alpha = glowColor.alpha), glowColor, frameColor.copy(alpha = 0.85f)),
            center = Offset(cx, y0 + domeH + bodyH * 0.5f),
            radius = bodyH * 0.75f,
        ),
    )
    // Ornate brass bars
    drawPath(path = bodyPath, color = frameColor, style = Stroke(width = maxOf(1.6f, lanternSize * 0.045f)))
    drawLine(
        color = frameColor,
        start = Offset(cx, y0 + domeH),
        end = Offset(cx, y0 + domeH + bodyH),
        strokeWidth = maxOf(1.2f, lanternSize * 0.03f),
    )

    // Pedestal base
    val basePath = Path().apply {
        moveTo(cx - bodyW * 0.40f, y0 + domeH + bodyH)
        lineTo(cx + bodyW * 0.40f, y0 + domeH + bodyH)
        lineTo(cx + bodyW * 0.50f, y0 + domeH + bodyH + baseH)
        lineTo(cx - bodyW * 0.50f, y0 + domeH + bodyH + baseH)
        close()
    }
    drawPath(path = basePath, color = frameColor)
}

private fun DrawScope.drawAnimatedFirework(
    center: Offset,
    maxRadius: Float,
    progress: Float,
    colorA: Color,
    colorB: Color,
) {
    val alpha = (1f - progress).coerceIn(0f, 1f) * 0.48f
    val innerR = maxRadius * progress * 0.35f
    val outerR = maxRadius * (0.2f + progress * 0.8f)
    for (i in 0 until 12) {
        val angle = (i * 30.0) * PI / 180.0
        val start = Offset(
            center.x + (cos(angle) * innerR).toFloat(),
            center.y + (sin(angle) * innerR).toFloat(),
        )
        val end = Offset(
            center.x + (cos(angle) * outerR).toFloat(),
            center.y + (sin(angle) * outerR).toFloat(),
        )
        val c = if (i % 2 == 0) colorA else colorB
        drawLine(
            color = c.copy(alpha = alpha),
            start = start,
            end = end,
            strokeWidth = 2.6f * (1f - progress * 0.4f),
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = c.copy(alpha = alpha * 1.1f),
            radius = 2.8f,
            center = end,
        )
    }
}

private fun DrawScope.drawFireworkBurst(
    center: Offset,
    radius: Float,
    colorA: Color,
    colorB: Color,
) {
    for (i in 0 until 8) {
        val angle = (i * 45.0) * PI / 180.0
        drawLine(
            color = if (i % 2 == 0) colorA else colorB,
            start = Offset(
                center.x + (cos(angle) * radius * 0.25f).toFloat(),
                center.y + (sin(angle) * radius * 0.25f).toFloat(),
            ),
            end = Offset(
                center.x + (cos(angle) * radius).toFloat(),
                center.y + (sin(angle) * radius).toFloat(),
            ),
            strokeWidth = maxOf(1.5f, radius * 0.16f),
            cap = StrokeCap.Round,
        )
    }
    drawCircle(color = Color(0xFFFFFBEB), radius = radius * 0.24f, center = center)
}

private fun DrawScope.drawCrescentMoon(
    center: Offset,
    radius: Float,
    color: Color,
    cutoutColor: Color,
) {
    drawCircle(color = color, radius = radius, center = center)
    drawCircle(
        color = cutoutColor,
        radius = radius * 0.80f,
        center = Offset(center.x + radius * 0.34f, center.y - radius * 0.14f),
    )
}

private fun DrawScope.drawSnowflake(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val stroke = maxOf(1.5f, radius * 0.14f)
    for (i in 0 until 3) {
        val angle = (i * 60.0) * PI / 180.0
        val dx = (cos(angle) * radius).toFloat()
        val dy = (sin(angle) * radius).toFloat()
        drawLine(
            color = color,
            start = Offset(center.x - dx, center.y - dy),
            end = Offset(center.x + dx, center.y + dy),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
    drawCircle(color = color, radius = radius * 0.18f, center = center)
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val inner = radius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawBlossomFlower(
    center: Offset,
    radius: Float,
    petalColor: Color,
    centerColor: Color,
) {
    for (i in 0 until 5) {
        val angle = (i * 72.0 - 90.0) * PI / 180.0
        val pc = Offset(
            center.x + (cos(angle) * radius * 0.46f).toFloat(),
            center.y + (sin(angle) * radius * 0.46f).toFloat(),
        )
        drawCircle(color = petalColor, radius = radius * 0.34f, center = pc)
    }
    drawCircle(color = centerColor, radius = radius * 0.28f, center = center)
}

private fun DrawScope.drawSunEmblem(
    center: Offset,
    radius: Float,
    coreColor: Color,
    rayColor: Color,
) {
    drawCircle(color = coreColor, radius = radius * 0.48f, center = center)
    for (i in 0 until 8) {
        val angle = (i * 45.0) * PI / 180.0
        drawLine(
            color = rayColor,
            start = Offset(
                center.x + (cos(angle) * radius * 0.65f).toFloat(),
                center.y + (sin(angle) * radius * 0.65f).toFloat(),
            ),
            end = Offset(
                center.x + (cos(angle) * radius * 0.98f).toFloat(),
                center.y + (sin(angle) * radius * 0.98f).toFloat(),
            ),
            strokeWidth = maxOf(1.6f, radius * 0.16f),
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawAutumnLeaf(
    center: Offset,
    radius: Float,
    leafColor: Color,
    veinColor: Color,
) {
    val leaf = Path().apply {
        moveTo(center.x, center.y - radius * 0.95f)
        quadraticBezierTo(center.x + radius * 0.95f, center.y - radius * 0.15f, center.x, center.y + radius * 0.85f)
        quadraticBezierTo(center.x - radius * 0.95f, center.y - radius * 0.15f, center.x, center.y - radius * 0.95f)
        close()
    }
    drawPath(path = leaf, color = leafColor)
    drawLine(
        color = veinColor,
        start = Offset(center.x, center.y - radius * 0.5f),
        end = Offset(center.x, center.y + radius * 0.98f),
        strokeWidth = maxOf(1.4f, radius * 0.14f),
        cap = StrokeCap.Round,
    )
}
