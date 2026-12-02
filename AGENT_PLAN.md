# AGENT_PLAN – Hệ thống Quản lý Bán hàng và Tồn kho Siêu thị Mini (PSE.G101)
 
> **Đây là đặc tả thực thi cho agent.** Đọc hết file trước khi viết dòng code đầu tiên.
> File này là nguồn sự thật duy nhất cho phần hiện thực. Nếu mâu thuẫn với tài liệu khác, **file này thắng**.
> Phiên bản: 1.1 – 2026-12-02 (thêm quy trình nhánh: mỗi task một nhánh riêng, đi qua `dev`).
 
---
 
## 0. Cách agent dùng file này
 
1. Làm task theo **đúng thứ tự ở Mục 11**. Không bắt đầu task khi task phụ thuộc chưa đạt tiêu chí "Xong khi".
2. Mỗi task chỉ sửa các file được nêu trong task, cộng với test của nó.
3. Sau mỗi task: chạy `./mvnw -q verify` (backend) hoặc `npm run build` (frontend). Chỉ báo xong khi lệnh thành công và tiêu chí "Xong khi" đều đúng.
4. **Không tự mở rộng phạm vi.** Gặp thứ không có trong file này thì xếp vào một trong hai trường hợp:
   - Chi tiết kỹ thuật nhỏ, không đổi hợp đồng API, CSDL hay hành vi nghiệp vụ (tên biến cục bộ, cách tách hàm private): tự quyết, theo quy ước Mục 2.
   - Bất kỳ thứ gì đổi hợp đồng API, CSDL, mã lỗi hay quy tắc nghiệp vụ: **DỪNG**, ghi câu hỏi vào `docs/QUESTIONS.md` (mã Q-xxx, vị trí, các phương án), rồi chuyển sang task khác không phụ thuộc.
5. Không sửa file này. Đề xuất sửa thì ghi vào `docs/QUESTIONS.md`.
6. Cuối mỗi task, ghi một dòng vào `docs/PROGRESS.md`: `T-xx | ngày | xong / chặn | ghi chú`.
7. **Chỉ bắt đầu code một task khi người dùng nói rõ, ví dụ "code T-07".** Trước lệnh đó, không tạo nhánh, không sửa mã. Khi có lệnh, thực hiện đúng Mục 2.1 (tạo nhánh `feature/T-xx-...` từ `dev` mới nhất, rồi làm việc trên nhánh đó).
8. **Không commit trực tiếp lên `dev` hoặc `main`.** Không tự merge. Merge vào `dev` do người phụ trách task làm qua Pull Request sau khi đạt "Xong khi". Agent chỉ merge khi người dùng yêu cầu rõ trong tin nhắn đó.
---
 
## 1. Phạm vi
 
### 1.1 Luồng nghiệp vụ phải chạy trọn
 
Đăng nhập → quản lý hàng hóa → nhập kho theo lô → bán tại POS bằng tiền mặt (hệ thống tự chọn lô FEFO/FIFO và trừ tồn) → xem hóa đơn → tra tồn, xem cảnh báo → Quản lý điều chỉnh tồn có lý do → báo cáo nhập–xuất–tồn và doanh thu.
 
### 1.2 Yêu cầu chức năng được hiện thực
 
| FR | Phần phải làm |
|---|---|
| FR-001 | Tra mã vạch, thêm hàng vào giỏ |
| FR-002 | Giỏ hàng giữ ở frontend; sửa số lượng, xóa dòng |
| FR-003 | Hiển thị lô đề nghị khi tra mã |
| FR-004 | Tính tiền hàng và VAT. **Không** giảm giá |
| FR-006 | Thanh toán tiền mặt, tính tiền thừa |
| FR-008 | Chốt đơn: một giao dịch, khóa dòng, Idempotency-Key |
| FR-009 | **Chỉ** xem hóa đơn trên màn hình. Nút In bằng `window.print()` là tùy chọn |
| FR-011 | Nhập kho theo lô, HSD, lớp nhập, giá vốn |
| FR-012 | Phân bổ FEFO/FIFO |
| FR-013 | **Chỉ** trừ tồn khi bán |
| FR-015 | **Chỉ** Quản lý điều chỉnh tồn trực tiếp, bắt buộc lý do |
| FR-016, FR-017 | Danh sách cảnh báo tồn tối thiểu, cận hạn, hết hạn |
| FR-018 | Tra tồn theo lô; báo cáo nhập–xuất–tồn theo kỳ |
| FR-019 | Báo cáo doanh thu theo ngày (kèm giá vốn, lợi nhuận gộp, vì dữ liệu đã có) |
| FR-021 | Quản lý hàng hóa: thêm, sửa, tìm |
| FR-022 | Đăng nhập, 3 vai trò, chặn tài khoản ngừng hoạt động |
 
### 1.3 TUYỆT ĐỐI KHÔNG LÀM
 
Không viết code, bảng, API hay màn hình cho các mục sau, kể cả "để sẵn":
 
- VietQR, mã giảm giá, khuyến mãi, thành viên, tích điểm.
- Trả hàng, hoàn tồn, chứng từ đảo.
- Kiểm kê, phiên kiểm kê, duyệt hai bước, xuất hủy, cách ly lô.
- **Giữ hàng (stock reservation)**, đơn nháp lưu trên máy chủ, cột `reserved_qty`.
- Xuất XLSX/PDF, nhật ký thao tác (`audit_logs`), quản lý nhà cung cấp, tạo/sửa tài khoản qua API.
- Đa chi nhánh, đa kho, WebHook, message queue, cache (Redis), microservice.
Các giá trị ENUM giữ chỗ trong DDL (ví dụ `VIETQR`, `QUARANTINED`, `RETURN`) **chỉ để khớp thiết kế**. Code không được ghi các giá trị này.
 
### 1.4 Ba kỹ thuật tồn kho bắt buộc
 
| Kỹ thuật | Hiện thực bắt buộc |
|---|---|
| Số còn bán được (ATP) | Hàm duy nhất `InventoryQueryService.calculateSellableQty(productId, businessDate)`. Mọi API cần tồn bán được phải gọi hàm này hoặc dùng cùng điều kiện lọc Mục 6.2 |
| Sổ ghi thay đổi (append-only) | Mọi thay đổi `import_layers.available_qty` ghi đúng một dòng `inventory_ledgers` trong **cùng giao dịch**. `InventoryLedgerRepository` chỉ có thêm và đọc |
| Luật bất biến | Ràng buộc CHECK/UNIQUE ở CSDL (Mục 5) **và** kiểm tra trước ở Service để trả mã lỗi rõ ràng |
 
---
 
## 2. Quy tắc cứng (vi phạm = task không đạt)
 
| Mã | Quy tắc |
|---|---|
| R-01 | Tiền và số lượng dùng `BigDecimal`. Cấm `double` và `float` trong mọi phép tính tiền hoặc tồn. |
| R-02 | Làm tròn tiền: `setScale(0, RoundingMode.HALF_UP)`. Phép chia dùng scale trung gian 10 rồi mới làm tròn. |
| R-03 | Ngày nghiệp vụ lấy từ bean `java.time.Clock` múi `Asia/Ho_Chi_Minh`. Cấm gọi `LocalDate.now()` hoặc `LocalDateTime.now()` không truyền `clock`. |
| R-04 | `spring.jpa.hibernate.ddl-auto=validate`. Lược đồ chỉ thay đổi qua Flyway. Không sửa file Flyway đã commit; thay đổi mới là `V3__...`. |
| R-05 | Luồng gọi: Controller → Service → Repository. Controller không gọi Repository, không chứa logic nghiệp vụ. |
| R-06 | Mỗi API có DTO request/response riêng (Java `record`) trong package `dto`. Không trả Entity ra JSON. |
| R-07 | Phân quyền bằng `@PreAuthorize("hasRole('...')")` ở Controller, đúng ma trận Mục 7.2. |
| R-08 | Mọi lỗi đi qua `GlobalExceptionHandler`, đúng định dạng Mục 7.1, mã lỗi lấy từ enum `ErrorCode` (Mục 8). Không trả stack trace hay câu SQL. |
| R-09 | Thay đổi tồn chỉ trong `@Transactional(rollbackFor = Exception.class)` ở Service, có ghi sổ cái trong cùng giao dịch. |
| R-10 | Khóa lớp nhập bằng `PESSIMISTIC_WRITE`, timeout 3000 ms, theo thứ tự `productId` tăng dần. Hết thời gian chờ thì trả `STOCK_BUSY`. |
| R-11 | Không `ON DELETE CASCADE`. Không có API xóa đơn, phiếu nhập, lớp nhập, sổ cái. |
| R-12 | Tên theo Phụ lục A: bảng và cột `snake_case` số nhiều; lớp `PascalCase`; hàm và biến `camelCase` (hàm bắt đầu bằng động từ; boolean bắt đầu bằng `is`, `has`, `can`); hằng `UPPER_SNAKE_CASE`; JSON `camelCase`; enum chữ hoa. |
| R-13 | Không thêm thư viện ngoài danh sách Mục 3. Cần thêm thì hỏi theo Mục 0.4. |
| R-14 | Không log mật khẩu, token, `password_hash`. |
| R-15 | Test tích hợp dùng MySQL 8.0 thật (Testcontainers hoặc Docker Compose). **Cấm H2**, vì khóa dòng và CHECK chạy khác MySQL. |
| R-16 | Git: mỗi task một nhánh `feature/T-xx-mo-ta-ngan` (Mục 11.0); commit `type(scope): mô tả [FR-xxx]` (hoặc `[T-xx]` nếu task không gắn FR), với type thuộc feat, fix, docs, test, refactor, chore. |
| R-18 | Nhánh `main` chỉ nhận code từ `dev`, và chỉ khi người dùng quyết định phát hành. Không commit trực tiếp lên `main`. |
| R-19 | Nhánh `dev` là nhánh tích hợp. Chỉ nhận code qua Pull Request từ nhánh `feature/T-xx-...`. Không commit trực tiếp lên `dev`. |
| R-20 | Mỗi nhánh `feature/` chỉ có một người phụ trách, đúng với bảng Mục 11.0. Người khác muốn sửa phải báo người phụ trách hoặc người dùng trước. |
| R-17 | Frontend không tự tính tiền hay tồn. Tổng tiền lấy từ `POST /pos/orders/quote`. |
 
---
 
## 3. Công nghệ và cấu hình
 
### 3.1 Phiên bản
 
| Thành phần | Phiên bản / thư viện |
|---|---|
| Backend | Java 17, Spring Boot 3.3.x, Maven Wrapper |
| Starter | spring-boot-starter-web, -data-jpa, -validation, -security |
| CSDL | MySQL 8.0 (InnoDB), `flyway-core` + `flyway-mysql`, `mysql-connector-j` |
| JWT | `io.jsonwebtoken:jjwt-api/impl/jackson` 0.12.x, HS256 |
| Băm mật khẩu | `Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8()` + `org.bouncycastle:bcprov-jdk18on` |
| Tiện ích | Lombok (chỉ `@Getter`, `@Setter`, `@NoArgsConstructor`, `@RequiredArgsConstructor` cho entity và service) |
| Test | JUnit 5, Mockito, AssertJ, Testcontainers MySQL, JaCoCo |
| Frontend | Node 20, React 18, Vite 5, Tailwind CSS 3, react-router-dom 6, axios |
| Hạ tầng | Docker Compose (`mysql:8.0`) |
 
