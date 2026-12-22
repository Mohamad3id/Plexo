package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class AquaColorSpec(
    val topGloss: Color,
    val midFill: Color,
    val bottomDepth: Color,
    val rimLight: Color,
    val bottomGlow: Color,
    val contentColor: Color,
)

enum class AquaStyle {
    OCEAN,
    LAGOON,
    CORAL,
    AMETHYST,
    AMBER,
    SKY,
    FROST,
}

object AquaPalette {
    val ocean = AquaColorSpec(
        topGloss = Color(0xFF3DF5FF),
        midFill = Color(0xFF00A8FF),
        bottomDepth = Color(0xFF0056B3),
        rimLight = Color(0xFFC2F9FF),
        bottomGlow = Color(0xFF5CE1E6),
        contentColor = Color.White,
    )
    val lagoon = AquaColorSpec(
        topGloss = Color(0xFF56FFD9),
        midFill = Color(0xFF00C99A),
        bottomDepth = Color(0xFF006D68),
        rimLight = Color(0xFFD1FFF3),
        bottomGlow = Color(0xFF3DF5C7),
        contentColor = Color.White,
    )
    val coral = AquaColorSpec(
        topGloss = Color(0xFFFF88AE),
        midFill = Color(0xFFFF246E),
        bottomDepth = Color(0xFFA80046),
        rimLight = Color(0xFFFFDCE8),
        bottomGlow = Color(0xFFFF6B9E),
        contentColor = Color.White,
    )
    val amethyst = AquaColorSpec(
        topGloss = Color(0xFFDE9BFF),
        midFill = Color(0xFF8C42FF),
        bottomDepth = Color(0xFF4712A3),
        rimLight = Color(0xFFF3DBFF),
        bottomGlow = Color(0xFFC27CFF),
        contentColor = Color.White,
    )
    val amber = AquaColorSpec(
        topGloss = Color(0xFFFFEC80),
        midFill = Color(0xFFFFA51A),
        bottomDepth = Color(0xFFC45B00),
        rimLight = Color(0xFFFFF5CC),
        bottomGlow = Color(0xFFFFD059),
        contentColor = Color(0xFF1A1002),
    )
    val sky = AquaColorSpec(
        topGloss = Color(0xFF91EAFF),
        midFill = Color(0xFF289EFF),
        bottomDepth = Color(0xFF124EB8),
        rimLight = Color(0xFFDCF6FF),
        bottomGlow = Color(0xFF67D5FF),
        contentColor = Color.White,
    )
    val frost = AquaColorSpec(
        topGloss = Color(0x55A7F3FF),
        midFill = Color(0x331B4563),
        bottomDepth = Color(0x55091D2E),
        rimLight = Color(0x998BE9FF),
        bottomGlow = Color(0x4438BDF8),
        contentColor = Color(0xFFF0FBFF),
    )

    fun spec(style: AquaStyle): AquaColorSpec = when (style) {
        AquaStyle.OCEAN -> ocean
        AquaStyle.LAGOON -> lagoon
        AquaStyle.CORAL -> coral
        AquaStyle.AMETHYST -> amethyst
        AquaStyle.AMBER -> amber
        AquaStyle.SKY -> sky
        AquaStyle.FROST -> frost
    }

    fun fromAccent(accent: Color, vibrant: Boolean = true): AquaColorSpec {
        if (!vibrant) {
            return AquaColorSpec(
                topGloss = lerp(accent, Color.White, 0.35f).copy(alpha = 0.28f),
                midFill = accent.copy(alpha = 0.20f),
                bottomDepth = lerp(accent, Color(0xFF04121F), 0.72f).copy(alpha = 0.62f),
                rimLight = lerp(accent, Color.White, 0.45f).copy(alpha = 0.65f),
                bottomGlow = accent.copy(alpha = 0.36f),
                contentColor = Color(0xFFF2FBFF),
            )
        }
        val top = lerp(accent, Color.White, 0.36f)
        val bottom = lerp(accent, Color(0xFF021627), 0.48f)
        val rim = lerp(accent, Color.White, 0.62f)
        val glow = lerp(accent, Color.White, 0.20f)
        val useDarkText = accent.luminance() > 0.62f
        return AquaColorSpec(
            topGloss = top,
            midFill = accent,
            bottomDepth = bottom,
            rimLight = rim,
            bottomGlow = glow,
            contentColor = if (useDarkText) Color(0xFF061622) else Color.White,
        )
    }
}

/**
 * Draws a crisp glossy liquid-water (Aqua) button backdrop with multi-stop vertical gradient,
 * upper specular water sheen, subtle bottom caustic bounce, and crystalline rim border.
 */
