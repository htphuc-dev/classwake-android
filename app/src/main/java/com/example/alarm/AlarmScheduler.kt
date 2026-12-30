package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.local.ScheduledAlarmEntity
import com.example.data.repository.TimetableRepository
import com.example.data.util.SimpleDate
import com.example.domain.AlarmPlanEngine
import com.example.domain.AlarmSyncPlan
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.Calendar

data class AlarmSyncReport(
    val plan: AlarmSyncPlan,
    val scheduledCount: Int,
    val cancelledCount: Int,
    val hasExactAlarmPermission: Boolean,
    val autoAlarmEnabled: Boolean,
)

class AlarmScheduler(
    private val context: Context,
    private val repository: TimetableRepository,
) {
    private val syncMutex = Mutex()
    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    suspend fun syncAlarms(
        nowEpochMillis: Long = System.currentTimeMillis(),
        today: SimpleDate = SimpleDate.today(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): AlarmSyncReport = syncMutex.withLock {
        val campuses = repository.getCampusesSnapshot()
        val semester = repository.getSemesterSnapshot()
        val wakeProfile = repository.getWakeProfileSnapshot()
        configureDailyRefresh(wakeProfile.autoAlarmEnabled)
        val classes = repository.getClassesSnapshot()
        val holidays = repository.getHolidaysSnapshot()
        val makeups = repository.getMakeupsSnapshot()
        val overrides = repository.getOverridesSnapshot()
        val suppressions = repository.getSuppressionsSnapshot()
        val existingAll = repository.getScheduledAlarmsSnapshot()
        val existingSnoozes = existingAll.filter { it.isSnooze }
        val hasExactPermission = AlarmPermissionHelper.canScheduleExactAlarms(context)

        val plan = AlarmPlanEngine.buildSyncPlan(
            fromDate = today,
            horizonDays = AlarmPlanEngine.DEFAULT_SYNC_HORIZON_DAYS,
            nowEpochMillis = nowEpochMillis,
            timeZone = timeZone,
            semester = semester,
            campuses = campuses,
            classes = classes,
            holidays = holidays,
            makeupClasses = makeups,
            wakeProfile = wakeProfile,
            overrides = overrides,
            suppressions = suppressions,
            existingSnoozes = existingSnoozes,
            hasExactAlarmPermission = hasExactPermission,
        )

        // Drop invalidated manual overrides so fresh recalculated times apply.
        plan.invalidatedOverrideKeys.forEach { key ->
            repository.deleteAlarmOverride(key)
        }

        val desiredRegular = plan.toSchedule.map { AlarmPlanEngine.toScheduledEntity(it) }
        val desiredKeys = desiredRegular.map { it.alarmKey }.toSet()
        val snoozeCancelSet = plan.snoozeKeysToCancel.toSet()

        var cancelledCount = 0
        existingAll.forEach { existing ->
            val shouldCancel = when {
                existing.isSnooze -> existing.alarmKey in snoozeCancelSet || !wakeProfile.autoAlarmEnabled
                else -> !wakeProfile.autoAlarmEnabled || !hasExactPermission || existing.alarmKey !in desiredKeys
            }
            if (shouldCancel) {
                cancelPlatformAlarm(existing.requestCode, existing.alarmKey)
                repository.deleteScheduledAlarm(existing.alarmKey)
                cancelledCount++
            }
        }

        var scheduledCount = 0
        if (wakeProfile.autoAlarmEnabled && hasExactPermission) {
            desiredRegular.forEach { entity ->
                val ok = setPlatformAlarm(entity)
                if (ok) {
                    repository.upsertScheduledAlarm(entity)
                    scheduledCount++
                }
            }
        }

        AlarmSyncReport(
            plan = plan,
            scheduledCount = scheduledCount,
            cancelledCount = cancelledCount,
            hasExactAlarmPermission = hasExactPermission,
            autoAlarmEnabled = wakeProfile.autoAlarmEnabled,
        )
    }

    suspend fun scheduleSnooze(
        parentAlarmKey: String,
        sourceFingerprint: String,
        currentSnoozeCount: Int,
        title: String,
        subtitle: String,
        campusName: String,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): Boolean = syncMutex.withLock {
        if (!AlarmPlanEngine.canSnooze(currentSnoozeCount)) return@withLock false
        val wakeProfile = repository.getWakeProfileSnapshot()
        if (!wakeProfile.autoAlarmEnabled) return@withLock false
        if (!AlarmPermissionHelper.canScheduleExactAlarms(context)) return@withLock false

        val triggerMillis = AlarmPlanEngine.computeSnoozeTriggerMillis(nowEpochMillis)
        val nextSnoozeCount = currentSnoozeCount + 1
        val snoozeKey = AlarmPlanEngine.buildSnoozeKey(parentAlarmKey)
        val timeText = SimpleDateFormat("HH:mm", Locale.US).format(Date(triggerMillis))
        val dateIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(triggerMillis))

        val entity = ScheduledAlarmEntity(
            alarmKey = snoozeKey,
            requestCode = AlarmPlanEngine.stableRequestCode(snoozeKey),
            triggerEpochMillis = triggerMillis,
            sourceFingerprint = sourceFingerprint,
            isSnooze = true,
            snoozeCount = nextSnoozeCount,
            parentAlarmKey = parentAlarmKey,
            title = title,
            subtitle = subtitle,
            classDateIso = parentAlarmKey.split('|').getOrNull(1) ?: dateIso,
            wakeDateIso = dateIso,
            wakeTime = timeText,
            campusName = campusName,
        )

        val ok = setPlatformAlarm(entity)
        if (ok) {
            repository.upsertScheduledAlarm(entity)
        }
        ok
    }

    suspend fun cancelAllAlarms(): Int = syncMutex.withLock {
        configureDailyRefresh(false)
        val existingAll = repository.getScheduledAlarmsSnapshot()
        existingAll.forEach { cancelPlatformAlarm(it.requestCode, it.alarmKey) }
        repository.clearScheduledAlarms()
        existingAll.size
    }

    // Refresh the rolling scheduling window even when the app is not opened.
    // This maintenance alarm is inexact. Class alarms remain exact.
    private fun configureDailyRefresh(enabled: Boolean) {
        val am = alarmManager ?: return
        val intent = Intent(context, BootAndTimeChangeReceiver::class.java)
            .setAction(ACTION_REFRESH)
        val pending = PendingIntent.getBroadcast(
            context, REFRESH_REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (!enabled) {
            am.cancel(pending)
            return
        }
        val next = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 3)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, next, AlarmManager.INTERVAL_DAY, pending)
    }

    suspend fun isTriggerValid(alarmKey: String, fingerprint: String): Boolean {
        val record = repository.getScheduledAlarmsSnapshot().firstOrNull { it.alarmKey == alarmKey }
            ?: return false
        if (record.sourceFingerprint != fingerprint) return false
        val date = SimpleDate.parseIso(record.classDateIso) ?: return false
        val profile = repository.getWakeProfileSnapshot()
        if (!profile.autoAlarmEnabled || !AlarmPermissionHelper.canScheduleExactAlarms(context)) return false
        val plan = AlarmPlanEngine.buildSyncPlan(
            fromDate = date,
            horizonDays = 1,
            nowEpochMillis = System.currentTimeMillis(),
            semester = repository.getSemesterSnapshot(),
            campuses = repository.getCampusesSnapshot(),
            classes = repository.getClassesSnapshot(),
            holidays = repository.getHolidaysSnapshot(),
            makeupClasses = repository.getMakeupsSnapshot(),
            wakeProfile = profile,
            overrides = repository.getOverridesSnapshot(),
            suppressions = repository.getSuppressionsSnapshot(),
            existingSnoozes = emptyList(),
            hasExactAlarmPermission = true,
        )
        val parentKey = if (record.isSnooze) record.parentAlarmKey else record.alarmKey
        val parent = plan.plannedAlarms.firstOrNull { it.alarmKey == parentKey } ?: return false
        if (parent.isSuppressed || parent.sourceFingerprint != fingerprint) return false
        return record.isSnooze || parent.triggerEpochMillis == record.triggerEpochMillis
    }

    private fun setPlatformAlarm(entity: ScheduledAlarmEntity): Boolean {
        val am = alarmManager ?: return false
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_TRIGGER
            putExtra(EXTRA_ALARM_KEY, entity.alarmKey)
            putExtra(EXTRA_REQUEST_CODE, entity.requestCode)
            putExtra(EXTRA_TITLE, entity.title)
            putExtra(EXTRA_SUBTITLE, entity.subtitle)
            putExtra(EXTRA_SOURCE_FINGERPRINT, entity.sourceFingerprint)
            putExtra(EXTRA_IS_SNOOZE, entity.isSnooze)
            putExtra(EXTRA_SNOOZE_COUNT, entity.snoozeCount)
            putExtra(EXTRA_PARENT_ALARM_KEY, entity.parentAlarmKey ?: entity.alarmKey)
            putExtra(EXTRA_CAMPUS_NAME, entity.campusName)
            putExtra(EXTRA_WAKE_TIME, entity.wakeTime)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            entity.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val showIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            entity.requestCode,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                return false
            }
            val info = AlarmManager.AlarmClockInfo(entity.triggerEpochMillis, showPendingIntent)
            am.setAlarmClock(info, pendingIntent)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun cancelPlatformAlarm(requestCode: Int, alarmKey: String) {
        val am = alarmManager ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_TRIGGER
            putExtra(EXTRA_ALARM_KEY, alarmKey)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pendingIntent != null) {
            am.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.classwake.app.ACTION_REFRESH_ALARMS"
        private const val REFRESH_REQUEST_CODE = 7102
        const val EXTRA_ALARM_KEY = "extra_alarm_key"
        const val EXTRA_REQUEST_CODE = "extra_request_code"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_SUBTITLE = "extra_subtitle"
        const val EXTRA_SOURCE_FINGERPRINT = "extra_source_fingerprint"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
        const val EXTRA_SNOOZE_COUNT = "extra_snooze_count"
        const val EXTRA_PARENT_ALARM_KEY = "extra_parent_alarm_key"
        const val EXTRA_CAMPUS_NAME = "extra_campus_name"
        const val EXTRA_WAKE_TIME = "extra_wake_time"
    }
}
