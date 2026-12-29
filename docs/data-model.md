# Mô hình dữ liệu dự kiến

## Các thực thể
| Thực thể | Trường chính | Vai trò |
|---|---|---|
| Semester | id, name, startDate, endDate, weekAnchorDate, anchorWeekNumber | Giới hạn học kỳ và xác định số tuần. |
| Course | id, name, room, packingItems | Môn học và đồ cần mang. |
| ClassRule | id, courseId, weekday, startTime, endTime, weekType, firstWeek, lastWeek | Quy tắc lặp theo tuần. |
| ClassException | id, ruleId, date, type | Ngoại lệ cho một buổi học theo ngày. |
| HolidayPeriod | id, startDate, endDate, scope, source, updatedAt | Khoảng nghỉ lễ hoặc nghỉ theo trường. |
| ExtraClass | id, courseId, date, startTime, endTime | Buổi học bù một lần. |
| WakeProfile | preparationMinutes, travelMinutes, bufferMinutes | Thời gian cá nhân mặc định. |
| AlarmOverride | occurrenceKey, enabled, customWakeTime | Điều chỉnh báo thức cho từng buổi cụ thể. |
| ScheduledAlarm | occurrenceKey, triggerInstant, systemId, status | Theo dõi lịch đã yêu cầu Android đặt và hủy. |
| ReminderSettings | dailyEnabled, dailyTime, weeklyEnabled, weeklyTime | Cấu hình nhắc lịch. |

## Quy tắc
- Dùng ID ổn định và khóa ngoại cho quan hệ môn học.
- weekType nhận EVERY, EVEN hoặc ODD. Tuần 1 bắt đầu tại mốc tuần do người dùng cấu hình. Tính tuần theo chênh lệch ngày lịch chia 7 rồi cộng số tuần mốc.
- occurrenceKey gồm ID quy tắc và ngày học, hoặc ID buổi học bù. Khóa này ngăn đặt trùng.
- Lưu ngày và giờ học theo giờ địa phương. Chuyển thành thời điểm có múi giờ thiết bị khi lên lịch.
- Phần ảnh OCR là bản nháp trong phiên nhập. Chỉ lưu lịch đã xác nhận.
- Khi thay đổi schema Room, viết migration và kiểm thử giữ dữ liệu.
