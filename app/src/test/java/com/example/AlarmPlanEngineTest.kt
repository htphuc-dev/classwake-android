package com.example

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
import com.example.domain.AlarmPlanEngine
import com.example.domain.PlannedAlarmStatus
import com.example.domain.SuppressionScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class AlarmPlanEngineTest {

    private val tzUtc: TimeZone = TimeZone.getTimeZone("UTC")
    private val campusMain = CampusEntity(id = 1, name = "Cơ sở 1", commuteMinutes = 20)
    private val campusTwo = CampusEntity(id = 2, name = "Cơ sở 2", commuteMinutes = 35)
    private val campuses = listOf(campusMain, campusTwo)

    private val semester = SemesterConfigEntity(
        id = 1,
        name = "HK1",
        startDateIso = "2026-09-07", // Monday (Week 1 - Odd)
        endDateIso = "2026-12-27",
        weekAnchorDateIso = "2026-09-07",
        anchorWeekNumber = 1,
    )

    private val profileEnabled = WakeProfileEntity(
        id = 1,
        prepMinutes = 45,
        defaultCommuteMinutes = 20,
        safetyBufferMinutes = 10,
        autoAlarmEnabled = true,
    )

    private val profileDisabled = profileEnabled.copy(autoAlarmEnabled = false)

    private val monday = SimpleDate.parseIso("2026-09-07")!!
    private val sundayBefore = SimpleDate.parseIso("2026-09-06")!!
    private val nowBeforeMonday = AlarmPlanEngine.toEpochMillis(sundayBefore, 12 * 60, tzUtc)

    @Test
    fun `wake calculation crosses midnight into previous day`() {
        val wake = AlarmPlanEngine.calculateWakeDateTime(
            classDate = monday,
            firstStartMinutes = 30, // 00:30
            totalLeadMinutes = 75, // 1h15m
        )
        assertEquals(sundayBefore, wake.date)
        assertEquals("23:15", wake.timeText)
        assertEquals(-1, wake.dayOffsetFromClass)

        val sameDay = AlarmPlanEngine.calculateWakeDateTime(
            classDate = monday,
            firstStartMinutes = 7 * 60 + 30, // 07:30
            totalLeadMinutes = 75,
        )
        assertEquals(monday, sameDay.date)
        assertEquals("06:15", sameDay.timeText)
        assertEquals(0, sameDay.dayOffsetFromClass)
    }

    @Test
    fun `grouped session creates single alarm with deterministic requestCode`() {
        val classes = listOf(
            TimetableClassEntity(1, "Giải tích", 0, "07:30", "09:00", "A101", campusId = 1),
            TimetableClassEntity(2, "Vật lý", 0, "09:45", "11:15", "A102", campusId = 1), // 45m gap -> merged
            TimetableClassEntity(3, "Lập trình", 0, "13:00", "14:30", "B201", campusId = 1), // 105m gap -> split
        )

        val plan1 = AlarmPlanEngine.buildSyncPlan(
            fromDate = monday,
            horizonDays = 1,
            nowEpochMillis = nowBeforeMonday,
            timeZone = tzUtc,
            semester = semester,
            campuses = campuses,
            classes = classes,
            holidays = emptyList(),
            makeupClasses = emptyList(),
            wakeProfile = profileEnabled,
            overrides = emptyList(),
            suppressions = emptyList(),
            existingSnoozes = emptyList(),
            hasExactAlarmPermission = true,
        )
        val plan2 = AlarmPlanEngine.buildSyncPlan(
            fromDate = monday,
            horizonDays = 1,
            nowEpochMillis = nowBeforeMonday,
            timeZone = tzUtc,
            semester = semester,
            campuses = campuses,
            classes = classes,
            holidays = emptyList(),
            makeupClasses = emptyList(),
            wakeProfile = profileEnabled,
            overrides = emptyList(),
            suppressions = emptyList(),
            existingSnoozes = emptyList(),
            hasExactAlarmPermission = true,
        )

        assertEquals(2, plan1.plannedAlarms.size)
        assertEquals(2, plan1.toSchedule.size)
        assertEquals("06:15", plan1.plannedAlarms[0].wakeTime)
        assertEquals("11:45", plan1.plannedAlarms[1].wakeTime)
        assertEquals(plan1.plannedAlarms[0].alarmKey, plan2.plannedAlarms[0].alarmKey)
        assertEquals(plan1.plannedAlarms[0].requestCode, plan2.plannedAlarms[0].requestCode)
        assertTrue(plan1.plannedAlarms[0].requestCode > 0)
    }

    @Test
    fun `holiday cancels regular alarm while confirmed makeup class takes priority`() {
        val classes = listOf(
            TimetableClassEntity(1, "Toán", 0, "07:30", "09:00", "A1", campusId = 1),
        )
        val holidays = listOf(
            HolidayEntity(1, "Nghỉ lễ", "2026-09-07", "2026-09-07"),
        )
        val makeups = listOf(
            MakeupClassEntity(1, "Học bù đã xác nhận", "2026-09-07", "09:00", "11:00", "C1", campusId = 2, isConfirmed = true),
            MakeupClassEntity(2, "Học bù chưa xác nhận", "2026-09-07", "14:00", "16:00", "C2", campusId = 2, isConfirmed = false),
        )

        val plan = AlarmPlanEngine.buildSyncPlan(
            fromDate = monday,
            horizonDays = 1,
            nowEpochMillis = nowBeforeMonday,
            timeZone = tzUtc,
            semester = semester,
            campuses = campuses,
            classes = classes,
            holidays = holidays,
            makeupClasses = makeups,
            wakeProfile = profileEnabled,
            overrides = emptyList(),
            suppressions = emptyList(),
            existingSnoozes = emptyList(),
            hasExactAlarmPermission = true,
        )

        assertEquals(1, plan.plannedAlarms.size)
        val alarm = plan.plannedAlarms.single()
        assertEquals("Học bù đã xác nhận", alarm.group.occurrences.single().subject)
        // 09:00 - (45 + 35 + 10 = 90m) = 07:30
        assertEquals("07:30", alarm.wakeTime)
        assertEquals(PlannedAlarmStatus.SCHEDULED, alarm.status)
    }

    @Test
    fun `suppression supports single date only and recurring across semester`() {
        val classes = listOf(
            TimetableClassEntity(1, "Cấu trúc DL", 0, "08:00", "09:30", "A1", campusId = 1),
        )
        val singleKey = AlarmPlanEngine.buildSingleSuppressionKey("2026-09-07", 1, "08:00")
        val singleSup = AlarmSuppressionEntity(
            suppressionKey = singleKey,
            scope = SuppressionScope.SINGLE_DATE.name,
            dateIso = "2026-09-07",
            campusId = 1,
            firstStartTime = "08:00",
        )

        val singlePlan = AlarmPlanEngine.buildSyncPlan(
            fromDate = monday,
            horizonDays = 15,
            nowEpochMillis = nowBeforeMonday,
            timeZone = tzUtc,
            semester = semester,
            campuses = campuses,
            classes = classes,
            holidays = emptyList(),
            makeupClasses = emptyList(),
            wakeProfile = profileEnabled,
            overrides = emptyList(),
            suppressions = listOf(singleSup),
            existingSnoozes = emptyList(),
            hasExactAlarmPermission = true,
        )
        assertEquals(PlannedAlarmStatus.SUPPRESSED_DATE, singlePlan.plannedAlarms[0].status)
        assertEquals(PlannedAlarmStatus.SCHEDULED, singlePlan.plannedAlarms[1].status)
        assertEquals(PlannedAlarmStatus.SCHEDULED, singlePlan.plannedAlarms[2].status)

        val recurringKey = AlarmPlanEngine.buildRecurringSuppressionKey(0, 1, "08:00")
        val recurringSup = AlarmSuppressionEntity(
            suppressionKey = recurringKey,
            scope = SuppressionScope.RECURRING_SEMESTER.name,
            weekdayOrder = 0,
            campusId = 1,
            firstStartTime = "08:00",
        )

        val recurringPlan = AlarmPlanEngine.buildSyncPlan(
            fromDate = monday,
            horizonDays = 15,
            nowEpochMillis = nowBeforeMonday,
            timeZone = tzUtc,
            semester = semester,
            campuses = campuses,
            classes = classes,
            holidays = emptyList(),
            makeupClasses = emptyList(),
            wakeProfile = profileEnabled,
            overrides = emptyList(),
            suppressions = listOf(recurringSup),
            existingSnoozes = emptyList(),
            hasExactAlarmPermission = true,
        )
        assertTrue(recurringPlan.plannedAlarms.all { it.status == PlannedAlarmStatus.SUPPRESSED_SEMESTER })
        assertTrue(recurringPlan.toSchedule.isEmpty())
    }

    @Test
    fun `manual override kept when unchanged and cleared when class campus or profile changes`() {
        val baseClass = TimetableClassEntity(1, "Cơ sở dữ liệu", 0, "08:00", "09:30", "A1", campusId = 1)
        val initialPlan = AlarmPlanEngine.buildSyncPlan(
            fromDate = monday,
            horizonDays = 1,
            nowEpochMillis = nowBeforeMonday,
            timeZone = tzUtc,
            semester = semester,
            campuses = campuses,
            classes = listOf(baseClass),
            holidays = emptyList(),
            makeupClasses = emptyList(),
            wakeProfile = profileEnabled,
            overrides = emptyList(),
            suppressions = emptyList(),
            existingSnoozes = emptyList(),
            hasExactAlarmPermission = true,
        )
        val initialAlarm = initialPlan.plannedAlarms.single()
        val manualOverride = AlarmOverrideEntity(
            alarmKey = initialAlarm.alarmKey,
            sourceFingerprint = initialAlarm.sourceFingerprint,
            customPrepMinutes = 30,
            manualWakeDateIso = "2026-09-07",
            manualWakeTime = "06:00",
        )

        // 1. Source unchanged -> override kept
        val keptPlan = AlarmPlanEngine.buildSyncPlan(
            fromDate = monday,
            horizonDays = 1,
            nowEpochMillis = nowBeforeMonday,
            timeZone = tzUtc,
            semester = semester,
            campuses = campuses,
            classes = listOf(baseClass),
            holidays = emptyList(),
            makeupClasses = emptyList(),
            wakeProfile = profileEnabled,
            overrides = listOf(manualOverride),
            suppressions = emptyList(),
            existingSnoozes = emptyList(),
            hasExactAlarmPermission = true,
        )
        val kept = keptPlan.plannedAlarms.single()
        assertTrue(kept.hasManualWakeTime)
        assertTrue(kept.hasCustomLeadTime)
        assertEquals("06:00", kept.wakeTime)
        assertTrue(keptPlan.invalidatedOverrideKeys.isEmpty())

        // 2. Campus commute changed -> override invalidated & recalculated
        val changedCampus = listOf(campusMain.copy(commuteMinutes = 30), campusTwo)
        val campusChangedPlan = AlarmPlanEngine.buildSyncPlan(
            fromDate = monday,
            horizonDays = 1,
            nowEpochMillis = nowBeforeMonday,
            timeZone = tzUtc,
            semester = semester,
            campuses = changedCampus,
            classes = listOf(baseClass),
            holidays = emptyList(),
            makeupClasses = emptyList(),
            wakeProfile = profileEnabled,
            overrides = listOf(manualOverride),
            suppressions = emptyList(),
            existingSnoozes = emptyList(),
            hasExactAlarmPermission = true,
        )
        val afterCampus = campusChangedPlan.plannedAlarms.single()
        assertFalse(afterCampus.hasManualWakeTime)
        assertTrue(afterCampus.overrideInvalidated)
        assertEquals(listOf(initialAlarm.alarmKey), campusChangedPlan.invalidatedOverrideKeys)
        assertTrue(campusChangedPlan.invalidatedOverrideLabels.isNotEmpty())
        // 08:00 - (45 + 30 + 10 = 85m) = 06:35
        assertEquals("06:35", afterCampus.wakeTime)

        // 3. Global wake profile changed -> override invalidated & recalculated
        val changedProfile = profileEnabled.copy(prepMinutes = 60)
        val profileChangedPlan = AlarmPlanEngine.buildSyncPlan(
            fromDate = monday,
            horizonDays = 1,
            nowEpochMillis = nowBeforeMonday,
            timeZone = tzUtc,
            semester = semester,
            campuses = campuses,
            classes = listOf(baseClass),
            holidays = emptyList(),
            makeupClasses = emptyList(),
            wakeProfile = changedProfile,
            overrides = listOf(manualOverride),
            suppressions = emptyList(),
            existingSnoozes = emptyList(),
            hasExactAlarmPermission = true,
        )
        val afterProfile = profileChangedPlan.plannedAlarms.single()
        assertFalse(afterProfile.hasManualWakeTime)
        assertEquals(listOf(initialAlarm.alarmKey), profileChangedPlan.invalidatedOverrideKeys)
        // 08:00 - (60 + 20 + 10 = 90m) = 06:30
        assertEquals("06:30", afterProfile.wakeTime)

        // 4. Class room changed (same start time / alarmKey) -> override invalidated
        val changedClass = baseClass.copy(room = "D405")
        val classChangedPlan = AlarmPlanEngine.buildSyncPlan(
            fromDate = monday,
            horizonDays = 1,
            nowEpochMillis = nowBeforeMonday,
            timeZone = tzUtc,
            semester = semester,
            campuses = campuses,
            classes = listOf(changedClass),
            holidays = emptyList(),
            makeupClasses = emptyList(),
            wakeProfile = profileEnabled,
            overrides = listOf(manualOverride),
            suppressions = emptyList(),
            existingSnoozes = emptyList(),
            hasExactAlarmPermission = true,
        )
        assertEquals(listOf(initialAlarm.alarmKey), classChangedPlan.invalidatedOverrideKeys)
        assertFalse(classChangedPlan.plannedAlarms.single().hasManualWakeTime)
        assertEquals("06:45", classChangedPlan.plannedAlarms.single().wakeTime)
    }

    @Test
    fun `past alarm skipped and disabled or missing permission status reflected`() {
        val classes = listOf(
            TimetableClassEntity(1, "Sáng", 0, "07:30", "09:00", "A1", campusId = 1), // wake 06:15
            TimetableClassEntity(2, "Chiều", 0, "14:00", "15:30", "A2", campusId = 1), // wake 12:45
        )
        val mondayAt0900 = AlarmPlanEngine.toEpochMillis(monday, 9 * 60, tzUtc)

        val pastPlan = AlarmPlanEngine.buildSyncPlan(
            fromDate = monday,
            horizonDays = 1,
            nowEpochMillis = mondayAt0900,
            timeZone = tzUtc,
            semester = semester,
            campuses = campuses,
            classes = classes,
            holidays = emptyList(),
            makeupClasses = emptyList(),
            wakeProfile = profileEnabled,
            overrides = emptyList(),
            suppressions = emptyList(),
            existingSnoozes = emptyList(),
            hasExactAlarmPermission = true,
        )
        assertEquals(1, pastPlan.skippedPastCount)
        assertEquals(PlannedAlarmStatus.SKIPPED_PAST, pastPlan.plannedAlarms[0].status)
        assertEquals(PlannedAlarmStatus.SCHEDULED, pastPlan.plannedAlarms[1].status)
        assertEquals(1, pastPlan.toSchedule.size)

        val disabledPlan = AlarmPlanEngine.buildSyncPlan(
            fromDate = monday,
            horizonDays = 1,
            nowEpochMillis = nowBeforeMonday,
            timeZone = tzUtc,
            semester = semester,
            campuses = campuses,
            classes = classes,
            holidays = emptyList(),
            makeupClasses = emptyList(),
            wakeProfile = profileDisabled,
            overrides = emptyList(),
            suppressions = emptyList(),
            existingSnoozes = emptyList(),
            hasExactAlarmPermission = true,
        )
        assertTrue(disabledPlan.plannedAlarms.all { it.status == PlannedAlarmStatus.DISABLED_GLOBAL })
        assertTrue(disabledPlan.toSchedule.isEmpty())

        val missingPermPlan = AlarmPlanEngine.buildSyncPlan(
            fromDate = monday,
            horizonDays = 1,
            nowEpochMillis = nowBeforeMonday,
            timeZone = tzUtc,
            semester = semester,
            campuses = campuses,
            classes = classes,
            holidays = emptyList(),
            makeupClasses = emptyList(),
            wakeProfile = profileEnabled,
            overrides = emptyList(),
            suppressions = emptyList(),
            existingSnoozes = emptyList(),
            hasExactAlarmPermission = false,
        )
        assertTrue(missingPermPlan.plannedAlarms.all { it.status == PlannedAlarmStatus.MISSING_PERMISSION })
        assertTrue(missingPermPlan.toSchedule.isEmpty())
    }

    @Test
    fun `snooze limits and stale snooze cancellation work correctly`() {
        assertTrue(AlarmPlanEngine.canSnooze(0))
        assertTrue(AlarmPlanEngine.canSnooze(1))
        assertTrue(AlarmPlanEngine.canSnooze(2))
        assertFalse(AlarmPlanEngine.canSnooze(3))

        val baseNow = 1_700_000_000_000L
        assertEquals(baseNow + 5 * 60_000L, AlarmPlanEngine.computeSnoozeTriggerMillis(baseNow))

        val baseClass = TimetableClassEntity(1, "AI", 0, "08:00", "09:30", "A1", campusId = 1)
        val initialPlan = AlarmPlanEngine.buildSyncPlan(
            fromDate = monday,
            horizonDays = 1,
            nowEpochMillis = nowBeforeMonday,
            timeZone = tzUtc,
            semester = semester,
            campuses = campuses,
            classes = listOf(baseClass),
            holidays = emptyList(),
            makeupClasses = emptyList(),
            wakeProfile = profileEnabled,
            overrides = emptyList(),
            suppressions = emptyList(),
            existingSnoozes = emptyList(),
            hasExactAlarmPermission = true,
        )
        val parent = initialPlan.plannedAlarms.single()
        val activeSnooze = ScheduledAlarmEntity(
            alarmKey = AlarmPlanEngine.buildSnoozeKey(parent.alarmKey),
            requestCode = 999,
            triggerEpochMillis = nowBeforeMonday + 300_000L,
            sourceFingerprint = parent.sourceFingerprint,
            isSnooze = true,
            snoozeCount = 1,
            parentAlarmKey = parent.alarmKey,
            title = "AI",
            subtitle = "Cơ sở 1",
            classDateIso = "2026-09-07",
            wakeDateIso = "2026-09-07",
            wakeTime = "06:50",
            campusName = "Cơ sở 1",
        )

        // Matching parent & auto-alarm enabled -> keep snooze
        val keepPlan = AlarmPlanEngine.buildSyncPlan(
            fromDate = monday,
            horizonDays = 1,
            nowEpochMillis = nowBeforeMonday,
            timeZone = tzUtc,
            semester = semester,
            campuses = campuses,
            classes = listOf(baseClass),
            holidays = emptyList(),
            makeupClasses = emptyList(),
            wakeProfile = profileEnabled,
            overrides = emptyList(),
            suppressions = emptyList(),
            existingSnoozes = listOf(activeSnooze),
            hasExactAlarmPermission = true,
        )
        assertTrue(keepPlan.snoozeKeysToCancel.isEmpty())

        // Schedule changed -> cancel stale snooze
        val changedClassPlan = AlarmPlanEngine.buildSyncPlan(
            fromDate = monday,
            horizonDays = 1,
            nowEpochMillis = nowBeforeMonday,
            timeZone = tzUtc,
            semester = semester,
            campuses = campuses,
            classes = listOf(baseClass.copy(room = "Z999")),
            holidays = emptyList(),
            makeupClasses = emptyList(),
            wakeProfile = profileEnabled,
            overrides = emptyList(),
            suppressions = emptyList(),
            existingSnoozes = listOf(activeSnooze),
            hasExactAlarmPermission = true,
        )
        assertEquals(listOf(activeSnooze.alarmKey), changedClassPlan.snoozeKeysToCancel)

        // Global auto-alarm turned OFF -> cancel snooze
        val offPlan = AlarmPlanEngine.buildSyncPlan(
            fromDate = monday,
            horizonDays = 1,
            nowEpochMillis = nowBeforeMonday,
            timeZone = tzUtc,
            semester = semester,
            campuses = campuses,
            classes = listOf(baseClass),
            holidays = emptyList(),
            makeupClasses = emptyList(),
            wakeProfile = profileDisabled,
            overrides = emptyList(),
            suppressions = emptyList(),
            existingSnoozes = listOf(activeSnooze),
            hasExactAlarmPermission = true,
        )
        assertEquals(listOf(activeSnooze.alarmKey), offPlan.snoozeKeysToCancel)
    }
}
