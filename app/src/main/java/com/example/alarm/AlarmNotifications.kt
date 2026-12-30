package com.example.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.R

object AlarmNotifications {
    const val CHANNEL_RINGING = "classwake_ringing"
    const val CHANNEL_MISSED = "classwake_missed"
    const val NOTIFICATION_ID_RINGING = 7101
    private const val NOTIFICATION_ID_MISSED_BASE = 7200

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val ringingChannel = NotificationChannel(
            CHANNEL_RINGING,
            context.getString(R.string.notif_channel_ringing_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notif_channel_ringing_desc)
            setSound(null, null) // Audio is managed by AlarmPlaybackService
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val missedChannel = NotificationChannel(
            CHANNEL_MISSED,
            context.getString(R.string.notif_channel_missed_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notif_channel_missed_desc)
        }

        nm.createNotificationChannel(ringingChannel)
        nm.createNotificationChannel(missedChannel)
    }

    fun buildRingingNotification(
        context: Context,
        alarmKey: String,
        title: String,
        subtitle: String,
        snoozeCount: Int,
        sourceFingerprint: String,
        parentAlarmKey: String?,
        campusName: String,
        wakeTime: String,
    ): Notification {
        ensureChannels(context)

        val fullScreenIntent = AlarmRingingActivity.createIntent(
            context = context,
            alarmKey = alarmKey,
            title = title,
            subtitle = subtitle,
            snoozeCount = snoozeCount,
            sourceFingerprint = sourceFingerprint,
            parentAlarmKey = parentAlarmKey,
            campusName = campusName,
            wakeTime = wakeTime,
        )

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            9001,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(context, CHANNEL_RINGING)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(R.string.ringing_notification_title, title))
            .setContentText(subtitle.substringBefore("\n"))
            .setStyle(NotificationCompat.BigTextStyle().bigText(subtitle.substringAfter("\n", subtitle)))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .build()
    }

    fun showMissedAlarmNotification(
        context: Context,
        requestCode: Int,
        title: String,
        subtitle: String,
        wakeTime: String,
    ) {
        if (!AlarmPermissionHelper.hasNotificationPermission(context)) return
        ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val notification = NotificationCompat.Builder(context, CHANNEL_MISSED)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(R.string.notif_missed_title, wakeTime))
            .setContentText(context.getString(R.string.notif_missed_body, title, subtitle))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        nm.notify(NOTIFICATION_ID_MISSED_BASE + (requestCode and 0xFF), notification)
    }
}
