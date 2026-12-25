# VutaRide 5.6.0 – Nâng cấp bố cục hành trình và quản lý nhiên liệu

## Thay đổi
- Chuyển khối “Thời gian hành trình & thống kê nghỉ” xuống ngay sau “Phân tích hiệu suất”, gom thông tin hành trình, vận động, nghỉ và phân tích thành một luồng đọc thuận tiện hơn.
- Hồ sơ nhiên liệu riêng theo nhóm xe; bổ sung trường biển số/mã xe và lưu cùng hồ sơ từng loại phương tiện.
- Bổ sung hiển thị km/L, km còn lại, nhiên liệu còn lại và chi phí dự kiến còn lại (ước tính theo đơn giá lần đổ gần nhất).
- Bổ sung xóa từng bản ghi (đã có), xóa toàn bộ lịch sử nhưng giữ thiết lập, và reset toàn bộ hồ sơ phương tiện.
- Giữ nguyên cách tính tiêu hao dựa trên hai lần đổ đầy liên tiếp; các chỉ số còn lại chỉ là ước tính, không giả lập dữ liệu cảm biến.

## Kiểm thử
- Chưa chạy Android Gradle build/device test trong môi trường này. Cần kiểm tra build bằng Android Studio/Gradle và kiểm thử nhập/xóa/reset trên thiết bị.
