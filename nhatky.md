# Nhật ký thực hiện ClassWake

## Đối chiếu các bước trong đề bài

### Bước 1 — Ý tưởng và prompt

Ý tưởng là chuyển thời khóa biểu thành lịch học và báo thức cá nhân. Prompt, yêu cầu và các bản tinh chỉnh được lưu trong [prompt tổng hợp](docs/ai-prompt.md), [prompt khởi tạo](docs/scaffold-prompt.md) và [nhật ký prompt gửi AI Studio](docs/ai-studio-prompts.md). Ảnh chụp cuộc trao đổi ban đầu với công cụ AI chưa được lưu vào repo.

### Bước 2 — Sinh ứng dụng bằng Google AI Studio và đưa mã nguồn lên GitHub

AI Studio được dùng để tạo và cập nhật ứng dụng Kotlin/Jetpack Compose. Ảnh dưới đây ghi lại AI Studio cùng bản xem trước ClassWake. Ảnh GitHub kế tiếp ghi lại commit trên nhánh `main`; tại thời điểm chụp, kiểm tra CI còn báo lỗi ở hai UI test About/Privacy.

![Google AI Studio và bản xem trước ClassWake](docs/images/ai-studio-preview.png)

![Commit trên GitHub và trạng thái CI tại thời điểm chụp](docs/images/github-commit-ci.png)

### Bước 3 — Mở project và build bằng Android Studio

Ảnh Android Studio cho thấy project ClassWake, máy ảo Medium Phone API 37 và kết quả `BUILD SUCCESSFUL`.

![Android Studio build thành công và máy ảo đang chạy app](docs/images/android-studio-build.png)

### Bước 4 — Chạy thử ứng dụng

Các ảnh giao diện và video chạy thử được lưu trong `docs/images`. Video ghi lại luồng app trên máy ảo; các ảnh dưới đây minh họa một số màn hình chính.

![Trang chủ ClassWake](docs/images/home.png)

![Lịch học](docs/images/schedule.png)

![Bản nháp nhập thời khóa biểu bằng OCR](docs/images/ocr-draft.png)

![Báo thức](docs/images/alarms.png)

![Chuông reo trên máy ảo](docs/images/alarm-real-trigger.png)

![Thông báo nhắc lịch](docs/images/reminder-delivered.png)

Video: [chạy thử ClassWake trên máy ảo](docs/images/Screen_recording_20261230_234820.webm).

### Minh chứng còn cần bổ sung

- Ảnh cuộc trao đổi để chốt ý tưởng và prompt cuối cùng.
- Ảnh AI Studio ở bước xem hoặc tải mã nguồn, và thao tác push lên GitHub nếu muốn chứng minh rõ từng thao tác đó.
- Ảnh Android Studio lúc clone/pull project. Ảnh hiện có chứng minh được build thành công và app chạy trên máy ảo, nhưng không ghi lại bước clone.

Các ảnh đã có dùng đường dẫn tương đối từ repo, đúng cách đề bài yêu cầu.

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

### Giới hạn ở thời điểm giai đoạn 2

Ở thời điểm này, dữ liệu và báo thức mới là bản xem trước; OCR, báo thức hệ thống, ngày nghỉ tự động và thông báo chưa được triển khai. Các giai đoạn sau ghi lại quá trình bổ sung các tính năng đó.

## Kế hoạch ban đầu

Kế hoạch khởi đầu là triển khai lịch học, OCR, báo thức và nhắc lịch theo [implementation plan](docs/implementation-plan.md), rồi ghi kết quả kiểm thử sau mỗi giai đoạn. Các mục này đã được triển khai từng phần ở các giai đoạn tiếp theo.

## Giai đoạn 3 — Lưu và xử lý thời khóa biểu

Google AI Studio tạo phần quản lý lịch bằng Room, các màn hình nhập và sửa lịch, quy tắc tuần, ngày nghỉ, học bù và bộ gom buổi. Đã tích hợp vào dự án Android hiện có và giữ cấu hình Gradle cục bộ.

Lần dựng đầu thành công APK nhưng kiểm thử thiếu thư viện AndroidX Test. Đã bổ sung thư viện và chạy lại `assembleDebug testDebugUnitTest` thành công. Có 9 kiểm thử, 0 lỗi. Chưa xác nhận trực tiếp giao diện bản này trên máy ảo.

Xem [hướng dẫn kiểm thử thủ công](docs/manual-test-guide.md). Báo thức hệ thống, OCR và thông báo vẫn đang triển khai.

## Giai đoạn 4 — Báo thức hệ thống

Google AI Studio tạo bộ tính giờ, tùy chọn bật/tắt theo ngày hoặc học kỳ, AlarmManager, giao diện chuông, thử thách và báo lại. Bổ sung kiểm tra buổi còn hợp lệ trước khi reo và lịch làm mới định kỳ cho phạm vi đặt chuông 21 ngày.

Ở thời điểm này, đã chạy `assembleDebug testDebugUnitTest` thành công với 16 kiểm thử, 0 lỗi. Đã cài bản cập nhật trên máy ảo và mở màn hình báo thức, thử giao diện chuông. Màn thử là bản xem trước giao diện. Việc reo thực tế khi khóa màn hình, sau khởi động lại và khi thiết bị tiết kiệm pin cần được kiểm tra thêm trên thiết bị.

