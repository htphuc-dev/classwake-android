# Kế hoạch kiểm thử

## Unit test
| Trường hợp | Kết quả |
|---|---|
| 07:00 trừ 70 phút | 05:50 cùng ngày |
| 00:20 trừ 40 phút | 23:40 ngày trước |
| Tuần chẵn/lẻ theo mốc học kỳ | Chỉ sinh đúng các ngày hợp lệ |
| Ngày nghỉ đã có trong dữ liệu | Tự hủy chuông ngày nghỉ, các ngày khác giữ nguyên |
| Thêm buổi bù | Có đúng một buổi theo ngày đã chọn |
| Trùng giờ | Có cảnh báo |
| Hai tiết cùng buổi | Một báo thức cho buổi học |
| Hết kỳ nghỉ | Báo thức ngày học hợp lệ tự được lên lại |
| Nghỉ đột xuất chưa có nguồn | Hiển thị giới hạn dữ liệu, cho bổ sung ngoại lệ |
| Hai tiết cùng cơ sở cách 60 phút | Một buổi và một chuông |
| Cách 61 phút hoặc khác cơ sở | Hai buổi |
| Tắt một ngày | Các tuần sau giữ nguyên |
| Tắt mọi tuần | Chỉ áp dụng trong học kỳ |
| Học bù đã xác nhận trùng ngày nghỉ | Có báo thức riêng |
| Giờ sửa tay rồi đổi lịch | Bỏ giờ sửa tay, tính lại và báo thay đổi |
| Giờ thức dậy đã qua | Lưu lịch, cảnh báo và không đặt chuông |
| Chưa đồng ý hoặc thiếu quyền | Lưu lịch, hiển thị trạng thái chưa bật |
| Báo lại 3 lần | Sau lần cuối vẫn tắt được |
| Không tương tác 3 phút | Dừng chuông, thông báo bỏ lỡ khi có quyền |
| Dừng khẩn cấp | Giữ 5 giây, có đường dừng an toàn |
| Thiếu campusId | Yêu cầu bổ sung trước khi xác nhận |
| Tắt mọi tuần rồi bật một ngày | Riêng ngày được bật nếu lịch hợp lệ |
| Tắt toàn app hoặc ngày nghỉ | Tùy chọn riêng ngày không tạo chuông |
| Đang chờ báo lại rồi đổi lịch | Hủy báo lại cũ, tính lại chuông hợp lệ |
| Hai nhắc trùng giờ Chủ nhật | Một thông báo mở tổng quan tuần |
| Khởi động lại khi chờ báo lại | Khôi phục nếu còn tương lai và hợp lệ |
| Báo lại đã quá giờ | Ghi bỏ lỡ, không phát bù |
| Thu hồi quyền báo thức | Hiển thị trạng thái cần quyền khi mở app |
| Đổi múi giờ | Tính lại thời điểm chuông |

## Kiểm thử trên Android
1. Chọn ảnh mẫu rõ, kiểm tra bản nháp và sửa lỗi OCR.
2. Chọn ảnh mờ hoặc sai mẫu, kiểm tra đường nhập thủ công.
3. Đóng mở ứng dụng và kiểm tra dữ liệu còn nguyên.
4. Đặt báo thức gần giờ hiện tại để kiểm tra âm thanh, màn hình khóa và nút dừng.
5. Kiểm tra nhiệm vụ toán và dừng khẩn cấp.
6. Nạp ngày nghỉ ngày mai, kiểm tra chuông tự bị hủy và tự lên lại sau kỳ nghỉ. Thêm lịch bù và kiểm tra giờ mới.
7. Kiểm tra nhắc tối và Chủ nhật bằng giờ thử nghiệm có thể cấu hình.
8. Từ chối quyền thông báo hoặc báo thức chính xác, kiểm tra trạng thái và hướng dẫn.
9. Khởi động lại thiết bị, kiểm tra lịch được khôi phục khi có quyền.
10. Kiểm tra chế độ tiết kiệm pin, đổi múi giờ và chỉnh lịch sát giờ chuông.

Ghi phiên bản Android, thiết bị, kết quả thực tế và lỗi vào nhật ký. Chỉ đánh dấu đạt sau khi đã chạy kiểm thử.
