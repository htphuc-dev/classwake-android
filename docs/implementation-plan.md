# Kế hoạch triển khai

| Giai đoạn | Công việc | Tiêu chí hoàn thành |
|---|---|---|
| 1. Thiết kế | Chốt yêu cầu, màn hình, kiến trúc, prompt | Tài liệu thống nhất, có mẫu ảnh và bảng tiết cần hỗ trợ |
| 2. Khởi tạo | Sinh bộ khung bằng Google AI Studio, cấu hình Kotlin, Compose, Room | Build và mở được app |
| 3. Giao diện | Trang chủ, lịch, báo thức, cài đặt và thiết lập | Điều hướng được, có trạng thái trống và lỗi |
| 4. Lịch học | OCR, phân tích mẫu, chỉnh bản nháp, lưu lịch, tuần chẵn/lẻ | Nhập và sửa được lịch mẫu, có nhập tay |
| 5. Báo thức | Tính giờ, đặt/hủy, nhiệm vụ toán, tự áp dụng ngày nghỉ từ dữ liệu và học bù | Kiểm tra chuông và cập nhật trên thiết bị |
| 6. Nhắc lịch | Nhắc tối, Chủ nhật và đồ cần mang | Thông báo mở đúng lịch, tắt được từng loại |
| 7. Hoàn thiện | Test, sửa lỗi, build APK, tài liệu và ảnh | Có kết quả kiểm thử và nhật ký thực tế |

## Quy tắc tham chiếu
Áp dụng [business-rules.md](business-rules.md) cho giai đoạn lịch học, báo thức và kiểm thử.

## Cách làm
Dùng cùng một bản mã nguồn. Sau mỗi phần, build, kiểm thử, ghi lỗi và commit theo thay đổi thực tế. Khoảng 25–30 commit chỉ là ước lượng. Chụp minh chứng khi thực hiện Google AI Studio, GitHub, Android Studio và chạy ứng dụng.

## Thứ tự xử lý rủi ro
Kiểm tra sớm khả năng đọc ảnh mẫu và báo thức khi khóa màn hình. Nếu OCR gặp khó, giữ đường nhập tay hoạt động và ghi rõ giới hạn. Nếu thiếu quyền hệ thống, báo trạng thái chính xác và kiểm thử phương án phù hợp.
