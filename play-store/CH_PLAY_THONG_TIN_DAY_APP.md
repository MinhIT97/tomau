# Hồ sơ Đẩy Ứng dụng lên Google Play (CH Play) — Bé Tập Tô (`vn.tomau.kids`)

Tài liệu này gom toàn bộ thông tin copy–paste sẵn cho **Google Play Console** (cả **Tiếng Việt** và **English**) cùng hướng dẫn khai báo chuẩn **Play Families Policy 2026**.

---

## 1. File phát hành `.aab` & Thông tin Ký số (Upload Key)

- **File tải lên Play Console (Production / Internal Testing):**
  `c:\laragon\www\tomau\play-store\BeTapTo-v1.0.0-release.aab` *(bản sao từ `android-app\app\build\outputs\bundle\release\app-release.aab`)*
- **Application ID:** `vn.tomau.kids`
- **Version Code / Name:** `1` / `1.0.0`
- **Min SDK / Target SDK:** `26` (Android 8.0+) / `36` (Android 16 — đạt chuẩn bắt buộc 2026)
- **Keystore ký upload:** `android-app\keystore\betapto-upload.jks`
  - **Alias:** `betapto_upload`
  - **Cấu hình mật khẩu:** nằm trong `android-app\keystore.properties` (đã thêm vào `.gitignore` để không lộ lên Git).
  > **QUAN TRỌNG:** Hãy sao lưu file `betapto-upload.jks` và `keystore.properties` sang nơi an toàn (USB / Google Drive riêng). Mất upload key sẽ phải gửi yêu cầu reset key với Google Play Support cho mọi bản cập nhật sau này.

---

## 2. Bộ ảnh đồ họa chuẩn CH Play (`c:\laragon\www\tomau\play-store\`)

| Hạng mục CH Play | File đã tạo sẵn | Kích thước | Ghi chú |
| :--- | :--- | :--- | :--- |
| **Biểu tượng ứng dụng (App Icon)** | `icon_512x512.png` | `512 × 512 px` | Chuẩn PNG, không chữ |
| **Ảnh nổi bật (Feature Graphic)** | `feature_graphic_1024x500.png` | `1024 × 500 px` | Bắt buộc khi phát hành |
| **Ảnh chụp màn hình điện thoại** | `screenshot_1_home.png` .. `screenshot_4_showcase.png` | `1080 × 1920 px` | Có thể dùng ngay hoặc chụp thêm trực tiếp từ điện thoại bản v5 |

---

## 3. Nội dung Store Listing — Tiếng Việt (`vi-VN`)

### Tên ứng dụng (`App name` — tối đa 30 ký tự)
```text
Bé Tập Tô – Học Anh Việt
```
*(24 / 30 ký tự)*

### Mô tả ngắn (`Short description` — tối đa 80 ký tự)
```text
Vẽ tô màu sáng tạo, pha màu & học song ngữ Anh–Việt cho bé 2–8 tuổi, 0 quảng cáo
```
*(79 / 80 ký tự)*

