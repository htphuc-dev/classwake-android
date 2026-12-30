package com.example.domain

import com.example.data.local.AlarmOverrideEntity
import com.example.data.local.AlarmSuppressionEntity
import com.example.data.local.CampusEntity
import com.example.data.local.HolidayEntity
import com.example.data.local.MakeupClassEntity
import com.example.data.local.ScheduledAlarmEntity
import com.example.data.local.SemesterConfigEntity
import com.example.data.local.TimetableClassEntity
import com.example.data.local.WakeProfileEntity
import com.example.data.util.SimpleDate
import com.example.data.util.floorDivInt
import com.example.data.util.formatMinutesOfDay
import com.example.data.util.parseMinutesOfDay
import java.security.MessageDigest
import java.util.Calendar
import java.util.TimeZone

enum class SuppressionScope {
    SINGLE_DATE,
    RECURRING_SEMESTER,
}

enum class PlannedAlarmStatus {
    SCHEDULED,
    DISABLED_GLOBAL,
    MISSING_PERMISSION,
    SUPPRESSED_DATE,
    SUPPRESSED_SEMESTER,
    SKIPPED_PAST,
}

data class WakeDateTime(
    val date: SimpleDate,
    val minutesOfDay: Int,
    val timeText: String,
    val dayOffsetFromClass: Int,
)

data class PlannedAlarm(
    val alarmKey: String,
    val requestCode: Int,
    val group: SessionGroup,
    val sourceFingerprint: String,
    val wakeDate: SimpleDate,
    val wakeMinutesOfDay: Int,
    val wakeTime: String,
    val dayOffsetFromClass: Int,
    val triggerEpochMillis: Long,
    val effectivePrepMinutes: Int,
    val effectiveCommuteMinutes: Int,
    val effectiveBufferMinutes: Int,
    val totalLeadMinutes: Int,
    val hasManualWakeTime: Boolean,
    val hasCustomLeadTime: Boolean,
    val overrideInvalidated: Boolean,
    val status: PlannedAlarmStatus,
    val suppressionKey: String?,
) {
    val isActiveToSchedule: Boolean
        get() = status == PlannedAlarmStatus.SCHEDULED

    val isSuppressed: Boolean
        get() = status == PlannedAlarmStatus.SUPPRESSED_DATE ||
            status == PlannedAlarmStatus.SUPPRESSED_SEMESTER
}

data class AlarmSyncPlan(
    val plannedAlarms: List<PlannedAlarm>,
    val toSchedule: List<PlannedAlarm>,
    val invalidatedOverrideKeys: List<String>,
    val invalidatedOverrideLabels: List<String>,
    val skippedPastCount: Int,
    val snoozeKeysToCancel: List<String>,
)

object AlarmPlanEngine {
    const val SNOOZE_DURATION_MINUTES = 5
    const val MAX_SNOOZE_COUNT = 3
    const val AUTO_STOP_TIMEOUT_MILLIS = 3 * 60 * 1000L
    const val EMERGENCY_HOLD_MILLIS = 5_000L
    const val DEFAULT_SYNC_HORIZON_DAYS = 21

    fun buildAlarmKey(group: SessionGroup): String =
        "grp|${group.date.toIsoString()}|${group.campusId}|${group.firstStartTime}"

    fun buildSingleSuppressionKey(dateIso: String, campusId: Long, firstStartTime: String): String =
        "day|$dateIso|$campusId|$firstStartTime"

    fun buildRecurringSuppressionKey(weekdayOrder: Int, campusId: Long, firstStartTime: String): String =
        "week|$weekdayOrder|$campusId|$firstStartTime"

    fun stableRequestCode(alarmKey: String): Int {
        val digest = MessageDigest.getInstance("SHA-256").digest(alarmKey.toByteArray(Charsets.UTF_8))
        val raw = ((digest[0].toInt() and 0xFF) shl 24) or
            ((digest[1].toInt() and 0xFF) shl 16) or
            ((digest[2].toInt() and 0xFF) shl 8) or
            (digest[3].toInt() and 0xFF)
        val positive = raw and 0x7FFFFFFF
        return if (positive == 0) 1 else positive
    }

    fun calculateWakeDateTime(
        classDate: SimpleDate,
        firstStartMinutes: Int,
        totalLeadMinutes: Int,
    ): WakeDateTime {
        val rawMinutes = firstStartMinutes - totalLeadMinutes
        val dayOffset = floorDivInt(rawMinutes.toLong(), 1440L)
        val wrappedMinutes = Math.floorMod(rawMinutes, 1440)
        val wakeDate = classDate.plusDays(dayOffset)
        return WakeDateTime(
            date = wakeDate,
            minutesOfDay = wrappedMinutes,
            timeText = formatMinutesOfDay(wrappedMinutes),
            dayOffsetFromClass = dayOffset,
        )
    }

