package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.Typeface
import android.os.Build
import android.os.SystemClock
import android.util.TypedValue
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import com.example.data.translation.LocalMetadataTranslator
import com.example.player.PlaybackEndedAction
import com.example.player.PlayerBackAction
import com.example.player.computeSeekTargetMs
import com.example.player.formatSeekDeltaBadge
import com.example.player.resolvePlaybackEndedAction
import com.example.player.resolvePlayerBackAction
import com.example.player.resolveProgressiveSeekDeltaMs
import com.example.player.resolveVodResumePositionMs
import com.example.player.shouldAcceptPolledPositionMs
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import com.example.data.network.MediaGroupingUtils
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.example.localization.PlexoStrings
import com.example.model.ChannelEpgSummary
import com.example.model.MediaItem
import com.example.model.PicturePreset
import com.example.model.PlaybackConfig
import com.example.model.PlayerEngineMode
import com.example.ui.components.AquaActionPill
import com.example.ui.components.AquaButton
import com.example.ui.components.AquaIconButton
import com.example.ui.components.AquaPalette
import com.example.ui.components.AquaStyle
import com.example.ui.components.aquaGlassBorder
import com.example.ui.components.aquaLiquidSurface
import com.example.model.RemoteColorAction
import com.example.model.RemoteColorButton
import com.example.model.RemoteColorShortcutsConfig
import com.example.model.SubtitleColorOption
import com.example.model.SubtitleStyleConfig
import com.example.player.PlayerTelemetry
import com.example.player.PlexoPlayerFactory
import com.example.player.QualityCap
import com.example.player.SystemPlaybackHandle
import com.example.player.SystemVideoSurface
import com.example.player.TrackOption
import com.example.player.VideoTrackInfo
import com.example.player.VlcPlaybackHandle
import com.example.player.VlcVideoSurface
import com.example.ui.components.rememberIsTvDevice
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlexoCrimson
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private fun PlayerEngineMode.usesMedia3(): Boolean =
    this == PlayerEngineMode.ULTRA_4K || this == PlayerEngineMode.EXOPLAYER

