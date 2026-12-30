# ClassWake

Ứng dụng Android dành cho sinh viên, hướng tới chuyển ảnh thời khóa biểu thành lịch báo thức cá nhân hóa.

## Trạng thái

Khung Android đã chạy trên máy ảo. Bản hiện tại có bốn màn hình Trang chủ, Lịch học, Báo thức và Cài đặt, điều hướng và dữ liệu mẫu. Công tắc báo thức chỉ thay đổi bản xem trước trong phiên.

OCR, lưu lịch bằng Room, báo thức thật, nhiệm vụ tắt chuông, tự áp dụng ngày nghỉ và thông báo sẽ được triển khai ở các giai đoạn tiếp theo.

## Ảnh màn hình

| Trang chủ | Lịch học |
|---|---|
| ![Trang chủ](docs/images/home.png) | ![Lịch học](docs/images/schedule.png) |
| Báo thức | Cài đặt |
| ![Báo thức](docs/images/alarms.png) | ![Cài đặt](docs/images/settings.png) |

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
- [Prompt AI Studio](docs/ai-prompt.md)
- [Prompt khởi tạo](docs/scaffold-prompt.md)
- [Nhật ký](nhatky.md)

## Tác giả

Bổ sung họ tên, MSSV và lớp trước khi nộp bài.

## Giấy phép

[MIT](LICENSE)
