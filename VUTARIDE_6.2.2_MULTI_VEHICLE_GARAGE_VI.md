# VutaRide 6.2.2 – Multi-vehicle Garage

- Thay Gara một xe bằng danh sách nhiều hồ sơ; thêm, chọn và xóa từng hồ sơ.
- Mỗi xe lưu độc lập thông tin chung, thông số theo loại phương tiện, ODO, chu kỳ/lần bảo dưỡng, nhật ký sửa chữa và chi phí sở hữu.
- Biểu mẫu thông số thay đổi theo xe đạp, xe đạp điện, xe máy/mô tô, ô tô, ô tô điện và xe tải/xe buýt/xe van/bán tải.
- EV có dung lượng pin, SOH, số lần sạc và công suất sạc; xe tải/xe buýt có tải trọng, số chỗ, đăng kiểm và bảo hiểm.
- Tự động chuyển dữ liệu Gara cũ (`bike_garage`) thành hồ sơ đầu tiên khi chưa có dữ liệu `vehicle_profiles_v2`; giữ nhật ký và ODO cũ.
- Dữ liệu Gara vẫn lưu cục bộ trên thiết bị. ODO chưa tự cộng từ GPS.

## Kiểm thử

Chưa xác nhận Gradle build trong môi trường đóng gói này; cần mở dự án bằng Android Studio và chạy assembleDebug/test.
