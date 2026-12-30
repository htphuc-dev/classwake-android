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

## Giai đoạn 5 — Nhập ảnh thời khóa biểu

Google AI Studio triển khai chọn ảnh, đọc chữ và tọa độ bằng ML Kit trên thiết bị, bộ phân tích lưới và màn chỉnh bản nháp. Bản nháp cần được xác nhận trước khi lưu vào Room. Có thể cấu hình bảng tiết, vùng lưới và quy tắc tuần.

Đã chạy `assembleDebug testDebugUnitTest` thành công với 24 kiểm thử, 0 lỗi. Mẫu lưới và bảng giờ hiện là cấu hình minh họa, chưa được đối chiếu với ảnh thời khóa biểu thật của trường.

Trên máy ảo, đã cấp quyền báo thức và thông báo, đặt một chuông thử, khóa màn hình và xác nhận giao diện reo xuất hiện. Nút báo lại đã đăng ký chuông mới với Android.

![Chuông thực tế trên máy ảo](docs/images/alarm-real-trigger.png)

Các yêu cầu đã gửi bằng tiếng Việt được lưu tại [prompt AI Studio](docs/ai-studio-prompts.md).

## Giai đoạn 6 — Nhắc lịch và kiểm tra trên máy ảo

Đã tích hợp nhắc tối, nhắc Chủ nhật, danh sách đồ theo môn và tổng quan tuần sau. Thông báo sử dụng WorkManager và có thể đến muộn khi Android hạn chế chạy nền.

Bản dựng và 36 kiểm thử đạt. Trên máy ảo API 37, đã đặt nhắc thử lúc 14:16, nhận thông báo và chạm để mở đúng lịch ngày mai. Ảnh mẫu được ML Kit đọc thành hai môn sau khi sửa lỗi ghép dòng phòng và tuần. Mẫu trường thật chưa được cung cấp để đối chiếu.

![Bản nháp OCR](docs/images/ocr-draft.png)

![Thông báo nhắc tối](docs/images/reminder-delivered.png)

![Tổng quan tuần sau](docs/images/next-week.png)
## Giai đoạn 7 — Rà soát và hoàn thiện

AI Studio đã sửa việc lưu danh sách đồ rỗng và kiểm tra lại giờ của nhắc gộp khi cấu hình thay đổi. Đã bổ sung kiểm thử hồi quy. Kết quả cuối có 39 kiểm thử đạt, 0 lỗi, 0 bỏ qua trước lần dựng xác nhận cuối.

Trên máy ảo đã kiểm tra nhận ảnh minh họa, sửa và xác nhận lưu vào Room, sau đó xóa mục thử. Đã nhận thông báo nhắc tối và chạm mở lịch ngày mai. Đã thử chuông khi khóa màn hình và báo lại. Đã tắt báo thức tự động trên máy ảo sau thử nghiệm để tránh chuông từ lịch mẫu.

Ảnh trường thật chưa có. Chưa xác nhận trên điện thoại thật, sau khởi động lại và trong chế độ tiết kiệm pin. Nhắc qua WorkManager có thể trễ. Ngày học gốc của buổi học bù hiện dùng làm ghi chú, cần nhập ngày nghỉ hoặc tắt buổi gốc nếu muốn hủy chuông tương ứng.

Hướng dẫn kiểm tra nằm tại [hướng dẫn kiểm thử thủ công](docs/manual-test-guide.md).