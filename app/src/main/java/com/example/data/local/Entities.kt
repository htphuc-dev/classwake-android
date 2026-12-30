package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "campuses")
data class CampusEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val address: String = "",
    val commuteMinutes: Int = 20,
)

@Entity(tableName = "semester_config")
data class SemesterConfigEntity(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val startDateIso: String,
    val endDateIso: String,
    val weekAnchorDateIso: String,
    val anchorWeekNumber: Int = 1,
)

@Entity(tableName = "wake_profile")
data class WakeProfileEntity(
    @PrimaryKey val id: Int = 1,
    val prepMinutes: Int = 45,
    val defaultCommuteMinutes: Int = 20,
    val safetyBufferMinutes: Int = 10,
    val themeMode: String = "SYSTEM",
    /** Auto-alarm defaults to OFF until user explicitly consents. */
    val autoAlarmEnabled: Boolean = false,
    /** Whether dismissing an alarm requires solving a math challenge. */
    val mathChallengeEnabled: Boolean = false,
)

@Entity(
    tableName = "timetable_classes",
    foreignKeys = [
        ForeignKey(
            entity = CampusEntity::class,
            parentColumns = ["id"],
            childColumns = ["campusId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index(value = ["campusId"])],
)
data class TimetableClassEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    /** 0 = Monday .. 6 = Sunday */
    val weekdayOrder: Int,
    /** "HH:mm" */
    val startTime: String,
    /** "HH:mm" */
    val endTime: String,
    val room: String,
    val lecturer: String = "",
    /** LECTURE, LAB, SEMINAR */
    val sessionType: String = "LECTURE",
    /** WEEKLY, ODD, EVEN */
    val weekRule: String = "WEEKLY",
    val campusId: Long,
    val startDateIso: String? = null,
    val endDateIso: String? = null,
    val note: String = "",
)

@Entity(tableName = "holidays")
data class HolidayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val startDateIso: String,
    val endDateIso: String,
    val note: String = "",
)

@Entity(
    tableName = "makeup_classes",
    foreignKeys = [
        ForeignKey(
            entity = CampusEntity::class,
            parentColumns = ["id"],
            childColumns = ["campusId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index(value = ["campusId"])],
)
data class MakeupClassEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val dateIso: String,
    val startTime: String,
    val endTime: String,
    val room: String,
    val lecturer: String = "",
    val sessionType: String = "LECTURE",
    val campusId: Long,
    val replacesDateIso: String? = null,
    val isConfirmed: Boolean = false,
    val note: String = "",
)

/**
 * Per-session-group personal lead time overrides and optional one-time manual wake time.
 * Bound to [sourceFingerprint]; when underlying schedule, campus, or global wake profile
 * changes, manual wake override is cleared and recalculated automatically.
 */
@Entity(tableName = "alarm_overrides")
data class AlarmOverrideEntity(
    @PrimaryKey val alarmKey: String,
    val sourceFingerprint: String,
    val customPrepMinutes: Int? = null,
    val customCommuteMinutes: Int? = null,
    val customBufferMinutes: Int? = null,
    val manualWakeDateIso: String? = null,
    val manualWakeTime: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

/**
 * Tracks muted sessions: either a single specific date (`SINGLE_DATE`) or
 * recurring across the entire semester (`RECURRING_SEMESTER`).
 */
@Entity(tableName = "alarm_suppressions")
data class AlarmSuppressionEntity(
    @PrimaryKey val suppressionKey: String,
    /** SINGLE_DATE or RECURRING_SEMESTER */
    val scope: String,
    /** For SINGLE_DATE: "YYYY-MM-DD" */
    val dateIso: String? = null,
    /** For RECURRING_SEMESTER: 0..6 */
    val weekdayOrder: Int? = null,
    val campusId: Long,
    /** For RECURRING_SEMESTER: matching first start time "HH:mm" */
    val firstStartTime: String? = null,
    val label: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
)

/**
 * Persists currently scheduled AlarmManager alarms so stale alarms can always be
 * cancelled deterministically across edits, holidays, boots, and timezone changes.
 */
@Entity(tableName = "scheduled_alarms")
data class ScheduledAlarmEntity(
    @PrimaryKey val alarmKey: String,
    val requestCode: Int,
    val triggerEpochMillis: Long,
    val sourceFingerprint: String,
    val isSnooze: Boolean = false,
    val snoozeCount: Int = 0,
    val parentAlarmKey: String? = null,
    val title: String,
    val subtitle: String,
    val classDateIso: String,
    val wakeDateIso: String,
    val wakeTime: String,
    val campusName: String,
)

/**
 * Local configuration and deduplication state for non-exact schedule reminders.
 */
@Entity(tableName = "reminder_config")
data class ReminderConfigEntity(
    @PrimaryKey val id: Int = 1,
    val eveningEnabled: Boolean = true,
    /** "HH:mm" default 21:00 */
    val eveningTime: String = "21:00",
    val weeklyEnabled: Boolean = true,
    /** "HH:mm" on Sunday default 20:00 */
    val weeklyTime: String = "20:00",
    val lastEveningSentDateIso: String? = null,
    val lastWeeklySentDateIso: String? = null,
    val lastMergedSentDateIso: String? = null,
)

/**
 * User-editable packing/bring checklist items associated with a subject name.
 */
@Entity(tableName = "subject_checklists")
data class SubjectChecklistEntity(
    @PrimaryKey val subjectKey: String,
    val subjectDisplayName: String,
    /** Items stored separated by newlines */
    val itemsNewline: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    fun itemList(): List<String> =
        itemsNewline.lines().map { it.trim() }.filter { it.isNotEmpty() }
}
