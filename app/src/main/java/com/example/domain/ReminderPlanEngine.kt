package com.example.domain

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
import com.example.data.util.parseMinutesOfDay
import java.util.Locale
import java.util.TimeZone

enum class ReminderKind {
    EVENING,
    WEEKLY,
    MERGED,
}

data class PlannedReminderRun(
    val kind: ReminderKind,
    val triggerDate: SimpleDate,
    val triggerMinutesOfDay: Int,
    val triggerEpochMillis: Long,
    val delayMillis: Long,
    val dedupKey: String,
)

data class ReminderFireDecision(
    val kind: ReminderKind,
    val shouldSend: Boolean,
    val fireDate: SimpleDate,
    val title: String = "",
    val body: String = "",
    val primaryTarget: String = ReminderPlanEngine.TARGET_TOMORROW,
    val primaryDateIso: String = "",
    val secondaryTarget: String? = null,
    val secondaryDateIso: String? = null,
    val dedupKey: String = "",
    val skipReason: String? = null,
    val repeatRange: TimetableRepeatRange? = null,
)

data class NextWeekOverview(
    val weekStart: SimpleDate,
    val weekEnd: SimpleDate,
    val weekInfo: WeekInfo?,
    val days: List<DayScheduleResult>,
    val totalSessionGroups: Int,
    val totalOccurrences: Int,
    val activeDaysCount: Int,
    val holidaysInWeek: List<HolidayEntity>,
    val confirmedMakeups: List<MakeupClassEntity>,
    val pendingMakeups: List<MakeupClassEntity>,
    val overlapCount: Int,
)

/**
 * Pure Kotlin planner for non-exact evening & Sunday weekly-check reminders.
 * Reads timetable/wake-override data without modifying any alarm logic.
 */
object ReminderPlanEngine {
    const val DEFAULT_EVENING_TIME = "21:00"
    const val DEFAULT_WEEKLY_TIME = "20:00"
    const val TARGET_TOMORROW = "tomorrow"
    const val TARGET_NEXT_WEEK = "next_week"
    const val TARGET_IMPORT = "import_timetable"

    private fun isScheduleEnd(date: SimpleDate, classes: List<TimetableClassEntity>): Boolean =
        classes.any { it.startDateIso != null && it.endDateIso == date.toIsoString() }

    fun normalizeSubjectKey(raw: String): String =
        raw.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

    fun buildDedupKey(kind: ReminderKind, date: SimpleDate): String =
        "${kind.name}|${date.toIsoString()}"

    fun areReminderTimesEqual(config: ReminderConfigEntity): Boolean {
        val eveningMinutes = parseMinutesOfDay(config.eveningTime) ?: return false
        val weeklyMinutes = parseMinutesOfDay(config.weeklyTime) ?: return false
        return eveningMinutes == weeklyMinutes
    }

    fun isSameTimeCollision(config: ReminderConfigEntity): Boolean =
        config.eveningEnabled &&
            config.weeklyEnabled &&
            areReminderTimesEqual(config)

