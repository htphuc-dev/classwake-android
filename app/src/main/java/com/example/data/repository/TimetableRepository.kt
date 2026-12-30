package com.example.data.repository

import com.example.data.local.AlarmOverrideDao
import com.example.data.local.AlarmOverrideEntity
import com.example.data.local.AlarmSuppressionDao
import com.example.data.local.AlarmSuppressionEntity
import com.example.data.local.CampusDao
import com.example.data.local.CampusEntity
import com.example.data.local.ClassWakeDatabase
import com.example.data.local.HolidayDao
import com.example.data.local.HolidayEntity
import com.example.data.local.MakeupClassDao
import com.example.data.local.MakeupClassEntity
import com.example.data.local.ReminderConfigDao
import com.example.data.local.ReminderConfigEntity
import com.example.data.local.ScheduledAlarmDao
import com.example.data.local.ScheduledAlarmEntity
import com.example.data.local.SemesterConfigDao
import com.example.data.local.SemesterConfigEntity
import com.example.data.local.SubjectChecklistDao
import com.example.data.local.SubjectChecklistEntity
import com.example.data.local.TimetableClassDao
import com.example.data.local.TimetableClassEntity
import com.example.data.local.WakeProfileDao
import com.example.data.local.WakeProfileEntity
import com.example.data.util.SimpleDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class TimetableRepository(
    private val campusDao: CampusDao,
    private val semesterConfigDao: SemesterConfigDao,
    private val wakeProfileDao: WakeProfileDao,
    private val timetableClassDao: TimetableClassDao,
    private val holidayDao: HolidayDao,
    private val makeupClassDao: MakeupClassDao,
    private val alarmOverrideDao: AlarmOverrideDao,
    private val alarmSuppressionDao: AlarmSuppressionDao,
    private val scheduledAlarmDao: ScheduledAlarmDao,
    private val reminderConfigDao: ReminderConfigDao,
    private val subjectChecklistDao: SubjectChecklistDao,
) {
    val campuses: Flow<List<CampusEntity>> = campusDao.observeAll()
    val classes: Flow<List<TimetableClassEntity>> = timetableClassDao.observeAll()
    val holidays: Flow<List<HolidayEntity>> = holidayDao.observeAll()
    val makeupClasses: Flow<List<MakeupClassEntity>> = makeupClassDao.observeAll()
    val alarmOverrides: Flow<List<AlarmOverrideEntity>> = alarmOverrideDao.observeAll()
    val alarmSuppressions: Flow<List<AlarmSuppressionEntity>> = alarmSuppressionDao.observeAll()
    val scheduledAlarms: Flow<List<ScheduledAlarmEntity>> = scheduledAlarmDao.observeAll()

    val semesterConfig: Flow<SemesterConfigEntity> = semesterConfigDao.observe().map {
        it ?: ClassWakeDatabase.defaultSemesterConfig()
    }

    val wakeProfile: Flow<WakeProfileEntity> = wakeProfileDao.observe().map {
        it ?: WakeProfileEntity()
    }

    val reminderConfig: Flow<ReminderConfigEntity> = reminderConfigDao.observe().map {
        it ?: ReminderConfigEntity()
    }

    val subjectChecklists: Flow<List<SubjectChecklistEntity>> = subjectChecklistDao.observeAll()

    suspend fun getCampusesSnapshot(): List<CampusEntity> = campusDao.getAll()
    suspend fun getSemesterSnapshot(): SemesterConfigEntity =
        semesterConfigDao.get() ?: ClassWakeDatabase.defaultSemesterConfig()
    suspend fun getWakeProfileSnapshot(): WakeProfileEntity =
        wakeProfileDao.get() ?: WakeProfileEntity()
    suspend fun getClassesSnapshot(): List<TimetableClassEntity> = timetableClassDao.getAll()
    suspend fun getHolidaysSnapshot(): List<HolidayEntity> = holidayDao.getAll()
    suspend fun getMakeupsSnapshot(): List<MakeupClassEntity> = makeupClassDao.getAll()
    suspend fun getOverridesSnapshot(): List<AlarmOverrideEntity> = alarmOverrideDao.getAll()
    suspend fun getSuppressionsSnapshot(): List<AlarmSuppressionEntity> = alarmSuppressionDao.getAll()
    suspend fun getScheduledAlarmsSnapshot(): List<ScheduledAlarmEntity> = scheduledAlarmDao.getAll()
    suspend fun getSnoozesSnapshot(): List<ScheduledAlarmEntity> = scheduledAlarmDao.getAllSnoozes()
    suspend fun getReminderConfigSnapshot(): ReminderConfigEntity =
        reminderConfigDao.get() ?: ReminderConfigEntity()
    suspend fun getSubjectChecklistsSnapshot(): List<SubjectChecklistEntity> =
        subjectChecklistDao.getAll()

    private companion object {
        val defaultsMutex = Mutex()
    }

    suspend fun ensureDefaultsSeeded() = defaultsMutex.withLock {
        if (campusDao.getAll().isEmpty()) {
            campusDao.insert(CampusEntity(name = "Cơ sở chính", address = "Khu A – Trung tâm", commuteMinutes = 20))
            campusDao.insert(CampusEntity(name = "Cơ sở 2", address = "Khu thực hành", commuteMinutes = 35))
        }
        if (semesterConfigDao.get() == null) {
            semesterConfigDao.upsert(ClassWakeDatabase.defaultSemesterConfig())
        }
        if (wakeProfileDao.get() == null) {
            wakeProfileDao.upsert(WakeProfileEntity())
        }
        if (reminderConfigDao.get() == null) {
            reminderConfigDao.upsert(ReminderConfigEntity())
        }
    }

    // Campuses
    suspend fun saveCampus(campus: CampusEntity): Long =
        if (campus.id == 0L) campusDao.insert(campus) else {
            campusDao.update(campus)
            campus.id
        }

    suspend fun deleteCampusIfUnused(campus: CampusEntity): Boolean {
        val usedByClasses = campusDao.countClassesUsingCampus(campus.id)
        val usedByMakeups = campusDao.countMakeupsUsingCampus(campus.id)
        if (usedByClasses > 0 || usedByMakeups > 0) return false
        campusDao.delete(campus)
        return true
    }

    // Semester config
    suspend fun saveSemesterConfig(config: SemesterConfigEntity) {
        semesterConfigDao.upsert(config.copy(id = 1))
    }

    // Local wake profile
    suspend fun saveWakeProfile(profile: WakeProfileEntity) {
        wakeProfileDao.upsert(profile.copy(id = 1))
    }

    // Regular timetable classes
    suspend fun saveClass(item: TimetableClassEntity): Long =
        if (item.id == 0L) timetableClassDao.insert(item) else {
            timetableClassDao.update(item)
            item.id
        }

    suspend fun deleteClass(item: TimetableClassEntity) = timetableClassDao.delete(item)

    // Holidays
    suspend fun saveHoliday(item: HolidayEntity): Long =
        if (item.id == 0L) holidayDao.insert(item) else {
            holidayDao.update(item)
            item.id
        }

    suspend fun deleteHoliday(item: HolidayEntity) = holidayDao.delete(item)

    // Makeup classes
    suspend fun saveMakeup(item: MakeupClassEntity): Long =
        if (item.id == 0L) makeupClassDao.insert(item) else {
            makeupClassDao.update(item)
            item.id
        }

    suspend fun setMakeupConfirmed(item: MakeupClassEntity, confirmed: Boolean) {
        makeupClassDao.update(item.copy(isConfirmed = confirmed))
    }

    suspend fun deleteMakeup(item: MakeupClassEntity) = makeupClassDao.delete(item)

    // Alarm overrides
    suspend fun saveAlarmOverride(item: AlarmOverrideEntity) = alarmOverrideDao.upsert(item)
    suspend fun deleteAlarmOverride(alarmKey: String) = alarmOverrideDao.deleteByKey(alarmKey)

    // Alarm suppressions
    suspend fun saveSuppression(item: AlarmSuppressionEntity) = alarmSuppressionDao.upsert(item)
    suspend fun deleteSuppression(key: String) = alarmSuppressionDao.deleteByKey(key)

    // Scheduled alarm records
    suspend fun upsertScheduledAlarm(item: ScheduledAlarmEntity) = scheduledAlarmDao.upsert(item)
    suspend fun deleteScheduledAlarm(alarmKey: String) = scheduledAlarmDao.deleteByKey(alarmKey)
    suspend fun clearScheduledAlarms() = scheduledAlarmDao.deleteAll()

    // Reminder config & subject checklists
    suspend fun saveReminderConfig(config: ReminderConfigEntity) =
        reminderConfigDao.upsert(config.copy(id = 1))

    suspend fun saveSubjectChecklist(entity: SubjectChecklistEntity) {
        val cleanedItems = entity.itemList()
        if (cleanedItems.isEmpty()) {
            subjectChecklistDao.deleteByKey(entity.subjectKey)
        } else {
            subjectChecklistDao.upsert(
                entity.copy(
                    subjectDisplayName = entity.subjectDisplayName.trim(),
                    itemsNewline = cleanedItems.joinToString("\n"),
                ),
            )
        }
    }

    suspend fun deleteSubjectChecklist(subjectKey: String) =
        subjectChecklistDao.deleteByKey(subjectKey)

    suspend fun clearTimetableRecords() {
        timetableClassDao.deleteAll()
        holidayDao.deleteAll()
        makeupClassDao.deleteAll()
        alarmOverrideDao.deleteAll()
        alarmSuppressionDao.deleteAll()
    }

    suspend fun loadSampleTimetable(today: SimpleDate = SimpleDate.today()) {
        ensureDefaultsSeeded()
        clearTimetableRecords()

        val allCampuses = campusDao.getAll()
        val mainCampus = allCampuses.firstOrNull() ?: return
        val secondCampus = allCampuses.getOrNull(1) ?: mainCampus

        val weekStart = today.startOfWeek()
        val semesterStart = weekStart.plusDays(-7)
        val semesterEnd = weekStart.plusDays(7 * 12 + 6)
        semesterConfigDao.upsert(
            SemesterConfigEntity(
                id = 1,
                name = "Học kỳ 1 (Mẫu cục bộ)",
                startDateIso = semesterStart.toIsoString(),
                endDateIso = semesterEnd.toIsoString(),
                weekAnchorDateIso = weekStart.toIsoString(),
                anchorWeekNumber = 1,
            ),
        )

        timetableClassDao.insert(
            TimetableClassEntity(
                subject = "Lập trình thiết bị di động",
                weekdayOrder = 0,
                startTime = "07:30",
                endTime = "09:15",
                room = "A302",
                lecturer = "ThS. Nguyễn Minh Khôi",
                sessionType = "LECTURE",
                weekRule = "WEEKLY",
                campusId = mainCampus.id,
            ),
        )
        timetableClassDao.insert(
            TimetableClassEntity(
                subject = "Cấu trúc dữ liệu & Giải thuật",
                weekdayOrder = 0,
                startTime = "09:30",
                endTime = "11:15",
                room = "A305",
                lecturer = "TS. Trần Thu Hà",
                sessionType = "SEMINAR",
                weekRule = "WEEKLY",
                campusId = mainCampus.id,
            ),
        )
        timetableClassDao.insert(
            TimetableClassEntity(
                subject = "Thực hành Android Compose",
                weekdayOrder = 0,
                startTime = "13:30",
                endTime = "16:00",
                room = "Lab 204",
                lecturer = "ThS. Lê Hoàng Nam",
                sessionType = "LAB",
                weekRule = "ODD",
                campusId = secondCampus.id,
            ),
        )

        timetableClassDao.insert(
            TimetableClassEntity(
                subject = "Xác suất & Thống kê",
                weekdayOrder = 1,
                startTime = "08:00",
                endTime = "10:15",
                room = "C201",
                lecturer = "TS. Phạm Quốc Bảo",
                sessionType = "LECTURE",
                weekRule = "ODD",
                campusId = mainCampus.id,
            ),
        )
        timetableClassDao.insert(
            TimetableClassEntity(
                subject = "Tiếng Anh chuyên ngành CNTT",
                weekdayOrder = 1,
                startTime = "08:00",
                endTime = "10:00",
                room = "B108",
                lecturer = "Cô Vũ Ngọc Linh",
                sessionType = "SEMINAR",
                weekRule = "EVEN",
                campusId = mainCampus.id,
            ),
        )

        timetableClassDao.insert(
            TimetableClassEntity(
                subject = "Cơ sở dữ liệu",
                weekdayOrder = 2,
                startTime = "07:30",
                endTime = "09:00",
                room = "B203",
                lecturer = "TS. Đỗ Anh Tuấn",
                sessionType = "LECTURE",
                weekRule = "WEEKLY",
                campusId = mainCampus.id,
            ),
        )
        timetableClassDao.insert(
            TimetableClassEntity(
                subject = "Bài tập SQL thực hành",
                weekdayOrder = 2,
                startTime = "10:00",
                endTime = "11:30",
                room = "B204",
                lecturer = "TS. Đỗ Anh Tuấn",
                sessionType = "LAB",
                weekRule = "WEEKLY",
                campusId = mainCampus.id,
            ),
        )

        timetableClassDao.insert(
            TimetableClassEntity(
                subject = "Thiết kế giao diện UI/UX",
                weekdayOrder = 3,
                startTime = "09:00",
                endTime = "11:00",
                room = "Lab 102",
                lecturer = "ThS. Bùi Thanh Trúc",
                sessionType = "LAB",
                weekRule = "WEEKLY",
                campusId = secondCampus.id,
            ),
        )
        timetableClassDao.insert(
            TimetableClassEntity(
                subject = "Chuyên đề kỹ năng nhóm",
                weekdayOrder = 3,
                startTime = "10:30",
                endTime = "12:00",
                room = "P205",
                lecturer = "Cô Lý Hải Yến",
                sessionType = "SEMINAR",
                weekRule = "WEEKLY",
                campusId = secondCampus.id,
            ),
        )

        timetableClassDao.insert(
            TimetableClassEntity(
                subject = "Mạng máy tính",
                weekdayOrder = 4,
                startTime = "07:30",
                endTime = "09:50",
                room = "C304",
                lecturer = "TS. Hoàng Gia Huy",
                sessionType = "LECTURE",
                weekRule = "WEEKLY",
                campusId = mainCampus.id,
            ),
        )

        val holidayDate = weekStart.plusDays(5)
        holidayDao.insert(
            HolidayEntity(
                title = "Ngày nghỉ toàn trường (mẫu)",
                startDateIso = holidayDate.toIsoString(),
                endDateIso = holidayDate.toIsoString(),
                note = "Tạm nghỉ các lớp thời khóa biểu thường quy.",
            ),
        )

        val confirmedMakeupDate = weekStart.plusDays(4)
        makeupClassDao.insert(
            MakeupClassEntity(
                subject = "Học bù: Đồ án cơ sở",
                dateIso = confirmedMakeupDate.toIsoString(),
                startTime = "10:15",
                endTime = "11:45",
                room = "C306",
                lecturer = "ThS. Nguyễn Minh Khôi",
                sessionType = "SEMINAR",
                campusId = mainCampus.id,
                replacesDateIso = weekStart.plusDays(-7).toIsoString(),
                isConfirmed = true,
                note = "Đã xác nhận với giảng viên.",
            ),
        )

        val pendingMakeupDate = weekStart.plusDays(11)
        makeupClassDao.insert(
            MakeupClassEntity(
                subject = "Dự kiến bù: Xác suất & Thống kê",
                dateIso = pendingMakeupDate.toIsoString(),
                startTime = "14:00",
                endTime = "16:00",
                room = "C201",
                lecturer = "TS. Phạm Quốc Bảo",
                sessionType = "LECTURE",
                campusId = mainCampus.id,
                isConfirmed = false,
                note = "Chưa xác nhận phòng học.",
            ),
        )
    }
}
