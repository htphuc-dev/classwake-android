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

Build APK debug và chạy unit test trên Windows:

    .\gradlew.bat assembleDebug testDebugUnitTest

APK debug được tạo tại app/build/outputs/apk/debug/app-debug.apk.

Đọc thêm [hướng dẫn phát triển](docs/development.md), [kiến trúc](docs/architecture.md) và [hướng dẫn sử dụng](docs/user-guide.md). GitHub Actions tự build và chạy unit test khi có push hoặc pull request.

## Lộ trình

- [ ] Hỗ trợ và xác minh với mẫu thời khóa biểu thật
- [ ] Kiểm tra khôi phục chuông sau khi khởi động lại và trước khi mở khóa máy

## Liên hệ · Giấy phép MIT

- **Tác giả:** Hoàng Trường Phúc-K235480106055
- **Lớp:** 59KMT
- **Gmail:** [gdphuc3999@gmail.com](mailto:gdphuc3999@gmail.com)

**Góp ý / báo lỗi:** [GitHub Issues](https://github.com/htphuc-dev/classwake-android/issues)

Dự án dùng giấy phép [MIT](LICENSE).
