# VutaRide 6.1.0 Ultimate — xử lý lỗi build 112

## Lỗi xác định từ log
- `MainActivity.kt:868`: `MapPageScreen` tham chiếu `selectedVehicleMode` và callback cập nhật phương tiện ở ngoài phạm vi biến.
- `MainActivity.kt:732, 736`: các API `ModalBottomSheet` / `BottomSheetDefaults.DragHandle` yêu cầu opt-in Material 3 experimental.
- Báo cáo Manifest Merger không cho thấy lỗi hợp nhất manifest; tác vụ xử lý manifest và tài nguyên đã hoàn tất trước khi Kotlin compile thất bại.

## Thay đổi
- Truyền `selectedVehicleMode` và `onVehicleModeChange` từ `VutaRideHome` vào `MapPageScreen`.
- Dùng đúng callback `onVehicleModeChange` khi gọi `RouteMapScreen` bên trong `MapPageScreen`.
- Khai báo `@OptIn(ExperimentalMaterial3Api::class)` trên composable `VutaRideHome`, nơi sử dụng bottom sheet.
- Giữ nguyên `versionName = 6.1.0-ultimate` và `versionCode = 112`; không tăng mã phát hành chỉ vì sửa lỗi build chưa phát hành.

## Xác minh
- Đã kiểm tra tĩnh: mọi lời gọi `MapPageScreen` truyền đủ tham số; callback trong `MapPageScreen` dùng đúng tên tham số; không còn tham chiếu `updateVehicleMode` trong composable này.
- Đã kiểm tra cấu trúc và tính toàn vẹn ZIP.
- Chưa thể xác nhận build APK: môi trường xử lý hiện tại không có Gradle/Android SDK cài đặt. Cần chạy workflow GitHub Actions hoặc `gradle :app:assembleDebug` trên môi trường Android đã cấu hình để xác nhận compile, test, lint và APK.
