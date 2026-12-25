# VutaRide 6.1.0 Ultimate — đồng bộ phiên bản và build

- `versionName`: `6.1.0-ultimate`
- `versionCode`: `112` (tăng từ `111` để tạo mã build Android mới, không dùng lại mã cũ)
- Gradle Android application configuration: `app/build.gradle.kts`
- GitHub Actions workflow: tên workflow, job và artifact được đồng bộ theo VutaRide 6.1.0 Ultimate.
- `settings.gradle.kts`: giữ tên project `VutaRide_6.1.0_Ultimate`.

## Quy ước
`versionName` là chuỗi phiên bản hiển thị; `versionCode` là số nguyên tăng đơn điệu dùng để phân biệt bản phát hành Android. Các báo cáo lịch sử như `MERGE_VERIFICATION_SUMMARY.json` được giữ nguyên để không làm sai lệch bằng chứng của những lần build trước.

## Xác minh
Đã kiểm tra nội dung cấu hình và cấu trúc ZIP sau khi cập nhật. Chưa chạy Android Gradle build hoặc tạo APK trong lần đồng bộ này.
