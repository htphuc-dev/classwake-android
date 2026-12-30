# Nhật ký thực hiện ClassWake

## Giai đoạn 1 — Lên ý tưởng và thiết kế

Chọn ý tưởng chuyển ảnh thời khóa biểu thành báo thức cá nhân hóa. Qua trao đổi với AI, bổ sung cách tính giờ thức dậy, nhiệm vụ tắt chuông, nhắc lịch tối, nhắc tuần mới và tự áp dụng ngày nghỉ khi có dữ liệu.

Đã clone repo và viết đặc tả, kiến trúc, mô hình dữ liệu, luồng màn hình và kế hoạch trong [docs](docs/requirements.md).

## Giai đoạn 2 — Khởi tạo khung Android

1. Mở Google AI Studio, chọn Build an Android app và gửi [prompt khởi tạo](docs/scaffold-prompt.md).
2. AI Studio sinh dự án Kotlin và Compose với bốn màn hình. Tải ZIP và tích hợp vào repo hiện tại.
3. Điều chỉnh Gradle để dùng cấu hình Android Studio cục bộ, bỏ cấu hình dịch vụ và ký ứng dụng riêng của môi trường AI Studio.
4. Chạy assembleDebug và testDebugUnitTest. Lần đầu test mẫu thiếu thư viện Robolectric. Thay bằng test trạng thái ViewModel và chạy lại thành công.
5. Cài APK debug vào máy ảo Medium Phone API 37.0 và kiểm tra điều hướng bốn màn hình.

### Ảnh chạy thử

![Trang chủ](docs/images/home.png)

![Lịch học](docs/images/schedule.png)

![Báo thức](docs/images/alarms.png)

![Cài đặt](docs/images/settings.png)

### Giới hạn hiện tại

Dữ liệu và báo thức là bản xem trước. Chưa triển khai OCR, báo thức hệ thống, ngày nghỉ tự động và thông báo. Cần bổ sung ảnh chụp AI Studio và Android Studio khi thu thập minh chứng nộp bài.

## Các bước tiếp theo

Triển khai lịch học, OCR, báo thức và nhắc lịch theo [kế hoạch](docs/implementation-plan.md). Ghi kết quả kiểm thử thực tế sau mỗi giai đoạn.

## Giai đoạn 3 — Lưu và xử lý thời khóa biểu

Google AI Studio tạo phần quản lý lịch bằng Room, các màn hình nhập và sửa lịch, quy tắc tuần, ngày nghỉ, học bù và bộ gom buổi. Đã tích hợp vào dự án Android hiện có và giữ cấu hình Gradle cục bộ.

Lần dựng đầu thành công APK nhưng kiểm thử thiếu thư viện AndroidX Test. Đã bổ sung thư viện và chạy lại `assembleDebug testDebugUnitTest` thành công. Có 9 kiểm thử, 0 lỗi. Chưa xác nhận trực tiếp giao diện bản này trên máy ảo.

Xem [hướng dẫn kiểm thử thủ công](docs/manual-test-guide.md). Báo thức hệ thống, OCR và thông báo vẫn đang triển khai.

## Giai đoạn 4 — Báo thức hệ thống

Google AI Studio tạo bộ tính giờ, tùy chọn bật/tắt theo ngày hoặc học kỳ, AlarmManager, giao diện chuông, thử thách và báo lại. Bổ sung kiểm tra buổi còn hợp lệ trước khi reo và lịch làm mới định kỳ cho phạm vi đặt chuông 21 ngày.

Đã chạy `assembleDebug testDebugUnitTest` thành công với 16 kiểm thử, 0 lỗi. Đã cài bản cập nhật trên máy ảo và mở màn hình báo thức, thử giao diện chuông. Màn thử là bản xem trước giao diện. Việc reo thực tế khi khóa màn hình, sau khởi động lại và khi thiết bị tiết kiệm pin cần được kiểm tra thêm trên thiết bị.

Ảnh minh chứng

![Lịch lưu trong Room](docs/images/timetable-room.png)

![Màn hình báo thức](docs/images/alarm-settings.png)

![Xem trước màn chuông](docs/images/ringing-preview.png)
