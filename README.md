# Bé Tập Tô (KidColor Studio) — Native Android + Website CH Play

Ứng dụng **Native Android** (Kotlin + Jetpack Compose) vẽ, tô màu sáng tạo và học song ngữ **Anh – Việt** dành cho trẻ từ **2 đến 8 tuổi**. Giai đoạn 1 phát hành **miễn phí 100%, không quảng cáo, hoạt động hoàn toàn offline** để thu hút người dùng; cấu trúc mã nguồn sẵn sàng mở rộng gói chủ đề trả phí qua Google Play Billing sau Cổng Phụ huynh ở giai đoạn sau.

## Cấu trúc dự án

```text
c:\laragon\www\tomau\
├── android-app\        # Ứng dụng Native Android (Kotlin + Jetpack Compose, API 26–36)
└── website\            # Web tĩnh tối giản để đẩy lên CH Play (KHÔNG phải web app / PWA)
    ├── index.html          # Trang giới thiệu app
    ├── privacy-policy.html # Chính sách bảo mật song ngữ Việt–Anh (URL bắt buộc trên CH Play)
    ├── support.html        # Trang hỏi đáp & hỗ trợ phụ huynh
    └── styles.css
```

## Tính năng chính trong bản MVP (`1.0.0`)

- **Hai chế độ theo độ tuổi (2–8 tuổi):**
  - **Bé Nhỏ (2–4 tuổi):** Nút màu lớn, 3 công cụ tối giản (Đổ màu, Bút sáp, Bút phát sáng — hoặc Bút sáp, Phát sáng, Tẩy ở chế độ Vẽ tự do), bật sẵn giữ nét không lem.
  - **Khám Phá (5–8 tuổi):** 19 màu mỹ thuật + màu tự pha, 7 công cụ (Đổ màu, Bút lông, Bút sáp, Màu nước, Phát sáng, Sticker, Tẩy), 3 cỡ nét vẽ, Undo/Redo.
- **Song ngữ Anh – Việt:** Chuyển nhanh giữa `VI`, `EN`, `VI·EN`; chạm vào tranh/màu/bộ phận để nghe phát âm (Android `TextToSpeech` offline) và đọc kiến thức thú vị.
- **Engine Hybrid (Vector Path + Offscreen Bitmap):** Đổ màu vùng tức thì không vỡ nét + vẽ cọ mượt mà có chế độ **Giữ nét thông minh (Smart Bumper)**.
- **24 mẫu tranh phong phú + Vẽ tự do:** Động vật (Cá, Bướm, Mèo, Voi, Khủng long, Ngựa một sừng, Gấu trúc), **Văn hóa Việt Nam** (Nón lá & Hoa sen, Đèn ông sao, Bánh chưng Tết, Tháp Rùa Hồ Gươm), Xe & Vũ trụ (Ô tô, Tên lửa, Xe cứu hỏa, Máy xúc), Thiên nhiên & Cổ tích (Nhà, Hướng dương, Cầu vồng, Lâu đài, Bánh kem), Chữ & Số (`A`, `B`, `1–2–3`, Hình khối).
- **Zoom 1×–4.5× & Mẫu màu gợi ý:** Hỗ trợ phóng to 2 ngón / nút bấm, nút kéo `✋` cho bé nhỏ và nút `Mẫu` xem gợi ý màu ngay khi tô.
- **Phòng Pha Màu (Color Lab):** Trộn 2 giọt màu cơ bản, nghe đọc tên màu mới và lưu vào bảng màu vẽ.
- **Hiệu ứng “Tranh sống dậy”:** Hoạt ảnh vui nhộn kèm pháo giấy chúc mừng khi hoàn thành.
- **Phòng Tranh offline & Cầu nối rời màn hình:** Lưu cục bộ trong `filesDir`, hỗ trợ xuất PNG (`Pictures/BeTapTo`) và in tranh đen trắng qua **Cổng Phụ huynh** (khóa phép tính).
- **Nhắc nghỉ mắt nhẹ nhàng:** Tùy chọn `10 / 15 / 20 / 30 phút` hoặc `Tắt`.
- **An toàn quyền riêng tư:** **Không xin quyền `INTERNET`**, không quảng cáo, không SDK theo dõi hành vi.

## Build ứng dụng Android

Mở thư mục `c:\laragon\www\tomau\android-app` bằng Android Studio hoặc chạy từ PowerShell:

```powershell
Set-Location "c:\laragon\www\tomau\android-app"
$env:ANDROID_HOME = "C:\Users\minh0\AppData\Local\Android\Sdk"
.\gradlew.bat assembleDebug
# Khi phát hành CH Play (cần cấu hình release keystore):
.\gradlew.bat bundleRelease
```

Đầu ra debug APK: `android-app\app\build\outputs\apk\debug\app-debug.apk`.

## Chuẩn bị đẩy lên Google Play (CH Play)

1. **Thông tin liên hệ trong `website\`** đã cập nhật sẵn: **Nguyễn Văn Minh**, email `minh06081997@gmail.com`, domain `https://tomau.minhnv.work/` trước khi triển khai Docker hoặc hosting HTTPS:
   - `PRIVACY_POLICY_URL` trong `android-app\app\src\main\java\vn\tomau\kids\data\SettingsStore.kt` đã trỏ sẵn tới `https://tomau.minhnv.work/privacy-policy.html`.
   - Link Google Play trong `website\index.html` trỏ sẵn tới `vn.tomau.kids`.
2. **Xem thử web tĩnh qua Laragon:** Mở `http://localhost/tomau/website/`.
3. **Khai báo Google Play Console:**
   - Target SDK đã đặt sẵn **`targetSdk = 36`** (chuẩn CH Play 2026).
   - Mục **Target Audience**: chọn các nhóm tuổi trẻ em tương ứng (2–5, 6–8).
   - Mục **Ads**: chọn *No ads*.
   - Mục **Data Safety**: khai báo *No data collected / No data shared* (vì app không có quyền `INTERNET` và không dùng SDK bên thứ ba thu thập dữ liệu).
   - Dán URL `https://.../privacy-policy.html` vào mục **Privacy Policy**.
