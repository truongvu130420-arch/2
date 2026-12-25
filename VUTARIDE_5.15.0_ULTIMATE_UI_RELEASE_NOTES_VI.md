# VutaRide 5.15.0 – Ultimate UI Redesign

## Mục tiêu phát hành
Làm mới đồng bộ ngôn ngữ giao diện toàn ứng dụng theo định hướng Premium Automotive / Smart Mobility. Đây là một gói giao diện thống nhất, không tách thành các đợt nhỏ.

## Phạm vi giao diện
- Thiết lập bảng màu Premium dùng chung: nền xanh than sâu, bề mặt xanh slate, champagne làm màu nhấn và teal cho trạng thái phụ.
- Chuẩn hóa Material 3 color scheme, typography và hệ bo góc ở cấp ứng dụng.
- Thay thanh điều hướng ngang dài bằng thanh điều hướng 5 vị trí chính; các chức năng còn lại nằm trong bảng Khám phá dạng lưới, có trạng thái đang chọn và biểu tượng riêng.
- Làm mới nhận diện thương hiệu ở thanh đầu trang và biểu tượng ứng dụng adaptive/legacy.
- Làm mới cụm tốc độ trực tiếp thành bảng telemetry nổi bật, có phân biệt trạng thái ghi GPS, tạm dừng và sẵn sàng.
- Bổ sung biểu tượng theo loại hoạt động ở bộ chọn trong tab Hành trình; Gara dùng biểu tượng ô tô.
- Đồng bộ palette trên các màn hình Tài khoản/Fitness, Nhiên liệu, An toàn, trình duyệt YouTube và hỗ trợ camera đường.
- Giữ bố cục bản đồ, WebView, phát nhạc và trạng thái nền hiện hữu để tránh làm gián đoạn các luồng đang chạy.

## Các chức năng được bảo toàn
- GPS foreground service, ghi hành trình, tạm dừng/tiếp tục, bản đồ và lịch sử.
- Chọn phương tiện dùng chung giữa Hành trình và Dashboard; thay đổi phương tiện trong lúc ghi tiếp tục giữ luồng GPS và phân loại điểm ghi theo xe.
- Hồ sơ/ngưỡng tốc độ theo phương tiện và logic cảnh báo hiện có.
- Garage, phân tích, nhiên liệu, an toàn/SOS, Bluetooth, đồng bộ, tài khoản, âm nhạc và YouTube/WebView.

## Kỹ thuật
- Android `versionCode`: 101
- Android `versionName`: `5.15.0-ultimate-ui`
- Không thay đổi schema cơ sở dữ liệu trong bản giao diện này.
- Không thay đổi logic tracking hoặc thuật toán cảnh báo tốc độ có chủ đích.

## Kiểm tra
- Đã kiểm tra cấu trúc ZIP sau đóng gói, XML tài nguyên và manifest.
- Đã rà soát cú pháp Kotlin sơ bộ; Kotlin compiler độc lập không có Android SDK/Compose dependencies nên không thể xác nhận compile Android.
- Chưa chạy được Gradle assemble, instrumentation test hoặc kiểm thử giao diện trên thiết bị trong môi trường đóng gói này.
