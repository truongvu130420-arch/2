# VutaRide 5.9.0 – Unified Ride Experience

## Nâng cấp
- Tab Hành trình: thêm bộ lọc khoảng thời gian (tất cả, 7 ngày, 30 ngày, 12 tháng) và thẻ tổng hợp số chuyến, quãng đường, thời gian di chuyển.
- Phân loại phương tiện: bổ sung cột `vehicle_type` trong SQLite. Loại xe được chụp tại thời điểm tạo chuyến; đổi tên chuyến không làm đổi phân loại. Migration từ database v3 giữ nguyên dữ liệu cũ và backfill loại xe theo tên chuyến hiện có.
- Tab Xe đạp: mở rộng hồ sơ với hãng, model, loại xe, vật liệu khung, kích thước bánh, truyền động, phanh, ngày mua và giá mua.
- Bike Garage: thêm nhật ký bảo dưỡng/sửa chữa, ODO tại thời điểm ghi, chi phí từng lần và tổng chi phí sở hữu đã ghi (giá mua + nhật ký bảo dưỡng/sửa chữa).
- Quick Control: menu dùng chung trên thanh tiêu đề cho lối tắt Tài khoản/Đăng xuất và Đóng ứng dụng có xác nhận. Nếu GPS đang ghi, hộp thoại thông báo dịch vụ ghi hành trình có thể tiếp tục chạy nền; không tự ý kết thúc chuyến.
- Version: `versionCode 95`, `versionName 5.9.0-unified-ride-experience`.

## Bảo toàn dữ liệu
- SQLite migration v3 → v4 chỉ thêm cột `vehicle_type`, không xóa bảng hoặc bản ghi hiện có.
- Các trường Bike Garage mới dùng SharedPreferences hiện hữu `bike_garage`; các key cũ (`name`, `type`, `circumference`, `odometer_km`, `service_interval_km`, `last_service_km`) tiếp tục được đọc.
- Nhật ký bảo dưỡng được lưu trong key `maintenance_log` dưới dạng JSON.

## Giới hạn cần biết
- ODO xe đạp chưa tự cộng từ GPS; người dùng vẫn cập nhật ODO trong Bike Garage để tránh cộng trùng và tránh tự gán chuyến cho sai xe.
- Lối tắt Tài khoản/Đăng xuất mở tab Tài khoản; thao tác đăng xuất Google hiện có vẫn thực hiện tại màn hình Tài khoản.
- Bộ lọc loại phương tiện cho dữ liệu cũ được backfill từ tên chuyến ở lần migration đầu; các chuyến mới lưu loại xe riêng ngay khi tạo.
- Chưa xác nhận build APK trong môi trường này vì source không kèm Gradle Wrapper và không có Gradle/Android SDK cài sẵn.
