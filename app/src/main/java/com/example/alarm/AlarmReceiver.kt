package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.ClassWakeApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_ALARM_TRIGGER) return

        val alarmKey = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_KEY) ?: return
        val requestCode = intent.getIntExtra(AlarmScheduler.EXTRA_REQUEST_CODE, 0)
        val title = intent.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: "Báo thức ClassWake"
        val subtitle = intent.getStringExtra(AlarmScheduler.EXTRA_SUBTITLE).orEmpty()
        val fingerprint = intent.getStringExtra(AlarmScheduler.EXTRA_SOURCE_FINGERPRINT).orEmpty()
        val snoozeCount = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, 0)
        val parentKey = intent.getStringExtra(AlarmScheduler.EXTRA_PARENT_ALARM_KEY) ?: alarmKey
        val campusName = intent.getStringExtra(AlarmScheduler.EXTRA_CAMPUS_NAME).orEmpty()
        val wakeTime = intent.getStringExtra(AlarmScheduler.EXTRA_WAKE_TIME).orEmpty()

        val pendingResult = goAsync()
        val app = context.applicationContext as ClassWakeApplication
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = app.container.timetableRepository
                val valid = app.container.alarmScheduler.isTriggerValid(alarmKey, fingerprint)
                repo.deleteScheduledAlarm(alarmKey)
                if (!valid) return@launch

                val serviceIntent = Intent(context, AlarmPlaybackService::class.java).apply {
                    action = AlarmPlaybackService.ACTION_START_RINGING
                    putExtra(AlarmScheduler.EXTRA_ALARM_KEY, alarmKey)
                    putExtra(AlarmScheduler.EXTRA_REQUEST_CODE, requestCode)
                    putExtra(AlarmScheduler.EXTRA_TITLE, title)
                    putExtra(AlarmScheduler.EXTRA_SUBTITLE, subtitle)
                    putExtra(AlarmScheduler.EXTRA_SOURCE_FINGERPRINT, fingerprint)
                    putExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, snoozeCount)
                    putExtra(AlarmScheduler.EXTRA_PARENT_ALARM_KEY, parentKey)
                    putExtra(AlarmScheduler.EXTRA_CAMPUS_NAME, campusName)
                    putExtra(AlarmScheduler.EXTRA_WAKE_TIME, wakeTime)
                }
                ContextCompat.startForegroundService(context, serviceIntent)
                app.container.alarmScheduler.syncAlarms()
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_ALARM_TRIGGER = "com.classwake.app.ACTION_ALARM_TRIGGER"
    }
}