    fun buildNextWeekOverview(
        fromDate: SimpleDate,
        semester: SemesterConfigEntity,
        campuses: List<CampusEntity>,
        classes: List<TimetableClassEntity>,
        holidays: List<HolidayEntity>,
        makeups: List<MakeupClassEntity>,
        wakeProfile: WakeProfileEntity,
    ): NextWeekOverview {
        // Next week Monday relative to fromDate (if Sunday -> tomorrow; else upcoming Monday)
        val daysUntilNextMonday = 7 - fromDate.weekdayOrder
        val weekStart = fromDate.plusDays(daysUntilNextMonday)
        val weekEnd = weekStart.plusDays(6)

        val days = (0..6).map { offset ->
            TimetableEngine.resolveDaySchedule(
                date = weekStart.plusDays(offset),
                semester = semester,
                campuses = campuses,
                classes = classes,
                holidays = holidays,
                makeupClasses = makeups,
                wakeProfile = wakeProfile,
            )
        }

        val holidaysInWeek = holidays.filter { hol ->
            val start = SimpleDate.parseIso(hol.startDateIso) ?: return@filter false
            val end = SimpleDate.parseIso(hol.endDateIso) ?: return@filter false
            start <= weekEnd && end >= weekStart
        }

        val makeupsInWeek = makeups.filter { mk ->
            val date = SimpleDate.parseIso(mk.dateIso) ?: return@filter false
            date.isInRange(weekStart, weekEnd)
        }

        return NextWeekOverview(
            weekStart = weekStart,
            weekEnd = weekEnd,
            weekInfo = TimetableEngine.computeWeekInfo(weekStart, semester),
            days = days,
            totalSessionGroups = days.sumOf { it.groups.size },
            totalOccurrences = days.sumOf { it.occurrences.size },
            activeDaysCount = days.count { it.groups.isNotEmpty() },
            holidaysInWeek = holidaysInWeek,
            confirmedMakeups = makeupsInWeek.filter { it.isConfirmed },
            pendingMakeups = makeupsInWeek.filter { !it.isConfirmed },
            overlapCount = days.sumOf { it.allOverlaps.size },
        )
    }

    /**
     * Plans the next upcoming non-exact reminder run(s).
     * Automatically merges evening + Sunday weekly reminders into a single [ReminderKind.MERGED]
     * run when both are enabled, valid on the same Sunday, and set to the exact same time.
     */
    fun planNextReminders(
        today: SimpleDate,
        nowEpochMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        config: ReminderConfigEntity,
        hasNotificationPermission: Boolean,
        semester: SemesterConfigEntity,
        campuses: List<CampusEntity>,
        classes: List<TimetableClassEntity>,
        holidays: List<HolidayEntity>,
        makeups: List<MakeupClassEntity>,
        wakeProfile: WakeProfileEntity,
    ): List<PlannedReminderRun> {
        if (!hasNotificationPermission) return emptyList()
        if (!config.eveningEnabled && !config.weeklyEnabled) return emptyList()

        val eveningMinutes = parseMinutesOfDay(config.eveningTime)
        val weeklyMinutes = parseMinutesOfDay(config.weeklyTime)

        var nextEvening: PlannedReminderRun? = null
        if (config.eveningEnabled && eveningMinutes != null) {
            for (dayOffset in 0..14) {
                val fireDate = today.plusDays(dayOffset)
                val fireEpoch = AlarmPlanEngine.toEpochMillis(fireDate, eveningMinutes, timeZone)
                if (fireEpoch <= nowEpochMillis) continue
                if (config.lastEveningSentDateIso == fireDate.toIsoString() ||
                    config.lastMergedSentDateIso == fireDate.toIsoString()
                ) {
                    continue
                }
                val tomorrowSchedule = TimetableEngine.resolveDaySchedule(
                    date = fireDate.plusDays(1),
                    semester = semester,
                    campuses = campuses,
                    classes = classes,
                    holidays = holidays,
                    makeupClasses = makeups,
                    wakeProfile = wakeProfile,
                )
                if (tomorrowSchedule.groups.isNotEmpty()) {
                    nextEvening = PlannedReminderRun(
                        kind = ReminderKind.EVENING,
                        triggerDate = fireDate,
                        triggerMinutesOfDay = eveningMinutes,
                        triggerEpochMillis = fireEpoch,
                        delayMillis = (fireEpoch - nowEpochMillis).coerceAtLeast(1_000L),
                        dedupKey = buildDedupKey(ReminderKind.EVENING, fireDate),
                    )
                    break
                }
            }
        }

        var nextWeekly: PlannedReminderRun? = null
        if (config.weeklyEnabled && weeklyMinutes != null) {
            for (offset in 0..14) {
                val candidateDate = today.plusDays(offset)
                if (candidateDate.weekdayOrder != 6 && !isScheduleEnd(candidateDate, classes)) continue
                val fireEpoch = AlarmPlanEngine.toEpochMillis(candidateDate, weeklyMinutes, timeZone)
                val alreadySent = config.lastWeeklySentDateIso == candidateDate.toIsoString() ||
                    config.lastMergedSentDateIso == candidateDate.toIsoString()
                if (fireEpoch > nowEpochMillis && !alreadySent) {
                    nextWeekly = PlannedReminderRun(
                        kind = ReminderKind.WEEKLY,
                        triggerDate = candidateDate,
                        triggerMinutesOfDay = weeklyMinutes,
                        triggerEpochMillis = fireEpoch,
                        delayMillis = (fireEpoch - nowEpochMillis).coerceAtLeast(1_000L),
                        dedupKey = buildDedupKey(ReminderKind.WEEKLY, candidateDate),
                    )
                    break
                }
            }
        }

        if (nextEvening != null &&
            nextWeekly != null &&
            nextEvening.triggerDate == nextWeekly.triggerDate &&
            nextEvening.triggerMinutesOfDay == nextWeekly.triggerMinutesOfDay
        ) {
            val merged = PlannedReminderRun(
                kind = ReminderKind.MERGED,
                triggerDate = nextWeekly.triggerDate,
                triggerMinutesOfDay = nextWeekly.triggerMinutesOfDay,
                triggerEpochMillis = nextWeekly.triggerEpochMillis,
                delayMillis = nextWeekly.delayMillis,
                dedupKey = buildDedupKey(ReminderKind.MERGED, nextWeekly.triggerDate),
            )
            return listOf(merged)
        }

        return listOfNotNull(nextEvening, nextWeekly).sortedBy { it.triggerEpochMillis }
    }