### 3.2 `docker-compose.yml`
 
```yaml
services:
  mysql:
    image: mysql:8.0
    container_name: minimart-mysql
    environment:
      MYSQL_ROOT_PASSWORD: root
      MYSQL_DATABASE: minimart
      MYSQL_USER: minimart
      MYSQL_PASSWORD: minimart
      TZ: Asia/Ho_Chi_Minh
    command: >
      --character-set-server=utf8mb4
      --collation-server=utf8mb4_0900_ai_ci
      --default-time-zone=+07:00
    ports: ["3306:3306"]
    volumes: ["minimart-data:/var/lib/mysql"]
volumes:
  minimart-data:
```
 
### 3.3 `application.yml` (giá trị bắt buộc)
 
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/minimart?connectionTimeZone=Asia/Ho_Chi_Minh&forceConnectionTimeZoneToSession=true&characterEncoding=UTF-8
    username: minimart
    password: minimart
  jpa:
    hibernate.ddl-auto: validate
    open-in-view: false
  jackson:
    time-zone: Asia/Ho_Chi_Minh
    serialization:
      write-dates-as-timestamps: false
    generator:
      write-bigdecimal-as-plain: true
    default-property-inclusion: non_null
  flyway:
    locations: classpath:db/migration
app:
  jwt:
    secret: ${JWT_SECRET:dev-only-secret-change-me-dev-only-secret-32b}
    ttl-seconds: 28800
  store:
    name: "Siêu thị Mini PSE"
    default-expiry-warn-days: 7
  cors:
    allowed-origins: http://localhost:5173
---
spring.config.activate.on-profile: dev,test
spring.flyway.locations: classpath:db/migration,classpath:db/seed
```
 
`main()` gọi `TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"))` trước `SpringApplication.run`.
 
Bean bắt buộc:
 
```java
@Bean
public Clock clock() { return Clock.system(ZoneId.of("Asia/Ho_Chi_Minh")); }
```
 
Test cố định ngày bằng `Clock.fixed(...)`.
 
---
 
## 4. Cấu trúc repo
 
```
minimart/
├─ AGENT_PLAN.md
├─ docker-compose.yml
├─ docs/
│  ├─ PROGRESS.md
│  ├─ QUESTIONS.md
│  ├─ uml/                       # nguồn PlantUML
│  └─ postman/minimart.postman_collection.json
├─ backend/
│  ├─ mvnw, pom.xml
│  └─ src/
│     ├─ main/java/vn/pse/g101/minimart/
│     │  ├─ MinimartApplication.java
│     │  ├─ config/        # ClockConfig, JacksonConfig, CorsConfig, AppProperties
│     │  ├─ security/      # SecurityConfig, JwtService, JwtAuthFilter, CurrentUser
│     │  ├─ controller/    # AuthController, ProductController, ProductLookupController,
│     │  │                 # InventoryController, AdjustmentController, PosOrderController, ReportController
│     │  ├─ dto/           # record request/response, chia thư mục con theo nhóm API
│     │  ├─ exception/     # ErrorCode, BusinessException, GlobalExceptionHandler, ErrorResponse
│     │  ├─ service/       # AuthService, ProductService, InventoryQueryService, ReceiptService,
│     │  │                 # AdjustmentService, PosOrderService, LotAllocator, ReportService, AlertService
│     │  ├─ util/          # MoneyCalculator, VoucherCodeGenerator
│     │  ├─ repository/
│     │  └─ entity/        # 9 entity + enum
│     ├─ main/resources/
│     │  ├─ application.yml
│     │  ├─ db/migration/V1__init_schema.sql
│     │  └─ db/seed/V2__seed_dev_data.sql
│     └─ test/java/vn/pse/g101/minimart/...
└─ frontend/
   ├─ package.json, vite.config.js, tailwind.config.js, .env.example
   └─ src/
      ├─ api/              # httpClient.js + một file mỗi nhóm API
      ├─ auth/             # AuthContext, RequireRole
      ├─ components/       # thành phần dùng chung
      ├─ pages/            # 11 màn hình (Mục 9)
      ├─ utils/format.js   # định dạng tiền, ngày
      └─ main.jsx, App.jsx
```
 
---
 
## 5. Cơ sở dữ liệu
 
### 5.1 `V1__init_schema.sql` (dùng nguyên văn)
 
So với bản đặc tả trước, chỉ `inventory_ledgers` thay đổi: thêm cột `reason`, ràng buộc `ck_ledgers_adjust_reason` và chỉ mục `idx_ledgers_type_time`.
 
```sql
-- V1__init_schema.sql
CREATE TABLE users (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  username      VARCHAR(50)  NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  full_name     VARCHAR(100) NOT NULL,
  role          ENUM('CASHIER','WAREHOUSE','MANAGER') NOT NULL,
  is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  CONSTRAINT uq_users_username UNIQUE (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
 
CREATE TABLE products (
  id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
  sku                 VARCHAR(50)   NOT NULL,
  name                VARCHAR(200)  NOT NULL,
  category            VARCHAR(100)  NULL,
  base_unit           VARCHAR(30)   NOT NULL,
  tax_rate            DECIMAL(5,2)  NOT NULL DEFAULT 0,
  is_tax_inclusive    BOOLEAN       NOT NULL DEFAULT TRUE,
  has_expiry          BOOLEAN       NOT NULL,
  is_discrete         BOOLEAN       NOT NULL DEFAULT TRUE,
  min_stock_threshold DECIMAL(12,3) NULL,          -- NULL = chưa thiết lập, KHÔNG coi là 0
  expiry_warn_days    INT           NULL,          -- NULL = dùng app.store.default-expiry-warn-days
  is_active           BOOLEAN       NOT NULL DEFAULT TRUE,
  created_at          DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at          DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  CONSTRAINT uq_products_sku UNIQUE (sku),
  CONSTRAINT ck_products_tax  CHECK (tax_rate >= 0 AND tax_rate <= 100),
  CONSTRAINT ck_products_min  CHECK (min_stock_threshold IS NULL OR min_stock_threshold >= 0),
  CONSTRAINT ck_products_warn CHECK (expiry_warn_days IS NULL OR expiry_warn_days >= 0),
  INDEX idx_products_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
 
CREATE TABLE product_units (
  id                BIGINT AUTO_INCREMENT PRIMARY KEY,
  product_id        BIGINT        NOT NULL,
  unit_name         VARCHAR(30)   NOT NULL,
  barcode           VARCHAR(50)   NOT NULL,
  conversion_factor DECIMAL(12,3) NOT NULL,        -- số đơn vị cơ sở trong 1 đơn vị bán
  sale_price        DECIMAL(15,2) NOT NULL,
  is_base           BOOLEAN       NOT NULL DEFAULT FALSE,
  is_active         BOOLEAN       NOT NULL DEFAULT TRUE,
  CONSTRAINT uq_product_units_barcode UNIQUE (barcode),
  CONSTRAINT fk_product_units_product FOREIGN KEY (product_id) REFERENCES products(id),
  CONSTRAINT ck_product_units_factor CHECK (conversion_factor > 0),
  CONSTRAINT ck_product_units_price  CHECK (sale_price >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
 
CREATE TABLE inventory_batches (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  product_id  BIGINT      NOT NULL,
  batch_code  VARCHAR(50) NOT NULL,
  mfg_date    DATE        NULL,
  expiry_date DATE        NULL,                    -- NULL khi has_expiry = FALSE
  status      ENUM('ACTIVE','QUARANTINED','LOCKED_STOCKTAKE','EXPIRED') NOT NULL DEFAULT 'ACTIVE',
  created_at  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  CONSTRAINT uq_batches_product_code UNIQUE (product_id, batch_code),
  CONSTRAINT fk_batches_product FOREIGN KEY (product_id) REFERENCES products(id),
  CONSTRAINT ck_batches_dates CHECK (mfg_date IS NULL OR expiry_date IS NULL OR mfg_date <= expiry_date),
  INDEX idx_batches_expiry (expiry_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
 
CREATE TABLE import_layers (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  batch_id      BIGINT        NOT NULL,
  receipt_code  VARCHAR(30)   NOT NULL,
  supplier_name VARCHAR(150)  NULL,
  received_at   DATETIME(3)   NOT NULL,
  unit_cost     DECIMAL(15,2) NOT NULL,            -- giá vốn / 1 đơn vị cơ sở, chưa VAT
  initial_qty   DECIMAL(12,3) NOT NULL,            -- đơn vị cơ sở
  available_qty DECIMAL(12,3) NOT NULL,            -- đơn vị cơ sở
  created_by    BIGINT        NOT NULL,
  created_at    DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  CONSTRAINT fk_layers_batch FOREIGN KEY (batch_id) REFERENCES inventory_batches(id),
  CONSTRAINT fk_layers_user  FOREIGN KEY (created_by) REFERENCES users(id),
  CONSTRAINT ck_layers_cost      CHECK (unit_cost >= 0),
  CONSTRAINT ck_layers_initial   CHECK (initial_qty > 0),
  CONSTRAINT ck_layers_available CHECK (available_qty >= 0),
  INDEX idx_layers_batch (batch_id),
  INDEX idx_layers_receipt (receipt_code),
  INDEX idx_layers_received (received_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
 
CREATE TABLE orders (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_code      VARCHAR(30)   NULL,              -- HD-yyyyMMdd-{id 6 chữ số}, gán sau INSERT
  idempotency_key VARCHAR(64)   NOT NULL,
  request_hash    CHAR(64)      NULL,              -- SHA-256 nội dung giỏ
  cashier_id      BIGINT        NOT NULL,
  business_date   DATE          NOT NULL,
  subtotal        DECIMAL(15,2) NOT NULL,          -- tổng tiền hàng chưa VAT
  discount_amount DECIMAL(15,2) NOT NULL DEFAULT 0,-- luôn 0
  tax_amount      DECIMAL(15,2) NOT NULL,
  total_amount    DECIMAL(15,2) NOT NULL,
  payment_method  ENUM('CASH','VIETQR') NOT NULL,  -- code chỉ ghi CASH
  cash_received   DECIMAL(15,2) NULL,
  change_amount   DECIMAL(15,2) NULL,
  status          ENUM('DRAFT','PENDING_PAYMENT','COMPLETED','CANCELLED','REVERSED') NOT NULL, -- code chỉ ghi COMPLETED
  created_at      DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  CONSTRAINT uq_orders_code UNIQUE (order_code),
  CONSTRAINT uq_orders_idem UNIQUE (idempotency_key),
  CONSTRAINT fk_orders_cashier FOREIGN KEY (cashier_id) REFERENCES users(id),
  INDEX idx_orders_business_date (business_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
 
CREATE TABLE order_items (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id         BIGINT        NOT NULL,
  line_no          INT           NOT NULL,
  product_id       BIGINT        NOT NULL,
  unit_id          BIGINT        NOT NULL,
  quantity         DECIMAL(12,3) NOT NULL,         -- theo đơn vị bán
  base_quantity    DECIMAL(12,3) NOT NULL,         -- quantity × conversion_factor
  unit_price       DECIMAL(15,2) NOT NULL,
  tax_rate         DECIMAL(5,2)  NOT NULL,
  is_tax_inclusive BOOLEAN       NOT NULL,
  line_net         DECIMAL(15,2) NOT NULL,
  tax_amount       DECIMAL(15,2) NOT NULL,
  line_total       DECIMAL(15,2) NOT NULL,
  cost_amount      DECIMAL(15,2) NOT NULL,
  CONSTRAINT uq_items_order_line UNIQUE (order_id, line_no),
  CONSTRAINT fk_items_order   FOREIGN KEY (order_id)   REFERENCES orders(id),
  CONSTRAINT fk_items_product FOREIGN KEY (product_id) REFERENCES products(id),
  CONSTRAINT fk_items_unit    FOREIGN KEY (unit_id)    REFERENCES product_units(id),
  CONSTRAINT ck_items_qty CHECK (quantity > 0 AND base_quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
 
CREATE TABLE order_item_layers (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_item_id   BIGINT        NOT NULL,
  import_layer_id BIGINT        NOT NULL,
  deducted_qty    DECIMAL(12,3) NOT NULL,
  unit_cost       DECIMAL(15,2) NOT NULL,
  CONSTRAINT fk_oil_item  FOREIGN KEY (order_item_id)   REFERENCES order_items(id),
  CONSTRAINT fk_oil_layer FOREIGN KEY (import_layer_id) REFERENCES import_layers(id),
  CONSTRAINT ck_oil_qty CHECK (deducted_qty > 0),
  INDEX idx_oil_layer (import_layer_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
 
CREATE TABLE inventory_ledgers (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  voucher_type    ENUM('RECEIPT','SALE','RETURN','ADJUSTMENT','DISPOSAL','REVERSAL') NOT NULL, -- code chỉ ghi RECEIPT, SALE, ADJUSTMENT
  voucher_code    VARCHAR(30)   NOT NULL,
  import_layer_id BIGINT        NOT NULL,
  qty_change      DECIMAL(12,3) NOT NULL,          -- dương: tăng, âm: giảm
  qty_before      DECIMAL(12,3) NOT NULL,
  qty_after       DECIMAL(12,3) NOT NULL,
  reason          VARCHAR(255)  NULL,              -- bắt buộc với ADJUSTMENT
  created_by      BIGINT        NOT NULL,
  created_at      DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  CONSTRAINT fk_ledgers_layer FOREIGN KEY (import_layer_id) REFERENCES import_layers(id),
  CONSTRAINT fk_ledgers_user  FOREIGN KEY (created_by) REFERENCES users(id),
  CONSTRAINT ck_ledgers_balance CHECK (qty_after = qty_before + qty_change),
  CONSTRAINT ck_ledgers_adjust_reason CHECK (voucher_type <> 'ADJUSTMENT' OR (reason IS NOT NULL AND CHAR_LENGTH(TRIM(reason)) >= 5)),
  INDEX idx_ledgers_layer_time (import_layer_id, created_at),
  INDEX idx_ledgers_voucher (voucher_code),
  INDEX idx_ledgers_type_time (voucher_type, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
```
 
