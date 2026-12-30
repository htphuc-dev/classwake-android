package com.example.domain

import com.example.data.local.CampusEntity
import com.example.data.local.HolidayEntity
import com.example.data.local.MakeupClassEntity
import com.example.data.local.SemesterConfigEntity
import com.example.data.local.TimetableClassEntity
import com.example.data.local.WakeProfileEntity
import com.example.data.util.SimpleDate
import com.example.data.util.floorDivInt
import com.example.data.util.formatMinutesOfDay
import com.example.data.util.parseMinutesOfDay
import com.example.ui.model.OccurrenceSource
import com.example.ui.model.SessionType
import com.example.ui.model.WeekParity
import com.example.ui.model.WeekRule

data class ResolvedOccurrence(
    val id: String,
    val source: OccurrenceSource,
    val sourceId: Long,
    val date: SimpleDate,
    val subject: String,
    val startTime: String,
    val endTime: String,
    val startMinutes: Int,
    val endMinutes: Int,
    val room: String,
    val lecturer: String,
    val sessionType: SessionType,
    val weekRule: WeekRule?,
    val campusId: Long,
    val campusName: String,
    val commuteMinutes: Int,
    val note: String,
    val replacesDateIso: String? = null,
)

data class OverlapWarning(
    val firstSubject: String,
    val secondSubject: String,
    val overlapMinutes: Int,
    val sameCampus: Boolean,
)

data class SessionGroup(
    val id: String,
    val date: SimpleDate,
    val campusId: Long,
    val campusName: String,
    val occurrences: List<ResolvedOccurrence>,
    val firstStartTime: String,
    val lastEndTime: String,
    val firstStartMinutes: Int,
    val lastEndMinutes: Int,
    /** Gap between consecutive occurrences in minutes (negative indicates overlap). */
    val gapsBetweenMinutes: List<Int>,
    val overlaps: List<OverlapWarning>,
    val prepMinutes: Int,
    val commuteMinutes: Int,
    val safetyBufferMinutes: Int,
    val totalLeadMinutes: Int,
    val suggestedWakeMinutes: Int,
    val suggestedWakeTime: String,
) {
    val hasOverlap: Boolean get() = overlaps.isNotEmpty()
    val hasMakeup: Boolean get() = occurrences.any { it.source == OccurrenceSource.MAKEUP }
}

data class WeekInfo(
    val weekNumber: Int,
    val parity: WeekParity,
)

data class DayScheduleResult(
    val date: SimpleDate,
    val weekInfo: WeekInfo?,
    val isWithinSemester: Boolean,
    val holiday: HolidayEntity?,
    val regularSuppressedByHoliday: Boolean,
    val occurrences: List<ResolvedOccurrence>,
    val groups: List<SessionGroup>,
    val crossCampusOverlaps: List<OverlapWarning>,
) {
    val allOverlaps: List<OverlapWarning>
        get() = groups.flatMap { it.overlaps } + crossCampusOverlaps

    val hasAnyOverlap: Boolean get() = allOverlaps.isNotEmpty()

    val earliestGroup: SessionGroup? get() = groups.minByOrNull { it.firstStartMinutes }
}

object TimetableEngine {
    const val MAX_GROUP_GAP_MINUTES = 60

    fun computeWeekInfo(date: SimpleDate, semester: SemesterConfigEntity): WeekInfo? {
        val anchor = SimpleDate.parseIso(semester.weekAnchorDateIso) ?: return null
        val anchorMonday = anchor.startOfWeek()
        val targetMonday = date.startOfWeek()
        val diffDays = targetMonday.toEpochDay() - anchorMonday.toEpochDay()
        val weekOffset = floorDivInt(diffDays, 7L)
        val weekNumber = semester.anchorWeekNumber + weekOffset
        val parity = if (Math.floorMod(weekNumber, 2) == 1) WeekParity.ODD else WeekParity.EVEN
        return WeekInfo(weekNumber = weekNumber, parity = parity)
    }

