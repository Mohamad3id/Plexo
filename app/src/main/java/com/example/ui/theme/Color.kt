package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

// Dynamic Compose-backed semantic palette tokens that respond instantaneously to active PlexoAppTheme
val ObsidianBlack: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalPlexoPalette.current.obsidianBlack

val MidnightSurface: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalPlexoPalette.current.midnightSurface

val ElevatedSlate: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalPlexoPalette.current.elevatedSlate

val SurfaceHighlight: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalPlexoPalette.current.surfaceHighlight

val PlexoCrimson: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalPlexoPalette.current.primary

val PlexoCrimsonDark: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalPlexoPalette.current.primaryDark

val RoyalGold: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalPlexoPalette.current.secondary

val VibrantViolet: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalPlexoPalette.current.tertiary

val LiveEmerald: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalPlexoPalette.current.emerald

val ElectricSky: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalPlexoPalette.current.sky

val TextPrimary: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalPlexoPalette.current.textPrimary

val TextSecondary: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalPlexoPalette.current.textSecondary

val TextMuted: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalPlexoPalette.current.textMuted

val BorderSubtle: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalPlexoPalette.current.borderSubtle

val ErrorRose: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalPlexoPalette.current.errorRose

val WarningAmber: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalPlexoPalette.current.warningAmber
