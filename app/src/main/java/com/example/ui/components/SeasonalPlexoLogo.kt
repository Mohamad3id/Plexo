package com.example.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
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
 * Brand logo wrapped in a seasonal/occasion-aware glowing frame with a custom Canvas
 * decorative emblem perched cleanly on the corner without obscuring the core Plexo mark.
 */
@Composable
fun SeasonalPlexoLogo(
    size: Dp,
    modifier: Modifier = Modifier,
    occasion: SeasonalOccasion = LocalSeasonalOccasion.current,
    cornerRadius: Dp = (size * 0.27f),
    showShadow: Boolean = true,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val isSeasonal = occasion != SeasonalOccasion.NONE
    val badgeSize = (size * 0.36f).coerceIn(14.dp, 32.dp)
    val borderWidth = if (size >= 60.dp) 2.5.dp else 1.5.dp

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
                    // Subtle seasonal rim sheen at top edge without covering the logo artwork
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to occasion.glowTop.copy(alpha = 0.24f),
                                    0.32f to Color.Transparent,
                                    0.75f to Color.Transparent,
                                    1.0f to occasion.primaryAccent.copy(alpha = 0.22f),
                                )
                            )
                    )
                }
            }
        }

        if (isSeasonal && size >= 30.dp) {
            val offsetAmt = (badgeSize * 0.22f)
            Surface(
                shape = CircleShape,
                color = occasion.surfaceTint.copy(alpha = 0.96f),
                border = BorderStroke(1.2.dp, occasion.glowTop),
                shadowElevation = if (size >= 60.dp) 6.dp else 2.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = offsetAmt, y = -offsetAmt)
                    .size(badgeSize),
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding((badgeSize * 0.16f).coerceAtLeast(2.dp))) {
                    drawOccasionEmblem(occasion)
                }
            }
        }
    }
}

/**
 * Compact pill displaying the current season or religious/holiday greeting.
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
                text = occasion.emoji,
                style = MaterialTheme.typography.labelSmall,
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = occasion.glowTop,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Lightweight, calm, non-blinking ambient seasonal accents rendered behind screen content.
 * Draws stars/crescents for Islamic occasions, snowflakes for winter/holidays, fireworks sparks
 * for New Year, petals for spring, rays for summer, and leaves for autumn.
 */
@Composable
fun SeasonalAmbientOverlay(
    modifier: Modifier = Modifier,
    occasion: SeasonalOccasion = LocalSeasonalOccasion.current,
) {
    if (occasion == SeasonalOccasion.NONE) return
    val context = LocalContext.current
    val lowRam = remember(context) { DeviceMemoryProfile.isLowRam(context) }

    // Deterministic decorative points so nothing flickers or recomposes randomly
    val dots = remember(occasion, lowRam) {
        val count = if (lowRam) 10 else 20
        val seed = occasion.ordinal * 31 + 17
        List(count) { idx ->
            val fx = (((idx * 37 + seed * 13) % 97) + 1) / 99f
            val fy = (((idx * 23 + seed * 7) % 89) + 1) / 98f
            val r = 2.2f + ((idx * 11 + seed) % 5) * 1.1f
            val isAlt = idx % 2 == 1
            Triple(fx, fy, r to isAlt)
        }
    }

    Canvas(modifier = modifier.clip(RoundedCornerShape(0.dp))) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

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

        // Decorative motif in top-end corner
        when (occasion) {
            SeasonalOccasion.RAMADAN,
            SeasonalOccasion.EID_AL_FITR,
            SeasonalOccasion.EID_AL_ADHA,
            SeasonalOccasion.ISLAMIC_NEW_YEAR,
            SeasonalOccasion.PROPHET_BIRTHDAY -> {
                val cx = w * 0.90f
                val cy = h * 0.15f
                val moonR = minOf(w, h) * 0.065f
                drawCrescentMoon(
                    center = Offset(cx, cy),
                    radius = moonR,
                    color = occasion.glowTop.copy(alpha = 0.22f),
                    cutoutColor = occasion.obsidianTint,
                )
            }
            SeasonalOccasion.NEW_YEAR -> {
                val burstCenter = Offset(w * 0.88f, h * 0.16f)
                val rayLen = minOf(w, h) * 0.085f
                for (i in 0 until 12) {
                    val angle = (i * 30.0) * PI / 180.0
                    val start = Offset(
                        burstCenter.x + (cos(angle) * rayLen * 0.25f).toFloat(),
                        burstCenter.y + (sin(angle) * rayLen * 0.25f).toFloat(),
                    )
                    val end = Offset(
                        burstCenter.x + (cos(angle) * rayLen).toFloat(),
                        burstCenter.y + (sin(angle) * rayLen).toFloat(),
                    )
                    drawLine(
                        color = (if (i % 2 == 0) occasion.particleColorA else occasion.particleColorB).copy(alpha = 0.24f),
                        start = start,
                        end = end,
                        strokeWidth = 2.4f,
                        cap = StrokeCap.Round,
                    )
                }
            }
            SeasonalOccasion.CHRISTMAS,
            SeasonalOccasion.WINTER -> {
                val flakeCenter = Offset(w * 0.89f, h * 0.15f)
                drawSnowflake(
                    center = flakeCenter,
                    radius = minOf(w, h) * 0.055f,
                    color = occasion.particleColorA.copy(alpha = 0.22f),
                )
            }
            else -> Unit
        }

        // Calm drifting accent dots / sparkles / snowflakes
        dots.forEach { (fx, fy, pair) ->
            val (radius, isAlt) = pair
            val pt = Offset(w * fx, h * fy * 0.72f)
            val tint = (if (isAlt) occasion.particleColorB else occasion.particleColorA).copy(alpha = 0.24f)
            when (occasion) {
                SeasonalOccasion.CHRISTMAS, SeasonalOccasion.WINTER -> {
                    if (radius > 4.2f) {
                        drawSnowflake(pt, radius * 1.9f, tint)
                    } else {
                        drawCircle(color = tint, radius = radius, center = pt)
                    }
                }
                SeasonalOccasion.RAMADAN,
                SeasonalOccasion.EID_AL_FITR,
                SeasonalOccasion.EID_AL_ADHA,
                SeasonalOccasion.NEW_YEAR,
                SeasonalOccasion.ISLAMIC_NEW_YEAR,
                SeasonalOccasion.PROPHET_BIRTHDAY -> {
                    if (radius > 4.0f) {
                        drawFourPointStar(pt, radius * 1.8f, tint)
                    } else {
                        drawCircle(color = tint, radius = radius * 0.85f, center = pt)
                    }
                }
                else -> {
                    drawCircle(color = tint, radius = radius * 1.15f, center = pt)
                }
            }
        }
    }
}

