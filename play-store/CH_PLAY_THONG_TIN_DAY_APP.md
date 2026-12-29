# Hồ sơ Đẩy Ứng dụng lên Google Play (CH Play) — Bé Tập Tô (`vn.tomau.kids`)

Tài liệu này gom toàn bộ thông tin copy–paste sẵn cho **Google Play Console** (cả **Tiếng Việt** và **English**) cùng hướng dẫn khai báo chuẩn **Play Families Policy 2026** cho phiên bản **1.2.0**.

---

## 1. File phát hành `.aab` & Thông tin Ký số (Upload Key)

- **File tải lên Play Console (Production / Internal Testing):**
  `c:\laragon\www\tomau\play-store\BeTapTo-v1.2.0-release.aab` *(bản sao từ `android-app\app\build\outputs\bundle\release\app-release.aab`)*
- **Application ID:** `vn.tomau.kids`
- **Version Code / Name:** `3` / `1.2.0`
- **Min SDK / Target SDK:** `26` (Android 8.0+) / `36` (Android 16 — đạt chuẩn bắt buộc 2026)
- **Keystore ký upload:** `android-app\keystore\betapto-upload.jks` (`betapto_upload`, cấu hình trong `android-app\keystore.properties`).
- **Ghi chú về cảnh báo “mã gốc / debug symbols”:** Play Console có thể hiện cảnh báo vàng tham khảo do thư viện AndroidX đi kèm (`libandroidx.graphics.path.so`, `libdatastore_shared_counter.so`) — đây là cảnh báo **không chặn xuất bản**. File `mapping.txt` R8 cũng có sẵn tại `android-app\app\build\outputs\mapping\release\mapping.txt`.

---

## 2. Bộ ảnh đồ họa chuẩn CH Play (`c:\laragon\www\tomau\play-store\`)

| Hạng mục CH Play | File đã tạo sẵn | Kích thước | Ghi chú |
| :--- | :--- | :--- | :--- |
| **Biểu tượng ứng dụng (App Icon)** | `icon_512x512.png` | `512 × 512 px` | Chuẩn PNG, không chữ |
| **Ảnh nổi bật (Feature Graphic)** | `feature_graphic_1024x500.png` | `1024 × 500 px` | Bắt buộc khi phát hành |
| **Ảnh chụp màn hình điện thoại** | `screenshot_1_home.png` .. `screenshot_4_showcase.png` | `1080 × 1920 px` | Có thể dùng ngay hoặc chụp thêm từ bản 1.2.0 |

---

## 3. Nội dung Store Listing — Tiếng Việt (`vi-VN`)

### Tên ứng dụng (`App name` — tối đa 30 ký tự)
```text
Bé Tập Tô – Học Anh Việt
```

### Mô tả ngắn (`Short description` — tối đa 80 ký tự)
```text
Vẽ tô màu 73 chủ đề Việt Nam, 12 Con Giáp & học song ngữ Anh–Việt cho bé 2–8t
```
*(78 / 80 ký tự)*

### Mô tả đầy đủ (`Full description` — tối đa 4000 ký tự)
```text
Bé Tập Tô (KidColor Studio) là ứng dụng vẽ và tô màu song ngữ Anh–Việt dành riêng cho trẻ từ 2 đến 8 tuổi — hoàn toàn miễn phí, không quảng cáo và hoạt động 100% offline.

★ KHO 73 TRANH PHONG PHÚ & ĐẬM BẢN SẮC VIỆT NAM
• 7 chủ đề hấp dẫn: Động vật, Văn hóa & Tinh thần dân tộc Việt Nam (Cờ Tổ Quốc, Trống Đồng Lạc Hồng, Thánh Gióng, Bản đồ Việt Nam chữ S, Bánh Chưng & Bánh Giầy, Nón Lá, Đèn Ông Sao, Tháp Rùa), đủ bộ 12 Con Giáp Việt Nam (có Trâu Sửu, Mèo Mão & Rồng Thìn Đặc Biệt), Xe & Vũ trụ, Thiên nhiên và Chữ A–F / Số 1–10 cùng Vẽ Tự Do kèm khung Đồ Nét.
• Sự kiện Tết Nguyên Đán & Tranh Đông Hồ (Lợn Âm Dương, Gà Đại Cát, Đám Cưới Chuột, Mâm Ngũ Quả, Ông Đồ, Chợ Hoa Xuân): Tự động mở 20 ngày mỗi dịp Tết Âm lịch (từ 10 ngày trước Mùng 1 Tết) và mở khóa từng bức qua nhiệm vụ sáng tạo.

★ HAI CHẾ ĐỘ PHÙ HỢP TỪNG ĐỘ TUỔI
• Bé Nhỏ (2–4 tuổi): Thẻ tranh lớn 2 cột, nút màu to dễ chạm, 3 công cụ đơn giản, giữ nét thông minh không lem và Tô theo số 1–4.
• Khám Phá (5–8 tuổi): 19 sắc màu mỹ thuật cùng Bút lông, Bút sáp, Màu nước, Bút phát sáng, Bút Cầu Vồng, Bút Kim Tuyến, Sticker, Tẩy, thu phóng 4.5×, Tìm & Tô và Tô theo số 1–6.

★ BẢNG PHA MÀU HỌA SĨ & GIỌNG ĐỌC SONG NGỮ TỰ NHIÊN
• Trộn trực tiếp hai màu bất kỳ (như Đỏ + Vàng = Cam) với thanh tỉ lệ thực tế hoặc chọn trên Bánh xe màu.
• Giọng đọc song ngữ Tiếng Việt – English tự nhiên, hỗ trợ 3 nhịp đọc (Tự nhiên / Chậm dịu / Vui tươi) ngay trong Góc Phụ huynh.

★ NHIỆM VỤ SÁNG TẠO, IN PDF & AN TOÀN TUYỆT ĐỐI
• Mở sẵn 26 tranh đầu, làm Thử Thách Hôm Nay nhận Chìa Khóa Sao, ghép 3 mảnh mở 6 siêu phẩm Đặc Biệt và sưu tầm Sổ Tay 12 huy hiệu.
• Xuất ảnh PNG, Chiếu tranh Slideshow, in bộ tranh giấy A4 đen trắng và hẹn giờ nhắc nghỉ mắt (10–30 phút).
• Không quảng cáo, không đăng nhập tài khoản, không thu thập dữ liệu cá nhân, không xin quyền INTERNET; mọi cài đặt & xuất/in nằm sau Cổng Phụ huynh.
```

