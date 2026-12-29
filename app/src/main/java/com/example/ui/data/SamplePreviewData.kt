package com.example.ui.data

import com.example.ui.model.ClassSession
import com.example.ui.model.SessionType
import com.example.ui.model.WakeAlarm
import com.example.ui.model.Weekday

/**
 * Dữ liệu mẫu tĩnh phục vụ xem trước giao diện (không kết nối máy chủ, không lưu trữ báo thức thật).
 */
object SamplePreviewData {
    val sessions: List<ClassSession> = listOf(
        ClassSession(
            id = "s_mon_1",
            subject = "Lập trình thiết bị di động",
            weekday = Weekday.MON,
            startTime = "07:30",
            endTime = "09:50",
            room = "A302",
            lecturer = "ThS. Nguyễn Minh Khôi",
            type = SessionType.LECTURE,
        ),
        ClassSession(
            id = "s_mon_2",
            subject = "Cấu trúc dữ liệu & Giải thuật",
            weekday = Weekday.MON,
            startTime = "10:05",
            endTime = "11:45",
            room = "B105",
            lecturer = "TS. Trần Thu Hà",
            type = SessionType.SEMINAR,
        ),
        ClassSession(
            id = "s_mon_3",
            subject = "Thực hành Android Compose",
            weekday = Weekday.MON,
            startTime = "13:30",
            endTime = "16:00",
            room = "Lab 204",
            lecturer = "ThS. Lê Hoàng Nam",
            type = SessionType.LAB,
        ),
        ClassSession(
            id = "s_tue_1",
            subject = "Xác suất & Thống kê",
            weekday = Weekday.TUE,
            startTime = "08:15",
            endTime = "10:30",
            room = "C201",
            lecturer = "TS. Phạm Quốc Bảo",
            type = SessionType.LECTURE,
        ),
        ClassSession(
            id = "s_tue_2",
            subject = "Tiếng Anh chuyên ngành CNTT",
            weekday = Weekday.TUE,
            startTime = "13:00",
            endTime = "15:15",
            room = "A108",
            lecturer = "Cô Vũ Ngọc Linh",
            type = SessionType.SEMINAR,
        ),
        ClassSession(
            id = "s_wed_1",
            subject = "Cơ sở dữ liệu nâng cao",
            weekday = Weekday.WED,
            startTime = "07:30",
            endTime = "09:50",
            room = "B203",
            lecturer = "TS. Đỗ Anh Tuấn",
            type = SessionType.LECTURE,
        ),
        ClassSession(
            id = "s_thu_1",
            subject = "Thiết kế giao diện người dùng",
            weekday = Weekday.THU,
            startTime = "09:00",
            endTime = "11:30",
            room = "Lab 102",
            lecturer = "ThS. Bùi Thanh Trúc",
            type = SessionType.LAB,
        ),
        ClassSession(
            id = "s_fri_1",
            subject = "Mạng máy tính",
            weekday = Weekday.FRI,
            startTime = "07:30",
            endTime = "09:50",
            room = "C304",
            lecturer = "TS. Hoàng Gia Huy",
            type = SessionType.LECTURE,
        ),
        ClassSession(
            id = "s_sat_1",
            subject = "Chuyên đề kỹ năng học tập",
            weekday = Weekday.SAT,
            startTime = "08:30",
            endTime = "10:30",
            room = "Hội trường B",
            lecturer = "ThS. Ngô Bảo Châu",
            type = SessionType.SEMINAR,
        ),
    )

    val alarms: List<WakeAlarm> = listOf(
        WakeAlarm(
            id = "a_1",
            time = "06:15",
            label = "Ca sáng sớm",
            linkedClassSummary = "Lập trình thiết bị di động • 07:30",
            repeatDays = listOf(Weekday.MON, Weekday.WED, Weekday.FRI),
            leadMinutes = 75,
            isEnabled = true,
        ),
        WakeAlarm(
            id = "a_2",
            time = "07:00",
            label = "Ca giữa sáng",
            linkedClassSummary = "Xác suất & Thống kê • 08:15",
            repeatDays = listOf(Weekday.TUE, Weekday.SAT),
            leadMinutes = 75,
            isEnabled = true,
        ),
        WakeAlarm(
            id = "a_3",
            time = "07:45",
            label = "Ca thực hành sáng",
            linkedClassSummary = "Thiết kế giao diện người dùng • 09:00",
            repeatDays = listOf(Weekday.THU),
            leadMinutes = 75,
            isEnabled = false,
        ),
    )
}
