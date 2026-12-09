package com.example.player

import android.net.Uri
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
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout

class VlcPlaybackHandle(
    val mediaPlayer: MediaPlayer,
) {
    fun play() {
        runCatching { if (!mediaPlayer.isPlaying) mediaPlayer.play() }
    }

    fun pause() {
        runCatching { if (mediaPlayer.isPlaying) mediaPlayer.pause() }
    }

    fun seekTo(positionMs: Long) {
        runCatching { mediaPlayer.time = positionMs.coerceAtLeast(0L) }
    }

    fun setRate(rate: Float) {
        runCatching { mediaPlayer.rate = rate.coerceIn(0.25f, 3.0f) }
    }

    fun setVolumeFraction(fraction: Float) {
        runCatching { mediaPlayer.volume = (fraction.coerceIn(0f, 1f) * 100f).toInt() }
    }

    fun selectAudioTrack(id: Int) {
        runCatching { mediaPlayer.setAudioTrack(id) }
    }

    fun selectSubtitleTrack(id: Int) {
        runCatching { mediaPlayer.setSpuTrack(id) }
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
    val latestOnPos by rememberUpdatedState(onPositionUpdate)
    val latestOnPlaying by rememberUpdatedState(onPlayingChanged)
    val latestOnBuffering by rememberUpdatedState(onBufferingChanged)
    val latestOnTracks by rememberUpdatedState(onTracksUpdated)
    val latestOnResolution by rememberUpdatedState(onResolutionChanged)
    val latestOnEnded by rememberUpdatedState(onEnded)
    val latestOnError by rememberUpdatedState(onError)

    val libVlc = remember {
        LibVLC(
            context,
            arrayListOf(
                "--avcodec-hw=any",
                "--network-caching=3500",
                "--live-caching=2500",
                "--file-caching=2000",
                "--http-reconnect",
                "--no-stats",
            )
        )
    }
    val mediaPlayer = remember(libVlc) { MediaPlayer(libVlc) }
    val handle = remember(mediaPlayer) { VlcPlaybackHandle(mediaPlayer) }
    var videoLayoutRef by remember { mutableStateOf<VLCVideoLayout?>(null) }

    DisposableEffect(handle) {
        onHandleReady(handle)
        val listener = MediaPlayer.EventListener { event ->
            when (event.type) {
                MediaPlayer.Event.Buffering -> {
                    latestOnBuffering(event.buffering < 99f)
                }
                MediaPlayer.Event.Playing -> {
                    latestOnPlaying(true)
                    latestOnBuffering(false)
                    refreshVlcTracks(mediaPlayer, latestOnTracks)
                }
                MediaPlayer.Event.Paused -> {
                    latestOnPlaying(false)
                }
                MediaPlayer.Event.TimeChanged, MediaPlayer.Event.LengthChanged -> {
                    latestOnPos(
                        mediaPlayer.time.coerceAtLeast(0L),
                        mediaPlayer.length.coerceAtLeast(0L),
                    )
                }
                MediaPlayer.Event.Vout -> {
                    val vTrack = mediaPlayer.currentVideoTrack
                    if (vTrack != null && vTrack.width > 0 && vTrack.height > 0) {
                        latestOnResolution(vTrack.width, vTrack.height)
                    }
                    refreshVlcTracks(mediaPlayer, latestOnTracks)
                }
                MediaPlayer.Event.ESAdded, MediaPlayer.Event.ESSelected -> {
                    refreshVlcTracks(mediaPlayer, latestOnTracks)
                }
                MediaPlayer.Event.EndReached -> {
                    latestOnPlaying(false)
                    latestOnEnded()
                }
                MediaPlayer.Event.EncounteredError -> {
                    latestOnBuffering(false)
                    latestOnPlaying(false)
                    latestOnError("VLC playback error")
                }
            }
        }
        mediaPlayer.setEventListener(listener)
        onDispose {
            onHandleReady(null)
            runCatching {
                mediaPlayer.setEventListener(null)
                mediaPlayer.stop()
                mediaPlayer.detachViews()
                mediaPlayer.release()
                libVlc.release()
            }
        }
    }

    LaunchedEffect(streamUrl, isOffline, retryNonce) {
        if (streamUrl.isBlank()) return@LaunchedEffect
        latestOnBuffering(true)
        runCatching {
            mediaPlayer.stop()
            val media = if (isOffline) {
                Media(libVlc, streamUrl)
            } else {
                Media(libVlc, Uri.parse(streamUrl.trim()))
            }
            media.setHWDecoderEnabled(true, false)
            media.addOption(":avcodec-hw=any")
            if (isLive) {
                media.addOption(":network-caching=2500")
                media.addOption(":http-reconnect")
            } else {
                media.addOption(":network-caching=3500")
            }
            mediaPlayer.media = media
            media.release()
            mediaPlayer.volume = (audioVolume.coerceIn(0f, 1f) * 100f).toInt()
            mediaPlayer.rate = playbackSpeed.coerceIn(0.25f, 3.0f)
            mediaPlayer.play()
            if (!isLive && resumePositionMs > 0L) {
                mediaPlayer.time = resumePositionMs
            }
        }.onFailure { err ->
            latestOnBuffering(false)
            latestOnError(err.localizedMessage ?: "VLC failed to open stream")
        }
    }

    LaunchedEffect(playbackSpeed) {
        handle.setRate(playbackSpeed)
    }

    LaunchedEffect(audioVolume) {
        handle.setVolumeFraction(audioVolume)
    }

    LaunchedEffect(resizeMode, videoLayoutRef) {
        mediaPlayer.videoScale = when (resizeMode) {
            AspectRatioFrameLayout.RESIZE_MODE_FILL -> MediaPlayer.ScaleType.SURFACE_FILL
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> MediaPlayer.ScaleType.SURFACE_FILL
            else -> MediaPlayer.ScaleType.SURFACE_BEST_FIT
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
                mediaPlayer.attachViews(this, null, false, false)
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

private fun refreshVlcTracks(
    mp: MediaPlayer,
    callback: (List<TrackOption>, List<TrackOption>) -> Unit,
) {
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

    callback(audio, subs)
}
