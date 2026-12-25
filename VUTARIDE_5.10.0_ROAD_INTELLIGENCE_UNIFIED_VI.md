# VutaRide 5.10.0 – Road Intelligence Unified (Release Candidate)

## Tích hợp trong source
- Giữ nền tảng cảnh báo tốc độ GPS của 5.9.1.
- Mở rộng truy vấn OpenStreetMap/Overpass cho camera được gắn thẻ, biển báo, đèn tín hiệu, điểm dừng/give-way/giao cắt, vòng xuyến, đường một chiều và hazard.
- Cảnh báo theo GPS trong RideTrackingService, có khoảng cách cảnh báo, chống lặp và công tắc bật/tắt từng nhóm.
- Bổ sung các công tắc Đèn tín hiệu, Giao lộ/vòng xuyến và Đường một chiều trong phần cài đặt cảnh báo.
- Bổ sung CommunityRoadReportStore lưu báo cáo đường nguy hiểm/camera tại máy theo hướng local-first.

## Giới hạn phải nói rõ
- Dữ liệu camera chỉ là vị trí được gắn thẻ trên OSM; không xác minh mọi camera là camera phạt nguội.
- Trạng thái đèn đỏ/vàng/xanh không thể suy ra từ vị trí đèn trên bản đồ. Bản này chỉ cảnh báo vị trí đèn; nhận diện trạng thái cần mô hình thị giác đã huấn luyện và camera hướng đường.
- OSM có thể thiếu hoặc sai dữ liệu; one-way cảnh báo vị trí đường một chiều, chưa xác minh được hướng đi ngược chiều theo hình học tuyến và bearing.
- Báo cáo cộng đồng hiện lưu cục bộ; chưa có backend, tài khoản kiểm duyệt hay đồng bộ đa thiết bị.
- Chưa tích hợp mô hình AI nhận diện biển báo/đèn tín hiệu. Cần bộ dữ liệu huấn luyện/đánh giá và model TFLite/ONNX có giấy phép phù hợp.
- Không có dữ liệu nguồn chính thức/được cấp phép về camera phạt nguội Việt Nam đi kèm source.

## Kiểm thử
- Source-level validation cần được thực hiện; chưa khẳng định build APK thành công nếu chưa chạy Gradle trên môi trường Android SDK tương thích.
