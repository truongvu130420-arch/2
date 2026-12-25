# VutaRide 5.13.1 – Đồng bộ phương tiện và cảnh báo tốc độ

## Nguyên nhân đã tìm thấy trong source 5.13.0
- Tab Hành trình giữ `selectedActivity` cục bộ, chỉ đổi giao diện; không ghi `vehicle_mode` dùng chung.
- Dashboard có state phương tiện riêng và chỉ đọc Preferences khi khởi tạo, nên không phản ứng theo lựa chọn ở Hành trình.
- Màn hình Giám sát tốc độ cũng giữ hồ sơ cảnh báo cục bộ sau lần khởi tạo.
- Dịch vụ GPS đọc phương tiện từ `ride_vehicle_settings`, vì vậy khi Hành trình không cập nhật khóa này, cảnh báo tiếp tục theo hồ sơ trước (thường là xe máy).
- Giới hạn tự nhận diện OSM là tùy chọn legacy của giám sát xe máy nhưng đang có thể ghi đè ngưỡng các hồ sơ xe khác.

## Thay đổi trong 5.13.1
- Tạo một state phương tiện duy nhất ở cấp màn hình chính; Hành trình, Giám sát tốc độ, Dashboard và bộ lập tuyến dùng chung state này.
- Mỗi lần đổi phương tiện đều cập nhật `ride_vehicle_settings`. Khi đang ghi, dịch vụ tracking nhận lệnh đổi hồ sơ ngay, không dừng GPS hoặc reset quãng đường/thời gian.
- Dịch vụ đọc lại phương tiện hiện hành, reset trạng thái re-arm cảnh báo khi chuyển hồ sơ và dùng đúng ngưỡng riêng cho xe đạp, xe máy, ô tô con, xe lớn.
- Giới hạn OSM legacy chỉ còn ghi đè hồ sơ xe máy. Ô tô, xe đạp và xe lớn sử dụng ngưỡng riêng đã cấu hình.
- Nâng SQLite schema lên v5: mỗi điểm GPS lưu `vehicle_type`. Khi đổi xe giữa chuyến, bản ghi chuyến được đánh dấu `Nhiều phương tiện`; điểm cũ giữ loại cũ, điểm tiếp theo lưu loại mới.
- Dashboard không còn state phương tiện độc lập; thay đổi ở Hành trình lập tức được phản ánh ở Dashboard và ngược lại.

## Hành vi sau sửa
- Chọn xe máy: dùng ngưỡng xe máy.
- Chọn ô tô con: dùng ngưỡng ô tô con.
- Chọn xe đạp: dùng ngưỡng xe đạp.
- Chọn xe lớn/xe tải: dùng ngưỡng xe lớn.
- Đổi loại xe khi đang ghi: tiếp tục cùng một chuyến, không mất GPS; chỉ các điểm GPS phát sinh sau thao tác đổi mới mang loại xe mới.

## Kiểm tra
- Đã rà soát các điểm nối state giữa các tab, lệnh cập nhật dịch vụ, logic ngưỡng cảnh báo và các truy vấn track point.
- Đã mô phỏng migration SQLite v4 → v5 và kiểm tra ghi nối tiếp hai loại phương tiện trong cùng chuyến.
- Đã chạy Kotlin parser check sơ bộ, không thấy lỗi cú pháp. Chưa thể xác nhận `compileDebugKotlin`/APK trong môi trường hiện tại vì không có Gradle và Android SDK.
