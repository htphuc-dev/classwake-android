package com.example.data.repository

import com.example.data.local.CampusDao
import com.example.data.local.CampusEntity
import com.example.data.local.ClassWakeDatabase
import com.example.data.local.HolidayDao
import com.example.data.local.HolidayEntity
import com.example.data.local.MakeupClassDao
import com.example.data.local.MakeupClassEntity
import com.example.data.local.SemesterConfigDao
import com.example.data.local.SemesterConfigEntity
import com.example.data.local.TimetableClassDao
import com.example.data.local.TimetableClassEntity
import com.example.data.local.WakeProfileDao
import com.example.data.local.WakeProfileEntity
import com.example.data.util.SimpleDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TimetableRepository(
    private val campusDao: CampusDao,
    private val semesterConfigDao: SemesterConfigDao,
    private val wakeProfileDao: WakeProfileDao,
    private val timetableClassDao: TimetableClassDao,
    private val holidayDao: HolidayDao,
    private val makeupClassDao: MakeupClassDao,
) {
    val campuses: Flow<List<CampusEntity>> = campusDao.observeAll()
    val classes: Flow<List<TimetableClassEntity>> = timetableClassDao.observeAll()
    val holidays: Flow<List<HolidayEntity>> = holidayDao.observeAll()
    val makeupClasses: Flow<List<MakeupClassEntity>> = makeupClassDao.observeAll()

    val semesterConfig: Flow<SemesterConfigEntity> = semesterConfigDao.observe().map {
        it ?: ClassWakeDatabase.defaultSemesterConfig()
    }

    val wakeProfile: Flow<WakeProfileEntity> = wakeProfileDao.observe().map {
        it ?: WakeProfileEntity()
    }

    suspend fun ensureDefaultsSeeded() {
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

    suspend fun clearTimetableRecords() {
        timetableClassDao.deleteAll()
        holidayDao.deleteAll()
        makeupClassDao.deleteAll()
    }

    /**
     * Nạp bộ dữ liệu mẫu cục bộ vào Room để người dùng dễ thử nghiệm:
     * - Môn hàng tuần, tuần lẻ, tuần chẵn
     * - Nhóm môn cùng cơ sở cách nhau 15 phút & 60 phút
     * - Cặp môn trùng giờ để minh họa cảnh báo trùng lịch
     * - Một ngày nghỉ lễ & một buổi học bù đã xác nhận + một buổi chờ xác nhận
     */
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

        // Thứ Hai: 2 môn liền mạch cùng Cơ sở chính (nghỉ 15 phút -> gộp chung) + 1 môn cách > 60 phút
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

        // Thứ Ba: 1 môn tuần lẻ + 1 môn tuần chẵn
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

        // Thứ Tư: 2 môn cách đúng 60 phút (gộp chung)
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

        // Thứ Năm: minh họa trùng giờ cùng cơ sở để người dùng thấy cảnh báo trực quan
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

        // Thứ Sáu: môn học buổi sáng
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

        // Nghỉ lễ mẫu vào Thứ Bảy tuần hiện tại
        val holidayDate = weekStart.plusDays(5)
        holidayDao.insert(
            HolidayEntity(
                title = "Ngày nghỉ toàn trường (mẫu)",
                startDateIso = holidayDate.toIsoString(),
                endDateIso = holidayDate.toIsoString(),
                note = "Tạm nghỉ các lớp thời khóa biểu thường quy.",
            ),
        )

        // 1 buổi học bù đã xác nhận (Thứ Sáu tuần hiện tại, nối tiếp môn Mạng máy tính sau 25 phút!)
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

        // 1 buổi học bù chờ xác nhận (không tính vào nhóm tiết học/báo thức)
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
