# Kết quả xác nhận ClassWake

Ngày 30/12/2026

## Bản dựng

- Chạy .\gradlew.bat assembleDebug testDebugUnitTest thành công.
- 39 kiểm thử đạt, 0 thất bại, 0 lỗi, 0 bỏ qua.
- APK debug nằm tại app/build/outputs/apk/debug/app-debug.apk.

## Đã thử trên máy ảo Android API 37

- Đặt chuông thật, khóa màn hình, xác nhận chuông hiện và báo lại sau 5 phút. Đã dừng chuông.
- Chọn [ảnh minh họa](test-fixtures/classwake-timetable-sample.png), nhận hai môn, sửa bản nháp, xác nhận lưu vào Room và xóa mục thử.
- Đặt nhắc tối gần giờ hiện tại, nhận thông báo và chạm để mở lịch ngày mai. Đã trả giờ nhắc về 21:00.
- Mở tổng quan tuần sau và kiểm tra các nút điều hướng. Bật/tắt báo thức thử, sau đó tắt tự động để tránh chuông từ lịch mẫu.
- Bản cập nhật đã mở được với dữ liệu Room từ phiên bản trước trên máy ảo.

## Phần cần kiểm tra thêm

- Chưa có ảnh thật của trường. Cấu hình lưới và bảng giờ tiết vẫn là minh họa.
- Cần thử điện thoại thật, khởi động lại, đổi múi giờ, quyền toàn màn hình và chế độ tiết kiệm pin. Android có thể trì hoãn nhắc lịch.
- Ngày học gốc của buổi học bù chỉ dùng ghi chú. Nhập ngày nghỉ hoặc tắt buổi gốc để hủy chuông tương ứng.
- Bản debug dùng để thử. Chưa tạo bản phát hành ký chính thức.

Xem [hướng dẫn kiểm thử thủ công](manual-test-guide.md).