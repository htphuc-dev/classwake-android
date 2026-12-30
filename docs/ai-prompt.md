# Prompt cho Google AI Studio

Dùng nội dung dưới đây cùng các tài liệu yêu cầu. Lưu lại prompt thực tế và ảnh chụp quá trình sinh mã nguồn trong nhật ký.

## Prompt

Bạn là kỹ sư Android. Hãy tạo bộ khung dự án Android native ClassWake bằng Kotlin, Jetpack Compose và Material 3. Dự án phải mở và build được bằng Android Studio, có Gradle Wrapper và cấu hình Gradle tương thích. Nếu môi trường AI Studio chỉ hỗ trợ ứng dụng web, hãy nêu rõ giới hạn và cung cấp các file nguồn Android để tải về, không tạo giao diện web thay thế.

ClassWake dành cho sinh viên. Luồng chính là chọn ảnh thời khóa biểu, OCR, kiểm tra và sửa lịch, tính giờ thức dậy rồi xác nhận đặt báo thức. Hỗ trợ lịch tuần chẵn/lẻ, tự hủy báo thức ngày nghỉ theo dữ liệu lịch nghỉ đã có và tự lên lại sau kỳ nghỉ, buổi học bù, nhiệm vụ toán để tắt chuông và nút dừng khẩn cấp. Nhắc lịch ngày mai vào buổi tối và nhắc kiểm tra tuần tới vào tối Chủ nhật. Danh sách đồ cần mang được lưu theo môn.

Dùng ViewModel và StateFlow cho trạng thái UI, Room cho dữ liệu cục bộ, ML Kit Text Recognition cho OCR trên thiết bị, AlarmManager cho báo thức và API thông báo Android phù hợp. Tách logic tính lịch khỏi UI. Bản đầu cho người dùng nhập ngày nghỉ, khoảng nghỉ và ngoại lệ. Không giả định biết nghỉ đột xuất. Đọc đầy đủ business-rules.md về campusId, ưu tiên bật/tắt, hủy báo lại, khôi phục, thông báo trùng giờ và phạm vi OCR. Xử lý quyền báo thức chính xác, quyền thông báo, khởi động lại máy và giới hạn hiển thị khi khóa màn hình. Hiển thị rõ trạng thái nếu thiếu quyền.

Điều hướng gồm Trang chủ, Lịch học, Báo thức và Cài đặt. Bổ sung luồng thiết lập ban đầu, chọn ảnh, xem bản nháp OCR, sửa buổi học, chuông đang reo và tổng quan tuần tới. Hỗ trợ giao diện sáng/tối và trợ năng.

Với OCR, chỉ hỗ trợ một mẫu thời khóa biểu đã cung cấp. Nếu chưa có ảnh mẫu, tạo interface và luồng nhập tay hoạt động, ghi rõ phần phân tích ảnh chưa được xác minh. Không tự đặt báo thức từ bản nháp chưa xác nhận.

Cung cấp cây thư mục, nội dung các file dự án, hướng dẫn build, kiểm thử logic và README có chỗ điền họ tên, MSSV, lớp. Không đưa khóa bí mật vào mã nguồn. Ghi rõ tính năng đã triển khai và phần cần hoàn thiện. Ưu tiên bộ khung chạy được trước, sau đó triển khai từng nhóm chức năng trong kế hoạch.

## Quy tắc nghiệp vụ bắt buộc
Đọc [business-rules.md](business-rules.md) khi triển khai. Áp dụng quy tắc gom buổi, bật/tắt, ngày nghỉ, học bù, giờ sửa tay, thử thách và báo lại đúng đặc tả. Bản đầu cho người dùng nhập ngày nghỉ; app tự cập nhật chuông.

## Sau khi nhận kết quả
Kiểm tra các file thực tế, build trên Android Studio và lưu lỗi nếu có. Dùng ảnh thời khóa biểu và bảng giờ tiết thực tế để hoàn thiện bộ phân tích. Không đánh dấu đã kiểm thử khi chưa chạy.
