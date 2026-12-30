package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.alarm.AlarmPermissionHelper
import com.example.alarm.AlarmScheduler
import com.example.data.local.AlarmOverrideEntity
import com.example.data.local.AlarmSuppressionEntity
import com.example.data.local.CampusEntity
import com.example.data.local.ClassWakeDatabase
import com.example.data.local.HolidayEntity
import com.example.data.local.MakeupClassEntity
import com.example.data.local.ReminderConfigEntity
import com.example.data.local.ScheduledAlarmEntity
import com.example.data.local.SemesterConfigEntity
import com.example.data.local.SubjectChecklistEntity
import com.example.data.local.TimetableClassEntity
import com.example.data.local.WakeProfileEntity
import com.example.data.repository.TimetableRepository
import com.example.data.util.SimpleDate
import com.example.domain.AlarmPlanEngine
import com.example.domain.DayScheduleResult
import com.example.domain.NextWeekOverview
import com.example.domain.PlannedAlarm
import com.example.domain.PlannedReminderRun
import com.example.domain.ReminderFireDecision
import com.example.domain.ReminderKind
import com.example.domain.ReminderPlanEngine
import com.example.domain.SessionGroup
import com.example.domain.SuppressionScope
import com.example.domain.TimetableEngine
import com.example.domain.WeekInfo
import com.example.ui.model.ScheduleTab
import com.example.ui.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReminderNavRequest(
    val target: String,
    val dateIso: String?,
)

data class LocalUiControls(
    val today: SimpleDate = SimpleDate.today(),
    val selectedDate: SimpleDate = SimpleDate.today(),
    val scheduleTab: ScheduleTab = ScheduleTab.DAY,
    val message: String? = null,
    val showConsentDialog: Boolean = false,
    val hasExactAlarmPermission: Boolean = true,
    val hasNotificationPermission: Boolean = true,
    val pendingReminderNav: ReminderNavRequest? = null,
)

private data class RepoSnapshot(
    val campuses: List<CampusEntity>,
    val semester: SemesterConfigEntity,
    val wakeProfile: WakeProfileEntity,
    val classes: List<TimetableClassEntity>,
    val holidays: List<HolidayEntity>,
    val makeups: List<MakeupClassEntity>,
    val overrides: List<AlarmOverrideEntity>,
    val suppressions: List<AlarmSuppressionEntity>,
    val scheduledAlarms: List<ScheduledAlarmEntity>,
    val reminderConfig: ReminderConfigEntity,
    val subjectChecklists: List<SubjectChecklistEntity>,
)

data class ClassWakeUiState(
    val isLoading: Boolean = true,
    val today: SimpleDate = SimpleDate.today(),
    val selectedDate: SimpleDate = SimpleDate.today(),
    val scheduleTab: ScheduleTab = ScheduleTab.DAY,
    val campuses: List<CampusEntity> = emptyList(),
    val semesterConfig: SemesterConfigEntity = ClassWakeDatabase.defaultSemesterConfig(),
    val wakeProfile: WakeProfileEntity = WakeProfileEntity(),
    val classes: List<TimetableClassEntity> = emptyList(),
    val holidays: List<HolidayEntity> = emptyList(),
    val makeupClasses: List<MakeupClassEntity> = emptyList(),
    val alarmOverrides: List<AlarmOverrideEntity> = emptyList(),
    val alarmSuppressions: List<AlarmSuppressionEntity> = emptyList(),
    val scheduledAlarms: List<ScheduledAlarmEntity> = emptyList(),
    val reminderConfig: ReminderConfigEntity = ReminderConfigEntity(),
    val subjectChecklists: List<SubjectChecklistEntity> = emptyList(),
    val plannedAlarms: List<PlannedAlarm> = emptyList(),
    val plannedReminders: List<PlannedReminderRun> = emptyList(),
    val nextWeekOverview: NextWeekOverview? = null,
    val daySchedule: DayScheduleResult? = null,
    val weekDaySchedules: List<DayScheduleResult> = emptyList(),
    val upcomingDays: List<DayScheduleResult> = emptyList(),
    val hasExactAlarmPermission: Boolean = true,
    val hasNotificationPermission: Boolean = true,
    val showConsentDialog: Boolean = false,
    val skippedPastCount: Int = 0,
    val statusMessage: String? = null,
    val pendingReminderNav: ReminderNavRequest? = null,
) {
    val themeMode: ThemeMode
        get() = ThemeMode.fromName(wakeProfile.themeMode)

    val selectedWeekInfo: WeekInfo?
        get() = TimetableEngine.computeWeekInfo(selectedDate, semesterConfig)

    val upcomingGroups: List<SessionGroup>
        get() = upcomingDays.flatMap { it.groups }

    val nextPlannedAlarm: PlannedAlarm?
        get() = plannedAlarms.firstOrNull { !it.isSuppressed && it.status != com.example.domain.PlannedAlarmStatus.SKIPPED_PAST }

    val scheduledRegularCount: Int
        get() = scheduledAlarms.count { !it.isSnooze }

    val upcomingOverlapCount: Int
        get() = upcomingDays.sumOf { it.allOverlaps.size }
}

