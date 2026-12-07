package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PlexoDarkColorScheme = darkColorScheme(
    primary = PlexoCrimson,
    onPrimary = TextPrimary,
    primaryContainer = PlexoCrimsonDark,
    onPrimaryContainer = TextPrimary,
    secondary = RoyalGold,
    onSecondary = ObsidianBlack,
    secondaryContainer = ColorTokens.GoldMutedContainer,
    onSecondaryContainer = RoyalGold,
    tertiary = ElectricSky,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = ElevatedSlate,
    surfaceContainerHigh = SurfaceHighlight,
    outline = BorderSubtle,
    error = ErrorRose,
    onError = TextPrimary,
)

private object ColorTokens {
    val GoldMutedContainer = androidx.compose.ui.graphics.Color(0xFF2E2312)
}

val PlexoShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PlexoTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = PlexoDarkColorScheme,
        typography = PlexoTypography,
        shapes = PlexoShapes,
        content = content,
    )
}
