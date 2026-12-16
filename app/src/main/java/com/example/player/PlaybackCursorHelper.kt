package com.example.player

enum class PlayerBackAction {
    DISMISS_EXIT_DIALOG,
    CLOSE_SHEET,
    HIDE_CONTROLS,
    REQUEST_EXIT,
}

/**
 * Deterministic back navigation order inside the player:
 * 1. Dismiss exit dialog if open.
 * 2. Close any open modal/side sheet (quality, speed, EPG, channel list, etc.).
 * 3. Dismiss the player control overlay if visible (1st Back during playback).
 * 4. Request playback exit / show exit confirmation (2nd Back when controls are hidden).
 */
fun resolvePlayerBackAction(
    showExitConfirmDialog: Boolean,
    hasActiveSheet: Boolean,
    showControls: Boolean,
): PlayerBackAction = when {
    showExitConfirmDialog -> PlayerBackAction.DISMISS_EXIT_DIALOG
    hasActiveSheet -> PlayerBackAction.CLOSE_SHEET
    showControls -> PlayerBackAction.HIDE_CONTROLS
    else -> PlayerBackAction.REQUEST_EXIT
}

fun computeSeekTargetMs(
    currentPosMs: Long,
    deltaMs: Long,
    durationMs: Long,
): Long {
    val raw = (currentPosMs + deltaMs).coerceAtLeast(0L)
    return if (durationMs > 0L) raw.coerceAtMost(durationMs) else raw
}

/**
 * Computes progressive seek step when holding D-pad Left/Right or scrubbing the cursor bar.
 * - Quick seek (`baseStepMs = 10_000L`): 10s -> 30s -> 1m -> 3m.
 * - Scrubber cursor seek (`baseStepMs = 60_000L`): 1m -> 2m -> 5m -> 10m.
 */
fun resolveProgressiveSeekDeltaMs(
    direction: Int,
    repeatCount: Int,
    baseStepMs: Long = 10_000L,
): Long {
    val sign = if (direction >= 0) 1L else -1L
    val magnitude = if (baseStepMs >= 60_000L) {
        when {
            repeatCount >= 14 -> 600_000L // 10 min
            repeatCount >= 7 -> 300_000L  // 5 min
            repeatCount >= 3 -> 120_000L  // 2 min
            else -> 60_000L               // 1 min
        }
    } else {
        when {
            repeatCount >= 15 -> 180_000L // 3 min
            repeatCount >= 7 -> 60_000L   // 1 min
            repeatCount >= 3 -> 30_000L   // 30s
            else -> baseStepMs            // 10s
        }
    }
    return sign * magnitude
}

fun formatSeekDeltaBadge(deltaMs: Long, isArabic: Boolean): String {
    val forward = deltaMs >= 0L
    val absSec = (kotlin.math.abs(deltaMs) / 1000L).coerceAtLeast(1L)
    val arrow = if (forward) "⟳ +" else "⟲ -"
    return if (absSec >= 60L) {
        val mins = absSec / 60L
        if (isArabic) {
            val unit = if (mins == 1L) "دقيقة" else if (mins in 2L..10L) "دقائق" else "دقيقة"
            "$arrow$mins $unit"
        } else {
            "${arrow}${mins}m"
        }
    } else {
        if (isArabic) "$arrow$absSec ثانية" else "${arrow}${absSec}s"
    }
}

enum class PlaybackEndedAction {
    AUTO_RECONNECT_LIVE,
    PLAY_NEXT_EPISODE,
    CLOSE_PLAYER,
}

/**
 * Preserves VOD playback/seek position across all retry attempts and fallback engines
 * so seeking or re-buffering never silently resets playback back to 0:00.
 */
fun resolveVodResumePositionMs(
    isLive: Boolean,
    configResumeMs: Long,
    currentPosMs: Long,
    pendingSeekTargetMs: Long?,
): Long {
    if (isLive) return 0L
    return maxOf(
        configResumeMs.coerceAtLeast(0L),
        currentPosMs.coerceAtLeast(0L),
        (pendingSeekTargetMs ?: 0L).coerceAtLeast(0L),
    )
}

/**
 * Prevents stale asynchronous player position readings (e.g. 0ms while re-buffering right after a scrub)
 * from overwriting the user's requested seek target before the player actually seeks there.
 */
fun shouldAcceptPolledPositionMs(
    reportedPosMs: Long,
    pendingSeekTargetMs: Long?,
    msSinceSeekRequested: Long,
    gracePeriodMs: Long = 2_800L,
): Boolean {
    val target = pendingSeekTargetMs ?: return true
    if (msSinceSeekRequested > gracePeriodMs) return true
    return kotlin.math.abs(reportedPosMs - target) <= 4_500L
}

fun resolvePlaybackEndedAction(
    isLive: Boolean,
    liveReconnectCount: Int,
    hasNextEpisodeUrl: Boolean,
    nextEpisodeDismissed: Boolean,
    hasNextEpisodeHandler: Boolean,
): PlaybackEndedAction = when {
    isLive && liveReconnectCount < 5 -> PlaybackEndedAction.AUTO_RECONNECT_LIVE
    !isLive && hasNextEpisodeUrl && !nextEpisodeDismissed && hasNextEpisodeHandler -> PlaybackEndedAction.PLAY_NEXT_EPISODE
    else -> PlaybackEndedAction.CLOSE_PLAYER
}
