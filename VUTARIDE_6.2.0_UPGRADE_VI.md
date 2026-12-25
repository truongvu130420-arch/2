# VutaRide 6.2.0 Ultimate — nâng cấp theo yêu cầu

- Thay biểu tượng launcher và biểu tượng mục Bản đồ hành trình bằng logo đính kèm.
- Mở rộng Vehicle Garage từ hồ sơ xe đạp sang nhiều loại phương tiện: Road/Gravel/MTB/E-bike, scooter, motorcycle, car, EV, van, truck và bus; bổ sung trường động cơ, năng lượng, biển số, bảo hiểm/đăng kiểm và áp suất lốp.
- DJ Studio: điều chỉnh tốc độ 1.00x–1.25x qua Media3 PlaybackParameters với pitch 1.00, Stereo Width, Dynamic Bass, Harmonic Exciter và Expander; DSP vẫn có limiter đỉnh.
- Bổ sung điều chỉnh âm lượng theo tốc độ GPS trong Music screen.
- DSP engine và playback service nằm ở các tệp riêng `VutaDspAudioProcessor.kt` và `MusicPlaybackService.kt`; giao diện Music vẫn nằm trong `MainActivity.kt`.

## Giới hạn kỹ thuật cần lưu ý

- Harmonic Exciter chỉ tạo thêm hài cao từ tín hiệu còn lại; không thể khôi phục chính xác nội dung 16–20 kHz đã bị codec lossy loại bỏ.
- 320 kbps là bitrate của nguồn mã hóa, không phải mức có thể ép bằng DSP. PCM 48 kHz output phụ thuộc decoder, thiết bị Android, DAC và đường âm thanh; bản nâng cấp này không giả lập việc nâng mẫu nguồn thấp lên Hi-Fi thật.
- Audio focus Media3 được bật để hệ thống xử lý ducking khi ứng dụng khác yêu cầu audio focus. Việc ducking từ TTS nội bộ tùy cách TTS/thiết bị yêu cầu audio focus.
- Chưa chạy được Gradle build trong môi trường chỉnh sửa do không có lệnh `gradle` hoặc Gradle Wrapper trong archive. Cần build xác nhận trên Android Studio/GitHub Actions.