Không tạo thêm bảng nào khác.
 
### 5.2 Ánh xạ entity
 
- Mỗi bảng có một entity cùng tên dạng PascalCase số ít: `User`, `Product`, `ProductUnit`, `InventoryBatch`, `ImportLayer`, `Order`, `OrderItem`, `OrderItemLayer`, `InventoryLedger`.
- Quan hệ `@ManyToOne(fetch = FetchType.LAZY)`. Không dùng `@OneToMany(cascade = ...)` để ghi dữ liệu con; Service tự lưu từng bảng.
- ENUM của MySQL ánh xạ bằng `@Enumerated(EnumType.STRING)`, kèm `@JdbcTypeCode(SqlTypes.ENUM)` hoặc `columnDefinition` khớp với DDL để `validate` không báo lỗi.
- `BOOLEAN` của MySQL là `TINYINT(1)`; entity dùng `boolean`/`Boolean`. Nếu `validate` báo lệch kiểu, sửa ánh xạ entity. **Không sửa DDL.**
### 5.3 Mã chứng từ (`VoucherCodeGenerator`)
 
| Chứng từ | Định dạng | Sinh lúc |
|---|---|---|
| Phiếu nhập | `PN-yyyyMMdd-HHmmssSSS` | Trước INSERT, theo thời điểm ghi sổ. Dùng làm `batch_code` cho hàng không HSD |
| Hóa đơn | `HD-yyyyMMdd-{orders.id đệm 6 chữ số}` | Sau INSERT và `flush`, trong cùng giao dịch. `yyyyMMdd` là ngày nghiệp vụ |
| Điều chỉnh | `DC-yyyyMMdd-HHmmssSSS` | Trước INSERT sổ cái |
 
Thời điểm lấy từ `LocalDateTime.now(clock)`.
 
### 5.4 Seed `V2__seed_dev_data.sql`
 
- Đặt ở `db/seed`, chỉ chạy ở profile `dev` và `test`.
- Mọi ngày tính tương đối theo `D = CURDATE()` trong phiên MySQL `+07:00`.
- Mỗi lớp nhập có đúng **một** dòng `inventory_ledgers` loại `RECEIPT`, với `qty_before = 0`, `qty_change = qty_after = initial_qty`, `created_at = received_at` của lớp. `created_at` bắt buộc như vậy để báo cáo nhập–xuất–tồn tính đúng tồn đầu kỳ.
- `received_at` của seed đặt lúc 08:00:00 của ngày ghi trong bảng.
- `receipt_code` của seed: lớp hàng có HSD dùng `PN-SEED-H{layer id}` (ví dụ lớp 1 là `PN-SEED-H1`); lớp hàng không HSD dùng chính `batch_code` của nó (`PN-SEED-01` … `PN-SEED-04`).
**Tài khoản** (mật khẩu chung `Dev@12345`; hash Argon2 sinh bằng một test tiện ích rồi dán vào seed; không lưu mật khẩu dạng rõ):
 
| id | username | full_name | role | is_active |
|---|---|---|---|---|
| 1 | thungan01 | Thu ngân 01 | CASHIER | TRUE |
| 2 | thungan02 | Thu ngân 02 | CASHIER | TRUE |
| 3 | kho01 | Nhân viên kho 01 | WAREHOUSE | TRUE |
| 4 | quanly01 | Quản lý 01 | MANAGER | TRUE |
| 5 | nghiviec01 | Nghỉ việc 01 | CASHIER | FALSE |
 
**Hàng hóa và đơn vị bán** (`id` của `product_units` theo thứ tự bảng dưới, bắt đầu từ 1):
 
| product id | SKU | Tên | has_expiry | is_discrete | Thuế | min_stock | Đơn vị: unit id · tên · mã vạch · hệ số · giá · is_base |
|---|---|---|---|---|---|---|---|
| 1 | SP001 | Sữa tươi tiệt trùng 180ml | TRUE | TRUE | 8, gồm VAT | 20 | 1 · hộp · 2000000000011 · 1 · 8000 · TRUE; 2 · lốc 4 · 2000000000028 · 4 · 30000; 3 · thùng 48 · 2000000000035 · 48 · 340000 |
| 2 | SP002 | Nước khoáng 500ml | FALSE | TRUE | 10, chưa gồm VAT | 12 | 4 · chai · 2000000000042 · 1 · 5000 · TRUE; 5 · thùng 24 · 2000000000059 · 24 · 110000 |
| 3 | SP003 | Bánh mì gói | TRUE | TRUE | 8, gồm VAT | 10 | 6 · gói · 2000000000066 · 1 · 15000 · TRUE |
| 4 | SP004 | Gạo tẻ | FALSE | FALSE | 5, gồm VAT | NULL | 7 · kg · 2000000000073 · 1 · 22000 · TRUE |
| 5 | SP005 | Kẹo bạc hà (`is_active = FALSE`) | FALSE | TRUE | 8, gồm VAT | NULL | 8 · gói · 2000000000080 · 1 · 2000 · TRUE |
| 6 | SP006 | Sữa chua hộp | TRUE | TRUE | 8, gồm VAT | 6 | 9 · hộp · 2000000000097 · 1 · 7000 · TRUE |
 
`base_unit` bằng tên đơn vị `is_base`. `expiry_warn_days = NULL` cho mọi sản phẩm. `category` tùy chọn.
 
**Lô và lớp nhập** (số lượng theo đơn vị cơ sở; `created_by = 3`):
 
| layer id | SKU | batch_code | expiry_date | received_at | initial = available | unit_cost |
|---|---|---|---|---|---|---|
| 1 | SP001 | L-HETHAN | D − 1 | D − 40 | 10 | 6000 |
| 2 | SP001 | L-HOMNAY | D | D − 30 | 5 | 6000 |
| 3 | SP001 | L-CANHAN | D + 3 | D − 20 | 12 | 6200 |
| 4 | SP001 | L-CANHAN | D + 3 | D − 15 | 8 | 6250 |
| 5 | SP001 | L-XA-A | D + 60 | D − 10 | 48 | 6100 |
| 6 | SP001 | L-XA-B | D + 60 | D − 5 | 24 | 6300 |
| 7 | SP002 | PN-SEED-01 | NULL | D − 30 | 30 | 3500 |
| 8 | SP002 | PN-SEED-02 | NULL | D − 2 | 24 | 3800 |
| 9 | SP003 | L-BM01 | D + 2 | D − 1 | 8 | 11000 |
| 10 | SP004 | PN-SEED-03 | NULL | D − 7 | 50.5 | 17000 |
| 11 | SP005 | PN-SEED-04 | NULL | D − 7 | 10 | 1200 |
 
Lớp 3 và 4 cùng lô `L-CANHAN` (`inventory_batches` có 9 dòng). SP006 không có lô.
 
### 5.5 Kết quả mong đợi trên seed sạch, ngày nghiệp vụ = D
 
Đây là bộ kiểm tra hồi quy. Mọi task liên quan phải giữ đúng cả 10 kết quả.
 
| # | Thao tác | Kết quả |
|---|---|---|
| E-01 | Tồn bán được SP001 | 97 (= 5 + 12 + 8 + 48 + 24); tồn vật lý 107 |
| E-02 | Bán 1 lốc 4 SP001 | Trừ 4 từ lớp 2 (L-HOMNAY); giá vốn 24000 |
| E-03 | Bán 10 hộp SP001 | Trừ 5 từ lớp 2 và 5 từ lớp 3; giá vốn 61000 |
| E-04 | Bán 30 chai SP002 | Trừ hết 30 từ lớp 7; không đụng lớp 8 |
| E-05 | Bán 98 hộp SP001 | 409 `INSUFFICIENT_STOCK`; không có dòng nào được ghi |
| E-06 | `GET /inventory/alerts` | lowStock: SP003, SP006 · nearExpiry: L-HOMNAY, L-CANHAN, L-BM01 · expired: L-HETHAN · thresholdNotSet: SP004 (SP005 không xuất hiện vì ngừng bán) |
| E-07 | Quote giỏ `[{unitId:2,qty:1},{unitId:4,qty:3}]` | subtotal 42778, taxAmount 3722, totalAmount 46500 |
| E-08 | Chốt giỏ E-07 với tiền khách đưa 50000 | changeAmount 3500; giá vốn đơn 34500 |
| E-09 | Báo cáo nhập–xuất–tồn từ D đến D | SP001 opening 107, các cột phát sinh 0, closing 107 |
| E-10 | Quản lý điều chỉnh −3 trên lớp 5, rồi chạy lại E-09 | SP001 adjustOutQty 3, closing 104; lớp 5 còn 45; một dòng sổ cái ADJUSTMENT |
 
---
 
## 6. Quy tắc nghiệp vụ
 
### 6.1 Tính tiền – `util.MoneyCalculator`
 