private fun DrawScope.drawOccasionEmblem(occasion: SeasonalOccasion) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val r = minOf(size.width, size.height) * 0.44f
    when (occasion) {
        SeasonalOccasion.RAMADAN,
        SeasonalOccasion.EID_AL_FITR,
        SeasonalOccasion.EID_AL_ADHA,
        SeasonalOccasion.ISLAMIC_NEW_YEAR,
        SeasonalOccasion.PROPHET_BIRTHDAY -> {
            drawCrescentMoon(
                center = Offset(c.x - r * 0.08f, c.y),
                radius = r * 0.92f,
                color = occasion.glowTop,
                cutoutColor = occasion.surfaceTint,
            )
            drawFourPointStar(
                center = Offset(c.x + r * 0.42f, c.y - r * 0.36f),
                radius = r * 0.36f,
                color = occasion.primaryAccent,
            )
        }
        SeasonalOccasion.NEW_YEAR -> {
            drawFourPointStar(center = c, radius = r * 0.96f, color = occasion.glowTop)
            drawCircle(color = occasion.secondaryAccent, radius = r * 0.24f, center = c)
        }
        SeasonalOccasion.CHRISTMAS -> {
            drawFourPointStar(center = c, radius = r * 0.92f, color = occasion.secondaryAccent)
            drawCircle(color = occasion.primaryAccent, radius = r * 0.26f, center = c)
        }
        SeasonalOccasion.WINTER -> {
            drawSnowflake(center = c, radius = r * 0.96f, color = occasion.glowTop)
        }
        SeasonalOccasion.SPRING -> {
            for (i in 0 until 5) {
                val angle = (i * 72.0 - 90.0) * PI / 180.0
                val pc = Offset(
                    c.x + (cos(angle) * r * 0.46f).toFloat(),
                    c.y + (sin(angle) * r * 0.46f).toFloat(),
                )
                drawCircle(color = occasion.primaryAccent, radius = r * 0.34f, center = pc)
            }
            drawCircle(color = occasion.tertiaryAccent, radius = r * 0.28f, center = c)
        }
        SeasonalOccasion.SUMMER -> {
            drawCircle(color = occasion.primaryAccent, radius = r * 0.48f, center = c)
            for (i in 0 until 8) {
                val angle = (i * 45.0) * PI / 180.0
                drawLine(
                    color = occasion.glowTop,
                    start = Offset(c.x + (cos(angle) * r * 0.65f).toFloat(), c.y + (sin(angle) * r * 0.65f).toFloat()),
                    end = Offset(c.x + (cos(angle) * r * 0.98f).toFloat(), c.y + (sin(angle) * r * 0.98f).toFloat()),
                    strokeWidth = maxOf(1.6f, r * 0.18f),
                    cap = StrokeCap.Round,
                )
            }
        }
        SeasonalOccasion.AUTUMN -> {
            val leaf = Path().apply {
                moveTo(c.x, c.y - r * 0.95f)
                quadraticBezierTo(c.x + r * 0.95f, c.y - r * 0.15f, c.x, c.y + r * 0.85f)
                quadraticBezierTo(c.x - r * 0.95f, c.y - r * 0.15f, c.x, c.y - r * 0.95f)
                close()
            }
            drawPath(path = leaf, color = occasion.primaryAccent)
            drawLine(
                color = occasion.secondaryAccent,
                start = Offset(c.x, c.y - r * 0.5f),
                end = Offset(c.x, c.y + r * 0.98f),
                strokeWidth = maxOf(1.4f, r * 0.14f),
                cap = StrokeCap.Round,
            )
        }
        SeasonalOccasion.NONE -> Unit
    }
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
