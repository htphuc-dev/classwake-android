# Chính sách quyền riêng tư — ClassWake (Bản nháp trong ứng dụng)

> **Lưu ý phát hành:** Đây là bản nháp chính sách quyền riêng tư đồng bộ với nội dung hiển thị trong ứng dụng ClassWake (`com.classwake.app`, phiên bản `0.1.0`). Chính sách này **chưa được xác nhận đăng công khai** và **không tuyên bố ứng dụng đã sẵn sàng phát hành trên Google Play**.

- **Ngày cập nhật:** `[Chủ dự án cần điền ngày cập nhật trước khi phát hành]`
- **Ứng dụng:** ClassWake (`com.classwake.app`)
- **Trang góp ý / báo lỗi:** https://github.com/htphuc-dev/classwake-android/issues
- **Email liên hệ trực tiếp:** `[Chủ dự án cần bổ sung email liên hệ trước khi phát hành]`

---

## 1. Ảnh thời khóa biểu và nhận diện chữ (OCR)

- Ảnh thời khóa biểu được bạn chọn thông qua trình chọn ảnh hệ thống của Android (`ActivityResultContracts.PickVisualMedia`), không yêu cầu quyền đọc toàn bộ thư viện ảnh.
- ClassWake giải mã ảnh **tạm thời trong bộ nhớ (RAM)** thông qua `ContentResolver.openInputStream(...)` để xem trước và nhận diện chữ trên thiết bị.
- Ứng dụng **không lưu ảnh thời khóa biểu** xuống bộ nhớ thiết bị, **không ghi ảnh vào cơ sở dữ liệu** và **không tải ảnh lên máy chủ riêng**. Ảnh xem trước trong bộ nhớ được giải phóng khi bạn rời khỏi màn hình nhập ảnh.
- Việc nhận diện tự động có thể sai; người dùng cần kiểm tra lại môn học, giờ học, phòng, cơ sở và quy tắc tuần trước khi lưu.

## 2. Dữ liệu cục bộ được lưu trên thiết bị

Toàn bộ dữ liệu do bạn nhập và tùy chọn ứng dụng được lưu cục bộ trên điện thoại:

1. **Cơ sở dữ liệu SQLite (Room) — `classwake_local.db` (phiên bản 3):**
   - `campuses`: tên cơ sở, địa chỉ, thời gian di chuyển.
   - `semester_config`: tên học kỳ, ngày bắt đầu/kết thúc, mốc tuần chẵn/lẻ.
   - `wake_profile`: thời gian chuẩn bị, đi đường mặc định, dự phòng, chế độ giao diện sáng/tối, bật/tắt tự động báo thức, bật/tắt thử thách toán học.
   - `timetable_classes`: môn học, thứ, giờ học, phòng, giảng viên, loại buổi, quy tắc tuần, khoảng ngày, cơ sở.
   - `holidays`: các ngày nghỉ / khoảng ngày nghỉ do bạn nhập.
   - `makeup_classes`: các buổi học bù và trạng thái xác nhận.
   - `alarm_overrides`: tùy chỉnh riêng giờ thức dậy hoặc thời gian chuẩn bị/di chuyển/dự phòng cho từng ca học.
   - `alarm_suppressions`: các buổi đã tắt chuông theo ngày hoặc xuyên suốt học kỳ.
   - `scheduled_alarms`: thông tin báo thức và báo lại đang được đặt.
   - `reminder_config`: cấu hình giờ nhắc tối/Chủ nhật và ngày đã gửi gần nhất để tránh gửi trùng.
   - `subject_checklists`: danh sách đồ cần mang theo từng môn học.
2. **Tùy chọn nhỏ (`SharedPreferences`):**
   - `alarm_audio`: URI âm thanh báo thức bạn đã chọn.
   - `app_language`: ngôn ngữ hiển thị (`vi` hoặc `en`).

**Mục đích sử dụng:** chỉ phục vụ hiển thị thời khóa biểu, gom nhóm buổi học, tính giờ thức dậy, đặt báo thức, gửi nhắc lịch cục bộ và giữ nguyên tùy chọn giao diện của bạn.

## 3. Tài khoản, máy chủ riêng, quảng cáo và theo dõi

Dựa trên mã nguồn và cấu hình thư viện đang kích hoạt của dự án:

- ClassWake **không có tài khoản người dùng** và **không có tính năng đăng nhập**.
- ClassWake **không có máy chủ riêng** để lưu trữ hay đồng bộ dữ liệu thời khóa biểu.
- ClassWake **không tích hợp SDK quảng cáo** và **không tự tích hợp SDK phân tích hành vi người dùng**.

## 4. Google ML Kit Text Recognition và dữ liệu kỹ thuật

- ClassWake sử dụng thư viện **`com.google.mlkit:text-recognition:16.0.1`** (mô hình Latin trên thiết bị) để đọc chữ từ ảnh thời khóa biểu.
- Quá trình nhận diện ảnh và văn bản diễn ra **trực tiếp trên thiết bị**; ClassWake **không gửi ảnh hay kết quả nhận diện** lên máy chủ Google hoặc máy chủ bên thứ ba.
- Tuy nhiên, theo cơ chế hoạt động của **Google ML Kit**, thư viện này **có thể gửi số liệu kỹ thuật** (như hiệu năng và mức sử dụng API) về cho Google, đồng thời **có thể liên hệ máy chủ Google để lấy bản cập nhật hoặc thông tin tương thích**. Đây là dữ liệu kỹ thuật của thư viện, không phải ảnh hoặc nội dung thời khóa biểu của bạn.
- Do đó, bản APK gộp có các quyền mạng do thư viện kéo vào (xem mục 6). Chính sách này **không khẳng định** ứng dụng hoàn toàn không bao giờ truyền bất kỳ dữ liệu kỹ thuật nào ra ngoài thiết bị.