    /**
     * Re-evaluates reminder eligibility and builds Vietnamese notification copy at fire time.
     */
    fun evaluateAtFireTime(
        fireDate: SimpleDate,
        requestedKind: ReminderKind,
        config: ReminderConfigEntity,
        hasNotificationPermission: Boolean,
        semester: SemesterConfigEntity,
        campuses: List<CampusEntity>,
        classes: List<TimetableClassEntity>,
        holidays: List<HolidayEntity>,
        makeups: List<MakeupClassEntity>,
        wakeProfile: WakeProfileEntity,
        alarmOverrides: List<AlarmOverrideEntity>,
        checklists: List<SubjectChecklistEntity>,
    ): ReminderFireDecision {
        if (!hasNotificationPermission) {
            return ReminderFireDecision(
                kind = requestedKind,
                shouldSend = false,
                fireDate = fireDate,
                skipReason = "Thiếu quyền thông báo.",
            )
        }

        val eveningValid = config.eveningEnabled &&
            config.lastEveningSentDateIso != fireDate.toIsoString() &&
            config.lastMergedSentDateIso != fireDate.toIsoString()
        val weeklyValid = config.weeklyEnabled &&
            (fireDate.weekdayOrder == 6 || isScheduleEnd(fireDate, classes)) &&
            config.lastWeeklySentDateIso != fireDate.toIsoString() &&
            config.lastMergedSentDateIso != fireDate.toIsoString()

        val tomorrow = fireDate.plusDays(1)
        val tomorrowSchedule = TimetableEngine.resolveDaySchedule(
            date = tomorrow,
            semester = semester,
            campuses = campuses,
            classes = classes,
            holidays = holidays,
            makeupClasses = makeups,
            wakeProfile = wakeProfile,
        )
        val hasClassesTomorrow = tomorrowSchedule.groups.isNotEmpty()

        val effectiveKind = when (requestedKind) {
            ReminderKind.EVENING -> {
                if (!eveningValid) {
                    return skipped(requestedKind, fireDate, "Nhắc tối đã tắt hoặc đã gửi hôm nay.")
                }
                if (!hasClassesTomorrow) {
                    return skipped(requestedKind, fireDate, "Ngày mai không có buổi học.")
                }
                ReminderKind.EVENING
            }
            ReminderKind.WEEKLY -> {
                if (!weeklyValid) {
                    return skipped(requestedKind, fireDate, "Nhắc tuần mới đã tắt, không phải Chủ nhật hoặc đã gửi.")
                }
                ReminderKind.WEEKLY
            }
            ReminderKind.MERGED -> {
                if (!areReminderTimesEqual(config)) {
                    return skipped(
                        requestedKind,
                        fireDate,
                        "Giờ nhắc tối và nhắc Chủ nhật không còn trùng nhau; bỏ qua nhắc gộp cũ để đồng bộ lại.",
                    )
                }
                when {
                    eveningValid && hasClassesTomorrow && weeklyValid -> ReminderKind.MERGED
                    weeklyValid -> ReminderKind.WEEKLY
                    eveningValid && hasClassesTomorrow -> ReminderKind.EVENING
                    else -> return skipped(requestedKind, fireDate, "Không có nhắc nào hợp lệ tại thời điểm này.")
                }
            }
        }

        val overrideMap = alarmOverrides.associateBy { it.alarmKey }
        val checklistMap = checklists.associateBy { it.subjectKey }

        return when (effectiveKind) {
            ReminderKind.EVENING -> {
                val content = buildEveningText(tomorrow, tomorrowSchedule, overrideMap, wakeProfile, checklistMap)
                ReminderFireDecision(
                    kind = ReminderKind.EVENING,
                    shouldSend = true,
                    fireDate = fireDate,
                    title = content.first,
                    body = content.second,
                    primaryTarget = TARGET_TOMORROW,
                    primaryDateIso = tomorrow.toIsoString(),
                    secondaryTarget = null,
                    secondaryDateIso = null,
                    dedupKey = buildDedupKey(ReminderKind.EVENING, fireDate),
                )
            }
            ReminderKind.WEEKLY -> {
                if (fireDate.weekdayOrder != 6 && isScheduleEnd(fireDate, classes)) {
                    return ReminderFireDecision(
                        kind = ReminderKind.WEEKLY,
                        shouldSend = true,
                        fireDate = fireDate,
                        title = "Lịch học sắp kết thúc",
                        body = "Bạn có muốn cập nhật thời khóa biểu để tiếp tục nhận báo thức không? Chạm để nhập lịch mới.",
                        primaryTarget = TARGET_IMPORT,
                        primaryDateIso = fireDate.plusDays(1).toIsoString(),
                        repeatRange = TimetableRepeatRange.recent(classes, fireDate),
                        dedupKey = buildDedupKey(ReminderKind.WEEKLY, fireDate),
                    )
                }
                val overview = buildNextWeekOverview(fireDate, semester, campuses, classes, holidays, makeups, wakeProfile)
                val content = buildWeeklyText(overview)
                ReminderFireDecision(
                    kind = ReminderKind.WEEKLY,
                    shouldSend = true,
                    fireDate = fireDate,
                    title = content.first,
                    body = content.second,
                    primaryTarget = TARGET_NEXT_WEEK,
                    primaryDateIso = overview.weekStart.toIsoString(),
                    secondaryTarget = null,
                    secondaryDateIso = null,
                    dedupKey = buildDedupKey(ReminderKind.WEEKLY, fireDate),
                )
            }
            ReminderKind.MERGED -> {
                val overview = buildNextWeekOverview(fireDate, semester, campuses, classes, holidays, makeups, wakeProfile)
                val eveningText = buildEveningText(tomorrow, tomorrowSchedule, overrideMap, wakeProfile, checklistMap)
                val weeklyText = buildWeeklyText(overview)
                ReminderFireDecision(
                    kind = ReminderKind.MERGED,
                    shouldSend = true,
                    fireDate = fireDate,
                    title = "Lịch tuần mới & chuẩn bị ngày mai",
                    body = "${weeklyText.second}\n\nNgày mai (${tomorrow.toShortDisplay()}):\n${eveningText.second}",
                    primaryTarget = TARGET_NEXT_WEEK,
                    primaryDateIso = overview.weekStart.toIsoString(),
                    secondaryTarget = TARGET_TOMORROW,
                    secondaryDateIso = tomorrow.toIsoString(),
                    dedupKey = buildDedupKey(ReminderKind.MERGED, fireDate),
                )
            }
        }.let { decision ->
            if (effectiveKind == ReminderKind.WEEKLY || effectiveKind == ReminderKind.MERGED) {
                decision.copy(repeatRange = TimetableRepeatRange.recent(classes, fireDate))
            } else decision
        }
    }

