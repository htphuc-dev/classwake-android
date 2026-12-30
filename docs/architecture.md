# Kiến trúc ClassWake

## Định hướng
Ứng dụng Android native dùng Kotlin, Jetpack Compose và Material 3. Dữ liệu chính lưu trên thiết bị bằng Room. Chưa có máy chủ hoặc đăng nhập.

## Phân lớp
- UI: màn hình Compose hiển thị trạng thái và gửi sự kiện tới ViewModel.
- ViewModel: quản lý trạng thái màn hình bằng StateFlow, gọi các ca sử dụng.
- Domain: mô hình và hàm thuần tính buổi học, giờ thức dậy, kiểm tra xung đột.
- Data: repository điều phối Room và chuyển đổi dữ liệu.
- Android integration: bộ đọc ảnh OCR, bộ lập lịch báo thức và bộ gửi thông báo. Tách qua interface để kiểm thử bằng bản giả lập.

Luồng dữ liệu đi từ UI tới ViewModel, domain và repository. Room phát dữ liệu thay đổi để UI cập nhật. Các thao tác I/O chạy ngoài luồng giao diện.

## Quy tắc nghiệp vụ
Logic gom buổi theo campusId, ưu tiên bật/tắt, tính giờ, áp dụng ngày nghỉ và quản lý báo lại thuộc domain theo [business-rules.md](business-rules.md). Bộ lập lịch Android đối chiếu trạng thái và hủy hoặc khôi phục lịch hợp lệ.

## Cấu trúc dự kiến
```
app/src/main/java/.../classwake/
  data/local/
  data/repository/
  domain/model/
  domain/usecase/
  integration/ocr/
  integration/alarm/
  integration/notification/
  ui/home/
  ui/schedule/
  ui/importschedule/
  ui/alarm/
  ui/settings/
  ui/theme/
```

Dự án một module Android ở phiên bản đầu. Giữ phần tính lịch độc lập Android để kiểm thử nhanh. Chọn phiên bản SDK và thư viện khi khởi tạo dự án, kiểm tra tương thích trước khi cố định.
