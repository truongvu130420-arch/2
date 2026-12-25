# VutaRide 6.0.0 Professional – Release Notes

## Tổng quan
Bản 6.0.0 mở rộng source 5.16.0 theo hướng Integrated Intelligence. Không xóa module chức năng hiện hữu. SQLite migration v6 là additive.

## Thay đổi kỹ thuật
- Version: `6.0.0-professional` (versionCode 110).
- Shared vehicle/GPS policy engine mới.
- GPS tracking gọi validation policy chung trước khi cập nhật liveness.
- Thêm persistence cho vehicle profiles, ride events, trip expenses, sport metrics, EV charge sessions, road reports và cloud sync state.
- Thêm tính toán chi phí, thể thao, EV range và phân loại ý định tiếng Việt offline.
- Thêm unit tests cho policy engine.

## Chưa được coi là hoàn tất production
AI hội thoại cần model/provider; Cloud sync nhiều thiết bị cần backend và xác thực; Community cần moderation/server; EV live data và charger discovery cần nguồn dữ liệu hoặc thiết bị. Không giả lập các tích hợp này.

## Build / QA
- Kotlin compile độc lập cho `VutaIntelligenceEngine.kt`: PASS.
- Smoke checks logic cốt lõi: PASS.
- Mô phỏng SQLite additive migration v5 → v6 trên dữ liệu mẫu: PASS; dữ liệu rides/track_points được giữ.
- ZIP integrity và bảo toàn file: PASS (223 file gốc, không thiếu; 4 file mới).
Chưa thể chạy Android Gradle build hoặc JUnit suite trong môi trường tạo gói vì source không có Gradle Wrapper và máy không có Gradle/Android SDK. Cần CI/Android Studio với JDK 17 và compileSdk 35 để xác minh trước phát hành.