### Ghi chú phát hành (`Release notes` cho `1.2.0` — tối đa 500 ký tự)
```text
<vi>
Phiên bản 1.2.0 — Đón Xuân, 12 Con Giáp & Tinh thần Việt Nam (73 tranh):
• Bổ sung đủ bộ 12 Con Giáp Việt Nam (có Trâu Sửu, Mèo Mão, Rồng Thìn Đặc Biệt) & Bánh Chưng Bánh Giầy.
• Thêm tranh Tinh thần dân tộc: Cờ Tổ Quốc, Trống Đồng Lạc Hồng, Thánh Gióng, Bản đồ Việt Nam chữ S.
• Sự kiện Tết Nguyên Đán & Tranh Đông Hồ mở trước Tết 10 ngày (kéo dài 20 ngày theo Âm lịch), mở khóa qua nhiệm vụ.
• Nâng cấp giọng đọc song ngữ tự nhiên, 0 quảng cáo, hoàn toàn offline.
</vi>
```

---

## 4. Nội dung Store Listing — English (`en-US`)

### App name (`<= 30 chars`)
```text
KidColor: Draw & Learn
```

### Short description (`<= 80 chars`)
```text
Ad-free bilingual coloring (73 pages), paint mixing & kids drawing ages 2–8
```
*(76 / 80 chars)*

### Full description
```text
KidColor Studio (Bé Tập Tô) is a 100% free, ad-free, offline-first drawing and bilingual English–Vietnamese coloring app crafted for children ages 2–8.

• 73 Illustrated Pages Across 7 Themes: Animals, Vehicles & Space, Nature, Alphabet A–F & Numbers 1–10, Free Draw with Tracing Guides, all 12 Vietnamese Zodiac Animals (including Buffalo & Cat), and Vietnamese Heritage & Spirit (Flag, Dong Son Drum, Saint Giong, Map of Vietnam, Banh Chung & Banh Giay).
• Seasonal Lunar New Year & Dong Ho Folk Art Event: Automatically opens for 20 days around Vietnamese Lunar New Year (starting 10 days before Tet) with mission-based unlocks.
• Two Age-Tailored Modes: Toddlers (2–4 yrs) with oversized wells & Smart Bumper, and Explorers (5–8 yrs) with 19 colors, Magic Brushes, Find & Color, and Color-by-Number.
• Natural Bilingual Voice & Paint Lab: Mix custom shades and hear natural Vietnamese & English pronunciation offline.
• Built for Child Privacy: Zero ads, zero tracking, zero accounts, and no INTERNET permission required.
```

---

## 5. Checklist khai báo bắt buộc trên Google Play Console

1. **Loại / Danh mục:** `Ứng dụng` → **Giáo dục (Education)** (hoặc **Nghệ thuật & thiết kế**).
2. **Privacy Policy & Delete Account URL:**
   - Trang chủ: `https://tomau.minhnv.work/`
   - Chính sách bảo mật: `https://tomau.minhnv.work/privacy-policy.html`
   - Xóa dữ liệu (Zero-PII): `https://tomau.minhnv.work/delete-account.html`
   - Hỗ trợ: `https://tomau.minhnv.work/support.html` · `minh06081997@gmail.com` · **Nguyễn Văn Minh**
3. **Thông tin đăng nhập (App Access):** Chọn **Không** (*không có phần nào bị hạn chế / không cần đăng nhập*).
4. **Quảng cáo (Ads):** Chọn **Không** (*không chứa quảng cáo*).
5. **Mức phân loại nội dung (IARC):** **Mọi loại ứng dụng khác** → trả lời *Không* cho nội dung nhạy cảm/tương tác online → **PEGI 3 / Everyone**.
6. **Đối tượng mục tiêu & Gia đình:** **5 tuổi trở xuống** & **6–8 tuổi**, tích cam kết **Play Families Policy**.
7. **An toàn dữ liệu (Data Safety):** Không thu thập hay chia sẻ dữ liệu người dùng.