    fun matchesWeekRule(rule: WeekRule, weekInfo: WeekInfo?): Boolean = when (rule) {
        WeekRule.WEEKLY -> true
        WeekRule.ODD -> weekInfo?.parity == WeekParity.ODD
        WeekRule.EVEN -> weekInfo?.parity == WeekParity.EVEN
    }

    fun findHolidayForDate(date: SimpleDate, holidays: List<HolidayEntity>): HolidayEntity? {
        return holidays.firstOrNull { holiday ->
            val start = SimpleDate.parseIso(holiday.startDateIso) ?: return@firstOrNull false
            val end = SimpleDate.parseIso(holiday.endDateIso) ?: start
            val orderedStart = if (start <= end) start else end
            val orderedEnd = if (start <= end) end else start
            date.isInRange(orderedStart, orderedEnd)
        }
    }

    fun isDateWithinRange(
        date: SimpleDate,
        startDateIso: String?,
        endDateIso: String?,
    ): Boolean {
        val start = SimpleDate.parseIso(startDateIso) ?: return false
        val end = SimpleDate.parseIso(endDateIso) ?: return false
        val orderedStart = if (start <= end) start else end
        val orderedEnd = if (start <= end) end else start
        return date.isInRange(orderedStart, orderedEnd)
    }

    fun resolveDaySchedule(
        date: SimpleDate,
        semester: SemesterConfigEntity,
        campuses: List<CampusEntity>,
        classes: List<TimetableClassEntity>,
        holidays: List<HolidayEntity>,
        makeupClasses: List<MakeupClassEntity>,
        wakeProfile: WakeProfileEntity,
    ): DayScheduleResult {
        val campusMap = campuses.associateBy { it.id }
        val weekInfo = computeWeekInfo(date, semester)
        val isWithinSemester = isDateWithinRange(date, semester.startDateIso, semester.endDateIso) ||
            classes.any { isDateWithinRange(date, it.startDateIso, it.endDateIso) }
        val holiday = findHolidayForDate(date, holidays)
        val regularList = mutableListOf<ResolvedOccurrence>()
        var suppressedByHoliday = false

        run {
            val matchingRegular = classes.filter { cls ->
                if (cls.weekdayOrder != date.weekdayOrder) return@filter false
                val classStart = SimpleDate.parseIso(cls.startDateIso)
                    ?: SimpleDate.parseIso(semester.startDateIso)
                val classEnd = SimpleDate.parseIso(cls.endDateIso)
                    ?: SimpleDate.parseIso(semester.endDateIso)
                if (classStart != null && date < classStart) return@filter false
                if (classEnd != null && date > classEnd) return@filter false
                matchesWeekRule(WeekRule.fromName(cls.weekRule), weekInfo)
            }

            if (holiday != null) {
                suppressedByHoliday = matchingRegular.isNotEmpty()
            } else {
                matchingRegular.forEach { cls ->
                    val startMin = parseMinutesOfDay(cls.startTime) ?: return@forEach
                    val endMin = parseMinutesOfDay(cls.endTime) ?: return@forEach
                    if (endMin <= startMin) return@forEach
                    val campus = campusMap[cls.campusId]
                    regularList.add(
                        ResolvedOccurrence(
                            id = "reg_${cls.id}_${date.toIsoString()}",
                            source = OccurrenceSource.REGULAR,
                            sourceId = cls.id,
                            date = date,
                            subject = cls.subject,
                            startTime = cls.startTime,
                            endTime = cls.endTime,
                            startMinutes = startMin,
                            endMinutes = endMin,
                            room = cls.room,
                            lecturer = cls.lecturer,
                            sessionType = SessionType.fromName(cls.sessionType),
                            weekRule = WeekRule.fromName(cls.weekRule),
                            campusId = cls.campusId,
                            campusName = campus?.name ?: "Cơ sở #${cls.campusId}",
                            commuteMinutes = campus?.commuteMinutes ?: wakeProfile.defaultCommuteMinutes,
                            note = cls.note,
                        ),
                    )
                }
            }
        }

        // Only confirmed makeup classes enter active schedule & wake groups (even if scheduled on a holiday).
        val dateIso = date.toIsoString()
        val makeupList = makeupClasses
            .filter { it.isConfirmed && it.dateIso.trim() == dateIso }
            .mapNotNull { mk ->
                val startMin = parseMinutesOfDay(mk.startTime) ?: return@mapNotNull null
                val endMin = parseMinutesOfDay(mk.endTime) ?: return@mapNotNull null
                if (endMin <= startMin) return@mapNotNull null
                val campus = campusMap[mk.campusId]
                ResolvedOccurrence(
                    id = "mk_${mk.id}_$dateIso",
                    source = OccurrenceSource.MAKEUP,
                    sourceId = mk.id,
                    date = date,
                    subject = mk.subject,
                    startTime = mk.startTime,
                    endTime = mk.endTime,
                    startMinutes = startMin,
                    endMinutes = endMin,
                    room = mk.room,
                    lecturer = mk.lecturer,
                    sessionType = SessionType.fromName(mk.sessionType),
                    weekRule = null,
                    campusId = mk.campusId,
                    campusName = campus?.name ?: "Cơ sở #${mk.campusId}",
                    commuteMinutes = campus?.commuteMinutes ?: wakeProfile.defaultCommuteMinutes,
                    note = mk.note,
                    replacesDateIso = mk.replacesDateIso,
                )
            }

        val allOccurrences = (regularList + makeupList)
            .sortedWith(compareBy<ResolvedOccurrence> { it.startMinutes }.thenBy { it.endMinutes })

        val groups = groupOccurrencesForDay(
            date = date,
            occurrences = allOccurrences,
            wakeProfile = wakeProfile,
        )

        val crossCampusOverlaps = detectCrossCampusOverlaps(allOccurrences)

        return DayScheduleResult(
            date = date,
            weekInfo = weekInfo,
            isWithinSemester = isWithinSemester,
            holiday = holiday,
            regularSuppressedByHoliday = suppressedByHoliday,
            occurrences = allOccurrences,
            groups = groups,
            crossCampusOverlaps = crossCampusOverlaps,
        )
    }

