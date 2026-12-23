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
• Bé Nhỏ (2–4 tuổi): Nút màu lớn dễ chạm, 3 công cụ đơn giản (Đổ màu, Bút sáp, Bút phát sáng), bật sẵn giữ nét không lem và Tô theo số rút gọn 1–4 vùng lớn giúp bé tự tin tô vẽ không bị nản.
• Khám Phá (5–8 tuổi): 19 sắc màu mỹ thuật cùng Bút lông, Bút sáp, Màu nước, Bút phát sáng, Sticker, Tẩy, 3 cỡ nét, Tô theo số 1–6 và Hoàn tác/Làm lại nhiều bước.

★ BẢNG PHA MÀU HỌA SĨ & BÁNH XE MÀU
• Khay màu gỗ với các ô sơn lõm sinh động.
• Trộn trực tiếp hai màu bất kỳ (như Đỏ + Vàng = Cam) với thanh tỉ lệ pha màu thực tế, hoặc kéo chọn tự do trên Bánh xe màu để tự tạo sắc độ yêu thích.

★ KHO 50 TRANH PHONG PHÚ & CHẾ ĐỘ CHƠI HỌC SONG NGỮ
• 5 nhóm chủ đề đa dạng + Vẽ Tự Do: Động vật 12 tranh (Cá, Bướm, Mèo, Voi, Khủng long, Ngựa một sừng, Gấu trúc, Sư tử, Rùa biển, Thỏ cà rốt, Chim cánh cụt, Cá voi), Văn hóa Việt Nam 8 tranh (Nón lá & Hoa sen, Đèn ông sao, Bánh chưng Tết, Tháp Rùa Hồ Gươm, Đầu lân Trung thu, Chùa Một Cột, Xe Xích lô, Hoa đào & Bao lì xì), Xe & Vũ trụ 8 tranh (Ô tô, Tên lửa, Xe cứu hỏa, Máy xúc, Máy bay, Tàu hỏa, Thuyền buồm, Tàu ngầm), Thiên nhiên & Cổ tích 10 tranh (Ngôi nhà, Hướng dương, Cầu vồng, Lâu đài, Bánh kem, Kem 3 tầng, Xương rồng, Người tuyết, Nhà nấm tiên, Khinh khí cầu), Chữ & Số 12 tranh (Chữ A–F, Số 1–10, Đếm Trái Cây, Hình khối).
• Chế độ "Tìm & Tô": Làm nổi bật cả vùng hình cần tô + ngôi sao nhấp nháy kèm giọng đọc song ngữ Anh–Việt từng bước.
• Chế độ "Tô theo số 1·2·3": Tự đánh số vùng tranh, làm nổi bật vùng khớp với ô màu bé đang chọn.
• Đo tiến độ % hoàn thành & tặng 3 Sao lấp lánh; làm nhiệm vụ tô tranh theo từng chủ đề để mở khóa dần từ 20 tranh khởi đầu lên đủ 50 tranh, hoàn thành Nhiệm vụ Hôm Nay nhận Chìa Khóa Sao, và thu thập đủ 3 mảnh ghép để mở 5 siêu phẩm Đặc Biệt (cùng Góc Phụ Huynh cho phép ba mẹ bật mở nhanh nếu cần).
• Mở khóa thêm Bút Cầu Vồng, Bút Kim Tuyến, Sticker Hoàng gia, Bộ màu Kẹo Ngọt Pastel / Dạ Quang Neon và Khung tranh trang trí khi bé tích lũy thành tích.
• Hỗ trợ Đồ Nét tập vẽ (Chữ A, Số 123, Cá, Nhà, Hoa, Tên lửa) trong Vẽ Tự Do, phóng to 1×–4.5× để tô chi tiết nhỏ, Xem mẫu gợi ý và hiệu ứng "Tranh sống dậy" pháo giấy rực rỡ!
• Chuyển đổi tối đa 3 góc vẽ offline riêng cho các bé trong nhà theo linh vật (Mèo Con 🐱, Khủng Long 🦖, Kỳ Lân 🦄) hoàn toàn không thu thập dữ liệu cá nhân.

★ GÓC CẢM HỨNG, CHIẾU TRANH & IN BỘ PDF RỜI MÀN HÌNH
• Xem các phong cách phối màu sáng tạo, thả tim và gửi nhãn dán khen ngợi.
• Lưu tranh offline trong Phòng Tranh kèm chế độ Chiếu tranh (Slideshow); phụ huynh có thể xuất ảnh PNG, gửi gia đình hoặc in bộ tập tô PDF nhiều tranh A4 trong Góc Phụ Huynh.
• Hẹn giờ nhắc nghỉ mắt nhẹ nhàng (10 / 15 / 20 / 30 phút).