private enum class PlayerSheetType {
    QUALITY, AUDIO, SUBTITLES, SPEED, PICTURE, CHANNELS, ENGINE, LIVE_CONTROLS
}

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlayerScreen(
    strings: PlexoStrings,
    config: PlaybackConfig,
    initialPreset: PicturePreset,
    initialSpeed: Float,
    playerEngine: PlayerEngineMode = PlayerEngineMode.AUTO,
    liveChannels: List<MediaItem> = emptyList(),
    epgMap: Map<String, ChannelEpgSummary> = emptyMap(),
    subtitleStyle: SubtitleStyleConfig = SubtitleStyleConfig(),
    remoteShortcuts: RemoteColorShortcutsConfig = RemoteColorShortcutsConfig(),
    isInPipMode: Boolean = false,
    canEnterPip: Boolean = false,
    onEnterPip: () -> Unit = {},
    onSwitchPlayerEngine: (PlayerEngineMode) -> Unit = {},
    onUpdateSubtitleStyle: (Float?, SubtitleColorOption?) -> Unit = { _, _ -> },
    onSelectLiveChannel: ((MediaItem) -> Unit)? = null,
    onPreviousChannel: (() -> Unit)? = null,
    onNextChannel: (() -> Unit)? = null,
    onRemoteColorAction: ((RemoteColorButton, RemoteColorAction) -> Unit)? = null,
    onSaveProgress: (PlaybackConfig, Long, Long) -> Unit,
    onPlayNextEpisode: ((PlaybackConfig) -> Unit)? = null,
    onPersistPreferences: (PicturePreset, Float, String) -> Unit,
    onResolutionMeasured: (mediaId: String, width: Int, height: Int) -> Unit = { _, _, _ -> },
    onRefreshServer: (() -> Unit)? = null,
    onClose: () -> Unit,
    onConfirmExitToHome: () -> Unit = onClose,
) {

    val context = LocalContext.current
    val view = LocalView.current
    val isTvDevice = rememberIsTvDevice()
    var autoSwitchedToVlc by remember(config.mediaId, config.streamUrl) { mutableStateOf(false) }
    val baseResolvedEngine = remember(
        playerEngine,
        config.mediaId,
        config.streamUrl,
        config.qualityLabel,
        config.title,
        config.subtitle,
        config.isLive,
        config.isOffline,
    ) {
        PlexoPlayerFactory.resolveOptimalEngine(
            preferredEngine = playerEngine,
            qualityLabel = config.qualityLabel,
            title = config.title,
            categoryName = config.subtitle,
            streamUrl = config.streamUrl,
            isLive = config.isLive,
            isOffline = config.isOffline,
        )
    }
    val effectiveEngine = if (playerEngine == PlayerEngineMode.AUTO && autoSwitchedToVlc) {
        PlayerEngineMode.VLC
    } else {
        baseResolvedEngine
    }
    val isUltra4kEngine = effectiveEngine == PlayerEngineMode.ULTRA_4K
    // Reuse a single ExoPlayer instance across Live TV zapping (even between HD and 4K channels)
    // so switching channels never pays the 1-3s codec/renderer teardown cost.
    val controllerKey = if (config.isLive) "live_shared" else isUltra4kEngine
    val playerController = remember(controllerKey) {
        PlexoPlayerFactory.createController(
            context = context,
            ultra4kMode = isUltra4kEngine,
            isLive = config.isLive,
        )
    }
    val player = playerController.player
    val systemHandle = remember { SystemPlaybackHandle(context) }
    var vlcHandle by remember { mutableStateOf<VlcPlaybackHandle?>(null) }

    var showControls by remember(config.mediaId, config.isLive) { mutableStateOf(false) }
    var interactionSeq by remember { mutableIntStateOf(0) }
    val rootFocusRequester = remember { FocusRequester() }
    val centerPlayFocusRequester = remember { FocusRequester() }
    val sliderFocusRequester = remember { FocusRequester() }
    val nextEpisodePlayFocusRequester = remember { FocusRequester() }
    var nextEpisodeCardHasFocus by remember(config.mediaId, config.streamUrl) { mutableStateOf(false) }
    var showChannelHud by remember(config.mediaId, config.isLive) { mutableStateOf(config.isLive) }
    var channelHudSeq by remember { mutableIntStateOf(0) }
    var seekOverlayLabel by remember(config.mediaId) { mutableStateOf<String?>(null) }
    var seekOverlaySeq by remember(config.mediaId) { mutableIntStateOf(0) }
    var scrubPreviewMs by remember(config.mediaId) { mutableStateOf<Long?>(null) }
    var lastReportedResolutionKey by remember(config.mediaId) { mutableStateOf("") }
    val latestOnResolutionMeasured by rememberUpdatedState(onResolutionMeasured)
    var nextEpisodeDismissed by remember(config.mediaId, config.streamUrl) { mutableStateOf(false) }
    var isLocked by remember(config.mediaId, config.streamUrl) { mutableStateOf(false) }
    var isPlaying by remember(config.mediaId, config.streamUrl) { mutableStateOf(true) }
    var isBuffering by remember(config.mediaId, config.streamUrl) { mutableStateOf(true) }
    var currentPosMs by remember(config.mediaId, config.streamUrl) { mutableLongStateOf(config.resumePositionMs) }
    var durationMs by remember(config.mediaId, config.streamUrl) { mutableLongStateOf(0L) }
    var pendingSeekTargetMs by remember(config.mediaId, config.streamUrl) { mutableStateOf<Long?>(null) }
    var lastSeekRequestedAtMs by remember(config.mediaId, config.streamUrl) { mutableLongStateOf(0L) }
    var playerError by remember(config.mediaId, config.streamUrl) { mutableStateOf<String?>(null) }

    val playbackAttempts = remember(config.streamUrl, config.isLive, config.isOffline) {
        PlexoPlayerFactory.buildPlaybackAttempts(
            streamUrl = config.streamUrl,
            isLive = config.isLive,
            isOffline = config.isOffline,
        )
    }
    var attemptIndex by remember(config.streamUrl, effectiveEngine) { mutableIntStateOf(0) }
    var retryNonce by remember(config.streamUrl, effectiveEngine) { mutableIntStateOf(0) }
    var liveReconnectCount by remember(config.streamUrl, effectiveEngine) { mutableIntStateOf(0) }
    var lastHttpCode by remember(config.streamUrl, effectiveEngine) { mutableStateOf<Int?>(null) }
    var pendingAttemptDelayMs by remember(config.streamUrl, effectiveEngine) { mutableLongStateOf(0L) }
    val failedUaCountByUrl = remember(config.streamUrl, effectiveEngine) { mutableMapOf<String, Int>() }

    var audioTracks by remember(config.mediaId, config.streamUrl) { mutableStateOf<List<TrackOption>>(emptyList()) }
    var subtitleTracks by remember(config.mediaId, config.streamUrl) { mutableStateOf<List<TrackOption>>(emptyList()) }
    var videoTracks by remember(config.mediaId, config.streamUrl) { mutableStateOf<List<VideoTrackInfo>>(emptyList()) }
    var selectedVideoTrackKey by remember(config.mediaId, config.streamUrl) { mutableStateOf<String?>(null) }
    var telemetry by remember(config.mediaId, config.streamUrl) { mutableStateOf(PlayerTelemetry()) }

    var qualityCap by remember { mutableStateOf(QualityCap.AUTO) }
    var playbackSpeed by remember { mutableFloatStateOf(initialSpeed) }
    var audioVolume by remember { mutableFloatStateOf(1.0f) }
    var subtitleBottomFraction by remember { mutableFloatStateOf(0.08f) }
    var picturePreset by remember { mutableStateOf(initialPreset) }
    var brightnessBoost by remember { mutableFloatStateOf(initialPreset.brightness) }
    var contrastBoost by remember { mutableFloatStateOf(initialPreset.contrast) }
    var saturationBoost by remember { mutableFloatStateOf(initialPreset.saturation) }
    var sharpnessBoost by remember { mutableFloatStateOf(initialPreset.sharpnessBoost) }

    // Default to True Fullscreen Picture Mode + Auto-Landscape for Movies & Series
    var isImmersiveFullscreen by remember { mutableStateOf(true) }
    var isLandscapeForced by remember(config.mediaId, config.isLive) { mutableStateOf(!config.isLive) }
    var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var activeSheet by remember { mutableStateOf<PlayerSheetType?>(null) }
    var awaitingOverlayConfirmRelease by remember { mutableStateOf(false) }
    var overlayOpenedAtMs by remember { mutableLongStateOf(0L) }
    val openOverlaySafely: (PlayerSheetType, Boolean) -> Unit = { sheet, fromConfirmKey ->
        overlayOpenedAtMs = SystemClock.uptimeMillis()
        awaitingOverlayConfirmRelease = fromConfirmKey
        activeSheet = sheet
    }
    var showExitConfirmDialog by remember(config.mediaId) { mutableStateOf(false) }
    val requestExitPlayback: () -> Unit = {
        if (!config.isLive && !config.isTrailerPreview) {
            showExitConfirmDialog = true
        } else {
            onClose()
        }
    }

    BackHandler(enabled = true) {
        when (
            resolvePlayerBackAction(
                showExitConfirmDialog = showExitConfirmDialog,
                hasActiveSheet = activeSheet != null,
                showControls = showControls,
            )
        ) {
            PlayerBackAction.DISMISS_EXIT_DIALOG -> showExitConfirmDialog = false
            PlayerBackAction.CLOSE_SHEET -> activeSheet = null
            PlayerBackAction.HIDE_CONTROLS -> {
                showControls = false
                scrubPreviewMs = null
                seekOverlayLabel = null
            }
            PlayerBackAction.REQUEST_EXIT -> requestExitPlayback()
        }
    }

    // Keep screen permanently awake (prevent screensaver / dream mode) + immersive system bars
    DisposableEffect(view) {
        val activity = context as? Activity
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val prevKeepScreenOn = view.keepScreenOn
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = prevKeepScreenOn
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(isImmersiveFullscreen, isLandscapeForced) {
        val activity = context as? Activity
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isImmersiveFullscreen) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        if (activity != null && !isTvDevice) {
            activity.requestedOrientation = if (isLandscapeForced) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        onDispose {
            val win = activity?.window
            if (win != null) {
                WindowCompat.getInsetsController(win, view).show(WindowInsetsCompat.Type.systemBars())
            }
            if (activity != null && !isTvDevice) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    val latestAttempts by rememberUpdatedState(playbackAttempts)
    val latestAttemptIndex by rememberUpdatedState(attemptIndex)
    val latestStrings by rememberUpdatedState(strings)
    val latestConfig by rememberUpdatedState(config)
    val latestOnSaveProgress by rememberUpdatedState(onSaveProgress)
    val latestOnClose by rememberUpdatedState(onClose)
    val latestOnPlayNextEpisode by rememberUpdatedState(onPlayNextEpisode)
    val latestNextDismissed by rememberUpdatedState(nextEpisodeDismissed)
    val latestEngine by rememberUpdatedState(effectiveEngine)
    val latestSpeed by rememberUpdatedState(playbackSpeed)

    val acceptPolledPosition: (Long) -> Unit = { reportedPosMs ->
        val safePos = reportedPosMs.coerceAtLeast(0L)
        val pending = pendingSeekTargetMs
        val elapsed = System.currentTimeMillis() - lastSeekRequestedAtMs
        if (shouldAcceptPolledPositionMs(safePos, pending, elapsed)) {
            currentPosMs = safePos
            if (pending != null && kotlin.math.abs(safePos - pending) <= 4_500L) {
                pendingSeekTargetMs = null
            }
        }
    }

    val handleNonLivePlaybackEnded: () -> Unit = {
        val completedDur = maxOf(durationMs, currentPosMs, 1_000L)
        latestOnSaveProgress(latestConfig, completedDur, completedDur)
        when (
            resolvePlaybackEndedAction(
                isLive = latestConfig.isLive,
                liveReconnectCount = liveReconnectCount,
                hasNextEpisodeUrl = !latestConfig.nextEpisodeUrl.isNullOrBlank(),
                nextEpisodeDismissed = latestNextDismissed,
                hasNextEpisodeHandler = latestOnPlayNextEpisode != null,
            )
        ) {
            PlaybackEndedAction.PLAY_NEXT_EPISODE -> latestOnPlayNextEpisode?.invoke(latestConfig)
            PlaybackEndedAction.CLOSE_PLAYER, PlaybackEndedAction.AUTO_RECONNECT_LIVE -> latestOnClose()
        }
    }

    val togglePlayPauseAction: () -> Unit = {
        interactionSeq++
        when (effectiveEngine) {
            PlayerEngineMode.ULTRA_4K, PlayerEngineMode.EXOPLAYER -> if (player.isPlaying) player.pause() else player.play()
            PlayerEngineMode.SYSTEM -> { systemHandle.togglePlayPause() }
            PlayerEngineMode.VLC -> if (isPlaying) vlcHandle?.pause() else vlcHandle?.play()
            PlayerEngineMode.AUTO -> if (player.isPlaying) player.pause() else player.play()
        }
    }

    val seekToAction: (Long) -> Unit = { targetMs ->
        interactionSeq++
        val safeTarget = computeSeekTargetMs(targetMs, 0L, durationMs)
        pendingSeekTargetMs = safeTarget
        lastSeekRequestedAtMs = System.currentTimeMillis()
        currentPosMs = safeTarget
        when (effectiveEngine) {
            PlayerEngineMode.ULTRA_4K, PlayerEngineMode.EXOPLAYER, PlayerEngineMode.AUTO -> player.seekTo(safeTarget)
            PlayerEngineMode.SYSTEM -> systemHandle.seekTo(safeTarget)
            PlayerEngineMode.VLC -> vlcHandle?.seekTo(safeTarget)
        }
    }

    val triggerSeekDelta: (Long) -> Unit = { deltaMs ->
        val basePos = scrubPreviewMs ?: currentPosMs
        val target = computeSeekTargetMs(basePos, deltaMs, durationMs)
        seekToAction(target)
        scrubPreviewMs = null
        seekOverlayLabel = "${formatSeekDeltaBadge(deltaMs, strings.isArabic)} • ${formatDuration(target)}"
        seekOverlaySeq++
    }

    val applySpeedAction: (Float) -> Unit = { speed ->
        val safeSpeed = speed.coerceIn(0.25f, 2.5f)
        playbackSpeed = safeSpeed
        when (effectiveEngine) {
            PlayerEngineMode.ULTRA_4K, PlayerEngineMode.EXOPLAYER, PlayerEngineMode.AUTO -> PlexoPlayerFactory.applyPlaybackSpeed(player, safeSpeed)
            PlayerEngineMode.SYSTEM -> systemHandle.setSpeed(safeSpeed)
            PlayerEngineMode.VLC -> vlcHandle?.setRate(safeSpeed)
        }
    }

    val applyVolumeAction: (Float) -> Unit = { vol ->
        val safeVol = vol.coerceIn(0f, 1f)
        audioVolume = safeVol
        when (effectiveEngine) {
            PlayerEngineMode.ULTRA_4K, PlayerEngineMode.EXOPLAYER, PlayerEngineMode.AUTO -> player.volume = safeVol
            PlayerEngineMode.SYSTEM -> systemHandle.setMuted(safeVol <= 0.01f)
            PlayerEngineMode.VLC -> vlcHandle?.setVolumeFraction(safeVol)
        }
    }

    val nextEpisodeThresholdMs = if (durationMs > 10_000L) {
        minOf(30_000L, (durationMs * 0.25f).toLong().coerceAtLeast(8_000L))
    } else 0L
    val remainingMs = (durationMs - currentPosMs).coerceAtLeast(0L)
    val showNextEpisodePrompt = !isInPipMode &&
        !config.isLive &&
        config.nextEpisodeUrl != null &&
        !nextEpisodeDismissed &&
        nextEpisodeThresholdMs > 0L &&
        remainingMs in 1L..nextEpisodeThresholdMs

    // Preserve TV remote D-pad focus: prioritize Next Episode card when visible, else center play or root Box
    LaunchedEffect(showControls, activeSheet, isLocked, showNextEpisodePrompt) {
        if (activeSheet == null) {
            when {
                showNextEpisodePrompt && !isLocked -> {
                    delay(80)
                    runCatching { nextEpisodePlayFocusRequester.requestFocus() }
                }
                showControls && !isLocked -> {
                    delay(50)
                    runCatching { centerPlayFocusRequester.requestFocus() }
                }
                !showControls -> {
                    delay(50)
                    runCatching { rootFocusRequester.requestFocus() }
                }
            }
        }
    }

    // Auto-hide full controls after 7.5s of inactivity during active playback (paused while scrubbing)
    LaunchedEffect(showControls, isPlaying, activeSheet, isLocked, interactionSeq, scrubPreviewMs) {
        if (showControls && isPlaying && activeSheet == null && !isLocked && scrubPreviewMs == null) {
            delay(7_500L)
            showControls = false
        }
    }

    // Show brief compact channel HUD whenever channel changes and auto-hide after 3.5s
    LaunchedEffect(config.mediaId, config.isLive, channelHudSeq) {
        if (config.isLive) {
            showChannelHud = true
            delay(3_500L)
            showChannelHud = false
        } else {
            showChannelHud = false
        }
    }

    LaunchedEffect(seekOverlaySeq) {
        if (seekOverlaySeq > 0) {
            delay(1_200L)
            seekOverlayLabel = null
        }
    }

    // Prepare active engine cleanly when engine, URL, or attempt changes
    LaunchedEffect(effectiveEngine, config.streamUrl, attemptIndex, retryNonce) {
        val attempt = playbackAttempts.getOrNull(attemptIndex) ?: return@LaunchedEffect
        val resumeMs = resolveVodResumePositionMs(
            isLive = config.isLive,
            configResumeMs = config.resumePositionMs,
            currentPosMs = currentPosMs,
            pendingSeekTargetMs = pendingSeekTargetMs,
        )

        when (effectiveEngine) {
            PlayerEngineMode.ULTRA_4K, PlayerEngineMode.EXOPLAYER, PlayerEngineMode.AUTO -> {
                systemHandle.pause()
                playerError = null
                isBuffering = true
                val delayBeforeAttempt = pendingAttemptDelayMs
                if (delayBeforeAttempt > 0L) {
                    // Close the previous failed HTTP stream before waiting so single-connection IPTV
                    // panels release the slot before the retry connects.
                    runCatching {
                        player.playWhenReady = false
                        player.stop()
                        player.clearMediaItems()
                    }
                    pendingAttemptDelayMs = 0L
                    delay(delayBeforeAttempt)
                }
                runCatching {
                    playerController.setUserAgent(attempt.userAgent)
                    val mediaItem = PlexoPlayerFactory.buildMediaItem(
                        streamUrl = attempt.streamUrl,
                        isOffline = config.isOffline,
                        isLive = config.isLive,
                        ultra4kMode = isUltra4kEngine,
                    )
                    player.setMediaItem(mediaItem, /* resetPosition = */ resumeMs <= 0L)
                    if (resumeMs > 0L) {
                        player.seekTo(resumeMs)
                    }
                    PlexoPlayerFactory.applyPlaybackSpeed(player, playbackSpeed)
                    player.volume = audioVolume
                    player.prepare()
                    player.playWhenReady = true
                }.onFailure { err ->
                    if (attemptIndex + 1 < playbackAttempts.size) {
                        pendingAttemptDelayMs = 250L
                        attemptIndex++
                    } else {
                        playerError = err.localizedMessage ?: "Playback initialization failed"
                        isBuffering = false
                    }
                }
            }
            PlayerEngineMode.SYSTEM -> {
                player.pause()
                playerError = null
                isBuffering = true
                systemHandle.onPlayingChanged = { playing ->
                    if (latestEngine == PlayerEngineMode.SYSTEM) {
                        isPlaying = playing
                        if (playing) {
                            isBuffering = false
                            playerError = null
                            liveReconnectCount = 0
                            audioTracks = systemHandle.getAudioTracks().mapIndexed { idx, (trackIdx, label) ->
                                TrackOption(
                                    groupIndex = idx,
                                    trackIndex = trackIdx,
                                    label = label,
                                    language = label,
                                    isSelected = idx == 0,
                                )
                            }
                            subtitleTracks = systemHandle.getSubtitleTracks().mapIndexed { idx, (trackIdx, label) ->
                                TrackOption(
                                    groupIndex = idx,
                                    trackIndex = trackIdx,
                                    label = label,
                                    language = label,
                                    isSelected = false,
                                )
                            }
                        }
                    }
                }
                systemHandle.onBufferingChanged = { buf ->
                    if (latestEngine == PlayerEngineMode.SYSTEM) {
                        isBuffering = buf
                    }
                }
                systemHandle.onPositionUpdate = { pos, dur ->
                    if (latestEngine == PlayerEngineMode.SYSTEM) {
                        acceptPolledPosition(pos)
                        if (dur > 0L) durationMs = dur
                    }
                }
                systemHandle.onResolutionChanged = { w, h ->
                    if (latestEngine == PlayerEngineMode.SYSTEM && w > 0 && h > 0) {
                        val badge = MediaGroupingUtils.formatResolutionLabel(w, h)
                        telemetry = PlayerTelemetry("${w}x${h} • $badge", "SYSTEM", "MediaPlayer")
                        val key = "${latestConfig.mediaId}|${w}x${h}"
                        if (lastReportedResolutionKey != key) {
                            lastReportedResolutionKey = key
                            latestOnResolutionMeasured(latestConfig.mediaId, w, h)
                        }
                    }
                }
                systemHandle.onEnded = {
                    if (latestEngine == PlayerEngineMode.SYSTEM) {
                        if (latestConfig.isLive && liveReconnectCount < 5) {
                            liveReconnectCount++
                            retryNonce++
                        } else if (!latestConfig.isLive) {
                            handleNonLivePlaybackEnded()
                        }
                    }
                }
                systemHandle.onError = { msg ->
                    if (latestEngine == PlayerEngineMode.SYSTEM) {
                        if (latestAttemptIndex + 1 < latestAttempts.size) {
                            isBuffering = true
                            playerError = null
                            attemptIndex = latestAttemptIndex + 1
                        } else if (latestConfig.isLive && liveReconnectCount < 3) {
                            liveReconnectCount++
                            retryNonce++
                        } else {
                            playerError = msg
                            isBuffering = false
                        }
                    }
                }
                systemHandle.setSpeed(playbackSpeed)
                systemHandle.setMuted(audioVolume <= 0.01f)
                systemHandle.play(attempt.streamUrl, resumeMs, attempt.userAgent)
            }
            PlayerEngineMode.VLC -> {
                player.pause()
                systemHandle.pause()
            }
        }
    }

    DisposableEffect(systemHandle) {
        onDispose {
            systemHandle.release()
        }
    }

    LaunchedEffect(effectiveEngine, systemHandle) {
        if (effectiveEngine == PlayerEngineMode.SYSTEM) {
            systemHandle.runPositionLoop()
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                if (latestEngine.usesMedia3()) {
                    isPlaying = playing
                    if (playing) {
                        isBuffering = false
                        playerError = null
                        liveReconnectCount = 0
                    }
                }
            }

            override fun onRenderedFirstFrame() {
                if (latestEngine.usesMedia3()) {
                    isBuffering = false
                    playerError = null
                    isPlaying = true
                    liveReconnectCount = 0
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (latestEngine.usesMedia3() && videoSize.width > 0 && videoSize.height > 0) {
                    telemetry = PlexoPlayerFactory.readTelemetry(player)
                    val key = "${latestConfig.mediaId}|${videoSize.width}x${videoSize.height}"
                    if (lastReportedResolutionKey != key) {
                        lastReportedResolutionKey = key
                        latestOnResolutionMeasured(latestConfig.mediaId, videoSize.width, videoSize.height)
                    }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (!latestEngine.usesMedia3()) return
                isBuffering = playbackState == Player.STATE_BUFFERING && !player.isPlaying
                if (playbackState == Player.STATE_READY) {
                    isBuffering = false
                    failedUaCountByUrl.clear()
                    if (latestConfig.isLive) {
                        liveReconnectCount = 0
                        latestAttempts.getOrNull(latestAttemptIndex)?.let {
                            PlexoPlayerFactory.rememberLivePlaybackSuccess(it)
                        }
                    }
                    durationMs = player.duration.coerceAtLeast(0L)
                    PlexoPlayerFactory.applyPlaybackSpeed(player, latestSpeed)
                    telemetry = PlexoPlayerFactory.readTelemetry(player)
                    val vf = player.videoFormat
                    if (vf != null && vf.width > 0 && vf.height > 0) {
                        val key = "${latestConfig.mediaId}|${vf.width}x${vf.height}"
                        if (lastReportedResolutionKey != key) {
                            lastReportedResolutionKey = key
                            latestOnResolutionMeasured(latestConfig.mediaId, vf.width, vf.height)
                        }
                    }
                } else if (playbackState == Player.STATE_ENDED) {
                    if (latestConfig.isLive && liveReconnectCount < 5) {
                        liveReconnectCount++
                        isBuffering = true
                        retryNonce++
                    } else if (!latestConfig.isLive) {
                        handleNonLivePlaybackEnded()
                    }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                if (latestEngine.usesMedia3()) {
                    audioTracks = PlexoPlayerFactory.extractAudioTracks(tracks)
                    subtitleTracks = PlexoPlayerFactory.extractSubtitleTracks(tracks)
                    videoTracks = PlexoPlayerFactory.extractVideoTracks(tracks)
                    telemetry = PlexoPlayerFactory.readTelemetry(player)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (!latestEngine.usesMedia3()) return
                if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                    isBuffering = true
                    playerError = null
                    runCatching {
                        player.seekToDefaultPosition()
                        player.prepare()
                        player.playWhenReady = true
                    }
                    return
                }
                val httpCode = PlexoPlayerFactory.extractHttpResponseCode(error)
                lastHttpCode = httpCode
                val isCodecOrParseFailure =
                    error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
                        error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
                        error.errorCode == PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED ||
                        error.errorCode == PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED ||
                        error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
                        error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED ||
                        error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED ||
                        error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED
                val isNetworkOrHttpFailure =
                    httpCode in listOf(401, 403, 404, 406, 408, 410, 415, 429, 500, 502, 503, 504) ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED ||
                        error.errorCode == PlaybackException.ERROR_CODE_TIMEOUT ||
                        error.errorCode == PlaybackException.ERROR_CODE_UNSPECIFIED
                val failedUrl = latestAttempts.getOrNull(latestAttemptIndex)?.streamUrl.orEmpty()
                val failedUaCount = if (failedUrl.isNotEmpty()) {
                    val updated = (failedUaCountByUrl[failedUrl] ?: 0) + 1
                    failedUaCountByUrl[failedUrl] = updated
                    updated
                } else {
                    1
                }
                val recovery = PlexoPlayerFactory.resolveNextPlaybackRecovery(
                    attempts = latestAttempts,
                    currentAttemptIndex = latestAttemptIndex,
                    httpCode = httpCode,
                    isLive = latestConfig.isLive,
                    liveReconnectCount = liveReconnectCount,
                    isCodecOrParseFailure = isCodecOrParseFailure,
                    isNetworkOrHttpFailure = isNetworkOrHttpFailure,
                    failedUaCountForCurrentUrl = failedUaCount,
                )

                if (recovery.nextAttemptIndex != null && !recovery.reconnectLoop) {
                    isBuffering = true
                    playerError = null
                    pendingAttemptDelayMs = recovery.delayMs
                    attemptIndex = recovery.nextAttemptIndex
                } else if (isCodecOrParseFailure && !autoSwitchedToVlc && latestEngine.usesMedia3()) {
                    autoSwitchedToVlc = true
                    isBuffering = true
                    playerError = null
                    if (playerEngine != PlayerEngineMode.AUTO) {
                        onSwitchPlayerEngine(PlayerEngineMode.VLC)
                    }
                } else if (recovery.reconnectLoop && recovery.nextAttemptIndex != null) {
                    liveReconnectCount++
                    isBuffering = true
                    playerError = null
                    failedUaCountByUrl.clear()
                    pendingAttemptDelayMs = recovery.delayMs
                    attemptIndex = recovery.nextAttemptIndex
                    retryNonce++
                } else {
                    playerError = PlexoPlayerFactory.formatPlaybackError(
                        error = error,
                        httpCode = httpCode,
                        isArabic = latestStrings.isArabic,
                    )
                    isBuffering = false
                }
            }
        }
        player.addListener(listener)
        onDispose {
            latestOnSaveProgress(latestConfig, currentPosMs, durationMs)
            player.removeListener(listener)
            playerController.release()
        }
    }

    // Periodic progress, telemetry & anti-stutter watchdog across all playback engines
    LaunchedEffect(player, config, effectiveEngine) {
        var tick = 0
        var stalledBufferingTicks = 0
        var lastObservedPosMs = -1L
        while (true) {
            if (effectiveEngine.usesMedia3()) {
                acceptPolledPosition(player.currentPosition.coerceAtLeast(0L))
                val polledDur = player.duration
                if (polledDur != C.TIME_UNSET && polledDur > 0L) {
                    durationMs = polledDur
                }
                if (telemetry.resolutionLabel.isBlank() || tick % 3 == 0) {
                    telemetry = PlexoPlayerFactory.readTelemetry(player)
                }
                val actualBuffering = player.playbackState == Player.STATE_BUFFERING && !player.isPlaying
                if (player.playbackState != Player.STATE_IDLE && playerError == null && isBuffering != actualBuffering) {
                    isBuffering = actualBuffering
                }
                if (player.playWhenReady && isBuffering && playerError == null && !config.isOffline && currentPosMs == lastObservedPosMs) {
                    stalledBufferingTicks++
                    if (stalledBufferingTicks >= 9) {
                        stalledBufferingTicks = 0
                        if (attemptIndex + 1 < playbackAttempts.size) {
                            attemptIndex++
                        } else if (config.isLive) {
                            retryNonce++
                        } else {
                            val preservePos = resolveVodResumePositionMs(
                                isLive = false,
                                configResumeMs = config.resumePositionMs,
                                currentPosMs = currentPosMs,
                                pendingSeekTargetMs = pendingSeekTargetMs,
                            )
                            if (preservePos > 0L) player.seekTo(preservePos)
                            player.prepare()
                            player.playWhenReady = true
                        }
                    }
                } else {
                    stalledBufferingTicks = 0
                }
                lastObservedPosMs = currentPosMs
            } else {
                if (isBuffering && playerError == null && !config.isOffline && currentPosMs == lastObservedPosMs) {
                    stalledBufferingTicks++
                    if (stalledBufferingTicks >= 11) {
                        stalledBufferingTicks = 0
                        if (attemptIndex + 1 < playbackAttempts.size) {
                            attemptIndex++
                        } else if (config.isLive) {
                            retryNonce++
                        }
                    }
                } else {
                    stalledBufferingTicks = 0
                }
                lastObservedPosMs = currentPosMs
            }
            tick++
            if (tick % 4 == 0 && !config.isLive && durationMs > 0L) {
                onSaveProgress(config, currentPosMs, durationMs)
            }
            delay(1000L)
        }
    }

    val currentChannelIdx = remember(config.mediaId, liveChannels) {
        liveChannels.indexOfFirst { it.id == config.mediaId }
    }
    val previousLiveChannel = if (config.isLive && liveChannels.size > 1 && currentChannelIdx >= 0) {
        liveChannels[(currentChannelIdx - 1 + liveChannels.size) % liveChannels.size]
    } else null
    val nextLiveChannel = if (config.isLive && liveChannels.size > 1 && currentChannelIdx >= 0) {
        liveChannels[(currentChannelIdx + 1) % liveChannels.size]
    } else null

    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable(enabled = activeSheet == null)
            .pointerInput(config.isLive, liveChannels) {
                var verticalDragAccum = 0f
                detectVerticalDragGestures(
                    onDragStart = { verticalDragAccum = 0f },
                    onVerticalDrag = { _, dragAmount -> verticalDragAccum += dragAmount },
                    onDragEnd = {
                        if (config.isLive && !isLocked && liveChannels.size > 1) {
                            if (verticalDragAccum < -110f) {
                                onNextChannel?.invoke()
                                channelHudSeq++
                            } else if (verticalDragAccum > 110f) {
                                onPreviousChannel?.invoke()
                                channelHudSeq++
                            }
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectTapGestures {
                    showControls = !showControls
                    if (showControls) interactionSeq++
                }
            }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    val colorBtn = when (event.nativeKeyEvent.keyCode) {
                        android.view.KeyEvent.KEYCODE_PROG_RED -> RemoteColorButton.RED
                        android.view.KeyEvent.KEYCODE_PROG_GREEN -> RemoteColorButton.GREEN
                        android.view.KeyEvent.KEYCODE_PROG_YELLOW -> RemoteColorButton.YELLOW
                        android.view.KeyEvent.KEYCODE_PROG_BLUE -> RemoteColorButton.BLUE
                        else -> null
                    }
                    if (colorBtn != null) {
                        val action = remoteShortcuts.actionFor(colorBtn)
                        when {
                            action == RemoteColorAction.OPEN_LIVE_TV && config.isLive && liveChannels.isNotEmpty() -> {
                                activeSheet = if (activeSheet == PlayerSheetType.CHANNELS) null else PlayerSheetType.CHANNELS
                            }
                            action == RemoteColorAction.OPEN_SETTINGS -> {
                                activeSheet = if (activeSheet != null && activeSheet != PlayerSheetType.CHANNELS) null else PlayerSheetType.QUALITY
                            }
                            action != RemoteColorAction.NONE -> {
                                onRemoteColorAction?.invoke(colorBtn, action)
                            }
                        }
                        return@onPreviewKeyEvent true
                    }
                }
                if (activeSheet != null) return@onPreviewKeyEvent false
                if (event.type == KeyEventType.KeyDown) {
                    interactionSeq++
                    if (isLocked) {
                        return@onPreviewKeyEvent when (event.key) {
                            Key.DirectionCenter, Key.Enter, Key.Menu, Key.Info -> {
                                showControls = true
                                true
                            }
                            else -> false
                        }
                    }
                    when (event.key) {
                        Key.MediaPlayPause, Key.Spacebar -> {
                            togglePlayPauseAction()
                            showControls = true
                            true
                        }
                        Key.MediaPlay -> {
                            if (!isPlaying) togglePlayPauseAction()
                            showControls = true
                            true
                        }
                        Key.MediaPause -> {
                            if (isPlaying) togglePlayPauseAction()
                            showControls = true
                            true
                        }
                        Key.ChannelUp, Key.PageUp -> {
                            if (config.isLive) {
                                onNextChannel?.invoke()
                                channelHudSeq++
                                true
                            } else false
                        }
                        Key.ChannelDown, Key.PageDown -> {
                            if (config.isLive) {
                                onPreviousChannel?.invoke()
                                channelHudSeq++
                                true
                            } else false
                        }
                        Key.Back, Key.Escape -> {
                            if (showNextEpisodePrompt) {
                                nextEpisodeDismissed = true
                                runCatching { rootFocusRequester.requestFocus() }
                                true
                            } else false
                        }
                        Key.DirectionUp -> {
                            if (showNextEpisodePrompt && !showControls && !nextEpisodeCardHasFocus) {
                                runCatching { nextEpisodePlayFocusRequester.requestFocus() }
                                true
                            } else if (showNextEpisodePrompt && !showControls && nextEpisodeCardHasFocus) {
                                showControls = true
                                true
                            } else if (!showControls && config.isLive) {
                                onNextChannel?.invoke()
                                channelHudSeq++
                                true
                            } else false
                        }
                        Key.DirectionDown -> {
                            if (showNextEpisodePrompt && !nextEpisodeCardHasFocus) {
                                runCatching { nextEpisodePlayFocusRequester.requestFocus() }
                                true
                            } else if (!showControls && config.isLive) {
                                onPreviousChannel?.invoke()
                                channelHudSeq++
                                true
                            } else false
                        }
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                            if (showNextEpisodePrompt && nextEpisodeCardHasFocus) {
                                false
                            } else if (!showControls) {
                                if (config.isLive && liveChannels.isNotEmpty()) {
                                    openOverlaySafely(PlayerSheetType.CHANNELS, true)
                                } else {
                                    showControls = true
                                }
                                true
                            } else false
                        }
                        Key.DirectionLeft -> {
                            if (showNextEpisodePrompt && nextEpisodeCardHasFocus) {
                                false
                            } else if (!showControls) {
                                if (config.isLive) {
                                    openOverlaySafely(PlayerSheetType.LIVE_CONTROLS, false)
                                } else {
                                    val delta = resolveProgressiveSeekDeltaMs(
                                        direction = -1,
                                        repeatCount = event.nativeKeyEvent.repeatCount,
                                        baseStepMs = 10_000L,
                                    )
                                    triggerSeekDelta(delta)
                                }
                                true
                            } else false
                        }
                        Key.DirectionRight -> {
                            if (showNextEpisodePrompt && nextEpisodeCardHasFocus) {
                                false
                            } else if (!showControls) {
                                if (config.isLive) {
                                    openOverlaySafely(PlayerSheetType.LIVE_CONTROLS, false)
                                } else {
                                    val delta = resolveProgressiveSeekDeltaMs(
                                        direction = +1,
                                        repeatCount = event.nativeKeyEvent.repeatCount,
                                        baseStepMs = 10_000L,
                                    )
                                    triggerSeekDelta(delta)
                                }
                                true
                            } else false
                        }
                        Key.MediaFastForward -> {
                            if (!config.isLive) {
                                val delta = resolveProgressiveSeekDeltaMs(
                                    direction = +1,
                                    repeatCount = event.nativeKeyEvent.repeatCount,
                                    baseStepMs = 60_000L,
                                )
                                triggerSeekDelta(delta)
                                true
                            } else false
                        }
                        Key.MediaRewind -> {
                            if (!config.isLive) {
                                val delta = resolveProgressiveSeekDeltaMs(
                                    direction = -1,
                                    repeatCount = event.nativeKeyEvent.repeatCount,
                                    baseStepMs = 60_000L,
                                )
                                triggerSeekDelta(delta)
                                true
                            } else false
                        }
                        Key.Menu, Key.Info -> {
                            showControls = !showControls
                            true
                        }
                        else -> false
                    }
                } else if (event.type == KeyEventType.KeyUp && awaitingOverlayConfirmRelease) {
                    val isConfirmKey = event.key == Key.DirectionCenter ||
                        event.key == Key.Enter ||
                        event.key == Key.NumPadEnter
                    if (isConfirmKey) {
                        awaitingOverlayConfirmRelease = false
                        true
                    } else false
                } else {
                    false
                }
            },
    ) {
        val currentEpgSummary = epgMap[config.mediaId]
        val activeLiveChannel = remember(config.isLive, config.mediaId, liveChannels) {
            if (config.isLive) liveChannels.firstOrNull { it.id == config.mediaId } else null
        }
        val activeBouquetLabel = remember(activeLiveChannel?.categoryName, config.subtitle, config.isLive, strings.isArabic) {
            val raw = activeLiveChannel?.categoryName?.takeIf { it.isNotBlank() } ?: config.subtitle
            if (config.isLive && raw.isNotBlank()) LocalMetadataTranslator.translateLabel(raw, strings.isArabic) else raw
        }

        val isHdrActive = picturePreset == PicturePreset.ULTRA_HDR || picturePreset == PicturePreset.VIVID_CINEMA
        val effectiveSharpness = sharpnessBoost.coerceIn(0f, 1f)
        val effectiveContrast = (contrastBoost + effectiveSharpness * 0.14f +
            if (picturePreset == PicturePreset.ULTRA_HDR) 0.10f else 0f).coerceIn(0.65f, 1.85f)
        val effectiveSaturation = (saturationBoost +
            if (picturePreset == PicturePreset.ULTRA_HDR) 0.12f else 0f).coerceIn(0.5f, 1.95f)
        val effectiveBrightness = (brightnessBoost +
            if (picturePreset == PicturePreset.ULTRA_HDR) 0.03f else 0f).coerceIn(-0.45f, 0.45f)
        val pictureFilterKey = remember(effectiveBrightness, effectiveContrast, effectiveSaturation, effectiveSharpness) {
            "${(effectiveBrightness * 100).toInt()}|${(effectiveContrast * 100).toInt()}|${(effectiveSaturation * 100).toInt()}|${(effectiveSharpness * 100).toInt()}"
        }

        val cachedCaptionStyle = remember(subtitleStyle) {
            CaptionStyleCompat(
                subtitleStyle.colorOption.argb,
                0x99000000.toInt(),
                android.graphics.Color.TRANSPARENT,
                CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                android.graphics.Color.BLACK,
                Typeface.DEFAULT_BOLD,
            )
        }
        val subtitleStyleKey = remember(subtitleStyle, subtitleBottomFraction) {
            subtitleStyle to subtitleBottomFraction
        }
        val pvAppliedCache = remember { arrayOfNulls<Any>(1) }

        if (effectiveEngine.usesMedia3()) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        keepScreenOn = true
                        isFocusable = false
                        isFocusableInTouchMode = false
                        descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                        this.player = player
                        this.resizeMode = resizeMode
                        pvAppliedCache[0] = null
                        playerViewRef = this
                    }
                },
                update = { pv ->
                    if (pv.player !== player) pv.player = player
                    pv.keepScreenOn = true
                    pv.isFocusable = false
                    pv.isFocusableInTouchMode = false
                    if (pv.resizeMode != resizeMode) pv.resizeMode = resizeMode
                    if (pvAppliedCache[0] != subtitleStyleKey) {
                        pvAppliedCache[0] = subtitleStyleKey
                        pv.subtitleView?.apply {
                            setApplyEmbeddedStyles(false)
                            setApplyEmbeddedFontSizes(false)
                            setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, subtitleStyle.fontSizeSp)
                            setBottomPaddingFraction(subtitleBottomFraction)
                            setStyle(cachedCaptionStyle)
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        // Never apply RenderEffect directly onto a hardware HDR/4K PlayerView surface:
                        // it forces an offscreen full-frame GPU pass that causes severe lag on controls and
                        // native crashes on Android TV / Google TV GPUs.
                        runCatching { pv.setRenderEffect(null) }
                    }
                    playerViewRef = pv
                },
                modifier = Modifier.fillMaxSize(),
            )
            // Safe zero-overhead GPU tint/contrast veil for non-neutral picture presets (never touches HDR surface)
            val tintAlpha = ((effectiveContrast - 1f) * 0.08f + (effectiveSaturation - 1f) * 0.05f).coerceIn(0f, 0.12f)
            val brightnessAlpha = (effectiveBrightness * 0.22f).coerceIn(-0.18f, 0.16f)
            if (brightnessAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = brightnessAlpha)),
                )
            } else if (brightnessAlpha < -0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = -brightnessAlpha)),
                )
            }
            if (isHdrActive || tintAlpha > 0.01f) {
                val veilTint = if (picturePreset == PicturePreset.ULTRA_HDR) {
                    Color(0xFF1A2A3A).copy(alpha = tintAlpha.coerceAtLeast(0.03f))
                } else {
                    Color(0xFF141824).copy(alpha = tintAlpha)
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(veilTint),
                )
            }
        } else if (effectiveEngine == PlayerEngineMode.SYSTEM) {
            SystemVideoSurface(
                handle = systemHandle,
                resizeMode = resizeMode,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val activeAttempt = playbackAttempts.getOrNull(attemptIndex)
            val activeUrl = activeAttempt?.streamUrl ?: config.streamUrl
            val activeUa = activeAttempt?.userAgent ?: PlexoPlayerFactory.UA_IPTV_SMARTERS
            VlcVideoSurface(
                streamUrl = activeUrl,
                isOffline = config.isOffline,
                isLive = config.isLive,
                resumePositionMs = resolveVodResumePositionMs(
                    isLive = config.isLive,
                    configResumeMs = config.resumePositionMs,
                    currentPosMs = currentPosMs,
                    pendingSeekTargetMs = pendingSeekTargetMs,
                ),
                resizeMode = resizeMode,
                playbackSpeed = playbackSpeed,
                audioVolume = audioVolume,
                retryNonce = retryNonce,
                userAgent = activeUa,
                onHandleReady = { vlcHandle = it },
                onPositionUpdate = { pos, dur ->
                    acceptPolledPosition(pos)
                    if (dur > 0L) durationMs = dur
                },
                onPlayingChanged = { playing ->
                    isPlaying = playing
                    if (playing) {
                        playerError = null
                        liveReconnectCount = 0
                    }
                },
                onBufferingChanged = { buf -> isBuffering = buf },
                onTracksUpdated = { aud, sub ->
                    audioTracks = aud
                    subtitleTracks = sub
                },
                onResolutionChanged = { w, h ->
                    val badge = MediaGroupingUtils.formatResolutionLabel(w, h)
                    telemetry = PlayerTelemetry("${w}x${h} • $badge", "VLC", "LIBVLC")
                    val key = "${latestConfig.mediaId}|${w}x${h}"
                    if (lastReportedResolutionKey != key) {
                        lastReportedResolutionKey = key
                        latestOnResolutionMeasured(latestConfig.mediaId, w, h)
                    }
                },
                onEnded = {
                    if (latestConfig.isLive && liveReconnectCount < 5) {
                        liveReconnectCount++
                        retryNonce++
                    } else if (!latestConfig.isLive) {
                        handleNonLivePlaybackEnded()
                    }
                },
                onError = { msg ->
                    if (latestAttemptIndex + 1 < latestAttempts.size) {
                        isBuffering = true
                        playerError = null
                        attemptIndex = latestAttemptIndex + 1
                    } else if (latestConfig.isLive && liveReconnectCount < 3) {
                        liveReconnectCount++
                        retryNonce++
                    } else {
                        playerError = msg
                        isBuffering = false
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Universal HDR / clarity / brightness / saturation enhancement overlay (fallback for SurfaceView, VLC & System engines)
        if (effectiveBrightness != 0f || effectiveContrast > 1.03f || effectiveSaturation != 1.0f || effectiveSharpness > 0.1f || isHdrActive) {
            val warmOverlay = when {
                effectiveSaturation > 1.08f -> AquaPalette.amber.topGloss.copy(alpha = ((effectiveSaturation - 1.0f) * 0.10f).coerceIn(0f, 0.08f))
                effectiveSharpness > 0.35f -> AquaPalette.ocean.topGloss.copy(alpha = (effectiveSharpness * 0.045f).coerceIn(0f, 0.045f))
                else -> Color.Transparent
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        when {
                            effectiveBrightness > 0.01f -> Color.White.copy(alpha = (effectiveBrightness * 0.24f).coerceIn(0f, 0.16f))
                            effectiveBrightness < -0.01f -> Color.Black.copy(alpha = ((-effectiveBrightness) * 0.48f).coerceIn(0f, 0.48f))
                            effectiveContrast > 1.05f -> Color.Black.copy(alpha = ((effectiveContrast - 1.0f) * 0.12f).coerceIn(0f, 0.10f))
                            else -> Color.Transparent
                        }
                    )
                    .background(warmOverlay)
            )
        }

        if (isBuffering && playerError == null) {
            CircularProgressIndicator(
                color = PlexoCrimson,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        if (playerError != null) {
            Surface(
                color = Color(0xEC061C30),
                border = aquaGlassBorder(AquaPalette.coral.topGloss, width = 1.5.dp),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = playerError.orEmpty(),
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AquaButton(
                            onClick = {
                                playerError = null
                                attemptIndex = 0
                                liveReconnectCount = 0
                                pendingAttemptDelayMs = 0L
                                failedUaCountByUrl.clear()
                                retryNonce++
                            },
                            style = AquaStyle.OCEAN,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (strings.isArabic) "إعادة المحاولة" else "Retry", fontWeight = FontWeight.Bold)
                        }
                        val fallbackEngines = listOf(
                            PlayerEngineMode.ULTRA_4K,
                            PlayerEngineMode.EXOPLAYER,
                            PlayerEngineMode.SYSTEM,
                            PlayerEngineMode.VLC,
                        ).filter { it != effectiveEngine }
                        fallbackEngines.forEach { altEngine ->
                            AquaButton(
                                onClick = {
                                    playerError = null
                                    liveReconnectCount = 0
                                    onSwitchPlayerEngine(altEngine)
                                },
                                style = AquaStyle.FROST,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(
                                    text = when (altEngine) {
                                        PlayerEngineMode.AUTO -> strings.autoPlayerLabel
                                        PlayerEngineMode.ULTRA_4K -> strings.ultra4kPlayerLabel
                                        PlayerEngineMode.EXOPLAYER -> if (strings.isArabic) "تشغيل عبر ExoPlayer" else "Try ExoPlayer"
                                        PlayerEngineMode.SYSTEM -> strings.systemPlayerLabel
                                        PlayerEngineMode.VLC -> if (strings.isArabic) "تشغيل عبر VLC" else "Try VLC Player"
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        if (onRefreshServer != null && (lastHttpCode == 401 || lastHttpCode == 403)) {
                            AquaButton(
                                onClick = {
                                    onRefreshServer()
                                    playerError = null
                                    attemptIndex = 0
                                    liveReconnectCount = 0
                                    pendingAttemptDelayMs = 0L
                                    failedUaCountByUrl.clear()
                                    retryNonce++
                                },
                                style = AquaStyle.AMBER,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(
                                    if (strings.isArabic) "تحديث السيرفر" else "Refresh Server",
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick +/-10s Seek Badge for VOD Left/Right remote shortcuts
        AnimatedVisibility(
            visible = !isInPipMode && seekOverlayLabel != null && !config.isLive,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 96.dp),
        ) {
            Surface(
                color = ObsidianBlack.copy(alpha = 0.82f),
                border = BorderStroke(1.2.dp, LiveEmerald),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("player_seek_badge"),
            ) {
                Text(
                    text = seekOverlayLabel.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    color = LiveEmerald,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
            }
        }

        // Compact Auto-Hiding Channel Banner HUD when switching live channels via Remote Up/Down
        AnimatedVisibility(
            visible = !isInPipMode && !showControls && showChannelHud && config.isLive,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 18.dp, start = 16.dp, end = 16.dp),
        ) {
            Surface(
                color = Color(0xDC051A2C),
                border = aquaGlassBorder(AquaPalette.ocean.topGloss, width = 1.4.dp),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .testTag("player_compact_channel_hud"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (currentChannelIdx >= 0) {
                        Box(
                            modifier = Modifier.aquaLiquidSurface(
                                colors = AquaPalette.coral,
                                shape = RoundedCornerShape(12.dp),
                                borderWidth = 1.dp,
                                shadowElevation = 3.dp,
                                focusedScale = 1f,
                            ),
                        ) {
                            Text(
                                text = String.format("%02d", currentChannelIdx + 1),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = config.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (activeBouquetLabel.isNotBlank()) {
                                Box(
                                    modifier = Modifier.aquaLiquidSurface(
                                        colors = AquaPalette.ocean,
                                        shape = RoundedCornerShape(999.dp),
                                        borderWidth = 1.dp,
                                        shadowElevation = 2.dp,
                                        focusedScale = 1f,
                                    ),
                                ) {
                                    Text(
                                        text = activeBouquetLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            if (telemetry.resolutionLabel.isNotBlank()) {
                                val resSpec = if (telemetry.resolutionLabel.contains("4K", true) || telemetry.resolutionLabel.contains("8K", true)) {
                                    AquaPalette.amber
                                } else {
                                    AquaPalette.lagoon
                                }
                                Box(
                                    modifier = Modifier.aquaLiquidSurface(
                                        colors = resSpec,
                                        shape = RoundedCornerShape(999.dp),
                                        borderWidth = 1.dp,
                                        shadowElevation = 2.dp,
                                        focusedScale = 1f,
                                    ),
                                ) {
                                    Text(
                                        text = buildString {
                                            append(telemetry.resolutionLabel)
                                            if (telemetry.codecLabel.isNotBlank()) append(" • ${telemetry.codecLabel}")
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = resSpec.contentColor,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                        val nowProg = currentEpgSummary?.current?.title
                        if (!nowProg.isNullOrBlank()) {
                            Text(
                                text = "${strings.epgNowLabel}: $nowProg",
                                style = MaterialTheme.typography.labelSmall,
                                color = AquaPalette.ocean.rimLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Player Controls Overlay (snappy fade for instant response on 4K/HDR streams)
        AnimatedVisibility(
            visible = showControls && activeSheet == null && !isInPipMode,
            enter = fadeIn(animationSpec = androidx.compose.animation.core.tween(durationMillis = 100)),
            exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(durationMillis = 80)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .then(if (!isImmersiveFullscreen) Modifier.systemBarsPadding() else Modifier)
                    .padding(16.dp),
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        AquaIconButton(
                            onClick = requestExitPlayback,
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backLabel,
                            style = AquaStyle.FROST,
                            visualSize = 44.dp,
                            iconSize = 21.dp,
                            modifier = Modifier.testTag("player_close_button"),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = config.title,
                                style = if (config.isLive) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (config.isLive) {
                                    Box(
                                        modifier = Modifier.aquaLiquidSurface(
                                            colors = AquaPalette.coral,
                                            shape = RoundedCornerShape(999.dp),
                                            borderWidth = 1.dp,
                                            shadowElevation = 2.dp,
                                            focusedScale = 1f,
                                        ),
                                    ) {
                                        Text(
                                            text = if (currentChannelIdx >= 0) "${strings.currentChannelLabel} #${currentChannelIdx + 1}" else "LIVE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                    if (activeBouquetLabel.isNotBlank()) {
                                        Box(
                                            modifier = Modifier.aquaLiquidSurface(
                                                colors = AquaPalette.ocean,
                                                shape = RoundedCornerShape(999.dp),
                                                borderWidth = 1.dp,
                                                shadowElevation = 2.dp,
                                                focusedScale = 1f,
                                            ),
                                        ) {
                                            Text(
                                                text = activeBouquetLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                if (telemetry.resolutionLabel.isNotBlank()) {
                                    val resSpec = if (telemetry.resolutionLabel.contains("4K", true) || telemetry.resolutionLabel.contains("8K", true)) {
                                        AquaPalette.amber
                                    } else {
                                        AquaPalette.lagoon
                                    }
                                    Box(
                                        modifier = Modifier.aquaLiquidSurface(
                                            colors = resSpec,
                                            shape = RoundedCornerShape(999.dp),
                                            borderWidth = 1.dp,
                                            shadowElevation = 2.dp,
                                            focusedScale = 1f,
                                        ),
                                    ) {
                                        Text(
                                            text = buildString {
                                                append(telemetry.resolutionLabel)
                                                if (telemetry.bitrateMbps.isNotBlank()) append(" • ${telemetry.bitrateMbps}")
                                                if (telemetry.codecLabel.isNotBlank()) append(" • ${telemetry.codecLabel}")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = resSpec.contentColor,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                if (currentEpgSummary?.current != null) {
                                    Text(
                                        text = currentEpgSummary.current.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AquaPalette.ocean.rimLight,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.align(Alignment.CenterVertically),
                                    )
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (canEnterPip && !isTvDevice) {
                            IconButton(
                                onClick = onEnterPip,
                                modifier = Modifier
                                    .tvFocusHighlight(CircleShape)
                                    .testTag("player_pip_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PictureInPictureAlt,
                                    contentDescription = strings.pipModeLabel,
                                    tint = LiveEmerald,
                                )
                            }
                        }
                        IconButton(
                            onClick = { isLandscapeForced = !isLandscapeForced },
                            modifier = Modifier.tvFocusHighlight(CircleShape),
                        ) {
                            Icon(
                                imageVector = Icons.Default.ScreenRotation,
                                contentDescription = "Rotate Fullscreen",
                                tint = if (isLandscapeForced) RoyalGold else Color.White,
                            )
                        }
                        IconButton(
                            onClick = {
                                if (resizeMode == AspectRatioFrameLayout.RESIZE_MODE_FILL && isImmersiveFullscreen) {
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                } else {
                                    isImmersiveFullscreen = true
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL
                                }
                            },
                            modifier = Modifier
                                .tvFocusHighlight(CircleShape)
                                .testTag("player_fullscreen_toggle"),
                        ) {
                            Icon(
                                imageVector = if (resizeMode == AspectRatioFrameLayout.RESIZE_MODE_FIT) Icons.Default.Fullscreen else Icons.Default.FullscreenExit,
                                contentDescription = strings.fullscreenModeLabel,
                                tint = RoyalGold,
                            )
                        }
                        IconButton(
                            onClick = { activeSheet = PlayerSheetType.QUALITY },
                            modifier = Modifier
                                .tvFocusHighlight(CircleShape)
                                .testTag("player_top_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = strings.playerSettingsLabel,
                                tint = LiveEmerald,
                            )
                        }
                        IconButton(onClick = { isLocked = !isLocked }) {
                            Icon(
                                imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = "Lock",
                                tint = if (isLocked) RoyalGold else Color.White,
                            )
                        }
                    }
                }

                // Center Play/Seek Controls for Movies & Series only (including ±10s, ±1m & ±5m)
                if (!isLocked && !config.isLive) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.Center),
                        ) {
                            val showOuterFiveMin = maxWidth >= 520.dp
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalArrangement = Arrangement.spacedBy(if (showOuterFiveMin) 12.dp else 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (showOuterFiveMin) {
                                    PlayerQuickSeekChip(
                                        label = if (strings.isArabic) "-5 د" else "-5m",
                                        icon = Icons.Default.FastRewind,
                                        testTag = "player_seek_back_5m",
                                        onClick = { triggerSeekDelta(-300_000L) },
                                    )
                                }
                                PlayerQuickSeekChip(
                                    label = if (strings.isArabic) "-1 د" else "-1m",
                                    icon = Icons.Default.FastRewind,
                                    testTag = "player_seek_back_1m",
                                    onClick = { triggerSeekDelta(-60_000L) },
                                )
                                IconButton(
                                    onClick = { triggerSeekDelta(-10_000L) },
                                    modifier = Modifier
                                        .size(50.dp)
                                        .tvFocusHighlight(CircleShape)
                                        .testTag("player_seek_back_10s"),
                                ) {
                                    Icon(Icons.Default.Replay10, contentDescription = "-10s", tint = Color.White, modifier = Modifier.size(32.dp))
                                }

                                Surface(
                                    onClick = { togglePlayPauseAction() },
                                    color = PlexoCrimson,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(66.dp)
                                        .focusRequester(centerPlayFocusRequester)
                                        .onPreviewKeyEvent { keyEv ->
                                            if (keyEv.type == KeyEventType.KeyDown && keyEv.key == Key.DirectionDown && durationMs > 0L) {
                                                runCatching { sliderFocusRequester.requestFocus() }
                                                true
                                            } else false
                                        }
                                        .tvFocusHighlight(CircleShape)
                                        .testTag("player_play_pause"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = "Play/Pause",
                                            tint = Color.White,
                                            modifier = Modifier.size(38.dp),
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { triggerSeekDelta(+10_000L) },
                                    modifier = Modifier
                                        .size(50.dp)
                                        .tvFocusHighlight(CircleShape)
                                        .testTag("player_seek_fwd_10s"),
                                ) {
                                    Icon(Icons.Default.Forward10, contentDescription = "+10s", tint = Color.White, modifier = Modifier.size(32.dp))
                                }
                                PlayerQuickSeekChip(
                                    label = if (strings.isArabic) "+1 د" else "+1m",
                                    icon = Icons.Default.FastForward,
                                    testTag = "player_seek_fwd_1m",
                                    onClick = { triggerSeekDelta(+60_000L) },
                                )
                                if (showOuterFiveMin) {
                                    PlayerQuickSeekChip(
                                        label = if (strings.isArabic) "+5 د" else "+5m",
                                        icon = Icons.Default.FastForward,
                                        testTag = "player_seek_fwd_5m",
                                        onClick = { triggerSeekDelta(+300_000L) },
                                    )
                                }
                            }
                        }
                    }
                }
                if (!isLocked) {

                    // Bottom Scrubber, Prev/Current/Next Live Bar & Quick Settings
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (config.isLive && liveChannels.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (previousLiveChannel != null && onPreviousChannel != null) {
                                    Surface(
                                        color = ElevatedSlate.copy(alpha = 0.88f),
                                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.4f)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                                            .clickable {
                                                interactionSeq++
                                                channelHudSeq++
                                                onPreviousChannel()
                                            },
                                    ) {
                                        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Column {
                                                Text(strings.previousChannelLabel, style = MaterialTheme.typography.labelSmall, color = RoyalGold, maxLines = 1)
                                                Text(previousLiveChannel.title, style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                                if (nextLiveChannel != null && onNextChannel != null) {
                                    Surface(
                                        color = ElevatedSlate.copy(alpha = 0.88f),
                                        border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.4f)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                                            .clickable {
                                                interactionSeq++
                                                channelHudSeq++
                                                onNextChannel()
                                            },
                                    ) {
                                        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = LiveEmerald, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Column {
                                                Text(strings.nextChannelLabel, style = MaterialTheme.typography.labelSmall, color = LiveEmerald, maxLines = 1)
                                                Text(nextLiveChannel.title, style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (!config.isLive && durationMs > 0L) {
                            val displayedPosMs = (scrubPreviewMs ?: currentPosMs).coerceIn(0L, durationMs)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (scrubPreviewMs != null) {
                                        Surface(
                                            color = MidnightSurface.copy(alpha = 0.92f),
                                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .align(Alignment.CenterHorizontally)
                                                .testTag("player_scrub_preview_pill"),
                                        ) {
                                            Text(
                                                text = "⏱️ ${formatDuration(displayedPosMs)} / ${formatDuration(durationMs)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = RoyalGold,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        PlayerScrubberStepBadge(
                                            label = if (strings.isArabic) "-1 د" else "-1m",
                                            testTag = "player_timeline_back_1m",
                                            onClick = { triggerSeekDelta(-60_000L) },
                                        )
                                        Text(
                                            text = formatDuration(displayedPosMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (scrubPreviewMs != null) RoyalGold else Color.White,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .focusRequester(sliderFocusRequester)
                                                .tvFocusHighlight(RoundedCornerShape(14.dp), borderColor = RoyalGold, focusedScale = 1.015f)
                                                .onPreviewKeyEvent { keyEv ->
                                                    if (keyEv.type == KeyEventType.KeyDown) {
                                                        when (keyEv.key) {
                                                            Key.DirectionLeft -> {
                                                                val delta = resolveProgressiveSeekDeltaMs(
                                                                    direction = -1,
                                                                    repeatCount = keyEv.nativeKeyEvent.repeatCount,
                                                                    baseStepMs = 60_000L,
                                                                )
                                                                triggerSeekDelta(delta)
                                                                true
                                                            }
                                                            Key.DirectionRight -> {
                                                                val delta = resolveProgressiveSeekDeltaMs(
                                                                    direction = +1,
                                                                    repeatCount = keyEv.nativeKeyEvent.repeatCount,
                                                                    baseStepMs = 60_000L,
                                                                )
                                                                triggerSeekDelta(delta)
                                                                true
                                                            }
                                                            Key.DirectionUp -> {
                                                                runCatching { centerPlayFocusRequester.requestFocus() }
                                                                true
                                                            }
                                                            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                                                togglePlayPauseAction()
                                                                true
                                                            }
                                                            else -> false
                                                        }
                                                    } else false
                                                }
                                                .focusable()
                                                .testTag("player_timeline_slider"),
                                        ) {
                                            Slider(
                                                value = displayedPosMs.toFloat(),
                                                onValueChange = { raw ->
                                                    interactionSeq++
                                                    scrubPreviewMs = raw.toLong().coerceIn(0L, durationMs)
                                                },
                                                onValueChangeFinished = {
                                                    val target = scrubPreviewMs
                                                    scrubPreviewMs = null
                                                    if (target != null) {
                                                        seekToAction(target)
                                                    }
                                                },
                                                valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                                                colors = SliderDefaults.colors(
                                                    thumbColor = RoyalGold,
                                                    activeTrackColor = PlexoCrimson,
                                                    inactiveTrackColor = Color.White.copy(alpha = 0.34f),
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 4.dp),
                                            )
                                        }
                                        Text(
                                            text = formatDuration(durationMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                        )
                                        PlayerScrubberStepBadge(
                                            label = if (strings.isArabic) "+1 د" else "+1m",
                                            testTag = "player_timeline_fwd_1m",
                                            onClick = { triggerSeekDelta(+60_000L) },
                                        )
                                    }
                                }
                            }
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            if (config.isLive && liveChannels.isNotEmpty()) {
                                item {
                                    PlayerControlChip(
                                        icon = Icons.Default.List,
                                        label = "${strings.channelListTitle} (${liveChannels.size})",
                                        testTag = "player_chip_channels",
                                        onClick = { activeSheet = PlayerSheetType.CHANNELS },
                                    )
                                }
                            }
                            item {
                                PlayerControlChip(
                                    icon = Icons.Default.Settings,
                                    label = strings.playerSettingsLabel,
                                    testTag = "player_chip_settings",
                                    onClick = { activeSheet = PlayerSheetType.QUALITY },
                                )
                            }
                            item {
                                val resolvedChipName = when (effectiveEngine) {
                                    PlayerEngineMode.ULTRA_4K -> "Ultra 4K"
                                    PlayerEngineMode.EXOPLAYER -> "ExoPlayer"
                                    PlayerEngineMode.SYSTEM -> if (strings.isArabic) "مشغل الجهاز" else "System"
                                    PlayerEngineMode.VLC -> "VLC"
                                    PlayerEngineMode.AUTO -> "Auto"
                                }
                                PlayerControlChip(
                                    icon = Icons.Default.PlayArrow,
                                    label = if (playerEngine == PlayerEngineMode.AUTO) {
                                        "${strings.autoEngineBadgePrefix} • $resolvedChipName"
                                    } else {
                                        resolvedChipName
                                    },
                                    testTag = "player_chip_engine",
                                    onClick = { activeSheet = PlayerSheetType.ENGINE },
                                )
                            }
                            item {
                                PlayerControlChip(
                                    icon = Icons.Default.AspectRatio,
                                    label = when (resizeMode) {
                                        AspectRatioFrameLayout.RESIZE_MODE_FILL -> if (strings.isArabic) "ملء الشاشة الكامل" else "Fullscreen Fill"
                                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> if (strings.isArabic) "تكبير الشاشة" else "Cinema Zoom"
                                        else -> if (strings.isArabic) "الحجم الأصلي" else "Original Fit"
                                    },
                                    testTag = "player_chip_aspect",
                                    onClick = {
                                        interactionSeq++
                                        isImmersiveFullscreen = true
                                        resizeMode = when (resizeMode) {
                                            AspectRatioFrameLayout.RESIZE_MODE_FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                            else -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                        }
                                    },
                                )
                            }
                            item {
                                PlayerControlChip(
                                    icon = Icons.Default.HighQuality,
                                    label = "${strings.qualityLabel}: ${qualityCap.label}",
                                    testTag = "player_chip_quality",
                                    onClick = { activeSheet = PlayerSheetType.QUALITY },
                                )
                            }
                            item {
                                PlayerControlChip(
                                    icon = Icons.Default.Audiotrack,
                                    label = strings.audioDubbingLabel,
                                    testTag = "player_chip_audio",
                                    onClick = { activeSheet = PlayerSheetType.AUDIO },
                                )
                            }
                            item {
                                PlayerControlChip(
                                    icon = Icons.Default.ClosedCaption,
                                    label = strings.subtitlesLabel,
                                    testTag = "player_chip_subtitles",
                                    onClick = { activeSheet = PlayerSheetType.SUBTITLES },
                                )
                            }
                            item {
                                PlayerControlChip(
                                    icon = Icons.Default.Speed,
                                    label = "${playbackSpeed}x",
                                    testTag = "player_chip_speed",
                                    onClick = { activeSheet = PlayerSheetType.SPEED },
                                )
                            }
                            item {
                                PlayerControlChip(
                                    icon = Icons.Default.AutoAwesome,
                                    label = strings.pictureEnhanceLabel,
                                    testTag = "player_chip_picture",
                                    onClick = { activeSheet = PlayerSheetType.PICTURE },
                                )
                            }
                            if (config.nextEpisodeUrl != null && onPlayNextEpisode != null) {
                                item {
                                    PlayerControlChip(
                                        icon = Icons.Default.SkipNext,
                                        label = if (strings.isArabic) "الحلقة التالية" else "Next Ep",
                                        testTag = "player_chip_next_episode",
                                        onClick = { onPlayNextEpisode(config) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Netflix-style Next Episode Countdown Floating Card (drawn above controls scrim so buttons are always reachable & clickable)
        AnimatedVisibility(
            visible = showNextEpisodePrompt && activeSheet == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .systemBarsPadding()
                .padding(end = 18.dp, bottom = if (showControls) 136.dp else 22.dp),
        ) {
            val secLeft = ((remainingMs + 999L) / 1000L).coerceAtLeast(1L)
            Card(
                colors = CardDefaults.cardColors(containerColor = MidnightSurface.copy(alpha = 0.97f)),
                border = BorderStroke(1.5.dp, RoyalGold),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .widthIn(min = 270.dp, max = 350.dp)
                    .onFocusChanged { nextEpisodeCardHasFocus = it.hasFocus }
                    .testTag("next_episode_countdown_card"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "${strings.nextEpisodeInLabel} ${secLeft}s",
                        style = MaterialTheme.typography.labelLarge,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = config.nextEpisodeTitle.orEmpty(),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AquaButton(
                            onClick = { onPlayNextEpisode?.invoke(config) },
                            style = AquaStyle.CORAL,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .focusRequester(nextEpisodePlayFocusRequester)
                                .testTag("next_episode_play_now"),
                        ) {
                            Icon(Icons.Default.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(strings.playNextNowLabel, color = Color.White, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        AquaButton(
                            onClick = {
                                nextEpisodeDismissed = true
                                runCatching { rootFocusRequester.requestFocus() }
                            },
                            style = AquaStyle.FROST,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("next_episode_cancel"),
                        ) {
                            Text(strings.cancelLabel, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Full-Screen Transparent Overlays over live playing video (Channel List & Player Settings for Channels/Movies/Series)
        val currentSheet = activeSheet
        if (currentSheet != null) {
            val overlayCloseFocusRequester = remember { FocusRequester() }
            val activeChannelFocusRequester = remember { FocusRequester() }
            LaunchedEffect(currentSheet) {
                if (currentSheet != PlayerSheetType.CHANNELS) {
                    delay(80)
                    runCatching { overlayCloseFocusRequester.requestFocus() }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack.copy(alpha = 0.36f))
                    .systemBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .onPreviewKeyEvent { ev ->
                        val isConfirmKey = ev.key == Key.DirectionCenter ||
                            ev.key == Key.Enter ||
                            ev.key == Key.NumPadEnter
                        if (!isConfirmKey) return@onPreviewKeyEvent false
                        val elapsed = SystemClock.uptimeMillis() - overlayOpenedAtMs
                        if (ev.type == KeyEventType.KeyUp && awaitingOverlayConfirmRelease) {
                            awaitingOverlayConfirmRelease = false
                            return@onPreviewKeyEvent true
                        }
                        if (ev.type == KeyEventType.KeyDown &&
                            (awaitingOverlayConfirmRelease && ev.nativeKeyEvent.repeatCount > 0)
                        ) {
                            return@onPreviewKeyEvent true
                        }
                        // Ignore duplicate IR/Bluetooth confirm bounces right after overlay opens
                        if (elapsed in 0L..320L) {
                            return@onPreviewKeyEvent true
                        }
                        false
                    }
                    .testTag("player_fullscreen_transparent_overlay"),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (currentSheet == PlayerSheetType.CHANNELS) {
                        val initialBouquetBundle = remember(liveChannels, strings.allLabel) {
                            if (liveChannels.size <= 3_000) {
                                val counts = LinkedHashMap<String, Int>(64)
                                for (i in liveChannels.indices) {
                                    val cat = liveChannels[i].categoryName.trim()
                                    if (cat.isNotEmpty()) {
                                        counts[cat] = (counts[cat] ?: 0) + 1
                                    }
                                }
                                (listOf(strings.allLabel) + counts.keys) to counts
                            } else {
                                listOf(strings.allLabel) to emptyMap<String, Int>()
                            }
                        }
                        val bouquetBundle by produceState(
                            initialValue = initialBouquetBundle,
                            liveChannels,
                            strings.allLabel,
                        ) {
                            if (liveChannels.size > 3_000) {
                                value = withContext(Dispatchers.Default) {
                                    val counts = LinkedHashMap<String, Int>(128)
                                    for (i in liveChannels.indices) {
                                        val cat = liveChannels[i].categoryName.trim()
                                        if (cat.isNotEmpty()) {
                                            counts[cat] = (counts[cat] ?: 0) + 1
                                        }
                                    }
                                    (listOf(strings.allLabel) + counts.keys) to counts
                                }
                            } else {
                                value = initialBouquetBundle
                            }
                        }
                        val sheetBouquets = bouquetBundle.first
                        val sheetBouquetCounts = bouquetBundle.second
                        val currentChannelCategory = remember(liveChannels, config.mediaId) {
                            liveChannels.firstOrNull { it.id == config.mediaId }?.categoryName?.trim().orEmpty()
                        }
                        var selectedSheetBouquet by remember(config.mediaId, sheetBouquets) {
                            mutableStateOf(
                                if (currentChannelCategory.isNotBlank() && currentChannelCategory in sheetBouquets) {
                                    currentChannelCategory
                                } else {
                                    strings.allLabel
                                }
                            )
                        }
                        val sheetChannels = remember(liveChannels, selectedSheetBouquet, strings.allLabel) {
                            if (selectedSheetBouquet == strings.allLabel) liveChannels
                            else liveChannels.filter { it.categoryName.trim() == selectedSheetBouquet }
                        }

                        // Transparent Full-Screen Header for Channel List
                        Surface(
                            color = ObsidianBlack.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, BorderSubtle.copy(alpha = 0.48f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${strings.bouquetsTitle} • ${strings.channelListTitle} (${sheetChannels.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    val nowProgram = currentEpgSummary?.current?.title
                                    if (!nowProgram.isNullOrBlank()) {
                                        Text(
                                            text = "${config.title} • ${strings.epgNowLabel}: $nowProgram",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LiveEmerald,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(
                                        onClick = { activeSheet = PlayerSheetType.QUALITY },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(MidnightSurface.copy(alpha = 0.55f))
                                            .tvFocusHighlight(CircleShape, borderColor = LiveEmerald)
                                            .testTag("player_channels_to_settings"),
                                    ) {
                                        Icon(Icons.Default.Settings, contentDescription = strings.playerSettingsLabel, tint = RoyalGold)
                                    }
                                    IconButton(
                                        onClick = { activeSheet = null },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .focusRequester(overlayCloseFocusRequester)
                                            .clip(CircleShape)
                                            .background(MidnightSurface.copy(alpha = 0.55f))
                                            .tvFocusHighlight(CircleShape, borderColor = LiveEmerald)
                                            .testTag("player_overlay_close"),
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = strings.cancelLabel, tint = TextPrimary)
                                    }
                                }
                            }
                        }

                        val sheetBouquetListState = rememberLazyListState()
                        val sheetChannelListState = rememberLazyListState()
                        var focusedInitialChannel by remember(currentSheet) { mutableStateOf(false) }
                        LaunchedEffect(activeSheet, config.mediaId, selectedSheetBouquet, sheetChannels.size) {
                            val bqIdx = sheetBouquets.indexOf(selectedSheetBouquet)
                            if (bqIdx >= 0) {
                                runCatching { sheetBouquetListState.scrollToItem(bqIdx) }
                            }
                            val chIdx = sheetChannels.indexOfFirst { it.id == config.mediaId }
                            if (chIdx >= 0) {
                                runCatching { sheetChannelListState.scrollToItem(chIdx) }
                            }
                            if (!focusedInitialChannel) {
                                focusedInitialChannel = true
                                delay(90)
                                if (sheetChannels.isNotEmpty() && chIdx >= 0) {
                                    runCatching { activeChannelFocusRequester.requestFocus() }
                                        .onFailure { runCatching { overlayCloseFocusRequester.requestFocus() } }
                                } else {
                                    runCatching { overlayCloseFocusRequester.requestFocus() }
                                }
                            }
                        }

                        // Full-Height Transparent Bouquets & Channels Columns over Live Video
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            val isWide = maxWidth >= 600.dp
                            val bouquetWidth = if (isWide) 210.dp else 128.dp

                            Row(modifier = Modifier.fillMaxSize()) {
                                // Bouquets transparent column
                                LazyColumn(
                                    state = sheetBouquetListState,
                                    modifier = Modifier
                                        .width(bouquetWidth)
                                        .fillMaxHeight()
                                        .background(ObsidianBlack.copy(alpha = 0.36f), RoundedCornerShape(14.dp)),
                                    contentPadding = PaddingValues(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    itemsIndexed(sheetBouquets, key = { idx, bq -> "pl_bq_${bq}_$idx" }) { _, bq ->
                                        val selected = bq == selectedSheetBouquet
                                        val bqCount = if (bq == strings.allLabel) liveChannels.size else (sheetBouquetCounts[bq] ?: 0)
                                        val displayBq = if (bq == strings.allLabel) bq else LocalMetadataTranslator.translateLabel(bq, strings.isArabic)
                                        Surface(
                                            onClick = { selectedSheetBouquet = bq },
                                            color = if (selected) LiveEmerald.copy(alpha = 0.28f) else MidnightSurface.copy(alpha = 0.38f),
                                            border = BorderStroke(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) LiveEmerald else BorderSubtle.copy(alpha = 0.42f),
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .tvFocusHighlight(RoundedCornerShape(12.dp), borderColor = LiveEmerald),
                                        ) {
                                            Column(modifier = Modifier.padding(9.dp)) {
                                                Text(
                                                    text = displayBq,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (selected) LiveEmerald else TextPrimary,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "$bqCount",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (selected) RoyalGold else TextSecondary,
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                // Channels transparent column
                                LazyColumn(
                                    state = sheetChannelListState,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(ObsidianBlack.copy(alpha = 0.28f), RoundedCornerShape(14.dp)),
                                    contentPadding = PaddingValues(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    itemsIndexed(sheetChannels, key = { idx, ch -> "pl_ch_${ch.id}_$idx" }) { idx, ch ->
                                        val isCurrent = ch.id == config.mediaId
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(
                                                    if (isCurrent) Modifier.focusRequester(activeChannelFocusRequester)
                                                    else Modifier
                                                )
                                                .tvFocusHighlight(RoundedCornerShape(12.dp), borderColor = LiveEmerald)
                                                .clickable {
                                                    if (SystemClock.uptimeMillis() - overlayOpenedAtMs < 320L) {
                                                        return@clickable
                                                    }
                                                    if (!isCurrent) {
                                                        onSelectLiveChannel?.invoke(ch)
                                                    }
                                                    activeSheet = null
                                                },
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (isCurrent) LiveEmerald.copy(alpha = 0.24f) else MidnightSurface.copy(alpha = 0.40f),
                                            ),
                                            border = BorderStroke(
                                                width = if (isCurrent) 2.dp else 1.dp,
                                                color = if (isCurrent) LiveEmerald else BorderSubtle.copy(alpha = 0.40f),
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                ChannelThumbnailBox(
                                                    channel = ch,
                                                    channelNumber = idx + 1,
                                                    width = 68.dp,
                                                    height = 44.dp,
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = ch.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = if (isCurrent) LiveEmerald else TextPrimary,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    val sheetNowProg = epgMap[ch.id]?.current?.title
                                                    Text(
                                                        text = if (!sheetNowProg.isNullOrBlank()) "${ch.categoryName} • $sheetNowProg" else "${ch.categoryName} • ${ch.qualityLabel}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (!sheetNowProg.isNullOrBlank()) LiveEmerald else TextSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                if (isCurrent) {
                                                    Surface(color = LiveEmerald, shape = RoundedCornerShape(6.dp)) {
                                                        Text(
                                                            text = strings.currentChannelLabel,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = ObsidianBlack,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Aqua Crystal Full-Screen Player Settings Overlay (Channels, Movies, and Series)
                        Surface(
                            color = Color(0xDA061C30),
                            border = aquaGlassBorder(AquaPalette.ocean.topGloss, width = 1.4.dp),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.playerSettingsLabel,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = AquaPalette.ocean.topGloss,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        Text(
                                            text = config.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (config.isLive && liveChannels.isNotEmpty()) {
                                            AquaButton(
                                                onClick = { activeSheet = PlayerSheetType.CHANNELS },
                                                style = AquaStyle.AMBER,
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) {
                                                Icon(Icons.Default.List, contentDescription = null, modifier = Modifier.size(17.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(strings.channelListTitle, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                                            }
                                        }
                                        AquaIconButton(
                                            onClick = { activeSheet = null },
                                            icon = Icons.Default.Close,
                                            contentDescription = strings.cancelLabel,
                                            style = AquaStyle.CORAL,
                                            visualSize = 44.dp,
                                            iconSize = 20.dp,
                                            modifier = Modifier
                                                .focusRequester(overlayCloseFocusRequester)
                                                .testTag("player_overlay_close"),
                                        )
                                    }
                                }

                                // Glossy Aqua Settings Tabs
                                val settingsTabs = buildList {
                                    if (config.isLive) {
                                        add(Triple(PlayerSheetType.LIVE_CONTROLS, if (strings.isArabic) "تحكم القناة" else "Channel", Icons.Default.LiveTv))
                                    }
                                    add(Triple(PlayerSheetType.QUALITY, strings.qualityLabel, Icons.Default.HighQuality))
                                    add(Triple(PlayerSheetType.PICTURE, strings.pictureEnhanceLabel, Icons.Default.AutoAwesome))
                                    add(Triple(PlayerSheetType.ENGINE, strings.playerEngineLabel, Icons.Default.Memory))
                                    add(Triple(PlayerSheetType.AUDIO, strings.audioDubbingLabel, Icons.Default.Audiotrack))
                                    add(Triple(PlayerSheetType.SUBTITLES, strings.subtitlesLabel, Icons.Default.ClosedCaption))
                                    add(Triple(PlayerSheetType.SPEED, strings.playbackSpeedLabel, Icons.Default.Speed))
                                }
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(settingsTabs, key = { "pset_${it.first.name}" }) { (tabType, label, tabIcon) ->
                                        val selected = currentSheet == tabType
                                        AquaButton(
                                            onClick = { activeSheet = tabType },
                                            style = if (selected) AquaStyle.OCEAN else AquaStyle.FROST,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Icon(tabIcon, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Aqua Crystal Full-Height Content Panel for Selected Player Setting
                        Surface(
                            color = Color(0xD4061C30),
                            border = aquaGlassBorder(AquaPalette.ocean.topGloss, width = 1.3.dp),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                when (currentSheet) {
                                    PlayerSheetType.QUALITY -> {
                                        Text(
                                            text = if (strings.isArabic) "التحكم بدقة الصورة وجودة البث" else "Stream Quality & Resolution",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        // Live Stream Diagnostics Card
                                        Surface(
                                            color = Color(0x990A2D49),
                                            border = aquaGlassBorder(AquaPalette.lagoon.topGloss, width = 1.2.dp),
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Text(
                                                    text = if (strings.isArabic) "الدقة المعروضة فعلياً الآن" else "Actual Measured Stream",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = AquaPalette.lagoon.topGloss,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    val resDisplay = telemetry.resolutionLabel.ifBlank {
                                                        if (strings.isArabic) "جاري القياس..." else "Detecting..."
                                                    }
                                                    Box(
                                                        modifier = Modifier.aquaLiquidSurface(
                                                            colors = if (resDisplay.contains("4K", true) || resDisplay.contains("8K", true)) AquaPalette.amber else AquaPalette.ocean,
                                                            shape = RoundedCornerShape(999.dp),
                                                            borderWidth = 1.dp,
                                                            focusedScale = 1f,
                                                        ),
                                                    ) {
                                                        Text(
                                                            text = resDisplay,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = if (resDisplay.contains("4K", true) || resDisplay.contains("8K", true)) AquaPalette.amber.contentColor else Color.White,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                                        )
                                                    }
                                                    if (telemetry.bitrateMbps.isNotBlank()) {
                                                        AquaActionPill(
                                                            text = telemetry.bitrateMbps,
                                                            onClick = {},
                                                            style = AquaStyle.FROST,
                                                        )
                                                    }
                                                    if (telemetry.codecLabel.isNotBlank()) {
                                                        AquaActionPill(
                                                            text = telemetry.codecLabel,
                                                            onClick = {},
                                                            style = AquaStyle.AMETHYST,
                                                        )
                                                    }
                                                    if (telemetry.fps >= 1f) {
                                                        AquaActionPill(
                                                            text = "${telemetry.fps.toInt()} FPS",
                                                            onClick = {},
                                                            style = AquaStyle.SKY,
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Exact real stream video tracks (when multi-bitrate/HLS/DASH exposes them)
                                        if (effectiveEngine.usesMedia3() && videoTracks.size > 1) {
                                            Text(
                                                text = if (strings.isArabic) "مسارات الدقة المتاحة من المصدر" else "Source Video Tracks",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = AquaPalette.ocean.topGloss,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                videoTracks.forEach { track ->
                                                    val trackKey = "${track.groupIndex}_${track.trackIndex}"
                                                    val isSel = selectedVideoTrackKey == trackKey || (selectedVideoTrackKey == null && track.isSelected)
                                                    AquaButton(
                                                        onClick = {
                                                            selectedVideoTrackKey = trackKey
                                                            PlexoPlayerFactory.selectVideoTrack(player, track)
                                                            activeSheet = null
                                                        },
                                                        style = if (isSel) AquaStyle.LAGOON else AquaStyle.FROST,
                                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                                        modifier = Modifier.heightIn(min = 48.dp),
                                                    ) {
                                                        if (isSel) {
                                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                        }
                                                        Text(track.label, fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Medium)
                                                    }
                                                }
                                            }
                                        }

                                        Text(
                                            text = if (strings.isArabic) "الحد الأقصى للدقة (توفير الإنترنت أو أعلى جودة)" else "Maximum Resolution Cap",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = AquaPalette.ocean.topGloss,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            QualityCap.entries.forEach { cap ->
                                                val isSelected = selectedVideoTrackKey == null && qualityCap == cap
                                                val capSubtitle = when (cap) {
                                                    QualityCap.AUTO -> if (strings.isArabic) "تلقائي" else "Adaptive"
                                                    QualityCap.UHD_8K -> "4320p"
                                                    QualityCap.UHD_4K -> "2160p"
                                                    QualityCap.FHD_1080 -> "1080p"
                                                    QualityCap.HD_720 -> "720p"
                                                    QualityCap.SD_480 -> "480p"
                                                }
                                                AquaButton(
                                                    onClick = {
                                                        selectedVideoTrackKey = null
                                                        qualityCap = cap
                                                        PlexoPlayerFactory.applyQualityCap(player, cap)
                                                        onPersistPreferences(picturePreset, playbackSpeed, cap.label)
                                                        activeSheet = null
                                                    },
                                                    style = when {
                                                        isSelected && (cap == QualityCap.UHD_4K || cap == QualityCap.UHD_8K) -> AquaStyle.AMBER
                                                        isSelected -> AquaStyle.LAGOON
                                                        else -> AquaStyle.FROST
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                                    modifier = Modifier.heightIn(min = 50.dp),
                                                ) {
                                                    if (isSelected) {
                                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                    }
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        Text(cap.label, fontWeight = FontWeight.ExtraBold)
                                                        Text(capSubtitle, style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    PlayerSheetType.AUDIO -> {
                                        Text(strings.audioDubbingLabel, style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)

                                        Text(
                                            text = "${strings.audioVolumeLabel}: ${(audioVolume * 100).toInt()}%",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = RoyalGold,
                                        )
                                        TvStepSliderControl(
                                            value = audioVolume,
                                            valueRange = 0f..1f,
                                            step = 0.1f,
                                            onValueChange = { v -> applyVolumeAction(v) },
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { applyVolumeAction(if (audioVolume > 0f) 0f else 1f) },
                                                border = BorderStroke(1.dp, BorderSubtle),
                                                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = LiveEmerald),
                                            ) {
                                                Icon(
                                                    imageVector = if (audioVolume == 0f) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                                    contentDescription = null,
                                                    tint = RoyalGold,
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (audioVolume == 0f) {
                                                        if (strings.isArabic) "إلغاء الكتم" else "Unmute"
                                                    } else {
                                                        if (strings.isArabic) "كتم الصوت" else "Mute"
                                                    },
                                                    color = TextPrimary,
                                                )
                                            }
                                        }

                                        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.5f))
                                        if (audioTracks.isEmpty()) {
                                            Text(
                                                if (strings.isArabic) "المسار الافتراضي نشط حالياً." else "Default stream audio track is active.",
                                                color = TextSecondary,
                                            )
                                        } else {
                                            audioTracks.forEach { track ->
                                                FilterChip(
                                                    selected = track.isSelected,
                                                    onClick = {
                                                        when (effectiveEngine) {
                                                            PlayerEngineMode.ULTRA_4K, PlayerEngineMode.EXOPLAYER, PlayerEngineMode.AUTO -> PlexoPlayerFactory.selectTrack(player, C.TRACK_TYPE_AUDIO, track)
                                                            PlayerEngineMode.SYSTEM -> systemHandle.selectTrack(track.trackIndex)
                                                            PlayerEngineMode.VLC -> vlcHandle?.selectAudioTrack(track.trackIndex)
                                                        }
                                                        activeSheet = null
                                                    },
                                                    label = { Text("${track.label} (${track.language})") },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = LiveEmerald,
                                                        selectedLabelColor = ObsidianBlack,
                                                        containerColor = MidnightSurface.copy(alpha = 0.52f),
                                                        labelColor = TextPrimary,
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = LiveEmerald),
                                                )
                                            }
                                        }
                                    }

                                    PlayerSheetType.SUBTITLES -> {
                                        Text(strings.subtitlesLabel, style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                                        FilterChip(
                                            selected = subtitleTracks.none { it.isSelected },
                                            onClick = {
                                                when (effectiveEngine) {
                                                    PlayerEngineMode.ULTRA_4K, PlayerEngineMode.EXOPLAYER, PlayerEngineMode.AUTO -> PlexoPlayerFactory.selectTrack(player, C.TRACK_TYPE_TEXT, null)
                                                    PlayerEngineMode.SYSTEM -> systemHandle.disableSubtitles()
                                                    PlayerEngineMode.VLC -> vlcHandle?.selectSubtitleTrack(-1)
                                                }
                                            },
                                            label = { Text(if (strings.isArabic) "إيقاف الترجمة" else "Subtitles Off") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = LiveEmerald,
                                                selectedLabelColor = ObsidianBlack,
                                                containerColor = MidnightSurface.copy(alpha = 0.52f),
                                                labelColor = TextPrimary,
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = LiveEmerald),
                                        )
                                        val prioritizedTracks = subtitleTracks.sortedByDescending {
                                            it.language.equals("AR", ignoreCase = true) ||
                                                it.label.contains("arab", ignoreCase = true) ||
                                                it.label.contains("عرب")
                                        }
                                        prioritizedTracks.forEach { track ->
                                            FilterChip(
                                                selected = track.isSelected,
                                                onClick = {
                                                    when (effectiveEngine) {
                                                        PlayerEngineMode.ULTRA_4K, PlayerEngineMode.EXOPLAYER, PlayerEngineMode.AUTO -> PlexoPlayerFactory.selectTrack(player, C.TRACK_TYPE_TEXT, track)
                                                        PlayerEngineMode.SYSTEM -> systemHandle.selectTrack(track.trackIndex)
                                                        PlayerEngineMode.VLC -> vlcHandle?.selectSubtitleTrack(track.trackIndex)
                                                    }
                                                },
                                                label = { Text("${track.label} (${track.language})") },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = LiveEmerald,
                                                    selectedLabelColor = ObsidianBlack,
                                                    containerColor = MidnightSurface.copy(alpha = 0.52f),
                                                    labelColor = TextPrimary,
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = LiveEmerald),
                                            )
                                        }

                                        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.5f))
                                        Text(strings.subtitleSizeLabel, style = MaterialTheme.typography.titleSmall, color = RoyalGold)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(
                                                14f to (if (strings.isArabic) "صغير" else "Small"),
                                                18f to (if (strings.isArabic) "متوسط" else "Medium"),
                                                24f to (if (strings.isArabic) "كبير" else "Large"),
                                                30f to (if (strings.isArabic) "كبير جداً" else "XL"),
                                            ).forEach { (sp, label) ->
                                                FilterChip(
                                                    selected = subtitleStyle.fontSizeSp == sp,
                                                    onClick = { onUpdateSubtitleStyle(sp, null) },
                                                    label = { Text("$label (${sp.toInt()})") },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = LiveEmerald,
                                                        selectedLabelColor = ObsidianBlack,
                                                        containerColor = MidnightSurface.copy(alpha = 0.52f),
                                                        labelColor = TextPrimary,
                                                    ),
                                                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = LiveEmerald),
                                                )
                                            }
                                        }

                                        Text(strings.subtitleColorLabel, style = MaterialTheme.typography.titleSmall, color = RoyalGold)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(
                                                SubtitleColorOption.WHITE to (if (strings.isArabic) "أبيض" else "White"),
                                                SubtitleColorOption.GOLD to (if (strings.isArabic) "ذهبي" else "Gold"),
                                                SubtitleColorOption.YELLOW to (if (strings.isArabic) "أصفر" else "Yellow"),
                                                SubtitleColorOption.CYAN to (if (strings.isArabic) "سماوي" else "Cyan"),
                                            ).forEach { (opt, label) ->
                                                FilterChip(
                                                    selected = subtitleStyle.colorOption == opt,
                                                    onClick = { onUpdateSubtitleStyle(null, opt) },
                                                    label = { Text(label) },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = Color(opt.argb).copy(alpha = 0.25f),
                                                        selectedLabelColor = Color(opt.argb),
                                                        containerColor = MidnightSurface.copy(alpha = 0.52f),
                                                        labelColor = TextSecondary,
                                                    ),
                                                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = LiveEmerald),
                                                )
                                            }
                                        }

                                        Text(strings.subtitlePositionLabel, style = MaterialTheme.typography.titleSmall, color = RoyalGold)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(
                                                0.04f to (if (strings.isArabic) "أسفل" else "Bottom"),
                                                0.12f to (if (strings.isArabic) "مرتفع قليلاً" else "Raised"),
                                                0.22f to (if (strings.isArabic) "منتصف سفلي" else "High"),
                                            ).forEach { (frac, label) ->
                                                FilterChip(
                                                    selected = kotlin.math.abs(subtitleBottomFraction - frac) < 0.02f,
                                                    onClick = { subtitleBottomFraction = frac },
                                                    label = { Text(label) },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = LiveEmerald,
                                                        selectedLabelColor = ObsidianBlack,
                                                        containerColor = MidnightSurface.copy(alpha = 0.52f),
                                                        labelColor = TextPrimary,
                                                    ),
                                                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = LiveEmerald),
                                                )
                                            }
                                        }

                                        Surface(
                                            color = Color.Black.copy(alpha = 0.55f),
                                            border = BorderStroke(1.dp, BorderSubtle.copy(alpha = 0.6f)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = if (strings.isArabic) "معاينة الترجمة العربية على الشاشة" else "Live Subtitle Appearance Preview",
                                                color = Color(subtitleStyle.colorOption.argb),
                                                fontSize = subtitleStyle.fontSizeSp.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(12.dp),
                                            )
                                        }
                                    }

                                    PlayerSheetType.SPEED -> {
                                        Text(
                                            text = "${strings.playbackSpeedLabel}: ${playbackSpeed}x",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        val speeds = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            speeds.forEach { sp ->
                                                val isSelected = kotlin.math.abs(playbackSpeed - sp) < 0.05f
                                                FilterChip(
                                                    selected = isSelected,
                                                    onClick = {
                                                        applySpeedAction(sp)
                                                        onPersistPreferences(picturePreset, sp, qualityCap.label)
                                                        activeSheet = null
                                                    },
                                                    label = { Text("${sp}x", fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = LiveEmerald,
                                                        selectedLabelColor = ObsidianBlack,
                                                        containerColor = MidnightSurface.copy(alpha = 0.52f),
                                                        labelColor = TextPrimary,
                                                    ),
                                                    modifier = Modifier
                                                        .tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = LiveEmerald)
                                                        .testTag("speed_chip_${sp}"),
                                                )
                                            }
                                        }
                                        TvStepSliderControl(
                                            value = playbackSpeed.coerceIn(0.25f, 2.0f),
                                            valueRange = 0.25f..2.0f,
                                            step = 0.25f,
                                            onValueChange = { sp ->
                                                val snapped = (kotlin.math.round(sp * 4f) / 4f).coerceIn(0.25f, 2.0f)
                                                applySpeedAction(snapped)
                                                onPersistPreferences(picturePreset, snapped, qualityCap.label)
                                            },
                                        )
                                    }

                                    PlayerSheetType.ENGINE -> {
                                        Text(
                                            text = if (strings.isArabic) "اختيار مشغل الفيديو" else "Video Player Engine",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        val resolvedName = when (effectiveEngine) {
                                            PlayerEngineMode.ULTRA_4K -> "Ultra 4K"
                                            PlayerEngineMode.EXOPLAYER -> "ExoPlayer"
                                            PlayerEngineMode.SYSTEM -> strings.systemPlayerLabel
                                            PlayerEngineMode.VLC -> "VLC"
                                            PlayerEngineMode.AUTO -> "Auto"
                                        }
                                        if (playerEngine == PlayerEngineMode.AUTO) {
                                            Surface(
                                                color = Color(0x880B324E),
                                                border = aquaGlassBorder(AquaPalette.amber.topGloss, width = 1.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Text(
                                                    text = if (strings.isArabic) {
                                                        "المشغل النشط تلقائياً الآن: $resolvedName"
                                                    } else {
                                                        "Active auto-selected engine: $resolvedName"
                                                    },
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = AquaPalette.amber.topGloss,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                )
                                            }
                                        }
                                        listOf(
                                            Triple(
                                                PlayerEngineMode.AUTO,
                                                strings.autoPlayerLabel,
                                                if (strings.isArabic) "يختار أسرع وأفضل مشغل تلقائياً حسب الدقة ونوع البث" else "Picks the fastest & best engine automatically",
                                            ),
                                            Triple(
                                                PlayerEngineMode.ULTRA_4K,
                                                strings.ultra4kPlayerLabel,
                                                if (strings.isArabic) "مخصص لدقة 4K و HEVC و HDR مع حماية ضد التجميد" else "Tuned for 4K/HEVC/HDR with anti-freeze buffering",
                                            ),
                                            Triple(
                                                PlayerEngineMode.EXOPLAYER,
                                                strings.exoPlayerLabel,
                                                if (strings.isArabic) "أسرع فتح للقنوات المباشرة والتنقل الفوري" else "Fastest live channel startup & zapping",
                                            ),
                                            Triple(
                                                PlayerEngineMode.VLC,
                                                strings.vlcPlayerLabel,
                                                if (strings.isArabic) "يفك تشفير الصيغ الصعبة وملفات TS و MKV" else "Handles legacy codecs, TS & MKV streams",
                                            ),
                                            Triple(
                                                PlayerEngineMode.SYSTEM,
                                                strings.systemPlayerLabel,
                                                if (strings.isArabic) "مشغل أندرويد المدمج للأجهزة الضعيفة" else "Lightweight Android built-in MediaPlayer",
                                            ),
                                        ).forEach { (mode, label, desc) ->
                                            val selected = playerEngine == mode
                                            val style = when {
                                                selected && mode == PlayerEngineMode.ULTRA_4K -> AquaStyle.AMBER
                                                selected -> AquaStyle.LAGOON
                                                else -> AquaStyle.FROST
                                            }
                                            AquaButton(
                                                onClick = {
                                                    autoSwitchedToVlc = false
                                                    onSwitchPlayerEngine(mode)
                                                    activeSheet = null
                                                },
                                                style = style,
                                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 58.dp)
                                                    .testTag("engine_option_${mode.name}"),
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                    )
                                                    Text(
                                                        text = desc,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = AquaPalette.spec(style).contentColor.copy(alpha = 0.85f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                if (selected) {
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                                                }
                                            }
                                        }
                                    }

                                    PlayerSheetType.PICTURE -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = if (strings.isArabic) "تحسين الصورة والألوان" else "Picture Enhancement",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.weight(1f),
                                            )
                                            AquaButton(
                                                onClick = {
                                                    picturePreset = PicturePreset.STANDARD
                                                    brightnessBoost = PicturePreset.STANDARD.brightness
                                                    contrastBoost = PicturePreset.STANDARD.contrast
                                                    saturationBoost = PicturePreset.STANDARD.saturation
                                                    sharpnessBoost = PicturePreset.STANDARD.sharpnessBoost
                                                    onPersistPreferences(PicturePreset.STANDARD, playbackSpeed, qualityCap.label)
                                                },
                                                style = AquaStyle.CORAL,
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) {
                                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(if (strings.isArabic) "إعادة ضبط" else "Reset", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            PicturePreset.entries.forEach { preset ->
                                                val isSelected = picturePreset == preset
                                                val presetLabel = when (preset) {
                                                    PicturePreset.ULTRA_HDR -> strings.ultraHdrPresetLabel
                                                    PicturePreset.ULTRA_SHARP_LIVE -> if (strings.isArabic) "فائق الوضوح" else "Ultra Crisp"
                                                    PicturePreset.VIVID_CINEMA -> if (strings.isArabic) "سينمائي حيوي" else "Vivid Cinema"
                                                    PicturePreset.SPORT_MOTION -> if (strings.isArabic) "رياضي" else "Sport"
                                                    PicturePreset.STANDARD -> if (strings.isArabic) "قياسي" else "Standard"
                                                }
                                                AquaButton(
                                                    onClick = {
                                                        picturePreset = preset
                                                        brightnessBoost = preset.brightness
                                                        contrastBoost = preset.contrast
                                                        saturationBoost = preset.saturation
                                                        sharpnessBoost = preset.sharpnessBoost
                                                        onPersistPreferences(preset, playbackSpeed, qualityCap.label)
                                                    },
                                                    style = when {
                                                        isSelected && preset == PicturePreset.ULTRA_HDR -> AquaStyle.AMBER
                                                        isSelected -> AquaStyle.LAGOON
                                                        else -> AquaStyle.FROST
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                                    modifier = Modifier.heightIn(min = 48.dp),
                                                ) {
                                                    if (isSelected) {
                                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(modifier = Modifier.width(5.dp))
                                                    }
                                                    Text(presetLabel, fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium)
                                                }
                                            }
                                        }

                                        Text(
                                            text = if (strings.isArabic) "أبعاد الشاشة" else "Aspect Ratio",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = AquaPalette.ocean.topGloss,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf(
                                                AspectRatioFrameLayout.RESIZE_MODE_FILL to (if (strings.isArabic) "ملء الشاشة" else "Fill"),
                                                AspectRatioFrameLayout.RESIZE_MODE_ZOOM to (if (strings.isArabic) "تكبير سينمائي" else "Zoom"),
                                                AspectRatioFrameLayout.RESIZE_MODE_FIT to (if (strings.isArabic) "أصلي" else "Original"),
                                            ).forEach { (mode, label) ->
                                                val isSelected = resizeMode == mode
                                                AquaButton(
                                                    onClick = { resizeMode = mode },
                                                    style = if (isSelected) AquaStyle.OCEAN else AquaStyle.FROST,
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                    modifier = Modifier.heightIn(min = 48.dp),
                                                ) {
                                                    Text(label, fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium)
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = AquaPalette.ocean.topGloss.copy(alpha = 0.25f))

                                        Text(
                                            text = if (strings.isArabic) "السطوع: ${(brightnessBoost * 100).toInt()}%" else "Brightness: ${(brightnessBoost * 100).toInt()}%",
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        TvStepSliderControl(
                                            value = brightnessBoost,
                                            valueRange = -0.45f..0.45f,
                                            step = 0.05f,
                                            onValueChange = { brightnessBoost = it.coerceIn(-0.45f, 0.45f) },
                                        )

                                        Text(
                                            text = if (strings.isArabic) "التباين: ${String.format("%.2f", contrastBoost)}x" else "Contrast: ${String.format("%.2f", contrastBoost)}x",
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        TvStepSliderControl(
                                            value = contrastBoost,
                                            valueRange = 0.75f..1.55f,
                                            step = 0.05f,
                                            onValueChange = { contrastBoost = it.coerceIn(0.75f, 1.55f) },
                                        )

                                        Text(
                                            text = if (strings.isArabic) "تشبع الألوان: ${String.format("%.2f", saturationBoost)}x" else "Color Saturation: ${String.format("%.2f", saturationBoost)}x",
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        TvStepSliderControl(
                                            value = saturationBoost,
                                            valueRange = 0.6f..1.65f,
                                            step = 0.05f,
                                            onValueChange = { saturationBoost = it.coerceIn(0.6f, 1.65f) },
                                        )

                                        Text(
                                            text = if (strings.isArabic) "الحدة والوضوح: ${(sharpnessBoost * 100).toInt()}%" else "Sharpness & Clarity: ${(sharpnessBoost * 100).toInt()}%",
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        TvStepSliderControl(
                                            value = sharpnessBoost,
                                            valueRange = 0f..1f,
                                            step = 0.1f,
                                            onValueChange = { sharpnessBoost = it.coerceIn(0f, 1f) },
                                        )
                                    }

                                    PlayerSheetType.LIVE_CONTROLS -> {
                                        Text(
                                            text = strings.liveChannelControlsTitle,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = LiveEmerald,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        // 1) Audio Track & Volume
                                        Text(
                                            text = "${strings.audioDubbingLabel} (${audioTracks.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = RoyalGold,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        TvStepSliderControl(
                                            value = audioVolume,
                                            valueRange = 0f..1f,
                                            step = 0.1f,
                                            onValueChange = { v -> applyVolumeAction(v) },
                                        )
                                        if (audioTracks.isEmpty()) {
                                            Text(
                                                text = if (strings.isArabic) "مسار الصوت الافتراضي نشط حالياً" else "Default channel audio track active",
                                                color = TextSecondary,
                                            )
                                        } else {
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                audioTracks.forEach { track ->
                                                    FilterChip(
                                                        selected = track.isSelected,
                                                        onClick = {
                                                            when (effectiveEngine) {
                                                                PlayerEngineMode.ULTRA_4K, PlayerEngineMode.EXOPLAYER, PlayerEngineMode.AUTO -> PlexoPlayerFactory.selectTrack(player, C.TRACK_TYPE_AUDIO, track)
                                                                PlayerEngineMode.SYSTEM -> systemHandle.selectTrack(track.trackIndex)
                                                                PlayerEngineMode.VLC -> vlcHandle?.selectAudioTrack(track.trackIndex)
                                                            }
                                                        },
                                                        label = { Text("${track.label} (${track.language})") },
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            selectedContainerColor = LiveEmerald,
                                                            selectedLabelColor = ObsidianBlack,
                                                            containerColor = MidnightSurface.copy(alpha = 0.52f),
                                                            labelColor = TextPrimary,
                                                        ),
                                                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = LiveEmerald),
                                                    )
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.5f))
                                        // 2) Subtitles
                                        Text(
                                            text = strings.subtitlesLabel,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = RoyalGold,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            FilterChip(
                                                selected = subtitleTracks.none { it.isSelected },
                                                onClick = {
                                                    when (effectiveEngine) {
                                                        PlayerEngineMode.ULTRA_4K, PlayerEngineMode.EXOPLAYER, PlayerEngineMode.AUTO -> PlexoPlayerFactory.selectTrack(player, C.TRACK_TYPE_TEXT, null)
                                                        PlayerEngineMode.SYSTEM -> systemHandle.disableSubtitles()
                                                        PlayerEngineMode.VLC -> vlcHandle?.selectSubtitleTrack(-1)
                                                    }
                                                },
                                                label = { Text(if (strings.isArabic) "إيقاف الترجمة" else "Subtitles Off") },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = LiveEmerald,
                                                    selectedLabelColor = ObsidianBlack,
                                                    containerColor = MidnightSurface.copy(alpha = 0.52f),
                                                    labelColor = TextPrimary,
                                                ),
                                                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = LiveEmerald),
                                            )
                                            subtitleTracks.forEach { track ->
                                                FilterChip(
                                                    selected = track.isSelected,
                                                    onClick = {
                                                        when (effectiveEngine) {
                                                            PlayerEngineMode.ULTRA_4K, PlayerEngineMode.EXOPLAYER, PlayerEngineMode.AUTO -> PlexoPlayerFactory.selectTrack(player, C.TRACK_TYPE_TEXT, track)
                                                            PlayerEngineMode.SYSTEM -> systemHandle.selectTrack(track.trackIndex)
                                                            PlayerEngineMode.VLC -> vlcHandle?.selectSubtitleTrack(track.trackIndex)
                                                        }
                                                    },
                                                    label = { Text("${track.label} (${track.language})") },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = LiveEmerald,
                                                        selectedLabelColor = ObsidianBlack,
                                                        containerColor = MidnightSurface.copy(alpha = 0.52f),
                                                        labelColor = TextPrimary,
                                                    ),
                                                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = LiveEmerald),
                                                )
                                            }
                                        }

                                        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.5f))
                                        // 3) Picture Quality & HDR
                                        Text(
                                            text = "${strings.qualityLabel} • ${strings.pictureEnhanceLabel}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = RoyalGold,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        if (telemetry.resolutionLabel.isNotBlank()) {
                                            Text(
                                                text = telemetry.resolutionLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = LiveEmerald,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            QualityCap.entries.forEach { cap ->
                                                FilterChip(
                                                    selected = qualityCap == cap,
                                                    onClick = {
                                                        qualityCap = cap
                                                        PlexoPlayerFactory.applyQualityCap(player, cap)
                                                        onPersistPreferences(picturePreset, playbackSpeed, cap.label)
                                                    },
                                                    label = { Text(cap.label) },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = LiveEmerald,
                                                        selectedLabelColor = ObsidianBlack,
                                                        containerColor = MidnightSurface.copy(alpha = 0.52f),
                                                        labelColor = TextPrimary,
                                                    ),
                                                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = LiveEmerald),
                                                )
                                            }
                                        }
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            PicturePreset.entries.forEach { preset ->
                                                val presetLabel = when (preset) {
                                                    PicturePreset.ULTRA_HDR -> strings.ultraHdrPresetLabel
                                                    PicturePreset.ULTRA_SHARP_LIVE -> if (strings.isArabic) "فائق الوضوح" else "Ultra Crisp"
                                                    PicturePreset.VIVID_CINEMA -> if (strings.isArabic) "سينمائي HDR" else "Vivid Cinema"
                                                    PicturePreset.SPORT_MOTION -> if (strings.isArabic) "رياضي حيوي" else "Sport Motion"
                                                    PicturePreset.STANDARD -> if (strings.isArabic) "قياسي" else "Standard"
                                                }
                                                FilterChip(
                                                    selected = picturePreset == preset,
                                                    onClick = {
                                                        picturePreset = preset
                                                        brightnessBoost = preset.brightness
                                                        contrastBoost = preset.contrast
                                                        saturationBoost = preset.saturation
                                                        onPersistPreferences(preset, playbackSpeed, qualityCap.label)
                                                    },
                                                    label = { Text(presetLabel) },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = LiveEmerald,
                                                        selectedLabelColor = ObsidianBlack,
                                                        containerColor = MidnightSurface.copy(alpha = 0.52f),
                                                        labelColor = TextPrimary,
                                                    ),
                                                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = LiveEmerald),
                                                )
                                            }
                                        }
                                    }

                                    PlayerSheetType.CHANNELS -> Unit
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showExitConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showExitConfirmDialog = false },
                containerColor = MidnightSurface,
                titleContentColor = TextPrimary,
                textContentColor = TextSecondary,
                modifier = Modifier.testTag("player_exit_confirm_dialog"),
                title = {
                    Text(
                        text = strings.confirmExitPlaybackTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                },
                text = {
                    Text(
                        text = strings.confirmExitPlaybackMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val safeDur = if (durationMs > 0L) durationMs else maxOf(currentPosMs, 1_000L)
                            latestOnSaveProgress(latestConfig, currentPosMs, safeDur)
                            showExitConfirmDialog = false
                            onClose()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = LiveEmerald)
                            .testTag("player_confirm_exit_button"),
                    ) {
                        Text(strings.confirmExitAction, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { showExitConfirmDialog = false },
                        border = BorderStroke(1.dp, RoyalGold),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = LiveEmerald)
                            .testTag("player_stay_watching_button"),
                    ) {
                        Text(strings.continueWatchingPlaybackAction, color = RoyalGold, fontWeight = FontWeight.Bold)
                    }
                },
            )
        }
    }
}

@Composable
private fun TvStepSliderControl(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float,
    onValueChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AquaIconButton(
            onClick = { onValueChange((value - step).coerceIn(valueRange.start, valueRange.endInclusive)) },
            icon = Icons.Default.Remove,
            contentDescription = "Decrease",
            style = AquaStyle.OCEAN,
            visualSize = 42.dp,
            iconSize = 20.dp,
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = AquaPalette.ocean.topGloss,
                activeTrackColor = AquaPalette.lagoon.midFill,
                inactiveTrackColor = Color(0x553DF5FF),
            ),
            modifier = Modifier.weight(1f),
        )
        AquaIconButton(
            onClick = { onValueChange((value + step).coerceIn(valueRange.start, valueRange.endInclusive)) },
            icon = Icons.Default.Add,
            contentDescription = "Increase",
            style = AquaStyle.OCEAN,
            visualSize = 42.dp,
            iconSize = 20.dp,
        )
    }
}

@Composable
private fun PlayerControlChip(
    icon: ImageVector,
    label: String,
    testTag: String = "",
    onClick: () -> Unit,
) {
    AquaButton(
        onClick = onClick,
        style = AquaStyle.FROST,
        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
    ) {
        Icon(icon, contentDescription = label, tint = AquaPalette.ocean.topGloss, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun PlayerQuickSeekChip(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = MidnightSurface.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .tvFocusHighlight(RoundedCornerShape(14.dp), borderColor = LiveEmerald)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = label, tint = RoyalGold, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PlayerScrubberStepBadge(
    label: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = ElevatedSlate.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, BorderSubtle.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .heightIn(min = 40.dp)
            .tvFocusHighlight(RoundedCornerShape(10.dp), borderColor = RoyalGold)
            .testTag(testTag),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = RoyalGold,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) String.format("%d:%02d:%02d", hours, minutes, seconds)
    else String.format("%02d:%02d", minutes, seconds)
}
