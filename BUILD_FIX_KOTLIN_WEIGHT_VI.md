# VutaRide 5.6.0 – Kotlin compile fix

## Nguyên nhân
`MainActivity.kt` đặt ba `Spacer(Modifier.weight(1f))` trong các nhánh `when(tab)` được chứa bởi `Box`. `Modifier.weight()` chỉ khả dụng trong scope của `Row` hoặc `Column`, nên Kotlin báo lỗi tại các dòng 574, 578 và 593.

## Sửa đổi
Thay ba Spacer placeholder của tab Bản đồ (2), YouTube (6) và Waze (15) bằng `Spacer(Modifier.fillMaxSize())`. Các Spacer này chỉ là nội dung nền/placeholder bên dưới các màn hình phủ tương ứng, không cần chia trọng số trong Row/Column. Không thay đổi logic điều hướng hoặc các màn hình bản đồ/WebView.

## Kiểm tra
Đã xác nhận không còn `Spacer(Modifier.weight(1f))` ở ba nhánh nói trên. Cần chạy `:app:compileDebugKotlin` và build APK trong CI/Android Studio để xác nhận toàn bộ dự án; môi trường đóng gói này không có Gradle Wrapper hoặc Gradle executable nên chưa thể xác nhận build tại đây.