## 5. Sao lưu tự động của Android

- `AndroidManifest.xml` hiện đặt **`android:allowBackup="true"`**.
- `app/src/main/res/xml/backup_rules.xml` (Android 11 trở xuống) hiện là thẻ `<full-backup-content>` rỗng với các ví dụ đang được chú thích (chưa có quy tắc `<include>`/`<exclude>` riêng).
- `app/src/main/res/xml/data_extraction_rules.xml` (Android 12 trở lên) hiện có khối `<cloud-backup>` rỗng và khối `<device-transfer>` đang được chú thích (chưa có quy tắc `<include>`/`<exclude>` riêng).
- **Hệ quả thực tế:** tùy phiên bản Android, cài đặt sao lưu của thiết bị và dịch vụ sao lưu hệ thống (ví dụ Google Backup), dữ liệu cục bộ của ứng dụng (như cơ sở dữ liệu `classwake_local.db` và các tệp `SharedPreferences`) **có thể** được Android tự động sao lưu hoặc chuyển sang thiết bị mới. Không thể khẳng định chắc chắn rằng không có dữ liệu nào được sao lưu hay mọi tệp đều luôn được sao lưu trên tất cả thiết bị.

## 6. Quyền trong ứng dụng và manifest gộp

### a) Quyền người dùng có thể cần cấp hoặc bật thủ công
- **`POST_NOTIFICATIONS`** (Android 13+): hiển thị thông báo báo thức, báo thức nhỡ, nhắc tối và nhắc kiểm tra tuần mới.
- **`SCHEDULE_EXACT_ALARM`** (Android 12+ — quyền truy cập đặc biệt trong Cài đặt hệ thống): đặt chuông thức dậy đúng giờ chính xác.
- **`USE_FULL_SCREEN_INTENT`** (Android 14+ có thể cần người dùng cấp trong Cài đặt hệ thống nếu chưa được cấp sẵn): mở màn hình reo toàn màn hình khi thiết bị đang khóa.

### b) Quyền hệ thống / cấp sẵn khi cài đặt (người dùng không cần bật thủ công)
- **`RECEIVE_BOOT_COMPLETED`**: khôi phục báo thức và nhắc lịch sau khi khởi động lại thiết bị.
- **`VIBRATE`**: rung thiết bị khi chuông đang reo.
- **`WAKE_LOCK`**: giữ CPU hoạt động ngắn hạn để phát âm thanh báo thức và xử lý tự dừng.
- **`FOREGROUND_SERVICE`** & **`FOREGROUND_SERVICE_MEDIA_PLAYBACK`**: chạy dịch vụ nền trước (`AlarmPlaybackService`) để phát âm thanh báo thức ổn định.

### c) Quyền do thư viện gộp tự động vào bản build (không do mã ClassWake trực tiếp yêu cầu)
- **`INTERNET`** (gộp từ `com.google.android.datatransport:transport-backend-cct:2.3.3`) và **`ACCESS_NETWORK_STATE`** (gộp từ `androidx.work:work-runtime:2.10.1` và `transport-backend-cct` / `transport-runtime`): phục vụ cơ chế nội bộ của thư viện (như kiểm tra trạng thái mạng cho WorkManager và truyền số liệu kỹ thuật/cập nhật của ML Kit).
- **`com.classwake.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`**: quyền nội bộ của AndroidX để bảo vệ broadcast receiver động không xuất ra ngoài.

*(Lưu ý: chế độ tiết kiệm pin hoặc giới hạn chạy nền của hệ thống có thể làm thông báo nhắc lịch không chính xác đến muộn.)*

## 7. Xóa dữ liệu và gỡ cài đặt

- **Nút “Xóa lịch học” trong Cài đặt:** xóa các bảng môn học (`timetable_classes`), ngày nghỉ (`holidays`), lịch học bù (`makeup_classes`), tùy chỉnh giờ riêng (`alarm_overrides`) và các buổi đã tắt (`alarm_suppressions`), đồng thời hủy mọi báo thức đã đặt và đồng bộ lại nhắc lịch.
- **Lưu ý dữ liệu không bị nút “Xóa lịch học” xóa:** danh sách cơ sở (`campuses`), cấu hình học kỳ (`semester_config`), hồ sơ thức dậy (`wake_profile`), cấu hình nhắc lịch (`reminder_config`), danh sách đồ cần mang (`subject_checklists`) và `SharedPreferences` (`alarm_audio`, `app_language`).
- **Xóa bộ nhớ ứng dụng / gỡ cài đặt:** xóa dữ liệu cục bộ khỏi thiết bị. Tuy nhiên, nếu bạn bật sao lưu Android, **bản sao lưu cũ trên đám mây/hệ thống có thể vẫn tồn tại** tùy cài đặt sao lưu của thiết bị.

## 8. Liên hệ và góp ý

- **Trang góp ý / báo lỗi GitHub Issues:** https://github.com/htphuc-dev/classwake-android/issues
- **Email liên hệ trực tiếp:** `[Chủ dự án cần bổ sung email liên hệ trước khi phát hành]`

---

*Lưu ý cho chủ dự án trước khi phát hành công khai: vui lòng điền **ngày cập nhật**, **email liên hệ chính thức**, kiểm tra lại quy tắc sao lưu (`backup_rules.xml` / `data_extraction_rules.xml`) theo nhu cầu thực tế và đăng tải chính sách tại URL công khai phù hợp với yêu cầu của cửa hàng ứng dụng.*
