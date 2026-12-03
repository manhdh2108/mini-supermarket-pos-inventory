# Tiến trình dự án – Quản lý Bán hàng và Tồn kho Siêu thị Mini (PSE.G101)

| Task | Ngày | Trạng thái | Ghi chú |
|---|---|---|---|
| T-01 | 2026-12-02 | xong | `docker-compose.yml`, `pom.xml` (Spring Boot 3.3.6), `application.yaml`, `ClockConfig`, timezone `BackendApplication` |
| T-02 | 2026-12-02 | xong | `V1__init_schema.sql`, 5 enum, 9 entity, 9 repository (`InventoryLedgerRepository` append-only), `ddl-auto=validate` pass |
| T-03 | 2026-12-02 | xong | `V2__seed_dev_data.sql` (5 user Argon2id, 6 SP, 9 ĐV, 10 lô, 11 lớp, 11 sổ cái RECEIPT), `scripts/reset-db.sh` |
| T-04 | 2026-12-02 | xong | `ErrorCode` (27 mã), `BusinessException`, `ErrorResponse`, `GlobalExceptionHandler` + MockMvc test |
| T-05 | 2026-12-02 | xong | JWT HS256, `SecurityConfig`, `AuthService`, `AuthController` (API 1 & 2) + `AuthIntegrationTest` (IT-07) |
| T-06 | 2026-12-02 | xong | `MoneyCalculator`, `LotAllocator`, `VoucherCodeGenerator` + unit test Mục 10.1 |
| T-07 | 2026-12-02 | xong | `InventoryQueryService` (ATP), `ProductLookupController` (API 3) + E-01, IT-02 |
| T-08 | 2026-12-02 | xong | `ProductService`, `ProductController` (API 4–7), `FIELD_LOCKED` + IT-11 |
| T-09 | 2026-12-02 | xong | `ReceiptService`, API 8 (`POST /inventory/receipts`) + IT-08 |
| T-10 | 2026-12-02 | xong | `InventoryQueryService.getStock` (API 9), `AlertService` (API 10) + E-01, E-06 |
| T-11 | 2026-12-02 | xong | `PosOrderService.quote` (API 12) + E-07 |
| T-12 | 2026-12-02 | xong | `PosOrderService.complete` (API 13) + E-02..E-05, E-08, IT-03, IT-04 (50 vòng), IT-05 |
| T-13 | 2026-12-02 | xong | `PosOrderService.getReceipt` (API 14) |
| T-14 | 2026-12-02 | xong | `AdjustmentService`, `AdjustmentController` (API 11) + IT-09 & CHECK `ck_ledgers_adjust_reason` |
| T-15 | 2026-12-02 | xong | `ReportService`, `ReportController` (API 15 & 16) + E-09, E-10, IT-10 đối soát |
| T-16 | 2026-12-02 | xong | Khung frontend React 18 + Vite 5 + Tailwind 3 + Router 6 + Axios + Auth + Layout |
| T-17 | 2026-12-02 | xong | Màn 2 (`PosPage`) & Màn 3 (`OrderReceiptPage`) |
| T-18 | 2026-12-02 | xong | Màn 4 (`ReceiptNewPage`), Màn 5 (`StockPage`), Màn 6 (`AlertsPage`), Màn 7 (`AdjustmentModal`) |
| T-19 | 2026-12-02 | xong | Màn 8 (`ProductListPage`) & Màn 9 (`ProductFormPage`) |
| T-20 | 2026-12-02 | xong | Màn 10 (`StockMovementReportPage`) & Màn 11 (`RevenueReportPage`); `npm run build` pass trên nhánh `feature/dieu-chinh-bao-cao` |
| T-21 | 2026-12-02 | xong | JaCoCo gate ≥ 70% (`service` 90.51%, `util` 100%), `AuthorizationMatrixIntegrationTest` (IT-06), `docs/postman/minimart.postman_collection.json` (16 API) |
| T-22 | 2026-12-02 | xong | 5 biểu đồ PlantUML trong `docs/uml/` (`class-diagram`, `sequence-pos-complete`, `sequence-receipt`, `sequence-adjustment`, `activity-fefo-fifo`) |
| T-23 | 2026-12-02 | xong | Nghiệm thu toàn bộ Checklist Mục 12: 59/59 test pass trên MySQL 8.0, `npm run build` pass (11/11 màn), 0 `double`/`float`, 0 `now()` không `Clock`, 0 `UPDATE/DELETE` sổ cái, `docs/QUESTIONS.md` đã chốt Q-001..Q-008 |
