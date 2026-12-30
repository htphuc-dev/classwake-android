package com.example.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.ReminderFireDecision
import com.example.domain.ReminderKind

object ReminderNotifications {
    const val CHANNEL_ID = "classwake_reminders"
    const val EXTRA_REMINDER_TARGET = "extra_reminder_target"
    const val EXTRA_REMINDER_DATE_ISO = "extra_reminder_date_iso"

    private const val NOTIF_ID_EVENING = 2001
    private const val NOTIF_ID_WEEKLY = 2002
    private const val NOTIF_ID_MERGED = 2003

    private const val REQ_CODE_EVENING = 2101
    private const val REQ_CODE_WEEKLY = 2102
    private const val REQ_CODE_MERGED_PRIMARY = 2103
    private const val REQ_CODE_MERGED_TOMORROW = 2104

    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_reminders_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notif_channel_reminders_desc)
        }
        manager.createNotificationChannel(channel)
    }

    fun show(context: Context, decision: ReminderFireDecision): Boolean {
        if (!decision.shouldSend) return false
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val notificationManager = NotificationManagerCompat.from(context)

        // Cancel sibling IDs when posting a merged reminder to avoid duplicate alerts.
        val notificationId = when (decision.kind) {
            ReminderKind.EVENING -> NOTIF_ID_EVENING
            ReminderKind.WEEKLY -> NOTIF_ID_WEEKLY
            ReminderKind.MERGED -> {
                notificationManager.cancel(NOTIF_ID_EVENING)
                notificationManager.cancel(NOTIF_ID_WEEKLY)
                NOTIF_ID_MERGED
            }
        }

        val primaryRequestCode = when (decision.kind) {
            ReminderKind.EVENING -> REQ_CODE_EVENING
            ReminderKind.WEEKLY -> REQ_CODE_WEEKLY
            ReminderKind.MERGED -> REQ_CODE_MERGED_PRIMARY
        }

        val primaryIntent = buildNavigationIntent(
            context = context,
            target = decision.primaryTarget,
            dateIso = decision.primaryDateIso,
        )
        val primaryPending = PendingIntent.getActivity(
            context,
            primaryRequestCode,
            primaryIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(decision.title)
            .setContentText(decision.body.lineSequence().firstOrNull().orEmpty())
            .setStyle(NotificationCompat.BigTextStyle().bigText(decision.body))
            .setContentIntent(primaryPending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setOnlyAlertOnce(true)

        decision.repeatRange?.let { range ->
            val repeatIntent = Intent(context, RepeatTimetableReceiver::class.java).apply {
                action = RepeatTimetableReceiver.ACTION_REPEAT
                putExtra(RepeatTimetableReceiver.EXTRA_START, range.start.toIsoString())
                putExtra(RepeatTimetableReceiver.EXTRA_END, range.end.toIsoString())
            }
            val repeatPending = PendingIntent.getBroadcast(
                context, 2201, repeatIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, context.getString(R.string.reminder_keep_next_week), repeatPending)
        }

        val secondaryTarget = decision.secondaryTarget
        val secondaryDateIso = decision.secondaryDateIso
        if (secondaryTarget != null && secondaryDateIso != null) {
            val secondaryIntent = buildNavigationIntent(
                context = context,
                target = secondaryTarget,
                dateIso = secondaryDateIso,
            )
            val secondaryPending = PendingIntent.getActivity(
                context,
                REQ_CODE_MERGED_TOMORROW,
                secondaryIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(
                0,
                context.getString(R.string.reminder_action_view_tomorrow),
                secondaryPending,
            )
        }

        return try {
            notificationManager.notify(notificationId, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelAll(context: Context) {
        val manager = NotificationManagerCompat.from(context)
        manager.cancel(NOTIF_ID_EVENING)
        manager.cancel(NOTIF_ID_WEEKLY)
        manager.cancel(NOTIF_ID_MERGED)
    }

    fun buildNavigationIntent(
        context: Context,
        target: String,
        dateIso: String,
    ): Intent {
        return Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_REMINDER_TARGET, target)
            putExtra(EXTRA_REMINDER_DATE_ISO, dateIso)
        }
    }
}
