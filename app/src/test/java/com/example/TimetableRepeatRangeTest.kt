package com.example

import com.example.data.local.TimetableClassEntity
import com.example.data.util.SimpleDate
import com.example.domain.TimetableRepeatRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimetableRepeatRangeTest {
    private val monday = SimpleDate.parseIso("2026-12-28")!!
    private val range = TimetableRepeatRange(monday, monday.plusDays(6))
    private val classItem = TimetableClassEntity(
        id = 42, subject = "Toán", weekdayOrder = 0, startTime = "07:00",
        endTime = "09:00", room = "101", campusId = 1,
        startDateIso = range.start.toIsoString(), endDateIso = range.end.toIsoString(),
    )

    @Test fun copiesOnlyTheSelectedRangeIntoTheFollowingWeek() {
        val copy = range.copies(listOf(classItem, classItem.copy(id = 43, startDateIso = null))).single()
        assertEquals(0L, copy.id)
        assertEquals("2027-01-04", copy.startDateIso)
        assertEquals("2027-01-10", copy.endDateIso)
        assertEquals("Toán", copy.subject)
    }

    @Test fun onlyRecentlyEndedShortRangesCanBeRepeated() {
        assertEquals(range, TimetableRepeatRange.recent(listOf(classItem), range.end))
        assertNull(TimetableRepeatRange.recent(listOf(classItem), range.end.plusDays(7)))
        assertNull(TimetableRepeatRange.recent(listOf(classItem.copy(endDateIso = monday.plusDays(8).toIsoString())), monday.plusDays(8)))
    }

    @Test fun ignoresClassOutsideSelectedDays() {
        val shortRange = TimetableRepeatRange(monday, monday.plusDays(2))
        val outside = classItem.copy(weekdayOrder = 5, endDateIso = shortRange.end.toIsoString())
        assertEquals(0, shortRange.copies(listOf(outside)).size)
    }
}