Ảnh minh chứng

![Lịch lưu trong Room](docs/images/timetable-room.png)

![Màn hình báo thức](docs/images/alarm-settings.png)

![Xem trước màn chuông](docs/images/ringing-preview.png)

## Giai đoạn 5 — Nhập ảnh thời khóa biểu

Google AI Studio triển khai chọn ảnh, đọc chữ và tọa độ bằng ML Kit trên thiết bị, bộ phân tích lưới và màn chỉnh bản nháp. Bản nháp cần được xác nhận trước khi lưu vào Room. Có thể cấu hình bảng tiết, vùng lưới và quy tắc tuần.

Ở thời điểm này, đã chạy `assembleDebug testDebugUnitTest` thành công với 24 kiểm thử, 0 lỗi. Mẫu lưới và bảng giờ là cấu hình minh họa, chưa được đối chiếu với ảnh thời khóa biểu thật của trường.

Trên máy ảo, đã cấp quyền báo thức và thông báo, đặt một chuông thử, khóa màn hình và xác nhận giao diện reo xuất hiện. Nút báo lại đã đăng ký chuông mới với Android.

![Chuông thực tế trên máy ảo](docs/images/alarm-real-trigger.png)

Các yêu cầu đã gửi bằng tiếng Việt được lưu tại [prompt AI Studio](docs/ai-studio-prompts.md).

## Giai đoạn 6 — Nhắc lịch và kiểm tra trên máy ảo

Đã tích hợp nhắc tối, nhắc Chủ nhật, danh sách đồ theo môn và tổng quan tuần sau. Thông báo sử dụng WorkManager và có thể đến muộn khi Android hạn chế chạy nền.

Ở thời điểm này, bản dựng và 36 kiểm thử đạt. Trên máy ảo API 37, đã đặt nhắc thử lúc 14:16, nhận thông báo và chạm để mở đúng lịch ngày mai. Ảnh mẫu được ML Kit đọc thành hai môn sau khi sửa lỗi ghép dòng phòng và tuần. Mẫu trường thật chưa được cung cấp để đối chiếu.

![Bản nháp OCR](docs/images/ocr-draft.png)

![Thông báo nhắc tối](docs/images/reminder-delivered.png)

![Tổng quan tuần sau](docs/images/next-week.png)
## Giai đoạn 7 — Rà soát và hoàn thiện

AI Studio đã sửa việc lưu danh sách đồ rỗng và kiểm tra lại giờ của nhắc gộp khi cấu hình thay đổi. Đã bổ sung kiểm thử hồi quy. Ở lần xác nhận khi đó có 39 kiểm thử đạt, 0 lỗi, 0 bỏ qua.

Trên máy ảo đã kiểm tra nhận ảnh minh họa, sửa và xác nhận lưu vào Room, sau đó xóa mục thử. Đã nhận thông báo nhắc tối và chạm mở lịch ngày mai. Đã thử chuông khi khóa màn hình và báo lại. Đã tắt báo thức tự động trên máy ảo sau thử nghiệm để tránh chuông từ lịch mẫu.

## Giai đoạn 8 — Cải thiện nhập thời khóa biểu từ ảnh

Đã thử ảnh thời khóa biểu thực tế trên máy ảo. Sau khi điều chỉnh cách giữ độ phân giải, dò hàng tiêu đề theo vị trí, gom các dòng thuộc cùng ô và nhận dạng mốc giờ, kết quả đã gom được các dòng tên môn, mã môn, phòng và giảng viên tốt hơn. Tiêu đề thứ lặp ở cuối ảnh và định dạng giờ có ký hiệu mũi tên cũng được xử lý trong parser.

Ảnh thử mới cho thấy các môn đã gom thành ít mục hơn, nhưng phần ngày cụ thể trong ngoặc ở tiêu đề bảng chưa được nhập vào lịch. Dữ liệu lớp hiện được lưu theo thứ trong tuần; vì vậy lịch Thứ Tư có thể hiện ở nhiều tuần. Cần chốt lịch nhập từ ảnh sẽ lặp hàng tuần hay chỉ áp dụng trong tuần ghi trên ảnh trước khi thay đổi hành vi này.

### Trạng thái kiểm tra và phát hành mới nhất

- Theo ảnh GitHub mới nhất do chủ dự án cung cấp, commit `c65a5cf` (`fix: improve timetable OCR parsing`) có CI xanh `1/1`. Lỗi UI test ghi nhận ở commit `811cd07` đã được khắc phục; kết quả 49 test của commit đó là trạng thái cũ.
- Chủ dự án xác nhận app đã hoàn thiện. Kết quả OCR trên máy ảo đã gom các mục tốt hơn. Ngày trong ngoặc ở tiêu đề ảnh vẫn chưa được nhập thành ngày riêng: lịch hiện lưu theo thứ và lặp hàng tuần.
- Chủ dự án xác nhận GitHub Release `v0.1.1` đã được tạo với APK đính kèm để tải xuống. Tag `v0.1.1` trỏ tới commit `c65a5cf` (`fix: improve timetable OCR parsing`), có CI xanh `1/1`.

Hướng dẫn kiểm tra nằm tại [hướng dẫn kiểm thử thủ công](docs/manual-test-guide.md).
