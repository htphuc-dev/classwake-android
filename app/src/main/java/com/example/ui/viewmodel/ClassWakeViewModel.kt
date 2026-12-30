package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.CampusEntity
import com.example.data.local.ClassWakeDatabase
import com.example.data.local.HolidayEntity
import com.example.data.local.MakeupClassEntity
import com.example.data.local.SemesterConfigEntity
import com.example.data.local.TimetableClassEntity
import com.example.data.local.WakeProfileEntity
import com.example.data.repository.TimetableRepository
import com.example.data.util.SimpleDate
import com.example.domain.DayScheduleResult
import com.example.domain.SessionGroup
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

data class LocalUiControls(
    val today: SimpleDate = SimpleDate.today(),
    val selectedDate: SimpleDate = SimpleDate.today(),
    val scheduleTab: ScheduleTab = ScheduleTab.DAY,
    val message: String? = null,
)

private data class RepoSnapshot(
    val campuses: List<CampusEntity>,
    val semester: SemesterConfigEntity,
    val wakeProfile: WakeProfileEntity,
    val classes: List<TimetableClassEntity>,
    val holidays: List<HolidayEntity>,
    val makeups: List<MakeupClassEntity>,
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
    val daySchedule: DayScheduleResult? = null,
    val weekDaySchedules: List<DayScheduleResult> = emptyList(),
    val upcomingDays: List<DayScheduleResult> = emptyList(),
    val statusMessage: String? = null,
) {
    val themeMode: ThemeMode
        get() = ThemeMode.fromName(wakeProfile.themeMode)

    val selectedWeekInfo: WeekInfo?
        get() = TimetableEngine.computeWeekInfo(selectedDate, semesterConfig)

    val upcomingGroups: List<SessionGroup>
        get() = upcomingDays.flatMap { it.groups }

    val nextUpcomingGroup: SessionGroup?
        get() = upcomingGroups.firstOrNull()

    val upcomingOverlapCount: Int
        get() = upcomingDays.sumOf { it.allOverlaps.size }

    val confirmedMakeupCount: Int
        get() = makeupClasses.count { it.isConfirmed }

    val pendingMakeupCount: Int
        get() = makeupClasses.count { !it.isConfirmed }
}

