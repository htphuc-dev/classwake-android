package com.example.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.ClassWakeApplication
import com.example.domain.AlarmPlanEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AlarmPlaybackService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var autoStopJob: Job? = null

    private var activeAlarmKey: String = ""
    private var activeRequestCode: Int = 0
    private var activeTitle: String = "Báo thức ClassWake"
    private var activeSubtitle: String = ""
    private var activeFingerprint: String = ""
    private var activeSnoozeCount: Int = 0
    private var activeParentKey: String = ""
    private var activeCampusName: String = ""
    private var activeWakeTime: String = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_RINGING -> {
                activeAlarmKey = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_KEY).orEmpty()
                activeRequestCode = intent.getIntExtra(AlarmScheduler.EXTRA_REQUEST_CODE, 0)
                activeTitle = intent.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: "Báo thức ClassWake"
                activeSubtitle = intent.getStringExtra(AlarmScheduler.EXTRA_SUBTITLE).orEmpty()
                activeFingerprint = intent.getStringExtra(AlarmScheduler.EXTRA_SOURCE_FINGERPRINT).orEmpty()
                activeSnoozeCount = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, 0)
                activeParentKey = intent.getStringExtra(AlarmScheduler.EXTRA_PARENT_ALARM_KEY) ?: activeAlarmKey
                activeCampusName = intent.getStringExtra(AlarmScheduler.EXTRA_CAMPUS_NAME).orEmpty()
                activeWakeTime = intent.getStringExtra(AlarmScheduler.EXTRA_WAKE_TIME).orEmpty()

                val notification = AlarmNotifications.buildRingingNotification(
                    context = this,
                    alarmKey = activeAlarmKey,
                    title = activeTitle,
                    subtitle = activeSubtitle,
                    snoozeCount = activeSnoozeCount,
                    sourceFingerprint = activeFingerprint,
                    parentAlarmKey = activeParentKey,
                    campusName = activeCampusName,
                    wakeTime = activeWakeTime,
                )
                startForeground(AlarmNotifications.NOTIFICATION_ID_RINGING, notification)

                acquireWakeLock()
                startAlarmSound()
                startVibration()
                scheduleAutoStop()

                // Launch ringing UI directly if possible (full-screen notification handles lockscreen).
                try {
                    startActivity(
                        AlarmRingingActivity.createIntent(
                            context = this,
                            alarmKey = activeAlarmKey,
                            title = activeTitle,
                            subtitle = activeSubtitle,
                            snoozeCount = activeSnoozeCount,
                            sourceFingerprint = activeFingerprint,
                            parentAlarmKey = activeParentKey,
                            campusName = activeCampusName,
                            wakeTime = activeWakeTime,
                        ),
                    )
                } catch (_: Exception) {
                    // Fallback relies on full-screen notification
                }
            }

            ACTION_SNOOZE -> {
                val app = application as ClassWakeApplication
                val parentKey = activeParentKey.ifBlank { activeAlarmKey }
                val fingerprint = activeFingerprint
                val count = activeSnoozeCount
                val title = activeTitle
                val subtitle = activeSubtitle
                val campus = activeCampusName

                stopMediaAndVibration()
                autoStopJob?.cancel()
                sendBroadcast(Intent(ACTION_RINGING_ENDED).setPackage(packageName))

                serviceScope.launch(Dispatchers.IO) {
                    app.container.alarmScheduler.scheduleSnooze(
                        parentAlarmKey = parentKey,
                        sourceFingerprint = fingerprint,
                        currentSnoozeCount = count,
                        title = title,
                        subtitle = subtitle,
                        campusName = campus,
                    )
                    stopForegroundAndSelf()
                }
            }

            ACTION_DISMISS, ACTION_EMERGENCY_STOP -> {
                stopAndFinish(sendEndedBroadcast = true)
            }
        }
        return START_NOT_STICKY
    }

    private fun acquireWakeLock() {
        releaseWakeLock()
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "ClassWake:AlarmWakeLock",
            ).apply {
                setReferenceCounted(false)
                acquire(AlarmPlanEngine.AUTO_STOP_TIMEOUT_MILLIS + 60_000L)
            }
        } catch (_: Exception) {
            // Safe ignore on restricted hardware
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {
        } finally {
            wakeLock = null
        }
    }

    private fun startAlarmSound() {
        stopMediaOnly()
        val uri = getSharedPreferences("alarm_audio", MODE_PRIVATE).getString("uri", null)?.let { android.net.Uri.parse(it) }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: return

        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                setDataSource(this@AlarmPlaybackService, uri)
                isLooping = true
                prepare()
                start()
            }
        } catch (_: Exception) {
            stopMediaOnly()
        }
    }

    private fun startVibration() {
        stopVibrationOnly()
        try {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator = vib
            val pattern = longArrayOf(0L, 700L, 500L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vib?.vibrate(pattern, 0)
            }
        } catch (_: Exception) {
            stopVibrationOnly()
        }
    }

    private fun scheduleAutoStop() {
        autoStopJob?.cancel()
        autoStopJob = serviceScope.launch {
            delay(AlarmPlanEngine.AUTO_STOP_TIMEOUT_MILLIS)
            AlarmNotifications.showMissedAlarmNotification(
                context = this@AlarmPlaybackService,
                requestCode = activeRequestCode,
                title = activeTitle,
                subtitle = activeSubtitle,
                wakeTime = activeWakeTime.ifBlank { "--:--" },
            )
            stopAndFinish(sendEndedBroadcast = true)
        }
    }

    private fun stopMediaOnly() {
        try {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
    }

    private fun stopVibrationOnly() {
        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        } finally {
            vibrator = null
        }
    }

    private fun stopMediaAndVibration() {
        stopMediaOnly()
        stopVibrationOnly()
        releaseWakeLock()
    }

    private fun stopAndFinish(sendEndedBroadcast: Boolean) {
        autoStopJob?.cancel()
        stopMediaAndVibration()
        if (sendEndedBroadcast) {
            sendBroadcast(Intent(ACTION_RINGING_ENDED).setPackage(packageName))
        }
        stopForegroundAndSelf()
    }

    private fun stopForegroundAndSelf() {
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
        stopSelf()
    }

    override fun onDestroy() {
        autoStopJob?.cancel()
        stopMediaAndVibration()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_RINGING = "com.classwake.app.ACTION_START_RINGING"
        const val ACTION_DISMISS = "com.classwake.app.ACTION_DISMISS"
        const val ACTION_SNOOZE = "com.classwake.app.ACTION_SNOOZE"
        const val ACTION_EMERGENCY_STOP = "com.classwake.app.ACTION_EMERGENCY_STOP"
        const val ACTION_RINGING_ENDED = "com.classwake.app.ACTION_RINGING_ENDED"

        fun sendAction(context: Context, action: String) {
            val intent = Intent(context, AlarmPlaybackService::class.java).apply {
                this.action = action
            }
            context.startService(intent)
        }
    }
}
