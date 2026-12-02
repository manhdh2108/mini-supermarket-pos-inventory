# Quản lý Bán hàng (POS) và Tồn kho Siêu thị Mini (PSE.G101)

Hệ thống quản lý bán hàng tại quầy (POS) và tồn kho theo lô (FEFO / FIFO), sổ cái bất biến (append-only ledger) và báo cáo doanh thu / xuất-nhập-tồn cho siêu thị mini.

## Công nghệ sử dụng

- **Backend**: Java 17, Spring Boot 3.3.6, Spring Security (JWT HS256, Argon2id), Spring Data JPA, Flyway
- **Database**: MySQL 8.0 (chạy qua Docker Compose)
- **Frontend**: React 18, Vite 5, Tailwind CSS 3, React Router 6, Axios

---

## 1. Yêu cầu môi trường

- **Docker** + **Docker Compose** (để chạy MySQL 8.0)
- **JDK 17** (nếu chạy Backend trực tiếp trên máy)
- **Node.js 20+** và **npm** (để chạy Frontend)

---

## 2. Cấu hình biến môi trường

Tạo file `.env` ở thư mục gốc dự án từ file mẫu:

```bash
# macOS / Linux / Git Bash
cp .env.example .env
```

```powershell
# Windows PowerShell
Copy-Item .env.example .env
```

Mở file `.env` và đặt mật khẩu MySQL (mặc định dev dùng `supermarket` / `root` để khớp với cấu hình sẵn trong `backend/src/main/resources/application.yaml`):

```env
MYSQL_PASSWORD=supermarket
MYSQL_ROOT_PASSWORD=root
```

> **Lưu ý:** Không commit file `.env`. MySQL chỉ áp dụng mật khẩu trong `.env` ở lần khởi tạo volume `mysql_data` đầu tiên.

---

## 3. Cách chạy ứng dụng (Môi trường Dev — Khuyến nghị)

### Bước 1: Khởi chạy MySQL 8.0

```bash
docker compose up -d mysql
```

Kiểm tra container `mini-supermarket-mysql` đã `healthy`:

```bash
docker compose ps
```

### Bước 2: Chạy Backend (cổng `8080`)

Chạy với profile `dev` để Flyway tự động tạo bảng (`V1__init_schema.sql`) và nạp dữ liệu mẫu (`V2__seed_dev_data.sql`):

**Windows PowerShell:**
```powershell
cd backend
.\mvnw.cmd spring-boot:run "-Dspring.profiles.active=dev"
```

**macOS / Linux / Git Bash:**
```bash
cd backend
./mvnw spring-boot:run -Dspring.profiles.active=dev
```

**Chạy bằng IntelliJ IDEA:**
- Mở thư mục `backend` dưới dạng Maven project (chọn JDK 17).
- Trong Run Configuration của `BackendApplication`:
  - Đặt **Active profiles**: `dev`
  - Nếu `MYSQL_PASSWORD` trong `.env` khác `supermarket`, thêm biến môi trường `MYSQL_PASSWORD=<mật khẩu>`
- Nhấn **Run**.

Backend chạy tại: `http://localhost:8080/api/v1`

### Bước 3: Chạy Frontend (cổng `5173`)

Mở một terminal mới ở thư mục gốc dự án:

```bash
cd frontend
cp .env.example .env
npm install
npm run dev
```

*(Trên Windows PowerShell, dùng `Copy-Item .env.example .env` thay cho `cp`.)*

Truy cập ứng dụng trên trình duyệt tại: **`http://localhost:5173`**

---

## 4. Chạy Backend + MySQL bằng Docker Compose

Nếu muốn chạy cả MySQL và Backend trong Docker (không cần cài JDK 17):

```bash
docker compose up -d --build
docker compose logs -f backend
```

Sau đó vẫn chạy Frontend theo **Bước 3** ở trên.

Dừng toàn bộ container (giữ nguyên dữ liệu DB):

```bash
docker compose down
```

---

## 5. Tài khoản đăng nhập mẫu (profile `dev`)

Mật khẩu chung cho tất cả tài khoản mẫu: **`Dev@12345`**

| Tên đăng nhập | Vai trò | Quyền chính |
|---|---|---|
| `thungan01` / `thungan02` | `CASHIER` (Thu ngân) | Bán hàng POS, xem/in hóa đơn |
| `kho01` | `WAREHOUSE` (Thủ kho) | Nhập kho, xem tồn kho, cảnh báo, báo cáo xuất-nhập-tồn |
| `quanly01` | `MANAGER` (Quản lý) | Quản lý hàng hóa, nhập kho, điều chỉnh tồn, xem toàn bộ báo cáo |
| `nghi01` | `CASHIER` (Đã khóa) | Tài khoản `INACTIVE` dùng để kiểm thử lỗi đăng nhập `403 USER_INACTIVE` |

---

## 6. Chạy kiểm thử & Build

### Backend (Unit + Integration Test trên MySQL 8.0 + JaCoCo ≥ 70%)

Đảm bảo container `mini-supermarket-mysql` đang chạy, sau đó chạy:

**Windows PowerShell:**
```powershell
cd backend
.\mvnw.cmd verify "-Dspring.profiles.active=dev"
```

**macOS / Linux:**
```bash
cd backend
./mvnw verify -Dspring.profiles.active=dev
```

Báo cáo độ phủ JaCoCo được sinh tại `backend/target/site/jacoco/index.html`.

### Frontend (Build production)

```bash
cd frontend
npm run build
```

### Postman Collection

Import file `docs/postman/minimart.postman_collection.json` vào Postman (hoặc chạy bằng Newman khi Backend đang bật):

```bash
npx newman run docs/postman/minimart.postman_collection.json
```

---

## 7. Reset cơ sở dữ liệu về trạng thái seed ban đầu

**Git Bash / macOS / Linux:**
```bash
./scripts/reset-db.sh
```

**Windows PowerShell:**
```powershell
docker exec mini-supermarket-mysql mysql -uroot -proot -e "DROP DATABASE IF EXISTS mini_supermarket; CREATE DATABASE mini_supermarket CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci; GRANT ALL PRIVILEGES ON mini_supermarket.* TO 'supermarket'@'%'; FLUSH PRIVILEGES;"
```

Sau khi reset, khởi động lại Backend với profile `dev` để Flyway tự động chạy lại `V1` (schema) và `V2` (seed data).

---

## 8. Cấu trúc thư mục chính

```text
├── docker-compose.yml              # Khởi chạy MySQL 8.0 và Backend
├── backend/                        # Spring Boot API (16 endpoint, Flyway V1 + V2 seed)
├── frontend/                       # React + Vite + Tailwind (11 màn hình)
├── docs/
│   ├── postman/                    # Postman Collection cho 16 API
│   ├── uml/                        # 5 biểu đồ PlantUML (class, sequence, activity)
│   ├── PROGRESS.md                 # Tiến độ thực hiện T-01..T-23
│   └── QUESTIONS.md                # Danh sách quyết định kỹ thuật
└── scripts/
    └── reset-db.sh                 # Script xóa & tạo lại DB sạch
```