### Mô tả đầy đủ (`Full description` — tối đa 4000 ký tự)
```text
Bé Tập Tô (KidColor Studio) là ứng dụng vẽ và tô màu song ngữ Anh–Việt dành riêng cho trẻ từ 2 đến 8 tuổi — hoàn toàn miễn phí, không quảng cáo và hoạt động 100% offline.

Được thiết kế dựa trên tâm lý phát triển và kỹ năng vận động tinh của trẻ nhỏ, ứng dụng giúp bé thỏa sức sáng tạo đồng thời làm quen màu sắc, từ vựng và văn hóa Việt Nam một cách tự nhiên.

★ HAI CHẾ ĐỘ PHÙ HỢP TỪNG ĐỘ TUỔI
• Bé Nhỏ (2–4 tuổi): Nút màu lớn dễ chạm, 3 công cụ đơn giản (Đổ màu, Bút sáp, Bút phát sáng), bật sẵn giữ nét không lem giúp bé tự tin tô vẽ không bị nản.
• Khám Phá (5–8 tuổi): 19 sắc màu mỹ thuật cùng Bút lông, Bút sáp, Màu nước, Bút phát sáng, Sticker, Tẩy, 3 cỡ nét và Hoàn tác/Làm lại nhiều bước.

★ BẢNG PHA MÀU HỌA SĨ & BÁNH XE MÀU
• Khay màu gỗ với các ô sơn lõm sinh động.
• Trộn trực tiếp hai màu bất kỳ (như Đỏ + Vàng = Cam) với thanh tỉ lệ pha màu thực tế, hoặc kéo chọn tự do trên Bánh xe màu để tự tạo sắc độ yêu thích.

★ KHO TRANH GẦN GŨI & HỌC SONG NGỮ ANH – VIỆT
• 12 chủ đề khởi đầu: Chú Cá Nhỏ, Bạn Bướm Xinh, Chú Mèo Ngoan, Voi Con, Nón Lá & Hoa Sen, Đèn Ông Sao Trung Thu, Ngôi Nhà Nhỏ, Ô Tô Vui Vẻ, Hoa Hướng Dương, Cầu Vồng, Chữ A – Quả Táo, Số 1–2–3 cùng chế độ Vẽ Tự Do không giới hạn.
• Chuyển nhanh Tiếng Việt / English / Song ngữ; chạm để nghe phát âm (Text-to-Speech) tên màu, tên tranh và câu kiến thức ngắn thú vị.
• Hiệu ứng "Tranh sống dậy" chúc mừng bé với pháo giấy rực rỡ!

★ GÓC CẢM HỨNG & CẦU NỐI RỜI MÀN HÌNH
• Xem các phong cách phối màu sáng tạo (Nắng ấm, Đêm phép thuật, Lễ hội, Sắc màu nổi bật), thả tim và gửi nhãn dán khen ngợi.
• Lưu tranh offline trong Phòng Tranh; phụ huynh có thể xuất ảnh PNG, gửi cho gia đình hoặc in tranh đen trắng ra giấy thật cho bé tô ngoài đời.
• Hẹn giờ nhắc nghỉ mắt nhẹ nhàng (10 / 15 / 20 / 30 phút).

★ AN TOÀN TUYỆT ĐỐI CHO TRẺ EM
• Không quảng cáo, không banner, không pop-up bấm nhầm.
• Không yêu cầu tạo tài khoản, không thu thập dữ liệu cá nhân, không xin quyền INTERNET.
• Mọi thao tác cài đặt, xuất ảnh, in ấn và liên kết ngoài được khóa an toàn sau Cổng Phụ huynh (phép tính toán học).
```

### Ghi chú phát hành (`Release notes` cho `1.0.0`)
```text
Ra mắt phiên bản 1.0.0 miễn phí hoàn toàn, không quảng cáo:
• 12 mẫu tranh tô màu Việt Nam & Quốc tế + chế độ Vẽ Tự Do.
• Chế độ riêng cho Bé Nhỏ (2–4 tuổi) và Khám Phá (5–8 tuổi).
• Bảng màu Họa sĩ với Khay pha màu & Bánh xe màu.
• Học phát âm từ vựng song ngữ Anh–Việt, Góc Cảm Hứng thả tim & Cổng Phụ huynh an toàn.
```

---

## 4. Nội dung Store Listing — English (`en-US`)

### App name (`<= 30 chars`)
```text
KidColor: Draw & Learn
```
*(22 / 30 chars)*

### Short description (`<= 80 chars`)
```text
Ad-free bilingual coloring, paint mixing & creative drawing for kids ages 2–8
```
*(76 / 80 chars)*

