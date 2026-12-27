package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class PlexoNotificationHelper(private val context: Context) {
    fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelId = context.getString(R.string.notification_channel_id)
            val name = context.getString(R.string.notification_channel_name)
            val desc = context.getString(R.string.notification_channel_desc)
            val channel = NotificationChannel(channelId, name, NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = desc
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    fun hasPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postNewReleaseNotification(title: String, body: String, notificationId: Int = 1001) {
        ensureChannel()
        if (!hasPermission()) return
        val channelId = context.getString(R.string.notification_channel_id)
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_plexo)
            .setColor(0xFFFF2E63.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun postAdminMessageNotification(
        title: String,
        body: String,
        isArabic: Boolean,
        notificationId: Int = 2001,
    ) {
        val adminChannelId = "plexo_admin_messages"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(adminChannelId) == null) {
                val chName = if (isArabic) "رسائل وإشعارات الإدارة" else "Admin Messages & Alerts"
                val ch = NotificationChannel(adminChannelId, chName, NotificationManager.IMPORTANCE_HIGH).apply {
                    description = if (isArabic) "إشعارات مباشرة مرسلة من لوحة التحكم" else "Direct alerts sent from the Control Panel"
                }
                nm.createNotificationChannel(ch)
            }
        }
        if (!hasPermission()) return
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                notificationId,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
        val notification = NotificationCompat.Builder(context, adminChannelId)
            .setSmallIcon(R.drawable.ic_stat_plexo)
            .setColor(0xFFFF2E63.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .apply {
                if (pendingIntent != null) setContentIntent(pendingIntent)
            }
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun postLatestAdditionNotification(
        mediaId: String,
        title: String,
        body: String,
        isArabic: Boolean,
        posterBitmap: Bitmap? = null,
        largeIconBitmap: Bitmap? = null,
        notificationId: Int = 3001,
    ) {
        val channelId = "plexo_latest_additions"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(channelId) == null) {
                val chName = if (isArabic) "أحدث الإضافات" else "Latest Additions"
                val ch = NotificationChannel(channelId, chName, NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = if (isArabic) {
                        "إشعارات أحدث الأفلام والمسلسلات المضافة على السيرفر"
                    } else {
                        "Rich alerts for newly added movies and series on your server"
                    }
                }
                nm.createNotificationChannel(ch)
            }
        }
        if (!hasPermission()) return
        val deepLinkUri = Uri.parse(com.example.tv.PlexoTvChannelPublisher.buildMediaDeepLinkUri(mediaId))
        val launchIntent = Intent(Intent.ACTION_VIEW, deepLinkUri, context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val style = if (posterBitmap != null) {
            NotificationCompat.BigPictureStyle()
                .bigPicture(posterBitmap)
                .bigLargeIcon(null as Bitmap?)
                .setSummaryText(body)
        } else {
            NotificationCompat.BigTextStyle().bigText(body)
        }
        val collapsedIcon = largeIconBitmap ?: posterBitmap
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_plexo)
            .setColor(0xFFFF2E63.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(style)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .apply {
                if (collapsedIcon != null) setLargeIcon(collapsedIcon)
            }
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun scheduleProgramReminder(
        programId: String,
        channelTitle: String,
        programTitle: String,
        startTimeMs: Long,
        isArabic: Boolean,
    ) {
        ensureChannel()
        val requestCode = programId.hashCode()
        val intent = Intent(context, EpgReminderReceiver::class.java).apply {
            putExtra(EpgReminderReceiver.EXTRA_CHANNEL_TITLE, channelTitle)
            putExtra(EpgReminderReceiver.EXTRA_PROGRAM_TITLE, programTitle)
            putExtra(EpgReminderReceiver.EXTRA_IS_ARABIC, isArabic)
            putExtra(EpgReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val triggerAt = (startTimeMs - 120_000L).coerceAtLeast(System.currentTimeMillis() + 5_000L)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        runCatching {
            alarmManager?.set(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    fun cancelProgramReminder(programId: String) {
        val requestCode = programId.hashCode()
        val intent = Intent(context, EpgReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pending != null) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            runCatching { alarmManager?.cancel(pending) }
            pending.cancel()
        }
    }
}
