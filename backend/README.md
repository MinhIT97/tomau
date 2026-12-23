# Backend & Docker Stack (Zero-PII) — Bé Tập Tô (`vn.tomau.kids`)

Kiến trúc **Zero-PII (Không thu thập dữ liệu cá nhân)**: không có tài khoản email, không mật khẩu, không số điện thoại, không tên thật và tắt log IP truy cập trên Nginx (`access_log off;`). Đồng bộ tùy chọn chỉ sử dụng **Mã gia đình ẩn danh** (`TOMAU-XXXX-XXXX`).

Hạ tầng chạy bằng **Docker Compose** gồm:
- `postgres` (`PostgreSQL 16`): Lưu `FamilySpace` (chỉ giữ mã băm SHA-256 của `syncCode`), `ChildProfile` (biệt danh ẩn danh), `Artwork` (metadata tranh), và `ArtworkReaction` (lượt thả tim/vỗ tay).
- `api` (`Node.js 22 + TypeScript + Fastify + Prisma`): REST API `/api/v1/*`.
- `nginx` (`nginx:alpine`): Phục vụ `website/` tại `/`, Admin kiểm duyệt tranh tại `/admin/`, điều phối `/media/` qua cổng phân quyền API (`X-Accel-Redirect` từ `/data/artworks`), và reverse proxy `/api/`.

## 1. Chạy bằng Docker (trên VPS / Server hoặc máy có Docker Desktop)

```bash
cd backend
cp .env.example .env
# BẮT BUỘC sửa JWT_SECRET (>= 32 ký tự), ADMIN_KEY (>= 16 ký tự), POSTGRES_PASSWORD và CORS_ORIGIN trong .env
# Docker Compose và server production sẽ từ chối khởi động nếu còn giá trị mặc định
# Nếu trước đó đã chạy bản DB cũ có bảng parents, xóa volume cũ trước: docker compose down -v
docker compose up -d --build
```

Sau khi chạy:
- Website giới thiệu & Chính sách bảo mật & Xóa dữ liệu theo mã: `http://<ip-hoac-domain>:8080/`
- Trang Admin kiểm duyệt tranh: `http://<ip-hoac-domain>:8080/admin/`
- API Healthcheck: `http://<ip-hoac-domain>:8080/api/v1/health`

## 2. Kiểm tra & Chạy test cục bộ (Node.js)

```powershell
Set-Location "c:\laragon\www\tomau\backend\api"
$env:DATABASE_URL = "postgresql://build:build@localhost:5432/build?schema=public"
npm.cmd install
npx.cmd prisma validate
npx.cmd prisma generate
npm.cmd run build
npm.cmd test
```

> Lưu ý: Để triển khai ra Internet cho CH Play, trỏ domain qua Cloudflare hoặc Nginx Proxy Manager / Certbot SSL để bật HTTPS (`https://tomau.minhnv.work/`).