```
round0(x)  = x.setScale(0, HALF_UP)
lineGross  = round0(unitPrice × quantity)
Nếu isTaxInclusive:
  lineNet   = round0(lineGross × 100 ÷ (100 + taxRate))   // chia với scale 10
  taxAmount = lineGross − lineNet
  lineTotal = lineGross
Ngược lại:
  lineNet   = lineGross
  taxAmount = round0(lineNet × taxRate ÷ 100)
  lineTotal = lineNet + taxAmount
subtotal = Σ lineNet ; taxAmount = Σ taxAmount ; totalAmount = Σ lineTotal
discountAmount = 0 ; changeAmount = cashReceived − totalAmount
Giá vốn mỗi phần phân bổ = (deductedQty × unitCost).setScale(2, HALF_UP)
costAmount của dòng = Σ giá vốn các phần phân bổ
```
 
Ví dụ bắt buộc có trong unit test:
- Lốc 4 sữa, giá 30000, 8% đã gồm VAT → lineNet 27778, tax 2222, lineTotal 30000.
- 3 chai nước, giá 5000, 10% chưa gồm VAT → lineNet 15000, tax 1500, lineTotal 16500.
- Thuế 0% → tax 0.
`quote` và `complete` gọi **cùng** các hàm này.
 
### 6.2 Số còn bán được (ATP) và lớp hợp lệ
 
Một lớp **hợp lệ để bán** khi thỏa cả ba điều kiện:
1. `available_qty > 0`;
2. lô có `status = 'ACTIVE'`;
3. `expiry_date IS NULL` hoặc `expiry_date >= businessDate`. Lô hết hạn đúng ngày D vẫn bán được; từ D + 1 thì bị loại.
Định nghĩa các số tồn:
- `sellableQty(product)` = Σ `available_qty` của các lớp hợp lệ.
- `physicalQty(product)` = Σ `available_qty` của mọi lớp.
Lượng giữ hàng luôn bằng 0 vì hệ thống không giữ hàng.
 
### 6.3 Phân bổ FEFO/FIFO – `service.LotAllocator`
 
- Sắp xếp:
  - `hasExpiry = true` (FEFO): `expiryDate ASC, receivedAt ASC, id ASC`.
  - `hasExpiry = false` (FIFO): `receivedAt ASC, id ASC`.
- Hàm thuần, không truy cập CSDL:
```java
public AllocationResult allocate(List<LayerStock> orderedLayers, BigDecimal requiredBaseQty)
// LayerStock(Long importLayerId, String batchCode, LocalDate expiryDate, BigDecimal availableQty, BigDecimal unitCost)
// AllocationResult(List<AllocationPart> parts, BigDecimal shortfall)
// AllocationPart(Long importLayerId, String batchCode, LocalDate expiryDate, BigDecimal takeQty, BigDecimal unitCost)
```
 
- Lấy lần lượt `take = min(remaining, available)` đến khi `remaining = 0`; hết lớp mà vẫn thiếu thì `shortfall = remaining`.
- Hai dòng cùng sản phẩm trong một giỏ (khác đơn vị bán) phân bổ tuần tự trên **cùng** danh sách lớp. Lượng còn lại trong bộ nhớ đã trừ phần của dòng trước.
Truy vấn khóa (đặt trong `ImportLayerRepository`):
 
```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000"))
@Query("""
    select l from ImportLayer l join fetch l.batch b
    where b.product.id = :productId and l.availableQty > 0
      and b.status = :active
      and (b.expiryDate is null or b.expiryDate >= :businessDate)
    order by b.expiryDate asc, l.receivedAt asc, l.id asc""")
List<ImportLayer> lockFefo(Long productId, BatchStatus active, LocalDate businessDate);
// lockFifo: cùng điều kiện, order by l.receivedAt asc, l.id asc
// Tra mã (API 3), quote (API 12), tra tồn (API 9) dùng truy vấn tương tự KHÔNG có @Lock
```
 
Nếu `lock.timeout` không có hiệu lực với MySQL, đặt thêm `SET SESSION innodb_lock_wait_timeout = 3` trong giao dịch. Bắt `PessimisticLockException`, `LockTimeoutException` và `CannotAcquireLockException`, rồi chuyển thành `STOCK_BUSY`.
 
### 6.4 Chốt đơn – `PosOrderService.complete(idemKey, request)`
 
Một phương thức `@Transactional(rollbackFor = Exception.class)`:
 
1. Tìm `orders` theo `idempotency_key`. Nếu đã có: trả hóa đơn đó, HTTP 200, header `Idempotent-Replayed: true`.
2. Kiểm tra đầu vào theo bảng lỗi của API 13; tải đơn vị và sản phẩm.
3. Quy đổi `baseQuantity = quantity × conversionFactor`. Hàng đếm rời mà `baseQuantity` có phần lẻ thì `QTY_INVALID`.
4. Tính tiền (6.1). Khác `expectedTotal` thì `PRICE_CHANGED`, `details` chứa `newTotal`. `cashReceived < totalAmount` thì `CASH_NOT_ENOUGH`.
5. Lấy các `productId` trong giỏ, **sắp tăng dần**, khóa lớp của từng sản phẩm theo thứ tự đó (6.3).
6. Phân bổ từng dòng. Gom mọi dòng thiếu rồi ném **một** `INSUFFICIENT_STOCK`; `details` liệt kê `unitId`, `requestedBaseQty`, `availableBaseQty`.
7. INSERT `orders` (`status = COMPLETED`, `payment_method = CASH`, `business_date` = ngày nghiệp vụ, `request_hash` = SHA-256 của giỏ đã chuẩn hóa) → `flush` → gán `order_code`.
8. Với từng dòng: INSERT `order_items` (kèm `cost_amount`). Với từng phần phân bổ: INSERT `order_item_layers`, giảm `available_qty`, ghi sổ cái `SALE` (`qty_change` âm, `voucher_code = order_code`).
9. Trả 201.
Hai request cùng khóa đến đồng thời: request sau vi phạm `uq_orders_idem`. Bắt `DataIntegrityViolationException` **ngoài** giao dịch (ở Controller hoặc một lớp bọc không transactional), đọc lại đơn theo khóa, rồi trả như bước 1.
 
### 6.5 Nhập kho – `ReceiptService.createReceipt`
 
Một giao dịch cho cả phiếu; chỉ cần một dòng sai là không ghi dòng nào. Kiểm tra toàn bộ dòng trước, gom lỗi vào `details`.
 
Với mỗi dòng:
- `unitId` phải thuộc `productId`.
- `baseQuantity = quantity × conversionFactor`. Hàng đếm rời thì `baseQuantity` phải nguyên.
- `unitCostBase = unitCost ÷ conversionFactor`, làm tròn 2 chữ số theo HALF_UP.
- Hàng có HSD:
  - Bắt buộc `batchCode` và `expiryDate`; `expiryDate >= businessDate`; `mfgDate <= expiryDate`.
  - Nếu `(productId, batchCode)` đã có: `expiryDate` phải trùng với lô cũ (khóa lô bằng `PESSIMISTIC_WRITE` rồi kiểm lại), và dùng lại lô đó. Chưa có thì tạo lô mới.
- Hàng không HSD: bỏ qua `batchCode` và các ngày nếu có gửi lên. Lô có `batch_code = receiptCode`, `expiry_date = NULL`; các dòng cùng sản phẩm trong phiếu dùng chung lô này.
- Tạo lớp với `initial_qty = available_qty = baseQuantity`, rồi ghi sổ cái `RECEIPT` (`qty_before = 0`).
- `receivedAt` không gửi lên thì lấy `now(clock)`.
- Nhập hàng cận hạn vẫn được; response thêm `warnings: [{lineNo, reason: "NEAR_EXPIRY"}]`.
Hai phiếu đồng thời tạo cùng `(productId, batchCode)`: request sau vi phạm `uq_batches_product_code`. Bắt lỗi này và trả `RECEIPT_INVALID` với `reason = BATCH_CONFLICT_RETRY`. Không thử lại tự động.
 
### 6.6 Điều chỉnh tồn – `AdjustmentService.adjust` (Quản lý)
 
Một giao dịch:
 
1. `reason` sau khi `trim` phải có từ 5 đến 255 ký tự; sai thì `VALIDATION_ERROR`.
2. `qtyChange ≠ 0`. Hàng đếm rời thì `qtyChange` phải nguyên. Sai thì `QTY_INVALID`.
3. Khóa lớp theo id (`PESSIMISTIC_WRITE`, 3000 ms). Không có lớp thì `LAYER_NOT_FOUND`; hết thời gian chờ thì `STOCK_BUSY`.
4. `available_qty + qtyChange < 0` thì `ADJUST_EXCEEDS_STOCK`.
5. Cập nhật `available_qty`, ghi một dòng sổ cái `ADJUSTMENT` (`reason`, `voucher_code` dạng `DC-...`).
Cho phép điều chỉnh trên lớp thuộc lô đã hết hạn. Đây là cách duy nhất để loại hàng hết hạn khỏi tồn, vì xuất hủy không hiện thực. Không có Idempotency-Key cho API này; frontend khóa nút Gửi trong lúc chờ phản hồi.
 
### 6.7 Cảnh báo – `AlertService`
 
Tính trực tiếp mỗi lần gọi, không lưu bảng. Chỉ xét sản phẩm `is_active = TRUE`.
 
- `lowStock`: `min_stock_threshold IS NOT NULL` và `sellableQty ≤ min_stock_threshold`.
- `nearExpiry`: lô còn tồn (`Σ available_qty > 0`) và `0 ≤ daysToExpiry ≤ warnDays`, với `warnDays = expiry_warn_days ?? app.store.default-expiry-warn-days`.
- `expired`: lô còn tồn và `daysToExpiry < 0`.
- `thresholdNotSet`: `min_stock_threshold IS NULL`.
- `daysToExpiry = expiry_date − businessDate` (số ngày, có thể âm).
- Sắp xếp: `lowStock` theo `sellableQty` tăng dần; các danh sách theo lô sắp theo `daysToExpiry` tăng dần.
### 6.8 Báo cáo – `ReportService`
 
Khoảng thời gian `[fromTs, toTs)` với `fromTs = from 00:00:00` và `toTs = (to + 1 ngày) 00:00:00`, giờ Việt Nam.
 
**Nhập–xuất–tồn** (API 16), một dòng mỗi sản phẩm có ít nhất một dòng sổ cái trước `toTs`, sắp theo SKU:
 
```sql
SELECT p.id, p.sku, p.name, p.base_unit,
  SUM(CASE WHEN l.created_at < :fromTs THEN l.qty_change ELSE 0 END) AS opening_qty,
  SUM(CASE WHEN l.created_at >= :fromTs AND l.voucher_type = 'RECEIPT' THEN l.qty_change ELSE 0 END) AS receipt_qty,
  -SUM(CASE WHEN l.created_at >= :fromTs AND l.voucher_type = 'SALE' THEN l.qty_change ELSE 0 END) AS sale_qty,
  SUM(CASE WHEN l.created_at >= :fromTs AND l.voucher_type = 'ADJUSTMENT' AND l.qty_change > 0 THEN l.qty_change ELSE 0 END) AS adjust_in_qty,
  -SUM(CASE WHEN l.created_at >= :fromTs AND l.voucher_type = 'ADJUSTMENT' AND l.qty_change < 0 THEN l.qty_change ELSE 0 END) AS adjust_out_qty
FROM inventory_ledgers l
JOIN import_layers il    ON il.id = l.import_layer_id
JOIN inventory_batches b ON b.id = il.batch_id
JOIN products p          ON p.id = b.product_id
WHERE l.created_at < :toTs
GROUP BY p.id, p.sku, p.name, p.base_unit
ORDER BY p.sku;
```
 
