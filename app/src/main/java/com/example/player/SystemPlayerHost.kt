package com.example.player

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicLong

/**
 * Built-in Android System Player backend powered by [android.media.MediaPlayer] + [SurfaceView].
 * Works alongside ExoPlayer (primary) and LibVLC for maximum compatibility with hardware codecs.
 */
class SystemPlaybackHandle(
    private val context: Context,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val activeGeneration = AtomicLong(0L)
    private var mediaPlayer: MediaPlayer? = null
    private var surfaceHolder: SurfaceHolder? = null
    private var currentUrl: String = ""
    private var currentUserAgent: String = PlexoPlayerFactory.UA_IPTV_SMARTERS
    private var isPrepared: Boolean = false
    private var requestedSpeed: Float = 1.0f
    private var requestedMuted: Boolean = false
    private var resumeSeekMs: Long = 0L
    private var streamVideoWidth: Int = 16
    private var streamVideoHeight: Int = 9

    var onPlayingChanged: ((Boolean) -> Unit)? = null
    var onBufferingChanged: ((Boolean) -> Unit)? = null
    var onPositionUpdate: ((positionMs: Long, durationMs: Long) -> Unit)? = null
    var onResolutionChanged: ((width: Int, height: Int) -> Unit)? = null
    var onError: ((String) -> Unit)? = null
    var onEnded: (() -> Unit)? = null

    private fun createAndPrepare(url: String, holder: SurfaceHolder) {
        releasePlayerOnly()
        if (url.isBlank()) return
        val gen = activeGeneration.incrementAndGet()
        onBufferingChanged?.invoke(true)
        isPrepared = false
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                        .build()
                )
                setScreenOnWhilePlaying(true)
                setDisplay(holder)

                val uri = Uri.parse(url)
                if (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) {
                    setDataSource(
                        context,
                        uri,
                        mapOf(
                            "User-Agent" to currentUserAgent,
                            "Connection" to "keep-alive",
                        )
                    )
                } else {
                    setDataSource(context, uri)
                }

                setOnPreparedListener { readyMp ->
                    if (activeGeneration.get() != gen) return@setOnPreparedListener
                    isPrepared = true
                    onBufferingChanged?.invoke(false)
                    streamVideoWidth = readyMp.videoWidth.coerceAtLeast(1)
                    streamVideoHeight = readyMp.videoHeight.coerceAtLeast(1)
                    onResolutionChanged?.invoke(readyMp.videoWidth, readyMp.videoHeight)
                    applyVolumeInternal(readyMp)
                    applySpeedInternal(readyMp)
                    if (resumeSeekMs > 0L) {
                        runCatching { readyMp.seekTo(resumeSeekMs.toInt()) }
                        resumeSeekMs = 0L
                    }
                    readyMp.start()
                    onPlayingChanged?.invoke(true)
                }

                setOnVideoSizeChangedListener { _, w, h ->
                    if (activeGeneration.get() != gen) return@setOnVideoSizeChangedListener
                    if (w > 0 && h > 0) {
                        streamVideoWidth = w
                        streamVideoHeight = h
                        onResolutionChanged?.invoke(w, h)
                    }
                }

                setOnInfoListener { _, what, _ ->
                    if (activeGeneration.get() != gen) return@setOnInfoListener false
                    when (what) {
                        MediaPlayer.MEDIA_INFO_BUFFERING_START -> onBufferingChanged?.invoke(true)
                        MediaPlayer.MEDIA_INFO_BUFFERING_END,
                        MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START -> onBufferingChanged?.invoke(false)
                    }
                    false
                }

                setOnCompletionListener {
                    if (activeGeneration.get() != gen) return@setOnCompletionListener
                    onPlayingChanged?.invoke(false)
                    onEnded?.invoke()
                }

                setOnErrorListener { _, what, extra ->
                    if (activeGeneration.get() != gen) return@setOnErrorListener true
                    isPrepared = false
                    onBufferingChanged?.invoke(false)
                    onPlayingChanged?.invoke(false)
                    onError?.invoke("System Player Error ($what/$extra)")
                    true
                }

                prepareAsync()
            }
            mediaPlayer = mp
        } catch (t: Throwable) {
            isPrepared = false
            onBufferingChanged?.invoke(false)
            onPlayingChanged?.invoke(false)
            onError?.invoke(t.localizedMessage ?: "System Player failed to start")
        }
    }

    internal fun attachSurface(holder: SurfaceHolder) {
        surfaceHolder = holder
        val mp = mediaPlayer
        if (mp != null) {
            runCatching { mp.setDisplay(holder) }
        } else if (currentUrl.isNotBlank()) {
            createAndPrepare(currentUrl, holder)
        }
    }

    internal fun detachSurface() {
        surfaceHolder = null
        runCatching { mediaPlayer?.setDisplay(null) }
    }

    fun play(
        url: String,
        seekMs: Long = 0L,
        userAgent: String = PlexoPlayerFactory.UA_IPTV_SMARTERS,
    ) {
        currentUrl = url
        currentUserAgent = userAgent.ifBlank { PlexoPlayerFactory.UA_IPTV_SMARTERS }
        resumeSeekMs = seekMs.coerceAtLeast(0L)
        val holder = surfaceHolder
        if (holder != null && url.isNotBlank()) {
            createAndPrepare(url, holder)
        }
    }

    fun pause() {
        val mp = mediaPlayer ?: return
        runCatching {
            if (isPrepared && mp.isPlaying) {
                mp.pause()
                onPlayingChanged?.invoke(false)
            }
        }
    }

    fun resume() {
        val mp = mediaPlayer
        if (mp != null) {
            runCatching {
                if (isPrepared && !mp.isPlaying) {
                    mp.start()
                    onPlayingChanged?.invoke(true)
                }
            }
        } else if (currentUrl.isNotBlank()) {
            surfaceHolder?.let { createAndPrepare(currentUrl, it) }
        }
    }

    fun togglePlayPause(): Boolean {
        val mp = mediaPlayer ?: return false
        val currentlyPlaying = runCatching { isPrepared && mp.isPlaying }.getOrDefault(false)
        return if (currentlyPlaying) {
            pause()
            false
        } else {
            resume()
            true
        }
    }

    fun seekTo(positionMs: Long) {
        val target = positionMs.coerceAtLeast(0L)
        val mp = mediaPlayer
        if (mp != null && isPrepared) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    mp.seekTo(target, MediaPlayer.SEEK_CLOSEST)
                } else {
                    mp.seekTo(target.toInt())
                }
            }
        } else {
            resumeSeekMs = target
        }
    }

    fun seekBy(deltaMs: Long) {
        val mp = mediaPlayer ?: return
        if (!isPrepared) return
        val duration = runCatching { mp.duration.toLong() }.getOrDefault(0L)
        val current = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
        val target = if (duration > 0L) (current + deltaMs).coerceIn(0L, duration) else (current + deltaMs).coerceAtLeast(0L)
        seekTo(target)
    }

    fun setSpeed(speed: Float) {
        requestedSpeed = speed.coerceIn(0.25f, 3.0f)
        mediaPlayer?.let { applySpeedInternal(it) }
    }

    private fun applySpeedInternal(mp: MediaPlayer) {
        if (!isPrepared || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        runCatching {
            val wasPlaying = mp.isPlaying
            val params = mp.playbackParams
            params.speed = requestedSpeed
            mp.playbackParams = params
            if (!wasPlaying && mp.isPlaying) {
                mp.pause()
            }
        }
    }

    fun setMuted(muted: Boolean) {
        requestedMuted = muted
        mediaPlayer?.let { applyVolumeInternal(it) }
    }

    private fun applyVolumeInternal(mp: MediaPlayer) {
        val v = if (requestedMuted) 0f else 1f
        runCatching { mp.setVolume(v, v) }
    }

    fun isPlaying(): Boolean = runCatching { isPrepared && mediaPlayer?.isPlaying == true }.getOrDefault(false)

    fun currentPositionMs(): Long = runCatching {
        if (isPrepared) mediaPlayer?.currentPosition?.toLong()?.coerceAtLeast(0L) ?: 0L else 0L
    }.getOrDefault(0L)

    fun durationMs(): Long = runCatching {
        if (isPrepared) mediaPlayer?.duration?.toLong()?.coerceAtLeast(0L) ?: 0L else 0L
    }.getOrDefault(0L)

    fun getAudioTracks(): List<Pair<Int, String>> {
        val mp = mediaPlayer ?: return emptyList()
        if (!isPrepared) return emptyList()
        return runCatching {
            mp.trackInfo.mapIndexedNotNull { idx, info ->
                if (info.trackType == MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_AUDIO) {
                    val lang = info.language?.takeIf { it.isNotBlank() && it != "und" } ?: "Track ${idx + 1}"
                    idx to lang
                } else null
            }
        }.getOrDefault(emptyList())
    }

    fun getSubtitleTracks(): List<Pair<Int, String>> {
        val mp = mediaPlayer ?: return emptyList()
        if (!isPrepared) return emptyList()
        return runCatching {
            mp.trackInfo.mapIndexedNotNull { idx, info ->
                val isSub = info.trackType == MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_TIMEDTEXT ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                        info.trackType == MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_SUBTITLE)
                if (isSub) {
                    val lang = info.language?.takeIf { it.isNotBlank() && it != "und" } ?: "Sub ${idx + 1}"
                    idx to lang
                } else null
            }
        }.getOrDefault(emptyList())
    }

    fun selectTrack(trackIndex: Int) {
        val mp = mediaPlayer ?: return
        if (isPrepared && trackIndex >= 0) {
            runCatching { mp.selectTrack(trackIndex) }
        }
    }

    fun disableSubtitles() {
        val mp = mediaPlayer ?: return
        if (!isPrepared) return
        runCatching {
            val selectedSub = mp.getSelectedTrack(MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_TIMEDTEXT)
            if (selectedSub >= 0) mp.deselectTrack(selectedSub)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val selectedSub2 = mp.getSelectedTrack(MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_SUBTITLE)
                if (selectedSub2 >= 0) mp.deselectTrack(selectedSub2)
            }
        }
    }

    suspend fun runPositionLoop() {
        while (true) {
            val mp = mediaPlayer
            if (mp != null && isPrepared) {
                val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                val dur = runCatching { mp.duration.toLong() }.getOrDefault(0L)
                onPositionUpdate?.invoke(pos.coerceAtLeast(0L), dur.coerceAtLeast(0L))
            }
            delay(500L)
        }
    }

    private fun releasePlayerOnly() {
        activeGeneration.incrementAndGet()
        val oldMp = mediaPlayer
        mediaPlayer = null
        isPrepared = false
        if (oldMp != null) {
            runCatching {
                oldMp.setOnPreparedListener(null)
                oldMp.setOnVideoSizeChangedListener(null)
                oldMp.setOnInfoListener(null)
                oldMp.setOnCompletionListener(null)
                oldMp.setOnErrorListener(null)
                oldMp.setDisplay(null)
            }
            Thread({
                runCatching { oldMp.stop() }
                runCatching { oldMp.release() }
            }, "PlexoSysPlayerRelease").apply {
                isDaemon = true
                start()
            }
        }
    }

    fun release() {
        surfaceHolder = null
        mainHandler.removeCallbacksAndMessages(null)
        releasePlayerOnly()
    }
}

@OptIn(UnstableApi::class)
@Composable
fun SystemVideoSurface(
    handle: SystemPlaybackHandle,
    resizeMode: Int,
    modifier: Modifier = Modifier,
) {
    val holderCallback = remember(handle) {
        object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                handle.attachSurface(holder)
            }

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                handle.attachSurface(holder)
            }

            override fun surfaceDestroyed(holder: SurfaceHolder) {
                handle.detachSurface()
            }
        }
    }

    AndroidView(
        factory = { ctx ->
            FrameLayout(ctx).apply {
                val sv = SurfaceView(ctx).apply {
                    holder.addCallback(holderCallback)
                }
                addView(
                    sv,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        android.view.Gravity.CENTER,
                    )
                )
            }
        },
        update = { container ->
            val sv = container.getChildAt(0) as? SurfaceView ?: return@AndroidView
            val scale = when (resizeMode) {
                AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> 1.24f
                AspectRatioFrameLayout.RESIZE_MODE_FILL -> 1.0f
                else -> 1.0f
            }
            sv.scaleX = scale
            sv.scaleY = scale
        },
        modifier = modifier,
    )
}
