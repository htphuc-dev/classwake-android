# Nguyên lý hoạt động

> Luồng mặc định hiện tại dùng lịch trong khoảng 1–7 ngày, không lặp cả học kỳ. Xem [quy tắc lịch theo tuần](weekly-timetable-rules.md). Các mô tả tuần lẻ/chẵn và học kỳ bên dưới chỉ áp dụng cho dữ liệu cũ.

## Nhập ảnh và OCR
1. Người dùng chọn ảnh qua trình chọn ảnh Android.
2. OCR đọc văn bản và tọa độ trên thiết bị. Bộ phân tích ánh xạ vị trí vào cột ngày, hàng tiết của mẫu đã hỗ trợ.
3. Đổi tiết thành giờ theo bảng giờ tiết học. Các ô không rõ được đánh dấu cần sửa.
4. Người dùng kiểm tra, chỉnh sửa và xác nhận. Kiểm tra giờ kết thúc sau giờ bắt đầu và cảnh báo trùng lịch.
5. Lưu lịch vào Room. Nếu ảnh không phù hợp mẫu, cho nhập thủ công.

## Tạo buổi học
Lấy ngày trong học kỳ, áp dụng thứ, số tuần và khoảng tuần của quy tắc. Loại các buổi bị bỏ qua, sau đó thêm buổi học bù. Lịch học bù có ngày riêng. Không thay đổi quy tắc lặp khi chỉ bỏ một buổi.

## Tự động xử lý ngày nghỉ
Người dùng nhập ngày nghỉ, khoảng nghỉ hoặc ngoại lệ một buổi trong bản đầu. Sau khi lưu, app tự hủy chuông bị ảnh hưởng và lên lịch lại khi hết nghỉ nếu chế độ tự động còn bật. Buổi học bù đã xác nhận được ưu tiên và có chuông riêng. Chưa tích hợp nguồn trường thì app không tự biết nghỉ đột xuất.

## Tính giờ thức dậy
Áp dụng [quy tắc nghiệp vụ](business-rules.md). Gộp tiết theo ngày, cơ sở và khoảng nghỉ tối đa 60 phút. Mỗi buổi có một báo thức trước tiết đầu. Dùng thời gian cá nhân mặc định hoặc cấu hình riêng buổi sau. Xử lý ngày giờ qua nửa đêm.

Khi lịch hoặc cấu hình liên quan thay đổi, bỏ giờ sửa tay của buổi bị ảnh hưởng, tính lại và thông báo. Nếu giờ mới đã qua, cảnh báo và bỏ qua chuông. Tắt một buổi mặc định chỉ ngày đó, tùy chọn mọi tuần áp dụng trong học kỳ.

## Lên lịch và hủy
- Theo [quy tắc nghiệp vụ](business-rules.md), áp dụng chế độ toàn app, ngày nghỉ, tùy chọn nhóm lặp, tùy chọn riêng ngày rồi kiểm tra quyền và giờ.
- Tùy chọn riêng ngày ưu tiên hơn mọi tuần. Nhóm lặp gắn với học kỳ, thứ và tập quy tắc tiết.
- Sau khi người dùng đồng ý và đủ quyền, đặt các chuông tương lai hợp lệ bằng AlarmManager. Theo dõi phạm vi đã lên lịch và gia hạn khi hệ thống cho phép.
- Khi lịch đổi hoặc bị hủy, hủy cả chuông gốc và báo lại theo ID ổn định. Tính lại nếu buổi còn hợp lệ.
- Khi quyền bị thu hồi, kiểm tra lại khi mở app, hiển thị trạng thái và hướng dẫn cấp lại. Khi khởi động lại, khôi phục chuông và báo lại còn ở tương lai nếu hợp lệ. Báo lại quá giờ được ghi nhận bỏ lỡ.
- Khi đổi múi giờ, tính lại theo giờ địa phương. Kiểm tra lại buổi trước khi phát chuông. Giao diện và âm thanh tuân theo giới hạn Android.

## Nhiệm vụ tắt chuông
Nếu bật thử thách, yêu cầu giải toán đúng. Nếu tắt thử thách, hiển thị nút Tắt chuông. Dừng khẩn cấp bằng cách giữ 5 giây, luôn có đường dừng an toàn nếu thao tác lỗi.

Báo lại sau 5 phút, tối đa 3 lần. Sau lần cuối vẫn tắt được. Không tương tác trong 3 phút thì dừng chuông, rung và gửi thông báo bỏ lỡ nếu có quyền. Không chặn thao tác hệ thống.

## Nhắc lịch
- Nhắc tối đọc lịch ngày mai và danh sách đồ cần mang. Chỉ gửi khi có buổi học.
- Nhắc Chủ nhật mở tổng quan tuần tiếp theo. Nếu trùng giờ nhắc tối và cả hai đủ điều kiện, gộp một thông báo mở tổng quan tuần với đường dẫn xem ngày mai.
- Dùng thông báo Android và cơ chế lên lịch phù hợp với thời điểm mong muốn. Kiểm tra quyền thông báo; nhắc thông thường có thể đến muộn do tiết kiệm pin.
- Khi thay đổi giờ nhắc hoặc tắt nhắc, hủy lịch cũ và cập nhật lịch mới.