`closingQty = opening + receipt − sale + adjustIn − adjustOut`, tính trong Service.
 
**Bất biến đối soát:** khi `to = hôm nay`, `closingQty` của mỗi sản phẩm phải bằng `physicalQty` của sản phẩm đó.
 
**Doanh thu** (API 15): chỉ tính đơn `COMPLETED`, theo `business_date`, gồm cả hai đầu khoảng. `netRevenue = Σ line_net`, `taxAmount = Σ tax_amount`, `grossSales = Σ line_total`, `costOfGoods = Σ cost_amount`, `grossProfit = netRevenue − costOfGoods`. Ngày không có đơn vẫn có dòng với giá trị 0.
 
Kiểm tra khoảng ngày cho cả hai API: `from > to`, sai định dạng, hoặc khoảng dài hơn 93 ngày thì `DATE_RANGE_INVALID`.
 
---
 
## 7. Hợp đồng API
 
### 7.1 Quy ước chung
 
- Base URL: `http://localhost:8080/api/v1`.
- Xác thực: header `Authorization: Bearer <JWT>`, bắt buộc với mọi API trừ `POST /auth/login`. JWT ký HS256 gồm `sub = username`, `uid`, `role`, `exp`; thời hạn 8 giờ.
- JSON: tên trường camelCase; tiền là số nguyên VND đã làm tròn; số lượng tối đa 3 chữ số thập phân; ngày dạng `yyyy-MM-dd`; thời điểm ISO 8601 có `+07:00`.
- Không trả trường có giá trị `null`, trừ các trường ghi rõ trong ví dụ (`expiryDate`, `daysToExpiry` của hàng không HSD, `minStockThreshold`).
- HTTP: 200/201 thành công; 400 thiếu header hoặc JSON sai cú pháp; 401 không có hoặc sai token; 403 sai vai trò; 404 không tìm thấy; 409 xung đột; 422 vi phạm quy tắc.
Định dạng lỗi chung:
 
```json
{
  "code": "INSUFFICIENT_STOCK",
  "message": "Không đủ tồn bán hợp lệ",
  "details": [{ "unitId": 2, "requestedBaseQty": 392, "availableBaseQty": 97 }],
  "path": "/api/v1/pos/orders/complete",
  "timestamp": "2026-12-01T14:41:00.123+07:00"
}
```
 
`details` là mảng, có thể rỗng. Với `VALIDATION_ERROR`, mỗi phần tử có dạng `{ "field": "...", "reason": "..." }`.
 
### 7.2 Danh mục 16 API và phân quyền
 
C = CASHIER, W = WAREHOUSE, M = MANAGER. Vai trò không có trong cột "Được gọi" phải nhận 403 `FORBIDDEN`.
 
| # | Phương thức và đường dẫn | Controller | Được gọi | FR |
|---|---|---|---|---|
| 1 | POST /auth/login | AuthController | không cần token | FR-022 |
| 2 | GET /auth/me | AuthController | C, W, M | FR-022 |
| 3 | GET /products/lookup?barcode=&quantity= | ProductLookupController | C, W, M | FR-001, FR-003 |
| 4 | GET /products?keyword=&page=0&size=20&includeInactive= | ProductController | C, W, M | FR-021 |
| 5 | GET /products/{id} | ProductController | C, W, M | FR-021 |
| 6 | POST /products | ProductController | M | FR-021 |
| 7 | PUT /products/{id} | ProductController | M | FR-021 |
| 8 | POST /inventory/receipts | InventoryController | W, M | FR-011 |
| 9 | GET /inventory/stock?productId=&keyword=&includeEmpty= | InventoryController | W, M | FR-018 |
| 10 | GET /inventory/alerts | InventoryController | W, M | FR-016, FR-017 |
| 11 | POST /inventory/adjustments | AdjustmentController | M | FR-015 |
| 12 | POST /pos/orders/quote | PosOrderController | C | FR-002, FR-003, FR-004 |
| 13 | POST /pos/orders/complete | PosOrderController | C | FR-006, FR-008, FR-012, FR-013 |
| 14 | GET /pos/orders/{id}/receipt | PosOrderController | C, M | FR-009 |
| 15 | GET /reports/revenue?from=&to= | ReportController | M | FR-019 |
| 16 | GET /reports/stock-movement?from=&to= | ReportController | W, M | FR-018 |
 
Tài khoản `is_active = FALSE` không đăng nhập được (403 `AUTH_USER_INACTIVE`). Token đã cấp trước đó vẫn dùng được đến khi hết hạn.
 
### 7.3 Chi tiết từng API
 
#### API 1 – POST /auth/login
 
```json
// Request
{ "username": "thungan01", "password": "Dev@12345" }
// 200
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 28800,
  "user": { "id": 1, "username": "thungan01", "fullName": "Thu ngân 01", "role": "CASHIER" }
}
```
 
Lỗi: 401 `AUTH_INVALID_CREDENTIALS` (không nói sai tên hay sai mật khẩu); 403 `AUTH_USER_INACTIVE`; 422 `VALIDATION_ERROR` khi thiếu trường.
 
#### API 2 – GET /auth/me
 
Trả về đối tượng `user` giống API 1.
 
#### API 3 – GET /products/lookup?barcode={barcode}&quantity={quantity}
 
`quantity` tính theo đơn vị bán, mặc định 1. Chỉ lấy đơn vị có `is_active = TRUE`. API không khóa dòng và không giữ tồn.
 
```json
// GET /api/v1/products/lookup?barcode=2000000000028&quantity=1  → 200
{
  "productId": 1, "sku": "SP001", "name": "Sữa tươi tiệt trùng 180ml", "baseUnit": "hộp",
  "hasExpiry": true, "isDiscrete": true, "taxRate": 8.00, "isTaxInclusive": true,
  "unit": { "unitId": 2, "unitName": "lốc 4", "barcode": "2000000000028", "conversionFactor": 4, "salePrice": 30000 },
  "sellableBaseQty": 97,
  "suggestedLots": [
    { "importLayerId": 2, "batchCode": "L-HOMNAY", "expiryDate": "2026-12-01", "nearExpiry": true, "baseQty": 4 }
  ],
  "enoughStock": true
}
```
 
Lỗi: 404 `PRODUCT_NOT_FOUND`; 422 `PRODUCT_INACTIVE` (sản phẩm hoặc đơn vị ngừng bán); 422 `QTY_INVALID` (`quantity ≤ 0`, hoặc ra số lẻ với hàng đếm rời). Thiếu tồn **không** là lỗi: trả `enoughStock: false`.
 
#### API 4 – GET /products
 
Tìm theo tên hoặc SKU (`LIKE %keyword%`, không phân biệt dấu nhờ collation). `includeInactive=true` chỉ có tác dụng với Quản lý.
 
```json
{
  "items": [
    { "productId": 1, "sku": "SP001", "name": "Sữa tươi tiệt trùng 180ml", "baseUnit": "hộp", "isActive": true,
      "units": [ { "unitId": 1, "unitName": "hộp", "barcode": "2000000000011", "conversionFactor": 1,
                   "salePrice": 8000, "isBase": true, "isActive": true } ] }
  ],
  "page": 0, "size": 20, "totalItems": 1
}
```
 
#### API 5 – GET /products/{id}
 
Trả đủ các trường như body của API 6, thêm `productId`, `isActive`, `createdAt`, `updatedAt`, `hasLayers`, và `unitId`, `hasSales` của từng đơn vị. Lỗi: 404 `PRODUCT_NOT_FOUND`.
 
#### API 6 – POST /products (Quản lý)
 
```json
{
  "sku": "SP007", "name": "Trà xanh đóng chai 350ml", "category": "Đồ uống", "baseUnit": "chai",
  "taxRate": 10.00, "isTaxInclusive": true, "hasExpiry": true, "isDiscrete": true,
  "minStockThreshold": 12, "expiryWarnDays": null,
  "units": [
    { "unitName": "chai", "barcode": "2000000000103", "conversionFactor": 1, "salePrice": 10000, "isBase": true },
    { "unitName": "thùng 24", "barcode": "2000000000110", "conversionFactor": 24, "salePrice": 220000, "isBase": false }
  ]
}
// 201: giống API 5
```
 
Quy tắc:
- SKU và mã vạch là duy nhất.
- Có đúng một đơn vị `isBase = true`, và đơn vị đó có `conversionFactor = 1`.
- `conversionFactor > 0`; `salePrice ≥ 0`; `taxRate` trong khoảng 0–100. Hàng đếm rời thì `conversionFactor` phải nguyên.
- `minStockThreshold = null` giữ nguyên là null.
Lỗi: 409 `SKU_DUPLICATE`; 409 `BARCODE_DUPLICATE`; 422 `VALIDATION_ERROR` (liệt kê từng trường sai).
 
#### API 7 – PUT /products/{id} (Quản lý)
 
Body giống API 6, thêm `isActive`. Với từng phần tử trong `units`:
- có `unitId`: cập nhật đơn vị đó;
- không có `unitId`: thêm đơn vị mới.
Không xóa đơn vị; muốn ngừng dùng thì đặt `isActive = false`.
 
Trường bị khóa (sửa thì 422 `FIELD_LOCKED`, `details` ghi tên trường):
- `sku`, `baseUnit`, `hasExpiry`, `isDiscrete` khi sản phẩm đã có lớp nhập;
- `conversionFactor` của đơn vị đã từng xuất hiện trong `order_items`.
Lỗi khác: 404 `PRODUCT_NOT_FOUND`; 409 `SKU_DUPLICATE`; 409 `BARCODE_DUPLICATE`; 422 `VALIDATION_ERROR`.
 
#### API 8 – POST /inventory/receipts (Kho, Quản lý)
 
```json
// Request
{
  "supplierName": "Công ty Phân phối A",
  "receivedAt": "2026-12-01T09:00:00+07:00",
  "lines": [
    { "productId": 1, "unitId": 3, "quantity": 2, "unitCost": 290000,
      "batchCode": "L-2612", "mfgDate": "2026-11-20", "expiryDate": "2027-02-20" },
    { "productId": 2, "unitId": 5, "quantity": 1, "unitCost": 84000 }
  ]
}
// 201
{
  "receiptCode": "PN-20261201-090000123",
  "receivedAt": "2026-12-01T09:00:00.000+07:00",
  "lines": [
    { "lineNo": 1, "productId": 1, "batchId": 10, "batchCode": "L-2612", "expiryDate": "2027-02-20",
      "importLayerId": 12, "baseQuantity": 96, "unitCostBase": 6041.67 },
    { "lineNo": 2, "productId": 2, "batchId": 11, "batchCode": "PN-20261201-090000123", "expiryDate": null,
      "importLayerId": 13, "baseQuantity": 24, "unitCostBase": 3500.00 }
  ],
  "warnings": []
}
```
 
