<p align="center">
  <img src="docs/images/logo.png" width="120" alt="Logo ClassWake">
</p>

<h1 align="center">ClassWake</h1>
<p align="center">Biến ảnh thời khóa biểu thành báo thức đi học</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 7.0+">
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin">
  <img src="https://img.shields.io/badge/Jetpack_Compose-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/version-0.1.0-blue" alt="Phiên bản 0.1.0">
  <img src="https://img.shields.io/badge/license-MIT-green" alt="MIT">
  <a href="https://github.com/htphuc-dev/classwake-android/actions/workflows/android-ci.yml"><img src="https://github.com/htphuc-dev/classwake-android/actions/workflows/android-ci.yml/badge.svg?branch=main" alt="Android CI"></a>
</p>

<p align="center">
  <a href="#tính-năng">Tính năng</a> ·
  <a href="#cài-đặt">Cài đặt</a> ·
  <a href="#quyền-riêng-tư">Quyền riêng tư</a> ·
  <a href="nhatky.md">Nhật ký thực hiện</a>
</p>

## Vì sao cần ClassWake?

Lịch học mỗi tuần một khác, đặt báo thức tay dễ quên. ClassWake giúp chuyển thời khóa biểu thành lịch học và giờ thức dậy phù hợp với thời gian chuẩn bị, đi đường và dự phòng.

## Tính năng

- Nhập lịch từ ảnh, xem và chỉnh bản nháp trước khi lưu
- Tính giờ dậy theo thời gian chuẩn bị, di chuyển và dự phòng
- Báo lại; giải thử thách để tắt chuông
- Hỗ trợ ngày nghỉ, buổi học bù và nhắc lịch tối hôm trước

| Chọn lịch | Kiểm tra bản nháp | Chuông reo |
|---|---|---|
| <img src="docs/images/timetable-room.png" width="260" alt="Thời khóa biểu mẫu"> | <img src="docs/images/ocr-draft.png" width="260" alt="Bản nháp OCR"> | <img src="docs/images/ringing-preview.png" width="260" alt="Màn hình chuông reo"> |

Ảnh minh họa dùng dữ liệu thử trên máy ảo.

## Video chạy thử

Xem [video chạy thử ClassWake (WEBM)](docs/images/Screen_recording_20261230_234820.webm) để thấy luồng app trên máy ảo.

## Cài đặt

