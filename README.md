# ClassWake

Ứng dụng Android dành cho sinh viên, hướng tới chuyển ảnh thời khóa biểu thành lịch báo thức cá nhân hóa.

## Trạng thái

Ứng dụng có bốn màn hình và lưu thời khóa biểu bằng Room. Có thể nhập môn học, cơ sở, học kỳ, ngày nghỉ và lịch học bù. Bộ tính buổi hỗ trợ quy tắc tuần và gợi ý giờ thức dậy.

Đã bổ sung báo thức hệ thống và nhập ảnh bằng ML Kit với bước xác nhận bản nháp. Mẫu lưới cần đối chiếu thêm với ảnh thật của trường. Nhắc lịch đang được triển khai. Ảnh bên dưới thuộc bản khung ban đầu.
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