Lỗi: 422 `RECEIPT_INVALID`, `details` là mảng `{ "lineNo", "field", "reason" }`. Các giá trị `reason`:
- `LINES_EMPTY`, `PRODUCT_NOT_FOUND`, `UNIT_NOT_OF_PRODUCT`;
- `QTY_NOT_POSITIVE`, `QTY_FRACTIONAL`, `COST_NEGATIVE`;
- `BATCH_REQUIRED`, `EXPIRY_REQUIRED`, `EXPIRY_PASSED`, `MFG_AFTER_EXPIRY`;
- `BATCH_EXPIRY_MISMATCH`, `BATCH_CONFLICT_RETRY`.
#### API 9 – GET /inventory/stock (Kho, Quản lý)
 
Lọc theo `productId` hoặc `keyword` (cả hai đều không bắt buộc). Mặc định chỉ trả lớp còn tồn; `includeEmpty=true` thì trả cả lớp đã hết. Các lô xếp đúng thứ tự FEFO hoặc FIFO.
 
```json
[
  {
    "productId": 1, "sku": "SP001", "name": "Sữa tươi tiệt trùng 180ml", "baseUnit": "hộp",
    "isDiscrete": true, "physicalQty": 107, "sellableQty": 97, "minStockThreshold": 20,
    "batches": [
      { "batchId": 1, "batchCode": "L-HETHAN", "expiryDate": "2026-11-30", "status": "ACTIVE",
        "daysToExpiry": -1, "sellable": false,
        "layers": [ { "importLayerId": 1, "receiptCode": "PN-SEED-H1", "receivedAt": "2026-10-22T08:00:00.000+07:00",
                      "unitCost": 6000, "initialQty": 10, "availableQty": 10 } ] }
    ]
  }
]
```
 
#### API 10 – GET /inventory/alerts (Kho, Quản lý)
 
```json
{
  "businessDate": "2026-12-01",
  "lowStock": [ { "productId": 3, "sku": "SP003", "name": "Bánh mì gói", "sellableQty": 8, "minStockThreshold": 10 } ],
  "nearExpiry": [ { "productId": 1, "sku": "SP001", "batchId": 2, "batchCode": "L-HOMNAY",
                   "expiryDate": "2026-12-01", "daysToExpiry": 0, "qty": 5, "warnDays": 7 } ],
  "expired": [ { "productId": 1, "sku": "SP001", "batchId": 1, "batchCode": "L-HETHAN",
                "expiryDate": "2026-11-30", "daysToExpiry": -1, "qty": 10 } ],
  "thresholdNotSet": [ { "productId": 4, "sku": "SP004", "name": "Gạo tẻ" } ]
}
```
 
#### API 11 – POST /inventory/adjustments (Quản lý)
 
```json
// Request
{ "importLayerId": 5, "qtyChange": -3, "reason": "Hàng vỡ khi kiểm kệ" }
// 201
{
  "voucherCode": "DC-20261202-143015123",
  "importLayerId": 5, "productId": 1, "sku": "SP001", "batchCode": "L-XA-A",
  "qtyBefore": 48, "qtyChange": -3, "qtyAfter": 45,
  "reason": "Hàng vỡ khi kiểm kệ",
  "createdBy": { "id": 4, "fullName": "Quản lý 01" },
  "createdAt": "2026-12-02T14:30:15.123+07:00"
}
```
 
Lỗi:
- 422 `VALIDATION_ERROR`: thiếu trường, hoặc `reason` sau `trim` không trong khoảng 5–255 ký tự.
- 422 `QTY_INVALID`: `qtyChange = 0`, hoặc số lẻ với hàng đếm rời.
- 404 `LAYER_NOT_FOUND`.
- 409 `ADJUST_EXCEEDS_STOCK`: `details` có `availableQty` và `qtyChange`.
- 409 `STOCK_BUSY`.
#### API 12 – POST /pos/orders/quote (Thu ngân)
 
Request giống API 13 nhưng chỉ cần `items`; không cần header Idempotency-Key. API không ghi dữ liệu và không khóa dòng.
 
Response giống API 13 nhưng không có `orderId`, `orderCode`, `businessDate`, `createdAt`, `cashier`, `cashReceived`, `changeAmount`. Mỗi dòng có thêm `enoughStock`, và `lots` là lô đề nghị dự kiến. Thiếu tồn không trả lỗi: dòng đó có `enoughStock: false`.
 
Lỗi: `CART_EMPTY`, `QTY_INVALID`, `DUPLICATE_LINE`, `UNIT_NOT_FOUND`, `PRODUCT_INACTIVE`.
 
#### API 13 – POST /pos/orders/complete (Thu ngân)
 
Header bắt buộc: `Idempotency-Key: <UUID v4>`.
 
```json
// Request
{ "paymentMethod": "CASH", "cashReceived": 50000, "expectedTotal": 46500,
  "items": [ { "unitId": 2, "quantity": 1 }, { "unitId": 4, "quantity": 3 } ] }
 
// 201 (lần đầu) | 200 + header Idempotent-Replayed: true (gửi lại cùng khóa)
{
  "orderId": 1, "orderCode": "HD-20261201-000001",
  "businessDate": "2026-12-01", "createdAt": "2026-12-01T10:15:30.120+07:00",
  "cashier": { "id": 1, "fullName": "Thu ngân 01" },
  "paymentMethod": "CASH",
  "items": [
    { "lineNo": 1, "productId": 1, "sku": "SP001", "productName": "Sữa tươi tiệt trùng 180ml",
      "unitId": 2, "unitName": "lốc 4", "quantity": 1, "baseQuantity": 4,
      "unitPrice": 30000, "taxRate": 8.00, "isTaxInclusive": true,
      "lineNet": 27778, "taxAmount": 2222, "lineTotal": 30000,
      "lots": [ { "importLayerId": 2, "batchCode": "L-HOMNAY", "expiryDate": "2026-12-01", "baseQty": 4 } ] },
    { "lineNo": 2, "productId": 2, "sku": "SP002", "productName": "Nước khoáng 500ml",
      "unitId": 4, "unitName": "chai", "quantity": 3, "baseQuantity": 3,
      "unitPrice": 5000, "taxRate": 10.00, "isTaxInclusive": false,
      "lineNet": 15000, "taxAmount": 1500, "lineTotal": 16500,
      "lots": [ { "importLayerId": 7, "batchCode": "PN-SEED-01", "expiryDate": null, "baseQty": 3 } ] }
  ],
  "subtotal": 42778, "discountAmount": 0, "taxAmount": 3722, "totalAmount": 46500,
  "cashReceived": 50000, "changeAmount": 3500
}
```
 
Response **không** chứa giá vốn.
 
| HTTP | Mã | Khi nào |
|---|---|---|
| 400 | IDEMPOTENCY_KEY_MISSING | Thiếu header hoặc không phải UUID |
| 422 | CART_EMPTY | Giỏ rỗng |
| 422 | QTY_INVALID | `quantity ≤ 0`, hoặc ra số lẻ với hàng đếm rời |
| 422 | DUPLICATE_LINE | Trùng `unitId` trong giỏ |
| 404 | UNIT_NOT_FOUND | Không có đơn vị bán |
| 422 | PRODUCT_INACTIVE | Sản phẩm hoặc đơn vị ngừng bán |
| 422 | PAYMENT_METHOD_UNSUPPORTED | `paymentMethod ≠ CASH` |
| 422 | PRICE_CHANGED | Tổng server khác `expectedTotal`; `details: [{ "newTotal": ... }]` |
| 422 | CASH_NOT_ENOUGH | `cashReceived < totalAmount` |
| 409 | INSUFFICIENT_STOCK | Thiếu tồn bán được |
| 409 | STOCK_BUSY | Chờ khóa quá 3 giây |
 
`IDEMPOTENCY_KEY_REUSED` **không làm**: cùng khóa luôn trả hóa đơn cũ.
 
#### API 14 – GET /pos/orders/{id}/receipt (Thu ngân, Quản lý)
 
Trả đúng cấu trúc response của API 13, thêm `storeName` (từ `app.store.name`) và `printedAt` (thời điểm gọi). Lỗi: 404 `ORDER_NOT_FOUND`.
 
#### API 15 – GET /reports/revenue?from=&to= (Quản lý)
 
```json
{
  "from": "2026-12-01", "to": "2026-12-07", "orderCount": 1,
  "netRevenue": 42778, "taxAmount": 3722, "grossSales": 46500,
  "costOfGoods": 34500, "grossProfit": 8278,
  "days": [ { "date": "2026-12-01", "orderCount": 1, "netRevenue": 42778, "costOfGoods": 34500, "grossProfit": 8278 } ]
}
```
 
`days` có đủ mọi ngày trong khoảng. Lỗi: 422 `DATE_RANGE_INVALID`.
 
#### API 16 – GET /reports/stock-movement?from=&to= (Kho, Quản lý)
 
```json
{
  "from": "2026-12-01", "to": "2026-12-31",
  "rows": [
    { "productId": 1, "sku": "SP001", "name": "Sữa tươi tiệt trùng 180ml", "baseUnit": "hộp",
      "openingQty": 100, "receiptQty": 48, "saleQty": 20, "adjustInQty": 0, "adjustOutQty": 3, "closingQty": 125 }
  ]
}
```
 
Lỗi: 422 `DATE_RANGE_INVALID`.
 
---
 
## 8. Enum `ErrorCode`
 
Đặt trong package `exception`. Mỗi hằng có HTTP status và câu thông báo mặc định tiếng Việt, đúng như bảng dưới.
 
| Mã | HTTP | Thông báo mặc định |
|---|---|---|
| VALIDATION_ERROR | 422 | Dữ liệu không hợp lệ |
| MALFORMED_REQUEST | 400 | Yêu cầu sai định dạng |
| AUTH_UNAUTHORIZED | 401 | Phiên đăng nhập không hợp lệ hoặc đã hết hạn |
| AUTH_INVALID_CREDENTIALS | 401 | Tên đăng nhập hoặc mật khẩu không đúng |
| AUTH_USER_INACTIVE | 403 | Tài khoản đã bị khóa |
| FORBIDDEN | 403 | Bạn không có quyền thực hiện thao tác này |
| PRODUCT_NOT_FOUND | 404 | Không tìm thấy sản phẩm |
| PRODUCT_INACTIVE | 422 | Sản phẩm đã ngừng bán |
| SKU_DUPLICATE | 409 | Mã SKU đã tồn tại |
| BARCODE_DUPLICATE | 409 | Mã vạch đã được dùng |
| FIELD_LOCKED | 422 | Không được đổi trường này khi đã có phát sinh |
| RECEIPT_INVALID | 422 | Phiếu nhập có dòng không hợp lệ |
| UNIT_NOT_FOUND | 404 | Không tìm thấy đơn vị bán |
| CART_EMPTY | 422 | Giỏ hàng trống |
| QTY_INVALID | 422 | Số lượng không hợp lệ |
| DUPLICATE_LINE | 422 | Một đơn vị bán xuất hiện hai lần trong giỏ |
| PAYMENT_METHOD_UNSUPPORTED | 422 | Phương thức thanh toán chưa được hỗ trợ |
| PRICE_CHANGED | 422 | Giá đã thay đổi, vui lòng xác nhận lại tổng tiền |
| CASH_NOT_ENOUGH | 422 | Tiền khách đưa chưa đủ |
| INSUFFICIENT_STOCK | 409 | Không đủ tồn bán hợp lệ |
| STOCK_BUSY | 409 | Hệ thống đang xử lý giao dịch khác, vui lòng gửi lại |
| IDEMPOTENCY_KEY_MISSING | 400 | Thiếu mã yêu cầu hoàn tất |
| ORDER_NOT_FOUND | 404 | Không tìm thấy hóa đơn |
| LAYER_NOT_FOUND | 404 | Không tìm thấy lớp nhập |
| ADJUST_EXCEEDS_STOCK | 409 | Lượng giảm vượt tồn hiện có của lớp nhập |
| DATE_RANGE_INVALID | 422 | Khoảng ngày không hợp lệ |
| INTERNAL_ERROR | 500 | Lỗi hệ thống, vui lòng thử lại |
 
