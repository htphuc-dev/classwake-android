# Prompt đã gửi Google AI Studio

Các yêu cầu dưới đây được gửi trong quá trình triển khai.

## Báo thức

Hãy triển khai giai đoạn tiếp theo cho chính ứng dụng ClassWake Android Kotlin/Jetpack Compose hiện tại. Tất cả giao diện và thông báo dùng tiếng Việt. Giữ Room, các màn hình và dữ liệu thời khóa biểu đã có. Giai đoạn này tập trung báo thức thật, chưa làm OCR hoặc nhắc lịch.

1. Tạo bộ tính và đồng bộ báo thức theo quy tắc: mỗi nhóm buổi cùng ngày, cùng cơ sở, cách nhau tối đa 60 phút có một chuông. Giờ thức = giờ bắt đầu trừ thời gian chuẩn bị, đi đường và dự phòng, xử lý qua ngày trước. Cho chỉnh thời gian riêng của buổi sau và giờ chuông từng lần. Giữ giờ sửa tay khi dữ liệu liên quan không đổi. Khi lịch, cơ sở hoặc thời gian cá nhân liên quan đổi, bỏ giờ sửa tay bị ảnh hưởng, tính lại và báo cho người dùng. Nếu giờ đã qua thì cảnh báo và bỏ qua.
2. Mặc định chưa bật tự động. Sau khi lưu lịch cho xem giờ dự kiến và xin người dùng đồng ý bật. Lưu lịch dù thiếu quyền. Hiển thị rõ trạng thái tắt, thiếu quyền hoặc đã đặt. Dùng AlarmManager và quyền báo thức chính xác phù hợp phiên bản Android; kiểm tra lại khi mở app. Chỉ đặt các buổi tương lai hợp lệ. Dùng ID ổn định, tránh trùng, hủy chuông cũ khi lịch thay đổi.
3. Tắt một buổi mặc định chỉ ngày đó, có lựa chọn mọi tuần trong học kỳ. Ngày nghỉ do người dùng nhập tự hủy chuông tương ứng, học bù đã xác nhận vẫn được ưu tiên. Tắt tự động toàn app hủy tất cả. Lưu trạng thái và tùy chọn vào Room, hỗ trợ khôi phục sau khởi động máy và đổi múi giờ. Báo lại của lịch cũ cũng phải hủy khi lịch đổi.
4. Khi reo, có giao diện dừng chuông và âm thanh/rung phù hợp Android. Nếu bật thử thách thì giải toán đúng mới dừng, nếu tắt thì nút Tắt chuông bình thường. Luôn có dừng khẩn cấp giữ 5 giây và đường dừng an toàn khi thao tác giữ lỗi. Báo lại 5 phút tối đa 3 lần, lần cuối vẫn tắt được. Tự dừng sau 3 phút không tương tác và gửi thông báo bỏ lỡ nếu có quyền. Dừng âm thanh/rung ở mọi đường kết thúc. Không chặn thao tác hệ thống.
5. Viết kiểm thử cho tính giờ, qua ngày, ưu tiên nghỉ/học bù, tắt theo ngày/tuần, thay đổi lịch, giờ quá khứ, báo lại và giới hạn. Chạy build và test nếu môi trường hỗ trợ, sửa lỗi phát hiện được. Ghi rõ kết quả thực tế và giới hạn. Giữ tương thích cấu hình Gradle và package com.classwake.app. Hãy thực hiện thay đổi mã nguồn ngay trong dự án này và báo cáo các file đã đổi khi xong.

## Nhập ảnh

Hãy triển khai nhập thời khóa biểu từ ảnh cho ứng dụng Android ClassWake hiện tại. Dùng tiếng Việt cho giao diện, thông báo và phần báo cáo. Giữ nguyên lịch Room, báo thức và các màn hình đã có.

