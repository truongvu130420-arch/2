# VutaRide 5.8.0 – Vehicle Care & Cost Intelligence

## Nâng cấp
- Nhật ký bảo dưỡng, sửa chữa và thay thế phụ tùng theo từng hồ sơ xe.
- Ghi chi phí, số km tại thời điểm thực hiện và mốc nhắc lại theo km / số ngày.
- Tổng chi phí sở hữu đã ghi nhận = chi phí nhiên liệu + chi phí bảo dưỡng/sửa chữa. Đây là tổng chi phí trong dữ liệu ứng dụng, chưa tự bao gồm giá mua xe, bảo hiểm, thuế, phí gửi xe hoặc cầu đường.
- Biểu đồ cột chi phí nhiên liệu 6 tháng gần nhất.
- Dự báo tháng kế tiếp bằng trung bình các tháng có phát sinh chi phí trong cửa sổ 6 tháng; đây là ước tính đơn giản, không phải mô hình tự học.
- Cảnh báo trong màn hình khi mốc bảo dưỡng gần đến (trong 500 km hoặc trong 30 ngày) theo lịch hẹn được nhập ở bản ghi bảo dưỡng mới nhất.
- Bổ sung dữ liệu bảo dưỡng vào cấu trúc JSON backup/restore; dữ liệu hồ sơ v2 cũ vẫn đọc được do trường mới có mặc định rỗng.

## Giới hạn / lưu ý
- Cảnh báo hiện hiển thị khi mở màn hình quản lý phương tiện; chưa lên lịch thông báo hệ thống chạy nền.
- Mốc km dựa trên odometer hiện tại của hồ sơ. Người dùng cần cập nhật odometer chính xác.
- Dự báo cần dữ liệu chi phí nhiên liệu thực tế và có thể dao động mạnh nếu các tháng không đại diện.
- Biểu đồ là 6 tháng gần nhất; không có dữ liệu được hiển thị như 0.

## Phiên bản
- versionCode: 94
- versionName: 5.8.0-vehicle-care-cost-intelligence

## Kiểm thử / build
Gói nguồn không kèm Gradle Wrapper; môi trường làm việc không có Android SDK/Gradle build tool được xác nhận. Chưa thể xác nhận build APK hoặc chạy thiết bị. Cần mở bằng Android Studio, Sync Gradle và chạy unit/device tests trước khi phát hành.
