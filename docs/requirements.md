# Đặc tả ClassWake

## 1. Mục tiêu

ClassWake là ứng dụng Android giúp sinh viên nhập thời khóa biểu từ ảnh, tính giờ thức dậy theo thời gian cá nhân và chuẩn bị cho buổi học tiếp theo. Ứng dụng hoạt động chủ yếu trên thiết bị, không yêu cầu tài khoản.

## 2. Phạm vi phiên bản đầu

### FR01 — Nhập thời khóa biểu

- Chọn ảnh bằng trình chọn ảnh Android và xem trước.
- OCR đọc chữ trên thiết bị. Bộ phân tích hỗ trợ một mẫu thời khóa biểu đã xác định từ ảnh thực tế của trường.
- Hiển thị bản nháp gồm môn, ngày trong tuần, tiết hoặc giờ bắt đầu, phòng và phạm vi tuần.
- Người dùng sửa, thêm, xóa mục trước khi lưu. Nếu ảnh không đọc được, cho nhập thủ công.
- Cần cấu hình bảng giờ các tiết để đổi tiết học thành giờ bắt đầu.

### FR02 — Quản lý lịch

- Xem lịch ngày và tuần, thêm hoặc sửa buổi học.
- Hỗ trợ lịch hằng tuần, tuần chẵn/lẻ và khoảng tuần học theo mốc học kỳ do người dùng thiết lập.
- Tự áp dụng lịch nghỉ lễ đã cấu hình và lịch nghỉ trường khi có dữ liệu. Tự hủy chuông ngày nghỉ và lên lịch lại sau kỳ nghỉ. Cho bổ sung ngoại lệ khi cần.
- Thêm buổi học bù theo ngày cụ thể. Kiểm tra trùng giờ và thông báo để người dùng xử lý.

### FR03 — Smart Wake

- Người dùng cấu hình thời gian chuẩn bị, di chuyển và dự phòng theo phút.
- Giờ báo thức bằng giờ bắt đầu buổi học trừ tổng thời gian trên. Ví dụ 07:00 trừ 35 + 25 + 10 phút bằng 05:50.
- Gộp các tiết liên tiếp thuộc cùng một buổi để tạo một báo thức. Có thể sửa giờ hoặc tắt báo thức của một buổi.
- Sau khi người dùng xác nhận, lên lịch cho các buổi hợp lệ. Khi sửa hoặc bỏ buổi, hủy lịch cũ và cập nhật lịch mới.
- Hiển thị rõ trạng thái quyền và trạng thái lên lịch. Nếu không thể đặt báo thức chính xác, hướng dẫn cấp quyền và báo rõ giới hạn nếu dùng lịch không chính xác.

### FR04 — Wake Challenge

- Khi chuông reo, hiển thị môn và giờ học, phát âm thanh và rung nếu được phép.
- Người dùng chọn tắt trực tiếp hoặc giải phép toán đơn giản để dừng chuông.
- Luôn có cách dừng khẩn cấp dễ tìm. Dừng âm thanh và rung khi chuông được tắt.

### FR05 — Night Briefing

- Gửi thông báo vào giờ tối do người dùng chọn, mặc định 21:00, khi ngày mai có lịch học.
- Hiển thị môn, phòng, giờ học, giờ báo thức và đồ cần mang. Cho chỉnh danh sách đồ theo môn.
- Chạm thông báo mở lịch ngày mai. Cho tắt nhắc và yêu cầu quyền thông báo khi cần.

### FR06 — Weekly Check-in

- Tối Chủ nhật, mặc định 20:00, nhắc kiểm tra lịch tuần tới. Cho đổi giờ hoặc tắt nhắc.
- Mở tổng quan tuần sau để xem ngày nghỉ tự áp dụng, sửa lịch hoặc thêm buổi học bù.
- Khi dữ liệu nghỉ hoặc lịch thay đổi, tự cập nhật báo thức bị ảnh hưởng. Lịch vẫn hoạt động nếu chưa mở thông báo.

## 3. Quy tắc chung

- Dữ liệu lịch, cấu hình và danh sách đồ được lưu cục bộ.
- Không tự đặt báo thức từ kết quả OCR chưa được xác nhận.
- Tính ngày theo múi giờ thiết bị và mốc tuần học đã cấu hình. Xử lý trường hợp giờ thức dậy rơi vào ngày hôm trước.
- Khôi phục lịch sau khi khởi động lại thiết bị khi hệ thống cho phép. Kiểm tra lại khi đổi múi giờ hoặc quyền báo thức.
- Thông báo và báo thức tuân theo quyền, giới hạn chạy nền và hiển thị toàn màn hình của phiên bản Android. Không hứa chuông chính xác khi thiếu quyền cần thiết.
- Ảnh và kết quả OCR được xử lý trên thiết bị. Chỉ giữ ảnh nếu cần và có lựa chọn rõ ràng của người dùng.

## 4. Công nghệ dự kiến

Kotlin, Jetpack Compose, Material 3, ViewModel, Room, ML Kit Text Recognition, AlarmManager và cơ chế thông báo Android. Chọn API phù hợp cho nhắc định kỳ; thời điểm nhắc có thể bị hệ thống trì hoãn.

## 5. Tiêu chí nghiệm thu

- Nhập ảnh mẫu, sửa bản nháp và lưu được lịch sau khi đóng mở ứng dụng.
- Lịch tuần chẵn/lẻ và học bù đúng mốc học kỳ. Ngày nghỉ đã biết tự hủy chuông và ngày học kế tiếp tự có báo thức.
- Buổi học 07:00 với tổng thời gian 70 phút tạo giờ thức dậy 05:50.
- Sửa giờ hoặc bỏ buổi không để lại báo thức cũ.
- Chuông có thể dừng bằng nhiệm vụ hoặc nút khẩn cấp; kiểm tra trên thiết bị khi khóa màn hình.
- Nhắc tối và Chủ nhật mở đúng màn hình, có thể tắt riêng từng loại.
- Kiểm tra quyền bị từ chối và khôi phục lịch sau khi khởi động lại.

## 6. Ngoài phạm vi hiện tại

Tích hợp trực tiếp hệ thống trường khi chưa có nguồn dữ liệu, tài khoản đám mây, dự báo giao thông và hỗ trợ mọi bố cục ảnh. App chỉ tự nhận nghỉ đột xuất nếu có nguồn lịch trường đã tích hợp.
