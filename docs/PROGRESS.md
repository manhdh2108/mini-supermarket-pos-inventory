# Tiến trình dự án – Quản lý Bán hàng và Tồn kho Siêu thị Mini (PSE.G101)

| Task | Ngày | Trạng thái | Ghi chú |
|---|---|---|---|
| T-01 | 2026-12-02 | xong | `docker compose up -d` (MySQL 8.0 `+07:00`) chạy ổn định; `pom.xml` (Spring Boot 3.3.6 + đủ thư viện Mục 3.1), `application.yaml`, `ClockConfig`, timezone `BackendApplication`; `.\mvnw.cmd -q verify` pass |
| T-02 | 2026-12-02 | xong | `V1__init_schema.sql` nguyên văn Mục 5.1; 5 enum, 9 entity (`LAZY`, không cascade), 9 repository (`InventoryLedgerRepository` append-only); Flyway v1 + `ddl-auto=validate` pass (`.\mvnw.cmd -q verify` EXIT=0); `SHOW CREATE TABLE inventory_ledgers` có `ck_ledgers_adjust_reason` |
| T-03 | 2026-12-02 | xong | `V2__seed_dev_data.sql` (5 user Argon2id, 6 sản phẩm, 9 đơn vị, 10 lô, 11 lớp nhập, 11 dòng sổ cái RECEIPT có `created_at = received_at`), `Argon2HashGeneratorTest`, `scripts/reset-db.sh`; verify `dev` profile pass; SQL xác nhận SP001 tồn vật lý 107 / tồn bán được 97 và 11/11 lớp khớp sổ cái |
| T-04 | 2026-12-02 | xong | `ErrorCode` (27 mã đúng Mục 8), `BusinessException`, `ErrorResponse`, `GlobalExceptionHandler` (400/401/403/409/422/500, không lộ stack trace/SQL); `GlobalExceptionHandlerTest` (MockMvc) + `.\mvnw.cmd -q verify` pass |
| T-05 | 2026-12-02 | xong | `AppProperties`, `CurrentUser`, `JwtService` (HS256, `Clock`), `JwtAuthFilter`, `SecurityConfig` (stateless, CORS, `@EnableMethodSecurity`, 401/403 chuẩn Mục 7.1), `AuthService`, `AuthController` (API 1 & 2); `AuthIntegrationTest` (4 user login, `nghiviec01` 403, sai pass 401, IT-07) + `.\mvnw.cmd -q verify` pass |
| T-06 | 2026-12-02 | xong | `MoneyCalculator` (`BigDecimal`, scale trung gian 10, `HALF_UP`), `LotAllocator` (hàm thuần FEFO/FIFO + trừ tồn trong bộ nhớ cho nhiều dòng cùng SP), `VoucherCodeGenerator` (`PN-`/`HD-`/`DC-` dùng `Clock`); toàn bộ unit test Mục 10.1 + `.\mvnw.cmd -q verify` pass |
| T-07 | 2026-12-02 | xong | `InventoryQueryService` (`calculateSellableQty`, `calculatePhysicalQty`, tra lớp FEFO/FIFO không khóa), `ProductLookupController` (API 3), `ProductLookupResponse`; `ProductLookupIntegrationTest` (ví dụ API 3, 404, SP005 422, `quantity=0.5` 422, E-01, IT-02) + `.\mvnw.cmd -q verify` pass |
| T-08 | 2026-12-02 | xong | `ProductService`, `ProductController` (API 4–7), 4 DTO, `hasLayers`/`hasSales`, bảo vệ `FIELD_LOCKED`; `ProductIntegrationTest` (SP007, 409, 403, IT-11) pass |
| T-09 | 2026-12-02 | xong | `ReceiptService`, API 8 (`POST /inventory/receipts`), khóa lô kiểm tra trùng HSD, ghi sổ cái RECEIPT, cảnh báo `NEAR_EXPIRY`; `ReceiptIntegrationTest` (API 8, IT-08, 403) pass |
| T-10 | 2026-12-02 | xong | `InventoryQueryService.getStock` (API 9), `AlertService` (API 10); `StockAndAlertIntegrationTest` (E-01, E-06, 403) pass |
| T-11 | 2026-12-02 | xong | `PosOrderService.quote` (API 12), dùng chung `MoneyCalculator` & `LotAllocator`, thiếu tồn trả `enoughStock: false`; test E-07, `DUPLICATE_LINE`, `CART_EMPTY` pass |
| T-12 | 2026-12-02 | xong | `PosOrderService.complete` (API 13), khóa `PESSIMISTIC_WRITE` theo `productId` tăng dần, `Idempotency-Key`, ghi sổ cái `SALE`; E-02..E-05, E-08, IT-03, IT-04 (50 vòng), IT-05 pass |
| T-13 | 2026-12-02 | xong | `PosOrderService.getReceipt` (API 14) bổ sung `storeName` & `printedAt`, phân quyền C/M, 404 `ORDER_NOT_FOUND` pass |
| T-16 | 2026-12-02 | xong | Khung frontend React 18 + Vite 5 + Tailwind 3 + Router 6 + Axios (`httpClient`, `AuthContext`, `RequireRole`, `AppLayout`, `format.js`, `LoginPage`); `npm run build` pass |
| T-19 | 2026-12-02 | xong | Màn 8 (`ProductListPage`) & Màn 9 (`ProductFormPage` khóa trường theo `hasLayers`/`hasSales`); `npm run build` pass |
| T-17 | 2026-12-02 | xong | Màn 2 (`PosPage` quét mã HID, tìm theo tên, debounce 300ms gọi quote, giữ nguyên `Idempotency-Key` khi gửi lại, xử lý đủ 6 kịch bản kết quả) & Màn 3 (`OrderReceiptPage` xem & in hóa đơn `@page 80mm`); `npm run build` pass trên nhánh `feature/ban-hang-pos` |
