# ClassWake

Ứng dụng Android dành cho sinh viên, hướng tới chuyển ảnh thời khóa biểu thành lịch báo thức cá nhân hóa.

## Trạng thái

Ứng dụng Android lưu lịch bằng Room, gom buổi học và tính báo thức theo thời gian chuẩn bị, di chuyển và dự phòng. Có báo thức hệ thống, báo lại, thử thách, ngày nghỉ và học bù. Nhập ảnh bằng ML Kit có bước sửa và xác nhận bản nháp. Nhắc tối và nhắc kiểm tra tuần mới có thể đổi giờ hoặc tắt.

Bộ phân tích ảnh đang dùng cấu hình minh họa. Cần đối chiếu với ảnh thật của trường trước khi xem cấu hình mặc định là đã xác nhận. Nhắc lịch chạy qua WorkManager và có thể trễ theo giới hạn của Android.

## Ảnh chạy thử

| Nhập ảnh mẫu | Thông báo nhắc tối |
|---|---|
| ![Bản nháp OCR](docs/images/ocr-draft.png) | ![Nhắc tối](docs/images/reminder-delivered.png) |

| Tổng quan tuần sau | Chuông thực tế |
|---|---|
| ![Tổng quan tuần](docs/images/next-week.png) | ![Chuông thực tế](docs/images/alarm-real-trigger.png) |

Ảnh dùng dữ liệu minh họa trên máy ảo.

## Chạy dự án

1. Mở thư mục gốc bằng Android Studio và đồng bộ Gradle.
2. Cài Android SDK Platform 37 nếu máy chưa có. Dùng JDK tương thích với Gradle 9.3.1 và Android Gradle Plugin 9.1.1, chẳng hạn JDK 21.
3. Chọn máy ảo hoặc điện thoại Android và chạy module app.

Trên Windows có thể chạy

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```

APK debug nằm ở app/build/outputs/apk/debug/app-debug.apk sau khi build thành công.

## Công nghệ

Kotlin, Jetpack Compose, Material 3, Navigation Compose, ViewModel và StateFlow. Cấu hình dùng Gradle Kotlin DSL. SDK và đường dẫn cục bộ được thiết lập bằng Android Studio hoặc local.properties.

## Tài liệu

- [Đặc tả](docs/requirements.md)
- [Quy tắc nghiệp vụ](docs/business-rules.md)
- [Màn hình và luồng](docs/screens-and-flows.md)
- [Kiến trúc](docs/architecture.md)
- [Dữ liệu](docs/data-model.md)
- [Nguyên lý hoạt động](docs/system-behavior.md)
- [Kế hoạch](docs/implementation-plan.md)
- [Kiểm thử](docs/testing-plan.md)
- [Prompt AI Studio đã gửi](docs/ai-studio-prompts.md)
- [Hướng dẫn kiểm thử thủ công](docs/manual-test-guide.md)
- [Kết quả xác nhận](docs/verification.md)
- [Prompt khởi tạo](docs/scaffold-prompt.md)
- [Nhật ký](nhatky.md)

## Tác giả

Bổ sung họ tên, MSSV và lớp trước khi nộp bài.

## Giấy phép

[MIT](LICENSE)




Quy tắc nhập lịch theo tuần và nhắc cập nhật được mô tả tại [Lịch học theo khoảng ngày](docs/weekly-timetable-rules.md).
