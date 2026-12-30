# Mô hình dữ liệu dự kiến

> Luồng mặc định hiện tại dùng lịch trong khoảng 1–7 ngày, không lặp cả học kỳ. Xem [quy tắc lịch theo tuần](weekly-timetable-rules.md). Các mô tả tuần lẻ/chẵn và học kỳ bên dưới chỉ áp dụng cho dữ liệu cũ.

## Các thực thể
| Thực thể | Trường chính | Vai trò |
|---|---|---|
| Semester | id, name, startDate, endDate, weekAnchorDate, anchorWeekNumber | Giới hạn học kỳ và xác định số tuần. |
| Course | id, name, room, packingItems | Môn học và đồ cần mang. |
| ClassRule | id, courseId, campusId, weekday, startTime, endTime, weekType, firstWeek, lastWeek | Quy tắc lặp theo tuần, cần cơ sở học. |
| ClassException | id, ruleId, date, type | Ngoại lệ cho một buổi học theo ngày. |
| HolidayPeriod | id, startDate, endDate, scope, source, updatedAt | Khoảng nghỉ lễ hoặc nghỉ theo trường. |
| ExtraClass | id, courseId, campusId, date, startTime, endTime, confirmed | Buổi học bù một lần. |
| WakeProfile | preparationMinutes, travelMinutes, bufferMinutes | Thời gian cá nhân mặc định. |
| AlarmOverride | occurrenceKey, enabled, customWakeTime, scheduleRevision | Bật/tắt hoặc sửa giờ của một lần học; bỏ giờ sửa khi revision thay đổi. |
| ScheduledAlarm | occurrenceKey, triggerInstant, systemId, status, scheduleRevision | Theo dõi chuông và trạng thái vòng đời Android. |
| AlarmSettings | autoEnabled, challengeEnabled | Lựa chọn bật tự động và thử thách. |
| RuleAlarmPreference | groupRuleKey, semesterId, enabled, prepMinutes, travelMinutes, bufferMinutes | Tùy chọn nhóm tiết lặp trong học kỳ và thời gian riêng. |
| SnoozeState | occurrenceKey, scheduleRevision, count, nextTriggerInstant | Báo lại của buổi cụ thể, hủy khi lịch đổi hoặc buổi mất hiệu lực. |
| ReminderSettings | dailyEnabled, dailyTime, weeklyEnabled, weeklyTime | Cấu hình nhắc lịch. |

## Quy tắc
- Dùng ID ổn định và khóa ngoại cho quan hệ môn học.
- weekType nhận EVERY, EVEN hoặc ODD. Tuần 1 bắt đầu tại mốc tuần do người dùng cấu hình. Tính tuần theo chênh lệch ngày lịch chia 7 rồi cộng số tuần mốc.
- Khóa buổi gồm ngày và tập ID tiết đã gom theo thứ tự ổn định, hoặc ID buổi học bù. Dùng khóa này để tránh đặt trùng. Tùy chọn mọi tuần gắn với quy tắc trong học kỳ.
- Lưu ngày và giờ học theo giờ địa phương. Chuyển thành thời điểm có múi giờ thiết bị khi lên lịch.
- Phần ảnh OCR là bản nháp trong phiên nhập. Chỉ lưu lịch đã xác nhận.
- Khi thay đổi schema Room, viết migration và kiểm thử giữ dữ liệu.
