# Màn hình và luồng sử dụng ClassWake

> Luồng mặc định hiện tại dùng lịch trong khoảng 1–7 ngày, không lặp cả học kỳ. Xem [quy tắc lịch theo tuần](weekly-timetable-rules.md). Các mô tả tuần lẻ/chẵn và học kỳ bên dưới chỉ áp dụng cho dữ liệu cũ.

## 1. Điều hướng

Thanh điều hướng chính gồm **Trang chủ**, **Lịch học**, **Báo thức**, **Cài đặt**. Nhập ảnh và chỉnh sửa mở từ trang Lịch học. Màn hình chuông mở khi báo thức được kích hoạt theo khả năng hiển thị của Android.

## 2. Danh sách màn hình

| Màn hình | Nội dung và thao tác |
|---|---|
| Thiết lập ban đầu | Chọn ngày đầu, cuối học kỳ, mốc tuần chẵn/lẻ, bảng giờ tiết học và thời gian chuẩn bị, di chuyển, dự phòng. |
| Trang chủ | Buổi học và báo thức tiếp theo, giờ thức dậy, phòng học, nút nhập lịch và xem ngày mai. Có trạng thái chưa có lịch. |
| Lịch học | Chọn tuần, xem buổi học theo ngày, hiển thị tuần chẵn/lẻ. Xem ngày nghỉ tự áp dụng, thêm thủ công, nhập ảnh hoặc thêm buổi học bù. |
| Nhập ảnh | Chọn ảnh từ thư viện, xem trước và bắt đầu nhận diện. Hiển thị trạng thái đang đọc hoặc lỗi. |
| Kiểm tra lịch | Danh sách bản nháp gồm môn, thứ, tiết/giờ, cơ sở, phòng và tuần. Bổ sung cơ sở còn thiếu, sửa và xác nhận lưu. |
| Chi tiết buổi học | Chỉnh giờ, phòng, đồ cần mang; xem trạng thái nghỉ hoặc sửa lịch lặp. |
| Báo thức | Danh sách theo buổi, trạng thái quyền, giờ tính và lựa chọn tắt ngày này hoặc mọi tuần trong học kỳ. |
| Chuông đang reo | Tên môn, giờ vào học, nhiệm vụ toán nếu bật, nút giữ 5 giây để dừng khẩn cấp, nút báo lại và số lượt còn lại. Nếu tắt thử thách, có nút Tắt chuông. |
| Cài đặt | Thời gian cá nhân và thời gian riêng buổi sau, học kỳ, bảng tiết, loại nhiệm vụ, giờ nhắc tối và Chủ nhật, nguồn lịch nghỉ, quyền hệ thống. |
| Tổng quan tuần tới | Lịch thứ Hai đến Chủ nhật của tuần tới, giờ báo thức, thao tác nhập ngày nghỉ hoặc thêm lịch bù. |

## 3. Luồng A — Nhập lịch lần đầu

1. Mở ứng dụng và hoàn thành thiết lập học kỳ, giờ tiết và thời gian cá nhân.
2. Chọn Lịch học → Nhập ảnh → chọn ảnh → xem trước → nhận diện.
3. Kiểm tra bản nháp, sửa mục sai hoặc nhập thủ công nếu nhận diện thất bại.
4. Xác nhận lưu, xem lịch tuần và giờ thức dậy dự kiến.
5. Đồng ý bật báo thức tự động; nếu thiếu quyền, ứng dụng giải thích và dẫn đến cài đặt phù hợp. Sau khi quay lại, kiểm tra và lên lịch nếu có quyền.

## 4. Luồng B — Thức dậy và chuẩn bị

1. Buổi tối, mở thông báo lịch ngày mai để xem môn, phòng, đồ cần mang và giờ thức dậy.
2. Đến giờ báo thức, ứng dụng phát chuông theo khả năng và quyền của Android.
3. Khi bật thử thách, giải toán để dừng. Khi tắt, dùng nút Tắt chuông. Có thể giữ 5 giây để dừng khẩn cấp hoặc báo lại nếu còn lượt.
4. Chuông và rung dừng. Trang chủ hiển thị buổi học tiếp theo.

## 5. Luồng C — Nghỉ học và học bù

1. Người dùng nhập ngày nghỉ hoặc khoảng nghỉ. App tự hủy chuông liên quan.
2. Tự đánh dấu ngày nghỉ, hủy báo thức tương ứng và giữ lịch các ngày khác.
3. Sau kỳ nghỉ, tự tạo lại báo thức cho ngày học hợp lệ nếu chế độ tự động còn bật.
4. Khi có lịch học bù, thêm ngày, giờ, môn và phòng hoặc nhận từ nguồn trường đã tích hợp.
5. Nếu nghỉ đột xuất chưa có nguồn dữ liệu, cho bổ sung ngoại lệ khi cần. Cập nhật tự hủy chuông tương ứng.

## 6. Luồng D — Kiểm tra tuần mới

1. Tối Chủ nhật, chạm thông báo kiểm tra lịch tuần sau.
2. Xem tổng quan tuần, kiểm tra tuần chẵn/lẻ và các buổi học.
3. Xem ngày nghỉ đã áp dụng. Sửa lịch nếu cần, thay đổi tự cập nhật báo thức.
4. Nếu bỏ qua thông báo, lịch lặp đã lưu tiếp tục hoạt động.

## 7. Nguyên tắc giao diện

- Material 3, màu xanh dương làm điểm nhấn, hỗ trợ sáng và tối.
- Giờ thức dậy hiển thị nổi bật, kèm cách tính để người dùng kiểm tra.
- Dùng nhãn văn bản cùng biểu tượng. Hỗ trợ cỡ chữ hệ thống và mô tả trợ năng cho nút chỉ có biểu tượng.
- Hiển thị trạng thái trống, lỗi OCR, quyền bị từ chối và thao tác thử lại.
- Xác nhận trước khi áp dụng thay đổi hàng loạt cho lịch và báo thức.

## 8. Quyết định còn cần dữ liệu thực tế

Mẫu ảnh thời khóa biểu và bảng giờ tiết của trường cần được cung cấp trước khi viết bộ phân tích OCR cho mẫu đó. Giao diện và luồng trên có thể triển khai với dữ liệu nhập tay trong lúc chờ ảnh mẫu.
