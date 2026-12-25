# VutaRide 6.1.0 Ultimate — gói nâng cấp tổng thể

## Nguyên tắc triển khai
- Kế thừa trực tiếp source VutaRide 6.0.0 Professional.
- Không xóa module, không drop/rebuild các bảng `rides`, `track_points`, `sync_outbox` và không thay thế kho hồ sơ nhiên liệu hiện hữu.
- Nâng SQLite bằng migration cộng thêm từ v6 lên v7; các bảng mới được tạo bằng `CREATE TABLE IF NOT EXISTS` và index tương ứng.
- Tính năng phụ thuộc dịch vụ, tài khoản, dữ liệu bên thứ ba hoặc cảm biến chỉ hoạt động khi có nguồn thực; ứng dụng không tạo dữ liệu giả.

## A. GPS, Tracking, Vehicle Engine
- Giữ lại lọc GPS, loại bỏ fix sai tọa độ/độ chính xác/tốc độ/thời gian, lọc nhảy GPS, phục hồi hành trình dở dang và lưu track point bền vững.
- Duy trì đổi phương tiện giữa chuyến; loại phương tiện được ghi theo từng track point.
- SQLite v7 thêm dữ liệu bảo dưỡng, sự kiện, hồ sơ xe và nhật ký đồng bộ theo kiểu additive migration.

## B. Smart Safety & Road Intelligence
- Giữ nguyên luồng SOS, chia sẻ vị trí, TrafficAlertEngine và cảnh báo bản đồ OSM.
- Thêm lịch sử cooldown cảnh báo bền vững để hạn chế phát lặp khi ứng dụng/tiến trình khởi động lại.
- Có hàm đánh giá mức độ nguy cơ theo khoảng cách, độ mới và độ tin cậy. Dữ liệu cộng đồng không được coi là xác minh nếu thiếu phê duyệt kiểm duyệt phía máy chủ.

## C. Trip Intelligence & Cost
- Màn hình phân tích hiển thị chi phí/km dựa trên các khoản chi người dùng đã ghi nhận.
- Lần đổ nhiên liệu và lịch sử bảo dưỡng mới được ghi gương vào bảng chi phí/bảo dưỡng SQLite để hỗ trợ sao lưu/đồng bộ.
- Không tự đoán giá nhiên liệu, giá điện hoặc chi phí sửa chữa.

## D. Sport Performance 3.0
- Thêm phân tích GPS: quãng đường, thời gian vận động/nghỉ, tốc độ di chuyển trung bình, pace, độ cao tăng và các lap 1 km/lap lẻ.
- Thêm phân vùng nhịp tim theo tuổi và lọc dữ liệu nhịp tim/cadence/power hợp lệ khi nguồn cảm biến cung cấp.
- Giao diện chuyến đi có bảng Sport Performance 3.0; dữ liệu cảm biến lịch sử không có trong schema track point cũ nên không được suy diễn lại.
- Khôi phục các chức năng lịch sử/thành tích từ nền 5.6.x hiện có; không xóa dashboard, pause/resume, nghỉ, GPS hoặc bản đồ.

## E. Vuta AI & Cloud 2.0
- Mở rộng định tuyến lệnh tiếng Việt: mở gara, phân tích, xe điện, cộng đồng; các lệnh điều hướng cũ giữ nguyên.
- Thêm retry backoff có giới hạn, chính sách xử lý xung đột có tính quyết định và bảng lưu xung đột để không âm thầm ghi đè dữ liệu.
- Giữ Google Drive backup/restore và outbox đồng bộ hiện có.
- AI hội thoại sinh nội dung, đồng bộ đa thiết bị thực sự và xác thực người dùng cần backend/model provider/OAuth cấu hình; source không giả lập dịch vụ này.

## F. Vuta Community & EV
- Giữ báo cáo đường local-first, TTL và xác nhận; báo cáo chỉ ở trạng thái pending cho đến khi máy chủ kiểm duyệt.
- Thêm bộ tính phiên sạc: điện năng, chi phí, thời gian lý thuyết và quãng đường tăng thêm; màn hình quản lý xe điện có thể lưu phiên sạc ước tính.
- Thêm cache directory trạm sạc có nguồn, URL nguồn và hạn sử dụng; API dữ liệu trạm sạc trực tiếp, vị trí trạm thời gian thực và BMS/CAN/OBD vẫn cần nhà cung cấp/thiết bị tương thích.

## SQLite v7 — bảng mới
- `vehicle_maintenance`
- `sport_personal_records`
- `charger_directory`
- `safety_alert_history`
- `cloud_sync_conflicts`

Các bảng v6 vẫn được giữ: `vehicle_profiles`, `ride_events`, `trip_expenses`, `sport_metrics`, `ev_charge_sessions`, `road_reports`, `cloud_sync_state`.

## Kiểm tra đã thực hiện trong môi trường đóng gói
- Biên dịch Kotlin độc lập cho `UltimateIntelligenceEngine.kt`, `VutaIntelligenceEngine.kt` và `VoiceCommandRouter.kt`: PASS.
- Biên dịch và chạy 8 bài kiểm thử logic độc lập (Sport/lap, vùng nhịp tim, đánh giá cảnh báo, lịch bảo dưỡng, chi phí sở hữu, sạc EV, kiểm duyệt cộng đồng, retry sync và lệnh tiếng Việt): PASS.
- Mô phỏng migration SQLite v6 → v7: PASS; dữ liệu mẫu `rides` và `track_points` vẫn nguyên vẹn.
- Kiểm tra ZIP integrity và đối chiếu danh sách file gốc 6.0.0: thực hiện sau khi đóng gói.
- Chưa chạy được Android Gradle build/JUnit trên toàn ứng dụng hoặc kiểm thử thiết bị vì môi trường hiện không có Gradle, Gradle Wrapper hay Android SDK. Không tuyên bố APK đã build thành công.

## Giới hạn trước phát hành production
- Cần mở bằng Android Studio/CI có JDK 17 + Android SDK 35, chạy `assembleDebug`, `testDebugUnitTest`, lint và kiểm tra migration trên bản sao dữ liệu v6 thật.
- Cần test GPS nền/process death trên Android 8–15, quyền vị trí/Bluetooth, cảm biến BLE, khôi phục Drive và thiết bị EV thực tế.
- Tính năng charger live, BMS/CAN, moderation cộng đồng, AI hội thoại và cloud multi-device không thể hoàn tất nếu chưa có endpoint, thông tin xác thực, chính sách dữ liệu và phần cứng tương ứng.