    /**
     * Groups occurrences on the same date and same campus when gap <= 60 minutes.
     * Negative gap (overlap) still stays in the same group AND emits an OverlapWarning.
     */
    fun groupOccurrencesForDay(
        date: SimpleDate,
        occurrences: List<ResolvedOccurrence>,
        wakeProfile: WakeProfileEntity,
    ): List<SessionGroup> {
        if (occurrences.isEmpty()) return emptyList()

        val groups = mutableListOf<SessionGroup>()
        val byCampus = occurrences.groupBy { it.campusId }

        byCampus.forEach { (campusId, campusItems) ->
            val sorted = campusItems.sortedWith(
                compareBy<ResolvedOccurrence> { it.startMinutes }.thenBy { it.endMinutes },
            )
            var currentBucket = mutableListOf<ResolvedOccurrence>()
            var currentMaxEnd = 0

            fun flushBucket(index: Int) {
                if (currentBucket.isEmpty()) return
                val first = currentBucket.first()
                val lastEndMinutes = currentBucket.maxOf { it.endMinutes }
                val gaps = mutableListOf<Int>()
                var runningEnd = first.endMinutes
                for (i in 1 until currentBucket.size) {
                    val item = currentBucket[i]
                    gaps.add(item.startMinutes - runningEnd)
                    runningEnd = maxOf(runningEnd, item.endMinutes)
                }

                val overlaps = detectWithinCampusOverlaps(currentBucket)
                val lead = wakeProfile.prepMinutes + first.commuteMinutes + wakeProfile.safetyBufferMinutes
                val wakeMinutes = first.startMinutes - lead

                groups.add(
                    SessionGroup(
                        id = "grp_${date.toIsoString()}_${campusId}_$index",
                        date = date,
                        campusId = campusId,
                        campusName = first.campusName,
                        occurrences = currentBucket.toList(),
                        firstStartTime = formatMinutesOfDay(first.startMinutes),
                        lastEndTime = formatMinutesOfDay(lastEndMinutes),
                        firstStartMinutes = first.startMinutes,
                        lastEndMinutes = lastEndMinutes,
                        gapsBetweenMinutes = gaps,
                        overlaps = overlaps,
                        prepMinutes = wakeProfile.prepMinutes,
                        commuteMinutes = first.commuteMinutes,
                        safetyBufferMinutes = wakeProfile.safetyBufferMinutes,
                        totalLeadMinutes = lead,
                        suggestedWakeMinutes = wakeMinutes,
                        suggestedWakeTime = formatMinutesOfDay(wakeMinutes),
                    ),
                )
            }

            var groupIndex = 0
            sorted.forEach { item ->
                if (currentBucket.isEmpty()) {
                    currentBucket.add(item)
                    currentMaxEnd = item.endMinutes
                } else {
                    val gap = item.startMinutes - currentMaxEnd
                    if (gap <= MAX_GROUP_GAP_MINUTES) {
                        currentBucket.add(item)
                        currentMaxEnd = maxOf(currentMaxEnd, item.endMinutes)
                    } else {
                        flushBucket(groupIndex++)
                        currentBucket = mutableListOf(item)
                        currentMaxEnd = item.endMinutes
                    }
                }
            }
            flushBucket(groupIndex)
        }

        return groups.sortedWith(compareBy<SessionGroup> { it.firstStartMinutes }.thenBy { it.campusId })
    }

