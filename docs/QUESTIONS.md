# Danh sách câu hỏi & quyết định làm rõ (QUESTIONS)

| Mã | Vị trí trong AGENT_PLAN.md | Vấn đề | Quyết định đã chốt | Trạng thái |
|---|---|---|---|---|
| Q-001 | Mục 3.1, Mục 4, T-01 | Repo khởi tạo dùng `com.pse.minisupermarket`, `BackendApplication`, `application.yaml` và `docker-compose.yml` theo chuẩn nhóm (`mini_supermarket`) | Giữ cấu trúc repo thật (`com.pse.minisupermarket`, `BackendApplication`, `application.yaml`), dùng Spring Boot `3.3.6` theo Mục 3.1, và đồng bộ toàn bộ nhánh theo `docker-compose.yml` nhóm (`mini-supermarket-mysql` / `mini_supermarket`) | Đã chốt |
| Q-002 | Mục 5.4, dòng 462 | Bảng seed liệt kê 11 lớp nhập với 10 cặp `(product_id, batch_code)` khác nhau nhưng ghi chú ghi 9 dòng `inventory_batches` | Tạo đủ 10 dòng `inventory_batches` trong `V2__seed_dev_data.sql` để khớp toàn bộ 11 lớp nhập và bộ kiểm thử E-01 → E-10 | Đã chốt |
| Q-003 | Mục 3.3 vs Mục 7.1 | `default-property-inclusion: non_null` toàn cục sẽ ẩn các trường `null` được yêu cầu giữ lại (`expiryDate`, `daysToExpiry`, `minStockThreshold`, `expiryWarnDays`) | Giữ `non_null` toàn cục và gắn `@JsonInclude(JsonInclude.Include.ALWAYS)` lên đúng các trường trên trong DTO record | Đã chốt |
| Q-004 | Mục 7.3 API 3 | Dòng 711 ghi lọc `is_active = TRUE` trong khi dòng 727 yêu cầu trả 422 `PRODUCT_INACTIVE` cho cả đơn vị ngừng bán | Truy vấn theo `barcode` không lọc `is_active`, sau đó kiểm tra `!unit.isActive() || !product.isActive()` để trả đúng 422 `PRODUCT_INACTIVE` | Đã chốt |
| Q-005 | Mục 7.3 API 9 | Chưa quy định rõ có trả sản phẩm chưa có lô (SP006) khi `includeEmpty=false` hay không | Vẫn trả sản phẩm thỏa bộ lọc với `batches: []`, `physicalQty: 0`, `sellableQty: 0`; `includeEmpty=false` chỉ ẩn các lớp có `availableQty = 0` | Đã chốt |
| Q-006 | Mục 2, R-12 | R-12 nhắc Phụ lục A nhưng file không có Phụ lục A | Tuân theo nguyên văn DDL Mục 5.1, JSON Mục 7.3 và quy tắc đặt tên nêu trực tiếp trong R-12 | Đã chốt |
| Q-007 | Mục 6.4 vs API 13 | Cột `orders.request_hash` chưa quy định chuỗi chuẩn hóa cụ thể | Chuẩn hóa theo `paymentMethod|unitId:qty,...` sắp `unitId` tăng dần rồi băm SHA-256 hex 64 ký tự | Đã chốt |
| Q-008 | Mục 11.0 | Đặc tả gọi nhánh tích hợp là `dev`, repo thực tế dùng nhánh `develop` | Ánh xạ `dev` → `develop` (`origin/develop`) theo xác nhận của người dùng | Đã chốt |