    private fun skipped(kind: ReminderKind, date: SimpleDate, reason: String) =
        ReminderFireDecision(
            kind = kind,
            shouldSend = false,
            fireDate = date,
            skipReason = reason,
        )

    private fun buildEveningText(
        tomorrow: SimpleDate,
        schedule: DayScheduleResult,
        overrideMap: Map<String, AlarmOverrideEntity>,
        wakeProfile: WakeProfileEntity,
        checklistMap: Map<String, SubjectChecklistEntity>,
    ): Pair<String, String> {
        val firstGroup = schedule.groups.first()
        val alarmKey = AlarmPlanEngine.buildAlarmKey(firstGroup)
        val fingerprint = AlarmPlanEngine.computeFingerprint(firstGroup, wakeProfile)
        val matchingOverride = overrideMap[alarmKey]?.takeIf { it.sourceFingerprint == fingerprint }

        val wakeTimeText = if (matchingOverride?.manualWakeTime != null && matchingOverride.manualWakeDateIso != null) {
            matchingOverride.manualWakeTime
        } else {
            val lead = (matchingOverride?.customPrepMinutes ?: firstGroup.prepMinutes) +
                (matchingOverride?.customCommuteMinutes ?: firstGroup.commuteMinutes) +
                (matchingOverride?.customBufferMinutes ?: firstGroup.safetyBufferMinutes)
            AlarmPlanEngine.calculateWakeDateTime(tomorrow, firstGroup.firstStartMinutes, lead).timeText
        }

        val lines = mutableListOf<String>()
        lines.add("Dậy dự kiến: $wakeTimeText")

        val packingItems = linkedSetOf<String>()
        schedule.occurrences.forEach { occ ->
            lines.add("• ${occ.subject} (${occ.startTime}–${occ.endTime}, P.${occ.room})")
            val items = checklistMap[normalizeSubjectKey(occ.subject)]?.itemList().orEmpty()
            packingItems.addAll(items)
        }

        if (packingItems.isNotEmpty()) {
            lines.add("Đồ cần mang: ${packingItems.joinToString(", ")}")
        } else {
            lines.add("Đồ cần mang: Chưa thiết lập danh sách theo môn.")
        }

        val title = "Chuẩn bị học ngày mai (${tomorrow.toShortDisplay()})"
        return title to lines.joinToString("\n")
    }

