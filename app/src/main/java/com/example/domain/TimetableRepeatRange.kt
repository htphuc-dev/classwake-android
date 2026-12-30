package com.example.domain

import com.example.data.local.TimetableClassEntity
import com.example.data.util.SimpleDate

data class TimetableRepeatRange(val start: SimpleDate, val end: SimpleDate) {
    val nextStart: SimpleDate get() = start.plusDays(7)
    val nextEnd: SimpleDate get() = end.plusDays(7)

    companion object {
        fun recent(classes: List<TimetableClassEntity>, today: SimpleDate): TimetableRepeatRange? =
            classes.mapNotNull { item ->
                val start = SimpleDate.parseIso(item.startDateIso) ?: return@mapNotNull null
                val end = SimpleDate.parseIso(item.endDateIso) ?: return@mapNotNull null
                val length = end.toEpochDay() - start.toEpochDay()
                val age = today.toEpochDay() - end.toEpochDay()
                if (length !in 0L..6L || age !in 0L..6L) null else TimetableRepeatRange(start, end)
            }.distinct().maxWithOrNull(compareBy<TimetableRepeatRange> { it.end }.thenBy { it.start })
    }

    fun copies(classes: List<TimetableClassEntity>): List<TimetableClassEntity> =
        classes.filter { item ->
            item.startDateIso == start.toIsoString() && item.endDateIso == end.toIsoString() &&
                (0..(end.toEpochDay() - start.toEpochDay()).toInt()).any { start.plusDays(it).weekdayOrder == item.weekdayOrder }
        }
            .map { it.copy(id = 0, startDateIso = nextStart.toIsoString(), endDateIso = nextEnd.toIsoString(), weekRule = "WEEKLY") }
}
