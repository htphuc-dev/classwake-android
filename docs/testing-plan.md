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
