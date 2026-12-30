# Quy tắc nghiệp vụ báo thức

> Luồng mặc định hiện tại dùng lịch trong khoảng 1–7 ngày, không lặp cả học kỳ. Xem [quy tắc lịch theo tuần](weekly-timetable-rules.md). Các mô tả tuần lẻ/chẵn và học kỳ bên dưới chỉ áp dụng cho dữ liệu cũ.

Tài liệu này là nguồn quy tắc cho việc triển khai và kiểm thử ClassWake.

## 1. Gom buổi học
- Mỗi buổi có một báo thức, tính từ giờ bắt đầu tiết đầu tiên.
- Sắp xếp tiết theo ngày và giờ. Gộp hai tiết liên tiếp khi cùng ngày, cùng cơ sở và khoảng nghỉ từ 0 đến 60 phút, tính từ giờ kết thúc tiết trước đến giờ bắt đầu tiết sau.
- Khoảng nghỉ trên 60 phút hoặc khác cơ sở tạo buổi mới. Nếu tiết trùng giờ, cảnh báo để sửa trước khi lưu.
- Học sáng và chiều cách nhau hơn 60 phút tạo hai báo thức nếu cả hai được bật.

## 2. Tính giờ
- Giờ báo thức bằng giờ bắt đầu buổi trừ thời gian chuẩn bị, di chuyển và dự phòng.
- Mặc định dùng cấu hình cá nhân. Cho phép nhập thời gian chuẩn bị và di chuyển riêng cho buổi sau khi người dùng đã ở trường. App không tự suy đoán vị trí.
- Tính với ngày giờ đầy đủ nếu kết quả rơi vào ngày trước.
- Sửa giờ báo thức của một buổi chỉ áp dụng cho lần đó. Giữ giờ sửa tay khi lịch và cấu hình liên quan chưa thay đổi.
- Khi giờ học, cơ sở hoặc thời gian cá nhân liên quan thay đổi, bỏ giờ sửa tay của buổi bị ảnh hưởng, tính lại và thông báo cho người dùng.
- Nếu giờ thức dậy đã qua, cảnh báo và bỏ qua báo thức đó, vẫn lưu lịch học.

## 3. Bật và tắt
- Sau khi lưu lịch, hiển thị giờ dự kiến và cho người dùng đồng ý bật báo thức tự động. Mặc định chưa bật.
- Khi đã đồng ý và đủ quyền Android, tự đặt các báo thức tương lai hợp lệ. Các thay đổi lịch tiếp theo tự cập nhật.
- Nếu chưa đồng ý hoặc thiếu quyền, vẫn lưu lịch và hiển thị rõ Báo thức đang tắt hoặc Chưa được cấp quyền.
- Tắt một buổi mặc định chỉ áp dụng ngày đã chọn. Tùy chọn mọi tuần áp dụng quy tắc lịch tương ứng trong học kỳ hiện tại.

## 4. Ngày nghỉ và học bù
- Bản đầu cho người dùng nhập ngày nghỉ, khoảng nghỉ hoặc ngoại lệ một buổi. Sau khi lưu, tự hủy báo thức tương ứng.
- Khi hết nghỉ, tự đặt lại báo thức cho các buổi hợp lệ nếu chế độ tự động còn bật.
- Buổi học bù đã được xác nhận được ưu tiên trên ngày nghỉ và có báo thức riêng. Cảnh báo khi thêm học bù vào ngày nghỉ.
- Chưa tích hợp nguồn lịch trường thì không tự biết nghỉ đột xuất.

## 5. Chuông và báo lại
- Khi bật thử thách, giải đúng phép toán để dừng chuông. Khi tắt thử thách, dùng nút Tắt chuông.
- Nút dừng khẩn cấp luôn khả dụng, giữ 5 giây để dừng. Cung cấp phương án dừng an toàn nếu thao tác giữ không thực hiện được hoặc giao diện lỗi.
- Báo lại sau 5 phút, tối đa 3 lần cho mỗi báo thức. Sau lần báo lại thứ ba vẫn có thể tắt chuông.
- Nếu không có tương tác, chuông tự dừng sau 3 phút và để lại thông báo bỏ lỡ nếu được cấp quyền thông báo.
- Không khóa thiết bị hoặc chặn thao tác hệ thống. Dừng âm thanh và rung ở mọi đường kết thúc.