    private fun detectWithinCampusOverlaps(items: List<ResolvedOccurrence>): List<OverlapWarning> {
        val warnings = mutableListOf<OverlapWarning>()
        for (i in items.indices) {
            for (j in i + 1 until items.size) {
                val a = items[i]
                val b = items[j]
                val overlap = minOf(a.endMinutes, b.endMinutes) - maxOf(a.startMinutes, b.startMinutes)
                if (overlap > 0) {
                    warnings.add(
                        OverlapWarning(
                            firstSubject = a.subject,
                            secondSubject = b.subject,
                            overlapMinutes = overlap,
                            sameCampus = true,
                        ),
                    )
                }
            }
        }
        return warnings
    }

    private fun detectCrossCampusOverlaps(items: List<ResolvedOccurrence>): List<OverlapWarning> {
        val warnings = mutableListOf<OverlapWarning>()
        for (i in items.indices) {
            for (j in i + 1 until items.size) {
                val a = items[i]
                val b = items[j]
                if (a.campusId == b.campusId) continue
                val overlap = minOf(a.endMinutes, b.endMinutes) - maxOf(a.startMinutes, b.startMinutes)
                if (overlap > 0) {
                    warnings.add(
                        OverlapWarning(
                            firstSubject = "${a.subject} (${a.campusName})",
                            secondSubject = "${b.subject} (${b.campusName})",
                            overlapMinutes = overlap,
                            sameCampus = false,
                        ),
                    )
                }
            }
        }
        return warnings
    }

    fun resolveUpcomingDays(
        fromDate: SimpleDate,
        days: Int,
        semester: SemesterConfigEntity,
        campuses: List<CampusEntity>,
        classes: List<TimetableClassEntity>,
        holidays: List<HolidayEntity>,
        makeupClasses: List<MakeupClassEntity>,
        wakeProfile: WakeProfileEntity,
    ): List<DayScheduleResult> {
        return (0 until days).map { offset ->
            resolveDaySchedule(
                date = fromDate.plusDays(offset),
                semester = semester,
                campuses = campuses,
                classes = classes,
                holidays = holidays,
                makeupClasses = makeupClasses,
                wakeProfile = wakeProfile,
            )
        }
    }
}
