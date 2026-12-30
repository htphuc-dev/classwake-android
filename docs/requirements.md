# Đặc tả ClassWake

## Mục tiêu

ClassWake giúp sinh viên nhập lịch theo ngày, tự đặt báo thức và chuẩn bị cho buổi học tiếp theo. Lịch và tùy chọn lưu trên thiết bị, không cần tài khoản.

## Chức năng

### Nhập và quản lý lịch
- Chọn ảnh từ thư viện, đọc trên thiết bị và kiểm tra môn, thứ, giờ, phòng, cơ sở trước khi lưu. Cho thêm hoặc sửa bằng tay khi ảnh không phù hợp.
- Chọn ngày bắt đầu và khoảng áp dụng từ 1 đến 7 ngày. Mặc định là tuần hiện tại, cuối tuần là tuần sau.
- Lịch chỉ có hiệu lực trong khoảng đã chọn. Không tự lặp sang học kỳ hay tuần tiếp theo.
- Cho sửa, xóa lịch và nhập ngày nghỉ hoặc học bù theo ngày cụ thể. Nghỉ đã nhập tự hủy chuông liên quan. Học bù đã xác nhận vẫn được tính trong ngày nghỉ.

### Báo thức
- Sau khi xác nhận nhập ảnh, bật đặt báo thức tự động. Hồ sơ mới mặc định bật báo thức và thử thách tắt chuông. Giữ lựa chọn thử thách đã lưu trước đây.
- Giờ thức dậy bằng giờ bắt đầu buổi trừ thời gian chuẩn bị, đi đường và dự phòng. Cho chỉnh riêng từng buổi.
- Gộp các tiết cùng ngày, cùng cơ sở có khoảng nghỉ tối đa 60 phút. Chuông hiển thị môn đầu tiên, giờ và phòng; có thể xem cả buổi.
- Nếu giờ thức dậy đã qua thì bỏ qua chuông đó và cảnh báo. Thiếu quyền Android vẫn lưu lịch và hướng dẫn cấp quyền.
- Thử thách yêu cầu giải toán. Luôn có dừng khẩn cấp giữ 5 giây và đường dừng an toàn. Báo lại 5 phút, tối đa 3 lần. Chuông tự dừng sau 3 phút không tương tác.

### Nhắc lịch
- Nhắc tối mặc định 21:00 khi ngày mai có lịch, gồm môn, phòng, giờ thức dậy và đồ cần mang.
- Nhắc tuần mới mặc định Chủ nhật 20:00. Khi khoảng lịch kết thúc giữa tuần cũng nhắc vào giờ nhắc tuần đã chọn.
- Thông báo có nút Giữ nguyên cho tuần sau khi có lịch gần đây phù hợp. Chỉ sao chép khi người dùng bấm và tuần đích chưa có lịch. Cho nhập ảnh mới nếu lịch thay đổi.
- Cho đổi giờ hoặc tắt lời nhắc. Thông báo thông thường có thể đến muộn do giới hạn Android.

## Nghiệm thu
- Lịch 1–7 ngày chỉ tạo chuông trong khoảng đã lưu.
- Giữ lịch một chạm tạo bản sao cho tuần kế tiếp, không ghi đè hoặc nhân đôi.
- Ngày nghỉ, học bù, sửa lịch và quyền bị từ chối được xử lý đúng. Kiểm tra chuông, thông báo và khởi động lại trên thiết bị.