★ AN TOÀN TUYỆT ĐỐI CHO TRẺ EM
• Không quảng cáo, không banner, không pop-up bấm nhầm.
• Không yêu cầu tạo tài khoản, không thu thập dữ liệu cá nhân, không xin quyền INTERNET.
• Mọi thao tác cài đặt, xuất ảnh, in ấn và liên kết ngoài được khóa an toàn sau Cổng Phụ huynh (phép tính toán học).
```

### Ghi chú phát hành (`Release notes` cho `1.0.0`)
```text
Ra mắt phiên bản 1.0.0 miễn phí hoàn toàn, không quảng cáo:
• 50 mẫu tranh tô màu Việt Nam & Quốc tế mở khóa dần theo nhiệm vụ chủ đề + 5 Tranh Đặc Biệt ghép 3 mảnh.
• Chế độ Tìm & Tô (tô sáng rõ từng vùng), Tô theo số 1·2·3 theo độ tuổi, Tiến độ % & Sổ Tay 12 Huy Hiệu Sao Thưởng.
• Chế độ riêng cho Bé Nhỏ (2–4 tuổi) và Khám Phá (5–8 tuổi), Zoom 1×–4.5× & Bảng pha màu Họa sĩ.
• Chiếu tranh (Slideshow) phòng tranh, in trọn bộ PDF nhiều trang A4 & Cổng Phụ huynh an toàn.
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
  - Toddlers (2–4 yrs): Oversized paint wells, 3 easy tools (Fill, Crayon, Glow), Smart Bumper, and 1–4 big-region Color-by-Number.
  - Explorers (5–8 yrs): 19 curated artist colors, Marker, Crayon, Watercolor, Glow, Stickers, Eraser, 3 brush sizes, 1–6 Color-by-Number, and Undo/Redo.
• Art-Student Paint Mixer & Color Wheel: Mix any two colors with a live ratio slider or pick custom shades from the smooth color wheel.
• 50 Illustrated Pages + Free Draw: Animals (12 pages incl. Fish, Butterfly, Cat, Elephant, Dino, Unicorn, Panda, Lion, Turtle, Bunny, Penguin, Whale), Vehicles & Space (8 pages incl. Car, Rocket, Fire Truck, Excavator, Airplane, Train, Sailboat, Submarine), Nature & Fantasy (10 pages incl. House, Sunflower, Rainbow, Castle, Cupcake, Ice Cream, Cactus, Snowman, Mushroom House, Hot Air Balloon), Alphabet/Numbers/Counting (12 pages covering A–F, 1–10, Counting Fruits, Shapes), plus 8 Vietnamese cultural icons (Conical Hat, Lantern, Banh Chung, Turtle Tower, Lion Dance, One Pillar Pagoda, Cyclo, Tet Peach Blossoms).
• Progressive Missions, Daily Quests, Star Keys & 5 Puzzle Masterpieces: Start with 20 open pages (4 per theme), unlock 25 milestone pages plus 5 Special 3-piece Masterpieces, and earn Star Keys from Daily Quests to unlock favorite pages or add puzzle pieces.
• Unlockable Magic Tools, Themes & Frames: Earn Rainbow/Glitter brushes, Crown/Rainbow/Paw stickers, Candy Pastel & Galaxy Neon palettes, and decorative photo frames; practice with Free Draw Dotted Tracing Guides (Letter A, 1-2-3, Fish, House, Flower, Rocket).
• 3 Offline Kid Profiles: Separate saved artwork & progress per sibling using preset mascot avatars (🐱 Cat, 🦖 Dino, 🦄 Unicorn) with zero personal text fields.
• Interactive Modes & Rewards: Find & Color Quest with whole-region glowing highlight and bilingual hints, age-adaptive Color-by-Number with pulsing hints, completion progress %, 3-star celebrations, and 12 collectible local achievement badges.
• Zoom, Slideshow & PDF Print Packs: Pinch/tap zoom up to 4.5×, Gallery Slideshow exhibition mode, PNG export, or multi-page A4 PDF coloring packs behind a math Parental Gate.
• Built for Child Privacy: Zero ads, zero tracking, zero accounts, and no INTERNET permission required.
```

---

## 5. Checklist khai báo bắt buộc trên Google Play Console

1. **App Category & Tags:**
   - Primary Category: **Education** (hoặc **Art & Design**)
   - Store tags: `Coloring`, `Drawing`, `Kids`, `Early Learning`
2. **Privacy Policy & Delete Account URL (Chính sách quyền riêng tư & Xóa tài khoản):**
   - **Trang chủ giới thiệu app:** `https://tomau.minhnv.work/`
   - **Privacy Policy URL (bắt buộc):** `https://tomau.minhnv.work/privacy-policy.html` *(đã nhúng khớp với `PRIVACY_POLICY_URL` bên trong app Android)*
   - **Delete Account URL (nếu Play Console hỏi):** `https://tomau.minhnv.work/delete-account.html`
   - **Support / Contact URL & Email:** `https://tomau.minhnv.work/support.html` · `minh06081997@gmail.com` · Nhà phát triển: **Nguyễn Văn Minh**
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
