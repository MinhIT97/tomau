# Backend & Docker Stack — Bé Tập Tô (`vn.tomau.kids`)

Hạ tầng chạy bằng **Docker Compose** gồm:
- `postgres` (`PostgreSQL 16`): Lưu tài khoản phụ huynh, hồ sơ bé (ẩn danh), metadata tranh, lượt thả tim & yêu cầu xóa dữ liệu.
- `api` (`Node.js 22 + TypeScript + Fastify + Prisma`): REST API `/api/v1/*`.
- `nginx` (`nginx:alpine`): Phục vụ `website/` tại `/`, Admin kiểm duyệt tranh tại `/admin/`, ảnh tĩnh từ Docker Volume `/data/artworks` tại `/media/`, và reverse proxy `/api/`.

## 1. Chạy bằng Docker (trên VPS / Server hoặc máy có Docker Desktop)

```bash
cd backend
cp .env.example .env
# Sửa JWT_SECRET, ADMIN_KEY và POSTGRES_PASSWORD trong .env
docker compose up -d --build
```

Sau khi chạy:
- Website giới thiệu & Chính sách bảo mật & Xóa tài khoản: `http://<ip-hoac-domain>:8080/`
- Trang Admin kiểm duyệt tranh: `http://<ip-hoac-domain>:8080/admin/`
- API Healthcheck: `http://<ip-hoac-domain>:8080/api/v1/health`

## 2. Kiểm tra & Chạy test cục bộ (Node.js)

```powershell
Set-Location "c:\laragon\www\tomau\backend\api"
npm.cmd install
npx.cmd prisma generate
npm.cmd run build
npm.cmd test
```

> Lưu ý: Để triển khai ra Internet cho CH Play, trỏ domain qua Cloudflare hoặc Nginx Proxy Manager / Certbot SSL để bật HTTPS (`https://...`).