### Full description
```text
KidColor Studio (Bé Tập Tô) is a 100% free, ad-free, offline-first drawing and bilingual English–Vietnamese coloring app crafted for children ages 2–8.

Designed around early childhood fine-motor development, KidColor Studio turns screen time into calm, joyful creative play:

• Two Age-Tailored Modes:
  - Toddlers (2–4 yrs): Oversized paint wells, 3 easy tools (Fill, Crayon, Glow), and Smart Bumper to keep strokes neatly inside the lines.
  - Explorers (5–8 yrs): 19 curated artist colors, Marker, Crayon, Watercolor, Glow, Stickers, Eraser, 3 brush sizes, and Undo/Redo.
• Art-Student Paint Mixer & Color Wheel: Mix any two colors with a live ratio slider or pick custom shades from the smooth color wheel.
• 12 Illustrated Pages + Free Draw: Animals, Nature, Alphabet & Numbers, plus Vietnamese cultural icons (Conical Hat & Lotus, Mid-Autumn Star Lantern).
• Bilingual Learning: Switch anytime between Vietnamese, English, or Bilingual mode to hear color and artwork names read aloud offline.
• Inspiration Board & Parent Corner: Save art locally, celebrate with confetti animations, heart favorite pages, export PNGs, or print blank coloring sheets—all protected behind a math Parental Gate.
• Built for Child Privacy: Zero ads, zero tracking, zero accounts, and no INTERNET permission required.
```

---

## 5. Checklist khai báo bắt buộc trên Google Play Console

1. **App Category & Tags:**
   - Primary Category: **Education** (hoặc **Art & Design**)
   - Store tags: `Coloring`, `Drawing`, `Kids`, `Early Learning`
2. **Privacy Policy & Delete Account URL (Chính sách quyền riêng tư & Xóa tài khoản):**
   - Tải thư mục `c:\laragon\www\tomau\website\` lên hosting có HTTPS miễn phí (ví dụ **Cloudflare Pages**, **GitHub Pages**, hoặc **Vercel** — lưu ý cập nhật `[Tên nhà phát triển]`, `[Email]` trong `privacy-policy.html`, `delete-account.html` & `support.html`).
   - **Privacy Policy URL:** Dán `https://<domain-cua-ban>/privacy-policy.html` vào mục **App content → Privacy policy** trên Play Console.
   - **Delete Account URL (nếu Play Console hỏi):** Dán `https://<domain-cua-ban>/delete-account.html` (trang này giải thích rõ app không có tài khoản server và hướng dẫn xóa toàn bộ dữ liệu cục bộ trên máy).
   - *(Lưu ý nếu muốn link "Xem Chính sách bảo mật" bên trong app trỏ đúng domain thật của bạn: cập nhật `PRIVACY_POLICY_URL` trong `SettingsStore.kt` rồi build lại `.aab` trước khi submit!).*
3. **App Access (Quyền truy cập app):**
   - Chọn: **All functionality in my app is available without any access restrictions** (vì không có màn hình đăng nhập).
4. **Ads (Quảng cáo):**
   - Chọn: **No, my app does not contain ads**.
5. **Content Rating (Phân loại độ tuổi IARC):**
   - Trả lời *No* cho toàn bộ mục bạo lực/người lớn/tương tác trực tuyến không kiểm duyệt/chia sẻ vị trí → đạt nhãn **Everyone / PEGI 3**.
6. **Target Audience and Content (Đối tượng mục tiêu & Chính sách Gia đình):**
   - Chọn: **5 and under** và **6–8**.
   - Tích cam kết **Committed to follow the Play Families Policy** để hiển thị huy hiệu **Teacher/Family-safe** trên CH Play.
7. **Data Safety (An toàn dữ liệu):**
   - *Does your app collect or share any of the required user data types?* → Chọn **No** (xác minh từ `AndroidManifest.xml`: app không có quyền `INTERNET`, không có `AD_ID`, không có SDK analytics/quảng cáo bên thứ ba).
8. **App Signing:**
   - Khi tạo app mới trên Play Console, bật **Let Google manage and protect your app signing key** (Play App Signing) và upload trực tiếp file `.aab` đã ký bằng `betapto-upload.jks`.