Yêu cầu Android 7.0 trở lên. Hiện mục [Releases](https://github.com/htphuc-dev/classwake-android/releases) chưa có APK đính kèm; có thể tự build APK debug theo hướng dẫn bên dưới.

## Giới hạn hiện tại

- Đọc ảnh mới được thử với mẫu minh họa; cần kiểm tra thêm với thời khóa biểu thực tế của trường
- Chưa kiểm tra đầy đủ trên nhiều điện thoại thật

## Quyền riêng tư

Xem [PRIVACY.md](PRIVACY.md). Việc nhận diện ảnh chạy trên thiết bị; luôn kiểm tra và xác nhận bản nháp trước khi lưu lịch.

## Dành cho nhà phát triển

Dự án dùng Kotlin, Jetpack Compose, Room và ML Kit Text Recognition.

### Yêu cầu môi trường

- Git để lấy mã nguồn.
- JDK 21. Khi dùng Android Studio, chọn JDK 21 tại **Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK**.
- Android Studio tương thích với Android Gradle Plugin 9.1.1 và Gradle 9.3.1.
- Android SDK Platform 37 để build. Android ảo hoặc điện thoại chạy API 24 trở lên để cài và chạy app.
- Gradle Wrapper có sẵn trong repo và tự tải Gradle 9.3.1 ở lần chạy đầu tiên.

Kiểm tra Git và Java trong terminal:

```text
git --version
java -version
```

### Lấy mã nguồn

```bash
git clone https://github.com/htphuc-dev/classwake-android.git
cd classwake-android
```

### Mở và chạy bằng Android Studio

1. Chọn **Open** và mở thư mục gốc `classwake-android` vừa clone.
2. Chờ Gradle Sync hoàn tất. Nếu Android Studio yêu cầu SDK Platform 37, cài trong **Tools → SDK Manager → SDK Platforms**.
3. Chọn thiết bị ảo API 24 trở lên hoặc kết nối điện thoại Android đã bật USB debugging.
4. Chọn cấu hình `app`, rồi bấm **Run** để cài và chạy ứng dụng.

Android Studio tạo hoặc cập nhật `local.properties` theo đường dẫn SDK trên máy. File này là cấu hình cục bộ và không cần commit.

### Build APK và chạy test bằng terminal

Windows PowerShell:

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```

macOS hoặc Linux:

```bash
./gradlew assembleDebug testDebugUnitTest
```

Lệnh build riêng APK là `assembleDebug`; lệnh chạy unit test là `testDebugUnitTest`. APK debug nằm tại `app/build/outputs/apk/debug/app-debug.apk`. Android SDK Platform 37 cần được cài trước; khi build từ terminal, đặt `ANDROID_HOME` trỏ tới thư mục Android SDK nếu Gradle không tự tìm thấy SDK.

### Tài liệu trong `docs/`

**Đặc tả và thiết kế**

- [requirements.md](docs/requirements.md) — yêu cầu và phạm vi chức năng.
- [screens-and-flows.md](docs/screens-and-flows.md) — màn hình và luồng sử dụng.
- [business-rules.md](docs/business-rules.md) — quy tắc nghiệp vụ.
- [weekly-timetable-rules.md](docs/weekly-timetable-rules.md) — quy tắc lịch tuần, học bù và ngày nghỉ.
- [system-behavior.md](docs/system-behavior.md) — hành vi báo thức, nhắc lịch và hệ thống.
- [data-model.md](docs/data-model.md) — mô hình dữ liệu và Room.
- [architecture.md](docs/architecture.md) — kiến trúc và quan hệ giữa các thành phần.
- [implementation-plan.md](docs/implementation-plan.md) — kế hoạch triển khai.

**Phát triển và kiểm chứng**

- [development.md](docs/development.md) — môi trường, build và cấu trúc mã nguồn.
- [testing-plan.md](docs/testing-plan.md) — kế hoạch kiểm thử.
- [manual-test-guide.md](docs/manual-test-guide.md) — hướng dẫn kiểm thử thủ công.
- [verification.md](docs/verification.md) — kết quả và ghi chú xác minh.

**Prompt AI Studio**

- [ai-prompt.md](docs/ai-prompt.md) — tổng hợp prompt và yêu cầu.
- [scaffold-prompt.md](docs/scaffold-prompt.md) — prompt khởi tạo ứng dụng.
- [ai-studio-prompts.md](docs/ai-studio-prompts.md) — các prompt đã gửi AI Studio.

**Hướng dẫn và quyền riêng tư**

- [user-guide.md](docs/user-guide.md) — hướng dẫn sử dụng ClassWake.
- [privacy-policy.md](docs/privacy-policy.md) — nội dung quyền riêng tư.

GitHub Actions tự build APK và chạy unit test khi có push hoặc pull request vào `main`.

## Lộ trình

- [ ] Hỗ trợ và xác minh với mẫu thời khóa biểu thật
- [ ] Kiểm tra khôi phục chuông sau khi khởi động lại và trước khi mở khóa máy

## Liên hệ · Giấy phép MIT

- **Tác giả:** Hoàng Trường Phúc-K235480106055
- **Lớp:** 59KMT
- **Gmail:** [gdphuc3999@gmail.com](mailto:gdphuc3999@gmail.com)

**Góp ý / báo lỗi:** [GitHub Issues](https://github.com/htphuc-dev/classwake-android/issues)

Dự án dùng giấy phép [MIT](LICENSE).