## 6. Cơ sở và ưu tiên bật/tắt
- Mỗi tiết cần campusId. Khi thiếu cơ sở, yêu cầu bổ sung trong bước xác nhận lịch. Cơ sở dùng để gom buổi, phòng học có thể khác nhau.
- Báo thức thuộc nhóm tiết đã gom. Tắt một ngày chỉ ảnh hưởng lần học đó. Tắt mọi tuần áp dụng nhóm tiết lặp tương ứng trong học kỳ, theo thứ và tập quy tắc tiết.
- Thứ tự xử lý là chế độ tự động toàn app, ngày nghỉ và ngoại lệ, tùy chọn mọi tuần, tùy chọn riêng ngày, sau cùng quyền Android và giờ hợp lệ.
- Tùy chọn riêng ngày được ưu tiên hơn tùy chọn mọi tuần. Không thể bật ngày nghỉ bằng tùy chọn chuông; cần buổi học bù đã xác nhận. Chế độ toàn app tắt thì không đặt chuông nào.

## 7. Hủy và khôi phục báo lại
- Báo lại gắn với khóa buổi học cụ thể và thời điểm kích hoạt. Hủy cả chuông gốc và báo lại khi buổi bị hủy, ngày nghỉ, tắt chuông, tắt chế độ tự động hoặc giờ học thay đổi.
- Khi lịch đổi, tính chuông mới nếu hợp lệ. Không phát báo lại của lịch cũ.
- Sau khi khởi động lại, chỉ khôi phục báo lại còn ở tương lai và buổi còn hợp lệ. Báo lại đã quá giờ được ghi nhận bỏ lỡ, không phát bù.

## 8. Thông báo trùng giờ
- Khi nhắc tối và nhắc Chủ nhật cùng thời điểm và đều đủ điều kiện, gộp thành một thông báo. Mở tổng quan tuần tới, có đường dẫn xem lịch ngày mai.
- Nếu khác giờ, gửi riêng theo cấu hình. Nhắc tối chỉ gửi khi ngày mai có lịch học.

## 9. Vòng đời Android
- Theo dõi trạng thái DISABLED, PENDING_PERMISSION, SCHEDULED, RINGING, SNOOZED, DISMISSED, MISSED và CANCELLED.
- Khi thiếu hoặc bị thu hồi quyền đặt báo thức chính xác, cập nhật trạng thái chưa bảo đảm đặt chuông, kiểm tra lại khi app mở và hướng dẫn cấp quyền. Lịch học vẫn được lưu.
- Khôi phục báo thức tương lai hợp lệ sau khi khởi động lại nếu hệ thống cho phép. Kiểm tra lại lịch khi đổi múi giờ.
- Đối chiếu trạng thái buổi trước khi phát chuông để loại lịch cũ. Áp dụng giới hạn chạy nền và quyền hiển thị của Android.
- Hủy báo lại khi buổi không còn hợp lệ, kể cả sau khi khởi động lại.

## 10. Phạm vi OCR
- Bản đầu hỗ trợ một mẫu thời khóa biểu thực tế của trường. Cần ảnh mẫu cùng bố cục, bảng giờ tiết, cách đánh số tuần và cách ghi tuần chẵn/lẻ, phòng học.
- Chọn ảnh, OCR lấy chữ và tọa độ, phân tích theo mẫu, đánh dấu trường chưa rõ và hiển thị bản nháp.
- Người dùng sửa và xác nhận trước khi lưu. Nếu không nhận diện được mẫu, cho nhập thủ công.

Ngày học gốc trong thông tin học bù dùng để ghi chú. Để hủy buổi gốc, người dùng nhập ngày nghỉ hoặc tắt buổi tương ứng. Buổi học bù đã xác nhận vẫn được tính riêng.

Màn reo hiển thị môn đầu tiên theo giờ bắt đầu, giờ học và phòng/cơ sở. Khi có nhiều môn trong buổi, nút Xem lịch cả buổi mở danh sách. Có thể mở rộng thông báo để xem các môn trong buổi.