fun Modifier.aquaLiquidSurface(
    colors: AquaColorSpec,
    shape: Shape = RoundedCornerShape(999.dp),
    borderWidth: Dp = 1.3.dp,
    shadowElevation: Dp = 6.dp,
    focusedScale: Float = 1.045f,
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) focusedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.70f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "aqua_focus_scale",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
        .shadow(
            elevation = if (isFocused) shadowElevation + 4.dp else shadowElevation,
            shape = shape,
            ambientColor = colors.midFill.copy(alpha = 0.65f),
            spotColor = colors.topGloss.copy(alpha = 0.72f),
        )
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                0.0f to colors.topGloss,
                0.46f to colors.midFill,
                1.0f to colors.bottomDepth,
            ),
            shape = shape,
        )
        .drawBehind {
            val w = size.width
            val h = size.height
            // Upper specular glass/water highlight capsule
            val sheenHeight = (h * 0.44f).coerceAtLeast(6f)
            val sheenInsetX = (w * 0.045f).coerceAtMost(10f)
            val sheenTop = (h * 0.07f).coerceAtMost(4f)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.62f),
                        Color.White.copy(alpha = 0.08f),
                    ),
                    startY = sheenTop,
                    endY = sheenTop + sheenHeight,
                ),
                topLeft = Offset(sheenInsetX, sheenTop),
                size = Size((w - sheenInsetX * 2f).coerceAtLeast(0f), sheenHeight),
                cornerRadius = CornerRadius(sheenHeight * 0.65f, sheenHeight * 0.65f),
            )
            // Soft bottom caustic water reflection
            val causticHeight = (h * 0.24f).coerceAtLeast(4f)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        colors.bottomGlow.copy(alpha = 0.34f),
                    ),
                    startY = h - causticHeight,
                    endY = h,
                ),
                topLeft = Offset(sheenInsetX, h - causticHeight),
                size = Size((w - sheenInsetX * 2f).coerceAtLeast(0f), causticHeight),
                cornerRadius = CornerRadius(causticHeight * 0.5f, causticHeight * 0.5f),
            )
        }
        .border(
            border = BorderStroke(
                width = if (isFocused) 2.6.dp else borderWidth,
                brush = Brush.verticalGradient(
                    listOf(
                        if (isFocused) Color.White else colors.rimLight.copy(alpha = 0.92f),
                        if (isFocused) colors.topGloss else colors.midFill.copy(alpha = 0.65f),
                        colors.bottomGlow.copy(alpha = if (isFocused) 0.95f else 0.72f),
                    )
                ),
            ),
            shape = shape,
        )
}

@Composable
fun AquaButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: AquaStyle = AquaStyle.OCEAN,
    colors: AquaColorSpec = AquaPalette.spec(style),
    shape: Shape = RoundedCornerShape(999.dp),
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val effectiveColors = if (enabled) {
        colors
    } else {
        colors.copy(
            topGloss = colors.topGloss.copy(alpha = 0.35f),
            midFill = colors.midFill.copy(alpha = 0.30f),
            bottomDepth = colors.bottomDepth.copy(alpha = 0.35f),
            rimLight = colors.rimLight.copy(alpha = 0.35f),
            contentColor = colors.contentColor.copy(alpha = 0.55f),
        )
    }
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .aquaLiquidSurface(
                colors = effectiveColors,
                shape = shape,
                shadowElevation = if (enabled) 6.dp else 0.dp,
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides effectiveColors.contentColor) {
            content()
        }
    }
}

@Composable
fun AquaActionPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    style: AquaStyle = AquaStyle.OCEAN,
    colors: AquaColorSpec = AquaPalette.spec(style),
    shape: Shape = RoundedCornerShape(999.dp),
    enabled: Boolean = true,
    fillWidth: Boolean = false,
) {
    AquaButton(
        onClick = onClick,
        style = style,
        colors = colors,
        shape = shape,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = if (fillWidth) modifier.fillMaxWidth() else modifier,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AquaPillBox(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: AquaStyle = AquaStyle.FROST,
    colors: AquaColorSpec = AquaPalette.spec(style),
    shape: Shape = RoundedCornerShape(999.dp),
    borderWidth: Dp = 1.2.dp,
    shadowElevation: Dp = 4.dp,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .aquaLiquidSurface(
                colors = colors,
                shape = shape,
                borderWidth = borderWidth,
                shadowElevation = shadowElevation,
            )
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            ),
        contentAlignment = contentAlignment,
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.contentColor) {
            content()
        }
    }
}

@Composable
fun AquaIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    style: AquaStyle = AquaStyle.OCEAN,
    colors: AquaColorSpec = AquaPalette.spec(style),
    visualSize: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    shape: Shape = CircleShape,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(visualSize)
            .aquaLiquidSurface(
                colors = colors,
                shape = shape,
                borderWidth = 1.2.dp,
                shadowElevation = 5.dp,
                focusedScale = 1.09f,
            )
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.contentColor,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Crisp crystalline Aqua frame/card surface for containers, panels, channel rows, and modals.
 */
fun Modifier.aquaGlassFrame(
    shape: Shape = RoundedCornerShape(18.dp),
    accent: Color = Color(0xFF3DF5FF),
    containerColor: Color = Color(0xCC061C2E),
    borderWidth: Dp = 1.2.dp,
    focusedScale: Float = 1.0f,
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused && focusedScale > 1f) focusedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "aqua_frame_scale",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                listOf(
                    lerp(containerColor, accent, 0.14f),
                    containerColor,
                    lerp(containerColor, Color(0xFF020C16), 0.35f),
                )
            ),
            shape = shape,
        )
        .drawBehind {
            val h = size.height
            val sheenH = (h * 0.30f).coerceIn(8f, 38f)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.12f),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = sheenH,
                ),
            )
        }
        .border(
            border = BorderStroke(
                width = if (isFocused) 2.2.dp else borderWidth,
                brush = Brush.linearGradient(
                    listOf(
                        if (isFocused) Color.White else lerp(accent, Color.White, 0.45f).copy(alpha = 0.72f),
                        accent.copy(alpha = if (isFocused) 0.95f else 0.42f),
                        lerp(accent, Color(0xFF8C42FF), 0.35f).copy(alpha = if (isFocused) 0.85f else 0.36f),
                    )
                ),
            ),
            shape = shape,
        )
}

fun aquaGlassBorder(
    accent: Color = Color(0xFF3DF5FF),
    width: Dp = 1.2.dp,
    alpha: Float = 0.68f,
): BorderStroke = BorderStroke(
    width = width,
    brush = Brush.linearGradient(
        listOf(
            lerp(accent, Color.White, 0.48f).copy(alpha = alpha),
            accent.copy(alpha = alpha * 0.62f),
            Color(0xFF56FFD9).copy(alpha = alpha * 0.55f),
        )
    ),
)