Không thêm mã lỗi mới nếu chưa hỏi theo Mục 0.4. Với `INTERNAL_ERROR`, ghi đủ stack trace vào log phía server.
 
---
 
## 9. Frontend – 11 màn hình
 
### 9.1 Chung
 
- `src/api/httpClient.js`: axios, `baseURL = import.meta.env.VITE_API_BASE_URL`; tự gắn token. Lỗi 401 thì xóa token và chuyển về `/login`. Lỗi khác thì chuẩn hóa thành `{ code, message, details }`.
- Token lưu trong `sessionStorage`, bọc `try/catch`.
- `RequireRole` chặn route theo vai trò. Menu chỉ hiện mục được phép, nhưng Backend vẫn là nơi kiểm tra quyền.
- `utils/format.js`: tiền định dạng `46.500 đ`; ngày hiển thị `dd/MM/yyyy`, gửi lên API theo `yyyy-MM-dd`.
- Mỗi màn hình có đủ 3 trạng thái: đang tải; rỗng ("Không có dữ liệu"); lỗi (hiện `message` của API).
- Chế độ giả lập: `VITE_USE_MOCK=true` thì `src/api/*` trả JSON mẫu của Mục 7.3.
### 9.2 Danh sách
 
| # | Route | Màn hình | Vai trò | API | Hành vi bắt buộc |
|---|---|---|---|---|---|
| 1 | /login | Đăng nhập | tất cả | 1, 2 | Sau khi đăng nhập, chuyển theo vai trò: C → /pos, W → /inventory/stock, M → /products |
| 2 | /pos | Bán hàng POS | C | 3, 4, 12, 13 | Xem Mục 9.3 |
| 3 | /pos/orders/:id | Hóa đơn | C, M | 14 | Hiển thị đủ trường; nút In gọi `window.print()` với CSS `@page { size: 80mm auto }` |
| 4 | /inventory/receipts/new | Nhập kho | W, M | 4, 8 | Bảng dòng thêm/xóa được; ẩn ô lô và ngày khi sản phẩm không HSD; tô đỏ dòng lỗi theo `details[].lineNo`; hiện `warnings` |
| 5 | /inventory/stock | Tồn kho | W, M | 4, 9 | Hiển thị `physicalQty` và `sellableQty`; lô hết hạn tô xám; nút "Điều chỉnh" trên mỗi lớp, chỉ Quản lý thấy |
| 6 | /inventory/alerts | Cảnh báo | W, M | 10 | Các tab: Thiếu hàng, Cận hạn, Hết hạn, Chưa thiết lập ngưỡng |
| 7 | (hộp thoại trên màn 5) | Điều chỉnh tồn | M | 11 | Chọn Tăng/Giảm, nhập số lượng và lý do; xem trước tồn sau điều chỉnh; khóa nút Gửi khi đang gửi; thành công thì tải lại màn 5 |
| 8 | /products | Danh sách sản phẩm | C, W, M | 4 | Tìm kiếm, phân trang; Quản lý có thêm nút Thêm, Sửa và lọc ngừng bán |
| 9 | /products/new, /products/:id/edit | Thêm, sửa sản phẩm | M | 5, 6, 7 | Bảng đơn vị bán; trường bị khóa hiển thị disabled theo `hasLayers`, `hasSales`; hiện lỗi `FIELD_LOCKED` |
| 10 | /reports/stock-movement | Nhập–xuất–tồn | W, M | 16 | Chọn từ ngày, đến ngày; mặc định từ ngày 1 của tháng đến hôm nay |
| 11 | /reports/revenue | Doanh thu | M | 15 | Bảng theo ngày và dòng tổng |
 
### 9.3 Màn POS (bắt buộc đúng)
 
1. Ô quét mã luôn có tiêu điểm. Máy quét HID gõ mã rồi Enter: gọi API 3. Không tìm thấy thì cho tìm theo tên (API 4).
2. Giỏ nằm trong state; cùng `unitId` thì cộng dồn số lượng, không tạo dòng mới.
3. Mỗi khi giỏ đổi: chờ 300 ms không có thay đổi mới rồi gọi API 12. Hiển thị tổng, VAT và cảnh báo dòng `enoughStock: false` từ kết quả quote.
4. `idemKey` sinh bằng `crypto.randomUUID()` khi bắt đầu giỏ. **Giữ nguyên** khi gửi lại. Chỉ đổi khi thành công hoặc khi thu ngân bấm "Giỏ mới".
5. Bấm Hoàn tất: gửi API 13 với `expectedTotal = totalAmount` của lần quote gần nhất.
6. Xử lý kết quả:
   - 201 hoặc 200: chuyển sang màn Hóa đơn, tạo giỏ mới.
   - Mất mạng hoặc hết thời gian chờ: hiện "Chưa rõ kết quả", nút "Gửi lại" dùng **cùng** `idemKey` và cùng body.
   - `STOCK_BUSY`: hiện thông báo kèm nút Gửi lại (cùng khóa).
   - `PRICE_CHANGED`: hiện tổng mới, yêu cầu xác nhận, quote lại.
   - `INSUFFICIENT_STOCK`: tô đỏ các dòng có trong `details`.
   - `CASH_NOT_ENOUGH`: tô đỏ ô tiền khách đưa.
---
 
## 10. Kiểm thử
 
### 10.1 Unit test bắt buộc (không cần CSDL)
 
| Lớp | Ca |
|---|---|
| MoneyCalculator | 3 ví dụ ở Mục 6.1; tổng giỏ E-07 |
| LotAllocator | FEFO cùng HSD thì lớp nhập trước ra trước; FIFO; lấy qua nhiều lớp (E-03); thiếu tồn trả `shortfall`; hai dòng cùng sản phẩm dùng chung danh sách lớp |
| VoucherCodeGenerator | Đúng định dạng 3 loại mã với `Clock.fixed` |
 
### 10.2 Test tích hợp (MySQL thật, seed sạch trước mỗi lớp test)
 
| Mã | Nội dung | Mong đợi |
|---|---|---|
| IT-01 | E-01 đến E-10 | Đúng như Mục 5.5 |
| IT-02 | Đặt `Clock` sang D + 1, tra SP001 | L-HOMNAY bị loại; tồn bán được 92 |
| IT-03 | Gửi lại API 13 cùng khóa, cùng body | 200, header `Idempotent-Replayed: true`, cùng `orderId`, tồn không đổi thêm |
| IT-04 | Hai luồng `thungan01`, `thungan02` cùng bán hết lớp cuối của SP003 (8 gói, mỗi luồng 8 gói), khóa khác nhau; lặp 50 lần | Đúng một đơn thành công, đơn kia `INSUFFICIENT_STOCK`; `available_qty` không âm |
| IT-05 | Lỗi ném ra sau khi ghi `orders` (mock Repository) | Không còn dòng nào của đơn; tồn giữ nguyên |
| IT-06 | Phân quyền: mọi ô bị cấm ở Mục 7.2 | 403 `FORBIDDEN` |
| IT-07 | `password_hash` của seed | Bắt đầu bằng `$argon2id$` |
| IT-08 | Nhập kho: từng `reason` của `RECEIPT_INVALID` | Đúng `reason`; không ghi gì |
| IT-09 | Điều chỉnh: thành công; vượt tồn; lý do ngắn; `qtyChange = 0`; Thu ngân gọi | 201 / 409 / 422 / 422 / 403 |
| IT-10 | Đối soát sau một chuỗi nhập, bán, điều chỉnh | `closingQty` (đến hôm nay) = `physicalQty` cho mọi sản phẩm; Σ `qty_change` của mỗi lớp = `available_qty` |
| IT-11 | `FIELD_LOCKED` khi sửa `sku` của SP001, và `conversionFactor` của đơn vị đã bán | 422 |
 
### 10.3 Ngưỡng
 
- JaCoCo trên package `service` và `util`: độ bao phủ dòng ≥ 70%.
- Collection Postman/Newman có mỗi API một ca thành công và một ca cho mỗi mã lỗi riêng của API đó. Chạy được bằng `newman run docs/postman/minimart.postman_collection.json` trên seed sạch.
---
 
## 11. Danh sách task (làm theo thứ tự)
 
Ký hiệu: **Phụ thuộc** = task phải xong trước. **Xong khi** = điều kiện kiểm chứng được.
 
### 11.0 Quy trình nhánh và bảng phân công
 
**Mô hình nhánh:**
 
```
main  ←─── (chỉ khi người dùng phát hành) ─── dev
dev   ←─── Pull Request ─── feature/T-xx-...   (mỗi task một nhánh, một người)
```
 
**Các bước cho mỗi task:**
 
1. Người dùng nói "code T-xx". Trước khi có lệnh này, không tạo nhánh.
2. Đảm bảo các task mà T-xx phụ thuộc đã được merge vào `dev`. Chưa merge thì dừng và báo người dùng.
3. Từ `dev` mới nhất: `git checkout dev && git pull && git checkout -b feature/T-xx-mo-ta-ngan`.
4. Làm task trên nhánh này, chỉ sửa file trong task (Mục 0.2). Commit theo R-16.
5. Khi `./mvnw -q verify` hoặc `npm run build` thành công và "Xong khi" đạt: đẩy nhánh, mở Pull Request vào `dev`.
6. Một thành viên khác trong nhóm review và approve. Người phụ trách merge vào `dev` (ưu tiên merge commit không squash để giữ lịch sử từng task).
7. Nếu `dev` đã thay đổi trong lúc làm, merge `dev` vào nhánh feature và chạy lại bước 5 trước khi PR.
8. Sau khi merge, xóa nhánh feature. Ghi một dòng vào `docs/PROGRESS.md`.
**Quy tắc riêng:**
 
- Thứ tự merge vào `dev` theo thứ tự phụ thuộc Mục 11. Không mở nhánh cho task có phụ thuộc chưa merge.
- Migration Flyway: chỉ người phụ trách nhánh có thay đổi lược đồ được thêm `V3__...`. Nếu hai nhánh cùng cần số `V`, nhánh merge sau phải đổi số trước khi merge (R-04).
- Trước T-01, người phụ trách repo tạo `main` và `dev` từ cùng một commit khởi tạo. Không task nào được làm trực tiếp trên hai nhánh này.
- Người phụ trách chưa được gán: điền tên thành viên vào cột "Người phụ trách" trước khi "code T-xx" lần đầu.
**Bảng nhánh theo task:**
 