class ClassWakeViewModel(
    private val repository: TimetableRepository,
    private val alarmScheduler: AlarmScheduler,
    private val checkExactAlarmPermission: () -> Boolean,
    private val checkNotificationPermission: () -> Boolean,
    private val syncRemindersAction: suspend () -> Int = { 0 },
) : ViewModel() {

    private val localControls = MutableStateFlow(
        LocalUiControls(
            hasExactAlarmPermission = checkExactAlarmPermission(),
            hasNotificationPermission = checkNotificationPermission(),
        ),
    )

    private val repoFlow = combine(
        repository.campuses,
        repository.semesterConfig,
        repository.wakeProfile,
        repository.classes,
        repository.holidays,
        repository.makeupClasses,
        repository.alarmOverrides,
        repository.alarmSuppressions,
        repository.scheduledAlarms,
        repository.reminderConfig,
        repository.subjectChecklists,
    ) { args: Array<Any?> ->
        @Suppress("UNCHECKED_CAST")
        RepoSnapshot(
            campuses = args[0] as List<CampusEntity>,
            semester = args[1] as SemesterConfigEntity,
            wakeProfile = args[2] as WakeProfileEntity,
            classes = args[3] as List<TimetableClassEntity>,
            holidays = args[4] as List<HolidayEntity>,
            makeups = args[5] as List<MakeupClassEntity>,
            overrides = args[6] as List<AlarmOverrideEntity>,
            suppressions = args[7] as List<AlarmSuppressionEntity>,
            scheduledAlarms = args[8] as List<ScheduledAlarmEntity>,
            reminderConfig = args[9] as ReminderConfigEntity,
            subjectChecklists = args[10] as List<SubjectChecklistEntity>,
        )
    }

    val uiState: StateFlow<ClassWakeUiState> = combine(
        repoFlow,
        localControls,
    ) { snapshot, controls ->
        val daySchedule = TimetableEngine.resolveDaySchedule(
            date = controls.selectedDate,
            semester = snapshot.semester,
            campuses = snapshot.campuses,
            classes = snapshot.classes,
            holidays = snapshot.holidays,
            makeupClasses = snapshot.makeups,
            wakeProfile = snapshot.wakeProfile,
        )

        val weekStart = controls.selectedDate.startOfWeek()
        val weekDaySchedules = (0..6).map { offset ->
            TimetableEngine.resolveDaySchedule(
                date = weekStart.plusDays(offset),
                semester = snapshot.semester,
                campuses = snapshot.campuses,
                classes = snapshot.classes,
                holidays = snapshot.holidays,
                makeupClasses = snapshot.makeups,
                wakeProfile = snapshot.wakeProfile,
            )
        }

        val upcomingDays = TimetableEngine.resolveUpcomingDays(
            fromDate = controls.today,
            days = 14,
            semester = snapshot.semester,
            campuses = snapshot.campuses,
            classes = snapshot.classes,
            holidays = snapshot.holidays,
            makeupClasses = snapshot.makeups,
            wakeProfile = snapshot.wakeProfile,
        )

        val nowMillis = System.currentTimeMillis()
        val plan = AlarmPlanEngine.buildSyncPlan(
            fromDate = controls.today,
            horizonDays = AlarmPlanEngine.DEFAULT_SYNC_HORIZON_DAYS,
            nowEpochMillis = nowMillis,
            semester = snapshot.semester,
            campuses = snapshot.campuses,
            classes = snapshot.classes,
            holidays = snapshot.holidays,
            makeupClasses = snapshot.makeups,
            wakeProfile = snapshot.wakeProfile,
            overrides = snapshot.overrides,
            suppressions = snapshot.suppressions,
            existingSnoozes = snapshot.scheduledAlarms.filter { it.isSnooze },
            hasExactAlarmPermission = controls.hasExactAlarmPermission,
        )

        val plannedReminders = ReminderPlanEngine.planNextReminders(
            today = controls.today,
            nowEpochMillis = nowMillis,
            config = snapshot.reminderConfig,
            hasNotificationPermission = controls.hasNotificationPermission,
            semester = snapshot.semester,
            campuses = snapshot.campuses,
            classes = snapshot.classes,
            holidays = snapshot.holidays,
            makeups = snapshot.makeups,
            wakeProfile = snapshot.wakeProfile,
        )

        val nextWeekOverview = ReminderPlanEngine.buildNextWeekOverview(
            fromDate = controls.today,
            semester = snapshot.semester,
            campuses = snapshot.campuses,
            classes = snapshot.classes,
            holidays = snapshot.holidays,
            makeups = snapshot.makeups,
            wakeProfile = snapshot.wakeProfile,
        )

        ClassWakeUiState(
            isLoading = false,
            today = controls.today,
            selectedDate = controls.selectedDate,
            scheduleTab = controls.scheduleTab,
            campuses = snapshot.campuses,
            semesterConfig = snapshot.semester,
            wakeProfile = snapshot.wakeProfile,
            classes = snapshot.classes,
            holidays = snapshot.holidays,
            makeupClasses = snapshot.makeups,
            alarmOverrides = snapshot.overrides,
            alarmSuppressions = snapshot.suppressions,
            scheduledAlarms = snapshot.scheduledAlarms,
            reminderConfig = snapshot.reminderConfig,
            subjectChecklists = snapshot.subjectChecklists,
            plannedAlarms = plan.plannedAlarms,
            plannedReminders = plannedReminders,
            nextWeekOverview = nextWeekOverview,
            daySchedule = daySchedule,
            weekDaySchedules = weekDaySchedules,
            upcomingDays = upcomingDays,
            hasExactAlarmPermission = controls.hasExactAlarmPermission,
            hasNotificationPermission = controls.hasNotificationPermission,
            showConsentDialog = controls.showConsentDialog,
            skippedPastCount = plan.skippedPastCount,
            statusMessage = controls.message,
            pendingReminderNav = controls.pendingReminderNav,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ClassWakeUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultsSeeded()
            refreshPermissionsAndSync(silent = true)
        }
    }

    fun selectDate(date: SimpleDate) {
        localControls.update { it.copy(selectedDate = date) }
    }

    fun shiftWeek(deltaWeeks: Int) {
        localControls.update { it.copy(selectedDate = it.selectedDate.plusDays(deltaWeeks * 7)) }
    }

    fun jumpToToday() {
        localControls.update { it.copy(selectedDate = it.today) }
    }

    fun selectScheduleTab(tab: ScheduleTab) {
        localControls.update { it.copy(scheduleTab = tab) }
    }

    fun dismissConsentDialog() {
        localControls.update { it.copy(showConsentDialog = false) }
    }

    fun consumeMessage() {
        localControls.update { it.copy(message = null) }
    }

    private fun postMessage(text: String) {
        localControls.update { it.copy(message = text) }
    }

    fun handleReminderIntent(target: String?, dateIso: String?) {
        if (target == ReminderPlanEngine.TARGET_TOMORROW || target == ReminderPlanEngine.TARGET_NEXT_WEEK || target == ReminderPlanEngine.TARGET_IMPORT) {
            localControls.update {
                it.copy(pendingReminderNav = ReminderNavRequest(target = target, dateIso = dateIso))
            }
        }
    }

    fun consumeReminderNav() {
        localControls.update { it.copy(pendingReminderNav = null) }
    }

    fun refreshPermissionsAndSync(silent: Boolean = false) {
        val exact = checkExactAlarmPermission()
        val notif = checkNotificationPermission()
        localControls.update {
            it.copy(
                hasExactAlarmPermission = exact,
                hasNotificationPermission = notif,
            )
        }
        viewModelScope.launch {
            val report = alarmScheduler.syncAlarms()
            syncRemindersAction()
            if (!silent) {
                reportSyncFeedback(baseMessage = null, report = report)
            }
        }
    }

    private fun reportSyncFeedback(
        baseMessage: String?,
        report: com.example.alarm.AlarmSyncReport,
    ) {
        val parts = mutableListOf<String>()
        baseMessage?.let { parts.add(it) }
        if (report.plan.invalidatedOverrideLabels.isNotEmpty()) {
            val names = report.plan.invalidatedOverrideLabels.take(2).joinToString(", ")
            parts.add("Đã bỏ giờ sửa tay và tính lại do lịch/hồ sơ đổi: $names.")
        }
        if (report.plan.skippedPastCount > 0) {
            parts.add("Đã bỏ qua ${report.plan.skippedPastCount} buổi quá giờ.")
        }
        if (report.autoAlarmEnabled && !report.hasExactAlarmPermission) {
            parts.add("Thiếu quyền báo thức chính xác — lịch đã lưu nhưng chưa đặt được chuông.")
        }
        if (parts.isNotEmpty()) {
            postMessage(parts.joinToString(" "))
        }
        viewModelScope.launch { syncRemindersAction() }
    }

    // Reminders & subject packing checklists
    fun setEveningReminderEnabled(enabled: Boolean) {
        val current = uiState.value.reminderConfig
        viewModelScope.launch {
            repository.saveReminderConfig(current.copy(eveningEnabled = enabled))
            syncRemindersAction()
            postMessage(
                if (enabled) "Đã bật nhắc tối (${current.eveningTime})."
                else "Đã tắt nhắc tối và hủy lịch nhắc liên quan.",
            )
        }
    }

    fun setEveningReminderTime(time: String) {
        val current = uiState.value.reminderConfig
        viewModelScope.launch {
            repository.saveReminderConfig(
                current.copy(eveningTime = time, lastEveningSentDateIso = null, lastMergedSentDateIso = null),
            )
            syncRemindersAction()
            postMessage("Đã đổi giờ nhắc tối sang $time.")
        }
    }

    fun setWeeklyReminderEnabled(enabled: Boolean) {
        val current = uiState.value.reminderConfig
        viewModelScope.launch {
            repository.saveReminderConfig(current.copy(weeklyEnabled = enabled))
            syncRemindersAction()
            postMessage(
                if (enabled) "Đã bật nhắc kiểm tra tuần mới (${current.weeklyTime} Chủ nhật)."
                else "Đã tắt nhắc tuần mới và hủy lịch nhắc liên quan.",
            )
        }
    }

    fun setWeeklyReminderTime(time: String) {
        val current = uiState.value.reminderConfig
        viewModelScope.launch {
            repository.saveReminderConfig(
                current.copy(weeklyTime = time, lastWeeklySentDateIso = null, lastMergedSentDateIso = null),
            )
            syncRemindersAction()
            postMessage("Đã đổi giờ nhắc Chủ nhật sang $time.")
        }
    }

    fun saveSubjectChecklist(subjectName: String, itemsNewline: String) {
        val key = ReminderPlanEngine.normalizeSubjectKey(subjectName)
        if (key.isEmpty()) return
        val displayName = subjectName.trim()
        val cleanedItems = itemsNewline.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
        viewModelScope.launch {
            if (cleanedItems.isEmpty()) {
                repository.deleteSubjectChecklist(key)
                postMessage("Đã xóa danh sách đồ cần mang cho \"$displayName\".")
            } else {
                repository.saveSubjectChecklist(
                    SubjectChecklistEntity(
                        subjectKey = key,
                        subjectDisplayName = displayName,
                        itemsNewline = cleanedItems,
                    ),
                )
                postMessage("Đã lưu danh sách đồ cần mang cho \"$displayName\".")
            }
        }
    }

    fun deleteSubjectChecklist(subjectKey: String) {
        viewModelScope.launch {
            repository.deleteSubjectChecklist(subjectKey)
            postMessage("Đã xóa danh sách đồ cần mang.")
        }
    }

    fun buildEveningPreview(): ReminderFireDecision {
        val state = uiState.value
        return ReminderPlanEngine.evaluateAtFireTime(
            fireDate = state.today,
            requestedKind = ReminderKind.EVENING,
            config = state.reminderConfig.copy(eveningEnabled = true, lastEveningSentDateIso = null, lastMergedSentDateIso = null),
            hasNotificationPermission = true,
            semester = state.semesterConfig,
            campuses = state.campuses,
            classes = state.classes,
            holidays = state.holidays,
            makeups = state.makeupClasses,
            wakeProfile = state.wakeProfile,
            alarmOverrides = state.alarmOverrides,
            checklists = state.subjectChecklists,
        )
    }

    // Theme, auto-alarm & local wake profile
    fun setThemeMode(mode: ThemeMode) {
        val current = uiState.value.wakeProfile
        viewModelScope.launch {
            repository.saveWakeProfile(current.copy(themeMode = mode.name))
        }
    }

    fun setAutoAlarmEnabled(enabled: Boolean) {
        localControls.update { it.copy(showConsentDialog = false) }
        val current = uiState.value.wakeProfile
        viewModelScope.launch {
            repository.saveWakeProfile(current.copy(autoAlarmEnabled = enabled))
            if (!enabled) {
                alarmScheduler.cancelAllAlarms()
                postMessage("Đã tắt báo thức tự động và hủy toàn bộ chuông đã đặt / báo lại.")
            } else {
                val report = alarmScheduler.syncAlarms()
                val msg = if (report.hasExactAlarmPermission) {
                    "Đã bật và đặt ${report.scheduledCount} chuông báo thức."
                } else {
                    "Đã bật chế độ tự động nhưng còn thiếu quyền báo thức chính xác."
                }
                reportSyncFeedback(msg, report)
            }
        }
    }

    fun setMathChallengeEnabled(enabled: Boolean) {
        val current = uiState.value.wakeProfile
        viewModelScope.launch {
            repository.saveWakeProfile(current.copy(mathChallengeEnabled = enabled))
            postMessage(
                if (enabled) "Đã bật thử thách toán học khi tắt chuông."
                else "Đã tắt thử thách toán học.",
            )
        }
    }

    fun adjustPrepMinutes(delta: Int) {
        val current = uiState.value.wakeProfile
        val updated = (current.prepMinutes + delta).coerceIn(15, 120)
        viewModelScope.launch {
            repository.saveWakeProfile(current.copy(prepMinutes = updated))
            reportSyncFeedback("Đã cập nhật thời gian chuẩn bị ($updated phút).", alarmScheduler.syncAlarms())
        }
    }

    fun adjustDefaultCommuteMinutes(delta: Int) {
        val current = uiState.value.wakeProfile
        val updated = (current.defaultCommuteMinutes + delta).coerceIn(5, 90)
        viewModelScope.launch {
            repository.saveWakeProfile(current.copy(defaultCommuteMinutes = updated))
            reportSyncFeedback("Đã cập nhật thời gian di chuyển mặc định ($updated phút).", alarmScheduler.syncAlarms())
        }
    }

    fun adjustSafetyBufferMinutes(delta: Int) {
        val current = uiState.value.wakeProfile
        val updated = (current.safetyBufferMinutes + delta).coerceIn(0, 45)
        viewModelScope.launch {
            repository.saveWakeProfile(current.copy(safetyBufferMinutes = updated))
            reportSyncFeedback("Đã cập nhật thời gian dự phòng ($updated phút).", alarmScheduler.syncAlarms())
        }
    }

    // Semester config
    fun saveSemesterConfig(config: SemesterConfigEntity) {
        viewModelScope.launch {
            repository.saveSemesterConfig(config)
            reportSyncFeedback("Đã lưu cấu hình học kỳ và đồng bộ báo thức.", alarmScheduler.syncAlarms())
        }
    }

    // Campuses
    fun saveCampus(campus: CampusEntity) {
        viewModelScope.launch {
            repository.saveCampus(campus)
            val report = alarmScheduler.syncAlarms()
            reportSyncFeedback(
                if (campus.id == 0L) "Đã thêm cơ sở học mới." else "Đã cập nhật cơ sở học.",
                report,
            )
        }
    }

    fun deleteCampus(campus: CampusEntity) {
        viewModelScope.launch {
            val deleted = repository.deleteCampusIfUnused(campus)
            if (deleted) {
                postMessage("Đã xóa cơ sở học.")
            } else {
                postMessage("Không thể xóa cơ sở đang được gắn với môn học hoặc lịch bù.")
            }
        }
    }

    // Timetable classes
    fun saveClass(entity: TimetableClassEntity) {
        viewModelScope.launch {
            repository.saveClass(entity)
            val report = alarmScheduler.syncAlarms()
            val promptConsent = !report.autoAlarmEnabled && report.plan.plannedAlarms.isNotEmpty()
            if (promptConsent) {
                localControls.update { it.copy(showConsentDialog = true) }
            }
            reportSyncFeedback(
                if (entity.id == 0L) "Đã lưu môn học vào thời khóa biểu." else "Đã cập nhật môn học.",
                report,
            )
        }
    }

    fun deleteClass(entity: TimetableClassEntity) {
        viewModelScope.launch {
            repository.deleteClass(entity)
            reportSyncFeedback("Đã xóa môn học và hủy chuông cũ liên quan.", alarmScheduler.syncAlarms())
        }
    }

    fun confirmOcrImport(
        confirmedDrafts: List<com.example.domain.ocr.OcrDraftClass>,
        start: SimpleDate,
        end: SimpleDate,
        onSaved: () -> Unit = {},
    ) {
        val entities = confirmedDrafts
            .filter { it.selected && !it.hasBlockingErrors }
            .mapNotNull { it.toEntityOrNull() }
            .map { it.copy(startDateIso = start.toIsoString(), endDateIso = end.toIsoString(), weekRule = "WEEKLY") }
        if (end < start || end.toEpochDay() - start.toEpochDay() > 6) return
        if (entities.isEmpty()) {
            postMessage("Không có môn học hợp lệ nào để lưu.")
            return
        }
        viewModelScope.launch {
            entities.forEach { entity -> repository.saveClass(entity) }
            val profile = repository.getWakeProfileSnapshot()
            if (!profile.autoAlarmEnabled) repository.saveWakeProfile(profile.copy(autoAlarmEnabled = true))
            val report = alarmScheduler.syncAlarms()
            syncRemindersAction()
            reportSyncFeedback("Đã lưu ${entities.size} môn học cho khoảng ngày đã chọn.", report)
            onSaved()
        }
    }

    // Holidays
    fun saveHoliday(entity: HolidayEntity) {
        viewModelScope.launch {
            repository.saveHoliday(entity)
            reportSyncFeedback(
                "Đã lưu ngày nghỉ lễ — chuông thường quy tương ứng đã tự hủy (trừ học bù đã xác nhận).",
                alarmScheduler.syncAlarms(),
            )
        }
    }

    fun deleteHoliday(entity: HolidayEntity) {
        viewModelScope.launch {
            repository.deleteHoliday(entity)
            reportSyncFeedback("Đã xóa ngày nghỉ lễ và đồng bộ lại chuông.", alarmScheduler.syncAlarms())
        }
    }

    // Makeup classes
    fun saveMakeup(entity: MakeupClassEntity) {
        viewModelScope.launch {
            repository.saveMakeup(entity)
            val report = alarmScheduler.syncAlarms()
            val status = if (entity.isConfirmed) "đã xác nhận" else "chờ xác nhận"
            if (entity.isConfirmed && !report.autoAlarmEnabled) {
                localControls.update { it.copy(showConsentDialog = true) }
            }
            reportSyncFeedback("Đã lưu buổi học bù ($status).", report)
        }
    }

    fun setMakeupConfirmed(entity: MakeupClassEntity, confirmed: Boolean) {
        viewModelScope.launch {
            repository.setMakeupConfirmed(entity, confirmed)
            reportSyncFeedback(
                if (confirmed) "Đã xác nhận buổi học bù — đã tính vào lịch & báo thức."
                else "Đã chuyển buổi học bù về chờ xác nhận.",
                alarmScheduler.syncAlarms(),
            )
        }
    }

    fun deleteMakeup(entity: MakeupClassEntity) {
        viewModelScope.launch {
            repository.deleteMakeup(entity)
            reportSyncFeedback("Đã xóa buổi học bù.", alarmScheduler.syncAlarms())
        }
    }

    // Per-session alarm overrides & suppressions
    fun saveAlarmOverride(override: AlarmOverrideEntity) {
        viewModelScope.launch {
            repository.saveAlarmOverride(override)
            reportSyncFeedback("Đã lưu giờ chuông / thời gian chuẩn bị riêng.", alarmScheduler.syncAlarms())
        }
    }

    fun resetAlarmOverride(alarmKey: String) {
        viewModelScope.launch {
            repository.deleteAlarmOverride(alarmKey)
            reportSyncFeedback("Đã đặt lại về giờ tính tự động.", alarmScheduler.syncAlarms())
        }
    }

    fun suppressAlarm(planned: PlannedAlarm, scope: SuppressionScope) {
        val label = planned.group.occurrences.firstOrNull()?.subject ?: planned.group.campusName
        val entity = when (scope) {
            SuppressionScope.SINGLE_DATE -> AlarmSuppressionEntity(
                suppressionKey = AlarmPlanEngine.buildSingleSuppressionKey(
                    planned.group.date.toIsoString(),
                    planned.group.campusId,
                    planned.group.firstStartTime,
                ),
                scope = scope.name,
                dateIso = planned.group.date.toIsoString(),
                weekdayOrder = null,
                campusId = planned.group.campusId,
                firstStartTime = planned.group.firstStartTime,
                label = "$label (${planned.group.date.toShortDisplay()})",
            )
            SuppressionScope.RECURRING_SEMESTER -> AlarmSuppressionEntity(
                suppressionKey = AlarmPlanEngine.buildRecurringSuppressionKey(
                    planned.group.date.weekdayOrder,
                    planned.group.campusId,
                    planned.group.firstStartTime,
                ),
                scope = scope.name,
                dateIso = null,
                weekdayOrder = planned.group.date.weekdayOrder,
                campusId = planned.group.campusId,
                firstStartTime = planned.group.firstStartTime,
                label = "$label (mọi tuần ${planned.group.firstStartTime})",
            )
        }
        viewModelScope.launch {
            repository.saveSuppression(entity)
            val msg = if (scope == SuppressionScope.SINGLE_DATE) {
                "Đã tắt báo thức cho ngày ${planned.group.date.toDisplayString()}."
            } else {
                "Đã tắt báo thức cho mọi tuần trong học kỳ."
            }
            reportSyncFeedback(msg, alarmScheduler.syncAlarms())
        }
    }

    fun unsuppressAlarm(suppressionKey: String) {
        viewModelScope.launch {
            repository.deleteSuppression(suppressionKey)
            reportSyncFeedback("Đã bật lại báo thức cho buổi này.", alarmScheduler.syncAlarms())
        }
    }

    // Convenience local sample loader / clear
    fun loadSampleTimetable() {
        viewModelScope.launch {
            repository.loadSampleTimetable(localControls.value.today)
            val report = alarmScheduler.syncAlarms()
            localControls.update {
                it.copy(
                    selectedDate = it.today.startOfWeek(),
                    showConsentDialog = !report.autoAlarmEnabled && report.plan.plannedAlarms.isNotEmpty(),
                )
            }
            reportSyncFeedback(
                "Đã nạp thời khóa biểu mẫu cục bộ.",
                report,
            )
        }
    }

    fun clearAllTimetable() {
        viewModelScope.launch {
            repository.clearTimetableRecords()
            alarmScheduler.cancelAllAlarms()
            syncRemindersAction()
            postMessage("Đã xóa toàn bộ môn học, nghỉ lễ, học bù và hủy mọi báo thức.")
        }
    }

    companion object {
        fun provideFactory(
            repository: TimetableRepository,
            alarmScheduler: AlarmScheduler,
            checkExactAlarmPermission: () -> Boolean,
            checkNotificationPermission: () -> Boolean,
            syncRemindersAction: suspend () -> Int = { 0 },
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ClassWakeViewModel(
                    repository = repository,
                    alarmScheduler = alarmScheduler,
                    checkExactAlarmPermission = checkExactAlarmPermission,
                    checkNotificationPermission = checkNotificationPermission,
                    syncRemindersAction = syncRemindersAction,
                ) as T
            }
        }
    }
}
