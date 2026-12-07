package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class EpgReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val channelTitle = intent.getStringExtra(EXTRA_CHANNEL_TITLE).orEmpty()
        val programTitle = intent.getStringExtra(EXTRA_PROGRAM_TITLE).orEmpty()
        val isArabic = intent.getBooleanExtra(EXTRA_IS_ARABIC, true)
        val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 2001)

        if (programTitle.isBlank()) return

        val title = if (isArabic) {
            "تذكير البث المباشر • $channelTitle"
        } else {
            "Live Reminder • $channelTitle"
        }
        val body = if (isArabic) {
            "يبدأ الآن: $programTitle"
        } else {
            "Starting soon: $programTitle"
        }

        PlexoNotificationHelper(context).postNewReleaseNotification(
            title = title,
            body = body,
            notificationId = notifId,
        )
    }

    companion object {
        const val EXTRA_CHANNEL_TITLE = "extra_channel_title"
        const val EXTRA_PROGRAM_TITLE = "extra_program_title"
        const val EXTRA_IS_ARABIC = "extra_is_arabic"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
