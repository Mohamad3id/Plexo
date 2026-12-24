package com.example.tv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.tvprovider.media.tv.TvContractCompat
import java.util.Locale

/**
 * Triggered by Google TV / Android TV launcher right after installation so the
 * "Latest Additions • Plexo" home-screen row is registered immediately.
 */
class InitializeTvChannelReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != TvContractCompat.ACTION_INITIALIZE_PROGRAMS) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val isArabic = Locale.getDefault().language.equals("ar", ignoreCase = true)
        Thread({
            try {
                PlexoTvChannelPublisher.ensureDefaultChannelExists(appContext, isArabic)
            } finally {
                pendingResult.finish()
            }
        }, "plexo-init-tv-channel").start()
    }
}
