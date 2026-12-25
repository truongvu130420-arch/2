# VutaRide 6.0.0 Professional – Integrated Intelligence

## Mục tiêu phát hành
Nâng cấp theo một đợt tích hợp, giữ nguyên toàn bộ module của 5.16.0 và mở rộng nền tảng dữ liệu cho sáu nhóm A–F. Đây là bản nền tảng Professional; các tích hợp cần dịch vụ ngoài, tài khoản, dữ liệu nhà cung cấp hoặc phần cứng được đánh dấu rõ, không giả lập là đã hoạt động.

## A. GPS, Tracking & Vehicle Engine
- Chuẩn hóa loại phương tiện bằng `VutaIntelligenceEngine.normalizeVehicleType`.
- Tất cả GPS fix đi qua chính sách kiểm tra tọa độ, độ chính xác, tốc độ và thứ tự timestamp trước khi cập nhật trạng thái GPS sống.
- Giữ bộ lọc nhảy GPS hiện hữu; điểm bị loại không thay đổi anchor.
- Giữ RideTrackingService, cơ chế phục hồi chuyến chưa kết thúc, ghi điểm GPS bền vững, GPX và trạng thái đổi phương tiện.
- SQLite v6 bổ sung hồ sơ phương tiện và sự kiện hành trình theo kiểu additive migration.

## B. Smart Safety & Road Intelligence
- Giữ các luồng SOS, SafetyEventPolicy, TrafficAlertEngine và báo cáo đường local-first hiện có.
- Bổ sung chính sách cooldown cảnh báo và kiểm tra hạn sử dụng/bounds cho báo cáo đường.
- Dữ liệu báo cáo cộng đồng cần máy chủ xác minh/moderation trước khi được coi là cảnh báo đã xác thực; không nâng báo cáo local thành dữ liệu đáng tin mặc định.

## C. Trip Intelligence & Cost
- Bổ sung công thức xác định chi phí nhiên liệu/tiêu hao và thống kê hành trình thuần.
- SQLite v6 bổ sung bảng chi phí, sự kiện chuyến đi và checkpoint đồng bộ.
- Không tự suy ra giá nhiên liệu; giá và định mức phải do người dùng nhập hoặc nguồn dữ liệu có xuất xứ.

## D. Sport Performance 3.0
- Bổ sung hàm thống kê quãng đường, thời gian vận động, tốc độ trung bình và pace.
- SQLite v6 có bảng `sport_metrics` để lưu số đo từ GPS/cảm biến.
- Nhịp tim/cadence chỉ có khi cảm biến tương thích thực sự cung cấp dữ liệu; không tạo dữ liệu giả.

## E. Vuta AI & Cloud 2.0
- Bổ sung bộ phân loại ý định tiếng Việt chạy offline cho các lệnh điều hướng và truy vấn trạng thái cơ bản.
- Giữ VoiceCommandRouter cũ để tránh phá vỡ các handler hiện hữu.
- SQLite v6 có `cloud_sync_state`; giữ DriveBackupManager và cơ chế backup cũ.
- AI hội thoại sinh nội dung và Cloud multi-device sync đầy đủ cần backend/model provider, OAuth consent và chính sách bảo mật; chưa tuyên bố đã hoàn tất nếu chưa cấu hình dịch vụ.

## F. Community & EV
- SQLite v6 bổ sung bảng road reports có trạng thái, xác nhận và thời hạn.
- Bổ sung ước tính tầm hoạt động EV khi có dung lượng pin, SOC và mức tiêu thụ hợp lệ.
- SQLite v6 bổ sung phiên sạc EV.
- Bản đồ trạm sạc trực tiếp, dữ liệu xe từ CAN/OBD/BMS và đồng bộ cộng đồng cần nhà cung cấp dữ liệu/phần cứng/backend tương thích.

## SQLite migration v5 → v6
Migration chỉ tạo bảng/index mới bằng `CREATE TABLE IF NOT EXISTS` và `CREATE INDEX IF NOT EXISTS`; không drop, rename hoặc rebuild bảng `rides`, `track_points`, `sync_outbox`. Dữ liệu lịch sử hiện có được giữ nguyên. Android SQLiteOpenHelper thực hiện `onUpgrade` trong transaction theo cơ chế nền tảng.

Bảng mới:
- `vehicle_profiles`
- `ride_events`
- `trip_expenses`
- `sport_metrics`
- `ev_charge_sessions`
- `road_reports`
- `cloud_sync_state`

## Kiểm thử được bổ sung
`VutaIntelligenceEngineTest` bao phủ:
- Chuẩn hóa loại xe và giới hạn tốc độ.
- GPS coordinate/accuracy/speed/timestamp validation.
- Tính khoảng cách, chi phí, pace và tốc độ trung bình.
- Ước tính EV range với đầu vào hợp lệ.
- Ý định trợ lý tiếng Việt offline.
- Cooldown cảnh báo và hết hạn báo cáo đường.

## Kết quả kiểm tra trong môi trường đóng gói
- Đã biên dịch riêng `VutaIntelligenceEngine.kt` bằng Kotlin compiler có sẵn.
- Đã chạy smoke checks cho chuẩn hóa xe, GPS timestamp validation, tính chi phí, ước tính EV range và ý định trợ lý tiếng Việt: PASS.
- Đã chạy mô phỏng SQL additive migration trên SQLite in-memory từ schema v5 có dữ liệu mẫu: các bản ghi `rides` và `track_points` vẫn còn nguyên; các bảng v6 được tạo.
- Đã kiểm tra ZIP integrity và đối chiếu danh sách tệp: 223/223 tệp gốc được giữ lại, bổ sung 4 tệp mới.
- Các kiểm tra trên không thay thế cho Android Gradle build, JUnit instrumentation hoặc kiểm thử trên thiết bị.

## Giới hạn xác minh
- Source 5.16.0 không kèm Gradle Wrapper.
- Môi trường đóng gói không có Gradle executable hoặc Android SDK; vì vậy chưa thể xác nhận `assembleDebug`, `testDebugUnitTest`, cài đặt APK hay kiểm thử thiết bị thật.
- Đây là nền tảng tích hợp dữ liệu/policy cho 6 nhóm, không phải tuyên bố rằng AI hội thoại, Cloud multi-device, moderation cộng đồng, live charger discovery hoặc đọc BMS đã hoạt động khi chưa có backend/API/thiết bị.
- Trước phát hành production phải chạy build và test trên Android Studio/CI có SDK 35, JDK 17; kiểm thử migration từ DB v5 có dữ liệu thật trên bản sao, GPS background trên Android 8–15, quyền vị trí, battery optimization và khôi phục sau process death.

## Bảo toàn module
Bản 6.0.0 được tạo trực tiếp từ source 5.16.0. Các file nguồn hiện hữu được giữ nguyên, ngoại trừ:
- `app/build.gradle.kts`: versionCode/versionName.
- `settings.gradle.kts`: tên project.
- `RideDatabase.kt`: nâng schema v5 → v6, thêm bảng/API dữ liệu.
- `RideTrackingService.kt`: đưa GPS fix qua chính sách kiểm tra dùng chung trước khi cập nhật GPS liveness.
Các file mới:
- `VutaIntelligenceEngine.kt`
- `VutaIntelligenceEngineTest.kt`
- Tài liệu phát hành và kế hoạch này.
