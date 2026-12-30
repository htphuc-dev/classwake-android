package com.example.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.ClassWakeApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootAndTimeChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val supported = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
            AlarmScheduler.ACTION_REFRESH,
        )
        if (action !in supported) return

        val pendingResult = goAsync()
        val app = context.applicationContext as ClassWakeApplication
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.container.alarmScheduler.syncAlarms()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
