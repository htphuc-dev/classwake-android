# Nguyên lý hoạt động

## Nhập ảnh và OCR
1. Người dùng chọn ảnh qua trình chọn ảnh Android.
2. OCR đọc văn bản và tọa độ trên thiết bị. Bộ phân tích ánh xạ vị trí vào cột ngày, hàng tiết của mẫu đã hỗ trợ.
3. Đổi tiết thành giờ theo bảng giờ tiết học. Các ô không rõ được đánh dấu cần sửa.
4. Người dùng kiểm tra, chỉnh sửa và xác nhận. Kiểm tra giờ kết thúc sau giờ bắt đầu và cảnh báo trùng lịch.
5. Lưu lịch vào Room. Nếu ảnh không phù hợp mẫu, cho nhập thủ công.

## Tạo buổi học
Lấy ngày trong học kỳ, áp dụng thứ, số tuần và khoảng tuần của quy tắc. Loại các buổi bị bỏ qua, sau đó thêm buổi học bù. Lịch học bù có ngày riêng. Không thay đổi quy tắc lặp khi chỉ bỏ một buổi.

## Tự động xử lý ngày nghỉ
- Dùng lịch nghỉ lễ đã cấu hình theo năm và lịch nghỉ trường khi có dữ liệu. Cập nhật theo thông báo chính thức, gồm ngày nghỉ bù khi áp dụng. Trường có thể có lịch riêng.
- Khi dữ liệu thay đổi, tính lại các buổi bị ảnh hưởng, hủy PendingIntent báo thức tương ứng và không tạo chuông ngày nghỉ. Khi hết nghỉ, tự lên lịch các buổi hợp lệ tiếp theo.
- Nếu có nguồn lịch trường đã tích hợp, cập nhật nghỉ đột xuất từ nguồn đó. Khi chưa có dữ liệu, app không thể tự biết nghỉ đột xuất; cho bổ sung ngoại lệ khi cần. Hiển thị nguồn và lần cập nhật gần nhất.
- Kiểm tra lại ngày nghỉ trước khi phát chuông để tránh báo thức lỗi thời. Không cần mở thông báo Chủ nhật để áp dụng lịch nghỉ.

## Tính giờ thức dậy
Lấy giờ bắt đầu buổi đầu của ngày học, trừ thời gian chuẩn bị, đi đường và dự phòng. Nếu nhiều buổi cùng ngày ở cùng địa điểm, mặc định chỉ cần một báo thức trước buổi đầu. Ví dụ 07:00 trừ 30, 25 và 10 phút cho kết quả 05:55. Cho phép người dùng sửa hoặc tắt báo thức. Xử lý phép trừ qua nửa đêm bằng ngày giờ đầy đủ.

## Lên lịch và hủy
- Sau khi người dùng bật báo thức, lập lịch cho các ngày sắp tới trong một khoảng hữu hạn, ví dụ 14 ngày. Bổ sung các ngày tiếp theo khi ứng dụng, sự kiện chuông hoặc tác vụ làm mới được chạy. Theo dõi ngày cuối đã lên lịch và cảnh báo nếu không thể gia hạn.
- Dùng AlarmManager cho báo thức. Kiểm tra quyền báo thức chính xác khi phiên bản Android yêu cầu. Nếu thiếu quyền, hiển thị trạng thái chưa bảo đảm đúng giờ.
- Khi lịch hoặc cấu hình thay đổi, hủy các PendingIntent cũ theo ID ổn định rồi tạo lại. Đối chiếu dữ liệu đã lưu để tránh chuông trùng.
- Khôi phục sau khi khởi động lại và kiểm tra lại khi đổi múi giờ hoặc quyền. Việc làm mới định kỳ có thể bị trì hoãn, cần hiển thị phạm vi đã lên lịch và cảnh báo khi chưa đủ.
- Khi chuông chạy, phát âm thanh qua cơ chế Android phù hợp. Màn hình chuông phụ thuộc quyền và giới hạn hiển thị của hệ thống. Luôn có đường dừng từ thông báo hoặc ứng dụng.

## Nhiệm vụ tắt chuông
Tạo phép toán đơn giản tại thời điểm reo. Trả lời đúng sẽ dừng chuông và rung. Cho phép dừng khẩn cấp bất cứ lúc nào. Không khóa thiết bị hoặc chặn thao tác hệ thống.

## Nhắc lịch
- Nhắc tối đọc lịch ngày mai và danh sách đồ cần mang. Chỉ gửi khi có buổi học.
- Nhắc Chủ nhật mở tổng quan tuần tiếp theo. Lịch đã lưu tiếp tục hoạt động nếu không xác nhận lại.
- Dùng thông báo Android và cơ chế lên lịch phù hợp với thời điểm mong muốn. Kiểm tra quyền thông báo; nhắc thông thường có thể đến muộn do tiết kiệm pin.
- Khi thay đổi giờ nhắc hoặc tắt nhắc, hủy lịch cũ và cập nhật lịch mới.
