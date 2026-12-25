# VutaRide 5.6.0 – Chuẩn hóa cuộn màn hình

## Phạm vi rà soát
- Rà soát luồng điều hướng 16 tab chính trong `MainActivity.kt` và các màn hình Compose được gọi trực tiếp.
- Giữ riêng hành vi tương tác của bản đồ (OSM/Waze), WebView YouTube và thanh điều hướng ngang; không ép các bề mặt này vào cuộn dọc.

## Điều chỉnh
1. Khu vực nội dung tab được đặt trong một viewport có chiều cao hữu hạn (`weight(1f)`). Nhờ vậy các màn hình `fillMaxSize`, `verticalScroll` và `LazyColumn` nhận giới hạn đo nhất quán, không bị đẩy ra ngoài vùng hiển thị bởi header và thanh điều hướng.
2. Tab Bluetooth LE trước đây dùng `Column` không có cuộn dọc; đã bổ sung `verticalScroll` để danh sách thiết bị và hướng dẫn có thể cuộn trên màn hình thấp.
3. Tab Lịch sử: danh sách chuyến đi dùng `LazyColumn` chiếm phần chiều cao còn lại; màn hình chi tiết chuyến đi có vùng `verticalScroll` riêng để bản đồ, biểu đồ và nút thao tác không bị cắt.
4. Giữ nguyên vùng cuộn ngang cho bộ lọc phương tiện, lựa chọn loại nhiên liệu và dock tab.
5. Giữ nguyên các màn hình bản đồ toàn màn hình và YouTube/WebView; không can thiệp thao tác kéo/zoom bản đồ hoặc cuộn nội dung web.

## Kết quả rà soát theo tab
- Có cuộn dọc: Hành trình, Xe đạp, Tốc độ, An toàn, Âm nhạc, Bluetooth (đã bổ sung), Phân tích, Lịch sử (đã chuẩn hóa danh sách/chi tiết), Nhiên liệu, Dashboard, Đồng bộ, Tài khoản, Khẩn cấp.
- Bề mặt chuyên biệt: Bản đồ, YouTube, Waze giữ tương tác riêng.
- Thanh tab dưới và các chip bộ lọc tiếp tục cuộn ngang.

## Kiểm tra
- Đã kiểm tra lại các điểm khai báo cuộn và cấu trúc thay đổi trong mã nguồn.
- Đã kiểm tra ZIP sau đóng gói bằng `unzip -t`.
- Chưa chạy được Gradle build hoặc kiểm thử trên thiết bị trong môi trường này vì gói nguồn không kèm Gradle Wrapper và môi trường không có lệnh `gradle`. Cần mở dự án bằng Android Studio để Sync/Build và kiểm thử vuốt thực tế.
