package com.example

import com.example.data.local.AlarmOverrideEntity
import com.example.data.local.CampusEntity
import com.example.data.local.HolidayEntity
import com.example.data.local.MakeupClassEntity
import com.example.data.local.ReminderConfigEntity
import com.example.data.local.SemesterConfigEntity
import com.example.data.local.SubjectChecklistEntity
import com.example.data.local.TimetableClassEntity
import com.example.data.local.WakeProfileEntity
import com.example.data.util.SimpleDate
import com.example.domain.AlarmPlanEngine
import com.example.domain.ReminderKind
import com.example.domain.ReminderPlanEngine
import com.example.domain.TimetableEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class ReminderPlanEngineTest {

    private val tzUtc: TimeZone = TimeZone.getTimeZone("UTC")
    private val campusMain = CampusEntity(id = 1, name = "Cơ sở 1", commuteMinutes = 20)
    private val campuses = listOf(campusMain)

    private val semester = SemesterConfigEntity(
        id = 1,
        name = "HK1 2026-2027",
        startDateIso = "2026-09-07", // Monday (Week 1 - Odd)
        endDateIso = "2026-12-27",
        weekAnchorDateIso = "2026-09-07",
        anchorWeekNumber = 1,
    )

    private val profile = WakeProfileEntity(
        id = 1,
        prepMinutes = 45,
        defaultCommuteMinutes = 20,
        safetyBufferMinutes = 10,
        autoAlarmEnabled = false,
    )

    private val sunday = SimpleDate.parseIso("2026-09-06")!! // weekdayOrder = 6
    private val monday = SimpleDate.parseIso("2026-09-07")!! // weekdayOrder = 0
    private val tuesday = SimpleDate.parseIso("2026-09-08")!! // weekdayOrder = 1

    private val mondayClass = TimetableClassEntity(
        id = 1,
        subject = "Lập trình Android",
        weekdayOrder = 0,
        startTime = "07:30",
        endTime = "09:30",
        room = "B204",
        campusId = 1,
    )

    private val checklistAndroid = SubjectChecklistEntity(
        subjectKey = ReminderPlanEngine.normalizeSubjectKey("Lập trình Android"),
        subjectDisplayName = "Lập trình Android",
        itemsNewline = "Laptop & sạc\nThẻ sinh viên",
    )

    @Test
    fun `evening reminder sends when tomorrow has classes and includes details and checklist`() {
        val config = ReminderConfigEntity(eveningEnabled = true, eveningTime = "21:00", weeklyEnabled = false)

        val decision = ReminderPlanEngine.evaluateAtFireTime(
            fireDate = sunday,
            requestedKind = ReminderKind.EVENING,
            config = config,
            hasNotificationPermission = true,
            semester = semester,
            campuses = campuses,
            classes = listOf(mondayClass),
            holidays = emptyList(),
            makeups = emptyList(),
            wakeProfile = profile,
            alarmOverrides = emptyList(),
            checklists = listOf(checklistAndroid),
        )

        assertTrue(decision.shouldSend)
        assertEquals(ReminderKind.EVENING, decision.kind)
        assertEquals(ReminderPlanEngine.TARGET_TOMORROW, decision.primaryTarget)
        assertEquals(monday.toIsoString(), decision.primaryDateIso)
        assertNull(decision.secondaryTarget)
        assertTrue(decision.body.contains("06:15")) // 07:30 - (45+20+10) = 06:15
        assertTrue(decision.body.contains("Lập trình Android"))
        assertTrue(decision.body.contains("07:30–09:30"))
        assertTrue(decision.body.contains("B204"))
        assertTrue(decision.body.contains("Laptop & sạc"))
        assertTrue(decision.body.contains("Thẻ sinh viên"))
    }

    @Test
    fun `evening reminder respects matching manual alarm override wake time`() {
        val daySchedule = TimetableEngine.resolveDaySchedule(
            date = monday,
            semester = semester,
            campuses = campuses,
            classes = listOf(mondayClass),
            holidays = emptyList(),
            makeupClasses = emptyList(),
            wakeProfile = profile,
        )
        val group = daySchedule.groups.first()
        val alarmOverride = AlarmOverrideEntity(
            alarmKey = AlarmPlanEngine.buildAlarmKey(group),
            sourceFingerprint = AlarmPlanEngine.computeFingerprint(group, profile),
            manualWakeDateIso = monday.toIsoString(),
            manualWakeTime = "05:55",
        )

        val decision = ReminderPlanEngine.evaluateAtFireTime(
            fireDate = sunday,
            requestedKind = ReminderKind.EVENING,
            config = ReminderConfigEntity(eveningEnabled = true, weeklyEnabled = false),
            hasNotificationPermission = true,
            semester = semester,
            campuses = campuses,
            classes = listOf(mondayClass),
            holidays = emptyList(),
            makeups = emptyList(),
            wakeProfile = profile,
            alarmOverrides = listOf(alarmOverride),
            checklists = emptyList(),
        )

        assertTrue(decision.shouldSend)
        assertTrue(decision.body.contains("05:55"))
    }

    @Test
    fun `evening reminder is skipped on empty schedule or holiday, but sent for confirmed makeup`() {
        val config = ReminderConfigEntity(eveningEnabled = true, weeklyEnabled = false)
        val holiday = HolidayEntity(
            id = 1,
            title = "Nghỉ lễ test",
            startDateIso = monday.toIsoString(),
            endDateIso = monday.toIsoString(),
        )

        // Empty schedule
        val emptyDecision = ReminderPlanEngine.evaluateAtFireTime(
            fireDate = sunday,
            requestedKind = ReminderKind.EVENING,
            config = config,
            hasNotificationPermission = true,
            semester = semester,
            campuses = campuses,
            classes = emptyList(),
            holidays = emptyList(),
            makeups = emptyList(),
            wakeProfile = profile,
            alarmOverrides = emptyList(),
            checklists = emptyList(),
        )
        assertFalse(emptyDecision.shouldSend)

        // Holiday suppresses regular class
        val holidayDecision = ReminderPlanEngine.evaluateAtFireTime(
            fireDate = sunday,
            requestedKind = ReminderKind.EVENING,
            config = config,
            hasNotificationPermission = true,
            semester = semester,
            campuses = campuses,
            classes = listOf(mondayClass),
            holidays = listOf(holiday),
            makeups = emptyList(),
            wakeProfile = profile,
            alarmOverrides = emptyList(),
            checklists = emptyList(),
        )
        assertFalse(holidayDecision.shouldSend)

        // Confirmed makeup overrides holiday
        val confirmedMakeup = MakeupClassEntity(
            id = 1,
            subject = "Bù Cấu trúc dữ liệu",
            dateIso = monday.toIsoString(),
            startTime = "08:00",
            endTime = "10:00",
            room = "A101",
            campusId = 1,
            isConfirmed = true,
        )
        val makeupDecision = ReminderPlanEngine.evaluateAtFireTime(
            fireDate = sunday,
            requestedKind = ReminderKind.EVENING,
            config = config,
            hasNotificationPermission = true,
            semester = semester,
            campuses = campuses,
            classes = listOf(mondayClass),
            holidays = listOf(holiday),
            makeups = listOf(confirmedMakeup),
            wakeProfile = profile,
            alarmOverrides = emptyList(),
            checklists = emptyList(),
        )
        assertTrue(makeupDecision.shouldSend)
        assertTrue(makeupDecision.body.contains("Bù Cấu trúc dữ liệu"))
    }

    @Test
    fun `weekly reminder only triggers on Sunday and summarizes next week overview`() {
        val config = ReminderConfigEntity(eveningEnabled = false, weeklyEnabled = true, weeklyTime = "20:00")

        // Weekday (Monday) -> skipped
        val mondayDecision = ReminderPlanEngine.evaluateAtFireTime(
            fireDate = monday,
            requestedKind = ReminderKind.WEEKLY,
            config = config,
            hasNotificationPermission = true,
            semester = semester,
            campuses = campuses,
            classes = listOf(mondayClass),
            holidays = emptyList(),
            makeups = emptyList(),
            wakeProfile = profile,
            alarmOverrides = emptyList(),
            checklists = emptyList(),
        )
        assertFalse(mondayDecision.shouldSend)

        // Sunday -> sent with next-week target & summary
        val holiday = HolidayEntity(id = 1, title = "Nghỉ giữa tuần", startDateIso = "2026-09-09", endDateIso = "2026-09-09")
        val confirmedMakeup = MakeupClassEntity(
            id = 1, subject = "Học bù 1", dateIso = "2026-09-10",
            startTime = "13:00", endTime = "15:00", room = "C301", campusId = 1, isConfirmed = true,
        )
        val pendingMakeup = MakeupClassEntity(
            id = 2, subject = "Học bù chờ", dateIso = "2026-09-11",
            startTime = "13:00", endTime = "15:00", room = "C302", campusId = 1, isConfirmed = false,
        )

        val sundayDecision = ReminderPlanEngine.evaluateAtFireTime(
            fireDate = sunday,
            requestedKind = ReminderKind.WEEKLY,
            config = config,
            hasNotificationPermission = true,
            semester = semester,
            campuses = campuses,
            classes = listOf(mondayClass),
            holidays = listOf(holiday),
            makeups = listOf(confirmedMakeup, pendingMakeup),
            wakeProfile = profile,
            alarmOverrides = emptyList(),
            checklists = emptyList(),
        )
        assertTrue(sundayDecision.shouldSend)
        assertEquals(ReminderKind.WEEKLY, sundayDecision.kind)
        assertEquals(ReminderPlanEngine.TARGET_NEXT_WEEK, sundayDecision.primaryTarget)
        assertEquals(monday.toIsoString(), sundayDecision.primaryDateIso)
        assertTrue(sundayDecision.body.contains("Tuần 1"))
        assertTrue(sundayDecision.body.contains("Nghỉ giữa tuần"))
        assertTrue(sundayDecision.body.contains("đã xác nhận: 1"))
        assertTrue(sundayDecision.body.contains("chờ xác nhận: 1"))
    }

    @Test
    fun `same-time collision on Sunday merges into single notification opening next week with tomorrow action`() {
        val mergedConfig = ReminderConfigEntity(
            eveningEnabled = true,
            eveningTime = "20:00",
            weeklyEnabled = true,
            weeklyTime = "20:00",
        )
        assertTrue(ReminderPlanEngine.isSameTimeCollision(mergedConfig))
        assertFalse(ReminderPlanEngine.isSameTimeCollision(mergedConfig.copy(eveningTime = "21:00")))

        val now = AlarmPlanEngine.toEpochMillis(sunday, 12 * 60, tzUtc)
        val planned = ReminderPlanEngine.planNextReminders(
            today = sunday,
            nowEpochMillis = now,
            timeZone = tzUtc,
            config = mergedConfig,
            hasNotificationPermission = true,
            semester = semester,
            campuses = campuses,
            classes = listOf(mondayClass),
            holidays = emptyList(),
            makeups = emptyList(),
            wakeProfile = profile,
        )

        assertEquals(1, planned.size)
        assertEquals(ReminderKind.MERGED, planned.first().kind)
        assertEquals(sunday, planned.first().triggerDate)

        val decision = ReminderPlanEngine.evaluateAtFireTime(
            fireDate = sunday,
            requestedKind = ReminderKind.MERGED,
            config = mergedConfig,
            hasNotificationPermission = true,
            semester = semester,
            campuses = campuses,
            classes = listOf(mondayClass),
            holidays = emptyList(),
            makeups = emptyList(),
            wakeProfile = profile,
            alarmOverrides = emptyList(),
            checklists = listOf(checklistAndroid),
        )
        assertTrue(decision.shouldSend)
        assertEquals(ReminderKind.MERGED, decision.kind)
        assertEquals(ReminderPlanEngine.TARGET_NEXT_WEEK, decision.primaryTarget)
        assertEquals(ReminderPlanEngine.TARGET_TOMORROW, decision.secondaryTarget)
        assertEquals(monday.toIsoString(), decision.secondaryDateIso)
        assertTrue(decision.body.contains("Lập trình Android"))
        assertTrue(decision.body.contains("Tuần 1"))
    }

    @Test
    fun `merged reminder downgrades gracefully when only one side is valid`() {
        val mergedConfig = ReminderConfigEntity(
            eveningEnabled = true,
            eveningTime = "20:00",
            weeklyEnabled = true,
            weeklyTime = "20:00",
        )

        // Tomorrow has no class -> downgrade to WEEKLY only
        val weeklyOnly = ReminderPlanEngine.evaluateAtFireTime(
            fireDate = sunday,
            requestedKind = ReminderKind.MERGED,
            config = mergedConfig,
            hasNotificationPermission = true,
            semester = semester,
            campuses = campuses,
            classes = emptyList(),
            holidays = emptyList(),
            makeups = emptyList(),
            wakeProfile = profile,
            alarmOverrides = emptyList(),
            checklists = emptyList(),
        )
        assertTrue(weeklyOnly.shouldSend)
        assertEquals(ReminderKind.WEEKLY, weeklyOnly.kind)
        assertEquals(ReminderPlanEngine.TARGET_NEXT_WEEK, weeklyOnly.primaryTarget)
        assertNull(weeklyOnly.secondaryTarget)

        // Weekly disabled -> downgrade to EVENING only
        val eveningOnly = ReminderPlanEngine.evaluateAtFireTime(
            fireDate = sunday,
            requestedKind = ReminderKind.MERGED,
            config = mergedConfig.copy(weeklyEnabled = false),
            hasNotificationPermission = true,
            semester = semester,
            campuses = campuses,
            classes = listOf(mondayClass),
            holidays = emptyList(),
            makeups = emptyList(),
            wakeProfile = profile,
            alarmOverrides = emptyList(),
            checklists = emptyList(),
        )
        assertTrue(eveningOnly.shouldSend)
        assertEquals(ReminderKind.EVENING, eveningOnly.kind)
        assertEquals(ReminderPlanEngine.TARGET_TOMORROW, eveningOnly.primaryTarget)
        assertNull(eveningOnly.secondaryTarget)
    }

    @Test
    fun `disabled toggles, denied permission, and dedup keys block scheduling and sending`() {
        val now = AlarmPlanEngine.toEpochMillis(sunday, 12 * 60, tzUtc)
        val enabledConfig = ReminderConfigEntity(eveningEnabled = true, eveningTime = "21:00", weeklyEnabled = true, weeklyTime = "20:00")

        // Denied permission
        val noPermPlan = ReminderPlanEngine.planNextReminders(
            today = sunday,
            nowEpochMillis = now,
            timeZone = tzUtc,
            config = enabledConfig,
            hasNotificationPermission = false,
            semester = semester,
            campuses = campuses,
            classes = listOf(mondayClass),
            holidays = emptyList(),
            makeups = emptyList(),
            wakeProfile = profile,
        )
        assertTrue(noPermPlan.isEmpty())

        val noPermFire = ReminderPlanEngine.evaluateAtFireTime(
            fireDate = sunday,
            requestedKind = ReminderKind.EVENING,
            config = enabledConfig,
            hasNotificationPermission = false,
            semester = semester,
            campuses = campuses,
            classes = listOf(mondayClass),
            holidays = emptyList(),
            makeups = emptyList(),
            wakeProfile = profile,
            alarmOverrides = emptyList(),
            checklists = emptyList(),
        )
        assertFalse(noPermFire.shouldSend)
        assertNotNull(noPermFire.skipReason)

        // Both disabled
        val disabledPlan = ReminderPlanEngine.planNextReminders(
            today = sunday,
            nowEpochMillis = now,
            timeZone = tzUtc,
            config = enabledConfig.copy(eveningEnabled = false, weeklyEnabled = false),
            hasNotificationPermission = true,
            semester = semester,
            campuses = campuses,
            classes = listOf(mondayClass),
            holidays = emptyList(),
            makeups = emptyList(),
            wakeProfile = profile,
        )
        assertTrue(disabledPlan.isEmpty())

        // Duplicate send prevented on same date
        val alreadySent = ReminderPlanEngine.evaluateAtFireTime(
            fireDate = sunday,
            requestedKind = ReminderKind.EVENING,
            config = enabledConfig.copy(lastEveningSentDateIso = sunday.toIsoString()),
            hasNotificationPermission = true,
            semester = semester,
            campuses = campuses,
            classes = listOf(mondayClass),
            holidays = emptyList(),
            makeups = emptyList(),
            wakeProfile = profile,
            alarmOverrides = emptyList(),
            checklists = emptyList(),
        )
        assertFalse(alreadySent.shouldSend)

        val alreadySentMerged = ReminderPlanEngine.evaluateAtFireTime(
            fireDate = sunday,
            requestedKind = ReminderKind.WEEKLY,
            config = enabledConfig.copy(lastMergedSentDateIso = sunday.toIsoString()),
            hasNotificationPermission = true,
            semester = semester,
            campuses = campuses,
            classes = listOf(mondayClass),
            holidays = emptyList(),
            makeups = emptyList(),
            wakeProfile = profile,
            alarmOverrides = emptyList(),
            checklists = emptyList(),
        )
        assertFalse(alreadySentMerged.shouldSend)
    }

    @Test
    fun `empty timetable skips evening planning while keeping Sunday weekly check`() {
        val now = AlarmPlanEngine.toEpochMillis(sunday, 12 * 60, tzUtc)
        val config = ReminderConfigEntity(eveningEnabled = true, eveningTime = "21:00", weeklyEnabled = true, weeklyTime = "20:00")

        val planned = ReminderPlanEngine.planNextReminders(
            today = sunday,
            nowEpochMillis = now,
            timeZone = tzUtc,
            config = config,
            hasNotificationPermission = true,
            semester = semester,
            campuses = campuses,
            classes = emptyList(),
            holidays = emptyList(),
            makeups = emptyList(),
            wakeProfile = profile,
        )

        assertEquals(1, planned.size)
        assertEquals(ReminderKind.WEEKLY, planned.first().kind)
        assertEquals(sunday, planned.first().triggerDate)

        // From Tuesday, no evening run should be queued when empty, only next Sunday
        val tuesdayNow = AlarmPlanEngine.toEpochMillis(tuesday, 10 * 60, tzUtc)
        val fromTuesday = ReminderPlanEngine.planNextReminders(
            today = tuesday,
            nowEpochMillis = tuesdayNow,
            timeZone = tzUtc,
            config = config,
            hasNotificationPermission = true,
            semester = semester,
            campuses = campuses,
            classes = emptyList(),
            holidays = emptyList(),
            makeups = emptyList(),
            wakeProfile = profile,
        )
        assertEquals(1, fromTuesday.size)
        assertEquals(ReminderKind.WEEKLY, fromTuesday.first().kind)
        assertEquals(SimpleDate.parseIso("2026-09-13"), fromTuesday.first().triggerDate)
    }

    @Test
    fun `merged reminder is skipped safely when evening and weekly times no longer match`() {
        val divergedConfig = ReminderConfigEntity(
            eveningEnabled = true,
            eveningTime = "21:00",
            weeklyEnabled = true,
            weeklyTime = "20:00",
        )

        val divergedDecision = ReminderPlanEngine.evaluateAtFireTime(
            fireDate = sunday,
            requestedKind = ReminderKind.MERGED,
            config = divergedConfig,
            hasNotificationPermission = true,
            semester = semester,
            campuses = campuses,
            classes = listOf(mondayClass),
            holidays = emptyList(),
            makeups = emptyList(),
            wakeProfile = profile,
            alarmOverrides = emptyList(),
            checklists = emptyList(),
        )
        assertFalse(divergedDecision.shouldSend)
        assertNotNull(divergedDecision.skipReason)

        // Even if weekly toggle was turned off while times diverged, stale MERGED run must not fire early
        val oneDisabledDiverged = ReminderPlanEngine.evaluateAtFireTime(
            fireDate = sunday,
            requestedKind = ReminderKind.MERGED,
            config = divergedConfig.copy(weeklyEnabled = false),
            hasNotificationPermission = true,
            semester = semester,
            campuses = campuses,
            classes = listOf(mondayClass),
            holidays = emptyList(),
            makeups = emptyList(),
            wakeProfile = profile,
            alarmOverrides = emptyList(),
            checklists = emptyList(),
        )
        assertFalse(oneDisabledDiverged.shouldSend)
        assertNotNull(oneDisabledDiverged.skipReason)

        // Invalid time string also skips safely
        val invalidTimeDecision = ReminderPlanEngine.evaluateAtFireTime(
            fireDate = sunday,
            requestedKind = ReminderKind.MERGED,
            config = divergedConfig.copy(eveningTime = "25:99"),
            hasNotificationPermission = true,
            semester = semester,
            campuses = campuses,
            classes = listOf(mondayClass),
            holidays = emptyList(),
            makeups = emptyList(),
            wakeProfile = profile,
            alarmOverrides = emptyList(),
            checklists = emptyList(),
        )
        assertFalse(invalidTimeDecision.shouldSend)
        assertNotNull(invalidTimeDecision.skipReason)

        // Equivalent minute formats ("8:00" vs "08:00") still count as equal and merge
        val equivalentDecision = ReminderPlanEngine.evaluateAtFireTime(
            fireDate = sunday,
            requestedKind = ReminderKind.MERGED,
            config = divergedConfig.copy(eveningTime = "8:00", weeklyTime = "08:00"),
            hasNotificationPermission = true,
            semester = semester,
            campuses = campuses,
            classes = listOf(mondayClass),
            holidays = emptyList(),
            makeups = emptyList(),
            wakeProfile = profile,
            alarmOverrides = emptyList(),
            checklists = emptyList(),
        )
        assertTrue(equivalentDecision.shouldSend)
        assertEquals(ReminderKind.MERGED, equivalentDecision.kind)
    }
}