    fun toEpochMillis(
        date: SimpleDate,
        minutesOfDay: Int,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            clear()
            set(Calendar.YEAR, date.year)
            set(Calendar.MONTH, date.month - 1)
            set(Calendar.DAY_OF_MONTH, date.day)
            set(Calendar.HOUR_OF_DAY, minutesOfDay / 60)
            set(Calendar.MINUTE, minutesOfDay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun computeFingerprint(
        group: SessionGroup,
        wakeProfile: WakeProfileEntity,
    ): String {
        val raw = buildString {
            append(group.date.toIsoString())
            append('|').append(group.campusId)
            append('|').append(group.commuteMinutes)
            append('|').append(wakeProfile.prepMinutes)
            append('|').append(wakeProfile.defaultCommuteMinutes)
            append('|').append(wakeProfile.safetyBufferMinutes)
            group.occurrences.forEach { occ ->
                append(';').append(occ.source.name)
                append(':').append(occ.sourceId)
                append(':').append(occ.startMinutes)
                append(':').append(occ.endMinutes)
                append(':').append(occ.subject)
                append(':').append(occ.room)
            }
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }

    fun canSnooze(currentSnoozeCount: Int): Boolean =
        currentSnoozeCount < MAX_SNOOZE_COUNT

    fun computeSnoozeTriggerMillis(nowEpochMillis: Long): Long =
        nowEpochMillis + SNOOZE_DURATION_MINUTES * 60_000L

    fun buildSnoozeKey(parentAlarmKey: String): String =
        "snooze|$parentAlarmKey"

    fun buildSyncPlan(
        fromDate: SimpleDate,
        horizonDays: Int = DEFAULT_SYNC_HORIZON_DAYS,
        nowEpochMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        semester: SemesterConfigEntity,
        campuses: List<CampusEntity>,
        classes: List<TimetableClassEntity>,
        holidays: List<HolidayEntity>,
        makeupClasses: List<MakeupClassEntity>,
        wakeProfile: WakeProfileEntity,
        overrides: List<AlarmOverrideEntity>,
        suppressions: List<AlarmSuppressionEntity>,
        existingSnoozes: List<ScheduledAlarmEntity>,
        hasExactAlarmPermission: Boolean,
    ): AlarmSyncPlan {
        val days = TimetableEngine.resolveUpcomingDays(
            fromDate = fromDate,
            days = horizonDays,
            semester = semester,
            campuses = campuses,
            classes = classes,
            holidays = holidays,
            makeupClasses = makeupClasses,
            wakeProfile = wakeProfile,
        )

        val overrideMap = overrides.associateBy { it.alarmKey }
        val singleSuppressions = suppressions
            .filter { it.scope == SuppressionScope.SINGLE_DATE.name }
            .associateBy { it.suppressionKey }
        val recurringSuppressions = suppressions
            .filter { it.scope == SuppressionScope.RECURRING_SEMESTER.name }
            .associateBy { it.suppressionKey }

        val planned = mutableListOf<PlannedAlarm>()
        val invalidatedKeys = mutableListOf<String>()
        val invalidatedLabels = mutableListOf<String>()

        days.flatMap { it.groups }.forEach { group ->
            val alarmKey = buildAlarmKey(group)
            val fingerprint = computeFingerprint(group, wakeProfile)
            val existingOverride = overrideMap[alarmKey]

            val overrideMatches = existingOverride != null &&
                existingOverride.sourceFingerprint == fingerprint
            val overrideInvalidated = existingOverride != null && !overrideMatches

            if (overrideInvalidated) {
                invalidatedKeys.add(alarmKey)
                val firstTitle = group.occurrences.firstOrNull()?.subject ?: group.campusName
                invalidatedLabels.add("$firstTitle (${group.date.toShortDisplay()})")
            }

            val appliedOverride = if (overrideMatches) existingOverride else null
            val effPrep = appliedOverride?.customPrepMinutes ?: group.prepMinutes
            val effCommute = appliedOverride?.customCommuteMinutes ?: group.commuteMinutes
            val effBuffer = appliedOverride?.customBufferMinutes ?: group.safetyBufferMinutes
            val effLead = effPrep + effCommute + effBuffer

            val calculatedWake = calculateWakeDateTime(
                classDate = group.date,
                firstStartMinutes = group.firstStartMinutes,
                totalLeadMinutes = effLead,
            )

            val manualDate = appliedOverride?.manualWakeDateIso?.let { SimpleDate.parseIso(it) }
            val manualMin = appliedOverride?.manualWakeTime?.let { parseMinutesOfDay(it) }
            val hasManualTime = manualDate != null && manualMin != null

            val finalWakeDate = if (hasManualTime) manualDate!! else calculatedWake.date
            val finalWakeMin = if (hasManualTime) manualMin!! else calculatedWake.minutesOfDay
            val finalWakeTime = if (hasManualTime) formatMinutesOfDay(manualMin!!) else calculatedWake.timeText
            val finalDayOffset = (finalWakeDate.toEpochDay() - group.date.toEpochDay()).toInt()
            val triggerMillis = toEpochMillis(finalWakeDate, finalWakeMin, timeZone)

            val singleKey = buildSingleSuppressionKey(
                group.date.toIsoString(),
                group.campusId,
                group.firstStartTime,
            )
            val recurringKey = buildRecurringSuppressionKey(
                group.date.weekdayOrder,
                group.campusId,
                group.firstStartTime,
            )
            val matchedSingle = singleSuppressions[singleKey]
            val matchedRecurring = recurringSuppressions[recurringKey]

            val status = when {
                matchedSingle != null -> PlannedAlarmStatus.SUPPRESSED_DATE
                matchedRecurring != null -> PlannedAlarmStatus.SUPPRESSED_SEMESTER
                triggerMillis <= nowEpochMillis -> PlannedAlarmStatus.SKIPPED_PAST
                !wakeProfile.autoAlarmEnabled -> PlannedAlarmStatus.DISABLED_GLOBAL
                !hasExactAlarmPermission -> PlannedAlarmStatus.MISSING_PERMISSION
                else -> PlannedAlarmStatus.SCHEDULED
            }

            planned.add(
                PlannedAlarm(
                    alarmKey = alarmKey,
                    requestCode = stableRequestCode(alarmKey),
                    group = group,
                    sourceFingerprint = fingerprint,
                    wakeDate = finalWakeDate,
                    wakeMinutesOfDay = finalWakeMin,
                    wakeTime = finalWakeTime,
                    dayOffsetFromClass = finalDayOffset,
                    triggerEpochMillis = triggerMillis,
                    effectivePrepMinutes = effPrep,
                    effectiveCommuteMinutes = effCommute,
                    effectiveBufferMinutes = effBuffer,
                    totalLeadMinutes = effLead,
                    hasManualWakeTime = hasManualTime,
                    hasCustomLeadTime = appliedOverride?.let {
                        it.customPrepMinutes != null ||
                            it.customCommuteMinutes != null ||
                            it.customBufferMinutes != null
                    } ?: false,
                    overrideInvalidated = overrideInvalidated,
                    status = status,
                    suppressionKey = matchedSingle?.suppressionKey ?: matchedRecurring?.suppressionKey,
                ),
            )
        }

        val sortedPlanned = planned.sortedBy { it.triggerEpochMillis }
        val plannedByKey = sortedPlanned.associateBy { it.alarmKey }

        // Cancel stale snoozes when auto-alarm is OFF or parent alarm changed/removed/suppressed.
        val snoozeKeysToCancel = existingSnoozes.mapNotNull { snooze ->
            if (!wakeProfile.autoAlarmEnabled) return@mapNotNull snooze.alarmKey
            val parentKey = snooze.parentAlarmKey ?: return@mapNotNull snooze.alarmKey
            val parent = plannedByKey[parentKey]
            when {
                parent == null -> snooze.alarmKey
                parent.isSuppressed -> snooze.alarmKey
                parent.sourceFingerprint != snooze.sourceFingerprint -> snooze.alarmKey
                parent.status == PlannedAlarmStatus.DISABLED_GLOBAL -> snooze.alarmKey
                parent.status == PlannedAlarmStatus.MISSING_PERMISSION -> snooze.alarmKey
                else -> null
            }
        }

        return AlarmSyncPlan(
            plannedAlarms = sortedPlanned,
            toSchedule = sortedPlanned.filter { it.isActiveToSchedule },
            invalidatedOverrideKeys = invalidatedKeys,
            invalidatedOverrideLabels = invalidatedLabels,
            skippedPastCount = sortedPlanned.count { it.status == PlannedAlarmStatus.SKIPPED_PAST },
            snoozeKeysToCancel = snoozeKeysToCancel,
        )
    }

    fun toScheduledEntity(planned: PlannedAlarm): ScheduledAlarmEntity {
        val firstClass = planned.group.occurrences.firstOrNull()
        return ScheduledAlarmEntity(
            alarmKey = planned.alarmKey,
            requestCode = planned.requestCode,
            triggerEpochMillis = planned.triggerEpochMillis,
            sourceFingerprint = planned.sourceFingerprint,
            isSnooze = false,
            snoozeCount = 0,
            parentAlarmKey = null,
            title = firstClass?.subject ?: "Ca học tại ${planned.group.campusName}",
            subtitle = "${planned.group.campusName} • ${planned.group.firstStartTime}–${planned.group.lastEndTime}",
            classDateIso = planned.group.date.toIsoString(),
            wakeDateIso = planned.wakeDate.toIsoString(),
            wakeTime = planned.wakeTime,
            campusName = planned.group.campusName,
        )
    }
}
