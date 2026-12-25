# VutaRide 5.7.0 – Smart Vehicle Intelligence (giai đoạn nền tảng)

## Bảo toàn chức năng hiện có
- Không thay đổi MainActivity, bản đồ, GPS, theo dõi hành trình, âm thanh, trình duyệt, SOS hoặc các module an toàn.
- Chỉ thay thế màn hình quản lý nhiên liệu và nâng versionName/versionCode.

## Đã triển khai trong gói này
- Quản lý nhiều hồ sơ phương tiện độc lập theo biển số; chặn biển số trùng.
- Thông tin hãng, dòng xe, năm sản xuất, loại xe, nhiên liệu, dung tích bình, tiêu hao tiêu chuẩn, odometer và ghi chú.
- Tự di trú dữ liệu nhiên liệu v1 hiện có sang kho hồ sơ v2 khi mở lần đầu; dữ liệu cũ không bị xóa.
- Phân tích km/L, L/100 km, nhiên liệu/tầm hoạt động/chi phí còn lại dạng ước tính; chỉ tính tiêu hao từ hai lần đổ đầy có odometer tăng hợp lệ.
- Cảnh báo thống kê khi mức tiêu hao cao hơn chuẩn và cảnh báo tầm hoạt động thấp; không kết luận xe hỏng.
- Cảnh báo nhập odometer thấp hơn bản ghi trước.
- Xóa lịch sử theo hồ sơ, xóa hồ sơ, reset toàn bộ có xác nhận.
- Xuất lịch sử nhiên liệu CSV; sao lưu và khôi phục hồ sơ JSON.

## Chưa triển khai trong giai đoạn nền tảng
- Biểu đồ theo ngày/tuần/tháng, dự báo chi phí tháng tiếp theo và mô hình dự báo tự học.
- Nhật ký bảo dưỡng/sửa chữa, chi phí sở hữu, chi phí cầu đường/gửi xe.
- Liên kết chi phí nhiên liệu tự động vào từng hành trình và báo cáo đội xe.
- Theo dõi năng lượng xe điện bằng kWh/SOC; hiện mới lưu loại năng lượng, chưa có thuật toán điện chuyên biệt.
- Sửa bản ghi nhiên liệu, xuất PDF/Excel, lọc nâng cao và báo cáo hành trình.

## Kiểm thử và build
- Source archive gốc không kèm Gradle Wrapper và môi trường hiện tại không có Gradle executable/Android SDK build tool.
- Vì vậy chưa thể xác nhận Android build hoặc chạy thiết bị trong phiên làm việc này. Cần mở bằng Android Studio, đồng bộ Gradle và chạy unit tests/device tests trước khi phát hành APK.
