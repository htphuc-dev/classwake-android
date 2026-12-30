package com.example

import com.example.data.local.CampusEntity
import com.example.data.local.ReminderConfigEntity
import com.example.data.local.SemesterConfigEntity
import com.example.data.local.TimetableClassEntity
import com.example.data.local.WakeProfileEntity
import com.example.data.util.SimpleDate
import com.example.domain.AlarmPlanEngine
import com.example.domain.ReminderKind
import com.example.domain.ReminderPlanEngine
import com.example.domain.TimetableEngine
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyImportRulesTest {
    private val semester = SemesterConfigEntity(
        name = "Học kỳ cũ",
        startDateIso = "2026-09-07",
        endDateIso = "2026-12-27",
        weekAnchorDateIso = "2026-09-07",
    )
    private val campus = CampusEntity(id = 1, name = "Trường")
    private val profile = WakeProfileEntity()
    private val start = SimpleDate.parseIso("2027-01-04")!!
    private val end = start.plusDays(2)
    private val cls = TimetableClassEntity(
        id = 1, subject = "Toán", weekdayOrder = 0, startTime = "07:00",
        endTime = "09:00", room = "101", campusId = 1,
        startDateIso = start.toIsoString(), endDateIso = end.toIsoString(),
    )

    private fun countOn(date: SimpleDate): Int = TimetableEngine.resolveDaySchedule(
        date, semester, listOf(campus), listOf(cls), emptyList(), emptyList(), profile,
    ).occurrences.size

    @Test fun boundedClassesDoNotRepeatOutsideImportedDates() {
        assertEquals(0, countOn(start.plusDays(-7)))
        assertEquals(1, countOn(start))
        assertEquals(0, countOn(start.plusDays(7)))
    }

    @Test fun endOfImportedRangePromptsForNewTimetable() {
        val config = ReminderConfigEntity(eveningEnabled = false, weeklyEnabled = true)
        val zone = TimeZone.getTimeZone("UTC")
        val now = AlarmPlanEngine.toEpochMillis(end, 12 * 60, zone)
        val runs = ReminderPlanEngine.planNextReminders(
            end, now, zone, config, true, semester, listOf(campus), listOf(cls),
            emptyList(), emptyList(), profile,
        )
        assertEquals(end, runs.first { it.kind == ReminderKind.WEEKLY }.triggerDate)
        val decision = ReminderPlanEngine.evaluateAtFireTime(
            end, ReminderKind.WEEKLY, config, true, semester, listOf(campus),
            listOf(cls), emptyList(), emptyList(), profile, emptyList(), emptyList(),
        )
        assertTrue(decision.shouldSend)
        assertEquals(ReminderPlanEngine.TARGET_IMPORT, decision.primaryTarget)
        val sent = config.copy(lastWeeklySentDateIso = end.toIsoString())
        val repeated = ReminderPlanEngine.evaluateAtFireTime(
            end, ReminderKind.WEEKLY, sent, true, semester, listOf(campus),
            listOf(cls), emptyList(), emptyList(), profile, emptyList(), emptyList(),
        )
        assertFalse(repeated.shouldSend)
    }

    @Test fun newProfilesEnableAlarmsAndDismissalChallenge() {
        assertTrue(profile.autoAlarmEnabled)
        assertTrue(profile.mathChallengeEnabled)
    }
}
