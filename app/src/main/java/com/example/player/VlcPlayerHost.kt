package com.example.player

import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

class VlcPlaybackHandle(
    val mediaPlayer: MediaPlayer,
    private val isDisposed: AtomicBoolean,
    private val vlcLock: Any,
    private val pendingSeekMs: AtomicLong,
) {
    fun play() {
        if (isDisposed.get()) return
        runCatching {
            synchronized(vlcLock) {
                if (!isDisposed.get() && !mediaPlayer.isPlaying) mediaPlayer.play()
            }
        }
    }

    fun pause() {
        if (isDisposed.get()) return
        runCatching {
            synchronized(vlcLock) {
                if (!isDisposed.get() && mediaPlayer.isPlaying) mediaPlayer.pause()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        if (isDisposed.get()) return
        val target = positionMs.coerceAtLeast(0L)
        pendingSeekMs.set(target)
        runCatching {
            synchronized(vlcLock) {
                if (!isDisposed.get()) {
                    if (mediaPlayer.isSeekable) {
                        mediaPlayer.time = target
                        val len = mediaPlayer.length
                        if (len > 0L && kotlin.math.abs(mediaPlayer.time - target) > 4_000L) {
                            mediaPlayer.position = (target.toFloat() / len.toFloat()).coerceIn(0f, 0.999f)
                        }
                        if (len > 0L) {
                            pendingSeekMs.set(0L)
                        }
                    }
                }
            }
        }
    }

    fun setRate(rate: Float) {
        if (isDisposed.get()) return
        runCatching {
            if (!isDisposed.get()) {
                mediaPlayer.rate = rate.coerceIn(0.25f, 3.0f)
            }
        }
    }

    fun setVolumeFraction(fraction: Float) {
        if (isDisposed.get()) return
        runCatching {
            if (!isDisposed.get()) {
                mediaPlayer.volume = (fraction.coerceIn(0f, 1f) * 100f).toInt()
            }
        }
    }

    fun selectAudioTrack(id: Int) {
        if (isDisposed.get()) return
        runCatching { if (!isDisposed.get()) mediaPlayer.setAudioTrack(id) }
    }

    fun selectSubtitleTrack(id: Int) {
        if (isDisposed.get()) return
        runCatching { if (!isDisposed.get()) mediaPlayer.setSpuTrack(id) }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun VlcVideoSurface(
    streamUrl: String,
    isOffline: Boolean,
    isLive: Boolean,
    resumePositionMs: Long,
    resizeMode: Int,
    playbackSpeed: Float,
    audioVolume: Float,
    retryNonce: Int,
    userAgent: String = PlexoPlayerFactory.UA_IPTV_SMARTERS,
    onHandleReady: (VlcPlaybackHandle?) -> Unit,
    onPositionUpdate: (posMs: Long, durMs: Long) -> Unit,
    onPlayingChanged: (Boolean) -> Unit,
    onBufferingChanged: (Boolean) -> Unit,
    onTracksUpdated: (audio: List<TrackOption>, subs: List<TrackOption>) -> Unit,
    onResolutionChanged: (width: Int, height: Int) -> Unit,
    onEnded: () -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val latestOnPos by rememberUpdatedState(onPositionUpdate)
    val latestOnPlaying by rememberUpdatedState(onPlayingChanged)
    val latestOnBuffering by rememberUpdatedState(onBufferingChanged)
    val latestOnTracks by rememberUpdatedState(onTracksUpdated)
    val latestOnResolution by rememberUpdatedState(onResolutionChanged)
    val latestOnEnded by rememberUpdatedState(onEnded)
    val latestOnError by rememberUpdatedState(onError)

    val isDisposed = remember { AtomicBoolean(false) }
    val vlcLock = remember { Any() }
    val pendingResumeMs = remember { AtomicLong(0L) }

    val protectionVersion = com.example.data.network.NetworkProtectionManager.configVersion.get()
    val libVlc = remember(protectionVersion) {
        val lowRam = com.example.util.DeviceMemoryProfile.isLowRam(context)
        val options = if (lowRam) {
            arrayListOf(
                "--avcodec-hw=any",
                "--avcodec-fast",
                "--drop-late-frames",
                "--skip-frames",
                "--clock-jitter=0",
                "--network-caching=1600",
                "--live-caching=1300",
                "--file-caching=1000",
                "--http-reconnect",
                "--no-snapshot-preview",
                "--no-video-title-show",
                "--no-stats",
            )
        } else {
            arrayListOf(
                "--avcodec-hw=any",
                "--drop-late-frames",
                "--skip-frames",
                "--clock-jitter=0",
                "--network-caching=2200",
                "--live-caching=1800",
                "--file-caching=1400",
                "--http-reconnect",
                "--no-stats",
            )
        }
        options.addAll(com.example.data.network.NetworkProtectionManager.getVlcProxyOptions())
        LibVLC(context, options)
    }
    val mediaPlayer = remember(libVlc) { MediaPlayer(libVlc) }
    val handle = remember(mediaPlayer) { VlcPlaybackHandle(mediaPlayer, isDisposed, vlcLock, pendingResumeMs) }
    var videoLayoutRef by remember { mutableStateOf<VLCVideoLayout?>(null) }

    fun applyPendingResumeIfReady() {
        val target = pendingResumeMs.get()
        if (target > 0L && !isLive && !isDisposed.get()) {
            runCatching {
                synchronized(vlcLock) {
                    if (!isDisposed.get() && mediaPlayer.isSeekable) {
                        val len = mediaPlayer.length
                        mediaPlayer.time = target
                        if (len > 0L && kotlin.math.abs(mediaPlayer.time - target) > 4_000L) {
                            mediaPlayer.position = (target.toFloat() / len.toFloat()).coerceIn(0f, 0.999f)
                        }
                        if (len > 0L) {
                            pendingResumeMs.compareAndSet(target, 0L)
                        }
                    }
                }
            }
        }
    }

    DisposableEffect(handle) {
        onHandleReady(handle)
        val listener = MediaPlayer.EventListener { event ->
            if (isDisposed.get()) return@EventListener
            when (event.type) {
                MediaPlayer.Event.Buffering -> {
                    val buffering = event.buffering < 99f && !runCatching { mediaPlayer.isPlaying }.getOrDefault(false)
                    mainHandler.post {
                        if (!isDisposed.get()) latestOnBuffering(buffering)
                    }
                }
                MediaPlayer.Event.Playing -> {
                    applyPendingResumeIfReady()
                    val tracks = readVlcTracksSnapshot(mediaPlayer)
                    mainHandler.post {
                        if (!isDisposed.get()) {
                            latestOnPlaying(true)
                            latestOnBuffering(false)
                            latestOnTracks(tracks.first, tracks.second)
                        }
                    }
                }
                MediaPlayer.Event.SeekableChanged -> {
                    applyPendingResumeIfReady()
                }
                MediaPlayer.Event.Paused -> {
                    mainHandler.post {
                        if (!isDisposed.get()) latestOnPlaying(false)
                    }
                }
                MediaPlayer.Event.TimeChanged, MediaPlayer.Event.LengthChanged -> {
                    applyPendingResumeIfReady()
                    val pos = runCatching { mediaPlayer.time.coerceAtLeast(0L) }.getOrDefault(0L)
                    val dur = runCatching { mediaPlayer.length.coerceAtLeast(0L) }.getOrDefault(0L)
                    val playingNow = runCatching { mediaPlayer.isPlaying }.getOrDefault(false)
                    mainHandler.post {
                        if (!isDisposed.get()) {
                            if (playingNow && pos > 0L) latestOnBuffering(false)
                            latestOnPos(pos, dur)
                        }
                    }
                }
                MediaPlayer.Event.Vout -> {
                    val vTrack = runCatching { mediaPlayer.currentVideoTrack }.getOrNull()
                    val tracks = readVlcTracksSnapshot(mediaPlayer)
                    mainHandler.post {
                        if (!isDisposed.get()) {
                            latestOnBuffering(false)
                            if (vTrack != null && vTrack.width > 0 && vTrack.height > 0) {
                                latestOnResolution(vTrack.width, vTrack.height)
                            }
                            latestOnTracks(tracks.first, tracks.second)
                        }
                    }
                }
                MediaPlayer.Event.ESAdded, MediaPlayer.Event.ESSelected -> {
                    val tracks = readVlcTracksSnapshot(mediaPlayer)
                    mainHandler.post {
                        if (!isDisposed.get()) latestOnTracks(tracks.first, tracks.second)
                    }
                }
                MediaPlayer.Event.EndReached -> {
                    mainHandler.post {
                        if (!isDisposed.get()) {
                            latestOnPlaying(false)
                            latestOnEnded()
                        }
                    }
                }
                MediaPlayer.Event.EncounteredError -> {
                    mainHandler.post {
                        if (!isDisposed.get()) {
                            latestOnBuffering(false)
                            latestOnPlaying(false)
                            latestOnError("VLC playback error")
                        }
                    }
                }
            }
        }
        mediaPlayer.setEventListener(listener)
        onDispose {
            isDisposed.set(true)
            onHandleReady(null)
            runCatching {
                mediaPlayer.setEventListener(null)
                mediaPlayer.detachViews()
            }
            // Offload blocking native stop/release onto a daemon thread so exiting the app
            // never stalls the UI thread or pins a zombie process on hung sockets.
            Thread({
                synchronized(vlcLock) {
                    runCatching { mediaPlayer.stop() }
                    runCatching { mediaPlayer.media = null }
                    runCatching { mediaPlayer.release() }
                    runCatching { libVlc.release() }
                }
            }, "PlexoVlcRelease").apply {
                isDaemon = true
                start()
            }
        }
    }

    LaunchedEffect(streamUrl, isOffline, userAgent, retryNonce) {
        if (streamUrl.isBlank() || isDisposed.get()) return@LaunchedEffect
        latestOnBuffering(true)
        pendingResumeMs.set(if (!isLive && resumePositionMs > 0L) resumePositionMs else 0L)
        val openResult = withContext(Dispatchers.IO) {
            runCatching {
                synchronized(vlcLock) {
                    if (isDisposed.get()) return@runCatching
                    mediaPlayer.stop()
                    val media = if (isOffline) {
                        Media(libVlc, streamUrl)
                    } else {
                        Media(libVlc, Uri.parse(streamUrl.trim()))
                    }
                    media.setHWDecoderEnabled(true, false)
                    media.addOption(":avcodec-hw=any")
                    media.addOption(":drop-late-frames")
                    media.addOption(":skip-frames")
                    media.addOption(":http-user-agent=$userAgent")
                    if (isLive) {
                        media.addOption(":network-caching=1800")
                        media.addOption(":live-caching=1600")
                        media.addOption(":clock-jitter=0")
                        media.addOption(":http-reconnect")
                    } else {
                        media.addOption(":network-caching=2400")
                    }
                    mediaPlayer.media = media
                    media.release()
                    mediaPlayer.volume = (audioVolume.coerceIn(0f, 1f) * 100f).toInt()
                    mediaPlayer.rate = playbackSpeed.coerceIn(0.25f, 3.0f)
                    mediaPlayer.play()
                }
            }
        }
        openResult.onFailure { err ->
            if (!isDisposed.get()) {
                latestOnBuffering(false)
                latestOnError(err.localizedMessage ?: "VLC failed to open stream")
            }
        }
    }

    LaunchedEffect(playbackSpeed) {
        handle.setRate(playbackSpeed)
    }

    LaunchedEffect(audioVolume) {
        handle.setVolumeFraction(audioVolume)
    }

    LaunchedEffect(resizeMode, videoLayoutRef) {
        if (isDisposed.get()) return@LaunchedEffect
        runCatching {
            mediaPlayer.videoScale = when (resizeMode) {
                AspectRatioFrameLayout.RESIZE_MODE_FILL -> MediaPlayer.ScaleType.SURFACE_FILL
                AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> MediaPlayer.ScaleType.SURFACE_FILL
                else -> MediaPlayer.ScaleType.SURFACE_BEST_FIT
            }
        }
    }

    AndroidView(
        factory = { ctx ->
            VLCVideoLayout(ctx).apply {
                keepScreenOn = true
                isFocusable = false
                isFocusableInTouchMode = false
                descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                runCatching { mediaPlayer.attachViews(this, null, false, false) }
                videoLayoutRef = this
            }
        },
        update = { layout ->
            layout.keepScreenOn = true
            layout.isFocusable = false
            layout.isFocusableInTouchMode = false
            videoLayoutRef = layout
        },
        modifier = modifier,
    )
}

private fun readVlcTracksSnapshot(mp: MediaPlayer): Pair<List<TrackOption>, List<TrackOption>> {
    return runCatching {
        val activeAudioId = mp.audioTrack
        val audio = mp.audioTracks?.mapIndexed { idx, desc ->
            TrackOption(
                groupIndex = desc.id,
                trackIndex = desc.id,
                label = desc.name ?: "Audio ${idx + 1}",
                language = "VLC",
                isSelected = desc.id == activeAudioId,
            )
        }.orEmpty().filter { it.trackIndex >= 0 }

        val activeSubId = mp.spuTrack
        val subs = mp.spuTracks?.mapIndexed { idx, desc ->
            TrackOption(
                groupIndex = desc.id,
                trackIndex = desc.id,
                label = desc.name ?: "Subtitle ${idx + 1}",
                language = "VLC",
                isSelected = desc.id == activeSubId,
            )
        }.orEmpty().filter { it.trackIndex >= 0 }

        audio to subs
    }.getOrDefault(emptyList<TrackOption>() to emptyList())
}