| Task | Nhánh | Người phụ trách | Phụ thuộc (phải merge vào `dev` trước) |
|---|---|---|---|
| T-01 | `feature/T-01-khoi-tao-ha-tang` | Chưa gán | – |
| T-02 | `feature/T-02-flyway-v1-entity` | Chưa gán | T-01 |
| T-03 | `feature/T-03-seed-v2` | Chưa gán | T-02 |
| T-04 | `feature/T-04-xu-ly-loi-chung` | Chưa gán | T-01 |
| T-05 | `feature/T-05-bao-mat-dang-nhap` | Chưa gán | T-03, T-04 |
| T-06 | `feature/T-06-quy-tac-tien-va-lo` | Chưa gán | T-02 |
| T-07 | `feature/T-07-ton-ban-duoc-tra-ma` | Chưa gán | T-05, T-06 |
| T-08 | `feature/T-08-hang-hoa-api` | Chưa gán | T-05 |
| T-09 | `feature/T-09-nhap-kho-theo-lo` | Chưa gán | T-06, T-07 |
| T-10 | `feature/T-10-tra-ton-canh-bao` | Chưa gán | T-07 |
| T-11 | `feature/T-11-quote-pos` | Chưa gán | T-06, T-07 |
| T-12 | `feature/T-12-chot-don-pos` | Chưa gán | T-11 |
| T-13 | `feature/T-13-hoa-don` | Chưa gán | T-12 |
| T-14 | `feature/T-14-dieu-chinh-ton` | Chưa gán | T-09 |
| T-15 | `feature/T-15-bao-cao` | Chưa gán | T-12, T-14 |
| T-16 | `feature/T-16-nen-frontend` | Chưa gán | – |
| T-17 | `feature/T-17-man-pos-hoa-don` | Chưa gán | T-13, T-16 |
| T-18 | `feature/T-18-man-kho` | Chưa gán | T-09, T-10, T-14, T-16 |
| T-19 | `feature/T-19-man-hang-hoa` | Chưa gán | T-08, T-16 |
| T-20 | `feature/T-20-man-bao-cao` | Chưa gán | T-15, T-16 |
| T-21 | `feature/T-21-newman-jacoco` | Chưa gán | T-15 |
| T-22 | `feature/T-22-so-do-uml` | Chưa gán | T-15 |
| T-23 | `feature/T-23-kiem-tra-cuoi` | Chưa gán | Tất cả task trên |
 
*Ghi chú: T-17 đến T-20 phụ thuộc thêm T-16 vì dùng chung khung frontend (`httpClient`, `AuthContext`, `RequireRole`). Cột phụ thuộc chỉ liệt kê điều kiện đã có trong Mục 11; nếu thêm điều kiện, sửa cả bảng này.*
 
### Giai đoạn A – Nền tảng
 
**T-01 Khởi tạo repo và hạ tầng**
- Làm: cấu trúc thư mục theo Mục 4, `docker-compose.yml`, `pom.xml` với đúng thư viện Mục 3, `application.yml`, bean `Clock`, `docs/PROGRESS.md`, `docs/QUESTIONS.md`, README cách chạy.
- Xong khi: `docker compose up -d` chạy được; `./mvnw spring-boot:run` khởi động được với CSDL rỗng (chưa có migration thì tạm tắt Flyway).
**T-02 Flyway V1 và entity** – phụ thuộc T-01
- Làm: `V1__init_schema.sql` nguyên văn Mục 5.1; 9 entity và các enum; 9 repository (chỉ khai báo).
- Xong khi: ứng dụng khởi động với `ddl-auto=validate` không lỗi; `SHOW CREATE TABLE inventory_ledgers` có `ck_ledgers_adjust_reason`.
**T-03 Seed V2** – phụ thuộc T-02
- Làm: `V2__seed_dev_data.sql` theo Mục 5.4, gồm dòng sổ cái RECEIPT có `created_at = received_at`; một test tiện ích sinh hash Argon2; script `scripts/reset-db.sh` xóa và tạo lại CSDL.
- Xong khi: chạy SQL kiểm tra được SP001 có tồn vật lý 107 và tồn bán được 97 (tính bằng tay theo Mục 6.2); mỗi lớp có đúng một dòng sổ cái.
**T-04 Xử lý lỗi chung** – phụ thuộc T-01
- Làm: `ErrorCode` (Mục 8), `BusinessException(ErrorCode, details)`, `ErrorResponse`, `GlobalExceptionHandler` (xử lý validation, JSON sai cú pháp, 401, 403, 500).
- Xong khi: có test MockMvc cho 400, 422 `VALIDATION_ERROR` và 500 đúng định dạng Mục 7.1.
**T-05 Bảo mật và API 1, 2** – phụ thuộc T-03, T-04
- Làm: `SecurityConfig` (stateless, CORS, `/auth/login` mở), `JwtService`, `JwtAuthFilter`, `AuthService`, `AuthController`; 401 và 403 đi qua định dạng lỗi chung (AuthenticationEntryPoint, AccessDeniedHandler).
- Xong khi: đăng nhập được với 4 tài khoản hoạt động; `nghiviec01` nhận 403 `AUTH_USER_INACTIVE`; sai mật khẩu nhận 401; IT-07 đạt.
### Giai đoạn B – Hàng hóa và kho
 
**T-06 Quy tắc lõi** – phụ thuộc T-02
- Làm: `MoneyCalculator`, `LotAllocator`, `VoucherCodeGenerator`, kèm unit test Mục 10.1.
- Xong khi: unit test Mục 10.1 đạt.
**T-07 InventoryQueryService và API 3** – phụ thuộc T-05, T-06
- Làm: `calculateSellableQty`, `calculatePhysicalQty`, truy vấn lớp hợp lệ không khóa; `ProductLookupController`.
- Xong khi: tra `2000000000028` với `quantity=1` trả đúng ví dụ API 3; mã không tồn tại trả 404; SP005 trả 422 `PRODUCT_INACTIVE`; `quantity=0.5` với hàng đếm rời trả `QTY_INVALID`.
**T-08 API 4–7 hàng hóa** – phụ thuộc T-05
- Làm: `ProductService`, `ProductController`, toàn bộ quy tắc API 6, 7 (gồm `FIELD_LOCKED`).
- Xong khi: tạo SP007 theo ví dụ API 6 rồi tra mã `2000000000103` qua API 3 được; IT-11 đạt; trùng SKU và trùng mã vạch trả 409.
**T-09 API 8 nhập kho** – phụ thuộc T-06, T-07
- Làm: `ReceiptService` theo Mục 6.5; `InventoryController.createReceipt`.
- Xong khi: ví dụ API 8 tạo đúng 2 lớp và 2 dòng sổ cái; IT-08 đạt; nhập lô `L-CANHAN` với HSD khác trả `BATCH_EXPIRY_MISMATCH`.
**T-10 API 9, 10 tra tồn và cảnh báo** – phụ thuộc T-07
- Làm: tra tồn theo Mục 7.3 API 9; `AlertService` theo Mục 6.7.
- Xong khi: E-01 và E-06 đạt.
### Giai đoạn C – Bán hàng
 
**T-11 API 12 quote** – phụ thuộc T-06, T-07
- Xong khi: E-07 đạt; thêm 98 hộp SP001 vào giỏ thì dòng đó có `enoughStock: false` và không báo lỗi; `DUPLICATE_LINE` và `CART_EMPTY` đúng mã.
**T-12 API 13 chốt đơn** – phụ thuộc T-11
- Làm: `PosOrderService.complete` theo Mục 6.4, khóa theo Mục 6.3, xử lý trùng khóa ngoài giao dịch.
- Xong khi: E-02, E-03, E-04, E-05, E-08 đạt; IT-03, IT-04, IT-05 đạt; mọi mã lỗi trong bảng API 13 có test.
**T-13 API 14 hóa đơn** – phụ thuộc T-12
- Xong khi: lấy được hóa đơn vừa chốt với `storeName`, `printedAt`; id không tồn tại trả 404 `ORDER_NOT_FOUND`; Nhân viên kho gọi thì 403.
### Giai đoạn D – Điều chỉnh và báo cáo
 
**T-14 API 11 điều chỉnh tồn** – phụ thuộc T-09
- Làm: `AdjustmentService` theo Mục 6.6; `AdjustmentController`.
- Xong khi: IT-09 đạt; dòng sổ cái ADJUSTMENT có `reason`; insert ADJUSTMENT không có `reason` bằng SQL trực tiếp bị CSDL từ chối.
**T-15 API 15, 16 báo cáo** – phụ thuộc T-12, T-14
- Làm: `ReportService` theo Mục 6.8; `ReportController`.
- Xong khi: E-09, E-10 đạt; IT-10 đạt; doanh thu sau E-08 đúng ví dụ API 15; `from > to` trả `DATE_RANGE_INVALID`.
### Giai đoạn E – Frontend
 
Frontend có thể bắt đầu ngay sau T-04, dùng chế độ giả lập, rồi nối API thật khi task Backend tương ứng xong.
 
**T-16 Nền frontend** – Vite, Tailwind, router, `httpClient`, `AuthContext`, `RequireRole`, layout có menu theo vai trò, `format.js`, mock. Xong khi: `npm run build` thành công; đăng nhập thật được và chuyển đúng route theo vai trò.
 
**T-17 Màn 2, 3 (POS, Hóa đơn)** – phụ thuộc T-13. Xong khi: bán trọn giỏ E-07 trên giao diện; tổng trên màn hình bằng tổng trên hóa đơn; tắt Backend giữa lúc gửi rồi bật lại, bấm Gửi lại không sinh hóa đơn thứ hai.
 
**T-18 Màn 4, 5, 6, 7 (Kho)** – phụ thuộc T-09, T-10, T-14. Xong khi: nhập phiếu ví dụ API 8 qua giao diện; dòng lỗi được tô đỏ; điều chỉnh −3 trên lớp 5 thấy tồn đổi ngay.
 
**T-19 Màn 8, 9 (Hàng hóa)** – phụ thuộc T-08. Xong khi: thêm SP007 qua giao diện rồi quét được ở POS; trường bị khóa hiển thị disabled.
 
**T-20 Màn 10, 11 (Báo cáo)** – phụ thuộc T-15. Xong khi: số liệu trên màn hình trùng response API.
 
### Giai đoạn F – Hoàn thiện
 
**T-21 Postman/Newman và JaCoCo** – phụ thuộc T-15. Xong khi: đạt các ngưỡng ở Mục 10.3.
 
**T-22 Sơ đồ UML** – phụ thuộc T-15. Làm bằng PlantUML trong `docs/uml/`:
- sơ đồ lớp (9 entity và các service);
- sơ đồ tuần tự cho chốt đơn, nhập kho, điều chỉnh tồn;
- sơ đồ hoạt động FEFO/FIFO.
Xong khi: tên lớp và phương thức trên hình trùng với code.
 
**T-23 Kiểm tra cuối** – chạy toàn bộ checklist Mục 12 và ghi kết quả vào `docs/PROGRESS.md`.
 
---
 
## 12. Checklist hoàn thành toàn hệ thống
 
- [ ] `./mvnw verify` thành công; độ bao phủ JaCoCo đạt ngưỡng.
- [ ] `npm run build` thành công.
- [ ] Trên CSDL vừa reset, E-01 đến E-10 đều đúng.
- [ ] IT-01 đến IT-11 đạt.
- [ ] Newman chạy hết collection, không có ca thất bại.
- [ ] `grep -rn "double\|float" backend/src/main` không thấy chỗ nào dùng trong phép tính tiền hoặc tồn.
- [ ] `grep -rn "LocalDate.now()\|LocalDateTime.now()" backend/src/main` không có kết quả (phải luôn truyền `clock`).
- [ ] Không có code, bảng hay API nào thuộc danh sách Mục 1.3.
- [ ] `inventory_ledgers` không có lệnh UPDATE hay DELETE nào trong code.
- [ ] Mọi câu hỏi trong `docs/QUESTIONS.md` đã có câu trả lời, hoặc được đánh dấu "để sau" kèm lý do.
 