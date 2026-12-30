package com.example

import com.example.data.local.CampusEntity
import com.example.data.local.HolidayEntity
import com.example.data.local.MakeupClassEntity
import com.example.data.local.SemesterConfigEntity
import com.example.data.local.TimetableClassEntity
import com.example.data.local.WakeProfileEntity
import com.example.data.util.SimpleDate
import com.example.data.util.parseMinutesOfDay
import com.example.domain.TimetableEngine
import com.example.ui.model.OccurrenceSource
import com.example.ui.model.WeekParity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimetableEngineTest {

    private val campusMain = CampusEntity(id = 1, name = "Cơ sở chính", commuteMinutes = 20)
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

    private val wakeProfile = WakeProfileEntity(
        id = 1,
        prepMinutes = 45,
        defaultCommuteMinutes = 20,
        safetyBufferMinutes = 10,
    )

    @Test
    fun `simple date epoch conversion and weekday order are exact`() {
        val monday = SimpleDate.parseIso("2026-09-07")!!
        assertEquals(0, monday.weekdayOrder)
        assertEquals("2026-09-07", SimpleDate.fromEpochDay(monday.toEpochDay()).toIsoString())
        assertEquals(6, monday.plusDays(6).weekdayOrder)
        assertNull(SimpleDate.parseIso("2026-02-30"))
    }

    @Test
    fun `week parity matches anchor, next week, and week before anchor`() {
        val w1 = TimetableEngine.computeWeekInfo(SimpleDate.parseIso("2026-09-07")!!, semester)!!
        assertEquals(1, w1.weekNumber)
        assertEquals(WeekParity.ODD, w1.parity)

        val w1Sunday = TimetableEngine.computeWeekInfo(SimpleDate.parseIso("2026-09-13")!!, semester)!!
        assertEquals(1, w1Sunday.weekNumber)
        assertEquals(WeekParity.ODD, w1Sunday.parity)

        val w2Monday = TimetableEngine.computeWeekInfo(SimpleDate.parseIso("2026-09-14")!!, semester)!!
        assertEquals(2, w2Monday.weekNumber)
        assertEquals(WeekParity.EVEN, w2Monday.parity)

        val prevWeek = TimetableEngine.computeWeekInfo(SimpleDate.parseIso("2026-09-06")!!, semester)!!
        assertEquals(0, prevWeek.weekNumber)
        assertEquals(WeekParity.EVEN, prevWeek.parity)
    }

    @Test
    fun `weekly odd even rules and semester boundaries filter classes correctly`() {
        val classes = listOf(
            TimetableClassEntity(1, "Weekly", 0, "07:30", "09:00", "A1", weekRule = "WEEKLY", campusId = 1),
            TimetableClassEntity(2, "OddOnly", 0, "09:30", "11:00", "A2", weekRule = "ODD", campusId = 1),
            TimetableClassEntity(3, "EvenOnly", 0, "09:30", "11:00", "A3", weekRule = "EVEN", campusId = 1),
            TimetableClassEntity(
                4,
                "OverrideWindow",
                0,
                "13:30",
                "15:00",
                "A4",
                weekRule = "WEEKLY",
                campusId = 1,
                startDateIso = "2026-09-14",
                endDateIso = "2026-09-20",
            ),
        )

        val oddMonday = TimetableEngine.resolveDaySchedule(
            SimpleDate.parseIso("2026-09-07")!!, semester, campuses, classes, emptyList(), emptyList(), wakeProfile,
        )
        assertEquals(listOf("Weekly", "OddOnly"), oddMonday.occurrences.map { it.subject })

        val evenMonday = TimetableEngine.resolveDaySchedule(
            SimpleDate.parseIso("2026-09-14")!!, semester, campuses, classes, emptyList(), emptyList(), wakeProfile,
        )
        assertEquals(listOf("Weekly", "EvenOnly", "OverrideWindow"), evenMonday.occurrences.map { it.subject })

        val outsideSemester = TimetableEngine.resolveDaySchedule(
            SimpleDate.parseIso("2026-08-31")!!, semester, campuses, classes, emptyList(), emptyList(), wakeProfile,
        )
        assertFalse(outsideSemester.isWithinSemester)
        assertTrue(outsideSemester.occurrences.isEmpty())
    }

    @Test
    fun `single day and multi day holidays suppress regular classes`() {
        val classes = listOf(
            TimetableClassEntity(1, "Math", 0, "07:30", "09:00", "A1", weekRule = "WEEKLY", campusId = 1),
        )
        val holidays = listOf(
            HolidayEntity(1, "SingleHoliday", "2026-09-07", "2026-09-07"),
            HolidayEntity(2, "RangeHoliday", "2026-09-14", "2026-09-18"),
        )

        val single = TimetableEngine.resolveDaySchedule(
            SimpleDate.parseIso("2026-09-07")!!, semester, campuses, classes, holidays, emptyList(), wakeProfile,
        )
        assertNotNull(single.holiday)
        assertTrue(single.regularSuppressedByHoliday)
        assertTrue(single.occurrences.isEmpty())

        val inRange = TimetableEngine.resolveDaySchedule(
            SimpleDate.parseIso("2026-09-14")!!, semester, campuses, classes, holidays, emptyList(), wakeProfile,
        )
        assertEquals("RangeHoliday", inRange.holiday?.title)
        assertTrue(inRange.regularSuppressedByHoliday)
        assertTrue(inRange.occurrences.isEmpty())

        val normalDay = TimetableEngine.resolveDaySchedule(
            SimpleDate.parseIso("2026-09-21")!!, semester, campuses, classes, holidays, emptyList(), wakeProfile,
        )
        assertNull(normalDay.holiday)
        assertFalse(normalDay.regularSuppressedByHoliday)
        assertEquals(1, normalDay.occurrences.size)
    }

    @Test
    fun `only confirmed makeup classes appear and can run on holiday or merge with regular`() {
        val classes = listOf(
            TimetableClassEntity(1, "Regular", 0, "07:30", "09:00", "A1", weekRule = "WEEKLY", campusId = 1),
        )
        val holidays = listOf(
            HolidayEntity(1, "NationalHoliday", "2026-09-14", "2026-09-14"),
        )
        val makeups = listOf(
            MakeupClassEntity(1, "ConfirmedOnHoliday", "2026-09-14", "08:00", "10:00", "B1", campusId = 1, isConfirmed = true),
            MakeupClassEntity(2, "UnconfirmedOnHoliday", "2026-09-14", "13:00", "15:00", "B2", campusId = 1, isConfirmed = false),
            MakeupClassEntity(3, "ConfirmedMerge", "2026-09-07", "09:45", "11:15", "A2", campusId = 1, isConfirmed = true),
            MakeupClassEntity(4, "UnconfirmedIgnored", "2026-09-07", "10:00", "12:00", "A3", campusId = 1, isConfirmed = false),
        )

        val holidayDay = TimetableEngine.resolveDaySchedule(
            SimpleDate.parseIso("2026-09-14")!!, semester, campuses, classes, holidays, makeups, wakeProfile,
        )
        assertTrue(holidayDay.regularSuppressedByHoliday)
        assertEquals(listOf("ConfirmedOnHoliday"), holidayDay.occurrences.map { it.subject })
        assertEquals(OccurrenceSource.MAKEUP, holidayDay.occurrences.single().source)

        val mergeDay = TimetableEngine.resolveDaySchedule(
            SimpleDate.parseIso("2026-09-07")!!, semester, campuses, classes, holidays, makeups, wakeProfile,
        )
        assertEquals(1, mergeDay.groups.size)
        assertEquals(listOf("Regular", "ConfirmedMerge"), mergeDay.groups.single().occurrences.map { it.subject })
        assertEquals(listOf(45), mergeDay.groups.single().gapsBetweenMinutes)
        assertFalse(mergeDay.groups.single().hasOverlap)
    }

    @Test
    fun `grouping merges 0 to 60 minute gaps and splits at 61 minutes`() {
        val classes = listOf(
            TimetableClassEntity(1, "C1", 0, "07:30", "09:00", "A1", campusId = 1),
            TimetableClassEntity(2, "C2_0min", 0, "09:00", "10:00", "A2", campusId = 1),
            TimetableClassEntity(3, "C3_60min", 0, "11:00", "12:00", "A3", campusId = 1),
            TimetableClassEntity(4, "C4_61min", 0, "13:01", "14:30", "A4", campusId = 1),
        )

        val day = TimetableEngine.resolveDaySchedule(
            SimpleDate.parseIso("2026-09-07")!!, semester, campuses, classes, emptyList(), emptyList(), wakeProfile,
        )
        assertEquals(2, day.groups.size)

        val morning = day.groups[0]
        assertEquals(listOf("C1", "C2_0min", "C3_60min"), morning.occurrences.map { it.subject })
        assertEquals(listOf(0, 60), morning.gapsBetweenMinutes)
        assertFalse(morning.hasOverlap)
        // Wake time = 07:30 (450) - (prep 45 + campusMain 20 + buffer 10 = 75) = 375 = 06:15
        assertEquals("06:15", morning.suggestedWakeTime)
        assertEquals(75, morning.totalLeadMinutes)

        val afternoon = day.groups[1]
        assertEquals(listOf("C4_61min"), afternoon.occurrences.map { it.subject })
        assertEquals("11:46", afternoon.suggestedWakeTime)
    }

    @Test
    fun `same campus overlap warns inside group and different campus overlap warns cross campus`() {
        val classes = listOf(
            TimetableClassEntity(1, "A", 0, "08:00", "10:00", "R1", campusId = 1),
            TimetableClassEntity(2, "B", 0, "09:15", "11:00", "R2", campusId = 1),
            TimetableClassEntity(3, "C_OtherCampus", 0, "09:30", "10:30", "L1", campusId = 2),
        )

        val day = TimetableEngine.resolveDaySchedule(
            SimpleDate.parseIso("2026-09-07")!!, semester, campuses, classes, emptyList(), emptyList(), wakeProfile,
        )

        assertEquals(2, day.groups.size)
        val group1 = day.groups.first { it.campusId == 1L }
        assertTrue(group1.hasOverlap)
        assertEquals(1, group1.overlaps.size)
        assertEquals(45, group1.overlaps.single().overlapMinutes)
        assertTrue(group1.overlaps.single().sameCampus)

        val group2 = day.groups.first { it.campusId == 2L }
        assertEquals(parseMinutesOfDay("09:30")!! - (45 + 35 + 10), group2.suggestedWakeMinutes)
        assertEquals("08:00", group2.suggestedWakeTime)

        assertEquals(2, day.crossCampusOverlaps.size)
        assertTrue(day.crossCampusOverlaps.none { it.sameCampus })
        assertEquals(30, day.crossCampusOverlaps.first().overlapMinutes)
        assertEquals(60, day.crossCampusOverlaps.last().overlapMinutes)
    }
}
