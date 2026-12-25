# VutaRide 5.6.0 – Fuel screen scroll fix

- Sửa tab Quản lý nhiên liệu để cuộn dọc toàn bộ nội dung trang.
- Chuyển danh sách lịch sử từ LazyColumn lồng bên trong Column sang danh sách Column thường, dùng chung vùng cuộn của trang.
- Người dùng có thể kéo từ phần thiết lập phương tiện, chỉ số, nút ghi nhận đến lịch sử đổ nhiên liệu.
- Không thay đổi mô hình lưu trữ, phép tính tiêu hao, dữ liệu lịch sử hoặc luồng GPS/SOS.

Validation: kiểm tra cấu trúc mã nguồn và thay đổi Compose. Chưa chạy Gradle build vì môi trường hiện tại không có Gradle executable/wrapper.
