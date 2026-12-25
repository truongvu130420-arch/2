# VutaRide 5.9.1 – Smart Speed Limit & GPS Alert Fix

## Sửa lỗi
- Đồng bộ bộ máy cảnh báo âm thanh với giới hạn tốc độ GPS tự nhận diện đang được hiển thị trên màn hình hành trình.
- Chỉ áp dụng giới hạn OpenStreetMap khi bật `Tự nhận diện theo đường`, giới hạn nằm trong khoảng hợp lệ 10–160 km/h và dữ liệu còn mới (tối đa 10 phút).
- Khi không có dữ liệu hợp lệ hoặc dữ liệu quá cũ, cảnh báo tự động quay về ngưỡng thủ công theo hồ sơ phương tiện.
- Khi mất kết nối, giữ giới hạn thành công gần nhất trong thời hạn tối đa 10 phút; hết hạn sẽ tự fallback về thủ công.
- Cập nhật trạng thái UI để thể hiện khi đang dùng thủ công hoặc dữ liệu đường đã cũ.
- Giữ nguyên dung sai cảnh báo và cơ chế chống lặp/hysteresis hiện có.

## Lưu ý vận hành
- Nguồn giới hạn đường là thẻ `maxspeed` của OpenStreetMap qua Overpass, không phải nhận diện biển báo bằng camera.
- Dữ liệu bản đồ có thể thiếu hoặc không chính xác; luôn tuân thủ biển báo và quy định thực tế.
- Việc biên dịch Android chưa được xác nhận trong môi trường đóng gói này do không có Gradle executable/wrapper.