class ClassWakeViewModel(
    private val repository: TimetableRepository,
) : ViewModel() {

    private val localControls = MutableStateFlow(LocalUiControls())

    private val repoFlow = combine(
        repository.campuses,
        repository.semesterConfig,
        repository.wakeProfile,
        repository.classes,
        repository.holidays,
        repository.makeupClasses,
    ) { args: Array<Any?> ->
        @Suppress("UNCHECKED_CAST")
        RepoSnapshot(
            campuses = args[0] as List<CampusEntity>,
            semester = args[1] as SemesterConfigEntity,
            wakeProfile = args[2] as WakeProfileEntity,
            classes = args[3] as List<TimetableClassEntity>,
            holidays = args[4] as List<HolidayEntity>,
            makeups = args[5] as List<MakeupClassEntity>,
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
            daySchedule = daySchedule,
            weekDaySchedules = weekDaySchedules,
            upcomingDays = upcomingDays,
            statusMessage = controls.message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ClassWakeUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultsSeeded()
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

    fun consumeMessage() {
        localControls.update { it.copy(message = null) }
    }

    private fun postMessage(text: String) {
        localControls.update { it.copy(message = text) }
    }

    // Theme & local wake profile
    fun setThemeMode(mode: ThemeMode) {
        val current = uiState.value.wakeProfile
        viewModelScope.launch {
            repository.saveWakeProfile(current.copy(themeMode = mode.name))
        }
    }

    fun adjustPrepMinutes(delta: Int) {
        val current = uiState.value.wakeProfile
        val updated = (current.prepMinutes + delta).coerceIn(15, 120)
        viewModelScope.launch {
            repository.saveWakeProfile(current.copy(prepMinutes = updated))
        }
    }

    fun adjustDefaultCommuteMinutes(delta: Int) {
        val current = uiState.value.wakeProfile
        val updated = (current.defaultCommuteMinutes + delta).coerceIn(5, 90)
        viewModelScope.launch {
            repository.saveWakeProfile(current.copy(defaultCommuteMinutes = updated))
        }
    }

    fun adjustSafetyBufferMinutes(delta: Int) {
        val current = uiState.value.wakeProfile
        val updated = (current.safetyBufferMinutes + delta).coerceIn(0, 45)
        viewModelScope.launch {
            repository.saveWakeProfile(current.copy(safetyBufferMinutes = updated))
        }
    }

    // Semester config
    fun saveSemesterConfig(config: SemesterConfigEntity) {
        viewModelScope.launch {
            repository.saveSemesterConfig(config)
            postMessage("Đã lưu cấu hình học kỳ và mốc tuần.")
        }
    }

    // Campuses
    fun saveCampus(campus: CampusEntity) {
        viewModelScope.launch {
            repository.saveCampus(campus)
            postMessage(if (campus.id == 0L) "Đã thêm cơ sở học mới." else "Đã cập nhật cơ sở học.")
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
            postMessage(if (entity.id == 0L) "Đã thêm môn học vào thời khóa biểu." else "Đã cập nhật môn học.")
        }
    }

    fun deleteClass(entity: TimetableClassEntity) {
        viewModelScope.launch {
            repository.deleteClass(entity)
            postMessage("Đã xóa môn học.")
        }
    }

    // Holidays
    fun saveHoliday(entity: HolidayEntity) {
        viewModelScope.launch {
            repository.saveHoliday(entity)
            postMessage(if (entity.id == 0L) "Đã thêm lịch nghỉ lễ." else "Đã cập nhật lịch nghỉ lễ.")
        }
    }

    fun deleteHoliday(entity: HolidayEntity) {
        viewModelScope.launch {
            repository.deleteHoliday(entity)
            postMessage("Đã xóa lịch nghỉ lễ.")
        }
    }

    // Makeup classes
    fun saveMakeup(entity: MakeupClassEntity) {
        viewModelScope.launch {
            repository.saveMakeup(entity)
            val status = if (entity.isConfirmed) "đã xác nhận" else "chờ xác nhận"
            postMessage(
                if (entity.id == 0L) "Đã thêm buổi học bù ($status)."
                else "Đã cập nhật buổi học bù ($status).",
            )
        }
    }

    fun setMakeupConfirmed(entity: MakeupClassEntity, confirmed: Boolean) {
        viewModelScope.launch {
            repository.setMakeupConfirmed(entity, confirmed)
            postMessage(
                if (confirmed) "Đã xác nhận buổi học bù — đã tính vào lịch."
                else "Đã chuyển buổi học bù về chờ xác nhận.",
            )
        }
    }

    fun deleteMakeup(entity: MakeupClassEntity) {
        viewModelScope.launch {
            repository.deleteMakeup(entity)
            postMessage("Đã xóa buổi học bù.")
        }
    }

    // Convenience local sample data loader / reset
    fun loadSampleTimetable() {
        viewModelScope.launch {
            repository.loadSampleTimetable(localControls.value.today)
            localControls.update {
                it.copy(
                    selectedDate = it.today.startOfWeek(),
                    message = "Đã nạp thời khóa biểu mẫu cục bộ (có tuần lẻ/chẵn, gộp ca, trùng giờ, nghỉ lễ & học bù).",
                )
            }
        }
    }

    fun clearAllTimetable() {
        viewModelScope.launch {
            repository.clearTimetableRecords()
            postMessage("Đã xóa toàn bộ môn học, nghỉ lễ và học bù.")
        }
    }

    companion object {
        fun provideFactory(repository: TimetableRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ClassWakeViewModel(repository) as T
                }
            }
    }
}