1. Cho chọn ảnh qua trình chọn ảnh Android, xem trước và chạy OCR trên thiết bị bằng ML Kit Text Recognition. Không gửi ảnh lên máy chủ, không tự lưu ảnh. Xử lý ảnh xoay, lỗi đọc, hủy chọn và không có chữ.
2. Tách phần đọc chữ và tọa độ khỏi phần phân tích lịch. Chưa có ảnh thật của trường, vì vậy tạo bộ phân tích lưới có cấu hình rõ ràng về cột thứ, hàng tiết, bảng giờ tiết và cách đọc tuần chẵn/lẻ. Dùng dữ liệu kiểm thử minh họa, ghi rõ chưa xác nhận với mẫu trường. Cho nhập/chỉnh cấu hình cần thiết và có đường nhập tay nếu không nhận dạng được.
3. Hiển thị bản nháp môn, thứ, giờ hoặc tiết, phòng, cơ sở và quy tắc tuần. Đánh dấu trường thiếu hoặc không chắc chắn. Cho sửa, thêm, xóa trước khi xác nhận. Kiểm tra giờ, cơ sở và trùng lịch. Không lưu lịch hoặc đặt chuông từ OCR chưa được xác nhận. Khi xác nhận, lưu qua repository hiện có và đồng bộ báo thức theo quy tắc hiện hành.
4. Thêm kiểm thử cho ánh xạ tọa độ, bảng tiết, tuần chẵn/lẻ, dữ liệu thiếu, ảnh không phù hợp và bước xác nhận. Chạy build/test nếu môi trường cho phép, sửa lỗi và báo kết quả thật. Giữ package com.classwake.app và cấu hình Gradle tương thích. Thực hiện trực tiếp trong dự án này.

## Nhắc lịch

Hãy triển khai nhắc lịch cho ClassWake Android hiện tại, toàn bộ giao diện và thông báo bằng tiếng Việt. Giữ nguyên chức năng lịch, báo thức, nhập ảnh và dữ liệu Room. Không thay đổi các file báo thức nếu không thật sự cần.

1. Nhắc tối mặc định 21:00, người dùng đổi giờ hoặc tắt. Chỉ gửi khi ngày mai có buổi học. Thông báo gồm môn, phòng, giờ học, giờ thức dậy dự kiến và đồ cần mang. Cho chỉnh danh sách đồ theo môn, lưu cục bộ.
2. Nhắc kiểm tra tuần mới mặc định 20:00 Chủ nhật, có thể đổi giờ hoặc tắt. Chạm mở tổng quan tuần sau để sửa lịch, ngày nghỉ và học bù. Nhắc tối chạm mở lịch ngày mai. Nếu hai nhắc trùng thời điểm và đều hợp lệ, gộp một thông báo mở tuần sau và có đường dẫn đến ngày mai.
3. Dùng cơ chế Android phù hợp cho nhắc không cần chính xác tuyệt đối, giải thích có thể trễ do tiết kiệm pin. Xin quyền thông báo khi cần, hiển thị trạng thái nếu bị từ chối. Tạo kênh thông báo, tránh gửi trùng, hủy/cập nhật lịch khi đổi cấu hình, khi tắt nhắc hoặc khi lịch thay đổi. Khôi phục sau khởi động và đổi múi giờ khi hệ thống cho phép.
4. Bổ sung kiểm thử quy tắc ngày mai, Chủ nhật, trùng giờ, không có lịch, tắt nhắc, quyền bị từ chối và điều hướng. Chạy build/test và sửa lỗi. Ghi kết quả thực tế, giới hạn và các file thay đổi. Thực hiện trực tiếp trong dự án hiện tại, giữ package com.classwake.app.


## Rà soát và sửa lỗi

Hãy rà soát chức năng toàn bộ ClassWake theo yêu cầu đã triển khai, đặc biệt luồng lưu lịch, nghỉ và học bù, báo thức, nhập ảnh và nhắc tối/Chủ nhật. Chạy các kiểm thử hiện có nếu môi trường cho phép. Chỉ báo cáo bằng tiếng Việt các lỗi chức năng, kết quả kiểm thử thực tế và giới hạn còn lại, chưa sửa hay thay đổi tệp ở bước này. Nêu rõ cách tái hiện từng lỗi phát hiện được.

Hãy sửa hai lỗi chức năng vừa báo cáo trong chính dự án. Một, khi lưu danh sách đồ cần mang rỗng thì xóa bản ghi danh sách tương ứng để bộ đếm chính xác. Hai, khi xử lý nhắc MERGED phải kiểm tra lại giờ nhắc tối và Chủ nhật vẫn trùng nhau, xử lý an toàn nếu cấu hình vừa thay đổi. Thêm kiểm thử hồi quy cho hai lỗi, chạy kiểm thử nếu có thể. Giữ nguyên các tính năng khác, đặc biệt OCR và báo thức. Báo cáo bằng tiếng Việt những gì đã sửa và kết quả thực tế.