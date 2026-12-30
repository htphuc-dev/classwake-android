package com.example.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.ClassWakeDatabase
import com.example.data.local.ReminderConfigEntity
import com.example.data.local.WakeProfileEntity
import com.example.data.util.SimpleDate
import com.example.domain.ReminderKind
import com.example.domain.ReminderPlanEngine

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val kindName = inputData.getString(ReminderScheduler.INPUT_KIND) ?: return Result.success()
        val kind = runCatching { ReminderKind.valueOf(kindName) }.getOrNull() ?: return Result.success()
        val targetDate = inputData.getString(ReminderScheduler.INPUT_TARGET_DATE_ISO)
            ?.let { SimpleDate.parseIso(it) }
            ?: SimpleDate.today()

        // Guard against stale delayed workers from earlier days
        val today = SimpleDate.today()
        if (targetDate != today) {
            ReminderScheduler.syncReminders(applicationContext)
            return Result.success()
        }

        val db = ClassWakeDatabase.getInstance(applicationContext)
        val config = db.reminderConfigDao().get() ?: ReminderConfigEntity()
        val hasPerm = ReminderNotifications.hasNotificationPermission(applicationContext)

        val decision = ReminderPlanEngine.evaluateAtFireTime(
            fireDate = today,
            requestedKind = kind,
            config = config,
            hasNotificationPermission = hasPerm,
            semester = db.semesterConfigDao().get() ?: ClassWakeDatabase.defaultSemesterConfig(today),
            campuses = db.campusDao().getAll(),
            classes = db.timetableClassDao().getAll(),
            holidays = db.holidayDao().getAll(),
            makeups = db.makeupClassDao().getAll(),
            wakeProfile = db.wakeProfileDao().get() ?: WakeProfileEntity(),
            alarmOverrides = db.alarmOverrideDao().getAll(),
            checklists = db.subjectChecklistDao().getAll(),
        )

        if (decision.shouldSend) {
            val shown = ReminderNotifications.show(applicationContext, decision)
            if (shown) {
                val iso = today.toIsoString()
                val updatedConfig = when (decision.kind) {
                    ReminderKind.EVENING -> config.copy(lastEveningSentDateIso = iso)
                    ReminderKind.WEEKLY -> config.copy(lastWeeklySentDateIso = iso)
                    ReminderKind.MERGED -> config.copy(
                        lastMergedSentDateIso = iso,
                        lastEveningSentDateIso = iso,
                        lastWeeklySentDateIso = iso,
                    )
                }
                db.reminderConfigDao().upsert(updatedConfig)
            }
        }

        // Always re-queue next upcoming reminder run
        ReminderScheduler.syncReminders(applicationContext)
        return Result.success()
    }
}