    private fun buildWeeklyText(overview: NextWeekOverview): Pair<String, String> {
        val weekLabel = overview.weekInfo?.let {
            val parity = if (it.parity == com.example.ui.model.WeekParity.ODD) "Lẻ" else "Chẵn"
            "Tuần ${it.weekNumber} ($parity)"
        } ?: "${overview.weekStart.toShortDisplay()}–${overview.weekEnd.toShortDisplay()}"

        val parts = mutableListOf<String>()
        parts.add("$weekLabel: ${overview.totalOccurrences} tiết trong ${overview.activeDaysCount} ngày (${overview.totalSessionGroups} ca).")
        if (overview.holidaysInWeek.isNotEmpty()) {
            parts.add("Nghỉ lễ: ${overview.holidaysInWeek.joinToString(", ") { it.title }}.")
        }
        if (overview.confirmedMakeups.isNotEmpty()) {
            parts.add("Học bù đã xác nhận: ${overview.confirmedMakeups.size} buổi.")
        }
        if (overview.pendingMakeups.isNotEmpty()) {
            parts.add("Học bù chờ xác nhận: ${overview.pendingMakeups.size} buổi.")
        }
        if (overview.overlapCount > 0) {
            parts.add("Cảnh báo: ${overview.overlapCount} lịch trùng giờ.")
        }
        parts.add("Hãy kiểm tra và cập nhật thời khóa biểu nếu có lịch mới.")

        return "Kiểm tra lịch tuần mới ($weekLabel)" to parts.joinToString(" ")
    }
}
