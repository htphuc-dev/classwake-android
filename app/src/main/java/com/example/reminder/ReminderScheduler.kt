package com.example.reminder

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.local.ClassWakeDatabase
import com.example.data.util.SimpleDate
import com.example.domain.ReminderKind
import com.example.domain.ReminderPlanEngine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Schedules battery-friendly, non-exact timetable reminders using WorkManager.
 * Does NOT require exact alarm permission and leaves AlarmManager alarm logic untouched.
 */
object ReminderScheduler {
    private const val WORK_EVENING = "classwake_reminder_evening"
    private const val WORK_WEEKLY = "classwake_reminder_weekly"
    private const val WORK_MERGED = "classwake_reminder_merged"

    const val INPUT_KIND = "input_reminder_kind"
    const val INPUT_TARGET_DATE_ISO = "input_target_date_iso"

    private val syncMutex = Mutex()

    suspend fun syncReminders(
        context: Context,
        nowEpochMillis: Long = System.currentTimeMillis(),
        today: SimpleDate = SimpleDate.today(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Int = syncMutex.withLock {
        val appContext = context.applicationContext
        val workManager = WorkManager.getInstance(appContext)
        val db = ClassWakeDatabase.getInstance(appContext)

        val config = db.reminderConfigDao().get() ?: com.example.data.local.ReminderConfigEntity()
        val hasPerm = ReminderNotifications.hasNotificationPermission(appContext)

        val runs = ReminderPlanEngine.planNextReminders(
            today = today,
            nowEpochMillis = nowEpochMillis,
            timeZone = timeZone,
            config = config,
            hasNotificationPermission = hasPerm,
            semester = db.semesterConfigDao().get() ?: ClassWakeDatabase.defaultSemesterConfig(today),
            campuses = db.campusDao().getAll(),
            classes = db.timetableClassDao().getAll(),
            holidays = db.holidayDao().getAll(),
            makeups = db.makeupClassDao().getAll(),
            wakeProfile = db.wakeProfileDao().get() ?: com.example.data.local.WakeProfileEntity(),
        )

        val activeNames = runs.map { workNameFor(it.kind) }.toSet()
        listOf(WORK_EVENING, WORK_WEEKLY, WORK_MERGED).forEach { name ->
            if (name !in activeNames) {
                workManager.cancelUniqueWork(name)
            }
        }

        runs.forEach { run ->
            val input = Data.Builder()
                .putString(INPUT_KIND, run.kind.name)
                .putString(INPUT_TARGET_DATE_ISO, run.triggerDate.toIsoString())
                .build()

            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(run.delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(input)
                .addTag("classwake_reminder")
                .build()

            workManager.enqueueUniqueWork(
                workNameFor(run.kind),
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }

        runs.size
    }

    fun cancelAll(context: Context) {
        val wm = WorkManager.getInstance(context.applicationContext)
        wm.cancelUniqueWork(WORK_EVENING)
        wm.cancelUniqueWork(WORK_WEEKLY)
        wm.cancelUniqueWork(WORK_MERGED)
        ReminderNotifications.cancelAll(context.applicationContext)
    }

    private fun workNameFor(kind: ReminderKind): String = when (kind) {
        ReminderKind.EVENING -> WORK_EVENING
        ReminderKind.WEEKLY -> WORK_WEEKLY
        ReminderKind.MERGED -> WORK_MERGED
    }
}
