# VutaRide 5.13.0 – Road Intelligence Complete

## Tích hợp
- Kế thừa cảnh báo vượt tốc GPS có dùng giới hạn OSM còn hạn và fallback thủ công.
- Mở rộng truy vấn OSM cho camera tốc độ được gắn thẻ, biển báo, đèn tín hiệu, giao lộ/điểm nhường đường, đường một chiều, vòng xuyến và điểm nguy hiểm/đường sắt.
- Cảnh báo bản đồ chạy trong RideTrackingService khi đang ghi hành trình; giới hạn tần suất truy vấn và khoảng cách cảnh báo.
- Bổ sung màn hình CameraX xem trực tiếp và ML Kit Text Recognition OCR trên thiết bị. OCR chỉ đọc văn bản, không tự kết luận loại biển báo hoặc trạng thái đèn.
- Bổ sung báo cáo cộng đồng lưu cục bộ, gắn tọa độ GPS gần nhất của hành trình; lưu tối đa 500 báo cáo mới nhất.
- Bổ sung kiểm thử đơn vị cho parser dữ liệu bản đồ và bán kính truy vấn.

## Giới hạn cần minh bạch
- Chưa có mô hình AI chuyên biệt được huấn luyện để phân loại biển báo giao thông Việt Nam hoặc đèn đỏ/vàng/xanh. OCR không thay thế mô hình đó.
- Chưa có backend, xác thực, kiểm duyệt hoặc đồng bộ báo cáo cộng đồng giữa nhiều thiết bị. Báo cáo hiện chỉ lưu trên thiết bị.
- OSM là dữ liệu cộng đồng, có thể thiếu/cũ/sai. Camera trên bản đồ không đồng nghĩa chắc chắn là camera phạt nguội. Đường một chiều được cảnh báo theo dữ liệu đường, chưa suy luận chắc chắn người lái đang đi ngược chiều.
- Cần cấp quyền CAMERA khi mở chức năng. Camera không tự chạy nền; chỉ hoạt động khi người dùng mở màn hình.
- Chưa xác nhận APK build trong môi trường này do không có Gradle/Gradle Wrapper.
