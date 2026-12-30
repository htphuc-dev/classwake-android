# Đặc tả ClassWake

> Luồng mặc định hiện tại dùng lịch trong khoảng 1–7 ngày, không lặp cả học kỳ. Xem [quy tắc lịch theo tuần](weekly-timetable-rules.md). Các mô tả tuần lẻ/chẵn và học kỳ bên dưới chỉ áp dụng cho dữ liệu cũ.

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
- Người dùng nhập lịch nghỉ hoặc ngoại lệ trong bản đầu. App tự hủy chuông ngày nghỉ và lên lịch lại sau kỳ nghỉ. Học bù đã xác nhận được ưu tiên.
- Thêm buổi học bù theo ngày cụ thể. Kiểm tra trùng giờ và thông báo để người dùng xử lý.

### FR03 — Smart Wake

- Mỗi buổi có một báo thức. Gộp tiết cùng ngày, cùng campusId, khoảng nghỉ 0–60 phút. Khoảng nghỉ lớn hơn 60 phút hoặc khác cơ sở tạo buổi mới. Yêu cầu bổ sung cơ sở khi xác nhận lịch.
- Giờ báo thức bằng giờ bắt đầu buổi trừ thời gian chuẩn bị, di chuyển và dự phòng. Cho cấu hình riêng buổi sau.
- Người dùng đồng ý bật tự động một lần sau khi lưu lịch. Nếu thiếu quyền hoặc chưa đồng ý, vẫn lưu lịch và hiển thị trạng thái.
- Tắt một buổi mặc định chỉ ngày đó; có tùy chọn mọi tuần trong học kỳ. Tùy chọn riêng ngày ưu tiên hơn mọi tuần, sau khi kiểm tra chế độ toàn app và ngày nghỉ.
- Khi lịch hoặc cấu hình liên quan thay đổi, hủy chuông cũ, bỏ giờ sửa tay của buổi bị ảnh hưởng và tính lại, thông báo thay đổi.
- Nếu giờ thức dậy đã qua, cảnh báo và bỏ qua chuông của buổi đó.
- Xem [quy tắc nghiệp vụ](business-rules.md) để biết chi tiết.

### FR04 — Wake Challenge

- Khi chuông reo, hiển thị môn và giờ học. Bật thử thách thì giải đúng phép toán để dừng, tắt thử thách thì dùng nút Tắt chuông.
- Dừng khẩn cấp bằng cách giữ 5 giây, luôn có phương án dừng an toàn khi thao tác lỗi.
- Báo lại sau 5 phút, tối đa 3 lần. Lần cuối vẫn tắt được.
- Không tương tác trong 3 phút thì tự dừng và gửi thông báo bỏ lỡ khi có quyền. Dừng âm thanh và rung ở mọi đường kết thúc.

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
